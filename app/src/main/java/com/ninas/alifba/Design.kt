package com.ninas.alifba

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.foundation.focusable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitVerticalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.verticalDrag
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

// ================= نظام التصميم 2026 =================

// مربّع لوحة الكتابة: على الهاتف بعرض الشاشة، وعلى التلفاز بحسب ارتفاع الشاشة كي يظهر كاملاً
@Composable
fun Modifier.padSquare(): Modifier {
    val h = androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp
    return if (UiPrefs.tv) this.size(minOf(h * 0.6f, 460f).dp) else this.fillMaxWidth(0.92f).aspectRatio(1f)
}

// قلم بالريموت: OK يشغّل/يوقف القلم، والأسهم تحرّكه وهو مشغَّل (وإلا تتنقّل بين العناصر)
fun Modifier.penKeys(active: Boolean, onToggle: () -> Unit, onMove: (Float, Float) -> Unit): Modifier = this.onKeyEvent { e ->
    val ok = e.key == Key.DirectionCenter || e.key == Key.Enter || e.key == Key.NumPadEnter
    val arrow = e.key == Key.DirectionLeft || e.key == Key.DirectionRight || e.key == Key.DirectionUp || e.key == Key.DirectionDown
    if (ok) {
        if (e.type == KeyEventType.KeyUp) onToggle()
        true
    } else if (active && arrow) {
        if (e.type == KeyEventType.KeyDown) {
            val st = 22f
            when (e.key) {
                Key.DirectionLeft -> onMove(-st, 0f)
                Key.DirectionRight -> onMove(st, 0f)
                Key.DirectionUp -> onMove(0f, -st)
                else -> onMove(0f, st)
            }
        }
        true
    } else false
}

// حلقة التركيز: إطار بنفسجي داكن مع داخل ذهبي، ظاهرة على أي خلفية (فاتحة أو ليلية) للتحكم بالريموت
private fun DrawScope.drawFocusRing(radius: Dp) {
    val r = CornerRadius(radius.toPx())
    drawRoundRect(Color(0xFF3B1F7A), cornerRadius = r, style = Stroke(width = 9.dp.toPx()))
    drawRoundRect(Color(0xFFFFC83D), cornerRadius = r, style = Stroke(width = 5.dp.toPx()))
}

// ظل خفيف: يُحذف على التلفاز لأن الظلال تُبطئ المعالج الضعيف
fun Modifier.softShadow(elevation: Dp, shape: Shape, ambientColor: Color = Color.Black, spotColor: Color = Color.Black): Modifier =
    if (UiPrefs.tv) this else this.shadow(elevation, shape, ambientColor = ambientColor, spotColor = spotColor)

// نقر بارتداد نابضي (spring) مع اهتزاز خفيف
// يعمل باللمس والفأرة (مع تمييز عند مرور المؤشر) وزر OK/Enter في الريموت، مع حلقة التركيز بالأسهم
fun Modifier.bounceClick(onClick: () -> Unit): Modifier = composed {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val hovered by interaction.collectIsHoveredAsState()
    var focused by remember { mutableStateOf(false) }
    val active = focused || hovered
    val sc by animateFloatAsState(
        targetValue = if (pressed) 0.93f else if (active) 1.06f else 1f,
        animationSpec = if (UiPrefs.tv) tween(110) else spring(dampingRatio = 0.45f, stiffness = 500f),
        label = "press"
    )
    val haptic = LocalHapticFeedback.current
    val latest by rememberUpdatedState(onClick)
    this.scale(sc)
        .onFocusChanged { focused = it.isFocused }
        .drawWithContent {
            drawContent()
            if (active) drawFocusRing(24.dp)
        }
        .hoverable(interaction)
        .clickable(interactionSource = interaction, indication = null) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            latest()
        }
}

// بديل clickable لكل العناصر القابلة للنقر (قوائم، بطاقات، ألعاب): نفس الشيء مع حلقة تركيز وتمييز للفأرة
fun Modifier.focusClick(enabled: Boolean = true, onClick: () -> Unit): Modifier = composed {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val hovered by interaction.collectIsHoveredAsState()
    var focused by remember { mutableStateOf(false) }
    val active = enabled && (focused || hovered)
    val sc by animateFloatAsState(
        targetValue = if (pressed) 0.97f else if (active) 1.03f else 1f,
        animationSpec = if (UiPrefs.tv) tween(110) else spring(dampingRatio = 0.5f, stiffness = 500f),
        label = "focusClick"
    )
    val latest by rememberUpdatedState(onClick)
    this.scale(sc)
        .onFocusChanged { focused = it.isFocused }
        .drawWithContent {
            drawContent()
            if (active) drawFocusRing(20.dp)
        }
        .hoverable(interaction)
        .clickable(interactionSource = interaction, indication = null, enabled = enabled) { latest() }
}

