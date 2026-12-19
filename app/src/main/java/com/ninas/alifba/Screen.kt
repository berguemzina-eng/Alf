package com.ninas.alifba

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.content.SharedPreferences
import android.graphics.Typeface
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.ui.draw.shadow
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.ui.draw.scale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.material3.LocalTextStyle
import kotlinx.coroutines.delay
import androidx.compose.ui.focus.focusProperties
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale

sealed interface Screen {
    data object Home : Screen
    data object Letters : Screen
    data class Trace(val i: Int) : Screen
    data object Numbers : Screen
    data object Words : Screen
    data class WordCat(val c: Int) : Screen
    data object Games : Screen
    data object ColorGame : Screen
    data object NumberGame : Screen
    data object LetterQuiz : Screen
    data object WordQuiz : Screen
    data object Draw : Screen
    data object MathGame : Screen
    data object WriteWord : Screen
    data class SurahQuiz(val i: Int) : Screen
    data object Settings : Screen
    data object Achievements : Screen
    data object Review : Screen
    data object Habits : Screen
    data object Parent : Screen
    data object WordBuilder : Screen
    data object ReadPick : Screen
    data object MemoryMatch : Screen
    data object Harakat : Screen
    data object Stickers : Screen
    data object TraceWord : Screen
    data object TraceNum : Screen
    data object TraceHaraka : Screen
    data object MissingLetter : Screen
    data object DayGame : Screen
    data object FeelGame : Screen
    data object FiqhGame : Screen
    data object FamilyPlay : Screen
    data object Occasions : Screen
    data object MistakeReview : Screen
    data object Coloring : Screen
    data object Tasbih : Screen
    data class Steps(val k: Int) : Screen
    data object Choices : Screen
    data object Nasheed : Screen
    data object DeckQuiz : Screen
    data object Thanks : Screen
    data object SortGame : Screen
    data object Timeline : Screen
    data object Simon : Screen
    data object SlidePuzzle : Screen
    data object ColoringLetters : Screen
    data object MyFamily : Screen
    data object FamilyWho : Screen
    data object RiddleGame : Screen
    data object Dictation : Screen
    data object FinalQuiz : Screen
    data class Cards(val deck: Int) : Screen
    data class Card(val deck: Int, val i: Int) : Screen
    data object Quran : Screen
    data object Journey : Screen
    data class Lesson(val i: Int) : Screen
    data object LetterReview : Screen
    data class Track(val k: Int) : Screen
    data class TrackLesson(val k: Int, val i: Int) : Screen
    data class Surah(val i: Int) : Screen
    data class Memorize(val i: Int) : Screen
}
