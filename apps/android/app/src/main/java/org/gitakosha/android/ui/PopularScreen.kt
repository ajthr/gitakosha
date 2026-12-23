package org.gitakosha.android.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.gitakosha.android.data.GitaData
import org.gitakosha.android.data.PopularEntry

@Composable
fun PopularScreen(
    data: GitaData,
    palette: GitaPalette,
    onOpenVerse: (String) -> Unit,
) {
    val entries = remember(data) { data.popularEntries() }
    val listState = rememberLazyListState()
    val remaining by remember(entries.size) {
        derivedStateOf {
            (entries.size - (listState.firstVisibleItemIndex + 6)).coerceAtLeast(0)
        }
    }
    Column(modifier = Modifier.fillMaxSize()) {
        GitaText(
            text = "Popular Verses",
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp),
            style = gitaStyle(34f, palette.ink, GitaFonts.Crimson, 600, lineHeight = 1.2f),
        )
        Spacer(Modifier.height(14.dp))
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            state = listState,
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 4.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            itemsIndexed(entries, key = { _, entry -> entry.verse.id }) { _, entry ->
                PopularCard(
                    entry = entry,
                    palette = palette,
                    onClick = { onOpenVerse(entry.verse.id) },
                )
            }
        }
        GitaText(
            text = if (remaining > 0) {
                "Showing ${(entries.size - remaining).coerceAtLeast(0)} of ${entries.size} · scroll for all →"
            } else {
                "Showing all ${entries.size} popular verses"
            },
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 14.dp),
            style = gitaStyle(10.8f, palette.inkSubtle, weight = 500, lineHeight = 1.4f),
        )
    }
}

@Composable
private fun PopularCard(
    entry: PopularEntry,
    palette: GitaPalette,
    onClick: () -> Unit,
) {
    GitaCard(
        modifier = Modifier
            .fillMaxWidth()
            .height(100.dp),
        palette = palette,
        railColor = palette.accent,
        railVerticalPadding = 14.dp,
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 10.dp),
            verticalAlignment = Alignment.Top,
        ) {
            GitaText(
                text = entry.verse.reference,
                modifier = Modifier.width(30.dp),
                style = gitaStyle(
                    11f,
                    palette.accentInk,
                    weight = 700,
                    letterSpacing = 0.2f,
                    lineHeight = 1.3f,
                ),
                maxLines = 1,
            )
            Spacer(Modifier.width(6.dp))
            GitaText(
                text = entry.title,
                modifier = Modifier.weight(1f),
                style = gitaStyle(15.2f, palette.ink, GitaFonts.Crimson, 600, lineHeight = 1.2f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        GitaText(
            text = entry.verse.popularPreview,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 34.dp),
            style = gitaStyle(
                13.4f,
                palette.ink,
                GitaFonts.Sanskrit,
                500,
                lineHeight = 1.42f,
            ),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
