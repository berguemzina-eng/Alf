package com.ninas.alifba

import android.content.Context
import android.content.SharedPreferences
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale

sealed interface Screen {
    data object Home : Screen
    data object Letters : Screen
    data class Trace(val i: Int) : Screen
    data object Numbers : Screen
    data object Games : Screen
    data object ColorGame : Screen
    data object NumberGame : Screen
    data object LetterQuiz : Screen
    data object Draw : Screen
    data class Cards(val deck: Int) : Screen
    data class Card(val deck: Int, val i: Int) : Screen
    data object Quran : Screen
    data class Surah(val i: Int) : Screen
    data class Memorize(val i: Int) : Screen
}

class MainActivity : ComponentActivity() {
    private var tts: TextToSpeech? = null
    private var ready = false
    private var pending: String? = null

    // يختار صوتًا مغربيًا (ar-MA) إن وُجد، ثم أقرب الأصوات المغاربية، ثم أفضل صوت عربي فصيح متاح.
    private fun pickArabicVoice(): Int {
        val engine = tts ?: return TextToSpeech.ERROR
        try {
            val order = listOf("MA", "DZ", "TN", "LY", "MR", "EG", "SA", "AE", "JO", "")
            val best = engine.voices
                ?.filter { it.locale.language == "ar" && it.features?.contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED) != true }
                ?.sortedWith(
                    compareBy<android.speech.tts.Voice> {
                        val i = order.indexOf(it.locale.country)
                        if (i < 0) order.size else i
                    }.thenByDescending { it.quality }
                )
                ?.firstOrNull()
            if (best != null) {
                val r = engine.setVoice(best)
                if (r == TextToSpeech.SUCCESS) return r
            }
        } catch (e: Exception) { /* نكمل بالطريقة العادية */ }
        for (loc in listOf(Locale("ar", "MA"), Locale("ar", "DZ"), Locale("ar", "SA"), Locale("ar"))) {
            val r = engine.setLanguage(loc)
            if (r >= 0) return r
        }
        return TextToSpeech.ERROR
    }

    private fun speak(t: String) {
        if (!ready) { pending = t; return }
        tts?.speak(t, TextToSpeech.QUEUE_FLUSH, null, "u")
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences("alifba", Context.MODE_PRIVATE)
        Cfg.girl = prefs.getBoolean("girl", true)
        tts = TextToSpeech(this) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val r = pickArabicVoice()
                if (r < 0) {
                    runOnUiThread {
                        Toast.makeText(this, "ثبّت صوت اللغة العربية من إعدادات الهاتف: تحويل النص إلى كلام", Toast.LENGTH_LONG).show()
                    }
                }
                tts?.setSpeechRate(0.8f)
                tts?.setPitch(1.05f)
                ready = true
                pending?.let { tts?.speak(it, TextToSpeech.QUEUE_FLUSH, null, "u"); pending = null }
            }
        }
        setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                MaterialTheme {
                    App({ t -> speak(t) }, prefs)
                }
            }
        }
    }

    override fun onDestroy() {
        tts?.shutdown()
        super.onDestroy()
    }
}

