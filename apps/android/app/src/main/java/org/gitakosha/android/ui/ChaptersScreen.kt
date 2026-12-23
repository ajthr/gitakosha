package org.gitakosha.android.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.gitakosha.android.data.GitaChapter
import org.gitakosha.android.data.GitaData

@Composable
fun ChaptersScreen(
    data: GitaData,
    palette: GitaPalette,
    onOpenVerse: (String) -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 16.dp),
        ) {
            GitaText(
                text = "All 18 Chapters of the Bhagavad Gita",
                style = gitaStyle(27f, palette.ink, GitaFonts.Crimson, 600, lineHeight = 1.18f),
            )
            Spacer(Modifier.height(8.dp))
            GitaText(
                text = "The text has 700 verses in the traditional (Śaṅkara) count. Chapter 1 includes word-by-word analysis and commentary; every chapter includes Sanskrit, IAST and English.",
                style = gitaStyle(11.2f, palette.inkMuted, weight = 400, lineHeight = 1.5f),
            )
            Spacer(Modifier.height(14.dp))
        }
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(data.chapters, key = { it.number }) { chapter ->
                ChapterCard(
                    chapter = chapter,
                    palette = palette,
                    onClick = {
                        val first = data.versesInChapter(chapter.number).firstOrNull()
                        if (first != null) onOpenVerse(first.id)
                    },
                )
            }
        }
    }
}

@Composable
private fun ChapterCard(
    chapter: GitaChapter,
    palette: GitaPalette,
    onClick: () -> Unit,
) {
    val metaColor = if (chapter.hasCommentary) palette.accentInk else palette.inkSubtle
    val meta = if (chapter.hasCommentary) {
        "${chapter.verseCount} verses · ★ commentary"
    } else {
        "${chapter.verseCount} verses · Text + translation"
    }
    GitaCard(
        modifier = Modifier
            .fillMaxWidth()
            .height(140.dp),
        palette = palette,
        railColor = palette.accent,
        railVerticalPadding = 14.dp,
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 11.dp),
            verticalAlignment = Alignment.Top,
        ) {
            GitaText(
                text = "CHAPTER ${chapter.displayNumber}",
                modifier = Modifier.weight(1f),
                style = gitaStyle(
                    10f,
                    palette.accentInk,
                    weight = 600,
                    letterSpacing = 0.6f,
                    lineHeight = 1.3f,
                ),
            )
            Spacer(Modifier.width(8.dp))
            GitaText(
                text = meta,
                style = gitaStyle(
                    9.6f,
                    metaColor,
                    weight = 500,
                    lineHeight = 1.3f,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 28.dp),
        ) {
            GitaText(
                text = chapter.sanskritName,
                style = gitaStyle(
                    15f,
                    palette.accent,
                    GitaFonts.Sanskrit,
                    600,
                    lineHeight = 1.3f,
                ),
                maxLines = 1,
            )
            Spacer(Modifier.height(4.dp))
            GitaText(
                text = chapter.englishName,
                style = gitaStyle(
                    15.6f,
                    palette.ink,
                    GitaFonts.Crimson,
                    600,
                    lineHeight = 1.22f,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(24.dp))
            GitaText(
                text = chapter.intro,
                style = gitaStyle(
                    10.7f,
                    palette.inkMuted,
                    weight = 400,
                    lineHeight = 1.42f,
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
