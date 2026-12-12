package com.liquidtodo.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.core.view.WindowCompat

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        requestHighRefresh()
        Store.init(this)
        Reminders.createChannel(this)
        try { Reminders.scheduleAll(this) } catch (_: Exception) {}
        setContent { App() }
    }

    override fun onResume() {
        super.onResume()
        Store.reload(this)
    }

    private fun requestHighRefresh() {
        try {
            @Suppress("DEPRECATION")
            val disp = windowManager.defaultDisplay
            val cur = disp.mode
            val best = disp.supportedModes
                .filter { it.physicalWidth == cur.physicalWidth && it.physicalHeight == cur.physicalHeight }
                .maxByOrNull { it.refreshRate }
            if (best != null) {
                val lp = window.attributes
                lp.preferredDisplayModeId = best.modeId
                lp.preferredRefreshRate = best.refreshRate
                window.attributes = lp
            }
        } catch (_: Exception) {}
    }
}
