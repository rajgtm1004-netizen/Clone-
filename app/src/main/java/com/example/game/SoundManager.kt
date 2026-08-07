package com.example.game

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.util.Log
import kotlinx.coroutines.*
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.sin

object SoundManager {
    private val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
    private var musicJob: Job? = null
    private var sfxEnabled = true
    private var musicEnabled = true

    private val activeTrackCount = AtomicInteger(0)
    private const val MAX_CONCURRENT_TRACKS = 6

    fun setSettings(sfx: Boolean, music: Boolean) {
        sfxEnabled = sfx
        musicEnabled = music
        if (!musicEnabled) {
            stopMusic()
        } else if (musicJob == null || musicJob?.isActive == false) {
            startMusic()
        }
    }

    fun playLaser() {
        if (!sfxEnabled) return
        scope.launch {
            try {
                // Descending synthesizer frequency for sci-fi laser effect
                val sampleRate = 22050
                val duration = 0.15f
                val numSamples = (duration * sampleRate).toInt()
                val buffer = ShortArray(numSamples)
                for (i in 0 until numSamples) {
                    val t = i.toFloat() / sampleRate
                    // Frequency sweeps from 1200Hz down to 300Hz
                    val freq = 1200f - (t / duration) * 900f
                    val angle = 2.0 * Math.PI * freq * t
                    val sampleValue = (sin(angle) * 32767 * (1.0 - t / duration)).toInt()
                    buffer[i] = sampleValue.coerceIn(-32768, 32767).toShort()
                }
                playBuffer(buffer, sampleRate)
            } catch (e: Exception) {
                Log.e("SoundManager", "Err laser", e)
            }
        }
    }

    fun playExplosion() {
        if (!sfxEnabled) return
        scope.launch {
            try {
                // Low frequency noise-like sound for explosions
                val sampleRate = 22050
                val duration = 0.45f
                val numSamples = (duration * sampleRate).toInt()
                val buffer = ShortArray(numSamples)
                var randomState = 123456789L
                for (i in 0 until numSamples) {
                    val t = i.toFloat() / sampleRate
                    // Sweeping low frequencies mixed with random noise for explosive rumble
                    randomState = (randomState * 1103515245L + 12345L) and 0x7fffffffL
                    val noise = ((randomState % 65536) - 32768).toDouble() / 32768.0
                    val freq = 120f - (t / duration) * 100f
                    val angle = 2.0 * Math.PI * freq * t
                    val tone = sin(angle)
                    val combined = (tone * 0.4 + noise * 0.6) * 32767 * (1.0 - t / duration)
                    buffer[i] = combined.toInt().coerceIn(-32768, 32767).toShort()
                }
                playBuffer(buffer, sampleRate)
            } catch (e: Exception) {
                Log.e("SoundManager", "Err explosion", e)
            }
        }
    }

    fun playShot() {
        if (!sfxEnabled) return
        scope.launch {
            try {
                // Quick burst of high-frequency decay
                val sampleRate = 22050
                val duration = 0.08f
                val numSamples = (duration * sampleRate).toInt()
                val buffer = ShortArray(numSamples)
                var randomState = 987654321L
                for (i in 0 until numSamples) {
                    val t = i.toFloat() / sampleRate
                    randomState = (randomState * 1103515245L + 12345L) and 0x7fffffffL
                    val noise = ((randomState % 65536) - 32768).toDouble() / 32768.0
                    val sampleValue = (noise * 0.8 * 32767 * (1.0 - t / duration)).toInt()
                    buffer[i] = sampleValue.coerceIn(-32768, 32767).toShort()
                }
                playBuffer(buffer, sampleRate)
            } catch (e: Exception) {
                Log.e("SoundManager", "Err shot", e)
            }
        }
    }

    fun playJump() {
        if (!sfxEnabled) return
        scope.launch {
            try {
                // Ascending synthesizer frequency for old school jumping chime
                val sampleRate = 22050
                val duration = 0.12f
                val numSamples = (duration * sampleRate).toInt()
                val buffer = ShortArray(numSamples)
                for (i in 0 until numSamples) {
                    val t = i.toFloat() / sampleRate
                    val freq = 200f + (t / duration) * 600f
                    val angle = 2.0 * Math.PI * freq * t
                    val sampleValue = (sin(angle) * 20000 * (1.0 - t / duration)).toInt()
                    buffer[i] = sampleValue.toShort()
                }
                playBuffer(buffer, sampleRate)
            } catch (e: Exception) {
                Log.e("SoundManager", "Err jump", e)
            }
        }
    }

