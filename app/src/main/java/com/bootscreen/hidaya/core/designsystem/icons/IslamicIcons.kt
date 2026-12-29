package com.bootscreen.hidaya.core.designsystem.icons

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

    val ChevronRight: ImageVector by lazy {
        lineIcon("ChevronRight") {
            strokePath {
                moveTo(9f, 6f)
                lineTo(15f, 12f)
                lineTo(9f, 18f)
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

    val Sunrise: ImageVector by lazy {
        lineIcon("Sunrise") {
            strokePath {
                moveTo(12f, 3f)
                verticalLineTo(7f)
                moveTo(4.93f, 10.93f)
                lineTo(6.34f, 12.34f)
                moveTo(19.07f, 10.93f)
                lineTo(17.66f, 12.34f)
                moveTo(2f, 18f)
                horizontalLineTo(22f)
                moveTo(8f, 18f)
                arcTo(4f, 4f, 0f, false, true, 16f, 18f)
                moveTo(9f, 6f)
                lineTo(12f, 3f)
                lineTo(15f, 6f)
            }
        }
    }

    val Sun: ImageVector by lazy {
        lineIcon("Sun") {
            strokePath {
                moveTo(12f, 8f)
                arcTo(4f, 4f, 0f, true, true, 11.99f, 8f)
                close()
                moveTo(12f, 2f)
                verticalLineTo(4f)
                moveTo(12f, 20f)
                verticalLineTo(22f)
                moveTo(4.93f, 4.93f)
                lineTo(6.34f, 6.34f)
                moveTo(17.66f, 17.66f)
                lineTo(19.07f, 19.07f)
                moveTo(2f, 12f)
                horizontalLineTo(4f)
                moveTo(20f, 12f)
                horizontalLineTo(22f)
                moveTo(6.34f, 17.66f)
                lineTo(4.93f, 19.07f)
                moveTo(19.07f, 4.93f)
                lineTo(17.66f, 6.34f)
            }
        }
    }

    val Sunset: ImageVector by lazy {
        lineIcon("Sunset") {
            strokePath {
                moveTo(12f, 10f)
                verticalLineTo(4f)
                moveTo(9f, 7f)
                lineTo(12f, 10f)
                lineTo(15f, 7f)
                moveTo(2f, 18f)
                horizontalLineTo(22f)
                moveTo(8f, 18f)
                arcTo(4f, 4f, 0f, false, true, 16f, 18f)
                moveTo(4.93f, 11.93f)
                lineTo(6.34f, 13.34f)
                moveTo(19.07f, 11.93f)
                lineTo(17.66f, 13.34f)
            }
        }
    }

    val Moon: ImageVector by lazy {
        lineIcon("Moon") {
            strokePath {
                moveTo(20.5f, 14.5f)
                arcTo(8.5f, 8.5f, 0f, true, true, 9.5f, 3.5f)
                arcTo(6.8f, 6.8f, 0f, false, false, 20.5f, 14.5f)
                close()
            }
        }
    }

    val Bell: ImageVector by lazy {
        lineIcon("Bell") {
            strokePath {
                moveTo(18f, 8f)
                arcTo(6f, 6f, 0f, false, false, 6f, 8f)
                curveTo(6f, 15f, 3f, 17f, 3f, 17f)
                horizontalLineTo(21f)
                reflectiveCurveTo(18f, 15f, 18f, 8f)
                close()
                moveTo(10.3f, 20f)
                arcTo(2f, 2f, 0f, false, false, 13.7f, 20f)
            }
        }
    }

    val BellOff: ImageVector by lazy {
        lineIcon("BellOff") {
            strokePath {
                moveTo(8.7f, 3.9f)
                arcTo(6f, 6f, 0f, false, true, 18f, 8f)
                curveTo(18f, 11.5f, 19f, 13.7f, 19.8f, 15.1f)
                moveTo(17f, 17f)
                horizontalLineTo(3f)
                reflectiveCurveTo(6f, 15f, 6f, 8f)
                moveTo(10.3f, 20f)
                arcTo(2f, 2f, 0f, false, false, 13.7f, 20f)
                moveTo(3f, 3f)
                lineTo(21f, 21f)
            }
        }
    }

    val Beads: ImageVector by lazy {
        lineIcon("Beads") {
            strokePath {
                moveTo(12f, 4f)
                arcTo(7.5f, 7.5f, 0f, true, true, 11.99f, 4f)
                close()
                moveTo(12f, 19f)
                verticalLineTo(22f)
                moveTo(12f, 2.5f)
                arcTo(1.5f, 1.5f, 0f, true, true, 11.99f, 2.5f)
                close()
            }
        }
    }

    val RotateCcw: ImageVector by lazy {
        lineIcon("RotateCcw") {
            strokePath {
                moveTo(3f, 12f)
                arcTo(9f, 9f, 0f, true, false, 5.64f, 5.64f)
                lineTo(3f, 8f)
                moveTo(3f, 3f)
                verticalLineTo(8f)
                horizontalLineTo(8f)
            }
        }
    }

    val Search: ImageVector by lazy {
        lineIcon("Search") {
            strokePath {
                moveTo(11f, 3f)
                arcTo(8f, 8f, 0f, true, true, 10.99f, 3f)
                close()
                moveTo(21f, 21f)
                lineTo(16.65f, 16.65f)
            }
        }
    }

    val Bookmark: ImageVector by lazy {
        lineIcon("Bookmark") {
            strokePath {
                moveTo(19f, 21f)
                lineTo(12f, 16.5f)
                lineTo(5f, 21f)
                verticalLineTo(5f)
                arcTo(2f, 2f, 0f, false, true, 7f, 3f)
                horizontalLineTo(17f)
                arcTo(2f, 2f, 0f, false, true, 19f, 5f)
                close()
            }
        }
    }

    val Play: ImageVector by lazy {
        lineIcon("Play") {
            strokePath {
                moveTo(7f, 4.5f)
                lineTo(19f, 12f)
                lineTo(7f, 19.5f)
                close()
            }
        }
    }

    val Star: ImageVector by lazy {
        lineIcon("Star") {
            strokePath {
                moveTo(12f, 2.5f)
                lineTo(14.9f, 8.4f)
                lineTo(21.4f, 9.3f)
                lineTo(16.7f, 13.9f)
                lineTo(17.8f, 20.4f)
                lineTo(12f, 17.3f)
                lineTo(6.2f, 20.4f)
                lineTo(7.3f, 13.9f)
                lineTo(2.6f, 9.3f)
                lineTo(9.1f, 8.4f)
                close()
            }
        }
    }

    val Copy: ImageVector by lazy {
        lineIcon("Copy") {
            strokePath {
                moveTo(9f, 9f)
                horizontalLineTo(19f)
                arcTo(2f, 2f, 0f, false, true, 21f, 11f)
                verticalLineTo(19f)
                arcTo(2f, 2f, 0f, false, true, 19f, 21f)
                horizontalLineTo(11f)
                arcTo(2f, 2f, 0f, false, true, 9f, 19f)
                close()
            }
            strokePath {
                moveTo(5f, 15f)
                horizontalLineTo(4f)
                arcTo(2f, 2f, 0f, false, true, 2f, 13f)
                verticalLineTo(5f)
                arcTo(2f, 2f, 0f, false, true, 4f, 3f)
                horizontalLineTo(12f)
                arcTo(2f, 2f, 0f, false, true, 14f, 5f)
                verticalLineTo(6f)
            }
        }
    }

    val Share: ImageVector by lazy {
        lineIcon("Share") {
            strokePath {
                moveTo(18f, 5f)
                arcTo(2.5f, 2.5f, 0f, true, true, 17.99f, 5f)
                close()
                moveTo(6f, 12f)
                arcTo(2.5f, 2.5f, 0f, true, true, 5.99f, 12f)
                close()
                moveTo(18f, 19f)
                arcTo(2.5f, 2.5f, 0f, true, true, 17.99f, 19f)
                close()
            }
            strokePath {
                moveTo(8.3f, 10.9f)
                lineTo(15.7f, 6.6f)
                moveTo(8.3f, 13.1f)
                lineTo(15.7f, 17.4f)
            }
        }
    }

    val Download: ImageVector by lazy {
        lineIcon("Download") {
            strokePath {
                moveTo(12f, 3f)
                verticalLineTo(15f)
                moveTo(7f, 10f)
                lineTo(12f, 15f)
                lineTo(17f, 10f)
                moveTo(4f, 17f)
                verticalLineTo(19f)
                arcTo(2f, 2f, 0f, false, false, 6f, 21f)
                horizontalLineTo(18f)
                arcTo(2f, 2f, 0f, false, false, 20f, 19f)
                verticalLineTo(17f)
            }
        }
    }

    val Trash: ImageVector by lazy {
        lineIcon("Trash") {
            strokePath {
                moveTo(4f, 7f)
                horizontalLineTo(20f)
                moveTo(9f, 7f)
                verticalLineTo(4f)
                horizontalLineTo(15f)
                verticalLineTo(7f)
                moveTo(6f, 7f)
                lineTo(7f, 20f)
                arcTo(1.5f, 1.5f, 0f, false, false, 8.5f, 21f)
                horizontalLineTo(15.5f)
                arcTo(1.5f, 1.5f, 0f, false, false, 17f, 20f)
                lineTo(18f, 7f)
            }
        }
    }

    val Pause: ImageVector by lazy {
        lineIcon("Pause") {
            strokePath {
                moveTo(7f, 5f)
                horizontalLineTo(10f)
                verticalLineTo(19f)
                horizontalLineTo(7f)
                close()
                moveTo(14f, 5f)
                horizontalLineTo(17f)
                verticalLineTo(19f)
                horizontalLineTo(14f)
                close()
            }
        }
    }

    val SkipNext: ImageVector by lazy {
        lineIcon("SkipNext") {
            strokePath {
                moveTo(5f, 5f)
                lineTo(15f, 12f)
                lineTo(5f, 19f)
                close()
                moveTo(19f, 5f)
                verticalLineTo(19f)
            }
        }
    }

    val SkipPrevious: ImageVector by lazy {
        lineIcon("SkipPrevious") {
            strokePath {
                moveTo(19f, 5f)
                lineTo(9f, 12f)
                lineTo(19f, 19f)
                close()
                moveTo(5f, 5f)
                verticalLineTo(19f)
            }
        }
    }

    val Repeat: ImageVector by lazy {
        lineIcon("Repeat") {
            strokePath {
                moveTo(17f, 2f)
                lineTo(21f, 6f)
                lineTo(17f, 10f)
                moveTo(3f, 11f)
                verticalLineTo(9f)
                arcTo(3f, 3f, 0f, false, true, 6f, 6f)
                horizontalLineTo(21f)
                moveTo(7f, 22f)
                lineTo(3f, 18f)
                lineTo(7f, 14f)
                moveTo(21f, 13f)
                verticalLineTo(15f)
                arcTo(3f, 3f, 0f, false, true, 18f, 18f)
                horizontalLineTo(3f)
            }
        }
    }

    val Calendar: ImageVector by lazy {
        lineIcon("Calendar") {
            strokePath {
                moveTo(5f, 4f)
                horizontalLineTo(19f)
                arcTo(2f, 2f, 0f, false, true, 21f, 6f)
                verticalLineTo(20f)
                arcTo(2f, 2f, 0f, false, true, 19f, 22f)
                horizontalLineTo(5f)
                arcTo(2f, 2f, 0f, false, true, 3f, 20f)
                verticalLineTo(6f)
                arcTo(2f, 2f, 0f, false, true, 5f, 4f)
                close()
                moveTo(16f, 2f)
                verticalLineTo(6f)
                moveTo(8f, 2f)
                verticalLineTo(6f)
                moveTo(3f, 10f)
                horizontalLineTo(21f)
            }
        }
    }

    val Close: ImageVector by lazy {
        lineIcon("Close") {
            strokePath {
                moveTo(6f, 6f)
                lineTo(18f, 18f)
                moveTo(18f, 6f)
                lineTo(6f, 18f)
            }
        }
    }

    val Grid: ImageVector by lazy {
        lineIcon("Grid") {
            strokePath {
                moveTo(4f, 4f)
                horizontalLineTo(10f)
                verticalLineTo(10f)
                horizontalLineTo(4f)
                close()
                moveTo(14f, 4f)
                horizontalLineTo(20f)
                verticalLineTo(10f)
                horizontalLineTo(14f)
                close()
                moveTo(14f, 14f)
                horizontalLineTo(20f)
                verticalLineTo(20f)
                horizontalLineTo(14f)
                close()
                moveTo(4f, 14f)
                horizontalLineTo(10f)
                verticalLineTo(20f)
                horizontalLineTo(4f)
                close()
            }
        }
    }

    val Globe: ImageVector by lazy {
        lineIcon("Globe") {
            strokePath {
                moveTo(12f, 2f)
                arcTo(10f, 10f, 0f, true, true, 11.99f, 2f)
                close()
                moveTo(2f, 12f)
                horizontalLineTo(22f)
                moveTo(12f, 2f)
                curveTo(14.7f, 5f, 15.8f, 8.4f, 15.8f, 12f)
                curveTo(15.8f, 15.6f, 14.7f, 19f, 12f, 22f)
                curveTo(9.3f, 19f, 8.2f, 15.6f, 8.2f, 12f)
                curveTo(8.2f, 8.4f, 9.3f, 5f, 12f, 2f)
            }
        }
    }

    val ShieldCheck: ImageVector by lazy {
        lineIcon("ShieldCheck") {
            strokePath {
                moveTo(12f, 3f)
                lineTo(19f, 6f)
                verticalLineTo(11.5f)
                curveTo(19f, 16.2f, 15.9f, 19.7f, 12f, 21f)
                curveTo(8.1f, 19.7f, 5f, 16.2f, 5f, 11.5f)
                verticalLineTo(6f)
                close()
                moveTo(9f, 12f)
                lineTo(11f, 14f)
                lineTo(15.5f, 9.5f)
            }
        }
    }

    val FileText: ImageVector by lazy {
        lineIcon("FileText") {
            strokePath {
                moveTo(14f, 2f)
                horizontalLineTo(6f)
                arcTo(2f, 2f, 0f, false, false, 4f, 4f)
                verticalLineTo(20f)
                arcTo(2f, 2f, 0f, false, false, 6f, 22f)
                horizontalLineTo(18f)
                arcTo(2f, 2f, 0f, false, false, 20f, 20f)
                verticalLineTo(8f)
                close()
                moveTo(14f, 2f)
                verticalLineTo(8f)
                horizontalLineTo(20f)
                moveTo(8f, 13f)
                horizontalLineTo(16f)
                moveTo(8f, 17f)
                horizontalLineTo(14f)
            }
        }
    }

    val Info: ImageVector by lazy {
        lineIcon("Info") {
            strokePath {
                moveTo(12f, 2f)
                arcTo(10f, 10f, 0f, true, true, 11.99f, 2f)
                close()
                moveTo(12f, 16f)
                verticalLineTo(12f)
                moveTo(12f, 8f)
                horizontalLineTo(12.01f)
            }
        }
    }

    val Mail: ImageVector by lazy {
        lineIcon("Mail") {
            strokePath {
                moveTo(4f, 4f)
                horizontalLineTo(20f)
                arcTo(2f, 2f, 0f, false, true, 22f, 6f)
                verticalLineTo(18f)
                arcTo(2f, 2f, 0f, false, true, 20f, 20f)
                horizontalLineTo(4f)
                arcTo(2f, 2f, 0f, false, true, 2f, 18f)
                verticalLineTo(6f)
                arcTo(2f, 2f, 0f, false, true, 4f, 4f)
                close()
                moveTo(22f, 6f)
                lineTo(12f, 13f)
                lineTo(2f, 6f)
            }
        }
    }

    val Lightbulb: ImageVector by lazy {
        lineIcon("Lightbulb") {
            strokePath {
                moveTo(9f, 18f)
                horizontalLineTo(15f)
                moveTo(10f, 21f)
                horizontalLineTo(14f)
                moveTo(15f, 14.5f)
                curveTo(16.8f, 13.3f, 18f, 11.3f, 18f, 9f)
                arcTo(6f, 6f, 0f, true, false, 6f, 9f)
                curveTo(6f, 11.3f, 7.2f, 13.3f, 9f, 14.5f)
                verticalLineTo(16f)
                horizontalLineTo(15f)
                close()
            }
        }
    }

    val Sliders: ImageVector by lazy {
        lineIcon("Sliders") {
            strokePath {
                moveTo(4f, 6f)
                horizontalLineTo(20f)
                moveTo(4f, 12f)
                horizontalLineTo(20f)
                moveTo(4f, 18f)
                horizontalLineTo(20f)
                moveTo(9f, 4f)
                verticalLineTo(8f)
                moveTo(15f, 10f)
                verticalLineTo(14f)
                moveTo(10f, 16f)
                verticalLineTo(20f)
            }
        }
    }

    val Bug: ImageVector by lazy {
        lineIcon("Bug") {
            strokePath {
                moveTo(9f, 7f)
                lineTo(15f, 7f)
                arcTo(4f, 4f, 0f, false, true, 16f, 11f)
                verticalLineTo(15f)
                arcTo(4f, 4f, 0f, false, true, 8f, 15f)
                verticalLineTo(11f)
                arcTo(4f, 4f, 0f, false, true, 9f, 7f)
                close()
                moveTo(10f, 4f)
                lineTo(11f, 7f)
                moveTo(14f, 4f)
                lineTo(13f, 7f)
                moveTo(4f, 11f)
                horizontalLineTo(8f)
                moveTo(16f, 11f)
                horizontalLineTo(20f)
                moveTo(5f, 16f)
                lineTo(8f, 14f)
                moveTo(19f, 16f)
                lineTo(16f, 14f)
                moveTo(12f, 11f)
                verticalLineTo(19f)
            }
        }
    }

    val UnfoldMore: ImageVector by lazy {
        lineIcon("UnfoldMore") {
            strokePath {
                moveTo(8f, 9f)
                lineTo(12f, 5f)
                lineTo(16f, 9f)
                moveTo(8f, 15f)
                lineTo(12f, 19f)
                lineTo(16f, 15f)
            }
        }
    }

    val Send: ImageVector by lazy {
        lineIcon("Send") {
            strokePath {
                moveTo(22f, 2f)
                lineTo(11f, 13f)
            }
            strokePath {
                moveTo(22f, 2f)
                lineTo(15f, 22f)
                lineTo(11f, 13f)
                lineTo(2f, 9f)
                close()
            }
        }
    }

    val User: ImageVector by lazy {
        lineIcon("User") {
            strokePath {
                moveTo(20f, 21f)
                verticalLineTo(19f)
                arcTo(4f, 4f, 0f, false, false, 16f, 15f)
                horizontalLineTo(8f)
                arcTo(4f, 4f, 0f, false, false, 4f, 19f)
                verticalLineTo(21f)
            }
            strokePath {
                moveTo(12f, 11f)
                arcTo(4f, 4f, 0f, true, false, 12f, 3f)
                arcTo(4f, 4f, 0f, true, false, 12f, 11f)
                close()
            }
        }
    }

    val Coffee: ImageVector by lazy {
        lineIcon("Coffee") {
            strokePath {
                moveTo(17f, 8f)
                horizontalLineTo(18f)
                arcTo(4f, 4f, 0f, false, true, 18f, 16f)
                horizontalLineTo(17f)
            }
            strokePath {
                moveTo(3f, 8f)
                horizontalLineTo(17f)
                verticalLineTo(17f)
                arcTo(4f, 4f, 0f, false, true, 13f, 21f)
                horizontalLineTo(7f)
                arcTo(4f, 4f, 0f, false, true, 3f, 17f)
                close()
            }
            strokePath {
                moveTo(6f, 2f)
                verticalLineTo(4f)
            }
            strokePath {
                moveTo(10f, 2f)
                verticalLineTo(4f)
            }
            strokePath {
                moveTo(14f, 2f)
                verticalLineTo(4f)
            }
        }
    }

    val Menu: ImageVector by lazy {
        lineIcon("Menu") {
            strokePath {
                moveTo(4f, 6f)
                horizontalLineTo(20f)
            }
            strokePath {
                moveTo(4f, 12f)
                horizontalLineTo(20f)
            }
            strokePath {
                moveTo(4f, 18f)
                horizontalLineTo(20f)
            }
        }
    }

    val ChevronDown: ImageVector by lazy {
        lineIcon("ChevronDown") {
            strokePath {
                moveTo(6f, 9f)
                lineTo(12f, 15f)
                lineTo(18f, 9f)
            }
        }
    }

    val Mic: ImageVector by lazy {
        lineIcon("Mic") {
            strokePath {
                moveTo(12f, 2f)
                arcTo(3f, 3f, 0f, isMoreThanHalf = false, isPositiveArc = false, 9f, 5f)
                verticalLineTo(12f)
                arcTo(3f, 3f, 0f, isMoreThanHalf = false, isPositiveArc = false, 15f, 12f)
                verticalLineTo(5f)
                arcTo(3f, 3f, 0f, isMoreThanHalf = false, isPositiveArc = false, 12f, 2f)
                close()
            }
            strokePath {
                moveTo(19f, 10f)
                verticalLineTo(12f)
                arcTo(7f, 7f, 0f, isMoreThanHalf = false, isPositiveArc = true, 5f, 12f)
                verticalLineTo(10f)
            }
            strokePath {
                moveTo(12f, 19f)
                verticalLineTo(22f)
            }
        }
    }

    val Clock: ImageVector by lazy {
        lineIcon("Clock") {
            strokePath {
                moveTo(12f, 22f)
                arcTo(10f, 10f, 0f, isMoreThanHalf = true, isPositiveArc = false, 12f, 2f)
                arcTo(10f, 10f, 0f, isMoreThanHalf = true, isPositiveArc = false, 12f, 22f)
                close()
            }
            strokePath {
                moveTo(12f, 6f)
                verticalLineTo(12f)
                lineTo(16f, 14f)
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
