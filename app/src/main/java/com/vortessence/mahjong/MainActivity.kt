package com.vortessence.mahjong

import android.app.UiModeManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.lifecycle.lifecycleScope
import com.vortessence.mahjong.data.model.DarkMode
import com.vortessence.mahjong.ui.viewmodel.MahjongViewModel
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val viewModel: MahjongViewModel by viewModels { MahjongViewModel.Factory }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        applyDarkModeToSystem()
        setContent {
            MahjongApp(viewModel = viewModel)
        }
    }

    /**
     * Tells the system about the app's own light or dark choice (Android 12 and later). The system
     * then uses it from the very start, for the splash screen and the first frame, instead of the
     * device setting; without it a different choice shows the wrong colours for a moment.
     *
     * The system remembers the choice, so this mostly matters when it changes, which restarts the
     * activity in the new colours as with any change of the device's dark theme.
     */
    private fun applyDarkModeToSystem() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        val uiModeManager = getSystemService(UiModeManager::class.java) ?: return
        lifecycleScope.launch {
            viewModel.storedDarkMode.collect { mode ->
                uiModeManager.setApplicationNightMode(
                    when (mode) {
                        DarkMode.SYSTEM -> UiModeManager.MODE_NIGHT_AUTO
                        DarkMode.LIGHT -> UiModeManager.MODE_NIGHT_NO
                        DarkMode.DARK -> UiModeManager.MODE_NIGHT_YES
                    }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.onResume()
    }

    override fun onPause() {
        super.onPause()
        viewModel.onPause()
    }
}
