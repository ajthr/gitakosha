package org.gitakosha.android.ui

import android.app.Activity
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import org.gitakosha.android.data.BundledGitaRepository
import org.gitakosha.android.data.SharedReadingPreferencesStore

class GitakoshaViewModelFactory(private val context: Context) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(GitakoshaViewModel::class.java)) {
            val preferences = context.getSharedPreferences("reading_preferences", Context.MODE_PRIVATE)
            @Suppress("UNCHECKED_CAST")
            return GitakoshaViewModel(
                BundledGitaRepository(context),
                SharedReadingPreferencesStore(preferences),
            ) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}

@Composable
fun GitakoshaApp(
    requestedVerseId: String?,
    onVerseRequestHandled: () -> Unit,
) {
    val context = LocalContext.current
    val factory = remember(context) { GitakoshaViewModelFactory(context.applicationContext) }
    val viewModel: GitakoshaViewModel = viewModel(factory = factory)
    GitakoshaApp(viewModel, requestedVerseId, onVerseRequestHandled)
}

@Composable
fun GitakoshaApp(
    viewModel: GitakoshaViewModel,
    requestedVerseId: String? = null,
    onVerseRequestHandled: () -> Unit = {},
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val systemDark = isSystemInDarkTheme()
    val dark = state.darkTheme ?: systemDark
    val palette = if (dark) DarkGitaPalette else LightGitaPalette

    LaunchedEffect(requestedVerseId, state.data) {
        if (requestedVerseId != null && state.data != null) {
            viewModel.openVerse(requestedVerseId)
            onVerseRequestHandled()
        }
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            val lightBars = !state.loading && !dark
            controller.isAppearanceLightStatusBars = lightBars
            controller.isAppearanceLightNavigationBars = lightBars
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(palette.bg)) {
        when {
            state.loading -> SplashScreen()
            state.error != null || state.data == null -> LoadErrorScreen(
                message = state.error ?: "The Gitakosha edition could not be loaded.",
                palette = palette,
                onRetry = viewModel::retry,
            )
            else -> {
                val data = state.data
                val verse = state.verse
                if (data != null) {
                    BackHandler(
                        enabled = state.filterSheetOpen ||
                            state.searchOpen ||
                            state.drawerOpen ||
                            state.tab != AppTab.VERSES,
                    ) {
                        when {
                            state.filterSheetOpen -> viewModel.closeFilterSheet()
                            state.searchOpen -> viewModel.closeSearch()
                            state.drawerOpen -> viewModel.closeDrawer()
                            else -> viewModel.selectTab(AppTab.VERSES)
                        }
                    }
                    MainScaffold(
                        state = state,
                        viewModel = viewModel,
                        data = data,
                        verse = verse,
                        palette = palette,
                        dark = dark,
                    )
                }
            }
        }
    }
}

@Composable
private fun MainScaffold(
    state: GitakoshaUiState,
    viewModel: GitakoshaViewModel,
    data: org.gitakosha.android.data.GitaData,
    verse: org.gitakosha.android.data.GitaVerse?,
    palette: GitaPalette,
    dark: Boolean,
) {
    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize().background(palette.bg)) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.bg)
                    .statusBarsPadding(),
            ) {
                AppTopBar(
                    palette = palette,
                    dark = dark,
                    showMenu = state.tab == AppTab.VERSES,
                    showTune = state.tab == AppTab.VERSES,
                    showTheme = state.tab != AppTab.GLOSSARY,
                    onMenu = viewModel::openDrawer,
                    onTune = viewModel::openFilterSheet,
                    onSearch = viewModel::openSearch,
                    onTheme = { viewModel.setDarkTheme(!dark) },
                )
            }
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when (state.tab) {
                    AppTab.VERSES -> {
                        if (verse != null) {
                            ReaderPane(
                                state = state,
                                data = data,
                                verse = verse,
                                palette = palette,
                                onPrevious = viewModel::previousVerse,
                                onNext = viewModel::nextVerse,
                                onOpenVerse = viewModel::openVerse,
                            )
                        }
                    }
                    AppTab.CHAPTERS -> ChaptersScreen(
                        data = data,
                        palette = palette,
                        onOpenVerse = viewModel::openVerse,
                    )
                    AppTab.GLOSSARY -> GlossaryScreen(
                        data = data,
                        segment = state.glossarySegment,
                        palette = palette,
                        onSegment = viewModel::setGlossarySegment,
                        onOpenVerse = viewModel::openVerse,
                    )
                    AppTab.POPULAR -> PopularScreen(
                        data = data,
                        palette = palette,
                        onOpenVerse = viewModel::openVerse,
                    )
                    AppTab.ABOUT -> AboutScreen(
                        data = data,
                        palette = palette,
                    )
                }
            }
            GitaBottomNav(
                selected = state.tab,
                palette = palette,
                onSelect = viewModel::selectTab,
            )
        }

        if (state.drawerOpen) {
            DrawerOverlay(
                state = state,
                data = data,
                palette = palette,
                onClose = viewModel::closeDrawer,
                onOpenSearch = viewModel::openSearch,
                onSelectChapter = viewModel::setBrowseChapter,
                onSelectSpeaker = viewModel::setBrowseSpeaker,
                onScope = viewModel::setBrowseScopeAll,
                onOpenVerse = viewModel::openVerse,
            )
        }

        if (state.filterSheetOpen) {
            FilterSheetOverlay(
                state = state,
                data = data,
                palette = palette,
                onClose = viewModel::closeFilterSheet,
                onScope = viewModel::setBrowseScopeAll,
                onSelectChapter = viewModel::setBrowseChapter,
                onSelectSpeaker = viewModel::setBrowseSpeaker,
                onDecreaseScale = viewModel::decreaseReadingScale,
                onIncreaseScale = viewModel::increaseReadingScale,
                onToggleTheme = { viewModel.setDarkTheme(!dark) },
                onApply = viewModel::applyFilters,
                onClear = viewModel::clearFilters,
            )
        }

        if (state.searchOpen) {
            SearchScreen(
                state = state,
                data = data,
                palette = palette,
                onClose = viewModel::closeSearch,
                onQueryChange = viewModel::updateSearchQuery,
                onClearQuery = viewModel::clearSearchQuery,
                onScopeAll = viewModel::setSearchScopeAll,
                onSpeaker = viewModel::setSearchSpeaker,
                onOpenVerse = viewModel::openVerse,
            )
        }
    }
}
