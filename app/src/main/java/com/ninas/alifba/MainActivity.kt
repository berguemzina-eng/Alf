package com.ninas.alifba

import android.content.Context
import android.content.SharedPreferences
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale

val Teal = Color(0xFF0F5C63)
val Gold = Color(0xFFF4B63F)
val Rose = Color(0xFFE86A92)
val Ivory = Color(0xFFFFF8EC)
val Plum = Color(0xFF4A2C5A)
val Orange = Color(0xFFE08A2E)
val Mint = Color(0xFF2E8B6E)

class Letter(
    val ch: String,
    val nameFusha: String,
    val word: String,
    val emoji: String,
    val forms: String
)

class Col(val name: String, val color: Color)
class Item(val emoji: String, val title: String, val text: String)

class ShortSurahLesson(
    val id: String,
    val title: String,
    val meaningSummary: String,
    val memorizationSteps: List<String>
)

val DHIKR_REMINDERS = listOf(
    "سُبْحَانَ اللَّهِ",
    "الْحَمْدُ لِلَّهِ",
    "اللَّهُ أَكْبَرُ",
    "لَا إِلَٰهَ إِلَّا اللَّهُ"
)

val SHORT_SURAHS = listOf(
    ShortSurahLesson(
        id = "ikhlas",
        title = "سورة الإخلاص",
        meaningSummary = "تُعَلِّمُنَا أَنَّ اللَّهَ وَاحِدٌ أَحَدٌ، الصَّمَدُ الَّذِي يَقْصِدُهُ كُلُّ شَيْءٍ.",
        memorizationSteps = listOf(
            "الخطوة الأولى: اسْتَمِعْ إِلَى السُّورَةِ كَامِلَةً بِهُدُوءٍ وَتَأَنٍّ.",
            "الخطوة الثانية: كَرِّرْ مَعِي: قُلْ هُوَ اللَّهُ أَحَدٌ، اللَّهُ الصَّمَدُ.",
            "الخطوة الثالثة: أَكْمِلْ بِتَرْكِيزٍ: لَمْ يَلِدْ وَلَمْ يُولَدْ، وَلَمْ يَكُنْ لَهُ كُفُوًا أَحَدٌ.",
            "الخطوة الرابعة: جَرِّبْ أَنْ تَقْرَأَهَا غَيْبًا مِنْ غَيْرِ نَظَرٍ ثُمَّ اضْغَطْ أَحْفَظُ."
        )
    ),
    ShortSurahLesson(
        id = "falaq",
        title = "سورة الفلق",
        meaningSummary = "نَسْتَعِيذُ فِيهَا بِاللَّهِ رَبِّ الْفَلَقِ مِنْ كُلِّ شَرٍّ فِي اللَّيْلِ وَالنَّهَارِ.",
        memorizationSteps = listOf(
            "الخطوة الأولى: اسْتَمِعْ إِلَى بِدَايَةِ السُّورَةِ وَرَدِّدْهَا بِصَوْتٍ وَاضِحٍ.",
            "الخطوة الثانية: رَكِّزْ عَلَى الِاسْتِعَاذَةِ بِاللَّهِ مِنْ شَرِّ مَا خَلَقَ.",
            "الخطوة الثالثة: ارْبِطْ بَيْنَ شَرِّ اللَّيْلِ إِذَا أَظْلَمَ وَشَرِّ النَّفَّاثَاتِ وَالْحَاسِدِ.",
            "الخطوة الرابعة: أَعِدْ قِرَاءَتَهَا كَامِلَةً بِطُمَأْنِينَةٍ ثُمَّ اضْغَطْ أَحْفَظُ."
        )
    ),
    ShortSurahLesson(
        id = "nas",
        title = "سورة الناس",
        meaningSummary = "نَلْجَأُ فِيهَا إِلَى اللَّهِ رَبِّ النَّاسِ وَمَلِكِهِمْ وَإِلَٰهِهِمْ لِيَحْفَظَنَا.",
        memorizationSteps = listOf(
            "الخطوة الأولى: اسْتَمِعْ إِلَى صِفَاتِ اللَّهِ الثَّلَاثِ: رَبِّ النَّاسِ، مَلِكِ النَّاسِ، إِلَٰهِ النَّاسِ.",
            "الخطوة الثانية: تَعَلَّمْ أَنْ نَسْتَعِيذَ بِاللَّهِ مِنْ وَسْوَاسِ الْخَنَّاسِ.",
            "الخطوة الثالثة: كَرِّرْ مَعْنَى الْحِفْظِ فِي الصُّدُورِ وَبَيْنَ النَّاسِ.",
            "الخطوة الرابعة: أَسْمِعْهَا لِنَفْسِكَ بِصَوْتٍ هَادِئٍ ثُمَّ اضْغَطْ أَحْفَظُ."
        )
    ),
    ShortSurahLesson(
        id = "kawthar",
        title = "سورة الكوثر",
        meaningSummary = "تُبَشِّرُ بِالْخَيْرِ الْكَثِيرِ وَتَدْعُونَا إِلَى الصَّلَاةِ لِلَّهِ وَالشُّكْرِ لَهُ.",
        memorizationSteps = listOf(
            "الخطوة الأولى: اسْتَمِعْ إِلَى السُّورَةِ الْقَصِيرَةِ وَالاحْظْ إِيقَاعَهَا الْوَاضِحَ.",
            "الخطوة الثانية: رَدِّدْ ذِكْرَ الْخَيْرِ الْكَثِيرِ الَّذِي أَعْطَانَا اللَّهُ إِيَّاهُ.",
            "الخطوة الثالثة: ارْبِطِ الْآيَةَ الْأَخِيرَةَ بِالصَّلَاةِ خَالِصَةً لِلَّهِ.",
            "الخطوة الرابعة: أَتْمِمْ تِلاوَتَهَا مِنْ غَيْرِ تَوَقُّفٍ ثُمَّ اضْغَطْ أَحْفَظُ."
        )
    )
)

