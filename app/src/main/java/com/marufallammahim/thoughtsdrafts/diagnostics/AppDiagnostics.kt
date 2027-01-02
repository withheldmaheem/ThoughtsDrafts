package com.marufallammahim.thoughtsdrafts.diagnostics

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.os.PowerManager
import android.os.StatFs
import android.os.SystemClock
import android.provider.Settings
import com.marufallammahim.thoughtsdrafts.BuildConfig
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Base64
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.withContext
import kotlin.coroutines.coroutineContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class DiagnosticsCategory {
    APP, NAV, TAP, ACTION, SEARCH, SAVE, BACKUP, AUDIO, VAULT, ANIM, FRAME, PERF,
    MEM, RECOMPOSE, LIFE, ERROR, CRASH, SLOW
}

data class DiagnosticsEntry(
    val id: Long,
    val timestamp: Long,
    val sessionId: String,
    val category: DiagnosticsCategory,
    val screen: String,
    val action: String,
    val status: String,
    val durationMs: Long? = null,
    val details: String = ""
) {
    fun format(): String {
        val time = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US).format(Date(timestamp))
        return "$time | $sessionId | $category | $screen | $action | $status | ${durationMs ?: "-"} | $details"
    }
}

data class DiagnosticsSnapshot(
    val entries: List<DiagnosticsEntry> = emptyList(),
    val sessionId: String = "",
    val deviceHeader: String = "Device context unavailable",
    val pendingWrites: Int = 0,
    val lastPersistedAt: Long = 0L,
    val persistenceError: String? = null,
    val memoryUsedMb: Long = 0L,
    val memoryMaxMb: Long = 0L
) {
    val totalEvents: Int get() = entries.size
    val errorCount: Int get() = entries.count { it.category == DiagnosticsCategory.ERROR || it.category == DiagnosticsCategory.CRASH }
    val slowCount: Int get() = entries.count { it.category == DiagnosticsCategory.SLOW }
    val averageActionLatencyMs: Long
        get() = entries.filter { it.durationMs != null && it.category in setOf(DiagnosticsCategory.ACTION, DiagnosticsCategory.SAVE, DiagnosticsCategory.VAULT) }
            .mapNotNull { it.durationMs }.takeIf { it.isNotEmpty() }?.average()?.toLong() ?: 0L
}

object AppDiagnostics {
    const val MAX_ENTRIES = 500
    private const val MAX_BYTES = 512 * 1024
    private const val FLUSH_INTERVAL_MS = 500L
    private val lock = Any()
    private val sequence = AtomicLong(System.currentTimeMillis() * 1_000L)
    private val entries = ArrayDeque<DiagnosticsEntry>()
    private var ringEncodedBytes = 0
    private val writeMutex = Mutex()
    private val storageReady = CompletableDeferred<Unit>()
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _snapshot = MutableStateFlow(DiagnosticsSnapshot())
    val snapshot: StateFlow<DiagnosticsSnapshot> = _snapshot.asStateFlow()

    @Volatile private var initialized = false
    @Volatile private var logFile: File? = null
    @Volatile private var appContext: Context? = null
    @Volatile private var flushJob: Job? = null
    @Volatile private var lastFrameRecordAt = 0L
    internal var nanoTimeSource: () -> Long = { SystemClock.elapsedRealtimeNanos() }
    internal var elapsedMillisSource: () -> Long = { SystemClock.elapsedRealtime() }
    @Volatile private var lastRecomposeFlushAt = 0L
    private val recomposeCounts = LinkedHashMap<String, Long>()
    private var lastPersistedId = 0L
    private var lastPersistedAt = 0L
    private var persistenceError: String? = null
    private var pendingClear = false
    private var deviceHeader = "Device context unavailable"
    private var sessionId = UUID.randomUUID().toString().take(8)
    private var memoryUsedMb = 0L
    private var memoryMaxMb = 0L
    private var appStartNanos = 0L
    private var crashHandlerInstalled = false

