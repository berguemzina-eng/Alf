package com.ninas.alifba

import android.content.SharedPreferences
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class Badge(val emoji: String, val title: String, val hint: String, val got: Boolean)

// نظام التقدّم: الأيام المتتالية، المستويات، الهدف اليومي، الأوسمة، والمراجعة المتباعدة للمحفوظ
object Progress {
    const val DAILY_GOAL = 5
    const val STARS_PER_LEVEL = 25

    // فواصل المراجعة بالأيام لكل مستوى حفظ (طريقة لايتنر)
    private val INTERVALS = intArrayOf(1, 2, 4, 7, 14, 30, 60)

    fun today(): Int {
        val now = System.currentTimeMillis()
        return ((now + java.util.TimeZone.getDefault().getOffset(now)) / 86_400_000L).toInt()
    }

    // ---- الأيام المتتالية ----
    fun touch(prefs: SharedPreferences) {
        val d = today()
        val last = prefs.getInt("st_last", -1)
        if (last == d) return
        val count = if (last == d - 1) prefs.getInt("st_count", 0) + 1 else 1
        val best = maxOf(count, prefs.getInt("st_best", 0))
        prefs.edit().putInt("st_last", d).putInt("st_count", count).putInt("st_best", best).apply()
    }

    fun streak(prefs: SharedPreferences): Int {
        val last = prefs.getInt("st_last", -1)
        val d = today()
        return if (last == d || last == d - 1) prefs.getInt("st_count", 0) else 0
    }

    fun bestStreak(prefs: SharedPreferences): Int = prefs.getInt("st_best", 0)

    // ---- الهدف اليومي ----
    fun addWin(prefs: SharedPreferences) {
        val d = today()
        val n = if (prefs.getInt("dw_day", -1) == d) prefs.getInt("dw_n", 0) + 1 else 1
        val e = prefs.edit().putInt("dw_day", d).putInt("dw_n", n).putInt("dl_$d", prefs.getInt("dl_$d", 0) + 1)
        if (n >= DAILY_GOAL) e.putBoolean("b_goal", true)
        e.apply()
    }

    fun todayWins(prefs: SharedPreferences): Int =
        if (prefs.getInt("dw_day", -1) == today()) prefs.getInt("dw_n", 0) else 0

    // ---- المستويات ----
    fun level(stars: Int): Int = stars / STARS_PER_LEVEL + 1
    fun levelProgress(stars: Int): Float = (stars % STARS_PER_LEVEL).toFloat() / STARS_PER_LEVEL
    fun levelTitle(stars: Int): String {
        val l = level(stars)
        return when {
            l >= 10 -> "حَافِظٌ مُتْقِن"
            l >= 7 -> "عَالِمٌ صَغِير"
            l >= 4 -> "نَجْمٌ سَاطِع"
            l >= 2 -> "مُجْتَهِد"
            else -> "بُرْعُمٌ جَدِيد"
        }
    }

    // ---- المراجعة المتباعدة ----
    private fun isFull(prefs: SharedPreferences, i: Int): Boolean = memGet(prefs, i).size >= SURAHS[i].ayahs.size

    // [مستوى الحفظ، يوم الاستحقاق] أو null إن لم تُحفظ السورة بعد
    private fun load(prefs: SharedPreferences, i: Int): IntArray? {
        val raw = prefs.getString("sr_" + SURAHS[i].key, null)
        if (raw != null) {
            val p = raw.split(",")
            if (p.size == 2) {
                val b = p[0].toIntOrNull()
                val d = p[1].toIntOrNull()
                if (b != null && d != null) return intArrayOf(b, d)
            }
        }
        return if (isFull(prefs, i)) intArrayOf(1, today()) else null
    }

    private fun save(prefs: SharedPreferences, i: Int, box: Int, due: Int) {
        prefs.edit().putString("sr_" + SURAHS[i].key, "$box,$due").apply()
    }

    // عند إتمام حفظ سورة: أول مراجعة غدًا
    fun schedule(prefs: SharedPreferences, i: Int) {
        if (prefs.getString("sr_" + SURAHS[i].key, null) == null) save(prefs, i, 1, today() + 1)
    }

    // نتيجة مراجعة: النجاح يرفع المستوى فتتباعد المراجعات، والخطأ يعيد السورة إلى الغد
    fun reviewed(prefs: SharedPreferences, i: Int, ok: Boolean) {
        val e = load(prefs, i) ?: return
        if (e[1] > today()) return
        if (ok) {
            val b = minOf(e[0] + 1, INTERVALS.size)
            save(prefs, i, b, today() + INTERVALS[b - 1])
        } else {
            save(prefs, i, 1, today() + 1)
        }
    }

