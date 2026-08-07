package com.example.game

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import java.util.UUID
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

// --- Enums and Configuration ---

enum class GunType(
    val displayName: String,
    val damage: Float,
    val fireRateMs: Long,
    val recoilForce: Float,
    val bulletColor: Color,
    val maxAmmo: Int,
    val baseCost: Int
) {
    PISTOL("CYBER PISTOL", 15f, 250L, 1.5f, Color(0xFF00FFFF), 12, 0),
    SMG("PULSE SMG", 12f, 100L, 0.8f, Color(0xFFBD00FF), 30, 250),
    SHOTGUN("DISRUPTOR SHOTGUN", 20f, 600L, 5.0f, Color(0xFFFF4D00), 6, 400),
    SNIPER("HYPER-BEAM SNIPER", 80f, 1200L, 8.0f, Color(0xFFFFD700), 4, 600),
    ROCKET("DOOMSDAY ROCKET", 100f, 1500L, 10.0f, Color(0xFFFF003C), 2, 800),
    LASER("ION LASER", 8f, 60L, 0.2f, Color(0xFF00FFCC), 45, 1000)
}

enum class SkinType(val displayName: String, val primaryColor: Color, val accentColor: Color, val cost: Int) {
    CARBON("CARBON BLACK", Color(0xFF1F2022), Color(0xFF00FF88), 0),
    NEON("NEON GLOW", Color(0xFFBD00FF), Color(0xFF00FFFF), 150),
    GOLD("GOLD LUXURY", Color(0xFFFFD700), Color(0xFFFF4500), 300),
    TOXIC("TOXIC ACID", Color(0xFF39FF14), Color(0xFFFFFF00), 500)
}

enum class EnemyType(val maxHealth: Float, val speed: Float, val damage: Float, val pointValue: Int) {
    DRONE(30f, 2.5f, 5f, 50),       // Hovers, tracks player, shoots slow lasers
    SOLDIER(50f, 2.0f, 8f, 100),     // Patrols, shoots bullets
    ROBOT(120f, 1.2f, 15f, 200),     // Slowly plods, fires heavy explosive rockets
    MUTANT(40f, 3.5f, 12f, 150),     // Fast melee, leaps towards the player
    BOSS_MAINFRAME(1000f, 0.5f, 25f, 2000) // Giant static core with shields and massive arrays
}

enum class EnvironmentType(
    val bgSkyColor: Color,
    val bgGridColor: Color,
    val groundColor: Color,
    val displayName: String
) {
    CITY(Color(0xFF070014), Color(0xFF1E0042), Color(0xFF130026), "NEON CITY STREETS"),
    LAB(Color(0xFF010E07), Color(0xFF003816), Color(0xFF00220B), "TOXIC RESEARCH LAB"),
    OUTPOST(Color(0xFF140D00), Color(0xFF3B2700), Color(0xFF281A00), "WASTELAND OUTPOST"),
    FACTORY(Color(0xFF140101), Color(0xFF4C0000), Color(0xFF2E0000), "MAINFRAME FACTORY")
}

// --- Data Entities of Physics state ---

data class Platform(
    val rect: Rect,
    val isSpike: Boolean = false,
    val isToxicPool: Boolean = false,
    val labelString: String = ""
)

data class Checkpoint(
    val x: Float,
    val y: Float,
    val active: Boolean = false,
    val id: String = UUID.randomUUID().toString()
)

data class DestructibleBarrel(
    val x: Float,
    val y: Float,
    val health: Float = 30f,
    val maxHealth: Float = 30f,
    val id: String = UUID.randomUUID().toString()
)

data class CoinItem(
    val x: Float,
    val y: Float,
    val collected: Boolean = false,
    val id: String = UUID.randomUUID().toString()
)

data class GameParticle(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var color: Color,
    var size: Float,
    var life: Float, // 1f to 0f
    var decay: Float,
    val glow: Boolean = true
)

data class Projectile(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    val isPlayerOwned: Boolean,
    val damage: Float,
    val size: Float,
    val color: Color,
    val isRocket: Boolean = false,
    val id: String = UUID.randomUUID().toString()
)

data class GameEnemy(
    var x: Float,
    var y: Float,
    val type: EnemyType,
    var health: Float,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var shootCooldownMs: Long = 0L,
    var patrolLeft: Float = 0f,
    var patrolRight: Float = 0f,
    var isFacingRight: Boolean = true,
    var leapTimerMs: Long = 0L,
    val id: String = UUID.randomUUID().toString()
)

// --- Game Engine Solver ---

class GameEngine {
    // Player Physics State
    var playerX = 150f
    var playerY = 300f
    var playerVx = 0f
    var playerVy = 0f
    var playerState = PlayerPhysicsState.RUNNING
    var isFacingRight = true
    var health = 100f
    var maxHealth = 100f
    var ammo = 12
    var score = 0
    var coinsCollectedThisRun = 0
    var currentCombo = 0
    var comboExpiryTime = 0L
    val gravity = 0.8f
    val runAcceleration = 1.2f
    val maxRunSpeed = 8f
    val frictionX = 0.85f
    val jumpVelocity = -14f

