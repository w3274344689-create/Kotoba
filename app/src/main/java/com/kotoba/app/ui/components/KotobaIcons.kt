package com.kotoba.app.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Ultra-lightweight Material Symbols Rounded vector icons (replaces the ~12MB material-icons-extended library).
 * Bottom navigation tabs expose both Filled (selected) and Outlined (unselected) rounded variants.
 */
object KotobaIcons {

    // 1. Today Tab: Organic rounded 4-point Sparkle (Filled & Outlined)
    val Sparkle: ImageVector by lazy {
        icon("Sparkle") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 2.6f)
                curveTo(12.55f, 2.6f, 13.0f, 3.0f, 13.2f, 3.6f)
                quadTo(14.5f, 9.5f, 20.4f, 10.8f)
                curveTo(21.0f, 11.0f, 21.4f, 11.45f, 21.4f, 12f)
                curveTo(21.4f, 12.55f, 21.0f, 13.0f, 20.4f, 13.2f)
                quadTo(14.5f, 14.5f, 13.2f, 20.4f)
                curveTo(13.0f, 21.0f, 12.55f, 21.4f, 12f, 21.4f)
                curveTo(11.45f, 21.4f, 11.0f, 21.0f, 10.8f, 20.4f)
                quadTo(9.5f, 14.5f, 3.6f, 13.2f)
                curveTo(3.0f, 13.0f, 2.6f, 12.55f, 2.6f, 12f)
                curveTo(2.6f, 11.45f, 3.0f, 11.0f, 3.6f, 10.8f)
                quadTo(9.5f, 9.5f, 10.8f, 3.6f)
                curveTo(11.0f, 3.0f, 11.45f, 2.6f, 12f, 2.6f)
                close()
            }
        }
    }

    val SparkleOutlined: ImageVector by lazy {
        icon("SparkleOutlined") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.85f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 3.4f)
                quadTo(13.6f, 10.4f, 20.6f, 12f)
                quadTo(13.6f, 13.6f, 12f, 20.6f)
                quadTo(10.4f, 13.6f, 3.4f, 12f)
                quadTo(10.4f, 10.4f, 12f, 3.4f)
                close()
            }
        }
    }

    // 2. Path Tab: Material Symbols Rounded Ascending Steps (Filled & Outlined)
    val StairsPath: ImageVector by lazy {
        icon("StairsPath") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(14.6f, 5.2f)
                horizontalLineTo(19.5f)
                curveTo(20.33f, 5.2f, 21f, 5.87f, 21f, 6.7f)
                curveTo(21f, 7.53f, 20.33f, 8.2f, 19.5f, 8.2f)
                horizontalLineTo(16.2f)
                verticalLineTo(12.2f)
                curveTo(16.2f, 13.03f, 15.53f, 13.7f, 14.7f, 13.7f)
                horizontalLineTo(11.2f)
                verticalLineTo(17.7f)
                curveTo(11.2f, 18.53f, 10.53f, 19.2f, 9.7f, 19.2f)
                horizontalLineTo(4.5f)
                curveTo(3.67f, 19.2f, 3f, 18.53f, 3f, 17.7f)
                curveTo(3f, 16.87f, 3.67f, 16.2f, 4.5f, 16.2f)
                horizontalLineTo(8.2f)
                verticalLineTo(12.2f)
                curveTo(8.2f, 11.37f, 8.87f, 10.7f, 9.7f, 10.7f)
                horizontalLineTo(13.2f)
                verticalLineTo(6.7f)
                curveTo(13.2f, 5.87f, 13.87f, 5.2f, 14.6f, 5.2f)
                close()
            }
        }
    }

    val StairsPathOutlined: ImageVector by lazy {
        icon("StairsPathOutlined") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 18f)
                horizontalLineTo(8.5f)
                curveTo(9.05f, 18f, 9.5f, 17.55f, 9.5f, 17f)
                verticalLineTo(13f)
                curveTo(9.5f, 12.45f, 9.95f, 12f, 10.5f, 12f)
                horizontalLineTo(14f)
                curveTo(14.55f, 12f, 15f, 11.55f, 15f, 11f)
                verticalLineTo(7f)
                curveTo(15f, 6.45f, 15.45f, 6f, 16f, 6f)
                horizontalLineTo(20f)
            }
        }
    }

    // 3. Groups/Library Tab: Material Symbols Rounded 2x2 Grid (Filled & Outlined)
    val GridModules: ImageVector by lazy {
        icon("GridModules") {
            path(fill = SolidColor(Color.Black)) {
                // Top-left rounded square
                moveTo(5.8f, 3.8f); horizontalLineTo(9.2f)
                curveTo(10.3f, 3.8f, 11.2f, 4.7f, 11.2f, 5.8f); verticalLineTo(9.2f)
                curveTo(11.2f, 10.3f, 10.3f, 11.2f, 9.2f, 11.2f); horizontalLineTo(5.8f)
                curveTo(4.7f, 11.2f, 3.8f, 10.3f, 3.8f, 9.2f); verticalLineTo(5.8f)
                curveTo(3.8f, 4.7f, 4.7f, 3.8f, 5.8f, 3.8f); close()
                // Top-right rounded square
                moveTo(14.8f, 3.8f); horizontalLineTo(18.2f)
                curveTo(19.3f, 3.8f, 20.2f, 4.7f, 20.2f, 5.8f); verticalLineTo(9.2f)
                curveTo(20.2f, 10.3f, 19.3f, 11.2f, 18.2f, 11.2f); horizontalLineTo(14.8f)
                curveTo(13.7f, 11.2f, 12.8f, 10.3f, 12.8f, 9.2f); verticalLineTo(5.8f)
                curveTo(12.8f, 4.7f, 13.7f, 3.8f, 14.8f, 3.8f); close()
                // Bottom-left rounded square
                moveTo(5.8f, 12.8f); horizontalLineTo(9.2f)
                curveTo(10.3f, 12.8f, 11.2f, 13.7f, 11.2f, 14.8f); verticalLineTo(18.2f)
                curveTo(11.2f, 19.3f, 10.3f, 20.2f, 9.2f, 20.2f); horizontalLineTo(5.8f)
                curveTo(4.7f, 20.2f, 3.8f, 19.3f, 3.8f, 18.2f); verticalLineTo(14.8f)
                curveTo(3.8f, 13.7f, 4.7f, 12.8f, 5.8f, 12.8f); close()
                // Bottom-right rounded square
                moveTo(14.8f, 12.8f); horizontalLineTo(18.2f)
                curveTo(19.3f, 12.8f, 20.2f, 13.7f, 20.2f, 14.8f); verticalLineTo(18.2f)
                curveTo(20.2f, 19.3f, 19.3f, 20.2f, 18.2f, 20.2f); horizontalLineTo(14.8f)
                curveTo(13.7f, 20.2f, 12.8f, 19.3f, 12.8f, 18.2f); verticalLineTo(14.8f)
                curveTo(12.8f, 13.7f, 13.7f, 12.8f, 14.8f, 12.8f); close()
            }
        }
    }

    val GridModulesOutlined: ImageVector by lazy {
        icon("GridModulesOutlined") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5.9f, 4.3f); horizontalLineTo(8.9f)
                curveTo(9.78f, 4.3f, 10.5f, 5.02f, 10.5f, 5.9f); verticalLineTo(8.9f)
                curveTo(10.5f, 9.78f, 9.78f, 10.5f, 8.9f, 10.5f); horizontalLineTo(5.9f)
                curveTo(5.02f, 10.5f, 4.3f, 9.78f, 4.3f, 8.9f); verticalLineTo(5.9f)
                curveTo(4.3f, 5.02f, 5.02f, 4.3f, 5.9f, 4.3f); close()

                moveTo(15.1f, 4.3f); horizontalLineTo(18.1f)
                curveTo(18.98f, 4.3f, 19.7f, 5.02f, 19.7f, 5.9f); verticalLineTo(8.9f)
                curveTo(19.7f, 9.78f, 18.98f, 10.5f, 18.1f, 10.5f); horizontalLineTo(15.1f)
                curveTo(14.22f, 10.5f, 13.5f, 9.78f, 13.5f, 8.9f); verticalLineTo(5.9f)
                curveTo(13.5f, 5.02f, 14.22f, 4.3f, 15.1f, 4.3f); close()

                moveTo(5.9f, 13.5f); horizontalLineTo(8.9f)
                curveTo(9.78f, 13.5f, 10.5f, 14.22f, 10.5f, 15.1f); verticalLineTo(18.1f)
                curveTo(10.5f, 18.98f, 9.78f, 19.7f, 8.9f, 19.7f); horizontalLineTo(5.9f)
                curveTo(5.02f, 19.7f, 4.3f, 18.98f, 4.3f, 18.1f); verticalLineTo(15.1f)
                curveTo(4.3f, 14.22f, 5.02f, 13.5f, 5.9f, 13.5f); close()

                moveTo(15.1f, 13.5f); horizontalLineTo(18.1f)
                curveTo(18.98f, 13.5f, 19.7f, 14.22f, 19.7f, 15.1f); verticalLineTo(18.1f)
                curveTo(19.7f, 18.98f, 18.98f, 19.7f, 18.1f, 19.7f); horizontalLineTo(15.1f)
                curveTo(14.22f, 19.7f, 13.5f, 18.98f, 13.5f, 18.1f); verticalLineTo(15.1f)
                curveTo(13.5f, 14.22f, 14.22f, 13.5f, 15.1f, 13.5f); close()
            }
        }
    }

    // 4. Insights Tab: Material Symbols Rounded Capsule Bar Chart (Filled & Outlined)
    val BarChart: ImageVector by lazy {
        icon("BarChart") {
            path(fill = SolidColor(Color.Black)) {
                // Left bar (x 4.2..8.2, y 12..20)
                moveTo(6.2f, 12f)
                curveTo(7.3f, 12f, 8.2f, 12.9f, 8.2f, 14f); verticalLineTo(18f)
                curveTo(8.2f, 19.1f, 7.3f, 20f, 6.2f, 20f)
                curveTo(5.1f, 20f, 4.2f, 19.1f, 4.2f, 18f); verticalLineTo(14f)
                curveTo(4.2f, 12.9f, 5.1f, 12f, 6.2f, 12f); close()
                // Center tall bar (x 10..14, y 4..20)
                moveTo(12f, 4f)
                curveTo(13.1f, 4f, 14f, 4.9f, 14f, 6f); verticalLineTo(18f)
                curveTo(14f, 19.1f, 13.1f, 20f, 12f, 20f)
                curveTo(10.9f, 20f, 10f, 19.1f, 10f, 18f); verticalLineTo(6f)
                curveTo(10f, 4.9f, 10.9f, 4f, 12f, 4f); close()
                // Right bar (x 15.8..19.8, y 8.5..20)
                moveTo(17.8f, 8.5f)
                curveTo(18.9f, 8.5f, 19.8f, 9.4f, 19.8f, 10.5f); verticalLineTo(18f)
                curveTo(19.8f, 19.1f, 18.9f, 20f, 17.8f, 20f)
                curveTo(16.7f, 20f, 15.8f, 19.1f, 15.8f, 18f); verticalLineTo(10.5f)
                curveTo(15.8f, 9.4f, 16.7f, 8.5f, 17.8f, 8.5f); close()
            }
        }
    }

    val BarChartOutlined: ImageVector by lazy {
        icon("BarChartOutlined") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.95f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                // Airy open-baseline 3-pillar chart matching Sparkle / StairsPath / MenuBook visual weight
                moveTo(4.2f, 19.2f); horizontalLineTo(19.8f)
                moveTo(7.0f, 19.0f); verticalLineTo(12.6f)
                moveTo(12.0f, 19.0f); verticalLineTo(5.6f)
                moveTo(17.0f, 19.0f); verticalLineTo(9.4f)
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

    val Headphones: ImageVector by lazy {
        icon("Headphones") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 3f)
                curveTo(7.03f, 3f, 3f, 7.03f, 3f, 12f)
                verticalLineTo(19f)
                curveTo(3f, 20.1f, 3.9f, 21f, 5f, 21f)
                horizontalLineTo(8f)
                verticalLineTo(13f)
                horizontalLineTo(5f)
                verticalLineTo(12f)
                curveTo(5f, 8.13f, 8.13f, 5f, 12f, 5f)
                reflectiveCurveTo(19f, 8.13f, 19f, 12f)
                verticalLineTo(13f)
                horizontalLineTo(16f)
                verticalLineTo(21f)
                horizontalLineTo(19f)
                curveTo(20.1f, 21f, 21f, 20.1f, 21f, 19f)
                verticalLineTo(12f)
                curveTo(21f, 7.03f, 16.97f, 3f, 12f, 3f)
                close()
            }
        }
    }

    val Flashcards: ImageVector by lazy {
        icon("Flashcards") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(4f, 6f)
                horizontalLineTo(2f)
                verticalLineTo(20f)
                curveTo(2f, 21.1f, 2.9f, 22f, 4f, 22f)
                horizontalLineTo(18f)
                verticalLineTo(20f)
                horizontalLineTo(4f)
                verticalLineTo(6f)
                close()
                moveTo(20f, 2f)
                horizontalLineTo(8f)
                curveTo(6.9f, 2f, 6f, 2.9f, 6f, 4f)
                verticalLineTo(16f)
                curveTo(6f, 17.1f, 6.9f, 18f, 8f, 18f)
                horizontalLineTo(20f)
                curveTo(21.1f, 18f, 22f, 17.1f, 22f, 16f)
                verticalLineTo(4f)
                curveTo(22f, 2.9f, 21.1f, 2f, 20f, 2f)
                close()
                moveTo(20f, 16f)
                horizontalLineTo(8f)
                verticalLineTo(4f)
                horizontalLineTo(20f)
                verticalLineTo(16f)
                close()
                moveTo(10f, 9f); horizontalLineTo(18f); verticalLineTo(11f); horizontalLineTo(10f); close()
                moveTo(10f, 12.5f); horizontalLineTo(15f); verticalLineTo(14f); horizontalLineTo(10f); close()
            }
        }
    }

    val Bolt: ImageVector by lazy {
        icon("Bolt") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(11f, 21f)
                horizontalLineTo(10f)
                lineTo(11f, 14f)
                horizontalLineTo(7.5f)
                curveTo(6.92f, 14f, 6.57f, 13.34f, 6.91f, 12.87f)
                lineTo(13f, 3f)
                horizontalLineTo(14f)
                lineTo(13f, 10f)
                horizontalLineTo(16.5f)
                curveTo(17.08f, 10f, 17.43f, 10.66f, 17.09f, 11.13f)
                lineTo(11f, 21f)
                close()
            }
        }
    }

    val SentenceScan: ImageVector by lazy {
        icon("SentenceScan") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(4f, 5f); horizontalLineTo(20f); verticalLineTo(7f); horizontalLineTo(4f); close()
                moveTo(4f, 10f); horizontalLineTo(14f); verticalLineTo(12f); horizontalLineTo(4f); close()
                moveTo(4f, 15f); horizontalLineTo(11f); verticalLineTo(17f); horizontalLineTo(4f); close()
                moveTo(18.5f, 12f)
                curveTo(16.57f, 12f, 15f, 13.57f, 15f, 15.5f)
                reflectiveCurveTo(16.57f, 19f, 18.5f, 19f)
                curveTo(19.27f, 19f, 19.98f, 18.75f, 20.56f, 18.32f)
                lineTo(22.29f, 20.05f)
                lineTo(23.5f, 18.84f)
                lineTo(21.77f, 17.11f)
                curveTo(22.12f, 16.63f, 22f, 16.08f, 22f, 15.5f)
                curveTo(22f, 13.57f, 20.43f, 12f, 18.5f, 12f)
                close()
                moveTo(18.5f, 17.2f)
                curveTo(17.56f, 17.2f, 16.8f, 16.44f, 16.8f, 15.5f)
                reflectiveCurveTo(17.56f, 13.8f, 18.5f, 13.8f)
                reflectiveCurveTo(20.2f, 14.56f, 20.2f, 15.5f)
                reflectiveCurveTo(19.44f, 17.2f, 18.5f, 17.2f)
                close()
            }
        }
    }

    val SkipNext: ImageVector by lazy {
        icon("SkipNext") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(6f, 18f); lineTo(14.5f, 12f); lineTo(6f, 6f); verticalLineTo(18f); close()
                moveTo(16f, 6f); verticalLineTo(18f); horizontalLineTo(18f); verticalLineTo(6f); horizontalLineTo(16f); close()
            }
        }
    }

    val SkipPrevious: ImageVector by lazy {
        icon("SkipPrevious") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(6f, 6f); horizontalLineTo(8f); verticalLineTo(18f); horizontalLineTo(6f); close()
                moveTo(9.5f, 12f); lineTo(18f, 18f); verticalLineTo(6f); lineTo(9.5f, 12f); close()
            }
        }
    }

    val SealStamp: ImageVector by lazy {
        icon("SealStamp") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(19f, 17f)
                horizontalLineTo(5f)
                verticalLineTo(20f)
                horizontalLineTo(19f)
                verticalLineTo(17f)
                close()
                moveTo(17f, 13f)
                horizontalLineTo(14f)
                verticalLineTo(10.8f)
                curveTo(15.2f, 10.1f, 16f, 8.8f, 16f, 7.3f)
                curveTo(16f, 5.1f, 14.2f, 3.3f, 12f, 3.3f)
                reflectiveCurveTo(8f, 5.1f, 8f, 7.3f)
                curveTo(8f, 8.8f, 8.8f, 10.1f, 10f, 10.8f)
                verticalLineTo(13f)
                horizontalLineTo(7f)
                curveTo(5.9f, 13f, 5f, 13.9f, 5f, 15f)
                verticalLineTo(16f)
                horizontalLineTo(19f)
                verticalLineTo(15f)
                curveTo(19f, 13.9f, 18.1f, 13f, 17f, 13f)
                close()
            }
        }
    }

    val Toolbox: ImageVector by lazy {
        icon("Toolbox") {
            // Rounded top handle arch
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.0f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9f, 7.6f)
                verticalLineTo(5.8f)
                curveTo(9f, 4.8f, 9.8f, 4.0f, 10.8f, 4.0f)
                horizontalLineTo(13.2f)
                curveTo(14.2f, 4.0f, 15f, 4.8f, 15f, 5.8f)
                verticalLineTo(7.6f)
            }
            // Upper lid + centered clasp
            path(fill = SolidColor(Color.Black)) {
                moveTo(5.6f, 7.6f)
                horizontalLineTo(18.4f)
                curveTo(19.85f, 7.6f, 21f, 8.75f, 21f, 10.2f)
                verticalLineTo(11.7f)
                curveTo(21f, 12.15f, 20.65f, 12.5f, 20.2f, 12.5f)
                horizontalLineTo(3.8f)
                curveTo(3.35f, 12.5f, 3f, 12.15f, 3f, 11.7f)
                verticalLineTo(10.2f)
                curveTo(3f, 8.75f, 4.15f, 7.6f, 5.6f, 7.6f)
                close()
                // Lower body
                moveTo(3.8f, 14.0f)
                horizontalLineTo(9.4f)
                verticalLineTo(14.6f)
                curveTo(9.4f, 15.25f, 9.95f, 15.8f, 10.6f, 15.8f)
                horizontalLineTo(13.4f)
                curveTo(14.05f, 15.8f, 14.6f, 15.25f, 14.6f, 14.6f)
                verticalLineTo(14.0f)
                horizontalLineTo(20.2f)
                curveTo(20.65f, 14.0f, 21f, 14.35f, 21f, 14.8f)
                verticalLineTo(17.4f)
                curveTo(21f, 18.85f, 19.85f, 20.0f, 18.4f, 20.0f)
                horizontalLineTo(5.6f)
                curveTo(4.15f, 20.0f, 3f, 18.85f, 3f, 17.4f)
                verticalLineTo(14.8f)
                curveTo(3f, 14.35f, 3.35f, 14.0f, 3.8f, 14.0f)
                close()
                // Center clasp pill
                moveTo(11.1f, 11.6f)
                horizontalLineTo(12.9f)
                curveTo(13.35f, 11.6f, 13.7f, 11.95f, 13.7f, 12.4f)
                verticalLineTo(14.1f)
                curveTo(13.7f, 14.55f, 13.35f, 14.9f, 12.9f, 14.9f)
                horizontalLineTo(11.1f)
                curveTo(10.65f, 14.9f, 10.3f, 14.55f, 10.3f, 14.1f)
                verticalLineTo(12.4f)
                curveTo(10.3f, 11.95f, 10.65f, 11.6f, 11.1f, 11.6f)
                close()
            }
        }
    }

    // ==================== Unified Material Symbols Rounded Outline Icons (fill = 0, stroke = 1.85f) ====================

    val MenuBookOutlined: ImageVector by lazy {
        icon("MenuBookOutlined") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                // Center spine + open left/right pages
                moveTo(12f, 6.8f)
                curveTo(10.3f, 5.4f, 7.6f, 4.9f, 4.2f, 5.2f)
                curveTo(3.55f, 5.25f, 3.0f, 5.8f, 3.0f, 6.45f)
                verticalLineTo(17.7f)
                curveTo(3.0f, 18.4f, 3.58f, 18.95f, 4.28f, 18.9f)
                curveTo(7.55f, 18.65f, 10.2f, 19.15f, 12f, 20.4f)
                curveTo(13.8f, 19.15f, 16.45f, 18.65f, 19.72f, 18.9f)
                curveTo(20.42f, 18.95f, 21.0f, 18.4f, 21.0f, 17.7f)
                verticalLineTo(6.45f)
                curveTo(21.0f, 5.8f, 20.45f, 5.25f, 19.8f, 5.2f)
                curveTo(16.4f, 4.9f, 13.7f, 5.4f, 12f, 6.8f)
                close()
                moveTo(12f, 6.8f)
                verticalLineTo(20.4f)
                // Delicate text lines on right page
                moveTo(15f, 10.3f)
                horizontalLineTo(18.2f)
                moveTo(15f, 13.6f)
                horizontalLineTo(18.2f)
            }
        }
    }

    val BookmarkOutlined: ImageVector by lazy {
        icon("BookmarkOutlined") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.85f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6.5f, 5.2f)
                curveTo(6.5f, 4.1f, 7.4f, 3.2f, 8.5f, 3.2f)
                horizontalLineTo(15.5f)
                curveTo(16.6f, 3.2f, 17.5f, 4.1f, 17.5f, 5.2f)
                verticalLineTo(20.2f)
                lineTo(12f, 16.6f)
                lineTo(6.5f, 20.2f)
                close()
            }
        }
    }

    val HeadphonesOutlined: ImageVector by lazy {
        icon("HeadphonesOutlined") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.85f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                // Smooth headband arch
                moveTo(4.2f, 14.5f)
                verticalLineTo(12.0f)
                curveTo(4.2f, 7.7f, 7.7f, 4.2f, 12f, 4.2f)
                curveTo(16.3f, 4.2f, 19.8f, 7.7f, 19.8f, 12.0f)
                verticalLineTo(14.5f)
                // Left earcup
                moveTo(4.2f, 13.6f)
                horizontalLineTo(6.4f)
                curveTo(7.4f, 13.6f, 8.2f, 14.4f, 8.2f, 15.4f)
                verticalLineTo(18.0f)
                curveTo(8.2f, 19.0f, 7.4f, 19.8f, 6.4f, 19.8f)
                horizontalLineTo(5.6f)
                curveTo(4.8f, 19.8f, 4.2f, 19.2f, 4.2f, 18.4f)
                close()
                // Right earcup
                moveTo(19.8f, 13.6f)
                horizontalLineTo(17.6f)
                curveTo(16.6f, 13.6f, 15.8f, 14.4f, 15.8f, 15.4f)
                verticalLineTo(18.0f)
                curveTo(15.8f, 19.0f, 16.6f, 19.8f, 17.6f, 19.8f)
                horizontalLineTo(18.4f)
                curveTo(19.2f, 19.8f, 19.8f, 19.2f, 19.8f, 18.4f)
                close()
            }
        }
    }

    val TuneOutlined: ImageVector by lazy {
        icon("TuneOutlined") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.85f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                // Row 1: slider + open circle knob at x=15
                moveTo(4f, 6.5f); horizontalLineTo(12.6f)
                moveTo(17.4f, 6.5f); horizontalLineTo(20f)
                moveTo(17.4f, 6.5f)
                curveTo(17.4f, 7.83f, 16.33f, 8.9f, 15f, 8.9f)
                curveTo(13.67f, 8.9f, 12.6f, 7.83f, 12.6f, 6.5f)
                curveTo(12.6f, 5.17f, 13.67f, 4.1f, 15f, 4.1f)
                curveTo(16.33f, 4.1f, 17.4f, 5.17f, 17.4f, 6.5f)
                // Row 2: slider + open circle knob at x=9
                moveTo(4f, 12f); horizontalLineTo(6.6f)
                moveTo(11.4f, 12f); horizontalLineTo(20f)
                moveTo(11.4f, 12f)
                curveTo(11.4f, 13.33f, 10.33f, 14.4f, 9f, 14.4f)
                curveTo(7.67f, 14.4f, 6.6f, 13.33f, 6.6f, 12f)
                curveTo(6.6f, 10.67f, 7.67f, 9.6f, 9f, 9.6f)
                curveTo(10.33f, 9.6f, 11.4f, 10.67f, 11.4f, 12f)
                // Row 3: slider + open circle knob at x=14
                moveTo(4f, 17.5f); horizontalLineTo(11.6f)
                moveTo(16.4f, 17.5f); horizontalLineTo(20f)
                moveTo(16.4f, 17.5f)
                curveTo(16.4f, 18.83f, 15.33f, 19.9f, 14f, 19.9f)
                curveTo(12.67f, 19.9f, 11.6f, 18.83f, 11.6f, 17.5f)
                curveTo(11.6f, 16.17f, 12.67f, 15.1f, 14f, 15.1f)
                curveTo(15.33f, 15.1f, 16.4f, 16.17f, 16.4f, 17.5f)
            }
        }
    }

    val EditNoteOutlined: ImageVector by lazy {
        icon("EditNoteOutlined") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.85f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 7f); horizontalLineTo(14.5f)
                moveTo(4f, 11.5f); horizontalLineTo(13.0f)
                moveTo(4f, 16f); horizontalLineTo(9.5f)
                // Delicate correction pen stroke
                moveTo(13.0f, 19.5f)
                lineTo(13.7f, 16.7f)
                lineTo(19.0f, 11.4f)
                curveTo(19.55f, 10.85f, 20.45f, 10.85f, 21.0f, 11.4f)
                curveTo(21.55f, 11.95f, 21.55f, 12.85f, 21.0f, 13.4f)
                lineTo(15.7f, 18.7f)
                close()
            }
        }
    }

    val BedtimeOutlined: ImageVector by lazy {
        icon("BedtimeOutlined") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.85f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(19.5f, 14.3f)
                curveTo(18.5f, 14.8f, 17.3f, 15.05f, 16.05f, 15.05f)
                curveTo(11.95f, 15.05f, 8.6f, 11.7f, 8.6f, 7.6f)
                curveTo(8.6f, 6.35f, 8.9f, 5.15f, 9.4f, 4.1f)
                curveTo(6.1f, 5.2f, 3.7f, 8.3f, 3.7f, 12.0f)
                curveTo(3.7f, 16.6f, 7.4f, 20.3f, 12.0f, 20.3f)
                curveTo(15.65f, 20.3f, 18.7f, 17.85f, 19.5f, 14.3f)
                close()
            }
        }
    }

    val FlameOutlined: ImageVector by lazy {
        icon("FlameOutlined") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.85f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12.2f, 3.2f)
                curveTo(12.8f, 5.6f, 11.4f, 7.5f, 10.3f, 8.9f)
                curveTo(9.1f, 10.4f, 8.2f, 11.9f, 8.2f, 13.7f)
                curveTo(8.2f, 14.2f, 8.3f, 14.6f, 8.5f, 15.0f)
                curveTo(7.4f, 14.3f, 6.9f, 13.1f, 6.9f, 11.8f)
                curveTo(5.6f, 12.9f, 5.0f, 14.4f, 5.0f, 15.9f)
                curveTo(5.0f, 19.3f, 8.1f, 21.2f, 12.0f, 21.2f)
                curveTo(16.0f, 21.2f, 19.0f, 18.6f, 19.0f, 14.6f)
                curveTo(19.0f, 10.5f, 16.2f, 6.6f, 12.2f, 3.2f)
                close()
            }
        }
    }

    val ShareOutlined: ImageVector by lazy {
        icon("ShareOutlined") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.85f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 15.0f); verticalLineTo(4.0f)
                moveTo(7.8f, 8.2f); lineTo(12f, 4.0f); lineTo(16.2f, 8.2f)
                moveTo(5.2f, 12.8f)
                verticalLineTo(17.8f)
                curveTo(5.2f, 19.0f, 6.2f, 20.0f, 7.4f, 20.0f)
                horizontalLineTo(16.6f)
                curveTo(17.8f, 20.0f, 18.8f, 19.0f, 18.8f, 17.8f)
                verticalLineTo(12.8f)
            }
        }
    }

    val VolumeUpOutlined: ImageVector by lazy {
        icon("VolumeUpOutlined") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.85f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4.2f, 9.6f)
                horizontalLineTo(7.5f)
                lineTo(12.2f, 5.5f)
                verticalLineTo(18.5f)
                lineTo(7.5f, 14.4f)
                horizontalLineTo(4.2f)
                curveTo(3.6f, 14.4f, 3.2f, 14.0f, 3.2f, 13.4f)
                verticalLineTo(10.6f)
                curveTo(3.2f, 10.0f, 3.6f, 9.6f, 4.2f, 9.6f)
                close()
                moveTo(15.6f, 9.2f)
                curveTo(16.6f, 10.1f, 17.1f, 11.0f, 17.1f, 12.0f)
                curveTo(17.1f, 13.0f, 16.6f, 13.9f, 15.6f, 14.8f)
                moveTo(18.2f, 6.8f)
                curveTo(19.9f, 8.3f, 20.8f, 10.1f, 20.8f, 12.0f)
                curveTo(20.8f, 13.9f, 19.9f, 15.7f, 18.2f, 17.2f)
            }
        }
    }

    val RefreshOutlined: ImageVector by lazy {
        icon("RefreshOutlined") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.85f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(19.4f, 10.2f)
                curveTo(18.6f, 6.9f, 15.6f, 4.5f, 12.0f, 4.5f)
                curveTo(7.9f, 4.5f, 4.5f, 7.9f, 4.5f, 12.0f)
                curveTo(4.5f, 16.1f, 7.9f, 19.5f, 12.0f, 19.5f)
                curveTo(15.3f, 19.5f, 18.1f, 17.4f, 19.1f, 14.4f)
                moveTo(19.8f, 5.2f)
                verticalLineTo(10.2f)
                horizontalLineTo(14.8f)
            }
        }
    }

    val StarLineOutlined: ImageVector by lazy {
        icon("StarLineOutlined") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 3.6f)
                lineTo(14.55f, 8.75f)
                lineTo(20.25f, 9.6f)
                lineTo(16.1f, 13.6f)
                lineTo(17.1f, 19.25f)
                lineTo(12f, 16.55f)
                lineTo(6.9f, 19.25f)
                lineTo(7.9f, 13.6f)
                lineTo(3.75f, 9.6f)
                lineTo(9.45f, 8.75f)
                close()
            }
        }
    }

    val ChevronRightOutlined: ImageVector by lazy {
        icon("ChevronRightOutlined") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9.5f, 6.2f)
                lineTo(15.3f, 12.0f)
                lineTo(9.5f, 17.8f)
            }
        }
    }

    val ChevronDownOutlined: ImageVector by lazy {
        icon("ChevronDownOutlined") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6.5f, 9.5f)
                lineTo(12.0f, 15.0f)
                lineTo(17.5f, 9.5f)
            }
        }
    }

    val CloseOutlined: ImageVector by lazy {
        icon("CloseOutlined") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6.8f, 6.8f); lineTo(17.2f, 17.2f)
                moveTo(17.2f, 6.8f); lineTo(6.8f, 17.2f)
            }
        }
    }

    val PlayArrowOutlined: ImageVector by lazy {
        icon("PlayArrowOutlined") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(7.8f, 5.8f)
                curveTo(7.8f, 5.05f, 8.6f, 4.6f, 9.25f, 4.98f)
                lineTo(18.6f, 11.18f)
                curveTo(19.2f, 11.55f, 19.2f, 12.45f, 18.6f, 12.82f)
                lineTo(9.25f, 19.02f)
                curveTo(8.6f, 19.4f, 7.8f, 18.95f, 7.8f, 18.2f)
                close()
            }
        }
    }

    val FlashcardsOutlined: ImageVector by lazy {
        icon("FlashcardsOutlined") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.85f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                // Front rounded card
                moveTo(9.0f, 4.0f)
                horizontalLineTo(18.6f)
                curveTo(19.7f, 4.0f, 20.6f, 4.9f, 20.6f, 6.0f)
                verticalLineTo(15.2f)
                curveTo(20.6f, 16.3f, 19.7f, 17.2f, 18.6f, 17.2f)
                horizontalLineTo(9.0f)
                curveTo(7.9f, 17.2f, 7.0f, 16.3f, 7.0f, 15.2f)
                verticalLineTo(6.0f)
                curveTo(7.0f, 4.9f, 7.9f, 4.0f, 9.0f, 4.0f)
                close()
                // Back stacked rim
                moveTo(3.6f, 8.0f)
                verticalLineTo(18.4f)
                curveTo(3.6f, 19.6f, 4.6f, 20.6f, 5.8f, 20.6f)
                horizontalLineTo(16.0f)
                // Inner lines
                moveTo(10.6f, 9.2f); horizontalLineTo(17.0f)
                moveTo(10.6f, 12.6f); horizontalLineTo(14.8f)
            }
        }
    }

    val MusicNoteOutlined: ImageVector by lazy {
        icon("MusicNoteOutlined") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.85f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(13.0f, 16.8f)
                curveTo(13.0f, 18.5f, 11.55f, 19.8f, 9.75f, 19.8f)
                curveTo(7.95f, 19.8f, 6.5f, 18.5f, 6.5f, 16.8f)
                curveTo(6.5f, 15.1f, 7.95f, 13.8f, 9.75f, 13.8f)
                curveTo(11.55f, 13.8f, 13.0f, 15.1f, 13.0f, 16.8f)
                moveTo(13.0f, 16.8f)
                verticalLineTo(4.6f)
                lineTo(18.5f, 6.2f)
            }
        }
    }

    val SentenceScanOutlined: ImageVector by lazy {
        icon("SentenceScanOutlined") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.85f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 6.2f); horizontalLineTo(19.0f)
                moveTo(4f, 11.2f); horizontalLineTo(12.2f)
                moveTo(4f, 16.2f); horizontalLineTo(10.2f)
                moveTo(19.8f, 15.2f)
                curveTo(19.8f, 17.0f, 18.35f, 18.4f, 16.6f, 18.4f)
                curveTo(14.85f, 18.4f, 13.4f, 17.0f, 13.4f, 15.2f)
                curveTo(13.4f, 13.45f, 14.85f, 12.0f, 16.6f, 12.0f)
                curveTo(18.35f, 12.0f, 19.8f, 13.45f, 19.8f, 15.2f)
                moveTo(19.0f, 17.6f); lineTo(21.4f, 20.0f)
            }
        }
    }

    val BoltOutlined: ImageVector by lazy {
        icon("BoltOutlined") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.85f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(13.2f, 3.6f)
                lineTo(5.8f, 13.2f)
                horizontalLineTo(11.6f)
                lineTo(10.8f, 20.4f)
                lineTo(18.2f, 10.8f)
                horizontalLineTo(12.4f)
                close()
            }
        }
    }

    val UploadOutlined: ImageVector by lazy {
        icon("UploadOutlined") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.85f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 15.2f); verticalLineTo(4.4f)
                moveTo(7.8f, 8.6f); lineTo(12f, 4.4f); lineTo(16.2f, 8.6f)
                moveTo(4.8f, 15.2f)
                verticalLineTo(17.8f)
                curveTo(4.8f, 19.0f, 5.8f, 20.0f, 7.0f, 20.0f)
                horizontalLineTo(17.0f)
                curveTo(18.2f, 20.0f, 19.2f, 19.0f, 19.2f, 17.8f)
                verticalLineTo(15.2f)
            }
        }
    }

    val DownloadOutlined: ImageVector by lazy {
        icon("DownloadOutlined") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.85f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 4.4f); verticalLineTo(15.2f)
                moveTo(7.8f, 11.0f); lineTo(12f, 15.2f); lineTo(16.2f, 11.0f)
                moveTo(4.8f, 15.2f)
                verticalLineTo(17.8f)
                curveTo(4.8f, 19.0f, 5.8f, 20.0f, 7.0f, 20.0f)
                horizontalLineTo(17.0f)
                curveTo(18.2f, 20.0f, 19.2f, 19.0f, 19.2f, 17.8f)
                verticalLineTo(15.2f)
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
