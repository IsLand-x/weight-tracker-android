/* SPDX-License-Identifier: AGPL-3.0-or-later */
package org.freeyourgadget.weightrecorder.ui.compose.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

object WeightIcons {
    val Overview: ImageVector by lazy {
        ImageVector.Builder(
            name = "Overview",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.75f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(6.5f, 3.5f)
                lineTo(17.5f, 3.5f)
                quadTo(20.5f, 3.5f, 20.5f, 6.5f)
                lineTo(20.5f, 17.5f)
                quadTo(20.5f, 20.5f, 17.5f, 20.5f)
                lineTo(6.5f, 20.5f)
                quadTo(3.5f, 20.5f, 3.5f, 17.5f)
                lineTo(3.5f, 6.5f)
                quadTo(3.5f, 3.5f, 6.5f, 3.5f)
                close()
            }
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.75f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(7.8f, 11.4f)
                quadTo(12f, 6.8f, 16.2f, 11.4f)
                moveTo(12f, 12.2f)
                lineTo(14.3f, 9.1f)
            }
        }.build()
    }

    val Records: ImageVector by lazy {
        ImageVector.Builder(
            name = "Records",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.75f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(8.5f, 7f)
                lineTo(19.5f, 7f)
                moveTo(8.5f, 12f)
                lineTo(19.5f, 12f)
                moveTo(8.5f, 17f)
                lineTo(15.5f, 17f)
                moveTo(4.6f, 7f)
                lineTo(4.7f, 7f)
                moveTo(4.6f, 12f)
                lineTo(4.7f, 12f)
                moveTo(4.6f, 17f)
                lineTo(4.7f, 17f)
            }
        }.build()
    }

    val Settings: ImageVector by lazy {
        ImageVector.Builder(
            name = "Settings",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.75f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(4f, 7.5f)
                lineTo(10f, 7.5f)
                moveTo(14f, 7.5f)
                lineTo(20f, 7.5f)
                moveTo(12f, 5.2f)
                lineTo(12f, 9.8f)

                moveTo(4f, 16.5f)
                lineTo(8f, 16.5f)
                moveTo(12f, 16.5f)
                lineTo(20f, 16.5f)
                moveTo(10f, 14.2f)
                lineTo(10f, 18.8f)
            }
        }.build()
    }

    val Refresh: ImageVector by lazy {
        ImageVector.Builder(
            name = "Refresh",
            defaultWidth = 20.dp,
            defaultHeight = 20.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(19.5f, 12f)
                arcTo(7.5f, 7.5f, 0f, true, true, 17.3f, 6.7f)
                lineTo(19.5f, 8.8f)
                moveTo(19.5f, 4.8f)
                lineTo(19.5f, 8.8f)
                lineTo(15.5f, 8.8f)
            }
        }.build()
    }

    val ChevronRight: ImageVector by lazy {
        ImageVector.Builder(
            name = "ChevronRight",
            defaultWidth = 16.dp,
            defaultHeight = 16.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(9.5f, 6f)
                lineTo(15.5f, 12f)
                lineTo(9.5f, 18f)
            }
        }.build()
    }

    val Bluetooth: ImageVector by lazy {
        ImageVector.Builder(
            name = "Bluetooth",
            defaultWidth = 20.dp,
            defaultHeight = 20.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(7f, 7.5f)
                lineTo(17f, 16.5f)
                lineTo(12f, 21f)
                lineTo(12f, 3f)
                lineTo(17f, 7.5f)
                lineTo(7f, 16.5f)
            }
        }.build()
    }
}
