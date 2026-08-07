package com.example.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.PlayerProfile

@Composable
fun MainMenuScreen(
    profile: PlayerProfile?,
    highScoreMap: Map<String, Int>,
    onStartGame: (modeString: String) -> Unit,
    onOpenUpgrades: () -> Unit,
    onToggleSound: (sfx: Boolean, music: Boolean) -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "cyber_grid")
    val gridOffset by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 60f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "grid_offset"
    )

    // Cosmic Dark Theme Accent Blurs
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF030206))
    ) {
        // Draw cyber grids & radial lighting behind dashboard using Canvas
        Canvas(modifier = Modifier.fillMaxSize()) {
            val width = size.width
            val height = size.height

            // Radial Glow at top-right
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x3DFF00AA), Color(0x00000000)),
                    center = Offset(width * 0.85f, height * 0.2f),
                    radius = width * 0.5f
                )
            )

            // Radial Glow at bottom-left
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x3800F3FF), Color(0x00000000)),
                    center = Offset(width * 0.15f, height * 0.8f),
                    radius = width * 0.5f
                )
            )

            // Dynamic grid lines moving
            val interval = 50f
            var x = gridOffset
            while (x < width) {
                drawLine(
                    color = Color(0x1A00FFFF),
                    start = Offset(x, 0f),
                    end = Offset(x, height),
                    strokeWidth = 1.dp.toPx()
                )
                x += interval
            }

            var y = gridOffset
            while (y < height) {
                drawLine(
                    color = Color(0x12FF00FF),
                    start = Offset(0f, y),
                    end = Offset(width, y),
                    strokeWidth = 1.dp.toPx()
                )
                y += interval
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .statusBarsPadding()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Header Action layout
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Cash & Coin HUD
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0x990F0C1B))
                        .border(1.dp, Color(0xFF00FF88), RoundedCornerShape(8.dp))
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = "Coin",
                            tint = Color(0xFFFFD700),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "${profile?.coins ?: 0} N-COINS",
                            color = Color(0xFF00FF88),
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }

                // Audio configuration togglers
                Row {
                    val isSfxActive = profile?.sfxEnabled ?: true
                    val isMusicActive = profile?.musicEnabled ?: true

                    IconButton(
                        onClick = { onToggleSound(isSfxActive, !isMusicActive) },
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xCC120F24))
                    ) {
                        Icon(
                            imageVector = if (isMusicActive) Icons.Default.PlayArrow else Icons.Default.Close,
                            contentDescription = "Toggle Music",
                            tint = if (isMusicActive) Color(0xFF00FFFF) else Color.Gray,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    IconButton(
                        onClick = { onToggleSound(!isSfxActive, isMusicActive) },
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xCC120F24))
                    ) {
                        Icon(
                            imageVector = if (isSfxActive) Icons.Default.Notifications else Icons.Default.Refresh,
                            contentDescription = "Toggle SFX",
                            tint = if (isSfxActive) Color(0xFFBD00FF) else Color.Gray,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Game Main Title (Glowing Cyber Punk arcade branding)
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "CYBERPUNK",
                    color = Color(0xFFFF006C),
                    fontSize = 38.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = FontFamily.Monospace,
                    letterSpacing = 6.sp,
                    modifier = Modifier.testTag("app_logo")
                )
                Text(
                    text = "STRIKER 2099",
                    color = Color(0xFF00EDFF),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    letterSpacing = 4.sp,
                    modifier = Modifier.offset(y = (-4).dp)
                )
                Text(
                    text = "2D ULTRA SCROLLER ACTION ENGINE",
                    color = Color.LightGray.copy(alpha = 0.6f),
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            Spacer(modifier = Modifier.height(30.dp))

            // Modes Grid Option Cards
            val modes = listOf(
                GameModeItem("STORY MODE", "Fight through corporate towers and destroy Boss cores", Icons.Default.Home, Color(0xFF00FFFF), "STORY", "MAX PROGRESS: LVL ${profile?.highestStoryLevel ?: 1}"),
                GameModeItem("SURVIVAL", "Endless horde of android shock soldiers. Stack highscores", Icons.Default.Favorite, Color(0xFFFF0055), "SURVIVAL", "BEST SCORE: ${highScoreMap["SURVIVAL"] ?: 0}"),
                GameModeItem("ZOMBIE SWARM", "Run & jump to outspeed mutant bioweapon runners", Icons.Default.Warning, Color(0xFF39FF14), "ZOMBIE", "BEST SCORE: ${highScoreMap["ZOMBIE"] ?: 0}"),
                GameModeItem("PVP SIMULATOR", "Enter training arena loaded with killer target droids", Icons.Default.AccountBox, Color(0xFFBD00FF), "MULTIPLAYER", "BEST SCORE: ${highScoreMap["MULTIPLAYER"] ?: 0}")
            )

            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(modes) { item ->
                    Card(
                        modifier = Modifier
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.dp, item.accentColor.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                            .clickable { onStartGame(item.modeKey) }
                            .testTag("mode_${item.modeKey.lowercase()}"),
                        colors = CardDefaults.cardColors(containerColor = Color(0xCC0B0914))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(item.accentColor.copy(alpha = 0.15f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = item.icon,
                                        contentDescription = item.title,
                                        tint = item.accentColor,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = item.title,
                                    color = Color.White,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = item.desc,
                                color = Color.LightGray.copy(alpha = 0.8f),
                                fontSize = 10.sp,
                                lineHeight = 14.sp,
                                maxLines = 2
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = item.stats,
                                color = item.accentColor,
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Action Quick Buttons: Weapon Shop, Skins, Achievements
            Button(
                onClick = onOpenUpgrades,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .border(1.dp, Color(0xFFFFAA00), RoundedCornerShape(10.dp))
                    .testTag("upgrade_shop_button"),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E1900))
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "Weapon Lockers",
                        tint = Color(0xFFFFAA00)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "WEAPON LOCKER & UPGRADE NEXUS",
                        color = Color(0xFFFFAA00),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 1.sp
                    )
                }
            }
        }
    }
}

data class GameModeItem(
    val title: String,
    val desc: String,
    val icon: ImageVector,
    val accentColor: Color,
    val modeKey: String,
    val stats: String
)
