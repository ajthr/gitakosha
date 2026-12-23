package org.gitakosha.android.data

import android.content.Context
import androidx.test.platform.app.InstrumentationRegistry
import java.util.UUID
import org.junit.Assert.assertEquals
import org.junit.Test

class ReadingPreferencesStoreTest {
    @Test
    fun preferencesRoundTripThroughSharedPreferences() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val name = "reading-preferences-test-${UUID.randomUUID()}"
        try {
            val settings = context.getSharedPreferences(name, Context.MODE_PRIVATE)
            val store = SharedReadingPreferencesStore(settings)
            assertEquals(ReadingPreferences(), store.read())

            val custom = ReadingPreferences(darkTheme = false, readingScaleIndex = 3)
            store.save(custom)
            val reopened = SharedReadingPreferencesStore(context.getSharedPreferences(name, Context.MODE_PRIVATE))
            assertEquals(custom, reopened.read())

            store.save(ReadingPreferences())
            assertEquals(ReadingPreferences(), reopened.read())
        } finally {
            context.deleteSharedPreferences(name)
        }
    }
}
