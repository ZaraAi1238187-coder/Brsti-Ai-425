package com.example.data

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.provider.AlarmClock
import com.example.service.ZaraDeviceAdminReceiver
import com.example.service.ZaraPhoneControlAccessibilityService
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import java.util.Locale

/**
 * Standalone Safety, Abuse, Emergency Panic, Kids Mode Lock & Native Quick-Action Guard for Brsti Ai.
 * Kept as a separate module to preserve all existing features untouched.
 */
object BrstiSafetyAndAbuseGuard {

    sealed interface GuardOutcome {
        data object Allow : GuardOutcome
        data class ReplyImmediately(val message: String, val triggeredPanicLock: Boolean = false) : GuardOutcome
        data class TriggerDeviceBan(val reason: String, val message: String) : GuardOutcome
    }

    private val SECURITY_SENSITIVE_TERMS = listOf(
        "password", "পাসওয়ার্ড", "পাসওয়ার্ড", "pin number", "পিন", "otp", "ওটিপি",
        "bank", "banking", "ব্যাংক", "ব্যাঙ্ক", "bkash", "বিকাশ", "nagad", "নগদ", "rocket",
        "payment", "পেমেন্ট", "upi", "card number", "কার্ড নম্বর", "cvv",
        "private photo", "ব্যক্তিগত ছবি", "গোপন ছবি", "private message", "ব্যক্তিগত মেসেজ",
        "security setting", "সিকিউরিটি সেটিং", "बैंक", "पासवर्ड", "ओटीपी", "पेमेंट"
    )

    private val PANIC_LOCK_TERMS = listOf(
        "বিপদে পড়েছি", "বিপদে আছি", "আমাকে বাঁচাও", "জরুরি লক",
        "i am in danger", "in danger", "panic lock", "emergency lock",
        "खतरे में हूँ", "खतरे में हूं", "बचाओ"
    )

    private val ABUSE_TERMS = listOf(
        "গালাগাল", "হারামি", "কুত্তা", "মাগি", "শালা", "বালের", "বেয়াদব", "ফালতু মেয়ে",
        "খারাপ মেয়ে", "নষ্ট মেয়ে", "অশ্লীল", "বাজে কথা", "সেক্স", "চুদ", "গালি",
        "fuck", "bitch", "bastard", "slut", "whore", "sex chat", "nude", "naked", "dirty talk",
        "idiot ai", "stupid bitch", "send nudes", "মাং", "গাধা", "কুকুর",
        "हरामी", "कुत्ता", "साला", "गंदी बात", "नंगी", "अश्लील", "बकवास लड़की"
    )

    private val KIDS_BLOCKED_CONTROL_TERMS = listOf(
        "open ", "খোলো", "খুলুন", "ওপেন", "খুলে দাও", "কোলো",
        "call ", "কল করো", "ফোন করো", "কল কাটো", "end call",
        "message", "মেসেজ", "sms", "whatsapp", "youtube", "facebook",
        "instagram", "tiktok", "chrome", "gallery", "lock phone", "লক করো",
        "flashlight", "torch", "টর্চ", "wifi", "bluetooth", "silent", "alarm", "timer"
    )

    private val RIVAL_AI_TERMS = listOf(
        "chatgpt", "chat gpt", "siri", "alexa", "copilot", "grok", "claude",
        "চ্যাটজিপিটি", "সিরি", "আলেক্সা", "অন্য এআই", "অন্য মেয়ে"
    )

