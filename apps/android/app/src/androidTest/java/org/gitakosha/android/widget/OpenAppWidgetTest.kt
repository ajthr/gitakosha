package org.gitakosha.android.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.os.Process
import androidx.test.platform.app.InstrumentationRegistry
import org.gitakosha.android.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OpenAppWidgetTest {
    @Test
    fun launcherWidget_isListedAndItsWholeCardIsClickable() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val component = ComponentName(context, OpenAppWidget::class.java)
        val providers = AppWidgetManager.getInstance(context)
            .getInstalledProvidersForPackage(context.packageName, Process.myUserHandle())
        val provider = providers.single { it.provider == component }
        assertEquals(AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN, provider.widgetCategory)
        assertEquals(R.layout.open_app_widget, provider.initialLayout)

        instrumentation.runOnMainSync {
            val widget = OpenAppWidget().views(context).apply(context, null)
            assertEquals(R.id.open_app_widget, widget.id)
            assertTrue(widget.hasOnClickListeners())
            assertEquals(context.getString(R.string.open_gitakosha_widget), widget.contentDescription)
        }
    }
}
