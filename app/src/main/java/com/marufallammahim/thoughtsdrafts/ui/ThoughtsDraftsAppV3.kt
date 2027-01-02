package com.marufallammahim.thoughtsdrafts.ui

import android.content.Intent
import android.widget.Toast
import android.content.ClipData
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import com.marufallammahim.thoughtsdrafts.diagnostics.AppDiagnostics
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.Crossfade
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.clickable
import android.app.Activity
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.foundation.focusable
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.zIndex
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel as composeViewModel
import com.marufallammahim.thoughtsdrafts.data.AppPreferences
import com.marufallammahim.thoughtsdrafts.data.BackupFormat
import com.marufallammahim.thoughtsdrafts.data.BackupRestorePreview
import com.marufallammahim.thoughtsdrafts.data.RichNoteDocument
import com.marufallammahim.thoughtsdrafts.data.NoteEntity
import com.marufallammahim.thoughtsdrafts.data.TransactionEntity
import com.marufallammahim.thoughtsdrafts.data.TransactionMath
import com.marufallammahim.thoughtsdrafts.security.VaultNoteContent
import com.marufallammahim.thoughtsdrafts.security.DecryptedVaultNote
import com.marufallammahim.thoughtsdrafts.security.VaultNotePayload
import com.marufallammahim.thoughtsdrafts.BuildConfig
import androidx.compose.ui.platform.LocalContext
import com.marufallammahim.thoughtsdrafts.ui.components.MotionSpecs
import com.marufallammahim.thoughtsdrafts.ui.components.SkeletonRows
import com.marufallammahim.thoughtsdrafts.ui.components.rememberHapticTick
import com.marufallammahim.thoughtsdrafts.ui.components.calmSelectionPop
import com.marufallammahim.thoughtsdrafts.ui.components.navSelectionScale
import com.marufallammahim.thoughtsdrafts.ui.components.halftoneOverlay
import com.marufallammahim.thoughtsdrafts.ui.components.paperPress
import com.marufallammahim.thoughtsdrafts.ui.components.PaperPillToggle
import com.marufallammahim.thoughtsdrafts.ui.components.softExtruded
import com.marufallammahim.thoughtsdrafts.ui.components.PaperZineHeader
import com.marufallammahim.thoughtsdrafts.ui.theme.LocalThoughtsDraftsColors
import com.marufallammahim.thoughtsdrafts.ui.theme.PaperPalette
import java.time.YearMonth
import java.time.ZoneId
import java.text.DateFormat
import java.util.Date
import java.util.UUID
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType

