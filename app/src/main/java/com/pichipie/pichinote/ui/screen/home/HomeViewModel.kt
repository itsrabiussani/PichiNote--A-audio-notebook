package com.pichipie.pichinote.ui.screen.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pichipie.pichinote.data.model.RecordingWithDetails
import com.pichipie.pichinote.data.preferences.AppPreferences
import com.pichipie.pichinote.data.repository.RecordingRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class HomeViewModel(
    private val repository: RecordingRepository,
    private val preferences: AppPreferences
) : ViewModel() {

    // ── User profile ─────────────────────────────────────────────────────────
    val userName: StateFlow<String> = preferences.userName
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), "")

    val userAvatarPath: StateFlow<String?> = preferences.userAvatarPath
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    // ── Live clock (updates every second) ────────────────────────────────────
    private val _clockText = MutableStateFlow(currentTime12h())
    val clockText: StateFlow<String> = _clockText.asStateFlow()

    private val _greetingEmoji = MutableStateFlow(greetingEmoji())
    val greetingEmoji: StateFlow<String> = _greetingEmoji.asStateFlow()

    private val _greetingWord = MutableStateFlow(greetingWord())
    val greetingWord: StateFlow<String> = _greetingWord.asStateFlow()

    init {
        viewModelScope.launch {
            while (true) {
                _clockText.value    = currentTime12h()
                _greetingEmoji.value = greetingEmoji()
                _greetingWord.value  = greetingWord()
                delay(1_000)
            }
        }
    }

    // ── Recordings ───────────────────────────────────────────────────────────
    val recentRecordings: StateFlow<List<RecordingWithDetails>> = repository.observeAll()
        .map { it.take(10) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val totalCount: StateFlow<Int> = repository.observeCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    /** Total duration of all recordings in milliseconds */
    val totalDurationMs: StateFlow<Long> = repository.observeAll()
        .map { list -> list.sumOf { it.recording.durationMs } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0L)

    fun deleteRecording(recording: com.pichipie.pichinote.data.model.Recording) {
        viewModelScope.launch { repository.delete(recording) }
    }

    fun toggleFavorite(id: String, current: Boolean) {
        viewModelScope.launch { repository.setFavorite(id, !current) }
    }

    // ── Helpers ──────────────────────────────────────────────────────────────

    private fun currentTime12h(): String =
        SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date())

    private fun greetingEmoji(): String {
        val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
        return when (hour) {
            in 5..11  -> "🌅"
            in 12..16 -> "☀️"
            in 17..20 -> "🌇"
            else      -> "🌙"
        }
    }

    private fun greetingWord(): String {
        val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
        return when (hour) {
            in 5..11  -> "Good morning"
            in 12..16 -> "Good afternoon"
            in 17..20 -> "Good evening"
            else      -> "Good night"
        }
    }
}
