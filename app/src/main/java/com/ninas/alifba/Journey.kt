package com.ninas.alifba

import android.content.SharedPreferences
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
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

// الرحلة التعليمية: الحروف مراحل تُفتح بالترتيب، ولكل حرف درس من ٤ خطوات
object Journey {
    // عدد الحروف التي أتمّتها الطفلة (المرحلة التالية المفتوحة = هذا الرقم)
    fun done(prefs: SharedPreferences): Int = prefs.getInt("jr_done", 0).coerceIn(0, LETTERS.size)

    fun complete(prefs: SharedPreferences, i: Int) {
        if (i + 1 > done(prefs)) prefs.edit().putInt("jr_done", i + 1).apply()
    }

    fun isOpen(prefs: SharedPreferences, i: Int): Boolean = i <= done(prefs)

    // أخطاء كل حرف (للمراجعة الذكية والصعوبة المتكيّفة)
    fun misses(prefs: SharedPreferences, i: Int): Int = prefs.getInt("lm_$i", 0)

    fun miss(prefs: SharedPreferences, i: Int) {
        prefs.edit().putInt("lm_$i", (misses(prefs, i) + 1).coerceAtMost(9)).apply()
    }

    fun hit(prefs: SharedPreferences, i: Int) {
        val m = misses(prefs, i)
        if (m > 0) prefs.edit().putInt("lm_$i", m - 1).apply()
    }

    // الحروف التي تحتاج مراجعة: الأكثر أخطاء أولًا، من الحروف التي تعلّمتها
    fun weak(prefs: SharedPreferences): List<Int> {
        val learned = (0 until done(prefs).coerceAtLeast(4).coerceAtMost(LETTERS.size)).toList()
        return learned.sortedByDescending { misses(prefs, it) }
    }

    fun hasMistakes(prefs: SharedPreferences): Boolean = LETTERS.indices.any { misses(prefs, it) > 0 }

    // صعوبة متكيّفة: خيارات أقل لمن يخطئ، وأكثر لمن ينجح
    fun choices(prefs: SharedPreferences, i: Int): Int = when (misses(prefs, i)) {
        0 -> 4
        1, 2 -> 3
        else -> 2
    }
}

private fun letterName(i: Int): String = LETTER_NAMES[LETTERS[i].ch] ?: LETTERS[i].ch

private fun optionsFor(target: Int, n: Int): List<Int> =
    (listOf(target) + LETTERS.indices.filter { it != target }.shuffled().take(n - 1)).shuffled()

