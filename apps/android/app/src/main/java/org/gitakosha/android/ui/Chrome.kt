package org.gitakosha.android.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import org.gitakosha.android.R
import org.gitakosha.android.data.GitaData
import org.gitakosha.android.data.GitaVerse
import org.gitakosha.android.data.verseLabelFromId

data class GitaOption(val key: String, val label: String)

@Composable
fun AppTopBar(
    palette: GitaPalette,
    dark: Boolean,
    showMenu: Boolean,
    showTune: Boolean,
    showTheme: Boolean,
    onMenu: () -> Unit,
    onTune: () -> Unit,
    onSearch: () -> Unit,
    onTheme: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth().background(palette.bg)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp),
        ) {
            if (showMenu) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .offset(x = 8.dp)
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onMenu)
                        .semantics { contentDescription = "Open verse browser" },
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Box(modifier = Modifier.padding(start = 8.dp)) {
                        MenuGlyph(color = palette.ink)
                    }
                }
            }
            val logoX = if (showMenu) 46.dp else 16.dp
            Row(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .offset(x = logoX),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_app_logo),
                    contentDescription = null,
                    modifier = Modifier.size(32.dp),
                )
                Spacer(Modifier.width(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy((-2).dp)) {
                    GitaText(
                        text = "श्रीमद्भगवद्गीता",
                        style = gitaStyle(
                            size = 14.8f,
                            color = palette.accent,
                            family = GitaFonts.Sanskrit,
                            weight = 600,
                            lineHeight = 1.25f,
                        ),
                        maxLines = 1,
                    )
                    GitaText(
                        text = "Complete Reference",
                        style = gitaStyle(
                            size = 13.6f,
                            color = palette.ink,
                            family = GitaFonts.Crimson,
                            weight = 600,
                            lineHeight = 1.3f,
                        ),
                        maxLines = 1,
                    )
                }
            }
            Row(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (showTune) {
                    PaneIconButton(
                        onClick = onTune,
                        contentDescription = "Filter and reading settings",
                        background = palette.surfaceAlt,
                    ) {
                        TuneGlyph(color = palette.inkMuted)
                    }
                }
                PaneIconButton(
                    onClick = onSearch,
                    contentDescription = "Search verses",
                    background = palette.surfaceAlt,
                ) {
                    SearchGlyph(color = palette.inkMuted)
                }
                if (showTheme) {
                    PaneIconButton(
                        onClick = onTheme,
                        contentDescription = if (dark) "Use light theme" else "Use dark theme",
                        background = palette.surfaceAlt,
                    ) {
                        ThemeGlyph(
                            dark = dark,
                            ink = palette.ink,
                            cut = palette.surfaceAlt,
                            accentInk = palette.accentInk,
                        )
                    }
                }
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(palette.border),
        )
    }
}

@Composable
fun GitaBottomNav(
    selected: AppTab,
    palette: GitaPalette,
    onSelect: (AppTab) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth().background(palette.surface)) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(palette.border))
        Row(modifier = Modifier.fillMaxWidth().height(60.dp)) {
            AppTab.entries.forEach { tab ->
                val active = tab == selected
                val color = if (active) palette.accentInk else palette.inkSubtle
                val label = when (tab) {
                    AppTab.VERSES -> "Verses"
                    AppTab.CHAPTERS -> "Chapters"
                    AppTab.GLOSSARY -> "Glossary"
                    AppTab.POPULAR -> "Popular"
                    AppTab.ABOUT -> "About"
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable { onSelect(tab) }
                        .semantics { contentDescription = label },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier
                            .padding(top = 8.dp)
                            .width(56.dp)
                            .height(30.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (active) palette.accentSoft else Color.Transparent),
                        contentAlignment = Alignment.Center,
                    ) {
                        when (tab) {
                            AppTab.VERSES -> BookGlyph(color)
                            AppTab.CHAPTERS -> GridGlyph(color)
                            AppTab.GLOSSARY -> GlossaryGlyph(color)
                            AppTab.POPULAR -> GitaText(
                                text = "★",
                                style = gitaStyle(15f, color, weight = 600, lineHeight = 1.1f),
                            )
                            AppTab.ABOUT -> AboutGlyph(color)
                        }
                    }
                    Spacer(Modifier.height(5.dp))
                    GitaText(
                        text = label,
                        style = gitaStyle(
                            size = 10.8f,
                            color = color,
                            weight = if (active) 600 else 500,
                            lineHeight = 1.3f,
                        ),
                        maxLines = 1,
                    )
                }
            }
        }
        Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
    }
}

