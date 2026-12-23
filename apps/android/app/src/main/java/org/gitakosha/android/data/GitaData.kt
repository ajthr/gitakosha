package org.gitakosha.android.data

import java.text.Normalizer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class GitaData(
    val chapters: List<GitaChapter> = emptyList(),
    val verses: List<GitaVerse> = emptyList(),
    val glossary: List<GitaGlossaryTerm> = emptyList(),
    val themes: List<GitaTheme> = emptyList(),
    @SerialName("audit_log") val auditLog: List<GitaAudit> = emptyList(),
    val popular: List<List<String>> = emptyList(),
    val sources: Map<String, GitaSource> = emptyMap(),
    @SerialName("meta") val meta: GitaMeta = GitaMeta(),
) {
    private val versesById: Map<String, GitaVerse> by lazy { verses.associateBy { it.id } }
    private val chaptersByNumber: Map<Int, GitaChapter> by lazy { chapters.associateBy { it.number } }

    fun verse(id: String): GitaVerse? = versesById[id]
    fun chapter(number: Int): GitaChapter? = chaptersByNumber[number]

    fun versesInChapter(chapter: Int): List<GitaVerse> = verses.filter { it.c == chapter }

    fun versesFor(
        scopeAll: Boolean,
        chapter: Int,
        speaker: String?,
    ): List<GitaVerse> = verses.filter { verse ->
        (scopeAll || verse.c == chapter) && (speaker == null || verse.spk == speaker)
    }

    fun countFor(scopeAll: Boolean, chapter: Int, speaker: String?): Int =
        versesFor(scopeAll, chapter, speaker).size

    fun nextVerse(currentId: String): GitaVerse? {
        val index = verses.indexOfFirst { it.id == currentId }
        return verses.getOrNull(index + 1)
    }

    fun previousVerse(currentId: String): GitaVerse? {
        val index = verses.indexOfFirst { it.id == currentId }
        return if (index > 0) verses[index - 1] else null
    }

    fun popularEntries(): List<PopularEntry> = popular.mapNotNull { entry ->
        val verseId = entry.getOrNull(0) ?: return@mapNotNull null
        val verse = verse(verseId) ?: return@mapNotNull null
        PopularEntry(
            verse = verse,
            title = entry.getOrNull(1)?.takeIf { it.isNotBlank() } ?: verse.reference,
        )
    }

    /** Local, accent-insensitive search over the bundled edition. */
    fun search(
        query: String,
        scopeAll: Boolean,
        chapter: Int,
        speaker: String?,
        limit: Int = 120,
    ): SearchResult {
        val raw = query.trim()
        if (raw.length < 2) return SearchResult(total = 0, verses = emptyList())
        val needle = fold(raw)
        val reference = dottedReference(raw)
        // A trailing Latin "a" is commonly a case ending (dharma -> dharm-,
        // karma -> karm-), so also accept the stem for longer queries. This
        // mirrors the source app's forgiving search over inflected IAST.
        val alternatives = buildList {
            add(needle)
            if (needle.length >= 4 && needle.last() == 'a') add(needle.dropLast(1))
        }
        fun matches(value: String): Boolean {
            val folded = fold(value)
            return alternatives.any { it.isNotEmpty() && folded.contains(it) }
        }
        val matches = versesFor(scopeAll, chapter, speaker).filter { verse ->
            if (reference != null) {
                val (refChapter, refVerse) = reference
                val direct = verse.c == refChapter && verse.v == refVerse
                val alt = verse.c == 13 && refChapter == 13 && verse.v + 1 == refVerse
                if (direct || alt) return@filter true
            }
            val fields = listOf(
                verse.sa,
                verse.tr,
                verse.en,
                verse.rd,
                verse.lit,
                verse.pr,
                verse.id,
                verse.reference,
                "BG-${verse.c.toString().padStart(2, '0')}-${verse.v.toString().padStart(3, '0')}",
                verse.spk,
                verse.lst,
            )
            fields.any(::matches)
        }.sortedWith(
            compareBy<GitaVerse> { verse ->
                val exactReference = verse.reference == raw ||
                    verse.id.equals(raw, ignoreCase = true)
                val english = alternatives.any { alt ->
                    alt.isNotEmpty() && (fold(verse.en).contains(alt) || fold(verse.rd).contains(alt))
                }
                when {
                    exactReference -> 0
                    reference != null && verse.c == reference.first &&
                        (verse.v == reference.second ||
                            (verse.c == 13 && verse.v + 1 == reference.second)) -> 0
                    english -> 1
                    else -> 2
                }
            }.thenBy { verse -> verse.g },
        )
        return SearchResult(total = matches.size, verses = matches.take(limit))
    }

    fun speakers(): List<String> = verses.map { it.spk }.filter { it.isNotBlank() }.distinct()

    fun sourceTitle(id: String?): String? =
        id?.let { sources[it]?.title?.takeIf { title -> title.isNotBlank() } }
}

data class PopularEntry(val verse: GitaVerse, val title: String)

data class SearchResult(val total: Int, val verses: List<GitaVerse>)

@Serializable
data class GitaChapter(
    @SerialName("chapter") val number: Int = 0,
    @SerialName("sanskrit_name") val sanskritName: String = "",
    @SerialName("iast_name") val iastName: String = "",
    @SerialName("english_name") val englishName: String = "",
    @SerialName("verse_count") val verseCount: Int = 0,
    val intro: String = "",
    @SerialName("research_status") val researchStatus: String = "",
) {
    val displayNumber: String get() = number.toString().padStart(2, '0')
    val hasCommentary: Boolean get() = number == 1
}

