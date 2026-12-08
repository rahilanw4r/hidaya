package com.rahil.islamic.core.designsystem.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Consistent 24dp Lucide-inspired line icon set used across the application.
 * All icons share a 1.75dp stroke weight with rounded caps and joins.
 */
object IslamicIcons {

    val Home: ImageVector by lazy {
        lineIcon("Home") {
            strokePath {
                moveTo(3f, 10.5f)
                lineTo(12f, 3f)
                lineTo(21f, 10.5f)
                verticalLineTo(20f)
                arcTo(1f, 1f, 0f, false, true, 20f, 21f)
                horizontalLineTo(4f)
                arcTo(1f, 1f, 0f, false, true, 3f, 20f)
                close()
            }
            strokePath {
                moveTo(9.5f, 21f)
                verticalLineTo(13.5f)
                horizontalLineTo(14.5f)
                verticalLineTo(21f)
            }
        }
    }

    val Quran: ImageVector by lazy {
        lineIcon("Quran") {
            strokePath {
                moveTo(2f, 5f)
                arcTo(2f, 2f, 0f, false, true, 4f, 3f)
                horizontalLineTo(9f)
                arcTo(3f, 3f, 0f, false, true, 12f, 6f)
                verticalLineTo(20f)
                arcTo(2.5f, 2.5f, 0f, false, false, 9.5f, 17.5f)
                horizontalLineTo(3f)
                arcTo(1f, 1f, 0f, false, true, 2f, 16.5f)
                close()
            }
            strokePath {
                moveTo(22f, 5f)
                arcTo(2f, 2f, 0f, false, false, 20f, 3f)
                horizontalLineTo(15f)
                arcTo(3f, 3f, 0f, false, false, 12f, 6f)
                verticalLineTo(20f)
                arcTo(2.5f, 2.5f, 0f, false, true, 14.5f, 17.5f)
                horizontalLineTo(21f)
                arcTo(1f, 1f, 0f, false, false, 22f, 16.5f)
                close()
            }
        }
    }

    val Reciters: ImageVector by lazy {
        lineIcon("Reciters") {
            strokePath {
                moveTo(3f, 14f)
                verticalLineTo(12f)
                arcTo(9f, 9f, 0f, false, true, 21f, 12f)
                verticalLineTo(14f)
            }
            strokePath {
                moveTo(21f, 19f)
                arcTo(2f, 2f, 0f, false, true, 19f, 21f)
                horizontalLineTo(18f)
                arcTo(2f, 2f, 0f, false, true, 16f, 19f)
                verticalLineTo(15f)
                arcTo(2f, 2f, 0f, false, true, 18f, 13f)
                horizontalLineTo(21f)
                close()
            }
            strokePath {
                moveTo(3f, 19f)
                arcTo(2f, 2f, 0f, false, false, 5f, 21f)
                horizontalLineTo(6f)
                arcTo(2f, 2f, 0f, false, false, 8f, 19f)
                verticalLineTo(15f)
                arcTo(2f, 2f, 0f, false, false, 6f, 13f)
                horizontalLineTo(3f)
                close()
            }
        }
    }

    val Books: ImageVector by lazy {
        lineIcon("Books") {
            strokePath {
                moveTo(4f, 4f)
                horizontalLineTo(8f)
                verticalLineTo(20f)
                horizontalLineTo(4f)
                close()
            }
            strokePath {
                moveTo(8f, 6f)
                horizontalLineTo(12f)
                verticalLineTo(20f)
                horizontalLineTo(8f)
                close()
            }
            strokePath {
                moveTo(13.5f, 4.5f)
                lineTo(17.4f, 3.5f)
                lineTo(20.9f, 19f)
                lineTo(17f, 20f)
                close()
            }
        }
    }

    val Compass: ImageVector by lazy {
        lineIcon("Compass") {
            strokePath {
                moveTo(12f, 2f)
                arcTo(10f, 10f, 0f, true, true, 11.99f, 2f)
                close()
            }
            strokePath {
                moveTo(16.24f, 7.76f)
                lineTo(14.12f, 14.12f)
                lineTo(7.76f, 16.24f)
                lineTo(9.88f, 9.88f)
                close()
            }
        }
    }

