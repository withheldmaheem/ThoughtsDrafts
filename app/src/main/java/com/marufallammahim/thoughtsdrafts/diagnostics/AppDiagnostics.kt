package com.marufallammahim.thoughtsdrafts.diagnostics

import android.content.Context
import android.os.Build
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** Offline bounded diagnostics. Callers must supply metadata only, never private user content. */
object AppDiagnostics {
    private const val MAX_ENTRIES = 200
    private const val MAX_BYTES = 128 * 1024
    private const val SEPARATOR = "\n--- ENTRY ---\n"
    private val lock = Any()
    private val entries = ArrayDeque<String>()
    private val pendingEntries = ArrayDeque<String>()
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    @Volatile private var initializationJob: Job? = null
    @Volatile private var initialized = false
    private var clearRequestedBeforeLoad = false
    @Volatile private var lastUpdated = 0L
    private var logFile: java.io.File? = null
    private var appVersion = "unknown"

    fun init(context: Context) {
        synchronized(lock) {
            if (initialized) return
            val app = context.applicationContext
            logFile = java.io.File(java.io.File(app.filesDir, "diagnostics"), "crash_and_error_log.txt")
            appVersion = try {
                val info = app.packageManager.getPackageInfo(app.packageName, 0)
                @Suppress("DEPRECATION")
                val versionCode = if (Build.VERSION.SDK_INT >= 28) info.longVersionCode else info.versionCode.toLong()
                "${info.versionName ?: "unknown"} ($versionCode)"
            } catch (_: Exception) { "unknown" }
            initializationJob = ioScope.launch {
                synchronized(lock) {
                    if (!initialized) {
                        if (!clearRequestedBeforeLoad) loadLocked()
                        initialized = true
                    }
                }
            }
            val previous = Thread.getDefaultUncaughtExceptionHandler()
            Thread.setDefaultUncaughtExceptionHandler { thread, error ->
                try {
                    val trace = StringWriter().also { error.printStackTrace(PrintWriter(it)) }.toString()
                    val writer = Thread({
                        synchronized(lock) {
                            ensureLoadedLocked()
                            appendLocked(
                                "${timestamp()} | CRASH | version=$appVersion | api=${Build.VERSION.SDK_INT} | " +
                                    "device=${Build.MANUFACTURER}/${Build.MODEL} | thread=${thread.name} | " +
                                    "exception=${error.javaClass.name}: ${error.message ?: "(no message)"}\n$trace"
                            )
                            persistLocked()
                        }
                    }, "thoughtsdrafts-crash-log-writer").apply { isDaemon = true }
                    writer.start()
                    writer.join(1_500L)
                } catch (persistenceError: Exception) {
                    android.util.Log.e("ThoughtsDraftsDiagnostics", "Could not persist crash report", persistenceError)
                }
                previous?.uncaughtException(thread, error)
            }
        }
    }

    fun recordEvent(source: String, message: String) =
        append("EVENT | ${sanitize(source)} | ${sanitize(message)}")

    fun recordError(source: String, message: String, throwable: Throwable? = null) {
        val trace = throwable?.let { StringWriter().also { writer -> it.printStackTrace(PrintWriter(writer)) }.toString() }.orEmpty()
        append("ERROR | ${sanitize(source)} | ${sanitize(message)}" + if (trace.isBlank()) "" else "\n$trace")
    }

    fun readReport(): String = synchronized(lock) {
        (entries + pendingEntries).joinToString(SEPARATOR)
    }

    fun entryCount(): Int = synchronized(lock) { entries.size + pendingEntries.size }

    fun lastUpdatedLabel(): String = synchronized(lock) {
        if (lastUpdated == 0L) "No entries" else SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date(lastUpdated))
    }

    fun clear() {
        synchronized(lock) {
            entries.clear()
            pendingEntries.clear()
            lastUpdated = System.currentTimeMillis()
            clearRequestedBeforeLoad = !initialized && logFile != null
        }
        ioScope.launch {
            initializationJob?.join()
            synchronized(lock) {
                persistLocked()
            }
        }
    }

    private fun append(value: String) {
        val entry = "${timestamp()} | $value"
        synchronized(lock) {
            if (!initialized && logFile != null) pendingEntries.addLast(entry)
            else appendLocked(entry)
        }
        ioScope.launch {
            initializationJob?.join()
            synchronized(lock) {
                ensureLoadedLocked()
                while (pendingEntries.isNotEmpty()) appendLocked(pendingEntries.removeFirst())
                persistLocked()
            }
        }
    }

    private fun appendLocked(value: String) {
        entries.addLast(value)
        while (entries.isNotEmpty() && (entries.size > MAX_ENTRIES || encodedSizeLocked() > MAX_BYTES)) entries.removeFirst()
        lastUpdated = System.currentTimeMillis()
    }

    private fun encodedSizeLocked(): Int = entries.sumOf { it.toByteArray(Charsets.UTF_8).size + SEPARATOR.length }

    private fun ensureLoadedLocked() {
        if (!initialized && logFile != null) {
            if (!clearRequestedBeforeLoad) loadLocked()
            initialized = true
        }
    }

    private fun loadLocked() {
        val file = logFile ?: return
        if (!file.isFile) return
        try {
            file.readText(Charsets.UTF_8).split(SEPARATOR).filter(String::isNotBlank).takeLast(MAX_ENTRIES).forEach(entries::addLast)
            while (entries.isNotEmpty() && encodedSizeLocked() > MAX_BYTES) entries.removeFirst()
            lastUpdated = file.lastModified()
        } catch (_: Exception) { entries.clear() }
    }

    private fun persistLocked() {
        val file = logFile ?: return
        try {
            file.parentFile?.mkdirs()
            file.writeText(entries.joinToString(SEPARATOR), Charsets.UTF_8)
        } catch (persistenceError: Exception) {
            android.util.Log.w("ThoughtsDraftsDiagnostics", "Could not persist diagnostics", persistenceError)
        }
    }

    private fun timestamp(): String = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US).format(Date())
    private fun sanitize(value: String): String = value.replace(Regex("[\\r\\n]+"), " ").take(500)
}
