package com.ninas.alifba

import android.content.SharedPreferences
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import kotlinx.coroutines.delay
import kotlin.random.Random

// رحلات إضافية بعد الحروف: ٠ أشكال الحروف، ١ الحركات، ٢ الكلمات
class TItem(val show: String, val speak: String, val caption: String = "")
class TQuestion(val promptSay: String, val promptShow: String, val options: List<String>, val answer: Int)
class TLevel(val node: String, val title: String, val learn: List<TItem>, val questions: List<TQuestion>)

private const val TATWEEL = "ـ"
private const val NON_JOINING = "اأإآدذرزوؤ"

object Tracks {
    val titles = listOf("أشكال الحروف", "الحركات", "الكلمات")
    val emojis = listOf("🔠", "🔡", "🐰")

    fun size(k: Int): Int = when (k) {
        0 -> LETTERS.size
        1 -> HLETTERS.length
        else -> WORDCATS.size
    }

    fun done(prefs: SharedPreferences, k: Int): Int = prefs.getInt("jt_$k", 0).coerceIn(0, size(k))

    fun complete(prefs: SharedPreferences, k: Int, i: Int) {
        if (i + 1 > done(prefs, k)) prefs.edit().putInt("jt_$k", i + 1).apply()
    }

    private fun name(ch: String) = LETTER_NAMES[ch] ?: ch

    // خيارات: الصحيح + عدد من غيره، بترتيب ثابت لهذا المستوى
    private fun <T> pick(correct: T, pool: List<T>, n: Int, rnd: Random): Pair<List<T>, Int> {
        val others = pool.filter { it != correct }.shuffled(rnd).take(n - 1)
        val all = (others + correct).shuffled(rnd)
        return all to all.indexOf(correct)
    }

    fun level(k: Int, i: Int): TLevel {
        val rnd = Random(k * 1000 + i)
        return when (k) {
            0 -> {
                val ch = LETTERS[i].ch
                val nm = name(ch)
                val joins = ch !in NON_JOINING
                val learn = if (joins) listOf(
                    TItem(ch, nm, "وحده"),
                    TItem(ch + TATWEEL, nm, "في أول الكلمة"),
                    TItem(TATWEEL + ch + TATWEEL, nm, "في وسط الكلمة"),
                    TItem(TATWEEL + ch, nm, "في آخر الكلمة")
                ) else listOf(
                    TItem(ch, nm, "وحده"),
                    TItem(TATWEEL + ch, nm, "في آخر الكلمة")
                )
                val pool = LETTERS.map { it.ch }
                val qs = learn.drop(1).map { form ->
                    val (opts, ans) = pick(ch, pool, 4, rnd)
                    TQuestion("مَا هَذَا الحَرْف؟", form.show, opts, ans)
                }
                TLevel(ch, "أشكال حرف $ch", learn, qs)
            }
            1 -> {
                val ch = HLETTERS[i].toString()
                val syl = listOf(ch + "َ", ch + "ِ", ch + "ُ")
                val caps = listOf("فتحة", "كسرة", "ضمة")
                val learn = syl.mapIndexed { n, s -> TItem(s, s, caps[n]) }
                val qs = syl.shuffled(rnd).map { target ->
                    val order = syl.shuffled(rnd)
                    TQuestion(target, "🔊", order, order.indexOf(target))
                }
                TLevel(ch, "حرف $ch بحركاته", learn, qs)
            }
            else -> {
                val cat = WORDCATS[i]
                val words = cat.words.take(6)
                val learn = words.map { TItem(it.emoji, it.name, it.name) }
                val qs = words.shuffled(rnd).take(4).map { w ->
                    val (opts, ans) = pick(w, words, 4, rnd)
                    TQuestion(w.name, "🔊", opts.map { it.emoji }, ans)
                }
                TLevel(cat.emoji, cat.title, learn, qs)
            }
        }
    }
}