@Composable
fun ScopeChip(
    label: String,
    active: Boolean,
    palette: GitaPalette,
    modifier: Modifier = Modifier,
    height: Dp = 34.dp,
    fontSize: Float = 11.6f,
    horizontalPadding: Dp = 12.dp,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(8.dp)
    Box(
        modifier = modifier
            .height(height)
            .clip(shape)
            .background(if (active) palette.accentSoft else palette.surface)
            .border(1.dp, if (active) palette.accent else palette.border, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = horizontalPadding),
        contentAlignment = Alignment.Center,
    ) {
        GitaText(
            text = label,
            style = gitaStyle(
                size = fontSize,
                color = if (active) palette.accentInk else palette.inkMuted,
                weight = if (active) 600 else 500,
                lineHeight = 1.3f,
            ),
            maxLines = 1,
        )
    }
}

@Composable
fun PrimaryButton(
    text: String,
    palette: GitaPalette,
    modifier: Modifier = Modifier,
    height: Dp = 48.dp,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(999.dp)
    Box(
        modifier = modifier
            .height(height)
            .alpha(if (enabled) 1f else 0.45f)
            .clip(shape)
            .background(palette.accent)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        GitaText(
            text = text,
            style = gitaStyle(13.4f, palette.onAccent, weight = 600, lineHeight = 1.3f),
            maxLines = 1,
        )
    }
}

@Composable
fun GitaSelect(
    value: String,
    options: List<GitaOption>,
    palette: GitaPalette,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 46.dp,
    radius: Dp = 12.dp,
    fontSize: Float = 11.8f,
    horizontalPadding: Dp = 14.dp,
) {
    var expanded by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(radius)
    Box(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
                .clip(shape)
                .background(palette.surfaceAlt)
                .border(1.dp, palette.border, shape)
                .clickable { expanded = true }
                .padding(horizontal = horizontalPadding),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GitaText(
                text = value,
                modifier = Modifier.weight(1f),
                style = gitaStyle(fontSize, palette.ink, weight = 500, lineHeight = 1.3f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.width(6.dp))
            GitaText(
                text = "▾",
                style = gitaStyle(10.5f, palette.inkMuted, weight = 400, lineHeight = 1.3f),
            )
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.background(palette.surface),
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = {
                        GitaText(
                            text = option.label,
                            style = gitaStyle(12f, palette.ink, weight = 500, lineHeight = 1.35f),
                        )
                    },
                    onClick = {
                        expanded = false
                        onSelect(option.key)
                    },
                )
            }
        }
    }
}

@Composable
fun VersePill(
    verseId: String,
    data: GitaData,
    palette: GitaPalette,
    modifier: Modifier = Modifier,
    radius: Dp = 8.dp,
    fontSize: Float = 11.4f,
    fontWeight: Int = 600,
    horizontalPadding: Dp = 8.dp,
    minHeight: Dp = 26.dp,
    onOpenVerse: ((String) -> Unit)? = null,
) {
    val exists = data.verse(verseId) != null
    val clickable = exists && onOpenVerse != null
    GitaPill(
        text = verseLabelFromId(verseId),
        modifier = modifier,
        background = if (exists) palette.accentSoft else palette.surfaceAlt,
        borderColor = if (exists) palette.accent else palette.border,
        textColor = if (exists) palette.accentInk else palette.inkSubtle,
        fontSize = fontSize,
        fontWeight = fontWeight,
        lineHeight = 1.35f,
        contentPadding = PaddingValues(horizontal = horizontalPadding, vertical = 4.dp),
        radius = radius,
        minHeight = minHeight,
        onClick = if (clickable) ({ onOpenVerse(verseId) }) else null,
    )
}

@Composable
fun DrawerOverlay(
    state: GitakoshaUiState,
    data: GitaData,
    palette: GitaPalette,
    onClose: () -> Unit,
    onOpenSearch: () -> Unit,
    onSelectChapter: (Int) -> Unit,
    onSelectSpeaker: (String?) -> Unit,
    onScope: (Boolean) -> Unit,
    onOpenVerse: (String) -> Unit,
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val panelWidth = minOf(maxWidth * 0.791f, 326.dp)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.34f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onClose,
                ),
        )
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .width(panelWidth)
                .fillMaxHeight()
                .background(palette.surface)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                ),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding(),
            ) {
                DrawerHeader(palette = palette, onClose = onClose)
                Spacer(Modifier.height(18.dp))
                DrawerSearch(
                    palette = palette,
                    onClick = onOpenSearch,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                Spacer(Modifier.height(14.dp))
                DrawerFilters(
                    state = state,
                    data = data,
                    palette = palette,
                    onSelectChapter = onSelectChapter,
                    onSelectSpeaker = onSelectSpeaker,
                    onScope = onScope,
                )
                Spacer(Modifier.height(12.dp))
                Box(
                    Modifier
                        .padding(horizontal = 16.dp)
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(palette.border),
                )
                val filtered = remember(
                    data,
                    state.browseScopeAll,
                    state.browseChapter,
                    state.browseSpeaker,
                ) {
                    data.versesFor(
                        scopeAll = state.browseScopeAll,
                        chapter = state.browseChapter,
                        speaker = state.browseSpeaker,
                    )
                }
                Spacer(Modifier.height(10.dp))
                GitaText(
                    text = drawerListLabel(state, filtered.size),
                    modifier = Modifier.padding(horizontal = 16.dp),
                    style = gitaStyle(
                        9.8f,
                        palette.accentInk,
                        weight = 600,
                        letterSpacing = 0.6f,
                        lineHeight = 1.3f,
                    ),
                )
                Spacer(Modifier.height(6.dp))
                DrawerVerseList(
                    verses = filtered.take(120),
                    total = filtered.size,
                    activeVerseId = state.verseId,
                    palette = palette,
                    onOpenVerse = onOpenVerse,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                ) {
                    Box(Modifier.fillMaxWidth().height(1.dp).background(palette.border))
                    Spacer(Modifier.height(10.dp))
                    GitaText(
                        text = "Selecting a verse closes the drawer.",
                        style = gitaStyle(10.4f, palette.inkSubtle, weight = 500, lineHeight = 1.4f),
                    )
                }
            }
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .width(1.dp)
                    .fillMaxHeight()
                    .background(palette.border),
            )
        }
    }
}

