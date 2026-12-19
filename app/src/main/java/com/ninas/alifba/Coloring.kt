package com.ninas.alifba

import android.content.SharedPreferences
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.sin

// التلوين: رسومات جاهزة مقسّمة إلى أجزاء، تختار الطفلة لونًا ثم تلمس الجزء فيمتلئ.
// بالريموت: يمين ويسار للتنقل بين الأجزاء، وOK للتلوين، وأعلى وأسفل لاختيار اللون.
// كل الأشكال تُرسم في مربع 100×100 وتُكبَّر حسب حجم اللوحة.

private abstract class ClReg {
    abstract fun path(s: Float): Path
    abstract fun hit(x: Float, y: Float): Boolean
}

private class ClCirc(val cx: Float, val cy: Float, val r: Float) : ClReg() {
    override fun path(s: Float): Path = Path().apply { addOval(Rect((cx - r) * s, (cy - r) * s, (cx + r) * s, (cy + r) * s)) }
    override fun hit(x: Float, y: Float): Boolean = (x - cx) * (x - cx) + (y - cy) * (y - cy) <= r * r
}

private class ClOva(val cx: Float, val cy: Float, val rx: Float, val ry: Float) : ClReg() {
    override fun path(s: Float): Path = Path().apply { addOval(Rect((cx - rx) * s, (cy - ry) * s, (cx + rx) * s, (cy + ry) * s)) }
    override fun hit(x: Float, y: Float): Boolean {
        val a = (x - cx) / rx
        val b = (y - cy) / ry
        return a * a + b * b <= 1f
    }
}

private class ClRect(val x0: Float, val y0: Float, val w: Float, val h: Float) : ClReg() {
    override fun path(s: Float): Path = Path().apply { addRect(Rect(x0 * s, y0 * s, (x0 + w) * s, (y0 + h) * s)) }
    override fun hit(x: Float, y: Float): Boolean = x >= x0 && x <= x0 + w && y >= y0 && y <= y0 + h
}

private class ClPoly(val pts: List<Pair<Float, Float>>) : ClReg() {
    override fun path(s: Float): Path = Path().apply {
        moveTo(pts[0].first * s, pts[0].second * s)
        for (i in 1 until pts.size) lineTo(pts[i].first * s, pts[i].second * s)
        close()
    }

    // اختبار نقطة داخل مضلع (شعاع أفقي)، يصلح للأشكال المقعّرة كالهلال
    override fun hit(x: Float, y: Float): Boolean {
        var inside = false
        var j = pts.size - 1
        for (i in pts.indices) {
            val xi = pts[i].first
            val yi = pts[i].second
            val xj = pts[j].first
            val yj = pts[j].second
            if ((yi > y) != (yj > y) && x < (xj - xi) * (y - yi) / (yj - yi) + xi) inside = !inside
            j = i
        }
        return inside
    }
}

private class ClPic(val emoji: String, val name: String, val regs: List<ClReg>)

private fun clC(cx: Number, cy: Number, r: Number): ClReg = ClCirc(cx.toFloat(), cy.toFloat(), r.toFloat())
private fun clO(cx: Number, cy: Number, rx: Number, ry: Number): ClReg = ClOva(cx.toFloat(), cy.toFloat(), rx.toFloat(), ry.toFloat())
private fun clR(x: Number, y: Number, w: Number, h: Number): ClReg = ClRect(x.toFloat(), y.toFloat(), w.toFloat(), h.toFloat())
private fun clP(pts: List<Pair<Number, Number>>): ClReg = ClPoly(pts.map { it.first.toFloat() to it.second.toFloat() })

// نقاط قوس من الزاوية a0 إلى a1 بالدرجات (0 يمين، والزيادة مع عقارب الساعة على الشاشة)
private fun clArc(cx: Float, cy: Float, r: Float, a0: Float, a1: Float, n: Int): List<Pair<Float, Float>> =
    (0..n).map { k ->
        val a = (a0 + (a1 - a0) * k / n) * PI.toFloat() / 180f
        Pair(cx + r * cos(a), cy + r * sin(a))
    }

private fun clStar(cx: Float, cy: Float, ro: Float, ri: Float): ClReg = ClPoly(
    (0 until 10).map { k ->
        val r = if (k % 2 == 0) ro else ri
        val a = (-90f + 36f * k) * PI.toFloat() / 180f
        Pair(cx + r * cos(a), cy + r * sin(a))
    }
)

