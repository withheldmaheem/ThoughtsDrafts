package com.marufallammahim.thoughtsdrafts

import android.os.Bundle
import android.os.SystemClock
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.view.FrameMetrics
import android.view.Window
import android.content.Intent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.setValue
import androidx.core.view.WindowInsetsControllerCompat
import androidx.biometric.AuthenticationResult
import androidx.biometric.AuthenticationResultCallback
import androidx.biometric.registerForAuthenticationResult
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.marufallammahim.thoughtsdrafts.data.AppPreferences
import com.marufallammahim.thoughtsdrafts.data.BackupFormat
import com.marufallammahim.thoughtsdrafts.data.BackupSnapshot
import com.marufallammahim.thoughtsdrafts.data.BackupRestorePreview
import com.marufallammahim.thoughtsdrafts.data.BackupService
import com.marufallammahim.thoughtsdrafts.data.SafDocumentStorage
import com.marufallammahim.thoughtsdrafts.data.UserPreferences
import com.marufallammahim.thoughtsdrafts.diagnostics.AppDiagnostics
import kotlinx.coroutines.CancellationException
import com.marufallammahim.thoughtsdrafts.media.ReminderScheduler
import com.marufallammahim.thoughtsdrafts.media.StickyNoteWidgetProvider
import com.marufallammahim.thoughtsdrafts.security.BiometricVaultAuthenticator
import com.marufallammahim.thoughtsdrafts.security.VaultAutoLockObserver
import com.marufallammahim.thoughtsdrafts.security.VaultSession
import com.marufallammahim.thoughtsdrafts.ui.NotesViewModel
import com.marufallammahim.thoughtsdrafts.ui.ThoughtsDraftsAppV3
import com.marufallammahim.thoughtsdrafts.ui.theme.PaperTheme
import com.marufallammahim.thoughtsdrafts.ui.theme.ThoughtsDraftsTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    private var frameMetricsThread: HandlerThread? = null
    private var frameMetricsListener: Window.OnFrameMetricsAvailableListener? = null
    private val notesViewModel: NotesViewModel by viewModels()

    private fun backupFileBytes(uri: Uri): Long = runCatching {
        contentResolver.openFileDescriptor(uri, "r")?.use { it.statSize.coerceAtLeast(0L) } ?: 0L
    }.getOrDefault(0L)
    private lateinit var userPreferences: UserPreferences
    private var reminderNoteId by mutableStateOf<String?>(null)
    private var widgetAction by mutableStateOf<String?>(null)
    private val vaultSession = VaultSession.appSession
    private val vaultAutoLock = VaultAutoLockObserver(vaultSession)
    private val vaultAuthenticationLauncher = registerForAuthenticationResult(
        object : AuthenticationResultCallback {
            override fun onAuthResult(result: AuthenticationResult) {
                when (result) {
                    is AuthenticationResult.Success -> {
                        AppDiagnostics.recordEvent("Vault", "unlock", "SUCCESS")
                        vaultSession.unlock()
                    }
                    is AuthenticationResult.Error -> {
                        AppDiagnostics.recordEvent("Vault", "unlock", if (result.errorCode == androidx.biometric.BiometricPrompt.ERROR_USER_CANCELED) "CANCELED" else "ERROR")
                        val message = result.errString.toString().ifBlank {
                            "Vault authentication was not completed."
                        }
                        AppDiagnostics.recordError(
                            "Vault",
                            "Biometric authentication finished with error code ${result.errorCode}",
                            IllegalStateException(message)
                        )
                        vaultSession.report(message)
                    }
                    is AuthenticationResult.CustomFallbackSelected -> {
                        AppDiagnostics.recordEvent("Vault", "unlock", "CANCELED")
                        vaultSession.report("Vault authentication was cancelled.")
                    }
                }
            }

            override fun onAuthAttemptFailed() {
                AppDiagnostics.recordEvent("Vault", "unlock", "FAILED")
                // The system prompt already presents its own retry feedback.
            }
        }
    )
    private val vaultAuthenticator by lazy(LazyThreadSafetyMode.NONE) {
        BiometricVaultAuthenticator(this, vaultAuthenticationLauncher)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AppDiagnostics.recordColdStartStage("activity_on_create")
        AppDiagnostics.recordMemorySnapshot("main_activity_create")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            val metricsThread = HandlerThread("thoughtsdrafts-frame-metrics").apply { start() }
            val listener = Window.OnFrameMetricsAvailableListener { _, metrics, _ ->
                val frameCopy = FrameMetrics(metrics)
                AppDiagnostics.recordFrameDuration(frameCopy.getMetric(FrameMetrics.TOTAL_DURATION))
                if (frameCopy.getMetric(FrameMetrics.FIRST_DRAW_FRAME) == 1L) {
                    AppDiagnostics.recordColdStartStage("first_frame_drawn")
                }
            }
            frameMetricsThread = metricsThread
            frameMetricsListener = listener
            window.addOnFrameMetricsAvailableListener(listener, Handler(metricsThread.looper))
        }
        reminderNoteId = intent.getStringExtra(ReminderScheduler.EXTRA_NOTE_ID)
        widgetAction = intent.getStringExtra(EXTRA_WIDGET_ACTION)
        ReminderScheduler.ensureNotificationChannel(this)
        enableEdgeToEdge()
        userPreferences = UserPreferences(applicationContext)
        ProcessLifecycleOwner.get().lifecycle.addObserver(vaultAutoLock)
        setContent {
            val preferences by userPreferences.preferences.collectAsStateWithLifecycle(initialValue = AppPreferences())
            val vaultUnlocked by vaultSession.unlocked.collectAsStateWithLifecycle()
            val vaultMessage by vaultSession.message.collectAsStateWithLifecycle()
            LaunchedEffect(preferences.autoLockMinutes) { vaultAutoLock.updateAutoLockMinutes(preferences.autoLockMinutes) }
            var backupMessage by remember { mutableStateOf<String?>(null) }
            var importFormatKey by rememberSaveable { mutableStateOf(BackupFormat.JSON.name) }
            var exportFormatKey by rememberSaveable { mutableStateOf(BackupFormat.JSON.name) }
            val importFormat = BackupFormat.values().firstOrNull { it.name == importFormatKey } ?: BackupFormat.JSON
            val exportFormat = BackupFormat.values().firstOrNull { it.name == exportFormatKey } ?: BackupFormat.JSON
            var importPassphrase by remember { mutableStateOf<CharArray?>(null) }
            var exportPassphrase by remember { mutableStateOf<CharArray?>(null) }
            var pendingRestoreSnapshot by remember { mutableStateOf<BackupSnapshot?>(null) }
            var restorePreview by remember { mutableStateOf<BackupRestorePreview?>(null) }
            val createMarkdown = androidx.activity.compose.rememberLauncherForActivityResult(
                ActivityResultContracts.CreateDocument("text/markdown")
            ) { uri ->
                if (uri != null) lifecycleScope.launch {
                    try {
                        val startedAt = SystemClock.elapsedRealtimeNanos()
                        val snapshot = notesViewModel.exportSnapshot()
                        withContext(Dispatchers.IO) { BackupService(SafDocumentStorage(contentResolver)).export(uri.toString(), snapshot, BackupFormat.MARKDOWN) }
                        AppDiagnostics.recordBackupMetrics("MARKDOWN", "export", snapshot.notes.size, snapshot.tasks.size, false, withContext(Dispatchers.IO) { backupFileBytes(uri) }, (SystemClock.elapsedRealtimeNanos() - startedAt).coerceAtLeast(0L) / 1_000_000L)
                        AppDiagnostics.recordMemorySnapshot("backup_export")
                        AppDiagnostics.flushNowAndAwait()
                        backupMessage = "Markdown backup saved."
                    } catch (error: CancellationException) { throw error } catch (error: Exception) {
                        AppDiagnostics.recordError("Backup", "Markdown export failed", error)
                        backupMessage = error.message ?: "Markdown backup export failed."
                    }
                }
            }
            val createJson = androidx.activity.compose.rememberLauncherForActivityResult(
                ActivityResultContracts.CreateDocument("application/json")
            ) { uri ->
                if (uri != null) lifecycleScope.launch {
                    try {
                        val startedAt = SystemClock.elapsedRealtimeNanos()
                        val snapshot = notesViewModel.exportSnapshot()
                        withContext(Dispatchers.IO) { BackupService(SafDocumentStorage(contentResolver)).export(uri.toString(), snapshot, BackupFormat.JSON) }
                        AppDiagnostics.recordBackupMetrics("JSON", "export", snapshot.notes.size, snapshot.tasks.size, false, withContext(Dispatchers.IO) { backupFileBytes(uri) }, (SystemClock.elapsedRealtimeNanos() - startedAt).coerceAtLeast(0L) / 1_000_000L)
                        AppDiagnostics.recordMemorySnapshot("backup_export")
                        AppDiagnostics.flushNowAndAwait()
                        backupMessage = "JSON backup saved."
                    } catch (error: CancellationException) { throw error } catch (error: Exception) {
                        AppDiagnostics.recordError("Backup", "JSON export failed", error)
                        backupMessage = error.message ?: "JSON backup export failed."
                    }
                }
            }
            val createZip = androidx.activity.compose.rememberLauncherForActivityResult(
                ActivityResultContracts.CreateDocument("application/zip")
            ) { uri ->
                if (uri != null) lifecycleScope.launch {
                    try {
                        val startedAt = SystemClock.elapsedRealtimeNanos()
                        val snapshot = notesViewModel.exportSnapshot()
                        withContext(Dispatchers.IO) { BackupService(SafDocumentStorage(contentResolver)).export(uri.toString(), snapshot, BackupFormat.ZIP) }
                        AppDiagnostics.recordBackupMetrics("ZIP", "export", snapshot.notes.size, snapshot.tasks.size, false, withContext(Dispatchers.IO) { backupFileBytes(uri) }, (SystemClock.elapsedRealtimeNanos() - startedAt).coerceAtLeast(0L) / 1_000_000L)
                        AppDiagnostics.recordMemorySnapshot("backup_export")
                        AppDiagnostics.flushNowAndAwait()
                        backupMessage = "ZIP backup saved."
                    } catch (error: CancellationException) { throw error } catch (error: Exception) {
                        AppDiagnostics.recordError("Backup", "ZIP export failed", error)
                        backupMessage = error.message ?: "ZIP backup export failed."
                    }
                }
            }
            val createEncryptedBackup = androidx.activity.compose.rememberLauncherForActivityResult(
                ActivityResultContracts.CreateDocument("application/octet-stream")
            ) { uri ->
                val passphrase = exportPassphrase
                val format = exportFormat
                exportPassphrase = null
                if (uri == null) {
                    passphrase?.fill('\u0000')
                } else if (passphrase != null) lifecycleScope.launch {
                    try {
                        val startedAt = SystemClock.elapsedRealtimeNanos()
                        val snapshot = notesViewModel.exportSnapshot()
                        withContext(Dispatchers.IO) {
                            BackupService(SafDocumentStorage(contentResolver)).exportEncrypted(
                                uri.toString(), snapshot, format, passphrase
                            )
                        }
                        AppDiagnostics.recordBackupMetrics(format.name, "export", snapshot.notes.size, snapshot.tasks.size, true, withContext(Dispatchers.IO) { backupFileBytes(uri) }, (SystemClock.elapsedRealtimeNanos() - startedAt).coerceAtLeast(0L) / 1_000_000L)
                        AppDiagnostics.recordMemorySnapshot("backup_export")
                        AppDiagnostics.flushNowAndAwait()
                        backupMessage = "Encrypted backup saved. Keep the passphrase safe; it cannot be recovered."
                    } catch (error: CancellationException) { throw error } catch (error: Exception) {
                        AppDiagnostics.recordError("Backup", "Encrypted export failed", error)
                        backupMessage = error.message ?: "Encrypted backup export failed."
                    } finally {
                        passphrase.fill('\u0000')
                    }
                }
            }
            val openBackup = androidx.activity.compose.rememberLauncherForActivityResult(
                ActivityResultContracts.OpenDocument()
            ) { uri ->
                if (uri == null) {
                    importPassphrase?.fill('\u0000')
                    importPassphrase = null
                } else lifecycleScope.launch {
                    val passphrase = importPassphrase
                    importPassphrase = null
                    try {
                        val startedAt = SystemClock.elapsedRealtimeNanos()
                        val service = BackupService(SafDocumentStorage(contentResolver))
                        val payloadBytes = withContext(Dispatchers.IO) { backupFileBytes(uri) }
                        val snapshot = withContext(Dispatchers.IO) {
                            if (passphrase == null) service.import(uri.toString(), importFormat)
                            else service.importEncrypted(uri.toString(), importFormat, passphrase)
                        }
                        AppDiagnostics.recordBackupMetrics(importFormat.name, "restore", snapshot.notes.size, snapshot.tasks.size, passphrase != null, payloadBytes, (SystemClock.elapsedRealtimeNanos() - startedAt).coerceAtLeast(0L) / 1_000_000L)
                        AppDiagnostics.recordMemorySnapshot("backup_import")
                        AppDiagnostics.flushNowAndAwait()
                        pendingRestoreSnapshot = snapshot
                        restorePreview = notesViewModel.previewRestore(snapshot)
                        backupMessage = "Review the restore summary before applying changes."
                    } catch (error: CancellationException) { throw error } catch (error: Exception) {
                        AppDiagnostics.recordError("Backup", "Restore failed", error)
                        backupMessage = error.message ?: "Backup restore failed."
                    } finally {
                        passphrase?.fill('\u0000')
                    }
                }
            }
            DisposableEffect(window, preferences.hidePreviews, vaultUnlocked) {
                if (preferences.hidePreviews || vaultUnlocked) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
                onDispose {
                    if (!preferences.hidePreviews) {
                        window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                    }
                }
            }
            val theme = runCatching { PaperTheme.valueOf(preferences.theme.uppercase()) }.getOrDefault(PaperTheme.PAPER)
            val useDarkSystemBarIcons = theme != PaperTheme.AMOLED
            SideEffect {
                WindowInsetsControllerCompat(window, window.decorView).apply {
                    isAppearanceLightStatusBars = useDarkSystemBarIcons
                    isAppearanceLightNavigationBars = useDarkSystemBarIcons
                }
            }
            ThoughtsDraftsTheme(theme = theme, fontScale = preferences.fontScale, hapticsEnabled = preferences.haptics) {
                ThoughtsDraftsAppV3(
                    viewModel = notesViewModel,
                    preferences = preferences,
                    onPreferencesChange = { transform ->
                        lifecycleScope.launch {
                            var hidePreviewsChanged = false
                            userPreferences.update { current ->
                                transform(current).also { next ->
                                    hidePreviewsChanged = next.hidePreviews != current.hidePreviews
                                }
                            }
                            if (hidePreviewsChanged) StickyNoteWidgetProvider.refresh(applicationContext)
                        }
                    },
                    vaultUnlocked = vaultUnlocked,
                    vaultMessage = vaultMessage,
                    onVaultUnlock = {
                        if (!preferences.biometricLock) {
                            vaultSession.unlock()
                        } else {
                            vaultAuthenticator.authenticate { message ->
                                vaultSession.report(message)
                            }
                        }
                    },
                    backupMessage = backupMessage,
                    onBackupExport = { format, passphrase ->
                        if (passphrase != null) {
                            exportFormatKey = format.name
                            exportPassphrase?.fill('\u0000')
                            exportPassphrase = passphrase.toCharArray()
                            try { createEncryptedBackup.launch("ThoughtsDrafts-encrypted-backup.tdbk") } catch (error: Exception) { AppDiagnostics.recordError("Backup", "Encrypted SAF picker could not launch", error); backupMessage = "Could not open the encrypted save dialog." }
                        } else when (format) {
                            BackupFormat.MARKDOWN -> try { createMarkdown.launch("ThoughtsDrafts-backup.md") } catch (error: Exception) { AppDiagnostics.recordError("Backup", "Markdown SAF picker could not launch", error); backupMessage = "Could not open the Markdown save dialog." }
                            BackupFormat.JSON -> try { createJson.launch("ThoughtsDrafts-backup.json") } catch (error: Exception) { AppDiagnostics.recordError("Backup", "JSON SAF picker could not launch", error); backupMessage = "Could not open the JSON save dialog." }
                            BackupFormat.ZIP -> try { createZip.launch("ThoughtsDrafts-backup.zip") } catch (error: Exception) { AppDiagnostics.recordError("Backup", "ZIP SAF picker could not launch", error); backupMessage = "Could not open the ZIP save dialog." }
                        }
                    },
                    onBackupImport = { format, passphrase ->
                        importFormatKey = format.name
                        importPassphrase?.fill('\u0000')
                        importPassphrase = passphrase?.toCharArray()
                        val mime = if (passphrase != null) arrayOf("application/octet-stream", "application/x-binary")
                        else when (format) {
                            BackupFormat.MARKDOWN -> arrayOf("text/markdown", "text/plain")
                            BackupFormat.JSON -> arrayOf("application/json")
                            BackupFormat.ZIP -> arrayOf("application/zip", "application/x-zip-compressed")
                        }
                        try { openBackup.launch(mime) } catch (error: Exception) {
                            importPassphrase?.fill('\u0000'); importPassphrase = null
                            AppDiagnostics.recordError("Backup", "SAF restore picker could not launch", error)
                            backupMessage = "Could not open the restore dialog. Please try again."
                        }
                    },
                    restorePreview = restorePreview,
                    onConfirmRestore = {
                        val snapshot = pendingRestoreSnapshot
                        if (snapshot != null) lifecycleScope.launch {
                            try {
                                notesViewModel.restoreSnapshot(snapshot)
                                backupMessage = "Restored " + snapshot.notes.size + " notes, " + snapshot.tasks.size + " tasks, " + snapshot.projects.size + " projects, and " + snapshot.transactions.size + " transactions."
                            } catch (error: CancellationException) { throw error } catch (error: Exception) {
                                AppDiagnostics.recordError("Backup", "Restore apply failed", error)
                                backupMessage = error.message ?: "Backup restore failed."
                            }
                            pendingRestoreSnapshot = null
                            restorePreview = null
                        }
                    },
                    onDismissRestore = { pendingRestoreSnapshot = null; restorePreview = null },
                    initialNoteId = reminderNoteId,
                    onInitialNoteConsumed = { reminderNoteId = null },
                    initialWidgetAction = widgetAction,
                    onWidgetActionConsumed = { widgetAction = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        reminderNoteId = intent.getStringExtra(ReminderScheduler.EXTRA_NOTE_ID)
        widgetAction = intent.getStringExtra(EXTRA_WIDGET_ACTION)
    }

    override fun onStart() {
        super.onStart()
        AppDiagnostics.recordLifecycle("ON_START")
    }

    override fun onResume() {
        super.onResume()
        AppDiagnostics.recordLifecycle("ON_RESUME")
    }

    override fun onPause() {
        AppDiagnostics.recordLifecycle("ON_PAUSE")
        super.onPause()
    }

    override fun onStop() {
        AppDiagnostics.recordLifecycle("ON_STOP")
        super.onStop()
    }

    override fun onDestroy() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            frameMetricsListener?.let(window::removeOnFrameMetricsAvailableListener)
        }
        frameMetricsListener = null
        frameMetricsThread?.quitSafely()
        frameMetricsThread = null
        ProcessLifecycleOwner.get().lifecycle.removeObserver(vaultAutoLock)
        vaultAutoLock.dispose()
        super.onDestroy()
    }
    companion object {
        const val EXTRA_WIDGET_ACTION = "com.marufallammahim.thoughtsdrafts.EXTRA_WIDGET_ACTION"
    }

}
