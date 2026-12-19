package com.example.data

import android.content.Context
import android.net.Uri
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

private val Context.zaraDataStore by preferencesDataStore(name = "zara_ai_prefs")

class ZaraPreferences(context: Context) {
    private val appContext = context.applicationContext

    private object Keys {
        val INTRO_SEEN = booleanPreferencesKey("intro_animation_seen_v4")
        val AUTO_SPEAK_HINDI = booleanPreferencesKey("auto_speak_hindi_v1")
        val CUSTOM_CHARACTER_PATH = stringPreferencesKey("custom_character_path_v1")
        val USER_GEMINI_API_KEY = stringPreferencesKey("user_gemini_api_key_v1")
        val HOME_THEME_COLOR = stringPreferencesKey("home_theme_color_v1")
        val ELEVENLABS_API_KEY = stringPreferencesKey("elevenlabs_api_key_v1")
        val ELEVENLABS_VOICE_ID = stringPreferencesKey("elevenlabs_voice_id_v1")
        val LOCAL_TRIAL_SECONDS = longPreferencesKey("local_trial_seconds_v1")
        val LOCAL_PREMIUM_ACTIVE = booleanPreferencesKey("local_premium_active_v1")
        val AUTO_REMEMBER_MEMORIES = booleanPreferencesKey("auto_remember_memories_v1")
        val LOCAL_MEMORIES_JSON = stringPreferencesKey("local_memories_json_v1")
        val LOCAL_CHAT_JSON = stringPreferencesKey("local_chat_json_v1")
        val EDGE_LIGHTING_STYLE = stringPreferencesKey("edge_lighting_style_v1")
        val EDGE_LIGHTING_ALWAYS_ON = booleanPreferencesKey("edge_lighting_always_on_v1")
        val VOICE_PRESET_KEY = stringPreferencesKey("voice_preset_key_v1")
        val LOCAL_DAILY_DATE = stringPreferencesKey("local_daily_date_v1")
        val GIRLFRIEND_MODE = booleanPreferencesKey("girlfriend_mode_v1")
        val APP_LANGUAGE = stringPreferencesKey("app_language_v1")
        val VOICE_GUARDIAN_ENABLED = booleanPreferencesKey("voice_guardian_enabled_v1")
        val VOICE_GUARDIAN_PROFILE = stringPreferencesKey("voice_guardian_profile_v1")
        val VOICE_GUARDIAN_SENSITIVITY = stringPreferencesKey("voice_guardian_sensitivity_v1")
        val FLOATING_OVERLAY_ENABLED = booleanPreferencesKey("floating_overlay_enabled_v1")
        val AUTONOMOUS_CHARACTER = booleanPreferencesKey("autonomous_character_v1")
        val VOICE_FEATURE_ACTIVE = booleanPreferencesKey("voice_feature_active_v1")
        val ALWAYS_ACTIVE_24X7 = booleanPreferencesKey("always_active_24x7_v1")
        val NOTIFICATION_READER_ENABLED = booleanPreferencesKey("notification_reader_enabled_v1")
        val CALL_SCREENING_ENABLED = booleanPreferencesKey("call_screening_enabled_v1")
        val CALL_SCREENING_BLOCK_UNKNOWN = booleanPreferencesKey("call_screening_block_unknown_v1")
        val CALL_SCREENING_VIP_NUMBERS = stringPreferencesKey("call_screening_vip_numbers_v1")
        val UI_LANGUAGE = stringPreferencesKey("ui_language_v1")
        val ADMIN_LANGUAGE = stringPreferencesKey("admin_language_v1")
        val AUTO_USER_ID = stringPreferencesKey("auto_user_id_v1")
        val USER_DISPLAY_NAME = stringPreferencesKey("user_display_name_v1")
        val INSTALL_SESSION_ID = stringPreferencesKey("install_session_id_v1")
        val LOCAL_PREMIUM_EXPIRES_AT = longPreferencesKey("local_premium_expires_at_v1")
        val VERIFIED_ADMIN_UID = stringPreferencesKey("verified_admin_uid_v1")
        val ADMIN_STUDIO_API_KEY = stringPreferencesKey("admin_studio_api_key_v1")
        val ADMIN_TIKTOK_ACCOUNTS_JSON = stringPreferencesKey("admin_tiktok_accounts_json_v1")
        val ADMIN_YOUTUBE_CHANNELS_JSON = stringPreferencesKey("admin_youtube_channels_json_v1")
        val ADMIN_YOUTUBE_API_KEY = stringPreferencesKey("admin_youtube_api_key_v1")
        val ADMIN_TIKTOK_ACCESS_TOKEN = stringPreferencesKey("admin_tiktok_access_token_v1")
        val SOCIAL_STATS_CACHE_JSON = stringPreferencesKey("social_stats_cache_json_v1")
        val LAST_REMOTE_COMMAND_ID = stringPreferencesKey("last_remote_command_id_v1")
        val LAST_BROADCAST_ID = stringPreferencesKey("last_broadcast_id_v1")
        val LOCAL_ADMIN_VERIFIED = booleanPreferencesKey("local_admin_verified_v1")
        val TAUGHT_KNOWLEDGE_NOTES = stringPreferencesKey("brsti_taught_knowledge_notes_v1")
        val TAUGHT_QA_JSON = stringPreferencesKey("brsti_taught_qa_json_v1")
        val KIDS_MODE_ACTIVE = booleanPreferencesKey("brsti_kids_mode_active_v1")
        val KIDS_MODE_PIN = stringPreferencesKey("brsti_kids_mode_pin_v1")
        val KIDS_MODE_MINUTES = longPreferencesKey("brsti_kids_mode_minutes_v1")
        val SECRET_DIARY_PIN = stringPreferencesKey("brsti_secret_diary_pin_v1")
        val SECRET_DIARY_NOTES = stringPreferencesKey("brsti_secret_diary_notes_v1")
        val BRSTI_NICKNAME = stringPreferencesKey("brsti_custom_nickname_v1")
        val BRSTI_DRESS_COLOR = stringPreferencesKey("brsti_dress_color_v1")
        val BRSTI_TALK_STYLE = stringPreferencesKey("brsti_talk_style_v1")
        val LAST_DAILY_BONUS_DATE = stringPreferencesKey("brsti_last_daily_bonus_date_v1")
        val REMINDERS_JSON = stringPreferencesKey("brsti_reminders_json_v1")
        val ABUSE_WARNING_COUNT = longPreferencesKey("brsti_abuse_warning_count_v1")
        val LOCAL_DEVICE_BAN_REASON = stringPreferencesKey("brsti_local_device_ban_reason_v1")
    }

