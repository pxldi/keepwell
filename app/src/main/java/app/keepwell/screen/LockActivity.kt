package app.keepwell.screen

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.keepwell.MainActivity
import app.keepwell.ui.KeepwellTheme
import app.keepwell.ui.LockScreen
import java.time.LocalDate
import android.graphics.Color
import androidx.activity.SystemBarStyle

/**
 * The full-screen lock over a locked app with an empty bank. It has no way through: back and the
 * button both leave it, back to the home screen and the button into Keepwell, where habits are kept.
 */
class LockActivity : ComponentActivity() {
    private var pkg by mutableStateOf("")
    private var bank by mutableStateOf<ScreenTime.Bank?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // The lock screen is dark at the top, so its status bar icons are light.
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT))
        take(intent)
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() = home()
        })
        setContent {
            KeepwellTheme {
                val b = bank
                LockScreen(
                    app = ScreenTime.label(this, pkg),
                    bankMinutes = b?.minutes ?: 0,
                    perHabit = b?.perHabit ?: 0,
                    open = b?.open ?: emptyList(),
                    onOpen = ::openKeepwell,
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        take(intent)
    }

    private fun take(intent: Intent?) {
        pkg = intent?.getStringExtra(EXTRA_PKG) ?: ""
        val today = LocalDate.now()
        bank = ScreenTime.bank(this, ScreenTime.plan(this, today).on(today), today)
    }

    // Back goes to the home screen. Going back would only show the locked app again.
    private fun home() {
        startActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        finish()
    }

    private fun openKeepwell() {
        startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP))
        finish()
    }

    companion object {
        private const val EXTRA_PKG = "pkg"

        fun intent(context: Context, pkg: String): Intent = Intent(context, LockActivity::class.java)
            .putExtra(EXTRA_PKG, pkg)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION or Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS)
    }
}
