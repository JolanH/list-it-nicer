package app.listitnicer.ui.theme

import android.os.Build
import androidx.compose.material3.DrawerState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private val FullBackdropBlur = 16.dp

/** Compose can blur a layer from Android 12; below that a blur is ignored. */
val canBlurLayers: Boolean get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

/**
 * The Lists Panel sheet: frosted glass over the main screen, which blurs behind it. Where the main screen cannot be
 * blurred its Items would show sharp through the panel, so the sheet stays opaque.
 */
fun panelGlass(blurSupported: Boolean): Color = if (blurSupported) Color.White.copy(alpha = 0.08f) else Glass

/** How much the main screen blurs when the panel is [openFraction] open (0 closed, 1 open, NaN before layout). */
fun panelBackdropBlur(openFraction: Float): Dp =
    if (openFraction.isNaN()) 0.dp else FullBackdropBlur * openFraction.coerceIn(0f, 1f)

/** Blurs this content as the panel of [drawerState], [panelWidth] wide, slides over it. */
fun Modifier.blurredBehindPanel(
    drawerState: DrawerState,
    panelWidth: Dp,
): Modifier =
    graphicsLayer {
        // Read while drawing, so the blur follows the panel without recomposing the screen.
        val radius = panelBackdropBlur(1f + drawerState.currentOffset / panelWidth.toPx()).toPx()
        renderEffect = if (radius > 0f) BlurEffect(radius, radius) else null
    }