    private val onboardingMarkerFile: File
        get() = File(appContext.noBackupFilesDir, "zara_onboarding_complete_v4.marker")

    private val installGuardPrefs by lazy {
        appContext.getSharedPreferences("zara_install_guard_nobackup_v4", Context.MODE_PRIVATE)
    }

    @Suppress("DEPRECATION")
    private fun getCurrentInstallStamp(): String {
        return try {
            val pkgInfo = appContext.packageManager.getPackageInfo(appContext.packageName, 0)
            "${pkgInfo.firstInstallTime}_${pkgInfo.lastUpdateTime}"
        } catch (_: Exception) {
            "install_default"
        }
    }

    /**
     * Triple-check fresh install guard across ALL Android OEMs (Samsung, Xiaomi, Vivo, Oppo, Pixel):
     * Requires DataStore flag + non-backed-up noBackupFilesDir marker + local SharedPrefs stamp
     * matching this exact install's firstInstallTime. Uninstall+Reinstall OR Clear Data ALWAYS
     * resets all three and replays the full Loading Screen + Permission Onboarding!
     */
    private fun hasValidInstallMarker(): Boolean {
        return try {
            val expected = getCurrentInstallStamp()
            val file = onboardingMarkerFile
            val fileOk = file.exists() && file.readText().trim() == expected
            val spOk = installGuardPrefs.getString("install_stamp", "") == expected
            fileOk && spOk
        } catch (_: Exception) {
            false
        }
    }

    val introSeenFlow: Flow<Boolean?> = appContext.zaraDataStore.data
        .map { prefs ->
            val prefDone = prefs[Keys.INTRO_SEEN] ?: false
            prefDone && hasValidInstallMarker()
        }

    val autoSpeakHindiFlow: Flow<Boolean> = appContext.zaraDataStore.data
        .map { prefs -> prefs[Keys.AUTO_SPEAK_HINDI] ?: true }

    val userGeminiApiKeyFlow: Flow<String> = appContext.zaraDataStore.data
        .map { prefs -> prefs[Keys.USER_GEMINI_API_KEY].orEmpty().trim() }

    /** Default home theme is Soft Pink ("pink") as requested; user can switch anytime! */
    val homeThemeColorFlow: Flow<String> = appContext.zaraDataStore.data
        .map { prefs -> prefs[Keys.HOME_THEME_COLOR] ?: "pink" }

    val elevenLabsApiKeyFlow: Flow<String> = appContext.zaraDataStore.data
        .map { prefs -> prefs[Keys.ELEVENLABS_API_KEY].orEmpty().trim() }

    val elevenLabsVoiceIdFlow: Flow<String> = appContext.zaraDataStore.data
        .map { prefs -> prefs[Keys.ELEVENLABS_VOICE_ID].orEmpty().trim() }

    val localTrialSecondsFlow: Flow<Long> = appContext.zaraDataStore.data
        .map { prefs -> prefs[Keys.LOCAL_TRIAL_SECONDS] ?: 0L }

    val localDailyDateFlow: Flow<String> = appContext.zaraDataStore.data
        .map { prefs -> prefs[Keys.LOCAL_DAILY_DATE].orEmpty() }

    val localPremiumActiveFlow: Flow<Boolean> = appContext.zaraDataStore.data
        .map { prefs -> prefs[Keys.LOCAL_PREMIUM_ACTIVE] ?: false }

    val autoRememberFlow: Flow<Boolean> = appContext.zaraDataStore.data
        .map { prefs -> prefs[Keys.AUTO_REMEMBER_MEMORIES] ?: true }

