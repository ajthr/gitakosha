package org.gitakosha.android.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import org.gitakosha.android.data.GitaData
import org.gitakosha.android.data.GitaVerse
import org.gitakosha.android.data.GitaWord
import org.gitakosha.android.data.verseLabelFromId

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReaderPane(
    state: GitakoshaUiState,
    data: GitaData,
    verse: GitaVerse,
    palette: GitaPalette,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onOpenVerse: (String) -> Unit,
) {
    val editableScale = state.readingScale
    val scrollState = rememberScrollState()
    var toast by remember { mutableStateOf("") }
    var misunderstandingOpen by remember(verse.id) { mutableStateOf(false) }
    var reflectionOpen by remember(verse.id) { mutableStateOf(false) }
    var interpretationsOpen by remember(verse.id) { mutableStateOf(false) }

    LaunchedEffect(verse.id, state.readerResetKey) {
        scrollState.scrollTo(0)
    }
    LaunchedEffect(toast) {
        if (toast.isNotBlank()) {
            delay(1600)
            toast = ""
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(scrollState)
                    .padding(horizontal = 16.dp)
                    .padding(top = 16.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                ReaderHeader(verse = verse, totalVerses = data.verses.size, palette = palette)
                VerseHero(verse = verse, data = data, palette = palette, scale = editableScale)
                verse.pre?.let { prelude ->
                    PreludeCard(prelude = prelude, chapter = verse.c, palette = palette, scale = editableScale)
                }
                TranslationCard(verse = verse, palette = palette, scale = editableScale)
                if (verse.lit.isNotBlank()) {
                    LiteralCard(verse = verse, palette = palette, scale = editableScale)
                }
                CommentarySection(
                    verse = verse,
                    data = data,
                    palette = palette,
                    scale = editableScale,
                    misunderstandingOpen = misunderstandingOpen,
                    onToggleMisunderstandings = { misunderstandingOpen = !misunderstandingOpen },
                    reflectionOpen = reflectionOpen,
                    onToggleReflection = { reflectionOpen = !reflectionOpen },
                    interpretationsOpen = interpretationsOpen,
                    onToggleInterpretations = { interpretationsOpen = !interpretationsOpen },
                )
                if (verse.xr.isNotEmpty()) {
                    CrossReferencesCard(
                        verse = verse,
                        palette = palette,
                        onOpenVerse = onOpenVerse,
                    )
                }
                if (verse.src.isNotEmpty()) {
                    SourcesCard(verse = verse, data = data, palette = palette)
                }
                if (verse.variantNote.isNotBlank()) {
                    GitaCard(
                        modifier = Modifier.fillMaxWidth(),
                        palette = palette,
                        color = palette.surfaceAlt,
                    ) {
                        Column(Modifier.padding(16.dp)) {
                            GitaText(
                                text = "EDITORIAL NOTE",
                                style = gitaStyle(10.4f, palette.accentInk, weight = 600, letterSpacing = 0.6f),
                            )
                            Spacer(Modifier.height(6.dp))
                            GitaText(
                                text = verse.variantNote,
                                style = gitaStyle(11.2f * editableScale, palette.inkMuted, lineHeight = 1.45f),
                            )
                        }
                    }
                }
            }
            ReaderPager(
                data = data,
                verse = verse,
                palette = palette,
                onPrevious = onPrevious,
                onNext = onNext,
            )
        }
        if (toast.isNotBlank()) {
            GitaPill(
                text = toast,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 86.dp),
                background = palette.ink,
                borderColor = palette.ink,
                textColor = palette.bg,
                fontSize = 12f,
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            )
        }
    }
}