    fun due(prefs: SharedPreferences): List<Int> =
        SURAHS.indices.filter { val e = load(prefs, it); e != null && e[1] <= today() }

    // عدد الأيام حتى أقرب مراجعة قادمة، أو null
    fun nextDueIn(prefs: SharedPreferences): Int? {
        var best: Int? = null
        for (i in SURAHS.indices) {
            val e = load(prefs, i) ?: continue
            val d = e[1] - today()
            if (d > 0 && (best == null || d < best)) best = d
        }
        return best
    }

    fun memorizedCount(prefs: SharedPreferences): Int = SURAHS.indices.count { isFull(prefs, it) }

    fun memorizedList(prefs: SharedPreferences): List<Int> = SURAHS.indices.filter { isFull(prefs, it) }

    // ---- الملصقات وصندوق اليوم ----
    val STICKERS = listOf(
        "🦁", "🐘", "🦒", "🐬", "🦋", "🐢", "🦉", "🐧", "🌈", "🚀",
        "🏰", "🕌", "🌙", "⭐", "🍎", "🌹", "🎈", "🧩", "🚲", "⛵"
    )

    fun stickersOwned(prefs: SharedPreferences): Set<Int> =
        (prefs.getString("stk", "") ?: "").split(",").mapNotNull { it.toIntOrNull() }.toSet()

    fun chestOpenedToday(prefs: SharedPreferences): Boolean = prefs.getInt("chest_day", -1) == today()

    fun canOpenChest(prefs: SharedPreferences): Boolean = todayWins(prefs) >= DAILY_GOAL && !chestOpenedToday(prefs)

    // يفتح الصندوق: ملصق جديد عشوائي (وإن اكتملت المجموعة يُعاد أي ملصق)
    fun openChest(prefs: SharedPreferences): Int {
        val owned = stickersOwned(prefs)
        val pool = STICKERS.indices.filter { it !in owned }.ifEmpty { STICKERS.indices.toList() }
        val pick = pool.random()
        prefs.edit().putInt("chest_day", today()).putString("stk", (owned + pick).sorted().joinToString(",")).apply()
        return pick
    }

    // ---- الشخصيات: تُفتح بالمستوى ----
    val AVATARS = listOf(
        "🐱" to 1, "🐰" to 1, "🦁" to 2, "🐼" to 3, "🦄" to 4,
        "🚀" to 5, "🐉" to 6, "🦅" to 8, "👑" to 10, "🌙" to 12
    )

    fun avatar(prefs: SharedPreferences): String = AVATARS.getOrNull(prefs.getInt("avatar", 0))?.first ?: "🐱"

    // ---- العادات اليومية ----
    val HABITS = listOf(
        "🌅" to "أَذْكَارُ الصَّبَاح",
        "🕌" to "صَلَّيْتُ فِي وَقْتِهَا",
        "📖" to "قَرَأْتُ القُرْآن",
        "🍽️" to "قُلْتُ بِسْمِ اللَّهِ قَبْلَ الأَكْل",
        "👨‍👩‍👧" to "بَرَرْتُ وَالِدَيَّ",
        "🧹" to "رَتَّبْتُ غُرْفَتِي",
        "😊" to "ابْتَسَمْتُ لِأَحَد",
        "🌙" to "أَذْكَارُ النَّوْم"
    )

    fun habitsDone(prefs: SharedPreferences): Set<Int> =
        if (prefs.getInt("hb_day", -1) == today())
            (prefs.getString("hb_set", "") ?: "").split(",").mapNotNull { it.toIntOrNull() }.toSet()
        else emptySet()

    fun markHabit(prefs: SharedPreferences, idx: Int): Set<Int> {
        val s = habitsDone(prefs) + idx
        prefs.edit().putInt("hb_day", today()).putString("hb_set", s.sorted().joinToString(",")).apply()
        return s
    }