    fun init(context: Context) {
        synchronized(lock) {
            if (initialized) return
            appContext = context.applicationContext
            appStartNanos = SystemClock.elapsedRealtimeNanos()
            logFile = File(File(context.applicationContext.filesDir, "diagnostics"), "activity_diagnostics.log")
            deviceHeader = "Collecting device context"
            initialized = true
            publishLocked()
        }
        if (!crashHandlerInstalled) {
            val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
            Thread.setDefaultUncaughtExceptionHandler { thread, error ->
                recordCrash(thread.name, error)
                runBlocking { withTimeoutOrNull(1_500L) { flushNowAndAwait() } }
                previousHandler?.uncaughtException(thread, error)
            }
            crashHandlerInstalled = true
        }
        ioScope.launch {
            val header = buildDeviceHeader(context.applicationContext)
            synchronized(lock) {
                deviceHeader = header
                publishLocked()
            }
            loadExisting()
            storageReady.complete(Unit)
            synchronized(lock) {
                if (entries.any { it.id > lastPersistedId }) scheduleFlushLocked()
            }
            record(DiagnosticsCategory.APP, "App", "session_started", "OK", details = "session=$sessionId", immediate = true)
            recordMemorySnapshot("app_start")
            recordSystemSnapshot()
        }
    }

    fun recordTap(screen: String, buttonName: String) {
        record(DiagnosticsCategory.TAP, screen, buttonName, "TAPPED")
    }

    fun recordNav(fromScreen: String, toScreen: String) {
        record(DiagnosticsCategory.NAV, fromScreen, "navigate", "OK", details = "to=$toScreen")
    }

    fun recordAnim(screen: String, animName: String, durationMs: Long) {
        record(DiagnosticsCategory.ANIM, screen, animName, "COMPLETED", durationMs.coerceAtLeast(0))
    }

    @Suppress("UNUSED_PARAMETER")
    fun recordEvent(source: String, message: String) {
        record(DiagnosticsCategory.APP, safeLabel(source), "legacy_event", "RECORDED", details = "legacy_message_redacted")
    }
    fun recordEvent(source: String, action: String, outcome: String) {
        record(DiagnosticsCategory.VAULT, safeLabel(source), safeLabel(action), safeLabel(outcome), details = "outcome=${safeLabel(outcome)}")
    }

    @Suppress("UNUSED_PARAMETER")
    fun recordError(source: String, message: String, throwable: Throwable? = null) {
        val details = buildString {
            append("exception=").append(throwable?.javaClass?.name ?: "unknown")
            throwable?.stackTrace?.take(40)?.forEach { frame ->
                append("\n at ").append(frame.className).append(".").append(frame.methodName)
                    .append("(").append(frame.fileName ?: "Unknown Source")
                    .append(":").append(frame.lineNumber).append(")")
            }
        }
        record(DiagnosticsCategory.ERROR, safeLabel(source), "operation_failed", "ERROR", details = details, immediate = true)
    }

    fun recordCrash(threadName: String, throwable: Throwable) {
        val details = buildString {
            append("thread=").append(safeLabel(threadName))
                .append(" exception=").append(throwable.javaClass.name)
            throwable.stackTrace.take(60).forEach { frame ->
                append("\n at ").append(frame.className).append(".").append(frame.methodName)
                    .append("(").append(frame.fileName ?: "Unknown Source")
                    .append(":").append(frame.lineNumber).append(")")
            }
        }
        record(
            DiagnosticsCategory.CRASH, "App", "uncaught_exception", "CRASH",
            details = details,
            immediate = true
        )
    }

    fun <T> measureAction(screen: String, actionName: String, block: () -> T): T {
        val start = nanoTimeSource()
        try {
            val result = block()
            recordMeasured(screen, actionName, "SUCCESS", elapsedMs(start))
            return result
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            recordMeasured(screen, actionName, "ERROR", elapsedMs(start), error)
            throw error
        }
    }

