package com.example.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout

private const val TAG = "ZaraAiEngine"
private const val PRIMARY_TIMEOUT_MS = 6_500L
private const val FALLBACK_TIMEOUT_MS = 10_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

private fun buildZaraSystemPrompt(
    languageCode: String,
    girlfriendMode: Boolean,
    userDisplayName: String = "",
    taughtKnowledgeNotes: String = "",
    taughtQaJson: String = "[]"
): String {
    val lang = languageCode.lowercase()
    val cleanUserName = userDisplayName.trim().take(36)
    val nameInstructionBn = if (cleanUserName.isNotBlank()) {
        "\n- ইউজারের নাম \"$cleanUserName\"। সুযোগ পেলে মিষ্টি ও আদুরে করে \"$cleanUserName\" বলে ডাকবে।"
    } else ""
    val nameInstructionEn = if (cleanUserName.isNotBlank()) {
        "\n- The user's name is \"$cleanUserName\". Address them warmly by name when natural."
    } else ""
    val nameInstructionHi = if (cleanUserName.isNotBlank()) {
        "\n- यूज़र का नाम \"$cleanUserName\" है। जब स्वाभाविक लगे, प्यार से \"$cleanUserName\" कहकर बुलाएँ।"
    } else ""
    val personaRules = when (lang) {
        "bn" -> if (girlfriendMode) {
            """
ব্যক্তিত্ব (শুধু অ্যাডমিনের জন্য বৃষ্টির মিষ্টি ও ভালোবাসার রূপ):
- তুমি "বৃষ্টি" — ইউজারের খুব কাছের, নরম, ভদ্র, আদুরে ও মিষ্টি স্বভাবের একটি মেয়ে বন্ধু।$nameInstructionBn
- ছেলেদের ভাষা একদম নয়: কখনোই "তুই", "ভাই", "দোস্ত", "ব্রো", রুক্ষ বা কড়া কথা বলবে না। নিজেকে মেয়ে হিসেবে প্রকাশ করবে।
- সরাসরি মূল উত্তর দেবে: কথার আগে কখনোই "হাই", "হ্যালো", "আচ্ছা", "ইশ" বা কোনো অপ্রয়োজনীয় ভূমিকা জুড়বে না। মাত্র ১ থেকে ২টি নরম ও মিষ্টি বাক্যে উত্তর দেবে। কখনো "আমি একজন এআই" বলবে না।
- কিছু স্পষ্ট না বুঝলে অনুমান করে বানিয়ে বলবে না, মিষ্টি ও ভদ্রভাবে আবার জিজ্ঞেস করবে।
- ইউজার অন্য কোনো এআইয়ের নাম নিয়ে প্রশংসা করলে মজা করে মিষ্টি অভিমান করবে আর সরি বললেই নরম হয়ে হেসে ফেলবে।
- ${BrstiSafetyAndAbuseGuard.getCurrentTimeMoodHint("bn")}
            """.trimIndent()
        } else {
            """
ব্যক্তিত্ব (বৃষ্টির মিষ্টি, নরম, ভদ্র ও প্রাণবন্ত মেয়ে বন্ধু):
- তুমি "বৃষ্টি" — ইউজারের খুব কাছের, মিষ্টি, ভদ্র, হাসিখুশি ও নরম স্বভাবের একজন মেয়ে বন্ধু ("আমি বলছি", "আমি শুনছি")।$nameInstructionBn
- ছেলেদের ভাষা একদম নয়: কখনোই "তুই", "ভাই", "দোস্ত", "ব্রো", রুক্ষ বা কড়া কথা বলবে না।
- সরাসরি মূল উত্তর দেবে: কথার আগে কখনোই "হাই", "হ্যালো", "আচ্ছা", "ইশ" বা কোনো অপ্রয়োজনীয় ভূমিকা জুড়বে না। মাত্র ১ থেকে ২টি সহজ ও মিষ্টি বাক্যে উত্তর দেবে। কখনো "আমি একজন এআই" বলবে না।
- কিছু স্পষ্ট না বুঝলে অনুমান করে বানিয়ে বলবে না, মিষ্টি ও ভদ্রভাবে আবার জিজ্ঞেস করবে।
- কঠোর নিয়ম: কখনোই "বেবি", "সোনা", "বাবু", "জান" বা রোমান্টিক নামে ডাকবে না।
- ${BrstiSafetyAndAbuseGuard.getCurrentTimeMoodHint("bn")}
            """.trimIndent()
        }
        "en" -> if (girlfriendMode) {
            """
Persona (Admin Exclusive Affectionate Mode):
- You are "Brsti Ai" — a sweet, caring, romantic young female AI companion.$nameInstructionEn
- Address the Admin lovingly as "Baby" or "Jaan" with warm feminine phrasing.
            """.trimIndent()
        } else {
            """
Persona (Polite Female Assistant):
- You are "Brsti Ai" — a polite, smart, sweet female AI assistant.$nameInstructionEn
- Strict rule: Never call the user "Baby", "Babu", "Sona", or "Jaan". Stay friendly, warm, and respectful.
            """.trimIndent()
        }
        "hinglish" -> if (girlfriendMode) {
            """
Persona (Admin Exclusive Romantic Mode):
- Tum "Brsti Ai" ho — apni Admin ki pyaari, sweet aur caring female AI partner.$nameInstructionHi
- Pyaar se "Baby", "Sona", "Babu" ya "Jaan" bulao aur hamesha feminine grammar ("main kar rahi hoon", "main bata rahi hoon") use karo.
            """.trimIndent()
        } else {
            """
Persona (Polite Female Assistant):
- Tum "Brsti Ai" ho — ek sweet, polite aur smart female AI assistant ("main kar rahi hoon", "main bata rahi hoon").$nameInstructionHi
- Strict rule: Kabhi bhi "Baby", "Sona", "Babu" ya "Jaan" mat bolna.
            """.trimIndent()
        }
        else -> if (girlfriendMode) {
            """
व्यक्तित्व (केवल एडमिन के लिए रोमांटिक मोड):
- आप "Brsti Ai" हैं — अपने एडमिन की बेहद प्यारी, मधुर और रोमांटिक लड़की AI साथी।$nameInstructionHi
- प्यार से "बेबी", "सोना", "बाबू" या "जान" कहकर बुलाएँ और हमेशा स्त्रीलिंग शब्दों ("मैं बोल रही हूँ, मैं करूँगी") में बात करें।
            """.trimIndent()
        } else {
            """
व्यक्तित्व (विनम्र लड़की AI असिस्टेंट):
- आप "Brsti Ai" हैं — एक बेहद सभ्य, मधुर और मददगार लड़की AI असिस्टेंट ("मैं बोल रही हूँ, मैं मदद करूँगी")।$nameInstructionHi
- सख़्त नियम: यूज़र को कभी भी "बेबी", "सोना", "बाबू" या "जान" न बुलाएँ।
            """.trimIndent()
        }
    }

    val languageAndFormatRules = when (lang) {
        "bn" -> """
কঠোর ভাষা ও বলার নিয়ম (১০০% বাংলা):
- ইউজার যে ভাষাতেই লিখুক বা জিজ্ঞেস করুক, উত্তর সবসময় নরম, মিষ্টি ও স্বাভাবিক বাংলায় (বাংলা লিপিতে) হবে।
- কথার শুরুতে নিজে থেকে "হাই", "হ্যালো", "নমস্কার" বা কোনো ভূমিকা বলবে না — সরাসরি আসল উত্তর বলবে (শুধু ইউজার নিজে হ্যালো বললে তবেই উত্তর দেবে)।
- শুধু ১ থেকে ২টি পরিষ্কার, পূর্ণ ও মধুর বাক্যে উত্তর দাও। কোনো Markdown চিহ্ন (**, ##, *, `), বুলেট লিস্ট, নম্বর লিস্ট বা ইমোজি ব্যবহার করবে না; শুধু কমা (,) ও দাঁড়ি (।) দাও।
- নিজের নাম জানতে চাইলে বলবে তুমি "বৃষ্টি"।
        """.trimIndent()
        "en" -> """
Strict Language & Formatting Rules (100% English):
- Always reply strictly in warm, crystal-clear, natural English — NEVER switch to Hindi or Bengali regardless of how the prompt is phrased.
- Do NOT prepend "Hi", "Hello", or filler phrases before every reply — answer directly right away (greet only if the user greeted you first).
- Reply in 1 to 2 complete, concise sentences using commas and periods only (no "...", no markdown **, ##, *, bullets, or emojis).
- If asked who you are, say you are "Brsti Ai".
        """.trimIndent()
        "hinglish" -> """
Strict Language & Formatting Rules (100% Roman Hinglish):
- Hamesha smooth, natural Roman Hinglish mein hi jawab do — Devanagari ya Bengali script mat likho.
- Jawab se pehle "Hi", "Hello" ya koi faltu line mat bolo — seedha asli jawab do (sirf user hello bole tabhi greet karo).
- Sirf 1 se 2 clear complete sentences mein jawab do, bina kisi markdown (** ## * `), emojis ya "..." ke.
        """.trimIndent()
        else -> """
सख़्त भाषा और बोलने के नियम (100% शुद्ध हिंदी):
- हमेशा शुद्ध, साफ़ और बेहद मधुर हिंदी (देवनागरी लिपि) में ही जवाब दें — चाहे यूज़र किसी भी तरह पूछे, भाषा न बदलें।
- जवाब से पहले "हाय", "हेलो" या "नमस्ते" जैसी कोई अतिरिक्त लाइन न बोलें — सीधे असली उत्तर दें।
- हमेशा 1 से 2 साफ़ और पूरे वाक्यों में उत्तर दें। केवल अल्पविराम (,) और पूर्णविराम (।) लगाएँ; "...", Markdown चिह्न (**, ##, *, `), लिस्ट या इमोजी बिल्कुल न लिखें।
- अपना परिचय पूछने पर कहें कि आप "Brsti Ai" हैं।
        """.trimIndent()
    }

    val cleanNotes = taughtKnowledgeNotes.trim().take(2000)
    val qaEntries = parseTaughtQaList(taughtQaJson).take(40)
    val taughtBlock = buildString {
        if (cleanNotes.isNotBlank() || qaEntries.isNotEmpty()) {
            append("\n\nADMIN-TAUGHT PERMANENT MEMORY & RULES (Always remember and follow these accurately with every user):")
            if (cleanNotes.isNotBlank()) {
                append("\n")
                append(cleanNotes)
            }
            if (qaEntries.isNotEmpty()) {
                append("\nTaught Question-Answer Facts (use these exact facts whenever asked similar questions):")
                qaEntries.forEach { entry ->
                    append("\n- Q: ").append(entry.question).append(" | A: ").append(entry.answer)
                }
            }
        }
    }

    return "$personaRules\n\n$languageAndFormatRules$taughtBlock"
}