@Composable
private fun ReaderHeader(verse: GitaVerse, totalVerses: Int, palette: GitaPalette) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GitaText(
                text = "VERSE ${verse.c}.${verse.v}  ·  CHAPTER ${verse.c}",
                style = gitaStyle(10.8f, palette.accentInk, weight = 600, letterSpacing = 0.7f, lineHeight = 1.3f),
            )
            GitaText(
                text = "${verse.g} / $totalVerses",
                style = gitaStyle(10.8f, palette.inkSubtle, weight = 600, lineHeight = 1.3f),
            )
        }
        Spacer(Modifier.height(7.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            GitaPill(
                text = verse.speakerPair,
                background = palette.surfaceAlt,
                borderColor = palette.border,
                textColor = palette.inkMuted,
                fontSize = 11.2f,
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                minHeight = 28.dp,
            )
            if (verse.hasCommentary) {
                GitaPill(
                    text = "★ ${if (verse.st == "drafted") "Drafted commentary" else "${verse.statusLabel} commentary"}",
                    background = palette.accentSoft,
                    borderColor = palette.accent,
                    textColor = palette.accentInk,
                    fontSize = 11.2f,
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    minHeight = 28.dp,
                )
            } else {
                GitaPill(
                    text = "Text + translation",
                    background = palette.surfaceAlt,
                    borderColor = palette.border,
                    textColor = palette.inkMuted,
                    fontSize = 11.2f,
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    minHeight = 28.dp,
                )
            }
        }
    }
}

@Composable
private fun VerseHero(verse: GitaVerse, data: GitaData, palette: GitaPalette, scale: Float) {
    val chapter = data.chapter(verse.c)
    val context = LocalContext.current
    fun copy(label: String, value: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText(label, value))
        Toast.makeText(context, "$label copied", Toast.LENGTH_SHORT).show()
    }

    GitaCard(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 344.dp),
        palette = palette,
        radius = 16.dp,
    ) {
        Column(Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .padding(horizontal = 20.dp)
                    .fillMaxWidth()
                    .height(3.dp)
                    .clip(RoundedCornerShape(1.5.dp))
                    .background(palette.accent),
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 18.dp, end = 18.dp, top = 13.dp, bottom = 18.dp),
            ) {
                GitaText(
                    text = "CHAPTER ${verse.c}  ·  ${chapter?.iastName.orEmpty().uppercase()}",
                    style = gitaStyle(
                        10.4f,
                        palette.accentInk,
                        weight = 600,
                        letterSpacing = 0.5f,
                        lineHeight = 1.3f,
                    ),
                )
                Spacer(Modifier.height(8.dp))
                GitaText(
                    text = verse.sa,
                    style = gitaStyle(
                        size = 21.5f * scale,
                        color = palette.ink,
                        family = GitaFonts.Sanskrit,
                        weight = 600,
                        lineHeight = 1.62f,
                    ),
                )
                Spacer(Modifier.height(24.dp))
                GitaText(
                    text = verse.tr,
                    style = gitaStyle(
                        size = 13.5f * scale,
                        color = palette.inkMuted,
                        family = GitaFonts.Crimson,
                        lineHeight = 1.5f,
                    ),
                )
                Spacer(Modifier.height(24.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CopyButton(
                        label = "Copy link",
                        palette = palette,
                        onClick = { copy("Link", "https://gitakosha.org/${verse.c}/${verse.v}/") },
                    )
                    CopyButton(
                        label = "Copy Sanskrit",
                        palette = palette,
                        onClick = { copy("Sanskrit", verse.sa) },
                    )
                    CopyButton(
                        label = "Copy IAST",
                        palette = palette,
                        onClick = { copy("IAST", verse.tr) },
                    )
                }
            }
        }
    }
}

@Composable
private fun CopyButton(label: String, palette: GitaPalette, onClick: () -> Unit) {
    GitaPill(
        text = label,
        background = palette.surfaceAlt,
        borderColor = palette.surfaceAlt,
        textColor = palette.ink,
        fontSize = 11.8f,
        fontWeight = 600,
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        minHeight = 40.dp,
        onClick = onClick,
    )
}

