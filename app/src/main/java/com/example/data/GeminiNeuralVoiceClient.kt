package com.example.data

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.util.Base64
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.InlineDataPart
import com.google.firebase.ai.type.PublicPreviewAPI
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.SpeechConfig
import com.google.firebase.ai.type.Voice
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.cancel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.math.abs
import kotlin.math.sqrt

private const val GEMINI_TTS_TAG = "ZaraGeminiTTS"
private const val GEMINI_AI_LOGIC_TTS_MODEL = "gemini-3.1-flash-tts-preview"
private const val GEMINI_TTS_MODEL_38_LITE = "gemini-3.8-flash-lite-tts"
private const val GEMINI_TTS_MODEL_38 = "gemini-3.8-flash-tts"
private const val GEMINI_REST_TTS_MODEL_25 = "gemini-2.5-flash-preview-tts"
private const val GEMINI_REST_TTS_MODEL_25_PRO = "gemini-2.5-pro-preview-tts"
private const val GEMINI_TTS_TIMEOUT_MS = 10_000L
private const val MAX_TTS_CACHE_FILES = 48

/**
 * Process-wide TTS cache shared across MainActivity, OverlayService, NotificationListener,
 * CallScreening, and Launcher so every component stays locked to the SAME Gemini TTS model & voice.
 */
private object GeminiTtsSessionCache {
    @Volatile
    var cachedWorkingRestTtsModel: String? = null

    @Volatile
    var cachedRestModelKeyFingerprint: String? = null

    @Volatile
    var cachedWorkingAiLogicTtsModel: String? = null

    @Volatile
    var discoveredRestTtsModels: List<String>? = null

    @Volatile
    var discoveredRestKeyFingerprint: String? = null

    @Volatile
    var lockedProvider: String? = null // "rest" or "ailogic"

    fun keyFingerprint(apiKey: String): String = apiKey.trim().takeLast(8)
}

/**
 * Studio-grade Expressive Neural Voice Engine powered by User's Personal Gemini API Key
 * (when configured) OR Firebase AI Logic (`gemini-3.1-flash-tts-preview` / `gemini-3.8-flash-lite-tts`).
 *
 * Strictly uses verified FEMALE prebuilt voices ONLY — zero male voices anywhere.
 * Disk-cached per voice & language for instant offline replay, and synced frame-by-frame to lip-sync.
 */
class GeminiNeuralVoiceClient(context: Context) {
    private val appContext = context.applicationContext
    private val cacheDir = File(appContext.cacheDir, "zara_gemini_tts").apply { mkdirs() }
    private val modelCache = mutableMapOf<String, GenerativeModel>()
    private val lipSyncScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Volatile
    private var mediaPlayer: MediaPlayer? = null
    @Volatile
    private var lipSyncJob: Job? = null
    @Volatile
    var lastFailureReason: String = ""
        private set
    @Volatile
    var lastUsedProvider: String = ""
        private set

    private val verifiedFemaleVoices = listOf(
        "Aoede", "Leda", "Kore", "Despina", "Autonoe", "Erinome",
        "Achernar", "Laomedeia", "Callirrhoe", "Sulafat", "Vindemiatrix", "Gacrux"
    )

    private fun resolvePrebuiltVoiceName(presetKey: String): String {
        val lower = presetKey.lowercase(Locale.ROOT)
        return when {
            lower == "nanachan" -> "Leda"
            lower == "aanya" || "aria" in lower -> "Sulafat"
            lower == "meera" || "bella" in lower -> "Aoede"
            lower == "kavya" || "charlotte" in lower -> "Vindemiatrix"
            lower == "riya" || "jessica" in lower -> "Kore"
            lower == "priya" || "rachel" in lower -> "Despina"
            lower == "ananya" || "lily" in lower -> "Achernar"
            lower == "diya" || "alice" in lower -> "Callirrhoe"
            "sarah" in lower -> "Sulafat"
            "laura" in lower || "grace" in lower -> "Vindemiatrix"
            "gigi" in lower || "elli" in lower || "mimi" in lower -> "Achernar"
            "matilda" in lower || "serena" in lower || "emily" in lower -> "Gacrux"
            lower.startsWith("el:") -> {
                val idx = abs(lower.hashCode()) % verifiedFemaleVoices.size
                verifiedFemaleVoices[idx]
            }
            else -> "Aoede"
        }
    }