// السحب بالفأرة (ضغط مع تحريك) يمرّر القوائم والصفحات؛ الفأرة لا تفعل ذلك وحدها في Compose
fun Modifier.mouseDragScroll(state: ScrollableState, vertical: Boolean = true): Modifier = composed {
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    this.pointerInput(state, vertical, rtl) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            if (down.type != PointerType.Mouse) return@awaitEachGesture
            if (vertical) {
                val first = awaitVerticalTouchSlopOrCancellation(down.id) { change, _ -> change.consume() }
                if (first != null) {
                    verticalDrag(first.id) { change ->
                        state.dispatchRawDelta(-change.positionChange().y)
                        change.consume()
                    }
                }
            } else {
                val first = awaitHorizontalTouchSlopOrCancellation(down.id) { change, _ -> change.consume() }
                if (first != null) {
                    horizontalDrag(first.id) { change ->
                        val dx = change.positionChange().x
                        state.dispatchRawDelta(if (rtl) dx else -dx)
                        change.consume()
                    }
                }
            }
        }
    }
}

// تمرير عمودي/أفقي عادي + سحب بالفأرة
@Composable
fun Modifier.vScroll(): Modifier {
    val st = rememberScrollState()
    return this.verticalScroll(st).mouseDragScroll(st)
}

@Composable
fun Modifier.hScroll(): Modifier {
    val st = rememberScrollState()
    return this.horizontalScroll(st).mouseDragScroll(st, vertical = false)
}

// يحفظ مكان التمرير في القوائم الطويلة: تعود الطفلة من صفحة داخلية إلى نفس المكان لا إلى الأعلى
object ScrollMemory {
    private val grids = HashMap<String, LazyGridState>()
    private val lists = HashMap<String, LazyListState>()
    fun grid(k: String): LazyGridState = grids.getOrPut(k) { LazyGridState() }
    fun list(k: String): LazyListState = lists.getOrPut(k) { LazyListState() }
}

// قوائم وشبكات تدعم السحب بالفأرة
@Composable
fun MLazyColumn(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    verticalArrangement: Arrangement.Vertical = Arrangement.Top,
    memKey: String? = null,
    content: LazyListScope.() -> Unit
) {
    val st = if (memKey != null) ScrollMemory.list(memKey) else rememberLazyListState()
    LazyColumn(modifier.mouseDragScroll(st), st, contentPadding, verticalArrangement = verticalArrangement, content = content)
}

@Composable
fun MLazyGrid(
    columns: GridCells,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    horizontalArrangement: Arrangement.Horizontal = Arrangement.Start,
    verticalArrangement: Arrangement.Vertical = Arrangement.Top,
    memKey: String? = null,
    content: LazyGridScope.() -> Unit
) {
    val st = if (memKey != null) ScrollMemory.grid(memKey) else rememberLazyGridState()
    LazyVerticalGrid(columns, modifier.mouseDragScroll(st), st, contentPadding, horizontalArrangement = horizontalArrangement, verticalArrangement = verticalArrangement, content = content)
}

// بطاقة زجاجية: شفافية + حدّ متدرّج + ظل ناعم
fun Modifier.glass(radius: Dp = 26.dp, tint: Color = Color.White): Modifier {
    val shape = RoundedCornerShape(radius)
    return this
        .softShadow(14.dp, shape, ambientColor = Color(0xFF8B6FD6).copy(alpha = 0.14f), spotColor = Color(0xFF8B6FD6).copy(alpha = 0.22f))
        .clip(shape)
        .background(tint.copy(alpha = 0.86f))
        .border(1.dp, Brush.linearGradient(listOf(Color.White.copy(alpha = 0.7f), Color.White.copy(alpha = 0.1f))), shape)
}