private val CL_PICS: List<ClPic> = listOf(
    ClPic("🕌", "المَسْجِد", listOf(
        clR(0, 0, 100, 100), clR(0, 82, 100, 18),
        clR(8, 40, 12, 42), clP(listOf(8 to 40, 20 to 40, 14 to 26)),
        clR(80, 40, 12, 42), clP(listOf(80 to 40, 92 to 40, 86 to 26)),
        clR(22, 56, 56, 26),
        ClPoly(clArc(50f, 56f, 22f, 180f, 360f, 16)),
        clC(50, 31, 3),
        ClPoly(listOf(43f to 82f, 43f to 66f) + clArc(50f, 66f, 7f, 180f, 360f, 8) + listOf(57f to 66f, 57f to 82f)),
        clC(30, 68, 4), clC(70, 68, 4),
        clR(12, 50, 4, 8), clR(84, 50, 4, 8),
        clC(15, 16, 7), clStar(80f, 16f, 7f, 3f)
    )),
    ClPic("🌙", "الهِلَالُ وَالنَّجْمَة", listOf(
        clR(0, 0, 100, 100),
        ClPoly(clArc(45f, 50f, 30f, 55.3f, 304.7f, 40) + clArc(58f, 50f, 25f, 279.4f, 80.6f, 30)),
        clStar(76f, 50f, 12f, 5f),
        clC(18, 14, 3), clC(82, 18, 2.5), clC(86, 82, 3), clC(14, 86, 2.5), clC(60, 10, 2),
        clStar(28f, 88f, 6f, 2.5f)
    )),
    ClPic("🌸", "الزَّهْرَة", listOf(
        clR(0, 0, 100, 100), clC(86, 14, 8), clR(0, 84, 100, 16),
        clR(48, 52, 4, 34), clO(38, 72, 10, 4.5), clO(62, 66, 10, 4.5)
    ) + (0 until 6).map { k ->
        val a = k * 60f * PI.toFloat() / 180f
        clC(50 + 15 * cos(a), 38 + 15 * sin(a), 11)
    } + listOf(clC(50, 38, 9))),
    ClPic("🏠", "البَيْت", listOf(
        clR(0, 0, 100, 100), clC(86, 14, 8), clR(0, 80, 100, 20), clC(10, 78, 9),
        clR(66, 24, 8, 20), clR(20, 48, 60, 34), clP(listOf(14 to 48, 86 to 48, 50 to 20)),
        clR(44, 60, 12, 22), clR(27, 56, 12, 12), clR(61, 56, 12, 12)
    )),
    ClPic("🐟", "السَّمَكَة", listOf(
        clR(0, 0, 100, 100), clR(0, 90, 100, 10),
        clO(12, 82, 3.5, 14), clO(20, 86, 3, 10), clO(88, 80, 3.5, 15),
        clP(listOf(66 to 50, 90 to 32, 90 to 68)),
        clP(listOf(38 to 36, 54 to 36, 48 to 22)),
        clO(46, 50, 26, 17), clO(54, 50, 3, 11), clC(32, 46, 3.5),
        clC(18, 30, 4), clC(12, 18, 3), clC(24, 14, 2.5)
    )),
    ClPic("🦋", "الفَرَاشَة", listOf(
        clR(0, 0, 100, 100), clR(0, 88, 100, 12),
        clO(33, 36, 19, 15), clO(67, 36, 19, 15), clO(37, 64, 13, 12), clO(63, 64, 13, 12),
        clO(50, 50, 4, 22), clC(50, 28, 4.5),
        clC(30, 36, 6), clC(70, 36, 6), clC(36, 64, 4), clC(64, 64, 4),
        clC(14, 80, 6), clC(86, 80, 6)
    )),
    ClPic("🌳", "الشَّجَرَة", listOf(
        clR(0, 0, 100, 100), clC(14, 14, 8), clO(78, 16, 12, 5), clR(0, 80, 100, 20),
        clR(44, 48, 12, 36),
        clC(32, 44, 14), clC(68, 44, 14), clC(50, 34, 22),
        clC(42, 30, 3.5), clC(60, 38, 3.5), clC(50, 20, 3.5), clC(33, 48, 3.5), clC(68, 48, 3.5)
    )),
    ClPic("🏮", "الفَانُوس", listOf(
        clR(0, 0, 100, 100), clR(49, 0, 2, 12),
        clP(listOf(38 to 22, 62 to 22, 55 to 12, 45 to 12)), clC(50, 10, 3),
        clR(34, 22, 32, 6), clO(50, 50, 19, 22), clO(50, 50, 8, 15),
        clR(34, 72, 32, 6), clP(listOf(36 to 78, 64 to 78, 56 to 90, 44 to 90)), clC(50, 93, 3),
        clC(16, 18, 6), clStar(84f, 20f, 7f, 3f), clStar(18f, 70f, 5f, 2f), clStar(84f, 74f, 5f, 2f)
    )),
    ClPic("📖", "المُصْحَف", listOf(
        clR(0, 0, 100, 100), clP(listOf(28 to 88, 72 to 88, 78 to 98, 22 to 98)),
        clP(listOf(10 to 28, 50 to 35, 90 to 28, 90 to 80, 50 to 87, 10 to 80)),
        clP(listOf(14 to 32, 48 to 38, 48 to 78, 14 to 72)), clP(listOf(52 to 38, 86 to 32, 86 to 72, 52 to 78)),
        clR(48, 38, 4, 40), clC(30, 52, 6), clC(70, 52, 6),
        clStar(50f, 14f, 9f, 4f), clC(86, 14, 6)
    )),
    ClPic("🟩", "سَجَّادَةُ الصَّلَاة", listOf(
        clR(0, 0, 100, 100), clR(26, 10, 48, 6), clR(10, 88, 80, 6),
        clP(listOf(24 to 18, 76 to 18, 88 to 86, 12 to 86)), clP(listOf(32 to 26, 68 to 26, 78 to 78, 22 to 78)),
        ClPoly(listOf(40f to 72f, 40f to 52f) + clArc(50f, 52f, 10f, 180f, 360f, 8) + listOf(60f to 52f, 60f to 72f)),
        clC(50, 34, 4), clStar(14f, 14f, 5f, 2f), clStar(86f, 14f, 5f, 2f)
    )),
    ClPic("📿", "المِسْبَحَة", listOf(
        listOf(clR(0, 0, 100, 100), clStar(50f, 46f, 10f, 4f)) +
            (0 until 15).map { k ->
                val a = (90f + 24f * (k + 0.5f)) * PI.toFloat() / 180f
                clC(50 + 30 * cos(a), 46 + 30 * sin(a), 5.5)
            } +
            listOf(clC(50, 76, 7), clP(listOf(45 to 83, 55 to 83, 58 to 99, 42 to 99)))
    ).flatten()),
    ClPic("🕋", "الكَعْبَةُ المُشَرَّفَة", listOf(
        clR(0, 0, 100, 100), clR(0, 76, 100, 24), clC(14, 16, 7), clStar(84f, 14f, 6f, 2.5f),
        clP(listOf(22 to 40, 40 to 32, 80 to 32, 62 to 40)),
        clP(listOf(62 to 40, 80 to 32, 80 to 72, 62 to 80)), clR(22, 40, 40, 40),
        clR(22, 50, 40, 6), clP(listOf(62 to 50, 80 to 42, 80 to 48, 62 to 56)), clR(34, 62, 10, 18)
    )),
    ClPic("🌴", "النَّخْلَة", listOf(
        clR(0, 0, 100, 100), clC(84, 14, 8), clR(0, 84, 100, 16),
        clP(listOf(46 to 84, 54 to 84, 52 to 36, 48 to 36)),
        clP(listOf(50 to 36, 24 to 18, 6 to 30, 26 to 30)), clP(listOf(50 to 36, 76 to 18, 94 to 30, 74 to 30)),
        clP(listOf(50 to 36, 40 to 10, 50 to 4, 60 to 10)),
        clP(listOf(50 to 36, 30 to 40, 12 to 54, 34 to 48)), clP(listOf(50 to 36, 70 to 40, 88 to 54, 66 to 48)),
        clC(46, 40, 3.5), clC(54, 40, 3.5), clC(50, 46, 3.5)
    )),
    ClPic("🐪", "الجَمَل", listOf(
        clR(0, 0, 100, 100), clC(84, 14, 8), clR(0, 80, 100, 20),
        clR(28, 66, 5, 18), clR(38, 66, 5, 18), clR(52, 66, 5, 18), clR(62, 66, 5, 18),
        clP(listOf(22 to 52, 18 to 62, 22 to 64, 24 to 54)),
        clO(38, 42, 8, 9), clO(56, 42, 8, 9), clO(46, 56, 24, 13),
        clP(listOf(64 to 50, 74 to 54, 82 to 30, 74 to 26)), clO(84, 26, 9, 5.5)
    )),
    ClPic("⛵", "سَفِينَةُ نُوح", listOf(
        clR(0, 0, 100, 100), clC(14, 16, 8), clR(0, 70, 100, 30),
        clR(49, 12, 2, 12), clP(listOf(51 to 12, 64 to 16, 51 to 20)),
        clP(listOf(32 to 38, 68 to 38, 50 to 24)), clR(36, 38, 28, 18),
        clC(44, 47, 3), clC(56, 47, 3),
        clP(listOf(14 to 56, 86 to 56, 74 to 80, 26 to 80)),
        clO(20, 82, 10, 3.5), clO(50, 86, 12, 3.5), clO(80, 82, 10, 3.5)
    )),
    ClPic("🦁", "الأَسَد", listOf(
        clR(0, 0, 100, 100), clC(24, 22, 8), clC(76, 22, 8), clC(50, 50, 38), clC(50, 52, 25),
        clO(50, 63, 15, 10), clC(40, 46, 4), clC(60, 46, 4), clP(listOf(44 to 58, 56 to 58, 50 to 65))
    )),
    ClPic("🐰", "الأَرْنَب", listOf(
        clR(0, 0, 100, 100), clR(0, 84, 100, 16),
        clO(38, 22, 7, 20), clO(62, 22, 7, 20), clO(38, 22, 3.5, 14), clO(62, 22, 3.5, 14),
        clO(50, 74, 20, 16), clC(50, 50, 18), clC(43, 47, 2.8), clC(57, 47, 2.8), clC(50, 55, 2.5),
        clP(listOf(70 to 66, 88 to 74, 72 to 86)), clP(listOf(88 to 74, 94 to 68, 94 to 78))
    ))
)

