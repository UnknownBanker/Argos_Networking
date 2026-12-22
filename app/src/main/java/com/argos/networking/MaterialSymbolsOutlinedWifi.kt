package com.argos.networking

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

internal val wifiChannelIcon: ImageVector
    get() {
        if (_wifiChannelIcon != null) return _wifiChannelIcon!!
        _wifiChannelIcon = ImageVector.Builder(
            name = "wifi_channel",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(
                fill = SolidColor(Color.Black),
                fillAlpha = 1f,
                stroke = null,
                strokeAlpha = 1f,
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Butt,
                strokeLineJoin = StrokeJoin.Bevel,
                strokeLineMiter = 1f,
                pathFillType = PathFillType.NonZero,
            ) {
                moveTo(3f, 21f)
                quadTo(3.28f, 18.83f, 3.76f, 16.24f)
                reflectiveQuadTo(5f, 11.6f)
                quadTo(5.65f, 9.88f, 6.4f, 8.94f)
                reflectiveQuadTo(8f, 8f)
                quadTo(8.5f, 8f, 9f, 8.35f)
                reflectiveQuadTo(9.98f, 9.42f)
                reflectiveQuadToRelative(0.89f, 1.75f)
                reflectiveQuadToRelative(0.74f, 2.4f)
                quadTo(11.93f, 11f, 12.35f, 9.04f)
                reflectiveQuadTo(13.33f, 5.72f)
                quadTo(13.88f, 4.38f, 14.54f, 3.69f)
                reflectiveQuadTo(16f, 3f)
                quadToRelative(1.07f, 0f, 1.93f, 1.27f)
                reflectiveQuadTo(19.4f, 7.9f)
                quadToRelative(0.77f, 2.9f, 1.13f, 6.5f)
                reflectiveQuadTo(21f, 21f)
                horizontalLineTo(19f)
                quadTo(18.55f, 18.8f, 17.6f, 16.9f)
                reflectiveQuadTo(16f, 15f)
                reflectiveQuadToRelative(-1.61f, 1.9f)
                reflectiveQuadTo(13f, 21f)
                horizontalLineTo(11f)
                quadTo(10.8f, 19.2f, 10.46f, 17.46f)
                quadTo(10.13f, 15.73f, 9.7f, 14.23f)
                reflectiveQuadTo(8.85f, 11.64f)
                quadTo(8.43f, 10.55f, 8f, 10.13f)
                quadToRelative(-0.42f, 0.42f, -0.85f, 1.5f)
                reflectiveQuadTo(6.3f, 14.2f)
                reflectiveQuadTo(5.54f, 17.44f)
                reflectiveQuadTo(5f, 21f)
                horizontalLineTo(3f)
                close()
                moveTo(13.5f, 14.5f)
                quadToRelative(0.58f, -0.73f, 1.2f, -1.11f)
                reflectiveQuadTo(16f, 13f)
                quadToRelative(0.68f, 0f, 1.3f, 0.39f)
                reflectiveQuadToRelative(1.2f, 1.11f)
                quadTo(18.28f, 12.6f, 17.99f, 11.01f)
                reflectiveQuadTo(17.38f, 8.17f)
                quadTo(17.05f, 6.93f, 16.7f, 6.13f)
                reflectiveQuadTo(16f, 5.05f)
                quadTo(15.65f, 5.32f, 15.3f, 6.13f)
                reflectiveQuadTo(14.63f, 8.17f)
                reflectiveQuadToRelative(-0.61f, 2.84f)
                reflectiveQuadTo(13.5f, 14.5f)
                close()
            }
        }.build()
        return _wifiChannelIcon!!
    }

private var _wifiChannelIcon: ImageVector? = null