// بطاقة زجاجية داكنة لثيم «سَماء» (نص فاتح فوقها)
fun Modifier.glassNight(radius: Dp = 26.dp): Modifier {
    val shape = RoundedCornerShape(radius)
    return this
        .softShadow(16.dp, shape, ambientColor = Color(0xFF120F38).copy(alpha = 0.5f), spotColor = Color(0xFF120F38).copy(alpha = 0.6f))
        .clip(shape)
        .background(Color.White.copy(alpha = 0.10f))
        .border(1.dp, Color.White.copy(alpha = 0.18f), shape)
}

// خلفية «سَماء»: ليل مُرصَّع بالنجوم وهلال متوهّج
@Composable
fun NightBackground() {
    val tw = if (UiPrefs.still) 0.5f else {
        val t = rememberInfiniteTransition(label = "night")
        val v by t.animateFloat(0f, 1f, infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Reverse), label = "tw")
        v
    }
    Canvas(Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        drawRect(Brush.verticalGradient(listOf(Color(0xFF1B1A47), Color(0xFF352C72), Color(0xFF5A3A8E))))
        val g1 = Offset(w * 0.85f, h * 0.16f)
        drawCircle(Brush.radialGradient(listOf(Color(0xFF8B6FD6).copy(alpha = 0.22f), Color.Transparent), center = g1, radius = w * 0.7f), w * 0.7f, g1)
        val g2 = Offset(w * 0.12f, h * 0.9f)
        drawCircle(Brush.radialGradient(listOf(Color(0xFFFF6AD5).copy(alpha = 0.14f), Color.Transparent), center = g2, radius = w * 0.7f), w * 0.7f, g2)
        for (k in 0 until 64) {
            val x = w * (((k * 73) % 100) / 100f)
            val y = h * (((k * 37 + 11) % 100) / 100f)
            val a = 0.25f + 0.6f * ((tw + k * 0.11f) % 1f)
            drawCircle(Color.White.copy(alpha = a * 0.85f), 1.1f + (k % 3) * 0.7f, Offset(x, y))
        }
        // هلال متوهّج أعلى اليسار
        // الهلال صغير في وسط الأعلى، فلا يتداخل مع عدّاد النجوم
        val cc = Offset(w * 0.5f, h * 0.03f)
        drawCircle(Brush.radialGradient(listOf(Color(0xFFFFD36E).copy(alpha = 0.35f), Color.Transparent), center = cc, radius = w * 0.12f), w * 0.12f, cc)
        drawCircle(Color(0xFFFFDC82), w * 0.04f, cc)
        drawCircle(Color(0xFF1B1A47), w * 0.034f, Offset(cc.x + w * 0.015f, cc.y - w * 0.007f))
    }
}

// خلفية "أورورا" متحركة بهدوء مع نجوم تلمع
@Composable
fun AuroraBackground() {
    val p = if (UiPrefs.still) 0.5f else {
        val t = rememberInfiniteTransition(label = "aurora")
        val v by t.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(16000, easing = LinearEasing), RepeatMode.Reverse),
            label = "p"
        )
        v
    }
    Canvas(Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        // سماء حلوى: ليلكي ← خوخي ← نعناعي
        drawRect(Brush.verticalGradient(listOf(Color(0xFFF1EAFF), Color(0xFFFFEDE2), Color(0xFFE2F6EE))))
        val c1 = Offset(w * (0.10f + 0.30f * p), h * 0.10f)
        drawCircle(Brush.radialGradient(listOf(Color(0xFFC9B6F7).copy(alpha = 0.55f), Color.Transparent), center = c1, radius = w * 0.85f), w * 0.85f, c1)
        val c2 = Offset(w * (0.95f - 0.25f * p), h * 0.42f)
        drawCircle(Brush.radialGradient(listOf(Color(0xFFFFC2A6).copy(alpha = 0.5f), Color.Transparent), center = c2, radius = w * 0.9f), w * 0.9f, c2)
        val c3 = Offset(w * (0.20f + 0.20f * p), h * 0.95f)
        drawCircle(Brush.radialGradient(listOf(Color(0xFFA6E8D3).copy(alpha = 0.5f), Color.Transparent), center = c3, radius = w * 0.9f), w * 0.9f, c3)
        for (k in 0 until 16) {
            val x = w * (((k * 53) % 100) / 100f)
            val y = h * (((k * 31 + 7) % 100) / 100f)
            val a = 0.10f + 0.22f * ((p + k * 0.137f) % 1f)
            drawCircle(Gold.copy(alpha = a), 3f + (k % 3) * 1.5f, Offset(x, y))
        }
    }
}

