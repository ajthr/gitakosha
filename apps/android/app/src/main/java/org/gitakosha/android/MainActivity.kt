package org.gitakosha.android

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import org.gitakosha.android.ui.GitakoshaApp

class MainActivity : ComponentActivity() {
    private var requestedVerseId by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        requestedVerseId = if (savedInstanceState == null) {
            intent.getStringExtra(EXTRA_VERSE_ID)
        } else {
            savedInstanceState.getString(EXTRA_VERSE_ID)
        }
        enableEdgeToEdge()
        setContent {
            GitakoshaApp(
                requestedVerseId = requestedVerseId,
                onVerseRequestHandled = { requestedVerseId = null },
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        requestedVerseId = intent.getStringExtra(EXTRA_VERSE_ID)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(EXTRA_VERSE_ID, requestedVerseId)
    }

    companion object {
        internal const val EXTRA_VERSE_ID = "org.gitakosha.android.extra.VERSE_ID"
    }
}