// نجمة واحدة لكل رسمة في اليوم، حتى لا تُجمع النجوم بالمسح وإعادة التلوين
private fun clFirstToday(prefs: SharedPreferences, id: String): Boolean {
    val d = Progress.today()
    val seen = if (prefs.getInt("cl_day", -1) == d) (prefs.getStringSet("cl_set", emptySet()) ?: emptySet()).toMutableSet() else mutableSetOf()
    val first = seen.add(id)
    if (first) prefs.edit().putInt("cl_day", d).putStringSet("cl_set", seen).apply()
    return first
}

// دائرة لون تُرسم مباشرة (بلا تحجيم ولا قصّ) حتى لا تختفي، وإطارها يتغير عند التركيز بالريموت أو اختيارها
@Composable
internal fun ClDot(c: Col, picked: Boolean, onPick: () -> Unit) {
    var foc by remember { mutableStateOf(false) }
    val sz = if (UiPrefs.tv) 40.dp else 46.dp
    Box(
        Modifier.size(sz)
            .drawBehind {
                val bw = (if (picked || foc) 5.dp else 2.dp).toPx()
                drawCircle(c.color)
                drawCircle(
                    if (foc) Color(0xFFFFC83D) else if (picked) Color(0xFF4A3B63) else Color.LightGray,
                    radius = size.minDimension / 2 - bw / 2, style = Stroke(width = bw)
                )
            }
            .onFocusChanged { foc = it.isFocused }
            .clickable { onPick() }
    )
}