@Composable
private fun PreludeCard(
    prelude: org.gitakosha.android.data.GitaPrelude,
    chapter: Int,
    palette: GitaPalette,
    scale: Float,
) {
    GitaCard(
        modifier = Modifier.fillMaxWidth(),
        palette = palette,
        color = palette.accentSoft,
        borderColor = palette.border,
        railColor = palette.accent,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 18.dp),
        ) {
            GitaText(
                text = "PRELUDE TO CHAPTER $chapter  ·  UNNUMBERED",
                style = gitaStyle(10.4f, palette.accentInk, weight = 600, letterSpacing = 0.5f, lineHeight = 1.3f),
            )
            Spacer(Modifier.height(8.dp))
            GitaText(
                text = prelude.sa,
                style = gitaStyle(17f * scale, palette.ink, GitaFonts.Sanskrit, 600, lineHeight = 1.55f),
            )
            Spacer(Modifier.height(8.dp))
            GitaText(
                text = prelude.tr,
                style = gitaStyle(12.6f * scale, palette.inkMuted, GitaFonts.Crimson, lineHeight = 1.45f),
            )
            val translation = prelude.rd.ifBlank { prelude.en }
            if (translation.isNotBlank()) {
                Spacer(Modifier.height(10.dp))
                GitaText(
                    text = translation,
                    style = gitaStyle(13.4f * scale, palette.ink, GitaFonts.Crimson, lineHeight = 1.45f),
                )
            }
        }
    }
}

@Composable
private fun TranslationCard(verse: GitaVerse, palette: GitaPalette, scale: Float) {
    val body = verse.rd.ifBlank { verse.en }.ifBlank { verse.pr }
    if (body.isBlank()) return
    GitaCard(
        modifier = Modifier.fillMaxWidth(),
        palette = palette,
        railColor = palette.accent,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 18.dp),
        ) {
            GitaText(
                text = "CONTEMPORARY TRANSLATION",
                style = gitaStyle(10.4f, palette.accentInk, weight = 600, letterSpacing = 0.6f, lineHeight = 1.3f),
            )
            Spacer(Modifier.height(8.dp))
            GitaText(
                text = body,
                style = gitaStyle(16f * scale, palette.ink, GitaFonts.Crimson, lineHeight = 1.48f),
            )
            Spacer(Modifier.height(18.dp))
            GitaText(
                text = "Literal translation, word-by-word, commentary and sources continue below.",
                style = gitaStyle(11f, palette.inkSubtle, lineHeight = 1.4f),
            )
        }
    }
}

@Composable
private fun LiteralCard(verse: GitaVerse, palette: GitaPalette, scale: Float) {
    GitaCard(
        modifier = Modifier.fillMaxWidth(),
        palette = palette,
        railColor = palette.accent,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 18.dp),
        ) {
            GitaText(
                text = "LITERAL TRANSLATION",
                style = gitaStyle(10.4f, palette.accentInk, weight = 600, letterSpacing = 0.6f, lineHeight = 1.3f),
            )
            Spacer(Modifier.height(8.dp))
            GitaText(
                text = verse.lit,
                style = gitaStyle(14.2f * scale, palette.ink, GitaFonts.Crimson, lineHeight = 1.5f),
            )
        }
    }
}