private fun drawerListLabel(state: GitakoshaUiState, count: Int): String = when {
    state.browseScopeAll && state.browseSpeaker != null -> "VERSES BY SPEAKER · $count"
    state.browseScopeAll -> "ALL VERSES · $count"
    state.browseSpeaker != null -> "VERSES BY SPEAKER · $count"
    else -> "VERSES IN THIS CHAPTER · $count"
}

@Composable
private fun DrawerHeader(palette: GitaPalette, onClose: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Image(
            painter = painterResource(id = R.drawable.ic_app_logo),
            contentDescription = null,
            modifier = Modifier.size(44.dp),
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            GitaText(
                text = "श्रीमद्भगवद्गीता",
                style = gitaStyle(16.6f, palette.accent, GitaFonts.Sanskrit, 600, lineHeight = 1.25f),
                maxLines = 1,
            )
            GitaText(
                text = "Complete Reference",
                style = gitaStyle(15f, palette.ink, GitaFonts.Crimson, 600, lineHeight = 1.3f),
                maxLines = 1,
            )
            GitaText(
                text = "18 Chapters · 700 Verses",
                style = gitaStyle(10.6f, palette.inkSubtle, weight = 500, lineHeight = 1.3f),
                maxLines = 1,
            )
        }
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .clickable(onClick = onClose)
                .semantics { contentDescription = "Close verse browser" },
            contentAlignment = Alignment.Center,
        ) {
            GitaText(
                text = "×",
                style = gitaStyle(20f, palette.inkMuted, weight = 400, lineHeight = 1.2f),
            )
        }
    }
}

@Composable
private fun DrawerSearch(palette: GitaPalette, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(999.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp)
            .clip(shape)
            .background(palette.surface)
            .border(1.dp, palette.border, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SearchGlyph(color = palette.inkSubtle)
        Spacer(Modifier.width(10.dp))
        GitaText(
            text = "Search verses, 2.47…",
            style = gitaStyle(12.8f, palette.inkSubtle, weight = 400, lineHeight = 1.3f),
            maxLines = 1,
        )
    }
}

@Composable
private fun DrawerFilters(
    state: GitakoshaUiState,
    data: GitaData,
    palette: GitaPalette,
    onSelectChapter: (Int) -> Unit,
    onSelectSpeaker: (String?) -> Unit,
    onScope: (Boolean) -> Unit,
) {
    val chapter = data.chapter(state.browseChapter)
    val chapterOptions = remember(data.chapters) {
        data.chapters.map { item ->
            GitaOption(
                key = item.number.toString(),
                label = "Ch. ${item.number}: ${item.englishName} (${item.verseCount})",
            )
        }
    }
    val speakerOptions = remember(data) {
        listOf(GitaOption("", "All speakers")) + canonicalSpeakers(data).map { GitaOption(it, it) }
    }
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        Row(modifier = Modifier.fillMaxWidth()) {
            GitaText(
                text = "CHAPTER",
                modifier = Modifier.weight(1f),
                style = gitaStyle(9.8f, palette.inkSubtle, weight = 600, letterSpacing = 0.6f, lineHeight = 1.3f),
            )
            Spacer(Modifier.width(12.dp))
            GitaText(
                text = "SPEAKER",
                modifier = Modifier.weight(1f),
                style = gitaStyle(9.8f, palette.inkSubtle, weight = 600, letterSpacing = 0.6f, lineHeight = 1.3f),
            )
        }
        Spacer(Modifier.height(4.dp))
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            GitaSelect(
                value = "Ch. ${state.browseChapter} · ${chapter?.verseCount ?: 0} verses",
                options = chapterOptions,
                palette = palette,
                onSelect = { key -> key.toIntOrNull()?.let(onSelectChapter) },
                modifier = Modifier.weight(1f),
                height = 40.dp,
                radius = 10.dp,
                fontSize = 11.6f,
                horizontalPadding = 11.dp,
            )
            Spacer(Modifier.width(12.dp))
            GitaSelect(
                value = state.browseSpeaker ?: "All speakers",
                options = speakerOptions,
                palette = palette,
                onSelect = { key -> onSelectSpeaker(key.takeIf { it.isNotBlank() }) },
                modifier = Modifier.weight(1f),
                height = 40.dp,
                radius = 10.dp,
                fontSize = 11.6f,
                horizontalPadding = 11.dp,
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ScopeChip(
                label = "This chapter",
                active = !state.browseScopeAll,
                palette = palette,
                onClick = { onScope(false) },
            )
            ScopeChip(
                label = "All 700 verses",
                active = state.browseScopeAll,
                palette = palette,
                onClick = { onScope(true) },
            )
        }
    }
}