@Composable
fun JourneyScreen(prefs: SharedPreferences, say: (String) -> Unit, open: (Int) -> Unit, openTrack: (Int) -> Unit, review: () -> Unit) {
    val done = remember { Journey.done(prefs) }
    val offsets = listOf(0, 70, 130, 70)
    LaunchedEffect(Unit) {
        say(if (done == 0) "هَيَّا نَبْدَأُ الرِّحْلَة" else "هَيَّا نُكْمِلُ الرِّحْلَة")
    }
    LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 16.dp)) {
        item {
            Column(
                Modifier.fillMaxWidth().glass(24.dp).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("🗺️ رحلة الحروف", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Teal)
                Text("أتممت ${done} من ${LETTERS.size}", fontSize = 16.sp, color = Plum)
                ProgressBar(done.toFloat() / LETTERS.size, Green)
                if (done >= 3 || Journey.hasMistakes(prefs)) {
                    Pill("🔁 مراجعة الحروف", Blue) { review() }
                }
            }
        }
        item {
            // الرحلات التالية: أشكال الحروف، الحركات، الكلمات
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (k in 0..2) {
                    Column(
                        Modifier.weight(1f).bounceClick { openTrack(k) }
                            .clip(RoundedCornerShape(20.dp)).background(listOf(Blue, Plum, Green)[k]).padding(vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(Tracks.emojis[k], fontSize = 30.sp)
                        Text(Tracks.titles[k], fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White, textAlign = TextAlign.Center)
                        Text("${Tracks.done(prefs, k)}/${Tracks.size(k)}", fontSize = 15.sp, color = Color.White)
                    }
                }
            }
        }
        itemsIndexed(LETTERS) { i, l ->
            val state = when {
                i < done -> 2      // أُنجز
                i == done -> 1     // الحالي
                else -> 0          // مقفل
            }
            Row(Modifier.fillMaxWidth().padding(start = offsets[i % offsets.size].dp), verticalAlignment = Alignment.CenterVertically) {
                val bg = when (state) {
                    2 -> Gold
                    1 -> Rose
                    else -> Color(0xFFCFC8BE)
                }
                Box(
                    Modifier.size(if (state == 1) 92.dp else 76.dp)
                        .bounceClick {
                            if (state > 0) open(i) else say(if (Cfg.girl) "أَكْمِلِي الحَرْفَ السَّابِقَ أَوَّلًا" else "أَكْمِلِ الحَرْفَ السَّابِقَ أَوَّلًا")
                        }
                        .clip(CircleShape).background(bg)
                        .border(4.dp, Color.White, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(if (state == 0) "🔒" else l.ch, fontSize = if (state == 0) 28.sp else 40.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
                Spacer(Modifier.width(10.dp))
                Text(
                    when (state) {
                        2 -> "✅ ${l.emoji}"
                        1 -> "👈 ${l.emoji}"
                        else -> ""
                    },
                    fontSize = 26.sp
                )
            }
        }
    }
}

@Composable
fun LessonScreen(i: Int, prefs: SharedPreferences, say: (String) -> Unit, win: () -> Unit, back: () -> Unit, next: (Int) -> Unit) {
    val l = LETTERS[i]
    var step by remember(i) { mutableIntStateOf(0) }
    var traced by remember(i) { mutableStateOf(false) }
    var clear by remember(i) { mutableIntStateOf(0) }
    var progress by remember(i, clear) { mutableFloatStateOf(0f) }
    var wrong by remember(i, step) { mutableStateOf(setOf<Int>()) }
    var solved by remember(i, step) { mutableStateOf(false) }
    val opts = remember(i, step) { optionsFor(i, Journey.choices(prefs, i)) }

    LaunchedEffect(i, step) {
        when (step) {
            0 -> say(letterSpeech(l))
            1 -> say(if (Cfg.girl) "ارْسُمِي الحَرْفَ بِإِصْبَعِكِ" else "ارْسُمِ الحَرْفَ بِإِصْبَعِكَ")
            2 -> say("أَيْنَ حَرْفُ... ${letterName(i)}")
            3 -> say("أَيُّ صُورَةٍ تَبْدَأُ بِحَرْفِ... ${letterName(i)}")
            4 -> say(if (Cfg.girl) "أَتْمَمْتِ الدَّرْس، مَا شَاءَ اللَّه" else "أَتْمَمْتَ الدَّرْس، مَا شَاءَ اللَّه")
        }
    }
    LaunchedEffect(traced) {
        if (traced && step == 1) {
            delay(1200)
            step = 2
        }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // مؤشر الخطوات
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (k in 0..3) {
                Box(Modifier.size(width = 46.dp, height = 10.dp).clip(RoundedCornerShape(5.dp)).background(if (k <= step) Green else Color(0x22000000)))
            }
        }
        when (step) {
            0 -> {
                Text(l.ch, fontSize = 150.sp, fontWeight = FontWeight.Bold, color = Teal)
                Bouncy(l.emoji, 80)
                Text(vow(l.word), fontSize = 30.sp, color = Plum, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Pill(listenLabel()) { say(letterSpeech(l)) }
                    Pill("التالي ➜", Rose) { step = 1 }
                }
            }
            1 -> {
                ProgressBar((progress / TRACE_PASS).coerceIn(0f, 1f), Green)
                Box(
                    Modifier.fillMaxWidth(0.92f).aspectRatio(1f).clip(RoundedCornerShape(32.dp)).background(Color.White).border(4.dp, Gold, RoundedCornerShape(32.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    key(clear) {
                        TracePad(l.ch, onProgress = { progress = it }) {
                            if (!traced) {
                                traced = true
                                say(praise())
                            }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Pill("🗑️ مسح") { clear += 1 }
                    Pill(listenLabel()) { say(letterSpeech(l)) }
                }
            }
            2 -> {
                Text("أين حرف ${l.ch} ؟", fontSize = 30.sp, fontWeight = FontWeight.Bold, color = Plum)
                ChoiceGrid(opts, wrong, solved, i, label = { LETTERS[it].ch }, size = 52, hint = wrong.size >= 2) { k ->
                    if (solved) return@ChoiceGrid
                    if (k == i) {
                        solved = true
                        Journey.hit(prefs, i)
                        say(praise())
                    } else {
                        wrong = wrong + k
                        Journey.miss(prefs, i)
                        say(retry())
                    }
                }
                Pill(listenLabel()) { say("أَيْنَ حَرْفُ... ${letterName(i)}") }
                LaunchedEffect(solved) { if (solved) { delay(1300); step = 3 } }
            }
            3 -> {
                Text("أي صورة تبدأ بحرف ${l.ch} ؟", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Plum, textAlign = TextAlign.Center)
                ChoiceGrid(opts, wrong, solved, i, label = { LETTERS[it].emoji }, size = 56, hint = wrong.size >= 2) { k ->
                    if (solved) return@ChoiceGrid
                    if (k == i) {
                        solved = true
                        Journey.hit(prefs, i)
                        say(vow(l.word))
                    } else {
                        wrong = wrong + k
                        Journey.miss(prefs, i)
                        say(retry())
                    }
                }
                LaunchedEffect(solved) {
                    if (solved) {
                        delay(1500)
                        Journey.complete(prefs, i)
                        Sfx.play("levelup")
                        win()
                        win()
                        step = 4
                    }
                }
            }
            else -> {
                Bouncy("🏆", 110)
                Text("ما شاء الله! ⭐⭐", fontSize = 30.sp, fontWeight = FontWeight.Bold, color = Teal)
                Text("تعلّمت حرف ${l.ch}", fontSize = 22.sp, color = Plum)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Pill("🗺️ الرحلة", Slate) { back() }
                    if (i + 1 < LETTERS.size) Pill("الحرف التالي ➜", Rose) { next(i + 1) }
                }
            }
        }
    }
}

@Composable
fun ChoiceGrid(
    opts: List<Int>, wrong: Set<Int>, solved: Boolean, target: Int,
    label: (Int) -> String, size: Int, hint: Boolean = false, onPick: (Int) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        for (row in opts.chunked(2)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                for (k in row) {
                    val bg = when {
                        solved && k == target -> Green
                        k in wrong -> Color(0xFFE57373)
                        hint && k == target -> Color(0xFFBDEFD8)
                        else -> Color.White
                    }
                    Box(
                        Modifier.size(120.dp).bounceClick { onPick(k) }
                            .clip(RoundedCornerShape(28.dp)).background(bg)
                            .border(3.dp, Gold, RoundedCornerShape(28.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(label(k), fontSize = size.sp, fontWeight = FontWeight.Bold, color = if (bg == Color.White || bg == Color(0xFFBDEFD8)) Teal else Color.White)
                    }
                }
            }
        }
    }
}

// مراجعة ذكية: أسئلة من الحروف التي أخطأت فيها أكثر
@Composable
fun LetterReviewScreen(prefs: SharedPreferences, say: (String) -> Unit, win: () -> Unit, back: () -> Unit) {
    val total = 6
    val queue = remember {
        val weak = Journey.weak(prefs)
        val top = weak.take(4)
        List(total) { k -> if (k < top.size) top[k] else weak.random() }.shuffled()
    }
    var round by remember { mutableIntStateOf(0) }
    var score by remember { mutableIntStateOf(0) }
    var firstTry by remember(round) { mutableStateOf(true) }
    var wrong by remember(round) { mutableStateOf(setOf<Int>()) }
    var solved by remember(round) { mutableStateOf(false) }

    if (round >= total) {
        LaunchedEffect(Unit) { say(praise()) }
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)) {
            Bouncy(if (score >= total - 1) "🏆" else "🌟", 100)
            Text("$score / $total", fontSize = 40.sp, fontWeight = FontWeight.Bold, color = Teal)
            Pill("🗺️ الرحلة", Slate) { back() }
        }
        return
    }
    val target = queue[round]
    val opts = remember(round) { optionsFor(target, Journey.choices(prefs, target)) }
    LaunchedEffect(round) { say("أَيْنَ حَرْفُ... ${letterName(target)}") }
    LaunchedEffect(solved) {
        if (solved) {
            delay(1100)
            round += 1
        }
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("${round + 1} / $total", fontSize = 18.sp, color = Muted)
        ProgressBar(round.toFloat() / total, Blue)
        Pill(listenLabel()) { say("أَيْنَ حَرْفُ... ${letterName(target)}") }
        ChoiceGrid(opts, wrong, solved, target, label = { LETTERS[it].ch }, size = 52) { k ->
            if (solved) return@ChoiceGrid
            if (k == target) {
                solved = true
                Journey.hit(prefs, target)
                if (firstTry) {
                    score += 1
                    win()
                }
                say(praise())
            } else {
                firstTry = false
                wrong = wrong + k
                Journey.miss(prefs, target)
                say(retry())
            }
        }
    }
}

// قصة مصوّرة كاملة: صفحات بصورها، تُقرأ تلقائيًا، ثم درس القصة، ثم أسئلة الفهم
@Composable
fun StoryScreen(list: List<Story>, i: Int, say: (String) -> Unit, win: () -> Unit, open: (Int) -> Unit) {
    val s = list[i]
    // الصفحات + صفحة الدرس في النهاية
    val pages = remember(list, i) { s.pages + Page("💡", s.lesson) }
    var p by remember(list, i) { mutableIntStateOf(0) }
    var rewarded by remember(list, i) { mutableStateOf(false) }
    // -1 = القراءة، 0.. = رقم السؤال، size = انتهت الأسئلة
    var q by remember(list, i) { mutableIntStateOf(-1) }
    val last = pages.size - 1
    LaunchedEffect(list, i, p, q) {
        if (q < 0) {
            say(if (p == 0) "${s.title}... ${pages[0].text}" else pages[p].text)
            if (p == last && !rewarded) {
                rewarded = true
                win()
            }
        } else if (q < s.quiz.size) {
            say(s.quiz[q].text)
        } else {
            say(praise())
        }
    }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (q >= 0) {
            StoryQuiz(s, q, say, win, onNext = { q += 1 })
            if (q >= s.quiz.size) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Pill("📖 اقرأ مرة أخرى", Slate) { q = -1; p = 0 }
                    if (i + 1 < list.size) Pill("قصة أخرى ➜", Rose) { open(i + 1) }
                }
            }
        } else {
        Box(
            Modifier.fillMaxWidth().aspectRatio(1.4f).clip(RoundedCornerShape(32.dp))
                .background(androidx.compose.ui.graphics.Brush.linearGradient(
                    listOf(Color(0xFFFFE08A), Color(0xFFFFF8EC))
                )),
            contentAlignment = Alignment.Center
        ) {
            // مشهد مرسوم خلف صورة الصفحة (بحر، صحراء، ليل...)
            if (p != last) SceneBackdrop(sceneOf(pages[p].art), Modifier.matchParentSize())
            key(p) { Bouncy(pages[p].art, 110) }
            Text(s.emoji, Modifier.align(Alignment.TopStart).padding(14.dp), fontSize = 30.sp)
            Text("${p + 1} / ${pages.size}", Modifier.align(Alignment.BottomCenter).padding(10.dp), fontSize = 16.sp, color = Plum)
        }
        ProgressBar((p + 1).toFloat() / pages.size, Gold)
        Text(if (p == last) "💡 درس القصة" else s.title, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Teal)
        Text(pages[p].text, fontSize = 27.sp, lineHeight = 44.sp, fontWeight = FontWeight.Bold, color = Plum, textAlign = TextAlign.Center)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (p > 0) Pill("⬅ السابق", Slate) { p -= 1 }
            Pill(listenLabel()) { say(pages[p].text) }
            if (p < last) {
                Pill("التالي ➜", Rose) { p += 1 }
            } else if (s.quiz.isNotEmpty()) {
                Pill("❓ أسئلة القصة", Rose) { q = 0 }
            } else if (i + 1 < list.size) {
                Pill("قصة أخرى ➜", Rose) { open(i + 1) }
            }
        }
        }
    }
}

