package com.ninas.alifba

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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

// ================= نظام التصميم 2026 =================

// نقر بارتداد نابضي (spring) مع اهتزاز خفيف
fun Modifier.bounceClick(onClick: () -> Unit): Modifier = composed {
    var pressed by remember { mutableStateOf(false) }
    val sc by animateFloatAsState(
        targetValue = if (pressed) 0.93f else 1f,
        animationSpec = spring(dampingRatio = 0.45f, stiffness = 500f),
        label = "press"
    )
    val haptic = LocalHapticFeedback.current
    val latest by rememberUpdatedState(onClick)
    this.scale(sc).pointerInput(Unit) {
        detectTapGestures(
            onPress = {
                pressed = true
                tryAwaitRelease()
                pressed = false
            },
            onTap = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                latest()
            }
        )
    }
}

// بطاقة زجاجية: شفافية + حدّ متدرّج + ظل ناعم
fun Modifier.glass(radius: Dp = 26.dp, tint: Color = Color.White): Modifier {
    val shape = RoundedCornerShape(radius)
    return this
        .shadow(10.dp, shape, ambientColor = Teal.copy(alpha = 0.18f), spotColor = Teal.copy(alpha = 0.30f))
        .clip(shape)
        .background(tint.copy(alpha = 0.80f))
        .border(1.5.dp, Brush.linearGradient(listOf(Color.White, Color.White.copy(alpha = 0.15f))), shape)
}

// خلفية "أورورا" متحركة بهدوء مع نجوم تلمع
@Composable
fun AuroraBackground() {
    val t = rememberInfiniteTransition(label = "aurora")
    val p by t.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(16000, easing = LinearEasing), RepeatMode.Reverse),
        label = "p"
    )
    Canvas(Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        drawRect(Brush.verticalGradient(listOf(Color(0xFFFFF9EE), Color(0xFFFFEFD6))))
        val c1 = Offset(w * (0.10f + 0.30f * p), h * 0.10f)
        drawCircle(Brush.radialGradient(listOf(Gold.copy(alpha = 0.30f), Color.Transparent), center = c1, radius = w * 0.85f), w * 0.85f, c1)
        val c2 = Offset(w * (0.95f - 0.25f * p), h * 0.45f)
        drawCircle(Brush.radialGradient(listOf(Teal.copy(alpha = 0.16f), Color.Transparent), center = c2, radius = w * 0.9f), w * 0.9f, c2)
        val c3 = Offset(w * (0.20f + 0.20f * p), h * 0.95f)
        drawCircle(Brush.radialGradient(listOf(Rose.copy(alpha = 0.18f), Color.Transparent), center = c3, radius = w * 0.9f), w * 0.9f, c3)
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
            .shadow(8.dp, shape, ambientColor = color.copy(alpha = 0.30f), spotColor = color.copy(alpha = 0.50f))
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
fun Tile(emoji: String, label: String, color: Color, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(32.dp)
    Box(
        modifier.bounceClick(onClick)
            .shadow(12.dp, shape, ambientColor = color.copy(alpha = 0.35f), spotColor = color.copy(alpha = 0.60f))
            .clip(shape)
            .background(Brush.linearGradient(listOf(color, color.copy(alpha = 0.68f))))
    ) {
        IslamicPattern(Modifier.matchParentSize())
        Box(Modifier.matchParentSize().background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.22f), Color.Transparent))))
        Column(Modifier.align(Alignment.Center).padding(horizontal = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(contentAlignment = Alignment.Center) {
                Box(Modifier.size(76.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.22f)))
                Text(emoji, fontSize = 44.sp)
            }
            Text(label, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        }
    }
}

// إعدادات المظهر المشتركة
object UiPrefs {
    var comfort by mutableStateOf(false)
}

// شاشة البداية المتحركة
@Composable
fun SplashOverlay(onDone: () -> Unit) {
    val sc = remember { Animatable(0.5f) }
    val a = remember { Animatable(1f) }
    LaunchedEffect(Unit) {
        sc.animateTo(1f, spring(dampingRatio = 0.4f, stiffness = 120f))
        delay(800)
        a.animateTo(0f, tween(450))
        onDone()
    }
    Box(
        Modifier.fillMaxSize().alpha(a.value)
            .background(Brush.linearGradient(listOf(Color(0xFF0B4A52), Teal, Color(0xFF2B8C8F))))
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
fun LevelUpBanner(level: Int, title: String) {
    val sc = remember { Animatable(0.6f) }
    LaunchedEffect(Unit) { sc.animateTo(1f, spring(dampingRatio = 0.35f, stiffness = 200f)) }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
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

// شخصية مرافقة تتمايل بلطف، وتشجّع الطفل عند لمسها
@Composable
fun Mascot(emoji: String, onTap: () -> Unit) {
    val t = rememberInfiniteTransition(label = "mascot")
    val dy by t.animateFloat(
        initialValue = -4f,
        targetValue = 4f,
        animationSpec = infiniteRepeatable(tween(1100), RepeatMode.Reverse),
        label = "dy"
    )
    Box(
        Modifier.size(56.dp).offset(y = dy.dp).bounceClick(onTap).clip(CircleShape).background(Color.White.copy(alpha = 0.22f)),
        contentAlignment = Alignment.Center
    ) {
        Text(emoji, fontSize = 32.sp)
    }
}