    val edgeLightingStyleFlow: Flow<String> = appContext.zaraDataStore.data
        .map { prefs -> prefs[Keys.EDGE_LIGHTING_STYLE] ?: "rainbow" }

    val edgeLightingAlwaysOnFlow: Flow<Boolean> = appContext.zaraDataStore.data
        .map { prefs -> prefs[Keys.EDGE_LIGHTING_ALWAYS_ON] ?: false }

    val voicePresetFlow: Flow<String> = appContext.zaraDataStore.data
        .map { prefs -> prefs[Keys.VOICE_PRESET_KEY] ?: "nanachan" }

    val girlfriendModeFlow: Flow<Boolean> = appContext.zaraDataStore.data
        .map { prefs -> prefs[Keys.GIRLFRIEND_MODE] ?: false }

    /** "bn" (Bengali default female voice), "hi" (Hindi), "en" (English), "hinglish" (Hinglish) */
    val appLanguageFlow: Flow<String> = appContext.zaraDataStore.data
        .map { prefs -> prefs[Keys.APP_LANGUAGE] ?: "bn" }

    val userDisplayNameFlow: Flow<String> = appContext.zaraDataStore.data
        .map { prefs -> prefs[Keys.USER_DISPLAY_NAME].orEmpty().trim() }

    val installSessionIdFlow: Flow<String> = appContext.zaraDataStore.data
        .map { prefs -> prefs[Keys.INSTALL_SESSION_ID].orEmpty().trim() }

    val voiceGuardianEnabledFlow: Flow<Boolean> = appContext.zaraDataStore.data
        .map { prefs -> prefs[Keys.VOICE_GUARDIAN_ENABLED] ?: false }

    val voiceGuardianProfileFlow: Flow<String> = appContext.zaraDataStore.data
        .map { prefs -> prefs[Keys.VOICE_GUARDIAN_PROFILE].orEmpty() }

    val voiceGuardianSensitivityFlow: Flow<String> = appContext.zaraDataStore.data
        .map { prefs -> prefs[Keys.VOICE_GUARDIAN_SENSITIVITY] ?: "balanced" }

    val floatingOverlayEnabledFlow: Flow<Boolean> = appContext.zaraDataStore.data
        .map { prefs -> prefs[Keys.FLOATING_OVERLAY_ENABLED] ?: false }

    val autonomousCharacterFlow: Flow<Boolean> = appContext.zaraDataStore.data
        .map { prefs -> prefs[Keys.AUTONOMOUS_CHARACTER] ?: true }

    /** ON by default after download; turning OFF puts Zara to sleep & PAUSES the daily limit timer! */
    val voiceFeatureActiveFlow: Flow<Boolean> = appContext.zaraDataStore.data
        .map { prefs -> prefs[Keys.VOICE_FEATURE_ACTIVE] ?: true }

    /** ON by default after onboarding; stays 24/7 wake-word ready ("Zara") until user turns OFF in Settings! */
    val alwaysActive24x7Flow: Flow<Boolean> = appContext.zaraDataStore.data
        .map { prefs -> prefs[Keys.ALWAYS_ACTIVE_24X7] ?: true }

    val notificationReaderEnabledFlow: Flow<Boolean> = appContext.zaraDataStore.data
        .map { prefs -> prefs[Keys.NOTIFICATION_READER_ENABLED] ?: true }

    val callScreeningEnabledFlow: Flow<Boolean> = appContext.zaraDataStore.data
        .map { prefs -> prefs[Keys.CALL_SCREENING_ENABLED] ?: true }

    val callScreeningBlockUnknownFlow: Flow<Boolean> = appContext.zaraDataStore.data
        .map { prefs -> prefs[Keys.CALL_SCREENING_BLOCK_UNKNOWN] ?: false }

    val callScreeningVipNumbersFlow: Flow<String> = appContext.zaraDataStore.data
        .map { prefs -> prefs[Keys.CALL_SCREENING_VIP_NUMBERS].orEmpty() }

    /** Separate UI text language for User Panel ("hi", "bn", "en") — independent of Zara's spoken Hindi voice! */
    val uiLanguageFlow: Flow<String> = appContext.zaraDataStore.data
        .map { prefs -> prefs[Keys.UI_LANGUAGE] ?: "bn" }

    /** Separate UI text language for Admin Panel ("hi", "bn", "en") */
    val adminLanguageFlow: Flow<String> = appContext.zaraDataStore.data
        .map { prefs -> prefs[Keys.ADMIN_LANGUAGE] ?: "bn" }

    /** Auto-generated unique user ID when a user enters a Gemini key on this install */
    val autoUserIdFlow: Flow<String> = appContext.zaraDataStore.data
        .map { prefs -> prefs[Keys.AUTO_USER_ID].orEmpty() }

    val localPremiumExpiresAtFlow: Flow<Long> = appContext.zaraDataStore.data
        .map { prefs -> prefs[Keys.LOCAL_PREMIUM_EXPIRES_AT] ?: 0L }

    val verifiedAdminUidFlow: Flow<String> = appContext.zaraDataStore.data
        .map { prefs -> prefs[Keys.VERIFIED_ADMIN_UID].orEmpty().trim() }

