package io.github.tuxlux40.paperview.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Lightweight inline vector icons so PaperView ships without material-icons-extended (~10 MB savings).
 */
object PaperIcons {
    private fun strokeIcon(name: String, block: ImageVector.Builder.() -> Unit): ImageVector =
        ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply(block).build()

    private fun ImageVector.Builder.strokePath(d: String, width: Float = 2f) {
        // Not used directly; each icon defines its path cleanly below.
    }

    val ArrowBack: ImageVector by lazy {
        strokeIcon("ArrowBack") {
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 2.1f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(19f, 12f); lineTo(5f, 12f)
                moveTo(11f, 6f); lineTo(5f, 12f); lineTo(11f, 18f)
            }
        }
    }

    val Search: ImageVector by lazy {
        strokeIcon("Search") {
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 2.1f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(11f, 4f); curveTo(14.87f, 4f, 18f, 7.13f, 18f, 11f)
                curveTo(18f, 14.87f, 14.87f, 18f, 11f, 18f)
                curveTo(7.13f, 18f, 4f, 14.87f, 4f, 11f)
                curveTo(4f, 7.13f, 7.13f, 4f, 11f, 4f); close()
                moveTo(20f, 20f); lineTo(16.2f, 16.2f)
            }
        }
    }

    val Close: ImageVector by lazy {
        strokeIcon("Close") {
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 2.1f, strokeLineCap = StrokeCap.Round) {
                moveTo(6f, 6f); lineTo(18f, 18f)
                moveTo(18f, 6f); lineTo(6f, 18f)
            }
        }
    }

    val ChevronRight: ImageVector by lazy {
        strokeIcon("ChevronRight") {
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 2.1f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(9f, 6f); lineTo(15f, 12f); lineTo(9f, 18f)
            }
        }
    }

    val ChevronUp: ImageVector by lazy {
        strokeIcon("ChevronUp") {
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 2.1f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(6f, 15f); lineTo(12f, 9f); lineTo(18f, 15f)
            }
        }
    }

    val ChevronDown: ImageVector by lazy {
        strokeIcon("ChevronDown") {
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 2.1f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(6f, 9f); lineTo(12f, 15f); lineTo(18f, 9f)
            }
        }
    }

    val Moon: ImageVector by lazy {
        strokeIcon("Moon") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(19.5f, 14.5f)
                curveTo(18.2f, 15.1f, 16.8f, 15.4f, 15.3f, 15.4f)
                curveTo(10.5f, 15.4f, 6.6f, 11.5f, 6.6f, 6.7f)
                curveTo(6.6f, 5.4f, 6.9f, 4.1f, 7.5f, 3f)
                curveTo(4.7f, 4.3f, 2.8f, 7.2f, 2.8f, 10.6f)
                curveTo(2.8f, 15.3f, 6.7f, 19.2f, 11.4f, 19.2f)
                curveTo(15f, 19.2f, 18.1f, 17.3f, 19.5f, 14.5f)
                close()
            }
        }
    }

    val Sun: ImageVector by lazy {
        strokeIcon("Sun") {
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round) {
                moveTo(12f, 8f); curveTo(14.2f, 8f, 16f, 9.8f, 16f, 12f)
                curveTo(16f, 14.2f, 14.2f, 16f, 12f, 16f)
                curveTo(9.8f, 16f, 8f, 14.2f, 8f, 12f)
                curveTo(8f, 9.8f, 9.8f, 8f, 12f, 8f); close()
                moveTo(12f, 2.5f); lineTo(12f, 4.5f)
                moveTo(12f, 19.5f); lineTo(12f, 21.5f)
                moveTo(2.5f, 12f); lineTo(4.5f, 12f)
                moveTo(19.5f, 12f); lineTo(21.5f, 12f)
                moveTo(5.3f, 5.3f); lineTo(6.7f, 6.7f)
                moveTo(17.3f, 17.3f); lineTo(18.7f, 18.7f)
                moveTo(5.3f, 18.7f); lineTo(6.7f, 17.3f)
                moveTo(17.3f, 6.7f); lineTo(18.7f, 5.3f)
            }
        }
    }

    val FileText: ImageVector by lazy {
        strokeIcon("FileText") {
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(14f, 3f); lineTo(7f, 3f); curveTo(5.9f, 3f, 5f, 3.9f, 5f, 5f)
                lineTo(5f, 19f); curveTo(5f, 20.1f, 5.9f, 21f, 7f, 21f)
                lineTo(17f, 21f); curveTo(18.1f, 21f, 19f, 20.1f, 19f, 19f)
                lineTo(19f, 8f); close()
                moveTo(14f, 3f); lineTo(14f, 8f); lineTo(19f, 8f)
                moveTo(9f, 13f); lineTo(15f, 13f)
                moveTo(9f, 17f); lineTo(13f, 17f)
            }
        }
    }

    val Code: ImageVector by lazy {
        strokeIcon("Code") {
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 2.1f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(8f, 7f); lineTo(3f, 12f); lineTo(8f, 17f)
                moveTo(16f, 7f); lineTo(21f, 12f); lineTo(16f, 17f)
                moveTo(13.5f, 5f); lineTo(10.5f, 19f)
            }
        }
    }

    val Eye: ImageVector by lazy {
        strokeIcon("Eye") {
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(2.5f, 12f); curveTo(4.8f, 7.2f, 8.2f, 5f, 12f, 5f)
                curveTo(15.8f, 5f, 19.2f, 7.2f, 21.5f, 12f)
                curveTo(19.2f, 16.8f, 15.8f, 19f, 12f, 19f)
                curveTo(8.2f, 19f, 4.8f, 16.8f, 2.5f, 12f); close()
                moveTo(12f, 9f); curveTo(13.66f, 9f, 15f, 10.34f, 15f, 12f)
                curveTo(15f, 13.66f, 13.66f, 15f, 12f, 15f)
                curveTo(10.34f, 15f, 9f, 13.66f, 9f, 12f)
                curveTo(9f, 10.34f, 10.34f, 9f, 12f, 9f); close()
            }
        }
    }

    val Sliders: ImageVector by lazy {
        strokeIcon("Sliders") {
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round) {
                moveTo(4f, 7f); lineTo(14f, 7f)
                moveTo(18f, 7f); lineTo(20f, 7f)
                moveTo(16f, 5f); lineTo(16f, 9f)
                moveTo(4f, 12f); lineTo(7f, 12f)
                moveTo(11f, 12f); lineTo(20f, 12f)
                moveTo(9f, 10f); lineTo(9f, 14f)
                moveTo(4f, 17f); lineTo(12f, 17f)
                moveTo(16f, 17f); lineTo(20f, 17f)
                moveTo(14f, 15f); lineTo(14f, 19f)
            }
        }
    }

    val Clock: ImageVector by lazy {
        strokeIcon("Clock") {
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 3f); curveTo(16.97f, 3f, 21f, 7.03f, 21f, 12f)
                curveTo(21f, 16.97f, 16.97f, 21f, 12f, 21f)
                curveTo(7.03f, 21f, 3f, 16.97f, 3f, 12f)
                curveTo(3f, 7.03f, 7.03f, 3f, 12f, 3f); close()
                moveTo(12f, 7.5f); lineTo(12f, 12f); lineTo(15.2f, 13.8f)
            }
        }
    }

    val Shield: ImageVector by lazy {
        strokeIcon("Shield") {
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 3f); lineTo(19f, 6f); lineTo(19f, 11.5f)
                curveTo(19f, 16f, 15.8f, 19.6f, 12f, 21f)
                curveTo(8.2f, 19.6f, 5f, 16f, 5f, 11.5f)
                lineTo(5f, 6f); close()
                moveTo(9.2f, 12.2f); lineTo(11.1f, 14.1f); lineTo(15f, 10f)
            }
        }
    }

    val Markdown: ImageVector by lazy {
        strokeIcon("Markdown") {
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(3f, 6f); lineTo(21f, 6f); lineTo(21f, 18f); lineTo(3f, 18f); close()
                moveTo(6.5f, 15f); lineTo(6.5f, 9f); lineTo(9.2f, 12.2f); lineTo(12f, 9f); lineTo(12f, 15f)
                moveTo(16.5f, 9f); lineTo(16.5f, 14.8f)
                moveTo(14.5f, 12.8f); lineTo(16.5f, 14.8f); lineTo(18.5f, 12.8f)
            }
        }
    }

    val Minus: ImageVector by lazy {
        strokeIcon("Minus") {
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 2.2f, strokeLineCap = StrokeCap.Round) {
                moveTo(6f, 12f); lineTo(18f, 12f)
            }
        }
    }

    val Plus: ImageVector by lazy {
        strokeIcon("Plus") {
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 2.2f, strokeLineCap = StrokeCap.Round) {
                moveTo(6f, 12f); lineTo(18f, 12f)
                moveTo(12f, 6f); lineTo(12f, 18f)
            }
        }
    }
}