@Composable
private fun DrawerVerseList(
    verses: List<GitaVerse>,
    total: Int,
    activeVerseId: String,
    palette: GitaPalette,
    onOpenVerse: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (verses.isEmpty()) {
        Box(modifier = modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            GitaText(
                text = "No verses match these filters.",
                style = gitaStyle(11.4f, palette.inkMuted, lineHeight = 1.4f),
            )
        }
        return
    }
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
        verticalArrangement = Arrangement.spacedBy(0.dp),
    ) {
        items(verses, key = { it.id }) { verse ->
            val active = verse.id == activeVerseId
            val shape = RoundedCornerShape(12.dp)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (active) 58.dp else 56.dp)
                    .then(
                        if (active) {
                            Modifier
                                .clip(shape)
                                .background(palette.accentSoft)
                                .border(1.dp, palette.accent, shape)
                        } else {
                            Modifier
                        },
                    )
                    .clickable { onOpenVerse(verse.id) },
            ) {
                if (active) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .width(3.dp)
                            .height(38.dp)
                            .clip(RoundedCornerShape(1.5.dp))
                            .background(palette.accent),
                    )
                }
                Column(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 14.dp, end = 12.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        GitaText(
                            text = verse.reference,
                            style = gitaStyle(
                                size = 11.4f,
                                color = if (active) palette.accentInk else palette.inkMuted,
                                weight = if (active) 700 else 600,
                                lineHeight = 1.3f,
                            ),
                        )
                        if (verse.st == "drafted") {
                            Spacer(Modifier.width(12.dp))
                            GitaText(
                                text = "★ commentary",
                                style = gitaStyle(
                                    size = 9.8f,
                                    color = if (active) palette.accentInk else palette.inkSubtle,
                                    weight = if (active) 600 else 500,
                                    lineHeight = 1.3f,
                                ),
                            )
                        }
                    }
                    Spacer(Modifier.height(2.dp))
                    GitaText(
                        text = verse.rd.ifBlank { verse.en }.ifBlank { verse.tr },
                        style = gitaStyle(10.8f, palette.inkMuted, weight = 400, lineHeight = 1.3f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        if (total > 120) {
            item {
                GitaText(
                    text = "Showing first 120 of $total matches.",
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                    style = gitaStyle(10.4f, palette.inkSubtle, weight = 500, lineHeight = 1.4f),
                )
            }
        }
    }
}

fun canonicalSpeakers(data: GitaData): List<String> {
    val present = data.speakers().toSet()
    val preferred = listOf(
        "Śrī Kṛṣṇa",
        "Arjuna",
        "Sañjaya",
        "Dhṛtarāṣṭra",
        "Duryodhana",
        "Sañjaya / Arjuna",
    )
    return preferred.filter { it in present } + present.filter { it !in preferred }
}