private enum class V3Tab(val label: String) {
    HOME("Home"), TODO("To-Do"), TRANSACTION("Transaction"), PROJECT("Project"), SETTINGS("Settings")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThoughtsDraftsAppV3(
    viewModel: NotesViewModel,
    preferences: AppPreferences,
    onPreferencesChange: ((AppPreferences) -> AppPreferences) -> Unit,
    vaultUnlocked: Boolean,
    vaultMessage: String?,
    onVaultUnlock: () -> Unit,
    backupMessage: String?,
    onBackupExport: (BackupFormat, String?) -> Unit,
    onBackupImport: (BackupFormat, String?) -> Unit,
    restorePreview: BackupRestorePreview?,
    onConfirmRestore: () -> Unit,
    onDismissRestore: () -> Unit,
    initialNoteId: String? = null,
    onInitialNoteConsumed: () -> Unit = {},
    initialWidgetAction: String? = null,
    onWidgetActionConsumed: () -> Unit = {}
) {
    val vaultDraft: VaultDraftViewModel = composeViewModel()
    // Drop private plaintext as soon as the Vault locks, on any screen.
    LaunchedEffect(vaultUnlocked) { if (!vaultUnlocked) vaultDraft.clear() }
    val colors = LocalThoughtsDraftsColors.current
    val hapticTick = rememberHapticTick()
    val focusInteraction = remember { MutableInteractionSource() }
    val searchFocused by focusInteraction.collectIsFocusedAsState()
    val searchBorderColor by animateColorAsState(if (searchFocused) colors.mustard else colors.border, tween(MotionSpecs.SearchMillis), label = "search-border-color")
    val searchBorderWidth by animateDpAsState(if (searchFocused) 1.5.dp else 1.dp, tween(MotionSpecs.SearchMillis), label = "search-border-width")
    val searchFillColor by animateColorAsState(if (searchFocused) colors.paper else colors.surface, tween(MotionSpecs.SearchMillis), label = "search-fill-color")
    val notes by viewModel.notes.collectAsStateWithLifecycle()
    val archivedNotes by viewModel.archivedNotes.collectAsStateWithLifecycle()
    val tasks by viewModel.tasks.collectAsStateWithLifecycle()
    val projects by viewModel.projects.collectAsStateWithLifecycle()
    val archivedProjects by viewModel.archivedProjects.collectAsStateWithLifecycle()
    val notesStatus by viewModel.notesStatus.collectAsStateWithLifecycle()
    var diagnosticsNotesReady by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(notesStatus.loading) {
        if (!notesStatus.loading && !diagnosticsNotesReady) {
            diagnosticsNotesReady = true
            AppDiagnostics.recordColdStartStage("first_notes_list_ready")
        }
    }
    val density = LocalDensity.current
    val imeVisible = WindowInsets.ime.getBottom(density) > 0
    val tasksStatus by viewModel.tasksStatus.collectAsStateWithLifecycle()
    val projectsStatus by viewModel.projectsStatus.collectAsStateWithLifecycle()
    val vaultStatus by viewModel.vaultStatus.collectAsStateWithLifecycle()
    val vaultNotes by viewModel.vaultNotes.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val homeListState = rememberLazyListState()
    val homeGridState = rememberLazyGridState()
    var isScrollingDown by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    var activeTab by rememberSaveable { mutableStateOf(V3Tab.HOME) }
    val compactFab = activeTab == V3Tab.HOME && isScrollingDown
    val fabHeight by animateDpAsState(if (compactFab) 52.dp else 56.dp, tween(180), label = "compact-home-fab-height")
    val fabWidth by animateDpAsState(if (compactFab) 52.dp else 100.dp, tween(180), label = "compact-home-fab-width")
    val primaryFabInteraction = remember { MutableInteractionSource() }
    val primaryFabPressed by primaryFabInteraction.collectIsPressedAsState()
    val primaryFabScale by animateFloatAsState(if (primaryFabPressed) MotionSpecs.PressScale else 1f, if (primaryFabPressed) tween(MotionSpecs.PressMillis) else MotionSpecs.TactileSpring, label = "primary-fab-press")
    LaunchedEffect(primaryFabPressed, preferences.haptics) { if (primaryFabPressed && preferences.haptics) hapticTick() }
    var query by rememberSaveable { mutableStateOf("") }
    var searchRevealed by rememberSaveable { mutableStateOf(false) }
    var downwardSearchPullPx by remember { mutableFloatStateOf(0f) }
    var upwardSearchPullPx by remember { mutableFloatStateOf(0f) }
    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current
    var sortMenuExpanded by remember { mutableStateOf(false) }
    var calendarOpen by rememberSaveable { mutableStateOf(false) }
    var templatesOpen by rememberSaveable { mutableStateOf(false) }
    var filter by rememberSaveable { mutableStateOf("All") }
    var editorOpen by rememberSaveable { mutableStateOf(false) }
    val imeScreen = if (editorOpen) "Editor" else activeTab.name
    LaunchedEffect(imeVisible, imeScreen) { AppDiagnostics.recordImeState(imeScreen, imeVisible) }
    var editorNavigationInitialized by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(editorOpen) {
        if (editorNavigationInitialized) {
            if (editorOpen) AppDiagnostics.recordNav(activeTab.name, "Editor")
            else AppDiagnostics.recordNav("Editor", activeTab.name)
        } else editorNavigationInitialized = true
        if (editorOpen) AppDiagnostics.recordMemorySnapshot("editor_open")
    }
    var editorNoteId by rememberSaveable { mutableStateOf<String?>(null) }
    var editorSessionIsNew by rememberSaveable { mutableStateOf(true) }
    var editorSessionId by rememberSaveable { mutableStateOf(UUID.randomUUID().toString()) }
    var editorCategory by rememberSaveable { mutableStateOf("Note") }
    var editorInitialBody by rememberSaveable { mutableStateOf("") }
    var editorInitialProjectId by rememberSaveable { mutableStateOf<String?>(null) }
    var editorStartAudio by rememberSaveable { mutableStateOf(false) }
    var quickActionsExpanded by rememberSaveable { mutableStateOf(false) }
    var quickAddSignal by rememberSaveable { mutableIntStateOf(0) }
    var pendingNoteDelete by remember { mutableStateOf<NoteEntity?>(null) }
    var selectedNoteIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var batchColorOpen by remember { mutableStateOf(false) }
    var batchBackgroundKey by remember { mutableStateOf("WARM_IVORY") }
    var batchProjectOpen by remember { mutableStateOf(false) }
    var pendingBatchDelete by remember { mutableStateOf<List<NoteEntity>>(emptyList()) }
    val selectedNotes = remember(notes, archivedNotes, selectedNoteIds) { (notes + archivedNotes).distinctBy { it.id }.filter { it.id in selectedNoteIds } }
    var activeSnackbarJob by remember { mutableStateOf<Job?>(null) }
    var selectedProjectId by rememberSaveable { mutableStateOf<String?>(null) }
    var openVaultSection by rememberSaveable { mutableStateOf(false) }
    var restoreInProgress by remember { mutableStateOf(false) }
    var previousBackupMessage by remember { mutableStateOf(backupMessage) }
    LaunchedEffect(backupMessage) {
        if (backupMessage != null && backupMessage != previousBackupMessage) restoreInProgress = false
        previousBackupMessage = backupMessage
    }
    var month by rememberSaveable { mutableStateOf(YearMonth.now()) }
    val homeScrollPosition by remember(preferences.viewMode) {
        derivedStateOf {
            if (preferences.viewMode == "LIST") homeListState.firstVisibleItemIndex to homeListState.firstVisibleItemScrollOffset
            else homeGridState.firstVisibleItemIndex to homeGridState.firstVisibleItemScrollOffset
        }
    }
    val homeSearchConnection = remember(activeTab, searchFocused, query, density) {
        object : NestedScrollConnection {
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (activeTab == V3Tab.HOME && source == NestedScrollSource.UserInput &&
                    homeScrollPosition.first == 0 && homeScrollPosition.second == 0 && available.y > 0f
                ) {
                    downwardSearchPullPx += available.y
                    val threshold = with(density) { 32.dp.toPx() }
                    if (HomeSearchBehavior.shouldRevealOnPull(true, true, downwardSearchPullPx, threshold)) {
                        searchRevealed = true
                        downwardSearchPullPx = 0f
                    }
                }
                return Offset.Zero
            }

            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (available.y < 0f) {
                    downwardSearchPullPx = 0f
                    if (activeTab == V3Tab.HOME && source == NestedScrollSource.UserInput) {
                        upwardSearchPullPx += -available.y
                        if (HomeSearchBehavior.shouldCollapseOnUpwardDrag(
                                upwardSearchPullPx, searchFocused, query
                            )
                        ) {
                            searchRevealed = false
                            upwardSearchPullPx = 0f
                        }
                    }
                } else if (available.y > 0f) {
                    upwardSearchPullPx = 0f
                }
                return Offset.Zero
            }
        }
    }
    LaunchedEffect(preferences.viewMode) {
        var previousIndex = 0
        var previousOffset = 0
        snapshotFlow { homeScrollPosition }.collect { (index, offset) ->
            isScrollingDown = index > previousIndex || (index == previousIndex && offset > previousOffset)
            if (index == 0 && offset == 0) isScrollingDown = false
            previousIndex = index
            previousOffset = offset
        }
    }
    var lastDiagnosticsTab by rememberSaveable { mutableStateOf("HOME") }
    var calendarNavigationInitialized by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(calendarOpen) {
        if (calendarNavigationInitialized) {
            if (calendarOpen) AppDiagnostics.recordNav("Home", "CalendarDiary")
            else AppDiagnostics.recordNav("CalendarDiary", "Home")
        } else calendarNavigationInitialized = true
    }
    var vaultNavigationInitialized by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(openVaultSection) {
        if (vaultNavigationInitialized) {
            if (openVaultSection) AppDiagnostics.recordNav("Settings", "Vault")
            else AppDiagnostics.recordNav("Vault", "Settings")
        } else vaultNavigationInitialized = true
    }
    LaunchedEffect(activeTab) {
        val nextScreen = activeTab.name
        if (nextScreen != lastDiagnosticsTab) {
            AppDiagnostics.recordNav(lastDiagnosticsTab, nextScreen)
            AppDiagnostics.recordAnim(nextScreen, "tab_transition", MotionSpecs.PageMillis.toLong())
            lastDiagnosticsTab = nextScreen
        }
        if (activeTab != V3Tab.HOME) {
            focusManager.clearFocus(force = true)
            searchRevealed = false
            downwardSearchPullPx = 0f
            upwardSearchPullPx = 0f
        }
    }
    var lastHomeBackAt by remember { mutableStateOf(0L) }
    val activityContext = LocalContext.current
    androidx.activity.compose.BackHandler {
        when {
            editorOpen -> Unit
            batchColorOpen -> batchColorOpen = false
            batchProjectOpen -> batchProjectOpen = false
            templatesOpen -> templatesOpen = false
            quickActionsExpanded -> quickActionsExpanded = false
            sortMenuExpanded -> sortMenuExpanded = false
            selectedNoteIds.isNotEmpty() -> selectedNoteIds = emptySet()
            calendarOpen -> calendarOpen = false
            openVaultSection -> openVaultSection = false
            selectedProjectId != null -> selectedProjectId = null
            activeTab != V3Tab.HOME -> activeTab = V3Tab.HOME
            else -> {
                val now = System.currentTimeMillis()
                if (now - lastHomeBackAt <= 3_000L) (activityContext as? Activity)?.finish()
                else {
                    lastHomeBackAt = now
                    scope.launch { snackbarHostState.showSnackbar("Press back again to exit", withDismissAction = true, duration = SnackbarDuration.Short) }
                }
            }
        }
    }
    LaunchedEffect(activeTab) { if (activeTab != V3Tab.HOME) selectedNoteIds = emptySet() }

    LaunchedEffect(initialNoteId) {
        if (!initialNoteId.isNullOrBlank()) {
            val openedNote = runCatching { viewModel.observeNoteById(initialNoteId).first() }.getOrNull()
            editorNoteId = initialNoteId
            editorSessionIsNew = false
            editorSessionId = UUID.randomUUID().toString()
            editorCategory = openedNote?.category ?: "Note"
            editorOpen = true
            onInitialNoteConsumed()
        }
    }
    LaunchedEffect(query) {
        delay(150)
        AppDiagnostics.measureAction("Home", "search_execute") { viewModel.setSearchQuery(query) }
    }
    LaunchedEffect(query, searchFocused) {
        if (searchFocused && query.isNotBlank()) {
            delay(900)
            val term = query.trim()
            if (term.isNotBlank()) onPreferencesChange { it.copy(recentSearches = (listOf(term) + it.recentSearches).distinct().take(6)) }
        }
    }
    LaunchedEffect(preferences.ftsEnabled) { viewModel.setFtsEnabled(preferences.ftsEnabled) }

    val monthStart = remember(month) {
        month.atDay(1).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
    }
    val monthEnd = remember(month) {
        month.plusMonths(1).atDay(1).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
    }
    val currentMonth = remember { YearMonth.now() }
    val currentMonthStart = remember(currentMonth) { currentMonth.atDay(1).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli() }
    val currentMonthEnd = remember(currentMonth) { currentMonth.plusMonths(1).atDay(1).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli() }
    val currentTransactionsFlow = remember(currentMonthStart, currentMonthEnd) { viewModel.observeTransactions(currentMonthStart, currentMonthEnd) }
    val currentIncomeFlow = remember(currentMonthStart, currentMonthEnd) { viewModel.observeTransactionSum(currentMonthStart, currentMonthEnd, TransactionEntity.TYPE_INCOME) }
    val currentExpenseFlow = remember(currentMonthStart, currentMonthEnd) { viewModel.observeTransactionSum(currentMonthStart, currentMonthEnd, TransactionEntity.TYPE_EXPENSE) }
    val currentIncome by currentIncomeFlow.collectAsStateWithLifecycle(initialValue = 0L)
    val currentExpense by currentExpenseFlow.collectAsStateWithLifecycle(initialValue = 0L)
    val currentTransactions by currentTransactionsFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val transactionFlow = remember(monthStart, monthEnd) { viewModel.observeTransactions(monthStart, monthEnd) }
    val incomeFlow = remember(monthStart, monthEnd) { viewModel.observeTransactionSum(monthStart, monthEnd, TransactionEntity.TYPE_INCOME) }
    val expenseFlow = remember(monthStart, monthEnd) { viewModel.observeTransactionSum(monthStart, monthEnd, TransactionEntity.TYPE_EXPENSE) }
    val transactions by transactionFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val transactionsLoadedFlow = remember(transactionFlow) { transactionFlow.map { true } }
    val transactionsLoaded by transactionsLoadedFlow.collectAsStateWithLifecycle(initialValue = false)
    val incomeMinor by incomeFlow.collectAsStateWithLifecycle(initialValue = 0L)
    val expenseMinor by expenseFlow.collectAsStateWithLifecycle(initialValue = 0L)

    val editingNoteFlow = remember(editorNoteId) { editorNoteId?.let(viewModel::observeNoteById) }
    val editingNote = editingNoteFlow?.collectAsStateWithLifecycle(initialValue = null)?.value
    val voiceMemosFlow = remember(editorNoteId) { editorNoteId?.let(viewModel::observeVoiceMemos) }
    val voiceMemos = voiceMemosFlow?.collectAsStateWithLifecycle(initialValue = emptyList())?.value ?: emptyList()

    fun openNewNote(category: String = "Note", initialBody: String = "", startAudioPanel: Boolean = false, projectId: String? = null) {
        AppDiagnostics.measureAction("Editor", "create_note") {
            editorNoteId = null
            editorSessionIsNew = true
            editorSessionId = UUID.randomUUID().toString()
            editorCategory = category
            editorInitialBody = initialBody
            editorInitialProjectId = projectId
            editorStartAudio = startAudioPanel
            editorOpen = true
            quickActionsExpanded = false
        }
    }

    LaunchedEffect(initialWidgetAction) {
        when (initialWidgetAction) {
            "NOTE" -> openNewNote()
            "VOICE" -> openNewNote(startAudioPanel = true)
            "EXPENSE" -> { activeTab = V3Tab.TRANSACTION; quickAddSignal++ }
        }
        if (initialWidgetAction != null) onWidgetActionConsumed()
    }

    fun cancelPreviousUndo() {
        activeSnackbarJob?.cancel()
        snackbarHostState.currentSnackbarData?.dismiss()
        pendingNoteDelete?.let { viewModel.deleteNote(it.id) }
        pendingNoteDelete = null
    }

    fun showUndoSnackbar(onUndo: () -> Unit, onExpire: () -> Unit) {
        activeSnackbarJob = scope.launch {
            val result = withTimeoutOrNull(MotionSpecs.UndoSnackbarMillis) {
                snackbarHostState.showSnackbar(
                    message = "Deleted • Undo",
                    actionLabel = "Undo",
                    withDismissAction = true,
                    duration = SnackbarDuration.Indefinite
                )
            }
            if (result == SnackbarResult.ActionPerformed) onUndo() else onExpire()
            pendingNoteDelete = null
            activeSnackbarJob = null
        }
    }

    fun beginNoteDelete(note: NoteEntity) {
        activeTab = V3Tab.HOME
        filter = "All"
        cancelPreviousUndo()
        hapticTick()
        pendingNoteDelete = note
        showUndoSnackbar(onUndo = { }, onExpire = { viewModel.deleteNote(note.id) })
    }

    fun beginTransactionDelete(id: String) {
        hapticTick()
        scope.launch {
            val transaction = viewModel.getTransaction(id) ?: return@launch
            cancelPreviousUndo()
            viewModel.deleteTransactionAndWait(id)
            showUndoSnackbar(onUndo = { viewModel.saveTransaction(transaction) }, onExpire = { })
        }
    }

    if (batchColorOpen) {
        ModalBottomSheet(onDismissRequest = { batchColorOpen = false }, containerColor = colors.surface) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Background", color = colors.ink, fontWeight = FontWeight.Bold)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    NoteColorPalette.backgrounds.forEach { choice ->
                        val swatch = parseColorOr(choice.hex, colors.paper)
                        TextButton(onClick = { batchBackgroundKey = choice.key }, modifier = Modifier.heightIn(min = 48.dp)) {
                            Text(if (batchBackgroundKey == choice.key) "✓ " + choice.label else choice.label, color = colors.ink, modifier = Modifier.background(swatch, RoundedCornerShape(8.dp)).padding(7.dp))
                        }
                    }
                }
                Text("Text color", color = colors.ink, fontWeight = FontWeight.Bold)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    NoteColorPalette.textColors.forEach { choice ->
                        TextButton(onClick = { scope.launch { viewModel.saveNotesBatch(NoteBatchActions.color(selectedNotes, NoteColorPalette.encode(batchBackgroundKey, choice.key))); batchColorOpen = false; selectedNoteIds = emptySet() } }, modifier = Modifier.heightIn(min = 48.dp)) { Text(choice.label, color = colors.ink) }
                    }
                }
            }
        }
    }
    if (batchProjectOpen) {
        AlertDialog(onDismissRequest = { batchProjectOpen = false }, title = { Text("Move selected notes") }, text = { Column {
            TextButton(onClick = { scope.launch { viewModel.saveNotesBatch(NoteBatchActions.moveToProject(selectedNotes, null)); selectedNoteIds = emptySet(); batchProjectOpen = false } }) { Text("No project") }
            projects.forEach { project -> TextButton(onClick = { scope.launch { viewModel.saveNotesBatch(NoteBatchActions.moveToProject(selectedNotes, project.id)); selectedNoteIds = emptySet(); batchProjectOpen = false } }) { Text(project.name) } }
        } }, confirmButton = { TextButton(onClick = { batchProjectOpen = false }) { Text("Close") } })
    }

    if (editorOpen) {
            NoteReaderEditorScreen(
                note = editingNote,
                isNewNoteSession = editorSessionIsNew,
                sessionId = editorSessionId,
                historyOwner = viewModel,
                category = editorCategory,
                projects = projects,
                attachments = voiceMemos,
                vaultUnlocked = vaultUnlocked,
                onSave = { note ->
                    viewModel.saveNoteAndWait(note)
                    editorNoteId = note.id
                },
                onDelete = ::beginNoteDelete,
                onAttach = { id, path -> viewModel.saveVoiceMemoAndWait(id, path) },
                onDeleteAttachment = { viewModel.deleteVoiceMemo(it) },
                onVaultSave = viewModel::saveVaultNote,
                onDeletePermanently = viewModel::deleteNoteAndWait,
                onVaultUnlock = onVaultUnlock,
                initialBody = editorInitialBody,
                initialProjectId = editorInitialProjectId,
                startAudioPanel = editorStartAudio,
                onBack = { viewModel.clearEditorHistory(editorSessionId); editorOpen = false; editorNoteId = null; editorSessionId = UUID.randomUUID().toString() },
                onTagClick = { tag ->
                    query = tag
                    searchRevealed = true
                    filter = "All"
                    viewModel.clearEditorHistory(editorSessionId)
                    editorOpen = false
                    editorNoteId = null
                    editorSessionId = UUID.randomUUID().toString()
                }
            )
            return
        }

    val categories = remember(notes) { notes.map { it.category }.distinct().sorted() }
    val homeFilters = remember(categories) { listOf("All", "Pinned", "Archived") + categories + "Transactions" }
    val pendingDeleteId = pendingNoteDelete?.id
    val pendingBatchDeleteIds = remember(pendingBatchDelete) { pendingBatchDelete.mapTo(hashSetOf()) { it.id } }
    val filteredNotes = remember(notes, archivedNotes, filter, query, pendingDeleteId, pendingBatchDeleteIds) {
        val base = if (filter == "Archived") archivedNotes else notes
        // NotesViewModel already applies the Room FTS4 / LIKE query. Do not
        // post-filter its results with substring matching (breaks token and #tag search).
        NoteBatchActions.excludePendingDeletes(base, pendingDeleteId, pendingBatchDeleteIds).filter { note ->
            filter == "All" || filter == "Archived" || (filter == "Pinned" && note.pinned) || note.category == filter
        }
    }
    val sortedFilteredNotes = remember(filteredNotes, preferences.sortMode) {
        when (preferences.sortMode) {
            "CREATED" -> filteredNotes.sortedByDescending { it.createdAt }
            "TITLE" -> filteredNotes.sortedBy { NotePresentation.homeCardTitle(it.title, it.body).lowercase() }
            "COLOR" -> filteredNotes.sortedBy { it.paperColorKey }
            else -> filteredNotes.sortedByDescending { it.updatedAt }
        }
    }
    val filteredTasks = remember(tasks, filter) {
        val today = DateFormat.getDateInstance().format(Date())
        tasks.filter { task ->
            filter == "All" ||
                (filter == "Today" && task.dueAt?.let { DateFormat.getDateInstance().format(Date(it)) == today } == true) ||
                (filter == "Urgent" && !task.completed && task.priority <= 0) ||
                (filter == "Work" && task.category.equals("Work", true)) ||
                (filter == "Done" && task.completed)
        }
    }
    val projectNotes = remember(notes, selectedProjectId, pendingDeleteId, pendingBatchDeleteIds) {
        NoteBatchActions.excludePendingDeletes(notes, pendingDeleteId, pendingBatchDeleteIds)
            .filter { selectedProjectId == null || it.projectId == selectedProjectId }
    }
    val recentNotes = remember(notes, pendingDeleteId, pendingBatchDeleteIds) {
        NoteBatchActions.excludePendingDeletes(notes, pendingDeleteId, pendingBatchDeleteIds)
            .sortedByDescending { it.updatedAt }.take(8)
    }
    LaunchedEffect(notes.size, archivedNotes.size, vaultNotes.size, tasks.size, projects.size, transactions.size, query, activeTab, editorOpen) {
        if (query.isBlank() && !editorOpen) {
            delay(MotionSpecs.PageMillis.toLong())
            withContext(Dispatchers.IO) { AppDiagnostics.recordDatabaseCounts(notes.size, archivedNotes.size, vaultNotes.size, tasks.size, projects.size, transactions.size) }
        }
    }
    val showSearchBar = activeTab == V3Tab.HOME && selectedNoteIds.isEmpty() &&
        HomeSearchBehavior.isVisible(searchRevealed, searchFocused, query)

    Box(Modifier.fillMaxSize().nestedScroll(homeSearchConnection)) {
        Scaffold(
            containerColor = colors.canvas,
            snackbarHost = { SnackbarHost(snackbarHostState) { data -> V3UndoSnackbar(data, hapticTick) } },
            bottomBar = { V3BottomNavigation(activeTab, preferences.haptics) {
                AppDiagnostics.recordTap("Navigation", "${it.name.lowercase()}_tab")
                activeTab = it
                filter = "All"
                quickActionsExpanded = false
            } },
            floatingActionButton = {
                if (activeTab == V3Tab.HOME || activeTab == V3Tab.TRANSACTION) {
                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        if (activeTab == V3Tab.HOME) {
                            AnimatedVisibility(
                                visible = quickActionsExpanded,
                                enter = fadeIn(tween(160)) + androidx.compose.animation.slideInVertically(tween(160)) { it / 3 } + scaleIn(tween(160), initialScale = .85f),
                                exit = fadeOut(tween(120)) + androidx.compose.animation.slideOutVertically(tween(120)) { it / 3 } + scaleOut(tween(120), targetScale = .85f)
                            ) { QuickActionPill("Audio", Icons.Outlined.Mic) { openNewNote("Note", startAudioPanel = true) } }
                            AnimatedVisibility(
                                visible = quickActionsExpanded,
                                enter = fadeIn(tween(160, delayMillis = MotionSpecs.StaggerStepMillis.toInt())) + androidx.compose.animation.slideInVertically(tween(160, delayMillis = MotionSpecs.StaggerStepMillis.toInt())) { it / 3 } + scaleIn(tween(160, delayMillis = MotionSpecs.StaggerStepMillis.toInt()), initialScale = .85f),
                                exit = fadeOut(tween(120)) + androidx.compose.animation.slideOutVertically(tween(120)) { it / 3 } + scaleOut(tween(120), targetScale = .85f)
                            ) { QuickActionPill("List", Icons.Outlined.CheckBox) { openNewNote("Note", initialBody = "- [ ] ") } }
                            val moreRotation by animateFloatAsState(if (quickActionsExpanded) 90f else 0f, MotionSpecs.TactileSpring, label = "fab-more-rotate")
                            Box(
                                Modifier.size(48.dp).background(colors.surface, CircleShape)
                                    .border(1.dp, colors.border, CircleShape)
                                    .paperPress(hapticsEnabled = preferences.haptics, onClick = { quickActionsExpanded = !quickActionsExpanded }),
                                contentAlignment = Alignment.Center
                            ) {
                                Crossfade(targetState = quickActionsExpanded, animationSpec = tween(MotionSpecs.MenuMillis), label = "fab-more-icon") { expanded ->
                                    Icon(if (expanded) Icons.Rounded.Close else Icons.Rounded.MoreHoriz, contentDescription = if (expanded) "Close quick actions" else "More quick actions", tint = colors.ink, modifier = Modifier.graphicsLayer { rotationZ = moreRotation })
                                }
                            }
                        }
                        Box(
                            Modifier.size(fabWidth, fabHeight)
                                .graphicsLayer { scaleX = primaryFabScale; scaleY = primaryFabScale }
                                .background(colors.coral, RoundedCornerShape(50))
                                .combinedClickable(
                                    interactionSource = primaryFabInteraction,
                                    indication = null,
                                    onClick = {
                                        AppDiagnostics.recordTap(if (activeTab == V3Tab.TRANSACTION) "Transactions" else "Home", if (activeTab == V3Tab.TRANSACTION) "add_transaction" else "create_note")
                                        if (activeTab == V3Tab.TRANSACTION) quickAddSignal++ else openNewNote()
                                    },
                                    onLongClick = { if (activeTab == V3Tab.HOME) templatesOpen = true }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                Icon(Icons.Rounded.Add, contentDescription = if (activeTab == V3Tab.TRANSACTION) "Add transaction" else "Create note", tint = Color(0xFF5E281E), modifier = Modifier.size(28.dp))
                                AnimatedVisibility(visible = !compactFab, enter = fadeIn(tween(120)) + scaleIn(tween(120), initialScale = .8f), exit = fadeOut(tween(100)) + scaleOut(tween(100), targetScale = .8f)) {
                                    Text(if (activeTab == V3Tab.TRANSACTION) "Add" else "New", color = Color(0xFF5E281E), fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        ) { padding ->
            Box(Modifier.fillMaxSize()) {
            AnimatedVisibility(
                visible = quickActionsExpanded && activeTab == V3Tab.HOME,
                modifier = Modifier.fillMaxSize().zIndex(2f),
                enter = fadeIn(tween(150)),
                exit = fadeOut(tween(130))
            ) {
                Box(Modifier.fillMaxSize().background(if (colors.isAmoled) Color.Black.copy(alpha = .55f) else colors.ink.copy(alpha = .24f)).clickable { quickActionsExpanded = false })
            }
            Column(
                Modifier.fillMaxSize().padding(padding)
                    .padding(top = 0.dp, start = 12.dp, end = 12.dp, bottom = 6.dp)
            ) {
                PaperZineHeader(Modifier.fillMaxWidth())
                Spacer(Modifier.height(7.dp))
                AnimatedContent(targetState = selectedNoteIds.isNotEmpty() && activeTab == V3Tab.HOME, label = "home-selection-actions") { selecting ->
                    if (selecting) {
                        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            IconButton(onClick = { selectedNoteIds = emptySet() }, modifier = Modifier.size(48.dp)) { Icon(Icons.Rounded.Close, "Close selection", tint = colors.ink) }
                            Text("${selectedNoteIds.size} selected", Modifier.weight(1f), color = colors.ink, fontWeight = FontWeight.SemiBold)
                            IconButton(onClick = { scope.launch { viewModel.saveNotesBatch(selectedNotes.map { it.copy(pinned = true, updatedAt = System.currentTimeMillis()) }); selectedNoteIds = emptySet() } }, enabled = selectedNotes.isNotEmpty(), modifier = Modifier.size(48.dp)) { Icon(Icons.Outlined.PushPin, "Pin selected", tint = colors.ink) }
                            if (selectedNotes.isNotEmpty() && selectedNotes.all { it.archived }) {
                                IconButton(onClick = { scope.launch { viewModel.saveNotesBatch(selectedNotes.map { it.copy(archived = false, updatedAt = System.currentTimeMillis()) }); selectedNoteIds = emptySet() } }, modifier = Modifier.size(48.dp)) {
                                    Icon(Icons.Outlined.Archive, "Unarchive selected", tint = colors.ink)
                                }
                            }
                            IconButton(onClick = { batchBackgroundKey = NoteColorPalette.decode(selectedNotes.firstOrNull()?.paperColorKey).backgroundKey; batchColorOpen = true }, enabled = selectedNotes.isNotEmpty(), modifier = Modifier.size(48.dp)) { Icon(Icons.Outlined.Palette, "Color selected", tint = colors.ink) }
                            IconButton(onClick = { batchProjectOpen = true }, enabled = selectedNotes.isNotEmpty(), modifier = Modifier.size(48.dp)) { Icon(Icons.Outlined.Folder, "Move to project", tint = colors.ink) }
                            IconButton(onClick = {
                                val snapshot = selectedNotes
                                scope.launch {
                                    viewModel.saveNotesBatch(NoteBatchActions.archive(snapshot))
                                    val result = withTimeoutOrNull(5_000) { snackbarHostState.showSnackbar("Archived ${snapshot.size} notes", "Undo", true, SnackbarDuration.Indefinite) }
                                    if (result == SnackbarResult.ActionPerformed) viewModel.saveNotesBatch(snapshot)
                                }
                                selectedNoteIds = emptySet()
                            }, enabled = selectedNotes.isNotEmpty(), modifier = Modifier.size(48.dp)) { Icon(Icons.Outlined.Archive, "Archive selected", tint = colors.ink) }
                            IconButton(onClick = {
                                val snapshot = selectedNotes
                                pendingBatchDelete = snapshot
                                selectedNoteIds = emptySet()
                                scope.launch {
                                    val result = withTimeoutOrNull(5_000) { snackbarHostState.showSnackbar("Deleted ${snapshot.size} notes", "Undo", true, SnackbarDuration.Indefinite) }
                                    if (result != SnackbarResult.ActionPerformed) snapshot.forEach { viewModel.deleteNoteAndWait(it.id) }
                                    pendingBatchDelete = emptyList()
                                }
                            }, enabled = selectedNotes.isNotEmpty(), modifier = Modifier.size(48.dp)) { Icon(Icons.Outlined.Delete, "Delete selected", tint = colors.coral) }
                        }
                    }
                }
                AnimatedVisibility(
                    visible = showSearchBar,
                    enter = expandVertically(tween(180)) + fadeIn(tween(160)),
                    exit = shrinkVertically(tween(140)) + fadeOut(tween(120))
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            Modifier.fillMaxWidth().height(48.dp)
                                .background(searchFillColor, RoundedCornerShape(10.dp))
                                .border(searchBorderWidth, searchBorderColor, RoundedCornerShape(10.dp))
                                .padding(horizontal = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            BasicTextField(
                                value = query,
                                onValueChange = { query = it },
                                modifier = Modifier.weight(1f).padding(start = 6.dp),
                                interactionSource = focusInteraction,
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.ink),
                                decorationBox = { inner -> Box { if (query.isEmpty()) Text("Search notes...", color = colors.mutedInk); inner() } }
                            )
                            IconButton(
                                onClick = {
                                    query = ""
                                    searchRevealed = false
                                    focusManager.clearFocus()
                                },
                                modifier = Modifier.size(48.dp)
                            ) { Icon(Icons.Rounded.Close, contentDescription = "Clear and collapse search", tint = colors.ink) }
                        }
                        if (searchFocused && query.isBlank() && preferences.recentSearches.isNotEmpty()) {
                            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                preferences.recentSearches.take(6).forEach { recent ->
                                    AssistChip(onClick = { query = recent }, label = { Text(recent, maxLines = 1, overflow = TextOverflow.Ellipsis) }, modifier = Modifier.heightIn(min = 48.dp))
                                }
                                TextButton(onClick = { onPreferencesChange { it.copy(recentSearches = emptyList()) } }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Clear", color = colors.mutedInk) }
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                    }
                }
                AnimatedContent(
                    targetState = activeTab,
                    transitionSpec = {
                        (fadeIn(tween(MotionSpecs.PageMillis)) + slideInHorizontally(tween(MotionSpecs.PageMillis)) { it / MotionSpecs.PageOffsetDivisor }) togetherWith
                            (fadeOut(tween(MotionSpecs.PageMillis)) + slideOutHorizontally(tween(MotionSpecs.PageMillis)) { -it / MotionSpecs.PageOffsetDivisor })
                    },
                    label = "v3-tab-content"
                ) { tab ->
                    when (tab) {
                        V3Tab.HOME -> Column(Modifier.fillMaxSize()) {
                            if (currentTransactions.isNotEmpty()) {
                                LedgerStrip(currentMonth, currentIncome ?: 0L, currentExpense ?: 0L, preferences.currencySymbol) { activeTab = V3Tab.TRANSACTION }
                            }
                            if (selectedNoteIds.isEmpty()) {
                            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                homeFilters.forEach { item -> V3FilterChip(item, filter == item) { AppDiagnostics.recordTap("Home", "filter_${item.lowercase()}"); if (item == "Transactions") { activeTab = V3Tab.TRANSACTION } else filter = item } }
                            }
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = { AppDiagnostics.recordTap("Home", "open_calendar"); calendarOpen = true }, modifier = Modifier.size(48.dp)) { Icon(Icons.Outlined.CalendarMonth, contentDescription = "Calendar diary", tint = colors.ink) }
                                Spacer(Modifier.weight(1f))
                                TextButton(onClick = { AppDiagnostics.recordTap("Home", "view_grid"); onPreferencesChange { it.copy(viewMode = "GRID") } }, modifier = Modifier.heightIn(min = 48.dp)) { Text(if (preferences.viewMode == "GRID") "✓ Grid" else "Grid", color = colors.ink) }
                                TextButton(onClick = { AppDiagnostics.recordTap("Home", "view_list"); onPreferencesChange { it.copy(viewMode = "LIST") } }, modifier = Modifier.heightIn(min = 48.dp)) { Text(if (preferences.viewMode == "LIST") "✓ List" else "List", color = colors.ink) }
                                Box {
                                    TextButton(onClick = { AppDiagnostics.recordTap("Home", "open_sort"); sortMenuExpanded = true }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Sort: " + when (preferences.sortMode) { "CREATED" -> "Created"; "TITLE" -> "Title"; "COLOR" -> "Color"; else -> "Updated" }, color = colors.ink) }
                                    DropdownMenu(expanded = sortMenuExpanded, onDismissRequest = { sortMenuExpanded = false }) {
                                        listOf("UPDATED" to "Updated", "CREATED" to "Created", "TITLE" to "Title", "COLOR" to "Color").forEach { (key, label) ->
                                            DropdownMenuItem(text = { Text(label) }, onClick = { AppDiagnostics.recordTap("Home", "sort_${key.lowercase()}"); onPreferencesChange { it.copy(sortMode = key) }; sortMenuExpanded = false })
                                        }
                                    }
                                }
                            }
                            }
                            Spacer(Modifier.height(4.dp))
                            BatchBStatus(notesStatus)
                            HomeNotes(
                                notes = sortedFilteredNotes,
                                viewMode = preferences.viewMode,
                                layoutDensity = preferences.layoutDensity,
                                cardTilt = preferences.cardTilt,
                                hidePreviews = preferences.hidePreviews,
                                query = query,
                                listState = homeListState,
                                gridState = homeGridState,
                                onCreate = { openNewNote() },
                                selectedIds = selectedNoteIds,
                                onToggleSelection = { id -> selectedNoteIds = if (id in selectedNoteIds) selectedNoteIds - id else selectedNoteIds + id },
                                onLongPress = { id -> hapticTick(); selectedNoteIds = selectedNoteIds + id },
                                onSwipeAction = { note, action ->
                                    if (action == "DELETE") { AppDiagnostics.recordTap("Home", "delete_note"); beginNoteDelete(note) }
                                    else if (action == "ARCHIVE") { AppDiagnostics.recordTap("Home", "archive_note"); scope.launch { viewModel.saveNotesBatch(listOf(note.copy(archived = true, updatedAt = System.currentTimeMillis()))); val result = withTimeoutOrNull(5_000) { snackbarHostState.showSnackbar("Note archived", "Undo", true, SnackbarDuration.Indefinite) }; if (result == SnackbarResult.ActionPerformed) viewModel.saveNotesBatch(listOf(note)) } }
                                    else { AppDiagnostics.recordTap("Home", "pin_note"); viewModel.updateNoteFlags(note.id, !note.pinned, note.archived) }
                                },
                                onOpen = { note ->
                                    if (!NoteBatchActions.isPendingDelete(note.id, pendingDeleteId, pendingBatchDeleteIds)) {
                                        editorNoteId = note.id
                                        editorSessionIsNew = false
                                        editorSessionId = UUID.randomUUID().toString()
                                        editorCategory = note.category
                                        editorOpen = true
                                    }
                                },
                                notesLoading = notesStatus.loading
                            )
                            if (calendarOpen) {
                                CalendarDiaryView(
                                    notes = notes,
                                    transactions = transactions,
                                    month = month,
                                    onMonthChange = { month = it },
                                    currencySymbol = preferences.currencySymbol,
                                    onOpenNote = { note ->
                                        if (!NoteBatchActions.isPendingDelete(note.id, pendingDeleteId, pendingBatchDeleteIds)) {
                                            editorNoteId = note.id
                                            editorSessionIsNew = false
                                            editorSessionId = UUID.randomUUID().toString()
                                            editorCategory = note.category
                                            editorOpen = true
                                        }
                                    },
                                    onDismiss = { calendarOpen = false },
                                    loading = notesStatus.loading
                                )
                            }
                        }
                        V3Tab.TODO -> Column(Modifier.fillMaxSize()) {
                            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                listOf("All", "Today", "Urgent", "Work", "Done").forEach { item -> V3FilterChip(item, filter == item) { AppDiagnostics.recordTap("Todos", "filter_${item.lowercase()}"); filter = item } }
                            }
                            Spacer(Modifier.height(7.dp))
                            BatchBTodoContent(
                                tasks = filteredTasks,
                                status = tasksStatus,
                                onToggle = { task, checked ->
                                    AppDiagnostics.recordTap("Todos", "toggle_checklist")
                                    AppDiagnostics.measureAction("Todos", "toggle_checklist") { viewModel.setTaskCompleted(task.id, checked) }
                                },
                                onSave = { viewModel.saveTask(it) },
                                onDelete = { viewModel.deleteTask(it) }
                            )
                        }
                        V3Tab.TRANSACTION -> TransactionContent(
                            transactions = transactions,
                            month = month,
                            incomeMinor = incomeMinor ?: 0L,
                            expenseMinor = expenseMinor ?: 0L,
                            currencySymbol = preferences.currencySymbol,
                            onMonthChange = { month = it },
                            onSave = {
                                AppDiagnostics.recordTap("Transactions", "save_transaction")
                                AppDiagnostics.measureAction("Transactions", "save_transaction") { viewModel.saveTransaction(it) }
                            },
                            onDelete = ::beginTransactionDelete,
                            quickAddSignal = quickAddSignal,
                            onQuickAddConsumed = { quickAddSignal = 0 },
                            isLoading = !transactionsLoaded
                        )
                        V3Tab.PROJECT -> Column(Modifier.fillMaxSize()) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Spacer(Modifier.weight(1f))
                                IconButton(onClick = { AppDiagnostics.recordTap("Projects", "open_calendar"); activeTab = V3Tab.HOME; calendarOpen = true }, modifier = Modifier.size(48.dp)) { Icon(Icons.Outlined.CalendarMonth, "Calendar diary", tint = colors.ink) }
                            }
                            BatchBProjectContent(
                            projects = projects,
                            archivedProjects = archivedProjects,
                            recent = recentNotes,
                            projectNotes = projectNotes,
                            selectedProjectId = selectedProjectId,
                            observeActiveNoteCount = viewModel::observeActiveNoteCount,
                            status = projectsStatus,
                            onCreate = {
                                AppDiagnostics.recordTap("Projects", "add_project")
                                AppDiagnostics.measureAction("Projects", "add_project") { viewModel.createProject(it) }
                            },
                            onRename = { id, name -> AppDiagnostics.measureAction("Projects", "rename_project") { viewModel.renameProject(id, name) } },
                            onArchive = { AppDiagnostics.recordTap("Projects", "archive_project"); AppDiagnostics.measureAction("Projects", "archive_project") { viewModel.archiveProject(it) } },
                            onUnarchive = { AppDiagnostics.recordTap("Projects", "unarchive_project"); AppDiagnostics.measureAction("Projects", "unarchive_project") { viewModel.unarchiveProject(it) } },
                            onDelete = { AppDiagnostics.recordTap("Projects", "delete_project"); AppDiagnostics.measureAction("Projects", "delete_project") { viewModel.deleteProject(it) } },
                            onSelectProject = { AppDiagnostics.recordTap("Projects", "open_project"); selectedProjectId = it },
                            onClearProject = { AppDiagnostics.recordTap("Projects", "close_project"); selectedProjectId = null },
                            onOpen = { note ->
                                if (!NoteBatchActions.isPendingDelete(note.id, pendingDeleteId, pendingBatchDeleteIds)) {
                                    editorNoteId = note.id
                                    editorSessionIsNew = false
                                    editorSessionId = UUID.randomUUID().toString()
                                    editorCategory = note.category
                                    editorOpen = true
                                }
                            },
                            onOpenVault = { activeTab = V3Tab.SETTINGS; openVaultSection = true },
                            vaultNoteCount = vaultNotes.size,
                            vaultUnlocked = vaultUnlocked,
                            hidePreviews = preferences.hidePreviews,
                            onCreateNote = { openNewNote(projectId = selectedProjectId) }
                        )
                        }
                        V3Tab.SETTINGS -> V3SettingsContent(
                            preferences = preferences,
                            onChange = onPreferencesChange,
                            onOpenArchived = { activeTab = V3Tab.HOME; filter = "Archived" },
                            vaultUnlocked = vaultUnlocked,
                            vaultMessage = vaultMessage,
                            onVaultUnlock = onVaultUnlock,
                            onOpenVault = { AppDiagnostics.recordTap("Vault", "open"); activeTab = V3Tab.SETTINGS; openVaultSection = true },
                            onVaultLock = viewModel::lockVault,
                            vaultNotes = vaultNotes,
                            vaultLoading = vaultStatus.loading,
                            onVaultSave = viewModel::saveVaultNote,
                            onVaultDelete = viewModel::deleteVaultNote,
                            openVaultSection = openVaultSection,
                            onCloseVault = { openVaultSection = false },
                            backupMessage = backupMessage,
                            restoreInProgress = restoreInProgress,
                            onBackupExport = { format, passphrase ->
                                AppDiagnostics.recordTap("Backup", "export_${format.name.lowercase()}")
                                AppDiagnostics.measureAction("Backup", "export_${format.name.lowercase()}") { onBackupExport(format, passphrase) }
                            },
                            onBackupImport = { format, passphrase ->
                                AppDiagnostics.recordTap("Backup", "restore_${format.name.lowercase()}")
                                AppDiagnostics.measureAction("Backup", "restore_${format.name.lowercase()}") { onBackupImport(format, passphrase) }
                            }
                        )
                    }
                }
            }
            if (templatesOpen) {
                ModalBottomSheet(onDismissRequest = { templatesOpen = false }, containerColor = colors.surface) {
                    Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("New note template", color = colors.ink, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        TextButton(onClick = { templatesOpen = false; openNewNote() }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Blank Note", color = colors.ink) }
                        TextButton(onClick = { templatesOpen = false; openNewNote(initialBody = "- [ ] ") }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Shopping List", color = colors.ink) }
                        TextButton(onClick = {
                            val today = DateFormat.getDateInstance(DateFormat.FULL).format(Date())
                            templatesOpen = false
                            openNewNote(initialBody = "# " + today + "\n\n## Today\n\n## Notes\n")
                        }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Daily Diary", color = colors.ink) }
                        TextButton(onClick = {
                            val today = DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date())
                            templatesOpen = false
                            openNewNote(initialBody = "Date: " + today + "\n\n## Topics\n\n## Action Items\n- [ ] ")
                        }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Meeting Notes", color = colors.ink) }
                        Spacer(Modifier.height(12.dp))
                    }
                }
            }
            restorePreview?.let { preview ->
                AlertDialog(
                    onDismissRequest = onDismissRestore,
                    title = { Text("Review backup restore") },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text("Notes — Incoming: ${preview.incomingNotes} · Conflicts: ${preview.noteConflicts} · New: ${preview.newNotes}")
                            Text("Tasks — Incoming: ${preview.incomingTasks} · Conflicts: ${preview.taskConflicts} · New: ${preview.newTasks}")
                            Text("Projects — Incoming: ${preview.incomingProjects} · Conflicts: ${preview.projectConflicts} · New: ${preview.newProjects}")
                            Text("Transactions — Incoming: ${preview.incomingTransactions} · Conflicts: ${preview.transactionConflicts} · New: ${preview.newTransactions}")
                            Text("Vault notes and ciphertext are excluded.")
                            if (restoreInProgress) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                                Text("Restoring backup…")
                            }
                        }
                    },
                    confirmButton = { TextButton(enabled = !restoreInProgress, onClick = { restoreInProgress = true; onConfirmRestore() }) { Text(if (restoreInProgress) "Restoring…" else "Apply restore") } },
                    dismissButton = { TextButton(onClick = onDismissRestore) { Text("Cancel") } }
                )
            }
            }
        }

    }
}

