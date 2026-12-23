package org.gitakosha.android.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.gitakosha.android.data.RemoteVerseRepository
import org.gitakosha.android.data.VerseDetail
import org.gitakosha.android.data.VerseRepository
import retrofit2.HttpException

data class HomeUiState(
    val loading: Boolean = true,
    val verse: VerseDetail? = null,
    val error: String? = null,
)

class HomeViewModel(
    private val repository: VerseRepository,
) : ViewModel() {
    constructor() : this(RemoteVerseRepository())

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun retry() {
        load()
    }

    private fun load() {
        viewModelScope.launch {
            _uiState.value = HomeUiState(loading = true)
            _uiState.value = try {
                HomeUiState(loading = false, verse = repository.verseOfTheDay())
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                HomeUiState(loading = false, error = error.toUserMessage())
            }
        }
    }
}

private fun Exception.toUserMessage(): String = when (this) {
    is IOException -> "Could not reach the Gitakosha API. Check your connection and try again."
    is HttpException -> if (code() == 429) {
        "Too many requests. Please wait a moment and try again."
    } else {
        "The API returned an error (HTTP ${code()})."
    }
    else -> message ?: "The verse could not be loaded."
}