    // ---- الأوسمة ----
    fun badges(prefs: SharedPreferences, stars: Int): List<Badge> {
        val best = bestStreak(prefs)
        val mem = memorizedCount(prefs)
        return listOf(
            Badge("⭐", "أَوَّلُ نَجْمَة", "اجْمَعْ نَجْمَة", stars >= 1),
            Badge("🌟", "مِئَةُ نَجْمَة", "اجْمَعْ ١٠٠ نَجْمَة", stars >= 100),
            Badge("💫", "خَمْسُمِئَةِ نَجْمَة", "اجْمَعْ ٥٠٠ نَجْمَة", stars >= 500),
            Badge("🔥", "ثَلَاثَةُ أَيَّام", "٣ أَيَّامٍ مُتَتَالِيَة", best >= 3),
            Badge("📅", "أُسْبُوعٌ كَامِل", "٧ أَيَّامٍ مُتَتَالِيَة", best >= 7),
            Badge("🏆", "شَهْرٌ كَامِل", "٣٠ يَوْمًا مُتَتَالِيَة", best >= 30),
            Badge("📖", "أَوَّلُ سُورَة", "احْفَظْ سُورَةً كَامِلَة", mem >= 1),
            Badge("📚", "خَمْسُ سُوَر", "احْفَظْ ٥ سُوَر", mem >= 5),
            Badge("🕌", "عَشْرُ سُوَر", "احْفَظْ ١٠ سُوَر", mem >= 10),
            Badge("🎯", "هَدَفُ اليَوْم", "أَكْمِلْ هَدَفَ اليَوْم", prefs.getBoolean("b_goal", false)),
            Badge("🎁", "جَامِعُ المُلْصَقَات", "اجْمَعْ ٥ مُلْصَقَات", stickersOwned(prefs).size >= 5)
        )
    }
}

@Composable
fun ProgressBar(fraction: Float, color: Color) {
    Box(Modifier.fillMaxWidth().height(12.dp).clip(RoundedCornerShape(6.dp)).background(Color(0xFFE9E0D2))) {
        Box(Modifier.fillMaxWidth(fraction.coerceIn(0.03f, 1f)).fillMaxHeight().clip(RoundedCornerShape(6.dp)).background(color))
    }
}

// بطاقة الحالة في الصفحة الرئيسية: حلقة الهدف اليومي، المستوى، النجوم، الأيام المتتالية
@Composable
fun HomeStatus(prefs: SharedPreferences, stars: Int) {
    val streak = Progress.streak(prefs)
    val wins = Progress.todayWins(prefs).coerceAtMost(Progress.DAILY_GOAL)
    Row(
        Modifier.fillMaxWidth().glass(22.dp).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ProgressRing(wins.toFloat() / Progress.DAILY_GOAL, Modifier.size(62.dp), Green) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("🎯", fontSize = 16.sp)
                Text("$wins/${Progress.DAILY_GOAL}", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Green)
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("المُسْتَوَى ${Progress.level(stars)} • ${Progress.levelTitle(stars)}", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Plum)
            ProgressBar(Progress.levelProgress(stars), Gold)
            Text("⭐ $stars     🔥 $streak", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Orange)
        }
    }
}

// بطاقة "تابع حفظك" للسورة التي كان الطفل يعمل عليها
@Composable
fun ContinueCard(prefs: SharedPreferences, i: Int, onClick: () -> Unit) {
    val s = SURAHS[i]
    val n = s.ayahs.size
    val done = memGet(prefs, i).size
    Row(
        Modifier.fillMaxWidth().glass(26.dp, Color(0xFFE3F4F1)).bounceClick(onClick).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("📖", fontSize = 36.sp)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("تَابِعْ حِفْظَكَ", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Teal)
            Text(surahLabel(s), fontSize = 21.sp, fontWeight = FontWeight.Bold, color = Plum)
            ProgressBar(done.toFloat() / n, Teal)
        }
        Text("$done/$n", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Teal)
    }
}

@Composable
fun StatBox(emoji: String, value: String, label: String, modifier: Modifier) {
    Column(
        modifier.glass(20.dp).padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(emoji, fontSize = 26.sp)
        Text(value, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Teal)
        Text(label, fontSize = 15.sp, color = Color.Gray, textAlign = TextAlign.Center)
    }
}