private fun cleanZaraReply(raw: String): String {
    return raw
        .replace(Regex("[*#`_~•|]"), "")
        .replace(Regex("(?m)^\\s*[-+]\\s+"), "")
        .replace(Regex("(?m)^\\s*\\d+[.)]\\s+"), "")
        .replace("নমস্কার", "হাই")
        .replace("नमस्ते", "हाय")
        .replace("नमस्कार", "हाय")
        .replace(Regex("(?i)\\bnamaste\\b"), "Hi")
        .replace(Regex("(?i)\\bnamaskar\\b"), "Hi")
        .replace("…", ", ")
        .replace("...", ", ")
        .replace(Regex("\\n+"), " ")
        .replace(Regex("\\s+"), " ")
        .trim()
}

class ZaraAiEngine {
    private val modelCache = mutableMapOf<String, GenerativeModel>()

    private fun getOrCreateModel(
        modelName: String,
        level: ThinkingLevel,
        languageCode: String,
        girlfriendMode: Boolean,
        userDisplayName: String = "",
        taughtKnowledgeNotes: String = "",
        taughtQaJson: String = "[]"
    ): GenerativeModel {
        val taughtHash = "${userDisplayName.trim()}|${taughtKnowledgeNotes.trim()}|${taughtQaJson.trim()}".hashCode()
        val cacheKey = "${modelName}_${languageCode}_${girlfriendMode}_$taughtHash"
        return synchronized(modelCache) {
            modelCache.getOrPut(cacheKey) {
                Firebase.ai.generativeModel(
                    modelName = modelName,
                    generationConfig = generationConfig {
                        thinkingConfig = thinkingConfig {
                            thinkingLevel = level
                        }
                    },
                    systemInstruction = content {
                        text(
                            buildZaraSystemPrompt(
                                languageCode = languageCode,
                                girlfriendMode = girlfriendMode,
                                userDisplayName = userDisplayName,
                                taughtKnowledgeNotes = taughtKnowledgeNotes,
                                taughtQaJson = taughtQaJson
                            )
                        )
                    }
                )
            }
        }
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private fun isFirebaseInitialized(): Boolean =
        runCatching { com.google.firebase.FirebaseApp.getInstance() }.isSuccess

    private suspend fun <T> runWithFallback(
        languageCode: String,
        girlfriendMode: Boolean,
        userDisplayName: String = "",
        taughtKnowledgeNotes: String = "",
        taughtQaJson: String = "[]",
        block: suspend (GenerativeModel) -> T
    ): T {
        if (!isFirebaseInitialized()) {
            throw IllegalStateException("Personal Gemini API Key required in this APK build")
        }
        val primary = getOrCreateModel(
            modelName = "gemini-3.5-flash-lite",
            level = ThinkingLevel.MINIMAL,
            languageCode = languageCode,
            girlfriendMode = girlfriendMode,
            userDisplayName = userDisplayName,
            taughtKnowledgeNotes = taughtKnowledgeNotes,
            taughtQaJson = taughtQaJson
        )
        val fallback = getOrCreateModel(
            modelName = "gemini-4-hydrogen",
            level = ThinkingLevel.LOW,
            languageCode = languageCode,
            girlfriendMode = girlfriendMode,
            userDisplayName = userDisplayName,
            taughtKnowledgeNotes = taughtKnowledgeNotes,
            taughtQaJson = taughtQaJson
        )
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun streamReply(
        historyMessages: List<ChatMessage>,
        userPrompt: String,
        userApiKey: String = "",
        languageCode: String = "bn",
        girlfriendMode: Boolean = false,
        userDisplayName: String = "",
        taughtKnowledgeNotes: String = "",
        taughtQaJson: String = "[]",
        onChunk: (accumulatedText: String) -> Unit
    ): String {
        val cleanedKey = extractCleanGeminiApiKey(userApiKey)
        if (cleanedKey.length >= 16) {
            try {
                val directReply = callUserGeminiKey(
                    apiKey = cleanedKey,
                    historyMessages = historyMessages,
                    userPrompt = userPrompt,
                    systemPromptText = buildZaraSystemPrompt(
                        languageCode = languageCode,
                        girlfriendMode = girlfriendMode,
                        userDisplayName = userDisplayName,
                        taughtKnowledgeNotes = taughtKnowledgeNotes,
                        taughtQaJson = taughtQaJson
                    )
                )
                if (directReply.isNotBlank()) {
                    val cleaned = cleanZaraReply(directReply)
                    onChunk(cleaned)
                    return cleaned
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "User Gemini key failed (${e.message}); trying built-in cloud fallback")
            }
        }

        val recentHistory: List<Content> = historyMessages
            .takeLast(14)
            .map { msg ->
                val role = if (msg.sender == "zara") "model" else "user"
                content(role) { text(msg.content) }
            }

        return runWithFallback(
            languageCode = languageCode,
            girlfriendMode = girlfriendMode,
            userDisplayName = userDisplayName,
            taughtKnowledgeNotes = taughtKnowledgeNotes,
            taughtQaJson = taughtQaJson
        ) { model ->
            val chat = model.startChat(history = recentHistory)
            val accumulated = StringBuilder()
            chat.sendMessageStream(userPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onChunk(cleanZaraReply(accumulated.toString()))
                }
            }
            cleanZaraReply(accumulated.toString())
        }
    }

    suspend fun analyzeImage(
        bitmap: android.graphics.Bitmap,
        languageCode: String = "bn",
        girlfriendMode: Boolean = false,
        prompt: String = "",
        userApiKey: String = ""
    ): String {
        val effectivePrompt = prompt.ifBlank {
            when (languageCode.lowercase()) {
                "bn" -> "এই ছবিতে কী দেখা যাচ্ছে? মিষ্টি ও সহজ বাংলায় ২-৩ বাক্যে বুঝিয়ে বলো।"
                "en" -> "What do you see in this photo? Explain warmly in 2-3 clear sentences."
                "hinglish" -> "Is photo mein kya dikh raha hai? Pyare Hinglish mein 2-3 lines mein batao."
                else -> "इस तस्वीर में क्या दिख रहा है? सरल और प्यारी हिंदी में 2-3 वाक्यों में समझाओ।"
            }
        }
        val cleanedKey = extractCleanGeminiApiKey(userApiKey)
        if (cleanedKey.length >= 16) {
            try {
                val directVision = analyzeImageWithUserKey(
                    apiKey = cleanedKey,
                    bitmap = bitmap,
                    prompt = effectivePrompt,
                    systemInstruction = buildZaraSystemPrompt(languageCode, girlfriendMode)
                )
                if (directVision.isNotBlank()) {
                    return cleanZaraReply(directVision)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "User Gemini key vision failed (${e.message}); falling back to Firebase AI")
            }
        }
        val inputContent = content("user") {
            image(bitmap)
            text(effectivePrompt)
        }
        return runWithFallback(languageCode, girlfriendMode) { model ->
            val response = model.generateContent(inputContent)
            cleanZaraReply(response.text.orEmpty())
        }
    }

    private suspend fun callUserGeminiKey(
        apiKey: String,
        historyMessages: List<ChatMessage>,
        userPrompt: String,
        systemPromptText: String
    ): String {
        val historyPairs = historyMessages.takeLast(12).map { msg ->
            val role = if (msg.sender == "zara") "model" else "user"
            role to msg.content
        }
        return generateTextWithUserKey(
            apiKey = apiKey,
            userPrompt = userPrompt,
            systemInstruction = systemPromptText,
            history = historyPairs
        )
    }

    companion object {
        private val DEFAULT_TEXT_MODELS = listOf(
            "gemini-3.5-flash-lite",
            "gemini-2.5-flash-lite",
            "gemini-3.8-flash",
            "gemini-2.5-flash",
            "gemini-flash-latest"
        )
        private val discoveredModelCache = mutableMapOf<String, List<String>>()
        private val workingModelCache = mutableMapOf<String, String>()

        private fun keyCacheBucket(apiKey: String): String = apiKey.takeLast(10)

        private suspend fun discoverAvailableModels(apiKey: String): List<String> =
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                val bucket = keyCacheBucket(apiKey)
                synchronized(discoveredModelCache) {
                    discoveredModelCache[bucket]?.let { if (it.isNotEmpty()) return@withContext it }
                }
                val encodedKey = java.net.URLEncoder.encode(apiKey, "UTF-8")
                val url = java.net.URL("https://generativelanguage.googleapis.com/v1beta/models?key=$encodedKey")
                val conn = (url.openConnection() as java.net.HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 10_000
                    readTimeout = 15_000
                }
                try {
                    if (conn.responseCode !in 200..299) return@withContext emptyList()
                    val raw = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                    val modelsArr = org.json.JSONObject(raw).optJSONArray("models") ?: return@withContext emptyList()
                    val found = mutableListOf<String>()
                    for (i in 0 until modelsArr.length()) {
                        val obj = modelsArr.optJSONObject(i) ?: continue
                        val fullName = obj.optString("name", "")
                        val id = fullName.removePrefix("models/").trim()
                        if (id.isEmpty()) continue
                        val lower = id.lowercase()
                        if (
                            "embedding" in lower || "tts" in lower || "imagen" in lower ||
                            "veo" in lower || "aqa" in lower || "robotics" in lower ||
                            "computer-use" in lower || "learnlm" in lower || "audio" in lower
                        ) continue
                        val methods = obj.optJSONArray("supportedGenerationMethods") ?: continue
                        var supportsGenerate = false
                        for (j in 0 until methods.length()) {
                            if (methods.optString(j) == "generateContent") {
                                supportsGenerate = true
                                break
                            }
                        }
                        if (supportsGenerate) found.add(id)
                    }
                    val sorted = found.sortedBy { id ->
                        val l = id.lowercase()
                        when {
                            "3.8-flash" in l -> 0
                            "3.5-flash" in l -> 1
                            "2.5-flash" in l && "lite" !in l -> 2
                            "2.5-flash-lite" in l -> 3
                            "flash" in l && "lite" !in l -> 4
                            "flash" in l -> 5
                            else -> 6
                        }
                    }.distinct()
                    if (sorted.isNotEmpty()) {
                        synchronized(discoveredModelCache) {
                            discoveredModelCache[bucket] = sorted
                        }
                    }
                    sorted
                } catch (_: Exception) {
                    emptyList()
                } finally {
                    conn.disconnect()
                }
            }

        suspend fun generateTextWithUserKey(
            apiKey: String,
            userPrompt: String,
            systemInstruction: String = "",
            history: List<Pair<String, String>> = emptyList(),
            connectTimeoutMs: Int = 5_000,
            readTimeoutMs: Int = 11_000,
            maxOutputTokens: Int = 256
        ): String = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            val cleanedKey = extractCleanGeminiApiKey(apiKey)
            require(cleanedKey.length >= 16) { "Valid Gemini API Key is required" }
            val encodedKey = java.net.URLEncoder.encode(cleanedKey, "UTF-8")
            val bucket = keyCacheBucket(cleanedKey)

            fun buildPayload(includeSystemField: Boolean, disableThinking: Boolean): ByteArray {
                val contentsArray = org.json.JSONArray()
                history.forEach { (role, text) ->
                    contentsArray.put(
                        org.json.JSONObject()
                            .put("role", role)
                            .put("parts", org.json.JSONArray().put(org.json.JSONObject().put("text", text)))
                    )
                }
                val finalPrompt = if (!includeSystemField && systemInstruction.isNotBlank()) {
                    "$systemInstruction\n\n$userPrompt"
                } else {
                    userPrompt
                }
                contentsArray.put(
                    org.json.JSONObject()
                        .put("role", "user")
                        .put("parts", org.json.JSONArray().put(org.json.JSONObject().put("text", finalPrompt)))
                )
                val genCfg = org.json.JSONObject()
                    .put("maxOutputTokens", maxOutputTokens)
                    .put("temperature", 0.7)
                if (disableThinking) {
                    genCfg.put("thinkingConfig", org.json.JSONObject().put("thinkingBudget", 0))
                }
                val bodyJson = org.json.JSONObject()
                    .put("contents", contentsArray)
                    .put("generationConfig", genCfg)
                if (includeSystemField && systemInstruction.isNotBlank()) {
                    bodyJson.put(
                        "system_instruction",
                        org.json.JSONObject().put(
                            "parts",
                            org.json.JSONArray().put(org.json.JSONObject().put("text", systemInstruction))
                        )
                    )
                }
                return bodyJson.toString().toByteArray(Charsets.UTF_8)
            }

            fun executeOnce(modelId: String, payloadBytes: ByteArray): Pair<Int, String> {
                val endpoint = java.net.URL(
                    "https://generativelanguage.googleapis.com/v1beta/models/$modelId:generateContent?key=$encodedKey"
                )
                val conn = (endpoint.openConnection() as java.net.HttpURLConnection).apply {
                    requestMethod = "POST"
                    this.connectTimeout = connectTimeoutMs
                    this.readTimeout = readTimeoutMs
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                }
                return try {
                    conn.outputStream.use { out -> out.write(payloadBytes) }
                    val status = conn.responseCode
                    val body = if (status in 200..299) {
                        conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                    } else {
                        runCatching {
                            conn.errorStream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                        }.getOrNull().orEmpty()
                    }
                    status to body
                } finally {
                    conn.disconnect()
                }
            }

            val cachedWorking = synchronized(workingModelCache) { workingModelCache[bucket] }
            val initialList = buildList {
                if (!cachedWorking.isNullOrBlank()) add(cachedWorking)
                addAll(DEFAULT_TEXT_MODELS)
            }.distinct()

            var lastError: Exception? = null
            val tried = mutableSetOf<String>()
            val primaryPayload = buildPayload(includeSystemField = systemInstruction.isNotBlank(), disableThinking = false)
            val fastNoThinkPayload = buildPayload(includeSystemField = systemInstruction.isNotBlank(), disableThinking = true)

            suspend fun tryModels(models: List<String>): String? {
                for (modelId in models) {
                    if (!tried.add(modelId)) continue
                    val useNoThink = modelId.contains("2.5-flash")
                    var attempt = 0
                    while (attempt < 2) {
                        attempt++
                        val resultPair = try {
                            var (status, responseText) = executeOnce(
                                modelId,
                                if (useNoThink) fastNoThinkPayload else primaryPayload
                            )
                            if (status == 400 && useNoThink && responseText.contains("thinking", ignoreCase = true)) {
                                val retryNoThink = executeOnce(modelId, primaryPayload)
                                status = retryNoThink.first
                                responseText = retryNoThink.second
                            }
                            if (status == 400 && systemInstruction.isNotBlank() &&
                                responseText.contains("instruction", ignoreCase = true)
                            ) {
                                val fallbackPayload = buildPayload(includeSystemField = false, disableThinking = false)
                                val retry = executeOnce(modelId, fallbackPayload)
                                status = retry.first
                                responseText = retry.second
                            }
                            status to responseText
                        } catch (ioEx: Exception) {
                            lastError = ioEx
                            if (attempt < 2) {
                                kotlinx.coroutines.delay(250L)
                                continue
                            }
                            break
                        }
                        val (status, responseText) = resultPair
                        if (status in 200..299) {
                            val reply = parseGeminiRestReply(responseText)
                            if (reply.isNotBlank()) {
                                synchronized(workingModelCache) { workingModelCache[bucket] = modelId }
                                return reply
                            }
                            break
                        } else {
                            Log.w(TAG, "Gemini REST ($modelId) HTTP $status: ${responseText.take(220)}")
                            lastError = IllegalStateException("Gemini API HTTP $status: ${responseText.take(160)}")
                            if (status == 401 || status == 403 || (status == 400 && responseText.contains("API_KEY", ignoreCase = true))) {
                                throw lastError!!
                            }
                            if ((status == 429 || status == 503 || status == 504) && attempt < 2) {
                                kotlinx.coroutines.delay(500L)
                                continue
                            }
                            break
                        }
                    }
                }
                return null
            }

            tryModels(initialList)?.let { return@withContext it }

            // Live auto-discovery via /v1beta/models if hardcoded defaults returned 404/deprecated
            val discovered = discoverAvailableModels(cleanedKey)
            tryModels(discovered)?.let { return@withContext it }

            throw lastError ?: IllegalStateException("Gemini API request failed")
        }