    val localAdminVerifiedFlow: Flow<Boolean> = appContext.zaraDataStore.data
        .map { prefs -> prefs[Keys.LOCAL_ADMIN_VERIFIED] ?: false }

    val adminStudioApiKeyFlow: Flow<String> = appContext.zaraDataStore.data
        .map { prefs -> prefs[Keys.ADMIN_STUDIO_API_KEY].orEmpty().trim() }

    val adminTiktokAccountsFlow: Flow<List<String>> = appContext.zaraDataStore.data
        .map { prefs -> parseStringList(prefs[Keys.ADMIN_TIKTOK_ACCOUNTS_JSON]) }

    val adminYoutubeChannelsFlow: Flow<List<String>> = appContext.zaraDataStore.data
        .map { prefs -> parseStringList(prefs[Keys.ADMIN_YOUTUBE_CHANNELS_JSON]) }

    val adminYoutubeApiKeyFlow: Flow<String> = appContext.zaraDataStore.data
        .map { prefs -> prefs[Keys.ADMIN_YOUTUBE_API_KEY].orEmpty().trim() }

    val adminTiktokAccessTokenFlow: Flow<String> = appContext.zaraDataStore.data
        .map { prefs -> prefs[Keys.ADMIN_TIKTOK_ACCESS_TOKEN].orEmpty().trim() }

    val socialStatsCacheJsonFlow: Flow<String> = appContext.zaraDataStore.data
        .map { prefs -> prefs[Keys.SOCIAL_STATS_CACHE_JSON].orEmpty() }

    val lastRemoteCommandIdFlow: Flow<String> = appContext.zaraDataStore.data
        .map { prefs -> prefs[Keys.LAST_REMOTE_COMMAND_ID].orEmpty() }

    val lastBroadcastIdFlow: Flow<String> = appContext.zaraDataStore.data
        .map { prefs -> prefs[Keys.LAST_BROADCAST_ID].orEmpty() }

    val taughtKnowledgeNotesFlow: Flow<String> = appContext.zaraDataStore.data
        .map { prefs -> prefs[Keys.TAUGHT_KNOWLEDGE_NOTES].orEmpty() }

    val taughtQaJsonFlow: Flow<String> = appContext.zaraDataStore.data
        .map { prefs -> prefs[Keys.TAUGHT_QA_JSON].orEmpty().ifBlank { "[]" } }

    val kidsModeActiveFlow: Flow<Boolean> = appContext.zaraDataStore.data
        .map { prefs -> prefs[Keys.KIDS_MODE_ACTIVE] ?: false }

    val kidsModePinFlow: Flow<String> = appContext.zaraDataStore.data
        .map { prefs -> prefs[Keys.KIDS_MODE_PIN].orEmpty() }

    val kidsModeMinutesFlow: Flow<Int> = appContext.zaraDataStore.data
        .map { prefs -> (prefs[Keys.KIDS_MODE_MINUTES] ?: 30L).toInt().coerceIn(5, 240) }

    val secretDiaryPinFlow: Flow<String> = appContext.zaraDataStore.data
        .map { prefs -> prefs[Keys.SECRET_DIARY_PIN].orEmpty() }

    val secretDiaryNotesFlow: Flow<String> = appContext.zaraDataStore.data
        .map { prefs -> prefs[Keys.SECRET_DIARY_NOTES].orEmpty() }

    val brstiNicknameFlow: Flow<String> = appContext.zaraDataStore.data
        .map { prefs -> prefs[Keys.BRSTI_NICKNAME].orEmpty().ifBlank { "বৃষ্টি" } }

    val brstiDressColorFlow: Flow<String> = appContext.zaraDataStore.data
        .map { prefs -> prefs[Keys.BRSTI_DRESS_COLOR].orEmpty().ifBlank { "pink" } }

    val brstiTalkStyleFlow: Flow<String> = appContext.zaraDataStore.data
        .map { prefs -> prefs[Keys.BRSTI_TALK_STYLE].orEmpty().ifBlank { "sweet" } }

    val lastDailyBonusDateFlow: Flow<String> = appContext.zaraDataStore.data
        .map { prefs -> prefs[Keys.LAST_DAILY_BONUS_DATE].orEmpty() }

    val remindersJsonFlow: Flow<String> = appContext.zaraDataStore.data
        .map { prefs -> prefs[Keys.REMINDERS_JSON].orEmpty().ifBlank { "[]" } }

    val abuseWarningCountFlow: Flow<Int> = appContext.zaraDataStore.data
        .map { prefs -> (prefs[Keys.ABUSE_WARNING_COUNT] ?: 0L).toInt() }

    val localDeviceBanReasonFlow: Flow<String> = appContext.zaraDataStore.data
        .map { prefs -> prefs[Keys.LOCAL_DEVICE_BAN_REASON].orEmpty() }

    val localMemoriesFlow: Flow<List<String>> = appContext.zaraDataStore.data
        .map { prefs -> parseStringList(prefs[Keys.LOCAL_MEMORIES_JSON]) }

    val localChatMessagesFlow: Flow<List<ChatMessage>> = appContext.zaraDataStore.data
        .map { prefs -> parseChatMessages(prefs[Keys.LOCAL_CHAT_JSON]) }

    val customCharacterPathFlow: Flow<String?> = appContext.zaraDataStore.data
        .map { prefs ->
            val path = prefs[Keys.CUSTOM_CHARACTER_PATH]
            if (!path.isNullOrBlank() && File(path).exists()) path else null
        }

    suspend fun markIntroSeen() {
        val stamp = getCurrentInstallStamp()
        withContext(Dispatchers.IO) {
            try {
                onboardingMarkerFile.writeText(stamp)
                installGuardPrefs.edit().putString("install_stamp", stamp).apply()
            } catch (_: Exception) {
            }
        }
        appContext.zaraDataStore.edit { prefs ->
            prefs[Keys.INTRO_SEEN] = true
        }
    }

    suspend fun resetIntroForPreview() {
        withContext(Dispatchers.IO) {
            try {
                if (onboardingMarkerFile.exists()) {
                    onboardingMarkerFile.delete()
                }
                installGuardPrefs.edit().clear().apply()
            } catch (_: Exception) {
            }
        }
        appContext.zaraDataStore.edit { prefs ->
            prefs[Keys.INTRO_SEEN] = false
        }
    }

    suspend fun saveUserGeminiApiKey(apiKey: String) {
        val cleaned = apiKey.trim()
        appContext.zaraDataStore.edit { prefs ->
            if (cleaned.isNotEmpty()) {
                prefs[Keys.USER_GEMINI_API_KEY] = cleaned
            } else {
                prefs.remove(Keys.USER_GEMINI_API_KEY)
            }
        }
    }

    suspend fun saveAdminStudioApiKey(apiKey: String) {
        val cleaned = apiKey.trim()
        appContext.zaraDataStore.edit { prefs ->
            if (cleaned.isNotEmpty()) {
                prefs[Keys.ADMIN_STUDIO_API_KEY] = cleaned
            } else {
                prefs.remove(Keys.ADMIN_STUDIO_API_KEY)
            }
        }
    }

    suspend fun setAdminTiktokAccounts(accounts: List<String>) {
        val cleaned = accounts.map { it.trim().removePrefix("@") }.filter { it.isNotBlank() }.distinct().take(20)
        val arr = JSONArray().apply { cleaned.forEach { put("@$it") } }
        appContext.zaraDataStore.edit { prefs ->
            prefs[Keys.ADMIN_TIKTOK_ACCOUNTS_JSON] = arr.toString()
        }
    }

    suspend fun setAdminYoutubeChannels(channels: List<String>) {
        val cleaned = channels.map { it.trim() }.filter { it.isNotBlank() }.distinct().take(20)
        val arr = JSONArray().apply { cleaned.forEach { put(it) } }
        appContext.zaraDataStore.edit { prefs ->
            prefs[Keys.ADMIN_YOUTUBE_CHANNELS_JSON] = arr.toString()
        }
    }

    suspend fun saveAdminYoutubeApiKey(apiKey: String) {
        val cleaned = apiKey.trim()
        appContext.zaraDataStore.edit { prefs ->
            if (cleaned.isNotEmpty()) prefs[Keys.ADMIN_YOUTUBE_API_KEY] = cleaned
            else prefs.remove(Keys.ADMIN_YOUTUBE_API_KEY)
        }
    }

    suspend fun saveAdminTiktokAccessToken(token: String) {
        val cleaned = token.trim()
        appContext.zaraDataStore.edit { prefs ->
            if (cleaned.isNotEmpty()) prefs[Keys.ADMIN_TIKTOK_ACCESS_TOKEN] = cleaned
            else prefs.remove(Keys.ADMIN_TIKTOK_ACCESS_TOKEN)
        }
    }

    suspend fun saveSocialStatsCacheJson(json: String) {
        appContext.zaraDataStore.edit { prefs ->
            prefs[Keys.SOCIAL_STATS_CACHE_JSON] = json
        }
    }

    suspend fun setLastRemoteCommandId(cmdId: String) {
        appContext.zaraDataStore.edit { prefs ->
            prefs[Keys.LAST_REMOTE_COMMAND_ID] = cmdId
        }
    }

    suspend fun setLastBroadcastId(broadcastId: String) {
        appContext.zaraDataStore.edit { prefs ->
            prefs[Keys.LAST_BROADCAST_ID] = broadcastId
        }
    }

    suspend fun saveTaughtKnowledge(notes: String, qaJson: String) {
        appContext.zaraDataStore.edit { prefs ->
            prefs[Keys.TAUGHT_KNOWLEDGE_NOTES] = notes.trim().take(2000)
            prefs[Keys.TAUGHT_QA_JSON] = qaJson.ifBlank { "[]" }.take(8000)
        }
    }

    suspend fun setKidsMode(active: Boolean, pin: String, minutes: Int) {
        appContext.zaraDataStore.edit { prefs ->
            prefs[Keys.KIDS_MODE_ACTIVE] = active
            prefs[Keys.KIDS_MODE_PIN] = pin.filter(Char::isDigit).take(4)
            prefs[Keys.KIDS_MODE_MINUTES] = minutes.coerceIn(5, 240).toLong()
        }
    }