    enum class PlayerPhysicsState { RUNNING, JUMPING, DOUBLE_JUMPING, SLIDING, WALL_SLIDING, DEAD }

    // Weapon configuration
    var selectedGun = GunType.PISTOL
    var activeSkin = SkinType.CARBON
    var lastShootTime = 0L
    var isReloading = false
    var reloadTimerMs = 0L

    // Upgrades modifiers
    var damageMultiplier = 1.0f
    var slowMoMaxLevel = 1 // Upgradable 1..5

    // Slow Motion Gauge (0f to 100f)
    var slowMoGauge = 100f
    var isSlowMoActive = false

    // Camera settings
    var cameraX = 0f
    var cameraY = 150f
    var screenShakeAmount = 0f

    // Play Mode
    var levelIndex = 1
    var levelLength = 5000f
    var isLevelComplete = false
    var currentEnvironment = EnvironmentType.CITY

    // Active components
    val platforms = mutableListOf<Platform>()
    val checkpoints = mutableListOf<Checkpoint>()
    val destructibleBarrels = mutableListOf<DestructibleBarrel>()
    val coins = mutableListOf<CoinItem>()
    val projectiles = mutableListOf<Projectile>()
    val enemies = mutableListOf<GameEnemy>()
    val particles = mutableListOf<GameParticle>()

    // Last checkpoint reached
    private var checkpointX = 150f
    private var checkpointY = 300f

    init {
        generateLevel(1, "STORY")
    }

    fun restartLevel(gameMode: String) {
        playerX = checkpointX
        playerY = checkpointY
        playerVx = 0f
        playerVy = 0f
        playerState = PlayerPhysicsState.RUNNING
        health = maxHealth
        ammo = selectedGun.maxAmmo
        isSlowMoActive = false
        isReloading = false
        projectiles.clear()
        particles.clear()
        isLevelComplete = false
        generateLevel(levelIndex, gameMode)
    }

    fun triggerRespawn(gameMode: String) {
        playerX = checkpointX
        playerY = checkpointY
        playerVx = 0f
        playerVy = 0f
        playerState = PlayerPhysicsState.RUNNING
        health = maxHealth
        ammo = selectedGun.maxAmmo
        isSlowMoActive = false
        isReloading = false
        projectiles.clear()
        particles.clear()
    }

    fun setWeaponAndSkin(gun: GunType, skin: SkinType, upgradeDmgLevel: Int, upgradeHealthLevel: Int, upgradeSlowMo: Int) {
        selectedGun = gun
        activeSkin = skin
        damageMultiplier = 1.0f + (upgradeDmgLevel - 1) * 0.25f
        maxHealth = 100f + (upgradeHealthLevel - 1) * 20f
        slowMoMaxLevel = upgradeSlowMo
        if (health > maxHealth) health = maxHealth
    }

