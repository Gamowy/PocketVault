package com.app.tcgscanner.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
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

object CardScannerIcons {

    val Filled: ImageVector by lazy {
        ImageVector.Builder(
            name = "CardScannerFilled",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            // Top half of smartphone body (above scan beam) with speaker & screen cutouts
            path(
                fill = SolidColor(Color.Black),
                pathFillType = PathFillType.EvenOdd,
            ) {
                // Outer top phone half (5.2..18.8, 2.0..10.5)
                moveTo(7.4f, 2.0f)
                lineTo(16.6f, 2.0f)
                quadTo(18.8f, 2.0f, 18.8f, 4.2f)
                lineTo(18.8f, 10.4f)
                lineTo(17.1f, 10.4f)
                lineTo(17.1f, 6.1f)
                quadTo(17.1f, 5.2f, 16.2f, 5.2f)
                lineTo(7.8f, 5.2f)
                quadTo(6.9f, 5.2f, 6.9f, 6.1f)
                lineTo(6.9f, 10.4f)
                lineTo(5.2f, 10.4f)
                lineTo(5.2f, 4.2f)
                quadTo(5.2f, 2.0f, 7.4f, 2.0f)
                close()

                // Speaker pill cutout
                scannerRoundedRect(left = 10.1f, top = 3.25f, right = 13.9f, bottom = 4.15f, radius = 0.45f)
            }

            // Bottom half of smartphone body (below scan beam) with shutter button cutout
            path(
                fill = SolidColor(Color.Black),
                pathFillType = PathFillType.EvenOdd,
            ) {
                moveTo(5.2f, 13.6f)
                lineTo(6.9f, 13.6f)
                lineTo(6.9f, 16.9f)
                quadTo(6.9f, 17.8f, 7.8f, 17.8f)
                lineTo(16.2f, 17.8f)
                quadTo(17.1f, 17.8f, 17.1f, 16.9f)
                lineTo(17.1f, 13.6f)
                lineTo(18.8f, 13.6f)
                lineTo(18.8f, 19.8f)
                quadTo(18.8f, 22.0f, 16.6f, 22.0f)
                lineTo(7.4f, 22.0f)
                quadTo(5.2f, 22.0f, 5.2f, 19.8f)
                close()

                // Camera shutter dot cutout
                scannerCircle(cx = 12.0f, cy = 19.9f, radius = 1.0f)
            }

            // Card inside the phone viewfinder (top part above beam, with artwork window cutout)
            path(
                fill = SolidColor(Color.Black),
                pathFillType = PathFillType.EvenOdd,
            ) {
                moveTo(9.4f, 6.3f)
                lineTo(14.6f, 6.3f)
                quadTo(15.5f, 6.3f, 15.5f, 7.2f)
                lineTo(15.5f, 10.6f)
                lineTo(8.5f, 10.6f)
                lineTo(8.5f, 7.2f)
                quadTo(8.5f, 6.3f, 9.4f, 6.3f)
                close()

                // Card artwork box cutout
                scannerRoundedRect(left = 9.7f, top = 7.45f, right = 14.3f, bottom = 9.85f, radius = 0.4f)
            }

            // Card inside the phone viewfinder (bottom part below beam)
            path(
                fill = SolidColor(Color.Black),
                pathFillType = PathFillType.EvenOdd,
            ) {
                moveTo(8.5f, 13.4f)
                lineTo(15.5f, 13.4f)
                lineTo(15.5f, 15.8f)
                quadTo(15.5f, 16.7f, 14.6f, 16.7f)
                lineTo(9.4f, 16.7f)
                quadTo(8.5f, 16.7f, 8.5f, 15.8f)
                close()

                // Card text line cutout
                scannerRoundedRect(left = 9.8f, top = 14.6f, right = 14.2f, bottom = 15.4f, radius = 0.4f)
            }

            // Horizontal laser scan beam sweeping across phone & card
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
            ) {
                moveTo(2.8f, 12.0f)
                lineTo(21.2f, 12.0f)
            }
        }.build()
    }

    val Outlined: ImageVector by lazy {
        ImageVector.Builder(
            name = "CardScannerOutlined",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            // Top half of smartphone frame (open where scan beam passes)
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.7f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(5.6f, 9.6f)
                lineTo(5.6f, 4.3f)
                quadTo(5.6f, 2.3f, 7.6f, 2.3f)
                lineTo(16.4f, 2.3f)
                quadTo(18.4f, 2.3f, 18.4f, 4.3f)
                lineTo(18.4f, 9.6f)
            }

            // Bottom half of smartphone frame (open where scan beam passes)
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.7f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(5.6f, 14.4f)
                lineTo(5.6f, 19.7f)
                quadTo(5.6f, 21.7f, 7.6f, 21.7f)
                lineTo(16.4f, 21.7f)
                quadTo(18.4f, 21.7f, 18.4f, 19.7f)
                lineTo(18.4f, 14.4f)
            }

            // Top speaker line & bottom shutter dot
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.4f,
                strokeLineCap = StrokeCap.Round,
            ) {
                moveTo(10.5f, 4.4f)
                lineTo(13.5f, 4.4f)
            }
            path(fill = SolidColor(Color.Black)) {
                scannerCircle(cx = 12.0f, cy = 19.35f, radius = 0.9f)
            }

            // Card outline inside viewfinder (top & bottom halves split neatly around scan beam)
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.45f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                // Upper card portion
                moveTo(8.5f, 9.8f)
                lineTo(8.5f, 7.4f)
                quadTo(8.5f, 6.5f, 9.4f, 6.5f)
                lineTo(14.6f, 6.5f)
                quadTo(15.5f, 6.5f, 15.5f, 7.4f)
                lineTo(15.5f, 9.8f)

                // Lower card portion
                moveTo(8.5f, 14.2f)
                lineTo(8.5f, 15.7f)
                quadTo(8.5f, 16.6f, 9.4f, 16.6f)
                lineTo(14.6f, 16.6f)
                quadTo(15.5f, 16.6f, 15.5f, 15.7f)
                lineTo(15.5f, 14.2f)
            }

            // Small inner artwork mark on top of card
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.25f,
                strokeLineCap = StrokeCap.Round,
            ) {
                moveTo(10.4f, 8.7f)
                lineTo(13.6f, 8.7f)
            }

            // Horizontal laser scan beam
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
            ) {
                moveTo(2.8f, 12.0f)
                lineTo(21.2f, 12.0f)
            }
        }.build()
    }
}

private fun PathBuilder.scannerRoundedRect(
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

private fun PathBuilder.scannerCircle(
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
private fun CardScannerIconsPreview() {
    TcgScannerTheme {
        Surface {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Actual navbar size (24dp) alongside Pokédex icons
                Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                    Icon(
                        imageVector = CardScannerIcons.Filled,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp),
                    )
                    Icon(
                        imageVector = CardScannerIcons.Outlined,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(24.dp),
                    )
                    Icon(
                        imageVector = PokedexIcons.Filled,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp),
                    )
                    Icon(
                        imageVector = PokedexIcons.Outlined,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(24.dp),
                    )
                }

                // Enlarged (48dp) for detail inspection
                Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                    Icon(
                        imageVector = CardScannerIcons.Filled,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(48.dp),
                    )
                    Icon(
                        imageVector = CardScannerIcons.Outlined,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(48.dp),
                    )
                }
            }
        }
    }
}