@Composable
internal fun ClPalette(color: Color, sideBySide: Boolean, onPick: (Color) -> Unit) {
    val groups = COLORS.chunked(5)
    if (sideBySide) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (g in groups) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (c in g) ClDot(c, c.color == color) { onPick(c.color) }
                }
            }
        }
    } else {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            for (g in groups) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (c in g) ClDot(c, c.color == color) { onPick(c.color) }
                }
            }
        }
    }
}

@Composable
private fun ClCanvas(pic: ClPic, fills: Map<Int, Color>, focus: FocusRequester, modifier: Modifier, paint: (Int) -> Unit) {
    var sel by remember(pic) { mutableIntStateOf(0) }
    var focused by remember { mutableStateOf(false) }
    val n = pic.regs.size
    val paintNow by rememberUpdatedState(paint)
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val side = if (maxWidth < maxHeight) maxWidth else maxHeight
        Box(
            Modifier.size(side).clip(RoundedCornerShape(24.dp)).background(Color.White)
                .border(4.dp, Gold, RoundedCornerShape(24.dp))
        ) {
            Canvas(
                Modifier.fillMaxSize().padding(4.dp)
                    .onKeyEvent { e ->
                        val ok = e.key == Key.DirectionCenter || e.key == Key.Enter || e.key == Key.NumPadEnter
                        when {
                            ok -> {
                                if (e.type == KeyEventType.KeyUp) paintNow(sel.coerceIn(0, n - 1))
                                true
                            }
                            e.key == Key.DirectionRight -> {
                                if (e.type == KeyEventType.KeyDown) sel = (sel + 1) % n
                                true
                            }
                            e.key == Key.DirectionLeft -> {
                                if (e.type == KeyEventType.KeyDown) sel = (sel + n - 1) % n
                                true
                            }
                            else -> false
                        }
                    }
                    .onFocusChanged { focused = it.isFocused }
                    .focusRequester(focus)
                    .focusable()
                    .pointerInput(pic) {
                        detectTapGestures { o ->
                            val x = o.x / size.width * 100f
                            val y = o.y / size.height * 100f
                            for (i in pic.regs.indices.reversed()) {
                                if (pic.regs[i].hit(x, y)) {
                                    sel = i
                                    paintNow(i)
                                    break
                                }
                            }
                        }
                    }
            ) {
                val s = size.width / 100f
                pic.regs.forEachIndexed { i, r ->
                    val p = r.path(s)
                    drawPath(p, fills[i] ?: Color.White)
                    drawPath(p, Color(0xFF3B2A5A), style = Stroke(width = 1.2f * s, join = StrokeJoin.Round))
                }
                if (focused) {
                    val p = pic.regs[sel.coerceIn(0, n - 1)].path(s)
                    drawPath(p, Color(0xFF3B1F7A), style = Stroke(width = 2.6f * s, join = StrokeJoin.Round))
                    drawPath(p, Color(0xFFFFC83D), style = Stroke(width = 1.4f * s, join = StrokeJoin.Round))
                }
            }
        }
    }
}

