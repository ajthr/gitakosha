package org.gitakosha.android.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.gitakosha.android.data.GitaAudit
import org.gitakosha.android.data.GitaData
import org.gitakosha.android.data.verseLabelFromId

@Composable
fun AboutScreen(
    data: GitaData,
    palette: GitaPalette,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.Top,
    ) {
        item {
            GitaText(
                text = "About this reference",
                style = gitaStyle(30f, palette.ink, GitaFonts.Crimson, 600, lineHeight = 1.2f),
            )
        }
        item {
            Spacer(Modifier.height(12.dp))
            InfoCard(
                label = "VERSE NUMBERING",
                body = "This reference follows the traditional 700-verse count (Śaṅkara’s text). Chapter 13 has 34 numbered verses. Arjuna’s opening question, prakṛtiṃ puruṣaṃ caiva, is included but not numbered: it appears as a prelude on the page for 13.1 (idaṃ śarīram). Some editions (for example Holy Bhagavad-Gita and Vedabase) number or merge that question, which brings the total to 701 and makes verses 13.2–13.35 in those editions one higher than here. Chapter 13 verses show a badge with that alternate number, and search matches it.",
                height = 188.dp,
                palette = palette,
            )
        }
        item {
            Spacer(Modifier.height(8.dp))
            InfoCard(
                label = "SOURCES AND LICENSING",
                body = "Sanskrit and IAST were cross-checked against each other for every verse. English translations are used under open licence; this is an open-source project.",
                height = 90.dp,
                palette = palette,
            )
        }
        item {
            Spacer(Modifier.height(12.dp))
            GitaText(
                text = "Corrections made in this edition (${data.auditLog.size})",
                style = gitaStyle(18.5f, palette.ink, GitaFonts.Crimson, 600, lineHeight = 1.25f),
            )
            Spacer(Modifier.height(13.dp))
        }
        itemsIndexed(data.auditLog, key = { _, audit -> audit.id + audit.field }) { index, audit ->
            if (index > 0) Spacer(Modifier.height(8.dp))
            AuditCard(audit = audit, palette = palette)
        }
    }
}

@Composable
private fun InfoCard(
    label: String,
    body: String,
    height: Dp,
    palette: GitaPalette,
) {
    GitaCard(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = height),
        palette = palette,
        railColor = palette.accent,
        railVerticalPadding = 14.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 14.dp),
        ) {
            GitaText(
                text = label,
                style = gitaStyle(
                    10.2f,
                    palette.accentInk,
                    weight = 600,
                    letterSpacing = 0.6f,
                    lineHeight = 1.3f,
                ),
            )
            Spacer(Modifier.height(6.dp))
            GitaText(
                text = body,
                style = gitaStyle(10.6f, palette.inkMuted, weight = 400, lineHeight = 1.48f),
            )
        }
    }
}

@Composable
private fun AuditCard(audit: GitaAudit, palette: GitaPalette) {
    GitaCard(
        modifier = Modifier
            .fillMaxWidth()
            .height(108.dp),
        palette = palette,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GitaPill(
                text = verseLabelFromId(audit.id),
                background = palette.accentSoft,
                borderColor = palette.accent,
                textColor = palette.accentInk,
                fontSize = 11.6f,
                fontWeight = 600,
                lineHeight = 1.35f,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                radius = 8.dp,
                minHeight = 26.dp,
            )
            Spacer(Modifier.width(8.dp))
            GitaText(
                text = audit.field,
                modifier = Modifier.weight(1f),
                style = gitaStyle(
                    10.6f,
                    palette.inkSubtle,
                    weight = 600,
                    letterSpacing = 0.3f,
                    lineHeight = 1.3f,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        val changeStyle = when (audit.field.lowercase()) {
            "devanagari" -> gitaStyle(
                14.4f,
                palette.ink,
                GitaFonts.Sanskrit,
                600,
                lineHeight = 1.35f,
            )
            "iast" -> gitaStyle(
                14.4f,
                palette.ink,
                GitaFonts.Crimson,
                600,
                lineHeight = 1.35f,
            )
            else -> gitaStyle(
                11.4f,
                palette.ink,
                GitaFonts.Inter,
                600,
                lineHeight = 1.35f,
            )
        }
        GitaText(
            text = "${audit.was.orEmpty()} → ${audit.now.orEmpty()}",
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 43.dp),
            style = changeStyle,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        GitaText(
            text = audit.why.orEmpty(),
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 69.dp),
            style = gitaStyle(10.4f, palette.inkMuted, weight = 400, lineHeight = 1.4f),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