val LETTERS = listOf(
    Letter("ا", "أَلِف", "أَسَد", "🦁", "ا ـا"),
    Letter("ب", "بَاء", "بَطَّة", "🦆", "ب بـ ـبـ ـب"),
    Letter("ت", "تَاء", "تُفَّاحَة", "🍎", "ت تـ ـتـ ـت"),
    Letter("ث", "ثَاء", "ثَعْلَب", "🦊", "ث ثـ ـثـ ـث"),
    Letter("ج", "جِيم", "جَمَل", "🐪", "ج جـ ـجـ ـج"),
    Letter("ح", "حَاء", "حِصَان", "🐴", "ح حـ ـحـ ـح"),
    Letter("خ", "خَاء", "خَرُوف", "🐑", "خ خـ ـخـ ـخ"),
    Letter("د", "دَال", "دَجَاجَة", "🐔", "د ـد"),
    Letter("ذ", "ذَال", "ذُرَة", "🌽", "ذ ـذ"),
    Letter("ر", "رَاء", "رِيشَة", "🪶", "ر ـر"),
    Letter("ز", "زَاي", "زَرَافَة", "🦒", "ز ـز"),
    Letter("س", "سِين", "سَمَكَة", "🐟", "س سـ ـسـ ـس"),
    Letter("ش", "شِين", "شَمْس", "☀️", "ش شـ ـشـ ـش"),
    Letter("ص", "صَاد", "صَقْر", "🦅", "ص صـ ـصـ ـص"),
    Letter("ض", "ضَاد", "ضِفْدَع", "🐸", "ض ضـ ـضـ ـض"),
    Letter("ط", "طَاء", "طَائِرَة", "✈️", "ط طـ ـطـ ـط"),
    Letter("ظ", "ظَاء", "ظَرْف", "✉️", "ظ ظـ ـظـ ـظ"),
    Letter("ع", "عَيْن", "عِنَب", "🍇", "ع عـ ـعـ ـع"),
    Letter("غ", "غَيْن", "غَيْمَة", "☁️", "غ غـ ـغـ ـغ"),
    Letter("ف", "فَاء", "فِيل", "🐘", "ف فـ ـفـ ـف"),
    Letter("ق", "قَاف", "قَمَر", "🌕", "ق قـ ـقـ ـق"),
    Letter("ك", "كَاف", "كِتَاب", "📖", "ك كـ ـكـ ـك"),
    Letter("ل", "لَام", "لَيْمُون", "🍋", "ل لـ ـلـ ـل"),
    Letter("م", "مِيم", "مَوْزَة", "🍌", "م مـ ـمـ ـم"),
    Letter("ن", "نُون", "نَجْمَة", "⭐", "ن نـ ـنـ ـن"),
    Letter("ه", "هَاء", "هِلَال", "🌙", "ه هـ ـهـ ـه"),
    Letter("و", "وَاو", "وَرْدَة", "🌹", "و ـو"),
    Letter("ي", "يَاء", "يَد", "✋", "ي يـ ـيـ ـي")
)

val COLORS = listOf(
    Col("أَحْمَر", Color(0xFFE53935)),
    Col("أَزْرَق", Color(0xFF1E88E5)),
    Col("أَخْضَر", Color(0xFF43A047)),
    Col("أَصْفَر", Color(0xFFFDD835)),
    Col("بُرْتُقَالِيّ", Color(0xFFFB8C00)),
    Col("وَرْدِيّ", Color(0xFFEC407A)),
    Col("بَنَفْسَجِيّ", Color(0xFF8E24AA)),
    Col("بُنِّيّ", Color(0xFF6D4C41)),
    Col("أَسْوَد", Color(0xFF212121)),
    Col("أَبْيَض", Color(0xFFFFFFFF))
)