internal val bigtopUpdatesIcon: ImageVector
    get() {
        if (_bigtopUpdatesIcon != null) return _bigtopUpdatesIcon!!
        _bigtopUpdatesIcon = ImageVector.Builder(
            name = "bigtop_updates",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(
                fill = SolidColor(Color.Black),
                fillAlpha = 1f,
                stroke = null,
                strokeAlpha = 1f,
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Butt,
                strokeLineJoin = StrokeJoin.Bevel,
                strokeLineMiter = 1f,
                pathFillType = PathFillType.NonZero,
            ) {
                moveTo(4.95f, 17.05f)
                quadTo(3.53f, 15.63f, 2.76f, 13.81f)
                reflectiveQuadTo(2f, 10f)
                reflectiveQuadTo(2.76f, 6.19f)
                reflectiveQuadTo(4.95f, 2.95f)
                lineToRelative(1.2f, 1.2f)
                quadTo(4.98f, 5.32f, 4.34f, 6.84f)
                reflectiveQuadTo(3.7f, 10f)
                reflectiveQuadToRelative(0.64f, 3.16f)
                reflectiveQuadToRelative(1.81f, 2.69f)
                lineToRelative(-1.2f, 1.2f)
                close()
                moveToRelative(2.3f, -2.3f)
                quadTo(6.3f, 13.8f, 5.8f, 12.58f)
                reflectiveQuadTo(5.3f, 10f)
                reflectiveQuadTo(5.8f, 7.43f)
                reflectiveQuadTo(7.25f, 5.25f)
                lineToRelative(1.2f, 1.2f)
                quadTo(7.73f, 7.18f, 7.36f, 8.09f)
                reflectiveQuadTo(7f, 10f)
                reflectiveQuadToRelative(0.36f, 1.91f)
                reflectiveQuadToRelative(1.09f, 1.64f)
                lineToRelative(-1.2f, 1.2f)
                close()
                moveTo(11f, 21f)
                verticalLineTo(12.3f)
                quadTo(10.33f, 12f, 9.91f, 11.38f)
                reflectiveQuadTo(9.5f, 10f)
                quadToRelative(0f, -1.05f, 0.73f, -1.78f)
                reflectiveQuadTo(12f, 7.5f)
                reflectiveQuadToRelative(1.78f, 0.72f)
                reflectiveQuadTo(14.5f, 10f)
                quadToRelative(0f, 0.75f, -0.41f, 1.38f)
                reflectiveQuadTo(13f, 12.3f)
                verticalLineTo(21f)
                horizontalLineTo(11f)
                close()
                moveToRelative(5.75f, -6.25f)
                lineToRelative(-1.2f, -1.2f)
                quadToRelative(0.73f, -0.72f, 1.09f, -1.64f)
                reflectiveQuadTo(17f, 10f)
                reflectiveQuadTo(16.64f, 8.09f)
                quadTo(16.28f, 7.18f, 15.55f, 6.45f)
                lineToRelative(1.2f, -1.2f)
                quadTo(17.7f, 6.2f, 18.2f, 7.43f)
                reflectiveQuadTo(18.7f, 10f)
                reflectiveQuadToRelative(-0.5f, 2.57f)
                reflectiveQuadToRelative(-1.45f, 2.18f)
                close()
                moveToRelative(2.3f, 2.3f)
                lineToRelative(-1.2f, -1.2f)
                quadToRelative(1.18f, -1.18f, 1.81f, -2.69f)
                reflectiveQuadTo(20.3f, 10f)
                reflectiveQuadTo(19.66f, 6.84f)
                reflectiveQuadTo(17.85f, 4.15f)
                lineToRelative(1.2f, -1.2f)
                quadToRelative(1.43f, 1.43f, 2.19f, 3.24f)
                reflectiveQuadTo(22f, 10f)
                reflectiveQuadToRelative(-0.76f, 3.81f)
                reflectiveQuadToRelative(-2.19f, 3.24f)
                close()
            }
        }.build()
        return _bigtopUpdatesIcon!!
    }

private var _bigtopUpdatesIcon: ImageVector? = null
