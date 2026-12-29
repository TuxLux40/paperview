package io.github.tuxlux40.paperview.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.tuxlux40.paperview.ui.theme.PvPrimary
import io.github.tuxlux40.paperview.ui.theme.PvPrimaryDeep

/**
 * PaperView brand mark: a rounded document sheet with a dog-ear fold and a geometric eye,
 * drawn on a midnight slate tile. Matches the launcher icon.
 */
@Composable
fun PaperLogo(
    size: Dp = 32.dp,
    isDark: Boolean = false
) {
    val tile = if (isDark) Color(0xFF161D2E) else Color(0xFF0F172A)
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.3f))
            .background(tile),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val s = this.size.width
            fun x(v: Float) = s * v / 108f
            fun y(v: Float) = s * v / 108f
            // Scale the 108dp icon artwork up so the sheet fills the tile nicely.
            val scale = 1.55f
            fun px(v: Float) = s / 2f + (x(v) - s / 2f) * scale
            fun py(v: Float) = s / 2f + (y(v) - s / 2f) * scale

            val sheet = Path().apply {
                moveTo(px(40f), py(27f))
                lineTo(px(63f), py(27f))
                lineTo(px(73f), py(37f))
                lineTo(px(73f), py(77f))
                quadraticTo(px(73f), py(81f), px(69f), py(81f))
                lineTo(px(40f), py(81f))
                quadraticTo(px(36f), py(81f), px(36f), py(77f))
                lineTo(px(36f), py(31f))
                quadraticTo(px(36f), py(27f), px(40f), py(27f))
                close()
            }
            drawPath(sheet, color = Color(0xFFF8FAFC))

            val fold = Path().apply {
                moveTo(px(63f), py(27f))
                lineTo(px(73f), py(37f))
                lineTo(px(66f), py(37f))
                quadraticTo(px(63f), py(37f), px(63f), py(34f))
                close()
            }
            drawPath(fold, color = Color(0xFF93C5FD))

            val eye = Path().apply {
                moveTo(px(42.5f), py(57f))
                cubicTo(px(46f), py(50.5f), px(50f), py(48f), px(54.5f), py(48f))
                cubicTo(px(59f), py(48f), px(63f), py(50.5f), px(66.5f), py(57f))
                cubicTo(px(63f), py(63.5f), px(59f), py(66f), px(54.5f), py(66f))
                cubicTo(px(50f), py(66f), px(46f), py(63.5f), px(42.5f), py(57f))
                close()
            }
            drawPath(eye, color = PvPrimary)
            drawCircle(Color(0xFFF8FAFC), radius = (px(59.7f) - px(54.5f)), center = Offset(px(54.5f), py(57f)))
            drawCircle(PvPrimaryDeep, radius = (px(57.3f) - px(54.5f)), center = Offset(px(54.5f), py(57f)))

            val barColor = Color(0xFF94A3B8)
            drawRoundRect(
                color = barColor,
                topLeft = Offset(px(43f), py(71f)),
                size = Size(px(66f) - px(43f), py(74f) - py(71f)),
                cornerRadius = CornerRadius(py(1.5f) - py(0f))
            )
            drawRoundRect(
                color = barColor,
                topLeft = Offset(px(43f), py(76f)),
                size = Size(px(57f) - px(43f), py(79f) - py(76f)),
                cornerRadius = CornerRadius(py(1.5f) - py(0f))
            )
        }
    }
}
