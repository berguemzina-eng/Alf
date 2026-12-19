package com.ninas.alifba

import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.min

// تلوين الحروف والأرقام: حرف كبير بإطار، والطفلة تملأ أجزاءه (والخلفية) بالألوان.
// الحرف يُرسم في صورة، والتلوين بالملء (flood fill) فيشمل كل جزء مغلق: الجسم والنقاط والفراغات.

private class GItem(val text: String, val id: String, val say: String, val label: String)

private val G_ITEMS: List<GItem> =
    LETTERS.map { GItem(it.ch, "L${it.ch}", letterSpeech(it), LETTER_NAMES[it.ch] ?: it.ch) } +
        NUMS.map { GItem(it.n.toString(), "N${it.n}", it.word, it.word) }

private val G_WHITE = 0xFFFFFFFF.toInt()
private val G_INNER = 0xFFFFF1C2.toInt() // لون داخل الحرف قبل التلوين
private val G_OUTLINE = 0xFF3B2A5A.toInt()

private fun glyphBitmap(text: String): Bitmap {
    val n = 640
    val bmp = Bitmap.createBitmap(n, n, Bitmap.Config.ARGB_8888)
    val cv = android.graphics.Canvas(bmp)
    cv.drawColor(G_WHITE)
    val p = Paint(Paint.ANTI_ALIAS_FLAG)
    p.typeface = Typeface.DEFAULT_BOLD
    p.textSize = 400f
    val b = android.graphics.Rect()
    p.getTextBounds(text, 0, text.length, b)
    val k = min(500f / b.width().coerceAtLeast(1), 500f / b.height().coerceAtLeast(1))
    p.textSize = 400f * k
    p.getTextBounds(text, 0, text.length, b)
    val x = n / 2f - b.exactCenterX()
    val y = n / 2f - b.exactCenterY()
    p.style = Paint.Style.FILL
    p.color = G_INNER
    cv.drawText(text, x, y, p)
    p.style = Paint.Style.STROKE
    p.strokeWidth = 14f
    p.strokeJoin = Paint.Join.ROUND
    p.color = G_OUTLINE
    cv.drawText(text, x, y, p)
    return bmp
}

private fun gDist(a: Int, b: Int): Int =
    abs(((a shr 16) and 255) - ((b shr 16) and 255)) + abs(((a shr 8) and 255) - ((b shr 8) and 255)) + abs((a and 255) - (b and 255))

// يملأ المنطقة المتصلة بنفس لون النقطة؛ يعيد false إذا كانت النقطة على الإطار الداكن أو اللون نفسه
private fun gFlood(px: IntArray, w: Int, h: Int, sx: Int, sy: Int, newC: Int): Boolean {
    val start = sy * w + sx
    val seed = px[start]
    if (((seed shr 16) and 255) + ((seed shr 8) and 255) + (seed and 255) < 200) return false
    if (seed == newC) return false
    val seen = BooleanArray(w * h)
    val stack = IntArray(w * h)
    var top = 0
    stack[top++] = start
    seen[start] = true
    while (top > 0) {
        val i = stack[--top]
        px[i] = newC
        val x = i % w
        val y = i / w
        if (x > 0 && !seen[i - 1] && gDist(px[i - 1], seed) <= 200) { seen[i - 1] = true; stack[top++] = i - 1 }
        if (x < w - 1 && !seen[i + 1] && gDist(px[i + 1], seed) <= 200) { seen[i + 1] = true; stack[top++] = i + 1 }
        if (y > 0 && !seen[i - w] && gDist(px[i - w], seed) <= 200) { seen[i - w] = true; stack[top++] = i - w }
        if (y < h - 1 && !seen[i + w] && gDist(px[i + w], seed) <= 200) { seen[i + w] = true; stack[top++] = i + w }
    }
    return true
}

// نجمة واحدة لكل حرف أو رقم في اليوم
private fun gFirstToday(prefs: SharedPreferences, id: String): Boolean {
    val d = Progress.today()
    val seen = if (prefs.getInt("cg_day", -1) == d) (prefs.getStringSet("cg_set", emptySet()) ?: emptySet()).toMutableSet() else mutableSetOf()
    val first = seen.add(id)
    if (first) prefs.edit().putInt("cg_day", d).putStringSet("cg_set", seen).apply()
    return first
}

