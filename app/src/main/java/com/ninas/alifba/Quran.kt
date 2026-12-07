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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// ---- حفظ التقدّم في الذاكرة المحلية (بلا إنترنت) ----
fun memGet(prefs: SharedPreferences, s: Int): Set<Int> =
    (prefs.getString("mem$s", "") ?: "").split(",").mapNotNull { it.toIntOrNull() }.toSet()

fun memPut(prefs: SharedPreferences, s: Int, set: Set<Int>) {
    prefs.edit().putString("mem$s", set.sorted().joinToString(",")).apply()
}

fun wordsOf(ayah: String): List<String> = ayah.split(" ").filter { it.isNotEmpty() }

// ---- قائمة السور ----
@Composable
fun QuranScreen(prefs: SharedPreferences, open: (Int) -> Unit) {
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(BASMALA, Modifier.fillMaxWidth(), fontSize = 26.sp, color = Teal, textAlign = TextAlign.Center, fontWeight = FontWeight.Bold)
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            itemsIndexed(SURAHS) { i, s ->
                val done = memGet(prefs, i).size
                val all = done >= s.ayahs.size
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(if (all) Color(0xFFDFF3E4) else Color.White)
                        .clickable { open(i) }.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(Modifier.size(44.dp).clip(CircleShape).background(Teal), contentAlignment = Alignment.Center) {
                        Text("${i + 1}", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    }
                    Column(Modifier.weight(1f)) {
                        Text("سُورَةُ ${s.name}", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Plum)
                        Text("${s.ayahs.size} آيَات", fontSize = 15.sp, color = Color.Gray)
                    }
                    Text(if (all) "🏆" else "$done/${s.ayahs.size}", fontSize = 18.sp, color = Teal, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// ---- صفحة السورة: قراءة آية آية والاستماع ----
@Composable
fun SurahScreen(i: Int, say: (String) -> Unit, prefs: SharedPreferences, memorize: () -> Unit) {
    val s = SURAHS[i]
    val mem = memGet(prefs, i)
    val ctx = LocalContext.current
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(s.meaning, Modifier.fillMaxWidth(), fontSize = 18.sp, lineHeight = 28.sp, color = Plum, textAlign = TextAlign.Center)
        if (s.basmala) {
            Text(BASMALA, Modifier.fillMaxWidth(), fontSize = 24.sp, color = Teal, textAlign = TextAlign.Center, fontWeight = FontWeight.Bold)
        }
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            itemsIndexed(s.ayahs) { idx, ayah ->
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Color.White)
                        .clickable { Audio.playAyah(i, idx, ayah) }.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(Modifier.size(34.dp).clip(CircleShape).background(if (idx in mem) Green else Gold), contentAlignment = Alignment.Center) {
                        Text(if (idx in mem) "✓" else "${idx + 1}", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    }
                    Text(ayah, Modifier.weight(1f), fontSize = 26.sp, lineHeight = 44.sp, color = Plum, textAlign = TextAlign.Center)
                }
            }
        }
        Text("💡 اسمع القراءة الصحيحة من والديك أو من قارئ ماهر؛ صوت الهاتف للمساعدة فقط.", Modifier.fillMaxWidth(), fontSize = 13.sp, color = Color.Gray, textAlign = TextAlign.Center)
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
    Text("استمع جيدًا إلى الآية", fontSize = 18.sp, color = Plum)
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
    Text("استمع ثم ردّد الآية بصوتك ٣ مرات", fontSize = 18.sp, color = Plum, textAlign = TextAlign.Center)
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
    Text("المستوى $level من ٣ — اضغط على المربع لتتذكر الكلمة", fontSize = 17.sp, color = Plum, textAlign = TextAlign.Center)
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
    val words = wordsOf(ayah)
    val order = remember { words.indices.shuffled() }
    var used by remember { mutableStateOf(listOf<Int>()) }
    val complete = used.size == words.size
    Text("رتّب الكلمات بالترتيب الصحيح", fontSize = 18.sp, color = Plum)
    Spacer(Modifier.height(10.dp))
    AyahCard(if (used.isEmpty()) "…" else used.joinToString(" ") { words[order[it]] })
    Spacer(Modifier.height(12.dp))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        order.indices.forEach { p ->
            if (p !in used) {
                WordChip(words[order[p]], Color(0xFFF3EAF7)) {
                    if (!complete && words[order[p]] == words[used.size]) {
                        used = used + p
                        if (used.size == words.size) { win(); Audio.playCurrent(ayah) }
                    } else if (!complete) {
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
    Text("أَغْمِضْ عَيْنَيْكَ وَقُلِ الآيَةَ مِنْ ذَاكِرَتِكَ", fontSize = 20.sp, color = Plum, textAlign = TextAlign.Center)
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
            LaunchedEffect(Unit) { say("الحَمْدُ لِلَّه، أَتْمَمْتَ حِفْظَ سُورَةِ ${s.name}") }
            Text("🏆", fontSize = 100.sp)
            Text("مَا شَاءَ اللَّه!", fontSize = 30.sp, fontWeight = FontWeight.Bold, color = Teal)
            Text("حَفِظْتَ سُورَةَ ${s.name}", fontSize = 24.sp, color = Plum, textAlign = TextAlign.Center)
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