@Composable
private fun V3BottomNavigation(selected: V3Tab, haptics: Boolean, onSelect: (V3Tab) -> Unit) {
    val colors = LocalThoughtsDraftsColors.current
    Column(Modifier.fillMaxWidth().background(if (colors.isAmoled) colors.canvas else PaperPalette.RaisedSurface).navigationBarsPadding()) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(colors.border))
        BoxWithConstraints(Modifier.fillMaxWidth().height(64.dp)) {
            val slotWidth = maxWidth / 5f
            val indicatorOffset by animateDpAsState(
                targetValue = slotWidth * selected.ordinal.toFloat(),
                animationSpec = MotionSpecs.SlideSpring,
                label = "nav-pill-slide"
            )
            Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                V3Tab.entries.forEach { tab ->
                    val active = tab == selected
                    Column(
                        Modifier.weight(1f).fillMaxHeight()
                            .paperPress(hapticsEnabled = haptics, onClick = { onSelect(tab) })
                            .padding(top = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Crossfade(targetState = active, animationSpec = tween(MotionSpecs.ChipMillis), label = "nav-icon-morph") { selectedIcon ->
                            val icon = when (tab) {
                                V3Tab.HOME -> if (selectedIcon) Icons.Filled.Home else Icons.Outlined.Home
                                V3Tab.TODO -> if (selectedIcon) Icons.Filled.CheckBox else Icons.Outlined.CheckBox
                                V3Tab.TRANSACTION -> if (selectedIcon) Icons.Filled.AccountBalanceWallet else Icons.Outlined.AccountBalanceWallet
                                V3Tab.PROJECT -> if (selectedIcon) Icons.Filled.Folder else Icons.Outlined.Folder
                                V3Tab.SETTINGS -> if (selectedIcon) Icons.Filled.Settings else Icons.Outlined.Settings
                            }
                            Icon(icon, contentDescription = tab.label, tint = if (selectedIcon) colors.ink else colors.mutedInk, modifier = Modifier.size(24.dp).navSelectionScale(active))
                        }
                        Text(tab.label, color = if (active) colors.ink else colors.mutedInk, fontSize = 11.sp, fontWeight = if (active) FontWeight.Bold else FontWeight.Normal, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            Box(
                Modifier.offset(x = indicatorOffset + (slotWidth - 32.dp) / 2f)
                    .padding(top = 5.dp).width(32.dp).height(3.dp)
                    .background(colors.ink, CircleShape)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeNotes(
    notes: List<NoteEntity>,
    viewMode: String,
    layoutDensity: String,
    cardTilt: Boolean,
    hidePreviews: Boolean,
    query: String,
    listState: androidx.compose.foundation.lazy.LazyListState,
    gridState: androidx.compose.foundation.lazy.grid.LazyGridState,
    onCreate: () -> Unit,
    selectedIds: Set<String>,
    onToggleSelection: (String) -> Unit,
    onLongPress: (String) -> Unit,
    onSwipeAction: (NoteEntity, String) -> Unit,
    onOpen: (NoteEntity) -> Unit,
    notesLoading: Boolean = false
) {
    val colors = LocalThoughtsDraftsColors.current
    SideEffect { AppDiagnostics.recordRecompose("HomeNotes") }
    val spacing = if (layoutDensity == "COMPACT") 6.dp else 10.dp
    val swipeScope = rememberCoroutineScope()
    Box(Modifier.fillMaxSize()) {
    AnimatedContent(
        targetState = viewMode,
        transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
        label = "home-view-mode"
    ) { targetMode ->
        if (targetMode == "LIST") {
            LazyColumn(state = listState, modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(spacing), contentPadding = PaddingValues(bottom = 90.dp)) {
                items(notes, key = { it.id }, contentType = { "note-card" }) { note ->
                    val selected = note.id in selectedIds
                    val openCard: (NoteEntity) -> Unit = remember(note.id, selectedIds, onToggleSelection, onOpen) {
                        { item -> if (selectedIds.isNotEmpty()) onToggleSelection(item.id) else onOpen(item) }
                    }
                    val longPressCard: () -> Unit = remember(note.id, onLongPress) { { onLongPress(note.id) } }
                    val dismiss = rememberSwipeToDismissBoxState(positionalThreshold = { distance -> distance * .76f })
                    SwipeToDismissBox(state = dismiss, modifier = Modifier.fillMaxWidth(), enableDismissFromStartToEnd = true, enableDismissFromEndToStart = true, gesturesEnabled = selectedIds.isEmpty(),
                        backgroundContent = { Row(Modifier.fillMaxSize().background(if (note.pinned) colors.mustard else colors.teal, RoundedCornerShape(8.dp)).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) { Icon(if (note.pinned) Icons.Outlined.Archive else Icons.Outlined.PushPin, null, tint = colors.ink); Text(if (note.pinned) "Archive" else "Pin", Modifier.padding(start = 7.dp), color = colors.ink, fontWeight = FontWeight.SemiBold) } },
                        onDismiss = { direction -> swipeScope.launch { if (direction == SwipeToDismissBoxValue.StartToEnd) onSwipeAction(note, if (note.pinned) "ARCHIVE" else "PIN") else onSwipeAction(note, "DELETE"); dismiss.reset() } }) {
                        NoteCardV3(note, true, cardTilt, layoutDensity, hidePreviews, query, openCard, Modifier.animateItem(), selected, longPressCard)
                    }
                }
            }
        } else {
            LazyVerticalGrid(
                state = gridState,
                columns = GridCells.Fixed(2),
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(spacing),
                verticalArrangement = Arrangement.spacedBy(spacing),
                contentPadding = PaddingValues(bottom = 90.dp)
            ) {
                gridItems(notes, key = { it.id }, contentType = { "note-card" }) { note ->
                    val selected = note.id in selectedIds
                    val openCard: (NoteEntity) -> Unit = remember(note.id, selectedIds, onToggleSelection, onOpen) {
                        { item -> if (selectedIds.isNotEmpty()) onToggleSelection(item.id) else onOpen(item) }
                    }
                    val longPressCard: () -> Unit = remember(note.id, onLongPress) { { onLongPress(note.id) } }
                    NoteCardV3(note, false, cardTilt, layoutDensity, hidePreviews, query, openCard, Modifier.animateItem(), selected, longPressCard)
                }
            }
        }
    }
    if (notes.isEmpty() && notesLoading) {
        SkeletonRows(count = 3, modifier = Modifier.fillMaxSize().padding(16.dp))
    } else if (notes.isEmpty() && !notesLoading) {
        val infinite = rememberInfiniteTransition(label = "empty-state-breathe")
        val floatY by infinite.animateFloat(
            initialValue = -4f, targetValue = 4f,
            animationSpec = infiniteRepeatable(tween(1600, easing = FastOutSlowInEasing), repeatMode = RepeatMode.Reverse),
            label = "empty-icon-float"
        )
        val ctaScale by infinite.animateFloat(
            initialValue = 1f, targetValue = 1.04f,
            animationSpec = infiniteRepeatable(tween(1600, easing = FastOutSlowInEasing), repeatMode = RepeatMode.Reverse),
            label = "empty-cta-breathe"
        )
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.Description, contentDescription = null, tint = colors.mutedInk, modifier = Modifier.size(36.dp).graphicsLayer { translationY = floatY.dp.toPx() })
                Text(if (query.isNotBlank()) "No matches" else "Nothing here yet.", color = colors.mutedInk)
                Text("Tap + to capture a thought.", color = colors.mutedInk)
                Button(elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp), onClick = { AppDiagnostics.recordTap("Home", "create_note_empty_state"); onCreate() }, modifier = Modifier.graphicsLayer { scaleX = ctaScale; scaleY = ctaScale }) { Text("Create a note") }
            }
        }
    }
    }
}

@Composable
private fun NoteCardV3(note: NoteEntity, list: Boolean, cardTilt: Boolean, layoutDensity: String, hidePreviews: Boolean, query: String, onOpen: (NoteEntity) -> Unit, itemModifier: Modifier = Modifier, selected: Boolean = false, onLongPress: () -> Unit = {}) {
    val colors = LocalThoughtsDraftsColors.current
    SideEffect { AppDiagnostics.recordRecompose("NoteCardV3") }
    var isPressed by remember(note.id) { mutableStateOf(false) }
    val baseTilt = if (cardTilt && !list) (Math.floorMod(note.id.hashCode(), 3) - 1) * .25f else 0f
    val tilt by animateFloatAsState(if (isPressed) 0f else baseTilt, if (isPressed) tween(100) else MotionSpecs.TactileSpring, label = "card-tilt")
    val pinScale = remember(note.id) { Animatable(1f) }
    val pinRotation = remember(note.id) { Animatable(0f) }
    var wasPinned by remember(note.id) { mutableStateOf(note.pinned) }
    LaunchedEffect(note.pinned) {
        if (note.pinned && !wasPinned) {
            pinScale.snapTo(1f)
            pinRotation.snapTo(-18f)
            kotlinx.coroutines.coroutineScope {
                launch { pinScale.animateTo(1.25f, tween(100)); pinScale.animateTo(1f, tween(100)) }
                launch { pinRotation.animateTo(0f, tween(MotionSpecs.PinStampMillis)) }
            }
        }
        wasPinned = note.pinned
    }
    val dateLabel = remember(note.updatedAt) { DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(note.updatedAt)) }
    val displayTitle = remember(note.title, note.body, hidePreviews, query) {
        if (hidePreviews) androidx.compose.ui.text.AnnotatedString("Private note") else NotePresentation.highlightMatch(NotePresentation.homeCardTitle(note.title, note.body), query)
    }
    val displayPreview = remember(note.body, hidePreviews, query) {
        if (hidePreviews) androidx.compose.ui.text.AnnotatedString("Preview hidden") else NotePresentation.highlightMatch(NotePresentation.homePreview(note.body), query)
    }
    val notePalette = NoteColorPalette.decode(note.paperColorKey)
    val noteBackgroundHex = NoteColorPalette.backgroundHex(notePalette.backgroundKey)
    val card = noteBackgroundHex?.let { parseColorOr(it, PaperPalette.WarmIvory) } ?: PaperPalette.WarmIvory
    val cardInk = if (noteBackgroundHex != null) parseColorOr(NoteColorPalette.textHex(notePalette.textKey, noteBackgroundHex), colors.ink) else colors.ink
    val cardBackground = if (colors.isAmoled && notePalette.backgroundKey == "DEFAULT") colors.canvas else card
    Column(
        itemModifier.fillMaxWidth().then(if (list) Modifier.height(100.dp) else Modifier.heightIn(min = 132.dp))
            .softExtruded(cornerRadius = 5.dp)
            .background(cardBackground, RoundedCornerShape(5.dp))
            .then(if (colors.isAmoled) Modifier else Modifier.halftoneOverlay())
            .border(if (selected) 2.dp else 1.dp, if (selected) colors.coral else colors.border.copy(alpha = .6f), RoundedCornerShape(5.dp))
            .graphicsLayer { rotationZ = tilt }
            .combinedClickable(onClick = { AppDiagnostics.recordTap("Home", "open_note"); onOpen(note) }, onLongClick = { AppDiagnostics.recordTap("Home", "select_note"); onLongPress() })
             .padding(if (layoutDensity == "COMPACT") 8.dp else 12.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = displayTitle,
                Modifier.weight(1f),
                color = cardInk,
                fontWeight = FontWeight.Bold,
                textDecoration = if (!hidePreviews && NotePresentation.allChecklistItemsChecked(note.body)) TextDecoration.LineThrough else TextDecoration.None,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (note.pinned) Icon(Icons.Outlined.PushPin, contentDescription = "Pinned", tint = colors.ink, modifier = Modifier.size(16.dp).graphicsLayer { scaleX = pinScale.value; scaleY = pinScale.value; rotationZ = pinRotation.value })
            if (note.reminderAt != null) Icon(Icons.Outlined.Alarm, contentDescription = "Reminder set", tint = colors.ink, modifier = Modifier.size(16.dp))
            if (selected) Box(Modifier.size(24.dp).background(colors.coral, CircleShape), contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Check, "Selected", tint = Color.White, modifier = Modifier.size(16.dp)) }
        }
        Text(text = displayPreview, color = cardInk, maxLines = if (list) 1 else 4, overflow = TextOverflow.Ellipsis, fontSize = 13.sp)
        if (!list) Spacer(Modifier.weight(1f))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Surface(color = if (colors.isAmoled) colors.surface else PaperPalette.WarmIvory, shape = RoundedCornerShape(50), border = androidx.compose.foundation.BorderStroke(1.dp, colors.border)) {
                Text(note.category, Modifier.padding(horizontal = 7.dp, vertical = 3.dp), color = cardInk, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
            }
            Text(dateLabel, color = colors.mutedInk, fontSize = 10.sp)
        }
    }
}

