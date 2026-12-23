package com.example.game

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

enum class ObstacleKind {
    BUS,            // Tall climbable city bus (often with a ramp ahead!)
    TRAIN,          // Stationary long express train (climbable roof)
    MOVING_TRAIN,   // Oncoming moving express train (climbable roof!)
    CAR,            // Medium street car / taxi (jumpable or roof runnable)
    RAMP,           // Sloped ramp leading smoothly onto roof height
    LOW_BARRIER,    // Jump over!
    HIGH_BARRIER,   // Slide under!
    MOVING_HAZARD,  // Oscillating laser barricade moving between lanes!
    DANGER_CONE,    // Electrified glowing hazard barrier (jump or dodge)
    SECRET_BRIDGE   // Elevated golden secret sky bridge with double coins!
}

class WorldObstacle(
    val kind: ObstacleKind,
    var lane: Int,            // -1, 0, +1
    var x: Float,             // world X center
    var z: Float,             // world Z center
    val width: Float,
    val height: Float,        // top Y of solid object (for HIGH_BARRIER, bottom clearance is stored separately)
    val length: Float,
    val clearanceY: Float = 0f,
    val extraSpeed: Float = 0f,
    val colorR: Float = 1f,
    val colorG: Float = 1f,
    val colorB: Float = 1f,
    var passed: Boolean = false,
    var smashed: Boolean = false,
    var movePhase: Float = 0f,
    val moveAmp: Float = 0f,
    val moveSpeed: Float = 0f,
    val baseX: Float = x
) {
    val canStandOnTop: Boolean
        get() = kind == ObstacleKind.BUS ||
            kind == ObstacleKind.TRAIN ||
            kind == ObstacleKind.MOVING_TRAIN ||
            kind == ObstacleKind.CAR ||
            kind == ObstacleKind.SECRET_BRIDGE
}

class WorldCoin(
    var x: Float,
    var y: Float,
    var z: Float,
    var collected: Boolean = false,
    val isSecretBonus: Boolean = false,
    val phase: Float = Random.nextFloat() * 6.28f
)

class WorldPowerUp(
    val type: PowerUpType,
    var x: Float,
    var y: Float,
    var z: Float,
    var collected: Boolean = false,
    val phase: Float = Random.nextFloat() * 6.28f
)

class WorldParticle(
    var x: Float,
    var y: Float,
    var z: Float,
    var vx: Float,
    var vy: Float,
    var vz: Float,
    var life: Float,
    val maxLife: Float,
    val size: Float,
    val r: Float,
    val g: Float,
    val b: Float
)

interface GameEngineListener {
    fun onHudUpdate(snapshot: HudSnapshot)
    fun onGameOver(summary: RunSummary)
    fun onCoinSound()
    fun onJumpSound()
    fun onSlideSound()
    fun onLaneSwitchSound()
    fun onPowerUpSound()
    fun onShieldBreakSound()
    fun onCrashSound()
    fun onSpeedIntensityChanged(intensity: Float)
}

