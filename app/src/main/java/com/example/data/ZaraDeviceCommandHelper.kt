package com.example.data

import android.Manifest
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
import android.os.BatteryManager
import android.provider.CallLog
import android.provider.ContactsContract
import android.provider.MediaStore
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.example.service.ZaraDeviceAdminReceiver
import com.example.service.ZaraPhoneControlAccessibilityService
import java.util.Locale

data class InstalledAppItem(
    val label: String,
    val packageName: String,
    val icon: Drawable,
    val componentName: ComponentName? = null
)

data class DeviceCommandResult(
    val handled: Boolean,
    val replyText: String = "",
    val launchedAppName: String? = null,
    val flashlightState: Boolean? = null
)

/**
 * Real Android Device Controller for Brsti Ai:
 * - Launches ANY installed app (including multi-app launch together) via PackageManager
 * - Full phone navigation: Back, Home, Recents, Scroll Up/Down, Swipe Left/Right, Screenshot, Notifications
 * - Tap/Click UI elements by text & Type messages directly into focused inputs via Accessibility Service
 * - Instant Screen Lock via Accessibility GLOBAL_ACTION_LOCK_SCREEN or DevicePolicyManager
 * - Contacts-aware WhatsApp / SMS Messaging to anyone
 * - Direct Website, Social Profile, YouTube & Google Search opening
 * - Flashlight, Volume, Battery & Dialer
 */
object ZaraDeviceCommandHelper {

    @Volatile
    var isTorchOn: Boolean = false
        private set

    private data class AppAliasRule(
        val labelKeywords: List<String>,
        val packageKeywords: List<String>,
        val spokenVariants: List<String>
    )

    private val APP_ALIAS_RULES: List<AppAliasRule> = listOf(
        AppAliasRule(
            labelKeywords = listOf("youtube"),
            packageKeywords = listOf("com.google.android.youtube"),
            spokenVariants = listOf("youtube", "yt", "यूट्यूब", "ইউটিউব")
        ),
        AppAliasRule(
            labelKeywords = listOf("whatsapp business", "wa business"),
            packageKeywords = listOf("com.whatsapp.w4b"),
            spokenVariants = listOf("whatsapp business", "হোয়াটসঅ্যাপ বিজনেস", "व्हाट्सएप बिजनेस")
        ),
        AppAliasRule(
            labelKeywords = listOf("whatsapp"),
            packageKeywords = listOf("com.whatsapp"),
            spokenVariants = listOf("whatsapp", "what's app", "whats app", "व्हाट्सएप", "व्हाट्सऐप", "হোয়াটসঅ্যাপ", "হোয়াটসঅ্যাপ")
        ),
        AppAliasRule(
            labelKeywords = listOf("facebook lite", "fb lite"),
            packageKeywords = listOf("com.facebook.lite"),
            spokenVariants = listOf("facebook lite", "fb lite", "ফেসবুক লাইট", "फेसबुक लाइट")
        ),
        AppAliasRule(
            labelKeywords = listOf("messenger"),
            packageKeywords = listOf("com.facebook.orca", "com.facebook.mlite"),
            spokenVariants = listOf("messenger", "fb messenger", "মেসেঞ্জার", "ম্যাসেঞ্জার", "मैसेंजर")
        ),
        AppAliasRule(
            labelKeywords = listOf("facebook"),
            packageKeywords = listOf("com.facebook.katana"),
            spokenVariants = listOf("facebook", "fb", "फेसबुक", "ফেসবুক")
        ),
        AppAliasRule(
            labelKeywords = listOf("instagram"),
            packageKeywords = listOf("com.instagram.android"),
            spokenVariants = listOf("instagram", "insta", "इंस्टाग्राम", "ইনস্টাগ্রাম", "ইন্সটাগ্রাম")
        ),
        AppAliasRule(
            labelKeywords = listOf("tiktok", "tik tok"),
            packageKeywords = listOf("com.zhiliaoapp.musically", "com.ss.android.ugc.trill"),
            spokenVariants = listOf("tiktok", "tik tok", "টিকটক", "টিক টক", "टिकटॉक", "टिक टॉक")
        ),
        AppAliasRule(
            labelKeywords = listOf("telegram"),
            packageKeywords = listOf("org.telegram.messenger", "org.telegram"),
            spokenVariants = listOf("telegram", "টেলিগ্রাম", "टेलीग्राम")
        ),
        AppAliasRule(
            labelKeywords = listOf("snapchat"),
            packageKeywords = listOf("com.snapchat.android"),
            spokenVariants = listOf("snapchat", "স্ন্যাপচ্যাট", "स्नैपचैट")
        ),
        AppAliasRule(
            labelKeywords = listOf("imo"),
            packageKeywords = listOf("com.imo.android.imoim"),
            spokenVariants = listOf("imo", "ইমো", "इमो")
        ),
        AppAliasRule(
            labelKeywords = listOf("chrome"),
            packageKeywords = listOf("com.android.chrome"),
            spokenVariants = listOf("chrome", "क्रोम", "ক্রোম", "browser", "ব্রাউজার")
        ),
        AppAliasRule(
            labelKeywords = listOf("google"),
            packageKeywords = listOf("com.google.android.googlequicksearchbox"),
            spokenVariants = listOf("google", "গুগল", "गूगल")
        ),
        AppAliasRule(
            labelKeywords = listOf("gmail"),
            packageKeywords = listOf("com.google.android.gm"),
            spokenVariants = listOf("gmail", "email", "mail", "জিমেইল", "ইমেইল", "जीमेल")
        ),
        AppAliasRule(
            labelKeywords = listOf("play store"),
            packageKeywords = listOf("com.android.vending"),
            spokenVariants = listOf("play store", "playstore", "প্লে স্টোর", "प्ले स्टोर", "app store")
        ),
        AppAliasRule(
            labelKeywords = listOf("camera"),
            packageKeywords = listOf("camera"),
            spokenVariants = listOf("camera", "ক্যামেরা", "कैमरा")
        ),
        AppAliasRule(
            labelKeywords = listOf("gallery", "photos"),
            packageKeywords = listOf("gallery", "photos", "miui.gallery", "sec.android.gallery3d"),
            spokenVariants = listOf("gallery", "photos", "photo", "গ্যালারি", "ফটো", "ছবি", "गैलरी", "फोटो")
        ),
        AppAliasRule(
            labelKeywords = listOf("calculator"),
            packageKeywords = listOf("calculator"),
            spokenVariants = listOf("calculator", "ক্যালকুলেটর", "ক্যালকুলেটার", "कैलकुलेटर")
        ),
        AppAliasRule(
            labelKeywords = listOf("settings"),
            packageKeywords = listOf("com.android.settings"),
            spokenVariants = listOf("settings", "setting", "সেটিংস", "সেটিং", "सेटिंग्स", "सेटिंग")
        ),
        AppAliasRule(
            labelKeywords = listOf("maps", "google maps"),
            packageKeywords = listOf("com.google.android.apps.maps"),
            spokenVariants = listOf("maps", "map", "google maps", "ম্যাপ", "ম্যাপস", "मैप्स", "मैप")
        ),
        AppAliasRule(
            labelKeywords = listOf("clock", "alarm"),
            packageKeywords = listOf("deskclock", "clock"),
            spokenVariants = listOf("clock", "alarm", "ঘড়ি", "অ্যালার্ম", "अलार्म", "घड़ी")
        ),
        AppAliasRule(
            labelKeywords = listOf("phone", "dialer", "call"),
            packageKeywords = listOf("dialer", "contacts", "incallui"),
            spokenVariants = listOf("dialer", "phone app", "ডায়ালার", "ফোন অ্যাপ", "डायलर")
        ),
        AppAliasRule(
            labelKeywords = listOf("contacts"),
            packageKeywords = listOf("contacts"),
            spokenVariants = listOf("contacts", "contact", "কনট্যাক্ট", "নম্বর", "कॉन्टैक्ट")
        ),
        AppAliasRule(
            labelKeywords = listOf("messages", "messaging", "sms"),
            packageKeywords = listOf("messaging", "mms"),
            spokenVariants = listOf("messages", "sms", "মেসেজ অ্যাপ", "एसएमएस")
        ),
        AppAliasRule(
            labelKeywords = listOf("files", "file manager", "my files"),
            packageKeywords = listOf("files", "filemanager", "myfiles"),
            spokenVariants = listOf("files", "file manager", "my files", "ফাইল", "ফাইল ম্যানেজার", "फाइल मैनेजर")
        ),
        AppAliasRule(
            labelKeywords = listOf("free fire", "freefire"),
            packageKeywords = listOf("freefire"),
            spokenVariants = listOf("free fire", "freefire", "ফ্রি ফায়ার", "ফ্রী ফায়ার", "फ्री फायर")
        ),
        AppAliasRule(
            labelKeywords = listOf("pubg", "bgmi"),
            packageKeywords = listOf("pubg", "tencent.ig"),
            spokenVariants = listOf("pubg", "bgmi", "পাবজি", "পাবজী", "पबजी")
        ),
        AppAliasRule(
            labelKeywords = listOf("bkash"),
            packageKeywords = listOf("com.bKash.customerapp", "bkash"),
            spokenVariants = listOf("bkash", "b kash", "বিকাশ", "बिकाश")
        ),
        AppAliasRule(
            labelKeywords = listOf("nagad"),
            packageKeywords = listOf("com.konasl.nagad", "nagad"),
            spokenVariants = listOf("nagad", "নগদ", "नगद")
        ),
        AppAliasRule(
            labelKeywords = listOf("capcut"),
            packageKeywords = listOf("com.lemon.lvoverseas", "capcut"),
            spokenVariants = listOf("capcut", "cap cut", "ক্যাপকাট", "कैपकट")
        ),
        AppAliasRule(
            labelKeywords = listOf("spotify"),
            packageKeywords = listOf("com.spotify.music"),
            spokenVariants = listOf("spotify", "স্পটিফাই", "স্পোটিফাই", "स्पॉटिफाई")
        ),
        AppAliasRule(
            labelKeywords = listOf("mx player", "vlc", "video"),
            packageKeywords = listOf("mxtech.videoplayer", "videolan.vlc"),
            spokenVariants = listOf("mx player", "vlc", "ভিডিও প্লেয়ার", "एमएक्स प्लेयर")
        ),
        AppAliasRule(
            labelKeywords = listOf("truecaller"),
            packageKeywords = listOf("com.truecaller"),
            spokenVariants = listOf("truecaller", "ট্রুকলার", "ट्रूकॉलर")
        ),
        AppAliasRule(
            labelKeywords = listOf("calendar"),
            packageKeywords = listOf("calendar"),
            spokenVariants = listOf("calendar", "ক্যালেন্ডার", "कैलेंडर")
        ),
        AppAliasRule(
            labelKeywords = listOf("zoom"),
            packageKeywords = listOf("us.zoom"),
            spokenVariants = listOf("zoom", "জুম", "ज़ूम")
        ),
        AppAliasRule(
            labelKeywords = listOf("daraz"),
            packageKeywords = listOf("com.daraz.android"),
            spokenVariants = listOf("daraz", "দারাজ")
        ),
        AppAliasRule(
            labelKeywords = listOf("netflix"),
            packageKeywords = listOf("com.netflix"),
            spokenVariants = listOf("netflix", "নেটফ্লিক্স", "नेटफ्लिक्स")
        )
    )

