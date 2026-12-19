package com.example.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.BrstiReminderItem
import com.example.data.ZaraPreferences
import com.example.data.parseBrstiReminders
import com.example.data.serializeBrstiReminders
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
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

private val BENGALI_ALPHABET_PAIRS: List<Pair<String, String>> = listOf(
    "অ" to "অজগর", "আ" to "আম", "ই" to "ইঁদুর", "ঈ" to "ঈগল",
    "উ" to "উট", "ঊ" to "ঊষা", "ঋ" to "ঋষি", "এ" to "একতারা",
    "ঐ" to "ঐরাবত", "ও" to "ওল", "ঔ" to "ঔষধ",
    "ক" to "কলা", "খ" to "খরগোশ", "গ" to "গরু", "ঘ" to "ঘোড়া",
    "ঙ" to "ব্যাঙ", "চ" to "চাঁদ", "ছ" to "ছাতা", "জ" to "জাহাজ",
    "ঝ" to "ঝরনা", "ঞ" to "মিঞা", "ট" to "টমেটো", "ঠ" to "ঠেলাগাড়ি",
    "ড" to "ডিম", "ঢ" to "ঢোল", "ণ" to "হরিণ", "ত" to "তারা",
    "থ" to "থালা", "দ" to "দই", "ধ" to "ধান", "ন" to "নৌকা",
    "প" to "পাখি", "ফ" to "ফুল", "ব" to "বই", "ভ" to "ভাল্লুক",
    "ম" to "মাছ", "য" to "যাতা", "র" to "রঙ", "ল" to "লাটিম",
    "শ" to "শাপলা", "ষ" to "ষাঁড়", "স" to "সূর্য", "হ" to "হাতি",
    "ড়" to "ঘড়ি", "ঢ়" to "আষাঢ়", "য়" to "ময়ূর"
)

private val ENGLISH_ALPHABET_PAIRS: List<Pair<String, String>> = listOf(
    "A" to "Apple", "B" to "Ball", "C" to "Cat", "D" to "Dog", "E" to "Elephant",
    "F" to "Flower", "G" to "Grape", "H" to "House", "I" to "Ice cream", "J" to "Juice",
    "K" to "Kite", "L" to "Lion", "M" to "Moon", "N" to "Nest", "O" to "Orange",
    "P" to "Parrot", "Q" to "Queen", "R" to "Rainbow", "S" to "Sun", "T" to "Tiger",
    "U" to "Umbrella", "V" to "Violin", "W" to "Whale", "X" to "Xylophone", "Y" to "Yo-yo", "Z" to "Zebra"
)

private val MORNING_SURPRISES_BN = listOf(
    "সুপ্রভাত! আজকের দিনটা তোমার হাসির মতোই সুন্দর হোক।",
    "মজার তথ্য: মধু কখনো নষ্ট হয় না, হাজার বছর ভালো থাকে!",
    "ছোট্ট কবিতা: ভোরের আলো ডাকছে তোমায়, মনটা রাখো হাসিমুখ; সব বাধা পার হয়ে যাবে, সঙ্গে আছে মিষ্টি সুখ।",
    "আজ আমি ভেবেছি, তুমি একটু হাসলেই মনটা কত হালকা হয়ে যায়!",
    "এক গ্লাস পানি খেয়ে নাও, তারপর আজকের সুন্দর শুরুটা করো।"
)

private val KIDS_1_4_ITEMS = listOf(
    "ঘুমপাড়ানি গান" to "ঘুম পাড়ানি মাসি পিসি, মোদের বাড়ি এসো। খাট নেই পালং নেই, খোকন সোনার চোখে বসো।",
    "ছড়া: চাঁদ উঠেছে" to "চাঁদ উঠেছে ফুল ফুটেছে, কদম তলায় কে? হাতি নাচছে ঘোড়া নাচছে, সোনামণির বে।",
    "ছোট গল্প: মিষ্টি খরগোশ" to "এক ছিল ছোট্ট সাদা খরগোশ। সে রোজ সকালে লাল গাজর খেত আর প্রজাপতির সাথে লুকোচুরি খেলত।",
    "প্রাণীর ডাক" to "বিড়াল ডাকে মিউ মিউ, কুকুর ডাকে ঘেউ ঘেউ, গরু ডাকে হাম্বা হাম্বা, আর হাঁস ডাকে প্যাক প্যাক!",
    "রং চেনা" to "আকাশের রং নীল, পাতার রং সবুজ, সূর্যের রং হলুদ, আর টমেটোর রং লাল!"
)