@Composable
fun FilterSheetOverlay(
    state: GitakoshaUiState,
    data: GitaData,
    palette: GitaPalette,
    onClose: () -> Unit,
    onScope: (Boolean) -> Unit,
    onSelectChapter: (Int) -> Unit,
    onSelectSpeaker: (String?) -> Unit,
    onDecreaseScale: () -> Unit,
    onIncreaseScale: () -> Unit,
    onToggleTheme: () -> Unit,
    onApply: () -> Unit,
    onClear: () -> Unit,
) {
    val count = data.countFor(state.browseScopeAll, state.browseChapter, state.browseSpeaker)
    val chapterOptions = remember(data.chapters) {
        data.chapters.map { item ->
            GitaOption(
                key = item.number.toString(),
                label = "Ch. ${item.number}: ${item.englishName} (${item.verseCount})",
            )
        }
    }
    val speakerOptions = remember(data) {
        listOf(GitaOption("", "All speakers")) + canonicalSpeakers(data).map { GitaOption(it, it) }
    }
    val chapter = data.chapter(state.browseChapter)
    var dragAmount by remember { mutableFloatStateOf(0f) }

    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.36f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onClose,
                ),
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                .background(palette.surface)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                )
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(Unit) {
                        detectVerticalDragGestures(
                            onDragEnd = {
                                if (dragAmount > 90f) onClose()
                                dragAmount = 0f
                            },
                            onDragCancel = { dragAmount = 0f },
                            onVerticalDrag = { _, amount -> dragAmount += amount },
                        )
                    }
                    .padding(top = 14.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier
                        .width(32.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(palette.border),
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 32.dp, end = 32.dp, top = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GitaText(
                    text = "Filter & reading",
                    modifier = Modifier.weight(1f),
                    style = gitaStyle(22f, palette.ink, GitaFonts.Crimson, 600, lineHeight = 1.25f),
                )
                GitaPill(
                    text = "$count ${if (count == 1) "verse" else "verses"}",
                    background = palette.surfaceAlt,
                    borderColor = palette.border,
                    textColor = palette.inkMuted,
                    fontSize = 10.8f,
                    fontWeight = 600,
                    lineHeight = 1.25f,
                    contentPadding = PaddingValues(horizontal = 9.dp, vertical = 5.dp),
                    minHeight = 26.dp,
                )
            }
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 32.dp)) {
                Spacer(Modifier.height(14.dp))
                GitaText(
                    text = "SCOPE",
                    style = gitaStyle(9.8f, palette.inkSubtle, weight = 600, letterSpacing = 0.6f, lineHeight = 1.3f),
                )
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    ScopeChip(
                        label = "This chapter",
                        active = !state.browseScopeAll,
                        palette = palette,
                        height = 36.dp,
                        fontSize = 12f,
                        horizontalPadding = 16.dp,
                        onClick = { onScope(false) },
                    )
                    ScopeChip(
                        label = "All 700 verses",
                        active = state.browseScopeAll,
                        palette = palette,
                        height = 36.dp,
                        fontSize = 12f,
                        horizontalPadding = 16.dp,
                        onClick = { onScope(true) },
                    )
                }
                Spacer(Modifier.height(12.dp))
                GitaText(
                    text = "CHAPTER",
                    style = gitaStyle(9.8f, palette.inkSubtle, weight = 600, letterSpacing = 0.6f, lineHeight = 1.3f),
                )
                Spacer(Modifier.height(4.dp))
                GitaSelect(
                    value = "Ch. ${state.browseChapter}: ${chapter?.englishName.orEmpty()} (${chapter?.verseCount ?: 0})",
                    options = chapterOptions,
                    palette = palette,
                    onSelect = { key -> key.toIntOrNull()?.let(onSelectChapter) },
                    modifier = Modifier.fillMaxWidth(),
                    height = 46.dp,
                    radius = 12.dp,
                    fontSize = 11.8f,
                    horizontalPadding = 14.dp,
                )
                Spacer(Modifier.height(12.dp))
                GitaText(
                    text = "SPEAKER",
                    style = gitaStyle(9.8f, palette.inkSubtle, weight = 600, letterSpacing = 0.6f, lineHeight = 1.3f),
                )
                Spacer(Modifier.height(4.dp))
                GitaSelect(
                    value = state.browseSpeaker ?: "All speakers",
                    options = speakerOptions,
                    palette = palette,
                    onSelect = { key -> onSelectSpeaker(key.takeIf { it.isNotBlank() }) },
                    modifier = Modifier.fillMaxWidth(),
                    height = 46.dp,
                    radius = 12.dp,
                    fontSize = 11.8f,
                    horizontalPadding = 14.dp,
                )
                Spacer(Modifier.height(16.dp))
                GitaText(
                    text = "READING",
                    style = gitaStyle(9.8f, palette.inkSubtle, weight = 600, letterSpacing = 0.6f, lineHeight = 1.3f),
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        GitaText(
                            text = "Text size",
                            style = gitaStyle(13f, palette.ink, weight = 600, lineHeight = 1.3f),
                        )
                        Spacer(Modifier.height(2.dp))
                        GitaText(
                            text = "Sanskrit, IAST and prose",
                            style = gitaStyle(10.4f, palette.inkSubtle, weight = 400, lineHeight = 1.3f),
                        )
                    }
                    TextSizeStepper(
                        state = state,
                        palette = palette,
                        onDecrease = onDecreaseScale,
                        onIncrease = onIncreaseScale,
                    )
                }
                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        GitaText(
                            text = "Dark theme",
                            style = gitaStyle(13f, palette.ink, weight = 600, lineHeight = 1.3f),
                        )
                        Spacer(Modifier.height(2.dp))
                        GitaText(
                            text = "Switch light / dark tokens",
                            style = gitaStyle(10.4f, palette.inkSubtle, weight = 400, lineHeight = 1.3f),
                        )
                    }
                    DarkSwitch(dark = palette.dark, palette = palette, onToggle = onToggleTheme)
                }
                Spacer(Modifier.height(18.dp))
                Box(Modifier.fillMaxWidth().height(1.dp).background(palette.border))
                Spacer(Modifier.height(12.dp))
                GitaText(
                    text = "$count ${if (count == 1) "verse matches" else "verses match"}",
                    style = gitaStyle(18f, palette.ink, GitaFonts.Crimson, 600, lineHeight = 1.25f),
                )
                Spacer(Modifier.height(2.dp))
                GitaText(
                    text = "Chapter ${state.browseChapter} · ${state.browseSpeaker ?: "All speakers"} · " +
                        if (state.browseScopeAll) "All 700 verses" else "This chapter",
                    style = gitaStyle(11f, palette.inkSubtle, weight = 500, lineHeight = 1.3f),
                )
                Spacer(Modifier.height(14.dp))
                PrimaryButton(
                    text = "Show $count ${if (count == 1) "verse" else "verses"}",
                    palette = palette,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = onApply,
                )
                Spacer(Modifier.height(12.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onClear)
                        .padding(vertical = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    GitaText(
                        text = "Clear filters",
                        style = gitaStyle(12.2f, palette.accentInk, weight = 600, lineHeight = 1.3f),
                    )
                }
                Spacer(Modifier.height(14.dp))
            }
        }
    }
}