    // Generate Levels based on Mode and Theme
    fun generateLevel(lvl: Int, mode: String) {
        levelIndex = lvl
        levelLength = if (mode == "SURVIVAL") 12000f else 4500f + (lvl * 1200f)
        
        // Environment Type logic
        currentEnvironment = when (mode) {
            "ZOMBIE" -> EnvironmentType.LAB
            "MULTIPLAYER" -> EnvironmentType.FACTORY
            "SURVIVAL" -> EnvironmentType.OUTPOST
            else -> {
                when ((lvl - 1) % 4) {
                    0 -> EnvironmentType.CITY
                    1 -> EnvironmentType.LAB
                    2 -> EnvironmentType.OUTPOST
                    else -> EnvironmentType.FACTORY
                }
            }
        }

        platforms.clear()
        checkpoints.clear()
        destructibleBarrels.clear()
        coins.clear()
        enemies.clear()

        // Core Ground - infinite but partitioned with pit holes
        var groundX = 0f
        while (groundX < levelLength) {
            // Pit holes in ground every 800 - 1400 px, unless boss map or survival
            val pitWidth = if (mode != "MULTIPLAYER" && lvl % 4 == 0 && groundX > levelLength - 1600f) 0f else {
                if (Random.nextFloat() < 0.25f && groundX > 500f && groundX < levelLength - 400f) {
                    160f + Random.nextFloat() * 100f
                } else 0f
            }

            if (pitWidth == 0f) {
                val secLen = 500f + Random.nextFloat() * 400f
                platforms.add(Platform(Rect(groundX, 480f, groundX + secLen, 650f)))
                groundX += secLen
            } else {
                // Add toxic pool inside the pit, or spikes!
                if (Random.nextBoolean()) {
                    platforms.add(Platform(Rect(groundX, 520f, groundX + pitWidth, 550f), isToxicPool = true))
                } else {
                    platforms.add(Platform(Rect(groundX, 500f, groundX + pitWidth, 530f), isSpike = true))
                }
                groundX += pitWidth
            }
        }

        // Add some beautiful flying neon platforms & assets
        var currentX = 300f
        while (currentX < levelLength - 400f) {
            val h = 260f + Random.nextFloat() * 120f
            val w = 180f + Random.nextFloat() * 150f
            platforms.add(Platform(Rect(currentX, h, currentX + w, h + 24f)))

            // Destructible neon yellow/orange explosive barrel
            if (Random.nextFloat() < 0.45f) {
                destructibleBarrels.add(DestructibleBarrel(currentX + (w / 2f), h - 25f))
            }

            // Glowing Cyber-Coins
            val coinCount = 3 + Random.nextInt(4)
            for (c in 0 until coinCount) {
                coins.add(CoinItem(currentX + (w / (coinCount + 1)) * (c + 1), h - 45f))
            }

            // Checkpoints in story mode
            if (mode == "STORY" && currentX > 1000f && checkpoints.size < 3 && currentX < levelLength - 1000f) {
                if (checkpoints.isEmpty() || currentX - checkpoints.last().x > 1200f) {
                    checkpoints.add(Checkpoint(currentX + (w / 2f), h - 30f))
                }
            }

            // Spawn enemies based on level and mode
            val enemyChoice = Random.nextFloat()
            val spawnY = h - 40f
            val enemyX = currentX + (w / 2f)
            
            if (mode == "ZOMBIE") {
                // Zombie mode only mutant runner speed demons
                enemies.add(GameEnemy(enemyX, spawnY, EnemyType.MUTANT, EnemyType.MUTANT.maxHealth, patrolLeft = currentX, patrolRight = currentX + w))
            } else if (mode == "MULTIPLAYER") {
                // Bots pretending as PvP rivals - Soldier structure
                enemies.add(GameEnemy(enemyX, spawnY, EnemyType.SOLDIER, EnemyType.SOLDIER.maxHealth + 20f, patrolLeft = currentX, patrolRight = currentX + w))
            } else {
                // Story / Survival mixing of types
                if (enemyChoice < 0.3f) {
                    enemies.add(GameEnemy(enemyX, spawnY - 60f, EnemyType.DRONE, EnemyType.DRONE.maxHealth, patrolLeft = currentX, patrolRight = currentX + w))
                } else if (enemyChoice < 0.6f) {
                    enemies.add(GameEnemy(enemyX, spawnY, EnemyType.SOLDIER, EnemyType.SOLDIER.maxHealth + (lvl * 5), patrolLeft = currentX, patrolRight = currentX + w))
                } else if (enemyChoice < 0.85f && lvl >= 2) {
                    enemies.add(GameEnemy(enemyX, spawnY, EnemyType.ROBOT, EnemyType.ROBOT.maxHealth + (lvl * 15), patrolLeft = currentX, patrolRight = currentX + w))
                } else if (lvl >= 3) {
                    enemies.add(GameEnemy(enemyX, spawnY, EnemyType.MUTANT, EnemyType.MUTANT.maxHealth + (lvl * 5), patrolLeft = currentX, patrolRight = currentX + w))
                }
            }

            currentX += w + 200f + Random.nextFloat() * 250f
        }

        // Spawn Boss at the end of factory levels or Level 4 Core
        if (mode == "STORY" && lvl % 4 == 0) {
            val bossX = levelLength - 650f
            val bossY = 250f
            enemies.add(GameEnemy(bossX, bossY, EnemyType.BOSS_MAINFRAME, EnemyType.BOSS_MAINFRAME.maxHealth + (lvl * 250f), isFacingRight = false))
            
            // Generate steady defensive floors around Boss
            platforms.add(Platform(Rect(bossX - 150f, 400f, bossX + 300f, 420f)))
            platforms.add(Platform(Rect(bossX - 250f, 260f, bossX - 50f, 280f)))
        }

        // Guarantee checkpoints
        checkpointX = 150f
        checkpointY = 300f
    }

    // --- Action Inputs ---

    fun jump() {
        if (playerState == PlayerPhysicsState.DEAD) return
        if (playerState == PlayerPhysicsState.RUNNING || playerState == PlayerPhysicsState.WALL_SLIDING) {
            playerVy = jumpVelocity
            playerState = PlayerPhysicsState.JUMPING
            SoundManager.playJump()
            spawnBurstParticles(playerX, playerY + 20f, Color(0xFF00FFCC), 8)
        } else if (playerState == PlayerPhysicsState.JUMPING) {
            playerVy = jumpVelocity * 0.9f
            playerState = PlayerPhysicsState.DOUBLE_JUMPING
            SoundManager.playJump()
            spawnBurstParticles(playerX, playerY + 20f, Color(0xFFBD00FF), 15)
        }
    }