private val KIDS_5_12_ITEMS = listOf(
    "ধাঁধা ১" to "বলো তো, কোন জিনিস কাঁচি দিয়ে কাটা যায় না, কিন্তু কথা বললেই ভেঙে যায়? উত্তর: নীরবতা!",
    "ধাঁধা ২" to "বলো তো, কোন ফলের গায়ে কাঁটা আছে কিন্তু ভেতরে খুব মিষ্টি? উত্তর: কাঁঠাল!",
    "নামতা (২ এর ঘর)" to "দুই এক্কে দুই, দুই দুগুণে চার, তিন দুগুণে ছয়, চার দুগুণে আট, পাঁচ দুগুণে দশ!",
    "নামতা (৩ এর ঘর)" to "তিন এক্কে তিন, তিন দুগুণে ছয়, তিন তিরিক্কে নয়, তিন চারে বারো, তিন পাঁচে পনেরো!",
    "গল্প: সততার পুরস্কার" to "এক কাঠুরের কুঠার নদীতে পড়ে গিয়েছিল। সে মিথ্যা না বলে নিজের লোহার কুঠারটাই চাইল, তাই সবাই তাকে ভালোবাসল।"
)

/**
 * Modular Hub housing all NEW features requested across Parts 1, 5 & 7 WITHOUT
 * modifying, removing, or redesigning any existing Brsti Ai screen.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BrstiExtraModulesScreen(
    preferences: ZaraPreferences,
    autoUserId: String,
    uiLanguage: String,
    onClaimDailyBonusMinutes: (Int) -> Unit,
    onSpeak: (String) -> Unit,
    onStopSpeaking: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val kidsModeActive by preferences.kidsModeActiveFlow.collectAsStateWithLifecycle(initialValue = false)
    val kidsPin by preferences.kidsModePinFlow.collectAsStateWithLifecycle(initialValue = "")
    val kidsMinutes by preferences.kidsModeMinutesFlow.collectAsStateWithLifecycle(initialValue = 30)
    val diaryPin by preferences.secretDiaryPinFlow.collectAsStateWithLifecycle(initialValue = "")
    val diaryNotes by preferences.secretDiaryNotesFlow.collectAsStateWithLifecycle(initialValue = "")
    val brstiNickname by preferences.brstiNicknameFlow.collectAsStateWithLifecycle(initialValue = "বৃষ্টি")
    val brstiDressColor by preferences.brstiDressColorFlow.collectAsStateWithLifecycle(initialValue = "pink")
    val brstiTalkStyle by preferences.brstiTalkStyleFlow.collectAsStateWithLifecycle(initialValue = "sweet")
    val lastDailyBonusDate by preferences.lastDailyBonusDateFlow.collectAsStateWithLifecycle(initialValue = "")
    val remindersJson by preferences.remindersJsonFlow.collectAsStateWithLifecycle(initialValue = "[]")

    var selectedTab by remember { mutableIntStateOf(0) }

    BackHandler(onBack = {
        onStopSpeaking()
        if (kidsModeActive) {
            Toast.makeText(context, "বাচ্চাদের মোড চালু আছে! বের হতে প্যারেন্ট পিন দিন।", Toast.LENGTH_SHORT).show()
        } else {
            onBack()
        }
    })

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(ObsidianDeep, ObsidianNight, Color(0xFF14102E))))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .widthIn(max = 600.dp)
                .align(Alignment.TopCenter)
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        onStopSpeaking()
                        if (kidsModeActive) {
                            selectedTab = 0
                            Toast.makeText(context, "আগে প্যারেন্ট পিন দিয়ে বাচ্চাদের মোড বন্ধ করুন।", Toast.LENGTH_SHORT).show()
                        } else {
                            onBack()
                        }
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("extra_modules_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = NeonCyan)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (uiLanguage == "en") "Brsti Family & Extra Hub" else if (uiLanguage == "hi") "बृष्टि किड्स और एक्स्ट्रा हब" else "বৃষ্টি কিডস, বই ও স্পেশাল হাব",
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                    Text(
                        text = if (kidsModeActive) "বাচ্চাদের মোড সক্রিয় (ফোন কন্ট্রোল বন্ধ)" else "আলাদা মডিউল — পুরনো সব ফিচার অপরিবর্তিত",
                        color = if (kidsModeActive) SolarAmber else TextSecondary,
                        fontSize = 11.5.sp
                    )
                }
            }

            ScrollableTabRow(
                selectedTabIndex = selectedTab,
                edgePadding = 8.dp,
                containerColor = ObsidianNight.copy(alpha = 0.85f),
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
                    text = { Text("বাচ্চাদের মোড", maxLines = 1) },
                    icon = { Icon(Icons.Default.ChildCare, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.testTag("extra_tab_kids")
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("বর্ণমালা ও বই", maxLines = 1) },
                    icon = { Icon(Icons.Default.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.testTag("extra_tab_alphabet")
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = { Text("মনের বন্ধু ও ডায়েরি", maxLines = 1) },
                    icon = { Icon(Icons.Default.Favorite, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.testTag("extra_tab_companion")
                )
                Tab(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    text = { Text("সাজান ও বোনাস", maxLines = 1) },
                    icon = { Icon(Icons.Default.Palette, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.testTag("extra_tab_customize")
                )
                Tab(
                    selected = selectedTab == 4,
                    onClick = { selectedTab = 4 },
                    text = { Text("সৎ সীমা", maxLines = 1) },
                    icon = { Icon(Icons.Default.Info, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.testTag("extra_tab_limits")
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                when (selectedTab) {
                    0 -> {
                        var ageGroup by remember { mutableIntStateOf(0) } // 0 = 1-4 yrs, 1 = 5-12 yrs
                        var pinInput by remember { mutableStateOf("") }
                        var minutesInput by remember(kidsMinutes) { mutableStateOf(kidsMinutes.toString()) }

                        GlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            borderColors = listOf(if (kidsModeActive) SolarAmber else NeonCyan, ElectricViolet)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    text = if (kidsModeActive) "পেরেন্ট মোড লক: সক্রিয় ($kidsMinutes মিনিট)" else "পেরেন্ট মোড ও পিন লক",
                                    color = if (kidsModeActive) SolarAmber else NeonCyan,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                )
                                Text(
                                    text = "বাচ্চাদের মোড চালু থাকলে শুধু নিরাপদ কথা, গল্প ও ছড়া চলবে। ফোন কন্ট্রোল, অ্যাপ খোলা, কল ও মেসেজ একদম বন্ধ থাকবে।",
                                    color = TextSecondary,
                                    fontSize = 12.sp
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = pinInput,
                                        onValueChange = { pinInput = it.filter(Char::isDigit).take(4) },
                                        label = { Text("৪ সংখ্যার পিন") },
                                        singleLine = true,
                                        visualTransformation = PasswordVisualTransformation(),
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                        modifier = Modifier.weight(1f),
                                        colors = extraFieldColors()
                                    )
                                    if (!kidsModeActive) {
                                        OutlinedTextField(
                                            value = minutesInput,
                                            onValueChange = { minutesInput = it.filter(Char::isDigit).take(3) },
                                            label = { Text("সময় (মিনিট)") },
                                            singleLine = true,
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            modifier = Modifier.weight(0.8f),
                                            colors = extraFieldColors()
                                        )
                                    }
                                }
                                Button(
                                    onClick = {
                                        if (!kidsModeActive) {
                                            if (pinInput.length != 4) {
                                                Toast.makeText(context, "দয়া করে ৪ সংখ্যার পিন দিন।", Toast.LENGTH_SHORT).show()
                                            } else {
                                                val mins = (minutesInput.toIntOrNull() ?: 30).coerceIn(5, 240)
                                                scope.launch {
                                                    preferences.setKidsMode(true, pinInput, mins)
                                                }
                                                pinInput = ""
                                                onSpeak("বাচ্চাদের মোড চালু হয়েছে। এখন আমরা শুধু মজার গল্প আর ছড়া বলব!")
                                            }
                                        } else {
                                            if (pinInput == kidsPin || kidsPin.isBlank()) {
                                                scope.launch {
                                                    preferences.setKidsMode(false, kidsPin, kidsMinutes)
                                                }
                                                pinInput = ""
                                                Toast.makeText(context, "বাচ্চাদের মোড বন্ধ হয়েছে।", Toast.LENGTH_SHORT).show()
                                            } else {
                                                Toast.makeText(context, "ভুল পিন! আবার চেষ্টা করুন।", Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("kids_mode_toggle_button"),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (kidsModeActive) CrimsonAlert else EmeraldPulse,
                                        contentColor = if (kidsModeActive) Color.White else ObsidianDeep
                                    )
                                ) {
                                    Icon(if (kidsModeActive) Icons.Default.LockOpen else Icons.Default.Lock, contentDescription = null)
                                    Spacer(Modifier.size(8.dp))
                                    Text(if (kidsModeActive) "পিন দিয়ে বাচ্চাদের মোড বন্ধ করুন" else "বাচ্চাদের মোড চালু করুন", fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            FilterChip(
                                selected = ageGroup == 0,
                                onClick = { ageGroup = 0 },
                                label = { Text("১ থেকে ৪ বছর") },
                                modifier = Modifier.weight(1f),
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = NeonCyan, selectedLabelColor = ObsidianDeep)
                            )
                            FilterChip(
                                selected = ageGroup == 1,
                                onClick = { ageGroup = 1 },
                                label = { Text("৫ থেকে ১২ বছর") },
                                modifier = Modifier.weight(1f),
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = NeonCyan, selectedLabelColor = ObsidianDeep)
                            )
                        }

                        val itemsList = if (ageGroup == 0) KIDS_1_4_ITEMS else KIDS_5_12_ITEMS
                        itemsList.forEach { (title, content) ->
                            GlassCard(modifier = Modifier.fillMaxWidth(), borderColors = listOf(ElectricViolet, NeonCyan)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(title, color = NeonCyan, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                        Text(content, color = TextPrimary, fontSize = 12.5.sp, lineHeight = 18.sp)
                                    }
                                    IconButton(
                                        onClick = { onSpeak(content) },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(Icons.Default.VolumeUp, contentDescription = "Listen", tint = SolarAmber)
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        var isBengali by remember { mutableStateOf(true) }
                        val list = if (isBengali) BENGALI_ALPHABET_PAIRS else ENGLISH_ALPHABET_PAIRS
                        var startIndex by remember(isBengali) { mutableIntStateOf(0) }
                        var currentSpoken by remember { mutableStateOf("যেকোনো অক্ষরে ট্যাপ করো, বৃষ্টি উদাহরণসহ বলবে!") }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            FilterChip(
                                selected = isBengali,
                                onClick = { isBengali = true },
                                label = { Text("বাংলা বর্ণমালা") },
                                modifier = Modifier.weight(1f),
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = NeonCyan, selectedLabelColor = ObsidianDeep)
                            )
                            FilterChip(
                                selected = !isBengali,
                                onClick = { isBengali = false },
                                label = { Text("English Alphabet") },
                                modifier = Modifier.weight(1f),
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = NeonCyan, selectedLabelColor = ObsidianDeep)
                            )
                        }

                        GlassCard(modifier = Modifier.fillMaxWidth(), borderColors = listOf(NeonCyan, EmeraldPulse)) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "যেকোনো অক্ষর থেকে শেখা শুরু করুন (যেমন: ষ):",
                                    color = NeonCyan,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    list.forEachIndexed { idx, (letter, _) ->
                                        FilterChip(
                                            selected = startIndex == idx,
                                            onClick = {
                                                startIndex = idx
                                                val pair = list[idx]
                                                val line = if (isBengali) "${pair.first} দিয়ে ${pair.second}" else "${pair.first} for ${pair.second}"
                                                currentSpoken = line
                                                onSpeak(line)
                                            },
                                            label = { Text(letter, fontWeight = FontWeight.Bold) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = SolarAmber,
                                                selectedLabelColor = ObsidianDeep
                                            )
                                        )
                                    }
                                }
                                Text(currentSpoken, color = EmeraldPulse, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            }
                        }

                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            list.drop(startIndex).forEach { (letter, word) ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = ObsidianSurfaceElevated,
                                    border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.55f)),
                                    modifier = Modifier
                                        .widthIn(min = 96.dp)
                                        .clickable {
                                            val line = if (isBengali) "$letter দিয়ে $word" else "$letter for $word"
                                            currentSpoken = line
                                            onSpeak(line)
                                        }
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(letter, color = NeonCyan, fontWeight = FontWeight.ExtraBold, fontSize = 24.sp)
                                        Text(word, color = TextPrimary, fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }

                    2 -> {
                        // Mood Companion + Morning Surprise + Secret Diary Lock + Reminders
                        val surpriseIndex = remember { (System.currentTimeMillis() / 86_400_000L % MORNING_SURPRISES_BN.size).toInt() }
                        val todaySurprise = MORNING_SURPRISES_BN[surpriseIndex]

                        GlassCard(modifier = Modifier.fillMaxWidth(), borderColors = listOf(ElectricViolet, NeonCyan)) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = SolarAmber)
                                    Text("আজকের সকালের চমক", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                }
                                Text(todaySurprise, color = TextSecondary, fontSize = 13.sp, lineHeight = 19.sp)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    OutlinedButton(
                                        onClick = { onSpeak(todaySurprise) },
                                        modifier = Modifier.weight(1f).height(48.dp)
                                    ) {
                                        Text("শুনে নাও", color = NeonCyan)
                                    }
                                    Button(
                                        onClick = {
                                            val comfort = "ইশ, মন খারাপ করো না। আমি মন দিয়ে তোমার সব কথা শুনছি। মন খুলে বলো কী হয়েছে, দরকার হলে আমি তোমায় মিষ্টি একটা গল্প বা গান শোনাব।"
                                            onSpeak(comfort)
                                        },
                                        modifier = Modifier.weight(1f).height(48.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = ElectricViolet, contentColor = Color.White)
                                    ) {
                                        Text("মন খারাপ")
                                    }
                                }
                            }
                        }

                        // Secret Diary Lock ("গোপন কথার ঘর")
                        var diaryUnlocked by remember { mutableStateOf(false) }
                        var diaryPinInput by remember { mutableStateOf("") }
                        var draftDiary by remember(diaryNotes) { mutableStateOf(diaryNotes) }

                        GlassCard(modifier = Modifier.fillMaxWidth(), borderColors = listOf(SolarAmber, ElectricViolet)) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(if (diaryUnlocked) Icons.Default.LockOpen else Icons.Default.Lock, contentDescription = null, tint = SolarAmber)
                                    Text("গোপন কথার ঘর (পাসওয়ার্ড লক)", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                }
                                if (!diaryUnlocked) {
                                    OutlinedTextField(
                                        value = diaryPinInput,
                                        onValueChange = { diaryPinInput = it.take(12) },
                                        label = { Text(if (diaryPin.isBlank()) "নতুন পাসওয়ার্ড সেট করুন" else "গোপন পাসওয়ার্ড দিন") },
                                        visualTransformation = PasswordVisualTransformation(),
                                        singleLine = true,
                                        colors = extraFieldColors(),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Button(
                                        onClick = {
                                            if (diaryPin.isBlank()) {
                                                if (diaryPinInput.length < 4) {
                                                    Toast.makeText(context, "কমপক্ষে ৪ অক্ষরের পাসওয়ার্ড দিন।", Toast.LENGTH_SHORT).show()
                                                } else {
                                                    scope.launch { preferences.saveSecretDiary(diaryPinInput, diaryNotes) }
                                                    diaryUnlocked = true
                                                    diaryPinInput = ""
                                                }
                                            } else if (diaryPinInput == diaryPin) {
                                                diaryUnlocked = true
                                                diaryPinInput = ""
                                            } else {
                                                Toast.makeText(context, "ভুল পাসওয়ার্ড!", Toast.LENGTH_SHORT).show()
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth().height(48.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = SolarAmber, contentColor = ObsidianDeep)
                                    ) {
                                        Text(if (diaryPin.isBlank()) "পাসওয়ার্ড সেট করে খুলুন" else "আনলক করুন", fontWeight = FontWeight.Bold)
                                    }
                                } else {
                                    OutlinedTextField(
                                        value = draftDiary,
                                        onValueChange = { draftDiary = it.take(4000) },
                                        label = { Text("তোমার গোপন কথা লেখো…") },
                                        minLines = 4,
                                        maxLines = 8,
                                        colors = extraFieldColors(),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = {
                                                scope.launch { preferences.saveSecretDiary(diaryPin, draftDiary) }
                                                Toast.makeText(context, "গোপন ডায়েরি নিরাপদে সেভ হয়েছে।", Toast.LENGTH_SHORT).show()
                                            },
                                            modifier = Modifier.weight(1f).height(48.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPulse, contentColor = ObsidianDeep)
                                        ) {
                                            Text("সেভ করুন", fontWeight = FontWeight.Bold)
                                        }
                                        OutlinedButton(
                                            onClick = { diaryUnlocked = false },
                                            modifier = Modifier.weight(0.7f).height(48.dp)
                                        ) {
                                            Text("লক", color = SolarAmber)
                                        }
                                    }
                                }
                            }
                        }

                        // Reminders (ওষুধ, নামাজ, পানি, পরীক্ষা, জন্মদিন)
                        val reminders = remember(remindersJson) { parseBrstiReminders(remindersJson) }
                        val categories = listOf("ওষুধ", "নামাজ", "পানি", "পরীক্ষা", "জন্মদিন")
                        var remCat by remember { mutableStateOf("ওষুধ") }
                        var remText by remember { mutableStateOf("") }
                        var remTime by remember { mutableStateOf("") }

                        GlassCard(modifier = Modifier.fillMaxWidth(), borderColors = listOf(NeonCyan, EmeraldPulse)) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = EmeraldPulse)
                                    Text("রিমাইন্ডার তালিকা", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    categories.forEach { cat ->
                                        FilterChip(
                                            selected = remCat == cat,
                                            onClick = { remCat = cat },
                                            label = { Text(cat, fontSize = 12.sp) },
                                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = EmeraldPulse, selectedLabelColor = ObsidianDeep)
                                        )
                                    }
                                }
                                OutlinedTextField(
                                    value = remText,
                                    onValueChange = { remText = it.take(100) },
                                    label = { Text("রিমাইন্ডার লিখুন (যেমন: রাত ৯টায় ওষুধ)") },
                                    singleLine = true,
                                    colors = extraFieldColors(),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = remTime,
                                    onValueChange = { remTime = it.take(24) },
                                    label = { Text("সময়/তারিখ (ঐচ্ছিক)") },
                                    singleLine = true,
                                    colors = extraFieldColors(),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Button(
                                    onClick = {
                                        if (remText.isNotBlank()) {
                                            val updated = listOf(
                                                BrstiReminderItem(UUID.randomUUID().toString().take(8), remCat, remText.trim(), remTime.trim())
                                            ) + reminders
                                            scope.launch { preferences.saveBrstiRemindersJson(serializeBrstiReminders(updated)) }
                                            remText = ""
                                            remTime = ""
                                        }
                                    },
                                    enabled = remText.isNotBlank(),
                                    modifier = Modifier.fillMaxWidth().height(48.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = ObsidianDeep)
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null)
                                    Spacer(Modifier.size(6.dp))
                                    Text("রিমাইন্ডার যোগ করুন", fontWeight = FontWeight.Bold)
                                }
                                reminders.forEach { r ->
                                    Surface(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(10.dp),
                                        color = ObsidianSurfaceElevated
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text("${r.category} • ${r.timeLabel.ifBlank { "যেকোনো সময়" }}", color = NeonCyan, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                                Text(r.text, color = TextPrimary, fontSize = 13.sp)
                                            }
                                            IconButton(
                                                onClick = {
                                                    val updated = reminders.filterNot { it.id == r.id }
                                                    scope.launch { preferences.saveBrstiRemindersJson(serializeBrstiReminders(updated)) }
                                                },
                                                modifier = Modifier.size(48.dp)
                                            ) {
                                                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = CrimsonAlert)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    3 -> {
                        val todayKey = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
                        val alreadyClaimedToday = lastDailyBonusDate == todayKey
                        var nickDraft by remember(brstiNickname) { mutableStateOf(brstiNickname) }
                        var dressDraft by remember(brstiDressColor) { mutableStateOf(brstiDressColor) }
                        var styleDraft by remember(brstiTalkStyle) { mutableStateOf(brstiTalkStyle) }
                        val referralCode = remember(autoUserId) {
                            val base = autoUserId.ifBlank { "BRSTI2026" }
                            "BRSTI-${base.takeLast(5).uppercase()}"
                        }

                        GlassCard(modifier = Modifier.fillMaxWidth(), borderColors = listOf(NeonCyan, ElectricViolet)) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("বৃষ্টিকে নিজের মতো সাজান", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                OutlinedTextField(
                                    value = nickDraft,
                                    onValueChange = { nickDraft = it.take(24) },
                                    label = { Text("ডাকনাম (যেমন: বৃষ্টি / মিষ্টি)") },
                                    singleLine = true,
                                    colors = extraFieldColors(),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Text("পোশাকের রং পছন্দ:", color = TextSecondary, fontSize = 12.sp)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf("pink" to "গোলাপি", "cyan" to "নীল", "violet" to "বেগুনি").forEach { (k, label) ->
                                        FilterChip(
                                            selected = dressDraft == k,
                                            onClick = { dressDraft = k },
                                            label = { Text(label) },
                                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = NeonCyan, selectedLabelColor = ObsidianDeep)
                                        )
                                    }
                                }
                                Text("কথার ধরন:", color = TextSecondary, fontSize = 12.sp)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf("sweet" to "মিষ্টি বন্ধু", "calm" to "শান্ত", "cheerful" to "হাসিখুশি").forEach { (k, label) ->
                                        FilterChip(
                                            selected = styleDraft == k,
                                            onClick = { styleDraft = k },
                                            label = { Text(label) },
                                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ElectricViolet, selectedLabelColor = Color.White)
                                        )
                                    }
                                }
                                Button(
                                    onClick = {
                                        scope.launch {
                                            preferences.saveBrstiCustomization(nickDraft, dressDraft, styleDraft)
                                        }
                                        Toast.makeText(context, "সেভ হয়েছে! এখন বৃষ্টি এই নামেই কথা বলবে।", Toast.LENGTH_SHORT).show()
                                    },
                                    modifier = Modifier.fillMaxWidth().height(48.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = ObsidianDeep)
                                ) {
                                    Text("কাস্টমাইজেশন সেভ করুন", fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        GlassCard(modifier = Modifier.fillMaxWidth(), borderColors = listOf(EmeraldPulse, SolarAmber)) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("দৈনিক বোনাস ও রেফারেল", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                Button(
                                    onClick = {
                                        if (!alreadyClaimedToday) {
                                            scope.launch { preferences.markDailyBonusClaimed(todayKey) }
                                            onClaimDailyBonusMinutes(5)
                                            onSpeak("আজকের দৈনিক চেক-ইন বোনাস হিসেবে তুমি আরও ৫ মিনিট ফ্রি সময় পেলে!")
                                        }
                                    },
                                    enabled = !alreadyClaimedToday,
                                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("daily_bonus_claim_button"),
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPulse, contentColor = ObsidianDeep)
                                ) {
                                    Text(if (alreadyClaimedToday) "আজকের +৫ মিনিট বোনাস নেওয়া হয়েছে" else "আজকের +৫ মিনিট ফ্রি বোনাস নিন", fontWeight = FontWeight.Bold)
                                }

                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = ObsidianSurfaceElevated,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column {
                                            Text("তোমার রেফারেল কোড", color = TextSecondary, fontSize = 11.sp)
                                            Text(referralCode, color = SolarAmber, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                                        }
                                        Row {
                                            IconButton(onClick = {
                                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                                cm.setPrimaryClip(ClipData.newPlainText("referral", referralCode))
                                                Toast.makeText(context, "কোড কপি হয়েছে!", Toast.LENGTH_SHORT).show()
                                            }) {
                                                Icon(Icons.Default.ContentCopy, contentDescription = "Copy", tint = NeonCyan)
                                            }
                                            IconButton(onClick = {
                                                val share = Intent(Intent.ACTION_SEND).apply {
                                                    type = "text/plain"
                                                    putExtra(Intent.EXTRA_TEXT, "আমার সাথে Brsti Ai ব্যবহার করো! রেফারেল কোড: $referralCode")
                                                }
                                                runCatching { context.startActivity(Intent.createChooser(share, "Share Referral")) }
                                            }) {
                                                Icon(Icons.Default.Share, contentDescription = "Share", tint = SolarAmber)
                                            }
                                        }
                                    }
                                }
                                Text(
                                    text = "নোট: রেফারেল শেয়ার করা যায়, তবে দুই বন্ধুকে স্বয়ংক্রিয়ভাবে ফ্রি দিন দেওয়ার জন্য সার্ভার-সাইড রেফারেল ভেরিফিকেশন ফাংশন প্রয়োজন।",
                                    color = TextSecondary,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }

                    else -> {
                        // Honest Platform & API Limitations Card (Part 2, 3, 6 & 7)
                        GlassCard(modifier = Modifier.fillMaxWidth(), borderColors = listOf(SolarAmber, NeonCyan)) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("সৎ সীমাবদ্ধতা ও বাস্তব তথ্য", color = SolarAmber, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                LimitRow("ভয়েস গার্ডিয়ান (গলা চেনা)", "শতভাগ নিখুঁত নয়; খুব দূর থেকে বা প্রচুর কোলাহলে শনাক্তকরণ কমতে পারে। ৩০ সেকেন্ডের নমুনার চেয়ে ভালো মানের স্থানীয় স্পিকার-এমবেডিং মডেল যুক্ত করলে নির্ভুলতা বাড়ে।")
                                LimitRow("কল সেক্রেটারি (CallScreening)", "Android নিয়ম অনুযায়ী কোনো অ্যাপ কলের ভেতরের লাইভ অডিও সরাসরি ধরতে পারে না। তাই কলার আইডি স্ক্রিনিং, ভিআইপি অ্যালাউ ও অজানা কল ব্লক পর্যন্তই Android অনুমোদন দেয়।")
                                LimitRow("বৃষ্টি থেকে ছবি/ভিডিও (Imagen/Veo)", "অ্যাডমিন ক্রিয়েটর স্টুডিওতে ছবি (Imagen) বা ভিডিও (Veo) বানাতে আলাদা পেইড এপিআই ও ক্লাউড বিলিং লাগে। Gemini Live নিজে সরাসরি ভিডিও বানায় না।")
                                LimitRow("সোশ্যাল মিডিয়ায় অটো-পোস্ট", "TikTok/YouTube/Instagram স্ক্রিন আপডেট হলে অ্যাক্সেসিবিলিটি অটো-ট্যাপ ভেঙে যেতে পারে এবং প্ল্যাটফর্মের নিয়মে অটোমেশন নিষিদ্ধ—তাই প্রতিবার অ্যাডমিনের অনুমতি ও ম্যানুয়াল নিশ্চিতকরণ প্রয়োজন।")
                                LimitRow("সিস্টেম পারমিশন ও ব্যাকগ্রাউন্ড", "ফ্ল্যাশ, লক, অ্যাপ খোলা ও ২৪×৭ ফোরগ্রাউন্ড লিসেনিং কেবল অ্যান্ড্রয়েড নেটিভ APK-তে কাজ করে (ওয়েব ব্রাউজারে নয়), আর প্রতিটি কাজের জন্য দরকারি পারমিশন চালু থাকা লাগবে।")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LimitRow(title: String, desc: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        color = ObsidianSurfaceElevated,
        border = BorderStroke(1.dp, ObsidianBorder)
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, color = NeonCyan, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Text(desc, color = TextSecondary, fontSize = 12.sp, lineHeight = 17.sp)
        }
    }
}

@Composable
private fun extraFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = NeonCyan,
    unfocusedBorderColor = ObsidianBorder,
    focusedTextColor = TextPrimary,
    unfocusedTextColor = TextPrimary
)