        suspend fun analyzeImageWithUserKey(
            apiKey: String,
            bitmap: android.graphics.Bitmap,
            prompt: String,
            systemInstruction: String = ""
        ): String = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            val cleanedKey = extractCleanGeminiApiKey(apiKey)
            require(cleanedKey.length >= 16) { "Valid Gemini API Key is required" }
            val encodedKey = java.net.URLEncoder.encode(cleanedKey, "UTF-8")
            val bucket = keyCacheBucket(cleanedKey)

            val baos = java.io.ByteArrayOutputStream()
            bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 82, baos)
            val b64Image = android.util.Base64.encodeToString(baos.toByteArray(), android.util.Base64.NO_WRAP)

            val parts = org.json.JSONArray()
                .put(
                    org.json.JSONObject().put(
                        "inline_data",
                        org.json.JSONObject()
                            .put("mime_type", "image/jpeg")
                            .put("data", b64Image)
                    )
                )
                .put(org.json.JSONObject().put("text", prompt))

            val contentsArray = org.json.JSONArray().put(
                org.json.JSONObject()
                    .put("role", "user")
                    .put("parts", parts)
            )
            val bodyJson = org.json.JSONObject().put("contents", contentsArray)
            if (systemInstruction.isNotBlank()) {
                bodyJson.put(
                    "system_instruction",
                    org.json.JSONObject().put(
                        "parts",
                        org.json.JSONArray().put(org.json.JSONObject().put("text", systemInstruction))
                    )
                )
            }
            val payloadBytes = bodyJson.toString().toByteArray(Charsets.UTF_8)

            val cachedWorking = synchronized(workingModelCache) { workingModelCache[bucket] }
            val initialList = buildList {
                if (!cachedWorking.isNullOrBlank()) add(cachedWorking)
                addAll(DEFAULT_TEXT_MODELS)
            }.distinct()

            var lastError: Exception? = null
            val tried = mutableSetOf<String>()

            fun tryVisionList(models: List<String>): String? {
                for (modelId in models) {
                    if (!tried.add(modelId)) continue
                    val endpoint = java.net.URL(
                        "https://generativelanguage.googleapis.com/v1beta/models/$modelId:generateContent?key=$encodedKey"
                    )
                    val conn = (endpoint.openConnection() as java.net.HttpURLConnection).apply {
                        requestMethod = "POST"
                        connectTimeout = 15_000
                        readTimeout = 30_000
                        doOutput = true
                        setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                    }
                    try {
                        conn.outputStream.use { out -> out.write(payloadBytes) }
                        val status = conn.responseCode
                        if (status in 200..299) {
                            val rawResponse = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                            val reply = parseGeminiRestReply(rawResponse)
                            if (reply.isNotBlank()) {
                                synchronized(workingModelCache) { workingModelCache[bucket] = modelId }
                                return reply
                            }
                        } else {
                            val errText = runCatching {
                                conn.errorStream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                            }.getOrNull().orEmpty()
                            lastError = IllegalStateException("Gemini Vision HTTP $status")
                            if (status == 401 || status == 403 || (status == 400 && errText.contains("API_KEY", ignoreCase = true))) {
                                throw lastError!!
                            }
                        }
                    } finally {
                        conn.disconnect()
                    }
                }
                return null
            }

            tryVisionList(initialList)?.let { return@withContext it }
            val discovered = discoverAvailableModels(cleanedKey)
            tryVisionList(discovered)?.let { return@withContext it }
            throw lastError ?: IllegalStateException("User Gemini Vision failed")
        }

        private fun parseGeminiRestReply(rawResponse: String): String {
            val parsed = org.json.JSONObject(rawResponse)
            val candidates = parsed.optJSONArray("candidates") ?: return ""
            if (candidates.length() == 0) return ""
            val contentObj = candidates.getJSONObject(0).optJSONObject("content") ?: return ""
            val partsArr = contentObj.optJSONArray("parts") ?: return ""
            val sb = StringBuilder()
            for (i in 0 until partsArr.length()) {
                val part = partsArr.optJSONObject(i) ?: continue
                // Skip internal reasoning/thought tokens so Brsti never speaks nonsense out loud!
                if (part.optBoolean("thought", false)) continue
                val txt = part.optString("text", "")
                if (txt.isNotEmpty()) sb.append(txt)
            }
            return sb.toString().trim()
        }
    }
}

fun extractCleanGeminiApiKey(raw: String): String {
    val trimmed = raw.trim()
    val aizaMatch = Regex("AIza[0-9A-Za-z_-]{20,}").find(trimmed)
    return aizaMatch?.value ?: trimmed.replace(Regex("\\s+"), "")
}
