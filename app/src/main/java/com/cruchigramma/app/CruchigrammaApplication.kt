package com.cruchigramma.app

import android.app.Application
import androidx.room.Room
import com.cruchigramma.app.data.local.AssetPuzzleLoader
import com.cruchigramma.app.data.local.CruchigrammaDatabase
import com.cruchigramma.app.data.local.SettingsDataStore
import com.cruchigramma.app.data.repository.CrosswordRepository
import com.cruchigramma.app.feedback.SoundEffectsPlayer
import com.cruchigramma.app.games.common.ArcadeProgressStore
import com.cruchigramma.app.games.common.WordBankProvider

class AppContainer(application: Application) {
    private val database: CruchigrammaDatabase = Room.databaseBuilder(
        application,
        CruchigrammaDatabase::class.java,
        "cruchigramma.db"
    ).build()

    val assetLoader = AssetPuzzleLoader(application)
    val settingsDataStore = SettingsDataStore(application)
    val soundEffectsPlayer = SoundEffectsPlayer()
    val arcadeProgressStore = ArcadeProgressStore(application)
    val wordBankProvider = WordBankProvider(assetLoader)

    val repository = CrosswordRepository(
        puzzleDao = database.puzzleDao(),
        progressDao = database.progressDao(),
        assetLoader = assetLoader
    )
}

class CruchigrammaApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
