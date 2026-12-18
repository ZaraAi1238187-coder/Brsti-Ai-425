package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class SocialAccountStats(
    val platform: String, // "youtube" or "tiktok"
    val accountKey: String,
    val displayTitle: String,
    val followersOrSubs: Long? = null,
    val totalViews: Long? = null,
    val totalLikes: Long? = null,
    val videoCount: Long? = null,
    val latestVideoTitle: String = "",
    val latestVideoViews: Long? = null,
    val latestVideoLikes: Long? = null,
    val statusNote: String = "",
    val fetchedAtMillis: Long = System.currentTimeMillis()
)

data class LiveSocialNotificationEvent(
    val platform: String, // "tiktok" or "youtube"
    val accountOrActor: String,
    val eventType: String, // "follow", "like", "view", "comment"
    val announcementBn: String,
    val announcementHi: String,
    val announcementEn: String,
    val timestampMillis: Long = System.currentTimeMillis()
)

/**
 * Live real-data YouTube & TikTok tracker (NO fake/mock numbers).
 * - YouTube Data API v3 (`channels` + `videos`) when YouTube API Key is configured,
 *   or honest public status check when key is omitted.
 * - TikTok Open API v2 (`v2/user/info`) when TikTok Access Token is configured,
 *   plus instant real-time TikTok notification push events emitted by ZaraNotificationListenerService.
 */
object CreatorSocialTracker {

    private val _liveEvents = MutableSharedFlow<LiveSocialNotificationEvent>(extraBufferCapacity = 32)
    val liveEvents: SharedFlow<LiveSocialNotificationEvent> = _liveEvents.asSharedFlow()

    fun emitLiveNotificationEvent(event: LiveSocialNotificationEvent) {
        _liveEvents.tryEmit(event)
    }

