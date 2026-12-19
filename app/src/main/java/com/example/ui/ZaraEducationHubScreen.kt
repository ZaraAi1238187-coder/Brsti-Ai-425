package com.example.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.ChildCare
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.TextDecrease
import androidx.compose.material.icons.rounded.TextIncrease
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ZaraAiEngine
import com.example.data.ZaraPreferences
import com.example.ui.theme.EmeraldPulse
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianDeep
import com.example.ui.theme.PlusJakartaSansFontFamily
import com.example.ui.theme.SolarAmber
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.content
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.absoluteValue
import kotlin.random.Random

private data class AlphabetCardItem(
    val symbol: String,
    val word: String,
    val speakLine: String,
    val badgeColor: Color
)

private data class DigitalBookEntry(
    val id: String,
    val title: String,
    val subtitle: String,
    val languageTag: String,
    val coverColors: List<Color>,
    val pages: List<String>,
    val category: String = "study" // "story", "poem", "english", "study"
)

private data class MathPracticeQuestion(
    val prompt: String,
    val options: List<String>,
    val correctOption: String,
    val explanation: String
)

private val BANGLA_SWARABARNA = listOf(
    AlphabetCardItem("অ", "অজগর", "অ-তে অজগর, অজগরটি আসছে তেড়ে।", Color(0xFFEC4899)),
    AlphabetCardItem("আ", "আম", "আ-তে আম, মিষ্টি পাকা আম খাই।", Color(0xFFF59E0B)),
    AlphabetCardItem("ই", "ইঁদুর", "ই-তে ইঁদুর, ছোট্ট ইঁদুর ছানা।", Color(0xFF06B6D4)),
    AlphabetCardItem("ঈ", "ঈগল", "ঈ-তে ঈগল, আকাশে ওড়ে ঈগল পাখি।", Color(0xFF8B5CF6)),
    AlphabetCardItem("উ", "উট", "উ-তে উট, উট চলে মরুভূমিতে।", Color(0xFF10B981)),
    AlphabetCardItem("ঊ", "ঊষা", "ঊ-তে ঊষা, ভোরের আলো ঊষা।", Color(0xFFF97316)),
    AlphabetCardItem("ঋ", "ঋষি", "ঋ-তে ঋষি, শান্ত মনে ঋষি।", Color(0xFF6366F1)),
    AlphabetCardItem("এ", "একতারা", "এ-তে একতারা, মিষ্টি সুরের একতারা।", Color(0xFFE11D48)),
    AlphabetCardItem("ঐ", "ঐরাবত", "ঐ-তে ঐরাবত, বড় হাতি ঐরাবত।", Color(0xFF14B8A6)),
    AlphabetCardItem("ও", "ওল", "ও-তে ওল, মাটির নিচে ওল।", Color(0xFF3B82F6)),
    AlphabetCardItem("ঔ", "ঔষধ", "ঔ-তে ঔষধ, সুস্থ থাকতে ঔষধ।", Color(0xFFA855F7))
)

private val ENGLISH_ALPHABET = listOf(
    "A" to "Apple", "B" to "Ball", "C" to "Cat", "D" to "Dog", "E" to "Elephant",
    "F" to "Fish", "G" to "Grapes", "H" to "House", "I" to "Ice Cream", "J" to "Juice",
    "K" to "Kite", "L" to "Lion", "M" to "Moon", "N" to "Nest", "O" to "Orange",
    "P" to "Parrot", "Q" to "Queen", "R" to "Rainbow", "S" to "Sun", "T" to "Tiger",
    "U" to "Umbrella", "V" to "Violin", "W" to "Whale", "X" to "Xylophone", "Y" to "Yacht", "Z" to "Zebra"
).mapIndexed { index, (letter, word) ->
    val colors = listOf(
        Color(0xFFEC4899), Color(0xFF06B6D4), Color(0xFF8B5CF6),
        Color(0xFF10B981), Color(0xFFF59E0B), Color(0xFF3B82F6)
    )
    AlphabetCardItem(
        symbol = letter,
        word = word,
        speakLine = "$letter for $word. Repeat with me: $letter, $word!",
        badgeColor = colors[index % colors.size]
    )
}

private val DIGITAL_LIBRARY_BOOKS = listOf(
    DigitalBookEntry(
        id = "bn_sky_stars",
        title = "আকাশের তারা ও সূর্যের গল্প",
        subtitle = "Brsti Original · Bangla Science Story",
        languageTag = "বাংলা",
        coverColors = listOf(Color(0xFF1E1B4B), Color(0xFF7C3AED)),
        category = "story",
        pages = listOf(
            "অধ্যায় ১: ভোরের সূর্য। প্রতিদিন সকালে পূর্ব আকাশে মিষ্টি সোনালি সূর্য ওঠে। সূর্যের আলোয় গাছপালা খাবার তৈরি করে এবং পৃথিবী উজ্জ্বল হয়ে ওঠে। সূর্য আসলে আমাদের সবচেয়ে কাছের একটি বিশাল নক্ষত্র।",
            "অধ্যায় ২: রাতের চাঁদ ও তারা। সূর্য ডুবে গেলে নীল আকাশ কালো হয়ে যায় এবং হাজার হাজার তারা ঝিকমিক করে। চাঁদের নিজস্ব আলো নেই, সে সূর্যের আলো প্রতিফলিত করে আমাদের মিষ্টি জ্যোৎস্না দেয়।",
            "অধ্যায় ৩: আমাদের পৃথিবী। পৃথিবী সূর্যের চারপাশে অবিরাম ঘুরছে। একবার পুরো ঘুরে আসতে পৃথিবীর সময় লাগে ৩৬৫ দিন বা এক বছর। আমাদের এই সুন্দর নীল গ্রহকে সবসময় পরিষ্কার ও সবুজ রাখা আমাদের দায়িত্ব।"
        )
    ),
    DigitalBookEntry(
        id = "bn_kids_rabbit_stars",
        title = "ছোট্ট খরগোশ ও তারার বাগান",
        subtitle = "শিশুদের মিষ্টি গল্পের বই · ৪ পৃষ্ঠা",
        languageTag = "বাংলা গল্প",
        coverColors = listOf(Color(0xFFBE185D), Color(0xFFF472B6)),
        category = "story",
        pages = listOf(
            "পৃষ্ঠা ১: তুলতুলে খরগোশ মিনু। সবুজ বনের কোণে থাকত ছোট্ট সাদা খরগোশ মিনু। তার নরম কান দুটো ছিল খুব মিষ্টি। প্রতিদিন সকালে সে ফুলের বাগানে ঘুরে বেড়াত আর পাখিদের গান শুনত।",
            "পৃষ্ঠা ২: হারানো জোনাকি। এক সন্ধ্যায় মিনু দেখল ছোট্ট একটি জোনাকি কাঁদছে। জোনাকি বলল, সে তার মাকে খুঁজে পাচ্ছে না। মিনু মিষ্টি হেসে বলল, ভয় পেয়ো না, আমি তোমাকে বাড়ি পৌঁছে দেব।",
            "পৃষ্ঠা ৩: তারার আলোয় পথচলা। আকাশে তখন অনেক তারা ঝিকমিক করছিল। মিনু ও জোনাকি মিলে নদীর ধার দিয়ে হেঁটে চলল। বনের ফুলেরা যেন তাদের পথ দেখিয়ে দিল।",
            "পৃষ্ঠা ৪: সুন্দর বন্ধুত্ব। কিছুক্ষণের মধ্যেই জোনাকি তার মাকে খুঁজে পেল। জোনাকির মা মিনুকে অনেক ধন্যবাদ জানাল। সেদিন থেকে মিনু বুঝল, অন্যকে সাহায্য করলেই মনে সবচেয়ে বেশি আনন্দ আসে।"
        )
    ),
    DigitalBookEntry(
        id = "bn_kids_raindrop_fish",
        title = "বৃষ্টির ফোঁটা ও পুকুরের মাছ",
        subtitle = "ছোটদের রূপকথা · ৩ পৃষ্ঠা",
        languageTag = "বাংলা গল্প",
        coverColors = listOf(Color(0xFF0369A1), Color(0xFF38BDF8)),
        category = "story",
        pages = listOf(
            "পৃষ্ঠা ১: ছোট্ট বৃষ্টির ফোঁটা। নীল মেঘের কোল থেকে টুপ করে নেমে এল ছোট্ট এক বৃষ্টির ফোঁটা। সে পড়ল একটি শান্ত সবুজ পুকুরের ওপর। পানিতে ছোট ছোট ঢেউ নেচে উঠল।",
            "পৃষ্ঠা ২: পুঁটি মাছের হাসি। পুকুরের ভেতর থেকে বেরিয়ে এল রঙিন ছোট্ট পুঁটি মাছ। সে খুশি হয়ে বলল, বৃষ্টি বন্ধু, তুমি এসেছ বলে পুকুরটা খুব ঠান্ডা আর সুন্দর হয়ে গেছে!",
            "পৃষ্ঠা ৩: প্রকৃতির ভালোবাসা। বৃষ্টি আর পুকুরের মাছ সারাদিন আনন্দে গল্প করল। গাছের পাতাগুলো ভিজে সবুজ হয়ে গেল। এইভাবেই প্রকৃতির সবকিছু একে অপরের বন্ধু হয়ে থাকে।"
        )
    ),
    DigitalBookEntry(
        id = "bn_kids_sweet_bird",
        title = "মিষ্টি পাখির বন্ধুত্ব",
        subtitle = "নৈতিক শিক্ষার গল্প · ৩ পৃষ্ঠা",
        languageTag = "বাংলা গল্প",
        coverColors = listOf(Color(0xFF047857), Color(0xFF34D399)),
        category = "story",
        pages = listOf(
            "পৃষ্ঠা ১: টুনটুনি পাখি। আম গাছের ডালে বাসা বেঁধে থাকত ছোট্ট টুনটুনি। সে প্রতিদিন খুব ভোরে ঘুম থেকে উঠে মিষ্টি সুরে গান গাইত। বনের সবাই তাকে খুব ভালোবাসত।",
            "পৃষ্ঠা ২: ভাগ করে খাওয়া। একদিন টুনটুনি একটি মিষ্টি পাকা জাম খুঁজে পেল। সে একা না খেয়ে তার বন্ধু কাঠবিড়ালি ও চড়ুইকে ডাকল। সবাই মিলে ভাগ করে খেয়ে খুব খুশি হলো।",
            "পৃষ্ঠা ৩: গল্পের শিক্ষা। একা খেলে স্বাদ কম লাগে, কিন্তু বন্ধুদের সাথে ভাগ করে খেলে আনন্দ দ্বিগুণ হয়ে যায়। তাই আমরা সবাই মিলেমিশে আর ভালোবাসায় থাকব।"
        )
    ),
    DigitalBookEntry(
        id = "bn_kids_rhymes_book",
        title = "ছোটদের মিষ্টি ছড়া ও কবিতা",
        subtitle = "বাংলা কবিতার বই · ৪ পৃষ্ঠা",
        languageTag = "বাংলা কবিতা",
        coverColors = listOf(Color(0xFF6D28D9), Color(0xFFC084FC)),
        category = "poem",
        pages = listOf(
            "কবিতা ১: সকাল বেলার আলো। ভোর হলো দোর খোলো, খুকুমণি ওঠো রে! পাখি ডাকে মিষ্টি সুরে, ফুল ফোটে বনে রে! সূর্য মামা হাসি মুখে, সোনা রোদ ছড়ায়। নতুন দিনে ভালো থাকো, মন ভরে পড়ায়।",
            "কবিতা ২: চাঁদ মামা। আয় আয় চাঁদ মামা টিপ দিয়ে যা, চাঁদের কপালে চাঁদ টিপ দিয়ে যা! নীল আকাশে তারা হাসে মিটিমিটি আলো, মিষ্টি সুরে ঘুমিয়ে পড়ো স্বপ্ন দেখো ভালো।",
            "কবিতা ৩: বৃষ্টি পড়ে টাপুর টুপুর। বৃষ্টি পড়ে টাপুর টুপুর, নাচে সবুজ পাতা। মেঘের ডাকে ময়ূর নাচে, খোলে রঙিন ছাতা! পুকুর ভরে যায়রে জলে, ব্যাঙ ডাকে ঘ্যাঙর ঘ্যাঙ। ছোট্ট খুকু হাসে খিলখিল, ভিজায় দুটি ঠ্যাঙ।",
            "কবিতা ৪: ছোট্ট পাখি। ছোট্ট পাখি কিচিরমিচির, উড়ে যায় দূর আকাশে। ফুলের বনে গন্ধ ছড়ায়, মিষ্টি ভোরের বাতাসে। মিষ্টি কথা সবার সাথে, বলব মোরা রোজ। ভালোবাসা বিলিয়ে দিয়ে, নেব সবার খোঁজ।"
        )
    ),
    DigitalBookEntry(
        id = "bn_nature_poems",
        title = "রঙিন প্রকৃতির কবিতা",
        subtitle = "শিশুতোষ কবিতা সংগ্রহ · ৩ পৃষ্ঠা",
        languageTag = "বাংলা কবিতা",
        coverColors = listOf(Color(0xFFB45309), Color(0xFFFBBF24)),
        category = "poem",
        pages = listOf(
            "কবিতা ১: প্রজাপতি। প্রজাপতি প্রজাপতি, কোথায় পেলে ভাই? এমন রঙিন পাখা! লাল নীল হলুদ রঙে, যেন স্বপ্ন আঁকা। ফুলের ওপর বসে তুমি, মধু খাও হাসি। তোমায় দেখে আমার মনে, বাজছে মিষ্টি বাঁশি।",
            "কবিতা ২: আমাদের বাগান। আমার ছোট্ট বাগানেতে, ফুটেছে গোলাপ জবা। সবুজ পাতার ফাঁকে ফাঁকে, বাতাসে দোলে শোভা। গাছ লাগাই যত্ন করি, জল দিই রোজ সকালে। সবুজ হলে আমাদের দেশ, থাকব সবাই ভালে।",
            "কবিতা ৩: হাসির গান। হাসো খুকু হাসো খোকা, থাকো সবার আগে। ভালোবাসার মিষ্টি সুরে, যেন পরাণ জাগে। পড়াশোনা খেলনা নিয়ে, কাটুক সুন্দর বেলা। মা বাবার আদর নিয়ে, হাসির রঙিন খেলা।"
        )
    ),
    DigitalBookEntry(
        id = "hi_honest_bird",
        title = "सपनों की नन्ही चिड़िया",
        subtitle = "Brsti Original · Hindi Moral Story",
        languageTag = "हिंदी",
        coverColors = listOf(Color(0xFF831843), Color(0xFFEC4899)),
        category = "story",
        pages = listOf(
            "अध्याय १: मीठी सुबह। हरे-भरे बगीचे में एक नन्ही चिड़िया रहती थी जिसका नाम तारा था। तारा हर सुबह जल्दी उठती और मीठे गीत गाकर सबको जगाती थी। वह बहुत मेहनती और सबकी मदद करने वाली थी।",
            "अध्याय २: सच्ची दोस्ती। एक दिन तेज बारिश में एक छोटी गिलहरी रास्ता भटक गई। तारा ने बिना डरे उसे सुरक्षित पेड़ के नीचे पहुँचाया। गिलहरी ने मुस्कुराकर तारा को धन्यवाद कहा।",
            "अध्याय ३: सीख। सच्चा दोस्त वही है जो मुश्किल समय में साथ दे। मेहनत, दया और अच्छे व्यवहार से हम हर दिन दुनिया को और खूबसूरत बना सकते हैं।"
        )
    ),
    DigitalBookEntry(
        id = "en_curious_explorer",
        title = "The Curious Little Explorer",
        subtitle = "Brsti Original · English Reading Guide",
        languageTag = "English",
        coverColors = listOf(Color(0xFF0F766E), Color(0xFF06B6D4)),
        category = "english",
        pages = listOf(
            "Chapter 1: The Whispering Garden. Maya loved asking questions about every leaf, butterfly, and raindrop she saw. Every morning, she carried a small notebook to draw what she discovered in her garden.",
            "Chapter 2: How Rain Is Born. She learned that warm sunlight lifts tiny water droplets into the sky to form soft clouds. When clouds grow heavy, gentle rain falls down to nourish rivers and flowers.",
            "Chapter 3: Keep Learning. Curiosity is a superpower that grows stronger every time you read a book or ask a thoughtful question. Great scientists always start by wondering why."
        )
    ),
    DigitalBookEntry(
        id = "en_abc_phonics",
        title = "ABC Phonics & First Words",
        subtitle = "Kids English Book · 4 Pages",
        languageTag = "English Kids",
        coverColors = listOf(Color(0xFF1D4ED8), Color(0xFF60A5FA)),
        category = "english",
        pages = listOf(
            "Page 1: A to G. A is for Apple, red and sweet. B is for Ball, bounce on your feet! C is for Cat, soft and cute. D is for Dog, loyal and good. E is for Elephant, big and gray. F is for Fish, swims away. G is for Grapes, green and sweet.",
            "Page 2: H to N. H is for House, safe and neat. I is for Ice Cream, cool to eat. J is for Juice, fresh and bright. K is for Kite, flying high. L is for Lion, brave and strong. M is for Moon, glowing long. N is for Nest, where baby birds sleep.",
            "Page 3: O to T. O is for Orange, round and bright. P is for Parrot, talks so light. Q is for Queen, kind and wise. R is for Rainbow, fills the skies! S is for Sun, warm and gold. T is for Tiger, fast and bold.",
            "Page 4: U to Z. U is for Umbrella, keeps us dry. V is for Violin, sweet melody high. W is for Whale, swims in the sea. X is for Xylophone, musical glee. Y is for Yacht, sails on the blue. Z is for Zebra, with stripes for you!"
        )
    ),
    DigitalBookEntry(
        id = "en_numbers_counting",
        title = "1 to 20 Fun Numbers & Counting",
        subtitle = "English Study Book · 4 Pages",
        languageTag = "English Kids",
        coverColors = listOf(Color(0xFF0E7490), Color(0xFF22D3EE)),
        category = "english",
        pages = listOf(
            "Page 1: Numbers 1 to 5. One bright sun in the sky. Two smiling eyes that see. Three little birds singing high. Four green leaves on the tree. Five shiny fingers on my hand!",
            "Page 2: Numbers 6 to 10. Six red apples in a bowl. Seven colors in a rainbow. Eight tiny ants in a line. Nine pretty stars that glow. Ten happy toes ready to go!",
            "Page 3: Numbers 11 to 15. Eleven, twelve, thirteen, fourteen, fifteen! Count your toys every day. Put them neatly in their place, after you finish your happy play!",
            "Page 4: Numbers 16 to 20. Sixteen, seventeen, eighteen, nineteen, twenty! Great job, superstar! You can count from one to twenty clearly and confidently!"
        )
    ),
    DigitalBookEntry(
        id = "en_colors_animals_fruits",
        title = "Colors, Animals & Fruits",
        subtitle = "Kids Vocabulary Book · 3 Pages",
        languageTag = "English Kids",
        coverColors = listOf(Color(0xFF9333EA), Color(0xFFF472B6)),
        category = "english",
        pages = listOf(
            "Page 1: Rainbow Colors. Red is a strawberry. Orange is a sweet carrot. Yellow is a bright banana. Green is a fresh leaf. Blue is the calm sky. Purple is a bunch of grapes. Pink is a lovely lotus flower!",
            "Page 2: Cute Animals. A cat says meow. A dog says woof. A cow gives us milk. A duck swims in the pond. A rabbit hops with fluffy ears. A butterfly dances on pretty flowers.",
            "Page 3: Healthy Fruits. Mango is sweet and juicy. Apple keeps us healthy every day. Banana gives us happy energy. Watermelon is cool in summer. Eating fresh fruits makes us strong and smart!"
        )
    ),
    DigitalBookEntry(
        id = "en_little_star_stories",
        title = "Little Star Moral Stories",
        subtitle = "English Kids Story Book · 3 Pages",
        languageTag = "English Story",
        coverColors = listOf(Color(0xFF312E81), Color(0xFF818CF8)),
        category = "english",
        pages = listOf(
            "Story 1: The Kind Little Bee. Tiny Bee shared sweet honey with a tired ant. Soon the whole garden became friends. Moral: Always be kind and helpful to everyone around you.",
            "Story 2: The Honest Boy. Sam found a shiny pencil on the classroom floor. He gave it straight back to his teacher. Everyone smiled and praised him. Moral: Honesty is always the best habit.",
            "Story 3: Try Again Turtle. Little Turtle walked slowly, step by step, without giving up. At last, he reached the sunny pond. Moral: Keep trying with a happy heart and you will succeed!"
        )
    ),
    DigitalBookEntry(
        id = "en_kids_rhymes",
        title = "Sweet English Kids Rhymes",
        subtitle = "English Poetry & Rhymes · 3 Pages",
        languageTag = "English Poem",
        coverColors = listOf(Color(0xFFBE123C), Color(0xFFFB7185)),
        category = "poem",
        pages = listOf(
            "Rhyme 1: Twinkle Twinkle Little Star. Twinkle, twinkle, little star, how I wonder what you are! Up above the world so high, like a diamond in the sky. Twinkle, twinkle, little star, how I wonder what you are!",
            "Rhyme 2: Rain Rain Go Away. Rain, rain, go away, come again another day. Little children want to play, rain, rain, go away! When the sunny sky shines bright, we laugh and play with pure delight.",
            "Rhyme 3: Good Morning Sunshine. Good morning sun, good morning sky. Good morning little birds flying by! I brush my teeth and smile so wide, ready to learn with joy inside."
        )
    ),
    DigitalBookEntry(
        id = "stem_study_guide",
        title = "Smart Math & Science Quick Guide",
        subtitle = "Brsti Ai Study Notes · Class 1–10 Reference",
        languageTag = "Multi",
        coverColors = listOf(Color(0xFF1E3A8A), Color(0xFF3B82F6)),
        category = "study",
        pages = listOf(
            "1. Golden Rule of Fractions: A fraction has a numerator on top and a denominator at the bottom. To add fractions with the same denominator, simply add the numerators and keep the denominator unchanged.",
            "2. Speed, Distance & Time: Distance equals Speed multiplied by Time. If a train travels at 60 km per hour for 2 hours, it covers 120 kilometers. Always check that your units match before calculating.",
            "3. Plants & Photosynthesis: Green leaves contain chlorophyll which captures sunlight. Using sunlight, water from roots, and carbon dioxide from air, plants create food and release fresh oxygen for us to breathe."
        )
    )
)

private val SCHOOL_CLASSES = listOf(
    "Nursery", "Class 1", "Class 2", "Class 3", "Class 4", "Class 5",
    "Class 6", "Class 7", "Class 8", "Class 9", "Class 10"
)

private val MATH_TOPICS = listOf(
    "Counting", "Addition", "Subtraction", "Multiplication",
    "Division", "Fractions", "Geometry", "Algebra"
)

/**
 * Complete Education & Interactive Digital Library Hub for Zara Ai:
 * - Child-Friendly Educational Mode (polite, warm teacher persona; zero romantic nicknames)
 * - Tab 0: Nursery Learning (Bangla অ–ঔ, English A–Z, Numbers 1–100 + pronunciation + quiz)
 * - Tab 1: Interactive Digital Books (HorizontalPager with 3D page-turn animation, Read-Aloud
 *          with live sentence highlighting, font size control, search, bookmarks, offline save)
 * - Tab 2: Math & Classes (Nursery–Class 10 practice problem generator + AI study guide)
 * - Tab 3: Camera Learning (Zero-permission Photo Picker & Camera + Gemini Vision step-by-step tutor)
 */
@Composable
fun ZaraEducationHubScreen(
    uiLanguage: String,
    appLanguage: String,
    savedGeminiKey: String = "",
    onSpeak: (String) -> Unit,
    onStopSpeaking: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = {
        onStopSpeaking()
        onBack()
    })

    DisposableEffect(Unit) {
        onDispose { onStopSpeaking() }
    }

    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }

    val screenTitle = when (uiLanguage.lowercase()) {
        "bn" -> "বৃষ্টি শিক্ষা ও ডিজিটাল লাইব্রেরি"
        "en" -> "Brsti Education & Digital Library"
        else -> "बृष्टि शिक्षा और डिजिटल लाइब्रेरी"
    }

    val bgBrush = Brush.verticalGradient(
        listOf(Color(0xFF0A1024), Color(0xFF151238), Color(0xFF0B162C))
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgBrush)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        onStopSpeaking()
                        onBack()
                    },
                    modifier = Modifier.testTag("edu_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = NeonCyan
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = screenTitle,
                        fontFamily = PlusJakartaSansFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = when (uiLanguage.lowercase()) {
                            "bn" -> "শিশুবান্ধব শিক্ষক মোড · বাংলা, হিন্দি ও ইংরেজি"
                            "en" -> "Child-Friendly Teacher Mode · Bangla, Hindi & English"
                            else -> "बच्चों के लिए सुरक्षित शिक्षक मोड · हिंदी, बांग्ला, इंग्लिश"
                        },
                        fontFamily = PlusJakartaSansFontFamily,
                        fontSize = 11.sp,
                        color = EmeraldPulse
                    )
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = EmeraldPulse.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, EmeraldPulse.copy(alpha = 0.6f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ChildCare,
                            contentDescription = "Child Safe Mode",
                            tint = EmeraldPulse,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Safe Edu",
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.5.sp,
                            color = EmeraldPulse
                        )
                    }
                }
            }

            // 4 Main Education Tabs
            ScrollableTabRow(
                selectedTabIndex = selectedTab,
                containerColor = ObsidianDeep.copy(alpha = 0.85f),
                contentColor = NeonCyan,
                edgePadding = 12.dp
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text(if (uiLanguage == "bn") "নার্সারি" else "Nursery") },
                    icon = { Icon(Icons.Rounded.ChildCare, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.testTag("edu_tab_nursery")
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text(if (uiLanguage == "bn") "ডিজিটাল বই" else "Digital Books") },
                    icon = { Icon(Icons.AutoMirrored.Rounded.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.testTag("edu_tab_books")
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = { Text(if (uiLanguage == "bn") "গণিত ও ক্লাস" else "Math & Classes") },
                    icon = { Icon(Icons.Rounded.Calculate, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.testTag("edu_tab_math")
                )
                Tab(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    text = { Text(if (uiLanguage == "bn") "ক্যামেরা পড়া" else "Camera Study") },
                    icon = { Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.testTag("edu_tab_camera")
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                when (selectedTab) {
                    0 -> NurseryLearningTab(
                        uiLanguage = uiLanguage,
                        onSpeak = onSpeak
                    )
                    1 -> DigitalBooksTab(
                        context = context,
                        uiLanguage = uiLanguage,
                        onSpeak = onSpeak,
                        onStopSpeaking = onStopSpeaking
                    )
                    2 -> MathAndClassesTab(
                        uiLanguage = uiLanguage,
                        appLanguage = appLanguage,
                        savedGeminiKey = savedGeminiKey,
                        onSpeak = onSpeak
                    )
                    else -> CameraLearningTab(
                        uiLanguage = uiLanguage,
                        appLanguage = appLanguage,
                        savedGeminiKey = savedGeminiKey,
                        onSpeak = onSpeak
                    )
                }
            }
        }
    }
}

@Composable
private fun NurseryLearningTab(
    uiLanguage: String,
    onSpeak: (String) -> Unit
) {
    var nurseryMode by remember { mutableIntStateOf(0) } // 0=Bangla, 1=English, 2=Numbers 1..100
    var selectedNumberPage by remember { mutableIntStateOf(0) } // 0=1-25, 1=26-50, 2=51-75, 3=76-100
    var quizTarget by remember { mutableStateOf<AlphabetCardItem?>(null) }
    var quizScore by remember { mutableIntStateOf(0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Sub-mode chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                0 to "বাংলা (অ–ঔ)",
                1 to "English (A–Z)",
                2 to "Numbers (1–100)"
            ).forEach { (idx, label) ->
                FilterChip(
                    selected = nurseryMode == idx,
                    onClick = {
                        nurseryMode = idx
                        quizTarget = null
                    },
                    label = { Text(label, fontFamily = PlusJakartaSansFontFamily, fontWeight = FontWeight.SemiBold) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = NeonCyan,
                        selectedLabelColor = ObsidianDeep,
                        containerColor = Color(0xFF1A2242),
                        labelColor = Color.White
                    )
                )
            }

            if (nurseryMode == 0 || nurseryMode == 1) {
                FilterChip(
                    selected = quizTarget != null,
                    onClick = {
                        val list = if (nurseryMode == 0) BANGLA_SWARABARNA else ENGLISH_ALPHABET
                        val pick = list.random()
                        quizTarget = pick
                        val prompt = if (nurseryMode == 0) {
                            "চল একটা মজার খেলা খেলি! বলতো ${pick.word} কোন অক্ষর দিয়ে শুরু হয়?"
                        } else {
                            "Let's play a fun quiz! Which letter starts the word ${pick.word}?"
                        }
                        onSpeak(prompt)
                    },
                    leadingIcon = { Icon(Icons.Rounded.Quiz, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text(if (quizTarget != null) "Quiz: $quizScore ⭐" else "Play Quiz") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = SolarAmber,
                        selectedLabelColor = ObsidianDeep,
                        containerColor = Color(0xFF2B1C4E),
                        labelColor = SolarAmber
                    )
                )
            }
        }

        // Quiz Banner if active
        quizTarget?.let { target ->
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = SolarAmber.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, SolarAmber),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (nurseryMode == 0) "কুইজ: '${target.word}' কোন অক্ষর?" else "Quiz: Tap the letter for '${target.word}'!",
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = SolarAmber
                        )
                        Text(
                            text = "Score: $quizScore ⭐",
                            fontFamily = PlusJakartaSansFontFamily,
                            fontSize = 12.sp,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                    }
                    OutlinedButton(
                        onClick = { quizTarget = null },
                        border = BorderStroke(1.dp, SolarAmber)
                    ) {
                        Text("Close", color = SolarAmber, fontSize = 12.sp)
                    }
                }
            }
        }

        if (nurseryMode == 2) {
            // Number range selector (1..100 in 4 clean pages of 25)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("1–25", "26–50", "51–75", "76–100").forEachIndexed { idx, label ->
                    Surface(
                        onClick = { selectedNumberPage = idx },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selectedNumberPage == idx) NeonCyan else Color(0xFF1A2242),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = label,
                                fontFamily = PlusJakartaSansFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.5.sp,
                                color = if (selectedNumberPage == idx) ObsidianDeep else Color.White
                            )
                        }
                    }
                }
            }

            val startNum = selectedNumberPage * 25 + 1
            val numbers = (startNum until startNum + 25).toList()

            LazyVerticalGrid(
                columns = GridCells.Fixed(5),
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(numbers, key = { it }) { num ->
                    val colors = listOf(
                        Color(0xFFEC4899), Color(0xFF8B5CF6), Color(0xFF06B6D4),
                        Color(0xFF10B981), Color(0xFFF59E0B)
                    )
                    val accent = colors[num % colors.size]
                    Surface(
                        onClick = {
                            val spoken = when (uiLanguage.lowercase()) {
                                "bn" -> "সংখ্যা $num। খুব সুন্দর!"
                                "en" -> "Number $num. Great job!"
                                else -> "संख्या $num। बहुत बढ़िया!"
                            }
                            onSpeak(spoken)
                        },
                        shape = RoundedCornerShape(16.dp),
                        color = accent.copy(alpha = 0.22f),
                        border = BorderStroke(1.2.dp, accent.copy(alpha = 0.7f)),
                        modifier = Modifier.height(62.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = num.toString(),
                                fontFamily = PlusJakartaSansFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 20.sp,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        } else {
            val cards = if (nurseryMode == 0) BANGLA_SWARABARNA else ENGLISH_ALPHABET
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(cards, key = { it.symbol }) { item ->
                    Surface(
                        onClick = {
                            val activeQuiz = quizTarget
                            if (activeQuiz != null) {
                                if (activeQuiz.symbol == item.symbol) {
                                    quizScore++
                                    onSpeak(
                                        if (nurseryMode == 0) "বাহ, একদম সঠিক! ${item.speakLine}"
                                        else "Yay, correct! ${item.speakLine}"
                                    )
                                    quizTarget = cards.random()
                                } else {
                                    onSpeak(
                                        if (nurseryMode == 0) "আবার চেষ্টা করো বন্ধু! এটা ${item.symbol}।"
                                        else "Nice try! That is ${item.symbol}. Look for ${activeQuiz.word}!"
                                    )
                                }
                            } else {
                                onSpeak(item.speakLine)
                            }
                        },
                        shape = RoundedCornerShape(18.dp),
                        color = item.badgeColor.copy(alpha = 0.20f),
                        border = BorderStroke(1.3.dp, item.badgeColor.copy(alpha = 0.75f)),
                        modifier = Modifier.height(104.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(8.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = item.symbol,
                                fontFamily = PlusJakartaSansFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 30.sp,
                                color = Color.White
                            )
                            Text(
                                text = item.word,
                                fontFamily = PlusJakartaSansFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 12.sp,
                                color = Color.White.copy(alpha = 0.90f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DigitalBooksTab(
    context: Context,
    uiLanguage: String,
    onSpeak: (String) -> Unit,
    onStopSpeaking: () -> Unit
) {
    val prefs = remember(context) { context.getSharedPreferences("zara_edu_books_v1", Context.MODE_PRIVATE) }
    val scope = rememberCoroutineScope()

    var openBook by remember { mutableStateOf<DigitalBookEntry?>(null) }
    var fontSizeSp by remember { mutableIntStateOf(17) }
    var searchInBook by remember { mutableStateOf("") }
    var isReadingAloud by remember { mutableStateOf(false) }
    var activeSentenceIndex by remember { mutableIntStateOf(-1) }
    var bookmarks by remember {
        mutableStateOf(prefs.getStringSet("bookmarks", emptySet())?.toSet() ?: emptySet())
    }
    var offlineSavedIds by remember {
        mutableStateOf(prefs.getStringSet("offline_books", setOf("bn_sky_stars", "hi_honest_bird", "en_curious_explorer"))?.toSet() ?: emptySet())
    }

    fun toggleOfflineSave(bookId: String) {
        val next = if (bookId in offlineSavedIds) offlineSavedIds - bookId else offlineSavedIds + bookId
        offlineSavedIds = next
        prefs.edit().putStringSet("offline_books", next).apply()
    }

    fun toggleBookmark(key: String) {
        val next = if (key in bookmarks) bookmarks - key else bookmarks + key
        bookmarks = next
        prefs.edit().putStringSet("bookmarks", next).apply()
    }

    var selectedCategory by remember { mutableStateOf("all") }
    var readTriggerNonce by remember { mutableIntStateOf(0) }

    val currentBook = openBook
    if (currentBook == null) {
        val visibleBooks = remember(selectedCategory) {
            if (selectedCategory == "all") DIGITAL_LIBRARY_BOOKS
            else DIGITAL_LIBRARY_BOOKS.filter { it.category == selectedCategory }
        }
        val categories = remember(uiLanguage) {
            when (uiLanguage.lowercase()) {
                "bn" -> listOf(
                    "all" to "সব বই",
                    "story" to "গল্পের বই",
                    "poem" to "কবিতার বই",
                    "english" to "ইংরেজি বই",
                    "study" to "পড়াশোনা"
                )
                "en" -> listOf(
                    "all" to "All",
                    "story" to "Stories",
                    "poem" to "Poems",
                    "english" to "English",
                    "study" to "Study"
                )
                else -> listOf(
                    "all" to "सभी",
                    "story" to "कहानियाँ",
                    "poem" to "कविताएँ",
                    "english" to "English",
                    "study" to "पढ़ाई"
                )
            }
        }
        // Library Shelf View
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = NeonCyan.copy(alpha = 0.10f),
                border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = when (uiLanguage.lowercase()) {
                        "bn" -> "যেকোনো বই খুলে যেকোনো পৃষ্ঠায় ক্লিক করলেই বৃষ্টি সেই পৃষ্ঠার গল্প, কবিতা বা পড়া মিষ্টি করে পড়ে শোনাবে!"
                        "en" -> "Open any book and tap any page directly — Brsti will immediately read that exact page aloud!"
                        else -> "कोई भी किताब खोलकर किसी भी पेज पर टैप करें — बृष्टि तुरंत वह पेज पढ़कर सुनाएगी!"
                    },
                    fontFamily = PlusJakartaSansFontFamily,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    color = Color.White.copy(alpha = 0.90f),
                    modifier = Modifier.padding(12.dp)
                )
            }

            // Category Filter Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                categories.forEach { (key, label) ->
                    FilterChip(
                        selected = selectedCategory == key,
                        onClick = { selectedCategory = key },
                        label = { Text(label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("edu_book_filter_$key"),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NeonCyan,
                            selectedLabelColor = ObsidianDeep,
                            containerColor = Color(0xFF1A2242),
                            labelColor = Color.White
                        )
                    )
                }
            }

            visibleBooks.forEach { book ->
                val isOffline = book.id in offlineSavedIds
                Surface(
                    onClick = {
                        openBook = book
                        searchInBook = ""
                        isReadingAloud = false
                        activeSentenceIndex = -1
                    },
                    shape = RoundedCornerShape(20.dp),
                    color = Color(0xFF141B38),
                    border = BorderStroke(1.dp, book.coverColors.last().copy(alpha = 0.65f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 62.dp, height = 82.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Brush.linearGradient(book.coverColors))
                                .border(1.dp, Color.White.copy(alpha = 0.3f), RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = book.coverColors.last().copy(alpha = 0.25f)
                                ) {
                                    Text(
                                        text = book.languageTag,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                                Text(
                                    text = "${book.pages.size} Pages",
                                    fontSize = 11.sp,
                                    color = Color(0xFF94A3B8)
                                )
                            }
                            Text(
                                text = book.title,
                                fontFamily = PlusJakartaSansFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.5.sp,
                                color = Color.White
                            )
                            Text(
                                text = book.subtitle,
                                fontFamily = PlusJakartaSansFontFamily,
                                fontSize = 12.sp,
                                color = Color(0xFFCBD5E1)
                            )
                        }
                        IconButton(
                            onClick = {
                                toggleOfflineSave(book.id)
                                Toast.makeText(
                                    context,
                                    if (!isOffline) "Saved for offline reading!" else "Removed offline copy",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        ) {
                            Icon(
                                imageVector = if (isOffline) Icons.Rounded.CloudDone else Icons.Rounded.CloudDownload,
                                contentDescription = "Toggle offline save",
                                tint = if (isOffline) EmeraldPulse else Color(0xFF94A3B8)
                            )
                        }
                    }
                }
            }
        }
    } else {
        // Interactive 3D Page-Turn Book Reader
        val pagerState = rememberPagerState(pageCount = { currentBook.pages.size })
        val currentPageIdx = pagerState.currentPage
        val bookmarkKey = "${currentBook.id}_p$currentPageIdx"
        val isBookmarked = bookmarkKey in bookmarks

        // Sentence highlighting coroutine when Read-Aloud is active
        LaunchedEffect(isReadingAloud, currentPageIdx, readTriggerNonce) {
            if (isReadingAloud) {
                val pageText = currentBook.pages[currentPageIdx]
                val sentences = pageText.split(Regex("(?<=[।.!?])\\s+")).filter { it.isNotBlank() }
                for ((idx, sentence) in sentences.withIndex()) {
                    if (!isReadingAloud) break
                    activeSentenceIndex = idx
                    onSpeak(sentence)
                    // Estimate natural reading duration per sentence
                    val waitMs = (sentence.length * 72L).coerceIn(2400L, 7500L)
                    delay(waitMs)
                }
                isReadingAloud = false
                activeSentenceIndex = -1
            } else {
                activeSentenceIndex = -1
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Reader Header Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                OutlinedButton(
                    onClick = {
                        isReadingAloud = false
                        onStopSpeaking()
                        openBook = null
                    },
                    border = BorderStroke(1.dp, NeonCyan)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Books", color = NeonCyan, fontSize = 12.sp)
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { fontSizeSp = (fontSizeSp - 2).coerceAtLeast(13) }) {
                        Icon(Icons.Rounded.TextDecrease, contentDescription = "Smaller font", tint = Color.White)
                    }
                    IconButton(onClick = { fontSizeSp = (fontSizeSp + 2).coerceAtMost(24) }) {
                        Icon(Icons.Rounded.TextIncrease, contentDescription = "Larger font", tint = Color.White)
                    }
                    IconButton(onClick = { toggleBookmark(bookmarkKey) }) {
                        Icon(
                            imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                            contentDescription = "Bookmark page",
                            tint = if (isBookmarked) SolarAmber else Color.White
                        )
                    }
                }
            }

            // Search inside book bar
            OutlinedTextField(
                value = searchInBook,
                onValueChange = { query ->
                    searchInBook = query
                    val q = query.trim()
                    if (q.length >= 2) {
                        val hit = currentBook.pages.indexOfFirst { it.contains(q, ignoreCase = true) }
                        if (hit >= 0 && hit != pagerState.currentPage) {
                            scope.launch { pagerState.animateScrollToPage(hit) }
                        }
                    }
                },
                placeholder = { Text("Search inside book...", color = Color(0xFF94A3B8), fontSize = 13.sp) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(18.dp)) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = NeonCyan,
                    unfocusedBorderColor = Color(0xFF334155),
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White
                ),
                modifier = Modifier.fillMaxWidth()
            )

            // Quick clickable page chips — tap ANY page number to flip AND immediately read it aloud!
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                currentBook.pages.indices.forEach { idx ->
                    val isCurrent = idx == currentPageIdx
                    Surface(
                        onClick = {
                            onStopSpeaking()
                            isReadingAloud = true
                            readTriggerNonce++
                            scope.launch { pagerState.animateScrollToPage(idx) }
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = if (isCurrent) EmeraldPulse else Color(0xFF1A2242),
                        border = BorderStroke(
                            1.dp,
                            if (isCurrent) EmeraldPulse else NeonCyan.copy(alpha = 0.45f)
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("edu_page_chip_$idx")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = null,
                                tint = if (isCurrent) ObsidianDeep else NeonCyan,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (uiLanguage.equals("bn", true)) "পৃষ্ঠা ${idx + 1}" else "Page ${idx + 1}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isCurrent) ObsidianDeep else Color.White
                            )
                        }
                    }
                }
            }

            // 3D Page-Turn Swipeable HorizontalPager
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) { page ->
                val pageOffset = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction)
                val pageText = currentBook.pages[page]
                val sentences = remember(pageText) {
                    pageText.split(Regex("(?<=[।.!?])\\s+")).filter { it.isNotBlank() }
                }

                Surface(
                    onClick = {
                        // Tap directly on ANY page to read that exact page aloud immediately!
                        onStopSpeaking()
                        if (isReadingAloud && pagerState.currentPage == page) {
                            isReadingAloud = false
                        } else {
                            isReadingAloud = true
                            readTriggerNonce++
                            if (pagerState.currentPage != page) {
                                scope.launch { pagerState.animateScrollToPage(page) }
                            }
                        }
                    },
                    shape = RoundedCornerShape(22.dp),
                    color = Color(0xFFFFFBF2), // Warm cream paper page!
                    border = BorderStroke(1.5.dp, Color(0xFFE2D4B7)),
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 4.dp)
                        .testTag("edu_book_page_card_$page")
                        .graphicsLayer {
                            cameraDistance = 14f * density
                            rotationY = (pageOffset * -28f).coerceIn(-40f, 40f)
                            val scale = 1f - (pageOffset.absoluteValue * 0.08f).coerceAtMost(0.12f)
                            scaleX = scale
                            scaleY = scale
                            alpha = 1f - (pageOffset.absoluteValue * 0.25f).coerceAtMost(0.35f)
                        }
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(20.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "${currentBook.title} · Page ${page + 1}/${currentBook.pages.size}",
                                fontFamily = PlusJakartaSansFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = Color(0xFF7C3AED)
                            )

                            val annotated = buildAnnotatedString {
                                sentences.forEachIndexed { idx, s ->
                                    val isHighlighted = (page == currentPageIdx && idx == activeSentenceIndex)
                                    val isSearchHit = searchInBook.isNotBlank() && s.contains(searchInBook.trim(), ignoreCase = true)
                                    withStyle(
                                        SpanStyle(
                                            background = when {
                                                isHighlighted -> Color(0xFFFDE68A)
                                                isSearchHit -> Color(0xFFBAE6FD)
                                                else -> Color.Transparent
                                            },
                                            fontWeight = if (isHighlighted) FontWeight.Bold else FontWeight.Normal,
                                            color = Color(0xFF1E293B)
                                        )
                                    ) {
                                        append(s)
                                    }
                                    append(" ")
                                }
                            }

                            Text(
                                text = annotated,
                                fontFamily = PlusJakartaSansFontFamily,
                                fontSize = fontSizeSp.sp,
                                lineHeight = (fontSizeSp + 10).sp
                            )
                        }

                        Text(
                            text = when (uiLanguage.lowercase()) {
                                "bn" -> "পৃষ্ঠায় ট্যাপ করলেই পড়ে শোনাবে · ← স্লাইড করে পাতা উল্টাও →"
                                "en" -> "Tap page to read aloud · ← Swipe to flip page →"
                                else -> "पेज पर टैप करें सुनने के लिए · ← स्वाइप करके पेज बदलें →"
                            },
                            fontFamily = PlusJakartaSansFontFamily,
                            fontSize = 11.sp,
                            color = Color(0xFF64748B),
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 16.dp)
                        )
                    }
                }
            }

            // Bottom Book Controls: Prev | Read Aloud | Next
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = {
                        if (pagerState.currentPage > 0) {
                            isReadingAloud = false
                            onStopSpeaking()
                            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
                        }
                    },
                    enabled = pagerState.currentPage > 0,
                    modifier = Modifier.height(48.dp),
                    border = BorderStroke(1.dp, Color(0xFF64748B))
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Previous page", tint = Color.White)
                }

                Button(
                    onClick = {
                        if (isReadingAloud) {
                            isReadingAloud = false
                            onStopSpeaking()
                        } else {
                            isReadingAloud = true
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("edu_read_aloud_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isReadingAloud) Color(0xFFE11D48) else EmeraldPulse,
                        contentColor = if (isReadingAloud) Color.White else ObsidianDeep
                    )
                ) {
                    Icon(
                        imageVector = if (isReadingAloud) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = null
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isReadingAloud) "Stop Reading" else "Read Aloud",
                        fontWeight = FontWeight.Bold
                    )
                }

                OutlinedButton(
                    onClick = {
                        if (pagerState.currentPage < currentBook.pages.lastIndex) {
                            isReadingAloud = false
                            onStopSpeaking()
                            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                        }
                    },
                    enabled = pagerState.currentPage < currentBook.pages.lastIndex,
                    modifier = Modifier.height(48.dp),
                    border = BorderStroke(1.dp, Color(0xFF64748B))
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Next page", tint = Color.White)
                }
            }
        }
    }
}

