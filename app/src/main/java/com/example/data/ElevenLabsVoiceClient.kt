package com.example.data

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.util.Log
import com.example.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.sqrt

private const val EL_TAG = "ElevenLabsVoice"

/**
 * Represents a real, verified ElevenLabs female voice returned from /v1/voices
 * or matched from the built-in curated female catalog.
 */
data class ElevenLabsFemaleVoice(
    val voiceId: String,
    val name: String,
    val description: String,
    val accent: String = "Multilingual"
)

/**
 * Real-time Streaming ElevenLabs Text-to-Speech client strictly locked to FEMALE voices ONLY.
 * - Uses `/v1/text-to-speech/{voice_id}/stream?output_format=pcm_24000` with `AudioTrack`
 *   so audio starts playing IMMEDIATELY as the first chunk arrives (zero full-file wait!).
 * - Prefers fast Bengali-supporting model `eleven_flash_v2_5` (falls back to `eleven_turbo_v2_5`
 *   then `eleven_multilingual_v2` only if the account/model requires it).
 * - Process-wide voice lock keeps EVERY reply strictly in the exact same configured ElevenLabs voice.
 * - Drives true real-time RMS lip-sync straight from the streamed PCM samples.
 * - Logs clear errors and returns `false` on failure/quota so HindiVoiceController falls back cleanly
 *   to Gemini Neural Voice without freezing or crashing.
 */
class ElevenLabsVoiceClient(context: Context) {
    private val appContext = context.applicationContext

    @Volatile
    private var activeTrack: AudioTrack? = null

    @Volatile
    private var stopRequested: Boolean = false

    @Volatile
    var runtimeApiKey: String = ""

    @Volatile
    var runtimeVoiceId: String = ""

    @Volatile
    var preferredVoiceKeyword: String = "nanachan"

    @Volatile
    var lastFailureReason: String = ""
        private set

    @Volatile
    private var cachedFemaleCatalog: List<ElevenLabsFemaleVoice> = emptyList()

