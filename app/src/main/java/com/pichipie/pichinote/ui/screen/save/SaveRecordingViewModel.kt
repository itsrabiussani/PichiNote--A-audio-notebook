package com.pichipie.pichinote.ui.screen.save

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pichipie.pichinote.data.crypto.EncryptedFileHelper
import com.pichipie.pichinote.data.model.Category
import com.pichipie.pichinote.data.model.Recording
import com.pichipie.pichinote.data.model.Tag
import com.pichipie.pichinote.data.repository.CategoryRepository
import com.pichipie.pichinote.data.repository.RecordingRepository
import com.pichipie.pichinote.util.AudioQuality
import com.pichipie.pichinote.util.DateFormatter
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.io.File

class SaveRecordingViewModel(
    private val recordingRepository: RecordingRepository,
    private val categoryRepository: CategoryRepository,
    private val fileHelper: EncryptedFileHelper
) : ViewModel() {

    val categories: StateFlow<List<Category>> = categoryRepository.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _saveComplete = MutableStateFlow(false)
    val saveComplete: StateFlow<Boolean> = _saveComplete.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    /**
     * Encrypts the temp audio file and saves the recording metadata to the DB.
     */
    fun save(
        tempFilePath: String,
        durationMs: Long,
        quality: AudioQuality,
        title: String,
        categoryId: String?,
        tagIds: List<String>,
        notes: String
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            try {
                val tempFile = File(tempFilePath)
                if (!tempFile.exists()) {
                    _error.value = "Recording file not found."
                    _isSaving.value = false
                    return@launch
                }

                // Generate a unique ID for this recording
                val id = java.util.UUID.randomUUID().toString()

                // Encrypt and move to permanent location
                val encryptedFile = fileHelper.encryptAudioFile(
                    sourceFile  = tempFile,
                    recordingId = id,
                    extension   = quality.extension
                )

                if (encryptedFile == null) {
                    _error.value = "Encryption failed. Recording was not saved."
                    _isSaving.value = false
                    return@launch
                }

                val now = System.currentTimeMillis()
                val recording = Recording(
                    id            = id,
                    title         = title.ifBlank { DateFormatter.defaultRecordingTitle(now) },
                    filePath      = encryptedFile.absolutePath,
                    createdAt     = now,
                    modifiedAt    = now,
                    durationMs    = durationMs,
                    fileSizeBytes = encryptedFile.length(),
                    audioFormat   = quality.extension,
                    sampleRate    = quality.sampleRate,
                    bitRate       = quality.bitRate,
                    channels      = quality.channels,
                    categoryId    = categoryId,
                    notes         = notes.ifBlank { null },
                    qualityPreset = quality.name
                )

                recordingRepository.save(recording)
                if (tagIds.isNotEmpty()) {
                    recordingRepository.setTagsForRecording(id, tagIds)
                }

                _saveComplete.value = true
            } catch (e: Exception) {
                _error.value = "Failed to save: ${e.message}"
            } finally {
                _isSaving.value = false
            }
        }
    }

    fun discardTempFile(tempFilePath: String) {
        File(tempFilePath).delete()
    }
}
