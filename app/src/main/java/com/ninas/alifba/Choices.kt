package com.ninas.alifba

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// «مَاذَا أَفْعَل؟»: مواقف من الحياة اليومية، والطفلة تختار التصرف الأجمل، وتسمع النتيجة.

private class ChOpt(val emoji: String, val text: String, val good: Boolean, val result: String)
private class ChScene(val emoji: String, val text: String, val opts: List<ChOpt>)

private val CH_SCENES = listOf(
    ChScene("👛", "وَجَدْتُ مَحْفَظَةً فِي الحَدِيقَة، وَفِيهَا نُقُود. مَاذَا أَفْعَل؟", listOf(
        ChOpt("🤫", "آخُذُ النُّقُودَ وَأَسْكُت", false, "هَذَا لَيْسَ مِلْكِي. الأَمَانَةُ وَاجِبَة، وَاللَّهُ يَرَانِي"),
        ChOpt("👨‍👩‍👧", "أُعْطِيهَا لِوَالِدِي لِيُعِيدَهَا لِصَاحِبِهَا", true, "تَصَرُّفٌ جَمِيل! الأَمِينُ يُحِبُّهُ اللَّه، وَيَفْرَحُ صَاحِبُ المَحْفَظَة"),
        ChOpt("🚶", "أَتْرُكُهَا وَأَمْشِي", false, "لَيْسَ هَذَا أَجْمَلَ تَصَرُّف. الأَفْضَلُ أَنْ أُسَاعِدَ صَاحِبَهَا")
    )),
    ChScene("🍎", "مَعِي تُفَّاحَتَان، وَالطِّفْلُ الَّذِي بِجَانِبِي لَيْسَ مَعَهُ شَيْء. مَاذَا أَفْعَل؟", listOf(
        ChOpt("😋", "آكُلُ التُّفَّاحَتَيْنِ وَحْدِي", false, "الأَنَانِيَّةُ لَا تُفْرِحُ أَحَدًا"),
        ChOpt("🤝", "أُعْطِيهِ وَاحِدَةً", true, "المُشَارَكَةُ تَزِيدُ المَحَبَّة، وَاللَّهُ يُحِبُّ المُحْسِنِين"),
        ChOpt("🙈", "أُخْفِي التُّفَّاحَتَيْنِ", false, "الكَرَمُ أَجْمَلُ مِنَ البُخْل")
    )),
    ChScene("🍽️", "جَلَسْنَا عَلَى المَائِدَةِ لِنَأْكُل. مَاذَا أَفْعَلُ قَبْلَ أَنْ أَبْدَأ؟", listOf(
        ChOpt("🤲", "أَقُولُ: بِسْمِ اللَّه", true, "نَبْدَأُ الأَكْلَ بِبِسْمِ اللَّه، وَنَأْكُلُ بِاليَدِ اليُمْنَى"),
        ChOpt("😶", "أَبْدَأُ دُونَ أَنْ أَقُولَ شَيْئًا", false, "نَذْكُرُ اسْمَ اللَّهِ قَبْلَ الأَكْل"),
        ChOpt("🤚", "آكُلُ بِاليَدِ اليُسْرَى", false, "نَأْكُلُ بِاليَدِ اليُمْنَى")
    )),
    ChScene("🧸", "كَسَرْتُ لُعْبَةَ أَخِي دُونَ قَصْد. مَاذَا أَفْعَل؟", listOf(
        ChOpt("🙈", "أُخْفِيهَا وَلَا أَقُولُ شَيْئًا", false, "الصِّدْقُ أَفْضَل، وَالكَذِبُ لَا يَدُوم"),
        ChOpt("💚", "أَصْدُقُ وَأَعْتَذِرُ لَه", true, "الصِّدْقُ يَهْدِي إِلَى الخَيْر، وَالِاعْتِذَارُ خُلُقٌ جَمِيل"),
        ChOpt("👉", "أَقُولُ إِنَّ غَيْرِي كَسَرَهَا", false, "لَا نَتَّهِمُ غَيْرَنَا ظُلْمًا")
    )),
    ChScene("👵", "دَخَلَتْ جَدَّتِي البَيْتَ وَأَنَا أَلْعَب. مَاذَا أَفْعَل؟", listOf(
        ChOpt("👋", "أَقِفُ وَأَقُولُ: السَّلَامُ عَلَيْكُمْ", true, "السَّلَامُ وَاحْتِرَامُ الكِبَارِ مِنْ أَجْمَلِ الأَخْلَاق"),
        ChOpt("🎮", "أَسْتَمِرُّ فِي اللَّعِبِ وَلَا أَنْظُر", false, "نُحَيِّي الكِبَارَ وَنَسْتَقْبِلُهُمْ بِفَرَح"),
        ChOpt("😠", "أَقُولُ لَهَا: لَا تُزْعِجِينِي", false, "نَتَكَلَّمُ مَعَ الكِبَارِ بِأَدَبٍ وَاحْتِرَام")
    )),
    ChScene("🕌", "سَمِعْتُ الأَذَانَ وَأَنَا أَلْعَب. مَاذَا أَفْعَل؟", listOf(
        ChOpt("🤸", "أَسْتَمِرُّ فِي اللَّعِب", false, "نَسْتَعِدُّ لِلصَّلَاةِ حِينَ نَسْمَعُ الأَذَان"),
        ChOpt("🚿", "أَتَوَقَّفُ وَأَتَوَضَّأُ وَأَسْتَعِدُّ لِلصَّلَاة", true, "الصَّلَاةُ فِي وَقْتِهَا مِنْ أَحَبِّ الأَعْمَالِ إِلَى اللَّه"),
        ChOpt("📱", "أَلْعَبُ بِالهَاتِف", false, "اللَّعِبُ يَكُونُ بَعْدَ الصَّلَاة")
    )),
    ChScene("😠", "أَغْضَبَنِي أَحَدُ الأَصْدِقَاءِ فِي اللَّعِب. مَاذَا أَفْعَل؟", listOf(
        ChOpt("👊", "أَضْرِبُهُ", false, "لَا نَضْرِبُ أَحَدًا"),
        ChOpt("🕊️", "أَصْبِرُ وَأُسَامِحُه", true, "العَفْوُ وَالصَّبْرُ مِنْ أَخْلَاقِ المُؤْمِنِين"),
        ChOpt("🗯️", "أَقُولُ لَهُ كَلَامًا سَيِّئًا", false, "الكَلَامُ الطَّيِّبُ أَجْمَلُ")
    )),
    ChScene("🧹", "طَلَبَتْ مِنِّي أُمِّي أَنْ أُرَتِّبَ غُرْفَتِي وَأَنَا أَلْعَب. مَاذَا أَفْعَل؟", listOf(
        ChOpt("😤", "أَصْرُخُ وَأَغْضَب", false, "نُكَلِّمُ وَالِدَيْنَا بِأَدَب"),
        ChOpt("⏳", "أَقُولُ: بَعْدَ قَلِيلٍ، وَلَا أُرَتِّب", false, "لَا نُؤَخِّرُ طَاعَةَ أُمِّنَا"),
        ChOpt("😊", "أُرَتِّبُ غُرْفَتِي بِفَرَح", true, "بِرُّ الوَالِدَيْنِ مِنْ أَحَبِّ الأَعْمَالِ إِلَى اللَّه")
    )),
    ChScene("🤧", "عَطَسْتُ. مَاذَا أَقُول؟", listOf(
        ChOpt("🤲", "أَقُولُ: الحَمْدُ لِلَّه", true, "وَيَقُولُ مَنْ سَمِعَنِي: يَرْحَمُكَ اللَّه"),
        ChOpt("😶", "لَا أَقُولُ شَيْئًا", false, "نَحْمَدُ اللَّهَ إِذَا عَطَسْنَا"),
        ChOpt("🍽️", "أَقُولُ: بِسْمِ اللَّه", false, "نَقُولُ الحَمْدُ لِلَّهِ عِنْدَ العُطَاس")
    )),
    ChScene("🐱", "رَأَيْتُ قِطَّةً جَائِعَةً أَمَامَ البَيْت. مَاذَا أَفْعَل؟", listOf(
        ChOpt("🪨", "أَرْمِيهَا بِحَجَر", false, "لَا نُؤْذِي الحَيَوَان، فَالرِّفْقُ بِهِ مِنَ الرَّحْمَة"),
        ChOpt("🥣", "أَطْلُبُ مِنْ أَهْلِي مَاءً وَطَعَامًا لَهَا", true, "الرَّاحِمُونَ يَرْحَمُهُمُ الرَّحْمَن"),
        ChOpt("🏃", "أَصْرُخُ وَأُخِيفُهَا", false, "نَرْحَمُ الحَيَوَانَ وَلَا نُخِيفُه")
    ))
)