    suspend fun <T> measureActionSuspend(screen: String, actionName: String, block: suspend () -> T): T {
        val start = nanoTimeSource()
        try {
            val result = block()
            recordMeasured(screen, actionName, "SUCCESS", elapsedMs(start))
            return result
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            recordMeasured(screen, actionName, "ERROR", elapsedMs(start), error)
            throw error
        }
    }

    private fun recordMeasured(screen: String, actionName: String, status: String, durationMs: Long, error: Exception? = null) {
        val slow = durationMs >= 100L
        val actionCategory = when {
            screen.equals("Vault", ignoreCase = true) -> DiagnosticsCategory.VAULT
            actionName.contains("save", ignoreCase = true) || actionName.contains("autosave", ignoreCase = true) -> DiagnosticsCategory.SAVE
            else -> DiagnosticsCategory.ACTION
        }
        val detail = if (error == null) "" else "exception=${error.javaClass.name}"
        record(actionCategory, screen, actionName, if (slow) "SLOW_$status" else status, durationMs, detail, error != null)
        if (slow) record(DiagnosticsCategory.SLOW, screen, actionName, status, durationMs, detail, error != null)
        if (error != null) recordError(screen, "Measured action failed", error)
    }

    fun recordFrameDuration(durationNanos: Long) {
        if (durationNanos <= 32_000_000L) return
        val durationMs = (durationNanos + 999_999L).coerceAtLeast(0L) / 1_000_000L
        val now = elapsedMillisSource()
        if (now - lastFrameRecordAt < 1_000L) return
        lastFrameRecordAt = now
        record(DiagnosticsCategory.FRAME, "Window", "slow_frame", "JANK", durationMs, "threshold_ms=32")
    }

    fun recordRecompose(componentName: String) {
        if (!BuildConfig.DEBUG) return
        synchronized(lock) {
            val key = when (componentName) {
                "HomeNotes", "NoteCardV3", "NoteReaderEditorScreen", "VoiceMemoPanel" -> componentName
                else -> "Other"
            }
            recomposeCounts[key] = (recomposeCounts[key] ?: 0L) + 1L
            val now = elapsedMillisSource()
            if (now - lastRecomposeFlushAt < 2_000L) return
            lastRecomposeFlushAt = now
            val batch = recomposeCounts.toMap()
            recomposeCounts.clear()
            batch.forEach { (name, count) ->
                appendLocked(DiagnosticsCategory.RECOMPOSE, name, "recompose_batch", "COUNT", null, "count=$count")
            }
            publishLocked()
            scheduleFlushLocked()
        }
    }

    fun recordMemorySnapshot(milestone: String) {
        val context = appContext ?: return
        val manager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val info = ActivityManager.MemoryInfo()
        manager?.getMemoryInfo(info)
        val total = if (info.totalMem > 0L) info.totalMem else Runtime.getRuntime().maxMemory()
        val used = (total - info.availMem.coerceAtLeast(0L)).coerceAtLeast(0L)
        synchronized(lock) {
            memoryUsedMb = used / (1024L * 1024L)
            memoryMaxMb = total / (1024L * 1024L)
            publishLocked()
        }
        record(DiagnosticsCategory.MEM, "App", safeLabel(milestone), "SNAPSHOT", details = "used_mb=${memoryUsedMb} max_mb=${memoryMaxMb}")
    }

    fun recordSystemSnapshot() {
        val context = appContext ?: return
        val powerSave = (context.getSystemService(Context.POWER_SERVICE) as? PowerManager)?.isPowerSaveMode ?: false
        val scale = runCatching {
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
        }.getOrDefault(1f)
        val storage = runCatching { StatFs(context.filesDir.absolutePath).availableBytes / (1024L * 1024L) }.getOrDefault(-1L)
        record(DiagnosticsCategory.PERF, "System", "device_state", "SNAPSHOT", details = "power_save=$powerSave animator_scale=$scale free_storage_mb=$storage")
    }

