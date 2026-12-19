package com.ninas.alifba

import android.content.SharedPreferences
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// أخطاء الطفلة في الألعاب (حروف، ألوان، أرقام، كلمات) تُحفظ وتعود إليها في مواعيد متباعدة.
// بعد ثلاث إجابات صحيحة من أول محاولة، في أيام مختلفة، يخرج السؤال من القائمة.
object Mistakes {
    private var prefs: SharedPreferences? = null
    private val STEPS = intArrayOf(1, 3) // أيام الانتظار بعد الإجابة الصحيحة الأولى ثم الثانية
    private const val MAX = 60

    // عدد الأسئلة المستحقة الآن (حالة قابلة للمراقبة)
    var dueNow by mutableIntStateOf(0)
        private set

    class Entry(val kind: Char, val id: String, val box: Int, val due: Int)

    fun init(p: SharedPreferences) {
        prefs = p
        save(load().filter { valid(it) })
    }

    private fun valid(e: Entry): Boolean = when (e.kind) {
        'L' -> LETTERS.any { it.ch == e.id }
        'C' -> COLORS.any { it.name == e.id }
        'N' -> NUMS.any { it.n.toString() == e.id }
        'W' -> ALL_WORDS.any { it.emoji == e.id }
        else -> false
    }

    private fun load(): List<Entry> {
        val raw = prefs?.getString("mk_list", "") ?: ""
        val out = mutableListOf<Entry>()
        for (line in raw.split('\n')) {
            val f = line.split('|')
            if (f.size != 4 || f[0].isEmpty()) continue
            val box = f[2].toIntOrNull() ?: continue
            val due = f[3].toIntOrNull() ?: continue
            out.add(Entry(f[0][0], f[1], box, due))
        }
        return out
    }

    private fun save(l: List<Entry>) {
        prefs?.edit()?.putString("mk_list", l.joinToString("\n") { "${it.kind}|${it.id}|${it.box}|${it.due}" })?.apply()
        dueNow = l.count { it.due <= Progress.today() }
    }

    // خطأ جديد: يعود السؤال من البداية ويصبح مستحقًّا فورًا
    fun add(kind: Char, id: String) {
        val l = load().filterNot { it.kind == kind && it.id == id } + Entry(kind, id, 0, Progress.today())
        save(l.takeLast(MAX))
    }

    // إجابة صحيحة من أول محاولة: يتأخر السؤال أكثر، وبعد المرحلة الثالثة يُحذف
    fun solved(kind: Char, id: String) {
        val l = load()
        val e = l.firstOrNull { it.kind == kind && it.id == id } ?: return
        val rest = l.filter { it !== e }
        val nb = e.box + 1
        save(if (nb < 3) rest + Entry(kind, id, nb, Progress.today() + STEPS[nb - 1]) else rest)
    }

    fun due(): List<Entry> = load().filter { it.due <= Progress.today() }

    // أيام حتى أقرب مراجعة قادمة (أو null إذا لا شيء)
    fun nextIn(): Int? = load().minOfOrNull { it.due }?.let { (it - Progress.today()).coerceAtLeast(1) }
}

private class ROpt(val key: String, val text: String, val color: Color? = null)

private class RQ(
    val kind: Char, val id: String, val head: String, val title: String, val spoken: String,
    val opts: List<ROpt>, val answerKey: String, val okSay: String, val bg: Color, val fg: Color, val size: Int
)