@Composable
private fun LedgerStrip(month: YearMonth, income: Long, expense: Long, currency: String, onClick: () -> Unit) {
    val colors = LocalThoughtsDraftsColors.current
    val balance = income - expense
    val total = (income + expense).coerceAtLeast(1L)
    val incomeRatio by animateFloatAsState((income.toFloat() / total.toFloat()).coerceIn(0f, 1f), tween(240), label = "ledger-ratio")
    Row(
        Modifier.fillMaxWidth().heightIn(min = 54.dp).padding(bottom = 8.dp)
            .background(colors.surface, RoundedCornerShape(10.dp))
            .border(1.dp, colors.border, RoundedCornerShape(10.dp))
            .paperPress(onClick = onClick).padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Filled.AccountBalanceWallet, contentDescription = null, tint = colors.ink)
        Column(Modifier.weight(1f).padding(start = 8.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(month.month.name.lowercase().replaceFirstChar { it.uppercase() } + " Ledger", color = colors.ink, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            AnimatedContent(targetState = "+" + currency + TransactionMath.formatMinor(income) + "  •  −" + currency + TransactionMath.formatMinor(expense), transitionSpec = { (slideInVertically(tween(MotionSpecs.CounterMillis)) { it / 2 } + fadeIn(tween(140))) togetherWith (slideOutVertically(tween(MotionSpecs.CounterMillis)) { -it / 2 } + fadeOut(tween(120))) }, label = "ledger-counter") { amountText ->
                Text(amountText, color = colors.mutedInk, fontSize = 11.sp)
            }
            Box(Modifier.fillMaxWidth().height(4.dp).background(if (income == 0L && expense == 0L) colors.border else colors.border.copy(alpha = .45f), RoundedCornerShape(50))) {
                Row(Modifier.fillMaxWidth().height(4.dp)) {
                    Box(Modifier.fillMaxWidth(incomeRatio).fillMaxHeight().background(colors.teal, RoundedCornerShape(50)))
                    Box(Modifier.weight(1f).fillMaxHeight().background(colors.coral, RoundedCornerShape(50)))
                }
            }
        }
        AnimatedContent(targetState = currency + TransactionMath.formatMinor(balance), transitionSpec = { (slideInVertically(tween(MotionSpecs.CounterMillis)) { it / 2 } + fadeIn(tween(140))) togetherWith (slideOutVertically(tween(MotionSpecs.CounterMillis)) { -it / 2 } + fadeOut(tween(120))) }, label = "ledger-balance") { amountText ->
            Text(amountText, color = colors.ink, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun V3FilterChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val colors = LocalThoughtsDraftsColors.current
    val targetBackground = if (selected) { if (colors.isAmoled) colors.mustard.copy(alpha = .18f) else colors.mustard } else colors.surface
    val targetBorder = if (selected && colors.isAmoled) colors.mustard else colors.border
    val background by animateColorAsState(targetBackground, tween(MotionSpecs.ChipMillis), label = "filter-chip-bg")
    val border by animateColorAsState(targetBorder, tween(MotionSpecs.ChipMillis), label = "filter-chip-border")
    val arrowNudge = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val clickChip: () -> Unit = {
        if (label == "Transactions") scope.launch {
            arrowNudge.animateTo(3f, tween(70))
            onClick()
            arrowNudge.animateTo(0f, tween(70))
        } else onClick()
    }
    Box(
        Modifier.heightIn(min = 48.dp).paperPress(onClick = clickChip),
        contentAlignment = Alignment.Center
    ) {
        Row(
            Modifier.height(36.dp).background(background, RoundedCornerShape(50))
                .border(if (selected && colors.isAmoled) 2.dp else 1.dp, border, RoundedCornerShape(50))
                .calmSelectionPop(selected).padding(horizontal = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(label, color = colors.ink, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (label == "Transactions") Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = colors.ink, modifier = Modifier.size(14.dp).graphicsLayer { translationX = arrowNudge.value.dp.toPx() })
        }
    }
}

@Composable
private fun QuickActionPill(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    val colors = LocalThoughtsDraftsColors.current
    Row(
        Modifier.heightIn(min = 48.dp).softExtruded(cornerRadius = 20.dp)
            .background(colors.surface, RoundedCornerShape(20.dp))
            .paperPress(onClick = onClick).padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically
     ) {
        Icon(icon, contentDescription = null, tint = colors.ink, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(7.dp))
        Text(label, color = colors.ink, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun V3SettingsContent(
    preferences: AppPreferences,
    onChange: ((AppPreferences) -> AppPreferences) -> Unit,
    onOpenArchived: () -> Unit,
    vaultUnlocked: Boolean,
    vaultMessage: String?,
    onVaultUnlock: () -> Unit,
    onOpenVault: () -> Unit,
    onVaultLock: () -> Unit,
    vaultNotes: List<VaultNoteContent>,
    vaultLoading: Boolean = false,
    onVaultSave: suspend (String, String?) -> Unit,
    onVaultDelete: suspend (String) -> Unit,
    openVaultSection: Boolean,
    onCloseVault: () -> Unit,
    backupMessage: String?,
    onBackupExport: (BackupFormat, String?) -> Unit,
    onBackupImport: (BackupFormat, String?) -> Unit,
    restoreInProgress: Boolean = false
) {
    val colors = LocalThoughtsDraftsColors.current
    var backupFormatName by rememberSaveable { mutableStateOf(BackupFormat.JSON.name) }
    val backupFormat = remember(backupFormatName) { runCatching { BackupFormat.valueOf(backupFormatName) }.getOrDefault(BackupFormat.JSON) }
    var exportPassphrase by remember { mutableStateOf("") }
    var importPassphrase by remember { mutableStateOf("") }
    var encryptedExport by rememberSaveable { mutableStateOf(false) }
    var encryptedImport by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    var databaseBytes by remember { mutableLongStateOf(0L) }
    var voiceMemoBytes by remember { mutableLongStateOf(0L) }
    LaunchedEffect(context) {
        val stats = withContext(Dispatchers.IO) {
            val databaseSize = context.getDatabasePath("thoughtsdrafts.db").length()
            val memoSize = context.filesDir.walkTopDown()
                .filter { it.isFile && (it.path.contains("voice", true) || it.path.contains("memo", true)) }
                .sumOf { it.length() }
            databaseSize to memoSize
        }
        databaseBytes = stats.first
        voiceMemoBytes = stats.second
    }
    val scope = rememberCoroutineScope()
    val settingsListState = rememberLazyListState()
    if (openVaultSection) {
        V3VaultScreen(
            vaultUnlocked = vaultUnlocked,
            vaultMessage = vaultMessage,
            vaultNotes = vaultNotes,
            vaultLoading = vaultLoading,
            onUnlock = onVaultUnlock,
            onLock = onVaultLock,
            onSave = onVaultSave,
            onDelete = onVaultDelete,
            onBack = onCloseVault
        )
    } else {
    LazyColumn(state = settingsListState, modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 90.dp)) {
        item {
            SettingsCardV3("Library") {
                TextButton(onClick = onOpenArchived, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    Icon(Icons.Outlined.Archive, contentDescription = null, tint = colors.ink)
                    Text("Archived Notes", Modifier.weight(1f).padding(start = 8.dp), color = colors.ink)
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = colors.mutedInk)
                }
            }
        }
        item {
            SettingsCardV3("Appearance") {
                SettingLineV3("Theme", listOf("LIGHT" to "Light", "PAPER" to "Paper", "AMOLED" to "AMOLED"), preferences.theme) { value -> onChange { it.copy(theme = value) } }
                SettingLineV3("Font Size", listOf("SMALL" to "Small", "NORMAL" to "Normal", "LARGE" to "Large", "XLARGE" to "Extra"), preferences.fontScale) { value -> onChange { it.copy(fontScale = value) } }
                SettingLineV3("Layout", listOf("COMFORTABLE" to "Comfortable", "COMPACT" to "Compact"), preferences.layoutDensity) { value -> onChange { it.copy(layoutDensity = value) } }
                SettingLineV3("View Mode", listOf("GRID" to "Grid View", "LIST" to "List View"), preferences.viewMode) { value -> onChange { it.copy(viewMode = value) } }
                SettingLineV3("Currency", listOf("৳" to "৳", "$" to "$", "₹" to "₹", "€" to "€"), preferences.currencySymbol) { value -> onChange { it.copy(currencySymbol = value) } }
                ToggleLineV3("Card tilt", preferences.cardTilt) { checked -> onChange { it.copy(cardTilt = checked) } }
                ToggleLineV3("Haptics", preferences.haptics) { checked -> onChange { it.copy(haptics = checked) } }
                ToggleLineV3("Full-text search (FTS4)", preferences.ftsEnabled) { checked -> onChange { it.copy(ftsEnabled = checked) } }
                SettingLineV3("Auto-lock", listOf("0" to "Immediate", "1" to "1 min", "5" to "5 min"), preferences.autoLockMinutes.toString()) { value -> onChange { it.copy(autoLockMinutes = value.toInt()) } }
            }
        }
        item {
            SettingsCardV3("Privacy & Vault") {
                ToggleLineV3("Biometric lock", preferences.biometricLock) { checked ->
                    if (!checked && !vaultUnlocked) {
                        Toast.makeText(context, "Unlock the Vault before turning biometric lock off.", Toast.LENGTH_LONG).show()
                    } else {
                        if (checked) onVaultLock()
                        onChange { it.copy(biometricLock = checked) }
                    }
                }
                ToggleLineV3("Hide previews", preferences.hidePreviews) { checked -> onChange { it.copy(hidePreviews = checked) } }
                if (!vaultUnlocked) {
                    Button(elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp), onClick = { AppDiagnostics.recordTap("Vault", "unlock"); onVaultUnlock() }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Unlock Vault") }
                } else {
                    Text("Vault unlocked · " + vaultNotes.size + " encrypted notes", color = colors.mutedInk)
                    Button(elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp), onClick = { AppDiagnostics.recordTap("Vault", "open"); onOpenVault() }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Open Vault Notes") }
                    TextButton(onClick = { AppDiagnostics.recordTap("Vault", "lock"); onVaultLock() }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Lock Vault") }
                }
                vaultMessage?.let { Text(it, color = colors.mutedInk) }
            }
        }
        item {
            SettingsCardV3("Offline & Backup") {
                Text("Your notes, tasks, projects and ledger stay on this device.", color = colors.mutedInk)
                SettingLineV3("Backup format", listOf("JSON" to "JSON", "MARKDOWN" to "Markdown", "ZIP" to "ZIP"), backupFormat.name) { value -> backupFormatName = value }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp), onClick = { onBackupExport(backupFormat, null) }, modifier = Modifier.weight(1f)) { Text("Export") }
                    OutlinedButton(onClick = { onBackupImport(backupFormat, null) }, modifier = Modifier.weight(1f)) { Text("Restore") }
                }
                ToggleLineV3("Encrypt export", encryptedExport) { encryptedExport = it }
                ToggleLineV3("Encrypted import", encryptedImport) { encryptedImport = it }
                AnimatedVisibility(visible = encryptedExport || encryptedImport, enter = expandVertically(tween(180)) + fadeIn(tween(160)), exit = shrinkVertically(tween(130)) + fadeOut(tween(110))) {
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                if (encryptedExport) {
                    BasicTextField(exportPassphrase, { exportPassphrase = it }, Modifier.fillMaxWidth().background(colors.paper, RoundedCornerShape(8.dp)).padding(10.dp), singleLine = true, visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, autoCorrectEnabled = false), textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.ink), decorationBox = { inner -> Box { if (exportPassphrase.isEmpty()) Text("Export passphrase (8+ characters)", color = colors.mutedInk); inner() } })
                    Button(elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp), enabled = exportPassphrase.length >= 8, onClick = { onBackupExport(backupFormat, exportPassphrase); exportPassphrase = ""; encryptedExport = false }) { Text("Encrypted export") }
                }
                if (encryptedImport) {
                    BasicTextField(importPassphrase, { importPassphrase = it }, Modifier.fillMaxWidth().background(colors.paper, RoundedCornerShape(8.dp)).padding(10.dp), singleLine = true, visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, autoCorrectEnabled = false), textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.ink), decorationBox = { inner -> Box { if (importPassphrase.isEmpty()) Text("Import passphrase (8+ characters)", color = colors.mutedInk); inner() } })
                    Button(elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp), enabled = importPassphrase.length >= 8, onClick = { onBackupImport(backupFormat, importPassphrase); importPassphrase = ""; encryptedImport = false }) { Text("Encrypted restore") }
                }
                }
                }
                Text("Storage", color = colors.ink, fontWeight = FontWeight.SemiBold)
                Text("Database: " + databaseBytes / 1024 + " KB", color = colors.mutedInk)
                Text("Voice memos: " + voiceMemoBytes / 1024 + " KB", color = colors.mutedInk)
                Text("Version " + BuildConfig.VERSION_NAME + " · Build " + BuildConfig.VERSION_CODE, color = colors.mutedInk, style = MaterialTheme.typography.labelSmall)
                if (restoreInProgress) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    Text("Restoring backup…", color = colors.mutedInk)
                }
                backupMessage?.let { message ->
                    val success = message.contains("success", true) || message.contains("complete", true) || (message.contains("restor", true) && !message.contains("fail", true) && !message.contains("error", true))
                    val messageColor by animateColorAsState(if (success) colors.teal else colors.mutedInk, tween(180), label = "backup-status-color")
                    AnimatedContent(targetState = message, transitionSpec = { fadeIn(tween(160)) togetherWith fadeOut(tween(100)) }, label = "backup-status-content") { statusText -> Text(statusText, color = messageColor) }
                }
            }
        }
        item {
            var diagnosticsExpanded by rememberSaveable { mutableStateOf(false) }
            var diagnosticsCopied by remember { mutableStateOf(false) }
            var selectedDiagnosticFilter by rememberSaveable { mutableStateOf("ALL") }
            val diagnosticSnapshot by AppDiagnostics.snapshot.collectAsStateWithLifecycle()
            val clipboard = LocalClipboard.current
            val clipboardScope = rememberCoroutineScope()
            val filterCategories = listOf("ALL", "CRASH", "ERROR", "SLOW", "TAP", "NAV", "ANIM", "PERF", "MEM")
            val visibleEntries = remember(diagnosticSnapshot.entries, selectedDiagnosticFilter) {
                if (selectedDiagnosticFilter == "ALL") diagnosticSnapshot.entries
                else diagnosticSnapshot.entries.filter { it.category.name == selectedDiagnosticFilter }
            }
            val reportCategory = remember(selectedDiagnosticFilter) {
                if (selectedDiagnosticFilter == "ALL") null
                else com.marufallammahim.thoughtsdrafts.diagnostics.DiagnosticsCategory.valueOf(selectedDiagnosticFilter)
            }
            SettingsCardV3("Live Diagnostics") {
                Text(
                    "${diagnosticSnapshot.totalEvents} events · ${diagnosticSnapshot.errorCount} errors/crashes · ${diagnosticSnapshot.slowCount} slow actions",
                    color = colors.mutedInk,
                    style = MaterialTheme.typography.labelSmall
                )
                Text(
                    "Avg action: ${diagnosticSnapshot.averageActionLatencyMs} ms · RAM: ${diagnosticSnapshot.memoryUsedMb}/${diagnosticSnapshot.memoryMaxMb} MB",
                    color = colors.mutedInk,
                    style = MaterialTheme.typography.labelSmall
                )
                Text(
                    "Disk: ${if (diagnosticSnapshot.pendingWrites == 0) "Saved" else "${diagnosticSnapshot.pendingWrites} pending"} · Last saved: ${AppDiagnostics.lastUpdatedLabel()}",
                    color = colors.mutedInk,
                    style = MaterialTheme.typography.labelSmall
                )
                diagnosticSnapshot.persistenceError?.let { Text("Disk write failed: $it", color = colors.coral) }
                TextButton(onClick = { diagnosticsExpanded = !diagnosticsExpanded }, modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp)) {
                    Text(if (diagnosticsExpanded) "Hide diagnostics" else "Show diagnostics", color = colors.ink)
                }
                AnimatedVisibility(
                    visible = diagnosticsExpanded,
                    enter = expandVertically(tween(180)) + fadeIn(tween(160)),
                    exit = shrinkVertically(tween(140)) + fadeOut(tween(120))
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            filterCategories.forEach { category ->
                                val selected = selectedDiagnosticFilter == category
                                TextButton(
                                    onClick = { selectedDiagnosticFilter = category },
                                    modifier = Modifier.background(
                                        if (selected) colors.mustard.copy(alpha = .45f) else colors.surface,
                                        RoundedCornerShape(8.dp)
                                    ).border(1.dp, if (selected) colors.ink else colors.border, RoundedCornerShape(8.dp))
                                ) { Text(category, color = colors.ink, style = MaterialTheme.typography.labelSmall) }
                            }
                        }
                        if (visibleEntries.isEmpty()) {
                            Text("No events in this filter.", color = colors.mutedInk)
                        } else {
                            LazyColumn(
                                modifier = Modifier.fillMaxWidth().heightIn(min = 96.dp, max = 250.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                contentPadding = PaddingValues(6.dp)
                            ) {
                                items(visibleEntries, key = { it.id }, contentType = { it.category.name }) { entry ->
                                    Text(
                                        entry.format(),
                                        color = if (entry.category == com.marufallammahim.thoughtsdrafts.diagnostics.DiagnosticsCategory.ERROR ||
                                            entry.category == com.marufallammahim.thoughtsdrafts.diagnostics.DiagnosticsCategory.CRASH) colors.coral else colors.ink,
                                        fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                        fontSize = 10.sp,
                                        lineHeight = 14.sp
                                    )
                                }
                            }
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(
                                onClick = {
                                    clipboardScope.launch {
                                        try {
                                            AppDiagnostics.flushNowAndAwait()
                                            clipboard.setClipEntry(ClipEntry(ClipData.newPlainText("ThoughtsDrafts diagnostics", AppDiagnostics.report(reportCategory))))
                                            diagnosticsCopied = true
                                            delay(1_400)
                                            diagnosticsCopied = false
                                            Toast.makeText(context, "Diagnostic report copied", Toast.LENGTH_SHORT).show()
                                        } catch (error: Exception) {
                                            AppDiagnostics.recordError("Settings", "Could not copy diagnostic report", error)
                                            Toast.makeText(context, "Unable to copy diagnostic report", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) {
                                AnimatedContent(targetState = diagnosticsCopied, transitionSpec = { fadeIn(tween(120)) togetherWith fadeOut(tween(100)) }, label = "diagnostics-copy-feedback") { copied ->
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                        Icon(if (copied) Icons.Rounded.Check else Icons.Outlined.ContentCopy, contentDescription = null)
                                        Text(if (copied) "Copied" else "Copy Report")
                                    }
                                }
                            }
                            OutlinedButton(
                                onClick = { AppDiagnostics.flushNow() },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) { Text("Flush Now") }
                        }
                        OutlinedButton(
                            onClick = { AppDiagnostics.clear() },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) { Text("Clear Log") }
                    }
                }
            }
        }
    }
    }

}

