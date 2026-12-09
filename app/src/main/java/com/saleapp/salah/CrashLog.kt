package com.saleapp.salah

import android.content.Context

/** Saves the last crash to a file so the next launch can show it on screen. */
object CrashLog {
    private const val FILE = "crash.txt"

    fun install(ctx: Context) {
        val app = ctx.applicationContext
        val old = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { t, e ->
            try {
                app.openFileOutput(FILE, Context.MODE_PRIVATE).use { it.write(android.util.Log.getStackTraceString(e).toByteArray()) }
            } catch (e: Exception) { }
            old?.uncaughtException(t, e)
        }
    }

    fun read(ctx: Context): String? = try { ctx.openFileInput(FILE).bufferedReader().readText() } catch (e: Exception) { null }

    fun clear(ctx: Context) { ctx.deleteFile(FILE) }
}
