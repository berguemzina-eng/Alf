package com.ninas.alifba

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class Word(val emoji: String, val name: String)
class WordCat(val title: String, val emoji: String, val words: List<Word>)

val WORDCATS = listOf(
    WordCat("الحَيَوَانَات", "🐰", listOf(
        Word("🐰", "أَرْنَب"), Word("🦁", "أَسَد"), Word("🐘", "فِيل"), Word("🦒", "زَرَافَة"), Word("🐴", "حِصَان"),
        Word("🐄", "بَقَرَة"), Word("🐑", "خَرُوف"), Word("🐪", "جَمَل"), Word("🐱", "قِطَّة"), Word("🐶", "كَلْب"),
        Word("🐔", "دَجَاجَة"), Word("🦆", "بَطَّة"), Word("🐟", "سَمَكَة"), Word("🦋", "فَرَاشَة"), Word("🐝", "نَحْلَة"),
        Word("🕊️", "حَمَامَة"), Word("🐢", "سُلَحْفَاة"), Word("🐒", "قِرْد"), Word("🐻", "دُبّ"), Word("🦊", "ثَعْلَب")
    )),
    WordCat("الفَوَاكِه", "🍎", listOf(
        Word("🍎", "تُفَّاحَة"), Word("🍌", "مَوْزَة"), Word("🍇", "عِنَب"), Word("🍊", "بُرْتُقَالَة"), Word("🍓", "فَرَاوْلَة"),
        Word("🍉", "بِطِّيخَة"), Word("🍋", "لَيْمُونَة"), Word("🍑", "خَوْخَة"), Word("🍐", "كُمَّثْرَى"), Word("🍍", "أَنَنَاس"),
        Word("🍒", "كَرَز"), Word("🌴", "نَخْلَة")
    )),
    WordCat("الخُضْرَوَات", "🥕", listOf(
        Word("🥕", "جَزَرَة"), Word("🍅", "طَمَاطِم"), Word("🥔", "بَطَاطَا"), Word("🌽", "ذُرَة"), Word("🥒", "خِيَار"),
        Word("🧅", "بَصَلَة"), Word("🧄", "ثُومَة"), Word("🌶️", "فُلْفُل"), Word("🍆", "بَاذِنْجَان"), Word("🥦", "بَرُوكْلِي")
    )),
    WordCat("الطَّبِيعَة", "🌈", listOf(
        Word("☀️", "شَمْس"), Word("🌙", "قَمَر"), Word("⭐", "نَجْمَة"), Word("☁️", "سَحَابَة"), Word("🌧️", "مَطَر"),
        Word("🌳", "شَجَرَة"), Word("🌹", "وَرْدَة"), Word("⛰️", "جَبَل"), Word("🌊", "بَحْر"), Word("🔥", "نَار"),
        Word("❄️", "ثَلْج"), Word("🌈", "قَوْسُ قُزَح")
    )),
    WordCat("وَسَائِلُ النَّقْل", "🚗", listOf(
        Word("🚗", "سَيَّارَة"), Word("🚌", "حَافِلَة"), Word("🚆", "قِطَار"), Word("✈️", "طَائِرَة"), Word("🚢", "سَفِينَة"),
        Word("🚲", "دَرَّاجَة"), Word("🚀", "صَارُوخ"), Word("⛵", "مَرْكَب")
    )),
    WordCat("أَشْيَاءُ حَوْلَنَا", "🏠", listOf(
        Word("🏠", "بَيْت"), Word("📖", "كِتَاب"), Word("✏️", "قَلَم"), Word("⏰", "سَاعَة"), Word("⚽", "كُرَة"),
        Word("🔑", "مِفْتَاح"), Word("📱", "هَاتِف"), Word("🚪", "بَاب"), Word("🪑", "كُرْسِيّ"), Word("🎈", "بَالُون")
    )),
    WordCat("إِسْلَامِيَّة", "🕌", listOf(
        Word("🕌", "مَسْجِد"), Word("🕋", "كَعْبَة"), Word("📖", "مُصْحَف"), Word("🌙", "هِلَال"), Word("📿", "مِسْبَحَة")
    )),
    WordCat("جِسْمِي", "🧍", listOf(
        Word("👁️", "عَيْن"), Word("👂", "أُذُن"), Word("👃", "أَنْف"), Word("👄", "فَم"), Word("✋", "يَد"),
        Word("🦶", "قَدَم"), Word("🦷", "سِنّ"), Word("👅", "لِسَان"), Word("🦵", "رُكْبَة"), Word("💪", "ذِرَاع")
    )),
    WordCat("عَائِلَتِي", "👨‍👩‍👧", listOf(
        Word("👨", "أَب"), Word("👩", "أُمّ"), Word("👴", "جَدّ"), Word("👵", "جَدَّة"), Word("👦", "وَلَد"),
        Word("👧", "بِنْت"), Word("👶", "رَضِيع")
    )),
    WordCat("المِهَن", "👨‍⚕️", listOf(
        Word("👨‍⚕️", "طَبِيب"), Word("👩‍🏫", "مُعَلِّمَة"), Word("👨‍🍳", "طَبَّاخ"), Word("👨‍🚒", "إِطْفَائِيّ"),
        Word("👮", "شُرْطِيّ"), Word("👨‍🌾", "فَلَّاح"), Word("🧑‍✈️", "طَيَّار")
    )),
    WordCat("الأَشْكَال", "🔷", listOf(
        Word("⭕", "دَائِرَة"), Word("🟦", "مُرَبَّع"), Word("🔺", "مُثَلَّث"), Word("❤️", "قَلْب"), Word("🔶", "مُعَيَّن")
    )),
    WordCat("الطَّعَام", "🍞", listOf(
        Word("🍞", "خُبْز"), Word("🥛", "حَلِيب"), Word("🧀", "جُبْن"), Word("🥚", "بَيْضَة"), Word("🍯", "عَسَل"),
        Word("🍚", "أُرْز"), Word("🍪", "بِسْكُوِيت"), Word("🍰", "كَعْكَة"), Word("🍵", "شَاي"), Word("🍗", "دَجَاج")
    )),
    WordCat("المَلَابِس", "👕", listOf(
        Word("👕", "قَمِيص"), Word("👖", "سِرْوَال"), Word("👗", "فُسْتَان"), Word("🧦", "جَوْرَب"), Word("👟", "حِذَاء"),
        Word("🧢", "قُبَّعَة"), Word("🧥", "مِعْطَف"), Word("🧣", "وِشَاح"), Word("🧤", "قُفَّازَات")
    )),
    WordCat("المَدْرَسَة", "🎒", listOf(
        Word("🎒", "حَقِيبَة"), Word("📐", "مِسْطَرَة"), Word("✂️", "مِقَصّ"), Word("📒", "دَفْتَر"), Word("🖍️", "أَقْلَامُ تَلْوِين"),
        Word("🏫", "مَدْرَسَة"), Word("🔬", "مِجْهَر")
    ))
)