@Composable
private fun V3VaultScreen(
    vaultUnlocked: Boolean,
    vaultMessage: String?,
    vaultNotes: List<VaultNoteContent>,
    vaultLoading: Boolean = false,
    onUnlock: () -> Unit,
    onLock: () -> Unit,
    onSave: suspend (String, String?) -> Unit,
    onDelete: suspend (String) -> Unit,
    onBack: () -> Unit
) {
    val colors = LocalThoughtsDraftsColors.current
    val scope = rememberCoroutineScope()
    LaunchedEffect(vaultUnlocked) {
        if (vaultUnlocked) delay(MotionSpecs.VaultRevealMillis.toLong())
        AppDiagnostics.recordAnim("Vault", if (vaultUnlocked) "reveal" else "secure_hide", if (vaultUnlocked) MotionSpecs.VaultRevealMillis.toLong() else 0L)
    }
    val draft: VaultDraftViewModel = composeViewModel()
    var search by draft::search
    var editingId by draft::editingId
    var title by draft::title
    var tags by draft::tags
    var bodyValue by draft::bodyValue
    var bodyHistory by remember { mutableStateOf(EditorTextHistory(draft.bodyValue.text)) }
    var originalBodyDocument by draft::originalBodyDocument
    var bodyChanged by draft::bodyChanged
    var discardAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    androidx.activity.compose.BackHandler(enabled = vaultUnlocked && editingId != null) { discardAction = { draft.clear() } }
    discardAction?.let { discard ->
        AlertDialog(
            onDismissRequest = { discardAction = null },
            title = { Text("Discard private note changes?") },
            text = { Text("Unsaved text will be lost.") },
            confirmButton = { TextButton(onClick = { discardAction = null; discard() }) { Text("Discard") } },
            dismissButton = { TextButton(onClick = { discardAction = null }) { Text("Keep editing") } }
        )
    }
    val body = bodyValue.text
    fun updatePrivateBody(next: TextFieldValue) {
        bodyValue = next
        if (next.composition == null) bodyHistory = bodyHistory.push(next.text)
        bodyChanged = true
    }
    var deleteId by remember { mutableStateOf<String?>(null) }
    var actionError by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(editingId) { bodyHistory = EditorTextHistory(bodyValue.text) }
    val decodedVaultNotes by produceState(
        initialValue = emptyList<Triple<VaultNoteContent, DecryptedVaultNote?, String>>(),
        key1 = vaultNotes
    ) {
        value = withContext(Dispatchers.Default) {
            vaultNotes.map { note ->
                val payload = note.content?.let { runCatching { VaultNotePayload.decode(it) }.getOrNull() }
                val plainBody = payload?.body?.let { RichNoteDocument.toPlainText(it) }.orEmpty()
                Triple(note, payload, plainBody)
            }
        }
    }
    val vaultDecoding = vaultLoading || (vaultNotes.isNotEmpty() && decodedVaultNotes.isEmpty())
    val filteredNotes by remember(decodedVaultNotes, search) {
        derivedStateOf {
            decodedVaultNotes.filter { (note, decoded, plainBody) ->
                search.isBlank() || decoded?.title.orEmpty().contains(search, true) ||
                    decoded?.tags.orEmpty().contains(search, true) ||
                    plainBody.contains(search, true)
            }
        }
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth().heightIn(min = 54.dp), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = { AppDiagnostics.recordTap("Vault", "back"); if (vaultUnlocked && editingId != null) discardAction = { draft.clear(); onBack() } else onBack() }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Back") }
            Text("Vault Notes", Modifier.weight(1f), color = colors.ink, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            if (vaultUnlocked) TextButton(onClick = { AppDiagnostics.recordTap("Vault", "lock"); onLock() }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Lock") }
        }
        if (!vaultUnlocked) {
            Spacer(Modifier.height(24.dp))
            Text("Your private notes are encrypted and hidden while the Vault is locked.", color = colors.mutedInk)
            Button(elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp), onClick = { AppDiagnostics.recordTap("Vault", "unlock"); onUnlock() }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Unlock Vault") }
            vaultMessage?.let { Text(it, color = colors.mutedInk) }
        }
        AnimatedVisibility(
            visible = vaultUnlocked,
            enter = fadeIn(tween(MotionSpecs.VaultRevealMillis)),
            exit = fadeOut(tween(MotionSpecs.SecurityHideMillis))
        ) {
        if (editingId != null || editingId == NEW_VAULT_NOTE_ID) {
            Text(if (editingId == NEW_VAULT_NOTE_ID) "New private note" else "Edit private note", color = colors.ink, fontWeight = FontWeight.SemiBold)
            OutlinedTextField(value = title, onValueChange = { title = it }, modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text("Title") })
            OutlinedTextField(value = tags, onValueChange = { tags = it }, modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text("Tags") })
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(enabled = bodyHistory.canUndo, onClick = {
                    bodyHistory = bodyHistory.undo()
                    bodyValue = TextFieldValue(bodyHistory.current, TextRange(bodyHistory.current.length))
                    bodyChanged = true
                }, modifier = Modifier.heightIn(min = 44.dp)) { Text("Undo") }
                TextButton(enabled = bodyHistory.canRedo, onClick = {
                    bodyHistory = bodyHistory.redo()
                    bodyValue = TextFieldValue(bodyHistory.current, TextRange(bodyHistory.current.length))
                    bodyChanged = true
                }, modifier = Modifier.heightIn(min = 44.dp)) { Text("Redo") }
                listOf("B" to "**", "I" to "~", "U" to "__", "Highlight" to "==", "Accent" to "^^", "Task" to "- [ ] ").forEach { (label, marker) ->
                    TextButton(onClick = { updatePrivateBody(EditorFormatting.apply(bodyValue, marker)) }, modifier = Modifier.heightIn(min = 44.dp)) { Text(label) }
                }
            }
            BasicTextField(
                value = bodyValue,
                onValueChange = { value ->
                    val recovered = ChecklistFormatting.recoverBackspaceFromIme(bodyValue, value)
                    updatePrivateBody(recovered ?: ChecklistFormatting.continueChecklistOnEnter(value))
                },
                modifier = Modifier.fillMaxWidth().weight(1f)
                    .background(colors.paper, RoundedCornerShape(8.dp)).padding(12.dp)
                    .onPreviewKeyEvent { event ->
                        if (event.type == KeyEventType.KeyDown && event.key == Key.Backspace) {
                            val updated = ChecklistFormatting.backspaceAtChecklistStart(bodyValue)
                            if (updated != null) { updatePrivateBody(updated); true } else false
                        } else false
                    },
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.ink, lineHeight = 24.sp),
                cursorBrush = SolidColor(colors.ink),
                visualTransformation = RichNoteVisualTransformation,
                decorationBox = { inner ->
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopStart) {
                        if (body.isEmpty()) Text("Private note", color = colors.mutedInk)
                        inner()
                    }
                }
            )
            actionError?.let { Text(it, color = colors.coral) }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { editingId = null; title = ""; tags = ""; bodyValue = TextFieldValue(""); bodyHistory = EditorTextHistory(""); originalBodyDocument = ""; bodyChanged = false; actionError = null }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("Cancel") }
                Button(elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp), 
                    enabled = body.isNotBlank(),
                    onClick = {
                        scope.launch {
                            try {
                                val richBody = if (!bodyChanged && originalBodyDocument.isNotBlank()) originalBodyDocument else withContext(Dispatchers.Default) { RichNoteDocument.fromMarkdown(body).encode() }
                                val encryptedPayloadInput = withContext(Dispatchers.Default) { VaultNotePayload.encode(title, richBody, tags) }
                                AppDiagnostics.recordTap("Vault", "save_private_note")
                                AppDiagnostics.measureActionSuspend("Vault", "save_private_note") { onSave(encryptedPayloadInput, editingId?.takeUnless { it == NEW_VAULT_NOTE_ID }) }
                                editingId = null
                                title = ""
                                tags = ""
                                bodyValue = TextFieldValue("")
                                bodyHistory = EditorTextHistory("")
                                originalBodyDocument = ""
                                bodyChanged = false
                                actionError = null
                            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                                throw cancelled
                            } catch (error: Exception) {
                                AppDiagnostics.recordError("Vault", "Private note save failed", error)
                                actionError = error.message ?: "Private note could not be saved"
                            }
                        }
                    },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) { Text("Save encrypted") }
            }
        } else {
            OutlinedTextField(value = search, onValueChange = { search = it }, modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text("Search private notes") })
            Button(elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp), onClick = {
                AppDiagnostics.recordTap("Vault", "create_private_note")
                editingId = NEW_VAULT_NOTE_ID; title = ""; tags = ""; bodyValue = TextFieldValue(""); bodyHistory = EditorTextHistory(""); originalBodyDocument = ""; bodyChanged = false; actionError = null
            }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("New private note") }
            if (vaultDecoding) {
                SkeletonRows(count = 4, modifier = Modifier.fillMaxWidth().weight(1f))
            } else if (vaultNotes.isEmpty()) {
                Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) { Text("No private notes yet.", color = colors.mutedInk) }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(9.dp),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    items(filteredNotes, key = { it.first.id }, contentType = { "vault-note" }) { entry ->
                        val (note, decoded, plainBody) = entry
                        Column(
                            Modifier.fillMaxWidth().border(1.dp, colors.border, RoundedCornerShape(8.dp))
                                .background(colors.surface, RoundedCornerShape(8.dp)).padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(decoded?.title?.ifBlank { null } ?: "Private note", color = colors.ink, fontWeight = FontWeight.SemiBold)
                            Text(
                                plainBody.takeIf { decoded != null } ?: note.error ?: "Encrypted note unavailable",
                                color = colors.mutedInk,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (decoded?.tags.orEmpty().isNotBlank()) Text(decoded?.tags.orEmpty(), color = colors.mutedInk, fontSize = 11.sp)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton(enabled = decoded != null, onClick = {
                                    AppDiagnostics.recordTap("Vault", "edit_private_note")
                                    scope.launch {
                                        val restoredBody = withContext(Dispatchers.Default) {
                                            decoded?.body?.let { RichNoteDocument.toPlainText(it) }.orEmpty()
                                        }
                                        editingId = note.id
                                        title = decoded?.title.orEmpty()
                                        tags = decoded?.tags.orEmpty()
                                        originalBodyDocument = decoded?.body.orEmpty()
                                        bodyValue = TextFieldValue(restoredBody, TextRange(restoredBody.length))
                                        bodyHistory = EditorTextHistory(restoredBody)
                                        bodyChanged = false
                                        actionError = null
                                    }
                                }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Edit") }
                                TextButton(onClick = { AppDiagnostics.recordTap("Vault", "delete_private_note"); deleteId = note.id }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Delete", color = colors.coral) }
                            }
                        }
                    }
                }
            }
            vaultMessage?.let { Text(it, color = colors.mutedInk) }
            actionError?.let { Text(it, color = colors.coral) }
        }
        }
    }

    deleteId?.let { id ->
        AlertDialog(
            onDismissRequest = { deleteId = null },
            title = { Text("Delete private note?") },
            text = { Text("This permanently deletes the encrypted note.") },
            confirmButton = {
                TextButton(onClick = {
                    deleteId = null
                    scope.launch {
                        try { AppDiagnostics.measureActionSuspend("Vault", "delete_private_note") { onDelete(id) } }
                        catch (cancelled: kotlinx.coroutines.CancellationException) { throw cancelled }
                        catch (error: Exception) {
                            AppDiagnostics.recordError("Vault", "Private note delete failed", error)
                            actionError = error.message ?: "Private note could not be deleted"
                        }
                    }
                }) { Text("Delete", color = colors.coral) }
            },
            dismissButton = { TextButton(onClick = { deleteId = null }) { Text("Cancel") } }
        )
    }
}