@Composable
private fun MathAndClassesTab(
    uiLanguage: String,
    appLanguage: String,
    savedGeminiKey: String = "",
    onSpeak: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selectedClass by remember { mutableStateOf("Class 3") }
    var selectedTopic by remember { mutableStateOf("Addition") }
    var question by remember(selectedClass, selectedTopic) {
        mutableStateOf(generateMathQuestion(selectedClass, selectedTopic))
    }
    var selectedAnswer by remember(question) { mutableStateOf<String?>(null) }
    var correctCount by remember { mutableIntStateOf(0) }
    var chapterPrompt by remember { mutableStateOf("") }
    var aiLessonOutput by remember { mutableStateOf("") }
    var isLoadingLesson by remember { mutableStateOf(false) }

    val model = remember {
        Firebase.ai(backend = GenerativeBackend.googleAI())
            .generativeModel(modelName = "gemini-3.5-flash-lite")
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Class selector (Nursery to Class 10)
        Text(
            text = if (uiLanguage == "bn") "ক্লাস নির্বাচন করো (নার্সারি – ক্লাস ১০)" else "Select Class (Nursery – Class 10)",
            fontFamily = PlusJakartaSansFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            color = NeonCyan
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SCHOOL_CLASSES.forEach { cls ->
                FilterChip(
                    selected = selectedClass == cls,
                    onClick = { selectedClass = cls },
                    label = { Text(cls, fontSize = 12.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = NeonCyan,
                        selectedLabelColor = ObsidianDeep,
                        containerColor = Color(0xFF1A2242),
                        labelColor = Color.White
                    )
                )
            }
        }

        // Math Topic selector
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MATH_TOPICS.forEach { topic ->
                FilterChip(
                    selected = selectedTopic == topic,
                    onClick = { selectedTopic = topic },
                    label = { Text(topic, fontSize = 12.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Color(0xFF8B5CF6),
                        selectedLabelColor = Color.White,
                        containerColor = Color(0xFF1A2242),
                        labelColor = Color(0xFFCBD5E1)
                    )
                )
            }
        }

        // Interactive Math Practice Card
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = Color(0xFF141B38),
            border = BorderStroke(1.2.dp, NeonCyan.copy(alpha = 0.55f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "$selectedClass · $selectedTopic",
                        fontFamily = PlusJakartaSansFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = SolarAmber
                    )
                    Text(
                        text = "Score: $correctCount ⭐",
                        fontFamily = PlusJakartaSansFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = EmeraldPulse
                    )
                }

                Text(
                    text = question.prompt,
                    fontFamily = PlusJakartaSansFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 20.sp,
                    color = Color.White
                )

                // 2x2 Options Grid
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    question.options.chunked(2).forEach { rowOpts ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowOpts.forEach { opt ->
                                val isPicked = selectedAnswer == opt
                                val isCorrect = opt == question.correctOption
                                val bg = when {
                                    selectedAnswer == null -> Color(0xFF1F294E)
                                    isCorrect -> EmeraldPulse.copy(alpha = 0.28f)
                                    isPicked -> Color(0xFFE11D48).copy(alpha = 0.30f)
                                    else -> Color(0xFF1A2242)
                                }
                                val borderCol = when {
                                    selectedAnswer == null -> Color(0xFF475569)
                                    isCorrect -> EmeraldPulse
                                    isPicked -> Color(0xFFE11D48)
                                    else -> Color(0xFF334155)
                                }
                                Surface(
                                    onClick = {
                                        if (selectedAnswer == null) {
                                            selectedAnswer = opt
                                            if (opt == question.correctOption) {
                                                correctCount++
                                                onSpeak(
                                                    if (appLanguage == "bn") "দারুণ হয়েছে! একদম সঠিক উত্তর। ${question.explanation}"
                                                    else "Awesome! That is the correct answer. ${question.explanation}"
                                                )
                                            } else {
                                                onSpeak(
                                                    if (appLanguage == "bn") "কোনো চিন্তা নেই, চল একসাথে শিখি। সঠিক উত্তর হলো ${question.correctOption}।"
                                                    else "Good try! The correct answer is ${question.correctOption}. ${question.explanation}"
                                                )
                                            }
                                        }
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    color = bg,
                                    border = BorderStroke(1.2.dp, borderCol),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(52.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = opt,
                                            fontFamily = PlusJakartaSansFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 16.sp,
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (selectedAnswer != null) {
                    Text(
                        text = question.explanation,
                        fontFamily = PlusJakartaSansFontFamily,
                        fontSize = 13.sp,
                        color = EmeraldPulse
                    )
                    Button(
                        onClick = {
                            question = generateMathQuestion(selectedClass, selectedTopic)
                            selectedAnswer = null
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = ObsidianDeep)
                    ) {
                        Text("Next Question →", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // AI Chapter / Subject Study Guide (Honest AI guide — not claiming official copyrighted textbooks)
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = Color(0xFF141B38),
            border = BorderStroke(1.dp, Color(0xFF8B5CF6).copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "AI Study Guide ($selectedClass)",
                    fontFamily = PlusJakartaSansFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.5.sp,
                    color = Color.White
                )
                Text(
                    text = "Original AI study explanations & practice exercises (not official copyrighted government textbooks).",
                    fontFamily = PlusJakartaSansFontFamily,
                    fontSize = 11.sp,
                    color = Color(0xFF94A3B8)
                )
                OutlinedTextField(
                    value = chapterPrompt,
                    onValueChange = { chapterPrompt = it.take(120) },
                    placeholder = { Text("Ask any chapter topic (e.g., Fractions, Solar System, Grammar)...", fontSize = 12.5.sp) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NeonCyan,
                        unfocusedBorderColor = Color(0xFF334155),
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        val topic = chapterPrompt.trim().ifBlank { "$selectedTopic for $selectedClass" }
                        scope.launch {
                            isLoadingLesson = true
                            try {
                                val langName = when (appLanguage.lowercase()) {
                                    "bn" -> "simple, warm Bengali (বাংলা)"
                                    "en" -> "simple, warm English"
                                    else -> "simple, warm Hindi (हिंदी)"
                                }
                                val lessonPrompt = "You are Brsti, a polite, child-friendly female school teacher. Never use romantic words or Namaste/Nomoshkar. " +
                                    "Explain '$topic' for a $selectedClass student in $langName in 4 short, easy bullet points plus 1 quick example."
                                val keyCandidate = savedGeminiKey.ifBlank {
                                    runCatching { ZaraPreferences(context).userGeminiApiKeyFlow.first().trim() }.getOrDefault("")
                                }
                                val answer = if (keyCandidate.length >= 16) {
                                    ZaraAiEngine.generateTextWithUserKey(
                                        apiKey = keyCandidate,
                                        userPrompt = lessonPrompt
                                    ).trim()
                                } else {
                                    withContext(Dispatchers.IO) {
                                        model.generateContent(lessonPrompt).text?.trim().orEmpty()
                                    }
                                }
                                aiLessonOutput = answer
                                if (answer.isNotBlank()) {
                                    onSpeak(answer.take(260))
                                }
                            } catch (e: Exception) {
                                aiLessonOutput = "Could not load study guide: ${e.localizedMessage}"
                            } finally {
                                isLoadingLesson = false
                            }
                        }
                    },
                    enabled = !isLoadingLesson,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("edu_ai_guide_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF8B5CF6))
                ) {
                    if (isLoadingLesson) {
                        CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                    } else {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Explain Step-by-Step", fontWeight = FontWeight.Bold)
                    }
                }
                if (aiLessonOutput.isNotBlank()) {
                    Text(
                        text = aiLessonOutput,
                        fontFamily = PlusJakartaSansFontFamily,
                        fontSize = 13.5.sp,
                        lineHeight = 20.sp,
                        color = Color(0xFFE2E8F0)
                    )
                }
            }
        }
    }
}

@Composable
private fun CameraLearningTab(
    uiLanguage: String,
    appLanguage: String,
    savedGeminiKey: String = "",
    onSpeak: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var studyBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var explanationText by remember { mutableStateOf("") }
    var isAnalyzing by remember { mutableStateOf(false) }

    val model = remember {
        Firebase.ai(backend = GenerativeBackend.googleAI())
            .generativeModel(modelName = "gemini-3.5-flash-lite")
    }

    fun analyzePageBitmap(bmp: Bitmap) {
        scope.launch {
            isAnalyzing = true
            explanationText = ""
            try {
                val langInstruction = when (appLanguage.lowercase()) {
                    "bn" -> "Respond in simple, polite, child-friendly Bengali (বাংলা)."
                    "en" -> "Respond in simple, polite, child-friendly English."
                    else -> "Respond in simple, polite, child-friendly Hindi (हिंदी)."
                }
                val eduPrompt = "You are Brsti, a kind, child-friendly female tutor. Never use romantic words or Namaste/Nomoshkar. " +
                    "$langInstruction Look at this homework or book page image: " +
                    "1) Read the question or text clearly. " +
                    "2) Explain the concept or solution step-by-step so a student can easily understand it."
                val keyCandidate = savedGeminiKey.ifBlank {
                    runCatching { ZaraPreferences(context).userGeminiApiKeyFlow.first().trim() }.getOrDefault("")
                }
                val result = if (keyCandidate.length >= 16) {
                    ZaraAiEngine.analyzeImageWithUserKey(
                        apiKey = keyCandidate,
                        bitmap = bmp,
                        prompt = eduPrompt
                    ).trim()
                } else {
                    withContext(Dispatchers.IO) {
                        val promptContent = content {
                            image(bmp)
                            text(eduPrompt)
                        }
                        model.generateContent(promptContent).text?.trim().orEmpty()
                    }
                }
                explanationText = result.ifBlank { "I could not read text clearly. Please take a sharper photo in good light." }
                onSpeak(explanationText.take(280))
            } catch (e: Exception) {
                explanationText = "Analysis error: ${e.localizedMessage}"
            } finally {
                isAnalyzing = false
            }
        }
    }

    // Zero-permission Android Photo Picker (Play-policy compliant!)
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val bmp = withContext(Dispatchers.IO) {
                    try {
                        context.contentResolver.openInputStream(uri)?.use { stream ->
                            val decoded = BitmapFactory.decodeStream(stream)
                            decoded?.let { scaleBitmapMax(it, 1024) }
                        }
                    } catch (_: Exception) {
                        null
                    }
                }
                if (bmp != null) {
                    studyBitmap = bmp
                    analyzePageBitmap(bmp)
                }
            }
        }
    }

    // Quick camera snapshot launcher
    val cameraSnapshotLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bmp: Bitmap? ->
        if (bmp != null) {
            studyBitmap = bmp
            analyzePageBitmap(bmp)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = Color(0xFF141B38),
            border = BorderStroke(1.2.dp, NeonCyan.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = when (uiLanguage.lowercase()) {
                        "bn" -> "বই বা হোমওয়ার্কের ছবি তোলো — বৃষ্টি সহজ করে বুঝিয়ে দেবে!"
                        "en" -> "Snap a textbook or homework page — Brsti reads & explains step-by-step!"
                        else -> "किताब या होमवर्क की फोटो लो — बृष्टि आसान भाषा में समझाएगी!"
                    },
                    fontFamily = PlusJakartaSansFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.5.sp,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { cameraSnapshotLauncher.launch(null) },
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("edu_camera_snap_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = ObsidianDeep)
                    ) {
                        Icon(Icons.Rounded.CameraAlt, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Camera", fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("edu_gallery_pick_button"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.2.dp, EmeraldPulse)
                    ) {
                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, tint = EmeraldPulse)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Photo", color = EmeraldPulse, fontWeight = FontWeight.Bold)
                    }
                }

                studyBitmap?.let { bmp ->
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "Selected study page",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(14.dp))
                    )
                }

                if (isAnalyzing) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(color = NeonCyan, strokeWidth = 2.5.dp, modifier = Modifier.size(22.dp))
                        Text(
                            text = "Brsti is reading the page & preparing step-by-step explanation...",
                            fontFamily = PlusJakartaSansFontFamily,
                            fontSize = 12.5.sp,
                            color = NeonCyan
                        )
                    }
                }

                if (explanationText.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFF0E1530),
                        border = BorderStroke(1.dp, EmeraldPulse.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Brsti's Step-by-Step Guide",
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.5.sp,
                                    color = EmeraldPulse
                                )
                                IconButton(onClick = { onSpeak(explanationText.take(300)) }) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                        contentDescription = "Read explanation",
                                        tint = NeonCyan
                                    )
                                }
                            }
                            Text(
                                text = explanationText,
                                fontFamily = PlusJakartaSansFontFamily,
                                fontSize = 13.5.sp,
                                lineHeight = 21.sp,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun scaleBitmapMax(src: Bitmap, maxDim: Int): Bitmap {
    val w = src.width
    val h = src.height
    if (w <= maxDim && h <= maxDim) return src
    val scale = maxDim.toFloat() / maxOf(w, h).toFloat()
    return Bitmap.createScaledBitmap(src, (w * scale).toInt().coerceAtLeast(1), (h * scale).toInt().coerceAtLeast(1), true)
}

private fun generateMathQuestion(schoolClass: String, topic: String): MathPracticeQuestion {
    val level = when (schoolClass) {
        "Nursery" -> 1
        "Class 1", "Class 2" -> 2
        "Class 3", "Class 4", "Class 5" -> 3
        "Class 6", "Class 7" -> 4
        else -> 5
    }
    val rng = Random(System.nanoTime())
    return when (topic) {
        "Counting" -> {
            val n = rng.nextInt(2, 12 * level)
            val ans = n + 1
            buildNumericQuestion("What number comes right after $n?", ans, "Counting forward by 1 after $n gives $ans.")
        }
        "Subtraction" -> {
            val max = 10 * level + 5
            val a = rng.nextInt(5, max)
            val b = rng.nextInt(1, a)
            buildNumericQuestion("$a − $b = ?", a - b, "Subtracting $b from $a leaves ${a - b}.")
        }
        "Multiplication" -> {
            val a = rng.nextInt(2, 5 + level * 2)
            val b = rng.nextInt(2, 6 + level)
            buildNumericQuestion("$a × $b = ?", a * b, "$a groups of $b equals ${a * b}.")
        }
        "Division" -> {
            val b = rng.nextInt(2, 5 + level)
            val q = rng.nextInt(2, 6 + level * 2)
            val a = b * q
            buildNumericQuestion("$a ÷ $b = ?", q, "Since $b × $q = $a, dividing $a by $b gives $q.")
        }
        "Fractions" -> {
            val den = listOf(4, 5, 6, 8, 10).random(rng)
            val n1 = rng.nextInt(1, den / 2 + 1)
            val n2 = rng.nextInt(1, den - n1)
            val sum = n1 + n2
            val correct = "$sum/$den"
            val opts = listOf(correct, "${sum + 1}/$den", "$sum/${den * 2}", "${(sum - 1).coerceAtLeast(1)}/$den").distinct().shuffled(rng)
            MathPracticeQuestion(
                prompt = "$n1/$den + $n2/$den = ?",
                options = if (opts.size == 4) opts else listOf(correct, "1/$den", "${den - 1}/$den", "1").distinct().take(4),
                correctOption = correct,
                explanation = "With the same denominator $den, add numerators: $n1 + $n2 = $sum, so the answer is $correct."
            )
        }
        "Geometry" -> {
            val side = rng.nextInt(3, 8 + level * 2)
            val perim = side * 4
            buildNumericQuestion(
                "A square has side length $side cm. What is its perimeter?",
                perim,
                "A square has 4 equal sides, so Perimeter = 4 × $side = $perim cm."
            )
        }
        "Algebra" -> {
            val x = rng.nextInt(2, 8 + level * 2)
            val add = rng.nextInt(3, 12)
            val total = x + add
            buildNumericQuestion(
                "Solve for x:  x + $add = $total",
                x,
                "Subtract $add from both sides: x = $total − $add = $x."
            )
        }
        else -> {
            val max = 9 * level + 6
            val a = rng.nextInt(2, max)
            val b = rng.nextInt(2, max)
            buildNumericQuestion("$a + $b = ?", a + b, "Adding $a and $b together gives ${a + b}.")
        }
    }
}

private fun buildNumericQuestion(prompt: String, ans: Int, explanation: String): MathPracticeQuestion {
    val set = linkedSetOf(ans)
    val offsets = listOf(-3, -2, -1, 1, 2, 3, 4, 5).shuffled()
    for (d in offsets) {
        if (set.size >= 4) break
        val candidate = (ans + d).coerceAtLeast(0)
        if (candidate != ans) set.add(candidate)
    }
    return MathPracticeQuestion(
        prompt = prompt,
        options = set.map { it.toString() }.shuffled(),
        correctOption = ans.toString(),
        explanation = explanation
    )
}