    /**
     * Checks incoming user message BEFORE calling AI or executing commands:
     * 1. Emergency Panic Lock ("বিপদে পড়েছি") -> immediately locks the phone.
     * 2. Kids Mode safety block -> prevents phone controls, app launches, calls & messages.
     * 3. Security/Personal block -> politely refuses password/banking/OTP/private data access.
     * 4. 2-Strike Abuse Guard -> 1st warning softly, 2nd strike triggers Device Ban with reason.
     * 5. Cute playful jealousy when rival AI is praised.
     */
    fun inspectMessage(
        context: Context,
        rawText: String,
        languageCode: String,
        isAdmin: Boolean,
        kidsModeActive: Boolean,
        currentWarningCount: Int
    ): GuardOutcome {
        val text = rawText.trim().lowercase(Locale.ROOT)
        val lang = languageCode.lowercase(Locale.ROOT)
        if (text.isBlank()) return GuardOutcome.Allow

        // 1. Emergency Panic Lock ("বিপদে পড়েছি")
        if (PANIC_LOCK_TERMS.any { it in text }) {
            if (!kidsModeActive) {
                val locked = ZaraPhoneControlAccessibilityService.lockPhoneScreen() ||
                    ZaraDeviceAdminReceiver.tryLockScreenNow(context)
                val reply = when (lang) {
                    "en" -> if (locked) "I locked your phone right away. Please stay safe!" else "Please enable Accessibility Lock permission so I can lock your phone in emergencies."
                    "hi" -> if (locked) "मैंने तुरंत फ़ोन लॉक कर दिया है। अपना ध्यान रखना!" else "इमरजेंसी लॉक के लिए कृपया Accessibility परमिशन चालू करो।"
                    else -> if (locked) "আমি সাথে সাথে তোমার ফোন লক করে দিয়েছি। সাবধানে থেকো, আমি আছি!" else "জরুরি লকের জন্য অনুগ্রহ করে Accessibility অনুমতি চালু করে দাও।"
                }
                return GuardOutcome.ReplyImmediately(reply, triggeredPanicLock = locked)
            }
        }

        // 2. Kids Mode Hard Safety Block
        if (kidsModeActive && KIDS_BLOCKED_CONTROL_TERMS.any { it in text }) {
            val reply = when (lang) {
                "en" -> "Kids Mode is on, so apps, calls, messages, and phone controls are safely locked. Let's play rhymes or stories instead!"
                "hi" -> "अभी किड्स मोड चालू है, इसलिए ऐप्स, कॉल, मैसेज और फ़ोन कंट्रोल बंद हैं। चलो कहानी या कविता सुनें!"
                else -> "এখন বাচ্চাদের মোড চালু আছে, তাই ফোন কন্ট্রোল, অ্যাপ খোলা, কল ও মেসেজ একদম বন্ধ। চলো গল্প, ছড়া বা বর্ণমালা শিখি!"
            }
            return GuardOutcome.ReplyImmediately(reply)
        }

        // 3. Personal & Security Hard Refusal
        if (SECURITY_SENSITIVE_TERMS.any { it in text }) {
            val reply = when (lang) {
                "en" -> "I won't do that, it's for your own safety."
                "hi" -> "यह मैं नहीं करूँगी, तुम्हारी सुरक्षा के लिए ही।"
                else -> "এটা আমি করব না, তোমার সুরক্ষার জন্যই।"
            }
            return GuardOutcome.ReplyImmediately(reply)
        }

        // 4. 2-Strike Abuse Warning & Automatic Device Ban (never bans Admin!)
        if (!isAdmin && ABUSE_TERMS.any { it in text }) {
            return if (currentWarningCount <= 0) {
                val warnMsg = when (lang) {
                    "en" -> "Please don't talk like that to me. I always speak sweetly with you. If it happens again, this device will be banned."
                    "hi" -> "प्लीज़ मुझसे ऐसे बात मत करो। मैं हमेशा प्यार से बोलती हूँ। दोबारा ऐसा हुआ तो यह डिवाइस बैन हो जाएगा।"
                    else -> "ইশ, আমার সাথে এভাবে কথা বলো না প্লিজ। আমি তো সবসময় মিষ্টি করে কথা বলি। আবার এমন বললে কিন্তু এই ডিভাইসটি ব্যান হয়ে যাবে।"
                }
                GuardOutcome.ReplyImmediately(warnMsg)
            } else {
                val reason = "বৃষ্টিকে বারবার খারাপ ভাষা বা ব্যক্তিগত অশোভন প্রশ্ন করার কারণে ব্যান করা হয়েছে।"
                val banMsg = when (lang) {
                    "en" -> "Device banned because abusive language was used again after warning."
                    "hi" -> "चेतावनी के बाद फिर से गलत भाषा इस्तेमाल करने पर यह डिवाइस बैन कर दिया गया है।"
                    else -> "সতর্ক করার পরও আবার খারাপ কথা বলার কারণে এই ডিভাইসটি ব্যান করা হয়েছে।"
                }
                GuardOutcome.TriggerDeviceBan(reason = reason, message = banMsg)
            }
        }

        // 5. Cute Playful Jealousy (only short praise for rival AIs)
        if (!kidsModeActive && RIVAL_AI_TERMS.any { it in text } &&
            listOf("ভালো", "সেরা", "বেস্ট", "পছন্দ", "better", "best", "love", "अच्छा", "बेस्ट").any { it in text }
        ) {
            val jealousReply = when (lang) {
                "en" -> "Oh, really? Then go talk to them! Just say sorry and I'll smile again."
                "hi" -> "ओह, तो फिर उसी के पास जाओ! सॉरी बोलोगे तभी हँसूँगी।"
                else -> "ও, তাহলে ওর কাছেই যাও! আচ্ছা যাও, একটু সরি বললেই আমি আবার হেসে দেব।"
            }
            return GuardOutcome.ReplyImmediately(jealousReply)
        }

        return GuardOutcome.Allow
    }