    fun slide() {
        if (playerState == PlayerPhysicsState.DEAD) return
        if (playerState == PlayerPhysicsState.RUNNING) {
            playerState = PlayerPhysicsState.SLIDING
            playerVx = if (isFacingRight) maxRunSpeed * 1.5f else -maxRunSpeed * 1.5f
            SoundManager.playSlowMo(enter = false) // swift sliding sound
            spawnBurstParticles(playerX, playerY + 30f, activeSkin.primaryColor, 12, speedMultiplier = 1.5f)
        }
    }

    fun fireWeapon() {
        if (playerState == PlayerPhysicsState.DEAD) return
        if (isReloading) return
        
        val now = System.currentTimeMillis()
        val fireCooldown = if (isSlowMoActive) selectedGun.fireRateMs / 3 else selectedGun.fireRateMs
        if (now - lastShootTime < fireCooldown) return

        if (ammo <= 0) {
            triggerReload()
            return
        }

        ammo--
        lastShootTime = now
        SoundManager.playShot()

        // Muzzle Flash and camera kick
        screenShakeAmount = selectedGun.recoilForce * 1.8f
        
        // Recoil kick to player position
        val recoilDir = if (isFacingRight) -1f else 1f
        playerVx += recoilDir * selectedGun.recoilForce * 0.8f

        // Spawn flash particles
        val flashX = playerX + (if (isFacingRight) 35f else -35f)
        val flashY = playerY + 2f
        spawnBurstParticles(flashX, flashY, selectedGun.bulletColor, 6, speedMultiplier = 3.0f)

        // Projectile creation
        val bulletSpeed = if (selectedGun == GunType.SNIPER) 30f else 18f
        val scatter = if (selectedGun == GunType.SHOTGUN) 5 else 1

        if (selectedGun == GunType.SHOTGUN) {
            for (i in 0 until scatter) {
                val angleOffset = -0.2f + (i * 0.1f)
                val baseVx = if (isFacingRight) bulletSpeed else -bulletSpeed
                // apply angle
                val pVx = baseVx * cos(angleOffset)
                val pVy = bulletSpeed * sin(angleOffset)
                projectiles.add(
                    Projectile(
                        x = flashX,
                        y = flashY,
                        vx = pVx.toFloat(),
                        vy = pVy.toFloat(),
                        isPlayerOwned = true,
                        damage = selectedGun.damage * damageMultiplier,
                        size = 6f,
                        color = selectedGun.bulletColor
                    )
                )
            }
        } else {
            val baseVx = if (isFacingRight) bulletSpeed else -bulletSpeed
            val isRocket = selectedGun == GunType.ROCKET
            projectiles.add(
                Projectile(
                    x = flashX,
                    y = flashY,
                    vx = baseVx,
                    vy = 0f,
                    isPlayerOwned = true,
                    damage = selectedGun.damage * damageMultiplier,
                    size = if (isRocket) 12f else 8f,
                    color = selectedGun.bulletColor,
                    isRocket = isRocket
                )
            )
        }
    }

    fun triggerReload() {
        if (isReloading || ammo == selectedGun.maxAmmo) return
        isReloading = true
        reloadTimerMs = 0L
    }

    fun toggleSlowMotion() {
        if (playerState == PlayerPhysicsState.DEAD) return
        if (!isSlowMoActive) {
            if (slowMoGauge > 20f) {
                isSlowMoActive = true
                SoundManager.playSlowMo(enter = true)
            }
        } else {
            isSlowMoActive = false
            SoundManager.playSlowMo(enter = false)
        }
    }

    // --- Core Frame Update loop (Delta time physics) ---

