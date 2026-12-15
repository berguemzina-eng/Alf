package com.ninas.alifba

import android.content.SharedPreferences
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// ---- حفظ التقدّم في الذاكرة المحلية (بلا إنترنت) ----
fun memGet(prefs: SharedPreferences, s: Int): Set<Int> =
    (prefs.getString("m_" + SURAHS[s].key, "") ?: "").split(",").mapNotNull { it.toIntOrNull() }.toSet()

fun memPut(prefs: SharedPreferences, s: Int, set: Set<Int>) {
    prefs.edit().putString("m_" + SURAHS[s].key, set.sorted().joinToString(",")).apply()
}

fun wordsOf(ayah: String): List<String> = ayah.split(" ").filter { it.isNotEmpty() }

// الآيات الطويلة (مثل آية الكرسي) تُرتَّب على شكل مقاطع من ٤ كلمات
fun partsOf(ayah: String): List<String> {
    val w = wordsOf(ayah)
    return if (w.size <= 10) w else w.chunked(4).map { it.joinToString(" ") }
}

// ---- قائمة السور ----
@Composable
fun QuranScreen(prefs: SharedPreferences, open: (Int) -> Unit) {
    var tab by remember { mutableIntStateOf(0) }
    val ids = if (tab == 0) KID_IDS else ALL_IDS
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(BASMALA, Modifier.fillMaxWidth(), fontSize = 26.sp, color = Gold, textAlign = TextAlign.Center, fontWeight = FontWeight.Bold)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)) {
            Choice("⭐ سور الأطفال", tab == 0) { tab = 0 }
            Choice("📖 المصحف كاملاً", tab == 1) { tab = 1 }
        }
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            itemsIndexed(ids) { n, i ->
                val s = SURAHS[i]
                val done = memGet(prefs, i).size
                val all = done >= s.ayahs.size
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(if (all) Color(0xFFDFF3E4) else Color.White)
                        .clickable { open(i) }.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(Modifier.size(44.dp).clip(CircleShape).background(Teal), contentAlignment = Alignment.Center) {
                        Text(if (tab == 0) "${n + 1}" else "${s.no}", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    }
                    Column(Modifier.weight(1f)) {
                        Text(surahLabel(s), fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Plum)
                        Text("${s.ayahs.size} آيَات", fontSize = 15.sp, color = Color.Gray)
                    }
                    Text(if (all) "🏆" else if (done > 0) "$done/${s.ayahs.size}" else "", fontSize = 18.sp, color = Teal, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// ---- صفحة السورة: قراءة آية آية والاستماع ----
@Composable
fun SurahScreen(i: Int, say: (String) -> Unit, prefs: SharedPreferences, memorize: () -> Unit, quiz: () -> Unit) {
    val s = SURAHS[i]
    val mem = memGet(prefs, i)
    val ctx = LocalContext.current
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(s.meaning, Modifier.fillMaxWidth(), fontSize = 18.sp, lineHeight = 28.sp, color = Plum, textAlign = TextAlign.Center)
        if (s.basmala) {
            Text(BASMALA, Modifier.fillMaxWidth(), fontSize = 24.sp, color = Teal, textAlign = TextAlign.Center, fontWeight = FontWeight.Bold)
        }
        var dlMsg by remember(i) { mutableStateOf("") }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
            Pill("📥 حَمِّلْ هَذِهِ السُّورَة", Blue) {
                if (Audio.downloading) return@Pill
                dlMsg = "جَارٍ التَّحْمِيل…"
                Audio.downloadMany(listOf(i), { d, t -> dlMsg = "$d / $t" }) { ok ->
                    dlMsg = if (ok) "جَاهِزَةٌ بِلَا إِنْتَرْنِت ✅" else "تَعَذَّرَ التَّحْمِيل، تَأَكَّدْ مِنَ الإِنْتَرْنِت"
                }
            }
            if (dlMsg.isNotEmpty()) Text(dlMsg, fontSize = 15.sp, color = Gold, fontWeight = FontWeight.Bold)
        }
        var rep by remember { mutableIntStateOf(1) }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
            Text("🔁 تَكْرَارُ الآيَة:", fontSize = 17.sp, color = Plum)
            for (n in listOf(1, 3, 5, 10)) {
                Box(
                    Modifier.clip(RoundedCornerShape(16.dp)).background(if (rep == n) Teal else Color.White)
                        .bounceClick { rep = n }.padding(horizontal = 14.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("×$n", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = if (rep == n) Color.White else Plum)
                }
            }
        }
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            itemsIndexed(s.ayahs) { idx, ayah ->
                val playing = Audio.nowSurah == s.no && Audio.nowAyah == s.start + idx
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(if (playing) Color(0xFFFFF0CC) else Color.White)
                        .clickable { Audio.playRepeat(i, idx, ayah, rep) }.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(Modifier.size(34.dp).clip(CircleShape).background(if (idx in mem) Green else Gold), contentAlignment = Alignment.Center) {
                        Text(if (idx in mem) "✓" else "${idx + 1}", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    }
                    if (playing) {
                        val words = ayah.split(" ").filter { it.isNotBlank() }
                        val txt = buildAnnotatedString {
                            words.forEachIndexed { k, w ->
                                withStyle(SpanStyle(color = if (k <= Audio.nowWord) Color(0xFFD6336C) else Plum, fontWeight = if (k == Audio.nowWord) FontWeight.Bold else FontWeight.Normal)) { append(w) }
                                if (k < words.size - 1) append(" ")
                            }
                        }
                        Text(txt, Modifier.weight(1f), fontSize = 26.sp, lineHeight = 44.sp, textAlign = TextAlign.Center)
                    } else {
                        Text(ayah, Modifier.weight(1f), fontSize = 26.sp, lineHeight = 44.sp, color = Plum, textAlign = TextAlign.Center)
                    }
                }
            }
            item {
                Text("💡 اسمع القراءة الصحيحة من والديك أو من قارئ ماهر؛ صوت الهاتف للمساعدة فقط.", Modifier.fillMaxWidth().padding(vertical = 8.dp), fontSize = 14.sp, color = Color.Gray, textAlign = TextAlign.Center)
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
            Pill("▶ السورة") { Audio.playSurah(i) }
            Pill("⬇️ تحميل", Blue) {
                Toast.makeText(ctx, "جارٍ تحميل التلاوة…", Toast.LENGTH_SHORT).show()
                Audio.downloadSurah(i) { ok ->
                    Toast.makeText(ctx, if (ok) "تم التحميل، تعمل الآن بلا إنترنت ✅" else "تعذّر التحميل، تأكد من الإنترنت", Toast.LENGTH_LONG).show()
                }
            }
            Pill("🧠 حفظ", Rose, memorize)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            Pill("📝 اختبر حفظك", Green, quiz)
        }
        var recording by remember { mutableStateOf(false) }
        var has by remember { mutableStateOf(MyVoice.has(s.key)) }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
            Pill(if (recording) "⏹ أَوْقِفِ التَّسْجِيل" else "🎙️ سَجِّلْ تِلَاوَتِي", if (recording) Rose else Orange) {
                if (recording) {
                    MyVoice.stopRecording()
                    recording = false
                    has = MyVoice.has(s.key)
                } else {
                    Audio.stop()
                    MyVoice.askMic { ok ->
                        if (ok) {
                            recording = MyVoice.startRecording(s.key)
                            if (!recording) Toast.makeText(ctx, "تعذّر بدء التسجيل", Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(ctx, "نحتاج إذن الميكروفون لتسجيل تلاوتك", Toast.LENGTH_LONG).show()
                        }
                    }
                }
            }
            if (has && !recording) {
                Pill("▶ تِلَاوَتِي", Blue) { Audio.stop(); MyVoice.play(s.key) }
                Pill("🗑", Slate) { MyVoice.delete(s.key); has = false }
            }
        }
    }
}

// ---- طريقة الحفظ: ٥ خطوات لكل آية ----
@Composable
fun AyahCard(text: String) {
    Box(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(Color.White).border(3.dp, Gold, RoundedCornerShape(28.dp)).padding(18.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, fontSize = 30.sp, lineHeight = 50.sp, color = Plum, textAlign = TextAlign.Center, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun WordChip(text: String, bg: Color, fg: Color = Plum, onClick: () -> Unit) {
    Box(Modifier.clip(RoundedCornerShape(16.dp)).background(bg).clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 8.dp)) {
        Text(text, fontSize = 26.sp, color = fg, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun StepListen(ayah: String, say: (String) -> Unit, next: () -> Unit) {
    LaunchedEffect(ayah) { Audio.playCurrent(ayah) }
    AyahCard(ayah)
    Spacer(Modifier.height(12.dp))
    Text("استمع جيدًا إلى الآية", fontSize = 22.sp, color = Plum)
    Spacer(Modifier.height(8.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Pill(listenLabel()) { Audio.playCurrent(ayah) }
        Pill("التَّالِي ➜", Rose, next)
    }
}

@Composable
fun StepRepeat(ayah: String, say: (String) -> Unit, next: () -> Unit) {
    var reps by remember { mutableIntStateOf(0) }
    AyahCard(ayah)
    Spacer(Modifier.height(12.dp))
    Text("استمع ثم ردّد الآية بصوتك ٣ مرات", fontSize = 22.sp, color = Plum, textAlign = TextAlign.Center)
    Spacer(Modifier.height(8.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Pill(listenLabel()) { Audio.playCurrent(ayah) }
        if (reps < 3) Pill("✅ رَدَّدْتُ ($reps/3)", Green) { reps += 1 } else Pill("التَّالِي ➜", Rose, next)
    }
}

// إخفاء تدريجي للكلمات: المستوى ١ يخفي كلمة من كل ثلاث، ٢ يخفي اثنتين، ٣ يخفي الكل
fun isHidden(idx: Int, n: Int, level: Int): Boolean = when (level) {
    1 -> if (n < 3) idx == n - 1 else idx % 3 == 2
    2 -> if (n <= 2) true else idx % 3 != 0
    else -> true
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StepHide(ayah: String, say: (String) -> Unit, next: () -> Unit) {
    val words = wordsOf(ayah)
    var level by remember { mutableIntStateOf(1) }
    var revealed by remember { mutableStateOf(setOf<Int>()) }
    Text("المستوى $level من ٣ — اضغط على المربع لتتذكر الكلمة", fontSize = 20.sp, color = Plum, textAlign = TextAlign.Center)
    Spacer(Modifier.height(10.dp))
    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(Color.White).border(3.dp, Gold, RoundedCornerShape(28.dp)).padding(16.dp), contentAlignment = Alignment.Center) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            words.forEachIndexed { idx, w ->
                if (isHidden(idx, words.size, level) && idx !in revealed) {
                    WordChip("؟؟؟", Gold, Color.White) { revealed = revealed + idx; say(w) }
                } else {
                    WordChip(w, Color(0xFFF3EAF7)) { say(w) }
                }
            }
        }
    }
    Spacer(Modifier.height(12.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Pill(listenLabel()) { Audio.playCurrent(ayah) }
        if (level < 3) Pill("🙈 أَخْفِ أَكْثَر", Teal) { level += 1; revealed = setOf() } else Pill("التَّالِي ➜", Rose, next)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StepOrder(ayah: String, say: (String) -> Unit, win: () -> Unit, next: () -> Unit) {
    val words = partsOf(ayah)
    val order = remember { words.indices.shuffled() }
    var used by remember { mutableStateOf(listOf<Int>()) }
    var misses by remember { mutableIntStateOf(0) }
    val complete = used.size == words.size
    Text("رتّب الكلمات بالترتيب الصحيح", fontSize = 22.sp, color = Plum)
    Spacer(Modifier.height(10.dp))
    AyahCard(if (used.isEmpty()) "…" else used.joinToString(" ") { words[order[it]] })
    Spacer(Modifier.height(12.dp))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        order.indices.forEach { p ->
            if (p !in used) {
                val isNext = !complete && words[order[p]] == words[used.size]
                WordChip(words[order[p]], if (misses >= 2 && isNext) Color(0xFFBDEFD8) else Color(0xFFF3EAF7)) {
                    if (!complete && words[order[p]] == words[used.size]) {
                        used = used + p
                        if (used.size == words.size) { win(); Audio.playCurrent(ayah) }
                    } else if (!complete) {
                        misses += 1
                        say(retry())
                    }
                }
            }
        }
    }
    Spacer(Modifier.height(12.dp))
    if (complete) Pill("التَّالِي ➜", Rose, next)
}

@Composable
fun StepConfirm(ayah: String, say: (String) -> Unit, again: () -> Unit, done: () -> Unit) {
    var peek by remember { mutableStateOf(false) }
    Text("أَغْمِضْ عَيْنَيْكَ وَقُلِ الآيَةَ مِنْ ذَاكِرَتِكَ", fontSize = 22.sp, color = Plum, textAlign = TextAlign.Center)
    Spacer(Modifier.height(10.dp))
    AyahCard(if (peek) ayah else "؟؟؟")
    Spacer(Modifier.height(12.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Pill(if (peek) listenLabel() else "👁️ أَظْهِر", Teal) { peek = true; Audio.playCurrent(ayah) }
        Pill("🔁 أُعِيد", Orange, again)
    }
    Spacer(Modifier.height(10.dp))
    Pill("✅ حَفِظْتُهَا", Green, done)
}

@Composable
fun MemorizeScreen(i: Int, say: (String) -> Unit, prefs: SharedPreferences, win: () -> Unit) {
    val s = SURAHS[i]
    val n = s.ayahs.size
    var mem by remember { mutableStateOf(memGet(prefs, i)) }
    var showDone by remember { mutableStateOf(memGet(prefs, i).size >= n) }
    var a by remember { mutableIntStateOf(s.ayahs.indices.firstOrNull { it !in mem } ?: 0) }
    var step by remember { mutableIntStateOf(0) }
    Audio.curSurah = i
    Audio.curAyah = a
    val titles = listOf("١ • استمع", "٢ • ردّد", "٣ • تذكّر", "٤ • رتّب", "٥ • احفظ")

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
        if (showDone) {
            LaunchedEffect(Unit) { say("الحَمْدُ لِلَّه، أَتْمَمْتَ حِفْظَ ${s.name}") }
            Text("🏆", fontSize = 100.sp)
            Text("مَا شَاءَ اللَّه!", fontSize = 30.sp, fontWeight = FontWeight.Bold, color = Teal)
            Text("حَفِظْتَ ${s.name}", fontSize = 24.sp, color = Plum, textAlign = TextAlign.Center)
            Spacer(Modifier.height(8.dp))
            Text("﴿وَلَقَدْ يَسَّرْنَا الْقُرْآنَ لِلذِّكْرِ﴾", fontSize = 20.sp, color = Teal, textAlign = TextAlign.Center)
            Spacer(Modifier.height(16.dp))
            Pill("🔁 رَاجِعِ السُّورَة") { showDone = false; a = 0; step = 0 }
        } else {
            Text("الآيَة ${a + 1} مِنْ $n", fontSize = 18.sp, color = Color.Gray)
            Text(titles[step], fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Teal)
            Row(Modifier.padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (k in 0..4) Box(Modifier.size(12.dp).clip(CircleShape).background(if (k <= step) Gold else Color(0xFFDDD5C8)))
            }
            val ayah = s.ayahs[a]
            key(a, step) {
                when (step) {
                    0 -> StepListen(ayah, say) { step = 1 }
                    1 -> StepRepeat(ayah, say) { step = 2 }
                    2 -> StepHide(ayah, say) { step = 3 }
                    3 -> StepOrder(ayah, say, win) { step = 4 }
                    else -> StepConfirm(ayah, say, { step = 0 }) {
                        val newMem = mem + a
                        mem = newMem
                        memPut(prefs, i, newMem)
                        win()
                        if (newMem.size >= n) {
                            Progress.schedule(prefs, i)
                            showDone = true
                        } else {
                            say(praise())
                            a = s.ayahs.indices.firstOrNull { it > a && it !in newMem } ?: s.ayahs.indices.first { it !in newMem }
                            step = 0
                        }
                    }
                }
            }
        }
    }
}


// ---- اختبار الحفظ: أكمل الكلمة الناقصة ----
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SurahQuizScreen(i: Int, say: (String) -> Unit, win: () -> Unit, prefs: SharedPreferences) {
    val s = SURAHS[i]
    var round by remember { mutableIntStateOf(0) }
    val q = remember(round) {
        val cand = s.ayahs.filter { wordsOf(it).size >= 2 }
        val ayah = (if (cand.isEmpty()) s.ayahs else cand).random()
        val ws = wordsOf(ayah)
        val hide = ws.indices.random()
        val pool = s.ayahs.flatMap { wordsOf(it) }.filter { it != ws[hide] }.distinct().shuffled().take(2)
        Triple(ayah, hide, (pool + ws[hide]).shuffled())
    }
    var wrong by remember(round) { mutableStateOf(setOf<String>()) }
    val ws = wordsOf(q.first)
    val answer = ws[q.second]
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("أَكْمِلِ الكَلِمَةَ النَّاقِصَة", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Plum)
        Spacer(Modifier.height(12.dp))
        AyahCard(ws.mapIndexed { idx, w -> if (idx == q.second) "؟؟؟" else w }.joinToString(" "))
        Spacer(Modifier.height(16.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            q.third.forEach { opt ->
                Box(Modifier.alpha(if (opt in wrong) 0.25f else 1f)) {
                    WordChip(opt, Color(0xFFF3EAF7)) {
                        if (opt == answer) {
                            Progress.reviewed(prefs, i, wrong.isEmpty())
                            win()
                            Audio.playAyah(i, s.ayahs.indexOf(q.first), q.first)
                            round += 1
                        } else {
                            wrong = wrong + opt
                            say(retry())
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Pill(listenLabel()) { Audio.playAyah(i, s.ayahs.indexOf(q.first), q.first) }
    }
}