    suspend fun saveSecretDiary(pin: String, notes: String) {
        appContext.zaraDataStore.edit { prefs ->
            prefs[Keys.SECRET_DIARY_PIN] = pin.take(12)
            prefs[Keys.SECRET_DIARY_NOTES] = notes.take(4000)
        }
    }

    suspend fun saveBrstiCustomization(nickname: String, dressColor: String, talkStyle: String) {
        appContext.zaraDataStore.edit { prefs ->
            prefs[Keys.BRSTI_NICKNAME] = nickname.trim().take(24).ifBlank { "বৃষ্টি" }
            prefs[Keys.BRSTI_DRESS_COLOR] = dressColor.ifBlank { "pink" }
            prefs[Keys.BRSTI_TALK_STYLE] = talkStyle.ifBlank { "sweet" }
        }
    }

    suspend fun markDailyBonusClaimed(dateKey: String) {
        appContext.zaraDataStore.edit { prefs ->
            prefs[Keys.LAST_DAILY_BONUS_DATE] = dateKey
        }
    }

    suspend fun saveBrstiRemindersJson(json: String) {
        appContext.zaraDataStore.edit { prefs ->
            prefs[Keys.REMINDERS_JSON] = json.ifBlank { "[]" }.take(6000)
        }
    }

    suspend fun incrementAbuseWarningCount(): Int {
        var next = 0
        appContext.zaraDataStore.edit { prefs ->
            val curr = (prefs[Keys.ABUSE_WARNING_COUNT] ?: 0L).toInt()
            next = curr + 1
            prefs[Keys.ABUSE_WARNING_COUNT] = next.toLong()
        }
        return next
    }

    suspend fun setLocalDeviceBanReason(reason: String) {
        appContext.zaraDataStore.edit { prefs ->
            if (reason.isBlank()) prefs.remove(Keys.LOCAL_DEVICE_BAN_REASON)
            else prefs[Keys.LOCAL_DEVICE_BAN_REASON] = reason.take(240)
        }
    }

    suspend fun setHomeThemeColor(colorKey: String) {
        appContext.zaraDataStore.edit { prefs ->
            prefs[Keys.HOME_THEME_COLOR] = colorKey
        }
    }

    suspend fun saveElevenLabsConfig(apiKey: String, voiceId: String) {
        appContext.zaraDataStore.edit { prefs ->
            val k = apiKey.trim()
            val v = voiceId.trim()
            if (k.isNotEmpty()) prefs[Keys.ELEVENLABS_API_KEY] = k else prefs.remove(Keys.ELEVENLABS_API_KEY)
            if (v.isNotEmpty()) prefs[Keys.ELEVENLABS_VOICE_ID] = v else prefs.remove(Keys.ELEVENLABS_VOICE_ID)
        }
    }

    suspend fun setLocalTrialSeconds(seconds: Long, dateKey: String = "") {
        appContext.zaraDataStore.edit { prefs ->
            prefs[Keys.LOCAL_TRIAL_SECONDS] = seconds.coerceIn(0L, 86400L)
            if (dateKey.isNotBlank()) {
                prefs[Keys.LOCAL_DAILY_DATE] = dateKey
            }
        }
    }

    suspend fun setEdgeLightingStyle(styleKey: String) {
        appContext.zaraDataStore.edit { prefs ->
            prefs[Keys.EDGE_LIGHTING_STYLE] = styleKey
        }
    }

    suspend fun setEdgeLightingAlwaysOn(enabled: Boolean) {
        appContext.zaraDataStore.edit { prefs ->
            prefs[Keys.EDGE_LIGHTING_ALWAYS_ON] = enabled
        }
    }

    suspend fun setVoicePreset(presetKey: String) {
        appContext.zaraDataStore.edit { prefs ->
            prefs[Keys.VOICE_PRESET_KEY] = presetKey
        }
    }

    /**
     * Initializes an independent female voice preset uniquely for this physical device
     * ONLY if the device doesn't have one saved yet. Any voice picked on this phone stays
     * saved strictly on this device without affecting other phones.
     */
    suspend fun ensurePerDeviceDefaultVoice(deviceIdSeed: String): String {
        var resolved = "nanachan"
        appContext.zaraDataStore.edit { prefs ->
            val current = prefs[Keys.VOICE_PRESET_KEY].orEmpty().trim()
            if (current.isNotEmpty()) {
                resolved = current
            } else {
                val index = kotlin.math.abs(deviceIdSeed.hashCode()) % ZARA_VOICE_PRESETS.size
                resolved = ZARA_VOICE_PRESETS[index].key
                prefs[Keys.VOICE_PRESET_KEY] = resolved
            }
        }
        return resolved
    }

    suspend fun setGirlfriendMode(enabled: Boolean) {
        appContext.zaraDataStore.edit { prefs ->
            prefs[Keys.GIRLFRIEND_MODE] = enabled
        }
    }