    fun update(inputX: Float, screenWidth: Float) {
        val dtMultiplier = if (isSlowMoActive) 0.35f else 1.0f

        // 1. Slow Motion depletion & recovery logic
        if (isSlowMoActive) {
            slowMoGauge -= 0.6f * (6 - slowMoMaxLevel)
            if (slowMoGauge <= 0f) {
                slowMoGauge = 0f
                isSlowMoActive = false
                SoundManager.playSlowMo(enter = false)
            }
        } else {
            slowMoGauge += 0.25f
            if (slowMoGauge > 100f) slowMoGauge = 100f
        }

        // 2. Reload logic
        if (isReloading) {
            reloadTimerMs += (16 * dtMultiplier).toLong()
            if (reloadTimerMs >= 1200L) {
                ammo = selectedGun.maxAmmo
                isReloading = false
            }
        }

        // 3. Combo decay
        if (currentCombo > 0 && System.currentTimeMillis() > comboExpiryTime) {
            currentCombo = 0
        }

        if (playerState == PlayerPhysicsState.DEAD) {
            playerVy += gravity
            playerY += playerVy
            if (playerY > 700f) {
                // automatic respawn loop
            }
            updateParticles(dtMultiplier)
            return
        }

        // 4. Player horizontal acceleration from joystick or keyboards
        if (playerState != PlayerPhysicsState.SLIDING) {
            if (inputX != 0f) {
                playerVx += inputX * runAcceleration * dtMultiplier
                isFacingRight = inputX > 0f
                playerVx = playerVx.coerceIn(-maxRunSpeed, maxRunSpeed)
            } else {
                playerVx *= frictionX
            }
        } else {
            playerVx *= 0.96f // slowly friction out of slide
            if (playerVx.coerceIn(-1.5f, 1.5f) == playerVx) {
                playerState = PlayerPhysicsState.RUNNING
            }
        }

        // Gravitational force apply
        playerVy += gravity * dtMultiplier
        
        // Final projected position offsets
        val nextX = playerX + playerVx * dtMultiplier
        val nextY = playerY + playerVy * dtMultiplier

        // 5. Collision checking with Platforms
        var onGround = false
        var colX = nextX
        var colY = nextY

        // Boundaries check vertical pit hazard fall
        if (colY > 580f) {
            takeDamage(50f)
            if (playerState != PlayerPhysicsState.DEAD) {
                triggerRespawn("STORY")
            }
        }

        val playerHeight = if (playerState == PlayerPhysicsState.SLIDING) 25f else 55f
        val playerWidth = 30f
        val playerBounds = Rect(colX - playerWidth/2, colY - playerHeight/2, colX + playerWidth/2, colY + playerHeight/2)

        for (plat in platforms) {
            if (playerBounds.overlaps(plat.rect)) {
                // Hazard Pools
                if (plat.isToxicPool) {
                    takeDamage(1f * dtMultiplier)
                    continue
                }
                if (plat.isSpike) {
                    takeDamage(20f)
                    playerVy = -8f // Bounce off spike
                    continue
                }

                // Normal platform solid collide resolving code
                val overlapLeft = playerBounds.right - plat.rect.left
                val overlapRight = plat.rect.right - playerBounds.left
                val overlapTop = playerBounds.bottom - plat.rect.top
                val overlapBottom = plat.rect.bottom - playerBounds.top

                val minOverlap = minOf(overlapLeft, overlapRight, overlapTop, overlapBottom)

                when (minOverlap) {
                    overlapTop -> {
                        // Land on platform top
                        colY = plat.rect.top - playerHeight / 2
                        playerVy = 0f
                        onGround = true
                        if (playerState == PlayerPhysicsState.JUMPING || playerState == PlayerPhysicsState.DOUBLE_JUMPING || playerState == PlayerPhysicsState.WALL_SLIDING) {
                            playerState = PlayerPhysicsState.RUNNING
                        }
                    }
                    overlapBottom -> {
                        colY = plat.rect.bottom + playerHeight / 2
                        playerVy = 0.5f
                    }
                    overlapLeft -> {
                        colX = plat.rect.left - playerWidth / 2
                        playerVx = 0f
                        // wall jumping support trigger
                        if (!onGround && playerVy > 0f) {
                            playerState = PlayerPhysicsState.WALL_SLIDING
                            playerVy = 1.2f // slow slide down wall
                        }
                    }
                    overlapRight -> {
                        colX = plat.rect.right + playerWidth / 2
                        playerVx = 0f
                        if (!onGround && playerVy > 0f) {
                            playerState = PlayerPhysicsState.WALL_SLIDING
                            playerVy = 1.2f
                        }
                    }
                }
            }
        }

        playerX = colX.coerceIn(50f, levelLength - 50f)
        playerY = colY

        // Complete level boundary
        if (playerX >= levelLength - 100f) {
            isLevelComplete = true
        }

        // 6. Checkpoints Activation Check
        for (cp in checkpoints) {
            if (!cp.active && Math.abs(playerX - cp.x) < 40f && Math.abs(playerY - cp.y) < 100f) {
                checkpointX = cp.x
                checkpointY = cp.y
                val index = checkpoints.indexOf(cp)
                checkpoints[index] = cp.copy(active = true)
                SoundManager.playCoin()
                spawnBurstParticles(cp.x, cp.y, Color(0xFF00FFCC), 18)
            }
        }

        // 7. Coin Collection Checking
        for (i in coins.indices) {
            val c = coins[i]
            if (!c.collected && Math.abs(playerX - c.x) < 30f && Math.abs(playerY - c.y) < 35f) {
                coins[i] = c.copy(collected = true)
                coinsCollectedThisRun += 1
                score += 15
                SoundManager.playCoin()
                spawnBurstParticles(c.x, c.y, Color(0xFFFFD700), 6)
            }
        }

        // 8. Destructible Barrels logic (Check Bullet collisions)
        updateProjectilesAndProjectCollision(dtMultiplier)

        // 9. Update Active AI enemies
        updateEnemies(dtMultiplier)

        // 10. Dust and visual particle decay logic
        updateParticles(dtMultiplier)

        // 11. Camera Interpolation Follow with Screen Shaking decay
        val targetCamX = playerX - (screenWidth / 2f)
        cameraX += (targetCamX - cameraX) * 0.12f
        cameraX = cameraX.coerceIn(0f, levelLength - screenWidth)

        // Decelerate Camera shake
        if (screenShakeAmount > 0.1f) {
            screenShakeAmount *= 0.88f
        } else {
            screenShakeAmount = 0f
        }
    }