@Composable
fun TrackScreen(k: Int, prefs: SharedPreferences, say: (String) -> Unit, open: (Int) -> Unit) {
    val done = remember(k) { Tracks.done(prefs, k) }
    val n = Tracks.size(k)
    val offsets = listOf(0, 70, 130, 70)
    LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 16.dp)) {
        item {
            Column(Modifier.fillMaxWidth().glass(24.dp).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("${Tracks.emojis[k]} رحلة ${Tracks.titles[k]}", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Teal)
                Text("أتممت $done من $n", fontSize = 16.sp, color = Plum)
                ProgressBar(done.toFloat() / n, Green)
            }
        }
        items((0 until n).toList()) { i ->
            val state = when {
                i < done -> 2
                i == done -> 1
                else -> 0
            }
            val node = remember(k, i) { Tracks.level(k, i).node }
            Row(Modifier.fillMaxWidth().padding(start = offsets[i % offsets.size].dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(if (state == 1) 92.dp else 76.dp)
                        .bounceClick {
                            if (state > 0) open(i) else say(if (Cfg.girl) "أَكْمِلِي الدَّرْسَ السَّابِقَ أَوَّلًا" else "أَكْمِلِ الدَّرْسَ السَّابِقَ أَوَّلًا")
                        }
                        .clip(CircleShape).background(when (state) { 2 -> Gold; 1 -> Rose; else -> Color(0xFFCFC8BE) })
                        .border(4.dp, Color.White, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(if (state == 0) "🔒" else node, fontSize = if (state == 0) 28.sp else 38.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
                Spacer(Modifier.width(10.dp))
                Text(if (state == 2) "✅" else if (state == 1) "👈" else "", fontSize = 26.sp)
            }
        }
    }
}

@Composable
fun TrackLessonScreen(k: Int, i: Int, prefs: SharedPreferences, say: (String) -> Unit, win: () -> Unit, back: () -> Unit, next: (Int) -> Unit) {
    val lv = remember(k, i) { Tracks.level(k, i) }
    // ٠ = تعلّم، ١..n = الأسئلة، n+1 = النهاية
    var step by remember(k, i) { mutableIntStateOf(0) }
    val nq = lv.questions.size
    var wrong by remember(k, i, step) { mutableStateOf(setOf<Int>()) }
    var solved by remember(k, i, step) { mutableStateOf(false) }

    LaunchedEffect(k, i, step) {
        when {
            step == 0 -> say(if (Cfg.girl) "اسْتَمِعِي وَتَعَلَّمِي" else "اسْتَمِعْ وَتَعَلَّمْ")
            step <= nq -> say(lv.questions[step - 1].promptSay)
            else -> {
                Tracks.complete(prefs, k, i)
                Sfx.play("levelup")
                win()
                win()
                say(praise())
            }
        }
    }
    LaunchedEffect(solved) {
        if (solved) {
            delay(1200)
            step += 1
        }
    }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(lv.title, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Teal)
        ProgressBar(step.toFloat() / (nq + 1), Green)
        when {
            step == 0 -> {
                for (row in lv.learn.chunked(2)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        for (t in row) {
                            Column(
                                Modifier.size(150.dp).bounceClick { say(t.speak) }
                                    .clip(RoundedCornerShape(28.dp)).background(Color.White)
                                    .border(3.dp, Gold, RoundedCornerShape(28.dp)).padding(8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(t.show, fontSize = 56.sp, fontWeight = FontWeight.Bold, color = Teal)
                                if (t.caption.isNotEmpty()) Text(t.caption, fontSize = 15.sp, color = Plum, textAlign = TextAlign.Center)
                            }
                        }
                    }
                }
                Text("اضغط على كل صورة لتسمعها", fontSize = 15.sp, color = Muted)
                Pill("ابدأ الأسئلة ➜", Rose) { step = 1 }
            }
            step <= nq -> {
                val qq = lv.questions[step - 1]
                Text("سؤال $step من $nq", fontSize = 15.sp, color = Muted)
                Box(
                    Modifier.size(150.dp).bounceClick { say(qq.promptSay) }.clip(RoundedCornerShape(32.dp))
                        .background(Color(0xFFFFF0CC)).border(3.dp, Gold, RoundedCornerShape(32.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(qq.promptShow, fontSize = 64.sp, fontWeight = FontWeight.Bold, color = Plum)
                }
                ChoiceGrid(qq.options.indices.toList(), wrong, solved, qq.answer, label = { qq.options[it] }, size = 46, hint = wrong.size >= 2) { o ->
                    if (solved) return@ChoiceGrid
                    if (o == qq.answer) {
                        solved = true
                        say(praise())
                    } else {
                        wrong = wrong + o
                        say(retry())
                    }
                }
            }
            else -> {
                Bouncy("🏆", 110)
                Text("ما شاء الله! ⭐⭐", fontSize = 30.sp, fontWeight = FontWeight.Bold, color = Teal)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Pill("🗺️ الرحلة", Slate) { back() }
                    if (i + 1 < Tracks.size(k)) Pill("الدرس التالي ➜", Rose) { next(i + 1) }
                }
            }
        }
    }
}
