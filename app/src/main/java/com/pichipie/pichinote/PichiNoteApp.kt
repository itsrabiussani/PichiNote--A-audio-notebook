package com.pichipie.pichinote

import android.app.Application
import com.pichipie.pichinote.data.crypto.CryptoManager
import com.pichipie.pichinote.data.crypto.EncryptedFileHelper
import com.pichipie.pichinote.data.db.PichiNoteDatabase
import com.pichipie.pichinote.data.preferences.AppPreferences
import com.pichipie.pichinote.data.repository.CategoryRepository
import com.pichipie.pichinote.data.repository.RecordingRepository
import com.pichipie.pichinote.security.AppLockManager
import com.pichipie.pichinote.security.BiometricHelper
import com.pichipie.pichinote.security.PinManager

/**
 * Application class — manual dependency graph (no Hilt, minimal deps).
 *
 * All singletons are lazily initialized and injected into ViewModels
 * via [ViewModelFactory] passed through the NavGraph.
 */
class PichiNoteApp : Application() {

    // ── Core singletons ───────────────────────────────────────────────────────

    val database: PichiNoteDatabase by lazy {
        PichiNoteDatabase.getInstance(this)
    }

    val preferences: AppPreferences by lazy {
        AppPreferences(this)
    }

    val cryptoManager: CryptoManager by lazy {
        CryptoManager()
    }

    val fileHelper: EncryptedFileHelper by lazy {
        EncryptedFileHelper(this, cryptoManager)
    }

    val recordingRepository: RecordingRepository by lazy {
        RecordingRepository(
            recordingDao = database.recordingDao(),
            tagDao       = database.tagDao(),
            fileHelper   = fileHelper
        )
    }

    val categoryRepository: CategoryRepository by lazy {
        CategoryRepository(database.categoryDao())
    }

    val pinManager: PinManager by lazy {
        PinManager(this)
    }

    val biometricHelper: BiometricHelper by lazy {
        BiometricHelper(this)
    }

    override fun onCreate() {
        super.onCreate()
        // Ensure Keystore key exists (creates it if not)
        cryptoManager.getOrCreateKey(CryptoManager.AUDIO_KEY_ALIAS)
        // Clean up any leftover temp files from previous sessions
        fileHelper.clearTempFiles()
        // Initialize App Lock state
        AppLockManager.init(this, preferences)
    }
}