    private fun takeDamage(amount: Float) {
        if (playerState == PlayerPhysicsState.DEAD) return
        health -= amount
        screenShakeAmount = 14f
        spawnBurstParticles(playerX, playerY, Color.Red, 10, speedMultiplier = 1.5f)
        if (health <= 0f) {
            health = 0f
            playerState = PlayerPhysicsState.DEAD
            playerVy = -8f
            SoundManager.playExplosion()
        }
    }

    private fun updateProjectilesAndProjectCollision(dt: Float) {
        val projIterator = projectiles.iterator()
        while (projIterator.hasNext()) {
            val p = projIterator.next()
            p.x += p.vx * dt
            p.y += p.vy * dt

            var removeProj = false

            // Spikes or wall collisions
            for (plat in platforms) {
                if (plat.rect.contains(Offset(p.x, p.y)) && !plat.isToxicPool) {
                    removeProj = true
                    if (p.isRocket) {
                        explodeRocket(p.x, p.y)
                    } else {
                        spawnBurstParticles(p.x, p.y, p.color, 4, speedMultiplier = 0.5f)
                    }
                    break
                }
            }

            // Destructible Barrels bullet collision
            if (!removeProj) {
                val bIterator = destructibleBarrels.iterator()
                while (bIterator.hasNext()) {
                    val b = bIterator.next()
                    val bRect = Rect(b.x - 18f, b.y - 25f, b.x + 18f, b.y + 25f)
                    if (bRect.contains(Offset(p.x, p.y))) {
                        removeProj = true
                        val index = destructibleBarrels.indexOf(b)
                        val newHealth = b.health - p.damage
                        if (newHealth <= 0f) {
                            destructibleBarrels.removeAt(index)
                            explodeRocket(b.x, b.y) // custom chain reaction explosion!
                        } else {
                            destructibleBarrels[index] = b.copy(health = newHealth)
                            spawnBurstParticles(p.x, p.y, Color(0xFFFFCC00), 5)
                        }
                        break
                    }
                }
            }

            // Out of boundary detection
            if (p.x < cameraX - 100f || p.x > cameraX + levelLength || p.y < -100f || p.y > 600f) {
                removeProj = true
            }

            // Collide testing with player (for enemy shots)
            if (!removeProj && !p.isPlayerOwned) {
                val pRect = Rect(playerX - 15f, playerY - 25f, playerX + 15f, playerY + 25f)
                if (pRect.contains(Offset(p.x, p.y))) {
                    removeProj = true
                    takeDamage(p.damage)
                }
            }

            // Collide testing with enemies (for player shots)
            if (!removeProj && p.isPlayerOwned) {
                val eIterator = enemies.iterator()
                while (eIterator.hasNext()) {
                    val e = eIterator.next()
                    val eRect = Rect(e.x - 24f, e.y - 30f, e.x + 24f, e.y + 30f)
                    if (eRect.contains(Offset(p.x, p.y))) {
                        removeProj = true
                        if (p.isRocket) {
                            explodeRocket(p.x, p.y)
                        } else {
                            damageEnemy(e, p.damage)
                        }
                        break
                    }
                }
            }

            if (removeProj) {
                projIterator.remove()
            }
        }
    }

    private fun damageEnemy(enemy: GameEnemy, dmg: Float) {
        val index = enemies.indexOf(enemy)
        if (index == -1) return
        enemy.health -= dmg
        spawnBurstParticles(enemy.x, enemy.y, Color(0xFFBD00FF), 6, speedMultiplier = 1.4f)
        
        if (enemy.health <= 0f) {
            // Killed enemy!
            enemies.removeAt(index)
            score += enemy.type.pointValue
            coinsCollectedThisRun += Random.nextInt(3, 8)
            SoundManager.playExplosion()
            spawnBurstParticles(enemy.x, enemy.y, Color(0xFFFF003C), 25, speedMultiplier = 2.0f)
            
            // Increment Kill combo!
            currentCombo++
            comboExpiryTime = System.currentTimeMillis() + 4000L // 4 second combo longevity
        }
    }

