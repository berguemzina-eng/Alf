package com.ninas.alifba

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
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

// ألعاب إضافية: الأيام والفصول والشهور، المشاعر، الألغاز

private class TQ(val prompt: String, val big: String, val answer: String, val options: List<String>)

private val DAY_NAMES = listOf("الأَحَد", "الإِثْنَيْن", "الثُّلَاثَاء", "الأَرْبِعَاء", "الخَمِيس", "الجُمُعَة", "السَّبْت")
private val SEASONS = listOf("الرَّبِيع", "الصَّيْف", "الخَرِيف", "الشِّتَاء")
private val HIJRI = listOf("مُحَرَّم", "صَفَر", "رَبِيعٌ الأَوَّل", "رَبِيعٌ الثَّانِي", "جُمَادَى الأُولَى", "جُمَادَى الآخِرَة", "رَجَب", "شَعْبَان", "رَمَضَان", "شَوَّال", "ذُو القَعْدَة", "ذُو الحِجَّة")

private val SEASON_QS = listOf(
    "فِي أَيِّ فَصْلٍ يَشْتَدُّ الحَرّ؟" to "الصَّيْف",
    "فِي أَيِّ فَصْلٍ تُزْهِرُ الأَشْجَار؟" to "الرَّبِيع",
    "فِي أَيِّ فَصْلٍ تَسْقُطُ أَوْرَاقُ الأَشْجَار؟" to "الخَرِيف",
    "فِي أَيِّ فَصْلٍ يَنْزِلُ الثَّلْج؟" to "الشِّتَاء"
)

private val MONTH_QS = listOf(
    "فِي أَيِّ شَهْرٍ نَصُوم؟" to "رَمَضَان",
    "فِي أَيِّ شَهْرٍ يَكُونُ عِيدُ الفِطْر؟" to "شَوَّال",
    "مَا الشَّهْرُ الأَوَّلُ فِي السَّنَةِ الهِجْرِيَّة؟" to "مُحَرَّم",
    "فِي أَيِّ شَهْرٍ يَكُونُ الحَجّ؟" to "ذُو الحِجَّة"
)

private val FEELINGS = listOf(
    "😊" to "الفَرَح", "😢" to "الحُزْن", "😠" to "الغَضَب", "😨" to "الخَوْف",
    "😴" to "التَّعَب", "😲" to "الدَّهْشَة", "🥰" to "الحُبّ", "😳" to "الخَجَل"
)

private val FEEL_SITUATIONS = listOf(
    "حِينَ أَلْعَبُ مَعَ أَصْدِقَائِي" to "الفَرَح",
    "حِينَ تَضِيعُ لُعْبَتِي" to "الحُزْن",
    "حِينَ أَسْمَعُ صَوْتًا قَوِيًّا فِي اللَّيْل" to "الخَوْف",
    "حِينَ يَأْخُذُ أَخِي لُعْبَتِي بِلَا إِذْن" to "الغَضَب",
    "حِينَ أَجْرِي كَثِيرًا" to "التَّعَب",
    "حِينَ أَرَى قَوْسَ قُزَحٍ فَجْأَة" to "الدَّهْشَة",
    "حِينَ تَحْضُنُنِي أُمِّي" to "الحُبّ"
)

private fun mix(answer: String, pool: List<String>, n: Int = 2): List<String> =
    ((pool - answer).shuffled().take(n) + answer).shuffled()

private fun daysQ(): TQ {
    return when ((0..3).random()) {
        0, 1 -> {
            val i = (0..6).random()
            val after = (0..1).random() == 0
            val ans = DAY_NAMES[(i + (if (after) 1 else 6)) % 7]
            val p = if (after) "مَا اليَوْمُ بَعْدَ ${DAY_NAMES[i]}؟" else "مَا اليَوْمُ قَبْلَ ${DAY_NAMES[i]}؟"
            TQ(p, "🗓️", ans, mix(ans, DAY_NAMES - DAY_NAMES[i]))
        }
        2 -> {
            val (q, a) = SEASON_QS.random()
            TQ(q, "🍂", a, mix(a, SEASONS, 3))
        }
        else -> {
            val (q, a) = MONTH_QS.random()
            TQ(q, "🌙", a, mix(a, HIJRI))
        }
    }
}

