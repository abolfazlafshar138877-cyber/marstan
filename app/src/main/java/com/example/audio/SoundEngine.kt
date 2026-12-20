package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.example.data.SpecialFoodType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Complete procedural audio synthesizer for MARSTAN.
 * Generates 100% original royalty-free waveforms in memory (zero copyrighted audio).
 * Supports independent master mute, SFX volume, and background music volume/toggle
 * with throttling to prevent excessive overlapping playback on Android devices.
 */
class SoundEngine(context: Context) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    var masterMuted: Boolean = false
        set(value) {
            field = value
            if (value) stopMusic() else if (musicEnabled && musicVolume > 0.01f) startMusicIfNeeded()
        }

    @Volatile
    var soundEnabled: Boolean = true

    @Volatile
    var soundVolume: Float = 0.85f

    @Volatile
    var musicEnabled: Boolean = true
        set(value) {
            field = value
            if (value && !masterMuted && musicVolume > 0.01f) startMusicIfNeeded() else stopMusic()
        }

    @Volatile
    var musicVolume: Float = 0.55f
        set(value) {
            field = value.coerceIn(0f, 1f)
            if (field <= 0.01f) stopMusic() else if (musicEnabled && !masterMuted) startMusicIfNeeded()
        }

    @Volatile
    var vibrationEnabled: Boolean = true

    private val sampleRate = 22050
    private var lastFoodSoundMs = 0L
    private var lastGrowSoundMs = 0L
    private var lastBoostSoundMs = 0L
    private var lastCoinSoundMs = 0L
    private var lastMenuSoundMs = 0L
    private var musicJob: Job? = null

    // Pre-synthesized original SFX buffers
    private val eatPcmA = generateToneBurst(520.0, 820.0, 68, 0.24f)
    private val eatPcmB = generateToneBurst(600.0, 960.0, 68, 0.24f)
    private val eatBigPcm = generateToneBurst(460.0, 1080.0, 110, 0.30f)
    private val specialGoldenPcm = generateArpeggio(doubleArrayOf(659.25, 880.0, 1174.66), 190, 0.28f)
    private val specialRarePcm = generateArpeggio(doubleArrayOf(783.99, 1046.5, 1318.5), 210, 0.28f)
    private val specialEnergyPcm = generateToneBurst(380.0, 1340.0, 180, 0.29f)
    private val specialBonusPcm = generateArpeggio(doubleArrayOf(523.25, 659.25, 783.99, 1046.5, 1318.5), 290, 0.29f)
    private val growPcm = generateToneBurst(340.0, 560.0, 95, 0.20f)
    private val coinPcm = generateTwoTone(880.0, 1320.0, 130, 0.28f)
    private val powerUpPcm = generateArpeggio(doubleArrayOf(523.25, 659.25, 783.99, 1046.5), 260, 0.26f)
    private val abilityPcm = generateArpeggio(doubleArrayOf(440.0, 659.25, 880.0, 1318.5), 230, 0.28f)
    private val missionPcm = generateArpeggio(doubleArrayOf(587.33, 739.99, 880.0, 1174.66), 340, 0.28f)
    private val achievementPcm = generateArpeggio(doubleArrayOf(523.25, 659.25, 783.99, 1046.5, 1567.98), 440, 0.30f)
    private val boostStartPcm = generateToneBurst(220.0, 480.0, 115, 0.22f)
    private val boostPcm = generateToneBurst(180.0, 240.0, 55, 0.08f)
    private val buttonPcm = generateToneBurst(480.0, 640.0, 42, 0.16f)
    private val menuOpenPcm = generateTwoTone(420.0, 620.0, 90, 0.18f)
    private val menuClosePcm = generateTwoTone(580.0, 390.0, 90, 0.16f)
    private val purchaseSuccessPcm = generateArpeggio(doubleArrayOf(659.25, 880.0, 1046.5, 1318.5), 320, 0.30f)
    private val purchaseFailPcm = generateTwoTone(280.0, 190.0, 150, 0.22f)
    private val matchEndPcm = generateArpeggio(doubleArrayOf(440.0, 523.25, 659.25, 587.33, 880.0), 460, 0.26f)
    private val deathPcm = generateDeathSweep()

    private val vibrator: Vibrator? = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vm?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    } catch (_: Exception) {
        null
    }

    init {
        if (canPlayMusic()) startMusicIfNeeded()
    }

    fun playFood(isBig: Boolean = false) {
        if (!canPlaySfx()) return
        val now = System.currentTimeMillis()
        if (!isBig && now - lastFoodSoundMs < 85L) return
        lastFoodSoundMs = now
        playPcm(if (isBig) eatBigPcm else if (Random.nextBoolean()) eatPcmA else eatPcmB)
    }

    fun playSpecialFood(type: SpecialFoodType) {
        if (!canPlaySfx()) return
        val now = System.currentTimeMillis()
        if (now - lastFoodSoundMs < 55L) return
        lastFoodSoundMs = now
        val pcm = when (type) {
            SpecialFoodType.GOLDEN -> specialGoldenPcm
            SpecialFoodType.RARE -> specialRarePcm
            SpecialFoodType.ENERGY -> specialEnergyPcm
            SpecialFoodType.BONUS -> specialBonusPcm
            SpecialFoodType.NONE -> eatBigPcm
        }
        playPcm(pcm)
        vibrate(28L, 95)
    }

    fun playGrow() {
        if (!canPlaySfx()) return
        val now = System.currentTimeMillis()
        if (now - lastGrowSoundMs < 420L) return
        lastGrowSoundMs = now
        playPcm(growPcm)
    }

    fun playCoin() {
        if (!canPlaySfx()) return
        val now = System.currentTimeMillis()
        if (now - lastCoinSoundMs < 75L) return
        lastCoinSoundMs = now
        playPcm(coinPcm)
    }

    fun playPowerUp() {
        if (canPlaySfx()) playPcm(powerUpPcm)
        vibrate(45L, 120)
    }

    fun playAbility() {
        if (canPlaySfx()) playPcm(abilityPcm)
        vibrate(55L, 145)
    }

    fun playMissionComplete() {
        if (canPlaySfx()) playPcm(missionPcm)
        vibrate(60L, 130)
    }

    fun playAchievement() {
        if (canPlaySfx()) playPcm(achievementPcm)
        vibrate(85L, 160)
    }

    fun playPurchaseSuccess() {
        if (canPlaySfx()) playPcm(purchaseSuccessPcm)
        vibrate(50L, 140)
    }

    fun playPurchaseFailed() {
        if (canPlaySfx()) playPcm(purchaseFailPcm)
        vibrate(36L, 100)
    }

    fun playBoostStart() {
        if (!canPlaySfx()) return
        val now = System.currentTimeMillis()
        if (now - lastBoostSoundMs < 180L) return
        lastBoostSoundMs = now
        playPcm(boostStartPcm)
    }

    fun playBoostTick() {
        if (!canPlaySfx()) return
        val now = System.currentTimeMillis()
        if (now - lastBoostSoundMs < 190L) return
        lastBoostSoundMs = now
        playPcm(boostPcm)
    }

    fun playButton() {
        if (!canPlaySfx()) return
        playPcm(buttonPcm)
    }

    fun playMenuOpen() {
        if (!canPlaySfx()) return
        val now = System.currentTimeMillis()
        if (now - lastMenuSoundMs < 90L) return
        lastMenuSoundMs = now
        playPcm(menuOpenPcm)
    }

    fun playMenuClose() {
        if (!canPlaySfx()) return
        val now = System.currentTimeMillis()
        if (now - lastMenuSoundMs < 90L) return
        lastMenuSoundMs = now
        playPcm(menuClosePcm)
    }

    fun playMatchEnd() {
        if (canPlaySfx()) playPcm(matchEndPcm)
    }

    fun playDeath() {
        if (canPlaySfx()) playPcm(deathPcm)
        vibrate(190L, 200)
    }

    fun vibrateLight() {
        vibrate(24L, 70)
    }

    private fun canPlaySfx(): Boolean = !masterMuted && soundEnabled && soundVolume > 0.01f
    private fun canPlayMusic(): Boolean = !masterMuted && musicEnabled && musicVolume > 0.01f

    private fun startMusicIfNeeded() {
        if (musicJob?.isActive == true) return
        musicJob = scope.launch {
            val notes = doubleArrayOf(196.0, 246.94, 293.66, 220.0, 261.63, 329.63, 246.94, 196.0)
            var idx = 0
            while (isActive && canPlayMusic()) {
                val vol = (musicVolume * 0.085f).coerceIn(0f, 0.085f)
                if (vol > 0.004f) {
                    val pcm = generateSoftPad(notes[idx % notes.size], 920, vol)
                    playPcmRaw(pcm)
                }
                idx++
                delay(960L)
            }
        }
    }

    private fun stopMusic() {
        musicJob?.cancel()
        musicJob = null
    }

    private fun vibrate(durationMs: Long, amplitude: Int) {
        if (!vibrationEnabled) return
        val vib = vibrator ?: return
        if (!vib.hasVibrator()) return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vib.vibrate(VibrationEffect.createOneShot(durationMs, amplitude))
            } else {
                @Suppress("DEPRECATION")
                vib.vibrate(durationMs)
            }
        } catch (_: Exception) {
        }
    }

    private fun playPcm(samples: ShortArray) {
        val scale = soundVolume.coerceIn(0f, 1f)
        if (scale <= 0.01f || masterMuted) return
        scope.launch {
            val scaled = if (scale >= 0.98f) samples else ShortArray(samples.size) { i ->
                (samples[i] * scale).toInt().toShort()
            }
            playPcmRaw(scaled)
        }
    }

    private fun playPcmRaw(samples: ShortArray) {
        var track: AudioTrack? = null
        try {
            val byteSize = samples.size * 2
            track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(byteSize)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            track.write(samples, 0, samples.size)
            track.play()
            val sleepMs = (samples.size * 1000L / sampleRate) + 30L
            Thread.sleep(sleepMs)
        } catch (_: Exception) {
        } finally {
            try {
                track?.stop()
                track?.release()
            } catch (_: Exception) {
            }
        }
    }

    private fun generateToneBurst(freqStart: Double, freqEnd: Double, durationMs: Int, volume: Float): ShortArray {
        val count = (sampleRate * durationMs) / 1000
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / count
            val freq = freqStart + (freqEnd - freqStart) * t
            phase += 2.0 * PI * freq / sampleRate
            val env = sin(PI * t) * exp(-t * 2.1)
            out[i] = (sin(phase) * env * volume * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun generateTwoTone(f1: Double, f2: Double, durationMs: Int, volume: Float): ShortArray {
        val count = (sampleRate * durationMs) / 1000
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / count
            val freq = if (t < 0.45) f1 else f2
            phase += 2.0 * PI * freq / sampleRate
            val env = sin(PI * t) * exp(-t * 1.4)
            out[i] = (sin(phase) * env * volume * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun generateArpeggio(freqs: DoubleArray, durationMs: Int, volume: Float): ShortArray {
        val count = (sampleRate * durationMs) / 1000
        val out = ShortArray(count)
        var phase = 0.0
        val seg = count / freqs.size.coerceAtLeast(1)
        for (i in 0 until count) {
            val fi = (i / seg).coerceIn(0, freqs.lastIndex)
            val localT = (i % seg).toDouble() / seg
            phase += 2.0 * PI * freqs[fi] / sampleRate
            val env = sin(PI * localT) * exp(-localT * 0.8)
            out[i] = (sin(phase) * env * volume * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun generateSoftPad(freq: Double, durationMs: Int, volume: Float): ShortArray {
        val count = (sampleRate * durationMs) / 1000
        val out = ShortArray(count)
        var p1 = 0.0
        var p2 = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / count
            p1 += 2.0 * PI * freq / sampleRate
            p2 += 2.0 * PI * (freq * 1.5) / sampleRate
            val env = sin(PI * t)
            val wave = (sin(p1) * 0.72 + sin(p2) * 0.28) * env * volume
            out[i] = (wave * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun generateDeathSweep(): ShortArray {
        val count = (sampleRate * 420) / 1000
        val out = ShortArray(count)
        var p1 = 0.0
        var p2 = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / count
            p1 += 2.0 * PI * (360.0 * (1.0 - 0.78 * t)) / sampleRate
            p2 += 2.0 * PI * (210.0 * (1.0 - 0.65 * t)) / sampleRate
            val env = (1.0 - t) * exp(-t * 1.6)
            val wave = (sin(p1) * 0.65 + sin(p2) * 0.35) * env * 0.34
            out[i] = (wave * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    fun release() {
        stopMusic()
        scope.cancel()
    }
}