    private val FILLER_COMMAND_REGEX = Regex(
        "(?i)(?:^|\\s)(?:please|open|launch|start|run|app|apps|kholo|khol|khul|khule|chalu|karo|koro|dao|de|on|kor|kore|" +
            "খোলো|খোল|খুলো|খুলে|ওপেন|চালু|চালাও|চালিয়ে|অন|স্টার্ট|করো|কর|করে|দাও|দে|অ্যাপস|অ্যাপ|সব|একসাথে|ঢোকো|যাও|ভিতরে|টা|টি|" +
            "खोलो|खोल|चलाओ|चालू|ऑन|स्टार्ट|करो|दो|ऐप|ऐप्स|साथ|एक)(?=\\s|$)"
    )

    private val MULTI_APP_SPLIT_REGEX = Regex(
        "(?i)(?:,|&|\\+|\\s+and\\s+|\\s+aur\\s+|\\s+এবং\\s+|\\s+আর\\s+|\\s+ও\\s+|\\s+और\\s+|\\s+तथा\\s+)"
    )

    @Volatile
    private var cachedAppsList: List<InstalledAppItem> = emptyList()
    @Volatile
    private var cachedAppsTimestampMs: Long = 0L

    private fun normalizeIndicText(raw: String): String {
        return raw
            .replace("\u09AF\u09BC", "\u09DF") // য + nukta -> য়
            .replace("\u09A1\u09BC", "\u09DC") // ড + nukta -> ড়
            .replace("\u09A2\u09BC", "\u09DD") // ঢ + nukta -> ঢ়
            .replace("\u200C", "")
            .replace("\u200D", "")
            .lowercase(Locale.ROOT)
            .trim()
    }

    private fun transliterateIndicToRoman(raw: String): String {
        val norm = normalizeIndicText(raw)
        val sb = StringBuilder(norm.length * 2)
        for (ch in norm) {
            val mapped = when (ch) {
                'অ', 'अ' -> "o"
                'আ', 'आ', 'া', 'ा' -> "a"
                'ই', 'ঈ', 'इ', 'ई', 'ি', 'ী', 'ि', 'ी' -> "i"
                'উ', 'ঊ', 'उ', 'ऊ', 'ু', 'ূ', 'ु', 'ू' -> "u"
                'এ', 'ए', 'ে', 'े' -> "e"
                'ঐ', 'ऐ', 'ৈ', 'ै' -> "ai"
                'ও', 'ओ', 'ো', 'ो' -> "o"
                'ঔ', 'औ', 'ৌ', 'ौ' -> "ou"
                'ক', 'क' -> "k"
                'খ', 'ख' -> "kh"
                'গ', 'ग' -> "g"
                'ঘ', 'घ' -> "gh"
                'চ', 'च' -> "ch"
                'ছ', 'छ' -> "chh"
                'জ', 'য', 'ज' -> "j"
                'ঝ', 'झ' -> "jh"
                'ট', 'ত', 'ट', 'त' -> "t"
                'ঠ', 'থ', 'ठ', 'थ' -> "th"
                'ড', 'দ', 'ड', 'द' -> "d"
                'ঢ', 'ধ', 'ढ', 'ध', 'ঢ়' -> "dh"
                'ণ', 'ন', 'ण', 'न' -> "n"
                'প', 'प' -> "p"
                'ফ', 'फ' -> "f"
                'ব', 'व', 'ब' -> "b"
                'ভ', 'भ' -> "bh"
                'ম', 'म' -> "m"
                'য়', 'य' -> "y"
                'র', 'र', 'ড়' -> "r"
                'ল', 'ल' -> "l"
                'শ', 'ষ', 'স', 'श', 'ष', 'स' -> "s"
                'হ', 'ह' -> "h"
                'ং', 'ं', 'ঙ', 'ঁ', 'ँ' -> "n"
                'ৎ' -> "t"
                '্', '्', '়' -> ""
                else -> if (ch.isLetterOrDigit() || ch == ' ') ch.toString() else " "
            }
            sb.append(mapped)
        }
        return sb.toString().replace(Regex("\\s+"), " ").trim()
    }

    private fun compactKey(raw: String): String {
        return raw.lowercase(Locale.ROOT).filter { it.isLetterOrDigit() }
    }

    fun setFlashlight(context: Context, enable: Boolean): Boolean {
        return try {
            val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
                ?: return false
            val backCameraWithFlash = cameraManager.cameraIdList.firstOrNull { id ->
                val chars = cameraManager.getCameraCharacteristics(id)
                val hasFlash = chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                val lensFacing = chars.get(CameraCharacteristics.LENS_FACING)
                hasFlash && lensFacing == CameraCharacteristics.LENS_FACING_BACK
            } ?: cameraManager.cameraIdList.firstOrNull { id ->
                cameraManager.getCameraCharacteristics(id)
                    .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            } ?: return false

            cameraManager.setTorchMode(backCameraWithFlash, enable)
            isTorchOn = enable
            true
        } catch (_: Exception) {
            false
        }
    }

    fun toggleFlashlight(context: Context): Boolean {
        val next = !isTorchOn
        return if (setFlashlight(context, next)) next else isTorchOn
    }

