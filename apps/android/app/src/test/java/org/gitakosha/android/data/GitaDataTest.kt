package org.gitakosha.android.data

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GitaDataTest {
    private val data: GitaData by lazy { loadBundledData() }

    @Test
    fun bundledEdition_containsCompleteDataset() {
        assertEquals(18, data.chapters.size)
        assertEquals(700, data.verses.size)
        assertEquals(23, data.glossary.size)
        assertEquals(9, data.themes.size)
        assertEquals(14, data.popular.size)
        assertEquals(43, data.auditLog.size)
        assertEquals(8, data.sources.size)
        assertEquals(47, data.versesInChapter(1).size)
    }

    @Test
    fun chapterAndPopularHelpers_resolveContent() {
        val first = data.chapter(1)
        assertNotNull(first)
        assertEquals("The Yoga of Arjuna's Despondency", first?.englishName)
        assertTrue(first?.hasCommentary == true)

        val popular = data.popularEntries()
        assertEquals(14, popular.size)
        assertEquals("BG-02-014", popular.first().verse.id)
        assertEquals("Endure the contacts of heat and cold", popular.first().title)
        assertTrue(popular.first().verse.popularPreview.contains("आगमापायिनोऽनित्यास्तांस्तितिक्षस्व"))
    }

    @Test
    fun verseLabelFromId_formatsDottedReference() {
        assertEquals("1.1", verseLabelFromId("BG-01-001"))
        assertEquals("13.2", verseLabelFromId("BG-13-002"))
        assertEquals("18.78", verseLabelFromId("BG-18-078"))
        assertEquals("custom", verseLabelFromId("custom"))
    }

    @Test
    fun searchDharma_matchesDesignCountAndOrder() {
        val result = data.search(
            query = "dharma",
            scopeAll = true,
            chapter = 1,
            speaker = null,
        )
        assertEquals(27, result.total)
        assertEquals(
            listOf(
                "BG-01-001",
                "BG-01-040",
                "BG-01-041",
                "BG-02-007",
                "BG-02-031",
                "BG-02-033",
            ),
            result.verses.take(6).map { it.id },
        )
    }

    @Test
    fun search_respectsScopeSpeakerAndLimit() {
        val chapterResult = data.search("dharma", scopeAll = false, chapter = 1, speaker = null)
        assertEquals(5, chapterResult.total)
        assertTrue(chapterResult.verses.all { it.c == 1 })

        val speakerResult = data.search("dharma", scopeAll = true, chapter = 1, speaker = "Arjuna")
        assertEquals(6, speakerResult.total)
        assertTrue(speakerResult.verses.all { it.spk == "Arjuna" })

        val capped = data.search("karma", scopeAll = true, chapter = 1, speaker = null, limit = 10)
        assertTrue(capped.total > 10)
        assertEquals(10, capped.verses.size)
    }

    @Test
    fun search_referenceAndDottedChapter13Alternate() {
        val result = data.search("13.2", scopeAll = true, chapter = 1, speaker = null)
        val ids = result.verses.map { it.id }
        assertTrue("BG-13-001" in ids)
        assertTrue("BG-13-002" in ids)
        assertEquals("BG-13-001", result.verses.first().id)
    }

    @Test
    fun search_ignoresQueriesShorterThanTwoCharacters() {
        assertEquals(0, data.search("d", true, 1, null).total)
        assertEquals(0, data.search("   ", true, 1, null).total)
    }

    @Test
    fun verseFilters_countByChapterAndSpeaker() {
        assertEquals(47, data.countFor(scopeAll = false, chapter = 1, speaker = null))
        assertEquals(700, data.countFor(scopeAll = true, chapter = 1, speaker = null))
        assertEquals(9, data.countFor(scopeAll = true, chapter = 1, speaker = "Duryodhana"))
        assertEquals(574, data.countFor(scopeAll = true, chapter = 1, speaker = "Śrī Kṛṣṇa"))
    }
}

internal fun loadBundledData(): GitaData {
    val candidates = listOf(
        File("../../../data/gita.json"),
        File("../../data/gita.json"),
        File("../data/gita.json"),
        File("data/gita.json"),
    )
    val file = candidates.firstOrNull { it.exists() }
        ?: error("data/gita.json not found from ${File(".").absolutePath}")
    return GitaDataLoader.parse(file.readText())
}