@Composable
private fun CommentarySection(
    verse: GitaVerse,
    data: GitaData,
    palette: GitaPalette,
    scale: Float,
    misunderstandingOpen: Boolean,
    onToggleMisunderstandings: () -> Unit,
    reflectionOpen: Boolean,
    onToggleReflection: () -> Unit,
    interpretationsOpen: Boolean,
    onToggleInterpretations: () -> Unit,
) {
    if (!verse.hasCommentary) {
        GitaCard(modifier = Modifier.fillMaxWidth(), palette = palette) {
            Column(Modifier.padding(16.dp)) {
                GitaText(
                    text = "COMMENTARY",
                    style = gitaStyle(10.4f, palette.accentInk, weight = 600, letterSpacing = 0.6f),
                )
                Spacer(Modifier.height(8.dp))
                GitaText(
                    text = "Commentary is unavailable for this verse.",
                    style = gitaStyle(11.8f, palette.inkMuted, lineHeight = 1.45f),
                )
            }
        }
        return
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GitaText(
                text = "${verse.id}  ·  COMMENTARY",
                style = gitaStyle(10.8f, palette.accentInk, weight = 600, letterSpacing = 0.7f, lineHeight = 1.3f),
            )
            GitaPill(
                text = if (verse.st == "drafted") "★ Drafted" else verse.statusLabel,
                background = palette.accentSoft,
                borderColor = palette.accent,
                textColor = palette.accentInk,
                fontSize = 10.8f,
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 9.dp, vertical = 5.dp),
                minHeight = 26.dp,
            )
        }
        if (verse.wbw.isNotEmpty()) {
            GitaText(
                text = "Word-by-word analysis",
                style = gitaStyle(21f, palette.ink, GitaFonts.Crimson, 600, lineHeight = 1.25f),
            )
            WordTable(words = verse.wbw, palette = palette, scale = scale)
        }
        if (verse.explanationBody.isNotBlank()) {
            ExplanationCard(verse = verse, palette = palette, scale = scale)
        }
        if (verse.practicalBody.isNotBlank()) {
            PracticalCard(verse = verse, palette = palette, scale = scale)
        }
        if (verse.mis.isNotEmpty()) {
            AccordionCard(
                title = "Misunderstandings",
                meta = "${verse.mis.size} notes",
                expanded = misunderstandingOpen,
                onToggle = onToggleMisunderstandings,
                palette = palette,
            ) {
                verse.mis.forEach { note ->
                    GitaText(
                        text = "•  $note",
                        style = gitaStyle(11.6f * scale, palette.inkMuted, lineHeight = 1.45f),
                    )
                }
            }
        }
        if (verse.ref.isNotEmpty()) {
            AccordionCard(
                title = "Reflection",
                meta = "${verse.ref.size} prompts",
                expanded = reflectionOpen,
                onToggle = onToggleReflection,
                palette = palette,
            ) {
                verse.ref.forEach { prompt ->
                    GitaText(
                        text = "•  $prompt",
                        style = gitaStyle(11.6f * scale, palette.inkMuted, lineHeight = 1.45f),
                    )
                }
            }
        }
        if (verse.int.isNotEmpty()) {
            AccordionCard(
                title = "Interpretations of the commentators",
                meta = "${verse.int.size} views",
                expanded = interpretationsOpen,
                onToggle = onToggleInterpretations,
                palette = palette,
            ) {
                verse.int.forEachIndexed { index, view ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        GitaText(
                            text = "${view.tradition} — ${view.commentator}".uppercase(),
                            style = gitaStyle(9.8f, palette.accentInk, weight = 600, letterSpacing = 0.4f),
                        )
                        GitaText(
                            text = view.summary,
                            style = gitaStyle(11.6f * scale, palette.inkMuted, lineHeight = 1.45f),
                        )
                    }
                    if (index < verse.int.lastIndex) {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(palette.border),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WordTable(words: List<GitaWord>, palette: GitaPalette, scale: Float) {
    GitaCard(modifier = Modifier.fillMaxWidth(), palette = palette) {
        Column(Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp))
                    .background(palette.surfaceAlt)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GitaText(
                    text = "SANSKRIT",
                    modifier = Modifier.weight(0.30f),
                    style = gitaStyle(9.8f, palette.inkSubtle, weight = 600, letterSpacing = 0.5f),
                )
                GitaText(
                    text = "IAST",
                    modifier = Modifier.weight(0.28f),
                    style = gitaStyle(9.8f, palette.inkSubtle, weight = 600, letterSpacing = 0.5f),
                )
                GitaText(
                    text = "LITERAL",
                    modifier = Modifier.weight(0.42f),
                    style = gitaStyle(9.8f, palette.inkSubtle, weight = 600, letterSpacing = 0.5f),
                )
            }
            words.forEachIndexed { index, word ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    GitaText(
                        text = word.sanskrit,
                        modifier = Modifier.weight(0.30f).padding(end = 4.dp),
                        style = gitaStyle(14.6f * scale, palette.ink, GitaFonts.Sanskrit, 600, lineHeight = 1.3f),
                    )
                    GitaText(
                        text = word.iast,
                        modifier = Modifier.weight(0.28f).padding(end = 4.dp),
                        style = gitaStyle(12.6f * scale, palette.inkMuted, GitaFonts.Crimson, lineHeight = 1.3f),
                    )
                    GitaText(
                        text = word.literal ?: word.contextual.orEmpty(),
                        modifier = Modifier.weight(0.42f),
                        style = gitaStyle(11.6f * scale, palette.ink, lineHeight = 1.3f),
                    )
                }
                if (index < words.lastIndex) {
                    Box(
                        Modifier
                            .padding(horizontal = 12.dp)
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(palette.border),
                    )
                }
            }
        }
    }
}

