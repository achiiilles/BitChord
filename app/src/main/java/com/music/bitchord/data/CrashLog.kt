package com.music.bitchord.data

import android.content.Context
import android.util.Log
import java.io.File

/**
 * #278: developer-only capture of the last crash, for chasing the bugs that
 * cannot be reproduced from the code alone (the album page closing when it
 * opens, the album info that never arrives).
 *
 * [install] swaps the process's uncaught-exception handler for one that
 * writes the stack trace to `filesDir/last-crash.txt` before delegating to
 * the previous handler (so the system dialog and logcat still happen). It is
 * only meant to be called from a debug build (BuildConfig.DEBUG), which is
 * also what the CI installs (`assembleDevDebug`); a release APK never calls
 * it, so end users never get it. There is no UI: a developer reads the trace
 * with [last] (or logcat) and can then clear it with [clear].
 *
 * The file keeps only the most recent crash, capped at [MAX_CHARS].
 */
object CrashLog {
    private const val FILE_NAME = "last-crash.txt"
    private const val MAX_CHARS = 64_000
    private const val TAG = "BitChordCrash"

    @Volatile private var installed = false

    fun install(context: Context) {
        if (installed) return
        installed = true
        val app = context.applicationContext
        // Se a execução anterior caiu, o rastro já fica no logcat ao instalar.
        last(app)?.let { Log.e(TAG, "previous crash: $it") }
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            runCatching { write(app, thread, error) }
            previous?.uncaughtException(thread, error)
        }
    }

    /** O último erro guardado (texto), ou null se não houve nenhum. */
    fun last(context: Context): String? = runCatching {
        File(context.filesDir, FILE_NAME).takeIf { it.isFile }?.readText()?.takeIf { it.isNotBlank() }
    }.getOrNull()

    fun clear(context: Context) {
        runCatching { File(context.filesDir, FILE_NAME).delete() }
    }

    private fun write(context: Context, thread: Thread, error: Throwable) {
        val text = buildString {
            append("thread: ").append(thread.name).append('\n')
            append(Log.getStackTraceString(error))
        }.take(MAX_CHARS)
        runCatching { File(context.filesDir, FILE_NAME).writeText(text) }
        Log.e(TAG, "crash saved: $text")
    }
}
