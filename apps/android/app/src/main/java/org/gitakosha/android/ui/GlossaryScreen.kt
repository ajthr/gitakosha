package org.gitakosha.android.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.gitakosha.android.data.GitaData
import org.gitakosha.android.data.GitaGlossaryTerm
import org.gitakosha.android.data.GitaTheme

@Composable
fun GlossaryScreen(
    data: GitaData,
    segment: GlossarySegment,
    palette: GitaPalette,
    onSegment: (GlossarySegment) -> Unit,
    onOpenVerse: (String) -> Unit,
) {
    val listState = rememberLazyListState()
    LaunchedEffect(segment) {
        listState.scrollToItem(0)
    }
    val firstVisible = listState.firstVisibleItemIndex
    val termRemaining = if (segment == GlossarySegment.GLOSSARY) {
        (data.glossary.size - (firstVisible + 4)).coerceAtLeast(0)
    } else {
        (data.themes.size - (firstVisible + 5)).coerceAtLeast(0)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 14.dp),
        ) {
            GitaText(
                text = "Glossary & Themes",
                style = gitaStyle(31f, palette.ink, GitaFonts.Crimson, 600, lineHeight = 1.2f),
            )
            Spacer(Modifier.height(4.dp))
            GitaText(
                text = "${data.glossary.size} terms and ${data.themes.size} themes across the Gītā.",
                style = gitaStyle(12.4f, palette.inkMuted, weight = 400, lineHeight = 1.4f),
            )
            Spacer(Modifier.height(12.dp))
            GlossarySegments(
                segment = segment,
                terms = data.glossary.size,
                themes = data.themes.size,
                palette = palette,
                onSegment = onSegment,
            )
            Spacer(Modifier.height(14.dp))
            GitaText(
                text = if (segment == GlossarySegment.GLOSSARY) {
                    "Tap any verse pill to jump directly to that passage."
                } else {
                    "Key themes across chapters, each linked to key verses."
                },
                style = gitaStyle(10.8f, palette.inkSubtle, weight = 500, lineHeight = 1.4f),
            )
            Spacer(Modifier.height(10.dp))
        }
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            state = listState,
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 4.dp),
            verticalArrangement = if (segment == GlossarySegment.GLOSSARY) {
                Arrangement.spacedBy(10.dp)
            } else {
                Arrangement.spacedBy(10.dp)
            },
        ) {
            when (segment) {
                GlossarySegment.GLOSSARY -> items(data.glossary, key = { it.id }) { term ->
                    GlossaryCard(
                        term = term,
                        data = data,
                        palette = palette,
                        onOpenVerse = onOpenVerse,
                    )
                }
                GlossarySegment.THEMES -> items(data.themes, key = { it.id }) { theme ->
                    ThemeCard(
                        theme = theme,
                        data = data,
                        palette = palette,
                        onOpenVerse = onOpenVerse,
                    )
                }
            }
        }
        GitaText(
            text = when (segment) {
                GlossarySegment.GLOSSARY -> if (termRemaining > 0) {
                    "Scroll for $termRemaining more terms · ${data.themes.size} themes →"
                } else {
                    "Showing all ${data.glossary.size} terms · ${data.themes.size} themes"
                }
                GlossarySegment.THEMES -> if (termRemaining > 0) {
                    "Showing ${(data.themes.size - termRemaining).coerceAtLeast(0)} of ${data.themes.size} themes · scroll for all →"
                } else {
                    "Showing all ${data.themes.size} themes"
                }
            },
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 14.dp),
            style = gitaStyle(10.8f, palette.inkSubtle, weight = 500, lineHeight = 1.4f),
        )
    }
}

@Composable
private fun GlossarySegments(
    segment: GlossarySegment,
    terms: Int,
    themes: Int,
    palette: GitaPalette,
    onSegment: (GlossarySegment) -> Unit,
) {
    val outer = RoundedCornerShape(999.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .clip(outer)
            .background(palette.surfaceAlt)
            .border(1.dp, palette.border, outer)
            .padding(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SegmentHalf(
            label = "Glossary · $terms",
            active = segment == GlossarySegment.GLOSSARY,
            palette = palette,
            modifier = Modifier.weight(1f),
            onClick = { onSegment(GlossarySegment.GLOSSARY) },
        )
        SegmentHalf(
            label = "Themes · $themes",
            active = segment == GlossarySegment.THEMES,
            palette = palette,
            modifier = Modifier.weight(1f),
            onClick = { onSegment(GlossarySegment.THEMES) },
        )
    }
}

@Composable
private fun SegmentHalf(
    label: String,
    active: Boolean,
    palette: GitaPalette,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(999.dp)
    Box(
        modifier = modifier
            .fillMaxSize()
            .clip(shape)
            .background(if (active) palette.accentSoft else androidx.compose.ui.graphics.Color.Transparent)
            .border(1.dp, if (active) palette.accent else androidx.compose.ui.graphics.Color.Transparent, shape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        GitaText(
            text = label,
            style = gitaStyle(
                11.8f,
                if (active) palette.accentInk else palette.inkMuted,
                weight = if (active) 600 else 500,
                lineHeight = 1.3f,
            ),
            maxLines = 1,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GlossaryCard(
    term: GitaGlossaryTerm,
    data: GitaData,
    palette: GitaPalette,
    onOpenVerse: (String) -> Unit,
) {
    GitaCard(
        modifier = Modifier
            .fillMaxWidth()
            .height(124.dp),
        palette = palette,
        railColor = palette.accent,
        railVerticalPadding = 14.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 12.dp),
            verticalAlignment = Alignment.Top,
        ) {
            GitaText(
                text = term.sanskrit,
                modifier = Modifier.width(118.dp),
                style = gitaStyle(19f, palette.ink, GitaFonts.Sanskrit, 600, lineHeight = 1.3f),
                maxLines = 1,
            )
            GitaText(
                text = term.iast,
                modifier = Modifier.weight(1f).padding(top = 5.dp),
                style = gitaStyle(15.5f, palette.inkMuted, GitaFonts.Crimson, 400, lineHeight = 1.3f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        GitaText(
            text = term.meaning,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 46.dp),
            style = gitaStyle(11.6f, palette.inkMuted, weight = 400, lineHeight = 1.45f),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 86.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            term.keyVerses.forEach { verseId ->
                VersePill(
                    verseId = verseId,
                    data = data,
                    palette = palette,
                    fontSize = 11.4f,
                    onOpenVerse = onOpenVerse,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ThemeCard(
    theme: GitaTheme,
    data: GitaData,
    palette: GitaPalette,
    onOpenVerse: (String) -> Unit,
) {
    GitaCard(
        modifier = Modifier
            .fillMaxWidth()
            .height(94.dp),
        palette = palette,
        railColor = palette.accent,
        railVerticalPadding = 11.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 10.dp),
        ) {
            GitaText(
                text = "Chapters ${theme.chapters.joinToString(", ")}",
                style = gitaStyle(
                    9.8f,
                    palette.accentInk,
                    weight = 600,
                    letterSpacing = 0.5f,
                    lineHeight = 1.3f,
                ),
                maxLines = 1,
            )
            Spacer(Modifier.height(4.dp))
            GitaText(
                text = theme.title,
                style = gitaStyle(16f, palette.ink, GitaFonts.Crimson, 600, lineHeight = 1.22f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                theme.keyVerses.forEach { verseId ->
                    VersePill(
                        verseId = verseId,
                        data = data,
                        palette = palette,
                        fontSize = 11.4f,
                        onOpenVerse = onOpenVerse,
                    )
                }
            }
        }
    }
}
