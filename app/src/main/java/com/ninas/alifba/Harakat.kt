package com.ninas.alifba

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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

// حروف درس الحركات (يولّد سكربت الصوت كل حرف مع الفتحة والكسرة والضمة)
const val HLETTERS = "بتثجدرسشكلمنفقه"

private const val FATHA = "\u064E"
private const val KASRA = "\u0650"
private const val DAMMA = "\u064F"

class HMark(val name: String, val mark: String, val tip: String)

private val MARKS = listOf(
    HMark("فَتْحَة", FATHA, "الفَتْحَةُ خَطٌّ صَغِيرٌ فَوْقَ الحَرْف"),
    HMark("كَسْرَة", KASRA, "الكَسْرَةُ خَطٌّ صَغِيرٌ تَحْتَ الحَرْف"),
    HMark("ضَمَّة", DAMMA, "الضَّمَّةُ وَاوٌ صَغِيرَةٌ فَوْقَ الحَرْف")
)

private class HExample(val word: String, val title: String, val tip: String)

private val EXAMPLES = listOf(
    HExample("أَبْ", "السُّكُون", "السُّكُونُ دَائِرَةٌ صَغِيرَةٌ: الحَرْفُ سَاكِنٌ بِلَا حَرَكَة"),
    HExample("رَبّ", "الشَّدَّة", "الشَّدَّةُ تَعْنِي حَرْفَيْنِ مَعًا: سَاكِنٌ ثُمَّ مُتَحَرِّك"),
    HExample("قَمَر", "حَرَكَاتٌ مُتَتَالِيَة", "اقْرَأْ كُلَّ حَرْفٍ بِحَرَكَتِهِ")
)

// درس الحركات: تعلّم ثم اختبار قصير
@Composable
fun HarakatScreen(say: (String) -> Unit, win: () -> Unit) {
    var tab by remember { mutableIntStateOf(0) }
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
            Choice("📘 تَعَلَّمْ", tab == 0) { tab = 0 }
            Choice("🎯 اخْتَبِرْ", tab == 1) { tab = 1 }
        }
        if (tab == 0) HarakatLesson(say) else HarakatQuiz(say, win)
    }
}

@Composable
private fun HarakatLesson(say: (String) -> Unit) {
    var sel by remember { mutableIntStateOf(0) }
    val letter = HLETTERS[sel].toString()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("اخْتَرْ حَرْفًا ثُمَّ اضْغَطْ عَلَى كُلِّ حَرَكَةٍ لِتَسْمَعَهَا", Modifier.fillMaxWidth(), fontSize = 16.sp, color = Plum, textAlign = TextAlign.Center)
        for (row in HLETTERS.indices.toList().chunked(5)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (k in row) {
                    Box(
                        Modifier.weight(1f).clip(RoundedCornerShape(16.dp))
                            .background(if (k == sel) Gold else Color.White)
                            .bounceClick { sel = k }.padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(HLETTERS[k].toString(), fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Plum)
                    }
                }
                repeat(5 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
        for (m in MARKS) {
            val t = letter + m.mark
            Row(
                Modifier.fillMaxWidth().glass(24.dp).bounceClick { say(t) }.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(t, fontSize = 64.sp, fontWeight = FontWeight.Bold, color = Teal)
                Column(Modifier.weight(1f)) {
                    Text(m.name, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Plum)
                    Text(m.tip, fontSize = 14.sp, color = Color.Gray)
                }
                Text("🔊", fontSize = 28.sp)
            }
        }
        Text("✨ أَمْثِلَةٌ أُخْرَى", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Teal)
        for (e in EXAMPLES) {
            Row(
                Modifier.fillMaxWidth().glass(24.dp).bounceClick { say(e.word) }.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(e.word, fontSize = 40.sp, fontWeight = FontWeight.Bold, color = Rose)
                Column(Modifier.weight(1f)) {
                    Text(e.title, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Plum)
                    Text(e.tip, fontSize = 14.sp, color = Color.Gray)
                }
            }
        }
    }
}

@Composable
private fun HarakatQuiz(say: (String) -> Unit, win: () -> Unit) {
    var round by remember { mutableIntStateOf(0) }
    val letter = remember(round) { HLETTERS.random().toString() }
    val target = remember(round) { MARKS.random() }
    var wrong by remember(round) { mutableStateOf(setOf<String>()) }
    LaunchedEffect(round) { say(letter + target.mark) }
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterVertically)) {
        Text("اسْمَعْ ثُمَّ اخْتَرِ الحَرْفَ الصَّحِيح", fontSize = 24.sp, color = Plum, textAlign = TextAlign.Center)
        Pill(listenLabel()) { say(letter + target.mark) }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            for (m in MARKS) {
                val t = letter + m.mark
                Box(
                    Modifier.weight(1f).aspectRatio(1f).clip(RoundedCornerShape(24.dp))
                        .background(if (m.mark in wrong) Color(0xFFEAD7D7) else Color.White)
                        .border(if (wrong.size >= 2 && m.mark == target.mark) 7.dp else 3.dp, if (wrong.size >= 2 && m.mark == target.mark) Green else Gold, RoundedCornerShape(24.dp))
                        .bounceClick {
                            if (m.mark == target.mark) {
                                win()
                                say(praise())
                                round += 1
                            } else {
                                wrong = wrong + m.mark
                                say(retry())
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(t, fontSize = 56.sp, fontWeight = FontWeight.Bold, color = Teal)
                }
            }
        }
    }
}