// نقش إسلامي هندسي (نجمة ثمانية) يُرسم بخفة فوق البطاقات
@Composable
fun IslamicPattern(modifier: Modifier = Modifier, color: Color = Color.White.copy(alpha = 0.10f)) {
    if (UiPrefs.tv) return
    Canvas(modifier) {
        val cell = 56.dp.toPx()
        val r = cell * 0.36f
        var y = 0f
        var row = 0
        while (y < size.height + cell) {
            var x = if (row % 2 == 0) 0f else cell / 2
            while (x < size.width + cell) {
                val c = Offset(x, y)
                drawRect(color, topLeft = Offset(c.x - r, c.y - r), size = Size(2 * r, 2 * r), style = Stroke(2f))
                rotate(45f, pivot = c) {
                    drawRect(color, topLeft = Offset(c.x - r, c.y - r), size = Size(2 * r, 2 * r), style = Stroke(2f))
                }
                x += cell
            }
            y += cell * 0.5f
            row++
        }
    }
}

@Composable
fun Pill(text: String, color: Color = Teal, onClick: () -> Unit) {
    val shape = RoundedCornerShape(28.dp)
    Box(
        Modifier.bounceClick(onClick)
            .semantics(mergeDescendants = true) { role = Role.Button }
            .softShadow(8.dp, shape, ambientColor = color.copy(alpha = 0.30f), spotColor = color.copy(alpha = 0.50f))
            .clip(shape)
            .background(Brush.verticalGradient(listOf(color.copy(alpha = 0.90f), color)))
            .border(1.5.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.55f), Color.Transparent)), shape)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun Tile(
    emoji: String,
    label: String,
    color: Color,
    modifier: Modifier,
    chip: Dp = 46.dp,
    emojiSize: TextUnit = 27.sp,
    labelSize: TextUnit = 14.sp,
    radius: Dp = 22.dp,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(radius)
    Box(
        modifier.bounceClick(onClick)
            .semantics(mergeDescendants = true) { role = Role.Button; contentDescription = label }
            .softShadow(7.dp, shape, ambientColor = color.copy(alpha = 0.30f), spotColor = color.copy(alpha = 0.50f))
            .clip(shape)
            .background(Brush.linearGradient(listOf(color, color.copy(alpha = 0.82f))))
    ) {
        IslamicPattern(Modifier.matchParentSize())
        Box(Modifier.matchParentSize().background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.14f), Color.Transparent, Color.Black.copy(alpha = 0.22f)))))
        Column(Modifier.align(Alignment.Center).padding(horizontal = 5.dp, vertical = 7.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Box(contentAlignment = Alignment.Center) {
                Box(Modifier.size(chip).clip(CircleShape).background(Color.White.copy(alpha = 0.22f)))
                Text(emoji, fontSize = emojiSize, color = Color.White, fontWeight = if (emoji.isNotEmpty() && emoji[0].code < 0x2000) FontWeight.Bold else FontWeight.Normal)
            }
            Text(label, color = Color.White, fontSize = labelSize, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, lineHeight = labelSize * 1.2f, style = TextStyle(shadow = Shadow(Color.Black.copy(alpha = 0.40f), Offset(0f, 2f), 5f)))
        }
    }
}

// إعدادات المظهر المشتركة
object UiPrefs {
    var comfort by mutableStateOf(false)
    var bigText by mutableStateOf(false)
    var reduceMotion by mutableStateOf(false)
    // التلفاز دائمًا بلا حركة مستمرة: المعالج ضعيف وإعادة رسم الشاشة 60 مرة في الثانية تُبطئ الريموت
    val still: Boolean get() = reduceMotion || tv
    var little by mutableStateOf(false)
    var tv = false
    fun cols(n: Int): Int = if (tv) n * 2 else n
}