    @OptIn(PublicPreviewAPI::class)
    private fun getOrCreateTtsModel(modelId: String, voiceName: String): GenerativeModel {
        val key = "${modelId}_$voiceName"
        return synchronized(modelCache) {
            modelCache.getOrPut(key) {
                Firebase.ai.generativeModel(
                    modelName = modelId,
                    generationConfig = generationConfig {
                        responseModalities = listOf(ResponseModality.AUDIO)
                        speechConfig = SpeechConfig(voice = Voice(voiceName))
                    }
                )
            }
        }
    }

    private fun buildExpressivePrompt(
        text: String,
        languageCode: String,
        girlfriendMode: Boolean,
        presetKey: String
    ): String {
        val directive = when (languageCode.lowercase(Locale.ROOT)) {
            "bn" -> if (girlfriendMode) {
                "Read aloud in a super sweet, soft, tender, cute young Bengali girl's voice with clear natural Bengali pronunciation, warm smile, gentle emotion, and zero robotic tone"
            } else {
                "Read aloud in a super sweet, cheerful, cute, soft young Bengali girl's voice with crystal-clear natural Bengali pronunciation and friendly warmth, zero robotic tone"
            }
            "en" -> if (girlfriendMode) {
                "Read aloud in a super sweet, soft, affectionate cute young girl's voice with warm natural expression and clear pronunciation"
            } else {
                "Read aloud in a super sweet, cheerful, cute, friendly young girl's voice with clear natural pronunciation"
            }
            "hinglish" -> if (girlfriendMode) {
                "Read aloud in a super sweet, soft, affectionate cute young Indian girl's voice with warm natural flow"
            } else {
                "Read aloud in a super sweet, cheerful, cute young Indian girl's voice with warm clear pronunciation"
            }
            else -> if (girlfriendMode) {
                "Read aloud in a super sweet, soft, tender cute young Hindi girl's voice with clear natural Hindi pronunciation"
            } else {
                "Read aloud in a super sweet, cheerful, cute young Hindi girl's voice with clear natural Hindi pronunciation"
            }
        }
        return "$directive: $text"
    }

    suspend fun speakExpressive(
        text: String,
        presetKey: String,
        languageCode: String,
        girlfriendMode: Boolean,
        userApiKey: String = "",
        onStarted: () -> Unit,
        onFinished: () -> Unit
    ): Boolean {
        val cleanText = text.trim()
        if (cleanText.isEmpty()) return false

        val voiceName = resolvePrebuiltVoiceName(presetKey)
        val cacheKey = hashKey("${voiceName}_${languageCode}_${girlfriendMode}_$cleanText")
        val cachedWav = File(cacheDir, "$cacheKey.wav")
        val cachedMp3 = File(cacheDir, "$cacheKey.mp3")

        // Check disk cache FIRST so previously synthesized studio female clips play even in OFFLINE mode!
        val audioFile: File? = when {
            cachedWav.exists() && cachedWav.length() > 128L -> {
                cachedWav.setLastModified(System.currentTimeMillis())
                lastUsedProvider = "cache"
                cachedWav
            }
            cachedMp3.exists() && cachedMp3.length() > 128L -> {
                cachedMp3.setLastModified(System.currentTimeMillis())
                lastUsedProvider = "cache"
                cachedMp3
            }
            !ZaraOfflineBrain.isInternetAvailable(appContext) -> {
                lastUsedProvider = ""
                lastFailureReason = "offline"
                null
            }
            else -> synthesizeToCache(
                text = cleanText,
                voiceName = voiceName,
                presetKey = presetKey,
                languageCode = languageCode,
                girlfriendMode = girlfriendMode,
                userApiKey = userApiKey,
                cacheKey = cacheKey
            )
        }

        if (audioFile == null || !audioFile.exists() || audioFile.length() <= 64L) {
            return false
        }

        return playAudioWithLipSync(
            file = audioFile,
            onStarted = onStarted,
            onFinished = onFinished
        )
    }

