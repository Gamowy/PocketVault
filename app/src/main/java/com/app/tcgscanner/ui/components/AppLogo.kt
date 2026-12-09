package com.app.tcgscanner.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.app.tcgscanner.R
import com.app.tcgscanner.ui.theme.TcgScannerTheme

/**
 * Displays the PocketVault app logo composed from the adaptive launcher icon layers,
 * cropped to the standard Android adaptive icon visible viewport (72/108 = 1.5x zoom).
 */
@Composable
fun AppLogo(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(22),
    borderWidth: Dp = 1.dp,
    borderColor: Color = Color.White.copy(alpha = 0.14f),
) {
    Box(
        modifier = modifier
            .clip(shape)
            .then(
                if (borderWidth > 0.dp) {
                    Modifier.border(borderWidth, borderColor, shape)
                } else {
                    Modifier
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(id = R.drawable.ic_launcher_background),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = ADAPTIVE_ICON_VISIBLE_SCALE
                    scaleY = ADAPTIVE_ICON_VISIBLE_SCALE
                },
        )
        Image(
            painter = painterResource(id = R.drawable.ic_launcher_foreground),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = ADAPTIVE_ICON_VISIBLE_SCALE
                    scaleY = ADAPTIVE_ICON_VISIBLE_SCALE
                },
        )
    }
}

private const val ADAPTIVE_ICON_VISIBLE_SCALE = 108f / 72f

@Preview(showBackground = true)
@Composable
private fun AppLogoPreview() {
    TcgScannerTheme {
        Surface(color = Color(0xFFF3F4F6)) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Full-size adaptive shapes (Squircle/Rounded Square + Circle)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AppLogo(
                        modifier = Modifier.size(96.dp),
                        shape = RoundedCornerShape(24.dp),
                    )
                    AppLogo(
                        modifier = Modifier.size(96.dp),
                        shape = CircleShape,
                    )
                }

                // Real home-screen 48dp scale + Material You Monochrome themed icon
                Row(
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AppLogo(
                        modifier = Modifier.size(48.dp),
                        shape = RoundedCornerShape(12.dp),
                    )
                    AppLogo(
                        modifier = Modifier.size(48.dp),
                        shape = CircleShape,
                    )
                    // Android 13+ Material You themed monochrome preview
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFFFDAD7)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_launcher_monochrome),
                            contentDescription = null,
                            colorFilter = ColorFilter.tint(Color(0xFF68000A)),
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    scaleX = ADAPTIVE_ICON_VISIBLE_SCALE
                                    scaleY = ADAPTIVE_ICON_VISIBLE_SCALE
                                },
                        )
                    }
                    // Dark wallpaper Material You monochrome preview
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF2B292D)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_launcher_monochrome),
                            contentDescription = null,
                            colorFilter = ColorFilter.tint(Color(0xFFFFB3AC)),
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    scaleX = ADAPTIVE_ICON_VISIBLE_SCALE
                                    scaleY = ADAPTIVE_ICON_VISIBLE_SCALE
                                },
                        )
                    }
                }
            }
        }
    }
}
