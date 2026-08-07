package com.example.ui.screens

import android.view.KeyEvent
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.*
import kotlinx.coroutines.isActive
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

@Composable
fun GameplayScreen(
    gameMode: String,
    initialGun: GunType,
    initialSkin: SkinType,
    upgradeHealthLevel: Int,
    upgradeDmgLevel: Int,
    upgradeSlowMoLevel: Int,
    unlockedGunsList: List<String>,
    onGameOver: (score: Int, coins: Int) -> Unit,
    onLevelComplete: (coinsAwarded: Int) -> Unit,
    onBackToMenu: () -> Unit
) {
    val engine = remember { GameEngine() }
    val focusRequester = remember { FocusRequester() }

    // Init configuration
    LaunchedEffect(initialGun, initialSkin) {
        engine.setWeaponAndSkin(
            gun = initialGun,
            skin = initialSkin,
            upgradeDmgLevel = upgradeDmgLevel,
            upgradeHealthLevel = upgradeHealthLevel,
            upgradeSlowMo = upgradeSlowMoLevel
        )
        engine.restartLevel(gameMode)
    }

    var gameLoopTick by remember { mutableStateOf(0L) }
    var inputX by remember { mutableStateOf(0f) }

    // Floating Combo text scaling animation
    val comboScale = remember { Animatable(1f) }

    // Game loop ticks at 60Hz
    LaunchedEffect(key1 = true) {
        focusRequester.requestFocus()
        while (isActive) {
            engine.update(inputX, 1000f) // virtual viewport width 1000f
            gameLoopTick++
            
            // Trigger feedback callbacks
            if (engine.isLevelComplete) {
                onLevelComplete(engine.coinsCollectedThisRun)
                break
            }
            if (engine.playerState == GameEngine.PlayerPhysicsState.DEAD && engine.playerY > 600f) {
                onGameOver(engine.score, engine.coinsCollectedThisRun)
                break
            }

            delay(16L)
        }
    }

    // Trigger scale when combo increments
    LaunchedEffect(engine.currentCombo) {
        if (engine.currentCombo > 0) {
            comboScale.snapTo(1.5f)
            comboScale.animateTo(1.0f, spring(stiffness = Spring.StiffnessLow))
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF020104))
            .focusRequester(focusRequester)
            .focusable()
            .onKeyEvent { keyEvent ->
                if (keyEvent.type == KeyEventType.KeyDown) {
                    when (keyEvent.key) {
                        Key.A, Key.DirectionLeft -> { inputX = -1f; true }
                        Key.D, Key.DirectionRight -> { inputX = 1f; true }
                        Key.W, Key.Spacebar, Key.DirectionUp -> { engine.jump(); true }
                        Key.S, Key.DirectionDown -> { engine.slide(); true }
                        Key.J, Key.F -> { engine.fireWeapon(); true }
                        Key.K, Key.ShiftLeft -> { engine.toggleSlowMotion(); true }
                        Key.R -> { engine.triggerReload(); true }
                        else -> false
                    }
                } else if (keyEvent.type == KeyEventType.KeyUp) {
                    when (keyEvent.key) {
                        Key.A, Key.DirectionLeft, Key.D, Key.DirectionRight -> {
                            inputX = 0f
                            true
                        }
                        else -> false
                    }
                } else {
                    false
                }
            }
    ) {
        // --- Core Game Canvas drawing ---
        val env = engine.currentEnvironment
        val tick = gameLoopTick // forces redraw on loop ticks

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .testTag("game_canvas")
        ) {
            val width = size.width
            val height = size.height

            // Calculate vertical bounds mapping: standard game coordinates: ground is around Y=480f.
            // Map game engine pixels to screen space.
            val scaleX = width / 1000f // Virtual screen is 1000 units wide
            val scaleY = height / 600f // Virtual screen is 600 units high

            // Apply camera shaking matrix displacement offsets
            var shakeOffsetX = 0f
            var shakeOffsetY = 0f
            if (engine.screenShakeAmount > 0.1f) {
                shakeOffsetX = (Math.random() * engine.screenShakeAmount - engine.screenShakeAmount / 2).toFloat()
                shakeOffsetY = (Math.random() * engine.screenShakeAmount - engine.screenShakeAmount / 2).toFloat()
            }

            // Draw Parallax Ambient Sky theme details
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(env.bgSkyColor, Color(0xFF03010C)),
                    startY = 0f,
                    endY = height
                )
            )

            // Draw Midground Parallax towers/elements
            val parallaxFactorX = 0.35f
            val pxCamX = engine.cameraX * parallaxFactorX

            // Skyscrapers silhouettes
            for (i in 0..10) {
                val towerW = 160f
                val towerX = (i * 350f - pxCamX) % (size.width + towerW) - towerW
                val towerY = height * 0.25f
                val towerH = height * 0.75f

                drawRect(
                    color = env.bgGridColor.copy(alpha = 0.15f),
                    topLeft = Offset(towerX + shakeOffsetX, towerY + shakeOffsetY),
                    size = Size(towerW, towerH)
                )

                // draw tiny yellow/cyan window dots inside skyscrapers
                for (wx in 0..1) {
                    for (wy in 0..8) {
                        val winX = towerX + 30f + (wx * 70f)
                        val winY = towerY + 40f + (wy * 35f)
                        if (winY < height - 200f) {
                            drawRect(
                                color = if ((wy + i) % 3 == 0) Color(0x2200FFFF) else Color(0x15FFFF00),
                                topLeft = Offset(winX, winY),
                                size = Size(14f, 8f)
                            )
                        }
                    }
                }
            }

            // Draw Platforms
            val viewCamX = engine.cameraX

            for (plat in engine.platforms) {
                val screenL = (plat.rect.left - viewCamX) * scaleX + shakeOffsetX
                val screenT = plat.rect.top * scaleY + shakeOffsetY
                val screenW = plat.rect.width * scaleX
                val screenH = plat.rect.height * scaleY

                // Skip drawing if completely off-screen
                if (screenL + screenW < -50f || screenL > width + 50f) continue

                val rectShape = Rect(screenL, screenT, screenL + screenW, screenT + screenH)

                if (plat.isToxicPool) {
                    // Toxic bubble pools
                    drawRect(
                        brush = Brush.verticalGradient(
                            listOf(Color(0xFF39FF14).copy(alpha = 0.9f), Color(0xFF003F11))
                        ),
                        topLeft = Offset(rectShape.left, rectShape.top),
                        size = Size(rectShape.width, rectShape.height)
                    )
                    // Bubbles
                    for (b in 0..5) {
                        val bubX = rectShape.left + (tick * 1.5f + b * 40f) % rectShape.width
                        val bubY = rectShape.top + 6f + sin((tick.toFloat() + b * 20f) * 0.1f) * 4f
                        drawCircle(
                            color = Color(0x88FFFFCC),
                            radius = 4f,
                            center = Offset(bubX, bubY)
                        )
                    }
                } else if (plat.isSpike) {
                    // Glowing spikes draw repeating triangles
                    val path = Path()
                    var triX = rectShape.left
                    val triW = 15f * scaleX
                    val triH = rectShape.height

                    while (triX < rectShape.right) {
                        path.moveTo(triX, rectShape.bottom)
                        path.lineTo(triX + triW / 2, rectShape.top)
                        path.lineTo(triX + triW, rectShape.bottom)
                        triX += triW
                    }
                    drawPath(
                        path = path,
                        color = Color(0xFFFF003C)
                    )
                } else {
                    // Standard platforms: Slate metal blocks with glowing upper edge borders
                    drawRect(
                        brush = Brush.verticalGradient(
                            listOf(Color(0xFF13111C), Color(0xFF06050A))
                        ),
                        topLeft = Offset(rectShape.left, rectShape.top),
                        size = Size(rectShape.width, rectShape.height)
                    )
                    // Glowing edge border line
                    drawLine(
                        color = when (env) {
                            EnvironmentType.CITY -> Color(0xFF00FFFF)
                            EnvironmentType.LAB -> Color(0xFF39FF14)
                            EnvironmentType.OUTPOST -> Color(0xFFFFCC00)
                            EnvironmentType.FACTORY -> Color(0xFFFF00FF)
                        }.copy(alpha = 0.8f),
                        start = Offset(rectShape.left, rectShape.top),
                        end = Offset(rectShape.right, rectShape.top),
                        strokeWidth = 3f
                    )
                }
            }

            // Draw Checkpoints
            for (cp in engine.checkpoints) {
                val scX = (cp.x - viewCamX) * scaleX + shakeOffsetX
                val scY = cp.y * scaleY + shakeOffsetY
                if (scX < -50 || scX > width + 50) continue

                // Checkpoint pole
                drawLine(
                    color = Color.DarkGray,
                    start = Offset(scX, scY + 30f),
                    end = Offset(scX, scY - 50f),
                    strokeWidth = 3f
                )

                // Haptic neon holographic flag
                val flagColor = if (cp.active) Color(0xFF00FFCC) else Color(0xFFFF0055)
                val path = Path()
                path.moveTo(scX, scY - 50f)
                path.lineTo(scX + 45f, scY - 35f)
                path.lineTo(scX, scY - 20f)
                path.close()

                drawPath(path = path, color = flagColor.copy(alpha = 0.5f))
                drawPath(path = path, color = flagColor, style = Stroke(width = 2f))

                // Base portal loop
                drawOval(
                    color = flagColor.copy(alpha = 0.4f),
                    topLeft = Offset(scX - 25f, scY + 20f),
                    size = Size(50f, 10f),
                    style = Stroke(width = 1.5f)
                )
            }

            // Draw Destructible Barrels
            for (b in engine.destructibleBarrels) {
                val scX = (b.x - viewCamX) * scaleX + shakeOffsetX
                val scY = b.y * scaleY + shakeOffsetY
                if (scX < -50 || scX > width + 50) continue

                // Orange cylindrical gas barrel
                drawRect(
                    brush = Brush.verticalGradient(
                        listOf(Color(0xFFFF5200), Color(0xFFB10000))
                    ),
                    topLeft = Offset(scX - 14f, scY - 20f),
                    size = Size(28f, 40f)
                )
                // Metal bands
                drawLine(Color.Black, Offset(scX - 14f, scY - 10f), Offset(scX + 14f, scY - 10f), 2f)
                drawLine(Color.Black, Offset(scX - 14f, scY + 10f), Offset(scX + 14f, scY + 10f), 2f)

                // Small mini health indicators
                val pct = b.health / b.maxHealth
                drawRect(
                    color = Color.Black,
                    topLeft = Offset(scX - 15f, scY - 30f),
                    size = Size(30f, 4f)
                )
                drawRect(
                    color = Color(0xFFFFCC00),
                    topLeft = Offset(scX - 15f, scY - 30f),
                    size = Size(30f * pct, 4f)
                )
            }

            // Draw Collectable Cyber-coins
            for (c in engine.coins) {
                if (c.collected) continue
                val scX = (c.x - viewCamX) * scaleX + shakeOffsetX
                val scY = c.y * scaleY + shakeOffsetY
                if (scX < -50 || scX > width + 50) continue

                // Rotating hexagonal coins
                val orbitRot = (tick * 0.12f).toFloat()
                val radius = 10f
                val orbitWidth = radius * cos(orbitRot)

                val path = Path()
                path.moveTo(scX, scY - radius)
                path.lineTo(scX + orbitWidth, scY - radius / 2)
                path.lineTo(scX + orbitWidth, scY + radius / 2)
                path.lineTo(scX, scY + radius)
                path.lineTo(scX - orbitWidth, scY + radius / 2)
                path.lineTo(scX - orbitWidth, scY - radius / 2)
                path.close()

                drawPath(path = path, color = Color(0xFFFFD700))
                drawPath(path = path, color = Color.White, style = Stroke(width = 1.5f))
            }

            // Draw Enemies
            for (enemy in engine.enemies) {
                val scX = (enemy.x - viewCamX) * scaleX + shakeOffsetX
                val scY = enemy.y * scaleY + shakeOffsetY
                if (scX < -50 || scX > width + 50) continue

                val baseColor = when (enemy.type) {
                    EnemyType.DRONE -> Color(0xFF00FFCC)
                    EnemyType.SOLDIER -> Color(0xFFFF5200)
                    EnemyType.ROBOT -> Color(0xFFD60036)
                    EnemyType.MUTANT -> Color(0xFF39FF14)
                    EnemyType.BOSS_MAINFRAME -> Color(0xFFBD00FF)
                }

                // Health bars
                val hpPct = enemy.health / enemy.type.maxHealth
                drawRect(
                    color = Color(0x33000000),
                    topLeft = Offset(scX - 25f, scY - 45f),
                    size = Size(50f, 5f)
                )
                drawRect(
                    color = Color.Red,
                    topLeft = Offset(scX - 25f, scY - 45f),
                    size = Size(50f * hpPct, 5f)
                )

                if (enemy.type == EnemyType.BOSS_MAINFRAME) {
                    // Giant Boss Core mainframe
                    drawRect(
                        brush = Brush.linearGradient(
                            listOf(Color(0xFF1B0033), Color(0xFF0F001C))
                        ),
                        topLeft = Offset(scX - 70f, scY - 80f),
                        size = Size(140f, 160f)
                    )
                    // Rotating cyber shields rings
                    val rotRad = (tick * 0.05f).toFloat()
                    drawCircle(
                        color = Color(0xFFBD00FF).copy(alpha = 0.3f),
                        center = Offset(scX, scY),
                        radius = 110f,
                        style = Stroke(width = 3f)
                    )
                    // Boss core eye
                    drawCircle(
                        color = Color.Red,
                        center = Offset(scX, scY),
                        radius = 18f
                    )
                    drawCircle(
                        color = Color.White,
                        center = Offset(scX, scY),
                        radius = 8f
                    )
                } else {
                    // Standard humanoid model / drone models
                    when (enemy.type) {
                        EnemyType.DRONE -> {
                            // Circular drone base
                            drawCircle(
                                color = Color(0xFF1A1A1E),
                                radius = 18f,
                                center = Offset(scX, scY - 10f)
                            )
                            drawCircle(
                                color = baseColor,
                                radius = 7f,
                                center = Offset(scX, scY - 10f)
                            )
                            // Antenna flash
                            val pulseAlpha = (tick % 10f) / 10f
                            drawCircle(
                                color = Color.Red.copy(alpha = pulseAlpha),
                                radius = 3f,
                                center = Offset(scX, scY - 26f)
                            )
                        }
                        EnemyType.MUTANT -> {
                            // Spidery runner layout claws
                            val legMove = sin(tick * 0.4f) * 12f
                            drawLine(baseColor, Offset(scX, scY), Offset(scX - 16f, scY + 18f + legMove), 4f)
                            drawLine(baseColor, Offset(scX, scY), Offset(scX + 16f, scY + 18f - legMove), 4f)
                            drawCircle(
                                color = baseColor,
                                radius = 14f,
                                center = Offset(scX, scY)
                            )
                            // Toxic acidic eyes
                            drawCircle(color = Color.Yellow, radius = 3f, center = Offset(scX + (if (enemy.isFacingRight) 6f else -6f), scY - 4f))
                        }
                        else -> {
                            // Humanoid / robots
                            drawRoundRect(
                                color = Color(0xFF2E2E35),
                                topLeft = Offset(scX - 12f, scY - 24f),
                                size = Size(24f, 48f),
                                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                            )
                            // Glowing visor helm
                            drawRect(
                                color = baseColor,
                                topLeft = Offset(scX + (if (enemy.isFacingRight) 0f else -10f), scY - 18f),
                                size = Size(10f, 4f)
                            )
                            // Gun extension barrel
                            val gunDirX = if (enemy.isFacingRight) 15f else -15f
                            drawLine(
                                color = Color.Gray,
                                start = Offset(scX, scY),
                                end = Offset(scX + gunDirX, scY),
                                strokeWidth = 5f
                            )
                        }
                    }
                }
            }

            // Draw Projectiles
            for (p in engine.projectiles) {
                val scX = (p.x - viewCamX) * scaleX + shakeOffsetX
                val scY = p.y * scaleY + shakeOffsetY
                if (scX < -20 || scX > width + 20) continue

                if (p.isRocket) {
                    // Draw rocket fuselage with spark combustion tails
                    drawCircle(color = p.color, radius = p.size, center = Offset(scX, scY))
                    drawCircle(color = Color(0xFFFFCC00), radius = p.size * 0.6f, center = Offset(scX, scY))
                    // Combustion trails adding embers
                    drawCircle(
                        color = Color(0xFFFF5500).copy(alpha = 0.6f),
                        radius = p.size * 1.5f,
                        center = Offset(scX - p.vx * 0.8f, scY - p.vy * 0.8f)
                    )
                } else {
                    // Thick glowing laser tracer line
                    drawLine(
                        color = p.color,
                        start = Offset(scX, scY),
                        end = Offset(scX - p.vx * 1.5f, scY - p.vy * 1.5f),
                        strokeWidth = p.size
                    )
                    drawLine(
                        color = Color.White,
                        start = Offset(scX, scY),
                        end = Offset(scX - p.vx * 0.8f, scY - p.vy * 0.8f),
                        strokeWidth = p.size * 0.5f
                    )
                }
            }

            // Draw Sparks & Particles
            for (pt in engine.particles) {
                val scX = (pt.x - viewCamX) * scaleX + shakeOffsetX
                val scY = pt.y * scaleY + shakeOffsetY
                if (scX < -20 || scX > width + 20) continue

                drawCircle(
                    color = pt.color.copy(alpha = pt.life),
                    radius = pt.size * scaleX,
                    center = Offset(scX, scY)
                )
            }

            // Draw Player Character Model
            if (engine.playerState != GameEngine.PlayerPhysicsState.DEAD) {
                val pScX = (engine.playerX - viewCamX) * scaleX + shakeOffsetX
                val pScY = engine.playerY * scaleY + shakeOffsetY

                val skin = engine.activeSkin
                val isSliding = engine.playerState == GameEngine.PlayerPhysicsState.SLIDING

                val bodyW = 28f * scaleX
                val bodyH = if (isSliding) 20f * scaleY else 50f * scaleY

                // Shadow blur beneath player feet
                drawOval(
                    color = Color.Black.copy(alpha = 0.4f),
                    topLeft = Offset(pScX - 16f, pScY + bodyH / 2 - 2f),
                    size = Size(32f, 6f)
                )

                // Render customized body block
                drawRoundRect(
                    color = skin.primaryColor,
                    topLeft = Offset(pScX - bodyW / 2, pScY - bodyH / 2),
                    size = Size(bodyW, bodyH),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                )

                // Visor helmet
                val helmR = 10f * scaleX
                val helmY = if (isSliding) pScY - bodyH / 2 else pScY - bodyH / 2 - 10f
                drawCircle(
                    color = Color(0xFF2C2C2E),
                    radius = helmR,
                    center = Offset(pScX, helmY)
                )
                // Visor glowing line
                val visorDirX = if (engine.isFacingRight) 4f else -10f
                drawRect(
                    color = skin.accentColor,
                    topLeft = Offset(pScX + visorDirX, helmY - 4f),
                    size = Size(6f, 3f)
                )

                // Gun in player hands
                val gunAngle = 0f
                val weaponLen = 22f * scaleX
                val gunX = pScX + (if (engine.isFacingRight) 16f else -16f)
                val gunY = pScY + 2f

                drawLine(
                    color = Color.Gray,
                    start = Offset(pScX, gunY),
                    end = Offset(pScX + (if (engine.isFacingRight) weaponLen else -weaponLen), gunY),
                    strokeWidth = 6f
                )
                // Draw custom glowing stock/sight corresponding to weapon bullet color
                drawCircle(
                    color = engine.selectedGun.bulletColor,
                    radius = 3f,
                    center = Offset(pScX + (if (engine.isFacingRight) weaponLen - 4f else -weaponLen + 4f), gunY - 3f)
                )

                // Slide sparks
                if (isSliding) {
                    val slideSparkX = pScX + (if (engine.isFacingRight) -15f else 15f)
                    drawCircle(skin.accentColor, 4f, Offset(slideSparkX, pScY + bodyH / 2))
                }
            }
        }

        // --- Post-Render Slow Motion Neural Screen Tint Overlay ---
        if (engine.isSlowMoActive) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x38BD00FF)) // Purple matrix overlay
            )
        }

        // --- HUD Panel Layers & Touch Controllers ---
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            // Bio-interface stats (Health bar, Ammo meter)
            Column(modifier = Modifier.width(180.dp)) {
                // Glow HP text
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "VITALITY SHIELD INTEL",
                        color = Color.White,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${engine.health.toInt()}/${engine.maxHealth.toInt()} HP",
                        color = if (engine.health < 40f) Color.Red else Color(0xFF00FFCC),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                // Visual Health Meter Bar
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(Color(0x33000000))
                        .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(5.dp))
                ) {
                    val hpPct = engine.health / engine.maxHealth
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(hpPct.coerceIn(0f, 1f))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color(0xFF00FF7F), Color(0xFF00FA9A))
                                )
                            )
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Slow-Motion Neural Coprocessor gauge
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "NEURAL SLOW-MO PROCESOR",
                        color = Color.LightGray,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 8.sp
                    )
                    Text(
                        text = "${engine.slowMoGauge.toInt()}%",
                        color = Color(0xFFBD00FF),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(3.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.9f)
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(Color(0x33000000))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(engine.slowMoGauge / 100f)
                            .background(Color(0xFFBD00FF))
                    )
                }
            }

            // Central Weapon panel and Active Combo kills counters
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                // Combo Overlay
                if (engine.currentCombo >= 2) {
                    Box(
                        modifier = Modifier
                            .padding(bottom = 4.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xCCFF006C))
                            .border(1.dp, Color.White, RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "COMBO x${engine.currentCombo} - OVERKILL!",
                            color = Color.White,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = (12f * comboScale.value).sp
                        )
                    }
                }

                // Weapon ammo CLIP
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xBB0F0C24))
                        .border(1.dp, engine.selectedSelectedGunColor(), RoundedCornerShape(8.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = engine.selectedGun.displayName,
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = if (engine.isReloading) "RELOADING..." else "${engine.ammo}/${engine.selectedGun.maxAmmo}",
                        color = engine.selectedSelectedGunColor(),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.testTag("ammo_hud")
                    )
                }
            }

            // Radar MiniMap tracker HUD & Coins Counter
            Column(horizontalAlignment = Alignment.End) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.PlayArrow,
                        contentDescription = "Coin",
                        tint = Color(0xFFFFD700),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "${engine.coinsCollectedThisRun} N-COINS",
                        color = Color(0xFFFFD700),
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Tactical Radar Minimap bar
                Box(
                    modifier = Modifier
                        .width(120.dp)
                        .height(18.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(0x99000000))
                        .border(1.dp, Color(0x3300FFCC), RoundedCornerShape(4.dp))
                ) {
                    // Minimap track: represents 0f to engine.levelLength
                    val playerProgress = engine.playerX / engine.levelLength
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(playerProgress.coerceIn(0f, 1f))
                            .background(Color(0x2200FFCC))
                    )

                    // Draw player indicator dot on minimap
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .offset(x = (120f * playerProgress - 3).dp, y = 6.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF00FFCC))
                    )

                    // Draw level checkpoints as yellow indicators
                    engine.checkpoints.forEach { cp ->
                        val ratio = cp.x / engine.levelLength
                        Box(
                            modifier = Modifier
                                .size(4.dp)
                                .offset(x = (120f * ratio - 2).dp, y = 7.dp)
                                .clip(CircleShape)
                                .background(if (cp.active) Color(0xFF00FFAA) else Color.Red)
                        )
                    }

                    // Boss indicator dot at end of Factory
                    if (engine.levelIndex % 4 == 0 && gameMode == "STORY") {
                        val bossRatio = (engine.levelLength - 650f) / engine.levelLength
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .offset(x = (120f * bossRatio - 2.5f).dp, y = 6.5f.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFFF0055))
                        )
                    }
                }
                Text(
                    text = "RADAR TRACKER",
                    color = Color.LightGray,
                    fontSize = 7.sp,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        }

        // --- Touch controls overlay for Mobile ---
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.BottomStart
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                // Directional D-PAD pad (Run Left, Run Right)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    // LEFT key
                    KeyControlOverlay(
                        label = "<",
                        tag = "move_left_key",
                        onPressed = { inputX = -1.0f },
                        onReleased = { inputX = 0f }
                    )
                    // RIGHT key
                    KeyControlOverlay(
                        label = ">",
                        tag = "move_right_key",
                        onPressed = { inputX = 1.0f },
                        onReleased = { inputX = 0f }
                    )
                }

                // Interactive Quick weapon selectors wheel
                if (unlockedGunsList.size > 1) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(bottom = 6.dp)
                    ) {
                        Text(
                            text = "SWAP CORE",
                            color = Color.Gray,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 8.sp,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            unlockedGunsList.forEach { gunStr ->
                                val gunType = GunType.valueOf(gunStr)
                                val isSelected = engine.selectedGun == gunType
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(if (isSelected) gunType.bulletColor else Color(0xCC111116))
                                        .border(
                                            1.dp,
                                            if (isSelected) Color.White else Color.DarkGray,
                                            CircleShape
                                        )
                                        .clickable { engine.selectedGun = gunType }
                                        .testTag("swap_${gunStr.lowercase()}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = gunType.displayName.split(" ").last().take(3),
                                        color = if (isSelected) Color.Black else Color.LightGray,
                                        fontSize = 8.sp,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                // COMBAT Actions D-PAD (Jump, Slide, Slow-Mo, Fire trigger)
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    // Neural Warp Slow-Mo
                    IconButtonOverlay(
                        content = "WARP",
                        color = Color(0xFFBD00FF),
                        tag = "slow_mo_key",
                        onClick = { engine.toggleSlowMotion() }
                    )

                    // Slide
                    IconButtonOverlay(
                        content = "SLIDE",
                        color = Color(0xFFFFAA00),
                        tag = "slide_key",
                        onClick = { engine.slide() }
                    )

                    // Jump
                    IconButtonOverlay(
                        content = "JUMP",
                        color = Color(0xFF00FFFF),
                        tag = "jump_key",
                        onClick = { engine.jump() }
                    )

                    // FIRE trigger! - clickable with long press repeat support
                    Box(
                        modifier = Modifier
                            .size(66.dp)
                            .clip(CircleShape)
                            .background(Color(0xCCFF0055))
                            .border(2.dp, Color.White, CircleShape)
                            .pointerInput(Unit) {
                                detectTapGestures(
                                    onPress = {
                                        engine.fireWeapon()
                                        // Simple shooting repeat block for high fire rate lasers or automatic support
                                        val delayLimit = engine.selectedGun.fireRateMs
                                        var firing = true
                                        try {
                                            while (firing) {
                                                val released = tryAwaitRelease()
                                                if (released) {
                                                    firing = false
                                                } else {
                                                    engine.fireWeapon()
                                                    delay(delayLimit)
                                                }
                                            }
                                        } catch (e: Exception) {
                                            firing = false
                                        }
                                    }
                                )
                            }
                            .testTag("shoot_key"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "FIRE",
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }
        }
    }
}

// Custom Touch Overlay utilities
@Composable
fun KeyControlOverlay(
    label: String,
    tag: String,
    onPressed: () -> Unit,
    onReleased: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(54.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xCC1A1A24))
            .border(1.dp, Color.Gray, RoundedCornerShape(8.dp))
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        onPressed()
                        tryAwaitRelease()
                        onReleased()
                    }
                )
            }
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = Color.White,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace
        )
    }
}

@Composable
fun IconButtonOverlay(
    content: String,
    color: Color,
    tag: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(color.copy(alpha = 0.25f))
            .border(1.dp, color, CircleShape)
            .clickable { onClick() }
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = content,
            color = Color.White,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace
        )
    }
}

fun GameEngine.selectedSelectedGunColor(): Color {
    return selectedGun.bulletColor
}