@Composable
fun ChoicesScreen(say: (String) -> Unit, win: () -> Unit) {
    var round by remember { mutableIntStateOf(0) }
    val order = remember(round) { CH_SCENES.indices.shuffled() }
    var pos by remember(round) { mutableIntStateOf(0) }
    val finished = pos >= order.size
    if (finished) {
        LaunchedEffect(round) { say(praise()) }
        Column(
            Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)
        ) {
            Text("🎉", fontSize = 90.sp)
            Pill("🔄 مَوَاقِفُ جَدِيدَة", Green) { round += 1 }
        }
        return
    }
    val scene = CH_SCENES[order[pos]]
    val opts = remember(round, pos) { scene.opts.shuffled() }
    var picked by remember(round, pos) { mutableIntStateOf(-1) }
    var tried by remember(round, pos) { mutableStateOf(false) }
    LaunchedEffect(round, pos) { say(scene.text) }
    val chosen = opts.getOrNull(picked)
    val solved = chosen?.good == true
    Column(
        Modifier.fillMaxSize().vScroll(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("${pos + 1} / ${order.size}", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Muted)
        Text(scene.emoji, fontSize = 72.sp)
        Text(
            scene.text, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Plum, textAlign = TextAlign.Center,
            modifier = Modifier.focusClick { say(scene.text) }
        )
        for ((j, o) in opts.withIndex()) {
            val shape = RoundedCornerShape(22.dp)
            val sel = j == picked
            Row(
                Modifier.fillMaxWidth().clip(shape)
                    .background(if (sel && o.good) Color(0xFFDFF3E4) else if (sel) Color(0xFFFFE3E0) else Color.White)
                    .border(if (sel) 5.dp else 2.dp, if (sel && o.good) Green else if (sel) Color(0xFFE57373) else Teal, shape)
                    .focusClick(enabled = !solved) {
                        picked = j
                        if (o.good) {
                            if (!tried) win()
                            Sfx.play("pop")
                            say("${praise()}. ${o.result}")
                        } else {
                            say(o.result)
                        }
                        tried = true
                    }
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(o.emoji, fontSize = 34.sp)
                Text(o.text, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Plum)
            }
        }
        if (chosen != null) {
            Text(
                chosen.result, fontSize = 20.sp, color = if (chosen.good) Color(0xFF2E7D32) else Color(0xFFC62828),
                textAlign = TextAlign.Center, fontWeight = FontWeight.Bold
            )
            if (solved) {
                Pill("التالي ⏭", Teal) { pos += 1 }
            } else {
                Pill("🔁 اختر مرة أخرى", Orange) { picked = -1 }
            }
        }
    }
}
