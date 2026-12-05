package com.xtt.toolbox

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.xtt.toolbox.data.AppContainerProvider
import com.xtt.toolbox.data.settings.ThemeMode
import com.xtt.toolbox.ui.AppRoot
import com.xtt.toolbox.ui.theme.XttToolboxTheme

class MainActivity : ComponentActivity() {
    /** 阅读器锁定态：系统栏需持续隐藏，直到阅读器解锁或退出。 */
    private var readerImmersiveLocked = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        hideStatusBar()
        // 锁定期间若系统栏被临时拉出，立即重新隐藏，避免导航栏遮挡正文。
        ViewCompat.setOnApplyWindowInsetsListener(window.decorView) { view, insets ->
            if (readerImmersiveLocked &&
                insets.isVisible(WindowInsetsCompat.Type.systemBars())
            ) {
                hideSystemBarsForReaderLock()
            }
            ViewCompat.onApplyWindowInsets(view, insets)
        }
        val settings = AppContainerProvider.get(this).appSettingsStore
        setContent {
            val mode by settings.themeMode.collectAsState()
            val uiStyle by settings.uiStyle.collectAsState()
            val darkTheme = when (mode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            XttToolboxTheme(darkTheme = darkTheme, uiStyle = uiStyle) {
                AppRoot()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (readerImmersiveLocked) hideSystemBarsForReaderLock() else hideStatusBar()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (!hasFocus) return
        if (readerImmersiveLocked) hideSystemBarsForReaderLock() else hideStatusBar()
    }

    /** 阅读器锁定开关：锁定隐藏全部系统栏，解锁只恢复导航栏并继续隐藏状态栏。 */
    fun setReaderImmersiveLock(locked: Boolean) {
        readerImmersiveLocked = locked
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (locked) {
            controller.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            controller.show(WindowInsetsCompat.Type.navigationBars())
            controller.hide(WindowInsetsCompat.Type.statusBars())
        }
    }

    private fun hideSystemBarsForReaderLock() {
        WindowCompat.getInsetsController(window, window.decorView).apply {
            systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.systemBars())
        }
    }

    /** 只隐藏状态栏；导航栏和手势区域保持系统默认。 */
    private fun hideStatusBar() {
        WindowCompat.getInsetsController(window, window.decorView).apply {
            systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.statusBars())
        }
    }
}
