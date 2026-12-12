package com.example.game.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.engine.BlockType

/**
 * NovaCraft 1.1.6 Title Screen over Live 3D Rotating World Panorama:
 * - Translucent atmospheric scrim letting the orbiting 3D terrain shine through
 * - Sculpted 3D-chiseled "NOVACRAFT" logo plaque with Gold & Chest isometric emblems
 * - Bedrock-styled Play Game and Settings buttons (>= 48dp touch targets)
 * - Edition pill and v1.1.6 footer
 */
@Composable
fun MainMenuScreen(
    onPlayGame: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0x550C1726), // Soft top sky tint
                        Color(0x400A1420), // Open transparent middle for 3D terrain visibility
                        Color(0x8008101A)  // Grounded bottom vignette
                    )
                )
            )
            .safeDrawingPadding()
            .testTag("main_menu_screen"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp)
        ) {
            // Sculpted NovaCraft 1.1.6 Logo Banner
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xD91A1D21))
                    .border(2.dp, Color(0xFF454B54), RoundedCornerShape(8.dp))
                    .padding(3.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0xFF2E333B),
                                    Color(0xFF1D2127)
                                )
                            )
                        )
                        .border(1.5.dp, Color(0xFFD4A738), RoundedCornerShape(6.dp))
                        .padding(horizontal = 22.dp, vertical = 14.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            IsometricBlockIcon(block = BlockType.CHEST, size = 40.dp)

                            // Layered 3D Chiseled Title Text
                            Box(contentAlignment = Alignment.Center) {
                                // Deep drop-shadow layer
                                Text(
                                    text = "NOVACRAFT",
                                    fontSize = 33.sp,
                                    fontWeight = FontWeight.Black,
                                    fontFamily = FontFamily.Monospace,
                                    color = Color(0xFF0E1013),
                                    letterSpacing = 2.5.sp,
                                    modifier = Modifier.offset(x = 2.dp, y = 3.dp)
                                )
                                // Stone bevel mid layer
                                Text(
                                    text = "NOVACRAFT",
                                    fontSize = 33.sp,
                                    fontWeight = FontWeight.Black,
                                    fontFamily = FontFamily.Monospace,
                                    color = Color(0xFF8C929C),
                                    letterSpacing = 2.5.sp,
                                    modifier = Modifier.offset(x = 0.dp, y = 1.5.dp)
                                )
                                // Crisp bright top face
                                Text(
                                    text = "NOVACRAFT",
                                    fontSize = 33.sp,
                                    fontWeight = FontWeight.Black,
                                    fontFamily = FontFamily.Monospace,
                                    color = Color(0xFFF3F5F8),
                                    letterSpacing = 2.5.sp
                                )
                            }

                            IsometricBlockIcon(block = BlockType.DIAMOND_ORE, size = 40.dp)
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Edition Ribbon Badge
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(0xFF332811))
                                .border(1.dp, Color(0xFFD4A738), RoundedCornerShape(4.dp))
                                .padding(horizontal = 12.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = "BIOMES & CAVES • UPDATE 1.1.6",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = FontFamily.Monospace,
                                color = Color(0xFFFFD54F),
                                letterSpacing = 1.sp
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            // Main Menu Buttons
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.width(270.dp)
            ) {
                BedrockMenuButton(
                    text = "Play Game",
                    isPrimary = true,
                    onClick = onPlayGame,
                    testTag = "play_game_button"
                )

                BedrockMenuButton(
                    text = "Settings",
                    isPrimary = false,
                    onClick = onOpenSettings,
                    testTag = "menu_settings_button"
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Translucent Version Info Pill
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0x8810141A))
                    .border(1.dp, Color(0x44FFFFFF), RoundedCornerShape(12.dp))
                    .padding(horizontal = 14.dp, vertical = 5.dp)
            ) {
                Text(
                    text = "NovaCraft v1.1.6 • Multi-Biome & Chest Update",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.White.copy(alpha = 0.85f)
                )
            }
        }
    }
}

@Composable
private fun BedrockMenuButton(
    text: String,
    isPrimary: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val highlight = if (isPrimary) Color(0xFF60964A) else Color(0xFF8E9299)
    val shadow = if (isPrimary) Color(0xFF204015) else Color(0xFF2F3338)
    val base = if (isPrimary) Color(0xFF3E6E2B) else Color(0xFF565B63)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(shadow)
            .padding(top = 1.dp, start = 1.dp, end = 2.5.dp, bottom = 2.5.dp)
            .background(highlight, RoundedCornerShape(3.dp))
            .padding(top = 2.dp, start = 2.dp, end = 1.5.dp, bottom = 1.5.dp)
            .background(base, RoundedCornerShape(2.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            fontFamily = FontFamily.SansSerif
        )
    }
}
