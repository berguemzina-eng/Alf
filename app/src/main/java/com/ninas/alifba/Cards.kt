package com.ninas.alifba

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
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

@Composable
fun CardsScreen(deck: Int, open: (Int) -> Unit) {
    MLazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), memKey = "cards$deck") {
        itemsIndexed(DECKS[deck].items) { i, it ->
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Color.White).focusClick { open(i) }.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(it.emoji, fontSize = 40.sp)
                Text(it.title, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Plum)
            }
        }
    }
}

const val BEDTIME_DECK = 13

@Composable
fun CardScreen(deck: Int, i: Int, say: (String) -> Unit, win: () -> Unit, open: (Int) -> Unit, done: () -> Unit) {
    val c = DECKS[deck].items[i]
    val night = deck == BEDTIME_DECK
    val act = LocalContext.current as? android.app.Activity
    // وضع النوم: تخفيض سطوع الشاشة وإيقاف الصوت بعد مؤقّت
    var sleepMin by remember { mutableIntStateOf(0) }
    if (night) {
        DisposableEffect(Unit) {
            val w = act?.window
            val old = w?.attributes?.screenBrightness ?: -1f
            fun setBright(v: Float) {
                if (w != null) {
                    val lp = w.attributes
                    lp.screenBrightness = v
                    w.attributes = lp
                }
            }
            setBright(0.12f)
            onDispose { setBright(old) }
        }
        LaunchedEffect(sleepMin) {
            if (sleepMin > 0) {
                kotlinx.coroutines.delay(sleepMin * 60_000L)
                Audio.stop()
            }
        }
    }
    LaunchedEffect(deck, i) { say(itemSpeech(c)) }
    // زر «فهمت» يظهر بعد أن تنتهي البطاقة من الكلام تقريبًا (المدة من طول النص دون الحركات)، فيرتبط بالاستماع فعلًا
    val letters = remember(deck, i) { itemSpeech(c).count { !it.isWhitespace() && it != '.' && it !in '\u064B'..'\u0652' && it != '\u0670' } }
    var ready by remember(deck, i) { mutableStateOf(false) }
    LaunchedEffect(deck, i) {
        ready = false
        kotlinx.coroutines.delay((letters * 95L).coerceIn(3000L, 25000L))
        ready = true
    }
    val cardBg = if (night) Color(0xFF2B2A5A) else Color.White
    val cardLine = if (night) Color(0xFF6E57C8) else Color(0xFF7CC6A4)
    val titleCol = if (night) Gold else Teal
    val textCol = if (night) Color(0xFFEDE6FA) else Plum
    Column(Modifier.fillMaxSize().vScroll(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(c.emoji, Modifier.padding(vertical = 16.dp), fontSize = 100.sp)
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(cardBg).border(3.dp, cardLine, RoundedCornerShape(28.dp)).padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(c.title, fontSize = 28.sp, fontWeight = FontWeight.Bold, color = titleCol, textAlign = TextAlign.Center)
            Text(c.text, Modifier.padding(top = 8.dp), fontSize = 24.sp, lineHeight = 40.sp, color = textCol, textAlign = TextAlign.Center)
        }
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Pill(listenLabel()) { say(itemSpeech(c)) }
            if (ready) Pill("⭐ فَهِمْت", Rose) { win(); say(praise()); done() }
            else Text("🎧 اسْتَمِعْ أَوَّلًا…", Modifier.padding(horizontal = 10.dp, vertical = 12.dp), fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Muted)
        }
        if (night) {
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Pill("🌙 القِصَّةُ التَّالِيَة", Teal) { open((i + 1) % DECKS[deck].items.size) }
                Pill(if (sleepMin == 0) "😴 أَوْقِفِ الصَّوْتَ بَعْدَ 15 دَقِيقَة" else "😴 سَيَتَوَقَّفُ الصَّوْتُ قَرِيبًا", Slate) { sleepMin = if (sleepMin == 0) 15 else 0 }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}