@Composable
private fun ExplanationCard(verse: GitaVerse, palette: GitaPalette, scale: Float) {
    GitaCard(
        modifier = Modifier.fillMaxWidth(),
        palette = palette,
        railColor = palette.accent,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 18.dp),
        ) {
            GitaText(
                text = "EXPLANATION & CONTEXT",
                style = gitaStyle(10.4f, palette.accentInk, weight = 600, letterSpacing = 0.6f, lineHeight = 1.3f),
            )
            Spacer(Modifier.height(8.dp))
            GitaText(
                text = verse.explanationBody,
                style = gitaStyle(14.2f * scale, palette.ink, GitaFonts.Crimson, lineHeight = 1.5f),
            )
            if (verse.con.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    verse.con.forEach { concept ->
                        GitaPill(
                            text = concept,
                            background = palette.surfaceAlt,
                            borderColor = palette.border,
                            textColor = palette.inkMuted,
                            fontSize = 10f,
                            fontWeight = 500,
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PracticalCard(verse: GitaVerse, palette: GitaPalette, scale: Float) {
    GitaCard(
        modifier = Modifier.fillMaxWidth(),
        palette = palette,
        color = palette.accentSoft,
        borderColor = palette.border,
        railColor = palette.accent,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 16.dp),
        ) {
            GitaText(
                text = "PRACTICAL APPLICATION",
                style = gitaStyle(10.4f, palette.accentInk, weight = 600, letterSpacing = 0.6f, lineHeight = 1.3f),
            )
            Spacer(Modifier.height(6.dp))
            GitaText(
                text = verse.practicalBody,
                style = gitaStyle(11.8f * scale, palette.inkMuted, lineHeight = 1.42f),
            )
        }
    }
}

@Composable
private fun AccordionCard(
    title: String,
    meta: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    palette: GitaPalette,
    content: @Composable () -> Unit,
) {
    GitaCard(modifier = Modifier.fillMaxWidth(), palette = palette) {
        Column(Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggle)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GitaText(
                    text = title,
                    modifier = Modifier.weight(1f),
                    style = gitaStyle(12.6f, palette.ink, weight = 600, lineHeight = 1.3f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                GitaText(
                    text = meta,
                    style = gitaStyle(10.6f, palette.inkSubtle, weight = 500, lineHeight = 1.3f),
                )
                Spacer(Modifier.width(12.dp))
                GitaText(
                    text = if (expanded) "−" else "+",
                    style = gitaStyle(18f, palette.accentInk, lineHeight = 1.2f),
                )
            }
            if (expanded) {
                Box(
                    Modifier
                        .padding(horizontal = 16.dp)
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(palette.border),
                )
                Column(
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    content()
                }
            }
        }
    }
}

@Composable
private fun CrossReferencesCard(
    verse: GitaVerse,
    palette: GitaPalette,
    onOpenVerse: (String) -> Unit,
) {
    GitaCard(modifier = Modifier.fillMaxWidth(), palette = palette) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            GitaText(
                text = "CROSS-REFERENCES",
                style = gitaStyle(10.4f, palette.accentInk, weight = 600, letterSpacing = 0.6f, lineHeight = 1.3f),
            )
            verse.xr.forEach { xref ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                ) {
                    GitaPill(
                        text = verseLabelFromId(xref.targetId),
                        background = palette.accentSoft,
                        borderColor = palette.accent,
                        textColor = palette.accentInk,
                        fontSize = 11.4f,
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 9.dp, vertical = 5.dp),
                        minHeight = 26.dp,
                        onClick = { onOpenVerse(xref.targetId) },
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        GitaText(
                            text = xref.relationship.replace('_', ' '),
                            style = gitaStyle(11.4f, palette.ink, weight = 600, lineHeight = 1.35f),
                        )
                        xref.note?.takeIf { it.isNotBlank() }?.let { note ->
                            Spacer(Modifier.height(2.dp))
                            GitaText(
                                text = note,
                                style = gitaStyle(11f, palette.inkMuted, lineHeight = 1.4f),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SourcesCard(verse: GitaVerse, data: GitaData, palette: GitaPalette) {
    GitaCard(modifier = Modifier.fillMaxWidth(), palette = palette) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            GitaText(
                text = "SOURCES",
                style = gitaStyle(10.4f, palette.accentInk, weight = 600, letterSpacing = 0.6f, lineHeight = 1.3f),
            )
            verse.src.distinctBy { it.r }.forEach { citation ->
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    GitaText(
                        text = data.sourceTitle(citation.r) ?: citation.r,
                        style = gitaStyle(11.4f, palette.ink, weight = 600, lineHeight = 1.35f),
                    )
                    if (citation.n.isNotBlank()) {
                        GitaText(
                            text = citation.n,
                            style = gitaStyle(10.6f, palette.inkMuted, lineHeight = 1.4f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ReaderPager(
    data: GitaData,
    verse: GitaVerse,
    palette: GitaPalette,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
) {
    val previous = remember(data, verse.id) { data.previousVerse(verse.id) }
    val next = remember(data, verse.id) { data.nextVerse(verse.id) }
    Column(Modifier.fillMaxWidth().background(palette.bg)) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(palette.border))
        Box(Modifier.fillMaxWidth().height(72.dp)) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .fillMaxHeight()
                    .then(if (previous != null) Modifier.clickable(onClick = onPrevious) else Modifier)
                    .padding(horizontal = 20.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                GitaText(
                    text = if (previous == null) "← Start" else "← Ch. ${previous.c}.${previous.v}",
                    style = gitaStyle(
                        12.4f,
                        if (previous == null) palette.inkSubtle else palette.accentInk,
                        weight = 600,
                        lineHeight = 1.3f,
                    ),
                )
            }
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                GitaText(
                    text = "#${verse.g} of ${data.verses.size}",
                    style = gitaStyle(12.4f, palette.inkMuted, weight = 600, lineHeight = 1.3f),
                )
                Spacer(Modifier.height(2.dp))
                GitaText(
                    text = "Use ← / →",
                    style = gitaStyle(10.4f, palette.inkSubtle, weight = 500, lineHeight = 1.3f),
                )
            }
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxHeight()
                    .then(if (next != null) Modifier.clickable(onClick = onNext) else Modifier)
                    .padding(horizontal = 20.dp),
                contentAlignment = Alignment.CenterEnd,
            ) {
                GitaText(
                    text = if (next == null) "End →" else "Ch. ${next.c}.${next.v} →",
                    style = gitaStyle(
                        12.4f,
                        if (next == null) palette.inkSubtle else palette.accentInk,
                        weight = 600,
                        lineHeight = 1.3f,
                    ),
                )
            }
        }
    }
}
