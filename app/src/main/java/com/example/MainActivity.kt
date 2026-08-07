package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.game.*
import com.example.ui.screens.MainMenuScreen
import com.example.ui.screens.GameplayScreen
import com.example.ui.screens.UpgradeScreen
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
    private val viewModel: GameViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            MyApplicationTheme {
                val profile by viewModel.playerProfileFlow.collectAsStateWithLifecycle()
                val highScores by viewModel.highScoresFlow.collectAsStateWithLifecycle()

                // Audio synchronization at startup
                LaunchedEffect(profile) {
                    profile?.let {
                        SoundManager.setSettings(it.sfxEnabled, it.musicEnabled)
                    }
                }

                var activeScreen by remember { mutableStateOf("MENU") } // MENU, UPGRADES, GAMEPLAY, GAMEOVER, VICTORY
                var selectedMode by remember { mutableStateOf("STORY") }
                
                // Track stats for the end screens
                var sessionEarnedCoins by remember { mutableStateOf(0) }
                var sessionFinalScore by remember { mutableStateOf(0) }

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = Color(0xFF030206)
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        AnimatedContent(
                            targetState = activeScreen,
                            transitionSpec = {
                                fadeIn() togetherWith fadeOut()
                            },
                            label = "screen_router"
                        ) { screen ->
                            when (screen) {
                                "MENU" -> {
                                    MainMenuScreen(
                                        profile = profile,
                                        highScoreMap = highScores,
                                        onStartGame = { mode ->
                                            selectedMode = mode
                                            activeScreen = "GAMEPLAY"
                                        },
                                        onOpenUpgrades = {
                                            activeScreen = "UPGRADES"
                                        },
                                        onToggleSound = { sfx, music ->
                                            viewModel.updateAudioSettings(sfx, music)
                                        }
                                    )
                                }

                                "UPGRADES" -> {
                                    UpgradeScreen(
                                        profile = profile,
                                        onBack = { activeScreen = "MENU" },
                                        onPurchaseUpgrade = { stat -> viewModel.upgradeStat(stat) },
                                        onUnlockGun = { gun -> viewModel.unlockWeapon(gun) },
                                        onEquipGun = { gun -> viewModel.equipWeapon(gun) },
                                        onUnlockSkin = { skin -> viewModel.unlockSkin(skin) },
                                        onEquipSkin = { skin -> viewModel.equipSkin(skin) }
                                    )
                                }

                                "GAMEPLAY" -> {
                                    val equippedGun = profile?.equippedGun ?: "PISTOL"
                                    val equippedSkin = profile?.equippedSkin ?: "CARBON"
                                    
                                    GameplayScreen(
                                        gameMode = selectedMode,
                                        initialGun = GunType.valueOf(equippedGun),
                                        initialSkin = SkinType.valueOf(equippedSkin),
                                        upgradeHealthLevel = profile?.maxHealthLevel ?: 1,
                                        upgradeDmgLevel = profile?.damageLevel ?: 1,
                                        upgradeSlowMoLevel = profile?.slowMoLevel ?: 1,
                                        unlockedGunsList = profile?.unlockedGuns?.split(",") ?: listOf("PISTOL"),
                                        onGameOver = { score, coins ->
                                            sessionFinalScore = score
                                            sessionEarnedCoins = coins
                                            viewModel.addCoins(coins)
                                            viewModel.saveHighScore(selectedMode, score)
                                            activeScreen = "GAMEOVER"
                                        },
                                        onLevelComplete = { coins ->
                                            sessionEarnedCoins = coins
                                            viewModel.addCoins(coins)
                                            if (selectedMode == "STORY") {
                                                val nextLvl = (profile?.highestStoryLevel ?: 1) + 1
                                                viewModel.advanceStoryProgress(nextLvl)
                                            }
                                            activeScreen = "VICTORY"
                                        },
                                        onBackToMenu = {
                                            activeScreen = "MENU"
                                        }
                                    )
                                }

                                "GAMEOVER" -> {
                                    GameOverOverlay(
                                        score = sessionFinalScore,
                                        coinsAwarded = sessionEarnedCoins,
                                        onRestart = { activeScreen = "GAMEPLAY" },
                                        onGoToArmory = { activeScreen = "UPGRADES" },
                                        onGoToMenu = { activeScreen = "MENU" }
                                    )
                                }

                                "VICTORY" -> {
                                    VictoryOverlay(
                                        coinsAwarded = sessionEarnedCoins,
                                        onNext = { activeScreen = "GAMEPLAY" },
                                        onGoToArmory = { activeScreen = "UPGRADES" },
                                        onGoToMenu = { activeScreen = "MENU" }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Standard start/restart backdrop audio
        viewModel.playerProfileFlow.value?.let {
            if (it.musicEnabled) {
                SoundManager.startMusic()
            }
        }
    }

    override fun onPause() {
        super.onPause()
        SoundManager.stopMusic()
    }
}

// --- Cinematic Overlays (Death Cover & Corporate Cleared Cover) ---

@Composable
fun GameOverOverlay(
    score: Int,
    coinsAwarded: Int,
    onRestart: () -> Unit,
    onGoToArmory: () -> Unit,
    onGoToMenu: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xE60E0814)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .width(340.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF07020F))
                .border(2.dp, Color(0xFFFF0055), RoundedCornerShape(16.dp))
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "BIOMETRY SYSTEM OFFLINE",
                color = Color(0xFFFF0055),
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = FontFamily.Monospace,
                letterSpacing = 2.sp
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "YOUR AUGMENTED SHELL WAS VAPORIZED",
                color = Color.LightGray,
                fontSize = 11.sp,
                textAlign = TextAlign.Center,
                lineHeight = 16.sp
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Score HUD blocks
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Card(
                    modifier = Modifier.weight(1f),
                    colors = CardDefaults.cardColors(containerColor = Color(0x33FF0055))
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("FINAL SCORE", color = Color.Gray, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                        Text("$score", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Card(
                    modifier = Modifier.weight(1f),
                    colors = CardDefaults.cardColors(containerColor = Color(0x33FFCC00))
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("COINS RETRIEVED", color = Color.Gray, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                        Text("+$coinsAwarded", color = Color(0xFFFFD700), fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Spacer(modifier = Modifier.height(30.dp))

            // Action lists
            Button(
                onClick = onRestart,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("try_again_button"),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF0055))
            ) {
                Text("RESPAWN AND RETRY", color = Color.White, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
            }

            Spacer(modifier = Modifier.height(8.dp))

            Button(
                onClick = onGoToArmory,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .border(1.dp, Color(0xFF00FFCC), RoundedCornerShape(8.dp)),
                colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent)
            ) {
                Text("UPGRADE SYSTEM LOADOUTS", color = Color(0xFF00FFCC), fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace, fontSize = 12.sp)
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "ABORT CURRENT RUN",
                color = Color.Gray,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                modifier = Modifier
                    .padding(vertical = 10.dp)
                    .clickable { onGoToMenu() }
                    .testTag("abort_run_button")
            )
        }
    }
}

@Composable
fun VictoryOverlay(
    coinsAwarded: Int,
    onNext: () -> Unit,
    onGoToArmory: () -> Unit,
    onGoToMenu: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xE6020D08)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .width(340.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF010A05))
                .border(2.dp, Color(0xFF39FF14), RoundedCornerShape(16.dp))
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "SECTOR SECURITY BYPASSED",
                color = Color(0xFF39FF14),
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = FontFamily.Monospace,
                letterSpacing = 2.sp
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "NETRUNNER INTRUSION PATH COMPLETE",
                color = Color.LightGray,
                fontSize = 11.sp,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Coins cleared block
            Card(
                modifier = Modifier.fillMaxWidth(0.85f),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF001B0B))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = "Coin",
                        tint = Color(0xFFFFD700),
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "+$coinsAwarded N-COINS CREDIT",
                        color = Color(0xFF00FFCC),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }

            Spacer(modifier = Modifier.height(30.dp))

            Button(
                onClick = onNext,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("next_sector_button"),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00AD7C))
            ) {
                Text("ENTER NEXT COHORT SECTOR", color = Color.White, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace, fontSize = 12.sp)
            }

            Spacer(modifier = Modifier.height(8.dp))

            Button(
                onClick = onGoToArmory,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .border(1.dp, Color(0xFFFFD700), RoundedCornerShape(8.dp)),
                colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent)
            ) {
                Text("TACTICAL GEAR LOCKER", color = Color(0xFFFFD700), fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace, fontSize = 12.sp)
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "RETURN TO HEADQUARTER MENU",
                color = Color.Gray,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                modifier = Modifier
                    .padding(vertical = 10.dp)
                    .clickable { onGoToMenu() }
                    .testTag("menu_return_button")
            )
        }
    }
}