    fun recordLifecycle(state: String) {
        val boundary = state == "ON_STOP" || state == "ON_PAUSE"
        if (boundary) flushRecompositionBatch()
        record(DiagnosticsCategory.LIFE, "App", safeLabel(state), "OBSERVED", immediate = boundary)
        if (state == "ON_RESUME") ioScope.launch { recordSystemSnapshot() }
    }

    private fun flushRecompositionBatch() {
        synchronized(lock) {
            if (recomposeCounts.isEmpty()) return
            recomposeCounts.forEach { (name, count) ->
                appendLocked(DiagnosticsCategory.RECOMPOSE, name, "recompose_batch", "COUNT", null, "count=$count")
            }
            recomposeCounts.clear()
            publishLocked()
        }
    }

    fun recordColdStartStage(stage: String) {
        val start = appStartNanos
        if (start == 0L) return
        record(DiagnosticsCategory.APP, "Startup", safeLabel(stage), "MEASURED", elapsedMs(start))
    }

    fun recordTrimMemory(level: Int) {
        record(DiagnosticsCategory.MEM, "App", "trim_memory", "LEVEL", details = "level=$level", immediate = level >= 10)
        if (level >= 10) ioScope.launch { recordMemorySnapshot("trim_memory_$level") }
    }

    fun recordSearchMetrics(path: String, resultCount: Int, durationMs: Long) {
        record(DiagnosticsCategory.SEARCH, "Home", "search_complete", "OK", durationMs, "path=${safeLabel(path)} results=${resultCount.coerceAtLeast(0)}")
    }

    fun recordDatabaseCounts(activeNotes: Int, archivedNotes: Int, vaultNotes: Int, tasks: Int, projects: Int, transactions: Int) {
        record(
            DiagnosticsCategory.PERF, "Database", "row_counts", "SNAPSHOT",
            details = "active_notes=${activeNotes.coerceAtLeast(0)} archived_notes=${archivedNotes.coerceAtLeast(0)} vault_notes=${vaultNotes.coerceAtLeast(0)} tasks=${tasks.coerceAtLeast(0)} projects=${projects.coerceAtLeast(0)} transactions=${transactions.coerceAtLeast(0)}"
        )
    }

    fun recordBackupMetrics(format: String, mode: String, noteCount: Int, taskCount: Int, encrypted: Boolean, payloadBytes: Long, durationMs: Long) {
        record(
            DiagnosticsCategory.BACKUP, "Backup", safeLabel(mode), "COMPLETE", durationMs,
            "format=${safeLabel(format)} notes=${noteCount.coerceAtLeast(0)} tasks=${taskCount.coerceAtLeast(0)} encrypted=$encrypted payload_kb=${(payloadBytes.coerceAtLeast(0L) / 1024L)}"
        )
    }

    fun recordAudioMetrics(action: String, permission: String, sampleRate: Int? = null, durationMs: Long? = null, fileBytes: Long? = null, prepareLatencyMs: Long? = null) {
        record(
            DiagnosticsCategory.AUDIO, "Audio", safeLabel(action), "RECORDED", durationMs,
            "permission=${safeLabel(permission)} sample_rate=${sampleRate ?: 0} file_kb=${(fileBytes ?: 0L).coerceAtLeast(0L) / 1024L} prepare_ms=${prepareLatencyMs ?: 0}"
        )
    }

    fun recordImeState(screen: String, visible: Boolean, transitionDurationMs: Long? = null) {
        record(DiagnosticsCategory.LIFE, safeLabel(screen), if (visible) "ime_open" else "ime_closed", "OBSERVED", transitionDurationMs, "visible=$visible")
    }

    @Suppress("UNUSED_PARAMETER")
    fun recordMetric(category: DiagnosticsCategory, screen: String, action: String, status: String, durationMs: Long? = null, details: String = "") {
        record(category, screen, action, status, durationMs, "details_redacted")
    }

