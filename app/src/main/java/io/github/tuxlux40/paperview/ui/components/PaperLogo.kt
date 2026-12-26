package io.github.tuxlux40.paperview.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.tuxlux40.paperview.ui.theme.PaperPink

/**
 * Minimal geometric paper-fold mark echoing PaperKnife+'s sharp header glyph.
 */
@Composable
fun PaperLogo(
    size: Dp = 20.dp,
    isDark: Boolean = false
) {
    val ink = if (isDark) androidx.compose.ui.graphics.Color.White else androidx.compose.ui.graphics.Color(0xFF1A1A1A)
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val mainFold = Path().apply {
            moveTo(w * 0.1f, h * 0.18f)
            lineTo(w * 0.92f, h * 0.5f)
            lineTo(w * 0.1f, h * 0.82f)
            lineTo(w * 0.3f, h * 0.5f)
            close()
        }
        drawPath(mainFold, color = ink)

        val accentSlash = Path().apply {
            moveTo(w * 0.3f, h * 0.5f)
            lineTo(w * 0.92f, h * 0.5f)
            lineTo(w * 0.1f, h * 0.82f)
            close()
        }
        drawPath(accentSlash, color = PaperPink)
    }
}