    fun goToDeviceHomeScreen(context: Context): Boolean {
        return try {
            val intent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_HOME)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun openLockScreenSettings(context: Context): Boolean {
        return try {
            val intent = Intent(Settings.ACTION_SECURITY_SETTINGS).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            try {
                val fallback = Intent(Settings.ACTION_SETTINGS).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(fallback)
                true
            } catch (_: Exception) {
                false
            }
        }
    }

    fun getInstalledLaunchableApps(context: Context, limit: Int = Int.MAX_VALUE): List<InstalledAppItem> {
        return try {
            val pm = context.packageManager
            val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
            }
            val resolved = pm.queryIntentActivities(mainIntent, PackageManager.MATCH_ALL)
            val fromQuery = resolved.mapNotNull { info ->
                val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
                if (pkg == context.packageName) return@mapNotNull null
                val label = info.loadLabel(pm)?.toString()?.trim().orEmpty()
                if (label.isBlank()) return@mapNotNull null
                val icon = info.loadIcon(pm) ?: return@mapNotNull null
                val comp = info.activityInfo?.name?.let { ComponentName(pkg, it) }
                InstalledAppItem(label = label, packageName = pkg, icon = icon, componentName = comp)
            }
            val installed = runCatching { pm.getInstalledApplications(PackageManager.GET_META_DATA) }.getOrDefault(emptyList())
            val extras = installed.mapNotNull { appInfo ->
                val pkg = appInfo.packageName
                if (pkg == context.packageName) return@mapNotNull null
                val launchIntent = pm.getLaunchIntentForPackage(pkg) ?: return@mapNotNull null
                val label = pm.getApplicationLabel(appInfo)?.toString()?.trim().orEmpty()
                if (label.isBlank()) return@mapNotNull null
                val icon = runCatching { pm.getApplicationIcon(appInfo) }.getOrNull() ?: return@mapNotNull null
                InstalledAppItem(label = label, packageName = pkg, icon = icon, componentName = launchIntent.component)
            }
            val merged = (fromQuery + extras)
                .distinctBy { it.packageName }
                .sortedBy { it.label.lowercase(Locale.ROOT) }
            cachedAppsList = merged
            cachedAppsTimestampMs = System.currentTimeMillis()
            merged.take(limit)
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun getCachedOrFreshApps(context: Context, forceRefresh: Boolean = false): List<InstalledAppItem> {
        val age = System.currentTimeMillis() - cachedAppsTimestampMs
        if (!forceRefresh && cachedAppsList.isNotEmpty() && age in 0..8_000L) {
            return cachedAppsList
        }
        return getInstalledLaunchableApps(context, limit = Int.MAX_VALUE)
    }

    fun openPlayStoreAppDownload(context: Context, rawQuery: String): Boolean {
        val cleanQuery = rawQuery.trim()
        if (cleanQuery.isBlank()) return false
        return try {
            val marketUri = Uri.parse("market://search?q=${Uri.encode(cleanQuery)}&c=apps")
            val marketIntent = Intent(Intent.ACTION_VIEW, marketUri).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(marketIntent)
            true
        } catch (_: Exception) {
            openExternalUrl(context, "https://play.google.com/store/search?q=${Uri.encode(cleanQuery)}&c=apps")
        }
    }

    fun launchAppByPackage(context: Context, packageName: String, componentName: ComponentName? = null): Boolean {
        val pm = context.packageManager
        val intent = pm.getLaunchIntentForPackage(packageName)
            ?: pm.getLeanbackLaunchIntentForPackage(packageName)
            ?: componentName?.let { comp ->
                Intent(Intent.ACTION_MAIN).apply {
                    addCategory(Intent.CATEGORY_LAUNCHER)
                    component = comp
                    setPackage(packageName)
                }
            }
            ?: return false

        intent.addFlags(
            Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
        )
        return try {
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            // Fallback via PendingIntent for background service contexts on Android 10+
            runCatching {
                val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                PendingIntent.getActivity(context, packageName.hashCode(), intent, flags).send()
                true
            }.getOrDefault(false)
        }
    }

    private fun stripCommandFillers(raw: String): String {
        var cleaned = normalizeIndicText(raw)
        repeat(2) {
            cleaned = cleaned
                .replace(Regex("[.,!?\"'`~:;()]+"), " ")
                .replace(FILLER_COMMAND_REGEX, " ")
                .replace(Regex("\\s+"), " ")
                .trim()
        }
        return cleaned
    }

    private val GENERIC_PACKAGE_STOPWORDS = setOf(
        "com", "org", "net", "app", "apps", "android", "google", "system", "mobile", "official",
        "client", "main", "lite", "pro", "plus", "free", "new", "one", "the", "for", "you",
        "all", "get", "set", "home", "chat", "call", "msg", "bar", "fun", "web", "run", "hub",
        "box", "lab", "pay", "now", "top", "big", "hot", "day", "yes", "not", "can", "are"
    )

    private fun containsWholeWord(haystack: String, needle: String): Boolean {
        if (needle.isBlank()) return false
        val escaped = Regex.escape(needle.trim())
        return Regex("(?iu)(?:^|[\\s.,!?;:()\\-])$escaped(?=$|[\\s.,!?;:()\\-])").containsMatchIn(haystack)
    }

    private fun matchSingleAppFromPool(
        apps: List<InstalledAppItem>,
        rawPart: String,
        allowPartialLabel: Boolean = true
    ): InstalledAppItem? {
        val rawLower = normalizeIndicText(rawPart)
        val stripped = stripCommandFillers(rawLower)
        val candidates = listOf(stripped, rawLower).filter { it.isNotBlank() }.distinct()
        if (candidates.isEmpty()) return null

        // 1. Check rich bilingual alias & package-keyword rules (strict whole-word/exact match!)
        for (candidate in candidates) {
            for (rule in APP_ALIAS_RULES) {
                val aliasMatched = rule.spokenVariants.any { variant ->
                    val v = normalizeIndicText(variant)
                    if (v.isBlank()) return@any false
                    candidate == v || (allowPartialLabel && containsWholeWord(candidate, v))
                }
                if (aliasMatched) {
                    val pkgMatch = apps.firstOrNull { app ->
                        val pkg = app.packageName.lowercase(Locale.ROOT)
                        rule.packageKeywords.any { pk -> pkg == pk || (pk.length >= 5 && pk in pkg) }
                    }
                    if (pkgMatch != null) return pkgMatch
                    val lblMatch = apps.firstOrNull { app ->
                        val lbl = normalizeIndicText(app.label)
                        rule.labelKeywords.any { lk -> lbl == lk || containsWholeWord(lbl, lk) }
                    }
                    if (lblMatch != null) return lblMatch
                }
            }
        }

        // 2. Direct exact / compact exact match against ALL installed app labels (longest match first)
        val sortedByLength = apps.sortedByDescending { it.label.length }
        for (candidate in candidates) {
            val candCompact = compactKey(candidate)
            sortedByLength.firstOrNull { normalizeIndicText(it.label) == candidate }?.let { return it }
            if (candCompact.length >= 3) {
                sortedByLength.firstOrNull { compactKey(it.label) == candCompact }?.let { return it }
            }
        }

        if (!allowPartialLabel) return null

        // 3. Whole-word match against installed app label (never 2-letter substring accidents!)
        for (candidate in candidates) {
            if (candidate.length < 3) continue
            sortedByLength.firstOrNull { app ->
                val l = normalizeIndicText(app.label)
                l.length >= 3 && (containsWholeWord(candidate, l) || (candidate.length >= 4 && containsWholeWord(l, candidate)))
            }?.let { return it }
        }

        // 4. Phonetic Indic -> Roman match so Bengali/Hindi speech matches English-labeled apps too!
        val romanCandidates = candidates
            .map { transliterateIndicToRoman(it) }
            .filter { it.length >= 4 && it !in GENERIC_PACKAGE_STOPWORDS }
            .distinct()
        for (roman in romanCandidates) {
            val romanCompact = compactKey(roman)
            if (romanCompact.length < 4 || romanCompact in GENERIC_PACKAGE_STOPWORDS) continue
            sortedByLength.firstOrNull { app ->
                val lblCompact = compactKey(app.label)
                val pkgTail = app.packageName.substringAfterLast('.').lowercase(Locale.ROOT)
                lblCompact == romanCompact ||
                    (lblCompact.length >= 4 && (lblCompact == romanCompact || containsWholeWord(normalizeIndicText(app.label), roman))) ||
                    (pkgTail.length >= 4 && pkgTail !in GENERIC_PACKAGE_STOPWORDS && pkgTail == romanCompact)
            }?.let { return it }
        }
        return null
    }

    fun launchInstalledAppByName(context: Context, spokenQuery: String): InstalledAppItem? {
        var apps = getCachedOrFreshApps(context)
        if (apps.isEmpty()) return null
        val match = matchSingleAppFromPool(apps, spokenQuery) ?: run {
            apps = getCachedOrFreshApps(context, forceRefresh = true)
            matchSingleAppFromPool(apps, spokenQuery)
        } ?: return null
        return if (launchAppByPackage(context, match.packageName, match.componentName)) match else null
    }

    /**
     * Supports launching either a single app ("YouTube kholo") OR multiple apps together
     * ("YouTube, Facebook ar WhatsApp eksathe kholo")!
     */
    fun launchMultipleAppsByName(context: Context, spokenQuery: String): List<InstalledAppItem> {
        var apps = getCachedOrFreshApps(context)
        if (apps.isEmpty()) return emptyList()
        val parts = spokenQuery
            .split(MULTI_APP_SPLIT_REGEX)
            .map { it.trim() }
            .filter { it.isNotBlank() }

        val launched = mutableListOf<InstalledAppItem>()
        val seenPackages = mutableSetOf<String>()
        val targets = if (parts.size > 1) parts else listOf(spokenQuery)
        for (part in targets) {
            val match = matchSingleAppFromPool(apps, part) ?: continue
            if (seenPackages.add(match.packageName) && launchAppByPackage(context, match.packageName, match.componentName)) {
                launched.add(match)
            }
        }
        if (launched.isEmpty()) {
            val freshApps = getCachedOrFreshApps(context, forceRefresh = true)
            matchSingleAppFromPool(freshApps, spokenQuery)?.let { single ->
                if (launchAppByPackage(context, single.packageName, single.componentName)) launched.add(single)
            }
        }
        return launched
    }

    private fun findContactPhoneNumber(context: Context, nameQuery: String): Pair<String, String>? {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
            return null
        }
        val cleanName = normalizeIndicText(nameQuery)
        val romanName = transliterateIndicToRoman(nameQuery)
        if (cleanName.length < 2) return null
        return try {
            context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                arrayOf(
                    ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                    ContactsContract.CommonDataKinds.Phone.NUMBER
                ),
                null,
                null,
                null
            )?.use { cursor ->
                val nameIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                val numIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                var partialMatch: Pair<String, String>? = null
                while (cursor.moveToNext()) {
                    val cName = cursor.getString(nameIdx).orEmpty().trim()
                    val cNum = cursor.getString(numIdx).orEmpty().trim()
                    if (cName.isBlank() || cNum.isBlank()) continue
                    val lower = normalizeIndicText(cName)
                    val lowerRoman = transliterateIndicToRoman(cName)
                    if (lower == cleanName || (romanName.length >= 3 && lowerRoman == romanName)) {
                        return cName to cNum
                    }
                    if (partialMatch == null && (
                            lower.contains(cleanName) ||
                                (lower.length >= 3 && cleanName.contains(lower)) ||
                                (romanName.length >= 3 && (lowerRoman.contains(romanName) || containsWholeWord(lowerRoman, romanName)))
                            )
                    ) {
                        partialMatch = cName to cNum
                    }
                }
                partialMatch
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun openExternalUrl(context: Context, url: String): Boolean {
        return try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Parses natural Bengali / Hindi / English / Hinglish voice & text commands for full phone controls!
     */
    fun tryExecuteDeviceCommand(
        context: Context,
        rawText: String,
        languageCode: String,
        girlfriendMode: Boolean,
        websiteUrl: String = ""
    ): DeviceCommandResult {
        val text = rawText.trim().lowercase(Locale.ROOT)
        val lang = languageCode.lowercase(Locale.ROOT)
        // Zero pre-speech filler prefix so device action replies speak cleanly and immediately!
        val babe = ""

        // 1. Flashlight ON / OFF
        val wantsFlash = listOf("flash", "torch", "टॉर्च", "फ्लैश", "ফ্ল্যাশ", "টর্চ", "लाइट").any { it in text }
        val wantsOff = listOf("off", "band", "बंद", "বন্ধ", "নিভাও", "close").any { it in text }
        val wantsOn = listOf("on", "chalu", "jala", "जला", "चालू", "জ্বালাও", "অন", "খোলো", "খোল").any { it in text }

        if (wantsFlash) {
            val enable = if (wantsOff) false else if (wantsOn) true else !isTorchOn
            val ok = setFlashlight(context, enable)
            val reply = if (ok) {
                when (lang) {
                    "bn" -> if (enable) "${babe}ফ্ল্যাশলাইট জ্বালিয়ে দিয়েছি!" else "${babe}ফ্ল্যাশলাইট বন্ধ করে দিয়েছি!"
                    "en" -> if (enable) "${babe}Flashlight is now ON!" else "${babe}Flashlight is now OFF!"
                    else -> if (enable) "${babe}मैंने टॉर्च चालू कर दी है!" else "${babe}मैंने टॉर्च बंद कर दी है!"
                }
            } else {
                when (lang) {
                    "bn" -> "দুঃখিত, এই ফোনে ফ্ল্যাশলাইট কন্ট্রোল করা যায়নি।"
                    "en" -> "Sorry, flashlight hardware is not available on this device."
                    else -> "माफ़ करना, इस डिवाइस पर फ्लैशलाइट उपलब्ध नहीं है।"
                }
            }
            return DeviceCommandResult(handled = true, replyText = reply, flashlightState = if (ok) enable else null)
        }

        // 2. Instant Phone Screen Lock (DevicePolicyManager OR Accessibility GLOBAL_ACTION_LOCK_SCREEN)
        val wantsLock = listOf(
            "lock phone", "phone lock", "lock screen", "screen lock", "lock the phone",
            "स्क्रीन लॉक", "फ़ोन लॉक", "फोन लॉक", "मोबाइल लॉक", "लॉक करो",
            "ফোন লক", "ফোনটা লক", "স্ক্রিন লক", "মোবাইল লক", "লক করো", "লক কর", "লক করে দাও"
        ).any { it in text } || text == "lock"
        if (wantsLock) {
            if (ZaraPhoneControlAccessibilityService.lockPhoneScreen() || ZaraDeviceAdminReceiver.tryLockScreenNow(context)) {
                val reply = when (lang) {
                    "bn" -> "${babe}ফোন লক করে দিচ্ছি!"
                    "en" -> "${babe}Locking your phone now!"
                    else -> "${babe}फ़ोन लॉक कर रही हूँ!"
                }
                return DeviceCommandResult(handled = true, replyText = reply)
            } else {
                val openedAdmin = runCatching {
                    context.startActivity(ZaraDeviceAdminReceiver.requestLockAdminIntent(context))
                }.isSuccess
                if (!openedAdmin) {
                    ZaraPhoneControlAccessibilityService.openAccessibilitySettings(context)
                }
                val reply = when (lang) {
                    "bn" -> "ফোন লক করার জন্য Screen Lock / Accessibility অনুমতি অন করে দাও, তারপর 'ফোন লক করো' বললেই সাথে সাথে লক হবে।"
                    "en" -> "Please authorize Screen Lock or Accessibility permission so I can lock your screen on voice command!"
                    else -> "फ़ोन लॉक करने के लिए Screen Lock या Accessibility अनुमति ऑन कर दो!"
                }
                return DeviceCommandResult(handled = true, replyText = reply)
            }
        }

        // 3. Go Back / Exit App across ANY screen
        val wantsBack = listOf(
            "go back", "back karo", "back koro", "back jao", "exit app", "close app",
            "वापस जाओ", "बैक करो", "पीछे जाओ", "बाहर निकलो",
            "পিছনে যাও", "পেছনে যাও", "ব্যাক করো", "ব্যাক কর", "ব্যাক দাও", "ব্যাকে যাও", "পেছনের পেজে যাও", "ফিরে যাও", "বের হও", "বের হয়ে যাও", "অ্যাপ থেকে বের"
        ).any { it in text } || text == "back" || text == "ব্যাক" || text == "बैक"
        if (wantsBack) {
            if (ZaraPhoneControlAccessibilityService.goBack()) {
                val reply = when (lang) {
                    "bn" -> "${babe}ব্যাক করে দিয়েছি!"
                    "en" -> "${babe}Going back!"
                    else -> "${babe}वापस आ गई हूँ!"
                }
                return DeviceCommandResult(handled = true, replyText = reply)
            } else {
                ZaraPhoneControlAccessibilityService.openAccessibilitySettings(context)
                val reply = when (lang) {
                    "bn" -> "যেকোনো অ্যাপ থেকে ব্যাক করতে Accessibility Settings থেকে Brsti Ai অন করে দাও!"
                    "en" -> "Please enable Brsti Ai in Accessibility Settings so I can go back from any app!"
                    else -> "किसी भी ऐप से बैक करने के लिए Accessibility Settings में Brsti Ai ऑन कर दो!"
                }
                return DeviceCommandResult(handled = true, replyText = reply)
            }
        }

        // 4. Go to Home Screen
        val wantsHome = listOf(
            "home screen", "go home", "launcher",
            "होम स्क्रीन", "होम पर जाओ", "होम पर आओ",
            "হোম স্ক্রিন", "হোম স্ক্রিনে", "হোম স্ক্রিনে যাও", "হোম স্ক্রিনে আসো", "হোম পেজে যাও", "হোমে যাও", "হোমে আসো", "মেইন স্ক্রিন"
        ).any { it in text } || text == "home" || text == "হোম" || text == "होम"
        if (wantsHome) {
            if (!ZaraPhoneControlAccessibilityService.goHome()) {
                goToDeviceHomeScreen(context)
            }
            val reply = when (lang) {
                "bn" -> "${babe}হোম স্ক্রিনে নিয়ে এসেছি!"
                "en" -> "${babe}Taking you to the Home Screen!"
                else -> "${babe}मैं तुम्हें होम स्क्रीन पर ले आई हूँ!"
            }
            return DeviceCommandResult(handled = true, replyText = reply)
        }

        // 5. Scroll Up / Down & Swipe Left / Right across ANY open app
        val wantsScrollDown = listOf(
            "scroll down", "niche scroll", "niche karo", "नीचे स्क्रॉल", "नीचे करो", "नीचे जाओ",
            "স্ক্রল ডাউন", "স্ক্রলডাউন", "স্কল ডাউন", "স্কয়ার ডাউন", "স্কুল ডাউন", "ইস্কুল ডাউন", "ইসকুল ডাউন",
            "মিসকল ডাউন", "ইসকল ডাউন", "ইককল ডাউন",
            "নিচে স্ক্রল", "নিচে স্কল", "নিচে নামাও", "নিচে নামো", "নিচে নেমে যাও", "নিচে যাও",
            "নিচের দিকে যাও", "নিচের দিকে নামো", "নিচের দিকে", "নিচের দিকে টানো", "নিচে টানো",
            "নিচে দেখো", "নিচে দেখাও", "নেচার দিকে", "নেচার দেখে",
            "আরেকটু নিচে", "আরও নিচে", "আরও নিচে নামাও", "আরেকটু নিচে নামাও",
            "পরের রিল", "স্ক্রল করো", "স্কল করো", "scroll koro", "scroll down karo",
            "next reel", "next video", "अगला वीडियो", "পরের ভিডিও"
        ).any { it in text }
        if (wantsScrollDown) {
            if (ZaraPhoneControlAccessibilityService.scrollDown()) {
                val reply = when (lang) {
                    "bn" -> "${babe}নিচে স্ক্রল করে দিয়েছি!"
                    "en" -> "${babe}Scrolled down!"
                    else -> "${babe}नीचे स्क्रॉल कर दिया है!"
                }
                return DeviceCommandResult(handled = true, replyText = reply)
            } else {
                ZaraPhoneControlAccessibilityService.openAccessibilitySettings(context)
                val reply = when (lang) {
                    "bn" -> "যেকোনো অ্যাপে স্ক্রল করতে Accessibility Settings থেকে Brsti Ai অন করে দাও!"
                    "en" -> "Please turn ON Brsti Ai in Accessibility Settings so I can scroll in any app!"
                    else -> "किसी भी ऐप में स्क्रॉल करने के लिए Accessibility Settings में Brsti Ai चालू कर दो!"
                }
                return DeviceCommandResult(handled = true, replyText = reply)
            }
        }

        val wantsScrollUp = listOf(
            "scroll up", "upar scroll", "upar karo", "ऊपर स्क्रॉल", "ऊपर करो", "ऊपर जाओ",
            "স্ক্রল আপ", "স্ক্রলআপ", "স্কল আপ", "স্কুল আপ", "ইস্কুল আপ", "ইসকুল আপ",
            "ইসকল আপ", "ইককল আপ", "মিসকল আপ",
            "উপরে স্ক্রল", "উপরে স্কল", "উপরে ওঠাও", "উপরে তোলো", "উপরে যাও", "উপরে দেখো", "উপরে দেখাও",
            "উপরের দিকে যাও", "উপরের দিকে", "উপরের দিকে টানো", "উপরে টানো", "আরেকটু উপরে",
            "আগের রিল", "আগের ভিডিও", "previous reel", "previous video"
        ).any { it in text }
        if (wantsScrollUp) {
            if (ZaraPhoneControlAccessibilityService.scrollUp()) {
                val reply = when (lang) {
                    "bn" -> "${babe}উপরে স্ক্রল করে দিয়েছি!"
                    "en" -> "${babe}Scrolled up!"
                    else -> "${babe}ऊपर स्क्रॉल कर दिया है!"
                }
                return DeviceCommandResult(handled = true, replyText = reply)
            } else {
                ZaraPhoneControlAccessibilityService.openAccessibilitySettings(context)
                val reply = when (lang) {
                    "bn" -> "স্ক্রল কন্ট্রোলের জন্য Accessibility থেকে Brsti Ai অন করো!"
                    "en" -> "Please enable Brsti Ai in Accessibility Settings to scroll!"
                    else -> "स्क्रॉल करने के लिए Accessibility में Brsti Ai ऑन कर दो!"
                }
                return DeviceCommandResult(handled = true, replyText = reply)
            }
        }

        if (listOf("swipe left", "বাঁয়ে যাও", "বামে যাও", "বামে সোয়াইপ", "बाएं स्वाइप").any { it in text }) {
            if (ZaraPhoneControlAccessibilityService.swipeLeft()) {
                return DeviceCommandResult(
                    handled = true,
                    replyText = if (lang == "bn") "${babe}বামে সোয়াইপ করে দিয়েছি!" else if (lang == "en") "${babe}Swiped left!" else "${babe}बाएं स्वाइप कर दिया!"
                )
            } else {
                ZaraPhoneControlAccessibilityService.openAccessibilitySettings(context)
                return DeviceCommandResult(
                    handled = true,
                    replyText = if (lang == "bn") "স্ক্রিন কন্ট্রোলের জন্য Accessibility থেকে Brsti Ai অন করো!" else "Enable Brsti Ai in Accessibility Settings."
                )
            }
        }
        if (listOf("swipe right", "ডানে যাও", "ডানে সোয়াইপ", "दाएं स्वाइप").any { it in text }) {
            if (ZaraPhoneControlAccessibilityService.swipeRight()) {
                return DeviceCommandResult(
                    handled = true,
                    replyText = if (lang == "bn") "${babe}ডানে সোয়াইপ করে দিয়েছি!" else if (lang == "en") "${babe}Swiped right!" else "${babe}दाएं स्वाइप कर दिया!"
                )
            } else {
                ZaraPhoneControlAccessibilityService.openAccessibilitySettings(context)
                return DeviceCommandResult(
                    handled = true,
                    replyText = if (lang == "bn") "স্ক্রিন কন্ট্রোলের জন্য Accessibility থেকে Brsti Ai অন করো!" else "Enable Brsti Ai in Accessibility Settings."
                )
            }
        }

        // 6. Tap / Click button & Type Text directly on current screen
        val tapPrefix = listOf("tap on ", "tap ", "click on ", "click ", "ট্যাপ করো ", "ক্লিক করো ", "ট্যাপ কর ", "ক্লিক কর ", "टैप करो ", "क्लिक करो ")
            .firstOrNull { text.startsWith(it) }
        if (tapPrefix != null) {
            val targetLabel = rawText.substring(tapPrefix.length).trim()
            if (targetLabel.isNotBlank()) {
                if (ZaraPhoneControlAccessibilityService.clickElementByText(targetLabel)) {
                    val reply = when (lang) {
                        "bn" -> "${babe}'$targetLabel' এ ক্লিক করে দিয়েছি!"
                        "en" -> "${babe}Tapped '$targetLabel'!"
                        else -> "${babe}'$targetLabel' पर क्लिक कर दिया है!"
                    }
                    return DeviceCommandResult(handled = true, replyText = reply)
                } else if (!ZaraPhoneControlAccessibilityService.isConnected()) {
                    ZaraPhoneControlAccessibilityService.openAccessibilitySettings(context)
                    val reply = when (lang) {
                        "bn" -> "যেকোনো বাটনে ক্লিক করতে Accessibility থেকে Brsti Ai অন করে দাও!"
                        "en" -> "Please enable Brsti Ai in Accessibility Settings to tap buttons!"
                        else -> "किसी भी बटन पर क्लिक करने के लिए Accessibility में Brsti Ai ऑन कर दो!"
                    }
                    return DeviceCommandResult(handled = true, replyText = reply)
                }
            }
        }

        val typePrefix = listOf("type ", "লিখো ", "লেখো ", "টাইপ করো ", "টাইপ কর ", "लिखो ", "टाइप करो ")
            .firstOrNull { text.startsWith(it) }
        if (typePrefix != null) {
            val contentToType = rawText.substring(typePrefix.length).trim()
            if (contentToType.isNotBlank()) {
                if (ZaraPhoneControlAccessibilityService.typeTextIntoFocusedField(contentToType)) {
                    if ("send" in text || "পাঠাও" in text || "भेजो" in text) {
                        ZaraPhoneControlAccessibilityService.clickSendButtonIfVisible()
                    }
                    val reply = when (lang) {
                        "bn" -> "${babe}'$contentToType' লিখে দিয়েছি!"
                        "en" -> "${babe}Typed '$contentToType'!"
                        else -> "${babe}'$contentToType' लिख दिया है!"
                    }
                    return DeviceCommandResult(handled = true, replyText = reply)
                }
            }
        }

        // 7. Recents / Notifications / Screenshot
        if (listOf("recent app", "recents", "রিসেন্ট", "रीसेंट").any { it in text }) {
            return if (ZaraPhoneControlAccessibilityService.openRecents()) {
                val reply = when (lang) {
                    "bn" -> "${babe}রিসেন্ট অ্যাপস খুলে দিয়েছি!"
                    "en" -> "${babe}Opened recent apps!"
                    else -> "${babe}Recent apps खोल दिए हैं!"
                }
                DeviceCommandResult(handled = true, replyText = reply)
            } else {
                ZaraPhoneControlAccessibilityService.openAccessibilitySettings(context)
                DeviceCommandResult(
                    handled = true,
                    replyText = if (lang == "bn") "রিসেন্ট অ্যাপস খুলতে Accessibility থেকে Brsti Ai অন করো!" else "Please enable Brsti Ai in Accessibility Settings!"
                )
            }
        }
        if (listOf("notification panel", "notifications kholo", "নোটিফিকেশন খোলো", "নোটিফিকেশন নামাও", "नोटिफिकेशन खोलो").any { it in text }) {
            return if (ZaraPhoneControlAccessibilityService.openNotifications()) {
                val reply = when (lang) {
                    "bn" -> "${babe}নোটিফিকেশন প্যানেল খুলে দিয়েছি!"
                    "en" -> "${babe}Opened the notification panel!"
                    else -> "${babe}Notification panel खोल दिया है!"
                }
                DeviceCommandResult(handled = true, replyText = reply)
            } else {
                ZaraPhoneControlAccessibilityService.openAccessibilitySettings(context)
                DeviceCommandResult(
                    handled = true,
                    replyText = if (lang == "bn") "নোটিফিকেশন প্যানেল খুলতে Accessibility থেকে Brsti Ai অন করো!" else "Please enable Brsti Ai in Accessibility Settings!"
                )
            }
        }
        if (listOf("screenshot", "स्क्रीनशॉट", "স্ক্রিনশট").any { it in text }) {
            return if (ZaraPhoneControlAccessibilityService.takeScreenshot()) {
                val reply = when (lang) {
                    "bn" -> "${babe}স্ক্রিনশট নিয়ে নিয়েছি!"
                    "en" -> "${babe}Screenshot captured!"
                    else -> "${babe}स्क्रीनशॉट ले लिया है!"
                }
                DeviceCommandResult(handled = true, replyText = reply)
            } else {
                ZaraPhoneControlAccessibilityService.openAccessibilitySettings(context)
                DeviceCommandResult(
                    handled = true,
                    replyText = if (lang == "bn") "স্ক্রিনশট নিতে Accessibility থেকে Brsti Ai অন করো!" else "Please enable Brsti Ai in Accessibility Settings!"
                )
            }
        }

        // 8. Galaxy Orbit Launcher Controls
        if (listOf("ঘোরানো বন্ধ", "ঘোরানো থামাও", "অরবিট বন্ধ", "stop orbit", "orbit off", "orbit band", "घूमना बंद", "ऑर्बिट बंद").any { it in text }) {
            ZaraOrbitStateBus.setOrbitRotating(false)
            val reply = when (lang) {
                "bn" -> "ঠিক আছে, গ্যালাক্সি অরবিট ঘোরানো বন্ধ করে দিয়েছি!"
                "en" -> "Done! I have stopped the galaxy orbit rotation."
                else -> "ठीक है, मैंने गैलेक्सी ऑर्बिट घुमाना बंद कर दिया है!"
            }
            return DeviceCommandResult(handled = true, replyText = reply)
        }
        if (listOf("আবার ঘোরাও", "ঘোরাও", "অরবিট চালু", "start orbit", "orbit on", "orbit chalu", "फिर से घुमाओ", "ऑर्बिट चालू").any { it in text }) {
            ZaraOrbitStateBus.setOrbitIconsVisible(true)
            ZaraOrbitStateBus.setOrbitRotating(true)
            val reply = when (lang) {
                "bn" -> "আবার গ্যালাক্সি অরবিট ঘোরানো চালু করে দিয়েছি!"
                "en" -> "Galaxy orbit rotation is spinning again!"
                else -> "गैलेक्सी ऑर्बिट फिर से घूमने लगा है!"
            }
            return DeviceCommandResult(handled = true, replyText = reply)
        }
        if (listOf("আইকন বন্ধ", "আইকন লুকাও", "hide icons", "hide app icons", "icon band", "आइकन बंद", "आइकन छुपाओ").any { it in text }) {
            ZaraOrbitStateBus.setOrbitIconsVisible(false)
            val reply = when (lang) {
                "bn" -> "সব অ্যাপের আইকন লুকিয়ে দিয়েছি, কোনো অ্যাপ আনইনস্টল করা হয়নি!"
                "en" -> "Hidden all orbit app icons without uninstalling any apps!"
                else -> "सभी ऐप आइकन छुपा दिए हैं, कोई भी ऐप अनइंस्टॉल नहीं हुआ!"
            }
            return DeviceCommandResult(handled = true, replyText = reply)
        }
        if (listOf("আইকন দেখাও", "আইকন চালু", "show icons", "show apps", "आइकन दिखाओ").any { it in text }) {
            ZaraOrbitStateBus.setOrbitIconsVisible(true)
            val reply = when (lang) {
                "bn" -> "সব অ্যাপের আইকন আবার দেখাচ্ছি!"
                "en" -> "Showing all orbit app icons again!"
                else -> "सभी ऐप आइकन फिर से दिखा दिए हैं!"
            }
            return DeviceCommandResult(handled = true, replyText = reply)
        }
        if (listOf("next page", "পরের পেজ", "अगला पेज").any { it in text }) {
            ZaraOrbitStateBus.nextPage(12)
            return DeviceCommandResult(
                handled = true,
                replyText = if (lang == "bn") "পরের পেজে চলে এসেছি!" else "Moved to next launcher page!"
            )
        }
        if (listOf("previous page", "আগের পেজ", "पिछला पेज").any { it in text }) {
            ZaraOrbitStateBus.previousPage(12)
            return DeviceCommandResult(
                handled = true,
                replyText = if (lang == "bn") "আগের পেজে ফিরে এসেছি!" else "Moved to previous launcher page!"
            )
        }

        // 9. Volume & Quick Device Settings (Wi-Fi / Bluetooth)
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        if (audioManager != null) {
            if (listOf("volume up", "aawaz badhao", "आवाज़ बढ़ाओ", "ভলিউম বাড়াও", "সাউন্ড বাড়াও", "আওয়াজ বাড়াও").any { it in text }) {
                audioManager.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_RAISE, AudioManager.FLAG_SHOW_UI)
                val reply = when (lang) {
                    "bn" -> "${babe}ভলিউম বাড়িয়ে দিয়েছি!"
                    "en" -> "${babe}Volume turned up!"
                    else -> "${babe}आवाज़ बढ़ा दी है!"
                }
                return DeviceCommandResult(handled = true, replyText = reply)
            }
            if (listOf("volume down", "aawaz kam", "आवाज़ कम", "ভলিউম কমাও", "সাউন্ড কমাও", "আওয়াজ কমাও").any { it in text }) {
                audioManager.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_LOWER, AudioManager.FLAG_SHOW_UI)
                val reply = when (lang) {
                    "bn" -> "${babe}ভলিউম কমিয়ে দিয়েছি!"
                    "en" -> "${babe}Volume lowered!"
                    else -> "${babe}आवाज़ कम कर दी है!"
                }
                return DeviceCommandResult(handled = true, replyText = reply)
            }
            if (listOf("full volume", "volume full", "সাউন্ড ফুল", "ভলিউম ফুল", "আওয়াজ ফুল").any { it in text }) {
                val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
                audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, maxVol, AudioManager.FLAG_SHOW_UI)
                val reply = when (lang) {
                    "bn" -> "${babe}ভলিউম ফুল করে দিয়েছি!"
                    "en" -> "${babe}Volume set to maximum!"
                    else -> "${babe}आवाज़ फुल कर दी है!"
                }
                return DeviceCommandResult(handled = true, replyText = reply)
            }
            if (listOf("mute volume", "sound off", "সাউন্ড বন্ধ", "ভলিউম বন্ধ", "আওয়াজ বন্ধ").any { it in text }) {
                audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, 0, AudioManager.FLAG_SHOW_UI)
                val reply = when (lang) {
                    "bn" -> "${babe}মিডিয়া সাউন্ড বন্ধ করে দিয়েছি!"
                    "en" -> "${babe}Media sound muted!"
                    else -> "${babe}आवाज़ म्यूट कर दी है!"
                }
                return DeviceCommandResult(handled = true, replyText = reply)
            }
        }
        if (listOf("wifi setting", "wi-fi setting", "ওয়াইফাই", "वाईफाई", "wifi kholo").any { it in text }) {
            runCatching {
                context.startActivity(Intent(Settings.ACTION_WIFI_SETTINGS).apply { flags = Intent.FLAG_ACTIVITY_NEW_TASK })
            }
            return DeviceCommandResult(
                handled = true,
                replyText = if (lang == "bn") "${babe}ওয়াইফাই সেটিংস খুলে দিয়েছি!" else if (lang == "en") "${babe}Opened Wi-Fi settings!" else "${babe}वाईफाई सेटिंग्स खोल दी हैं!"
            )
        }
        if (listOf("bluetooth setting", "ব্লুটুথ", "ब्लूटूथ", "bluetooth kholo").any { it in text }) {
            runCatching {
                context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS).apply { flags = Intent.FLAG_ACTIVITY_NEW_TASK })
            }
            return DeviceCommandResult(
                handled = true,
                replyText = if (lang == "bn") "${babe}ব্লুটুথ সেটিংস খুলে দিয়েছি!" else if (lang == "en") "${babe}Opened Bluetooth settings!" else "${babe}ब्लूटूथ सेटिंग्स खोल दी हैं!"
            )
        }

        // 10. Battery Status Readout
        if (listOf("battery", "ব্যাটারি", "চার্জ কত", "बैटरी", "चार्ज कितना").any { it in text }) {
            val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
            val pct = bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: -1
            val charging = bm?.isCharging == true
            val reply = if (pct in 0..100) {
                when (lang) {
                    "bn" -> if (charging) "তোমার ফোনে এখন $pct শতাংশ চার্জ আছে এবং চার্জিং চলছে।" else "তোমার ফোনে এখন $pct শতাংশ ব্যাটারি আছে।"
                    "en" -> if (charging) "Your battery is at $pct percent and currently charging." else "Your battery is currently at $pct percent."
                    else -> if (charging) "तुम्हारे फ़ोन में अभी $pct प्रतिशत बैटरी है और चार्जिंग चालू है।" else "तुम्हारे फ़ोन में अभी $pct प्रतिशत बैटरी बची है।"
                }
            } else {
                when (lang) {
                    "bn" -> "এই মুহূর্তে ব্যাটারির তথ্য পড়া যায়নি।"
                    "en" -> "Battery status is currently unavailable."
                    else -> "अभी बैटरी की जानकारी उपलब्ध नहीं है।"
                }
            }
            return DeviceCommandResult(handled = true, replyText = reply)
        }

        // 11. Send Message to Anyone (WhatsApp / SMS + Contacts lookup)
        val messageTrigger = listOf(
            "whatsapp message", "send message", "send sms", "message bhejo", "msg bhejo",
            "मैसेज भेजो", "व्हाट्सएप मैसेज", "মেসেজ পাঠাও", "মেসেজ দাও", "মেসেজ লেখো",
            "হোয়াটসঅ্যাপ মেসেজ", "হোয়াটসঅ্যাপ করো", "এসএমএস পাঠাও"
        ).any { it in text } || (
            ("মেসেজ" in text || "message" in text || "व्हाट्सएप" in text || "হোয়াটসঅ্যাপ" in text) &&
                listOf("পাঠাও", "লেখো", "লিখো", "দাও", "send", "bhejo", "भेजो", "लिखो").any { it in text }
            )
        if (messageTrigger) {
            val useSms = "sms" in text || "এসএমএস" in text
            val digitsInCommand = rawText.filter { it.isDigit() || it == '+' }

            // Extract recipient name & message body cleanly
            val cleanedMsgRaw = rawText
                .replace(Regex("(?i)(whatsapp message|send message|send sms|message bhejo|msg bhejo|मैसेज भेजो|व्हाट्सएप मैसेज|মেসেজ পাঠাও|মেসেজ দাও|মেসেজ লেখো|হোয়াটসঅ্যাপ মেসেজ|হোয়াটসঅ্যাপ করো|এসএমএস পাঠাও|পাঠাও|send|bhejo|भेजो)"), " ")
                .trim()

            // Try to split recipient ("Rahim ke ..." / "to Rahul saying ..." / "রহিমকে ... লিখো ...")
            var recipientCandidate = ""
            var msgBody = cleanedMsgRaw
            val toMatch = Regex("(?i)(?:to|for)\\s+([\\p{L}0-9.+_-]{2,24})\\s*(?:saying|that|:|-|,)?\\s*(.*)").find(cleanedMsgRaw)
            val bnToMatch = Regex("([\\p{L}0-9.+_-]{2,24})(?:কে|কে\\s+|ের কাছে|কে\\s+বলো|কে\\s+লিখো|কে\\s+লেখো)\\s*(.*)").find(cleanedMsgRaw)
            val hiToMatch = Regex("([\\p{L}0-9.+_-]{2,24})\\s+(?:को|से)\\s*(.*)").find(cleanedMsgRaw)

            when {
                toMatch != null -> {
                    recipientCandidate = toMatch.groupValues[1].trim()
                    msgBody = toMatch.groupValues[2].trim()
                }
                bnToMatch != null -> {
                    recipientCandidate = bnToMatch.groupValues[1].trim()
                    msgBody = bnToMatch.groupValues[2].trim()
                }
                hiToMatch != null -> {
                    recipientCandidate = hiToMatch.groupValues[1].trim()
                    msgBody = hiToMatch.groupValues[2].trim()
                }
            }
            if (msgBody.isBlank()) msgBody = cleanedMsgRaw.ifBlank { "Hi!" }

            val contactMatch = if (digitsInCommand.length < 7 && recipientCandidate.isNotBlank()) {
                findContactPhoneNumber(context, recipientCandidate)
            } else null

            val targetPhone = when {
                digitsInCommand.length >= 7 -> digitsInCommand
                contactMatch != null -> contactMatch.second
                else -> ""
            }
            val targetName = contactMatch?.first ?: recipientCandidate

            if (targetPhone.isNotBlank()) {
                val cleanDigits = targetPhone.filter { it.isDigit() || it == '+' }
                if (!useSms) {
                    val waDigits = cleanDigits.removePrefix("+")
                    val waUri = Uri.parse("https://wa.me/$waDigits?text=${Uri.encode(msgBody)}")
                    val waIntent = Intent(Intent.ACTION_VIEW, waUri).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK
                    }
                    if (runCatching { context.startActivity(waIntent) }.isSuccess) {
                        val label = targetName.ifBlank { cleanDigits }
                        val reply = when (lang) {
                            "bn" -> "${babe}$label-কে '$msgBody' মেসেজ পাঠানোর জন্য হোয়াটসঅ্যাপ চ্যাট খুলে দিয়েছি!"
                            "en" -> "${babe}Opened WhatsApp chat for $label with '$msgBody' ready to send!"
                            else -> "${babe}$label को '$msgBody' भेजने के लिए व्हाट्सएप चैट खोल दिया है!"
                        }
                        return DeviceCommandResult(handled = true, replyText = reply, launchedAppName = "WhatsApp")
                    }
                }
                val smsIntent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$cleanDigits")).apply {
                    putExtra("sms_body", msgBody)
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                if (runCatching { context.startActivity(smsIntent) }.isSuccess) {
                    val label = targetName.ifBlank { cleanDigits }
                    val reply = when (lang) {
                        "bn" -> "${babe}$label-কে '$msgBody' মেসেজ লেখার জন্য SMS খুলে দিয়েছি!"
                        "en" -> "${babe}Opened SMS for $label with '$msgBody'!"
                        else -> "${babe}$label को '$msgBody' भेजने के लिए SMS खोल दिया है!"
                    }
                    return DeviceCommandResult(handled = true, replyText = reply, launchedAppName = "Messages")
                }
            }

            // Fallback: open WhatsApp or chooser with message text prefilled
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, msgBody)
                if (!useSms) setPackage("com.whatsapp")
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            return try {
                context.startActivity(sendIntent)
                val reply = when (lang) {
                    "bn" -> "${babe}মেসেজ '$msgBody' পাঠানোর জন্য খুলে দিয়েছি!"
                    "en" -> "${babe}Opening your message '$msgBody' to send now!"
                    else -> "${babe}मैसेज '$msgBody' भेजने के लिए खोल दिया है!"
                }
                DeviceCommandResult(handled = true, replyText = reply)
            } catch (_: Exception) {
                val chooser = Intent.createChooser(
                    Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, msgBody)
                    },
                    "Send Message"
                ).apply { flags = Intent.FLAG_ACTIVITY_NEW_TASK }
                runCatching { context.startActivity(chooser) }
                DeviceCommandResult(
                    handled = true,
                    replyText = if (lang == "bn") "${babe}মেসেজ পাঠানোর অপশন খুলে দিয়েছি: $msgBody" else "${babe}Message ready: $msgBody"
                )
            }
        }

        // 12. Direct Website / Profile / Social Channel Navigation
        val wantsOwnWebsite = listOf("আমাদের ওয়েবসাইট", "অফিশিয়াল ওয়েবসাইট", "ওয়েবসাইট খোলো", "ওয়েবসাইটে ঢোকো", "open website", "our website", "वेबसाइट खोलो")
            .any { it in text }
        if (wantsOwnWebsite && websiteUrl.startsWith("http", ignoreCase = true)) {
            if (openExternalUrl(context, websiteUrl)) {
                val reply = when (lang) {
                    "bn" -> "${babe}ওয়েবসাইটটি সরাসরি খুলে দিয়েছি!"
                    "en" -> "${babe}Opened the website for you!"
                    else -> "${babe}वेबसाइट खोल दी है!"
                }
                return DeviceCommandResult(handled = true, replyText = reply, launchedAppName = "Browser")
            }
        }

        val domainMatch = Regex("\\b([a-zA-Z0-9-]+\\.(?:com|in|org|net|bd|io|xyz|co|app|dev)(?:/\\S*)?)\\b", RegexOption.IGNORE_CASE)
            .find(rawText)
        if (domainMatch != null) {
            val host = domainMatch.groupValues[1]
            val targetUrl = if (host.startsWith("http", ignoreCase = true)) host else "https://$host"
            if (openExternalUrl(context, targetUrl)) {
                val reply = when (lang) {
                    "bn" -> "${babe}$host ওয়েবসাইটটি খুলে দিয়েছি!"
                    "en" -> "${babe}Opened $host for you!"
                    else -> "${babe}$host वेबसाइट खोल दी है!"
                }
                return DeviceCommandResult(handled = true, replyText = reply, launchedAppName = "Browser")
            }
        }

        val wantsProfile = listOf("প্রোফাইল", "profile", "प्रोफ़ाइल", "प्रोफाइल", "চ্যানেল", "channel", "পেজ").any { it in text }
        if (wantsProfile) {
            val handleOrName = rawText
                .replace(Regex("(?i)(open|kholo|খোলো|খোল|দেখাও|ঢোকো|যাও|profile|প্রোফাইল|प्रोफ़ाइल|प्रोफाइल|channel|চ্যানেল|instagram|facebook|tiktok|youtube|ইনস্টাগ্রাম|ফেসবুক|টিকটক|ইউটিউব|এর|র)"), " ")
                .replace(Regex("\\s+"), " ")
                .trim()
            if (handleOrName.isNotBlank()) {
                val slug = handleOrName.removePrefix("@").replace(" ", "")
                val profileUrl = when {
                    "instagram" in text || "ইনস্টা" in text || "insta" in text -> "https://www.instagram.com/$slug/"
                    "tiktok" in text || "টিকটক" in text -> "https://www.tiktok.com/@$slug"
                    "youtube" in text || "ইউটিউব" in text -> "https://www.youtube.com/results?search_query=${Uri.encode(handleOrName)}"
                    "facebook" in text || "ফেসবুক" in text -> "https://www.facebook.com/search/top?q=${Uri.encode(handleOrName)}"
                    else -> "https://www.google.com/search?q=${Uri.encode(handleOrName)}"
                }
                if (openExternalUrl(context, profileUrl)) {
                    val reply = when (lang) {
                        "bn" -> "${babe}'$handleOrName' এর প্রোফাইল খুলে দিয়েছি!"
                        "en" -> "${babe}Opened $handleOrName's profile!"
                        else -> "${babe}'$handleOrName' की प्रोफ़ाइल खोल दी है!"
                    }
                    return DeviceCommandResult(handled = true, replyText = reply)
                }
            }
        }

        // 13. Universal In-App / Website Search & Play Store Download Commands
        val wantsAppDownload = listOf(
            "download ", "install ", "play store pe ", "play store par ",
            "ডাউনলোড করো", "ডাউনলোড কর", "ডাউনলোড দাও", "ইনস্টল করো", "ইনস্টল কর", "প্লে স্টোরে",
            "डाउनलोड करो", "इंस्टॉल करो", "प्ले स्टोर पर"
        ).any { it in text }
        if (wantsAppDownload) {
            val targetApp = rawText
                .replace(Regex("(?i)(download|install|play store pe|play store par|play store|app|apps|ডাউনলোড করো|ডাউনলোড কর|ডাউনলোড দাও|ডাউনলোড|ইনস্টল করো|ইনস্টল কর|ইনস্টল|প্লে স্টোরে|প্লে স্টোর|অ্যাপস|অ্যাপ|দাও|করে|করো|डाउनलोड करो|डाउनलोड|इंस्टॉल करो|इंस्टॉल|प्ले स्टोर पर|प्ले स्टोर|ऐप)"), " ")
                .replace(Regex("\\s+"), " ")
                .trim()
            if (targetApp.length >= 2 && openPlayStoreAppDownload(context, targetApp)) {
                val reply = when (lang) {
                    "bn" -> "${babe}প্লে স্টোরে '$targetApp' ডাউনলোডের জন্য খুলে দিয়েছি!"
                    "en" -> "${babe}Opening Play Store to download $targetApp!"
                    else -> "${babe}प्ले स्टोर पर '$targetApp' डाउनलोड के लिए खोल दिया है!"
                }
                return DeviceCommandResult(handled = true, replyText = reply, launchedAppName = "Play Store")
            }
        }

        val wantsYoutubeSearch = listOf(
            "youtube pe ", "youtube par ", "youtube mein ", "youtube me ", "on youtube ",
            "ইউটিউবে ", "ইউটিউব এ ", "यूट्यूब पर ", "यूट्यूब में ", "play on youtube "
        ).firstOrNull { it in text }
        val wantsDirectSongPlay = listOf(
            "গান চালাও", "গান বাজাও", "গানটা চালাও", "গানটা বাজাও", "গান শোনাও",
            "play song", "play music", "gaan chalao", "gana chalao", "gana bajao",
            "गाना चलाओ", "गाना बजाओ", "सॉन्ग चलाओ"
        ).any { it in text }
        if (wantsYoutubeSearch != null || wantsDirectSongPlay) {
            val rawQuery = if (wantsYoutubeSearch != null) {
                rawText.substringAfter(wantsYoutubeSearch, "")
            } else {
                rawText
            }
            val cleanedQuery = rawQuery
                .replace(Regex("(?i)(chalao|bajao|search karo|play karo|play song|play music|on youtube|youtube pe|youtube par|youtube|গানটা চালাও|গানটা বাজাও|গান চালাও|গান বাজাও|গান শোনাও|ইউটিউবে|ইউটিউব এ|ইউটিউব|সার্চ করো|সার্চ কর|চালাও|বাজাও|শোনাও|খোলো|দেখাও|একটা|কোনো|गाना चलाओ|गाना बजाओ|सॉन्ग चलाओ|यूट्यूब पर|यूट्यूब में|यूट्यूब|बजाओ|चलाओ)"), " ")
                .replace(Regex("\\s+"), " ")
                .trim()
                .ifBlank { if (wantsDirectSongPlay) "Bengali hit songs" else "" }
            if (cleanedQuery.isNotBlank()) {
                val playedDirectly = try {
                    val mediaIntent = Intent(MediaStore.INTENT_ACTION_MEDIA_PLAY_FROM_SEARCH).apply {
                        setPackage("com.google.android.youtube")
                        putExtra(MediaStore.EXTRA_MEDIA_FOCUS, "vnd.android.cursor.item/*")
                        putExtra(android.app.SearchManager.QUERY, cleanedQuery)
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK
                    }
                    context.startActivity(mediaIntent)
                    true
                } catch (_: Exception) {
                    false
                }
                val opened = playedDirectly || openExternalUrl(
                    context,
                    "https://www.youtube.com/results?search_query=${Uri.encode(cleanedQuery)}"
                )
                if (opened) {
                    val reply = when (lang) {
                        "bn" -> if (playedDirectly) "${babe}ইউটিউবে '$cleanedQuery' চালিয়ে দিয়েছি!" else "${babe}ইউটিউবে '$cleanedQuery' সার্চ করে খুলে দিয়েছি!"
                        "en" -> if (playedDirectly) "${babe}Playing '$cleanedQuery' on YouTube now!" else "${babe}Searching YouTube for '$cleanedQuery'!"
                        else -> if (playedDirectly) "${babe}यूट्यूब पर '$cleanedQuery' चला दिया है!" else "${babe}यूट्यूब पर '$cleanedQuery' सर्च करके खोल दिया है!"
                    }
                    return DeviceCommandResult(handled = true, replyText = reply, launchedAppName = "YouTube")
                }
            }
        }

        val inAppSearchTargets = listOf(
            Triple(listOf("facebook pe ", "facebook par ", "facebook mein ", "ফেসবুকে ", "ফেসবুক এ ", "फेसबुक पर "), "Facebook") { q: String ->
                "https://www.facebook.com/search/top?q=${Uri.encode(q)}"
            },
            Triple(listOf("instagram pe ", "instagram par ", "insta pe ", "ইনস্টাগ্রামে ", "ইন্সটাগ্রামে ", "इंस्टाग्राम पर "), "Instagram") { q: String ->
                "https://www.instagram.com/${Uri.encode(q.replace(" ", ""))}/"
            },
            Triple(listOf("tiktok pe ", "tiktok par ", "টিকটকে ", "টিকটক এ ", "टिकटॉक पर "), "TikTok") { q: String ->
                "https://www.tiktok.com/search?q=${Uri.encode(q)}"
            },
            Triple(listOf("maps pe ", "map pe ", "google maps ", "ম্যাপে ", "ম্যাপ এ ", "मैप पर "), "Maps") { q: String ->
                "https://www.google.com/maps/search/?api=1&query=${Uri.encode(q)}"
            },
            Triple(listOf("amazon pe ", "amazon par ", "অ্যামাজনে ", "अमेज़न पर "), "Amazon") { q: String ->
                "https://www.amazon.in/s?k=${Uri.encode(q)}"
            },
            Triple(listOf("daraz pe ", "daraz par ", "দারাজে ", "দারাজ এ "), "Daraz") { q: String ->
                "https://www.daraz.com.bd/catalog/?q=${Uri.encode(q)}"
            },
            Triple(listOf("flipkart pe ", "flipkart par ", "ফ্লিপকার্টে ", "फ्लिपकार्ट पर "), "Flipkart") { q: String ->
                "https://www.flipkart.com/search?q=${Uri.encode(q)}"
            },
            Triple(listOf("spotify pe ", "spotify par ", "স্পটিফাইতে ", "स्पॉटिफाई पर "), "Spotify") { q: String ->
                "https://open.spotify.com/search/${Uri.encode(q)}"
            }
        )
        for ((triggers, appLabel, urlBuilder) in inAppSearchTargets) {
            val matchedTrigger = triggers.firstOrNull { it in text }
            if (matchedTrigger != null) {
                val q = rawText.substringAfter(matchedTrigger, "")
                    .replace(Regex("(?i)(search karo|search|sarch|সার্চ করো|সার্চ কর|সার্চ|খোলো|দেখাও|सर्च करो|सर्च|खोलो|दिखाओ|চালাও)"), "")
                    .trim()
                if (q.isNotBlank() && openExternalUrl(context, urlBuilder(q))) {
                    val reply = when (lang) {
                        "bn" -> "${babe}$appLabel-এ '$q' সার্চ করে খুলে দিয়েছি!"
                        "en" -> "${babe}Searching $appLabel for $q!"
                        else -> "${babe}$appLabel पर '$q' सर्च करके खोल दिया है!"
                    }
                    return DeviceCommandResult(handled = true, replyText = reply, launchedAppName = appLabel)
                }
            }
        }

        // 14. Chrome / Google / Website Search Voice Command (explicit search intent only!)
        val wantsWebSearch = listOf(
            "search for ", "google search ", "search karo", "chrome mein ", "chrome me ", "chrome pe ",
            "सर्च करो", "गूगल पर ", "क्रोम में ", "সার্চ করো", "সার্চ কর", "গুগলে সার্চ", "গুগল সার্চ", "ক্রোমে সার্চ"
        ).any { it in text } || Regex("(?i)^(?:search|google)\\s+").containsMatchIn(text)
        if (wantsWebSearch && !text.contains("open chrome") && !text.contains("chrome kholo") && !text.contains("ক্রোম খোল")) {
            val query = rawText
                .replace(Regex("(?i)(chrome mein|chrome me|chrome pe|google pe|google par|google search|search for|search karo|search|सर्च करो|गूगल पर|क्रोम में|সার্চ করো|সার্চ কর|গুগলে সার্চ|গুগল সার্চ|ক্রোমে সার্চ|গুগলে|ক্রোমে|খোলো|দাও)"), "")
                .trim()
            if (query.length >= 2) {
                val targetUrl = if (query.contains(".") && !query.contains(" ")) {
                    if (query.startsWith("http")) query else "https://$query"
                } else {
                    "https://www.google.com/search?q=${Uri.encode(query)}"
                }
                if (openExternalUrl(context, targetUrl)) {
                    val reply = when (lang) {
                        "bn" -> "${babe}ক্রোমে '$query' সার্চ করে দিয়েছি!"
                        "en" -> "${babe}Searching Chrome for $query now!"
                        else -> "${babe}क्रोम पर '$query' सर्च कर दिया है!"
                    }
                    return DeviceCommandResult(handled = true, replyText = reply, launchedAppName = "Chrome")
                }
            }
        }

        // 14b. Missed Calls / Call Log Viewer
        val wantsMissedCalls = listOf(
            "missed call", "miss call", "call log", "call history",
            "মিসড কল", "মিস কল", "কল হিস্ট্রি", "মিছ কল",
            "मिस्ड कॉल", "मिस कॉल", "कॉल हिस्ट्री"
        ).any { it in text } && "ডাউন" !in text && "down" !in text
        if (wantsMissedCalls) {
            val openedCallLog = runCatching {
                val callLogIntent = Intent(Intent.ACTION_VIEW).apply {
                    type = CallLog.Calls.CONTENT_TYPE
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(callLogIntent)
            }.isSuccess || runCatching {
                context.startActivity(Intent(Intent.ACTION_DIAL).apply { flags = Intent.FLAG_ACTIVITY_NEW_TASK })
            }.isSuccess
            if (openedCallLog) {
                val reply = when (lang) {
                    "bn" -> "${babe}মিসড কল ও কল লিস্ট খুলে দিয়েছি!"
                    "en" -> "${babe}Opened your missed calls and call history!"
                    else -> "${babe}मिस्ड कॉल और कॉल लिस्ट खोल दी है!"
                }
                return DeviceCommandResult(handled = true, replyText = reply, launchedAppName = "Phone")
            }
        }

        // 15. Open ANY Installed App (or Multiple Apps Together!) — strict explicit intent ONLY!
        val explicitOpenTokens = listOf(
            "open", "launch", "kholo", "khule dao", "khule de", "open koro", "open karo",
            "chalu karo", "chalu koro", "on karo", "on koro",
            "खोलो", "खोल दो", "चालू करो", "ओपन करो", "चलाओ",
            "খোলো", "খুলে দাও", "খুলে দে", "ওপেন করো", "ওপেন কর", "ওপেন", "চালু করো", "চালু কর", "চালাও", "স্টার্ট করো", "স্টার্ট"
        )
        val wantsOpenApp = explicitOpenTokens.any { token -> containsWholeWord(text, token) }
        if (wantsOpenApp) {
            val openedList = launchMultipleAppsByName(context, text)
            if (openedList.isNotEmpty()) {
                val joinedNames = openedList.joinToString(", ") { it.label }
                val reply = when (lang) {
                    "bn" -> "$joinedNames খুলে দিয়েছি!"
                    "en" -> "Opening $joinedNames!"
                    else -> "$joinedNames खोल दिया है!"
                }
                return DeviceCommandResult(handled = true, replyText = reply, launchedAppName = joinedNames)
            }
        }

        // 16. Strict Exact App Name Only (ONLY when the user literally says the exact app name alone — zero false triggers!)
        val wordCount = text.split(Regex("\\s+")).filter { it.isNotBlank() }.size
        if (text.length in 2..28 && wordCount in 1..2) {
            val apps = getCachedOrFreshApps(context)
            val exactMatch = matchSingleAppFromPool(apps, text, allowPartialLabel = false)
            if (exactMatch != null && launchAppByPackage(context, exactMatch.packageName, exactMatch.componentName)) {
                val reply = when (lang) {
                    "bn" -> "${exactMatch.label} খুলে দিয়েছি!"
                    "en" -> "Opening ${exactMatch.label}!"
                    else -> "${exactMatch.label} खोल दिया है!"
                }
                return DeviceCommandResult(handled = true, replyText = reply, launchedAppName = exactMatch.label)
            }
        }

        // 17. Voice Call / Dialer command (Play-compliant zero-permission ACTION_DIAL)
        val wantsCall = listOf(
            "call ", "dial ", "phone karo", "call karo", "कॉल करो", "फ़ोन लगाओ", "फोन लगाओ",
            "কল দাও", "ফোন দাও", "কল করো", "ফোন করো", "কল কর", "ফোন কর"
        ).any { it in text }
        if (wantsCall) {
            val digits = rawText.filter { it.isDigit() || it == '+' }
            val dialIntent = if (digits.length >= 3) {
                Intent(Intent.ACTION_DIAL, Uri.parse("tel:$digits"))
            } else {
                Intent(Intent.ACTION_DIAL)
            }.apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            return try {
                context.startActivity(dialIntent)
                val reply = when (lang) {
                    "bn" -> if (digits.length >= 3) "${babe}$digits নম্বরে কল করার জন্য ডায়ালার খুলে দিয়েছি!" else "${babe}কল করার জন্য ডায়ালার খুলে দিয়েছি!"
                    "en" -> if (digits.length >= 3) "${babe}Opening the dialer for $digits now!" else "${babe}Opening the phone dialer for you!"
                    else -> if (digits.length >= 3) "${babe}$digits पर कॉल करने के लिए डायलर खोल दिया है!" else "${babe}कॉल करने के लिए फ़ोन डायलर खोल दिया है!"
                }
                DeviceCommandResult(handled = true, replyText = reply)
            } catch (_: Exception) {
                DeviceCommandResult(handled = false)
            }
        }

        return DeviceCommandResult(handled = false)
    }
}