@Composable
fun ColoringScreen(prefs: SharedPreferences, say: (String) -> Unit, win: () -> Unit) {
    var pi by remember { mutableIntStateOf(0) }
    var color by remember { mutableStateOf(COLORS[0].color) }
    val all = remember { List(CL_PICS.size) { mutableStateMapOf<Int, Color>() } }
    val pic = CL_PICS[pi]
    val fills = all[pi]
    val need = ceil(pic.regs.size * 0.8f).toInt()
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        if (UiPrefs.tv) { delay(1000); runCatching { focus.requestFocus() } }
    }
    LaunchedEffect(pi) { say(pic.name) }
    val paint: (Int) -> Unit = { i ->
        val before = fills.values.count { it != Color.White }
        fills[i] = color
        Sfx.play("pop")
        val after = fills.values.count { it != Color.White }
        if (before < need && after >= need) {
            say("${pic.name}. ${praise()}")
            if (clFirstToday(prefs, "pic$pi")) win()
        }
    }
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth().hScroll(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for ((i, p) in CL_PICS.withIndex()) {
                Box(
                    Modifier.size(52.dp).clip(CircleShape)
                        .background(if (i == pi) Color(0xFFFFE08A) else Color.White)
                        .border(if (i == pi) 4.dp else 2.dp, if (i == pi) Plum else Color.LightGray, CircleShape)
                        .focusClick { pi = i },
                    contentAlignment = Alignment.Center
                ) { Text(p.emoji, fontSize = 28.sp) }
            }
        }
        // الاسم كبير ومشكول وتسمعه الطفلة، فتتعلمه أثناء التلوين (الضغط عليه يعيد نطقه)
        Row(
            Modifier.focusClick { say(pic.name) }.padding(horizontal = 12.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(pic.name, fontSize = 30.sp, fontWeight = FontWeight.Bold, color = Teal, textAlign = TextAlign.Center)
            Text("🔊", fontSize = 24.sp)
        }
        Text("اختر لونًا ثم المس جزءًا من الرسم", fontSize = 15.sp, color = Muted, textAlign = TextAlign.Center)
        if (UiPrefs.tv) {
            Row(
                Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ClCanvas(pic, fills, focus, Modifier.weight(1f).fillMaxHeight(), paint)
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ClPalette(color, true) { color = it }
                    Pill("🗑️ مسح") { fills.clear() }
                    Text("يمين ويسار: اختر الجزء، وOK: لوّن", fontSize = 14.sp, color = Muted, textAlign = TextAlign.Center)
                }
            }
        } else {
            ClCanvas(pic, fills, focus, Modifier.fillMaxWidth().weight(1f), paint)
            ClPalette(color, false) { color = it }
            Pill("🗑️ مسح") { fills.clear() }
        }
    }
}
