package com.example.game.gl

import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.game.GamePhase
import com.example.game.GameWorldEngine
import com.example.game.HeadGearStyle
import com.example.game.ObstacleKind
import com.example.game.PowerUpType
import com.example.game.WorldObstacle
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

class RunnerGLRenderer(
    val engine: GameWorldEngine
) : GLSurfaceView.Renderer {

    @Volatile
    var highQuality: Boolean = true

    private lateinit var worldShader: WorldShaderProgram
    private lateinit var skyShader: SkyShaderProgram
    private lateinit var textures: GameTextures

    private lateinit var boxMesh: GlMesh
    private lateinit var rampMesh: GlMesh
    private lateinit var groundMesh: GlMesh
    private lateinit var cylMesh: GlMesh
    private lateinit var coinMesh: GlMesh
    private lateinit var sphereMesh: GlMesh
    private lateinit var skyQuad: FloatBuffer

    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)

    private var lastFrameNanos: Long = 0L
    private var aspectRatio: Float = 9f / 16f

    // Biome tint colors interpolated smoothly over distance
    private var fogR = 0.78f; private var fogG = 0.45f; private var fogB = 0.36f
    private var currentFov = 58f

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glDepthFunc(GLES20.GL_LEQUAL)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        GLES20.glClearColor(0.08f, 0.11f, 0.25f, 1f)

        worldShader = WorldShaderProgram()
        skyShader = SkyShaderProgram()
        textures = GameTextures()

        boxMesh = MeshBuilder.createUnitBox()
        rampMesh = MeshBuilder.createRamp()
        groundMesh = MeshBuilder.createGroundPlane()
        cylMesh = MeshBuilder.createCylinder(14)
        coinMesh = MeshBuilder.createCoin(16)
        sphereMesh = MeshBuilder.createSphere(10, 14)

        val quad = floatArrayOf(-1f, -1f, 1f, -1f, 1f, 1f, -1f, -1f, 1f, 1f, -1f, 1f)
        skyQuad = ByteBuffer.allocateDirect(quad.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer()
        skyQuad.put(quad).position(0)

        lastFrameNanos = System.nanoTime()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES20.glViewport(0, 0, width, height.coerceAtLeast(1))
        aspectRatio = width.toFloat() / height.coerceAtLeast(1)
        updateProjection(58f)
    }

    private fun updateProjection(fovDeg: Float) {
        Matrix.perspectiveM(projMatrix, 0, fovDeg, aspectRatio, 0.5f, 155f)
    }

    override fun onDrawFrame(gl: GL10?) {
        val now = System.nanoTime()
        val dt = ((now - lastFrameNanos) / 1_000_000_000.0).toFloat().coerceIn(0f, 0.05f)
        lastFrameNanos = now

        engine.update(dt)

        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        // Dynamic biome palette cycle (Sunset Gold -> Indigo Twilight -> Turquoise Dawn -> Coral Dusk)
        val biomeT = (engine.distanceMetersFloat / 420f) % 4f
        val skyTop: Triple<Float, Float, Float>
        val skyMid: Triple<Float, Float, Float>
        val skyHor: Triple<Float, Float, Float>
        when {
            biomeT < 1f -> {
                val f = biomeT
                skyTop = lerp3(0.08f, 0.12f, 0.34f, 0.05f, 0.08f, 0.24f, f)
                skyMid = lerp3(0.32f, 0.24f, 0.52f, 0.16f, 0.20f, 0.48f, f)
                skyHor = lerp3(0.96f, 0.56f, 0.36f, 0.48f, 0.34f, 0.66f, f)
            }
            biomeT < 2f -> {
                val f = biomeT - 1f
                skyTop = lerp3(0.05f, 0.08f, 0.24f, 0.04f, 0.22f, 0.36f, f)
                skyMid = lerp3(0.16f, 0.20f, 0.48f, 0.08f, 0.52f, 0.58f, f)
                skyHor = lerp3(0.48f, 0.34f, 0.66f, 0.96f, 0.78f, 0.52f, f)
            }
            biomeT < 3f -> {
                val f = biomeT - 2f
                skyTop = lerp3(0.04f, 0.22f, 0.36f, 0.18f, 0.10f, 0.34f, f)
                skyMid = lerp3(0.08f, 0.52f, 0.58f, 0.62f, 0.24f, 0.46f, f)
                skyHor = lerp3(0.96f, 0.78f, 0.52f, 1.00f, 0.52f, 0.34f, f)
            }
            else -> {
                val f = biomeT - 3f
                skyTop = lerp3(0.18f, 0.10f, 0.34f, 0.08f, 0.12f, 0.34f, f)
                skyMid = lerp3(0.62f, 0.24f, 0.46f, 0.32f, 0.24f, 0.52f, f)
                skyHor = lerp3(1.00f, 0.52f, 0.34f, 0.96f, 0.56f, 0.36f, f)
            }
        }
        fogR = skyHor.first * 0.78f + skyMid.first * 0.22f
        fogG = skyHor.second * 0.78f + skyMid.second * 0.22f
        fogB = skyHor.third * 0.78f + skyMid.third * 0.22f

        // 1. Draw full-screen sunset gradient sky
        drawSky(skyTop, skyMid, skyHor)

        // 2. Camera setup (heroic showcase orbit in MENU, dynamic chase cam in PLAYING)
        val targetFov = when {
            engine.hasPower(PowerUpType.SPEED_BURST) -> 70f
            engine.hasPower(PowerUpType.JETPACK) -> 65f
            engine.phase == GamePhase.MENU -> 52f
            else -> 58f + ((engine.currentSpeed - 20f) / 30f).coerceIn(0f, 1f) * 6f
        }
        currentFov += (targetFov - currentFov) * (dt * 6f).coerceAtMost(1f)
        updateProjection(currentFov)

        if (engine.phase == GamePhase.MENU) {
            val t = engine.globalTime * 0.42f
            val camX = sin(t) * 3.1f
            val camY = 3.0f + sin(t * 1.4f) * 0.25f
            val camZ = 6.2f
            Matrix.setLookAtM(viewMatrix, 0, camX, camY, camZ, 0f, 1.45f, -3.5f, 0f, 1f, 0f)
        } else {
            val shakeX = if (engine.crashShakeTimer > 0f) sin(engine.globalTime * 75f) * engine.crashShakeTimer * 1.1f else 0f
            val shakeY = if (engine.crashShakeTimer > 0f) cos(engine.globalTime * 63f) * engine.crashShakeTimer * 0.9f else 0f
            val camX = engine.playerX * 0.62f + shakeX
            val camY = engine.playerY * 0.72f + 4.95f + shakeY + (if (engine.hasPower(PowerUpType.JETPACK)) 1.1f else 0f)
            val camZ = 8.4f + (if (engine.hasPower(PowerUpType.SPEED_BURST)) 0.7f else 0f)
            val lookX = engine.playerX * 0.48f
            val lookY = engine.playerY * 0.65f + 1.8f
            Matrix.setLookAtM(viewMatrix, 0, camX, camY, camZ, lookX, lookY, -16f, 0f, 1f, 0f)
        }
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        // 3. Configure main world shader uniforms
        worldShader.use()
        GLES20.glUniform3f(worldShader.uLightDir, 0.45f, 0.85f, 0.52f)
        GLES20.glUniform1f(worldShader.uAmbient, 0.42f)
        GLES20.glUniform3f(worldShader.uFogColor, fogR, fogG, fogB)
        GLES20.glUniform1f(worldShader.uFogStart, 36f)
        GLES20.glUniform1f(worldShader.uFogEnd, 118f)
        GLES20.glUniform1i(worldShader.uTexture, 0)

        // 4. Draw glowing sunset sun orb on the horizon
        drawMesh(
            sphereMesh, 0f, 14f, -108f, 18f, 18f, 18f,
            0f, 0f, 0f, 1f, 0.88f, 0.46f, 1f, emissive = 0.8f
        )

        // 5. Draw scrolling tracks & outer sidewalk plazas
        drawMesh(
            groundMesh, 0f, 0f, -48f, 9.6f, 1f, 140f,
            0f, 0f, 0f, 1f, 1f, 1f, 1f,
            textureId = textures.trackTex, uvScaleX = 1f, uvScaleY = 14f, uvOffsetY = -engine.trackScrollOffset
        )
        drawMesh(
            groundMesh, -10.8f, -0.02f, -48f, 12f, 1f, 140f,
            0f, 0f, 0f, 0.14f, 0.18f, 0.34f, 1f
        )
        drawMesh(
            groundMesh, 10.8f, -0.02f, -48f, 12f, 1f, 140f,
            0f, 0f, 0f, 0.14f, 0.18f, 0.34f, 1f
        )

        // 6. Draw repeating environment: Persian turquoise arches, skyscrapers, lamps!
        drawEnvironment()

        // 7. Draw obstacles, vehicles, ramps, secret bridges
        for (i in 0 until engine.obstacles.size) {
            val obs = engine.obstacles[i]
            if (!obs.smashed && obs.z > -115f && obs.z < 16f) {
                drawObstacle(obs)
            }
        }

        // 8. Draw golden coins
        for (i in 0 until engine.coins.size) {
            val c = engine.coins[i]
            if (!c.collected && c.z > -105f && c.z < 12f) {
                val bob = sin(engine.globalTime * 4.5f + c.phase) * 0.16f
                val spin = (engine.globalTime * 190f + c.phase * 57f) % 360f
                val colG = if (c.isSecretBonus) 0.94f else 0.85f
                val colB = if (c.isSecretBonus) 0.55f else 0.25f
                drawMesh(
                    coinMesh, c.x, c.y + bob, c.z, 1.02f, 1.02f, 1.02f,
                    0f, spin, 0f, 1f, colG, colB, 1f,
                    textureId = textures.coinTex, emissive = 0.45f
                )
            }
        }

        // 9. Draw floating 3D power-ups
        for (i in 0 until engine.powerUps.size) {
            val p = engine.powerUps[i]
            if (!p.collected && p.z > -105f && p.z < 12f) {
                drawPowerUpPickup(p.type, p.x, p.y, p.z, p.phase)
            }
        }

        // 10. Draw dynamic ground shadow + articulated 3D Runner Character
        drawCharacterShadow()
        drawPlayerCharacter()

        // 11. Draw particles (sparkles, flames, shield shatter, dust)
        for (i in 0 until engine.particles.size) {
            val p = engine.particles[i]
            val alpha = (p.life / p.maxLife).coerceIn(0f, 1f)
            drawMesh(
                sphereMesh, p.x, p.y, p.z, p.size * (0.5f + alpha * 0.7f),
                p.size * (0.5f + alpha * 0.7f), p.size * (0.5f + alpha * 0.7f),
                0f, 0f, 0f, p.r, p.g, p.b, alpha, emissive = 0.65f
            )
        }
    }

    private fun drawSky(
        top: Triple<Float, Float, Float>,
        mid: Triple<Float, Float, Float>,
        hor: Triple<Float, Float, Float>
    ) {
        GLES20.glDisable(GLES20.GL_DEPTH_TEST)
        skyShader.use()
        GLES20.glUniform3f(skyShader.uTopColor, top.first, top.second, top.third)
        GLES20.glUniform3f(skyShader.uMidColor, mid.first, mid.second, mid.third)
        GLES20.glUniform3f(skyShader.uHorizonColor, hor.first, hor.second, hor.third)
        skyQuad.position(0)
        GLES20.glEnableVertexAttribArray(skyShader.aPosition)
        GLES20.glVertexAttribPointer(skyShader.aPosition, 2, GLES20.GL_FLOAT, false, 0, skyQuad)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, 6)
        GLES20.glDisableVertexAttribArray(skyShader.aPosition)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
    }

    private fun drawEnvironment() {
        val spacing = 18f
        val scrollDist = (engine.distanceMetersFloat * 1.176f) % spacing
        val archSpacing = 36f
        val archScroll = (engine.distanceMetersFloat * 1.176f) % archSpacing
        val count = if (highQuality) 7 else 5

        for (i in 0 until count) {
            val z = 6f - i * spacing + scrollDist
            val hLeft = 10f + ((i * 7) % 5) * 3.4f
            val hRight = 9f + ((i * 5 + 2) % 5) * 3.6f

            // Left skyscraper
            val lr = if (i % 2 == 0) 0.78f else 0.62f
            val lg = if (i % 2 == 0) 0.84f else 0.76f
            val lb = if (i % 2 == 0) 1.00f else 0.96f
            drawMesh(
                boxMesh, -9.8f, hLeft * 0.5f, z, 6.2f, hLeft, 7.2f,
                0f, 0f, 0f, lr, lg, lb, 1f,
                textureId = textures.buildingTex, uvScaleX = 1f, uvScaleY = (hLeft / 9f)
            )
            // Rooftop glowing neon rim
            drawMesh(
                boxMesh, -9.8f, hLeft + 0.18f, z, 6.4f, 0.35f, 7.4f,
                0f, 0f, 0f, 0.0f, 0.90f, 0.82f, 1f, emissive = 0.45f
            )

            // Right skyscraper
            val rr = if (i % 2 == 0) 0.92f else 0.70f
            val rg = if (i % 2 == 0) 0.76f else 0.84f
            val rb = if (i % 2 == 0) 0.88f else 1.00f
            drawMesh(
                boxMesh, 9.8f, hRight * 0.5f, z, 6.2f, hRight, 7.2f,
                0f, 0f, 0f, rr, rg, rb, 1f,
                textureId = textures.buildingTex, uvScaleX = 1f, uvScaleY = (hRight / 9f)
            )
            drawMesh(
                boxMesh, 9.8f, hRight + 0.18f, z, 6.4f, 0.35f, 7.4f,
                0f, 0f, 0f, 1.0f, 0.74f, 0.24f, 1f, emissive = 0.45f
            )

            // Side streetlights with warm golden glowing globes
            drawMesh(cylMesh, -5.2f, 2.5f, z, 0.18f, 5.0f, 0.18f, 0f, 0f, 0f, 0.22f, 0.28f, 0.42f, 1f)
            drawMesh(sphereMesh, -4.9f, 5.1f, z, 0.55f, 0.55f, 0.55f, 0f, 0f, 0f, 1f, 0.84f, 0.40f, 1f, emissive = 0.75f)
            drawMesh(cylMesh, 5.2f, 2.5f, z, 0.18f, 5.0f, 0.18f, 0f, 0f, 0f, 0.22f, 0.28f, 0.42f, 1f)
            drawMesh(sphereMesh, 4.9f, 5.1f, z, 0.55f, 0.55f, 0.55f, 0f, 0f, 0f, 1f, 0.84f, 0.40f, 1f, emissive = 0.75f)
        }

        // Signature Persian Turquoise Mosaic Overhead Arches spanning the tracks!
        for (i in 0 until 4) {
            val z = -8f - i * archSpacing + archScroll
            drawMesh(
                boxMesh, -5.35f, 4.1f, z, 1.25f, 8.2f, 1.4f,
                0f, 0f, 0f, 1f, 1f, 1f, 1f,
                textureId = textures.persianTileTex, uvScaleX = 1f, uvScaleY = 4f
            )
            drawMesh(
                boxMesh, 5.35f, 4.1f, z, 1.25f, 8.2f, 1.4f,
                0f, 0f, 0f, 1f, 1f, 1f, 1f,
                textureId = textures.persianTileTex, uvScaleX = 1f, uvScaleY = 4f
            )
            drawMesh(
                boxMesh, 0f, 8.2f, z, 12.0f, 1.2f, 1.5f,
                0f, 0f, 0f, 1f, 1f, 1f, 1f,
                textureId = textures.persianTileTex, uvScaleX = 5f, uvScaleY = 1f
            )
            // Gold trim crown strip
            drawMesh(
                boxMesh, 0f, 8.95f, z, 12.4f, 0.30f, 1.6f,
                0f, 0f, 0f, 1f, 0.82f, 0.25f, 1f, emissive = 0.3f
            )
        }
    }

    private fun drawObstacle(o: WorldObstacle) {
        when (o.kind) {
            ObstacleKind.BUS -> {
                // Textured modern city bus body
                drawMesh(
                    boxMesh, o.x, o.height * 0.5f, o.z, o.width, o.height - 0.12f, o.length,
                    0f, 0f, 0f, o.colorR, o.colorG, o.colorB, 1f,
                    textureId = textures.busTex
                )
                // Clean roof deck highlight (invites players to climb!)
                drawMesh(boxMesh, o.x, o.height - 0.04f, o.z, o.width * 0.94f, 0.14f, o.length * 0.96f, 0f, 0f, 0f, 0.92f, 0.95f, 1f, 1f)
                // Front windshield facing camera (+Z)
                drawMesh(boxMesh, o.x, o.height * 0.65f, o.z + o.length * 0.505f, o.width * 0.86f, 0.95f, 0.08f, 0f, 0f, 0f, 0.10f, 0.18f, 0.34f, 1f)
                // Headlights
                drawMesh(sphereMesh, o.x - 0.62f, 0.68f, o.z + o.length * 0.51f, 0.32f, 0.28f, 0.2f, 0f, 0f, 0f, 1f, 0.95f, 0.65f, 1f, emissive = 0.85f)
                drawMesh(sphereMesh, o.x + 0.62f, 0.68f, o.z + o.length * 0.51f, 0.32f, 0.28f, 0.2f, 0f, 0f, 0f, 1f, 0.95f, 0.65f, 1f, emissive = 0.85f)
                // Side wheels
                drawWheel(o.x - 0.92f, o.z + o.length * 0.30f)
                drawWheel(o.x + 0.92f, o.z + o.length * 0.30f)
                drawWheel(o.x - 0.92f, o.z - o.length * 0.30f)
                drawWheel(o.x + 0.92f, o.z - o.length * 0.30f)
            }

            ObstacleKind.TRAIN, ObstacleKind.MOVING_TRAIN -> {
                val isMoving = o.kind == ObstacleKind.MOVING_TRAIN
                drawMesh(
                    boxMesh, o.x, o.height * 0.5f, o.z, o.width, o.height - 0.12f, o.length,
                    0f, 0f, 0f, o.colorR, o.colorG, o.colorB, 1f,
                    textureId = textures.trainTex
                )
                // Metallic roof deck + AC vents
                drawMesh(boxMesh, o.x, o.height - 0.04f, o.z, o.width * 0.94f, 0.14f, o.length * 0.98f, 0f, 0f, 0f, 0.84f, 0.90f, 0.98f, 1f)
                drawMesh(boxMesh, o.x, o.height + 0.12f, o.z, 1.0f, 0.2f, o.length * 0.28f, 0f, 0f, 0f, 0.65f, 0.72f, 0.86f, 1f)
                // Front nose windshield & warning glow stripe
                drawMesh(boxMesh, o.x, o.height * 0.64f, o.z + o.length * 0.505f, o.width * 0.88f, 1.05f, 0.08f, 0f, 0f, 0f, 0.08f, 0.16f, 0.32f, 1f)
                val pulse = if (isMoving) 0.55f + 0.45f * sin(engine.globalTime * 14f) else 0.3f
                drawMesh(
                    boxMesh, o.x, 1.08f, o.z + o.length * 0.51f, o.width * 0.92f, 0.22f, 0.12f,
                    0f, 0f, 0f, if (isMoving) 1f else 0f, if (isMoving) 0.42f else 0.88f, if (isMoving) 0.20f else 0.82f, 1f,
                    emissive = pulse
                )
                // Twin bright headlights
                drawMesh(sphereMesh, o.x - 0.62f, 0.65f, o.z + o.length * 0.52f, 0.38f, 0.38f, 0.25f, 0f, 0f, 0f, 1f, 0.96f, 0.72f, 1f, emissive = 0.95f)
                drawMesh(sphereMesh, o.x + 0.62f, 0.65f, o.z + o.length * 0.52f, 0.38f, 0.38f, 0.25f, 0f, 0f, 0f, 1f, 0.96f, 0.72f, 1f, emissive = 0.95f)
            }

            ObstacleKind.CAR -> {
                // Lower chassis
                drawMesh(boxMesh, o.x, 0.56f, o.z, o.width, 0.82f, o.length, 0f, 0f, 0f, o.colorR, o.colorG, o.colorB, 1f)
                // Cabin upper roof
                drawMesh(boxMesh, o.x, 1.24f, o.z - 0.1f, o.width * 0.86f, 0.62f, o.length * 0.58f, 0f, 0f, 0f, 0.14f, 0.24f, 0.44f, 1f)
                // Taxi roof beacon
                drawMesh(boxMesh, o.x, 1.60f, o.z - 0.1f, 0.55f, 0.16f, 0.28f, 0f, 0f, 0f, 1f, 0.90f, 0.32f, 1f, emissive = 0.55f)
                // Headlights
                drawMesh(sphereMesh, o.x - 0.6f, 0.55f, o.z + o.length * 0.51f, 0.28f, 0.22f, 0.16f, 0f, 0f, 0f, 1f, 0.95f, 0.68f, 1f, emissive = 0.8f)
                drawMesh(sphereMesh, o.x + 0.6f, 0.55f, o.z + o.length * 0.51f, 0.28f, 0.22f, 0.16f, 0f, 0f, 0f, 1f, 0.95f, 0.68f, 1f, emissive = 0.8f)
                drawWheel(o.x - 0.88f, o.z + o.length * 0.32f)
                drawWheel(o.x + 0.88f, o.z + o.length * 0.32f)
                drawWheel(o.x - 0.88f, o.z - o.length * 0.32f)
                drawWheel(o.x + 0.88f, o.z - o.length * 0.32f)
            }

            ObstacleKind.RAMP -> {
                drawMesh(
                    rampMesh, o.x, 0f, o.z, o.width, o.height, o.length,
                    0f, 0f, 0f, o.colorR, o.colorG, o.colorB, 1f,
                    textureId = textures.secretDeckTex, emissive = 0.22f
                )
            }

            ObstacleKind.SECRET_BRIDGE -> {
                drawMesh(
                    boxMesh, o.x, o.height - 0.16f, o.z, o.width, 0.32f, o.length,
                    0f, 0f, 0f, 1f, 1f, 1f, 1f,
                    textureId = textures.secretDeckTex, uvScaleX = 1f, uvScaleY = 6f, emissive = 0.42f
                )
                // Glowing side gold rails
                drawMesh(boxMesh, o.x - o.width * 0.48f, o.height + 0.18f, o.z, 0.12f, 0.36f, o.length, 0f, 0f, 0f, 1f, 0.86f, 0.22f, 1f, emissive = 0.6f)
                drawMesh(boxMesh, o.x + o.width * 0.48f, o.height + 0.18f, o.z, 0.12f, 0.36f, o.length, 0f, 0f, 0f, 1f, 0.86f, 0.22f, 1f, emissive = 0.6f)
            }

            ObstacleKind.LOW_BARRIER -> {
                drawMesh(
                    boxMesh, o.x, o.height * 0.56f, o.z, o.width, 0.56f, 0.36f,
                    0f, 0f, 0f, 1f, 1f, 1f, 1f,
                    textureId = textures.hazardTex, emissive = 0.18f
                )
                drawMesh(boxMesh, o.x - 0.78f, 0.45f, o.z, 0.16f, 0.90f, 0.16f, 0f, 0f, 0f, 0.85f, 0.88f, 0.95f, 1f)
                drawMesh(boxMesh, o.x + 0.78f, 0.45f, o.z, 0.16f, 0.90f, 0.16f, 0f, 0f, 0f, 0.85f, 0.88f, 0.95f, 1f)
            }

            ObstacleKind.HIGH_BARRIER -> {
                // Overhead slide-under sign gantry!
                drawMesh(boxMesh, o.x - 0.98f, 1.45f, o.z, 0.18f, 2.90f, 0.18f, 0f, 0f, 0f, 0.20f, 0.28f, 0.45f, 1f)
                drawMesh(boxMesh, o.x + 0.98f, 1.45f, o.z, 0.18f, 2.90f, 0.18f, 0f, 0f, 0f, 0.20f, 0.28f, 0.45f, 1f)
                drawMesh(
                    boxMesh, o.x, 2.02f, o.z, o.width, 1.38f, 0.36f,
                    0f, 0f, 0f, o.colorR, o.colorG, o.colorB, 1f,
                    textureId = textures.hazardTex, emissive = 0.24f
                )
            }

            ObstacleKind.MOVING_HAZARD -> {
                val pulse = 0.55f + 0.45f * sin(engine.globalTime * 16f)
                drawMesh(
                    boxMesh, o.x, o.height * 0.5f, o.z, o.width, o.height, o.length,
                    0f, 0f, 0f, 1f, 0.26f, 0.36f, 1f,
                    textureId = textures.hazardTex, emissive = pulse * 0.65f
                )
                drawMesh(sphereMesh, o.x - 0.65f, o.height + 0.15f, o.z, 0.38f, 0.38f, 0.38f, 0f, 0f, 0f, 1f, 0.25f, 0.35f, 1f, emissive = 0.9f)
                drawMesh(sphereMesh, o.x + 0.65f, o.height + 0.15f, o.z, 0.38f, 0.38f, 0.38f, 0f, 0f, 0f, 1f, 0.25f, 0.35f, 1f, emissive = 0.9f)
            }

            ObstacleKind.DANGER_CONE -> {
                // Triple glowing electrified cones
                for (dx in floatArrayOf(-0.62f, 0f, 0.62f)) {
                    drawMesh(cylMesh, o.x + dx, 0.55f, o.z, 0.46f, 1.1f, 0.46f, 0f, 0f, 0f, 1f, 0.36f, 0.16f, 1f, emissive = 0.35f)
                    drawMesh(sphereMesh, o.x + dx, 1.16f, o.z, 0.26f, 0.26f, 0.26f, 0f, 0f, 0f, 1f, 0.90f, 0.28f, 1f, emissive = 0.9f)
                }
            }
        }
    }

    private fun drawWheel(x: Float, z: Float) {
        drawMesh(cylMesh, x, 0.34f, z, 0.68f, 0.28f, 0.68f, 0f, 0f, 90f, 0.12f, 0.14f, 0.18f, 1f)
    }

    private fun drawPowerUpPickup(type: PowerUpType, x: Float, y: Float, z: Float, phase: Float) {
        val bob = sin(engine.globalTime * 4.2f + phase) * 0.24f
        val spin = (engine.globalTime * 140f + phase * 40f) % 360f
        val c = type.accentColor
        val r = c.red; val g = c.green; val b = c.blue

        // Outer glowing halo sphere
        drawMesh(sphereMesh, x, y + bob, z, 1.35f, 1.35f, 1.35f, 0f, 0f, 0f, r, g, b, 0.28f, emissive = 0.8f)

        // Distinct 3D emblem inside
        when (type) {
            PowerUpType.SHIELD -> {
                drawMesh(sphereMesh, x, y + bob, z, 0.88f, 0.96f, 0.42f, 0f, spin, 0f, r, g, b, 0.95f, emissive = 0.7f)
            }
            PowerUpType.JETPACK -> {
                drawMesh(cylMesh, x - 0.18f, y + bob, z, 0.28f, 0.82f, 0.28f, 15f, spin, 0f, r, g, b, 1f, emissive = 0.6f)
                drawMesh(cylMesh, x + 0.18f, y + bob, z, 0.28f, 0.82f, 0.28f, 15f, spin, 0f, 1f, 0.9f, 0.3f, 1f, emissive = 0.6f)
            }
            PowerUpType.MAGNET -> {
                drawMesh(boxMesh, x - 0.28f, y + bob, z, 0.22f, 0.72f, 0.22f, 0f, spin, 0f, r, g, b, 1f, emissive = 0.65f)
                drawMesh(boxMesh, x + 0.28f, y + bob, z, 0.22f, 0.72f, 0.22f, 0f, spin, 0f, r, g, b, 1f, emissive = 0.65f)
                drawMesh(boxMesh, x, y + bob - 0.28f, z, 0.76f, 0.22f, 0.22f, 0f, spin, 0f, 1f, 0.3f, 0.4f, 1f, emissive = 0.65f)
            }
            PowerUpType.SNEAKERS -> {
                drawMesh(boxMesh, x, y + bob - 0.1f, z, 0.46f, 0.32f, 0.82f, 0f, spin, 18f, r, g, b, 1f, emissive = 0.65f)
                drawMesh(boxMesh, x, y + bob + 0.18f, z - 0.14f, 0.42f, 0.36f, 0.44f, 0f, spin, 18f, 1f, 1f, 1f, 1f, emissive = 0.4f)
            }
            PowerUpType.SPEED_BURST -> {
                drawMesh(boxMesh, x, y + bob, z, 0.72f, 0.72f, 0.72f, 45f, spin, 45f, r, g, b, 1f, emissive = 0.85f)
            }
        }
    }

    private fun drawCharacterShadow() {
        val heightAbove = (engine.playerY - engine.supportY).coerceAtLeast(0f)
        val scale = (1.15f - heightAbove * 0.11f).coerceIn(0.35f, 1.2f)
        val alpha = (0.42f - heightAbove * 0.05f).coerceIn(0.10f, 0.42f)
        drawMesh(
            cylMesh, engine.playerX, engine.supportY + 0.03f, 0f,
            scale, 0.04f, scale * 0.9f, 0f, 0f, 0f, 0.02f, 0.03f, 0.08f, alpha
        )
    }

    private fun drawPlayerCharacter() {
        val ch = engine.activeCharacter
        val skin = hexRgb(ch.skinColorHex)
        val jacket = hexRgb(ch.jacketColorHex)
        val pants = hexRgb(ch.pantsColorHex)
        val shoes = if (engine.hasPower(PowerUpType.SNEAKERS)) Triple(0.64f, 0.90f, 0.21f) else hexRgb(ch.shoeColorHex)
        val accent = hexRgb(ch.accentColorHex)
        val hair = hexRgb(ch.hairColorHex)

        val isPlaying = engine.phase == GamePhase.PLAYING
        val isMenu = engine.phase == GamePhase.MENU
        val blinkHidden = engine.invulnFlashTimer > 0f && ((engine.globalTime * 18f).toInt() % 2 == 0)
        if (blinkHidden) return

        val baseX = engine.playerX
        val baseY = engine.playerY
        val bank = engine.bankAngleDeg

        // Squat/slide compression
        val slideScaleY = if (engine.isSliding) 0.50f else 1f
        val crouchDrop = if (engine.isSliding) -0.15f else 0f
        val bob = when {
            isMenu -> sin(engine.globalTime * 3.0f) * 0.06f
            !engine.isGrounded -> 0f
            engine.isSliding -> 0f
            else -> abs(sin(engine.runAnimTime * 2f)) * 0.14f
        }

        val swing = when {
            isMenu -> sin(engine.globalTime * 2.2f) * 14f
            engine.hasPower(PowerUpType.JETPACK) -> 18f
            !engine.isGrounded -> 34f
            engine.isSliding -> 48f
            else -> sin(engine.runAnimTime * 2f) * 46f
        }

        val leanFwd = if (engine.isSliding) -28f else if (isPlaying) 14f else 0f

        // Legs
        val legY = baseY + (0.42f + crouchDrop) * slideScaleY + bob * 0.5f
        drawMesh(boxMesh, baseX - 0.19f, legY, sin(Math.toRadians(swing.toDouble())).toFloat() * 0.22f,
            0.24f, 0.62f * slideScaleY, 0.24f, swing, 0f, bank * 0.4f, pants.first, pants.second, pants.third, 1f)
        drawMesh(boxMesh, baseX + 0.19f, legY, -sin(Math.toRadians(swing.toDouble())).toFloat() * 0.22f,
            0.24f, 0.62f * slideScaleY, 0.24f, -swing, 0f, bank * 0.4f, pants.first, pants.second, pants.third, 1f)

        // Shoes (glow bright lime if Super Sneakers active!)
        val shoeEmissive = if (engine.hasPower(PowerUpType.SNEAKERS)) 0.65f else 0.05f
        val shoeY = baseY + (0.14f + crouchDrop) * slideScaleY
        drawMesh(boxMesh, baseX - 0.19f, shoeY, sin(Math.toRadians(swing.toDouble())).toFloat() * 0.34f - 0.06f,
            0.27f, 0.20f, 0.42f, swing * 0.6f, 0f, bank * 0.3f, shoes.first, shoes.second, shoes.third, 1f, emissive = shoeEmissive)
        drawMesh(boxMesh, baseX + 0.19f, shoeY, -sin(Math.toRadians(swing.toDouble())).toFloat() * 0.34f - 0.06f,
            0.27f, 0.20f, 0.42f, -swing * 0.6f, 0f, bank * 0.3f, shoes.first, shoes.second, shoes.third, 1f, emissive = shoeEmissive)

        // Torso / Jacket
        val torsoY = baseY + (1.02f + crouchDrop) * slideScaleY + bob
        drawMesh(boxMesh, baseX, torsoY, 0f, 0.62f, 0.68f * slideScaleY, 0.36f, leanFwd, 0f, bank, jacket.first, jacket.second, jacket.third, 1f)
        // Jacket center stripe accent
        drawMesh(boxMesh, baseX, torsoY, -0.19f, 0.16f, 0.62f * slideScaleY, 0.05f, leanFwd, 0f, bank, accent.first, accent.second, accent.third, 1f, emissive = 0.25f)

        // Arms
        val armY = torsoY + 0.02f
        drawMesh(boxMesh, baseX - 0.42f, armY, -sin(Math.toRadians(swing.toDouble())).toFloat() * 0.20f,
            0.20f, 0.56f * slideScaleY, 0.20f, -swing * 0.9f, 0f, bank, jacket.first, jacket.second, jacket.third, 1f)
        drawMesh(boxMesh, baseX + 0.42f, armY, sin(Math.toRadians(swing.toDouble())).toFloat() * 0.20f,
            0.20f, 0.56f * slideScaleY, 0.20f, swing * 0.9f, 0f, bank, jacket.first, jacket.second, jacket.third, 1f)

        // Backpack OR active roaring Jetpack!
        if (engine.hasPower(PowerUpType.JETPACK)) {
            drawMesh(cylMesh, baseX - 0.18f, torsoY, 0.30f, 0.24f, 0.66f, 0.24f, leanFwd, 0f, bank, 1f, 0.44f, 0.26f, 1f, emissive = 0.4f)
            drawMesh(cylMesh, baseX + 0.18f, torsoY, 0.30f, 0.24f, 0.66f, 0.24f, leanFwd, 0f, bank, 1f, 0.44f, 0.26f, 1f, emissive = 0.4f)
            val flicker = 0.5f + 0.35f * sin(engine.globalTime * 48f)
            drawMesh(sphereMesh, baseX - 0.18f, torsoY - 0.52f, 0.34f, 0.26f, flicker, 0.26f, 0f, 0f, 0f, 1f, 0.72f, 0.15f, 0.95f, emissive = 0.9f)
            drawMesh(sphereMesh, baseX + 0.18f, torsoY - 0.52f, 0.34f, 0.26f, flicker, 0.26f, 0f, 0f, 0f, 1f, 0.72f, 0.15f, 0.95f, emissive = 0.9f)
        } else if (ch.hasBackpack) {
            drawMesh(boxMesh, baseX, torsoY + 0.04f, 0.26f, 0.44f, 0.48f * slideScaleY, 0.22f, leanFwd, 0f, bank, accent.first, accent.second, accent.third, 1f)
        }

        // Flowing Scarf / Cape
        if (ch.hasCape) {
            val flutter = sin(engine.globalTime * 11f) * 14f + (if (isPlaying) 30f else 8f)
            drawMesh(boxMesh, baseX, torsoY - 0.12f, 0.34f, 0.60f, 0.88f * slideScaleY, 0.06f, flutter, 0f, bank * 1.1f, accent.first, accent.second, accent.third, 0.96f, emissive = 0.18f)
        } else if (ch.hasScarf) {
            val flutter = sin(engine.globalTime * 12f) * 12f + (if (isPlaying) 24f else 6f)
            drawMesh(boxMesh, baseX + 0.16f, torsoY + 0.24f, 0.28f, 0.18f, 0.54f * slideScaleY, 0.08f, flutter, 0f, bank, accent.first, accent.second, accent.third, 1f)
        }

        // Head
        val headY = baseY + (1.60f + crouchDrop) * slideScaleY + bob
        drawMesh(sphereMesh, baseX, headY, 0f, 0.52f, 0.52f, 0.52f, 0f, 0f, bank * 0.5f, skin.first, skin.second, skin.third, 1f)

        // Hair base & character-specific HeadGear!
        when (ch.headGear) {
            HeadGearStyle.CAP -> {
                drawMesh(sphereMesh, baseX, headY + 0.09f, 0.02f, 0.56f, 0.36f, 0.56f, 0f, 0f, bank * 0.5f, accent.first, accent.second, accent.third, 1f)
                drawMesh(boxMesh, baseX, headY + 0.06f, 0.28f, 0.42f, 0.08f, 0.26f, 0f, 0f, bank * 0.5f, accent.first, accent.second, accent.third, 1f)
            }
            HeadGearStyle.HEADBAND -> {
                drawMesh(sphereMesh, baseX, headY + 0.10f, 0.04f, 0.56f, 0.40f, 0.56f, 0f, 0f, bank * 0.5f, hair.first, hair.second, hair.third, 1f)
                drawMesh(cylMesh, baseX, headY + 0.06f, 0f, 0.58f, 0.12f, 0.58f, 0f, 0f, bank * 0.5f, accent.first, accent.second, accent.third, 1f, emissive = 0.25f)
            }
            HeadGearStyle.BEANIE -> {
                drawMesh(sphereMesh, baseX, headY + 0.14f, 0f, 0.58f, 0.46f, 0.58f, 0f, 0f, bank * 0.5f, accent.first, accent.second, accent.third, 1f)
                drawMesh(sphereMesh, baseX, headY + 0.36f, 0f, 0.18f, 0.18f, 0.18f, 0f, 0f, bank * 0.5f, 1f, 0.92f, 0.3f, 1f)
            }
            HeadGearStyle.HELMET -> {
                drawMesh(sphereMesh, baseX, headY + 0.04f, 0f, 0.62f, 0.60f, 0.62f, 0f, 0f, bank * 0.5f, jacket.first, jacket.second, jacket.third, 1f)
                drawMesh(boxMesh, baseX, headY + 0.04f, -0.26f, 0.44f, 0.24f, 0.14f, 0f, 0f, bank * 0.5f, accent.first, accent.second, accent.third, 1f, emissive = 0.55f)
            }
            HeadGearStyle.CROWN -> {
                drawMesh(sphereMesh, baseX, headY + 0.10f, 0.04f, 0.54f, 0.38f, 0.54f, 0f, 0f, bank * 0.5f, hair.first, hair.second, hair.third, 1f)
                drawMesh(cylMesh, baseX, headY + 0.28f, 0f, 0.48f, 0.18f, 0.48f, 0f, 0f, bank * 0.5f, 1f, 0.82f, 0.22f, 1f, emissive = 0.5f)
            }
            HeadGearStyle.HOOD -> {
                drawMesh(boxMesh, baseX, headY + 0.05f, 0.04f, 0.62f, 0.56f, 0.62f, 0f, 0f, bank * 0.5f, jacket.first, jacket.second, jacket.third, 1f)
            }
            HeadGearStyle.VISOR -> {
                drawMesh(sphereMesh, baseX, headY + 0.10f, 0.04f, 0.54f, 0.38f, 0.54f, 0f, 0f, bank * 0.5f, hair.first, hair.second, hair.third, 1f)
                drawMesh(boxMesh, baseX, headY + 0.03f, -0.26f, 0.48f, 0.18f, 0.12f, 0f, 0f, bank * 0.5f, accent.first, accent.second, accent.third, 1f, emissive = 0.7f)
            }
            HeadGearStyle.TURBAN_SCARF -> {
                drawMesh(sphereMesh, baseX, headY + 0.12f, 0f, 0.60f, 0.42f, 0.60f, 0f, 0f, bank * 0.5f, accent.first, accent.second, accent.third, 1f)
            }
            HeadGearStyle.SPIKY_HAIR -> {
                drawMesh(sphereMesh, baseX, headY + 0.12f, 0.04f, 0.56f, 0.40f, 0.56f, 0f, 0f, bank * 0.5f, hair.first, hair.second, hair.third, 1f)
                drawMesh(boxMesh, baseX, headY + 0.30f, -0.04f, 0.28f, 0.28f, 0.28f, 25f, 45f, 0f, hair.first, hair.second, hair.third, 1f)
            }
            HeadGearStyle.WINGS_BAND -> {
                drawMesh(sphereMesh, baseX, headY + 0.10f, 0.04f, 0.54f, 0.38f, 0.54f, 0f, 0f, bank * 0.5f, hair.first, hair.second, hair.third, 1f)
                drawMesh(boxMesh, baseX - 0.34f, headY + 0.16f, 0.06f, 0.32f, 0.16f, 0.08f, 0f, 0f, 28f, accent.first, accent.second, accent.third, 1f, emissive = 0.45f)
                drawMesh(boxMesh, baseX + 0.34f, headY + 0.16f, 0.06f, 0.32f, 0.16f, 0.08f, 0f, 0f, -28f, accent.first, accent.second, accent.third, 1f, emissive = 0.45f)
            }
        }

        // In Menu mode draw subtle smiling eyes facing camera (+Z) or glowing front visor!
        if (isMenu) {
            if (ch.headGear == HeadGearStyle.HELMET || ch.headGear == HeadGearStyle.VISOR) {
                drawMesh(boxMesh, baseX, headY + 0.03f, 0.26f, 0.46f, 0.19f, 0.12f, 0f, 0f, bank * 0.5f, accent.first, accent.second, accent.third, 1f, emissive = 0.72f)
            } else {
                drawMesh(sphereMesh, baseX - 0.11f, headY + 0.02f, 0.24f, 0.08f, 0.08f, 0.06f, 0f, 0f, 0f, 0.08f, 0.08f, 0.12f, 1f)
                drawMesh(sphereMesh, baseX + 0.11f, headY + 0.02f, 0.24f, 0.08f, 0.08f, 0.06f, 0f, 0f, 0f, 0.08f, 0.08f, 0.12f, 1f)
            }
        }

        // Active Power-Up Auras on Character
        if (engine.hasPower(PowerUpType.SHIELD)) {
            val pulse = 2.15f + sin(engine.globalTime * 8f) * 0.1f
            drawMesh(sphereMesh, baseX, baseY + 1.0f * slideScaleY, 0f, pulse, pulse * slideScaleY, pulse, 0f, 0f, 0f, 0.22f, 0.74f, 0.97f, 0.30f, emissive = 0.75f)
        }
        if (engine.hasPower(PowerUpType.MAGNET)) {
            val rot = (engine.globalTime * 220f) % 360f
            drawMesh(cylMesh, baseX, baseY + 1.15f, 0f, 1.9f, 0.08f, 1.9f, 12f, rot, 0f, 0.75f, 0.52f, 0.99f, 0.45f, emissive = 0.8f)
        }
        if (engine.hasPower(PowerUpType.SPEED_BURST)) {
            val pulse = 1.65f + sin(engine.globalTime * 22f) * 0.14f
            drawMesh(sphereMesh, baseX, baseY + 1.0f * slideScaleY, 0f, pulse, pulse * 1.15f, pulse, 0f, 0f, 0f, 1f, 0.86f, 0.18f, 0.26f, emissive = 0.95f)
        }
    }

    private fun drawMesh(
        mesh: GlMesh,
        x: Float, y: Float, z: Float,
        sx: Float, sy: Float, sz: Float,
        rx: Float, ry: Float, rz: Float,
        r: Float, g: Float, b: Float, a: Float,
        textureId: Int = 0,
        uvScaleX: Float = 1f,
        uvScaleY: Float = 1f,
        uvOffsetY: Float = 0f,
        emissive: Float = 0f
    ) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, y, z)
        if (ry != 0f) Matrix.rotateM(modelMatrix, 0, ry, 0f, 1f, 0f)
        if (rx != 0f) Matrix.rotateM(modelMatrix, 0, rx, 1f, 0f, 0f)
        if (rz != 0f) Matrix.rotateM(modelMatrix, 0, rz, 0f, 0f, 1f)
        Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)

        GLES20.glUniformMatrix4fv(worldShader.uModelMatrix, 1, false, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(worldShader.uMvpMatrix, 1, false, mvpMatrix, 0)
        GLES20.glUniform4f(worldShader.uColor, r, g, b, a)
        GLES20.glUniform2f(worldShader.uUvScale, uvScaleX, uvScaleY)
        GLES20.glUniform2f(worldShader.uUvOffset, 0f, uvOffsetY)
        GLES20.glUniform1f(worldShader.uEmissive, emissive)

        if (textureId != 0) {
            GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, textureId)
            GLES20.glUniform1f(worldShader.uUseTexture, 1f)
        } else {
            GLES20.glUniform1f(worldShader.uUseTexture, 0f)
        }

        mesh.draw(worldShader)
    }

    private fun hexRgb(hex: Long): Triple<Float, Float, Float> {
        val r = ((hex shr 16) and 0xFF) / 255f
        val g = ((hex shr 8) and 0xFF) / 255f
        val b = (hex and 0xFF) / 255f
        return Triple(r, g, b)
    }

    private fun lerp3(
        r1: Float, g1: Float, b1: Float,
        r2: Float, g2: Float, b2: Float,
        t: Float
    ): Triple<Float, Float, Float> = Triple(
        r1 + (r2 - r1) * t,
        g1 + (g2 - g1) * t,
        b1 + (b2 - b1) * t
    )
}
