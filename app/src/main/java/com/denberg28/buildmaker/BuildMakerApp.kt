package com.denberg28.buildmaker

import android.app.Application
import com.denberg28.buildmaker.data.SaveRepository
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter

// App — Process-scoped entry point owning local save storage and diagnostic crash capture
class BuildMakerApp : Application() {

    lateinit var saveRepository: SaveRepository
        private set

    override fun onCreate() {
        super.onCreate()
        val root = File(filesDir, "ashen_sanctuary").apply { mkdirs() }
        saveRepository = SaveRepository(root)

        val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching {
                val sw = StringWriter()
                throwable.printStackTrace(PrintWriter(sw))
                File(root, "last_crash.txt").writeText(
                    "Thread: ${thread.name}\n${sw.toString().take(4096)}",
                    Charsets.UTF_8
                )
            }
            previousHandler?.uncaughtException(thread, throwable)
        }
    }
}
