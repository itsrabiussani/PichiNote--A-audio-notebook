package com.pichipie.pichinote.ui.screen.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pichipie.pichinote.data.model.Category
import com.pichipie.pichinote.data.model.RecordingWithDetails
import com.pichipie.pichinote.data.repository.CategoryRepository
import com.pichipie.pichinote.data.repository.RecordingRepository
import com.pichipie.pichinote.data.repository.SortOrder
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

enum class LibraryTab { ALL, FAVORITES, ARCHIVED, CATEGORIES }

class LibraryViewModel(
    private val recordingRepository: RecordingRepository,
    private val categoryRepository: CategoryRepository
) : ViewModel() {

    private val _activeTab = MutableStateFlow(LibraryTab.ALL)
    val activeTab: StateFlow<LibraryTab> = _activeTab.asStateFlow()

    private val _sortOrder = MutableStateFlow(SortOrder.NEWEST)
    val sortOrder: StateFlow<SortOrder> = _sortOrder.asStateFlow()

    private val _selectedCategoryId = MutableStateFlow<String?>(null)
    val selectedCategoryId: StateFlow<String?> = _selectedCategoryId.asStateFlow()

    val categories: StateFlow<List<Category>> = categoryRepository.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val recordings: StateFlow<List<RecordingWithDetails>> = combine(
        _activeTab, _sortOrder, _selectedCategoryId
    ) { tab, sort, catId -> Triple(tab, sort, catId) }
        .flatMapLatest { (tab, sort, catId) ->
            when (tab) {
                LibraryTab.ALL        -> recordingRepository.observeSorted(sort)
                LibraryTab.FAVORITES  -> recordingRepository.observeFavorites()
                LibraryTab.ARCHIVED   -> recordingRepository.observeArchived()
                LibraryTab.CATEGORIES -> if (catId != null)
                    recordingRepository.observeByCategory(catId)
                else
                    flowOf(emptyList())
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun setTab(tab: LibraryTab) { _activeTab.value = tab }
    fun setSortOrder(order: SortOrder) { _sortOrder.value = order }
    fun selectCategory(id: String?) { _selectedCategoryId.value = id }

    fun toggleFavorite(id: String, current: Boolean) {
        viewModelScope.launch { recordingRepository.setFavorite(id, !current) }
    }

    fun delete(recording: com.pichipie.pichinote.data.model.Recording) {
        viewModelScope.launch { recordingRepository.delete(recording) }
    }
}