// شاشة البداية المتحركة
@Composable
fun SplashOverlay(onDone: () -> Unit) {
    val sc = remember { Animatable(0.5f) }
    val a = remember { Animatable(1f) }
    LaunchedEffect(Unit) {
        sc.animateTo(1f, spring(dampingRatio = 0.4f, stiffness = 120f))
        delay(if (UiPrefs.tv) 250L else 800L)
        a.animateTo(0f, tween(if (UiPrefs.tv) 150 else 450))
        onDone()
    }
    Box(
        Modifier.fillMaxSize().alpha(a.value)
            .background(Brush.linearGradient(listOf(Color(0xFF5B46B0), Teal, Color(0xFFB85E97))))
            .pointerInput(Unit) { detectTapGestures { } },
        contentAlignment = Alignment.Center
    ) {
        IslamicPattern(Modifier.fillMaxSize())
        Column(Modifier.scale(sc.value), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("🌙", fontSize = 64.sp)
            Text("ا ب", fontSize = 110.sp, fontWeight = FontWeight.Bold, color = Color(0xFFFFD36E))
            Text("أَلِف بَاء", fontSize = 34.sp, fontWeight = FontWeight.Bold, color = Color.White)
            Text("نَتَعَلَّمُ بِحُبّ", fontSize = 18.sp, color = Color(0xFFFFE9B0))
        }
    }
}

// لافتة الاحتفال بالمستوى الجديد
@Composable
fun LevelUpBanner(level: Int, title: String, onClose: () -> Unit) {
    val sc = remember { Animatable(0.6f) }
    // تُغلق وحدها بعد قليل (حتى لا يعلق من يستعمل الريموت)
    LaunchedEffect(Unit) { sc.animateTo(1f, spring(dampingRatio = 0.35f, stiffness = 200f)); delay(3500); onClose() }
    // الضغط في أي مكان يغلقها
    Box(Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { onClose() } }, contentAlignment = Alignment.Center) {
        Column(
            Modifier.scale(sc.value).glass(32.dp, Color(0xFFFFF0CC)).padding(horizontal = 36.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("🎉", fontSize = 64.sp)
            Text("مُسْتَوًى جَدِيد!", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Plum)
            Text("المُسْتَوَى $level", fontSize = 34.sp, fontWeight = FontWeight.Bold, color = Teal)
            Text(title, fontSize = 20.sp, color = Orange)
        }
    }
}

// نجمة «+1» تنبثق في وسط الشاشة عند كل نجمة جديدة، ثم ترتفع وتتلاشى (لا تحجب اللمس)
@Composable
fun StarPop(trigger: Int) {
    val a = remember { Animatable(1f) }
    LaunchedEffect(trigger) {
        if (trigger > 0 && !UiPrefs.still) {
            a.snapTo(0f)
            a.animateTo(1f, tween(1000, easing = LinearEasing))
        }
    }
    val p = a.value
    if (p < 1f) {
        val sc = when {
            p < 0.2f -> p / 0.2f * 1.3f
            p < 0.35f -> 1.3f - (p - 0.2f) / 0.15f * 0.3f
            else -> 1f
        }
        val al = if (p > 0.65f) (1f - p) / 0.35f else 1f
        val rise = if (p > 0.35f) (p - 0.35f) / 0.65f * 110f else 0f
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(
                Modifier.offset(y = (-rise).dp).scale(sc).alpha(al),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("⭐", fontSize = 84.sp)
                Text("+1", fontSize = 32.sp, fontWeight = FontWeight.Bold, color = Gold)
            }
        }
    }
}

// لافتة وسام جديد (الضغط يغلقها)
@Composable
fun BadgeBanner(emoji: String, title: String, onClose: () -> Unit) {
    val sc = remember { Animatable(0.6f) }
    LaunchedEffect(Unit) { sc.animateTo(1f, spring(dampingRatio = 0.35f, stiffness = 200f)) }
    Box(Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { onClose() } }, contentAlignment = Alignment.Center) {
        Column(
            Modifier.scale(sc.value).glass(32.dp, Color(0xFFFFF0CC)).padding(horizontal = 36.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("وِسَامٌ جَدِيد!", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = DarkGold)
            Text(emoji, fontSize = 80.sp)
            Text(title, fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Plum, textAlign = TextAlign.Center)
        }
    }
}

