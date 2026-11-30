package io.github.aedev.flow.ui.components.shared

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

/**
 * Called inside a dialog's content. A dialog is a window of its own, and the focused window decides
 * whether the status and navigation bars show: over a fullscreen video they came back as it opened
 * and hid again as it closed, which relaid the video out under it and flashed it. When the app's
 * window has its bars hidden, the dialog's window hides them too, so nothing behind it moves.
 */
@Composable
fun KeepImmersive() {
    val view = LocalView.current
    SideEffect {
        val dialogWindow = (view.parent as? DialogWindowProvider)?.window ?: return@SideEffect
        val activityWindow = view.context.findActivity()?.window ?: return@SideEffect
        val barsHidden =
            ViewCompat.getRootWindowInsets(activityWindow.decorView)?.isVisible(WindowInsetsCompat.Type.systemBars()) == false
        if (!barsHidden) return@SideEffect
        WindowCompat.getInsetsController(dialogWindow, dialogWindow.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
    }
}

private tailrec fun Context.findActivity(): Activity? =
    when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }
