package org.gitakosha.android.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.util.Log
import android.widget.RemoteViews
import java.io.IOException
import java.text.BreakIterator
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.serialization.SerializationException
import org.gitakosha.android.MainActivity
import org.gitakosha.android.R
import org.gitakosha.android.data.BundledGitaRepository
import org.gitakosha.android.data.GitaData
import org.gitakosha.android.data.GitaVerse

class DailyQuoteWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, widgetIds: IntArray) {
        val pending = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val verse = try {
                    BundledGitaRepository(appContext).load().dailyVerse(LocalDate.now(ZoneOffset.UTC))
                } catch (error: IOException) {
                    Log.w(TAG, "Unable to read the bundled edition", error)
                    null
                } catch (error: SerializationException) {
                    Log.w(TAG, "Unable to parse the bundled edition", error)
                    null
                }
                manager.updateAppWidget(widgetIds, render(appContext, verse))
            } finally {
                pending.finish()
            }
        }
    }

    private fun render(context: Context, verse: GitaVerse?): RemoteViews {
        val openReader = Intent(context, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            if (verse != null) putExtra(MainActivity.EXTRA_VERSE_ID, verse.id)
        }
        val openVerse = PendingIntent.getActivity(
            context, verse?.g ?: 0, openReader, PendingIntent.FLAG_IMMUTABLE,
        )
        val excerpt = verse?.translation?.let(::quoteExcerpt).orEmpty()
        return RemoteViews(context.packageName, R.layout.daily_quote_widget).apply {
            setTextViewText(
                R.id.daily_quote_excerpt,
                excerpt.ifBlank { context.getString(R.string.verse_unavailable) },
            )
            setTextViewText(
                R.id.daily_quote_reference,
                verse?.let { context.getString(R.string.daily_quote_reference, it.reference) }
                    ?: context.getString(R.string.app_name),
            )
            if (verse == null) {
                val label = context.getString(R.string.daily_quote_open_reader)
                setTextViewText(R.id.daily_quote_action, label)
                setContentDescription(R.id.daily_quote_action, label)
            }
            setOnClickPendingIntent(R.id.daily_quote_widget, openVerse)
            setOnClickPendingIntent(R.id.daily_quote_action, openVerse)
        }
    }

    private companion object {
        const val TAG = "DailyQuoteWidget"
    }
}

internal fun GitaData.dailyVerse(date: LocalDate): GitaVerse? {
    if (verses.isEmpty()) return null
    // Match /v1/verse-of-the-day, which uses a one-based date ordinal in UTC.
    val ordinal = date.toEpochDay() - LocalDate.of(1, 1, 1).toEpochDay() + 1
    return verses[Math.floorMod(ordinal, verses.size.toLong()).toInt()]
}

internal fun quoteExcerpt(translation: String): String {
    val text = translation.trim().replace(Regex("\\s+"), " ")
    val sentences = BreakIterator.getSentenceInstance(Locale.ENGLISH)
    sentences.setText(text)
    val end = sentences.next()
    return if (end == BreakIterator.DONE) text else text.substring(0, end).trimEnd()
}
