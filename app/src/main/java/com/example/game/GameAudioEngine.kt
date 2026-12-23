package com.example.game

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

class GameAudioEngine(context: Context) {

    private val appContext = context.applicationContext
    private val sampleRate = 22050
    private val sfxExecutor = Executors.newCachedThreadPool()

    @Volatile
    var musicEnabled: Boolean = true
        set(value) {
            field = value
            if (!value) pauseMusic() else if (wantMusicPlaying) startMusic()
        }

    @Volatile
    var sfxEnabled: Boolean = true

    @Volatile
    var vibrationEnabled: Boolean = true

    @Volatile
    private var speedIntensity: Float = 0f // 0..1 as game accelerates

    @Volatile
    private var wantMusicPlaying: Boolean = false

    @Volatile
    private var isInMenuMode: Boolean = true

    private val musicRunning = AtomicBoolean(false)
    private var musicThread: Thread? = null

    private var coinStreak = 0
    private var lastCoinTimeMs = 0L

    private val vibrator: Vibrator? = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val mgr = appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            mgr?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }.getOrNull()

    fun setMenuMode(inMenu: Boolean) {
        isInMenuMode = inMenu
        if (inMenu) speedIntensity = 0f
    }

    fun updateSpeedIntensity(value: Float) {
        speedIntensity = value.coerceIn(0f, 1f)
    }

    fun startMusic() {
        wantMusicPlaying = true
        if (!musicEnabled) return
        if (musicRunning.get()) return
        musicRunning.set(true)
        musicThread = Thread({ runMusicLoop() }, "EndlessRush-Music").apply {
            isDaemon = true
            priority = Thread.NORM_PRIORITY
            start()
        }
    }

    fun pauseMusic() {
        wantMusicPlaying = false
        musicRunning.set(false)
        musicThread?.interrupt()
        musicThread = null
    }

    fun release() {
        pauseMusic()
        sfxExecutor.shutdownNow()
    }

    private fun runMusicLoop() {
        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(2048)

        val track = runCatching {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.AudioFormatBuilderCompat.build(sampleRate)
                )
                .setBufferSizeInBytes(minBuf * 2)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
        }.getOrNull() ?: run {
            musicRunning.set(false)
            return
        }

        // Energetic Hijaz / Phrygian-inspired minor synth groove (distinct Persian arcade vibe!)
        val bassScale = floatArrayOf(
            146.83f, 146.83f, 155.56f, 146.83f, // D3, D3, Eb3, D3
            196.00f, 185.00f, 155.56f, 146.83f  // G3, F#3, Eb3, D3
        )
        val leadMelody = floatArrayOf(
            587.33f, 0f, 622.25f, 739.99f, 783.99f, 739.99f, 622.25f, 587.33f,
            466.16f, 0f, 587.33f, 622.25f, 739.99f, 0f, 880.00f, 783.99f,
            587.33f, 739.99f, 783.99f, 880.00f, 932.33f, 880.00f, 783.99f, 739.99f,
            622.25f, 587.33f, 466.16f, 587.33f, 739.99f, 622.25f, 587.33f, 0f
        )

        var step = 0
        var phaseBass = 0.0
        var phaseLead = 0.0
        var phasePad = 0.0
        var noiseSeed = 1337

        try {
            track.play()
            while (musicRunning.get() && musicEnabled && !Thread.currentThread().isInterrupted) {
                val intensity = if (isInMenuMode) 0f else speedIntensity
                // Dynamic tempo scales smoothly from 124 BPM (menu/start) to 164 BPM (high speed!)
                val bpm = 124f + intensity * 40f
                val stepSeconds = (60f / bpm) / 4f // 16th notes
                val samples = (sampleRate * stepSeconds).toInt().coerceIn(512, 8192)
                val pcm = ShortArray(samples)

                val bassFreq = bassScale[(step / 4) % bassScale.size]
                val leadFreq = leadMelody[step % leadMelody.size]
                val isKick = step % 4 == 0
                val isOffHat = step % 2 == 1
                val isSnare = (step % 8 == 4) && !isInMenuMode
                val isMenuSoft = isInMenuMode
                val masterVol = if (isMenuSoft) 0.14f else (0.20f + intensity * 0.07f)

                for (i in 0 until samples) {
                    val t = i.toFloat() / samples
                    var s = 0f

                    // Kick drum
                    if (isKick) {
                        val kickEnv = exp(-t * 9.0).toFloat()
                        val kickPitch = 52f + 110f * exp(-t * 14.0).toFloat()
                        s += sin(2.0 * PI * kickPitch * (i.toDouble() / sampleRate)).toFloat() * kickEnv * 0.85f
                    }

                    // Snare / clap on beats 2 & 4 during gameplay
                    if (isSnare) {
                        noiseSeed = noiseSeed * 1664525 + 1013904223
                        val n = ((noiseSeed ushr 16) and 0x7FFF) / 16384f - 1f
                        s += n * exp(-t * 11.0).toFloat() * (0.26f + intensity * 0.12f)
                    }

                    // Crisp hi-hat pulse
                    if (isOffHat && (!isMenuSoft || step % 4 == 2)) {
                        noiseSeed = noiseSeed * 1664525 + 1013904223
                        val n = ((noiseSeed ushr 16) and 0x7FFF) / 16384f - 1f
                        s += n * exp(-t * 24.0).toFloat() * (0.12f + intensity * 0.12f)
                    }

                    // Pumping synth bass
                    val bassEnv = if (step % 2 == 0) (1f - t * 0.45f) else (0.75f - t * 0.35f)
                    phaseBass += 2.0 * PI * bassFreq / sampleRate
                    val bassWave = sin(phaseBass).toFloat() * 0.7f + sin(phaseBass * 2.0).toFloat() * 0.25f
                    s += bassWave * bassEnv * (if (isMenuSoft) 0.22f else 0.38f)

                    // Bright lead melody
                    if (leadFreq > 0f) {
                        val leadEnv = exp(-t * (if (isMenuSoft) 4.0 else 3.2)).toFloat()
                        phaseLead += 2.0 * PI * leadFreq / sampleRate
                        val leadWave = sin(phaseLead).toFloat() * 0.65f +
                            sin(phaseLead * 2.0).toFloat() * 0.20f +
                            (if (intensity > 0.35f) sin(phaseLead * 3.0).toFloat() * 0.12f * intensity else 0f)
                        s += leadWave * leadEnv * (if (isMenuSoft) 0.18f else (0.25f + intensity * 0.10f))
                    }

                    // Warm atmospheric fifth shimmer at higher speeds
                    if (intensity > 0.2f || isMenuSoft) {
                        phasePad += 2.0 * PI * (bassFreq * 3.0) / sampleRate
                        s += sin(phasePad).toFloat() * (0.04f + intensity * 0.04f)
                    }

                    val sampleVal = (s * masterVol * 32767f).toInt().coerceIn(-32767, 32767)
                    pcm[i] = sampleVal.toShort()
                }

                track.write(pcm, 0, pcm.size)
                step++
            }
        } catch (_: Throwable) {
            // Safe exit on interruption or device audio loss
        } finally {
            runCatching { track.stop() }
            runCatching { track.release() }
            musicRunning.set(false)
        }
    }

    fun playCoin() {
        if (!sfxEnabled) return
        val now = System.currentTimeMillis()
        coinStreak = if (now - lastCoinTimeMs < 550L) (coinStreak + 1).coerceAtMost(8) else 0
        lastCoinTimeMs = now
        val baseFreq = 784f + coinStreak * 55f
        playToneAsync(durationMs = 110) { t ->
            val freq = if (t < 0.45f) baseFreq else baseFreq * 1.335f
            val env = exp(-t * 5.0).toFloat()
            sin(2.0 * PI * freq * (t * 0.11)).toFloat() * env * 0.48f
        }
    }

    fun playJump() {
        if (!sfxEnabled) return
        vibrateShort(18)
        playToneAsync(durationMs = 160) { t ->
            val freq = 220f + 520f * t
            val env = (1f - t) * exp(-t * 1.8).toFloat()
            sin(2.0 * PI * freq * (t * 0.16)).toFloat() * env * 0.42f
        }
    }

    fun playSlide() {
        if (!sfxEnabled) return
        vibrateShort(14)
        var seed = 4242
        playToneAsync(durationMs = 170) { t ->
            seed = seed * 1664525 + 1013904223
            val noise = ((seed ushr 16) and 0x7FFF) / 16384f - 1f
            val freq = 280f - 140f * t
            val env = sin(t * PI).toFloat()
            (sin(2.0 * PI * freq * (t * 0.17)).toFloat() * 0.4f + noise * 0.25f) * env * 0.35f
        }
    }

    fun playLaneSwitch() {
        if (!sfxEnabled) return
        playToneAsync(durationMs = 70) { t ->
            val freq = 340f + 160f * sin(t * PI).toFloat()
            sin(2.0 * PI * freq * (t * 0.07)).toFloat() * (1f - t) * 0.20f
        }
    }

    fun playPowerUp() {
        if (!sfxEnabled) return
        vibrateShort(42)
        playToneAsync(durationMs = 360) { t ->
            val note = when {
                t < 0.25f -> 523.25f
                t < 0.50f -> 659.25f
                t < 0.75f -> 783.99f
                else -> 1046.50f
            }
            val env = (1f - t * 0.65f)
            (sin(2.0 * PI * note * (t * 0.36)).toFloat() * 0.7f +
                sin(2.0 * PI * note * 1.5 * (t * 0.36)).toFloat() * 0.2f) * env * 0.45f
        }
    }

    fun playShieldBreak() {
        if (!sfxEnabled) return
        vibrateShort(70)
        var seed = 9191
        playToneAsync(durationMs = 280) { t ->
            seed = seed * 1664525 + 1013904223
            val noise = ((seed ushr 16) and 0x7FFF) / 16384f - 1f
            val freq = 920f - 620f * t
            val env = exp(-t * 4.2).toFloat()
            (sin(2.0 * PI * freq * (t * 0.28)).toFloat() * 0.5f + noise * 0.45f) * env * 0.55f
        }
    }

    fun playCrash() {
        if (!sfxEnabled) return
        vibrateCrash()
        var seed = 777
        playToneAsync(durationMs = 420) { t ->
            seed = seed * 1664525 + 1013904223
            val noise = ((seed ushr 16) and 0x7FFF) / 16384f - 1f
            val freq = 180f * exp(-t * 3.0).toFloat() + 45f
            val env = exp(-t * 3.5).toFloat()
            (sin(2.0 * PI * freq * (t * 0.42)).toFloat() * 0.7f + noise * 0.5f) * env * 0.65f
        }
    }

    fun playButtonClick() {
        if (!sfxEnabled) return
        playToneAsync(durationMs = 55) { t ->
            sin(2.0 * PI * (560f + 180f * t) * (t * 0.055)).toFloat() * (1f - t) * 0.24f
        }
    }

    fun playRewardFanfare() {
        if (!sfxEnabled) return
        vibrateShort(35)
        playToneAsync(durationMs = 460) { t ->
            val note = when {
                t < 0.22f -> 587.33f
                t < 0.44f -> 739.99f
                t < 0.66f -> 880.00f
                else -> 1174.66f
            }
            val env = exp(-t * 2.2).toFloat()
            sin(2.0 * PI * note * (t * 0.46)).toFloat() * env * 0.45f
        }
    }

    private fun vibrateShort(ms: Long) {
        if (!vibrationEnabled) return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(ms)
            }
        }
    }

    private fun vibrateCrash() {
        if (!vibrationEnabled) return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 70, 40, 110), -1))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(180)
            }
        }
    }

    private fun playToneAsync(durationMs: Int, generator: (Float) -> Float) {
        runCatching {
            sfxExecutor.execute {
                val count = (sampleRate * durationMs) / 1000
                val pcm = ShortArray(count)
                for (i in 0 until count) {
                    val t = i.toFloat() / count.coerceAtLeast(1)
                    pcm[i] = (generator(t) * 32767f).toInt().coerceIn(-32767, 32767).toShort()
                }
                val track = runCatching {
                    AudioTrack.Builder()
                        .setAudioAttributes(
                            AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_GAME)
                                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                                .build()
                        )
                        .setAudioFormat(AudioFormat.AudioFormatBuilderCompat.build(sampleRate))
                        .setBufferSizeInBytes(pcm.size * 2)
                        .setTransferMode(AudioTrack.MODE_STATIC)
                        .build()
                }.getOrNull() ?: return@execute
                runCatching {
                    track.write(pcm, 0, pcm.size)
                    track.play()
                    Thread.sleep(durationMs.toLong() + 30L)
                }
                runCatching { track.stop() }
                runCatching { track.release() }
            }
        }
    }

    private object AudioFormat {
        const val CHANNEL_OUT_MONO = android.media.AudioFormat.CHANNEL_OUT_MONO
        const val ENCODING_PCM_16BIT = android.media.AudioFormat.ENCODING_PCM_16BIT
        object AudioFormatBuilderCompat {
            fun build(rate: Int): android.media.AudioFormat =
                android.media.AudioFormat.Builder()
                    .setEncoding(ENCODING_PCM_16BIT)
                    .setSampleRate(rate)
                    .setChannelMask(CHANNEL_OUT_MONO)
                    .build()
        }
    }
}
