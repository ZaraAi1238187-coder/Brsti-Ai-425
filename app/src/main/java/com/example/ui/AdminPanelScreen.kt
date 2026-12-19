package com.example.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.AppConfig
import com.example.data.CreatorSocialTracker
import com.example.data.CustomGameEntry
import com.example.data.GeminiNeuralVoiceClient
import com.example.data.PromoCode
import com.example.data.SocialAccountStats
import com.example.data.TaughtQaEntry
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.ZaraPreferences
import com.example.data.parseCustomGames
import com.example.data.parseTaughtQaList
import com.example.data.serializeCustomGames
import com.example.data.serializeTaughtQaList
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.EmeraldPulse
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianDeep
import com.example.ui.theme.ObsidianNight
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.AdminViewModel
import kotlinx.coroutines.launch
import java.util.UUID
import kotlin.math.ceil

@Composable
fun AdminPanelScreen(
    viewModel: AdminViewModel,
    preferences: ZaraPreferences,
    elevenLabsApiKey: String = "",
    elevenLabsVoiceId: String = "",
    notificationReaderEnabled: Boolean = true,
    onToggleNotificationReader: (Boolean) -> Unit = {},
    adminLanguage: String = "bn",
    onSelectAdminLanguage: (String) -> Unit = {},
    onOpenCreatorStudio: () -> Unit = {},
    onSaveElevenLabsConfig: (String, String) -> Unit = { _, _ -> },
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val ui = remember(adminLanguage) { zaraUiStrings(adminLanguage) }
    val usersState by viewModel.usersState.collectAsStateWithLifecycle()
    val promoCodesState by viewModel.promoCodesState.collectAsStateWithLifecycle()
    val appConfig by viewModel.appConfig.collectAsStateWithLifecycle()
    val actionMessage by viewModel.actionMessage.collectAsStateWithLifecycle()
    val lastGeneratedCode by viewModel.lastGeneratedCode.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableIntStateOf(0) }

    LaunchedEffect(actionMessage) {
        val msg = actionMessage
        if (!msg.isNullOrBlank()) {
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            viewModel.clearMessage()
        }
    }

    HighGraphicsBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .widthIn(max = 720.dp)
                .align(Alignment.TopCenter)
        ) {
            // Header with Independent Admin Language Switcher (BN / EN / HI) + Exclusive AI Studio button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("admin_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(id = R.string.back_cd),
                        tint = TextPrimary
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = ui.adminPanelTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = NeonCyan,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "Super Admin · Live Firebase App + Website Sync",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
                Surface(
                    onClick = onOpenCreatorStudio,
                    shape = RoundedCornerShape(12.dp),
                    color = ElectricViolet.copy(alpha = 0.25f),
                    border = BorderStroke(1.dp, NeonCyan),
                    modifier = Modifier.testTag("admin_open_creator_studio_button")
                ) {
                    Text(
                        text = ui.adminTabStudio,
                        color = NeonCyan,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                }
            }

            // Independent Admin Panel UI Language Bar (does NOT affect user panel or Zara's Hindi voice!)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Admin UI:", fontSize = 11.sp, color = TextSecondary)
                listOf("bn" to "বাংলা", "en" to "English", "hi" to "हिंदी").forEach { (code, label) ->
                    FilterChip(
                        selected = adminLanguage == code,
                        onClick = { onSelectAdminLanguage(code) },
                        label = { Text(label, fontSize = 11.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NeonCyan,
                            selectedLabelColor = ObsidianDeep
                        ),
                        modifier = Modifier.testTag("admin_lang_$code")
                    )
                }
            }

            val currentAuthUser = com.example.firebase.safeFirebaseAuth()?.currentUser
            val hasCloudAdminAuth = currentAuthUser != null

            // 5 Scrollable Super Admin Tabs
            ScrollableTabRow(
                selectedTabIndex = selectedTab,
                edgePadding = 8.dp,
                containerColor = ObsidianNight.copy(alpha = 0.88f),
                contentColor = NeonCyan,
                indicator = { tabPositions ->
                    TabRowDefaults.SecondaryIndicator(
                        modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                        color = NeonCyan
                    )
                }
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text(ui.adminTabUsers, maxLines = 1) },
                    icon = { Icon(Icons.Default.People, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.testTag("admin_tab_users")
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text(ui.adminTabCodes, maxLines = 1) },
                    icon = { Icon(Icons.Default.Key, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.testTag("admin_tab_codes")
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = { Text(ui.adminTabControls, maxLines = 1) },
                    icon = { Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.testTag("admin_tab_config")
                )
                Tab(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    text = { Text(ui.adminTabTeach, maxLines = 1) },
                    icon = { Icon(Icons.Default.School, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.testTag("admin_tab_teach")
                )
                Tab(
                    selected = selectedTab == 4,
                    onClick = { selectedTab = 4 },
                    text = { Text(ui.adminTabOwner, maxLines = 1) },
                    icon = { Icon(Icons.Default.SportsEsports, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.testTag("admin_tab_owner_games")
                )
            }

            when (selectedTab) {
                0 -> AdminUsersTab(
                    ui = ui,
                    adminLanguage = adminLanguage,
                    hasCloudAdminAuth = hasCloudAdminAuth,
                    usersState = usersState,
                    onGiftPremium = viewModel::giftUserPremium,
                    onToggleBanned = viewModel::toggleUserBanned,
                    onResetTrial = viewModel::resetUserTrial,
                    onDeleteUser = viewModel::deleteUserOrDevice,
                    onPruneInactive = viewModel::pruneInactiveDevices
                )

                1 -> AdminPromoCodesTab(
                    promoCodesState = promoCodesState,
                    lastGeneratedCode = lastGeneratedCode,
                    isBusy = isBusy,
                    onGenerateCode = viewModel::generateSixDigitCode,
                    onDeleteCode = viewModel::deletePromoCode
                )

                2 -> AdminControlApiTab(
                    appConfig = appConfig,
                    preferences = preferences,
                    localElevenLabsApiKey = elevenLabsApiKey,
                    localElevenLabsVoiceId = elevenLabsVoiceId,
                    notificationReaderEnabled = notificationReaderEnabled,
                    onToggleNotificationReader = onToggleNotificationReader,
                    isBusy = isBusy,
                    onSaveFullConfig = { updated ->
                        onSaveElevenLabsConfig(updated.cloudElevenLabsApiKey, updated.cloudElevenLabsVoiceId)
                        viewModel.saveFullAppConfig(updated)
                    }
                )

                3 -> AdminTeachBrstiTab(
                    appConfig = appConfig,
                    preferences = preferences,
                    adminLanguage = adminLanguage,
                    isBusy = isBusy,
                    onSaveFullConfig = { updated, msg ->
                        viewModel.saveFullAppConfig(updated, msg)
                    }
                )

                else -> AdminOwnerAndGamesTab(
                    appConfig = appConfig,
                    isBusy = isBusy,
                    onSaveFullConfig = { updated, msg ->
                        viewModel.saveFullAppConfig(updated, msg)
                    }
                )
            }
        }
    }
}

@Composable
private fun AdminUsersTab(
    ui: ZaraUiStrings,
    adminLanguage: String,
    hasCloudAdminAuth: Boolean,
    usersState: UiState<List<UserProfile>>,
    onGiftPremium: (UserProfile, Boolean, Int) -> Unit,
    onToggleBanned: (UserProfile) -> Unit,
    onResetTrial: (UserProfile) -> Unit,
    onDeleteUser: (UserProfile) -> Unit,
    onPruneInactive: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }

    when (usersState) {
        is UiState.Loading -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = NeonCyan)
            }
        }

        is UiState.Error -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(text = usersState.message, color = CrimsonAlert)
            }
        }

        is UiState.Success -> {
            val allUsers = usersState.data
            val filtered = remember(allUsers, searchQuery) {
                val q = searchQuery.trim().lowercase()
                if (q.isEmpty()) allUsers
                else allUsers.filter { u ->
                    u.displayName.lowercase().contains(q) ||
                        u.email.lowercase().contains(q) ||
                        u.deviceModel.lowercase().contains(q) ||
                        u.locationText.lowercase().contains(q)
                }
            }

            val premiumCount = allUsers.count { it.isPremiumCurrentlyValid() }
            val bannedCount = allUsers.count { it.banned }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "stats_row") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StatBadgeCard(ui.adminTotalUsers, allUsers.size.toString(), NeonCyan, Modifier.weight(1f))
                        StatBadgeCard(ui.adminPremiumUsers, premiumCount.toString(), SolarAmber, Modifier.weight(1f))
                        StatBadgeCard(ui.adminBannedUsers, bannedCount.toString(), CrimsonAlert, Modifier.weight(1f))
                    }
                }

                item(key = "prune_inactive_row") {
                    OutlinedButton(
                        onClick = onPruneInactive,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("admin_prune_inactive_devices_button"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, SolarAmber.copy(alpha = 0.72f))
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = null, tint = SolarAmber, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(
                            text = ui.adminPruneInactiveBtn,
                            color = SolarAmber,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.5.sp
                        )
                    }
                }

                item(key = "search_bar") {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text(ui.adminSearchUsersHint) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = NeonCyan) },
                        singleLine = true,
                        colors = adminFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_user_search_input")
                    )
                }

                if (filtered.isEmpty()) {
                    item(key = "empty_users_hint") {
                        GlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            borderColors = listOf(NeonCyan.copy(alpha = 0.55f), ElectricViolet.copy(alpha = 0.55f))
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = when (adminLanguage.lowercase()) {
                                        "en" -> if (!hasCloudAdminAuth) "Cloud User List Sync Info" else "No Active Users Yet"
                                        "hi" -> if (!hasCloudAdminAuth) "क्लाउड यूज़र सिंक जानकारी" else "अभी कोई यूज़र नहीं मिला"
                                        else -> if (!hasCloudAdminAuth) "লাইভ ক্লাউড ইউজার সিঙ্ক তথ্য" else "এখনো কোনো ইউজার পাওয়া যায়নি"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    color = NeonCyan
                                )
                                Text(
                                    text = when (adminLanguage.lowercase()) {
                                        "en" -> if (!hasCloudAdminAuth) {
                                            "Sign in with the authorized Admin Gmail account to view live cloud users from all phones."
                                        } else {
                                            "Registered devices and signed-in accounts will appear here automatically."
                                        }
                                        "hi" -> if (!hasCloudAdminAuth) {
                                            "सभी फ़ोन के लाइव यूज़र देखने के लिए अनुमोदित Admin Gmail से लॉगिन करें।"
                                        } else {
                                            "नए यूज़र और डिवाइस यहाँ अपने-आप दिखेंगे।"
                                        }
                                        else -> if (!hasCloudAdminAuth) {
                                            "সব ফোনের লাইভ ইউজার তালিকা দেখতে অনুমোদিত অ্যাডমিন Gmail দিয়ে সাইন ইন করুন।"
                                        } else {
                                            "অ্যাপ ব্যবহার করা নতুন ইউজার ও ডিভাইস এখানে সাথে সাথে দেখা যাবে।"
                                        }
                                    },
                                    color = TextSecondary,
                                    fontSize = 12.sp,
                                    lineHeight = 18.sp
                                )
                            }
                        }
                    }
                } else {
                    items(filtered, key = { it.userId.ifBlank { it.id } }) { user ->
                        AdminUserCard(
                            ui = ui,
                            user = user,
                            onGiftPremium = { active, days -> onGiftPremium(user, active, days) },
                            onToggleBanned = { onToggleBanned(user) },
                            onResetTrial = { onResetTrial(user) },
                            onDeleteUser = { onDeleteUser(user) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatBadgeCard(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    GlassCard(
        modifier = modifier,
        borderColors = listOf(accent.copy(alpha = 0.6f), accent.copy(alpha = 0.25f)),
        cornerRadius = 14.dp
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            Text(
                text = value,
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 26.sp,
                lineHeight = 32.sp,
                color = accent,
                maxLines = 1
            )
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        }
    }
}

@Composable
private fun AdminUserCard(
    ui: ZaraUiStrings,
    user: UserProfile,
    onGiftPremium: (Boolean, Int) -> Unit,
    onToggleBanned: () -> Unit,
    onResetTrial: () -> Unit,
    onDeleteUser: () -> Unit
) {
    val isCurrentlyPro = user.isPremiumCurrentlyValid()
    val expiryLabel = remember(user.premiumActive, user.premiumExpiresAtMillis) {
        if (!isCurrentlyPro) ""
        else if (user.premiumExpiresAtMillis <= 0L) "Lifetime PRO"
        else {
            val diffMs = (user.premiumExpiresAtMillis - System.currentTimeMillis()).coerceAtLeast(0L)
            val daysLeft = ceil(diffMs / 86_400_000.0).toInt().coerceAtLeast(1)
            "${daysLeft}d PRO"
        }
    }
    val lastSeenMs = user.lastActiveAt?.toDate()?.time ?: 0L
    val elapsedMinutes = if (lastSeenMs > 0L) ((System.currentTimeMillis() - lastSeenMs) / 60_000L).coerceAtLeast(0L) else -1L
    val isLiveNow = elapsedMinutes in 0L..5L
    val activeStatusLabel = when {
        elapsedMinutes < 0L -> "Device Synced"
        elapsedMinutes <= 5L -> "LIVE NOW"
        elapsedMinutes < 60L -> "${elapsedMinutes}m ago"
        elapsedMinutes < 1440L -> "${elapsedMinutes / 60L}h ago"
        else -> "${elapsedMinutes / 1440L}d inactive"
    }

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        borderColors = when {
            user.banned -> listOf(CrimsonAlert, CrimsonAlert.copy(alpha = 0.4f))
            isCurrentlyPro -> listOf(SolarAmber, NeonCyan.copy(alpha = 0.5f))
            else -> listOf(NeonCyan.copy(alpha = 0.45f), ElectricViolet.copy(alpha = 0.35f))
        }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = user.displayName.ifBlank { "Brsti Device User" },
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = user.email,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (user.email.equals(com.example.data.BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true)) {
                        StatusPill("ADMIN", ElectricViolet)
                    }
                    if (isLiveNow) {
                        StatusPill("LIVE", EmeraldPulse)
                    }
                    if (isCurrentlyPro) {
                        StatusPill(expiryLabel.ifBlank { "PRO" }, SolarAmber)
                    }
                    if (user.banned) {
                        StatusPill("BANNED", CrimsonAlert)
                    }
                    if (!isCurrentlyPro && !user.banned) {
                        StatusPill("FREE", NeonCyan)
                    }
                }
            }

            // Highlighted Phone Model + Live Mobile Location Telemetry Box
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = ObsidianSurfaceElevated.copy(alpha = 0.78f),
                border = BorderStroke(1.dp, if (isLiveNow) EmeraldPulse.copy(alpha = 0.55f) else NeonCyan.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.PhoneAndroid, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(16.dp))
                        Text(
                            text = "${ui.adminMobileLabel}: ${user.deviceModel.ifBlank { "Android Device" }}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = TextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = activeStatusLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isLiveNow) EmeraldPulse else TextSecondary,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(if (isLiveNow) EmeraldPulse else SolarAmber)
                        )
                        Icon(Icons.Default.LocationOn, contentDescription = null, tint = EmeraldPulse, modifier = Modifier.size(16.dp))
                        Text(
                            text = "${ui.adminLiveLocationLabel}: ${user.locationText.ifBlank { "Location permission pending" }}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = EmeraldPulse
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.RecordVoiceOver, contentDescription = null, tint = ElectricViolet, modifier = Modifier.size(16.dp))
                Text(
                    text = "${ui.adminVoiceLabel}: ${user.selectedVoice.ifBlank { "Nanachan - Alluring" }}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }

            val usedMins = user.trialSecondsUsed / 60L
            val usedSecs = user.trialSecondsUsed % 60L
            val codeSuffix = if (user.activatedCode.isNotBlank()) " • Code: ${user.activatedCode}" else ""
            Text(
                text = "Today usage: ${usedMins}m ${usedSecs}s$codeSuffix",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )

            // Gift Subscription Duration Row (7d | 30d | 3d | 10d | 60d | Lifetime | Delete Plan)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Default.CardGiftcard, contentDescription = null, tint = SolarAmber, modifier = Modifier.size(15.dp))
                Text(
                    text = ui.adminGiftProLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = SolarAmber,
                    fontWeight = FontWeight.Bold
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val isBn = ui.adminGiftProLabel.contains("গিফট") || ui.adminGiftProLabel.contains("প্রিমিয়াম")
                val durations = if (isBn) {
                    listOf(
                        "৩ দিন" to 3,
                        "৭ দিন" to 7,
                        "১০ দিন" to 10,
                        "৩০ দিন" to 30,
                        "৬০ দিন" to 60,
                        "লাইফটাইম" to 0
                    )
                } else {
                    listOf(
                        "3d" to 3,
                        "7d" to 7,
                        "10d" to 10,
                        "30d" to 30,
                        "60d" to 60,
                        "Lifetime" to 0
                    )
                }
                durations.forEach { (label, days) ->
                    Surface(
                        onClick = { onGiftPremium(true, days) },
                        shape = RoundedCornerShape(10.dp),
                        color = SolarAmber.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, SolarAmber.copy(alpha = 0.6f)),
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Text(
                            text = label,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = SolarAmber,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                    }
                }
                if (isCurrentlyPro) {
                    Surface(
                        onClick = { onGiftPremium(false, 0) },
                        shape = RoundedCornerShape(10.dp),
                        color = CrimsonAlert.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, CrimsonAlert),
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Text(
                            text = ui.adminRevokePro,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = CrimsonAlert,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                    }
                }
            }

            // Ban, Reset Trial & Delete Device Account Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Button(
                    onClick = onToggleBanned,
                    modifier = Modifier
                        .weight(1.1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (user.banned) EmeraldPulse else CrimsonAlert,
                        contentColor = if (user.banned) ObsidianDeep else TextPrimary
                    )
                ) {
                    Icon(Icons.Default.Block, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.size(4.dp))
                    Text(
                        text = if (user.banned) ui.adminUnbanBtn else ui.adminBanBtn,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1
                    )
                }

                OutlinedButton(
                    onClick = onResetTrial,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 6.dp),
                    border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.6f))
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.size(3.dp))
                    Text(ui.adminResetLimitBtn, color = NeonCyan, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                }

                if (!user.email.equals(com.example.data.BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true)) {
                    OutlinedButton(
                        onClick = onDeleteUser,
                        modifier = Modifier.height(48.dp),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        border = BorderStroke(1.dp, CrimsonAlert.copy(alpha = 0.65f))
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = ui.adminDeleteUserBtn, tint = CrimsonAlert, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusPill(text: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = color.copy(alpha = 0.2f),
        border = BorderStroke(1.dp, color)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = color,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
private fun AdminPromoCodesTab(
    promoCodesState: UiState<List<PromoCode>>,
    lastGeneratedCode: String?,
    isBusy: Boolean,
    onGenerateCode: (String) -> Unit,
    onDeleteCode: (String) -> Unit
) {
    val context = LocalContext.current
    var noteInput by remember { mutableStateOf("") }

    fun copyToClipboard(code: String) {
        val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cb?.setPrimaryClip(ClipData.newPlainText("Brsti Ai Code", code))
        Toast.makeText(context, "कोड $code कॉपी हो गया!", Toast.LENGTH_SHORT).show()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "generator_card") {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                borderColors = listOf(SolarAmber, NeonCyan)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "नया 6 अंकों का प्रीमियम कोड जनरेट करें",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    OutlinedTextField(
                        value = noteInput,
                        onValueChange = { noteInput = it.take(100) },
                        label = { Text("नोट (वैकल्पिक, जैसे Website Order #101)") },
                        singleLine = true,
                        colors = adminFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_code_note_input")
                    )

                    Button(
                        onClick = {
                            onGenerateCode(noteInput)
                            noteInput = ""
                        },
                        enabled = !isBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("admin_generate_code_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SolarAmber,
                            contentColor = ObsidianDeep
                        )
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(modifier = Modifier.size(8.dp))
                        Text("नया 6-अंक कोड बनाएं", style = MaterialTheme.typography.titleMedium)
                    }

                    if (!lastGeneratedCode.isNullOrBlank()) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = ObsidianSurfaceElevated,
                            border = BorderStroke(1.dp, EmeraldPulse)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text("तैयार कोड", style = MaterialTheme.typography.labelSmall, color = EmeraldPulse)
                                    Text(lastGeneratedCode, style = MaterialTheme.typography.headlineLarge, color = NeonCyan)
                                }
                                IconButton(onClick = { copyToClipboard(lastGeneratedCode) }, modifier = Modifier.size(48.dp)) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = "कोड कॉपी करें", tint = NeonCyan)
                                }
                            }
                        }
                    }
                }
            }
        }

        when (promoCodesState) {
            is UiState.Loading -> {
                item {
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = NeonCyan)
                    }
                }
            }

            is UiState.Error -> {
                item { Text(promoCodesState.message, color = CrimsonAlert) }
            }

            is UiState.Success -> {
                items(promoCodesState.data, key = { it.code.ifBlank { it.id } }) { item ->
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        borderColors = if (item.used) listOf(ObsidianBorder, ObsidianBorder)
                        else listOf(EmeraldPulse.copy(alpha = 0.6f), NeonCyan.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = item.code,
                                        style = MaterialTheme.typography.headlineLarge,
                                        color = if (item.used) TextSecondary else NeonCyan
                                    )
                                    StatusPill(
                                        text = if (item.used) "USED" else "ACTIVE",
                                        color = if (item.used) TextSecondary else EmeraldPulse
                                    )
                                }
                                if (item.note.isNotBlank()) {
                                    Text(item.note, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                                }
                                if (item.used && item.usedByEmail.isNotBlank()) {
                                    Text("उपयोगकर्ता: ${item.usedByEmail}", style = MaterialTheme.typography.labelSmall, color = SolarAmber)
                                }
                            }
                            Row {
                                IconButton(onClick = { copyToClipboard(item.code) }, modifier = Modifier.size(44.dp)) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = "कॉपी करें", tint = NeonCyan)
                                }
                                IconButton(onClick = { onDeleteCode(item.code) }, modifier = Modifier.size(44.dp)) {
                                    Icon(Icons.Default.Delete, contentDescription = "हटाएं", tint = CrimsonAlert)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminControlApiTab(
    appConfig: AppConfig,
    preferences: ZaraPreferences,
    localElevenLabsApiKey: String,
    localElevenLabsVoiceId: String,
    notificationReaderEnabled: Boolean,
    onToggleNotificationReader: (Boolean) -> Unit,
    isBusy: Boolean,
    onSaveFullConfig: (AppConfig) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var serverShutdown by remember(appConfig.serverShutdown) { mutableStateOf(appConfig.serverShutdown) }
    var shutdownMessage by remember(appConfig.serverShutdownMessage) { mutableStateOf(appConfig.serverShutdownMessage) }
    var websiteUrl by remember(appConfig.premiumWebsiteUrl) { mutableStateOf(appConfig.premiumWebsiteUrl) }
    var websiteConnected by remember(appConfig.websiteConnected) { mutableStateOf(appConfig.websiteConnected) }
    var limitPopupTitle by remember(appConfig.limitPopupTitle) { mutableStateOf(appConfig.limitPopupTitle) }
    var limitPopupMessage by remember(appConfig.limitPopupMessage) { mutableStateOf(appConfig.limitPopupMessage) }
    var licensePrice by remember(appConfig.licensePriceText) { mutableStateOf(appConfig.licensePriceText) }
    var plan7Price by remember(appConfig.plan7DaysPriceText) { mutableStateOf(appConfig.plan7DaysPriceText) }
    var plan30Price by remember(appConfig.plan30DaysPriceText) { mutableStateOf(appConfig.plan30DaysPriceText) }
    var licenseDiscount by remember(appConfig.licenseDiscountText) { mutableStateOf(appConfig.licenseDiscountText) }
    var licenseSubtitle by remember(appConfig.licenseSubtitle) { mutableStateOf(appConfig.licenseSubtitle) }
    var licensePerks by remember(appConfig.licensePerksText) { mutableStateOf(appConfig.licensePerksText) }
    var trialMinutesText by remember(appConfig.freeTrialMinutes) { mutableStateOf(appConfig.freeTrialMinutes.toString()) }
    var announcement by remember(appConfig.announcementHindi) { mutableStateOf(appConfig.announcementHindi) }
    var liveBroadcastText by remember(appConfig.liveBroadcastText) { mutableStateOf(appConfig.liveBroadcastText) }
    var remoteCommand by remember(appConfig.remoteCommand) { mutableStateOf(appConfig.remoteCommand) }
    var forceUpdateEnabled by remember(appConfig.forceUpdateEnabled) { mutableStateOf(appConfig.forceUpdateEnabled) }
    var requiredVersionText by remember(appConfig.requiredAppVersionCode) { mutableStateOf(appConfig.requiredAppVersionCode.toString()) }
    var updateDownloadUrl by remember(appConfig.updateDownloadUrl) { mutableStateOf(appConfig.updateDownloadUrl) }
    var updateRequiredMessage by remember(appConfig.updateRequiredMessage) { mutableStateOf(appConfig.updateRequiredMessage) }
    var adminReaderCloudEnabled by remember(appConfig.adminNotificationReaderEnabled, notificationReaderEnabled) {
        mutableStateOf(appConfig.adminNotificationReaderEnabled && notificationReaderEnabled)
    }
    var elApiKey by remember(appConfig.cloudElevenLabsApiKey, localElevenLabsApiKey) {
        mutableStateOf(appConfig.cloudElevenLabsApiKey.ifBlank { localElevenLabsApiKey })
    }
    var elVoiceId by remember(appConfig.cloudElevenLabsVoiceId, localElevenLabsVoiceId) {
        mutableStateOf(appConfig.cloudElevenLabsVoiceId.ifBlank { localElevenLabsVoiceId })
    }
    var firebaseWebKey by remember(appConfig.cloudFirebaseWebApiKey) {
        mutableStateOf(appConfig.cloudFirebaseWebApiKey)
    }
    var buttonLocks by remember(appConfig.premiumButtonsJson) {
        val parsed = com.example.data.parsePremiumButtonLocks(appConfig.premiumButtonsJson)
        mutableStateOf(
            com.example.data.ZARA_CONTROLLABLE_BUTTONS.associate { def ->
                def.key to (parsed[def.key] ?: def.defaultPremium)
            }
        )
    }

    val savedTiktokAccounts by preferences.adminTiktokAccountsFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val savedYoutubeChannels by preferences.adminYoutubeChannelsFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val savedYoutubeApiKey by preferences.adminYoutubeApiKeyFlow.collectAsStateWithLifecycle(initialValue = "")
    val savedTiktokToken by preferences.adminTiktokAccessTokenFlow.collectAsStateWithLifecycle(initialValue = "")
    val cachedSocialStatsJson by preferences.socialStatsCacheJsonFlow.collectAsStateWithLifecycle(initialValue = "")
    val cachedSocialStats = remember(cachedSocialStatsJson) {
        CreatorSocialTracker.parseStatsList(cachedSocialStatsJson)
    }

    var newTiktokHandle by remember { mutableStateOf("") }
    var newYoutubeChannel by remember { mutableStateOf("") }
    var ytApiKeyDraft by remember(savedYoutubeApiKey) { mutableStateOf(savedYoutubeApiKey) }
    var ttTokenDraft by remember(savedTiktokToken) { mutableStateOf(savedTiktokToken) }
    var isRefreshingSocial by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. GLOBAL SERVER SHUTDOWN SWITCH
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            borderColors = if (serverShutdown) listOf(CrimsonAlert, SolarAmber) else listOf(EmeraldPulse, NeonCyan)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CloudOff,
                            contentDescription = null,
                            tint = if (serverShutdown) CrimsonAlert else EmeraldPulse
                        )
                        Column {
                            Text(
                                text = "ग्लोबल सर्वर शटडाउन (All Phones)",
                                style = MaterialTheme.typography.titleMedium,
                                color = if (serverShutdown) CrimsonAlert else TextPrimary
                            )
                            Text(
                                text = if (serverShutdown) "सभी यूज़र फ़ोन पर अभी Server Down दिख रहा है" else "सर्वर चालू है (Live)",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                    }
                    Switch(
                        checked = serverShutdown,
                        onCheckedChange = { serverShutdown = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = CrimsonAlert
                        ),
                        modifier = Modifier.testTag("admin_server_shutdown_switch")
                    )
                }

                OutlinedTextField(
                    value = shutdownMessage,
                    onValueChange = { shutdownMessage = it.take(300) },
                    label = { Text("Server Down पॉप-अप संदेश") },
                    maxLines = 3,
                    colors = adminFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // 1b. FORCE APP UPDATE & DOWNLOAD LINK MANAGER (Old Version Blocker)
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            borderColors = if (forceUpdateEnabled) listOf(NeonCyan, SolarAmber) else listOf(ObsidianBorder, ObsidianBorder)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.SystemUpdate,
                            contentDescription = null,
                            tint = if (forceUpdateEnabled) NeonCyan else TextSecondary
                        )
                        Column {
                            Text(
                                text = "অ্যাপ আপডেট ও ডাউনলোড লিংক (Force Update)",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = if (forceUpdateEnabled) {
                                    "পুরনো ভার্সন বন্ধ — ইউজারকে নতুন ভার্সন ডাউনলোড করতে হবে"
                                } else {
                                    "চালু করলে পুরনো ভার্সনের অ্যাপ থেমে যাবে এবং আপডেট চাইবে"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (forceUpdateEnabled) NeonCyan else TextSecondary
                            )
                        }
                    }
                    Switch(
                        checked = forceUpdateEnabled,
                        onCheckedChange = { forceUpdateEnabled = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = ObsidianDeep,
                            checkedTrackColor = NeonCyan
                        ),
                        modifier = Modifier.testTag("admin_force_update_switch")
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(1L, 2L, 3L, 4L, 5L).forEach { ver ->
                        val selected = requiredVersionText.toLongOrNull() == ver
                        FilterChip(
                            selected = selected,
                            onClick = { requiredVersionText = ver.toString() },
                            label = { Text("v$ver", fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NeonCyan,
                                selectedLabelColor = ObsidianDeep
                            )
                        )
                    }
                }

                OutlinedTextField(
                    value = requiredVersionText,
                    onValueChange = { requiredVersionText = it.filter { ch -> ch.isDigit() }.take(4) },
                    label = { Text("সর্বনিম্ন ভার্সন কোড (Required Version Code)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = adminFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_required_version_input")
                )

                OutlinedTextField(
                    value = updateDownloadUrl,
                    onValueChange = { updateDownloadUrl = it.take(320) },
                    label = { Text("নতুন ভার্সন ডাউনলোড লিংক (APK / Website URL)") },
                    trailingIcon = {
                        if (updateDownloadUrl.isNotBlank()) {
                            IconButton(
                                onClick = { updateDownloadUrl = "" },
                                modifier = Modifier.testTag("admin_clear_update_url_button")
                            ) {
                                Icon(Icons.Default.Clear, contentDescription = "Delete update URL", tint = CrimsonAlert)
                            }
                        }
                    },
                    singleLine = true,
                    colors = adminFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_update_download_url_input")
                )

                OutlinedTextField(
                    value = updateRequiredMessage,
                    onValueChange = { updateRequiredMessage = it.take(350) },
                    label = { Text("আপডেট নোটিশ মেসেজ (ইউজার স্ক্রিন ও ভয়েস)") },
                    maxLines = 3,
                    colors = adminFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_update_message_input")
                )
            }
        }

        // 2. PREMIUM BUY WEBSITE LINK (Connect / Disconnect) + EDITABLE LIMIT POPUP
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            Icons.Default.Language,
                            contentDescription = null,
                            tint = if (websiteConnected) EmeraldPulse else CrimsonAlert
                        )
                        Column {
                            Text(
                                "AI वेबसाइट & लिमिट पॉप-अप एडिटर",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = if (websiteConnected) "वेबसाइट कनेक्टेड है (Live)" else "वेबसाइट डिस्कनेक्टेड (Offline)",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (websiteConnected) EmeraldPulse else CrimsonAlert
                            )
                        }
                    }
                    Switch(
                        checked = websiteConnected,
                        onCheckedChange = { websiteConnected = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = ObsidianDeep,
                            checkedTrackColor = EmeraldPulse
                        ),
                        modifier = Modifier.testTag("admin_website_connected_switch")
                    )
                }

                OutlinedTextField(
                    value = websiteUrl,
                    onValueChange = { websiteUrl = it.take(300) },
                    label = { Text("Website URL (https://...)") },
                    trailingIcon = {
                        if (websiteUrl.isNotBlank()) {
                            IconButton(onClick = { websiteUrl = "" }) {
                                Icon(Icons.Default.Clear, contentDescription = "Delete URL", tint = CrimsonAlert)
                            }
                        }
                    },
                    singleLine = true,
                    colors = adminFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_website_url_input")
                )

                OutlinedTextField(
                    value = limitPopupTitle,
                    onValueChange = { limitPopupTitle = it.take(90) },
                    label = { Text("लिमिट पॉप-अप हेडिंग (Title)") },
                    singleLine = true,
                    colors = adminFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_limit_popup_title_input")
                )

                OutlinedTextField(
                    value = limitPopupMessage,
                    onValueChange = { limitPopupMessage = it.take(280) },
                    label = { Text("लिमिट पॉप-अप संदेश (Message)") },
                    maxLines = 3,
                    colors = adminFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_limit_popup_message_input")
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = licensePrice,
                        onValueChange = { licensePrice = it.take(24) },
                        label = { Text("Lifetime (₹999)") },
                        singleLine = true,
                        colors = adminFieldColors(),
                        modifier = Modifier
                            .weight(0.45f)
                            .testTag("admin_license_price_input")
                    )
                    OutlinedTextField(
                        value = licenseDiscount,
                        onValueChange = { licenseDiscount = it.take(40) },
                        label = { Text("ऑफर / डिस्काउंट (50% OFF)") },
                        singleLine = true,
                        colors = adminFieldColors(),
                        modifier = Modifier
                            .weight(0.55f)
                            .testTag("admin_license_discount_input")
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = plan7Price,
                        onValueChange = { plan7Price = it.take(24) },
                        label = { Text("7 Days Plan (₹199)") },
                        singleLine = true,
                        colors = adminFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = plan30Price,
                        onValueChange = { plan30Price = it.take(24) },
                        label = { Text("30 Days Plan (₹499)") },
                        singleLine = true,
                        colors = adminFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                }

                // Unified Firebase Website <-> App Live Sync Guide
                val dbId = context.getString(R.string.firestore_database_id)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = ObsidianSurfaceElevated,
                    border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.4f))
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text("Unified Firebase Website + App Sync", color = NeonCyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Text("Firestore DB: $dbId", color = TextPrimary, fontSize = 11.sp)
                        Text("Live Paths: publicConfig/main • users/{uid} • promoCodes/{code}", color = TextSecondary, fontSize = 10.5.sp)
                    }
                }

                OutlinedTextField(
                    value = licenseSubtitle,
                    onValueChange = { licenseSubtitle = it.take(80) },
                    label = { Text("सबटाइटल (One-time payment...)") },
                    singleLine = true,
                    colors = adminFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = licensePerks,
                    onValueChange = { licensePerks = it.take(260) },
                    label = { Text("पॉप-अप फीचर्स (हर लाइन में 1 फायदा)") },
                    maxLines = 4,
                    colors = adminFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedButton(
                    onClick = { openExternalWebsite(context, websiteUrl) },
                    modifier = Modifier.fillMaxWidth(),
                    border = BorderStroke(1.dp, SolarAmber.copy(alpha = 0.6f))
                ) {
                    Text("वेबसाइट लिंक टेस्ट करें", color = SolarAmber)
                }
            }
        }

        // 3. DAILY FREE TRIAL MINUTES
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("डेली फ्री ट्रायल समय (मिनट / दिन)", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    listOf(10L, 15L, 20L).forEach { mins ->
                        FilterChip(
                            selected = trialMinutesText == mins.toString(),
                            onClick = { trialMinutesText = mins.toString() },
                            label = { Text("$mins मिनट") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NeonCyan,
                                selectedLabelColor = ObsidianDeep
                            )
                        )
                    }
                }
                OutlinedTextField(
                    value = trialMinutesText,
                    onValueChange = { raw -> trialMinutesText = raw.filter { it.isDigit() }.take(3) },
                    label = { Text("कस्टम मिनट (1 से 120)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = adminFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_trial_minutes_input")
                )
            }
        }

        // 4. ELEVENLABS & FIREBASE API KEYS (Add / Edit / Delete — Cloud Synced)
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            borderColors = listOf(ElectricViolet, NeonCyan)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("ElevenLabs वॉइस & Firebase API Keys", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                OutlinedTextField(
                    value = elApiKey,
                    onValueChange = { elApiKey = it.trim().take(120) },
                    label = { Text("ElevenLabs API Key (sk_...)") },
                    trailingIcon = {
                        if (elApiKey.isNotBlank()) {
                            IconButton(onClick = { elApiKey = "" }) {
                                Icon(Icons.Default.Clear, contentDescription = "Clear key", tint = CrimsonAlert)
                            }
                        }
                    },
                    singleLine = true,
                    colors = adminFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_elevenlabs_key_input")
                )
                OutlinedTextField(
                    value = elVoiceId,
                    onValueChange = { elVoiceId = it.trim().take(64) },
                    label = { Text("Custom Voice ID (खाली रखें तो Nanachan ऑटो चलेगा)") },
                    singleLine = true,
                    colors = adminFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = firebaseWebKey,
                    onValueChange = { firebaseWebKey = it.trim().take(120) },
                    label = { Text("Firebase Web API Key (क्लाउड बैकअप)") },
                    trailingIcon = {
                        if (firebaseWebKey.isNotBlank()) {
                            IconButton(onClick = { firebaseWebKey = "" }) {
                                Icon(Icons.Default.Clear, contentDescription = "Clear Firebase key", tint = CrimsonAlert)
                            }
                        }
                    },
                    singleLine = true,
                    colors = adminFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_firebase_key_input")
                )
                OutlinedTextField(
                    value = announcement,
                    onValueChange = { announcement = it.take(250) },
                    label = { Text("लाइव नोटिफिकेशन / घोषणा संदेश") },
                    maxLines = 2,
                    colors = adminFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = liveBroadcastText,
                    onValueChange = { liveBroadcastText = it.take(300) },
                    label = { Text("ওয়েবসাইট থেকে সরাসরি ভয়েস ব্রডকাস্ট (Live Broadcast)") },
                    maxLines = 2,
                    colors = adminFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = remoteCommand,
                    onValueChange = { remoteCommand = it.take(200) },
                    label = { Text("ওয়েবসাইট রিমোট কমান্ড (reader_on, reader_off, বাংলা কমান্ড)") },
                    singleLine = true,
                    colors = adminFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // 5. PER-BUTTON PREMIUM / FREE (UN-PREMIUM) ADMIN CONTROL MANAGER
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            borderColors = listOf(SolarAmber, ElectricViolet)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.Lock, contentDescription = null, tint = SolarAmber)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "সব বাটন প্রিমিয়াম / ফ্রি কন্ট্রোল (Button Locks)",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = "যে কোনো বাটন ON করলে 🔒 PREMIUM লক হবে, OFF করলে ✅ FREE আন-প্রিমিয়াম হবে।",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }

                // Quick Presets Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            buttonLocks = com.example.data.ZARA_CONTROLLABLE_BUTTONS.associate { it.key to false }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("admin_buttons_all_free"),
                        border = BorderStroke(1.dp, EmeraldPulse)
                    ) {
                        Icon(Icons.Default.LockOpen, contentDescription = null, tint = EmeraldPulse, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.size(4.dp))
                        Text("সব ফ্রি (All Free)", color = EmeraldPulse, fontSize = 12.sp, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = {
                            val proKeys = setOf("live_video_call", "phone_launcher", "girlfriend_mode", "voice_guardian", "call_screener", "extra_voices")
                            buttonLocks = com.example.data.ZARA_CONTROLLABLE_BUTTONS.associate { it.key to (it.key in proKeys) }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("admin_buttons_default_pro"),
                        border = BorderStroke(1.dp, SolarAmber)
                    ) {
                        Icon(Icons.Default.Lock, contentDescription = null, tint = SolarAmber, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.size(4.dp))
                        Text("প্রো লক (Pro Set)", color = SolarAmber, fontSize = 12.sp, maxLines = 1)
                    }
                }

                // Individual Per-Button Switches
                com.example.data.ZARA_CONTROLLABLE_BUTTONS.forEach { def ->
                    val isLocked = buttonLocks[def.key] == true
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = ObsidianSurfaceElevated,
                        border = BorderStroke(
                            1.dp,
                            if (isLocked) SolarAmber.copy(alpha = 0.65f) else EmeraldPulse.copy(alpha = 0.35f)
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = def.titleBn,
                                    color = TextPrimary,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (isLocked) "🔒 PREMIUM • ${def.titleEn}" else "✅ FREE • ${def.titleEn}",
                                    color = if (isLocked) SolarAmber else EmeraldPulse,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Switch(
                                checked = isLocked,
                                onCheckedChange = { checked ->
                                    buttonLocks = buttonLocks.toMutableMap().apply { put(def.key, checked) }
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = ObsidianDeep,
                                    checkedTrackColor = SolarAmber,
                                    uncheckedThumbColor = ObsidianDeep,
                                    uncheckedTrackColor = EmeraldPulse.copy(alpha = 0.7f)
                                ),
                                modifier = Modifier.testTag("admin_btn_lock_${def.key}")
                            )
                        }
                    }
                }
            }
        }

        // 6. ADMIN-ONLY INCOMING MESSAGE & NOTIFICATION READER + WEBSITE SYNC SWITCH
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            borderColors = listOf(NeonCyan, EmeraldPulse)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            Icons.Default.Notifications,
                            contentDescription = null,
                            tint = if (adminReaderCloudEnabled) NeonCyan else TextSecondary
                        )
                        Column {
                            Text(
                                text = "অ্যাডমিন মেসেজ রিডার (শুধু অ্যাডমিন)",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = if (adminReaderCloudEnabled) {
                                    "চালু · শুধু প্রেরকের নাম ও অ্যাপ বলবে (মেসেজ/অ্যাকাউন্ট নয়)"
                                } else {
                                    "বন্ধ · অ্যাডমিন প্যানেল বা ওয়েবসাইট থেকে অফ করা হয়েছে"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (adminReaderCloudEnabled) EmeraldPulse else CrimsonAlert
                            )
                        }
                    }
                    Switch(
                        checked = adminReaderCloudEnabled,
                        onCheckedChange = { checked ->
                            adminReaderCloudEnabled = checked
                            onToggleNotificationReader(checked)
                            if (!checked) {
                                com.example.service.ZaraNotificationListenerService.stopCurrentAnnouncement()
                            }
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = ObsidianDeep,
                            checkedTrackColor = NeonCyan
                        ),
                        modifier = Modifier.testTag("admin_notification_reader_switch")
                    )
                }

                OutlinedButton(
                    onClick = {
                        try {
                            context.startActivity(
                                Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                            )
                        } catch (_: Exception) {
                            Toast.makeText(context, "Settings > Notification Access খুলুন", Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.55f))
                ) {
                    Text("নোটিফিকেশন অ্যাক্সেস পারমিশন খুলুন", color = NeonCyan, fontSize = 12.5.sp)
                }
            }
        }

        // 7. TIKTOK & YOUTUBE LIVE CREATOR TRACKER (ADMIN ONLY - REAL STATS + LIVE VOICE ALERTS)
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            borderColors = listOf(ElectricViolet, CrimsonAlert)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.RecordVoiceOver, contentDescription = null, tint = NeonCyan)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "TikTok ও YouTube লাইভ ফলোয়ার/ভিউ ট্র্যাকার",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = "নতুন ফলোয়ার, ভিউ বা লাইক এলে বৃষ্টি সাথে সাথে মুখে পড়ে শোনাবে (রিয়েল ডেটা)",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }

                // Add TikTok Account
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = newTiktokHandle,
                        onValueChange = { newTiktokHandle = it.take(80) },
                        label = { Text("TikTok @username লিখুন") },
                        singleLine = true,
                        colors = adminFieldColors(),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("admin_tiktok_input")
                    )
                    Button(
                        onClick = {
                            val clean = newTiktokHandle.trim()
                            if (clean.isNotBlank()) {
                                scope.launch {
                                    preferences.setAdminTiktokAccounts(savedTiktokAccounts + clean)
                                    newTiktokHandle = ""
                                    Toast.makeText(context, "TikTok অ্যাকাউন্ট যোগ হয়েছে", Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        modifier = Modifier
                            .height(52.dp)
                            .testTag("admin_add_tiktok_btn"),
                        colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = ObsidianDeep)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Add TikTok")
                    }
                }

                // Saved TikTok Accounts List
                savedTiktokAccounts.forEach { acc ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        color = ObsidianSurfaceElevated,
                        border = BorderStroke(1.dp, ElectricViolet.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("TikTok: $acc", color = TextPrimary, fontSize = 13.sp, modifier = Modifier.weight(1f))
                            IconButton(
                                onClick = {
                                    scope.launch {
                                        preferences.setAdminTiktokAccounts(savedTiktokAccounts.filterNot { it == acc })
                                    }
                                },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "Remove TikTok", tint = CrimsonAlert)
                            }
                        }
                    }
                }

                // Add YouTube Channel
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = newYoutubeChannel,
                        onValueChange = { newYoutubeChannel = it.take(120) },
                        label = { Text("YouTube @handle বা UC... আইডি") },
                        singleLine = true,
                        colors = adminFieldColors(),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("admin_youtube_input")
                    )
                    Button(
                        onClick = {
                            val clean = newYoutubeChannel.trim()
                            if (clean.isNotBlank()) {
                                scope.launch {
                                    preferences.setAdminYoutubeChannels(savedYoutubeChannels + clean)
                                    newYoutubeChannel = ""
                                    Toast.makeText(context, "YouTube চ্যানেল যোগ হয়েছে", Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        modifier = Modifier
                            .height(52.dp)
                            .testTag("admin_add_youtube_btn"),
                        colors = ButtonDefaults.buttonColors(containerColor = CrimsonAlert, contentColor = Color.White)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Add YouTube")
                    }
                }

                // Saved YouTube Channels List
                savedYoutubeChannels.forEach { ch ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        color = ObsidianSurfaceElevated,
                        border = BorderStroke(1.dp, CrimsonAlert.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("YouTube: $ch", color = TextPrimary, fontSize = 13.sp, modifier = Modifier.weight(1f))
                            IconButton(
                                onClick = {
                                    scope.launch {
                                        preferences.setAdminYoutubeChannels(savedYoutubeChannels.filterNot { it == ch })
                                    }
                                },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "Remove YouTube", tint = CrimsonAlert)
                            }
                        }
                    }
                }

                // Real API Keys (YouTube Data API v3 Key + TikTok OAuth Token)
                OutlinedTextField(
                    value = ytApiKeyDraft,
                    onValueChange = { ytApiKeyDraft = it.trim().take(120) },
                    label = { Text("YouTube Data API v3 Key (ঐচ্ছিক - লাইভ সাব/ভিউ/লাইক)") },
                    singleLine = true,
                    colors = adminFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = ttTokenDraft,
                    onValueChange = { ttTokenDraft = it.trim().take(240) },
                    label = { Text("TikTok Open API Token (ঐচ্ছিক - ফলোয়ার/লাইক কাউন্ট)") },
                    singleLine = true,
                    colors = adminFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                preferences.saveAdminYoutubeApiKey(ytApiKeyDraft)
                                preferences.saveAdminTiktokAccessToken(ttTokenDraft)
                                Toast.makeText(context, "Social API Keys সেভ হয়েছে", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        border = BorderStroke(1.dp, EmeraldPulse)
                    ) {
                        Text("কী সেভ করুন", color = EmeraldPulse, fontSize = 12.sp)
                    }
                    Button(
                        onClick = {
                            if (!isRefreshingSocial) {
                                isRefreshingSocial = true
                                scope.launch {
                                    try {
                                        preferences.saveAdminYoutubeApiKey(ytApiKeyDraft)
                                        preferences.saveAdminTiktokAccessToken(ttTokenDraft)
                                        val results = mutableListOf<SocialAccountStats>()
                                        savedYoutubeChannels.forEach { ch ->
                                            results.add(CreatorSocialTracker.fetchYouTubeStats(ch, ytApiKeyDraft))
                                        }
                                        savedTiktokAccounts.forEach { tt ->
                                            results.add(CreatorSocialTracker.fetchTikTokStats(tt, ttTokenDraft))
                                        }
                                        preferences.saveSocialStatsCacheJson(CreatorSocialTracker.serializeStatsList(results))
                                        Toast.makeText(context, "লাইভ সোশ্যাল ডেটা আপডেট হয়েছে", Toast.LENGTH_SHORT).show()
                                    } finally {
                                        isRefreshingSocial = false
                                    }
                                }
                            }
                        },
                        enabled = !isRefreshingSocial,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("admin_refresh_social_btn"),
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricViolet, contentColor = Color.White)
                    ) {
                        if (isRefreshingSocial) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), color = Color.White, strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.size(4.dp))
                            Text("লাইভ রিফ্রেশ", fontSize = 12.sp)
                        }
                    }
                }

                // Real fetched stats readout (ZERO mock numbers)
                if (cachedSocialStats.isNotEmpty()) {
                    cachedSocialStats.forEach { st ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = ObsidianDeep.copy(alpha = 0.85f),
                            border = BorderStroke(
                                1.dp,
                                if (st.platform == "youtube") CrimsonAlert.copy(alpha = 0.5f)
                                else NeonCyan.copy(alpha = 0.5f)
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = "${if (st.platform == "youtube") "YouTube" else "TikTok"} · ${st.displayTitle}",
                                    color = NeonCyan,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                val metricLine = buildList {
                                    st.followersOrSubs?.let {
                                        add(if (st.platform == "youtube") "সাবস্ক্রাইবার: $it" else "ফলোয়ার: $it")
                                    }
                                    st.totalViews?.let { add("মোট ভিউ: $it") }
                                    st.totalLikes?.let { add("লাইক: $it") }
                                    st.videoCount?.let { add("ভিডিও: $it") }
                                }.joinToString(" • ")
                                if (metricLine.isNotBlank()) {
                                    Text(metricLine, color = TextPrimary, fontSize = 12.sp)
                                }
                                if (st.latestVideoTitle.isNotBlank()) {
                                    val lvParts = listOfNotNull(
                                        st.latestVideoViews?.let { "ভিউ: $it" },
                                        st.latestVideoLikes?.let { "লাইক: $it" }
                                    ).joinToString(" • ")
                                    Text(
                                        "সর্বশেষ ভিডিও: ${st.latestVideoTitle}" + if (lvParts.isNotBlank()) " ($lvParts)" else "",
                                        color = SolarAmber,
                                        fontSize = 11.5.sp
                                    )
                                }
                                if (st.statusNote.isNotBlank()) {
                                    Text(st.statusNote, color = TextSecondary, fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
            }
        }

        Button(
            onClick = {
                val mins = trialMinutesText.toLongOrNull()?.coerceIn(1L, 120L) ?: 10L
                val trimmedBroadcast = liveBroadcastText.trim()
                val trimmedCmd = remoteCommand.trim()
                val newBroadcastId = if (trimmedBroadcast.isNotBlank() && trimmedBroadcast != appConfig.liveBroadcastText) {
                    UUID.randomUUID().toString()
                } else {
                    appConfig.liveBroadcastId
                }
                val newCmdId = if (trimmedCmd.isNotBlank() && trimmedCmd != appConfig.remoteCommand) {
                    UUID.randomUUID().toString()
                } else {
                    appConfig.remoteCommandId
                }
                val reqVer = requiredVersionText.toLongOrNull()?.coerceIn(1L, 9999L) ?: 1L
                onSaveFullConfig(
                    appConfig.copy(
                        serverShutdown = serverShutdown,
                        serverShutdownMessage = shutdownMessage.trim(),
                        forceUpdateEnabled = forceUpdateEnabled,
                        requiredAppVersionCode = reqVer,
                        updateDownloadUrl = updateDownloadUrl.trim(),
                        updateRequiredMessage = updateRequiredMessage.trim(),
                        premiumWebsiteUrl = websiteUrl.trim(),
                        websiteConnected = websiteConnected,
                        limitPopupTitle = limitPopupTitle.trim().ifBlank { "Today's free minutes are used up" },
                        limitPopupMessage = limitPopupMessage.trim().ifBlank {
                            "Aaj ke free minute khatam ho gaye. Kal phir baat karte hain, ya license activate karo to abhi unlimited baat ho sakti hai."
                        },
                        licensePriceText = licensePrice.trim().ifBlank { "₹999" },
                        plan7DaysPriceText = plan7Price.trim().ifBlank { "₹199" },
                        plan30DaysPriceText = plan30Price.trim().ifBlank { "₹499" },
                        licenseDiscountText = licenseDiscount.trim(),
                        licenseSubtitle = licenseSubtitle.trim().ifBlank { "One-time payment. Yours for life." },
                        licensePerksText = licensePerks.trim(),
                        freeTrialMinutes = mins,
                        announcementHindi = announcement.trim(),
                        premiumButtonsJson = com.example.data.serializePremiumButtonLocks(buttonLocks),
                        cloudElevenLabsApiKey = elApiKey.trim(),
                        cloudElevenLabsVoiceId = elVoiceId.trim(),
                        cloudFirebaseWebApiKey = firebaseWebKey.trim(),
                        adminNotificationReaderEnabled = adminReaderCloudEnabled,
                        liveBroadcastText = trimmedBroadcast,
                        liveBroadcastId = newBroadcastId,
                        remoteCommand = trimmedCmd,
                        remoteCommandId = newCmdId
                    )
                )
            },
            enabled = !isBusy,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("admin_save_config_button"),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = ObsidianDeep)
        ) {
            Icon(Icons.Default.Save, contentDescription = null)
            Spacer(modifier = Modifier.size(8.dp))
            Text("सभी कंट्रोल, বাটন লক और API सेव करें", style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
private fun AdminOwnerAndGamesTab(
    appConfig: AppConfig,
    isBusy: Boolean,
    onSaveFullConfig: (AppConfig, String) -> Unit
) {
    var ownerName by remember(appConfig.ownerName) { mutableStateOf(appConfig.ownerName) }
    var aboutTagline by remember(appConfig.aboutTagline) { mutableStateOf(appConfig.aboutTagline) }
    var aboutDesc by remember(appConfig.aboutDescription) { mutableStateOf(appConfig.aboutDescription) }
    var telegramUrl by remember(appConfig.telegramUrl) { mutableStateOf(appConfig.telegramUrl) }
    var whatsappUrl by remember(appConfig.whatsappUrl) { mutableStateOf(appConfig.whatsappUrl) }
    var privacyContact by remember(appConfig.privacyContactText) { mutableStateOf(appConfig.privacyContactText) }

    var gamesList by remember(appConfig.customGamesJson) {
        mutableStateOf(parseCustomGames(appConfig.customGamesJson))
    }
    var newGameTitle by remember { mutableStateOf("") }
    var newGameSubtitle by remember { mutableStateOf("") }
    var newGameUrl by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Owner & Support Links Card
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Person, contentDescription = null, tint = NeonCyan)
                    Text("Owner Name, About & Support Links", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                }
                OutlinedTextField(
                    value = ownerName,
                    onValueChange = { ownerName = it.take(60) },
                    label = { Text("Owner Name (About पेज में दिखेगा)") },
                    singleLine = true,
                    colors = adminFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_owner_name_input")
                )
                OutlinedTextField(
                    value = aboutTagline,
                    onValueChange = { aboutTagline = it.take(100) },
                    label = { Text("About Tagline") },
                    singleLine = true,
                    colors = adminFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = aboutDesc,
                    onValueChange = { aboutDesc = it.take(300) },
                    label = { Text("About Description") },
                    maxLines = 3,
                    colors = adminFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = telegramUrl,
                    onValueChange = { telegramUrl = it.trim().take(240) },
                    label = { Text("Telegram Link (https://t.me/...)") },
                    trailingIcon = {
                        if (telegramUrl.isNotBlank()) {
                            IconButton(onClick = { telegramUrl = "" }) {
                                Icon(Icons.Default.Clear, contentDescription = "Delete Telegram", tint = CrimsonAlert)
                            }
                        }
                    },
                    singleLine = true,
                    colors = adminFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_telegram_input")
                )
                OutlinedTextField(
                    value = whatsappUrl,
                    onValueChange = { whatsappUrl = it.trim().take(240) },
                    label = { Text("WhatsApp Link (https://wa.me/...)") },
                    trailingIcon = {
                        if (whatsappUrl.isNotBlank()) {
                            IconButton(onClick = { whatsappUrl = "" }) {
                                Icon(Icons.Default.Clear, contentDescription = "Delete WhatsApp", tint = CrimsonAlert)
                            }
                        }
                    },
                    singleLine = true,
                    colors = adminFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_whatsapp_input")
                )
                OutlinedTextField(
                    value = privacyContact,
                    onValueChange = { privacyContact = it.take(180) },
                    label = { Text("Privacy Policy Contact Text") },
                    singleLine = true,
                    colors = adminFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    onClick = {
                        onSaveFullConfig(
                            appConfig.copy(
                                ownerName = ownerName.trim().ifBlank { "Brsti Ai Official" },
                                aboutTagline = aboutTagline.trim(),
                                aboutDescription = aboutDesc.trim(),
                                telegramUrl = telegramUrl.trim(),
                                whatsappUrl = whatsappUrl.trim(),
                                privacyContactText = privacyContact.trim()
                            ),
                            "Owner प्रोफ़ाइल और Telegram/WhatsApp लिंक अपडेट हो गए!"
                        )
                    },
                    enabled = !isBusy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("admin_save_owner_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = ObsidianDeep)
                ) {
                    Icon(Icons.Default.Save, contentDescription = null)
                    Spacer(modifier = Modifier.size(8.dp))
                    Text("Owner & Support सेव करें", style = MaterialTheme.typography.titleMedium)
                }
            }
        }

        // Custom HTML5 / Web Mini-Games Manager for Game Zone
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            borderColors = listOf(SolarAmber, ElectricViolet)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.SportsEsports, contentDescription = null, tint = SolarAmber)
                    Text("Game Zone — Custom Web Games जोड़ें", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                }
                Text(
                    text = "यहाँ से आप नए HTML5/Web गेम्स (URL) Game Zone में लाइव जोड़ या डिलीट कर सकते हैं।",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
                OutlinedTextField(
                    value = newGameTitle,
                    onValueChange = { newGameTitle = it.take(40) },
                    label = { Text("गेम का नाम (जैसे Cricket Rush)") },
                    singleLine = true,
                    colors = adminFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = newGameSubtitle,
                    onValueChange = { newGameSubtitle = it.take(60) },
                    label = { Text("छोटा विवरण (जैसे Play Online)") },
                    singleLine = true,
                    colors = adminFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = newGameUrl,
                    onValueChange = { newGameUrl = it.trim().take(280) },
                    label = { Text("Game URL (https://...)") },
                    singleLine = true,
                    colors = adminFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    onClick = {
                        val title = newGameTitle.trim()
                        val url = newGameUrl.trim()
                        if (title.isNotBlank() && (url.startsWith("http://") || url.startsWith("https://"))) {
                            val updated = gamesList + CustomGameEntry(
                                id = UUID.randomUUID().toString().take(8),
                                title = title,
                                subtitle = newGameSubtitle.trim().ifBlank { "Play Online" },
                                url = url
                            )
                            gamesList = updated
                            newGameTitle = ""
                            newGameSubtitle = ""
                            newGameUrl = ""
                            onSaveFullConfig(
                                appConfig.copy(customGamesJson = serializeCustomGames(updated)),
                                "नया गेम Game Zone में जोड़ दिया गया!"
                            )
                        }
                    },
                    enabled = !isBusy && newGameTitle.isNotBlank() && newGameUrl.startsWith("http"),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("admin_add_game_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SolarAmber, contentColor = ObsidianDeep)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(modifier = Modifier.size(6.dp))
                    Text("Game Zone में जोड़ें", fontWeight = FontWeight.Bold)
                }

                gamesList.forEach { game ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = ObsidianSurfaceElevated,
                        border = BorderStroke(1.dp, ObsidianBorder)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(game.title, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text(game.url, color = TextSecondary, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            IconButton(
                                onClick = {
                                    val updated = gamesList.filterNot { it.id == game.id }
                                    gamesList = updated
                                    onSaveFullConfig(
                                        appConfig.copy(customGamesJson = serializeCustomGames(updated)),
                                        "गेम हटाया गया।"
                                    )
                                }
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete game", tint = CrimsonAlert)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminTeachBrstiTab(
    appConfig: AppConfig,
    preferences: ZaraPreferences,
    adminLanguage: String,
    isBusy: Boolean,
    onSaveFullConfig: (AppConfig, String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val geminiTts = remember(context) { GeminiNeuralVoiceClient(context) }

    val savedVoicePreset by preferences.voicePresetFlow.collectAsStateWithLifecycle(initialValue = "nanachan")
    val savedUserKey by preferences.userGeminiApiKeyFlow.collectAsStateWithLifecycle(initialValue = "")
    val savedStudioKey by preferences.adminStudioApiKeyFlow.collectAsStateWithLifecycle(initialValue = "")
    val savedAppLang by preferences.appLanguageFlow.collectAsStateWithLifecycle(initialValue = "bn")

    var notesText by remember(appConfig.brstiKnowledgeNotes) { mutableStateOf(appConfig.brstiKnowledgeNotes) }
    var qaList by remember(appConfig.brstiCustomQaJson) { mutableStateOf(parseTaughtQaList(appConfig.brstiCustomQaJson)) }
    var newQuestion by remember { mutableStateOf("") }
    var newAnswer by remember { mutableStateOf("") }
    var isTestingVoice by remember { mutableStateOf(false) }
    var voiceDiagStatus by remember { mutableStateOf("") }

    androidx.compose.runtime.DisposableEffect(Unit) {
        onDispose { geminiTts.release() }
    }

    val isEn = adminLanguage.equals("en", ignoreCase = true)
    val isHi = adminLanguage.equals("hi", ignoreCase = true)

    fun saveAllTaught(updatedNotes: String, updatedList: List<TaughtQaEntry>, toastMsg: String) {
        val serialized = serializeTaughtQaList(updatedList)
        scope.launch {
            preferences.saveTaughtKnowledge(updatedNotes, serialized)
        }
        onSaveFullConfig(
            appConfig.copy(
                brstiKnowledgeNotes = updatedNotes.trim().take(2000),
                brstiCustomQaJson = serialized
            ),
            toastMsg
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            borderColors = listOf(NeonCyan, ElectricViolet)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.School, contentDescription = null, tint = NeonCyan)
                    Text(
                        text = when {
                            isEn -> "Teach Brsti — Permanent Memory"
                            isHi -> "बृष्टि को सिखाएं — स्थायी मेमोरी"
                            else -> "বৃষ্টিকে শেখান — স্থায়ী মেমোরি"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = when {
                        isEn -> "Anything you save here syncs live to ALL users' phones. Brsti remembers it in every chat, both online and offline."
                        isHi -> "यहाँ जो कुछ भी सेव करेंगे वह सभी यूज़र्स के फ़ोन में लाइव सिंक होगा और ऑनलाइन व ऑफ़लाइन दोनों में याद रहेगा।"
                        else -> "এখানে আপনি যা কিছু শেখাবেন, তা সব ইউজারের ফোনে লাইভ সিঙ্ক হবে। বৃষ্টি অনলাইন ও অফলাইন — সব সময় এগুলো মনে রেখে কথা বলবে।"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    lineHeight = 17.sp
                )

                OutlinedTextField(
                    value = notesText,
                    onValueChange = { notesText = it.take(2000) },
                    label = {
                        Text(
                            when {
                                isEn -> "Rules, facts & behavior instructions"
                                isHi -> "नियम, जानकारी और व्यवहार निर्देश"
                                else -> "স্থায়ী তথ্য, নিয়ম ও আচরণ নির্দেশনা"
                            }
                        )
                    },
                    placeholder = {
                        Text(
                            when {
                                isEn -> "e.g., Always introduce yourself as created by Swapnil. Be extra polite..."
                                isHi -> "जैसे: हमेशा बताओ कि तुम्हें स्वप्निल ने बनाया है..."
                                else -> "যেমন: তোমাকে স্বপ্নিল তৈরি করেছে। সবার সাথে মিষ্টি বাংলায় কথা বলবে..."
                            }
                        )
                    },
                    minLines = 4,
                    maxLines = 8,
                    colors = adminFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_teach_notes_input")
                )

                Text(
                    text = "${notesText.length} / 2000",
                    fontSize = 11.sp,
                    color = TextSecondary
                )

                Button(
                    onClick = {
                        saveAllTaught(
                            updatedNotes = notesText,
                            updatedList = qaList,
                            toastMsg = when {
                                isEn -> "Brsti memory saved & synced live to all users!"
                                isHi -> "बृष्टि की मेमोरी सेव होकर सभी यूज़र्स में सिंक हो गई!"
                                else -> "বৃষ্টির মেমোরি সেভ হয়েছে এবং সব ইউজারের ফোনে সিঙ্ক হয়েছে!"
                            }
                        )
                    },
                    enabled = !isBusy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("admin_save_teach_notes_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = ObsidianDeep)
                ) {
                    Icon(Icons.Default.Save, contentDescription = null)
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(
                        when {
                            isEn -> "Save Memory for All Users"
                            isHi -> "सभी यूज़र्स के लिए मेमोरी सेव करें"
                            else -> "সব ইউজারের জন্য মেমোরি সেভ করুন"
                        },
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Structured Q&A Teaching Card
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            borderColors = listOf(EmeraldPulse, NeonCyan)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = when {
                        isEn -> "Teach Exact Question & Answer (${qaList.size}/40)"
                        isHi -> "सटीक प्रश्न-उत्तर सिखाएं (${qaList.size}/40)"
                        else -> "নতুন প্রশ্ন ও উত্তর শেখান (${qaList.size}/40)"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = when {
                        isEn -> "When any user asks this question (even offline), Brsti replies with your exact taught answer."
                        isHi -> "जब भी कोई यूज़र यह सवाल पूछेगा (ऑफ़लाइन में भी), बृष्टि यही सिखाया हुआ जवाब देगी।"
                        else -> "যেকোনো ইউজার এই প্রশ্ন করলে (অফলাইনেও!) বৃষ্টি ঠিক আপনার শেখানো উত্তরটিই বলবে।"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )

                OutlinedTextField(
                    value = newQuestion,
                    onValueChange = { newQuestion = it.take(180) },
                    label = {
                        Text(
                            when {
                                isEn -> "User Question (e.g., Who made you?)"
                                isHi -> "यूज़र का सवाल (जैसे: तुम्हें किसने बनाया?)"
                                else -> "ইউজারের প্রশ্ন (যেমন: তোমাকে কে বানিয়েছে?)"
                            }
                        )
                    },
                    singleLine = true,
                    colors = adminFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_teach_question_input")
                )

                OutlinedTextField(
                    value = newAnswer,
                    onValueChange = { newAnswer = it.take(420) },
                    label = {
                        Text(
                            when {
                                isEn -> "Brsti's Answer"
                                isHi -> "बृष्टि का जवाब"
                                else -> "বৃষ্টির উত্তর"
                            }
                        )
                    },
                    minLines = 2,
                    maxLines = 4,
                    colors = adminFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_teach_answer_input")
                )

                Button(
                    onClick = {
                        val q = newQuestion.trim()
                        val a = newAnswer.trim()
                        if (q.isNotBlank() && a.isNotBlank()) {
                            val updated = listOf(
                                TaughtQaEntry(
                                    id = UUID.randomUUID().toString().take(8),
                                    question = q,
                                    answer = a
                                )
                            ) + qaList
                            qaList = updated.take(40)
                            newQuestion = ""
                            newAnswer = ""
                            saveAllTaught(
                                updatedNotes = notesText,
                                updatedList = qaList,
                                toastMsg = when {
                                    isEn -> "Taught Q&A added & synced live!"
                                    isHi -> "नया प्रश्न-उत्तर जोड़कर सिंक कर दिया गया!"
                                    else -> "নতুন প্রশ্ন-উত্তর শেখানো ও সিঙ্ক করা হয়েছে!"
                                }
                            )
                        }
                    },
                    enabled = !isBusy && newQuestion.isNotBlank() && newAnswer.isNotBlank() && qaList.size < 40,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("admin_teach_add_qa_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPulse, contentColor = ObsidianDeep)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(
                        when {
                            isEn -> "Teach & Sync Now"
                            isHi -> "सिखाएं और सिंक करें"
                            else -> "শেখান ও লাইভ সিঙ্ক করুন"
                        },
                        fontWeight = FontWeight.Bold
                    )
                }

                qaList.forEach { entry ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = ObsidianSurfaceElevated,
                        border = BorderStroke(1.dp, ObsidianBorder)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    text = "Q: ${entry.question}",
                                    color = NeonCyan,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                                Text(
                                    text = "A: ${entry.answer}",
                                    color = TextPrimary,
                                    fontSize = 12.5.sp,
                                    lineHeight = 17.sp
                                )
                            }
                            IconButton(
                                onClick = {
                                    val updated = qaList.filterNot { it.id == entry.id }
                                    qaList = updated
                                    saveAllTaught(
                                        updatedNotes = notesText,
                                        updatedList = updated,
                                        toastMsg = when {
                                            isEn -> "Removed taught Q&A."
                                            isHi -> "सिखाया गया प्रश्न-उत्तर हटाया गया।"
                                            else -> "শেখানো প্রশ্ন-উত্তর মুছে ফেলা হয়েছে।"
                                        }
                                    )
                                },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete Q&A", tint = CrimsonAlert)
                            }
                        }
                    }
                }
            }
        }

        // Cute Gemini Live Neural Voice Verification Card
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            borderColors = listOf(SolarAmber, NeonCyan)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.VolumeUp, contentDescription = null, tint = SolarAmber)
                    Text(
                        text = when {
                            isEn -> "Test Gemini Live Cute Voice"
                            isHi -> "Gemini लाइव क्यूट वॉइस टेस्ट"
                            else -> "জেমিনি লাইভ কিউট ভয়েস টেস্ট"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }

                val sampleText = qaList.firstOrNull()?.answer?.take(120) ?: when (savedAppLang) {
                    "en" -> "Hello! I am Brsti Ai, speaking live with my sweet Gemini neural voice."
                    "hi" -> "हेलो! मैं बृष्टि एआई हूँ, और मैं अपनी प्यारी जेमिनी लाइव आवाज़ में बोल रही हूँ।"
                    else -> "হ্যালো! আমি বৃষ্টি এআই। এখন আমি আমার মিষ্টি জেমিনি লাইভ ভয়েসে তোমার সাথে কথা বলছি।"
                }

                OutlinedButton(
                    onClick = {
                        isTestingVoice = true
                        voiceDiagStatus = "Testing Gemini Live neural voice..."
                        scope.launch {
                            val key = savedUserKey.ifBlank { savedStudioKey }
                            val played = geminiTts.speakExpressive(
                                text = sampleText,
                                presetKey = savedVoicePreset,
                                languageCode = savedAppLang,
                                girlfriendMode = false,
                                userApiKey = key,
                                onStarted = {},
                                onFinished = { isTestingVoice = false }
                            )
                            voiceDiagStatus = if (played) {
                                val src = when (geminiTts.lastUsedProvider) {
                                    "rest" -> "Gemini REST Live Neural Voice"
                                    "ailogic" -> "Firebase AI Logic Gemini Live Voice"
                                    "cache" -> "Gemini Neural Cached Clip"
                                    else -> "Gemini Neural Voice"
                                }
                                "✓ Active: $src"
                            } else {
                                "✗ Fallback (${geminiTts.lastFailureReason.ifBlank { "check internet or API key" }})"
                            }
                            if (!played) isTestingVoice = false
                        }
                    },
                    enabled = !isTestingVoice,
                    border = BorderStroke(1.dp, SolarAmber),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("admin_test_gemini_voice_button")
                ) {
                    if (isTestingVoice) {
                        CircularProgressIndicator(
                            color = SolarAmber,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                    } else {
                        Icon(Icons.Default.VolumeUp, contentDescription = null, tint = SolarAmber)
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(
                            when {
                                isEn -> "Play Live Voice Test"
                                isHi -> "लाइव वॉइस टेस्ट सुनें"
                                else -> "লাইভ কিউট ভয়েস শুনে দেখুন"
                            },
                            color = SolarAmber,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                if (voiceDiagStatus.isNotBlank()) {
                    Text(
                        text = voiceDiagStatus,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (voiceDiagStatus.startsWith("✓")) EmeraldPulse else CrimsonAlert
                    )
                }
            }
        }
    }
}

@Composable
private fun adminFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = NeonCyan,
    unfocusedBorderColor = ObsidianBorder,
    focusedTextColor = TextPrimary,
    unfocusedTextColor = TextPrimary
)