val ISLAM = listOf(
    Item("☝️", "الشَّهَادَتَانِ", "أَشْهَدُ أَنْ لَا إِلَٰهَ إِلَّا اللَّهُ وَأَنَّ مُحَمَّدًا رَسُولُ اللَّهِ"),
    Item("🕌", "الصَّلَاةُ", "نُصَلِّي خَمْسَ مَرَّاتٍ فِي الْيَوْمِ طَاعَةً لِلَّهِ"),
    Item("🤲", "الزَّكَاةُ", "نُعْطِي الْفُقَرَاءَ وَالْمَحْتَاجِينَ مِنْ مَالِنَا"),
    Item("🌙", "الصَّوْمُ", "نَصُومُ فِي شَهْرِ رَمَضَانَ ابْتِغَاءَ رِضَا اللَّهِ"),
    Item("🕋", "الْحَجُّ", "نَقْصِدُ الْكَعْبَةَ الْمُشَرَّفَةَ فِي مَكَّةَ الْمُكَرَّمَةِ"),
    Item("🍽️", "بِسْمِ اللَّهِ", "نَقُولُهَا قَبْلَ الطَّعَامِ وَقَبْلَ كُلِّ عَمَلٍ خَيْرٍ"),
    Item("🤍", "الْحَمْدُ لِلَّهِ", "نَحْمَدُ اللَّهَ عَلَى نِعَمِهِ الْكَثِيرَةِ فِي كُلِّ حَالٍ"),
    Item("👋", "السَّلَامُ عَلَيْكُمْ", "نُحَيِّي بِهَا إِخْوَتَنَا فَتَنْتَشِرُ الْمَحَبَّةُ وَالسَّلَامُ"),
    Item("✨", "سُبْحَانَ اللَّهِ", "نُنَزِّهُ اللَّهَ عَنْ كُلِّ نَقْصٍ وَنُعَظِّمُهُ بِقُلُوبِنَا")
)

fun letterSpeech(l: Letter) = "${l.nameFusha}...${l.word}"
fun itemSpeech(c: Item) = "${c.title}...${c.text}"

sealed interface Screen {
    data object Home : Screen
    data object Quran : Screen
    data class SurahDetail(val index: Int) : Screen
    data object Letters : Screen
    data class Trace(val i: Int) : Screen
    data object ColorGame : Screen
    data object Islam : Screen
    data class IslamCard(val i: Int) : Screen
    data object Draw : Screen
}

class MainActivity : ComponentActivity() {
    private var tts: TextToSpeech? = null
    private var ready = false
    private var pending: String? = null

    private fun pickFushaArabicVoice(): Int {
        val engine = tts ?: return TextToSpeech.ERROR
        try {
            val best = engine.voices
                ?.filter {
                    it.locale.language == "ar" &&
                        it.features?.contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED) != true
                }
                ?.sortedByDescending { it.quality }
                ?.firstOrNull()
            if (best != null) {
                val res = engine.setVoice(best)
                if (res == TextToSpeech.SUCCESS) return res
            }
        } catch (_: Exception) { }

        for (loc in listOf(Locale("ar", "SA"), Locale("ar", "EG"), Locale("ar"))) {
            val res = engine.setLanguage(loc)
            if (res >= 0) return res
        }
        return TextToSpeech.ERROR
    }

    private fun speak(text: String) {
        if (!ready) {
            pending = text
            return
        }
        tts?.stop()
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "fusha_utterance")
    }

    private fun stopSpeech() {
        pending = null
        if (ready) {
            tts?.stop()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        tts = TextToSpeech(this) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val result = pickFushaArabicVoice()
                if (result < 0) {
                    runOnUiThread {
                        Toast.makeText(
                            this,
                            "يُرْجَى تَثْبِيتُ صَوْتِ اللُّغَةِ الْعَرَبِيَّةِ مِنْ إِعْدَادَاتِ الْجِهَازِ",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
                tts?.setSpeechRate(0.78f)
                tts?.setPitch(1.02f)
                ready = true
                pending?.let {
                    tts?.speak(it, TextToSpeech.QUEUE_FLUSH, null, "fusha_utterance")
                    pending = null
                }
            }
        }

        val prefs = getSharedPreferences("alifba_fusha", Context.MODE_PRIVATE)
        setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                MaterialTheme {
                    ChildFushaApp(
                        say = { speak(it) },
                        stopSay = { stopSpeech() },
                        prefs = prefs
                    )
                }
            }
        }
    }

    override fun onDestroy() {
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }
}

@Composable
fun ChildFushaApp(
    say: (String) -> Unit,
    stopSay: () -> Unit,
    prefs: SharedPreferences
) {
    var screen by remember { mutable
