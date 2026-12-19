package com.example.data

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.media.audiofx.AcousticEchoCanceler
import android.media.audiofx.AutomaticGainControl
import android.media.audiofx.NoiseSuppressor
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.sqrt

/**
 * Lightweight full-duplex barge-in detector using hardware AcousticEchoCanceler (AEC),
 * NoiseSuppressor, and AGC. Runs strictly while Brsti is speaking so the owner can
 * interrupt her mid-sentence and immediately talk without waiting for playback to finish.
 */
class BargeInDetector(private val context: Context) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var detectJob: Job? = null

    @Volatile
    private var activeRecorder: AudioRecord? = null

    val isRunning: Boolean
        get() = detectJob?.isActive == true

    @SuppressLint("MissingPermission")
    fun start(
        onInterruptDetected: () -> Unit
    ) {
        if (detectJob?.isActive == true) return
        if (ContextCompat.checkSelfPermission(appContext, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            return
        }

        detectJob = scope.launch {
            val sampleRate = 16_000
            val frameSamples = 640 // 40ms chunks
            val minBuf = AudioRecord.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            if (minBuf <= 0) return@launch

            val recorder = try {
                AudioRecord(
                    MediaRecorder.AudioSource.VOICE_COMMUNICATION,
                    sampleRate,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    maxOf(minBuf * 2, frameSamples * 4)
                )
            } catch (_: Exception) {
                return@launch
            }

            if (recorder.state != AudioRecord.STATE_INITIALIZED) {
                runCatching { recorder.release() }
                return@launch
            }

            activeRecorder = recorder
            var aec: AcousticEchoCanceler? = null
            var ns: NoiseSuppressor? = null
            var agc: AutomaticGainControl? = null
            var hasHardwareAec = false

            try {
                val sid = recorder.audioSessionId
                if (AcousticEchoCanceler.isAvailable()) {
                    aec = AcousticEchoCanceler.create(sid)?.apply { enabled = true }
                    hasHardwareAec = aec?.enabled == true
                }
                if (NoiseSuppressor.isAvailable()) {
                    ns = NoiseSuppressor.create(sid)?.apply { enabled = true }
                }
                if (AutomaticGainControl.isAvailable()) {
                    agc = AutomaticGainControl.create(sid)?.apply { enabled = true }
                }
            } catch (_: Exception) {
            }

            val buf = ShortArray(frameSamples)
            val startedAtMs = System.currentTimeMillis()
            // Echo-safe threshold: lower when device has real hardware AEC, stricter otherwise
            val rmsThreshold = if (hasHardwareAec) 0.068 else 0.125
            var consecutiveSpeechFrames = 0

            try {
                recorder.startRecording()
                while (isActive) {
                    val read = recorder.read(buf, 0, frameSamples)
                    if (read <= 0) break

                    // Ignore first 350ms so Brsti's own opening syllable never triggers self-interrupt
                    if (System.currentTimeMillis() - startedAtMs < 350L) {
                        consecutiveSpeechFrames = 0
                        continue
                    }

                    var sumSq = 0.0
                    var zeroCrossings = 0
                    var prev = 0.0
                    for (i in 0 until read) {
                        val s = buf[i].toDouble() / 32768.0
                        sumSq += s * s
                        if (i > 0 && ((s >= 0.0 && prev < 0.0) || (s < 0.0 && prev >= 0.0))) {
                            zeroCrossings++
                        }
                        prev = s
                    }
                    val rms = sqrt(sumSq / read)
                    val zcr = zeroCrossings.toDouble() / read

                    if (rms >= rmsThreshold && zcr in 0.015..0.34) {
                        consecutiveSpeechFrames++
                        if (consecutiveSpeechFrames >= 3) {
                            onInterruptDetected()
                            break
                        }
                    } else {
                        consecutiveSpeechFrames = (consecutiveSpeechFrames - 1).coerceAtLeast(0)
                    }
                }
            } catch (_: Exception) {
            } finally {
                runCatching { aec?.release() }
                runCatching { ns?.release() }
                runCatching { agc?.release() }
                runCatching { recorder.stop() }
                runCatching { recorder.release() }
                if (activeRecorder === recorder) {
                    activeRecorder = null
                }
            }
        }
    }

    fun stop() {
        val job = detectJob
        detectJob = null
        job?.cancel()
        val rec = activeRecorder
        activeRecorder = null
        if (rec != null) {
            runCatching { rec.stop() }
            runCatching { rec.release() }
        }
    }

    fun release() {
        stop()
        scope.coroutineContext[Job]?.cancel()
    }
}
