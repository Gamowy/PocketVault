package com.app.tcgscanner.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.app.tcgscanner.ui.theme.TcgScannerTheme

object PokedexIcons {

    val Filled: ImageVector by lazy {
        ImageVector.Builder(
            name = "PokedexFilled",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            // Device body with cutouts (EvenOdd) for screen, lens, LEDs, and controls
            path(
                fill = SolidColor(Color.Black),
                pathFillType = PathFillType.EvenOdd,
            ) {
                // Outer Pokédex body (4..20, 2..22, r = 2)
                roundedRect(left = 4f, top = 2f, right = 20f, bottom = 22f, radius = 2f)

                // Top-left large lens ring cutout (cx = 7.5, cy = 5.4, r = 1.6)
                circle(cx = 7.5f, cy = 5.4f, radius = 1.6f)

                // Two small status LEDs
                circle(cx = 11.4f, cy = 4.5f, radius = 0.7f)
                circle(cx = 13.8f, cy = 4.5f, radius = 0.7f)

                // Stepped bezel slit below top header
                moveTo(4f, 8.7f)
                lineTo(10.5f, 8.7f)
                lineTo(12.2f, 7.2f)
                lineTo(20f, 7.2f)
                lineTo(20f, 8.1f)
                lineTo(12.6f, 8.1f)
                lineTo(10.9f, 9.6f)
                lineTo(4f, 9.6f)
                close()

                // Main display screen cutout (6.2..17.8, 10.6..16.8, r = 1)
                roundedRect(left = 6.2f, top = 10.6f, right = 17.8f, bottom = 16.8f, radius = 1f)

                // Bottom-left action button cutout
                circle(cx = 7.4f, cy = 19.3f, radius = 1.1f)

                // Bottom-right D-pad / speaker slot cutout
                roundedRect(left = 10.8f, top = 18.6f, right = 17.6f, bottom = 20.0f, radius = 0.7f)
            }

            // Inner lens center dot
            path(fill = SolidColor(Color.Black)) {
                circle(cx = 7.5f, cy = 5.4f, radius = 0.65f)
            }
        }.build()
    }

    val Outlined: ImageVector by lazy {
        ImageVector.Builder(
            name = "PokedexOutlined",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            // Outer Pokédex frame
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                roundedRect(left = 4.5f, top = 2.5f, right = 19.5f, bottom = 21.5f, radius = 1.8f)
            }

            // Stepped top bezel divider
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(4.5f, 9.0f)
                lineTo(10.5f, 9.0f)
                lineTo(12.2f, 7.5f)
                lineTo(19.5f, 7.5f)
            }

            // Top-left camera lens
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.4f,
            ) {
                circle(cx = 7.6f, cy = 5.6f, radius = 1.3f)
            }

            // Small status LEDs + bottom-left button + bottom-right bar
            path(fill = SolidColor(Color.Black)) {
                circle(cx = 11.4f, cy = 4.8f, radius = 0.7f)
                circle(cx = 13.8f, cy = 4.8f, radius = 0.7f)
                circle(cx = 7.6f, cy = 19.0f, radius = 1.0f)
                roundedRect(left = 11.0f, top = 18.4f, right = 17.2f, bottom = 19.6f, radius = 0.6f)
            }

            // Main screen frame
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.5f,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                roundedRect(left = 6.8f, top = 10.9f, right = 17.2f, bottom = 16.5f, radius = 0.8f)
            }
        }.build()
    }
}

private fun PathBuilder.roundedRect(
    left: Float,
    top: Float,
    right: Float,
    bottom: Float,
    radius: Float,
) {
    moveTo(left + radius, top)
    lineTo(right - radius, top)
    quadTo(right, top, right, top + radius)
    lineTo(right, bottom - radius)
    quadTo(right, bottom, right - radius, bottom)
    lineTo(left + radius, bottom)
    quadTo(left, bottom, left, bottom - radius)
    lineTo(left, top + radius)
    quadTo(left, top, left + radius, top)
    close()
}

private fun PathBuilder.circle(
    cx: Float,
    cy: Float,
    radius: Float,
) {
    moveTo(cx + radius, cy)
    arcTo(
        horizontalEllipseRadius = radius,
        verticalEllipseRadius = radius,
        theta = 0f,
        isMoreThanHalf = false,
        isPositiveArc = true,
        x1 = cx - radius,
        y1 = cy,
    )
    arcTo(
        horizontalEllipseRadius = radius,
        verticalEllipseRadius = radius,
        theta = 0f,
        isMoreThanHalf = false,
        isPositiveArc = true,
        x1 = cx + radius,
        y1 = cy,
    )
    close()
}

@Preview(showBackground = true)
@Composable
private fun PokedexIconsPreview() {
    TcgScannerTheme {
        Surface {
            Row(
                modifier = Modifier.padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Icon(
                    imageVector = PokedexIcons.Filled,
                    contentDescription = "Collection Selected",
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(28.dp),
                )
                Icon(
                    imageVector = PokedexIcons.Outlined,
                    contentDescription = "Collection Unselected",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(28.dp),
                )
            }
        }
    }
}
