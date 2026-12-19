package com.ninas.alifba

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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

// خط الأنبياء الزمني: تعلّم الترتيب من آدم إلى محمد ﷺ، ثم لعبة ترتيب.

private class TlProphet(val emoji: String, val label: String, val speech: String)

private val TL_LIST = listOf(
    TlProphet("🌱", "آدم", "سَيِّدُنَا آدَمُ عَلَيْهِ السَّلَام، أَوَّلُ الأَنْبِيَاء"),
    TlProphet("🚢", "نوح", "سَيِّدُنَا نُوحٌ عَلَيْهِ السَّلَام، صَنَعَ السَّفِينَة"),
    TlProphet("🕋", "إبراهيم", "سَيِّدُنَا إِبْرَاهِيمُ عَلَيْهِ السَّلَام، بَنَى الكَعْبَةَ مَعَ ابْنِهِ إِسْمَاعِيل"),
    TlProphet("🌟", "يوسف", "سَيِّدُنَا يُوسُفُ عَلَيْهِ السَّلَام، رَأَى أَحَدَ عَشَرَ كَوْكَبًا"),
    TlProphet("🌊", "موسى", "سَيِّدُنَا مُوسَى عَلَيْهِ السَّلَام، شَقَّ اللَّهُ لَهُ البَحْر"),
    TlProphet("🕊️", "عيسى", "سَيِّدُنَا عِيسَى عَلَيْهِ السَّلَام، رَسُولُ اللَّهِ إِلَى بَنِي إِسْرَائِيل"),
    TlProphet("🌙", "محمد ﷺ", "سَيِّدُنَا مُحَمَّدٌ ﷺ، خَاتَمُ الأَنْبِيَاء")
)

@Composable
fun TimelineScreen(say: (String) -> Unit, win: () -> Unit) {
    var play by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Pill("📖 تعلم", if (!play) Green else Slate) { play = false }
            Pill("🧩 رتب", if (play) Green else Slate) { play = true }
        }
        if (play) TlOrder(say, win) else TlLearn(say)
    }
}

@Composable
private fun TlLearn(say: (String) -> Unit) {
    Column(Modifier.fillMaxSize().vScroll(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for ((i, p) in TL_LIST.withIndex()) {
            val shape = RoundedCornerShape(20.dp)
            Row(
                Modifier.fillMaxWidth().clip(shape).background(Color.White).border(3.dp, Gold, shape)
                    .focusClick { say(p.speech) }.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("${i + 1}", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Orange)
                Text(p.emoji, fontSize = 40.sp)
                Text(p.label, fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Plum, modifier = Modifier.weight(1f))
                Text("🔊", fontSize = 22.sp)
            }
        }
    }
}

@Composable
private fun TlOrder(say: (String) -> Unit, win: () -> Unit) {
    var round by remember { mutableIntStateOf(0) }
    val order = remember(round) { TL_LIST.indices.shuffled() }
    var step by remember(round) { mutableIntStateOf(0) }
    var wrong by remember(round) { mutableIntStateOf(-1) }
    LaunchedEffect(round) { say("رَتِّبِ الأَنْبِيَاءَ مِنَ الأَوَّلِ إِلَى الأَخِير") }
    Column(Modifier.fillMaxSize().vScroll(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("رتب الأنبياء من الأول", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Plum, textAlign = TextAlign.Center)
        for (idx in order) {
            val p = TL_LIST[idx]
            val done = idx < step
            val shape = RoundedCornerShape(20.dp)
            Row(
                Modifier.fillMaxWidth().alpha(if (done) 0.4f else 1f).clip(shape)
                    .background(if (done) Color(0xFFD6F5D6) else if (wrong == idx) Color(0xFFFFC9C9) else Color.White)
                    .border(3.dp, if (done) Green else Gold, shape)
                    .focusClick {
                        if (!done) {
                            if (idx == step) {
                                wrong = -1
                                step += 1
                                Sfx.play("pop")
                                say(p.speech)
                                if (step == TL_LIST.size) win()
                            } else {
                                wrong = idx
                                say(retry())
                            }
                        }
                    }.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(p.emoji, fontSize = 36.sp)
                Text(p.label, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Plum, modifier = Modifier.weight(1f))
                if (done) Text("${idx + 1}", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Green)
            }
        }
        if (step == TL_LIST.size) Pill("🔄 مرة أخرى", Green) { round += 1 }
    }
}