    fun playSlowMo(enter: Boolean) {
        if (!sfxEnabled) return
        scope.launch {
            try {
                // Distinct warp SFX
                val sampleRate = 22050
                val duration = 0.3f
                val numSamples = (duration * sampleRate).toInt()
                val buffer = ShortArray(numSamples)
                for (i in 0 until numSamples) {
                    val t = i.toFloat() / sampleRate
                    val freq = if (enter) 500f - (t / duration) * 350f else 150f + (t / duration) * 350f
                    val angle = 2.0 * Math.PI * freq * t
                    val sampleValue = (sin(angle) * 15000 * (1.0 - t / duration)).toInt()
                    buffer[i] = sampleValue.toShort()
                }
                playBuffer(buffer, sampleRate)
            } catch (e: Exception) {
                Log.e("SoundManager", "Err slo-mo SFX", e)
            }
        }
    }

    fun playCoin() {
        if (!sfxEnabled) return
        scope.launch {
            try {
                // Golden cybernetic chiptune chime (double-pitch beep)
                val sampleRate = 22050
                val duration = 0.16f
                val numSamples = (duration * sampleRate).toInt()
                val buffer = ShortArray(numSamples)
                for (i in 0 until numSamples) {
                    val t = i.toFloat() / sampleRate
                    // First half is high, second is even higher
                    val freq = if (t < duration / 2.0) 987.77f else 1318.51f // B5 then E6 notes
                    val angle = 2.0 * Math.PI * freq * t
                    val sampleValue = (sin(angle) * 18000 * (1.0 - t / duration)).toInt()
                    buffer[i] = sampleValue.toShort()
                }
                playBuffer(buffer, sampleRate)
            } catch (e: Exception) {
                Log.e("SoundManager", "Err coin", e)
            }
        }
    }

    fun startMusic() {
        if (!musicEnabled) return
        stopMusic()
        musicJob = scope.launch {
            try {
                val sampleRate = 22050
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(sampleRate * 2)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
                track.play()

                val beatLength = (0.25f * sampleRate).toInt() // 120BPM 16th notes
                val notes = floatArrayOf(
                    110f, 110f, 165f, 110f, 130f, 130f, 196f, 130f,
                    146f, 146f, 220f, 146f, 110f, 130f, 146f, 165f
                )

                var noteIndex = 0
                val buffer = ShortArray(beatLength)

                while (isActive) {
                    val baseFreq = notes[noteIndex]
                    for (i in 0 until beatLength) {
                        val t = i.toFloat() / sampleRate
                        // Synthetic warm digital saw-wave + sub-bass
                        val angle = 2.0 * Math.PI * baseFreq * t
                        val sinPart = sin(angle)
                        val subPart = sin(2.0 * Math.PI * (baseFreq / 2.0) * t)
                        // Saw tooth synth tone
                        val sawPart = 2.0 * (t * baseFreq - Math.floor(t * baseFreq + 0.5))
                        
                        val sampleValue = ((sinPart * 0.4 + subPart * 0.4 + sawPart * 0.2) * 8000 * (1.0 - t / (0.25f * 1.5))).toInt()
                        buffer[i] = sampleValue.toShort()
                    }
                    track.write(buffer, 0, beatLength)
                    noteIndex = (noteIndex + 1) % notes.size
                    delay(240L) // slightly less than the audio chunk duration to prevent buffer underflow
                }
                track.release()
            } catch (e: Exception) {
                Log.e("SoundManager", "Music track crash", e)
            }
        }
    }

    fun stopMusic() {
        musicJob?.cancel()
        musicJob = null
    }

    private fun playBuffer(buffer: ShortArray, sampleRate: Int) {
        if (activeTrackCount.incrementAndGet() > MAX_CONCURRENT_TRACKS) {
            activeTrackCount.decrementAndGet()
            return
        }
        try {
            val track = AudioTrack.Builder()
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
                .setBufferSizeInBytes(buffer.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            track.write(buffer, 0, buffer.size)
            track.play()
            // Schedule track release when finished playing
            scope.launch {
                delay((buffer.size.toFloat() / sampleRate * 1000).toLong() + 300)
                try {
                    track.stop()
                    track.release()
                } catch (ignored: Exception) {
                } finally {
                    activeTrackCount.decrementAndGet()
                }
            }
        } catch (e: Exception) {
            Log.e("SoundManager", "Err playBuffer", e)
            activeTrackCount.decrementAndGet()
        }
    }
}