// أسئلة الفهم بعد القصة: تُسمع السؤال وتختار الصورة
@Composable
private fun StoryQuiz(s: Story, q: Int, say: (String) -> Unit, win: () -> Unit, onNext: () -> Unit) {
    if (q >= s.quiz.size) {
        Bouncy("🏆", 110)
        Text("ما شاء الله! أجبت عن أسئلة القصة", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Teal, textAlign = TextAlign.Center)
        return
    }
    val item = s.quiz[q]
    // ترتيب عشوائي للخيارات (ثابت لهذا السؤال)
    val order = remember(s, q) { item.opts.indices.shuffled() }
    var wrong by remember(s, q) { mutableStateOf(setOf<Int>()) }
    var solved by remember(s, q) { mutableStateOf(false) }
    var firstTry by remember(s, q) { mutableStateOf(true) }
    LaunchedEffect(solved) {
        if (solved) {
            delay(1300)
            onNext()
        }
    }
    Text("سؤال ${q + 1} من ${s.quiz.size}", fontSize = 16.sp, color = Muted)
    Bouncy(s.emoji, 70)
    Text(item.text, fontSize = 25.sp, lineHeight = 40.sp, fontWeight = FontWeight.Bold, color = Plum, textAlign = TextAlign.Center)
    Pill(listenLabel()) { say(item.text) }
    for (k in order) {
        val bg = when {
            solved && k == item.answer -> Green
            k in wrong -> Color(0xFFE57373)
            else -> Color.White
        }
        Box(
            Modifier.fillMaxWidth(0.9f).bounceClick {
                if (solved) return@bounceClick
                if (k == item.answer) {
                    solved = true
                    if (firstTry) win()
                    say(praise())
                } else {
                    firstTry = false
                    wrong = wrong + k
                    say(retry())
                }
            }.clip(RoundedCornerShape(24.dp)).background(bg).border(3.dp, Gold, RoundedCornerShape(24.dp)).padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(item.opts[k], fontSize = 24.sp, fontWeight = FontWeight.Bold, color = if (bg == Color.White) Teal else Color.White, textAlign = TextAlign.Center)
        }
    }
}

// بوابة الوالدين: سؤال حساب بسيط قبل أي شيء يخرج من التطبيق (شرط Google Play لتطبيقات الأطفال)
@Composable
fun ParentGate(onPass: () -> Unit, onCancel: () -> Unit) {
    val a = remember { (3..9).random() }
    val b = remember { (3..9).random() }
    val answer = a + b
    val opts = remember { (listOf(answer) + (6..18).filter { it != answer }.shuffled().take(3)).shuffled() }
    Column(
        Modifier.fillMaxWidth().glass(24.dp).padding(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("👨‍👩‍👧 للوالدين فقط", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Teal)
        Text("كم يساوي $a + $b ؟", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Plum)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (o in opts) {
                Pill("$o", Blue) { if (o == answer) onPass() else onCancel() }
            }
        }
        Pill("إلغاء", Slate) { onCancel() }
    }
}
