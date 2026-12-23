package org.gitakosha.android.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.gitakosha.android.data.GitaData
import org.gitakosha.android.data.GitaRepository
import org.gitakosha.android.data.GitaVerse

enum class AppTab { VERSES, CHAPTERS, GLOSSARY, POPULAR, ABOUT }

enum class GlossarySegment { GLOSSARY, THEMES }

val ReadingScales = listOf(0.9f, 1.0f, 1.15f, 1.3f)

data class GitakoshaUiState(
    val loading: Boolean = true,
    val error: String? = null,
    val data: GitaData? = null,
    val tab: AppTab = AppTab.VERSES,
    val verseId: String = "BG-01-001",
    val darkTheme: Boolean? = null,
    val readingScaleIndex: Int = 1,
    val drawerOpen: Boolean = false,
    val searchOpen: Boolean = false,
    val filterSheetOpen: Boolean = false,
    val glossarySegment: GlossarySegment = GlossarySegment.GLOSSARY,
    val browseChapter: Int = 1,
    val browseSpeaker: String? = null,
    val browseScopeAll: Boolean = false,
    val searchQuery: String = "",
    val searchSpeaker: String? = null,
    val searchScopeAll: Boolean = true,
    val readerResetKey: Int = 0,
) {
    val readingScale: Float get() = ReadingScales[readingScaleIndex.coerceIn(ReadingScales.indices)]
    val verse: GitaVerse? get() = data?.verse(verseId) ?: data?.verses?.firstOrNull()
    val chapter: Int get() = verse?.c ?: 1
}

class GitakoshaViewModel(
    private val repository: GitaRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(GitakoshaUiState())
    val uiState: StateFlow<GitakoshaUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun retry() {
        load()
    }

    private fun load() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(loading = true, error = null)
            try {
                val data = repository.load()
                val firstId = if (data.verse("BG-01-001") != null) {
                    "BG-01-001"
                } else {
                    data.verses.firstOrNull()?.id.orEmpty()
                }
                val firstChapter = data.verse(firstId)?.c ?: 1
                _uiState.value = _uiState.value.copy(
                    loading = false,
                    error = null,
                    data = data,
                    verseId = firstId,
                    browseChapter = firstChapter,
                )
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _uiState.value = _uiState.value.copy(
                    loading = false,
                    error = error.toUserMessage(),
                )
            }
        }
    }

    fun selectTab(tab: AppTab) {
        _uiState.value = _uiState.value.copy(
            tab = tab,
            drawerOpen = false,
            searchOpen = false,
            filterSheetOpen = false,
        )
    }

    fun openVerse(id: String) {
        val verse = _uiState.value.data?.verse(id) ?: return
        _uiState.value = _uiState.value.copy(
            tab = AppTab.VERSES,
            verseId = verse.id,
            browseChapter = verse.c,
            drawerOpen = false,
            searchOpen = false,
            filterSheetOpen = false,
            readerResetKey = _uiState.value.readerResetKey + 1,
        )
    }

    fun previousVerse() {
        val state = _uiState.value
        val previous = state.data?.previousVerse(state.verseId) ?: return
        openVerse(previous.id)
    }

    fun nextVerse() {
        val state = _uiState.value
        val next = state.data?.nextVerse(state.verseId) ?: return
        openVerse(next.id)
    }

    fun openDrawer() {
        _uiState.value = _uiState.value.copy(
            drawerOpen = true,
            searchOpen = false,
            filterSheetOpen = false,
        )
    }

    fun closeDrawer() {
        _uiState.value = _uiState.value.copy(drawerOpen = false)
    }

    fun openSearch() {
        _uiState.value = _uiState.value.copy(
            drawerOpen = false,
            searchOpen = true,
            filterSheetOpen = false,
        )
    }

    fun closeSearch() {
        _uiState.value = _uiState.value.copy(searchOpen = false)
    }

    fun updateSearchQuery(query: String) {
        _uiState.value = _uiState.value.copy(searchQuery = query)
    }

    fun clearSearchQuery() {
        _uiState.value = _uiState.value.copy(searchQuery = "")
    }

    fun setSearchScopeAll(scopeAll: Boolean) {
        _uiState.value = _uiState.value.copy(searchScopeAll = scopeAll)
    }

    fun setSearchSpeaker(speaker: String?) {
        _uiState.value = _uiState.value.copy(searchSpeaker = speaker)
    }

    fun openFilterSheet() {
        _uiState.value = _uiState.value.copy(
            drawerOpen = false,
            searchOpen = false,
            filterSheetOpen = true,
        )
    }

    fun closeFilterSheet() {
        _uiState.value = _uiState.value.copy(filterSheetOpen = false)
    }

    fun applyFilters() {
        _uiState.value = _uiState.value.copy(
            filterSheetOpen = false,
            drawerOpen = true,
        )
    }

    fun clearFilters() {
        _uiState.value = _uiState.value.copy(
            browseChapter = _uiState.value.chapter,
            browseSpeaker = null,
            browseScopeAll = false,
            readingScaleIndex = 1,
        )
    }

    fun setBrowseChapter(chapter: Int) {
        _uiState.value = _uiState.value.copy(
            browseChapter = chapter,
            browseScopeAll = false,
        )
    }

    fun setBrowseSpeaker(speaker: String?) {
        _uiState.value = _uiState.value.copy(browseSpeaker = speaker)
    }

    fun setBrowseScopeAll(scopeAll: Boolean) {
        _uiState.value = _uiState.value.copy(browseScopeAll = scopeAll)
    }

    fun setDarkTheme(dark: Boolean) {
        _uiState.value = _uiState.value.copy(darkTheme = dark)
    }

    fun increaseReadingScale() {
        val index = (_uiState.value.readingScaleIndex + 1).coerceAtMost(ReadingScales.lastIndex)
        _uiState.value = _uiState.value.copy(readingScaleIndex = index)
    }

    fun decreaseReadingScale() {
        val index = (_uiState.value.readingScaleIndex - 1).coerceAtLeast(0)
        _uiState.value = _uiState.value.copy(readingScaleIndex = index)
    }

    fun setReadingScaleIndex(index: Int) {
        _uiState.value = _uiState.value.copy(
            readingScaleIndex = index.coerceIn(ReadingScales.indices),
        )
    }

    fun setGlossarySegment(segment: GlossarySegment) {
        _uiState.value = _uiState.value.copy(glossarySegment = segment)
    }
}

private fun Exception.toUserMessage(): String = when (this) {
    is IOException -> "Could not load the bundled Gitakosha edition. Check the installation and try again."
    else -> message ?: "The Gitakosha edition could not be loaded."
}