    suspend fun setAppLanguage(langCode: String) {
        appContext.zaraDataStore.edit { prefs ->
            prefs[Keys.APP_LANGUAGE] = langCode
        }
    }

    suspend fun setVoiceGuardianEnabled(enabled: Boolean) {
        appContext.zaraDataStore.edit { prefs ->
            prefs[Keys.VOICE_GUARDIAN_ENABLED] = enabled
        }
    }

    suspend fun saveVoiceGuardianProfile(profileJson: String) {
        appContext.zaraDataStore.edit { prefs ->
            if (profileJson.isBlank()) prefs.remove(Keys.VOICE_GUARDIAN_PROFILE)
            else prefs[Keys.VOICE_GUARDIAN_PROFILE] = profileJson
        }
    }

    suspend fun setVoiceGuardianSensitivity(level: String) {
        appContext.zaraDataStore.edit { prefs ->
            prefs[Keys.VOICE_GUARDIAN_SENSITIVITY] = level
        }
    }

    suspend fun setFloatingOverlayEnabled(enabled: Boolean) {
        appContext.zaraDataStore.edit { prefs ->
            prefs[Keys.FLOATING_OVERLAY_ENABLED] = enabled
        }
    }

    suspend fun setAutonomousCharacter(enabled: Boolean) {
        appContext.zaraDataStore.edit { prefs ->
            prefs[Keys.AUTONOMOUS_CHARACTER] = enabled
        }
    }

    suspend fun setVoiceFeatureActive(enabled: Boolean) {
        appContext.zaraDataStore.edit { prefs ->
            prefs[Keys.VOICE_FEATURE_ACTIVE] = enabled
        }
    }

    suspend fun setAlwaysActive24x7(enabled: Boolean) {
        appContext.zaraDataStore.edit { prefs ->
            prefs[Keys.ALWAYS_ACTIVE_24X7] = enabled
        }
    }

    suspend fun setNotificationReaderEnabled(enabled: Boolean) {
        appContext.zaraDataStore.edit { prefs ->
            prefs[Keys.NOTIFICATION_READER_ENABLED] = enabled
        }
    }

    suspend fun setVerifiedAdminUid(uid: String) {
        val cleaned = uid.trim()
        appContext.zaraDataStore.edit { prefs ->
            if (cleaned.isNotEmpty()) {
                prefs[Keys.VERIFIED_ADMIN_UID] = cleaned
            } else {
                prefs.remove(Keys.VERIFIED_ADMIN_UID)
            }
        }
    }

    suspend fun setLocalAdminVerified(verified: Boolean) {
        appContext.zaraDataStore.edit { prefs ->
            prefs[Keys.LOCAL_ADMIN_VERIFIED] = verified
        }
    }

    suspend fun setCallScreeningEnabled(enabled: Boolean) {
        appContext.zaraDataStore.edit { prefs ->
            prefs[Keys.CALL_SCREENING_ENABLED] = enabled
        }
    }

    suspend fun setCallScreeningBlockUnknown(enabled: Boolean) {
        appContext.zaraDataStore.edit { prefs ->
            prefs[Keys.CALL_SCREENING_BLOCK_UNKNOWN] = enabled
        }
    }

    suspend fun setCallScreeningVipNumbers(rawNumbers: String) {
        appContext.zaraDataStore.edit { prefs ->
            prefs[Keys.CALL_SCREENING_VIP_NUMBERS] = rawNumbers.trim().take(500)
        }
    }

    suspend fun setLocalPremiumActive(active: Boolean, expiresAtMillis: Long = 0L) {
        appContext.zaraDataStore.edit { prefs ->
            prefs[Keys.LOCAL_PREMIUM_ACTIVE] = active
            prefs[Keys.LOCAL_PREMIUM_EXPIRES_AT] = if (active) expiresAtMillis else 0L
        }
    }

    suspend fun setUiLanguage(langCode: String) {
        appContext.zaraDataStore.edit { prefs ->
            prefs[Keys.UI_LANGUAGE] = langCode
        }
    }

    suspend fun setAdminLanguage(langCode: String) {
        appContext.zaraDataStore.edit { prefs ->
            prefs[Keys.ADMIN_LANGUAGE] = langCode
        }
    }

    suspend fun ensureAutoUserId(): String {
        var existing = ""
        appContext.zaraDataStore.edit { prefs ->
            val current = prefs[Keys.AUTO_USER_ID].orEmpty().trim()
            if (current.isNotEmpty()) {
                existing = current
            } else {
                val generated = "BRSTI-" + java.util.UUID.randomUUID().toString()
                    .replace("-", "").take(8).uppercase()
                prefs[Keys.AUTO_USER_ID] = generated
                existing = generated
            }
            if (prefs[Keys.INSTALL_SESSION_ID].isNullOrBlank()) {
                prefs[Keys.INSTALL_SESSION_ID] = "SES-" + java.util.UUID.randomUUID().toString()
                    .replace("-", "").take(10).uppercase()
            }
        }
        return existing
    }

