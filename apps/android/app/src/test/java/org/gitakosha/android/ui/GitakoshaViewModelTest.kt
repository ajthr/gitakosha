package org.gitakosha.android.ui

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.gitakosha.android.data.GitaData
import org.gitakosha.android.data.GitaRepository
import org.gitakosha.android.data.ReadingPreferences
import org.gitakosha.android.data.ReadingPreferencesStore
import org.gitakosha.android.data.loadBundledData
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class GitakoshaViewModelTest {
    private val testDispatcher = UnconfinedTestDispatcher()
    private val data: GitaData by lazy { loadBundledData() }

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel(preferences: FakeReadingPreferences = FakeReadingPreferences()): GitakoshaViewModel =
        GitakoshaViewModel(FakeRepository(data), preferences)

    @Test
    fun load_populatesBundledEditionAndFirstVerse() = runTest(testDispatcher) {
        val vm = viewModel()
        val state = vm.uiState.value
        assertFalse(state.loading)
        assertNull(state.error)
        assertNotNull(state.data)
        assertEquals("BG-01-001", state.verseId)
        assertEquals(1, state.browseChapter)
        assertEquals(AppTab.VERSES, state.tab)
    }

    @Test
    fun loadFailure_exposesRetryableError() = runTest(testDispatcher) {
        val vm = GitakoshaViewModel(
            FakeRepository(error = IllegalStateException("broken asset")),
            FakeReadingPreferences(),
        )
        val state = vm.uiState.value
        assertFalse(state.loading)
        assertFalse(state.error.isNullOrBlank())
        assertNull(state.data)
    }

    @Test
    fun openVerse_switchesTabUpdatesChapterAndClosesOverlays() = runTest(testDispatcher) {
        val vm = viewModel()
        vm.openDrawer()
        assertTrue(vm.uiState.value.drawerOpen)
        val before = vm.uiState.value.readerResetKey

        vm.openVerse("BG-02-047")

        val state = vm.uiState.value
        assertEquals(AppTab.VERSES, state.tab)
        assertEquals("BG-02-047", state.verseId)
        assertEquals(2, state.browseChapter)
        assertFalse(state.drawerOpen)
        assertFalse(state.searchOpen)
        assertFalse(state.filterSheetOpen)
        assertEquals(before + 1, state.readerResetKey)
    }

    @Test
    fun pager_navigatesAdjacentVersesAndStopsAtEnds() = runTest(testDispatcher) {
        val vm = viewModel()
        vm.previousVerse()
        assertEquals("BG-01-001", vm.uiState.value.verseId)

        vm.nextVerse()
        assertEquals("BG-01-002", vm.uiState.value.verseId)

        vm.previousVerse()
        assertEquals("BG-01-001", vm.uiState.value.verseId)
    }

    @Test
    fun overlays_areMutuallyExclusiveAndBackClosingWorks() = runTest(testDispatcher) {
        val vm = viewModel()
        vm.openDrawer()
        vm.openSearch()
        assertFalse(vm.uiState.value.drawerOpen)
        assertTrue(vm.uiState.value.searchOpen)

        vm.openFilterSheet()
        assertFalse(vm.uiState.value.searchOpen)
        assertTrue(vm.uiState.value.filterSheetOpen)

        vm.applyFilters()
        assertFalse(vm.uiState.value.filterSheetOpen)
        assertTrue(vm.uiState.value.drawerOpen)

        vm.closeDrawer()
        assertFalse(vm.uiState.value.drawerOpen)
    }

    @Test
    fun browseFilters_updateCountAndClearToCurrentChapter() = runTest(testDispatcher) {
        val vm = viewModel()
        vm.openVerse("BG-02-047")
        vm.setBrowseChapter(3)
        vm.setBrowseSpeaker("Arjuna")
        vm.setBrowseScopeAll(true)
        assertEquals(3, vm.uiState.value.browseChapter)
        assertEquals("Arjuna", vm.uiState.value.browseSpeaker)
        assertTrue(vm.uiState.value.browseScopeAll)
        assertEquals(84, vm.uiState.value.data!!.countFor(true, 3, "Arjuna"))

        vm.increaseReadingScale()
        vm.clearFilters()
        val state = vm.uiState.value
        assertEquals(2, state.browseChapter)
        assertNull(state.browseSpeaker)
        assertFalse(state.browseScopeAll)
        assertEquals(1, state.readingScaleIndex)
    }

    @Test
    fun readingScale_clampsAtBounds() = runTest(testDispatcher) {
        val vm = viewModel()
        repeat(10) { vm.increaseReadingScale() }
        assertEquals(ReadingScales.lastIndex, vm.uiState.value.readingScaleIndex)
        assertEquals(1.3f, vm.uiState.value.readingScale)

        repeat(10) { vm.decreaseReadingScale() }
        assertEquals(0, vm.uiState.value.readingScaleIndex)
        assertEquals(0.9f, vm.uiState.value.readingScale)
    }

    @Test
    fun readingPreferences_surviveRecreationAndClearRestoresDefaultScale() = runTest(testDispatcher) {
        val preferences = FakeReadingPreferences()
        val first = viewModel(preferences)
        assertNull(first.uiState.value.darkTheme)
        first.setDarkTheme(true)
        first.increaseReadingScale()

        val reopened = viewModel(preferences)
        assertEquals(true, reopened.uiState.value.darkTheme)
        assertEquals(1.15f, reopened.uiState.value.readingScale)
        reopened.clearFilters()
        reopened.setDarkTheme(false)

        val reset = viewModel(preferences)
        assertEquals(false, reset.uiState.value.darkTheme)
        assertEquals(1f, reset.uiState.value.readingScale)
    }

    @Test
    fun invalidStoredReadingScale_usesDefaultSize() = runTest(testDispatcher) {
        val preferences = FakeReadingPreferences(ReadingPreferences(readingScaleIndex = 99))
        assertEquals(1f, viewModel(preferences).uiState.value.readingScale)
    }

    @Test
    fun searchAndGlossaryAndThemeState() = runTest(testDispatcher) {
        val vm = viewModel()
        vm.openSearch()
        vm.updateSearchQuery("dharma")
        vm.setSearchScopeAll(false)
        vm.setSearchSpeaker("Arjuna")
        assertTrue(vm.uiState.value.searchOpen)
        assertEquals("dharma", vm.uiState.value.searchQuery)
        assertFalse(vm.uiState.value.searchScopeAll)
        assertEquals("Arjuna", vm.uiState.value.searchSpeaker)

        vm.clearSearchQuery()
        assertEquals("", vm.uiState.value.searchQuery)
        vm.closeSearch()
        assertFalse(vm.uiState.value.searchOpen)

        vm.setGlossarySegment(GlossarySegment.THEMES)
        assertEquals(GlossarySegment.THEMES, vm.uiState.value.glossarySegment)
        vm.setDarkTheme(true)
        assertEquals(true, vm.uiState.value.darkTheme)
    }

    private class FakeRepository(
        private val data: GitaData? = null,
        private val error: Exception? = null,
    ) : GitaRepository {
        override suspend fun load(): GitaData {
            error?.let { throw it }
            return requireNotNull(data)
        }
    }

    private class FakeReadingPreferences(
        private var value: ReadingPreferences = ReadingPreferences(),
    ) : ReadingPreferencesStore {
        override fun read(): ReadingPreferences = value

        override fun save(preferences: ReadingPreferences) {
            value = preferences
        }
    }
}