private fun buildRQ(kind: Char, id: String): RQ? = when (kind) {
    'L' -> LETTERS.firstOrNull { it.ch == id }?.let { t ->
        val o = ((LETTERS - t).shuffled().take(2) + t).shuffled().map { ROpt(it.ch, it.ch) }
        RQ(kind, id, t.emoji, "بأي حرف تبدأ كلمة «${t.word}»؟", "بِأَيِّ حَرْفٍ تَبْدَأُ كَلِمَةُ. ${vow(t.word)}",
            o, t.ch, LETTER_NAMES[t.ch] ?: t.ch, Rose, Color.White, 60)
    }
    'C' -> COLORS.firstOrNull { it.name == id }?.let { t ->
        val o = ((COLORS - t).shuffled().take(3) + t).shuffled().map { ROpt(it.name, "", it.color) }
        RQ(kind, id, "🎨", "أين اللون ${t.name}؟", "أَيْنَ اللَّوْنُ. ${vow(t.name)}", o, t.name, t.name, Color.White, Plum, 40)
    }
    'N' -> NUMS.firstOrNull { it.n.toString() == id }?.let { t ->
        val o = ((NUMS - t).shuffled().take(2) + t).shuffled().map { ROpt(it.n.toString(), it.east) }
        RQ(kind, id, "🍎".repeat(t.n), "عُدَّ ثم اختر الرقم", "عُدَّ ثُمَّ اخْتَرِ الرَّقْمَ الصَّحِيح",
            o, t.n.toString(), t.word, Orange, Color.White, 54)
    }
    'W' -> ALL_WORDS.firstOrNull { it.emoji == id }?.let { t ->
        val o = (ALL_WORDS.filter { it.emoji != t.emoji }.shuffled().take(2) + t).shuffled().map { ROpt(it.emoji, it.emoji) }
        RQ(kind, id, "🔎", "أَيْنَ ${t.name}؟", "أَيْنَ. ${t.name}", o, t.emoji, t.name, Color.White, Plum, 56)
    }
    else -> null
}

@Composable
fun MistakeReviewScreen(say: (String) -> Unit, win: () -> Unit) {
    var round by remember { mutableIntStateOf(0) }
    val q = remember(round) { Mistakes.due().shuffled().firstNotNullOfOrNull { buildRQ(it.kind, it.id) } }
    var wrong by remember(round) { mutableStateOf(setOf<String>()) }
    LaunchedEffect(round) { if (q != null) say(q.spoken) }
    if (q == null) {
        val n = Mistakes.nextIn()
        Column(
            Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically)
        ) {
            Text("🎉", fontSize = 90.sp)
            Text("لَا أَخْطَاءَ لِلْمُرَاجَعَةِ الآن", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Teal, textAlign = TextAlign.Center)
            Text(
                if (n != null) "سَنُعِيدُ بَعْضَ الأَسْئِلَةِ بَعْدَ $n يَوْم" else "أَخْطَاءُ الأَلْعَابِ تَظْهَرُ هُنَا لِنُدَرِّبَ عَلَيْهَا",
                fontSize = 17.sp, color = Muted, textAlign = TextAlign.Center
            )
        }
        return
    }
    Column(Modifier.fillMaxSize().vScroll(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("🔁 ${Mistakes.dueNow}", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Gold)
        Text(q.head, fontSize = if (q.kind == 'N') 40.sp else 100.sp, textAlign = TextAlign.Center)
        Text(q.title, fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Plum, textAlign = TextAlign.Center)
        Pill(listenLabel()) { say(q.spoken) }
        for (row in q.opts.chunked(if (q.opts.size == 4) 2 else 3)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                for (o in row) {
                    val hint = wrong.size >= 2 && o.key == q.answerKey
                    val shape = if (o.color != null) CircleShape else RoundedCornerShape(24.dp)
                    Box(
                        Modifier.weight(1f).aspectRatio(1f).alpha(if (o.key in wrong) 0.25f else 1f)
                            .clip(shape).background(o.color ?: q.bg)
                            .border(if (hint) 7.dp else if (o.color != null) 4.dp else 2.dp, if (hint) Green else if (o.color != null) Color.White else Gold, shape)
                            .focusClick {
                                if (o.key == q.answerKey) {
                                    // أول محاولة صحيحة تُقدِّم السؤال، أما بعد خطأ فيعود من جديد
                                    if (wrong.isEmpty()) Mistakes.solved(q.kind, q.id) else Mistakes.add(q.kind, q.id)
                                    win(); say("${q.okSay}. ${praise()}"); round += 1
                                } else {
                                    wrong = wrong + o.key; say(retry())
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        if (o.color == null) Text(o.text, fontSize = q.size.sp, fontWeight = FontWeight.Bold, color = q.fg)
                    }
                }
            }
        }
    }
}
