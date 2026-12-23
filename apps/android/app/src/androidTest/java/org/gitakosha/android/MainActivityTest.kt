package org.gitakosha.android

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Rule
import org.junit.Test

class MainActivityTest {
    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private fun waitForReader() {
        rule.waitUntil(timeoutMillis = 15_000) {
            rule.onAllNodesWithText("VERSE 1.1", substring = true)
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
    }

    @Test
    fun readerScreen_showsBrandAndFirstVerse() {
        waitForReader()
        rule.onNodeWithText("Complete Reference").assertIsDisplayed()
        rule.onNodeWithText("VERSE 1.1", substring = true).assertIsDisplayed()
    }

    @Test
    fun bottomNavigation_opensChapters() {
        waitForReader()
        rule.onNodeWithText("Chapters").performClick()
        rule.onNodeWithText("All 18 Chapters of the Bhagavad Gita").assertIsDisplayed()
    }
}