@Composable
private fun TextSizeStepper(
    state: GitakoshaUiState,
    palette: GitaPalette,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
) {
    val canDecrease = state.readingScaleIndex > 0
    val canIncrease = state.readingScaleIndex < ReadingScales.lastIndex
    val shape = RoundedCornerShape(999.dp)
    Row(
        modifier = Modifier
            .width(152.dp)
            .height(40.dp)
            .clip(shape)
            .background(palette.surfaceAlt)
            .border(1.dp, palette.border, shape),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .clickable(enabled = canDecrease, onClick = onDecrease)
                .semantics { contentDescription = "Decrease text size" },
            contentAlignment = Alignment.Center,
        ) {
            GitaText(
                text = "A−",
                style = gitaStyle(
                    12.8f,
                    if (canDecrease) palette.ink else palette.ink.copy(alpha = 0.45f),
                    weight = 600,
                    lineHeight = 1.3f,
                ),
            )
        }
        GitaText(
            text = "${(state.readingScale * 100).roundToInt()}%",
            style = gitaStyle(11.8f, palette.accentInk, weight = 600, lineHeight = 1.3f),
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .clickable(enabled = canIncrease, onClick = onIncrease)
                .semantics { contentDescription = "Increase text size" },
            contentAlignment = Alignment.Center,
        ) {
            GitaText(
                text = "A+",
                style = gitaStyle(
                    12.8f,
                    if (canIncrease) palette.ink else palette.ink.copy(alpha = 0.45f),
                    weight = 600,
                    lineHeight = 1.3f,
                ),
            )
        }
    }
}

@Composable
private fun DarkSwitch(dark: Boolean, palette: GitaPalette, onToggle: () -> Unit) {
    val shape = RoundedCornerShape(999.dp)
    Box(
        modifier = Modifier
            .width(52.dp)
            .height(30.dp)
            .clip(shape)
            .background(if (dark) palette.accent else palette.surfaceAlt)
            .border(1.dp, if (dark) palette.accent else palette.border, shape)
            .clickable(onClick = onToggle)
            .padding(5.dp)
            .semantics { contentDescription = "Toggle dark theme" },
        contentAlignment = if (dark) Alignment.CenterEnd else Alignment.CenterStart,
    ) {
        Box(
            Modifier
                .size(20.dp)
                .clip(CircleShape)
                .background(if (dark) palette.onAccent else palette.inkSubtle),
        )
    }
}