@Composable
fun App(say: (String) -> Unit, prefs: SharedPreferences) {
    var screen by remember { mutableStateOf<Screen>(Screen.Home) }
    var stars by remember { mutableIntStateOf(prefs.getInt("stars", 0)) }
    val win: () -> Unit = {
        stars += 1
        prefs.edit().putInt("stars", stars).apply()
    }
    val back: () -> Unit = {
        screen = when (val s = screen) {
            is Screen.Trace -> Screen.Letters
            is Screen.Card -> Screen.Cards(s.deck)
            is Screen.Surah -> Screen.Quran
            is Screen.Memorize -> Screen.Surah(s.i)
            is Screen.ColorGame, is Screen.NumberGame, is Screen.LetterQuiz -> Screen.Games
            else -> Screen.Home
        }
    }
    BackHandler(screen != Screen.Home) { back() }
    val title = when (val s = screen) {
        is Screen.Home -> "ألف باء"
        is Screen.Letters -> "الحروف"
        is Screen.Trace -> if (Cfg.girl) "ارسمي الحرف" else "ارسم الحرف"
        is Screen.Numbers -> "الأرقام"
        is Screen.Games -> "الألعاب"
        is Screen.ColorGame -> "الألوان"
        is Screen.NumberGame -> "الأرقام"
        is Screen.LetterQuiz -> "الحروف"
        is Screen.Draw -> "الرسم الحر"
        is Screen.Cards -> DECKS[s.deck].title
        is Screen.Card -> DECKS[s.deck].items[s.i].title
        is Screen.Quran -> "القرآن الكريم"
        is Screen.Surah -> "سُورَةُ ${SURAHS[s.i].name}"
        is Screen.Memorize -> "حِفْظُ ${SURAHS[s.i].name}"
    }
    Column(Modifier.fillMaxSize().background(Ivory).padding(14.dp)) {
        Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            if (screen != Screen.Home) {
                Box(Modifier.size(48.dp).clip(CircleShape).background(Teal).clickable { back() }, contentAlignment = Alignment.Center) {
                    Text("➜", color = Color.White, fontSize = 24.sp)
                }
            } else Spacer(Modifier.size(48.dp))
            Text(title, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Teal)
            Text("⭐ $stars", Modifier.clip(RoundedCornerShape(20.dp)).background(Gold).padding(horizontal = 14.dp, vertical = 8.dp), fontSize = 18.sp, color = Plum)
        }
        when (val s = screen) {
            is Screen.Home -> HomeScreen(say, prefs) { screen = it }
            is Screen.Letters -> LettersScreen { screen = Screen.Trace(it) }
            is Screen.Trace -> TraceScreen(s.i, say, win) { screen = Screen.Trace(it) }
            is Screen.Numbers -> NumbersScreen(say)
            is Screen.Games -> GamesScreen { screen = it }
            is Screen.ColorGame -> ColorGameScreen(say, win)
            is Screen.NumberGame -> NumberGameScreen(say, win)
            is Screen.LetterQuiz -> LetterQuizScreen(say, win)
            is Screen.Draw -> DrawScreen()
            is Screen.Cards -> CardsScreen(s.deck) { screen = Screen.Card(s.deck, it) }
            is Screen.Card -> CardScreen(s.deck, s.i, say, win) { screen = Screen.Cards(s.deck) }
            is Screen.Quran -> QuranScreen(prefs) { screen = Screen.Surah(it) }
            is Screen.Surah -> SurahScreen(s.i, say, prefs) { screen = Screen.Memorize(s.i) }
            is Screen.Memorize -> MemorizeScreen(s.i, say, prefs, win)
        }
    }
}

private var greeted = false

class HomeTile(val emoji: String, val label: String, val color: Color, val to: Screen)

@Composable
fun HomeScreen(say: (String) -> Unit, prefs: SharedPreferences, go: (Screen) -> Unit) {
    val tiles = listOf(
        HomeTile("📖", "القُرْآنُ الكَرِيم", Teal, Screen.Quran),
        HomeTile("🔤", "الحُرُوف", Rose, Screen.Letters),
        HomeTile("🔢", "الأَرْقَام", Orange, Screen.Numbers),
        HomeTile("🎮", "الأَلْعَاب", Blue, Screen.Games),
        HomeTile("🤲", "الأَدْعِيَة", Green, Screen.Cards(1)),
        HomeTile("🌟", "أَسْمَاءُ اللَّه", DarkGold, Screen.Cards(2)),
        HomeTile("🕌", "دِينِي الجَمِيل", Plum, Screen.Cards(0)),
        HomeTile("✏️", "الرَّسْم", Color(0xFF8E5A3C), Screen.Draw)
    )
    LaunchedEffect(Unit) {
        if (!greeted) { greeted = true; say("السَّلَامُ عَلَيْكُمْ. بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ") }
    }
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Column {
                Text("السَّلَامُ عَلَيْكُم 🌙", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Plum)
                Text("بِسْمِ اللَّهِ نَبْدَأ", fontSize = 16.sp, color = Teal)
            }
            Pill(if (Cfg.girl) "👧 بِنْت" else "👦 وَلَد", Plum) {
                Cfg.girl = !Cfg.girl
                prefs.edit().putBoolean("girl", Cfg.girl).apply()
            }
        }
        LazyVerticalGrid(GridCells.Fixed(2), Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            itemsIndexed(tiles) { _, t ->
                Tile(t.emoji, t.label, t.color, Modifier.aspectRatio(1.05f)) { say(t.label); go(t.to) }
            }
        }
    }
}
