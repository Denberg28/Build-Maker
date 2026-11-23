package com.denberg28.buildmaker

import android.app.Application
import com.denberg28.buildmaker.data.LocalProjectRepository
import java.io.File

// App — Process-scoped entry point owning the local Build Maker storage root
class BuildMakerApp : Application() {

    lateinit var repository: LocalProjectRepository
        private set

    override fun onCreate() {
        super.onCreate()
        repository = LocalProjectRepository(File(filesDir, "build_maker"))
    }
}