// شخصية مرافقة تتمايل بلطف، وتشجّع الطفل عند لمسها
@Composable
fun Mascot(emoji: String, onTap: () -> Unit) {
    val dy = if (UiPrefs.still) 0f else {
        val t = rememberInfiniteTransition(label = "mascot")
        val v by t.animateFloat(
            initialValue = -4f,
            targetValue = 4f,
            animationSpec = infiniteRepeatable(tween(1100), RepeatMode.Reverse),
            label = "dy"
        )
        v
    }
    Box(
        Modifier.size(56.dp).offset(y = dy.dp).bounceClick(onTap)
            .semantics { role = Role.Button; contentDescription = "الشخصية" }
            .clip(CircleShape).background(Color.White.copy(alpha = 0.22f)),
        contentAlignment = Alignment.Center
    ) {
        Text(emoji, fontSize = 32.sp)
    }
}

// ظهور متدرّج للعناصر (تلاشٍ + انزلاق خفيف)
fun Modifier.appear(index: Int): Modifier = composed {
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay((index * 40L).coerceAtMost(400L))
        shown = true
    }
    val a by animateFloatAsState(if (shown) 1f else 0f, tween(380), label = "appearA")
    val dy by animateFloatAsState(if (shown) 0f else 28f, tween(380), label = "appearY")
    this.alpha(a).offset(y = dy.dp)
}

// حلقة تقدّم دائرية متحركة
@Composable
fun ProgressRing(
    fraction: Float,
    modifier: Modifier = Modifier,
    color: Color = Green,
    stroke: Dp = 8.dp,
    content: @Composable () -> Unit
) {
    val f by animateFloatAsState(fraction.coerceIn(0f, 1f), tween(700), label = "ring")
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.matchParentSize()) {
            val sw = stroke.toPx()
            val inset = sw / 2
            val d = Size(size.width - sw, size.height - sw)
            drawArc(Color(0xFFE9E0D2), 0f, 360f, false, topLeft = Offset(inset, inset), size = d, style = Stroke(sw, cap = StrokeCap.Round))
            if (f > 0.001f) {
                drawArc(color, -90f, 360f * f, false, topLeft = Offset(inset, inset), size = d, style = Stroke(sw, cap = StrokeCap.Round))
            }
        }
        content()
    }
}

@Composable
fun SectionTitle(text: String) {
    Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.width(5.dp).height(18.dp).clip(RoundedCornerShape(3.dp)).background(Gold))
        Text(text, fontSize = 19.sp, fontWeight = FontWeight.Bold, color = Color(0xFFEDE6FA))
    }
}

class DockItem(val emoji: String, val label: String, val to: Screen)

val DOCK_ITEMS = listOf(
    DockItem("📖", "القرآن", Screen.Quran),
    DockItem("🎮", "الألعاب", Screen.Games),
    DockItem("🏠", "الرئيسية", Screen.Home),
    DockItem("🏅", "إنجازاتي", Screen.Achievements),
    DockItem("⚙️", "الإعدادات", Screen.Settings)
)

// شريط تنقّل سفلي عائم بتأثير الزجاج، مع مؤشر متحرك للعنصر المحدد
@Composable
fun BottomDock(current: Screen, go: (Screen) -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(32.dp)
    Row(
        modifier.fillMaxWidth().padding(horizontal = 14.dp)
            .softShadow(18.dp, shape, ambientColor = Teal.copy(alpha = 0.30f), spotColor = Teal.copy(alpha = 0.45f))
            .clip(shape).background(Color.White.copy(alpha = 0.90f))
            .border(1.5.dp, Brush.linearGradient(listOf(Color.White, Teal.copy(alpha = 0.25f))), shape)
            .padding(6.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (item in DOCK_ITEMS) {
            val sel = current == item.to
            val bg by animateColorAsState(if (sel) Teal else Color.Transparent, label = "dockBg")
            val sc by animateFloatAsState(if (sel) 1f else 0.92f, spring(dampingRatio = 0.5f), label = "dockSc")
            Column(
                Modifier.weight(1f).scale(sc).clip(RoundedCornerShape(24.dp)).background(bg)
                    .bounceClick { go(item.to) }.padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(item.emoji, fontSize = 22.sp)
                Text(item.label, fontSize = if (UiPrefs.bigText) 11.sp else 13.sp, fontWeight = FontWeight.Bold, color = if (sel) Color.White else Plum, maxLines = 1)
            }
        }
    }
}

// خط التطبيق نفسه للرسم بالـ Canvas (التتبّع وبطاقة المشاركة)
object AppTypeface {
    var tf: android.graphics.Typeface? = null
}