@Composable
fun ColoringLettersScreen(prefs: SharedPreferences, say: (String) -> Unit, win: () -> Unit) {
    var gi by remember { mutableIntStateOf(0) }
    var reset by remember { mutableIntStateOf(0) }
    var color by remember { mutableStateOf(COLORS[0].color) }
    var ver by remember { mutableIntStateOf(0) }
    var cursor by remember(gi) { mutableStateOf(Offset(0.5f, 0.5f)) }
    var foc by remember { mutableStateOf(false) }
    val item = G_ITEMS[gi]
    val bmp = remember(gi, reset) { glyphBitmap(item.text) }
    val img = remember(bmp) { bmp.asImageBitmap() }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        if (UiPrefs.tv) { delay(1000); runCatching { focus.requestFocus() } }
    }
    LaunchedEffect(gi) { say(item.say) }
    val fillAt: (Float, Float) -> Unit = { fx, fy ->
        val w = bmp.width
        val h = bmp.height
        val sx = (fx * w).toInt().coerceIn(0, w - 1)
        val sy = (fy * h).toInt().coerceIn(0, h - 1)
        val px = IntArray(w * h)
        bmp.getPixels(px, 0, w, 0, 0, w, h)
        val onLetter = gDist(px[sy * w + sx], G_INNER) <= 40
        if (gFlood(px, w, h, sx, sy, color.toArgb())) {
            bmp.setPixels(px, 0, w, 0, 0, w, h)
            ver += 1
            Sfx.play("pop")
            if (onLetter && gFirstToday(prefs, item.id)) {
                say("${item.label}. ${praise()}")
                win()
            }
        }
    }
    val fillNow by rememberUpdatedState(fillAt)
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth().hScroll(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for ((i, g) in G_ITEMS.withIndex()) {
                Box(
                    Modifier.size(48.dp).clip(CircleShape)
                        .background(if (i == gi) Color(0xFFFFE08A) else Color.White)
                        .border(if (i == gi) 4.dp else 2.dp, if (i == gi) Plum else Color.LightGray, CircleShape)
                        .focusClick { gi = i },
                    contentAlignment = Alignment.Center
                ) { Text(g.text, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Plum) }
            }
        }
        Row(
            Modifier.focusClick { say(item.say) }.padding(horizontal = 12.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(item.label, fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Teal, textAlign = TextAlign.Center)
            Text("🔊", fontSize = 22.sp)
        }
        val canvas: @Composable (Modifier) -> Unit = { mod ->
            BoxWithConstraints(mod, contentAlignment = Alignment.Center) {
                val side = if (maxWidth < maxHeight) maxWidth else maxHeight
                val shape = RoundedCornerShape(24.dp)
                Box(Modifier.size(side).clip(shape).background(Color.White).border(4.dp, Gold, shape)) {
                    Canvas(
                        Modifier.fillMaxSize().padding(4.dp)
                            .onKeyEvent { e ->
                                val ok = e.key == Key.DirectionCenter || e.key == Key.Enter || e.key == Key.NumPadEnter
                                val st = 0.04f
                                val c = cursor
                                when {
                                    ok -> {
                                        if (e.type == KeyEventType.KeyUp) fillNow(c.x, c.y)
                                        true
                                    }
                                    e.key == Key.DirectionLeft -> {
                                        if (c.x <= 0f) false else { if (e.type == KeyEventType.KeyDown) cursor = Offset((c.x - st).coerceAtLeast(0f), c.y); true }
                                    }
                                    e.key == Key.DirectionRight -> {
                                        if (c.x >= 1f) false else { if (e.type == KeyEventType.KeyDown) cursor = Offset((c.x + st).coerceAtMost(1f), c.y); true }
                                    }
                                    e.key == Key.DirectionUp -> {
                                        if (c.y <= 0f) false else { if (e.type == KeyEventType.KeyDown) cursor = Offset(c.x, (c.y - st).coerceAtLeast(0f)); true }
                                    }
                                    e.key == Key.DirectionDown -> {
                                        if (c.y >= 1f) false else { if (e.type == KeyEventType.KeyDown) cursor = Offset(c.x, (c.y + st).coerceAtMost(1f)); true }
                                    }
                                    else -> false
                                }
                            }
                            .onFocusChanged { foc = it.isFocused }
                            .focusRequester(focus)
                            .focusable()
                            .pointerInput(gi, reset) {
                                detectTapGestures { o -> fillNow(o.x / size.width, o.y / size.height) }
                            }
                    ) {
                        if (ver >= 0) drawImage(img, dstSize = IntSize(size.width.toInt(), size.height.toInt()))
                        if (foc) {
                            val cc = Offset(cursor.x * size.width, cursor.y * size.height)
                            drawCircle(Color(0xFF3B1F7A), 16.dp.toPx(), cc, style = Stroke(width = 7.dp.toPx()))
                            drawCircle(Color(0xFFFFC83D), 16.dp.toPx(), cc, style = Stroke(width = 4.dp.toPx()))
                        }
                    }
                }
            }
        }
        if (UiPrefs.tv) {
            Row(
                Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                canvas(Modifier.weight(1f).fillMaxHeight())
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ClPalette(color, true) { color = it }
                    Pill("🗑️ مسح") { reset += 1 }
                    Text("الأسهم تحرّك المؤشر، وOK: لوّن", fontSize = 14.sp, color = Muted, textAlign = TextAlign.Center)
                }
            }
        } else {
            canvas(Modifier.fillMaxWidth().weight(1f))
            ClPalette(color, false) { color = it }
            Pill("🗑️ مسح") { reset += 1 }
        }
    }
}