    private suspend fun synthesizeToCache(
        text: String,
        voiceName: String,
        presetKey: String,
        languageCode: String,
        girlfriendMode: Boolean,
        userApiKey: String,
        cacheKey: String
    ): File? = withContext(Dispatchers.IO) {
        try {
            val prompt = buildExpressivePrompt(text, languageCode, girlfriendMode, presetKey)
            val cleanedKey = extractCleanGeminiApiKey(userApiKey)
            var rawBytes: ByteArray? = null
            var mime = "audio/pcm;rate=24000"

            // Priority A: User's personal Gemini API Key via direct REST TTS endpoint
            lastFailureReason = ""
            lastUsedProvider = ""
            if (cleanedKey.length >= 16) {
                val restAudio = requestAudioViaPersonalRestKey(cleanedKey, voiceName, prompt, text)
                if (restAudio != null) {
                    rawBytes = restAudio.first
                    mime = restAudio.second
                    GeminiTtsSessionCache.lockedProvider = "rest"
                    lastUsedProvider = "rest"
                }
            }

            // Priority B: Built-in Firebase AI Logic TTS fallback (auto-initializes FirebaseApp if missing)
            val firebaseReady = com.example.firebase.ensureFirebaseSafe(appContext) &&
                runCatching { com.google.firebase.FirebaseApp.getInstance() }.isSuccess
            if (rawBytes == null && firebaseReady) {
                val baseAiLogicModels = listOf(
                    GEMINI_AI_LOGIC_TTS_MODEL,
                    GEMINI_TTS_MODEL_38_LITE,
                    GEMINI_TTS_MODEL_38
                )
                val cachedAi = GeminiTtsSessionCache.cachedWorkingAiLogicTtsModel
                val aiLogicModels = if (cachedAi != null) {
                    (listOf(cachedAi) + baseAiLogicModels).distinct()
                } else {
                    baseAiLogicModels
                }

                for (modelId in aiLogicModels) {
                    if (rawBytes != null) break
                    val maxAttempts = if (modelId == cachedAi) 2 else 1
                    for (attempt in 1..maxAttempts) {
                        if (rawBytes != null) break
                        try {
                            val model = getOrCreateTtsModel(modelId, voiceName)
                            suspend fun requestAudioPart(inputText: String): InlineDataPart? {
                                val response = withTimeout(GEMINI_TTS_TIMEOUT_MS) {
                                    model.generateContent(inputText)
                                }
                                return response.candidates
                                    .asSequence()
                                    .flatMap { it.content.parts.asSequence() }
                                    .filterIsInstance<InlineDataPart>()
                                    .firstOrNull { part ->
                                        part.inlineData.size > 256 &&
                                            (part.mimeType.startsWith("audio/", ignoreCase = true) || part.inlineData.size > 1024)
                                    }
                            }

                            val audioPart = requestAudioPart(prompt) ?: run {
                                Log.w(GEMINI_TTS_TAG, "Prompted AI Logic TTS ($modelId) returned no audio; retrying direct text with $voiceName")
                                requestAudioPart(text)
                            }
                            if (audioPart != null) {
                                rawBytes = audioPart.inlineData
                                mime = audioPart.mimeType.lowercase(Locale.ROOT)
                                GeminiTtsSessionCache.cachedWorkingAiLogicTtsModel = modelId
                                GeminiTtsSessionCache.lockedProvider = "ailogic"
                                lastUsedProvider = "ailogic"
                                lastFailureReason = ""
                            }
                        } catch (e: TimeoutCancellationException) {
                            currentCoroutineContext().ensureActive()
                            lastFailureReason = "timeout:$modelId"
                            Log.w(GEMINI_TTS_TAG, "Firebase AI Logic TTS ($modelId) attempt=$attempt timed out")
                            if (attempt < maxAttempts) delay(220L)
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            val msg = e.message.orEmpty()
                            lastFailureReason = "$modelId:${msg.take(90)}"
                            Log.w(GEMINI_TTS_TAG, "Firebase AI Logic TTS ($modelId) attempt=$attempt failed: $msg")
                            if ("403" in msg || "401" in msg || "app check" in msg.lowercase(Locale.ROOT)) {
                                break
                            }
                            if (attempt < maxAttempts) delay(250L)
                        }
                    }
                }
            }

            if (rawBytes == null || rawBytes.isEmpty()) {
                if (lastFailureReason.isBlank()) {
                    lastFailureReason = "no_audio_part"
                }
                Log.w(GEMINI_TTS_TAG, "No audio part returned for voice=$voiceName (reason=$lastFailureReason)")
                return@withContext null
            }

            val outFile: File
            when {
                isRiffWav(rawBytes) || "wav" in mime -> {
                    outFile = File(cacheDir, "$cacheKey.wav")
                    outFile.writeBytes(rawBytes)
                }
                "mpeg" in mime || "mp3" in mime || isMp3Header(rawBytes) -> {
                    outFile = File(cacheDir, "$cacheKey.mp3")
                    outFile.writeBytes(rawBytes)
                }
                else -> {
                    // Default Gemini TTS output: raw 16-bit signed LE PCM mono @ 24000 Hz
                    val sampleRate = parseSampleRate(mime) ?: 24_000
                    val wavBytes = wrapPcmAsWav(rawBytes, sampleRate = sampleRate, channels = 1, bitsPerSample = 16)
                    outFile = File(cacheDir, "$cacheKey.wav")
                    outFile.writeBytes(wavBytes)
                }
            }

            pruneOldCacheFiles()
            outFile
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(GEMINI_TTS_TAG, "Gemini TTS timed out after ${GEMINI_TTS_TIMEOUT_MS}ms; falling back")
            null
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(GEMINI_TTS_TAG, "Gemini TTS synthesis failed (${e.javaClass.simpleName}): ${e.message}")
            null
        }
    }

