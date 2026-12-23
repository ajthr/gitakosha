package org.gitakosha.android.data

import android.content.SharedPreferences
import androidx.core.content.edit

internal const val DEFAULT_READING_SCALE_INDEX = 1

data class ReadingPreferences(
    val darkTheme: Boolean? = null,
    val readingScaleIndex: Int = DEFAULT_READING_SCALE_INDEX,
)

interface ReadingPreferencesStore {
    fun read(): ReadingPreferences
    fun save(preferences: ReadingPreferences)
}

internal class SharedReadingPreferencesStore(
    private val settings: SharedPreferences,
) : ReadingPreferencesStore {
    override fun read(): ReadingPreferences {
        val values = settings.all
        return ReadingPreferences(
            darkTheme = values[THEME_KEY] as? Boolean,
            readingScaleIndex = values[SCALE_KEY] as? Int ?: DEFAULT_READING_SCALE_INDEX,
        )
    }

    override fun save(preferences: ReadingPreferences) {
        settings.edit {
            val dark = preferences.darkTheme
            if (dark == null) remove(THEME_KEY) else putBoolean(THEME_KEY, dark)
            putInt(SCALE_KEY, preferences.readingScaleIndex)
        }
    }

    private companion object {
        const val THEME_KEY = "dark_theme"
        const val SCALE_KEY = "reading_scale_index"
    }
}