@Composable
fun SearchScreen(
    state: GitakoshaUiState,
    data: GitaData,
    palette: GitaPalette,
    onClose: () -> Unit,
    onQueryChange: (String) -> Unit,
    onClearQuery: () -> Unit,
    onScopeAll: (Boolean) -> Unit,
    onSpeaker: (String?) -> Unit,
    onOpenVerse: (String) -> Unit,
) {
    val focusRequester = remember { FocusRequester() }
    var speakerMenu by remember { mutableStateOf(false) }
    val query = state.searchQuery
    val trimmed = query.trim()
    val result = remember(data, query, state.searchScopeAll, state.chapter, state.searchSpeaker) {
        data.search(
            query = query,
            scopeAll = state.searchScopeAll,
            chapter = state.chapter,
            speaker = state.searchSpeaker,
            limit = 120,
        )
    }
    val scopeLabel = if (state.searchScopeAll) "all ${data.verses.size} verses" else "Chapter ${state.chapter}"
    val countText = if (trimmed.length >= 2) {
        "${result.total} ${if (result.total == 1) "match" else "matches"} in $scopeLabel"
    } else {
        "0 matches in $scopeLabel"
    }
    val speakerLabel = state.searchSpeaker ?: "All speakers"
    val speakerOptions = remember(data) {
        listOf("" to "All speakers") + canonicalSpeakers(data).map { it to it }
    }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.bg)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(width = 20.dp, height = 52.dp)
                    .clickable(onClick = onClose)
                    .semantics { contentDescription = "Back" },
                contentAlignment = Alignment.CenterStart,
            ) {
                GitaText(
                    text = "←",
                    style = gitaStyle(20f, palette.ink, weight = 500, lineHeight = 1.2f),
                )
            }
            Spacer(Modifier.width(16.dp))
            val barShape = RoundedCornerShape(999.dp)
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
                    .clip(barShape)
                    .background(palette.surface)
                    .border(1.5.dp, palette.accent, barShape)
                    .padding(start = 16.dp, end = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SearchGlyph(color = palette.accent, strokeWidth = 1.7f)
                Spacer(Modifier.width(7.dp))
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    modifier = Modifier
                        .weight(1f)
                        .focusRequester(focusRequester)
                        .semantics { contentDescription = "Search verses" },
                    singleLine = true,
                    textStyle = gitaStyle(14f, palette.ink, weight = 500, lineHeight = 1.3f),
                    cursorBrush = SolidColor(palette.accent),
                    decorationBox = { innerTextField ->
                        Box(contentAlignment = Alignment.CenterStart) {
                            if (query.isEmpty()) {
                                GitaText(
                                    text = "Search verses, 2.47…",
                                    style = gitaStyle(12.8f, palette.inkSubtle, weight = 400, lineHeight = 1.3f),
                                    maxLines = 1,
                                )
                            }
                            innerTextField()
                        }
                    },
                )
                if (query.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(palette.surfaceAlt)
                            .clickable(onClick = onClearQuery)
                            .semantics { contentDescription = "Clear search" },
                        contentAlignment = Alignment.Center,
                    ) {
                        GitaText(
                            text = "×",
                            style = gitaStyle(15f, palette.inkMuted, weight = 500, lineHeight = 1.2f),
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Box(Modifier.fillMaxWidth().height(1.dp).background(palette.border))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GitaText(
                text = countText,
                modifier = Modifier.weight(1f),
                style = gitaStyle(12.4f, palette.inkMuted, weight = 600, lineHeight = 1.3f),
            )
            GitaText(
                text = "Clear",
                modifier = Modifier
                    .clickable(onClick = onClearQuery)
                    .padding(vertical = 4.dp, horizontal = 2.dp),
                style = gitaStyle(12f, palette.accentInk, weight = 600, lineHeight = 1.3f),
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ScopeChip(
                label = "All ${data.verses.size} verses",
                active = state.searchScopeAll,
                palette = palette,
                height = 36.dp,
                fontSize = 11.8f,
                horizontalPadding = 12.dp,
                onClick = { onScopeAll(true) },
            )
            ScopeChip(
                label = "This chapter",
                active = !state.searchScopeAll,
                palette = palette,
                height = 36.dp,
                fontSize = 11.8f,
                horizontalPadding = 12.dp,
                onClick = { onScopeAll(false) },
            )
            Box {
                ScopeChip(
                    label = "$speakerLabel ▾",
                    active = state.searchSpeaker != null,
                    palette = palette,
                    height = 36.dp,
                    fontSize = 11.8f,
                    horizontalPadding = 12.dp,
                    onClick = { speakerMenu = true },
                )
                DropdownMenu(
                    expanded = speakerMenu,
                    onDismissRequest = { speakerMenu = false },
                    modifier = Modifier.background(palette.surface),
                ) {
                    speakerOptions.forEach { (key, label) ->
                        DropdownMenuItem(
                            text = {
                                GitaText(
                                    text = label,
                                    style = gitaStyle(12f, palette.ink, weight = 500, lineHeight = 1.35f),
                                )
                            },
                            onClick = {
                                speakerMenu = false
                                onSpeaker(key.takeIf { it.isNotBlank() })
                            },
                        )
                    }
                }
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(Color.Transparent))
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (result.verses.isEmpty()) {
                item {
                    GitaText(
                        text = "No verses match “$trimmed”.",
                        modifier = Modifier.padding(top = 8.dp),
                        style = gitaStyle(12.4f, palette.inkMuted, weight = 500, lineHeight = 1.45f),
                    )
                }
            } else {
                items(result.verses, key = { it.id }) { verse ->
                    SearchResultCard(
                        verse = verse,
                        palette = palette,
                        onClick = { onOpenVerse(verse.id) },
                    )
                }
            }
        }
        if (result.total > 0) {
            val footer = when {
                result.total > 120 -> "Showing first 120 of ${result.total} matches."
                result.total > 6 -> "Showing ${minOf(6, result.total)} of ${result.total} · scroll for more"
                else -> "Showing ${result.total} of ${result.total}"
            }
            GitaText(
                text = footer,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 10.dp),
                style = gitaStyle(10.8f, palette.inkSubtle, weight = 500, lineHeight = 1.3f),
            )
        }
    }
}