    companion object {
        private const val STREAM_SAMPLE_RATE = 24_000

        // Process-wide session lock so MainActivity, Overlay, Notification & Call services stay on ONE voice!
        private val lockedVoiceIdsByKeyword = ConcurrentHashMap<String, String>()

        private val BLOCKED_MALE_NAMES = setOf(
            "adam", "antoni", "arnold", "bill", "brian", "callum", "charlie", "chris",
            "clyde", "daniel", "dave", "drew", "eric", "ethan", "fin", "george",
            "giovanni", "harry", "james", "jeremy", "joseph", "josh", "liam", "marcus",
            "michael", "patrick", "paul", "roger", "sam", "thomas", "will", "alex",
            "john", "david", "mark", "peter", "robert", "richard", "kevin", "jason",
            "ryan", "arjun", "rohit", "raj", "vikram", "amit", "rahul", "kabir", "dev",
            "man", "boy", "guy", "male", "masculine", "baritone", "deep male"
        )

        private val VERIFIED_FEMALE_FALLBACK_IDS: Map<String, String> = mapOf(
            "nanachan" to "EXAVITQu4vr4xnSDxMaL",
            "aria" to "9BWtsMINqrJLrRacOk9x",
            "bella" to "EXAVITQu4vr4xnSDxMaL",
            "charlotte" to "XB0fDUnXU5powFXDhCwa",
            "jessica" to "cgSgspJ2msm6clMCkdW9",
            "rachel" to "21m00Tcm4TlvDq8ikWAM",
            "lily" to "pFZP5JQG7iQjIQuC4Bku",
            "alice" to "Xb7hH8MSUJpSbSDYk0k2"
        )

        val CURATED_ELEVENLABS_FEMALE_VOICES: List<ElevenLabsFemaleVoice> = listOf(
            ElevenLabsFemaleVoice("EXAVITQu4vr4xnSDxMaL", "Sarah (Soft Romantic)", "Soft, silky, warm real female voice", "Multilingual"),
            ElevenLabsFemaleVoice("9BWtsMINqrJLrRacOk9x", "Aria (Sweet & Expressive)", "Warm gentle breathy cute female voice", "Multilingual"),
            ElevenLabsFemaleVoice("XB0fDUnXU5powFXDhCwa", "Charlotte (Velvet Calm)", "Soothing soft romantic female voice", "Multilingual"),
            ElevenLabsFemaleVoice("cgSgspJ2msm6clMCkdW9", "Jessica (Bright Cute)", "Crystal-clear lively young female voice", "Multilingual"),
            ElevenLabsFemaleVoice("21m00Tcm4TlvDq8ikWAM", "Rachel (Poised & Warm)", "Graceful well-articulated female voice", "Multilingual"),
            ElevenLabsFemaleVoice("pFZP5JQG7iQjIQuC4Bku", "Lily (Dreamy Tender)", "Tender poetic affectionate female voice", "Multilingual"),
            ElevenLabsFemaleVoice("Xb7hH8MSUJpSbSDYk0k2", "Alice (Sweet Bubbly)", "Friendly cute lively young female voice", "Multilingual"),
            ElevenLabsFemaleVoice("XrExE9yKIg1WjnnlVkGX", "Matilda (Warm Storyteller)", "Gentle caring melodic female voice", "Multilingual"),
            ElevenLabsFemaleVoice("FGY2WhTYpPnrIDTdsKH5", "Laura (Cheerful Cute)", "Sunny upbeat cute young female voice", "Multilingual"),
            ElevenLabsFemaleVoice("AZnzlk1XvdvUeBnXmlld", "Domi (Vibrant Girl)", "Confident crisp expressive female voice", "Multilingual"),
            ElevenLabsFemaleVoice("MF3mGyEYCl7XYWbV9V6O", "Elli (Youthful Cute)", "Sweet high-clarity cute girl voice", "Multilingual"),
            ElevenLabsFemaleVoice("jsCqWAovK2LkecY7zXl4", "Freya (Melodic Soft)", "Smooth lyrical expressive female voice", "Multilingual"),
            ElevenLabsFemaleVoice("jBpfuIE2acCO8z3wKNLl", "Gigi (Playful Anime Cute)", "Cute animated playful girl voice", "Multilingual"),
            ElevenLabsFemaleVoice("z9fAnlkpzviPz146aGWa", "Glinda (Fairy Soft)", "Whimsical dreamy gentle female voice", "Multilingual"),
            ElevenLabsFemaleVoice("oWAxZDx7w5VEj9dGsTzz", "Grace (Sweet Gentle)", "Polite tender soft-spoken female voice", "Multilingual"),
            ElevenLabsFemaleVoice("zrHiDhphv9ZnVXBqCLjz", "Mimi (Cute Sweetheart)", "Adorable delicate cute female voice", "Multilingual"),
            ElevenLabsFemaleVoice("piTKgcLEGmPE4e6mEKli", "Nicole (Soft Whisper)", "Intimate breathy romantic female voice", "Multilingual"),
            ElevenLabsFemaleVoice("pMsXgVXv3BLzUgSXRplE", "Serena (Pleasant Calm)", "Warm soothing affectionate female voice", "Multilingual"),
            ElevenLabsFemaleVoice("LcfcDJNUP1GQjkzn1xUU", "Emily (Serene Soft)", "Calm sweet crystal-clear female voice", "Multilingual"),
            ElevenLabsFemaleVoice("ThT5KcBeYPX3keUQqHPh", "Dorothy (Sweet Narrative)", "Warm friendly storytelling female voice", "Multilingual")
        )

        fun isStrictlyFemaleVoice(name: String, genderLabel: String, description: String = ""): Boolean {
            val g = genderLabel.trim().lowercase(Locale.ROOT)
            if (g == "male" || g == "man" || g == "boy" || g == "masculine") return false

            val lowerName = name.trim().lowercase(Locale.ROOT)
            val lowerDesc = description.trim().lowercase(Locale.ROOT)
            if (lowerName.contains("male") && !lowerName.contains("female")) return false
            if (lowerDesc.contains(" male") || lowerDesc.startsWith("male ") || lowerDesc.contains("man's voice")) return false

            val nameTokens = lowerName.split(Regex("[^a-z]+")).filter { it.isNotBlank() }
            if (nameTokens.any { it in BLOCKED_MALE_NAMES }) return false

            if (g == "female" || g == "woman" || g == "girl") return true
            val knownFemaleHints = listOf(
                "nana", "nanachan", "aria", "bella", "charlotte", "jessica", "rachel",
                "sarah", "lily", "alice", "matilda", "elli", "laura", "freya", "gigi",
                "glinda", "grace", "mimi", "nicole", "serena", "domi", "emily", "dorothy",
                "zara", "aanya", "meera", "kavya", "riya", "priya", "ananya", "diya", "female", "girl"
            )
            return knownFemaleHints.any { it in lowerName || it in lowerDesc }
        }
    }