@Composable
fun AchievementsScreen(prefs: SharedPreferences, stars: Int) {
    val badges = Progress.badges(prefs, stars)
    val wins = Progress.todayWins(prefs).coerceAtMost(Progress.DAILY_GOAL)
    val ctx = LocalContext.current
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        var gate by remember { mutableStateOf(false) }
        if (gate) {
            ParentGate(onPass = {
                gate = false
                ShareCard.share(ctx, Profiles.activeName(ctx), Progress.level(stars), Progress.levelTitle(stars), stars, Progress.streak(prefs), Progress.memorizedCount(prefs))
            }, onCancel = { gate = false })
        } else {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                Pill("📤 شَارِكْ إِنْجَازِي", Blue) { gate = true }
            }
        }
        Column(
            Modifier.fillMaxWidth().glass(24.dp).padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("المُسْتَوَى ${Progress.level(stars)}", fontSize = 30.sp, fontWeight = FontWeight.Bold, color = Teal)
            Text(Progress.levelTitle(stars), fontSize = 20.sp, color = Plum)
            ProgressBar(Progress.levelProgress(stars), Gold)
            val left = Progress.STARS_PER_LEVEL - stars % Progress.STARS_PER_LEVEL
            Text("بَقِيَ $left نَجْمَة لِلمُسْتَوَى التَّالِي", fontSize = 14.sp, color = Color.Gray)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatBox("🔥", "${Progress.streak(prefs)}", "أَيَّامٌ مُتَتَالِيَة", Modifier.weight(1f))
            StatBox("🥇", "${Progress.bestStreak(prefs)}", "أَفْضَلُ سِلْسِلَة", Modifier.weight(1f))
            StatBox("⭐", "$stars", "نُجُوم", Modifier.weight(1f))
            StatBox("📖", "${Progress.memorizedCount(prefs)}", "سُوَرٌ مَحْفُوظَة", Modifier.weight(1f))
        }
        Column(
            Modifier.fillMaxWidth().glass(24.dp).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("🎯 هَدَفُ اليَوْم: $wins مِنْ ${Progress.DAILY_GOAL}", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Plum)
            ProgressBar(wins.toFloat() / Progress.DAILY_GOAL, Green)
        }
        var sel by remember { mutableIntStateOf(prefs.getInt("avatar", 0)) }
        val lvl = Progress.level(stars)
        Text("🎭 شَخْصِيَّتِي", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Color(0xFFEDE6FA))
        for (row in Progress.AVATARS.withIndex().toList().chunked(5)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (iv in row) {
                    val open = lvl >= iv.value.second
                    Column(
                        Modifier.weight(1f).clip(RoundedCornerShape(18.dp))
                            .background(if (sel == iv.index) Color(0xFFFFE08A) else Color.White)
                            .clickable(enabled = open) { sel = iv.index; prefs.edit().putInt("avatar", iv.index).apply() }
                            .padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(if (open) iv.value.first else "🔒", fontSize = 30.sp)
                        Text(if (open) "" else "م${iv.value.second}", fontSize = 13.sp, color = Color.Gray)
                    }
                }
                repeat(5 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("🏅 أَوْسِمَتِي", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Color(0xFFEDE6FA))
            Text("${badges.count { it.got }}/${badges.size}", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Gold)
        }
        for (row in badges.chunked(3)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                for (b in row) {
                    Column(
                        Modifier.weight(1f).clip(RoundedCornerShape(20.dp))
                            .background(if (b.got) Color(0xFFFFF0CC) else Color(0xFFEDE8F7))
                            .border(if (b.got) 2.dp else 0.dp, if (b.got) Gold else Color.Transparent, RoundedCornerShape(20.dp))
                            .padding(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(if (b.got) b.emoji else "🔒", Modifier.alpha(if (b.got) 1f else 0.5f), fontSize = 32.sp)
                        Text(b.title, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Plum, textAlign = TextAlign.Center)
                        Text(b.hint, fontSize = 13.sp, color = Color(0xFF6B5E85), textAlign = TextAlign.Center)
                    }
                }
                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
fun ReviewScreen(prefs: SharedPreferences, open: (Int) -> Unit) {
    val due = Progress.due(prefs)
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            "المُرَاجَعَةُ فِي مَوَاعِيدِهَا تُثَبِّتُ الحِفْظَ. كُلَّمَا أَجَبْتَ صَحِيحًا تَبَاعَدَتِ المُرَاجَعَةُ التَّالِيَة.",
            Modifier.fillMaxWidth(), fontSize = 16.sp, lineHeight = 26.sp, color = Plum, textAlign = TextAlign.Center
        )
        if (due.isEmpty()) {
            val next = Progress.nextDueIn(prefs)
            Column(Modifier.fillMaxWidth().padding(top = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("🎉", fontSize = 80.sp)
                Text("لَا مُرَاجَعَاتِ اليَوْم", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Teal)
                Text(
                    if (next != null) "المُرَاجَعَةُ القَادِمَةُ بَعْدَ $next يَوْم" else "احْفَظْ سُورَةً لِتَظْهَرَ هُنَا",
                    fontSize = 16.sp, color = Color.Gray, textAlign = TextAlign.Center
                )
            }
        } else {
            for (i in due) {
                val s = SURAHS[i]
                Row(
                    Modifier.fillMaxWidth().glass(22.dp)
                        .clickable { open(i) }.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("🔁", fontSize = 28.sp)
                    Column(Modifier.weight(1f)) {
                        Text(surahLabel(s), fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Plum)
                        Text("${s.ayahs.size} آيَات", fontSize = 14.sp, color = Color.Gray)
                    }
                    Text("📝 رَاجِعْ", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Green)
                }
            }
        }
    }
}

@Composable
fun HabitsScreen(prefs: SharedPreferences, win: () -> Unit) {
    var done by remember { mutableStateOf(Progress.habitsDone(prefs)) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            "اضْغَطْ عَلَى مَا فَعَلْتَهُ اليَوْم، وَلِكُلِّ عَادَةٍ نَجْمَة ⭐",
            Modifier.fillMaxWidth(), fontSize = 17.sp, color = Plum, textAlign = TextAlign.Center
        )
        ProgressBar(done.size.toFloat() / Progress.HABITS.size, Green)
        Progress.HABITS.forEachIndexed { idx, h ->
            val ok = idx in done
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp))
                    .background(if (ok) Color(0xFFDFF3E4) else Color.White)
                    .clickable {
                        if (!ok) {
                            done = Progress.markHabit(prefs, idx)
                            win()
                        }
                    }.padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(h.first, fontSize = 28.sp)
                Text(h.second, Modifier.weight(1f), fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Plum)
                Text(if (ok) "✅" else "⚪", fontSize = 24.sp)
            }
        }
        if (done.size == Progress.HABITS.size) {
            Text("🎉 مَا شَاءَ اللَّه! أَتْمَمْتَ كُلَّ عَادَاتِ اليَوْم", Modifier.fillMaxWidth(), fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Teal, textAlign = TextAlign.Center)
        }
    }
}