@Composable
private fun SearchResultCard(
    verse: GitaVerse,
    palette: GitaPalette,
    onClick: () -> Unit,
) {
    GitaCard(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 102.dp),
        palette = palette,
        onClick = onClick,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GitaText(
                    text = verse.id,
                    modifier = Modifier.width(94.dp),
                    style = gitaStyle(
                        10.8f,
                        palette.accentInk,
                        weight = 700,
                        letterSpacing = 0.3f,
                        lineHeight = 1.3f,
                    ),
                    maxLines = 1,
                )
                GitaText(
                    text = verse.spk,
                    modifier = Modifier.weight(1f),
                    style = gitaStyle(10.5f, palette.inkSubtle, weight = 500, lineHeight = 1.3f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                GitaText(
                    text = verse.reference,
                    style = gitaStyle(10.5f, palette.inkSubtle, weight = 600, lineHeight = 1.3f),
                )
            }
            Spacer(Modifier.height(6.dp))
            GitaText(
                text = verse.en.ifBlank { verse.rd }.ifBlank { verse.tr },
                style = gitaStyle(12.3f, palette.inkMuted, weight = 400, lineHeight = 1.42f),
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun SplashScreen() {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(GitaColors.BrandSplash),
    ) {
        androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                color = GitaColors.BrandGlowTop.copy(alpha = 0.4f),
                radius = 200.dp.toPx(),
                center = androidx.compose.ui.geometry.Offset(90.dp.toPx(), 50.dp.toPx()),
            )
            drawCircle(
                color = GitaColors.BrandGlowBottom.copy(alpha = 0.45f),
                radius = 165.dp.toPx(),
                center = androidx.compose.ui.geometry.Offset(395.dp.toPx(), 875.dp.toPx()),
            )
        }
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = maxHeight * 0.258f)
                .size(176.dp)
                .clip(RoundedCornerShape(44.dp))
                .background(GitaColors.BrandTile),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_app_logo),
                contentDescription = null,
                modifier = Modifier.size(132.dp),
            )
        }
        GitaText(
            text = "श्रीमद्भगवद्गीता",
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .offset(y = maxHeight * 0.479f)
                .padding(horizontal = 16.dp),
            style = gitaStyle(
                34f,
                GitaColors.BrandCream,
                GitaFonts.Sanskrit,
                600,
                lineHeight = 1.3f,
                textAlign = TextAlign.Center,
            ),
        )
        GitaText(
            text = "Complete Reference",
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .offset(y = maxHeight * 0.549f),
            style = gitaStyle(
                24f,
                GitaColors.BrandCreamMuted,
                GitaFonts.Crimson,
                500,
                lineHeight = 1.3f,
                textAlign = TextAlign.Center,
            ),
        )
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = maxHeight * 0.599f)
                .width(36.dp)
                .height(2.dp)
                .clip(RoundedCornerShape(1.dp))
                .background(GitaColors.BrandRule.copy(alpha = 0.85f)),
        )
        GitaText(
            text = "18 CHAPTERS · 700 VERSES",
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .offset(y = maxHeight * 0.619f)
                .padding(horizontal = 16.dp),
            style = gitaStyle(
                12f,
                GitaColors.BrandCreamMuted,
                weight = 600,
                lineHeight = 1.4f,
                letterSpacing = 1.1f,
                textAlign = TextAlign.Center,
            ),
        )
        GitaText(
            text = "Gitakosha",
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .offset(y = maxHeight * 0.853f),
            style = gitaStyle(
                13.5f,
                GitaColors.BrandCream,
                weight = 600,
                lineHeight = 1.3f,
                letterSpacing = 0.3f,
                textAlign = TextAlign.Center,
            ),
        )
        GitaText(
            text = "An open-source Gītā reference",
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .offset(y = maxHeight * 0.875f),
            style = gitaStyle(
                10.8f,
                GitaColors.BrandCreamMuted.copy(alpha = 0.85f),
                weight = 400,
                lineHeight = 1.4f,
                textAlign = TextAlign.Center,
            ),
        )
    }
}

@Composable
fun LoadErrorScreen(message: String, palette: GitaPalette, onRetry: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.bg)
            .padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Image(
            painter = painterResource(id = R.drawable.ic_app_logo),
            contentDescription = null,
            modifier = Modifier.size(96.dp),
        )
        Spacer(Modifier.height(18.dp))
        GitaText(
            text = "Gitakosha",
            style = gitaStyle(24f, palette.ink, GitaFonts.Crimson, 600, lineHeight = 1.25f),
        )
        Spacer(Modifier.height(10.dp))
        GitaText(
            text = message,
            style = gitaStyle(13f, palette.inkMuted, lineHeight = 1.5f, textAlign = TextAlign.Center),
        )
        Spacer(Modifier.height(22.dp))
        PrimaryButton(
            text = "Retry",
            palette = palette,
            modifier = Modifier.width(160.dp),
            onClick = onRetry,
        )
    }
}