    private fun resolveApiKey(): String {
        val fromRuntime = runtimeApiKey.trim()
        if (fromRuntime.isNotEmpty()) return fromRuntime
        return try {
            val raw = BuildConfig.ELEVENLABS_API_KEY.trim()
            if (raw.startsWith("YOUR_") || raw.isBlank()) "" else raw
        } catch (_: Throwable) {
            ""
        }
    }

    fun isConfigured(): Boolean = resolveApiKey().length >= 16

    suspend fun fetchRealFemaleVoices(): List<ElevenLabsFemaleVoice> = withContext(Dispatchers.IO) {
        val apiKey = resolveApiKey()
        if (apiKey.length >= 16 && ZaraOfflineBrain.isInternetAvailable(appContext)) {
            if (cachedFemaleCatalog.isEmpty()) {
                loadFemaleCatalogFromApi(apiKey)
            }
        }
        val merged = LinkedHashMap<String, ElevenLabsFemaleVoice>()
        for (v in cachedFemaleCatalog) {
            if (isStrictlyFemaleVoice(v.name, "female", v.description)) {
                merged[v.voiceId] = v
            }
        }
        for (v in CURATED_ELEVENLABS_FEMALE_VOICES) {
            merged.putIfAbsent(v.voiceId, v)
        }
        merged.values.toList()
    }