@Composable
fun StickersScreen(prefs: SharedPreferences) {
    var owned by remember { mutableStateOf(Progress.stickersOwned(prefs)) }
    var got by remember { mutableIntStateOf(-1) }
    val wins = Progress.todayWins(prefs).coerceAtMost(Progress.DAILY_GOAL)
    val canOpen = Progress.canOpenChest(prefs)
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(
            Modifier.fillMaxWidth().glass(28.dp).padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (got >= 0) {
                Text("🎉 حَصَلْتَ عَلَى مُلْصَقٍ جَدِيد!", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Plum, textAlign = TextAlign.Center)
                Text(Progress.STICKERS[got], fontSize = 90.sp)
            } else {
                Text("🎁", fontSize = 80.sp)
            }
            if (canOpen) {
                Pill("🎁 افْتَحْ صُنْدُوقَ اليَوْم", Orange) {
                    val p = Progress.openChest(prefs)
                    Sfx.play("chest")
                    got = p
                    owned = Progress.stickersOwned(prefs)
                }
            } else if (Progress.chestOpenedToday(prefs)) {
                Text("فَتَحْتَ صُنْدُوقَ اليَوْم، تَعَالَ غَدًا لِمُلْصَقٍ جَدِيد!", fontSize = 16.sp, color = Color.Gray, textAlign = TextAlign.Center)
            } else {
                Text("أَكْمِلْ هَدَفَ اليَوْم ($wins/${Progress.DAILY_GOAL}) لِيُفْتَحَ الصُّنْدُوق", fontSize = 16.sp, color = Color.Gray, textAlign = TextAlign.Center)
                ProgressBar(wins.toFloat() / Progress.DAILY_GOAL, Green)
            }
        }
        Text("مُلْصَقَاتِي ${owned.size}/${Progress.STICKERS.size}", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color(0xFFEDE6FA))
        for (row in Progress.STICKERS.withIndex().toList().chunked(4)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (iv in row) {
                    val has = iv.index in owned
                    Box(
                        Modifier.weight(1f).aspectRatio(1f).alpha(if (has) 1f else 0.3f).glass(20.dp, if (has) Color(0xFFFFF0CC) else Color.White),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(if (has) iv.value else "❔", fontSize = 38.sp)
                    }
                }
                repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}