    private fun explodeRocket(x: Float, y: Float) {
        SoundManager.playExplosion()
        screenShakeAmount = 20f
        spawnBurstParticles(x, y, Color(0xFFFF5500), 30, speedMultiplier = 2.5f)
        spawnBurstParticles(x, y, Color(0xFFFFCC00), 15, speedMultiplier = 1.5f)

        // Radial explosion damage checks
        val explodeRadius = 130f
        
        // Damage player if in range
        val distPlayer = Math.hypot((playerX - x).toDouble(), (playerY - y).toDouble()).toFloat()
        if (distPlayer < explodeRadius) {
            val dmgScale = (1f - (distPlayer / explodeRadius))
            takeDamage(40f * dmgScale)
        }

        // Damage enemies in range
        val eIterator = enemies.iterator()
        while (eIterator.hasNext()) {
            val e = eIterator.next()
            val dist = Math.hypot((e.x - x).toDouble(), (e.y - y).toDouble()).toFloat()
            if (dist < explodeRadius) {
                val dmgScale = (1f - (dist / explodeRadius))
                e.health -= 120f * dmgScale
                spawnBurstParticles(e.x, e.y, Color(0xFFBD00FF), 12)
                if (e.health <= 0f) {
                    eIterator.remove()
                    score += e.type.pointValue
                    coinsCollectedThisRun += Random.nextInt(4, 9)
                    currentCombo++
                    comboExpiryTime = System.currentTimeMillis() + 4000L
                }
            }
        }
    }