    fun entries(category: DiagnosticsCategory? = null): List<DiagnosticsEntry> =
        snapshot.value.entries.filter { category == null || it.category == category }

    fun report(category: DiagnosticsCategory? = null): String {
        val current = snapshot.value
        val body = current.entries.filter { category == null || it.category == category }.joinToString("\n") { it.format() }
        return buildString {
            append("ThoughtsDrafts Diagnostics\n")
            append(current.deviceHeader).append('\n')
            append("Session: ").append(current.sessionId).append('\n')
            append("Events: ").append(current.totalEvents)
            append(" | Pending writes: ").append(current.pendingWrites)
            append(" | Last persisted: ").append(if (current.lastPersistedAt == 0L) "never" else formatTime(current.lastPersistedAt))
            append("\n\n").append(body)
        }
    }

    fun readReport(): String = report()
    fun entryCount(): Int = snapshot.value.totalEvents
    fun lastUpdatedLabel(): String = snapshot.value.lastPersistedAt.takeIf { it > 0L }?.let(::formatTime) ?: "Not saved yet"

    fun flushNow() {
        synchronized(lock) { launchFlushLocked(immediate = true) }
    }

    suspend fun flushNowAndAwait() {
        synchronized(lock) {
            flushJob?.cancel()
            flushJob = null
        }
        persistSnapshot()
        synchronized(lock) {
            if (hasPendingWritesLocked() && persistenceError == null) scheduleFlushLocked()
        }
    }

    fun clear() {
        synchronized(lock) {
            entries.clear()
            ringEncodedBytes = 0
            lastPersistedId = 0L
            persistenceError = null
            pendingClear = true
            publishLocked()
        }
        flushNow()
    }

    private fun record(
        category: DiagnosticsCategory,
        screen: String,
        action: String,
        status: String,
        durationMs: Long? = null,
        details: String = "",
        immediate: Boolean = false
    ) {
        synchronized(lock) {
            appendLocked(category, screen, action, status, durationMs, details)
            publishLocked()
            if (immediate) launchFlushLocked(immediate = true)
            else scheduleFlushLocked()
        }
    }

    private fun appendLocked(
        category: DiagnosticsCategory,
        screen: String,
        action: String,
        status: String,
        durationMs: Long?,
        details: String
    ) {
        val entry = DiagnosticsEntry(
            id = sequence.incrementAndGet(),
            timestamp = System.currentTimeMillis(),
            sessionId = sessionId,
            category = category,
            screen = safeLabel(screen),
            action = safeLabel(action),
            status = safeLabel(status),
            durationMs = durationMs?.coerceAtLeast(0L),
            details = (if ('\n' in details || '\r' in details) details.replace('\n', ' ').replace('\r', ' ') else details).take(2_000)
        )
        entries.addLast(entry)
        ringEncodedBytes += encode(entry).toByteArray(Charsets.UTF_8).size + 1
        while (entries.size > MAX_ENTRIES || ringEncodedBytes > MAX_BYTES) {
            val removed = entries.removeFirst()
            ringEncodedBytes -= encode(removed).toByteArray(Charsets.UTF_8).size + 1
        }
    }

    private fun publishLocked() {
        val copy = entries.toList()
        _snapshot.value = DiagnosticsSnapshot(
            entries = copy,
            sessionId = sessionId,
            deviceHeader = deviceHeader,
            pendingWrites = if (pendingClear) maxOf(1, copy.count { it.id > lastPersistedId }) else copy.count { it.id > lastPersistedId },
            lastPersistedAt = lastPersistedAt,
            persistenceError = persistenceError,
            memoryUsedMb = memoryUsedMb,
            memoryMaxMb = memoryMaxMb
        )
    }

    private fun scheduleFlushLocked() {
        if (!storageReady.isCompleted || flushJob?.isActive == true) return
        launchFlushLocked(immediate = false)
    }

