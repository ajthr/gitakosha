package org.gitakosha.android

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import org.junit.Rule
import org.junit.Test

class MainActivityTest {
    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    @Test
    fun homeScreen_showsBrand() {
        rule.onNodeWithText("Gitakosha").assertIsDisplayed()
        rule.onNodeWithText("Complete Reference · 18 Chapters · 700 Verses").assertIsDisplayed()
    }
}
