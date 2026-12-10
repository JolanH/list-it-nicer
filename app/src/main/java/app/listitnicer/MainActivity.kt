package app.listitnicer

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.listitnicer.share.shareLink
import app.listitnicer.ui.main.MainScreen
import app.listitnicer.ui.theme.ListItNicerTheme
import app.listitnicer.ui.theme.followCrossWindowBlur
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    /** A Share Link that was opened and that the screens have not taken over yet (FR-15). */
    private var incomingLink by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // After a recreation, or from recents, the intent is an old one that has already been handled.
        val fromHistory = intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0
        if (savedInstanceState == null && !fromHistory) incomingLink = intent.shareLink()
        enableEdgeToEdge()
        followCrossWindowBlur()
        setContent {
            ListItNicerTheme {
                MainScreen(incomingLink = incomingLink, onIncomingLinkTaken = { incomingLink = null })
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        intent.shareLink()?.let { incomingLink = it }
    }
}