    val Settings: ImageVector by lazy {
        lineIcon("Settings") {
            strokePath {
                moveTo(4f, 7f)
                horizontalLineTo(10f)
                moveTo(14f, 7f)
                horizontalLineTo(20f)
                moveTo(4f, 12f)
                horizontalLineTo(6f)
                moveTo(10f, 12f)
                horizontalLineTo(20f)
                moveTo(4f, 17f)
                horizontalLineTo(14f)
                moveTo(18f, 17f)
                horizontalLineTo(20f)
            }
            strokePath {
                moveTo(12f, 5f)
                arcTo(2f, 2f, 0f, true, true, 11.99f, 5f)
                close()
                moveTo(8f, 10f)
                arcTo(2f, 2f, 0f, true, true, 7.99f, 10f)
                close()
                moveTo(16f, 15f)
                arcTo(2f, 2f, 0f, true, true, 15.99f, 15f)
                close()
            }
        }
    }

    val ArrowLeft: ImageVector by lazy {
        lineIcon("ArrowLeft") {
            strokePath {
                moveTo(19f, 12f)
                horizontalLineTo(5f)
                moveTo(11f, 6f)
                lineTo(5f, 12f)
                lineTo(11f, 18f)
            }
        }
    }

    val MapPin: ImageVector by lazy {
        lineIcon("MapPin") {
            strokePath {
                moveTo(20f, 10f)
                curveTo(20f, 15.5f, 12f, 21f, 12f, 21f)
                curveTo(12f, 21f, 4f, 15.5f, 4f, 10f)
                arcTo(8f, 8f, 0f, true, true, 20f, 10f)
                close()
            }
            strokePath {
                moveTo(12f, 7.5f)
                arcTo(2.5f, 2.5f, 0f, true, true, 11.99f, 7.5f)
                close()
            }
        }
    }

    val Refresh: ImageVector by lazy {
        lineIcon("Refresh") {
            strokePath {
                moveTo(21f, 12f)
                arcTo(9f, 9f, 0f, true, true, 18.36f, 5.64f)
                lineTo(21f, 8f)
            }
            strokePath {
                moveTo(21f, 3f)
                verticalLineTo(8f)
                horizontalLineTo(16f)
            }
        }
    }

    val AlertTriangle: ImageVector by lazy {
        lineIcon("AlertTriangle") {
            strokePath {
                moveTo(10.29f, 3.86f)
                lineTo(1.82f, 18f)
                arcTo(2f, 2f, 0f, false, false, 3.54f, 21f)
                horizontalLineTo(20.46f)
                arcTo(2f, 2f, 0f, false, false, 22.18f, 18f)
                lineTo(13.71f, 3.86f)
                arcTo(2f, 2f, 0f, false, false, 10.29f, 3.86f)
                close()
            }
            strokePath {
                moveTo(12f, 9f)
                verticalLineTo(13f)
                moveTo(12f, 17f)
                horizontalLineTo(12.01f)
            }
        }
    }

    val CheckCircle: ImageVector by lazy {
        lineIcon("CheckCircle") {
            strokePath {
                moveTo(22f, 12f)
                arcTo(10f, 10f, 0f, true, true, 12f, 2f)
                arcTo(10f, 10f, 0f, false, true, 22f, 12f)
                close()
            }
            strokePath {
                moveTo(8.5f, 12.5f)
                lineTo(11f, 15f)
                lineTo(16f, 9.5f)
            }
        }
    }

    private fun lineIcon(
        name: String,
        content: ImageVector.Builder.() -> Unit,
    ): ImageVector = ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply(content).build()

    private fun ImageVector.Builder.strokePath(block: PathBuilder.() -> Unit) {
        path(
            fill = null,
            fillAlpha = 1f,
            stroke = SolidColor(Color.Black),
            strokeAlpha = 1f,
            strokeLineWidth = 1.75f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
            pathFillType = PathFillType.NonZero,
            pathBuilder = block,
        )
    }
}