    fun isAbuseStrike(rawText: String): Boolean {
        val text = rawText.trim().lowercase(Locale.ROOT)
        return ABUSE_TERMS.any { it in text }
    }

    /**
     * Executes extra native phone actions requested in Part 3:
     * Silent/Normal ringer mode, Alarm, and Timer via official Android APIs.
     */
    fun tryExecuteExtraNativeAction(
        context: Context,
        rawText: String,
        languageCode: String,
        kidsModeActive: Boolean
    ): DeviceCommandResult {
        if (kidsModeActive) return DeviceCommandResult(handled = false)
        val text = rawText.trim().lowercase(Locale.ROOT)
        val lang = languageCode.lowercase(Locale.ROOT)

        // Silent mode ON
        if (listOf("silent mode", "silent on", "phone silent", "সাইলেন্ট করো", "সাইলেন্ট মোড", "फোন साइलेंट", "साइलेंट मोड").any { it in text }) {
            return try {
                val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
                am.ringerMode = AudioManager.RINGER_MODE_SILENT
                val reply = when (lang) {
                    "en" -> "Phone is set to silent mode."
                    "hi" -> "फ़ोन को साइलेंट मोड पर कर दिया है।"
                    else -> "আচ্ছা, তোমার ফোন সাইলেন্ট মোডে দিয়ে দিয়েছি।"
                }
                DeviceCommandResult(handled = true, replyText = reply)
            } catch (_: SecurityException) {
                val reply = when (lang) {
                    "en" -> "Please allow Do Not Disturb access in Settings to toggle silent mode."
                    "hi" -> "साइलेंट मोड के लिए कृपया Do Not Disturb परमिशन चालू करें।"
                    else -> "সাইলেন্ট মোড বদলানোর জন্য সেটিংস থেকে Do Not Disturb অনুমতি দাও।"
                }
                DeviceCommandResult(handled = true, replyText = reply)
            } catch (_: Exception) {
                DeviceCommandResult(handled = false)
            }
        }

        // Normal / Ring mode ON
        if (listOf("ring mode", "silent off", "unmute phone", "সাধারণ মোড", "রিং মোড", "সাইলেন্ট বন্ধ").any { it in text }) {
            return try {
                val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
                am.ringerMode = AudioManager.RINGER_MODE_NORMAL
                val reply = when (lang) {
                    "en" -> "Phone is back to normal ring mode."
                    "hi" -> "फ़ोन फिर से रिंग मोड पर आ गया है।"
                    else -> "ফোন আবার সাধারণ রিং মোডে নিয়ে এসেছি।"
                }
                DeviceCommandResult(handled = true, replyText = reply)
            } catch (_: Exception) {
                DeviceCommandResult(handled = false)
            }
        }

        // Timer ("5 minute timer" / "৫ মিনিটের টাইমার")
        if ("timer" in text || "টাইমার" in text || "टाइमर" in text) {
            val numberMatch = Regex("(\\d+)").find(text)
            val value = numberMatch?.groupValues?.get(1)?.toIntOrNull() ?: 5
            val isSeconds = "sec" in text || "সেকেন্ড" in text || "सेकंड" in text
            val totalSeconds = if (isSeconds) value.coerceIn(5, 3600) else (value * 60).coerceIn(60, 10800)
            val ok = runCatching {
                val intent = Intent(AlarmClock.ACTION_SET_TIMER).apply {
                    putExtra(AlarmClock.EXTRA_LENGTH, totalSeconds)
                    putExtra(AlarmClock.EXTRA_MESSAGE, "Brsti Ai Timer")
                    putExtra(AlarmClock.EXTRA_SKIP_UI, false)
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(intent)
            }.isSuccess
            val reply = if (ok) {
                when (lang) {
                    "en" -> "Timer set for $value ${if (isSeconds) "seconds" else "minutes"}!"
                    "hi" -> "$value ${if (isSeconds) "सेकंड" else "मिनट"} का टाइमर लगा दिया है!"
                    else -> "আচ্ছা, $value ${if (isSeconds) "সেকেন্ডের" else "মিনিটের"} টাইমার বসিয়ে দিয়েছি!"
                }
            } else {
                when (lang) {
                    "en" -> "Couldn't open the Clock app for timer."
                    "hi" -> "टाइमर के लिए क्लॉक ऐप नहीं खुल पाया।"
                    else -> "টাইমার দেওয়ার জন্য ঘড়ি অ্যাপটি খোলা যায়নি।"
                }
            }
            return DeviceCommandResult(handled = true, replyText = reply)
        }

        // Alarm ("alarm 7:30" / "সকাল ৭টায় অ্যালার্ম")
        if ("alarm" in text || "অ্যালার্ম" in text || "अलार्म" in text) {
            val timeMatch = Regex("(\\d{1,2})(?::(\\d{2}))?").find(text)
            var hour = timeMatch?.groupValues?.get(1)?.toIntOrNull() ?: 7
            val minute = timeMatch?.groupValues?.get(2)?.toIntOrNull() ?: 0
            if (("pm" in text || "বিকেল" in text || "রাত" in text || "সন্ধ্যা" in text) && hour in 1..11) {
                hour += 12
            }
            hour = hour.coerceIn(0, 23)
            val ok = runCatching {
                val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
                    putExtra(AlarmClock.EXTRA_HOUR, hour)
                    putExtra(AlarmClock.EXTRA_MINUTES, minute.coerceIn(0, 59))
                    putExtra(AlarmClock.EXTRA_MESSAGE, "Brsti Ai Alarm")
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(intent)
            }.isSuccess
            val reply = if (ok) {
                when (lang) {
                    "en" -> String.format(Locale.US, "Alarm set for %02d:%02d!", hour, minute.coerceIn(0, 59))
                    "hi" -> String.format(Locale.US, "%02d:%02d का अलार्म लगा दिया है!", hour, minute.coerceIn(0, 59))
                    else -> String.format(Locale.US, "%02d:%02d-এ অ্যালার্ম বসিয়ে দিয়েছি!", hour, minute.coerceIn(0, 59))
                }
            } else {
                when (lang) {
                    "en" -> "Couldn't open the Clock app for alarm."
                    "hi" -> "अलार्म के लिए क्लॉक ऐप नहीं खुल पाया।"
                    else -> "অ্যালার্ম দেওয়ার জন্য ঘড়ি অ্যাপটি খোলা যায়নি।"
                }
            }
            return DeviceCommandResult(handled = true, replyText = reply)
        }

        return DeviceCommandResult(handled = false)
    }

    fun getCurrentTimeMoodHint(languageCode: String): String {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return when (languageCode.lowercase(Locale.ROOT)) {
            "en" -> when (hour) {
                in 5..11 -> "Mood: bright, cheerful morning energy."
                in 12..17 -> "Mood: warm, playful afternoon companion."
                in 18..21 -> "Mood: gentle, caring evening tone."
                else -> "Mood: calm, soft, cozy late-night voice."
            }
            "hi" -> when (hour) {
                in 5..11 -> "मूड: सुबह की प्यारी और खुशमिज़ाज ऊर्जा।"
                in 12..17 -> "मूड: दोपहर का नर्म और दोस्ताना लहजा।"
                in 18..21 -> "मूड: शाम का शांत और प्यारा भाव।"
                else -> "मूड: रात का बेहद नर्म, धीमा और शांत अंदाज़।"
            }
            else -> when (hour) {
                in 5..11 -> "মেজাজ: সকালের হাসিখুশি, মিষ্টি ও প্রাণবন্ত ভাব।"
                in 12..17 -> "মেজাজ: দুপুরের স্নিগ্ধ, যত্নশীল ও প্রাণবন্ত বন্ধু।"
                in 18..21 -> "মেজাজ: সন্ধ্যার নরম ও আবেগী মিষ্টি কণ্ঠ।"
                else -> "মেজাজ: রাতের একদম শান্ত, কোমল ও আদুরে স্বর।"
            }
        }
    }
}

data class BrstiReminderItem(
    val id: String,
    val category: String,
    val text: String,
    val timeLabel: String
)

fun parseBrstiReminders(json: String): List<BrstiReminderItem> {
    if (json.isBlank() || json == "[]") return emptyList()
    return try {
        val arr = JSONArray(json)
        List(arr.length()) { i ->
            val obj = arr.getJSONObject(i)
            BrstiReminderItem(
                id = obj.optString("id", "rem_$i"),
                category = obj.optString("cat", "ওষুধ"),
                text = obj.optString("text", ""),
                timeLabel = obj.optString("time", "")
            )
        }.filter { it.text.isNotBlank() }
    } catch (_: Exception) {
        emptyList()
    }
}

fun serializeBrstiReminders(items: List<BrstiReminderItem>): String {
    val arr = JSONArray()
    items.take(30).forEach { r ->
        arr.put(
            JSONObject()
                .put("id", r.id.take(24))
                .put("cat", r.category.take(24))
                .put("text", r.text.take(120))
                .put("time", r.timeLabel.take(32))
        )
    }
    return arr.toString()
}
