package com.ninas.alifba

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// لَعِبٌ مَعَ الوَالِدَيْن: سؤال أو تحدٍّ يقرؤه التطبيق، والطفلة تجيب بصوتها، والوالد يؤكد فتأخذ نجمة.
// kind 0 = سؤال (له جواب يراه الوالد فقط)، kind 1 = تحدٍّ حركي أو صوتي (صيغة للبنت وصيغة للولد)
class FamilyCard(val kind: Int, val emoji: String, val prompt: String, val answer: String = "", val promptBoy: String = "")

val FAMILY_CARDS = listOf(
    FamilyCard(0, "☝️", "مَنْ خَلَقَنَا؟", "اللَّهُ سُبْحَانَهُ وَتَعَالَى"),
    FamilyCard(0, "🕌", "كَمْ صَلَاةً نُصَلِّي فِي اليَوْم؟", "خَمْسُ صَلَوَات"),
    FamilyCard(0, "🌅", "مَا هِيَ أَوَّلُ صَلَاةٍ فِي اليَوْم؟", "صَلَاةُ الصُّبْح، وَتُسَمَّى الفَجْر"),
    FamilyCard(0, "📖", "مَا اسْمُ كِتَابِنَا؟", "القُرْآنُ الكَرِيم"),
    FamilyCard(0, "🌙", "مَا اسْمُ نَبِيِّنَا؟", "مُحَمَّدٌ ﷺ"),
    FamilyCard(0, "🕋", "أَيْنَ تَقَعُ الكَعْبَة؟", "فِي مَكَّةَ المُكَرَّمَة"),
    FamilyCard(0, "🍽️", "مَاذَا نَقُولُ قَبْلَ الأَكْل؟", "بِسْمِ اللَّه"),
    FamilyCard(0, "🥛", "مَاذَا نَقُولُ بَعْدَ الأَكْل؟", "الحَمْدُ لِلَّه"),
    FamilyCard(0, "😴", "مَاذَا نَقُولُ عِنْدَ النَّوْم؟", "بِاسْمِكَ اللَّهُمَّ أَمُوتُ وَأَحْيَا"),
    FamilyCard(0, "🤧", "مَاذَا نَقُولُ إِذَا عَطَسْنَا؟", "الحَمْدُ لِلَّه"),
    FamilyCard(0, "👋", "كَيْفَ نُسَلِّمُ عَلَى أَهْلِنَا؟", "السَّلَامُ عَلَيْكُم"),
    FamilyCard(0, "🚿", "بِمَاذَا نَبْدَأُ الصَّلَاة؟", "بِالوُضُوءِ ثُمَّ تَكْبِيرَةِ الإِحْرَام"),
    FamilyCard(0, "🌍", "كَمْ عَدَدُ أَرْكَانِ الإِسْلَام؟", "خَمْسَة: الشَّهَادَتَانِ، وَالصَّلَاةُ، وَالزَّكَاةُ، وَالصَّوْمُ، وَالحَجّ"),
    FamilyCard(0, "🌙", "فِي أَيِّ شَهْرٍ نَصُوم؟", "فِي شَهْرِ رَمَضَان"),
    FamilyCard(0, "🌱", "مَنْ هُوَ أَوَّلُ نَبِيّ؟", "آدَمُ عَلَيْهِ السَّلَام"),
    FamilyCard(0, "🚢", "مَنْ هُوَ النَّبِيُّ الَّذِي صَنَعَ السَّفِينَة؟", "نُوحٌ عَلَيْهِ السَّلَام"),
    FamilyCard(0, "🐋", "مَنْ هُوَ النَّبِيُّ الَّذِي ابْتَلَعَهُ الحُوت؟", "يُونُسُ عَلَيْهِ السَّلَام"),
    FamilyCard(0, "🔥", "مَنْ هُوَ النَّبِيُّ الَّذِي جَعَلَ اللَّهُ النَّارَ عَلَيْهِ بَرْدًا وَسَلَامًا؟", "إِبْرَاهِيمُ عَلَيْهِ السَّلَام"),
    FamilyCard(0, "🌈", "كَمْ لَوْنًا فِي قَوْسِ قُزَح؟", "سَبْعَةُ أَلْوَان"),
    FamilyCard(0, "🔢", "كَمْ أَصَابِعُ اليَدَيْنِ مَعًا؟", "عَشَرَة"),
    FamilyCard(0, "🅰️", "مَا هُوَ أَوَّلُ حَرْفٍ فِي الحُرُوفِ العَرَبِيَّة؟", "الأَلِف"),
    FamilyCard(0, "🌟", "مَاذَا نَفْعَلُ إِذَا أَخْطَأْنَا؟", "نَعْتَذِرُ وَنَسْتَغْفِرُ اللَّه"),
    FamilyCard(0, "👵", "كَيْفَ نُعَامِلُ وَالِدَيْنَا؟", "بِالإِحْسَانِ وَالأَدَب"),
    FamilyCard(0, "🤝", "مَاذَا نَفْعَلُ إِذَا رَأَيْنَا جَارَنَا مُحْتَاجًا؟", "نُسَاعِدُهُ"),
    FamilyCard(1, "🧼", "أَرِينِي كَيْفَ تَغْسِلِينَ يَدَيْكِ قَبْلَ الأَكْل.", promptBoy = "أَرِنِي كَيْفَ تَغْسِلُ يَدَيْكَ قَبْلَ الأَكْل."),
    FamilyCard(1, "🔴", "اِبْحَثِي فِي الغُرْفَةِ عَنْ شَيْءٍ أَحْمَر.", promptBoy = "اِبْحَثْ فِي الغُرْفَةِ عَنْ شَيْءٍ أَحْمَر."),
    FamilyCard(1, "🔢", "عُدِّي مِنْ وَاحِدٍ إِلَى عَشَرَةٍ بِصَوْتٍ عَالٍ.", promptBoy = "عُدَّ مِنْ وَاحِدٍ إِلَى عَشَرَةٍ بِصَوْتٍ عَالٍ."),
    FamilyCard(1, "🤲", "قُولِي دُعَاءَ الطَّعَامِ بِصَوْتِكِ.", promptBoy = "قُلْ دُعَاءَ الطَّعَامِ بِصَوْتِكَ."),
    FamilyCard(1, "🐱", "اِمْشِي كَالقِطَّةِ ثُمَّ قِفِي كَالشَّجَرَة.", promptBoy = "اِمْشِ كَالقِطِّ ثُمَّ قِفْ كَالشَّجَرَة."),
    FamilyCard(1, "🔍", "اِبْحَثِي عَنْ شَيْءٍ يَبْدَأُ بِحَرْفِ البَاء.", promptBoy = "اِبْحَثْ عَنْ شَيْءٍ يَبْدَأُ بِحَرْفِ البَاء."),
    FamilyCard(1, "😊", "اِبْتَسِمِي وَقُولِي لِأُمِّكِ كَلِمَةً طَيِّبَة.", promptBoy = "اِبْتَسِمْ وَقُلْ لِأُمِّكَ كَلِمَةً طَيِّبَة."),
    FamilyCard(1, "📖", "اِقْرَئِي مَا تَحْفَظِينَ مِنَ القُرْآن.", promptBoy = "اِقْرَأْ مَا تَحْفَظُ مِنَ القُرْآن."),
    FamilyCard(1, "🧸", "رَتِّبِي لُعَبَكِ فِي مَكَانِهَا.", promptBoy = "رَتِّبْ لُعَبَكَ فِي مَكَانِهَا."),
    FamilyCard(1, "🕊️", "قُولِي: سُبْحَانَ اللَّه، ثَلَاثَ مَرَّات.", promptBoy = "قُلْ: سُبْحَانَ اللَّه، ثَلَاثَ مَرَّات."),
    FamilyCard(1, "🌙", "اُرْسُمِي هِلَالًا بِإِصْبَعِكِ فِي الهَوَاء.", promptBoy = "اُرْسُمْ هِلَالًا بِإِصْبَعِكَ فِي الهَوَاء."),
    FamilyCard(1, "🤗", "عَانِقِي مَنْ تُحِبِّينَ وَقُولِي: أُحِبُّكُم.", promptBoy = "عَانِقْ مَنْ تُحِبُّ وَقُلْ: أُحِبُّكُم.")
)

