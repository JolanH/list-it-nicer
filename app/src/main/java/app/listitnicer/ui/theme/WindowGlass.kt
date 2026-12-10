package app.listitnicer.ui.theme

import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.view.View
import android.view.Window
import androidx.activity.ComponentActivity
import androidx.annotation.RequiresApi
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import java.util.function.Consumer
import kotlin.math.roundToInt

/** How the window lets the wallpaper through (the theme shows the wallpaper behind the app). */
data class WindowGlass(
    val background: Color,
    val blurRadius: Dp,
)

/**
 * Black at 20% over the blurred wallpaper. Where the wallpaper cannot be blurred, black at 80%, so that a sharp
 * wallpaper does not fight the text. The theme's `window_background` is that fallback.
 */
fun windowGlass(blurEnabled: Boolean): WindowGlass =
    if (blurEnabled) {
        WindowGlass(Color.Black.copy(alpha = 0.2f), 32.dp)
    } else {
        WindowGlass(Color.Black.copy(alpha = 0.8f), 0.dp)
    }

/**
 * Keeps the window's glass in step with cross-window blur, which exists from Android 12 and which battery saver or
 * the device can turn off at any time. Below Android 12 the theme's unblurred background stays.
 */
fun ComponentActivity.followCrossWindowBlur() {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
    val listener = Consumer<Boolean> { window.applyGlass(windowGlass(it)) }
    window.decorView.addOnAttachStateChangeListener(
        object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(view: View) = windowManager.addCrossWindowBlurEnabledListener(listener)

            override fun onViewDetachedFromWindow(view: View) =
                windowManager.removeCrossWindowBlurEnabledListener(listener)
        },
    )
}

@RequiresApi(Build.VERSION_CODES.S)
private fun Window.applyGlass(glass: WindowGlass) {
    setBackgroundDrawable(ColorDrawable(glass.background.toArgb()))
    setBackgroundBlurRadius((glass.blurRadius.value * context.resources.displayMetrics.density).roundToInt())
}