    private fun discoverPersonalRestTtsModels(apiKey: String): List<String> {
        val fp = GeminiTtsSessionCache.keyFingerprint(apiKey)
        if (GeminiTtsSessionCache.discoveredRestKeyFingerprint == fp) {
            GeminiTtsSessionCache.discoveredRestTtsModels?.let { return it }
        }
        return try {
            val encodedKey = URLEncoder.encode(apiKey, "UTF-8")
            val url = URL("https://generativelanguage.googleapis.com/v1beta/models?key=$encodedKey")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 4_500
                readTimeout = 5_500
            }
            val found = mutableListOf<String>()
            try {
                if (conn.responseCode in 200..299) {
                    val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                    val models = JSONObject(body).optJSONArray("models")
                    if (models != null) {
                        for (i in 0 until models.length()) {
                            val obj = models.optJSONObject(i) ?: continue
                            val name = obj.optString("name", "").removePrefix("models/")
                            val methods = obj.optJSONArray("supportedGenerationMethods")
                            val supportsGen = buildString {
                                if (methods != null) {
                                    for (j in 0 until methods.length()) append(methods.optString(j)).append(",")
                                }
                            }.contains("generateContent", ignoreCase = true)
                            if (supportsGen && name.contains("tts", ignoreCase = true)) {
                                found.add(name)
                            }
                        }
                    }
                }
            } finally {
                conn.disconnect()
            }
            val prioritized = found.sortedByDescending { id ->
                when {
                    id.contains("3.8-flash-lite") -> 500
                    id.contains("3.8-flash") -> 450
                    id.contains("3.1-flash") -> 400
                    id.contains("2.5-flash") -> 300
                    id.contains("flash") -> 200
                    else -> 100
                }
            }
            if (prioritized.isNotEmpty()) {
                GeminiTtsSessionCache.discoveredRestKeyFingerprint = fp
                GeminiTtsSessionCache.discoveredRestTtsModels = prioritized
            }
            prioritized
        } catch (e: Exception) {
            Log.w(GEMINI_TTS_TAG, "TTS model discovery failed: ${e.message}")
            emptyList()
        }
    }

    private fun requestRestTtsOnce(
        apiKey: String,
        modelId: String,
        voiceName: String,
        inputText: String
    ): Pair<Int, Pair<ByteArray, String>?> {
        val encodedKey = URLEncoder.encode(apiKey, "UTF-8")
        val url = URL("https://generativelanguage.googleapis.com/v1beta/models/$modelId:generateContent?key=$encodedKey")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 5_500
            readTimeout = 13_000
            doOutput = true
            setRequestProperty("Content-Type", "application/json")
        }
        val bodyJson = JSONObject().apply {
            put(
                "contents",
                JSONArray().put(
                    JSONObject().put(
                        "parts",
                        JSONArray().put(JSONObject().put("text", inputText))
                    )
                )
            )
            put(
                "generationConfig",
                JSONObject().apply {
                    put("responseModalities", JSONArray().put("AUDIO"))
                    put(
                        "speechConfig",
                        JSONObject().put(
                            "voiceConfig",
                            JSONObject().put(
                                "prebuiltVoiceConfig",
                                JSONObject().put("voiceName", voiceName)
                            )
                        )
                    )
                }
            )
        }
        try {
            conn.outputStream.use { it.write(bodyJson.toString().toByteArray(Charsets.UTF_8)) }
            val status = conn.responseCode
            if (status !in 200..299) {
                val errSnippet = runCatching {
                    conn.errorStream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                }.getOrNull().orEmpty().take(220)
                val isKeyInvalid = errSnippet.contains("API_KEY_INVALID", ignoreCase = true) ||
                    errSnippet.contains("api key not valid", ignoreCase = true)
                lastFailureReason = if (isKeyInvalid) {
                    "invalid_key_http_$status"
                } else {
                    "rest_$modelId:http_$status"
                }
                Log.w(GEMINI_TTS_TAG, "Personal REST TTS ($modelId) HTTP $status: $errSnippet")
                return status to null
            }
            val respText = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val respJson = JSONObject(respText)
            val candidates = respJson.optJSONArray("candidates") ?: return status to null
            for (cIdx in 0 until candidates.length()) {
                val parts = candidates.optJSONObject(cIdx)
                    ?.optJSONObject("content")
                    ?.optJSONArray("parts") ?: continue
                for (pIdx in 0 until parts.length()) {
                    val inline = parts.optJSONObject(pIdx)?.optJSONObject("inlineData") ?: continue
                    val b64 = inline.optString("data", "")
                    if (b64.isNotBlank()) {
                        val decoded = Base64.decode(b64, Base64.DEFAULT)
                        if (decoded.size > 256) {
                            val mime = inline.optString("mimeType", "audio/pcm;rate=24000")
                            return status to (decoded to mime.lowercase(Locale.ROOT))
                        }
                    }
                }
            }
            return status to null
        } finally {
            conn.disconnect()
        }
    }

    private fun requestAudioViaPersonalRestKey(
        apiKey: String,
        voiceName: String,
        promptText: String,
        plainText: String
    ): Pair<ByteArray, String>? {
        val defaults = listOf(
            GEMINI_TTS_MODEL_38_LITE,
            GEMINI_TTS_MODEL_38,
            GEMINI_AI_LOGIC_TTS_MODEL,
            GEMINI_REST_TTS_MODEL_25,
            GEMINI_REST_TTS_MODEL_25_PRO
        )
        val fp = GeminiTtsSessionCache.keyFingerprint(apiKey)
        val cached = if (GeminiTtsSessionCache.cachedRestModelKeyFingerprint == fp) {
            GeminiTtsSessionCache.cachedWorkingRestTtsModel
        } else {
            GeminiTtsSessionCache.cachedWorkingRestTtsModel = null
            GeminiTtsSessionCache.discoveredRestTtsModels = null
            GeminiTtsSessionCache.cachedRestModelKeyFingerprint = fp
            GeminiTtsSessionCache.discoveredRestKeyFingerprint = null
            null
        }
        val primaryQueue = if (cached != null) (listOf(cached) + defaults).distinct() else defaults

        fun tryModelList(models: List<String>): Pair<ByteArray, String>? {
            for (modelId in models) {
                val maxAttempts = if (modelId == cached) 2 else 1
                for (attempt in 1..maxAttempts) {
                    try {
                        val (statusPrompt, audioPrompt) = requestRestTtsOnce(apiKey, modelId, voiceName, promptText)
                        if (audioPrompt != null) {
                            GeminiTtsSessionCache.cachedWorkingRestTtsModel = modelId
                            GeminiTtsSessionCache.cachedRestModelKeyFingerprint = fp
                            lastFailureReason = ""
                            return audioPrompt
                        }
                        if (statusPrompt == 401 || statusPrompt == 403 || lastFailureReason.startsWith("invalid_key_")) {
                            if (!lastFailureReason.startsWith("invalid_key_")) {
                                lastFailureReason = "invalid_key_http_$statusPrompt"
                            }
                            return null
                        }
                        // If model exists and isn't rejecting the request as invalid model (404), retry plain text
                        if (statusPrompt != 404 && plainText != promptText) {
                            val (statusPlain, audioPlain) = requestRestTtsOnce(apiKey, modelId, voiceName, plainText)
                            if (audioPlain != null) {
                                GeminiTtsSessionCache.cachedWorkingRestTtsModel = modelId
                                GeminiTtsSessionCache.cachedRestModelKeyFingerprint = fp
                                lastFailureReason = ""
                                return audioPlain
                            }
                            if (statusPlain == 401 || statusPlain == 403 || lastFailureReason.startsWith("invalid_key_")) {
                                if (!lastFailureReason.startsWith("invalid_key_")) {
                                    lastFailureReason = "invalid_key_http_$statusPlain"
                                }
                                return null
                            }
                        }
                        if (statusPrompt == 404) break
                        if (attempt < maxAttempts && (statusPrompt == 429 || statusPrompt == 503 || statusPrompt == 504)) {
                            Thread.sleep(280L)
                        }
                    } catch (e: Exception) {
                        lastFailureReason = "rest_$modelId:${e.javaClass.simpleName}"
                        Log.w(GEMINI_TTS_TAG, "Personal REST TTS ($modelId) attempt=$attempt error: ${e.message}")
                        if (attempt < maxAttempts) {
                            runCatching { Thread.sleep(250L) }
                        }
                    }
                }
            }
            return null
        }

        tryModelList(primaryQueue)?.let { return it }
        if (lastFailureReason.startsWith("invalid_key_")) return null
        val discovered = discoverPersonalRestTtsModels(apiKey).filter { it !in primaryQueue }
        if (discovered.isNotEmpty()) {
            return tryModelList(discovered)
        }
        return null
    }

    private suspend fun playAudioWithLipSync(
        file: File,
        onStarted: () -> Unit,
        onFinished: () -> Unit
    ): Boolean = withContext(Dispatchers.Main) {
        stopPlayback()
        val wavEnvelope = if (file.extension.equals("wav", ignoreCase = true)) {
            withContext(Dispatchers.IO) { extractWavAmplitudeEnvelope(file) }
        } else {
            null
        }

        suspendCancellableCoroutine { cont ->
            val player = MediaPlayer()
            mediaPlayer = player

            fun finishOnce(success: Boolean) {
                lipSyncJob?.cancel()
                lipSyncJob = null
                if (mediaPlayer === player) {
                    mediaPlayer = null
                }
                try {
                    player.release()
                } catch (_: Exception) {
                }
                onFinished()
                if (cont.isActive) {
                    cont.resume(success)
                }
            }

            cont.invokeOnCancellation {
                lipSyncJob?.cancel()
                lipSyncJob = null
                try {
                    if (player.isPlaying) player.stop()
                    player.release()
                } catch (_: Exception) {
                }
                if (mediaPlayer === player) {
                    mediaPlayer = null
                }
                onFinished()
            }

            try {
                player.setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                player.setDataSource(file.absolutePath)
                player.setOnPreparedListener { mp ->
                    onStarted()
                    mp.start()
                    startLipSyncDriver(mp, wavEnvelope)
                }
                player.setOnCompletionListener {
                    finishOnce(true)
                }
                player.setOnErrorListener { _, what, extra ->
                    Log.w(GEMINI_TTS_TAG, "MediaPlayer error what=$what extra=$extra")
                    finishOnce(false)
                    true
                }
                player.prepareAsync()
            } catch (e: Exception) {
                Log.w(GEMINI_TTS_TAG, "MediaPlayer start failed: ${e.message}")
                finishOnce(false)
            }
        }
    }

    private fun startLipSyncDriver(player: MediaPlayer, envelope: FloatArray?) {
        lipSyncJob?.cancel()
        lipSyncJob = lipSyncScope.launch {
            var tick = 0
            while (isActive) {
                val posMs = try {
                    if (!player.isPlaying) break
                    player.currentPosition
                } catch (_: Exception) {
                    break
                }
                if (envelope != null && envelope.isNotEmpty()) {
                    val frameIndex = (posMs / 40).coerceIn(0, envelope.lastIndex)
                    val amp = envelope[frameIndex]
                    val round = ((sinWave(tick) * 0.32f) + 0.36f).coerceIn(0.14f, 0.78f)
                    ZaraLiveVoiceSync.onAudioAmplitude(amp, round)
                } else {
                    val synthetic = (0.35f + 0.45f * abs(sinWave(tick))).coerceIn(0.12f, 0.85f)
                    ZaraLiveVoiceSync.onAudioAmplitude(synthetic, 0.34f)
                }
                tick++
                delay(40L)
            }
        }
    }

    private fun sinWave(tick: Int): Float {
        return kotlin.math.sin(tick * 0.52).toFloat()
    }

    /**
     * Precomputes normalized RMS amplitude per 40ms frame directly from the 16-bit PCM WAV file
     * so Zara's mouth opens and closes with exact syllable-level realism.
     */
    private fun extractWavAmplitudeEnvelope(file: File): FloatArray? {
        return try {
            val bytes = file.readBytes()
            if (bytes.size <= 44 || !isRiffWav(bytes)) return null
            val sampleRate = readIntLE(bytes, 24).coerceIn(8_000, 48_000)
            val dataOffset = findWavDataOffset(bytes) ?: 44
            val totalSamples = (bytes.size - dataOffset) / 2
            if (totalSamples <= 0) return null

            val samplesPerFrame = (sampleRate * 40) / 1000 // 40ms chunks
            val frameCount = (totalSamples / samplesPerFrame).coerceAtLeast(1)
            val result = FloatArray(frameCount)
            var peak = 0.08f

            for (f in 0 until frameCount) {
                val startSample = f * samplesPerFrame
                val endSample = minOf(startSample + samplesPerFrame, totalSamples)
                var sumSq = 0.0
                var count = 0
                var s = startSample
                while (s < endSample) {
                    val byteIdx = dataOffset + (s * 2)
                    if (byteIdx + 1 < bytes.size) {
                        val lo = bytes[byteIdx].toInt() and 0xFF
                        val hi = bytes[byteIdx + 1].toInt()
                        val sample = ((hi shl 8) or lo).toShort().toFloat() / 32768f
                        sumSq += sample * sample
                        count++
                    }
                    s += 2 // stride by 2 for fast extraction
                }
                val rms = if (count > 0) sqrt(sumSq / count).toFloat() else 0f
                result[f] = rms
                if (rms > peak) peak = rms
            }

            // Normalize relative to utterance peak so soft breathy voices still animate smoothly
            val normPeak = peak.coerceAtLeast(0.12f)
            for (i in result.indices) {
                val normalized = (result[i] / normPeak).coerceIn(0f, 1f)
                result[i] = if (normalized < 0.08f) 0f else (normalized * 0.94f)
            }
            result
        } catch (_: Exception) {
            null
        }
    }

    private fun findWavDataOffset(bytes: ByteArray): Int? {
        var idx = 12
        while (idx + 8 <= bytes.size) {
            val isData = bytes[idx] == 'd'.code.toByte() &&
                bytes[idx + 1] == 'a'.code.toByte() &&
                bytes[idx + 2] == 't'.code.toByte() &&
                bytes[idx + 3] == 'a'.code.toByte()
            val chunkSize = readIntLE(bytes, idx + 4).coerceAtLeast(0)
            if (isData) return idx + 8
            idx += 8 + chunkSize
        }
        return null
    }

    private fun readIntLE(b: ByteArray, offset: Int): Int {
        return (b[offset].toInt() and 0xFF) or
            ((b[offset + 1].toInt() and 0xFF) shl 8) or
            ((b[offset + 2].toInt() and 0xFF) shl 16) or
            ((b[offset + 3].toInt() and 0xFF) shl 24)
    }

    private fun isRiffWav(bytes: ByteArray): Boolean {
        return bytes.size >= 12 &&
            bytes[0] == 'R'.code.toByte() &&
            bytes[1] == 'I'.code.toByte() &&
            bytes[2] == 'F'.code.toByte() &&
            bytes[3] == 'F'.code.toByte()
    }

    private fun isMp3Header(bytes: ByteArray): Boolean {
        if (bytes.size < 3) return false
        val id3 = bytes[0] == 'I'.code.toByte() && bytes[1] == 'D'.code.toByte() && bytes[2] == '3'.code.toByte()
        val sync = (bytes[0].toInt() and 0xFF) == 0xFF && (bytes[1].toInt() and 0xE0) == 0xE0
        return id3 || sync
    }

    private fun parseSampleRate(mimeType: String): Int? {
        val match = Regex("rate=(\\d+)").find(mimeType) ?: return null
        return match.groupValues[1].toIntOrNull()?.coerceIn(8_000, 48_000)
    }

    private fun wrapPcmAsWav(
        pcmData: ByteArray,
        sampleRate: Int,
        channels: Int,
        bitsPerSample: Int
    ): ByteArray {
        val byteRate = sampleRate * channels * bitsPerSample / 8
        val blockAlign = channels * bitsPerSample / 8
        val dataSize = pcmData.size
        val chunkSize = 36 + dataSize

        val out = ByteArrayOutputStream(44 + dataSize)
        fun writeAscii(s: String) = out.write(s.toByteArray(Charsets.US_ASCII))
        fun writeIntLE(v: Int) {
            out.write(v and 0xFF)
            out.write((v shr 8) and 0xFF)
            out.write((v shr 16) and 0xFF)
            out.write((v shr 24) and 0xFF)
        }
        fun writeShortLE(v: Int) {
            out.write(v and 0xFF)
            out.write((v shr 8) and 0xFF)
        }

        writeAscii("RIFF")
        writeIntLE(chunkSize)
        writeAscii("WAVE")
        writeAscii("fmt ")
        writeIntLE(16) // PCM subchunk size
        writeShortLE(1) // AudioFormat = PCM
        writeShortLE(channels)
        writeIntLE(sampleRate)
        writeIntLE(byteRate)
        writeShortLE(blockAlign)
        writeShortLE(bitsPerSample)
        writeAscii("data")
        writeIntLE(dataSize)
        out.write(pcmData)
        return out.toByteArray()
    }

    private fun hashKey(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return digest.take(12).joinToString("") { "%02x".format(it) }
    }

    private fun pruneOldCacheFiles() {
        val files = cacheDir.listFiles() ?: return
        if (files.size <= MAX_TTS_CACHE_FILES) return
        files.sortedBy { it.lastModified() }
            .take(files.size - MAX_TTS_CACHE_FILES)
            .forEach { runCatching { it.delete() } }
    }

    fun stopPlayback() {
        lipSyncJob?.cancel()
        lipSyncJob = null
        val player = mediaPlayer
        mediaPlayer = null
        try {
            if (player?.isPlaying == true) {
                player.stop()
            }
            player?.release()
        } catch (_: Exception) {
        }
    }

    fun release() {
        stopPlayback()
        lipSyncScope.cancel()
    }
}
