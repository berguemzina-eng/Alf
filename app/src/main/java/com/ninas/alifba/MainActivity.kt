package com.ninas.alifba

import android.content.Context
import android.content.SharedPreferences
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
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
    
