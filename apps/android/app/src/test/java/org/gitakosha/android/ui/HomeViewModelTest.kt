package org.gitakosha.android.ui

import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.gitakosha.android.data.VerseDetail
import org.gitakosha.android.data.VerseRepository
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {
    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun load_success_showsVerseOfTheDay() = runTest(testDispatcher) {
        val verse = VerseDetail(id = "BG-02-047", chapterId = 2, number = 47)
        val viewModel = HomeViewModel(FakeRepository { verse })

        val state = viewModel.uiState.value

        assertFalse(state.loading)
        assertEquals(verse, state.verse)
        assertNull(state.error)
    }

    @Test
    fun load_failure_showsRetryableError() = runTest(testDispatcher) {
        val viewModel = HomeViewModel(FakeRepository { throw IOException("offline") })

        val state = viewModel.uiState.value

        assertFalse(state.loading)
        assertNull(state.verse)
        assertTrue(state.error?.contains("Could not reach") == true)
    }

    @Test
    fun retry_loadsAgainAfterFailure() = runTest(testDispatcher) {
        val verse = VerseDetail(id = "BG-02-047", chapterId = 2, number = 47)
        var attempts = 0
        val viewModel = HomeViewModel(
            FakeRepository {
                attempts += 1
                if (attempts == 1) throw IOException("offline") else verse
            },
        )
        assertTrue(viewModel.uiState.value.error != null)

        viewModel.retry()

        assertEquals(verse, viewModel.uiState.value.verse)
        assertNull(viewModel.uiState.value.error)
    }

    private class FakeRepository(
        private val result: suspend () -> VerseDetail,
    ) : VerseRepository {
        override suspend fun verseOfTheDay(): VerseDetail = result()
    }
}
