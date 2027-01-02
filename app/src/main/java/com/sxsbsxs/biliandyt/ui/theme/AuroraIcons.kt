package com.sxsbsxs.biliandyt.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Hand-tuned aurora icon family: 24dp viewport, 1.6dp round strokes,
 * consistent optical weight. Filled variants are used for selected states.
 */
object AuroraIcons {
    private fun strokeIcon(name: String, block: PathBuilder.() -> Unit): ImageVector =
        ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.6f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
                pathBuilder = block
            )
        }.build()

    private fun filledIcon(name: String, block: PathBuilder.() -> Unit): ImageVector =
        ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = SolidColor(Color.Black), pathBuilder = block)
        }.build()

    private fun PathBuilder.circle(cx: Float, cy: Float, r: Float) {
        moveTo(cx - r, cy)
        arcTo(r, r, 0f, true, true, cx + r, cy)
        arcTo(r, r, 0f, true, true, cx - r, cy)
        close()
    }

    private val homePath: PathBuilder.() -> Unit = {
        moveTo(3.5f, 10.6f)
        lineTo(12f, 3.8f)
        lineTo(20.5f, 10.6f)
        verticalLineTo(19.2f)
        quadTo(20.5f, 20.2f, 19.5f, 20.2f)
        horizontalLineTo(14.2f)
        verticalLineTo(14.4f)
        horizontalLineTo(9.8f)
        verticalLineTo(20.2f)
        horizontalLineTo(4.5f)
        quadTo(3.5f, 20.2f, 3.5f, 19.2f)
        close()
    }

    val Home: ImageVector by lazy { strokeIcon("Aurora.Home", homePath) }
    val HomeFilled: ImageVector by lazy { filledIcon("Aurora.Home.Filled", homePath) }

    private val downloadsPath: PathBuilder.() -> Unit = {
        moveTo(12f, 3.6f)
        verticalLineTo(15.2f)
        moveTo(7.4f, 10.8f)
        lineTo(12f, 15.4f)
        lineTo(16.6f, 10.8f)
        moveTo(4.2f, 16.4f)
        verticalLineTo(18.7f)
        quadTo(4.2f, 20.2f, 5.7f, 20.2f)
        horizontalLineTo(18.3f)
        quadTo(19.8f, 20.2f, 19.8f, 18.7f)
        verticalLineTo(16.4f)
        moveTo(18.3f, 3.2f)
        lineTo(18.8f, 4.8f)
        lineTo(20.4f, 5.3f)
        lineTo(18.8f, 5.8f)
        lineTo(18.3f, 7.4f)
        lineTo(17.8f, 5.8f)
        lineTo(16.2f, 5.3f)
        lineTo(17.8f, 4.8f)
        close()
    }
    val Downloads: ImageVector by lazy { strokeIcon("Aurora.Downloads", downloadsPath) }
    val DownloadsFilled: ImageVector by lazy {
        filledIcon("Aurora.Downloads.Filled") {
            moveTo(11.1f, 3.4f)
            horizontalLineTo(12.9f)
            verticalLineTo(10.9f)
            lineTo(15.9f, 8.0f)
            lineTo(17.2f, 9.3f)
            lineTo(12f, 14.5f)
            lineTo(6.8f, 9.3f)
            lineTo(8.1f, 8.0f)
            lineTo(11.1f, 10.9f)
            close()
            moveTo(4.2f, 16.3f)
            horizontalLineTo(5.8f)
            verticalLineTo(18.6f)
            horizontalLineTo(18.2f)
            verticalLineTo(16.3f)
            horizontalLineTo(19.8f)
            verticalLineTo(18.9f)
            quadTo(19.8f, 20.4f, 18.3f, 20.4f)
            horizontalLineTo(5.7f)
            quadTo(4.2f, 20.4f, 4.2f, 18.9f)
            close()
            moveTo(18.3f, 2.9f)
            lineTo(18.9f, 4.7f)
            lineTo(20.7f, 5.3f)
            lineTo(18.9f, 5.9f)
            lineTo(18.3f, 7.7f)
            lineTo(17.7f, 5.9f)
            lineTo(15.9f, 5.3f)
            lineTo(17.7f, 4.7f)
            close()
        }
    }

    private val morePath: PathBuilder.() -> Unit = {
        circle(6.2f, 12f, 1.35f)
        circle(12f, 12f, 1.35f)
        circle(17.8f, 12f, 1.35f)
    }
    val More: ImageVector by lazy { strokeIcon("Aurora.More", morePath) }
    val MoreFilled: ImageVector by lazy {
        filledIcon("Aurora.More.Filled") {
            circle(6.2f, 12f, 1.75f)
            circle(12f, 12f, 1.75f)
            circle(17.8f, 12f, 1.75f)
        }
    }

    private val settingsPath: PathBuilder.() -> Unit = {
        moveTo(4f, 7f)
        horizontalLineTo(20f)
        moveTo(4f, 12f)
        horizontalLineTo(20f)
        moveTo(4f, 17f)
        horizontalLineTo(20f)
        circle(9f, 7f, 2.1f)
        circle(15f, 12f, 2.1f)
        circle(8.2f, 17f, 2.1f)
    }
    val Settings: ImageVector by lazy { strokeIcon("Aurora.Settings", settingsPath) }
    val SettingsFilled: ImageVector by lazy {
        filledIcon("Aurora.Settings.Filled") {
            circle(9f, 7f, 2.3f)
            circle(15f, 12f, 2.3f)
            circle(8.2f, 17f, 2.3f)
        }
    }

    val Spark: ImageVector by lazy {
        strokeIcon("Aurora.Spark") {
            moveTo(12f, 2.8f)
            quadTo(13.1f, 10.9f, 21.2f, 12f)
            quadTo(13.1f, 13.1f, 12f, 21.2f)
            quadTo(10.9f, 13.1f, 2.8f, 12f)
            quadTo(10.9f, 10.9f, 12f, 2.8f)
            close()
            moveTo(18.2f, 3.6f)
            lineTo(18.6f, 4.8f)
            lineTo(19.8f, 5.2f)
            lineTo(18.6f, 5.6f)
            lineTo(18.2f, 6.8f)
            lineTo(17.8f, 5.6f)
            lineTo(16.6f, 5.2f)
            lineTo(17.8f, 4.8f)
            close()
        }
    }
    val SparkFilled: ImageVector by lazy {
        filledIcon("Aurora.Spark.Filled") {
            moveTo(12f, 3.2f)
            quadTo(13.1f, 10.9f, 20.8f, 12f)
            quadTo(13.1f, 13.1f, 12f, 20.8f)
            quadTo(10.9f, 13.1f, 3.2f, 12f)
            quadTo(10.9f, 10.9f, 12f, 3.2f)
            close()
        }
    }

    val Link: ImageVector by lazy {
        strokeIcon("Aurora.Link") {
            moveTo(9.6f, 14.4f)
            lineTo(14.4f, 9.6f)
            moveTo(13.2f, 7.9f)
            lineTo(15.3f, 5.8f)
            arcTo(3.2f, 3.2f, 0f, false, true, 19.8f, 10.3f)
            lineTo(17.7f, 12.4f)
            moveTo(10.8f, 16.1f)
            lineTo(8.7f, 18.2f)
            arcTo(3.2f, 3.2f, 0f, false, true, 4.2f, 13.7f)
            lineTo(6.3f, 11.6f)
        }
    }

    val Paste: ImageVector by lazy {
        strokeIcon("Aurora.Paste") {
            moveTo(8.2f, 5.2f)
            horizontalLineTo(6f)
            quadTo(4f, 5.2f, 4f, 7.2f)
            verticalLineTo(18.8f)
            quadTo(4f, 20.8f, 6f, 20.8f)
            horizontalLineTo(18f)
            quadTo(20f, 20.8f, 20f, 18.8f)
            verticalLineTo(7.2f)
            quadTo(20f, 5.2f, 18f, 5.2f)
            horizontalLineTo(15.8f)
            moveTo(8.6f, 6.4f)
            verticalLineTo(4.2f)
            horizontalLineTo(15.4f)
            verticalLineTo(6.4f)
            close()
        }
    }

    val Play: ImageVector by lazy {
        filledIcon("Aurora.Play") {
            moveTo(8.2f, 5.3f)
            quadTo(8.2f, 4.5f, 9f, 4.9f)
            lineTo(18.5f, 11.5f)
            quadTo(19.2f, 12f, 18.5f, 12.5f)
            lineTo(9f, 19.1f)
            quadTo(8.2f, 19.5f, 8.2f, 18.7f)
            close()
        }
    }
    val PlayOutline: ImageVector by lazy {
        strokeIcon("Aurora.Play.Outline") {
            moveTo(8.4f, 5.4f)
            lineTo(18.6f, 12f)
            lineTo(8.4f, 18.6f)
            close()
        }
    }
    val Pause: ImageVector by lazy {
        strokeIcon("Aurora.Pause") {
            moveTo(9f, 5.2f)
            verticalLineTo(18.8f)
            moveTo(15f, 5.2f)
            verticalLineTo(18.8f)
        }
    }
    val Check: ImageVector by lazy {
        strokeIcon("Aurora.Check") {
            moveTo(4.8f, 12.5f)
            lineTo(9.8f, 17.4f)
            lineTo(19.4f, 7.2f)
        }
    }
    val Close: ImageVector by lazy {
        strokeIcon("Aurora.Close") {
            moveTo(6.2f, 6.2f)
            lineTo(17.8f, 17.8f)
            moveTo(17.8f, 6.2f)
            lineTo(6.2f, 17.8f)
        }
    }
    val Filter: ImageVector by lazy {
        strokeIcon("Aurora.Filter") {
            moveTo(4f, 5.2f)
            horizontalLineTo(20f)
            lineTo(13.8f, 12.4f)
            verticalLineTo(18.8f)
            lineTo(10.2f, 16.8f)
            verticalLineTo(12.4f)
            close()
        }
    }
    val Folder: ImageVector by lazy {
        strokeIcon("Aurora.Folder") {
            moveTo(3.6f, 7f)
            quadTo(3.6f, 5.4f, 5.2f, 5.4f)
            horizontalLineTo(9.4f)
            lineTo(11.4f, 7.4f)
            horizontalLineTo(18.8f)
            quadTo(20.4f, 7.4f, 20.4f, 9f)
            verticalLineTo(17.6f)
            quadTo(20.4f, 19.2f, 18.8f, 19.2f)
            horizontalLineTo(5.2f)
            quadTo(3.6f, 19.2f, 3.6f, 17.6f)
            close()
        }
    }
    val Search: ImageVector by lazy {
        strokeIcon("Aurora.Search") {
            moveTo(10.8f, 4.2f)
            arcTo(6.2f, 6.2f, 0f, true, true, 10.8f, 16.6f)
            arcTo(6.2f, 6.2f, 0f, true, true, 10.8f, 4.2f)
            close()
            moveTo(15.4f, 15.4f)
            lineTo(20f, 20f)
        }
    }
    val ArrowRight: ImageVector by lazy {
        strokeIcon("Aurora.ArrowRight") {
            moveTo(5f, 12f)
            horizontalLineTo(19f)
            moveTo(13.4f, 6.4f)
            lineTo(19f, 12f)
            lineTo(13.4f, 17.6f)
        }
    }
}