    suspend fun fetchYouTubeStats(
        channelInput: String,
        youtubeApiKey: String
    ): SocialAccountStats = withContext(Dispatchers.IO) {
        val raw = channelInput.trim()
        val key = youtubeApiKey.trim()
        if (raw.isEmpty()) {
            return@withContext SocialAccountStats(
                platform = "youtube",
                accountKey = raw,
                displayTitle = "YouTube",
                statusNote = "চ্যানেল আইডি বা @handle দিন"
            )
        }
        if (key.isBlank()) {
            return@withContext SocialAccountStats(
                platform = "youtube",
                accountKey = raw,
                displayTitle = raw,
                statusNote = "লাইভ সাবস্ক্রাইবার ও ভিউ-এর জন্য YouTube Data API v3 Key দিন"
            )
        }

        val cleanHandleOrId = extractYouTubeIdentifier(raw)
        val encodedKey = URLEncoder.encode(key, "UTF-8")
        val queryParam = if (cleanHandleOrId.startsWith("UC") && cleanHandleOrId.length >= 20) {
            "id=${URLEncoder.encode(cleanHandleOrId, "UTF-8")}"
        } else {
            val handle = if (cleanHandleOrId.startsWith("@")) cleanHandleOrId else "@$cleanHandleOrId"
            "forHandle=${URLEncoder.encode(handle, "UTF-8")}"
        }

        val url = URL(
            "https://www.googleapis.com/youtube/v3/channels?part=snippet,statistics,contentDetails&$queryParam&key=$encodedKey"
        )
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10_000
            readTimeout = 15_000
        }
        try {
            val status = conn.responseCode
            val body = if (status in 200..299) {
                conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            } else {
                val err = runCatching { conn.errorStream?.bufferedReader()?.use { it.readText() } }.getOrNull().orEmpty()
                return@withContext SocialAccountStats(
                    platform = "youtube",
                    accountKey = raw,
                    displayTitle = raw,
                    statusNote = "YouTube API HTTP $status (${err.take(80)})"
                )
            }

            val items = JSONObject(body).optJSONArray("items")
            if (items == null || items.length() == 0) {
                return@withContext SocialAccountStats(
                    platform = "youtube",
                    accountKey = raw,
                    displayTitle = raw,
                    statusNote = "চ্যানেল খুঁজে পাওয়া যায়নি (@handle বা UC... আইডি যাচাই করুন)"
                )
            }

            val ch = items.getJSONObject(0)
            val snippet = ch.optJSONObject("snippet")
            val stats = ch.optJSONObject("statistics")
            val title = snippet?.optString("title").orEmpty().ifBlank { raw }
            val subs = if (stats?.optBoolean("hiddenSubscriberCount", false) == true) null
            else stats?.optString("subscriberCount")?.toLongOrNull()
            val views = stats?.optString("viewCount")?.toLongOrNull()
            val videos = stats?.optString("videoCount")?.toLongOrNull()

            val uploadsPlaylist = ch.optJSONObject("contentDetails")
                ?.optJSONObject("relatedPlaylists")
                ?.optString("uploads")
                .orEmpty()

            var latestTitle = ""
            var latestViews: Long? = null
            var latestLikes: Long? = null

            if (uploadsPlaylist.isNotBlank()) {
                val plUrl = URL(
                    "https://www.googleapis.com/youtube/v3/playlistItems?part=snippet&maxResults=1&playlistId=${URLEncoder.encode(uploadsPlaylist, "UTF-8")}&key=$encodedKey"
                )
                val plConn = (plUrl.openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 8_000
                    readTimeout = 12_000
                }
                try {
                    if (plConn.responseCode in 200..299) {
                        val plJson = JSONObject(plConn.inputStream.bufferedReader().use { it.readText() })
                        val firstItem = plJson.optJSONArray("items")?.optJSONObject(0)
                        val plSnippet = firstItem?.optJSONObject("snippet")
                        latestTitle = plSnippet?.optString("title").orEmpty()
                        val videoId = plSnippet?.optJSONObject("resourceId")?.optString("videoId").orEmpty()
                        if (videoId.isNotBlank()) {
                            val vUrl = URL(
                                "https://www.googleapis.com/youtube/v3/videos?part=statistics&id=${URLEncoder.encode(videoId, "UTF-8")}&key=$encodedKey"
                            )
                            val vConn = (vUrl.openConnection() as HttpURLConnection).apply {
                                requestMethod = "GET"
                                connectTimeout = 8_000
                                readTimeout = 12_000
                            }
                            try {
                                if (vConn.responseCode in 200..299) {
                                    val vJson = JSONObject(vConn.inputStream.bufferedReader().use { it.readText() })
                                    val vStats = vJson.optJSONArray("items")?.optJSONObject(0)?.optJSONObject("statistics")
                                    latestViews = vStats?.optString("viewCount")?.toLongOrNull()
                                    latestLikes = vStats?.optString("likeCount")?.toLongOrNull()
                                }
                            } finally {
                                vConn.disconnect()
                            }
                        }
                    }
                } finally {
                    plConn.disconnect()
                }
            }

            SocialAccountStats(
                platform = "youtube",
                accountKey = raw,
                displayTitle = title,
                followersOrSubs = subs,
                totalViews = views,
                totalLikes = latestLikes,
                videoCount = videos,
                latestVideoTitle = latestTitle,
                latestVideoViews = latestViews,
                latestVideoLikes = latestLikes,
                statusNote = "Live YouTube API Connected"
            )
        } catch (e: Exception) {
            SocialAccountStats(
                platform = "youtube",
                accountKey = raw,
                displayTitle = raw,
                statusNote = "নেটওয়ার্ক ত্রুটি: ${e.localizedMessage ?: "Retry"}"
            )
        } finally {
            conn.disconnect()
        }
    }

    suspend fun fetchTikTokStats(
        handleInput: String,
        accessToken: String
    ): SocialAccountStats = withContext(Dispatchers.IO) {
        val cleanHandle = handleInput.trim().removePrefix("https://www.tiktok.com/")
            .removePrefix("https://tiktok.com/")
            .substringBefore("?")
            .trim()
        val normalized = if (cleanHandle.startsWith("@")) cleanHandle else "@$cleanHandle"
        val token = accessToken.trim()

        if (cleanHandle.isBlank()) {
            return@withContext SocialAccountStats(
                platform = "tiktok",
                accountKey = handleInput,
                displayTitle = "TikTok",
                statusNote = "@username লিখুন"
            )
        }
        if (token.isBlank()) {
            return@withContext SocialAccountStats(
                platform = "tiktok",
                accountKey = normalized,
                displayTitle = normalized,
                statusNote = "লাইভ নোটিফিকেশন অ্যালার্ট সক্রিয় (রিয়েল কাউন্টারের জন্য TikTok OAuth Token দিন)"
            )
        }

        val url = URL(
            "https://open.tiktokapis.com/v2/user/info/?fields=display_name,follower_count,following_count,likes_count,video_count"
        )
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10_000
            readTimeout = 15_000
            setRequestProperty("Authorization", "Bearer $token")
        }
        try {
            val status = conn.responseCode
            if (status !in 200..299) {
                return@withContext SocialAccountStats(
                    platform = "tiktok",
                    accountKey = normalized,
                    displayTitle = normalized,
                    statusNote = "TikTok API HTTP $status (নোটিফিকেশন লাইভ অ্যালার্ট চালু আছে)"
                )
            }
            val raw = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val userObj = JSONObject(raw).optJSONObject("data")?.optJSONObject("user")
            if (userObj == null) {
                return@withContext SocialAccountStats(
                    platform = "tiktok",
                    accountKey = normalized,
                    displayTitle = normalized,
                    statusNote = "TikTok ডেটা পাওয়া যায়নি"
                )
            }
            SocialAccountStats(
                platform = "tiktok",
                accountKey = normalized,
                displayTitle = userObj.optString("display_name", normalized).ifBlank { normalized },
                followersOrSubs = if (userObj.has("follower_count")) userObj.optLong("follower_count") else null,
                totalLikes = if (userObj.has("likes_count")) userObj.optLong("likes_count") else null,
                videoCount = if (userObj.has("video_count")) userObj.optLong("video_count") else null,
                statusNote = "Live TikTok Open API Connected"
            )
        } catch (e: Exception) {
            SocialAccountStats(
                platform = "tiktok",
                accountKey = normalized,
                displayTitle = normalized,
                statusNote = "নেটওয়ার্ক ত্রুটি: ${e.localizedMessage ?: "Retry"}"
            )
        } finally {
            conn.disconnect()
        }
    }

    private fun extractYouTubeIdentifier(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.startsWith("http")) {
            val afterChannel = trimmed.substringAfter("/channel/", "").substringBefore("/").substringBefore("?")
            if (afterChannel.startsWith("UC")) return afterChannel
            val atPart = trimmed.substringAfter("youtube.com/", "").substringBefore("/").substringBefore("?")
            if (atPart.isNotBlank()) return atPart
        }
        return trimmed
    }

    fun serializeStatsList(list: List<SocialAccountStats>): String {
        val arr = JSONArray()
        list.forEach { s ->
            arr.put(
                JSONObject()
                    .put("platform", s.platform)
                    .put("accountKey", s.accountKey)
                    .put("displayTitle", s.displayTitle)
                    .put("followersOrSubs", s.followersOrSubs ?: -1L)
                    .put("totalViews", s.totalViews ?: -1L)
                    .put("totalLikes", s.totalLikes ?: -1L)
                    .put("videoCount", s.videoCount ?: -1L)
                    .put("latestVideoTitle", s.latestVideoTitle)
                    .put("latestVideoViews", s.latestVideoViews ?: -1L)
                    .put("latestVideoLikes", s.latestVideoLikes ?: -1L)
                    .put("statusNote", s.statusNote)
                    .put("fetchedAtMillis", s.fetchedAtMillis)
            )
        }
        return arr.toString()
    }

    fun parseStatsList(json: String): List<SocialAccountStats> {
        if (json.isBlank()) return emptyList()
        return try {
            val arr = JSONArray(json)
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                fun optPosLong(k: String): Long? {
                    val v = o.optLong(k, -1L)
                    return if (v >= 0L) v else null
                }
                SocialAccountStats(
                    platform = o.optString("platform", "youtube"),
                    accountKey = o.optString("accountKey", ""),
                    displayTitle = o.optString("displayTitle", ""),
                    followersOrSubs = optPosLong("followersOrSubs"),
                    totalViews = optPosLong("totalViews"),
                    totalLikes = optPosLong("totalLikes"),
                    videoCount = optPosLong("videoCount"),
                    latestVideoTitle = o.optString("latestVideoTitle", ""),
                    latestVideoViews = optPosLong("latestVideoViews"),
                    latestVideoLikes = optPosLong("latestVideoLikes"),
                    statusNote = o.optString("statusNote", ""),
                    fetchedAtMillis = o.optLong("fetchedAtMillis", 0L)
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }
}