    private fun launchFlushLocked(immediate: Boolean) {
        if (immediate) flushJob?.cancel()
        else if (flushJob?.isActive == true) return
        val scheduledJob = ioScope.launch(start = CoroutineStart.LAZY) {
            val currentJob = coroutineContext[Job]
            if (!immediate) delay(FLUSH_INTERVAL_MS)
            persistSnapshot()
            synchronized(lock) {
                if (flushJob === currentJob) {
                    flushJob = null
                    if (hasPendingWritesLocked() && persistenceError == null) scheduleFlushLocked()
                }
            }
        }
        flushJob = scheduledJob
        scheduledJob.start()
    }

    private fun hasPendingWritesLocked(): Boolean =
        pendingClear || entries.any { it.id > lastPersistedId }

    private suspend fun persistSnapshot() {
        while (true) {
            val morePending = withContext(Dispatchers.IO) {
                writeMutex.withLock {
                    val file = logFile ?: return@withLock false
                    storageReady.await()
                    val batch = synchronized(lock) { entries.toList() }
                    try {
                        file.parentFile?.mkdirs()
                        val text = batch.joinToString("\n") { encode(it) }
                        val temp = File(file.parentFile, file.name + ".tmp")
                        val bytes = text.toByteArray(Charsets.UTF_8)
                        FileOutputStream(temp).use { output ->
                            output.write(bytes)
                            output.fd.sync()
                        }
                        check(temp.renameTo(file)) { "diagnostics_atomic_rename_failed" }
                        synchronized(lock) {
                            lastPersistedId = maxOf(lastPersistedId, batch.maxOfOrNull { it.id } ?: 0L)
                            lastPersistedAt = System.currentTimeMillis()
                            persistenceError = null
                            pendingClear = false
                            publishLocked()
                            hasPendingWritesLocked()
                        }
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (error: Exception) {
                        synchronized(lock) {
                            persistenceError = error.javaClass.simpleName
                            publishLocked()
                        }
                        false
                    }
                }
            }
            if (!morePending) return
            delay(FLUSH_INTERVAL_MS)
        }
    }

    private suspend fun loadExisting() {
        val file = logFile ?: return
        if (!file.isFile) return
        runCatching {
            val lines = file.readLines(Charsets.UTF_8)
            val loaded = lines.mapNotNull(::decode).takeLast(MAX_ENTRIES)
            val requiresTrim = lines.size > MAX_ENTRIES || file.length() > MAX_BYTES
            synchronized(lock) {
                val earlyEvents = entries.toList()
                entries.clear()
                (loaded + earlyEvents).sortedBy { it.id }.takeLast(MAX_ENTRIES).forEach(entries::addLast)
                ringEncodedBytes = entries.sumOf { encode(it).toByteArray(Charsets.UTF_8).size + 1 }
                while (ringEncodedBytes > MAX_BYTES && entries.isNotEmpty()) {
                    val removed = entries.removeFirst()
                    ringEncodedBytes -= encode(removed).toByteArray(Charsets.UTF_8).size + 1
                }
                lastPersistedId = if (requiresTrim) 0L else loaded.maxOfOrNull { it.id } ?: 0L
                sequence.set(maxOf(sequence.get(), lastPersistedId))
                lastPersistedAt = file.lastModified()
                publishLocked()
            }
        }.onFailure {
            synchronized(lock) {
                persistenceError = it.javaClass.simpleName
                publishLocked()
            }
        }
    }

    private fun encode(entry: DiagnosticsEntry): String {
        fun b64(value: String) = Base64.getUrlEncoder().withoutPadding().encodeToString(value.toByteArray(Charsets.UTF_8))
        return listOf(
            entry.id.toString(), entry.timestamp.toString(), b64(entry.sessionId), entry.category.name,
            b64(entry.screen), b64(entry.action), b64(entry.status), entry.durationMs?.toString() ?: "",
            b64(entry.details)
        ).joinToString("\t")
    }

    private fun decode(line: String): DiagnosticsEntry? = runCatching {
        fun dec(value: String) = String(Base64.getUrlDecoder().decode(value), Charsets.UTF_8)
        val p = line.split('\t')
        DiagnosticsEntry(
            id = p[0].toLong(), timestamp = p[1].toLong(), sessionId = dec(p[2]),
            category = DiagnosticsCategory.valueOf(p[3]), screen = dec(p[4]), action = dec(p[5]),
            status = dec(p[6]), durationMs = p[7].takeIf(String::isNotBlank)?.toLong(), details = dec(p[8])
        )
    }.getOrNull()

    private fun buildDeviceHeader(context: Context): String {
        val manager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memory = ActivityManager.MemoryInfo().also { manager?.getMemoryInfo(it) }
        val runtime = Runtime.getRuntime()
        val maxRam = if (memory.totalMem > 0L) memory.totalMem else runtime.maxMemory()
        val usedRam = (maxRam - memory.availMem.coerceAtLeast(0L)).coerceAtLeast(0L)
        val freeStorage = runCatching { StatFs(context.filesDir.absolutePath).availableBytes / (1024L * 1024L) }.getOrDefault(-1L)
        val version = runCatching {
            val info = context.packageManager.getPackageInfo(context.packageName, 0)
            @Suppress("DEPRECATION")
            val code = if (Build.VERSION.SDK_INT >= 28) info.longVersionCode else info.versionCode.toLong()
            "${info.versionName ?: "unknown"} ($code)"
        }.getOrDefault("unknown")
        memoryUsedMb = usedRam / (1024L * 1024L)
        memoryMaxMb = maxRam / (1024L * 1024L)
        return "Device: ${Build.MANUFACTURER} ${Build.MODEL} | Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT}) | App $version | RAM ${memoryUsedMb}/${memoryMaxMb} MB | Free internal storage ${freeStorage} MB"
    }

    private fun safeLabel(value: String): String {
        val output = StringBuilder(minOf(value.length, 80))
        var previousUnderscore = false
        for (character in value) {
            val allowed = character in 'A'..'Z' || character in 'a'..'z' ||
                character in '0'..'9' || character == '.' || character == '_' ||
                character == ':' || character == '/' || character == '-'
            val normalized = if (allowed) character else '_'
            if (normalized == '_' && previousUnderscore) continue
            output.append(normalized)
            previousUnderscore = normalized == '_'
            if (output.length == 80) break
        }
        return output.toString().ifBlank { "unknown" }
    }

    private fun elapsedMs(startNanos: Long): Long =
        ((nanoTimeSource() - startNanos).coerceAtLeast(0L) / 1_000_000L)

    private fun formatTime(time: Long): String =
        SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date(time))

    internal fun flushRecompositionsForTest() {
        synchronized(lock) {
            recomposeCounts.forEach { (name, count) ->
                appendLocked(DiagnosticsCategory.RECOMPOSE, name, "recompose_batch", "COUNT", null, "count=$count")
            }
            recomposeCounts.clear()
            publishLocked()
        }
    }

    internal fun setClockForTest(nanos: () -> Long, millis: () -> Long = { 0L }) {
        nanoTimeSource = nanos
        elapsedMillisSource = millis
    }

    internal fun resetForTest() {
        synchronized(lock) {
            flushJob?.cancel()
            entries.clear()
            ringEncodedBytes = 0
            recomposeCounts.clear()
            sequence.set(0L)
            lastPersistedId = 0L
            lastPersistedAt = 0L
            persistenceError = null
            pendingClear = false
            memoryUsedMb = 0L
            memoryMaxMb = 0L
            appStartNanos = 0L
            nanoTimeSource = { SystemClock.elapsedRealtimeNanos() }
            elapsedMillisSource = { SystemClock.elapsedRealtime() }
            sessionId = "test-session"
            deviceHeader = "Test device"
            logFile = null
            appContext = null
            initialized = false
            publishLocked()
        }
    }
}