@Serializable
data class GitaVerse(
    val id: String = "",
    val c: Int = 0,
    val v: Int = 0,
    val g: Int = 0,
    val sa: String = "",
    val tr: String = "",
    val en: String = "",
    val rd: String = "",
    val lit: String = "",
    val pr: String = "",
    val st: String = "",
    val r700: String = "",
    val rn: String = "",
    val spk: String = "",
    val lst: String = "",
    val wbw: List<GitaWord> = emptyList(),
    val sum: String? = null,
    val det: String? = null,
    val con: List<String> = emptyList(),
    val pra: String? = null,
    val mis: List<String> = emptyList(),
    val int: List<GitaInterpretation> = emptyList(),
    val xr: List<GitaXref> = emptyList(),
    val ref: List<String> = emptyList(),
    val src: List<GitaCitation> = emptyList(),
    val pre: GitaPrelude? = null,
    @SerialName("var") val variantNote: String = "",
) {
    val reference: String get() = "$c.$v"
    val hasCommentary: Boolean
        get() = st == "drafted" || sum != null || det != null || wbw.isNotEmpty()
    val statusLabel: String
        get() = when (st) {
            "drafted" -> "Drafted"
            "reviewed" -> "Reviewed"
            "published" -> "Published"
            else -> st.replaceFirstChar { it.uppercase() }.ifBlank { "Draft" }
        }
    val translation: String get() = en.ifBlank { rd }
    val speakerPair: String
        get() = when {
            spk.isNotBlank() && lst.isNotBlank() -> "$spk → $lst"
            spk.isNotBlank() -> spk
            else -> "Bhagavad Gītā"
        }
    val popularPreview: String
        get() = sa.lines().map { it.trim() }.filter { it.isNotEmpty() }.takeLast(2).joinToString(" ")
    val explanationBody: String get() = det?.takeIf { it.isNotBlank() } ?: sum.orEmpty()
    val practicalBody: String get() = pra?.takeIf { it.isNotBlank() } ?: ""
    val hasExplanation: Boolean get() = explanationBody.isNotBlank() || wbw.isNotEmpty()
}

@Serializable
data class GitaWord(
    val sanskrit: String = "",
    val iast: String = "",
    val root: String? = null,
    val grammar: String? = null,
    val pos: String? = null,
    val literal: String? = null,
    val contextual: String? = null,
)

@Serializable
data class GitaInterpretation(
    val tradition: String = "",
    val commentator: String = "",
    val summary: String = "",
)

@Serializable
data class GitaXref(
    @SerialName("target_id") val targetId: String = "",
    val relationship: String = "",
    val note: String? = null,
)

@Serializable
data class GitaPrelude(
    val sa: String = "",
    val tr: String = "",
    val en: String = "",
    val lit: String = "",
    val rd: String = "",
    val pr: String = "",
    val src: List<GitaCitation> = emptyList(),
)

@Serializable
data class GitaCitation(
    val r: String = "",
    val n: String = "",
    val u: String? = null,
)

@Serializable
data class GitaGlossaryTerm(
    val id: String = "",
    val sanskrit: String = "",
    val iast: String = "",
    @SerialName("short_meaning") val meaning: String = "",
    @SerialName("key_verses") val keyVerses: List<String> = emptyList(),
)

@Serializable
data class GitaTheme(
    val id: String = "",
    val title: String = "",
    val chapters: List<Int> = emptyList(),
    @SerialName("key_verses") val keyVerses: List<String> = emptyList(),
)

@Serializable
data class GitaAudit(
    val id: String = "",
    val field: String = "",
    val was: String? = null,
    val now: String? = null,
    val why: String? = null,
)

@Serializable
data class GitaSource(
    val title: String = "",
    val url: String? = null,
    val license: String? = null,
    val attribution: String? = null,
)

@Serializable
data class GitaMeta(
    val version: String = "",
    val title: String = "",
)

object GitaDataLoader {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    fun parse(raw: String): GitaData = json.decodeFromString(raw)
}

/** "BG-01-001" -> "1.1", so pills match the reference typography of the reader. */
fun verseLabelFromId(id: String): String {
    val parts = id.split('-')
    if (parts.size >= 3) {
        val chapter = parts[1].toIntOrNull()
        val verse = parts[2].toIntOrNull()
        if (chapter != null && verse != null) return "$chapter.$verse"
    }
    return id
}

private val DOTTED_REFERENCE = Regex("^(\\d{1,2})\\.(\\d{1,3})$")

private fun dottedReference(raw: String): Pair<Int, Int>? {
    val match = DOTTED_REFERENCE.matchEntire(raw) ?: return null
    val chapter = match.groupValues[1].toIntOrNull() ?: return null
    val verse = match.groupValues[2].toIntOrNull() ?: return null
    return chapter to verse
}

private fun fold(value: String): String {
    val decomposed = Normalizer.normalize(value, Normalizer.Form.NFD)
    val out = StringBuilder(decomposed.length)
    var devanagariBase = false
    for (ch in decomposed) {
        val type = Character.getType(ch)
        val isMark = type == Character.NON_SPACING_MARK.toInt() ||
            type == Character.COMBINING_SPACING_MARK.toInt()
        if (isMark) {
            if (devanagariBase) out.append(ch)
        } else {
            devanagariBase = ch.code in 0x0900..0x097F
            out.append(ch.lowercaseChar())
        }
    }
    return out.toString()
}
