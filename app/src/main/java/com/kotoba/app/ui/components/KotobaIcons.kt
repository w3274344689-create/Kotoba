package com.kotoba.app.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Ultra-lightweight Material Rounded vector icons (replaces the ~12MB material-icons-extended library).
 */
object KotobaIcons {

    val Sparkle: ImageVector by lazy {
        icon("Sparkle") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 2f)
                lineTo(14.6f, 8.6f)
                lineTo(21.5f, 11.2f)
                lineTo(14.6f, 13.8f)
                lineTo(12f, 20.5f)
                lineTo(9.4f, 13.8f)
                lineTo(2.5f, 11.2f)
                lineTo(9.4f, 8.6f)
                close()
            }
        }
    }

    val StairsPath: ImageVector by lazy {
        icon("StairsPath") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(4f, 18f)
                horizontalLineTo(9f)
                verticalLineTo(13f)
                horizontalLineTo(14f)
                verticalLineTo(8f)
                horizontalLineTo(20f)
                verticalLineTo(10.5f)
                horizontalLineTo(16.5f)
                verticalLineTo(15.5f)
                horizontalLineTo(11.5f)
                verticalLineTo(20.5f)
                horizontalLineTo(4f)
                close()
            }
        }
    }

    val GridModules: ImageVector by lazy {
        icon("GridModules") {
            path(fill = SolidColor(Color.Black)) {
                // Top-left
                moveTo(4f, 4f); horizontalLineTo(10.5f); verticalLineTo(10.5f); horizontalLineTo(4f); close()
                // Top-right
                moveTo(13.5f, 4f); horizontalLineTo(20f); verticalLineTo(10.5f); horizontalLineTo(13.5f); close()
                // Bottom-left
                moveTo(4f, 13.5f); horizontalLineTo(10.5f); verticalLineTo(20f); horizontalLineTo(4f); close()
                // Bottom-right
                moveTo(13.5f, 13.5f); horizontalLineTo(20f); verticalLineTo(20f); horizontalLineTo(13.5f); close()
            }
        }
    }

    val BarChart: ImageVector by lazy {
        icon("BarChart") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(5f, 13f); horizontalLineTo(8.5f); verticalLineTo(20f); horizontalLineTo(5f); close()
                moveTo(10.25f, 4f); horizontalLineTo(13.75f); verticalLineTo(20f); horizontalLineTo(10.25f); close()
                moveTo(15.5f, 9f); horizontalLineTo(19f); verticalLineTo(20f); horizontalLineTo(15.5f); close()
            }
        }
    }

    val VolumeUp: ImageVector by lazy {
        icon("VolumeUp") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(3f, 9f)
                verticalLineTo(15f)
                horizontalLineTo(7f)
                lineTo(12f, 20f)
                verticalLineTo(4f)
                lineTo(7f, 9f)
                close()
                moveTo(16.5f, 12f)
                curveTo(16.5f, 10.23f, 15.48f, 8.71f, 14f, 7.97f)
                verticalLineTo(16.02f)
                curveTo(15.48f, 15.29f, 16.5f, 13.77f, 16.5f, 12f)
                close()
                moveTo(14f, 3.23f)
                verticalLineTo(5.29f)
                curveTo(16.89f, 6.15f, 19f, 8.83f, 19f, 12f)
                curveTo(19f, 15.17f, 16.89f, 17.85f, 14f, 18.71f)
                verticalLineTo(20.77f)
                curveTo(18.01f, 19.86f, 21f, 16.28f, 21f, 12f)
                curveTo(21f, 7.72f, 18.01f, 4.14f, 14f, 3.23f)
                close()
            }
        }
    }

    val SlowSpeed: ImageVector by lazy {
        icon("SlowSpeed") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 4f)
                curveTo(7.58f, 4f, 4f, 7.58f, 4f, 12f)
                reflectiveCurveTo(7.58f, 20f, 12f, 20f)
                reflectiveCurveTo(20f, 16.42f, 20f, 12f)
                reflectiveCurveTo(16.42f, 4f, 12f, 4f)
                close()
                moveTo(12f, 18f)
                curveTo(8.69f, 18f, 6f, 15.31f, 6f, 12f)
                reflectiveCurveTo(8.69f, 6f, 12f, 6f)
                reflectiveCurveTo(18f, 8.69f, 18f, 12f)
                reflectiveCurveTo(15.31f, 18f, 12f, 18f)
                close()
                moveTo(11f, 8f); horizontalLineTo(13f); verticalLineTo(12.4f); lineTo(16f, 14.2f); lineTo(15f, 15.8f); lineTo(11f, 13.4f); close()
            }
        }
    }

    val Undo: ImageVector by lazy {
        icon("Undo") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(12.5f, 8f)
                curveTo(9.85f, 8f, 7.45f, 9f, 5.6f, 10.6f)
                lineTo(2f, 7f)
                verticalLineTo(16f)
                horizontalLineTo(11f)
                lineTo(7.38f, 12.38f)
                curveTo(8.77f, 11.22f, 10.54f, 10.5f, 12.5f, 10.5f)
                curveTo(16.04f, 10.5f, 19.05f, 12.81f, 20.1f, 16f)
                lineTo(22.47f, 15.22f)
                curveTo(21.08f, 11.03f, 17.15f, 8f, 12.5f, 8f)
                close()
            }
        }
    }

    val Trash: ImageVector by lazy {
        icon("Trash") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(6f, 19f)
                curveTo(6f, 20.1f, 6.9f, 21f, 8f, 21f)
                horizontalLineTo(16f)
                curveTo(17.1f, 21f, 18f, 20.1f, 18f, 19f)
                verticalLineTo(7f)
                horizontalLineTo(6f)
                verticalLineTo(19f)
                close()
                moveTo(19f, 4f)
                horizontalLineTo(15.5f)
                lineTo(14.5f, 3f)
                horizontalLineTo(9.5f)
                lineTo(8.5f, 4f)
                horizontalLineTo(5f)
                verticalLineTo(6f)
                horizontalLineTo(19f)
                verticalLineTo(4f)
                close()
            }
        }
    }

    val VisibilityOn: ImageVector by lazy {
        icon("VisibilityOn") {
            path(fill = SolidColor(Color.Black), pathFillType = PathFillType.EvenOdd) {
                moveTo(12f, 5f)
                curveTo(7f, 5f, 2.73f, 8.11f, 1f, 12.5f)
                curveTo(2.73f, 16.89f, 7f, 20f, 12f, 20f)
                reflectiveCurveTo(21.27f, 16.89f, 23f, 12.5f)
                curveTo(21.27f, 8.11f, 17f, 5f, 12f, 5f)
                close()
                moveTo(12f, 17f)
                curveTo(9.52f, 17f, 7.5f, 14.98f, 7.5f, 12.5f)
                reflectiveCurveTo(9.52f, 8f, 12f, 8f)
                reflectiveCurveTo(16.5f, 10.02f, 16.5f, 12.5f)
                reflectiveCurveTo(14.48f, 17f, 12f, 17f)
                close()
                moveTo(12f, 10f)
                curveTo(10.62f, 10f, 9.5f, 11.12f, 9.5f, 12.5f)
                reflectiveCurveTo(10.62f, 15f, 12f, 15f)
                reflectiveCurveTo(14.5f, 13.88f, 14.5f, 12.5f)
                reflectiveCurveTo(13.38f, 10f, 12f, 10f)
                close()
            }
        }
    }

    val VisibilityOff: ImageVector by lazy {
        icon("VisibilityOff") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(2.81f, 2.81f)
                lineTo(1.39f, 4.22f)
                lineTo(4.7f, 7.53f)
                curveTo(3.06f, 8.83f, 1.77f, 10.53f, 1f, 12.5f)
                curveTo(2.73f, 16.89f, 7f, 20f, 12f, 20f)
                curveTo(13.97f, 20f, 15.83f, 19.51f, 17.46f, 18.65f)
                lineTo(19.78f, 20.97f)
                lineTo(21.19f, 19.56f)
                close()
            }
        }
    }

    val ChevronRight: ImageVector by lazy {
        icon("ChevronRight") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(9.29f, 6.71f)
                lineTo(14.59f, 12f)
                lineTo(9.29f, 17.29f)
                lineTo(10.71f, 18.71f)
                lineTo(17.41f, 12f)
                lineTo(10.71f, 5.29f)
                close()
            }
        }
    }

    val BookOpen: ImageVector by lazy {
        icon("BookOpen") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(18f, 2f)
                horizontalLineTo(6f)
                curveTo(4.9f, 2f, 4f, 2.9f, 4f, 4f)
                verticalLineTo(20f)
                curveTo(4f, 21.1f, 4.9f, 22f, 6f, 22f)
                horizontalLineTo(18f)
                curveTo(19.1f, 22f, 20f, 21.1f, 20f, 20f)
                verticalLineTo(4f)
                curveTo(20f, 2.9f, 19.1f, 2f, 18f, 2f)
                close()
                moveTo(6f, 4f)
                horizontalLineTo(11f)
                verticalLineTo(12f)
                lineTo(8.5f, 10.5f)
                lineTo(6f, 12f)
                close()
            }
        }
    }

    val StarFilled: ImageVector by lazy {
        icon("StarFilled") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 2f)
                lineTo(14.9f, 8.6f)
                lineTo(22f, 9.3f)
                lineTo(16.6f, 14f)
                lineTo(18.2f, 21f)
                lineTo(12f, 17.3f)
                lineTo(5.8f, 21f)
                lineTo(7.4f, 14f)
                lineTo(2f, 9.3f)
                lineTo(9.1f, 8.6f)
                close()
            }
        }
    }

    val StarOutline: ImageVector by lazy {
        icon("StarOutline") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(22f, 9.24f)
                lineTo(14.81f, 8.62f)
                lineTo(12f, 2f)
                lineTo(9.19f, 8.63f)
                lineTo(2f, 9.24f)
                lineTo(7.46f, 13.97f)
                lineTo(5.82f, 21f)
                lineTo(12f, 17.27f)
                lineTo(18.18f, 21f)
                lineTo(16.55f, 13.97f)
                close()
                moveTo(12f, 15.4f)
                lineTo(8.24f, 17.67f)
                lineTo(9.24f, 13.39f)
                lineTo(5.92f, 10.51f)
                lineTo(10.3f, 10.13f)
                lineTo(12f, 6.1f)
                lineTo(13.71f, 10.14f)
                lineTo(18.09f, 10.52f)
                lineTo(14.77f, 13.4f)
                lineTo(15.77f, 17.68f)
                close()
            }
        }
    }

    val Refresh: ImageVector by lazy {
        icon("Refresh") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(17.65f, 6.35f)
                curveTo(16.2f, 4.9f, 14.21f, 4f, 12f, 4f)
                curveTo(7.58f, 4f, 4.01f, 7.58f, 4.01f, 12f)
                reflectiveCurveTo(7.58f, 20f, 12f, 20f)
                curveTo(15.73f, 20f, 18.84f, 17.45f, 19.73f, 14f)
                horizontalLineTo(17.65f)
                curveTo(16.83f, 16.33f, 14.61f, 18f, 12f, 18f)
                curveTo(8.69f, 18f, 6f, 15.31f, 6f, 12f)
                reflectiveCurveTo(8.69f, 6f, 12f, 6f)
                curveTo(13.66f, 6f, 15.14f, 6.69f, 16.22f, 7.78f)
                lineTo(13f, 11f)
                horizontalLineTo(20f)
                verticalLineTo(4f)
                close()
            }
        }
    }

    val Flame: ImageVector by lazy {
        icon("Flame") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(13.5f, 2f)
                curveTo(13.5f, 2f, 14.2f, 5.2f, 11.8f, 7.6f)
                curveTo(9.8f, 9.6f, 9.5f, 11.4f, 10.4f, 13f)
                curveTo(10.8f, 11.8f, 11.9f, 10.9f, 12.6f, 10.5f)
                curveTo(12.4f, 12.6f, 14.2f, 13.7f, 14.2f, 15.8f)
                curveTo(14.2f, 17.5f, 12.9f, 18.8f, 11.3f, 18.8f)
                curveTo(9.5f, 18.8f, 8.2f, 17.3f, 8.2f, 15.4f)
                curveTo(8.2f, 14.5f, 8.5f, 13.6f, 9f, 12.8f)
                curveTo(6.6f, 14f, 5.5f, 16.2f, 5.5f, 18.2f)
                curveTo(5.5f, 20.6f, 8.2f, 22f, 11.8f, 22f)
                curveTo(16.1f, 22f, 19f, 19.1f, 19f, 14.9f)
                curveTo(19f, 10.3f, 16.5f, 6.1f, 13.5f, 2f)
                close()
            }
        }
    }

    val Download: ImageVector by lazy {
        icon("Download") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(5f, 19f); horizontalLineTo(19f); verticalLineTo(21f); horizontalLineTo(5f); close()
                moveTo(19f, 9f); horizontalLineTo(15f); verticalLineTo(3f); horizontalLineTo(9f); verticalLineTo(9f); horizontalLineTo(5f); lineTo(12f, 16f); close()
            }
        }
    }

    val Upload: ImageVector by lazy {
        icon("Upload") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(5f, 19f); horizontalLineTo(19f); verticalLineTo(21f); horizontalLineTo(5f); close()
                moveTo(9f, 16f); horizontalLineTo(15f); verticalLineTo(10f); horizontalLineTo(19f); lineTo(12f, 3f); lineTo(5f, 10f); horizontalLineTo(9f); close()
            }
        }
    }

    val Share: ImageVector by lazy {
        icon("Share") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(18f, 16.08f)
                curveTo(17.24f, 16.08f, 16.56f, 16.38f, 16.04f, 16.85f)
                lineTo(8.91f, 12.7f)
                curveTo(8.96f, 12.47f, 9f, 12.24f, 9f, 12f)
                reflectiveCurveTo(8.96f, 11.53f, 8.91f, 11.3f)
                lineTo(15.96f, 7.19f)
                curveTo(16.5f, 7.69f, 17.21f, 8f, 18f, 8f)
                curveTo(19.66f, 8f, 21f, 6.66f, 21f, 5f)
                reflectiveCurveTo(19.66f, 2f, 18f, 2f)
                reflectiveCurveTo(15f, 3.34f, 15f, 5f)
                curveTo(15f, 5.24f, 15.04f, 5.47f, 15.09f, 5.7f)
                lineTo(8.04f, 9.81f)
                curveTo(7.5f, 9.31f, 6.79f, 9f, 6f, 9f)
                curveTo(4.34f, 9f, 3f, 10.34f, 3f, 12f)
                reflectiveCurveTo(4.34f, 15f, 6f, 15f)
                curveTo(6.79f, 15f, 7.5f, 14.69f, 8.04f, 14.19f)
                lineTo(15.16f, 18.35f)
                curveTo(15.11f, 18.56f, 15.08f, 18.78f, 15.08f, 19f)
                curveTo(15.08f, 20.61f, 16.39f, 21.92f, 18f, 21.92f)
                reflectiveCurveTo(20.92f, 20.61f, 20.92f, 19f)
                reflectiveCurveTo(19.61f, 16.08f, 18f, 16.08f)
                close()
            }
        }
    }

    val Copy: ImageVector by lazy {
        icon("Copy") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(16f, 1f)
                horizontalLineTo(4f)
                curveTo(2.9f, 1f, 2f, 1.9f, 2f, 3f)
                verticalLineTo(17f)
                horizontalLineTo(4f)
                verticalLineTo(3f)
                horizontalLineTo(16f)
                verticalLineTo(1f)
                close()
                moveTo(19f, 5f)
                horizontalLineTo(8f)
                curveTo(6.9f, 5f, 6f, 5.9f, 6f, 7f)
                verticalLineTo(21f)
                curveTo(6f, 22.1f, 6.9f, 23f, 8f, 23f)
                horizontalLineTo(19f)
                curveTo(20.1f, 23f, 21f, 22.1f, 21f, 21f)
                verticalLineTo(7f)
                curveTo(21f, 5.9f, 20.1f, 5f, 19f, 5f)
                close()
                moveTo(19f, 21f)
                horizontalLineTo(8f)
                verticalLineTo(7f)
                horizontalLineTo(19f)
                verticalLineTo(21f)
                close()
            }
        }
    }

    val MusicNote: ImageVector by lazy {
        icon("MusicNote") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 3f)
                verticalLineTo(13.55f)
                curveTo(11.41f, 13.21f, 10.73f, 13f, 10f, 13f)
                curveTo(7.79f, 13f, 6f, 14.79f, 6f, 17f)
                reflectiveCurveTo(7.79f, 21f, 10f, 21f)
                reflectiveCurveTo(14f, 19.21f, 14f, 17f)
                verticalLineTo(7f)
                horizontalLineTo(18f)
                verticalLineTo(3f)
                horizontalLineTo(12f)
                close()
            }
        }
    }

    val Pause: ImageVector by lazy {
        icon("Pause") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(6f, 19f); horizontalLineTo(10f); verticalLineTo(5f); horizontalLineTo(6f); close()
                moveTo(14f, 5f); verticalLineTo(19f); horizontalLineTo(18f); verticalLineTo(5f); close()
            }
        }
    }

    val RepeatOne: ImageVector by lazy {
        icon("RepeatOne") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(7f, 7f); horizontalLineTo(17f); verticalLineTo(10f); lineTo(21f, 6f); lineTo(17f, 2f); verticalLineTo(5f); horizontalLineTo(5f); verticalLineTo(11f); horizontalLineTo(7f); close()
                moveTo(17f, 17f); horizontalLineTo(7f); verticalLineTo(14f); lineTo(3f, 18f); lineTo(7f, 22f); verticalLineTo(19f); horizontalLineTo(19f); verticalLineTo(13f); horizontalLineTo(17f); close()
                moveTo(13f, 15f); verticalLineTo(9f); horizontalLineTo(12f); lineTo(10f, 10f); verticalLineTo(11f); horizontalLineTo(11.5f); verticalLineTo(15f); close()
            }
        }
    }

    val Add: ImageVector by lazy {
        icon("Add") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(19f, 13f); horizontalLineTo(13f); verticalLineTo(19f); horizontalLineTo(11f); verticalLineTo(13f); horizontalLineTo(5f); verticalLineTo(11f); horizontalLineTo(11f); verticalLineTo(5f); horizontalLineTo(13f); verticalLineTo(11f); horizontalLineTo(19f); close()
            }
        }
    }

    private inline fun icon(name: String, block: ImageVector.Builder.() -> Unit): ImageVector {
        return ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply(block).build()
    }
}
