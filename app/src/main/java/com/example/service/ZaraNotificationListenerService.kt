package com.example.service

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.example.data.BOOTSTRAPPED_ADMIN_EMAIL
import com.example.data.CreatorSocialTracker
import com.example.data.HindiVoiceController
import com.example.data.LiveSocialNotificationEvent
import com.example.data.ZaraPreferences
import com.example.firebase.safeFirebaseAuth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.lang.ref.WeakReference
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/**
 * Play-Policy Compliant Smart Notification Reader for Zara Ai (SUPER ADMIN EXCLUSIVE):
 * Detects incoming notifications from WhatsApp, Instagram, Facebook, Messenger, Telegram,
 * Snapchat, Gmail, SMS, and other messaging/social apps ONLY on the Super Admin's account,
 * and announces sender + app aloud via Zara's strictly female voice!
 * Regular users NEVER trigger notification speech on their accounts.
 */
class ZaraNotificationListenerService : NotificationListenerService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var voiceController: HindiVoiceController? = null
    private var preferences: ZaraPreferences? = null
    private val recentAnnouncementTimes = ConcurrentHashMap<String, Long>()

    override fun onCreate() {
        super.onCreate()
        instanceRef = WeakReference(this)
        preferences = ZaraPreferences(applicationContext)
        voiceController = HindiVoiceController(applicationContext)
        serviceScope.launch {
            preferences?.notificationReaderEnabledFlow?.collect { enabled ->
                if (!enabled) {
                    voiceController?.stopSpeaking()
                }
            }
        }
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null) return
        val authUser = safeFirebaseAuth()?.currentUser
        val pkg = sbn.packageName ?: return
        if (pkg == packageName || pkg == "android" || pkg == "com.android.systemui") return

        val notification = sbn.notification ?: return
        val flags = notification.flags
        // Skip ongoing foreground notifications & group summaries so Brsti only reads real new alerts
        if ((flags and Notification.FLAG_ONGOING_EVENT) != 0) return
        if ((flags and Notification.FLAG_GROUP_SUMMARY) != 0) return

        val extras = notification.extras ?: return
        val rawTitle = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val rawConversation = extras.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE)?.toString()?.trim().orEmpty()
        val rawSubText = extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString()?.trim().orEmpty()
        val rawBigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()?.trim().orEmpty()
        val rawText = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
            .ifBlank { rawBigText }

        val isBrowserApp = isBrowserOrWebsiteApp(pkg)
        val senderName = when {
            isBrowserApp && rawSubText.isNotBlank() && rawTitle.isNotBlank() -> "$rawSubText — $rawTitle"
            rawConversation.isNotBlank() && rawTitle.isNotBlank() && !rawTitle.equals(rawConversation, ignoreCase = true) ->
                "$rawTitle ($rawConversation)"
            rawTitle.isNotBlank() -> rawTitle
            rawSubText.isNotBlank() -> rawSubText
            else -> ""
        }.take(72)

        if (senderName.isBlank() && rawText.isBlank()) return

        // Smart 6-second deduplication per app+sender to prevent spam
        val dedupeKey = "$pkg|$senderName"
        val now = System.currentTimeMillis()
        val lastAt = recentAnnouncementTimes[dedupeKey] ?: 0L
        if (now - lastAt < 6_000L) return
        recentAnnouncementTimes[dedupeKey] = now

        val appLabel = if (isBrowserApp && rawSubText.isNotBlank()) {
            rawSubText.take(36)
        } else {
            resolveFriendlyAppName(pkg)
        }
        val isSocialApp = isSocialOrMessagingApp(pkg)

        serviceScope.launch {
            val prefs = preferences ?: return@launch
            // STRICT SUPER-ADMIN-ONLY GATE: Regular user accounts MUST NEVER hear incoming message alerts!
            val isBootstrappedAdmin = authUser != null &&
                authUser.email?.equals(BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true) == true &&
                authUser.isEmailVerified
            val verifiedAdminUid = prefs.verifiedAdminUidFlow.first()
            val isCloudVerifiedAdmin = authUser != null &&
                verifiedAdminUid.isNotBlank() &&
                verifiedAdminUid == authUser.uid
            val isLocalAdmin = prefs.localAdminVerifiedFlow.first()
            val isSuperAdmin = isBootstrappedAdmin || isCloudVerifiedAdmin || isLocalAdmin
            if (!isSuperAdmin) return@launch

            val readerEnabled = prefs.notificationReaderEnabledFlow.first()
            val voiceOn = prefs.voiceFeatureActiveFlow.first()
            val autoSpeak = prefs.autoSpeakHindiFlow.first()
            if (!readerEnabled || !voiceOn || !autoSpeak) return@launch

            val lang = prefs.appLanguageFlow.first().lowercase(Locale.ROOT)
            val voicePreset = prefs.voicePresetFlow.first()
            val gfMode = prefs.girlfriendModeFlow.first()
            val elevenKey = prefs.elevenLabsApiKeyFlow.first()
            val geminiKey = prefs.userGeminiApiKeyFlow.first().ifBlank {
                prefs.adminStudioApiKeyFlow.first()
            }

            voiceController?.configureGeminiApiKey(geminiKey)
            voiceController?.configureElevenLabs(elevenKey, "")
            voiceController?.applyVoicePreset(voicePreset)
            voiceController?.setLanguage(lang)
            voiceController?.setGirlfriendMode(gfMode)

            val tiktokOrYoutubeEvent = detectSocialEngagementEvent(pkg, rawTitle, rawText)
            if (tiktokOrYoutubeEvent != null) {
                CreatorSocialTracker.emitLiveNotificationEvent(tiktokOrYoutubeEvent)
                val socialLine = when (lang) {
                    "bn" -> tiktokOrYoutubeEvent.announcementBn
                    "en" -> tiktokOrYoutubeEvent.announcementEn
                    else -> tiktokOrYoutubeEvent.announcementHi
                }
                voiceController?.speakHindi(socialLine)
                return@launch
            }

            val announcement = buildAnnouncementLine(
                lang = lang,
                appName = appLabel,
                senderName = if (isBrowserApp) rawTitle.ifBlank { senderName } else senderName,
                isSocial = isSocialApp,
                isWebsite = isBrowserApp
            )
            voiceController?.speakHindi(announcement)
        }
    }

    private fun detectSocialEngagementEvent(
        pkg: String,
        rawTitle: String,
        rawText: String
    ): LiveSocialNotificationEvent? {
        val p = pkg.lowercase(Locale.ROOT)
        val isTikTok = "musically" in p || "ugc.trill" in p || "tiktok" in p
        val isYouTube = "youtube" in p
        if (!isTikTok && !isYouTube) return null

        val combined = "$rawTitle $rawText".lowercase(Locale.ROOT)
        val actor = rawTitle.replace(Regex("started following.*|followed you.*", RegexOption.IGNORE_CASE), "")
            .trim()
            .ifBlank { if (isTikTok) "TikTok User" else "YouTube Viewer" }
            .take(40)

        return when {
            isTikTok && ("follow" in combined || "ফলো" in combined) -> LiveSocialNotificationEvent(
                platform = "tiktok",
                accountOrActor = actor,
                eventType = "follow",
                announcementBn = "টিকটকে $actor আপনাকে ফলো করেছে।",
                announcementHi = "टिकटॉक पर $actor ने आपको फॉलो किया है।",
                announcementEn = "$actor started following you on TikTok."
            )
            isTikTok && ("like" in combined || "লাইক" in combined || "loved" in combined) -> LiveSocialNotificationEvent(
                platform = "tiktok",
                accountOrActor = actor,
                eventType = "like",
                announcementBn = "টিকটকে $actor আপনার ভিডিওতে লাইক দিয়েছে।",
                announcementHi = "टिकटॉक पर $actor ने आपके वीडियो को लाइक किया है।",
                announcementEn = "$actor liked your TikTok video."
            )
            isTikTok && ("view" in combined || "ভিউ" in combined || "comment" in combined) -> LiveSocialNotificationEvent(
                platform = "tiktok",
                accountOrActor = actor,
                eventType = "view",
                announcementBn = "টিকটক আপডেট: $actor থেকে নতুন অ্যাক্টিভিটি এসেছে।",
                announcementHi = "टिकटॉक अपडेट: $actor की ओर से नई गतिविधि आई है।",
                announcementEn = "TikTok activity from $actor."
            )
            isYouTube && ("subscrib" in combined || "সাবস্ক্রাইব" in combined) -> LiveSocialNotificationEvent(
                platform = "youtube",
                accountOrActor = actor,
                eventType = "follow",
                announcementBn = "ইউটিউবে নতুন সাবস্ক্রাইবার: $actor।",
                announcementHi = "यूट्यूब पर नया सब्सक्राइबर: $actor।",
                announcementEn = "New YouTube subscriber: $actor."
            )
            else -> null
        }
    }

    private fun buildAnnouncementLine(
        lang: String,
        appName: String,
        senderName: String,
        isSocial: Boolean,
        isWebsite: Boolean = false
    ): String {
        val cleanSender = senderName
            .replace(Regex("\\d+\\s+new\\s+messages?", RegexOption.IGNORE_CASE), "")
            .replace("অ্যাকাউন্ট", "")
            .trim()

        return when (lang) {
            "bn" -> when {
                isWebsite && cleanSender.isNotBlank() ->
                    "$appName ওয়েবসাইট থেকে $cleanSender নোটিফিকেশন এসেছে।"
                isWebsite ->
                    "$appName ওয়েবসাইট থেকে নতুন নোটিফিকেশন এসেছে।"
                cleanSender.isNotBlank() && isSocial ->
                    "$appName থেকে $cleanSender মেসেজ দিয়েছে।"
                cleanSender.isNotBlank() ->
                    "$appName থেকে $cleanSender নোটিফিকেশন দিয়েছে।"
                else ->
                    "$appName থেকে নতুন মেসেজ এসেছে।"
            }
            "en" -> when {
                isWebsite && cleanSender.isNotBlank() ->
                    "Website alert from $appName: $cleanSender."
                isWebsite ->
                    "New website notification from $appName."
                cleanSender.isNotBlank() && isSocial ->
                    "$appName message from $cleanSender."
                cleanSender.isNotBlank() ->
                    "$appName alert from $cleanSender."
                else ->
                    "New notification on $appName."
            }
            "hinglish" -> when {
                isWebsite && cleanSender.isNotBlank() ->
                    "$appName website se $cleanSender notification aaya hai."
                isWebsite ->
                    "$appName website se naya notification aaya hai."
                cleanSender.isNotBlank() && isSocial ->
                    "$appName par $cleanSender ka message aaya hai."
                cleanSender.isNotBlank() ->
                    "$appName par $cleanSender ka notification aaya hai."
                else ->
                    "$appName se naya message aaya hai."
            }
            else -> when {
                isWebsite && cleanSender.isNotBlank() ->
                    "$appName वेबसाइट से $cleanSender का नोटिफिकेशन आया है।"
                isWebsite ->
                    "$appName वेबसाइट से नया नोटिफिकेशन आया है।"
                cleanSender.isNotBlank() && isSocial ->
                    "$appName पर $cleanSender का नया मैसेज आया है।"
                cleanSender.isNotBlank() ->
                    "$appName पर $cleanSender का नया नोटिफिकेशन आया है।"
                else ->
                    "$appName ऐप से नया मैसेज आया है।"
            }
        }
    }

    private fun isBrowserOrWebsiteApp(pkg: String): Boolean {
        val p = pkg.lowercase(Locale.ROOT)
        return listOf(
            "com.android.chrome", "com.chrome", "com.microsoft.emmx",
            "com.brave.browser", "com.sec.android.app.sbrowser",
            "org.mozilla.firefox", "com.opera.browser", "com.opera.mini",
            "com.ucmobile", "com.vivaldi.browser", "com.duckduckgo"
        ).any { it in p }
    }

    private fun isSocialOrMessagingApp(pkg: String): Boolean {
        val p = pkg.lowercase(Locale.ROOT)
        return listOf(
            "whatsapp", "instagram", "facebook", "orca", "messenger",
            "telegram", "snapchat", "twitter", "x.", "discord",
            "linkedin", "viber", "signal", "messaging", "mms", "gmail",
            "musically", "trill", "tiktok"
        ).any { it in p }
    }

    private fun resolveFriendlyAppName(pkg: String): String {
        return when (pkg.lowercase(Locale.ROOT)) {
            "com.whatsapp" -> "WhatsApp"
            "com.whatsapp.w4b" -> "WhatsApp Business"
            "com.instagram.android" -> "Instagram"
            "com.facebook.katana", "com.facebook.lite" -> "Facebook"
            "com.facebook.orca", "com.facebook.mlite" -> "Messenger"
            "org.telegram.messenger", "org.telegram.messenger.web" -> "Telegram"
            "com.snapchat.android" -> "Snapchat"
            "com.twitter.android" -> "X"
            "com.google.android.gm" -> "Gmail"
            "com.google.android.apps.messaging" -> "Messages"
            "com.google.android.youtube", "com.google.android.apps.youtube.studio" -> "YouTube"
            "com.zhiliaoapp.musically", "com.ss.android.ugc.trill", "com.zhiliaoapp.musically.go" -> "TikTok"
            "com.discord" -> "Discord"
            "com.linkedin.android" -> "LinkedIn"
            "com.android.chrome" -> "Chrome"
            "com.microsoft.emmx" -> "Edge"
            "com.brave.browser" -> "Brave"
            "com.sec.android.app.sbrowser" -> "Samsung Internet"
            "org.mozilla.firefox" -> "Firefox"
            "com.opera.browser", "com.opera.mini.native" -> "Opera"
            else -> try {
                val pm = packageManager
                val appInfo = pm.getApplicationInfo(pkg, 0)
                pm.getApplicationLabel(appInfo).toString().ifBlank { pkg }
            } catch (_: Exception) {
                pkg.substringAfterLast('.')
            }
        }
    }

    override fun onDestroy() {
        if (instanceRef?.get() === this) {
            instanceRef = null
        }
        voiceController?.release()
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        @Volatile
        private var instanceRef: WeakReference<ZaraNotificationListenerService>? = null

        fun stopCurrentAnnouncement() {
            instanceRef?.get()?.voiceController?.stopSpeaking()
        }

        fun isNotificationAccessEnabled(context: Context): Boolean {
            return try {
                val flat = Settings.Secure.getString(
                    context.contentResolver,
                    "enabled_notification_listeners"
                ).orEmpty()
                val expected = ComponentName(context, ZaraNotificationListenerService::class.java).flattenToString()
                flat.contains(expected) || flat.contains(context.packageName)
            } catch (_: Exception) {
                false
            }
        }

        fun openNotificationAccessSettings(context: Context) {
            try {
                val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(intent)
            } catch (_: Exception) {
                try {
                    context.startActivity(Intent(Settings.ACTION_SETTINGS).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK
                    })
                } catch (_: Exception) {
                }
            }
        }
    }
}
