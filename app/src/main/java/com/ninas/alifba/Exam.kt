package com.ninas.alifba

import android.content.SharedPreferences
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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

// ================= الاختبار الشامل: أسئلة من السور المحفوظة =================

class FQ(
    val kind: Int,            // 0 كلمة ناقصة، 1 اسم السورة، 2 الآية التالية، 3 عدد الآيات
    val prompt: String,
    val shown: String,
    val options: List<String>,
    val answer: String,
    val surah: Int,
    val src: String
)

private fun makeQuestion(i: Int): FQ? {
    val s = SURAHS[i]
    when ((0..3).random()) {
        0 -> {
            val cand = s.ayahs.filter { wordsOf(it).size >= 2 }
            if (cand.isEmpty()) return null
            val ayah = cand.random()
            val ws = wordsOf(ayah)
            val h = ws.indices.random()
            val pool = s.ayahs.flatMap { wordsOf(it) }.filter { it != ws[h] }.distinct().shuffled().take(2)
            if (pool.isEmpty()) return null
            val masked = ws.mapIndexed { k, w -> if (k == h) "؟؟؟" else w }.joinToString(" ")
            return FQ(0, "أَكْمِلِ الكَلِمَةَ النَّاقِصَة", masked, (pool + ws[h]).shuffled(), ws[h], i, ayah)
        }
        1 -> {
            val ayah = s.ayahs.random()
            val others = KID_IDS.filter { it != i }.shuffled().take(2).map { surahLabel(SURAHS[it]) }
            if (others.size < 2) return null
            val ans = surahLabel(s)
            return FQ(1, "مِنْ أَيِّ سُورَةٍ هَذِهِ الآيَة؟", ayah, (others + ans).shuffled(), ans, i, ayah)
        }
        2 -> {
            if (s.ayahs.size < 3) return null
            val k = (0 until s.ayahs.size - 1).random()
            val ans = s.ayahs[k + 1]
            val wrong = s.ayahs.filterIndexed { idx, _ -> idx != k && idx != k + 1 }.distinct().shuffled().take(2)
            if (wrong.size < 2) return null
            return FQ(2, "مَا الآيَةُ التَّالِيَة؟", s.ayahs[k], (wrong + ans).shuffled(), ans, i, s.ayahs[k])
        }
        else -> {
            val n = s.ayahs.size
            val opts = linkedSetOf(n)
            var guard = 0
            while (opts.size < 3 && guard < 30) {
                guard++
                val d = (1..4).random() * (if ((0..1).random() == 0) 1 else -1)
                if (n + d >= 1) opts.add(n + d)
            }
            if (opts.size < 3) return null
            return FQ(3, "كَمْ عَدَدُ آيَاتِ ${surahLabel(s)}؟", "", opts.shuffled().map { east(it) }, east(n), i, "")
        }
    }
}

fun buildQuiz(ids: List<Int>, n: Int): List<FQ> {
    val out = ArrayList<FQ>()
    var guard = 0
    while (out.size < n && guard < 300) {
        guard++
        val q = makeQuestion(ids.random()) ?: continue
        if (out.none { it.prompt == q.prompt && it.shown == q.shown }) out.add(q)
    }
    return out
}

@Composable
fun FinalQuizScreen(prefs: SharedPreferences, say: (String) -> Unit, win: () -> Unit) {
    val ids = remember { Progress.memorizedList(prefs) }
    if (ids.isEmpty()) {
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically)) {
            Text("📖", fontSize = 80.sp)
            Text("احْفَظْ سُورَةً أَوَّلًا ثُمَّ عُدْ لِلِاخْتِبَارِ الشَّامِل", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Plum, textAlign = TextAlign.Center)
            Text("يَجْمَعُ الاِخْتِبَارُ أَسْئِلَةً مِنَ السُّوَرِ الَّتِي أَتْمَمْتَ حِفْظَهَا.", fontSize = 16.sp, color = Color.Gray, textAlign = TextAlign.Center)
        }
        return
    }
    var round by remember { mutableIntStateOf(0) }
    val quiz = remember(round) { buildQuiz(ids, 10) }
    var idx by remember(round) { mutableIntStateOf(0) }
    var score by remember(round) { mutableIntStateOf(0) }
    var wrong by remember(round, idx) { mutableStateOf(setOf<String>()) }
    val finished = idx >= quiz.size
    val best = prefs.getInt("fq_best", 0)
    LaunchedEffect(round, finished) {
        if (finished && quiz.isNotEmpty()) {
            if (score > best) prefs.edit().putInt("fq_best", score).apply()
            say(praise())
        }
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (finished) {
            val verdict = when {
                score >= 9 -> "مَا شَاءَ اللَّه! مُمْتَاز 🏆"
                score >= 6 -> "جَيِّدٌ جِدًّا، وَاصِلْ 🌟"
                else -> "حَاوِلْ مَرَّةً أُخْرَى، وَرَاجِعْ سُوَرَكَ 💪"
            }
            Text("🏁", fontSize = 80.sp)
            Text("نَتِيجَتُكَ: ${east(score)} مِنْ ${east(quiz.size)}", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Teal, textAlign = TextAlign.Center)
            Text(verdict, fontSize = 20.sp, color = Plum, textAlign = TextAlign.Center)
            Text("أَفْضَلُ نَتِيجَةٍ: ${east(maxOf(best, score))}", fontSize = 15.sp, color = Color.Gray)
            Pill("🔄 اخْتِبَارٌ جَدِيد", Green) { round += 1 }
        } else {
            val q = quiz[idx]
            Text("السُّؤَالُ ${east(idx + 1)} مِنْ ${east(quiz.size)}", fontSize = 16.sp, color = Color.Gray)
            ProgressBar(idx.toFloat() / quiz.size, Teal)
            Text(q.prompt, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Plum, textAlign = TextAlign.Center)
            if (q.shown.isNotEmpty()) AyahCard(q.shown)
            if (q.src.isNotEmpty()) {
                Pill(listenLabel()) { Audio.playAyah(q.surah, SURAHS[q.surah].ayahs.indexOf(q.src), q.src) }
            }
            for (opt in q.options) {
                Box(
                    Modifier.fillMaxWidth().alpha(if (opt in wrong) 0.25f else 1f).clip(RoundedCornerShape(20.dp))
                        .background(Color(0xFFF3EAF7))
                        .bounceClick {
                            if (opt == q.answer) {
                                if (wrong.isEmpty()) {
                                    score += 1
                                    win()
                                }
                                Progress.reviewed(prefs, q.surah, wrong.isEmpty())
                                idx += 1
                            } else {
                                wrong = wrong + opt
                                say(retry())
                            }
                        }.padding(14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(opt, fontSize = if (q.kind == 2) 22.sp else 28.sp, fontWeight = FontWeight.Bold, color = Plum, textAlign = TextAlign.Center)
                }
            }
        }
    }
}
