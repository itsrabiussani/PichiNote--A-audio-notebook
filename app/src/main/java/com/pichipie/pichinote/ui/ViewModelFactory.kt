package com.pichipie.pichinote.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.pichipie.pichinote.PichiNoteApp
import com.pichipie.pichinote.ui.screen.detail.RecordingDetailViewModel
import com.pichipie.pichinote.ui.screen.home.HomeViewModel
import com.pichipie.pichinote.ui.screen.library.LibraryViewModel
import com.pichipie.pichinote.ui.screen.recording.RecordingViewModel
import com.pichipie.pichinote.ui.screen.save.SaveRecordingViewModel
import com.pichipie.pichinote.ui.screen.search.SearchViewModel
import com.pichipie.pichinote.ui.screen.settings.SettingsViewModel

/**
 * Factory that constructs all ViewModels using dependencies from [PichiNoteApp].
 */
class ViewModelFactory(private val app: PichiNoteApp) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = when {
        modelClass.isAssignableFrom(HomeViewModel::class.java) ->
            HomeViewModel(app.recordingRepository, app.preferences) as T

        modelClass.isAssignableFrom(RecordingViewModel::class.java) ->
            RecordingViewModel() as T

        modelClass.isAssignableFrom(SaveRecordingViewModel::class.java) ->
            SaveRecordingViewModel(app.recordingRepository, app.categoryRepository, app.fileHelper) as T

        modelClass.isAssignableFrom(RecordingDetailViewModel::class.java) ->
            RecordingDetailViewModel(app.recordingRepository, app.fileHelper) as T

        modelClass.isAssignableFrom(SearchViewModel::class.java) ->
            SearchViewModel(app.recordingRepository) as T

        modelClass.isAssignableFrom(LibraryViewModel::class.java) ->
            LibraryViewModel(app.recordingRepository, app.categoryRepository) as T

        modelClass.isAssignableFrom(SettingsViewModel::class.java) ->
            SettingsViewModel(
                preferences = app.preferences,
                pinManager   = app.pinManager,
                recordingRepository = app.recordingRepository,
                fileHelper   = app.fileHelper,
                context      = app
            ) as T

        else -> throw IllegalArgumentException("Unknown ViewModel: ${modelClass.name}")
    }
}
