package com.denberg28.buildmaker

import android.app.Application
import com.denberg28.buildmaker.data.SaveRepository
import java.io.File

// App — Process-scoped entry point owning the local Ashen Sanctuary save storage root
class BuildMakerApp : Application() {

    lateinit var saveRepository: SaveRepository
        private set

    override fun onCreate() {
        super.onCreate()
        saveRepository = SaveRepository(File(filesDir, "ashen_sanctuary"))
    }
}