    private fun loadFemaleCatalogFromApi(apiKey: String): List<ElevenLabsFemaleVoice> {
        try {
            val url = URL("https://api.elevenlabs.io/v1/voices")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 6_000
                readTimeout = 6_000
                setRequestProperty("xi-api-key", apiKey)
            }
            try {
                if (conn.responseCode in 200..299) {
                    val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                    val voices = JSONObject(body).optJSONArray("voices")
                    if (voices != null) {
                        val females = mutableListOf<ElevenLabsFemaleVoice>()
                        for (i in 0 until voices.length()) {
                            val v = voices.getJSONObject(i)
                            val name = v.optString("name", "").trim()
                            val vid = v.optString("voice_id", "").trim()
                            val labels = v.optJSONObject("labels")
                            val gender = labels?.optString("gender", "").orEmpty()
                            val accent = labels?.optString("accent", "").orEmpty()
                            val desc = labels?.optString("description", "").orEmpty()
                                .ifBlank { v.optString("description", "") }
                            if (vid.isNotBlank() && isStrictlyFemaleVoice(name, gender, desc)) {
                                females.add(
                                    ElevenLabsFemaleVoice(
                                        voiceId = vid,
                                        name = name,
                                        description = desc.ifBlank { "Real Cute Female Voice" },
                                        accent = accent.ifBlank { "Multilingual" }
                                    )
                                )
                            }
                        }
                        if (females.isNotEmpty()) {
                            cachedFemaleCatalog = females
                        }
                        return females
                    }
                } else {
                    Log.e(EL_TAG, "Voice catalog HTTP ${conn.responseCode}")
                }
            } finally {
                conn.disconnect()
            }
        } catch (e: Exception) {
            Log.w(EL_TAG, "Female voice catalog fetch failed: ${e.message}")
        }
        return emptyList()
    }

    /**
     * Streams speech directly from ElevenLabs `/stream?output_format=pcm_24000` into `AudioTrack`.
     * Playback starts as soon as the first chunk arrives — returns `true` when playback started
     * and finished cleanly, or `false` on error/quota so caller falls back cleanly to Gemini.
     */
    suspend fun speakWithNanachan(
        text: String,
        onStarted: () -> Unit,
        onFinished: () -> Unit
    ): Boolean {
        val apiKey = resolveApiKey()
        if (apiKey.length < 16 || text.isBlank()) {
            lastFailureReason = if (apiKey.length < 16) "API key missing" else "Empty text"
            return false
        }

        stopPlayback()
        stopRequested = false
        lastFailureReason = ""

        return withContext(Dispatchers.IO) {
            val voiceId = resolveStrictFemaleVoiceId(apiKey)
            if (voiceId.isNullOrBlank()) {
                lastFailureReason = "No female voice ID resolved"
                Log.e(EL_TAG, lastFailureReason)
                return@withContext false
            }

            // Fast Bengali-supporting streaming model first, then safe fallbacks
            val modelsToTry = listOf(
                "eleven_flash_v2_5",
                "eleven_turbo_v2_5",
                "eleven_multilingual_v2"
            )
            val streamUrl = URL(
                "https://api.elevenlabs.io/v1/text-to-speech/$voiceId/stream?output_format=pcm_24000&optimize_streaming_latency=3"
            )

            var playedAnyAudio = false
            var startedNotified = false
            var track: AudioTrack? = null

            try {
                for (modelId in modelsToTry) {
                    if (stopRequested) return@withContext playedAnyAudio
                    val conn = (streamUrl.openConnection() as HttpURLConnection).apply {
                        requestMethod = "POST"
                        connectTimeout = 6_000
                        readTimeout = 18_000
                        doOutput = true
                        setRequestProperty("xi-api-key", apiKey)
                        setRequestProperty("Content-Type", "application/json")
                        setRequestProperty("Accept", "application/octet-stream")
                    }

                    val payload = JSONObject().apply {
                        put("text", text)
                        put("model_id", modelId)
                        put(
                            "voice_settings",
                            JSONObject().apply {
                                put("stability", 0.45)
                                put("similarity_boost", 0.85)
                                put("style", 0.35)
                                put("speed", 0.96)
                                put("use_speaker_boost", true)
                            }
                        )
                    }

                    try {
                        conn.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
                        val code = conn.responseCode
                        if (code !in 200..299) {
                            val errBody = runCatching {
                                conn.errorStream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                            }.getOrNull().orEmpty().take(240)
                            lastFailureReason = "ElevenLabs HTTP $code ($modelId): $errBody"
                            Log.e(EL_TAG, lastFailureReason)
                            // Quota / Auth / Forbidden: stop immediately so we fall back cleanly to Gemini
                            if (code == 401 || code == 402 || code == 403 || code == 429) {
                                return@withContext false
                            }
                            continue
                        }

                        val minBuf = AudioTrack.getMinBufferSize(
                            STREAM_SAMPLE_RATE,
                            AudioFormat.CHANNEL_OUT_MONO,
                            AudioFormat.ENCODING_PCM_16BIT
                        ).coerceAtLeast(4096)

                        val audioTrack = AudioTrack.Builder()
                            .setAudioAttributes(
                                AudioAttributes.Builder()
                                    .setUsage(AudioAttributes.USAGE_MEDIA)
                                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                                    .build()
                            )
                            .setAudioFormat(
                                AudioFormat.Builder()
                                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                                    .setSampleRate(STREAM_SAMPLE_RATE)
                                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                                    .build()
                            )
                            .setBufferSizeInBytes(minBuf * 2)
                            .setTransferMode(AudioTrack.MODE_STREAM)
                            .build()

                        if (audioTrack.state != AudioTrack.STATE_INITIALIZED) {
                            audioTrack.release()
                            lastFailureReason = "AudioTrack init failed"
                            Log.e(EL_TAG, lastFailureReason)
                            return@withContext false
                        }

                        track = audioTrack
                        activeTrack = audioTrack

                        val buffer = ByteArray(4096)
                        var carryByte: Byte? = null
                        conn.inputStream.use { input ->
                            while (!stopRequested) {
                                val read = input.read(buffer)
                                if (read <= 0) break

                                // Ensure even 16-bit PCM byte alignment across HTTP chunk boundaries
                                val chunk: ByteArray
                                if (carryByte != null) {
                                    val combined = ByteArray(read + 1)
                                    combined[0] = carryByte!!
                                    System.arraycopy(buffer, 0, combined, 1, read)
                                    chunk = combined
                                    carryByte = null
                                } else {
                                    chunk = buffer.copyOf(read)
                                }

                                val usableLen = if (chunk.size % 2 == 1) {
                                    carryByte = chunk.last()
                                    chunk.size - 1
                                } else {
                                    chunk.size
                                }
                                if (usableLen <= 0) continue

                                if (!startedNotified) {
                                    startedNotified = true
                                    audioTrack.play()
                                    withContext(Dispatchers.Main) { onStarted() }
                                }
                                playedAnyAudio = true
                                updateLipSyncFromPcm(chunk, usableLen)
                                audioTrack.write(chunk, 0, usableLen)
                            }
                        }

                        if (playedAnyAudio) {
                            Log.d(EL_TAG, "Streamed ElevenLabs voice=$voiceId model=$modelId")
                            break
                        }
                    } finally {
                        conn.disconnect()
                    }
                }
                playedAnyAudio
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                lastFailureReason = "ElevenLabs stream error: ${e.message}"
                Log.e(EL_TAG, lastFailureReason, e)
                playedAnyAudio
            } finally {
                ZaraLiveVoiceSync.onAudioAmplitude(0f, 0.25f)
                runCatching { track?.stop() }
                runCatching { track?.release() }
                if (activeTrack === track) {
                    activeTrack = null
                }
                if (startedNotified) {
                    withContext(Dispatchers.Main) { onFinished() }
                }
            }
        }
    }

    private fun updateLipSyncFromPcm(pcmBytes: ByteArray, length: Int) {
        val sampleCount = length / 2
        if (sampleCount <= 0) return
        var sumSq = 0.0
        var i = 0
        while (i + 1 < length) {
            val lo = pcmBytes[i].toInt() and 0xFF
            val hi = pcmBytes[i + 1].toInt()
            val sample = ((hi shl 8) or lo).toShort() / 32768.0
            sumSq += sample * sample
            i += 2
        }
        val rms = sqrt(sumSq / sampleCount).toFloat()
        val openNorm = (rms * 4.8f).coerceIn(0f, 0.95f)
        val roundNorm = (0.20f + rms * 2.2f).coerceIn(0.18f, 0.85f)
        ZaraLiveVoiceSync.onAudioAmplitude(openNorm, roundNorm)
    }

    private fun resolveStrictFemaleVoiceId(apiKey: String): String? {
        val rawKeyword = preferredVoiceKeyword.trim()
        if (rawKeyword.startsWith("el:")) {
            val directId = rawKeyword.removePrefix("el:").trim()
            if (directId.isNotBlank()) return directId
        }

        val keyword = rawKeyword.lowercase(Locale.ROOT).ifBlank { "nanachan" }
        // Keep EVERY reply locked to the exact same ElevenLabs voice across the entire process!
        lockedVoiceIdsByKeyword[keyword]?.let { return it }

        val explicit = runtimeVoiceId.trim()
        if (explicit.isNotEmpty() && keyword == "nanachan") {
            lockedVoiceIdsByKeyword[keyword] = explicit
            return explicit
        }

        val females = cachedFemaleCatalog.ifEmpty { loadFemaleCatalogFromApi(apiKey) }
        if (females.isNotEmpty()) {
            val directMatch = females.firstOrNull { it.name.contains(keyword, ignoreCase = true) }
            if (directMatch != null) {
                lockedVoiceIdsByKeyword[keyword] = directMatch.voiceId
                return directMatch.voiceId
            }

            val slotIndex = when (keyword) {
                "nanachan" -> 0
                "aria" -> 1
                "bella" -> 2
                "charlotte" -> 3
                "jessica" -> 4
                "rachel" -> 5
                "lily" -> 6
                "alice" -> 7
                else -> 0
            }
            val chosen = females[slotIndex % females.size].voiceId
            lockedVoiceIdsByKeyword[keyword] = chosen
            return chosen
        }

        val fallback = VERIFIED_FEMALE_FALLBACK_IDS[keyword] ?: VERIFIED_FEMALE_FALLBACK_IDS["aria"]
        if (!fallback.isNullOrBlank()) {
            lockedVoiceIdsByKeyword[keyword] = fallback
        }
        return fallback
    }

    fun stopPlayback() {
        stopRequested = true
        ZaraLiveVoiceSync.onAudioAmplitude(0f, 0.25f)
        val t = activeTrack
        activeTrack = null
        if (t != null) {
            runCatching { t.pause() }
            runCatching { t.flush() }
            runCatching { t.stop() }
            runCatching { t.release() }
        }
    }

    fun release() {
        stopPlayback()
    }
}