    suspend fun ensureInstallSessionId(): String {
        val currentStamp = getCurrentInstallStamp()
        val storedStamp = runCatching { installGuardPrefs.getString("session_install_stamp", "") }.getOrNull().orEmpty()
        val needsFreshSession = storedStamp != currentStamp
        var session = ""
        appContext.zaraDataStore.edit { prefs ->
            val current = prefs[Keys.INSTALL_SESSION_ID].orEmpty().trim()
            if (current.isNotEmpty() && !needsFreshSession) {
                session = current
            } else {
                val generated = "SES-" + java.util.UUID.randomUUID().toString()
                    .replace("-", "").take(10).uppercase()
                prefs[Keys.INSTALL_SESSION_ID] = generated
                session = generated
            }
        }
        runCatching {
            installGuardPrefs.edit().putString("session_install_stamp", currentStamp).apply()
        }
        return session
    }

    suspend fun saveUserDisplayName(name: String) {
        appContext.zaraDataStore.edit { prefs ->
            prefs[Keys.USER_DISPLAY_NAME] = name.trim().take(60)
        }
    }

    suspend fun setAutoRemember(enabled: Boolean) {
        appContext.zaraDataStore.edit { prefs ->
            prefs[Keys.AUTO_REMEMBER_MEMORIES] = enabled
        }
    }

    suspend fun addLocalMemory(memory: String) {
        val cleaned = memory.trim().take(240)
        if (cleaned.isEmpty()) return
        appContext.zaraDataStore.edit { prefs ->
            val current = parseStringList(prefs[Keys.LOCAL_MEMORIES_JSON]).toMutableList()
            if (!current.contains(cleaned)) {
                current.add(0, cleaned)
            }
            val trimmed = current.take(40)
            val arr = JSONArray()
            trimmed.forEach { arr.put(it) }
            prefs[Keys.LOCAL_MEMORIES_JSON] = arr.toString()
        }
    }

    suspend fun deleteLocalMemory(memory: String) {
        appContext.zaraDataStore.edit { prefs ->
            val current = parseStringList(prefs[Keys.LOCAL_MEMORIES_JSON]).filterNot { it == memory }
            val arr = JSONArray()
            current.forEach { arr.put(it) }
            prefs[Keys.LOCAL_MEMORIES_JSON] = arr.toString()
        }
    }

    suspend fun appendLocalChatMessage(sender: String, content: String) {
        val cleaned = content.trim().take(4000)
        if (cleaned.isEmpty()) return
        appContext.zaraDataStore.edit { prefs ->
            val current = parseChatMessages(prefs[Keys.LOCAL_CHAT_JSON]).toMutableList()
            current.add(
                ChatMessage(
                    id = "local_${System.currentTimeMillis()}_${current.size}",
                    sender = sender,
                    content = cleaned
                )
            )
            val arr = JSONArray()
            current.takeLast(60).forEach { msg ->
                arr.put(
                    JSONObject()
                        .put("id", msg.id)
                        .put("sender", msg.sender)
                        .put("content", msg.content)
                )
            }
            prefs[Keys.LOCAL_CHAT_JSON] = arr.toString()
        }
    }

    suspend fun clearLocalChatMessages() {
        appContext.zaraDataStore.edit { prefs ->
            prefs.remove(Keys.LOCAL_CHAT_JSON)
        }
    }

    suspend fun setAutoSpeakHindi(enabled: Boolean) {
        appContext.zaraDataStore.edit { prefs ->
            prefs[Keys.AUTO_SPEAK_HINDI] = enabled
        }
    }

    suspend fun saveCustomCharacterFromUri(uri: Uri): Boolean = withContext(Dispatchers.IO) {
        try {
            val destFile = File(appContext.filesDir, "zara_custom_character_${System.currentTimeMillis()}.jpg")
            appContext.contentResolver.openInputStream(uri)?.use { input ->
                destFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            } ?: return@withContext false

            appContext.filesDir.listFiles()?.forEach { file ->
                if (file.name.startsWith("zara_custom_character_") && file.absolutePath != destFile.absolutePath) {
                    file.delete()
                }
            }

            appContext.zaraDataStore.edit { prefs ->
                prefs[Keys.CUSTOM_CHARACTER_PATH] = destFile.absolutePath
            }
            true
        } catch (_: Exception) {
            false
        }
    }

    suspend fun clearCustomCharacter() = withContext(Dispatchers.IO) {
        appContext.filesDir.listFiles()?.forEach { file ->
            if (file.name.startsWith("zara_custom_character_")) {
                file.delete()
            }
        }
        appContext.zaraDataStore.edit { prefs ->
            prefs.remove(Keys.CUSTOM_CHARACTER_PATH)
        }
    }

    private fun parseStringList(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            List(arr.length()) { idx -> arr.optString(idx, "") }.filter { it.isNotBlank() }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun parseChatMessages(raw: String?): List<ChatMessage> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            List(arr.length()) { idx ->
                val obj = arr.getJSONObject(idx)
                ChatMessage(
                    id = obj.optString("id", "m_$idx"),
                    sender = obj.optString("sender", "user"),
                    content = obj.optString("content", "")
                )
            }.filter { it.content.isNotBlank() }
        } catch (_: Exception) {
            emptyList()
        }
    }
}