val ALL_WORDS: List<Word> = WORDCATS.flatMap { it.words }
val CAT_COLORS = listOf(Rose, Green, Orange, Blue, Teal, Brown, Plum)

@Composable
fun WordsScreen(open: (Int) -> Unit) {
    MLazyGrid(GridCells.Fixed(UiPrefs.cols(2)), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp), memKey = "words") {
        itemsIndexed(WORDCATS) { i, c ->
            Tile(c.emoji, c.title, CAT_COLORS[i % CAT_COLORS.size], Modifier.aspectRatio(1.05f), chip = 92.dp, emojiSize = 54.sp, labelSize = 22.sp) { open(i) }
        }
    }
}

@Composable
fun WordViewerScreen(c: Int, say: (String) -> Unit, win: () -> Unit) {
    val cat = WORDCATS[c]
    var i by remember { mutableIntStateOf(0) }
    val w = cat.words[i]
    LaunchedEffect(c, i) { say(w.name) }
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("${i + 1} / ${cat.words.size}", fontSize = 16.sp, color = Color.Gray)
        Box(
            Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(36.dp)).background(Color.White)
                .border(4.dp, Gold, RoundedCornerShape(36.dp)).focusClick { say(w.name) },
            contentAlignment = Alignment.Center
        ) {
            Bouncy(w.emoji, 190)
        }
        Text(w.name, fontSize = 46.sp, fontWeight = FontWeight.Bold, color = Plum, textAlign = TextAlign.Center)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Pill("السَّابِق", Slate) { i = (i + cat.words.size - 1) % cat.words.size }
            Pill(listenLabel(), Teal) { say(w.name) }
            Pill("التَّالِي", Rose) {
                if (i == cat.words.size - 1) { win(); say(praise()) }
                i = (i + 1) % cat.words.size
            }
        }
    }
}

@Composable
fun WordQuizScreen(say: (String) -> Unit, win: () -> Unit) {
    var round by remember { mutableIntStateOf(0) }
    val game = remember(round) {
        val t = ALL_WORDS.random()
        val others = ALL_WORDS.filter { it.emoji != t.emoji }.shuffled().take(2)
        t to (others + t).shuffled()
    }
    val target = game.first
    var wrong by remember(round) { mutableStateOf(setOf<String>()) }
    val q = "أَيْنَ. ${target.name}"
    LaunchedEffect(round) { say(q) }
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("أَيْنَ ${target.name}؟", fontSize = 38.sp, fontWeight = FontWeight.Bold, color = Plum, textAlign = TextAlign.Center)
        Pill(listenLabel()) { say(q) }
        for (w in game.second) {
            Box(
                Modifier.fillMaxWidth().weight(1f).alpha(if (w.emoji in wrong) 0.25f else 1f)
                    .clip(RoundedCornerShape(28.dp)).background(Color.White)
                    .border(if (wrong.size >= 2 && w.emoji == target.emoji) 7.dp else 3.dp, if (wrong.size >= 2 && w.emoji == target.emoji) Green else Gold, RoundedCornerShape(28.dp))
                    .focusClick {
                        if (w.emoji == target.emoji) {
                            win(); say("${target.name}. ${praise()}"); round += 1
                        } else {
                            wrong = wrong + w.emoji; Mistakes.add('W', target.emoji); say(retry())
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(w.emoji, fontSize = 90.sp)
            }
        }
    }
}

@Composable
fun WriteWordScreen(say: (String) -> Unit, win: () -> Unit) {
    var i by remember { mutableIntStateOf((0 until ALL_WORDS.size).random()) }
    var clear by remember { mutableIntStateOf(0) }
    val w = ALL_WORDS[i]
    val plain = w.name.filter { it !in '\u064B'..'\u0652' && it != '\u0670' }
    LaunchedEffect(i) { say(w.name) }
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Bouncy(w.emoji, 90)
        Box(
            Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(32.dp)).background(Color.White).border(4.dp, Gold, RoundedCornerShape(32.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text(plain, fontSize = 80.sp, color = Color(0xFFEADFEE), fontWeight = FontWeight.Bold)
            key(clear, i) { DrawPad(Rose) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Pill(listenLabel()) { say(w.name) }
            Pill("🗑️ مسح") { clear += 1 }
            Pill("✅ تَمَّ", Rose) { win(); say(praise()); clear += 1; i = (i + 1) % ALL_WORDS.size }
        }
    }
}