private fun feelQ(): TQ {
    val names = FEELINGS.map { it.second }
    return if ((0..1).random() == 0) {
        val (e, n) = FEELINGS.random()
        TQ("مَاذَا يَشْعُرُ هَذَا الوَجْه؟", e, n, mix(n, names))
    } else {
        val (s, n) = FEEL_SITUATIONS.random()
        TQ("بِمَاذَا أَشْعُرُ $s؟", "🤔", n, mix(n, names))
    }
}

private val OPT_COLORS = listOf(Teal, Orange, Blue, Rose)

@Composable
private fun TextQuiz(say: (String) -> Unit, win: () -> Unit, make: () -> TQ) {
    var round by remember { mutableIntStateOf(0) }
    val q = remember(round) { make() }
    var wrong by remember(round) { mutableStateOf(setOf<String>()) }
    LaunchedEffect(round) { say(q.prompt) }
    Column(
        Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(q.big, fontSize = 80.sp)
        Text(q.prompt, fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Plum, textAlign = TextAlign.Center)
        Pill(listenLabel()) { say(q.prompt) }
        q.options.forEachIndexed { k, o ->
            val hint = wrong.size >= 2 && o == q.answer
            Box(
                Modifier.fillMaxWidth(0.9f).height(70.dp).alpha(if (o in wrong) 0.25f else 1f)
                    .clip(RoundedCornerShape(24.dp)).background(OPT_COLORS[k % OPT_COLORS.size])
                    .border(if (hint) 7.dp else 0.dp, Green, RoundedCornerShape(24.dp))
                    .clickable {
                        if (o == q.answer) {
                            win(); say("$o. ${praise()}"); round += 1
                        } else {
                            wrong = wrong + o; say(retry())
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(o, fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Color.White, textAlign = TextAlign.Center)
            }
        }
    }
}

@Composable
fun DayGameScreen(say: (String) -> Unit, win: () -> Unit) = TextQuiz(say, win) { daysQ() }

@Composable
fun FeelGameScreen(say: (String) -> Unit, win: () -> Unit) = TextQuiz(say, win) { feelQ() }


private class FiqhQ(val p: String, val e: String, val a: String, val w: List<String>)

private val FIQH_QS = listOf(
    FiqhQ("كَمْ فَرِيضَةً فِي الوُضُوءِ عِنْدَ المَالِكِيَّة؟", "💧", "سَبْع", listOf("أَرْبَع", "خَمْس", "تِسْع")),
    FiqhQ("مَنْ هُوَ إِمَامُ المَدِينَة؟", "🧓", "مَالِكُ بْنُ أَنَس", listOf("أَبُو حَنِيفَة", "الشَّافِعِيّ", "أَحْمَدُ بْنُ حَنْبَل")),
    FiqhQ("مَا اسْمُ كِتَابِ الإِمَامِ مَالِك؟", "📚", "المُوَطَّأ", listOf("الأُمّ", "المُسْنَد", "الرِّسَالَة")),
    FiqhQ("مَا اسْمُ الكِتَابِ الصَّغِيرِ لِابْنِ عَاشِر؟", "📖", "المُرْشِدُ المُعِين", listOf("المُوَطَّأ", "رِيَاضُ الصَّالِحِين", "الأَرْبَعُونَ النَّوَوِيَّة")),
    FiqhQ("لَمْ أَجِدِ المَاء، مَاذَا أَفْعَل؟", "🏜️", "أَتَيَمَّم", listOf("أَتْرُكُ الصَّلَاة", "أَنْتَظِرُ الغَد", "أَتَوَضَّأُ بِالعَصِير")),
    FiqhQ("مَا الَّذِي يَنْقُضُ الوُضُوء؟", "⚠️", "النَّوْمُ الثَّقِيل", listOf("المَشْي", "الابْتِسَامَة", "غَسْلُ اليَدَيْن")),
    FiqhQ("مِنْ فَرَائِضِ الغُسْل", "🚿", "تَعْمِيمُ الجَسَد", listOf("لُبْسُ الجَدِيد", "قِرَاءَةُ القُرْآن", "أَكْلُ التَّمْر")),
    FiqhQ("كَمْ تَكْبِيرَةً فِي صَلَاةِ الجِنَازَة؟", "🕊️", "أَرْبَع", listOf("اثْنَتَان", "ثَلَاث", "سِتّ")),
    FiqhQ("هَلْ فِي صَلَاةِ الجِنَازَةِ سُجُود؟", "🧎", "لَا", listOf("نَعَم", "سَجْدَتَان")),
    FiqhQ("كَمْ رَكْعَةً فِي صَلَاةِ العِيد؟", "🕌", "رَكْعَتَان", listOf("أَرْبَع", "ثَلَاث", "وَاحِدَة")),
    FiqhQ("هَلْ لِصَلَاةِ العِيدِ أَذَان؟", "📢", "لَا", listOf("نَعَم", "أَذَانَان")),
    FiqhQ("مَاذَا نَقُولُ لِلنَّاسِ فِي العِيد؟", "🎉", "تَقَبَّلَ اللَّهُ مِنَّا", listOf("صَبَاحُ الخَيْر", "مَعَ السَّلَامَة")),
    FiqhQ("مَاذَا آكُلُ قَبْلَ صَلَاةِ عِيدِ الفِطْر؟", "🌴", "تَمَرَات", listOf("لَحْمًا", "سَمَكًا", "جُبْنًا")),
    FiqhQ("كَمْ مِقْدَارُ الزَّكَاةِ فِي المَالِ بِالمِئَة؟", "💰", "اثْنَانِ وَنِصْف", listOf("عَشَرَة", "خَمْسُون", "وَاحِد")),
    FiqhQ("مَا حُكْمُ الغِشِّ فِي البَيْع؟", "🚫", "حَرَام", listOf("مُبَاح", "وَاجِب", "مَنْدُوب")),
    FiqhQ("وَجَدْتُ شَيْئًا ضَائِعًا، مَاذَا أَفْعَل؟", "🔎", "أُسَلِّمُهُ لِكَبِير", listOf("آخُذُه", "أَرْمِيه", "أُخْفِيه")),
    FiqhQ("أَيُّ هَذِهِ البُيُوعِ حَلَال؟", "🛒", "بَيْعُ التَّرَاضِي", listOf("الرِّبَا", "الغِشّ", "السَّرِقَة")),
    FiqhQ("كَيْفَ يُوضَعُ المَيِّتُ فِي القَبْر؟", "🪦", "عَلَى جَنْبِهِ الأَيْمَن", listOf("عَلَى بَطْنِه", "جَالِسًا")),
    FiqhQ("مَا حُكْمُ الصِّيَامِ فِي رَمَضَان؟", "🌙", "فَرْض", listOf("مُبَاح", "مَكْرُوه", "سُنَّة"))
)

@Composable
fun FiqhGameScreen(say: (String) -> Unit, win: () -> Unit) = TextQuiz(say, win) {
    val f = FIQH_QS.random()
    TQ(f.p, f.e, f.a, mix(f.a, f.w))
}

// ألغاز: وصف ثم اختيار الصورة الصحيحة
private val RIDDLES = listOf(
    "أَنَا فَاكِهَةٌ صَفْرَاءُ طَوِيلَة. مَنْ أَنَا؟" to "مَوْزَة",
    "أَنَا أُضِيءُ السَّمَاءَ فِي النَّهَار. مَنْ أَنَا؟" to "شَمْس",
    "أَنَا أَطِيرُ وَأَصْنَعُ العَسَل. مَنْ أَنَا؟" to "نَحْلَة",
    "أَنَا أَسِيرُ عَلَى السِّكَّةِ الحَدِيدِيَّة. مَنْ أَنَا؟" to "قِطَار",
    "أَنَا حَيَوَانٌ طَوِيلُ العُنُق. مَنْ أَنَا؟" to "زَرَافَة",
    "أَنَا أَسْبَحُ فِي المَاء. مَنْ أَنَا؟" to "سَمَكَة",
    "أَنَا أَطِيرُ فِي السَّمَاءِ وَأَحْمِلُ المُسَافِرِين. مَنْ أَنَا؟" to "طَائِرَة",
    "أَظْهَرُ بَعْدَ المَطَرِ بِأَلْوَانٍ جَمِيلَة. مَنْ أَنَا؟" to "قَوْسُ قُزَح",
    "نَقْرَأُ فِيَّ، وَأَنَا مَكْتُوبٌ بِالحُرُوف. مَنْ أَنَا؟" to "كِتَاب",
    "أَضِيءُ فِي اللَّيْلِ وَيَتَغَيَّرُ شَكْلِي. مَنْ أَنَا؟" to "قَمَر",
    "نُصَلِّي فِيَّ وَنَسْمَعُ الأَذَان. مَنْ أَنَا؟" to "مَسْجِد",
    "أَنَا كَبِيرٌ وَلِي خُرْطُومٌ طَوِيل. مَنْ أَنَا؟" to "فِيل",
    "أَنَا خَضْرَاءُ مِنَ الخَارِجِ وَحَمْرَاءُ مِنَ الدَّاخِل. مَنْ أَنَا؟" to "بِطِّيخَة",
    "أُسْتَعْمَلُ لِلْكِتَابَة. مَنْ أَنَا؟" to "قَلَم",
    "أُخْبِرُكَ كَمِ الوَقْت. مَنْ أَنَا؟" to "سَاعَة",
    "أَنَا أَصْفَرُ الثَّمَرِ وَحَامِضُ الطَّعْم. مَنْ أَنَا؟" to "لَيْمُونَة"
)

@Composable
fun RiddleGameScreen(say: (String) -> Unit, win: () -> Unit) {
    val bank = remember { RIDDLES.mapNotNull { (q, a) -> ALL_WORDS.firstOrNull { it.name == a }?.let { q to it } } }
    var round by remember { mutableIntStateOf(0) }
    val game = remember(round) {
        val (q, w) = bank.random()
        val others = ALL_WORDS.filter { it.emoji != w.emoji }.shuffled().take(2)
        Triple(q, w, (others + w).shuffled())
    }
    var wrong by remember(round) { mutableStateOf(setOf<String>()) }
    LaunchedEffect(round) { say(game.first) }
    Column(
        Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("🧠", fontSize = 64.sp)
        Text(game.first, fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Plum, textAlign = TextAlign.Center)
        Pill(listenLabel()) { say(game.first) }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            for (w in game.third) {
                Column(
                    Modifier.weight(1f).aspectRatio(1f).alpha(if (w.emoji in wrong) 0.25f else 1f)
                        .clip(RoundedCornerShape(24.dp)).background(Color.White)
                        .border(if (wrong.size >= 2 && w === game.second) 7.dp else 2.dp, if (wrong.size >= 2 && w === game.second) Green else Gold, RoundedCornerShape(24.dp))
                        .clickable {
                            if (w === game.second) {
                                win(); say("${w.name}. ${praise()}"); round += 1
                            } else {
                                wrong = wrong + w.emoji; say(retry())
                            }
                        },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(w.emoji, fontSize = 52.sp)
                    Text(w.name, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Plum, textAlign = TextAlign.Center)
                }
            }
        }
    }
}

// مفاجأة اليوم: بطاقة تتغيّر كل يوم (معلومة أو دعاء أو لغز)
private val FACTS = listOf(
    "🐘" to "الفِيلُ أَكْبَرُ حَيَوَانٍ يَعِيشُ عَلَى اليَابِسَة",
    "🦒" to "الزَّرَافَةُ أَطْوَلُ حَيَوَانٍ فِي العَالَم",
    "🐋" to "الحُوتُ الأَزْرَقُ أَكْبَرُ حَيَوَانٍ فِي العَالَم",
    "🐙" to "الأُخْطُبُوطُ لَهُ ثَمَانِيَةُ أَذْرُع",
    "🐝" to "النَّحْلَةُ تَصْنَعُ العَسَلَ مِنْ رَحِيقِ الزُّهُور",
    "🌞" to "الشَّمْسُ نَجْمَةٌ تُعْطِينَا الضَّوْءَ وَالدِّفْء",
    "🌙" to "القَمَرُ يَدُورُ حَوْلَ الأَرْض",
    "📖" to "سُورَةُ الفَاتِحَةِ سَبْعُ آيَات",
    "📚" to "أَطْوَلُ سُورَةٍ فِي القُرْآنِ هِيَ سُورَةُ البَقَرَة",
    "🕌" to "الصَّلَوَاتُ الخَمْسُ: الفَجْرُ وَالظُّهْرُ وَالعَصْرُ وَالمَغْرِبُ وَالعِشَاء",
    "🧱" to "لِلْإِسْلَامِ خَمْسَةُ أَرْكَان",
    "📅" to "فِي السَّنَةِ اثْنَا عَشَرَ شَهْرًا، وَفِي الأُسْبُوعِ سَبْعَةُ أَيَّام",
    "🤲" to "دُعَاءُ اليَوْم: رَبِّ زِدْنِي عِلْمًا",
    "🍽️" to "نَقُولُ بِسْمِ اللَّهِ قَبْلَ الأَكْل، وَالحَمْدُ لِلَّهِ بَعْدَه",
    "😊" to "الكَلِمَةُ الطَّيِّبَةُ صَدَقَة"
)

@Composable
fun DailySurprise(say: (String) -> Unit) {
    val riddles = remember { RIDDLES.mapNotNull { (q, a) -> ALL_WORDS.firstOrNull { it.name == a }?.let { q to it } } }
    val total = FACTS.size + riddles.size
    val day = Progress.today()
    // نخلط الترتيب بخطوة أولية مع عدد المحتويات، فيتبدّل الصنف كل يوم
    val idx = (day * 7) % total
    var shown by remember(day) { mutableStateOf(false) }
    val isRiddle = idx >= FACTS.size
    Column(
        Modifier.fillMaxWidth().glass(20.dp, Color(0xFFE7F6EF))
            .clickable {
                if (isRiddle) {
                    val (q, w) = riddles[idx - FACTS.size]
                    if (!shown) { shown = true; say("${q}... ${w.name}") } else say(q)
                } else say(FACTS[idx].second)
            }.padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text("🎁 مُفَاجَأَةُ اليَوْم", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Green)
        if (isRiddle) {
            val (q, w) = riddles[idx - FACTS.size]
            Text("🧠 $q", fontSize = 18.sp, color = Plum, fontWeight = FontWeight.Bold)
            Text(if (shown) "${w.emoji}  ${w.name}" else "اضْغَطْ لِتَعْرِفَ الجَوَاب 👆", fontSize = 18.sp, color = Teal, fontWeight = FontWeight.Bold)
        } else {
            val (e, t) = FACTS[idx]
            Text("$e $t", fontSize = 18.sp, color = Plum, fontWeight = FontWeight.Bold)
        }
    }
}