    private fun updateEnemies(dt: Float) {
        val eIterator = enemies.iterator()
        while (eIterator.hasNext()) {
            val e = eIterator.next()

            // Calculate distance to player for tracking
            val dx = playerX - e.x
            val dy = playerY - e.y
            val dist = Math.hypot(dx.toDouble(), dy.toDouble()).toFloat()

            // Shoot action
            if (e.shootCooldownMs > 0) {
                e.shootCooldownMs = (e.shootCooldownMs - (16 * dt).toLong()).coerceAtLeast(0L)
            }

            // Enemy AI State Behaviors
            when (e.type) {
                EnemyType.DRONE -> {
                    // Hover and bob slightly, track player offset
                    val hoverTargetY = if (playerState == PlayerPhysicsState.DEAD) 200f else playerY - 80f
                    e.y += (hoverTargetY - e.y) * 0.05f * dt
                    
                    val moveDirection = if (dx > 0) 1f else -1f
                    e.x += moveDirection * e.type.speed * dt
                    e.isFacingRight = dx > 0

                    if (dist < 450f && e.shootCooldownMs == 0L && playerState != PlayerPhysicsState.DEAD) {
                        e.shootCooldownMs = 1800L
                        // Fire a slow electric ion ball
                        projectiles.add(
                            Projectile(
                                x = e.x,
                                y = e.y,
                                vx = if (e.isFacingRight) 6f else -6f,
                                vy = 0f,
                                isPlayerOwned = false,
                                damage = e.type.damage,
                                size = 8f,
                                color = Color(0xFF39FF14) // Glowing Neon Acid laser
                            )
                        )
                    }
                }
                EnemyType.SOLDIER -> {
                    // Patrol horizontally or alert chase player
                    if (dist < 320f && playerState != PlayerPhysicsState.DEAD) {
                        e.isFacingRight = dx > 0
                        val targetSpeed = if (dx > 0) e.type.speed else -e.type.speed
                        e.vx += (targetSpeed - e.vx) * 0.1f * dt
                        
                        if (e.shootCooldownMs == 0L) {
                            e.shootCooldownMs = 1200L
                            projectiles.add(
                                Projectile(
                                    x = e.x + (if (e.isFacingRight) 25f else -25f),
                                    y = e.y + 4f,
                                    vx = if (e.isFacingRight) 10f else -10f,
                                    vy = 0f,
                                    isPlayerOwned = false,
                                    damage = e.type.damage,
                                    size = 6f,
                                    color = Color(0xFFFF4500)
                                )
                            )
                        }
                    } else {
                        // Regular patrol
                        if (e.vx == 0f) e.vx = e.type.speed
                        if (e.isFacingRight && e.x > e.patrolRight) {
                            e.isFacingRight = false
                            e.vx = -e.type.speed
                        } else if (!e.isFacingRight && e.x < e.patrolLeft) {
                            e.isFacingRight = true
                            e.vx = e.type.speed
                        }
                    }
                    e.x += e.vx * dt
                }
                EnemyType.ROBOT -> {
                    // Heavily armored slow walkers firing homing rockets
                    if (dist < 400f && playerState != PlayerPhysicsState.DEAD) {
                        e.isFacingRight = dx > 0
                        if (e.shootCooldownMs == 0L) {
                            e.shootCooldownMs = 2800L
                            projectiles.add(
                                Projectile(
                                    x = e.x + (if (e.isFacingRight) 30f else -30f),
                                    y = e.y - 10f,
                                    vx = if (e.isFacingRight) 5f else -5f,
                                    vy = 0f,
                                    isPlayerOwned = false,
                                    damage = e.type.damage,
                                    size = 10f,
                                    color = Color(0xFFFF00FF),
                                    isRocket = true
                                )
                            )
                        }
                    } else {
                        // Standard slow patrol
                        if (e.vx == 0f) e.vx = e.type.speed
                        if (e.isFacingRight && e.x > e.patrolRight) {
                            e.isFacingRight = false
                            e.vx = -e.type.speed
                        } else if (!e.isFacingRight && e.x < e.patrolLeft) {
                            e.isFacingRight = true
                            e.vx = e.type.speed
                        }
                    }
                    e.x += e.vx * dt
                }
                EnemyType.MUTANT -> {
                    // High-speed runner. Leaps if close!
                    e.isFacingRight = dx > 0
                    if (dist < 280f && playerState != PlayerPhysicsState.DEAD) {
                        // Charge the player!
                        val chargeDir = if (dx > 0) 1f else -1f
                        e.vx = chargeDir * e.type.speed * 1.3f
                        
                        // Leap logic
                        if (dist < 180f && e.leapTimerMs == 0L && Math.abs(dy) < 60f) {
                            e.vy = -7f
                            e.leapTimerMs = 2500L // 2.5s leap cooldown
                        }
                    } else {
                        // Patrol
                        if (e.vx == 0f) e.vx = e.type.speed
                        if (e.isFacingRight && e.x > e.patrolRight) {
                            e.isFacingRight = false
                            e.vx = -e.type.speed
                        } else if (!e.isFacingRight && e.x < e.patrolLeft) {
                            e.isFacingRight = true
                            e.vx = e.type.speed
                        }
                    }

                    // Apply leap physics gravity
                    e.vy += 0.4f * dt
                    e.y += e.vy * dt
                    e.x += e.vx * dt

                    // Land on standard height check
                    if (e.y > 440f) {
                        e.y = 440f
                        e.vy = 0f
                    }

                    if (e.leapTimerMs > 0L) {
                        e.leapTimerMs = (e.leapTimerMs - (16 * dt).toLong()).coerceAtLeast(0L)
                    }

                    // Melee damage check with player
                    if (dist < 32f && playerState != PlayerPhysicsState.DEAD) {
                        takeDamage(e.type.damage * dt)
                        e.vx = if (dx > 0) -4f else 4f // rebound somewhat
                    }
                }
                EnemyType.BOSS_MAINFRAME -> {
                    // Massive static mainframe. Spews rapid lasers, vertical spikes, handles shields.
                    if (playerState != PlayerPhysicsState.DEAD) {
                        if (e.shootCooldownMs == 0L) {
                            e.shootCooldownMs = 1400L
                            
                            // Multi-laser barrage! 3 shots at varying offsets
                            val listAngles = arrayOf(-0.3f, 0f, 0.3f)
                            for (angle in listAngles) {
                                projectiles.add(
                                    Projectile(
                                        x = e.x - 40f,
                                        y = e.y + (Random.nextFloat() * 60f - 30f),
                                        vx = -8f * cos(angle),
                                        vy = 8f * sin(angle),
                                        isPlayerOwned = false,
                                        damage = e.type.damage * 0.4f,
                                        size = 9f,
                                        color = Color(0xFFBD00FF)
                                    )
                                )
                            }
                            
                            // Sometimes spawn aggressive defense drones
                            if (Random.nextFloat() < 0.45f && enemies.size < 4) {
                                enemies.add(
                                    GameEnemy(
                                        x = e.x - 120f,
                                        y = e.y - 100f,
                                        type = EnemyType.DRONE,
                                        health = EnemyType.DRONE.maxHealth,
                                        patrolLeft = e.x - 300f,
                                        patrolRight = e.x
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    private fun spawnBurstParticles(
        x: Float,
        y: Float,
        color: Color,
        count: Int,
        speedMultiplier: Float = 1.0f
    ) {
        for (i in 0 until count) {
            val angle = Random.nextFloat() * 2 * Math.PI
            val velocity = (2f + Random.nextFloat() * 5f) * speedMultiplier
            particles.add(
                GameParticle(
                    x = x,
                    y = y,
                    vx = (cos(angle) * velocity).toFloat(),
                    vy = (sin(angle) * velocity).toFloat(),
                    color = color,
                    size = 3f.dpToPx() + Random.nextFloat() * 5f.dpToPx(),
                    life = 1.0f,
                    decay = 0.03f + Random.nextFloat() * 0.04f
                )
            )
        }
    }

    private fun Float.dpToPx() = this * 2.5f

    private fun updateParticles(dt: Float) {
        val pIterator = particles.iterator()
        while (pIterator.hasNext()) {
            val p = pIterator.next()
            p.x += p.vx * dt
            p.y += p.vy * dt
            p.life -= p.decay * dt
            if (p.life <= 0f) {
                pIterator.remove()
            }
        }
    }
}