@Composable
fun FamilyPlayScreen(say: (String) -> Unit, win: () -> Unit) {
    var order by remember { mutableStateOf(FAMILY_CARDS.indices.shuffled()) }
    var pos by remember { mutableIntStateOf(0) }
    var showAnswer by remember { mutableStateOf(false) }
    val c = FAMILY_CARDS[order[pos]]
    val prompt = if (c.kind == 1 && !Cfg.girl && c.promptBoy.isNotEmpty()) c.promptBoy else c.prompt
    LaunchedEffect(pos, order) {
        showAnswer = false
        say(prompt)
    }
    val next: () -> Unit = {
        if (pos + 1 >= order.size) {
            order = FAMILY_CARDS.indices.shuffled()
            pos = 0
        } else pos += 1
    }
    Column(
        Modifier.fillMaxSize().vScroll(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            if (c.kind == 0) "❓ سُؤَال" else "🎯 تَحَدٍّ",
            fontSize = 22.sp, fontWeight = FontWeight.Bold, color = if (c.kind == 0) Teal else Orange
        )
        Text(c.emoji, fontSize = 84.sp)
        Column(
            Modifier.fillMaxWidth().glass(24.dp).padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(prompt, fontSize = 28.sp, lineHeight = 44.sp, fontWeight = FontWeight.Bold, color = Plum, textAlign = TextAlign.Center)
        }
        if (c.kind == 0) {
            if (showAnswer) {
                Text("الجَوَابُ: ${c.answer}", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Green, textAlign = TextAlign.Center)
            } else {
                Pill("👀 الجَوَابُ لِلْوَالِد", Slate) { showAnswer = true }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Pill(listenLabel()) { say(prompt) }
            Pill(if (Cfg.girl) "✅ أَحْسَنَتْ" else "✅ أَحْسَنَ", Green) { win(); next() }
            Pill("➡ التَّالِي", Slate) { next() }
        }
        Text(
            "الوَالِدُ يَسْمَعُ الإِجَابَةَ، ثُمَّ يَضْغَطُ «أَحْسَنَ» لِيَأْخُذَ الطِّفْلُ نَجْمَة",
            Modifier.padding(horizontal = 12.dp), fontSize = 15.sp, color = Muted, textAlign = TextAlign.Center
        )
    }
}