class GameWorldEngine(
    private val listener: GameEngineListener
) {
    companion object {
        const val LANE_WIDTH = 2.6f
        const val PLAYER_HALF_W = 0.42f
        const val PLAYER_HEIGHT = 1.75f
        const val PLAYER_SLIDE_HEIGHT = 0.78f
        const val BASE_SPEED = 20f
        const val MAX_SPEED = 45f
        const val GRAVITY = 42f
        const val JUMP_VEL = 15.2f
        const val SUPER_JUMP_VEL = 21.8f
        const val JETPACK_ALTITUDE = 5.8f
        const val ROOF_BUS_HEIGHT = 2.95f
        const val ROOF_TRAIN_HEIGHT = 3.15f
        const val ROOF_CAR_HEIGHT = 1.55f
        const val SECRET_BRIDGE_Y = 3.45f

        fun laneToX(lane: Int): Float = lane * LANE_WIDTH
    }

    @Volatile
    var phase: GamePhase = GamePhase.MENU

    @Volatile
    var activeCharacter: RunnerCharacter = CharacterCatalog.all.first()

    @Volatile
    var powerUpLevels: Map<String, Int> = PowerUpType.entries.associate { it.id to 1 }

    @Volatile
    var bestScore: Int = 0

    // Player kinematics
    var playerLane: Int = 0
    var playerX: Float = 0f
    var playerY: Float = 0f
    var playerVy: Float = 0f
    var supportY: Float = 0f
    var isGrounded: Boolean = true
    var isSliding: Boolean = false
    var slideTimer: Float = 0f
    var jumpBufferTimer: Float = 0f
    var coyoteTimer: Float = 0f
    var bankAngleDeg: Float = 0f
    var runAnimTime: Float = 0f
    var globalTime: Float = 0f
    var crashShakeTimer: Float = 0f
    var invulnFlashTimer: Float = 0f

    // Speed & progression
    var currentSpeed: Float = BASE_SPEED
    var distanceMetersFloat: Float = 0f
    var rawScoreFloat: Float = 0f
    var trackScrollOffset: Float = 0f
    var runCoins: Int = 0
    var obstaclesDodged: Int = 0
    var powerUpsUsed: Int = 0
    var consecutiveJumps: Int = 0
    var maxConsecutiveJumps: Int = 0
    var roofMetersFloat: Float = 0f
    var onRoofNow: Boolean = false
    var inSecretZone: Boolean = false

    // Banner / toast notification inside HUD
    private var bannerText: String? = null
    private var bannerTimer: Float = 0f
    private var bannerPositive: Boolean = true
    private var elapsedRunTime: Float = 0f
    private var nextRushDistance: Float = 280f
    private var nextSecretDistance: Float = 175f
    private var hudEmitAccum: Float = 0f
    private var lastSegmentZ: Float = -24f

    // Active power-ups map (remaining seconds)
    private val activePowerTimers = mutableMapOf<PowerUpType, Float>()
    private val activePowerMax = mutableMapOf<PowerUpType, Float>()

    // World entities (accessed on GL thread only)
    val obstacles = ArrayList<WorldObstacle>(64)
    val coins = ArrayList<WorldCoin>(160)
    val powerUps = ArrayList<WorldPowerUp>(12)
    val particles = ArrayList<WorldParticle>(120)

    private var savedRunSummarySent = false

    init {
        resetSceneForMenu()
    }

    fun resetSceneForMenu() {
        obstacles.clear()
        coins.clear()
        powerUps.clear()
        particles.clear()
        activePowerTimers.clear()
        activePowerMax.clear()
        playerLane = 0
        playerX = 0f
        playerY = 0f
        playerVy = 0f
        supportY = 0f
        isGrounded = true
        isSliding = false
        slideTimer = 0f
        bankAngleDeg = 0f
        currentSpeed = 10f
        distanceMetersFloat = 0f
        rawScoreFloat = 0f
        trackScrollOffset = 0f
        runCoins = 0
        obstaclesDodged = 0
        powerUpsUsed = 0
        consecutiveJumps = 0
        maxConsecutiveJumps = 0
        roofMetersFloat = 0f
        onRoofNow = false
        inSecretZone = false
        bannerText = null
        bannerTimer = 0f
        elapsedRunTime = 0f
        crashShakeTimer = 0f
        invulnFlashTimer = 0f
        savedRunSummarySent = false

        // Populate lively showcase backdrop
        obstacles.add(
            WorldObstacle(
                kind = ObstacleKind.TRAIN,
                lane = -1, x = laneToX(-1), z = -22f,
                width = 2.0f, height = ROOF_TRAIN_HEIGHT, length = 14f,
                colorR = 0.22f, colorG = 0.44f, colorB = 0.90f
            )
        )
        obstacles.add(
            WorldObstacle(
                kind = ObstacleKind.BUS,
                lane = 1, x = laneToX(1), z = -32f,
                width = 1.95f, height = ROOF_BUS_HEIGHT, length = 10f,
                colorR = 0.0f, colorG = 0.80f, colorB = 0.72f
            )
        )
        spawnCoinLine(0, -10f, 1.0f, 6, 2.2f, false)
        listener.onSpeedIntensityChanged(0f)
    }

    fun startNewRun() {
        obstacles.clear()
        coins.clear()
        powerUps.clear()
        particles.clear()
        activePowerTimers.clear()
        activePowerMax.clear()

        phase = GamePhase.PLAYING
        playerLane = 0
        playerX = 0f
        playerY = 0f
        playerVy = 0f
        supportY = 0f
        isGrounded = true
        isSliding = false
        slideTimer = 0f
        jumpBufferTimer = 0f
        coyoteTimer = 0f
        bankAngleDeg = 0f
        currentSpeed = BASE_SPEED
        distanceMetersFloat = 0f
        rawScoreFloat = 0f
        runCoins = 0
        obstaclesDodged = 0
        powerUpsUsed = 0
        consecutiveJumps = 0
        maxConsecutiveJumps = 0
        roofMetersFloat = 0f
        onRoofNow = false
        inSecretZone = false
        bannerText = null
        bannerTimer = 0f
        elapsedRunTime = 0f
        crashShakeTimer = 0f
        invulnFlashTimer = 0f
        nextRushDistance = 260f
        nextSecretDistance = 155f
        lastSegmentZ = -28f
        savedRunSummarySent = false

        // Friendly opening coin trail & gentle starter segments
        spawnCoinLine(0, -12f, 1.0f, 5, 2.1f, false)
        for (i in 0 until 6) {
            spawnNextSegment()
        }
        emitHud()
        listener.onSpeedIntensityChanged(0.1f)
    }

    fun handleSwipe(action: SwipeAction) {
        if (phase != GamePhase.PLAYING) return
        when (action) {
            SwipeAction.LEFT -> {
                if (playerLane > -1) {
                    playerLane--
                    bankAngleDeg = -18f
                    listener.onLaneSwitchSound()
                }
            }
            SwipeAction.RIGHT -> {
                if (playerLane < 1) {
                    playerLane++
                    bankAngleDeg = 18f
                    listener.onLaneSwitchSound()
                }
            }
            SwipeAction.UP -> {
                jumpBufferTimer = 0.16f
                if (isSliding) {
                    isSliding = false
                    slideTimer = 0f
                }
            }
            SwipeAction.DOWN -> {
                if (hasPower(PowerUpType.JETPACK)) return
                if (!isGrounded) {
                    // Fast-fall slam straight to ground/roof!
                    playerVy = -29f
                    isSliding = true
                    slideTimer = 0.62f
                    listener.onSlideSound()
                    spawnBurst(playerX, playerY + 0.5f, 0f, 7, 0.0f, 0.90f, 0.85f)
                } else {
                    isSliding = true
                    slideTimer = 0.68f
                    listener.onSlideSound()
                    spawnBurst(playerX, playerY + 0.18f, 0.2f, 5, 0.85f, 0.85f, 0.92f)
                }
            }
        }
    }

    fun hasPower(type: PowerUpType): Boolean = (activePowerTimers[type] ?: 0f) > 0f

    fun powerFraction(type: PowerUpType): Float {
        val rem = activePowerTimers[type] ?: 0f
        val max = activePowerMax[type] ?: 1f
        return if (max <= 0f) 0f else (rem / max).coerceIn(0f, 1f)
    }

    fun update(rawDt: Float) {
        val dt = rawDt.coerceIn(0f, 0.05f)
        globalTime += dt

        if (phase == GamePhase.PAUSED) return

        if (phase == GamePhase.MENU) {
            trackScrollOffset += dt * 0.45f
            runAnimTime += dt * 1.6f
            // Gentle rotation of showcase coins
            return
        }

        if (phase == GamePhase.GAME_OVER) {
            crashShakeTimer = (crashShakeTimer - dt).coerceAtLeast(0f)
            updateParticles(dt)
            return
        }

        // PLAYING simulation
        elapsedRunTime += dt
        crashShakeTimer = (crashShakeTimer - dt).coerceAtLeast(0f)
        invulnFlashTimer = (invulnFlashTimer - dt).coerceAtLeast(0f)
        if (bannerTimer > 0f) {
            bannerTimer -= dt
            if (bannerTimer <= 0f) bannerText = null
        }

        // Tick power-up timers
        val it = activePowerTimers.iterator()
        while (it.hasNext()) {
            val e = it.next()
            val next = e.value - dt
            if (next <= 0f) it.remove() else e.setValue(next)
        }

        val speedBurstActive = hasPower(PowerUpType.SPEED_BURST)
        val jetpackActive = hasPower(PowerUpType.JETPACK)
        val magnetActive = hasPower(PowerUpType.MAGNET)
        val sneakersActive = hasPower(PowerUpType.SNEAKERS)

        // Progressive speed ramp
        val targetBaseSpeed = (BASE_SPEED + distanceMetersFloat * 0.017f).coerceAtMost(MAX_SPEED)
        val speedBoost = if (speedBurstActive) 13.5f else if (jetpackActive) 6.5f else 0f
        val desiredSpeed = targetBaseSpeed + speedBoost
        currentSpeed += (desiredSpeed - currentSpeed) * (dt * 3.5f).coerceAtMost(1f)

        val speedNorm = ((currentSpeed - BASE_SPEED) / (MAX_SPEED + 8f - BASE_SPEED)).coerceIn(0f, 1f)
        listener.onSpeedIntensityChanged(speedNorm)

        val dz = currentSpeed * dt
        distanceMetersFloat += dz * 0.85f
        val mult = (if (speedBurstActive) 2 else 1) * (if (inSecretZone) 2 else 1)
        rawScoreFloat += dz * 0.85f * mult
        trackScrollOffset += dz * 0.145f
        runAnimTime += dt * (currentSpeed * 0.48f)

        // Smooth lane X interpolation & banking
        val targetX = laneToX(playerLane)
        val diffX = targetX - playerX
        playerX += diffX * (dt * 15f).coerceAtMost(1f)
        val targetBank = (-diffX * 7.5f).coerceIn(-22f, 22f)
        bankAngleDeg += (targetBank - bankAngleDeg) * (dt * 12f).coerceAtMost(1f)

        // Move world obstacles, coins, powerups
        updateObstacles(dt, dz)
        updateCoinsAndPowerUps(dt, dz, magnetActive)
        updateParticles(dt)

        // Emit jetpack / speedburst / sneaker trail particles
        if (jetpackActive && Random.nextFloat() < 0.85f) {
            particles.add(
                WorldParticle(
                    x = playerX + (Random.nextFloat() - 0.5f) * 0.4f,
                    y = playerY + 0.55f,
                    z = 0.35f,
                    vx = (Random.nextFloat() - 0.5f) * 1.4f,
                    vy = -4.5f - Random.nextFloat() * 3f,
                    vz = currentSpeed * 0.35f,
                    life = 0.28f, maxLife = 0.28f,
                    size = 0.26f + Random.nextFloat() * 0.16f,
                    r = 1f, g = 0.45f + Random.nextFloat() * 0.4f, b = 0.1f
                )
            )
        } else if (speedBurstActive && Random.nextFloat() < 0.7f) {
            particles.add(
                WorldParticle(
                    x = playerX + (Random.nextFloat() - 0.5f) * 0.9f,
                    y = playerY + 0.4f + Random.nextFloat() * 1.3f,
                    z = 0.2f,
                    vx = (Random.nextFloat() - 0.5f) * 1.5f,
                    vy = (Random.nextFloat() - 0.5f) * 1.5f,
                    vz = currentSpeed * 0.55f,
                    life = 0.22f, maxLife = 0.22f,
                    size = 0.14f,
                    r = 1f, g = 0.86f, b = 0.2f
                )
            )
        }

        // Slide timer
        if (isSliding) {
            slideTimer -= dt
            if (slideTimer <= 0f) {
                isSliding = false
                slideTimer = 0f
            }
        }

        // Vertical physics & roof support detection
        supportY = computeSupportHeight()
        onRoofNow = supportY > 0.5f && abs(playerY - supportY) < 0.45f && !jetpackActive
        if (onRoofNow) {
            roofMetersFloat += dz * 0.85f
        }

        inSecretZone = obstacles.any {
            it.kind == ObstacleKind.SECRET_BRIDGE &&
                abs(it.z) < it.length * 0.52f &&
                playerY >= it.height - 0.8f
        }

        if (jetpackActive) {
            playerY += (JETPACK_ALTITUDE - playerY) * (dt * 6.5f).coerceAtMost(1f)
            playerVy = 0f
            isGrounded = false
            isSliding = false
        } else {
            if (isGrounded) coyoteTimer = 0.10f else coyoteTimer = (coyoteTimer - dt).coerceAtLeast(0f)
            if (jumpBufferTimer > 0f) jumpBufferTimer -= dt

            if (jumpBufferTimer > 0f && coyoteTimer > 0f) {
                playerVy = if (sneakersActive) SUPER_JUMP_VEL else JUMP_VEL
                isGrounded = false
                coyoteTimer = 0f
                jumpBufferTimer = 0f
                isSliding = false
                consecutiveJumps++
                if (consecutiveJumps > maxConsecutiveJumps) {
                    maxConsecutiveJumps = consecutiveJumps
                }
                listener.onJumpSound()
                spawnBurst(playerX, playerY + 0.1f, 0f, 6, if (sneakersActive) 0.65f else 0.9f, 0.95f, 0.4f)
            }

            if (isGrounded && playerY <= supportY + 0.2f) {
                playerY += (supportY - playerY) * (dt * 24f).coerceAtMost(1f)
                if (playerY < supportY - 0.35f) {
                    isGrounded = false
                }
                if (supportY < playerY - 0.65f) {
                    isGrounded = false
                    playerVy = -1.5f
                }
            } else {
                playerVy -= GRAVITY * dt
                playerY += playerVy * dt
                if (playerY <= supportY) {
                    playerY = supportY
                    if (playerVy < -8f) {
                        spawnBurst(playerX, playerY + 0.08f, 0f, 5, 0.85f, 0.88f, 0.95f)
                    }
                    playerVy = 0f
                    isGrounded = true
                }
            }
        }

        // Check obstacle collisions
        if (!jetpackActive) {
            checkCollisions(speedBurstActive)
        }

        // Spawn ahead segments seamlessly
        lastSegmentZ += dz
        while (lastSegmentZ > -108f) {
            spawnNextSegment()
        }

        // Unexpected challenge & secret path banners
        if (distanceMetersFloat >= nextRushDistance) {
            nextRushDistance += 300f + Random.nextFloat() * 110f
            showBanner("چالش سرعت!", true, 2.3f)
            spawnRushWaveSegment()
        } else if (distanceMetersFloat >= nextSecretDistance) {
            nextSecretDistance += 210f + Random.nextFloat() * 90f
            spawnSecretBridgeSegment()
        }

        hudEmitAccum += dt
        if (hudEmitAccum >= 0.06f) {
            hudEmitAccum = 0f
            emitHud()
        }
    }

    private fun computeSupportHeight(): Float {
        var bestY = 0f
        for (i in 0 until obstacles.size) {
            val o = obstacles[i]
            if (o.smashed) continue
            val halfW = o.width * 0.5f + 0.25f
            val halfL = o.length * 0.5f + 0.35f
            if (abs(playerX - o.x) <= halfW && abs(o.z) <= halfL) {
                if (o.kind == ObstacleKind.RAMP) {
                    // Linear interpolation from front (+Z, y=0) to back (-Z, y=o.height)
                    val progress = ((o.z + o.length * 0.5f) / o.length).coerceIn(0f, 1f)
                    val rampY = progress * o.height
                    if (playerY >= rampY - 0.95f) {
                        bestY = max(bestY, rampY)
                    }
                } else if (o.canStandOnTop) {
                    if (playerY >= o.height - 0.62f) {
                        bestY = max(bestY, o.height)
                    }
                }
            }
        }
        return bestY
    }

    private fun checkCollisions(speedBurstActive: Boolean) {
        val pHeight = if (isSliding) PLAYER_SLIDE_HEIGHT else PLAYER_HEIGHT
        val pTop = playerY + pHeight
        val pBottom = playerY + 0.05f

        for (i in 0 until obstacles.size) {
            val o = obstacles[i]
            if (o.smashed || o.kind == ObstacleKind.RAMP || o.kind == ObstacleKind.SECRET_BRIDGE) continue

            val halfW = o.width * 0.46f + PLAYER_HALF_W * 0.72f
            val halfL = o.length * 0.47f + 0.24f
            if (abs(playerX - o.x) > halfW || abs(o.z) > halfL) continue

            // Vertical overlap check
            val obsBottom = o.clearanceY
            val obsTop = o.height
            val overlapsY = pBottom < obsTop - 0.14f && pTop > obsBottom + 0.12f
            if (!overlapsY) continue

            // Side-scrape grace: landing on roof
            if (o.canStandOnTop && playerY >= o.height - 0.62f && playerVy <= 2f) {
                continue
            }

            // Smash obstacles during Speed Burst for bonus points!
            if (speedBurstActive) {
                o.smashed = true
                rawScoreFloat += 45f
                obstaclesDodged++
                crashShakeTimer = 0.12f
                spawnBurst(o.x, o.height * 0.5f, o.z, 12, 1f, 0.82f, 0.18f)
                listener.onShieldBreakSound()
                continue
            }

            // Brief post-shield invulnerability
            if (invulnFlashTimer > 0f) {
                o.smashed = true
                continue
            }

            // Shield absorbs the crash!
            if (hasPower(PowerUpType.SHIELD)) {
                activePowerTimers.remove(PowerUpType.SHIELD)
                o.smashed = true
                invulnFlashTimer = 1.6f
                crashShakeTimer = 0.28f
                obstaclesDodged++
                showBanner("سپر محافظ جانت را نجات داد!", true, 2.1f)
                spawnBurst(playerX, playerY + 1.1f, 0f, 18, 0.22f, 0.74f, 0.97f)
                listener.onShieldBreakSound()
                return
            }

            // Otherwise: crash & game over!
            triggerGameOver()
            return
        }
    }

    private fun triggerGameOver() {
        phase = GamePhase.GAME_OVER
        crashShakeTimer = 0.45f
        listener.onCrashSound()
        spawnBurst(playerX, playerY + 1.0f, 0f, 24, 1f, 0.42f, 0.28f)
        if (!savedRunSummarySent) {
            savedRunSummarySent = true
            val finalScore = rawScoreFloat.toInt()
            val isNew = finalScore > bestScore
            if (isNew) bestScore = finalScore
            val summary = RunSummary(
                score = finalScore,
                bestScore = bestScore,
                isNewRecord = isNew,
                distanceMeters = distanceMetersFloat.toInt(),
                coinsCollected = runCoins,
                obstaclesDodged = obstaclesDodged,
                powerUpsUsed = powerUpsUsed,
                maxConsecutiveJumps = maxConsecutiveJumps,
                roofMeters = roofMetersFloat.toInt(),
                characterId = activeCharacter.id
            )
            emitHud()
            listener.onGameOver(summary)
        }
    }

    private fun updateObstacles(dt: Float, dz: Float) {
        val it = obstacles.iterator()
        while (it.hasNext()) {
            val o = it.next()
            o.z += dz + o.extraSpeed * dt

            // Oscillating moving hazard carts
            if (o.kind == ObstacleKind.MOVING_HAZARD && !o.smashed) {
                o.movePhase += dt * o.moveSpeed
                o.x = o.baseX + sin(o.movePhase) * o.moveAmp
            }

            if (!o.passed && o.z > 1.8f) {
                o.passed = true
                if (o.kind != ObstacleKind.RAMP && o.kind != ObstacleKind.SECRET_BRIDGE && !o.smashed) {
                    obstaclesDodged++
                }
            }
            if (o.z > 18f) {
                it.remove()
            }
        }
    }

    private fun updateCoinsAndPowerUps(dt: Float, dz: Float, magnetActive: Boolean) {
        val cIt = coins.iterator()
        while (cIt.hasNext()) {
            val c = cIt.next()
            c.z += dz

            if (!c.collected && magnetActive && c.z > -16f && c.z < 3.5f) {
                val dx = playerX - c.x
                val dy = (playerY + 1.0f) - c.y
                val dzz = -c.z
                val distSq = dx * dx + dy * dy + dzz * dzz
                if (distSq < 196f) {
                    val pull = (dt * 14f).coerceAtMost(0.92f)
                    c.x += dx * pull
                    c.y += dy * pull
                    c.z += dzz * pull
                }
            }

            if (!c.collected) {
                val dx = abs(playerX - c.x)
                val dy = abs((playerY + 0.95f) - c.y)
                val dzz = abs(c.z)
                val reachY = if (isSliding) 1.0f else 1.38f
                if (dx < 1.05f && dy < reachY && dzz < 1.15f) {
                    c.collected = true
                    val coinValue = if (c.isSecretBonus || inSecretZone) 2 else 1
                    runCoins += coinValue
                    rawScoreFloat += 10f * coinValue
                    spawnBurst(c.x, c.y, c.z, 6, 1f, 0.85f, 0.22f)
                    listener.onCoinSound()
                }
            }
            if (c.collected || c.z > 10f) cIt.remove()
        }

        val pIt = powerUps.iterator()
        while (pIt.hasNext()) {
            val p = pIt.next()
            p.z += dz
            if (!p.collected) {
                val dx = abs(playerX - p.x)
                val dy = abs((playerY + 1.0f) - p.y)
                val dzz = abs(p.z)
                if (dx < 1.25f && dy < 1.55f && dzz < 1.3f) {
                    p.collected = true
                    activatePowerUp(p.type)
                    spawnBurst(p.x, p.y, p.z, 14, 0f, 0.9f, 0.82f)
                }
            }
            if (p.collected || p.z > 10f) pIt.remove()
        }
    }

    private fun activatePowerUp(type: PowerUpType) {
        val level = (powerUpLevels[type.id] ?: 1).coerceIn(1, 5)
        val duration = type.durationForLevel(level)
        activePowerTimers[type] = duration
        activePowerMax[type] = duration
        powerUpsUsed++
        rawScoreFloat += 50f
        showBanner("${type.titleFa} فعال شد!", true, 1.8f)
        listener.onPowerUpSound()

        if (type == PowerUpType.JETPACK) {
            // Spawn glorious aerial sky coin highway across all 3 lanes!
            val count = (duration * 6.5f).toInt().coerceIn(22, 52)
            for (i in 0 until count) {
                val waveLane = ((i / 6) % 3) - 1
                coins.add(
                    WorldCoin(
                        x = laneToX(waveLane),
                        y = JETPACK_ALTITUDE + 0.55f,
                        z = -8f - i * 3.0f,
                        isSecretBonus = true
                    )
                )
            }
        }
    }

    private fun updateParticles(dt: Float) {
        val it = particles.iterator()
        while (it.hasNext()) {
            val p = it.next()
            p.life -= dt
            if (p.life <= 0f) {
                it.remove()
            } else {
                p.x += p.vx * dt
                p.y += p.vy * dt
                p.z += p.vz * dt
                p.vy -= 14f * dt
            }
        }
    }

    private fun spawnBurst(x: Float, y: Float, z: Float, count: Int, r: Float, g: Float, b: Float) {
        if (particles.size > 95) return
        for (i in 0 until count) {
            val ang = Random.nextFloat() * 6.283f
            val spd = 2.0f + Random.nextFloat() * 5.2f
            particles.add(
                WorldParticle(
                    x = x, y = y, z = z,
                    vx = cos(ang) * spd,
                    vy = 2.2f + Random.nextFloat() * 4.5f,
                    vz = sin(ang) * spd,
                    life = 0.35f + Random.nextFloat() * 0.25f,
                    maxLife = 0.6f,
                    size = 0.13f + Random.nextFloat() * 0.13f,
                    r = r, g = g, b = b
                )
            )
        }
    }

    private fun showBanner(text: String, positive: Boolean, durationSec: Float) {
        bannerText = text
        bannerPositive = positive
        bannerTimer = durationSec
    }

    // ---------- Procedural Track Pattern Generator ----------

    private fun spawnNextSegment() {
        val segZ = lastSegmentZ - 20f
        lastSegmentZ = segZ

        val difficulty = (distanceMetersFloat / 900f).coerceIn(0f, 1f)
        val roll = Random.nextFloat()

        when {
            // Classic climbable Bus + Ramp pattern with roof coins!
            roll < 0.24f -> {
                val busLane = Random.nextInt(-1, 2)
                spawnBusWithRamp(busLane, segZ)
                val otherLane = pickOtherLane(busLane)
                if (Random.nextFloat() < 0.65f) {
                    obstacles.add(
                        WorldObstacle(
                            kind = ObstacleKind.LOW_BARRIER,
                            lane = otherLane, x = laneToX(otherLane), z = segZ + 2f,
                            width = 1.95f, height = 1.05f, length = 0.6f,
                            colorR = 1f, colorG = 0.42f, colorB = 0.29f
                        )
                    )
                    spawnCoinArc(otherLane, segZ + 2f, 1.0f, 5)
                }
                maybeSpawnPowerUp(pickOtherLane(busLane), segZ - 7f, 1.25f, 0.20f)
            }

            // Moving oncoming express train + open escape lane!
            roll < 0.44f -> {
                val trainLane = Random.nextInt(-1, 2)
                obstacles.add(
                    WorldObstacle(
                        kind = ObstacleKind.MOVING_TRAIN,
                        lane = trainLane, x = laneToX(trainLane), z = segZ - 14f,
                        width = 2.02f, height = ROOF_TRAIN_HEIGHT, length = 15.5f,
                        extraSpeed = 7.5f + difficulty * 6.5f,
                        colorR = 0.16f, colorG = 0.45f, colorB = 0.92f
                    )
                )
                spawnCoinLine(trainLane, segZ - 14f, ROOF_TRAIN_HEIGHT + 0.9f, 5, 2.5f, false)
                val secondLane = pickOtherLane(trainLane)
                obstacles.add(
                    WorldObstacle(
                        kind = if (Random.nextBoolean()) ObstacleKind.HIGH_BARRIER else ObstacleKind.CAR,
                        lane = secondLane, x = laneToX(secondLane), z = segZ + 1f,
                        width = 1.95f,
                        height = 2.65f,
                        length = 3.2f,
                        clearanceY = 1.15f,
                        colorR = 1f, colorG = 0.78f, colorB = 0.24f
                    ).let {
                        if (it.kind == ObstacleKind.CAR) {
                            WorldObstacle(
                                kind = ObstacleKind.CAR,
                                lane = secondLane, x = laneToX(secondLane), z = segZ + 1f,
                                width = 1.85f, height = ROOF_CAR_HEIGHT, length = 4.6f,
                                colorR = 1f, colorG = 0.78f, colorB = 0.22f
                            )
                        } else it
                    }
                )
                val thirdLane = (-1..1).first { it != trainLane && it != secondLane }
                spawnCoinLine(thirdLane, segZ + 4f, 1.0f, 6, 2.1f, false)
                maybeSpawnPowerUp(thirdLane, segZ - 7f, 1.25f, 0.24f)
            }

            // Moving laser hazard barricade oscillating between lanes!
            roll < 0.62f -> {
                obstacles.add(
                    WorldObstacle(
                        kind = ObstacleKind.MOVING_HAZARD,
                        lane = 0, x = 0f, z = segZ + 2f,
                        width = 1.65f, height = 1.6f, length = 0.85f,
                        colorR = 1f, colorG = 0.25f, colorB = 0.35f,
                        movePhase = Random.nextFloat() * 6.28f,
                        moveAmp = LANE_WIDTH,
                        moveSpeed = 1.5f + difficulty * 0.9f,
                        baseX = 0f
                    )
                )
                spawnCoinLine(Random.nextInt(-1, 2), segZ + 5f, 1.0f, 5, 2.2f, false)
                // Add parked train on one side for depth
                if (Random.nextFloat() < 0.55f) {
                    val sideLane = if (Random.nextBoolean()) -1 else 1
                    obstacles.add(
                        WorldObstacle(
                            kind = ObstacleKind.TRAIN,
                            lane = sideLane, x = laneToX(sideLane), z = segZ - 7f,
                            width = 2.0f, height = ROOF_TRAIN_HEIGHT, length = 12.5f,
                            colorR = 0.94f, colorG = 0.35f, colorB = 0.28f
                        )
                    )
                    spawnCoinLine(sideLane, segZ - 7f, ROOF_TRAIN_HEIGHT + 0.9f, 4, 2.4f, false)
                }
                maybeSpawnPowerUp(Random.nextInt(-1, 2), segZ - 4f, 1.3f, 0.28f)
            }

            // Overhead slide gates + jumpable barriers mix
            roll < 0.82f -> {
                val lanes = listOf(-1, 0, 1).shuffled()
                obstacles.add(
                    WorldObstacle(
                        kind = ObstacleKind.HIGH_BARRIER,
                        lane = lanes[0], x = laneToX(lanes[0]), z = segZ + 3f,
                        width = 2.1f, height = 2.85f, length = 0.7f,
                        clearanceY = 1.18f,
                        colorR = 0f, colorG = 0.88f, colorB = 0.80f
                    )
                )
                spawnCoinLine(lanes[0], segZ + 5f, 0.65f, 4, 2.0f, false)

                obstacles.add(
                    WorldObstacle(
                        kind = ObstacleKind.DANGER_CONE,
                        lane = lanes[1], x = laneToX(lanes[1]), z = segZ + 1f,
                        width = 1.7f, height = 1.18f, length = 0.85f,
                        colorR = 1f, colorG = 0.34f, colorB = 0.20f
                    )
                )
                spawnCoinArc(lanes[1], segZ + 1f, 1.15f, 4)

                // Third lane has a car you can hop onto!
                obstacles.add(
                    WorldObstacle(
                        kind = ObstacleKind.CAR,
                        lane = lanes[2], x = laneToX(lanes[2]), z = segZ - 3f,
                        width = 1.85f, height = ROOF_CAR_HEIGHT, length = 4.6f,
                        colorR = 0.95f, colorG = 0.75f, colorB = 0.16f
                    )
                )
                spawnCoinLine(lanes[2], segZ - 3f, ROOF_CAR_HEIGHT + 0.9f, 3, 1.8f, false)
            }

            // Double train station corridor with ramp escape onto rooftops!
            else -> {
                val rampLane = Random.nextInt(-1, 2)
                spawnBusWithRamp(rampLane, segZ)
                val other = pickOtherLane(rampLane)
                obstacles.add(
                    WorldObstacle(
                        kind = ObstacleKind.TRAIN,
                        lane = other, x = laneToX(other), z = segZ - 4f,
                        width = 2.0f, height = ROOF_TRAIN_HEIGHT, length = 14f,
                        colorR = 0.08f, colorG = 0.65f, colorB = 0.72f
                    )
                )
                spawnCoinLine(other, segZ - 4f, ROOF_TRAIN_HEIGHT + 0.9f, 5, 2.3f, false)
                maybeSpawnPowerUp(rampLane, segZ - 8f, ROOF_BUS_HEIGHT + 1.0f, 0.45f)
            }
        }
    }

    private fun spawnBusWithRamp(lane: Int, centerZ: Float) {
        val busColor = when (Random.nextInt(3)) {
            0 -> Triple(0.02f, 0.78f, 0.72f) // turquoise city bus
            1 -> Triple(1.00f, 0.50f, 0.20f) // sunset orange express
            else -> Triple(0.55f, 0.36f, 0.96f) // neon violet shuttle
        }
        // Ramp right in front (+Z) of the bus so running into it lifts you cleanly to the roof!
        obstacles.add(
            WorldObstacle(
                kind = ObstacleKind.RAMP,
                lane = lane, x = laneToX(lane), z = centerZ + 7.2f,
                width = 1.98f, height = ROOF_BUS_HEIGHT, length = 5.4f,
                colorR = 1f, colorG = 0.78f, colorB = 0.22f
            )
        )
        obstacles.add(
            WorldObstacle(
                kind = ObstacleKind.BUS,
                lane = lane, x = laneToX(lane), z = centerZ - 1.0f,
                width = 1.98f, height = ROOF_BUS_HEIGHT, length = 11.2f,
                colorR = busColor.first, colorG = busColor.second, colorB = busColor.third
            )
        )
        spawnCoinLine(lane, centerZ - 1.0f, ROOF_BUS_HEIGHT + 0.9f, 5, 2.1f, false)
    }

    private fun spawnSecretBridgeSegment() {
        val bridgeLane = Random.nextInt(-1, 2)
        val startZ = lastSegmentZ - 6f
        obstacles.add(
            WorldObstacle(
                kind = ObstacleKind.RAMP,
                lane = bridgeLane, x = laneToX(bridgeLane), z = startZ,
                width = 2.1f, height = SECRET_BRIDGE_Y, length = 6.2f,
                colorR = 1f, colorG = 0.85f, colorB = 0.24f
            )
        )
        obstacles.add(
            WorldObstacle(
                kind = ObstacleKind.SECRET_BRIDGE,
                lane = bridgeLane, x = laneToX(bridgeLane), z = startZ - 18f,
                width = 2.25f, height = SECRET_BRIDGE_Y, length = 30f,
                colorR = 1f, colorG = 0.84f, colorB = 0.20f
            )
        )
        spawnCoinLine(bridgeLane, startZ - 18f, SECRET_BRIDGE_Y + 0.95f, 11, 2.3f, true)
        val bonusPower = PowerUpType.entries.random()
        powerUps.add(WorldPowerUp(bonusPower, laneToX(bridgeLane), SECRET_BRIDGE_Y + 1.25f, startZ - 26f))
        showBanner("مسیر مخفی جلو روته! برو روی پل طلایی", true, 2.4f)
        lastSegmentZ = startZ - 32f
    }

    private fun spawnRushWaveSegment() {
        val safeLane = Random.nextInt(-1, 2)
        val baseZ = lastSegmentZ - 18f
        for (lane in -1..1) {
            if (lane == safeLane) {
                spawnCoinLine(lane, baseZ, 1.0f, 8, 2.3f, true)
            } else {
                obstacles.add(
                    WorldObstacle(
                        kind = ObstacleKind.MOVING_TRAIN,
                        lane = lane, x = laneToX(lane), z = baseZ - Random.nextFloat() * 8f,
                        width = 2.02f, height = ROOF_TRAIN_HEIGHT, length = 15f,
                        extraSpeed = 10f,
                        colorR = 0.95f, colorG = 0.28f, colorB = 0.36f
                    )
                )
            }
        }
        lastSegmentZ = baseZ - 14f
    }

    private fun spawnCoinLine(lane: Int, centerZ: Float, y: Float, count: Int, spacing: Float, secret: Boolean) {
        val start = centerZ + (count - 1) * spacing * 0.5f
        for (i in 0 until count) {
            coins.add(WorldCoin(laneToX(lane), y, start - i * spacing, isSecretBonus = secret))
        }
    }

    private fun spawnCoinArc(lane: Int, centerZ: Float, baseY: Float, count: Int) {
        for (i in 0 until count) {
            val t = if (count <= 1) 0.5f else i.toFloat() / (count - 1)
            val arcY = baseY + sin(t * 3.14159f) * 2.25f
            val z = centerZ + (t - 0.5f) * 6.5f
            coins.add(WorldCoin(laneToX(lane), arcY, z))
        }
    }

    private fun maybeSpawnPowerUp(lane: Int, z: Float, y: Float, chance: Float) {
        if (Random.nextFloat() < chance) {
            val chosen = PowerUpType.entries.random()
            powerUps.add(WorldPowerUp(chosen, laneToX(lane), y, z))
        }
    }

    private fun pickOtherLane(excluded: Int): Int {
        val options = (-1..1).filter { it != excluded }
        return options.random()
    }

    fun emitHud() {
        val actives = activePowerTimers.entries.mapNotNull { (type, rem) ->
            if (rem > 0f) ActivePowerUpState(type, rem, activePowerMax[type] ?: rem) else null
        }.sortedByDescending { it.remainingSec }

        val mult = (if (hasPower(PowerUpType.SPEED_BURST)) 2 else 1) * (if (inSecretZone) 2 else 1)

        listener.onHudUpdate(
            HudSnapshot(
                score = rawScoreFloat.toInt(),
                bestScore = max(bestScore, rawScoreFloat.toInt()),
                distanceMeters = distanceMetersFloat.toInt(),
                coins = runCoins,
                speedKmh = (currentSpeed * 1.9f).toInt(),
                scoreMultiplier = mult,
                activePowerUps = actives,
                consecutiveJumps = consecutiveJumps,
                bannerMessage = bannerText,
                bannerIsPositive = bannerPositive,
                inSecretZone = inSecretZone,
                showSwipeHint = phase == GamePhase.PLAYING && elapsedRunTime < 4.5f,
                onRoof = onRoofNow
            )
        )
    }
}