private const val NEW_VAULT_NOTE_ID = "__new_vault_note__"

@Composable
private fun SettingsCardV3(title: String, content: @Composable ColumnScope.() -> Unit) {
    val colors = LocalThoughtsDraftsColors.current
    Column(
        Modifier.fillMaxWidth().animateContentSize(MotionSpecs.ContentSpring).softExtruded(cornerRadius = 5.dp)
            .background(colors.surface, RoundedCornerShape(5.dp))
            .border(1.dp, colors.border, RoundedCornerShape(5.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Text(title, color = colors.ink, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        content()
    }
}

private fun Modifier.paperFocusRing(color: Color): Modifier = composed {
    var focused by remember { mutableStateOf(false) }
    onFocusChanged { focused = it.isFocused }
        .focusable()
        .then(if (focused) Modifier.border(2.dp, color, RoundedCornerShape(8.dp)) else Modifier)
}

@Composable
private fun SettingLineV3(title: String, options: List<Pair<String, String>>, selected: String, onSelect: (String) -> Unit) {
    if (options.isEmpty()) return
    val colors = LocalThoughtsDraftsColors.current
    val selectedIndex = options.indexOfFirst { it.first == selected }.coerceAtLeast(0)
    val selectedBg by animateColorAsState(if (colors.isAmoled) colors.mustard.copy(alpha = .18f) else colors.mustard, tween(MotionSpecs.ChipMillis), label = "setting-segment-color")
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(title, color = colors.ink, fontWeight = FontWeight.SemiBold)
        BoxWithConstraints(Modifier.fillMaxWidth().height(48.dp).background(colors.surface, RoundedCornerShape(10.dp)).border(1.dp, colors.border, RoundedCornerShape(10.dp))) {
            val slotWidth = maxWidth / options.size.toFloat()
            val offset by animateDpAsState(slotWidth * selectedIndex.toFloat(), MotionSpecs.SlideSpring, label = "setting-segment-slide")
            Box(Modifier.offset(x = offset).width(slotWidth).fillMaxHeight().padding(2.dp).background(selectedBg, RoundedCornerShape(8.dp)))
            Row(Modifier.fillMaxSize()) {
                options.forEach { (value, label) ->
                    Box(
                        Modifier.weight(1f).fillMaxHeight()
                            .paperFocusRing(colors.coral)
                            .paperPress(onClick = { onSelect(value) })
                            .semantics {
                                role = Role.RadioButton
                                this.selected = value == selected
                                contentDescription = "$title: $label"
                                stateDescription = if (value == selected) "Selected" else "Not selected"
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(label, color = colors.ink, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
        if (title == "Font Size") {
            val previewScale by animateFloatAsState(when (selected) { "SMALL" -> .9f; "LARGE" -> 1.15f; "XLARGE" -> 1.3f; else -> 1f }, tween(160), label = "font-size-preview")
            Text("Preview: quick thoughts stay readable", color = colors.mutedInk, fontSize = 12.sp * previewScale)
        }
    }
}

@Composable
private fun ToggleLineV3(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    val colors = LocalThoughtsDraftsColors.current
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp)
            .paperFocusRing(colors.coral)
            .paperPress(onClick = { onChange(!checked) })
            .semantics {
                role = Role.Switch
                contentDescription = label
                stateDescription = if (checked) "On" else "Off"
            },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, Modifier.weight(1f), color = colors.ink)
        PaperPillToggle(checked = checked, onChecked = onChange)
    }
}

@Composable
private fun V3UndoSnackbar(data: SnackbarData, onUndoTick: () -> Unit) {
    val colors = LocalThoughtsDraftsColors.current
    val progress = remember(data) { Animatable(1f) }
    LaunchedEffect(data) {
        progress.snapTo(1f)
        progress.animateTo(
            0f,
            tween(MotionSpecs.UndoSnackbarMillis.toInt(), easing = LinearEasing)
        )
    }
    val visibleState = remember(data) { MutableTransitionState(false).apply { targetState = true } }
    AnimatedVisibility(
        visibleState = visibleState,
        enter = fadeIn(tween(140)) + slideInVertically(
            animationSpec = spring(dampingRatio = .85f, stiffness = Spring.StiffnessMedium)
        ) { it },
        exit = fadeOut(tween(100)) + slideOutVertically(tween(100)) { it }
    ) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp)
                .background(colors.surface, RoundedCornerShape(10.dp))
                .border(1.dp, colors.border, RoundedCornerShape(10.dp))
        ) {
            Row(
                Modifier.fillMaxWidth().padding(start = 14.dp, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(data.visuals.message, Modifier.weight(1f), color = colors.ink, fontWeight = FontWeight.SemiBold)
                data.visuals.actionLabel?.let { actionLabel ->
                    TextButton(onClick = { onUndoTick(); data.performAction() }, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text(actionLabel, color = colors.teal, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Box(Modifier.fillMaxWidth().height(3.dp).background(colors.border.copy(alpha = .35f))) {
                Box(Modifier.fillMaxWidth(progress.value).fillMaxHeight().background(colors.teal))
            }
        }
    }
}


