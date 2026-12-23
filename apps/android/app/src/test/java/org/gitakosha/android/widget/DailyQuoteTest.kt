package org.gitakosha.android.widget

import java.time.LocalDate
import org.gitakosha.android.data.GitaData
import org.gitakosha.android.data.loadBundledData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DailyQuoteTest {
    private val data = loadBundledData()

    @Test
    fun dailyVerse_matchesApiOrderingAndChangesWithDate() {
        val date = LocalDate.of(2026, 12, 23)

        assertEquals("BG-02-027", data.dailyVerse(date)?.id)
        assertEquals("BG-02-028", data.dailyVerse(date.plusDays(1))?.id)
        assertNull(GitaData().dailyVerse(date))
    }

    @Test
    fun quoteExcerpt_shortensThePenpotSampleAtTheFirstSentence() {
        val verse = requireNotNull(data.verse("BG-02-047"))

        assertEquals(
            "Your right is to action alone; never to its fruits at any time.",
            quoteExcerpt(verse.translation),
        )
    }
}
