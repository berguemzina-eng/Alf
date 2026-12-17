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

private const val SEG_ID = "seg"

class MainActivity : ComponentActivity() {
    private var tts: TextToSpeech? = null
    private var ready = false
    private var pending: String? = null
    private var arVoices: List<Voice> = emptyList()
    private lateinit var prefs: SharedPreferences
    private lateinit var player: AyahPlayer

    private var tone: ToneGenerator? = null
    private val tickHandler = Handler(Looper.getMainLooper())
    private val ticker = object : Runnable {
        override fun run() {
            ScreenTime.addTick(prefs)
            ScreenTime.check(this@MainActivity, prefs)
            if (ScreenTime.locked) Audio.stop()
            tickHandler.postDelayed(this, ScreenTime.STEP * 1000L)
        }
    }
    private var micCb: ((Boolean) -> Unit)? = null
    private var notifCb: ((Boolean) -> Unit)? = null
    private val notifLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        notifCb?.invoke(ok)
        notifCb = null
    }
    private val micLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        micCb?.invoke(ok)
        micCb = null
    }

    private fun clipOf(si: Int, ai: Int, t: String): Clip = Clip(SURAHS[si].no, SURAHS[si].start + ai, t)

    private fun saveSettings() {
        prefs.edit()
            .putBoolean("girl", Cfg.girl)
            .putFloat("pitch", Cfg.pitch)
            .putFloat("rate", Cfg.rate)
            .putString("reciter", Cfg.reciter)
            .putBoolean("useRec", Cfg.useRecitation)
            .putString("voice", Cfg.voiceName)
            .apply()
    }

    // يختار الصوت المحفوظ، وإلا صوتًا مغربيًا (ar-MA) إن وُجد، ثم أقرب الأصوات المغاربية، ثم أفضل صوت عربي.
    private fun pickArabicVoice(): Int {
        val engine = tts ?: return TextToSpeech.ERROR
        try {
            val order = listOf("MA", "DZ", "TN", "LY", "MR", "EG", "SA", "AE", "JO", "")
            val list = engine.voices
                ?.filter { it.locale.language == "ar" && it.features?.contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED) != true }
                ?.sortedWith(
                    compareBy<Voice> {
                        val i = order.indexOf(it.locale.country)
                        if (i < 0) order.size else i
                    }.thenByDescending { it.quality }
                ) ?: emptyList()
            arVoices = list
            val chosen = list.firstOrNull { it.name == Cfg.voiceName } ?: list.firstOrNull()
            if (chosen != null) {
                val r = engine.setVoice(chosen)
                if (r == TextToSpeech.SUCCESS) return r
            }
        } catch (e: Exception) { /* نكمل بالطريقة العادية */ }
        for (loc in listOf("ar-MA", "ar-DZ", "ar-SA", "ar").map { Locale.forLanguageTag(it) }) {
            val r = engine.setLanguage(loc)
            if (r >= 0) return r
        }
        return TextToSpeech.ERROR
    }

    // نطق مباشر بصوت الهاتف
    private fun ttsRaw(t0: String) {
        val t = if (t0.length > 3500) t0.substring(0, 3500) else t0
        if (!ready) { pending = t; return }
        tts?.speak(t, TextToSpeech.QUEUE_FLUSH, null, "u")
    }

    // ما يُنفَّذ بعد انتهاء مقطع يقرؤه صوت الهاتف داخل تشغيل مختلط
    private var ttsDone: (() -> Unit)? = null

    private fun finishTtsSeg() {
        val d = ttsDone
        ttsDone = null
        d?.invoke()
    }

    // مقطع واحد بصوت الهاتف ثم نكمل التشغيل المختلط
    private fun ttsSeg(t: String, done: () -> Unit) {
        val engine = tts
        if (!ready || engine == null) { done(); return }
        ttsDone = done
        engine.speak(t, TextToSpeech.QUEUE_FLUSH, null, SEG_ID)
    }

    // الأولوية للصوت البشري المدمج في التطبيق. إن نقصت بعض الجمل يُقرأ الناقص فقط بصوت الهاتف
    // ويُكمل الباقي بالصوت البشري، بدل قراءة النص كله بصوت الهاتف.
    private fun speak(t: String) {
        val plan = VoiceBank.plan(t)
        val speed = (Cfg.rate / 0.8f).coerceIn(0.6f, 1.5f)
        when {
            plan == null || plan.all { it.second == null } -> {
                player.stop()
                ttsRaw(t)
            }
            plan.all { it.second != null } -> {
                tts?.stop()
                player.playAssets(plan.map { it.second!! }, speed)
            }
            else -> {
                tts?.stop()
                player.playPlan(plan, speed) { seg, done -> ttsSeg(seg, done) }
            }
        }
    }

    private fun playClips(clips: List<Clip>) {
        if (!Cfg.useRecitation) {
            player.stop()
            ttsRaw(clips.joinToString("... ") { it.text })
            return
        }
        tts?.stop()
        player.play(clips, Cfg.reciter)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        // تلفاز أندرويد: أفقي وبتحكم الريموت
        val isTv = (getSystemService(Context.UI_MODE_SERVICE) as android.app.UiModeManager).currentModeType ==
            android.content.res.Configuration.UI_MODE_TYPE_TELEVISION
        UiPrefs.tv = isTv
        // التلفاز أفقي دائمًا، والهاتف عمودي كما كان
        requestedOrientation = if (isTv) android.content.pm.ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
            else android.content.pm.ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        // عرض كامل الشاشة (إلزامي مع API 35+) بالطريقة الحديثة: أشرطة شفافة بأيقونات داكنة لأن خلفية التطبيق فاتحة
        val clear = android.graphics.Color.TRANSPARENT
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(clear, clear),
            navigationBarStyle = SystemBarStyle.light(clear, clear)
        )
        super.onCreate(savedInstanceState)
        prefs = getSharedPreferences(Profiles.prefsName(Profiles.active(this)), Context.MODE_PRIVATE)
        Cfg.girl = prefs.getBoolean("girl", true)
        Cfg.pitch = prefs.getFloat("pitch", 1.1f)
        Cfg.rate = prefs.getFloat("rate", 0.8f)
        Cfg.reciter = prefs.getString("reciter", Cfg.reciter) ?: Cfg.reciter
        Cfg.useRecitation = prefs.getBoolean("useRec", true)
        Cfg.voiceName = prefs.getString("voice", "") ?: ""
        loadQuran(this)
        VoiceBank.init(this)
        MyVoice.init(this)
        Reminder.askNotif = { cb ->
            if (Build.VERSION.SDK_INT < 33 ||
                ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            ) {
                cb(true)
            } else {
                notifCb = cb
                notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        Reminder.schedule(this)
        MyVoice.askMic = { cb ->
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                cb(true)
            } else {
                micCb = cb
                micLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }

        player = AyahPlayer(this) { t -> ttsRaw(t) }

        Audio.playAyah = { si, ai, text -> playClips(listOf(clipOf(si, ai, text))) }
        Audio.playRepeat = { si, ai, text, n -> playClips(List(n) { clipOf(si, ai, text) }) }
        Audio.playSurah = { si ->
            playClips(SURAHS[si].ayahs.mapIndexed { ai, t -> clipOf(si, ai, t) })
        }
        // تنزيل عدة سور؛ يتوقف بعد 3 إخفاقات متتالية (لا إنترنت) بدل الانتظار طويلًا
        Audio.downloadMany = { list, onProgress, onDone ->
            val rec = Cfg.reciter
            val all = list.flatMap { si -> SURAHS[si].ayahs.mapIndexed { ai, t -> clipOf(si, ai, t) } }
            Audio.downloading = true
            Thread {
                var ok = true
                var fails = 0
                var done = 0
                for (c in all) {
                    if (player.download(c, rec)) {
                        fails = 0
                    } else {
                        ok = false
                        fails += 1
                        if (fails >= 3) break
                    }
                    done += 1
                    if (done % 5 == 0) {
                        val d = done
                        runOnUiThread { onProgress(d, all.size) }
                    }
                }
                runOnUiThread {
                    Audio.downloading = false
                    onDone(ok)
                }
            }.start()
        }
        Audio.downloadSurah = { si, cb -> Audio.downloadMany(listOf(si), { _, _ -> }, cb) }
        Audio.stop = {
            player.stop()
            tts?.stop()
            MyVoice.stopAll()
        }
        Audio.voiceNames = { arVoices.map { it.name } }
        Audio.chooseVoice = { i ->
            val v = arVoices.getOrNull(i)
            if (v != null) {
                tts?.setVoice(v)
                Cfg.voiceName = v.name
                saveSettings()
            }
        }
        Audio.applyTts = {
            tts?.setPitch(Cfg.pitch)
            tts?.setSpeechRate(Cfg.rate)
        }
        Audio.save = { saveSettings() }
        Sfx.init(this)
        Audio.ding = {
            Sfx.on = prefs.getBoolean("sfx", true)
            Sfx.play("success")
        }

        tts = TextToSpeech(this) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val r = pickArabicVoice()
                if (r < 0) {
                    runOnUiThread {
                        Toast.makeText(this, "ثبّت صوت اللغة العربية من إعدادات الهاتف: تحويل النص إلى كلام", Toast.LENGTH_LONG).show()
                    }
                }
                tts?.setSpeechRate(Cfg.rate)
                tts?.setPitch(Cfg.pitch)
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) { }
                    override fun onDone(utteranceId: String?) {
                        if (utteranceId == SEG_ID) runOnUiThread { finishTtsSeg() }
                    }
                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        if (utteranceId == SEG_ID) runOnUiThread { finishTtsSeg() }
                    }
                })
                ready = true
                pending?.let { tts?.speak(it, TextToSpeech.QUEUE_FLUSH, null, "u"); pending = null }
            }
        }
        // خط التطبيق: ضع ملف الخط في app/src/main/assets/fonts/app_font.ttf وإلا يُستعمل خط النظام
        // يجرّب بالترتيب: app_font.ttf ثم Tajawal-Medium ثم Tajawal-Regular
        var loadedFont: FontFamily? = null
        for (n in listOf("app_font.ttf", "Tajawal-Medium.ttf", "Tajawal-Regular.ttf")) {
            if (loadedFont == null) {
                try {
                    val tf = Typeface.createFromAsset(assets, "fonts/$n")
                    AppTypeface.tf = tf
                    loadedFont = FontFamily(tf)
                } catch (e: Exception) { }
            }
        }
        val appFont: FontFamily? = loadedFont
        UiPrefs.bigText = prefs.getBoolean("bigtext", false)
        UiPrefs.reduceMotion = prefs.getBoolean("reducemotion", false)
        Age.load(prefs)
        Progress.DAILY_GOAL = prefs.getInt("daily_goal", 5).coerceIn(3, 12)
        setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                MaterialTheme {
                    val dens = LocalDensity.current
                    // التلفاز: نثبّت مقاس التصميم على 960×540 dp مهما كانت كثافة الشاشة التي يعلنها التلفاز (Xiaomi وغيره)،
                    // فتظهر الصفحات بحجم مناسب ولا تخرج عن الشاشة
                    val tvDensity = remember {
                        val dm = resources.displayMetrics
                        val w = maxOf(dm.widthPixels, dm.heightPixels).toFloat()
                        val h = minOf(dm.widthPixels, dm.heightPixels).toFloat()
                        minOf(w / 960f, h / 540f).coerceAtLeast(1f)
                    }
                    CompositionLocalProvider(
                        LocalDensity provides (
                            if (isTv) Density(tvDensity, (if (UiPrefs.bigText) 1.2f else 1f) * 1.1f)
                            else Density(dens.density, dens.fontScale * (if (UiPrefs.bigText) 1.2f else 1f))
                        ),
                        LocalTextStyle provides LocalTextStyle.current.copy(fontFamily = appFont ?: FontFamily.Default)
                    ) {
                        if (isTv) {
                            Box(Modifier.fillMaxSize().background(Color(0xFF1B1A47))) {
                                App({ t -> speak(t) }, prefs)
                            }
                        } else {
                            App({ t -> speak(t) }, prefs)
                        }
                    }
                }
            }
        }
    }

    override fun onStop() {
        player.stop()
        super.onStop()
    }

    override fun onResume() {
        super.onResume()
        ScreenTime.check(this, prefs)
        tickHandler.removeCallbacks(ticker)
        tickHandler.postDelayed(ticker, ScreenTime.STEP * 1000L)
    }

    override fun onPause() {
        tickHandler.removeCallbacks(ticker)
        Audio.stop()
        super.onPause()
    }

    override fun onDestroy() {
        MyVoice.stopAll()
        player.stop()
        tone?.release()
        Sfx.release()
        tts?.shutdown()
        super.onDestroy()
    }
}

// شاشات ثيم «سَماء» الليلية (تصفّح ومكافآت؛ شاشات القراءة تبقى فاتحة)
private fun isNightScreen(s: Screen): Boolean =
    s is Screen.Home || s is Screen.Games || s is Screen.Achievements || s is Screen.Stickers ||
        s is Screen.Cards || s is Screen.Quran || s is Screen.Words || s is Screen.Journey || s is Screen.Track

@Composable
fun App(say: (String) -> Unit, prefs: SharedPreferences) {
    var screen by remember { mutableStateOf<Screen>(Screen.Home) }
    var stars by remember { mutableIntStateOf(prefs.getInt("stars", 0)) }
    var burst by remember { mutableIntStateOf(0) }
    var pop by remember { mutableIntStateOf(0) }
    val win: () -> Unit = {
        stars += 1
        burst += 1
        pop += 1
        Audio.ding()
        prefs.edit().putInt("stars", stars).apply()
        Progress.addWin(prefs)
    }
    val back: () -> Unit = {
        Audio.stop()
        screen = when (val s = screen) {
            is Screen.Trace -> Screen.Letters
            is Screen.Parent -> Screen.Settings
            is Screen.WordCat -> Screen.Words
            is Screen.Card -> Screen.Cards(s.deck)
            is Screen.Lesson, is Screen.LetterReview, is Screen.Track -> Screen.Journey
            is Screen.TrackLesson -> Screen.Track(s.k)
            is Screen.Surah -> Screen.Quran
            is Screen.Memorize -> Screen.Surah(s.i)
            is Screen.SurahQuiz -> Screen.Surah(s.i)
            is Screen.ColorGame, is Screen.NumberGame, is Screen.LetterQuiz, is Screen.WordQuiz, is Screen.MathGame, is Screen.WriteWord, is Screen.WordBuilder, is Screen.ReadPick, is Screen.MemoryMatch, is Screen.TraceWord, is Screen.TraceNum, is Screen.TraceHaraka, is Screen.MissingLetter, is Screen.Dictation, is Screen.DayGame, is Screen.FeelGame, is Screen.FiqhGame, is Screen.RiddleGame -> Screen.Games
            else -> Screen.Home
        }
    }
    BackHandler(screen != Screen.Home) { back() }
    LaunchedEffect(Unit) {
        Progress.touch(prefs)
        UiPrefs.comfort = prefs.getBoolean("comfort", false)
    }
    var splash by remember { mutableStateOf(true) }
    // شاشة الترحيب أول مرة فقط (ولا تظهر لمن عنده تقدّم سابق)
    var onboarding by remember {
        mutableStateOf(!prefs.getBoolean("onboarded", false) && prefs.getInt("stars", 0) == 0)
    }
    val showDock = DOCK_ITEMS.any { it.to == screen }
    LaunchedEffect(screen) {
        when (val sc = screen) {
            is Screen.Surah -> prefs.edit().putInt("last_surah", sc.i).apply()
            is Screen.Memorize -> prefs.edit().putInt("last_surah", sc.i).apply()
            else -> { }
        }
    }
    val pulse = remember { Animatable(1f) }
    LaunchedEffect(stars) {
        pulse.animateTo(1.3f, tween(120))
        pulse.animateTo(1f, spring(dampingRatio = 0.35f))
    }
    var levelBanner by remember { mutableIntStateOf(0) }
    var lastLevel by remember { mutableIntStateOf(Progress.level(stars)) }
    LaunchedEffect(stars) {
        val l = Progress.level(stars)
        if (l > lastLevel) levelBanner = l
        lastLevel = l
    }
    // الإخفاء في تأثير مستقل: لا يُلغى إذا زادت النجوم مرة أخرى أثناء ظهور اللافتة
    LaunchedEffect(levelBanner) {
        if (levelBanner > 0) {
            Sfx.play("levelup")
            delay(2400)
            levelBanner = 0
        }
    }
    // وسام جديد: نقارن الأوسمة المكتسبة بما رأيناه سابقًا (أول تشغيل يحفظ فقط بدون احتفال)
    var badgeBanner by remember { mutableStateOf<Badge?>(null) }
    LaunchedEffect(stars, screen) {
        val all = Progress.badges(prefs, stars)
        val seen = prefs.getString("seen_badges", null)
        if (seen != null) {
            val old = seen.split("|").toSet()
            val fresh = all.firstOrNull { it.got && it.title !in old }
            if (fresh != null) {
                badgeBanner = fresh
                burst += 1
            }
        }
        prefs.edit().putString("seen_badges", all.filter { it.got }.joinToString("|") { it.title }).apply()
    }
    // الإخفاء في تأثير مستقل، وتنتظر اللافتة إن كانت لافتة المستوى ظاهرة
    LaunchedEffect(badgeBanner, levelBanner) {
        if (badgeBanner != null && levelBanner == 0) {
            Sfx.play("chest")
            delay(2800)
            badgeBanner = null
        }
    }
    val title = when (val s = screen) {
        is Screen.Home -> "ألف باء"
        is Screen.Letters -> "الحروف"
        is Screen.Trace -> if (Cfg.girl) "ارسمي الحرف" else "ارسم الحرف"
        is Screen.Numbers -> "الأرقام"
        is Screen.Words -> "عالم الكلمات"
        is Screen.WordCat -> WORDCATS[s.c].title
        is Screen.Games -> "الألعاب"
        is Screen.ColorGame -> "الألوان"
        is Screen.NumberGame -> "الأرقام"
        is Screen.LetterQuiz -> "الحروف"
        is Screen.WordQuiz -> "الكلمات"
        is Screen.Draw -> "الرسم الحر"
        is Screen.MathGame -> "الحساب"
        is Screen.WriteWord -> "اكتب الكلمة"
        is Screen.SurahQuiz -> "اختبار ${SURAHS[s.i].name}"
        is Screen.Settings -> "الإعدادات"
        is Screen.Achievements -> "إنجازاتي"
        is Screen.Review -> "مراجعة اليوم"
        is Screen.Habits -> "عاداتي"
        is Screen.Parent -> "لوحة الوالدين"
        is Screen.WordBuilder -> "ركّب الكلمة"
        is Screen.ReadPick -> "اقرأ واختر"
        is Screen.MemoryMatch -> "لعبة الذاكرة"
        is Screen.Harakat -> "درس الحركات"
        is Screen.Stickers -> "ملصقاتي"
        is Screen.TraceWord -> "تتبّع الكلمة"
        is Screen.TraceNum -> "تتبّع الرقم"
        is Screen.TraceHaraka -> "الحرف بحركته"
        is Screen.MissingLetter -> "الحرف الناقص"
        is Screen.DayGame -> "الأيام والفصول"
        is Screen.FeelGame -> "مشاعري"
        is Screen.FiqhGame -> "اختبار الفقه"
        is Screen.RiddleGame -> "ألغاز"
        is Screen.Dictation -> "الإملاء"
        is Screen.FinalQuiz -> "الاختبار الشامل"
        is Screen.Cards -> DECKS[s.deck].title
        is Screen.Card -> DECKS[s.deck].items[s.i].title
        is Screen.Quran -> "القرآن الكريم"
        is Screen.Surah -> surahLabel(SURAHS[s.i])
        is Screen.Memorize -> "حِفْظُ ${SURAHS[s.i].name}"
        is Screen.Journey -> "رحلتي"
        is Screen.Lesson -> "حرف ${LETTERS[s.i].ch}"
        is Screen.LetterReview -> "مراجعة الحروف"
        is Screen.Track -> Tracks.titles[s.k]
        is Screen.TrackLesson -> Tracks.titles[s.k]
    }
    Box(Modifier.fillMaxSize()) {
    if (isNightScreen(screen)) NightBackground() else AuroraBackground()
    // لا يتحرك التركيز إلى ما تحت الطبقات العلوية (البداية/الترحيب/القفل/اللافتات): هذا ما كان يُعطّل ريموت التلفاز
    val underBlocked = splash || onboarding || ScreenTime.locked || levelBanner > 0 || badgeBanner != null
    // التلفاز: عند كل شاشة جديدة يبدأ التركيز على أول زر، فيظهر الإطار الذهبي ويعمل الريموت مباشرة
    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current
    LaunchedEffect(screen, underBlocked) {
        if (UiPrefs.tv && !underBlocked) {
            delay(450)
            runCatching { focusManager.moveFocus(androidx.compose.ui.focus.FocusDirection.Next) }
        }
    }
    Column(Modifier.focusProperties { canFocus = !underBlocked }.align(Alignment.TopCenter).fillMaxHeight().widthIn(max = if (UiPrefs.tv) 3000.dp else 640.dp).fillMaxWidth().windowInsetsPadding(WindowInsets.safeDrawing).then(if (UiPrefs.tv) Modifier.padding(horizontal = 26.dp, vertical = 8.dp) else Modifier).padding(start = 14.dp, top = 14.dp, end = 14.dp, bottom = if (showDock) 90.dp else 14.dp)) {
        Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            if (screen != Screen.Home) {
                Box(
                    Modifier.size(48.dp).bounceClick { back() }
                        .semantics { role = Role.Button; contentDescription = "رجوع" }
                        .softShadow(8.dp, CircleShape, ambientColor = Teal.copy(alpha = 0.3f), spotColor = Teal.copy(alpha = 0.5f))
                        .clip(CircleShape).background(Brush.linearGradient(listOf(Teal, Color(0xFFB85E97)))),
                    contentAlignment = Alignment.Center
                ) {
                    Text("➜", color = Color.White, fontSize = 24.sp)
                }
            } else Spacer(Modifier.size(48.dp))
            Text(title, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = if (isNightScreen(screen)) Gold else Teal)
            Text(
                "⭐ $stars",
                Modifier.scale(pulse.value).softShadow(8.dp, RoundedCornerShape(20.dp), ambientColor = Gold.copy(alpha = 0.4f), spotColor = Gold.copy(alpha = 0.7f))
                    .clip(RoundedCornerShape(20.dp)).background(Brush.horizontalGradient(listOf(Gold, Color(0xFFFFD36E))))
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Plum
            )
        }
        AnimatedContent(
            targetState = screen,
            modifier = Modifier.weight(1f),
            transitionSpec = { (fadeIn(tween(260)) + scaleIn(initialScale = 0.96f, animationSpec = tween(260))) togetherWith fadeOut(tween(140)) },
            label = "nav"
        ) { s ->
        when (s) {
            is Screen.Home -> HomeScreen(say, prefs, stars) { screen = it }
            is Screen.Letters -> LettersScreen { screen = Screen.Trace(it) }
            is Screen.Trace -> TraceScreen(s.i, say, win) { screen = Screen.Trace(it) }
            is Screen.Numbers -> NumbersScreen(say)
            is Screen.Words -> WordsScreen { screen = Screen.WordCat(it) }
            is Screen.WordCat -> WordViewerScreen(s.c, say, win)
            is Screen.Games -> GamesScreen { screen = it }
            is Screen.ColorGame -> ColorGameScreen(say, win)
            is Screen.NumberGame -> NumberGameScreen(say, win)
            is Screen.LetterQuiz -> LetterQuizScreen(say, win)
            is Screen.WordQuiz -> WordQuizScreen(say, win)
            is Screen.Draw -> DrawScreen()
            is Screen.MathGame -> MathGameScreen(say, win)
            is Screen.WriteWord -> TraceWordScreen(say, win)
            is Screen.SurahQuiz -> SurahQuizScreen(s.i, say, win, prefs)
            is Screen.Settings -> SettingsScreen(say, prefs) { screen = Screen.Parent }
            is Screen.Achievements -> AchievementsScreen(prefs, stars)
            is Screen.Review -> ReviewScreen(prefs) { screen = Screen.SurahQuiz(it) }
            is Screen.Habits -> HabitsScreen(prefs, win)
            is Screen.Parent -> ParentScreen(prefs, stars)
            is Screen.WordBuilder -> WordBuilderScreen(say, win)
            is Screen.ReadPick -> ReadPickScreen(say, win)
            is Screen.MemoryMatch -> MemoryMatchScreen(say, win)
            is Screen.Harakat -> HarakatScreen(say, win)
            is Screen.Stickers -> StickersScreen(prefs)
            is Screen.TraceWord -> TraceWordScreen(say, win)
            is Screen.TraceNum -> TraceNumberScreen(say, win)
            is Screen.TraceHaraka -> TraceHarakaScreen(say, win)
            is Screen.MissingLetter -> MissingLetterScreen(say, win)
            is Screen.DayGame -> DayGameScreen(say, win)
            is Screen.FeelGame -> FeelGameScreen(say, win)
            is Screen.FiqhGame -> FiqhGameScreen(say, win)
            is Screen.RiddleGame -> RiddleGameScreen(say, win)
            is Screen.Dictation -> DictationScreen(say, win)
            is Screen.FinalQuiz -> FinalQuizScreen(prefs, say, win)
            is Screen.Cards -> CardsScreen(s.deck) { screen = Screen.Card(s.deck, it) }
            is Screen.Card -> if (storiesOfDeck(s.deck) != null) {
                StoryScreen(storiesOfDeck(s.deck)!!, s.i, say, win) { screen = Screen.Card(s.deck, it) }
            } else {
                CardScreen(s.deck, s.i, say, win, { screen = Screen.Card(s.deck, it) }) { screen = Screen.Cards(s.deck) }
            }
            is Screen.Journey -> JourneyScreen(prefs, say, { screen = Screen.Lesson(it) }, { screen = Screen.Track(it) }) { screen = Screen.LetterReview }
            is Screen.Lesson -> LessonScreen(s.i, prefs, say, win, { screen = Screen.Journey }) { screen = Screen.Lesson(it) }
            is Screen.LetterReview -> LetterReviewScreen(prefs, say, win) { screen = Screen.Journey }
            is Screen.Track -> TrackScreen(s.k, prefs, say) { screen = Screen.TrackLesson(s.k, it) }
            is Screen.TrackLesson -> TrackLessonScreen(s.k, s.i, prefs, say, win, { screen = Screen.Track(s.k) }) { screen = Screen.TrackLesson(s.k, it) }
            is Screen.Quran -> QuranScreen(prefs) { screen = Screen.Surah(it) }
            is Screen.Surah -> SurahScreen(s.i, say, prefs, { screen = Screen.Memorize(s.i) }) { screen = Screen.SurahQuiz(s.i) }
            is Screen.Memorize -> MemorizeScreen(s.i, say, prefs, win)
        }
        }
    }
    if (showDock) BottomDock(screen, { screen = it }, Modifier.focusProperties { canFocus = !underBlocked }.align(Alignment.BottomCenter).windowInsetsPadding(WindowInsets.safeDrawing).padding(bottom = 8.dp))
    Confetti(burst)
    StarPop(pop)
    if (levelBanner > 0) LevelUpBanner(levelBanner, Progress.levelTitle(stars)) { levelBanner = 0 }
    if (levelBanner == 0) badgeBanner?.let { b -> BadgeBanner(b.emoji, b.title) { badgeBanner = null } }
    if (UiPrefs.comfort) Box(Modifier.fillMaxSize().background(Color(0x33FF9800)))
    if (ScreenTime.locked) LockOverlay(prefs)
    if (onboarding) {
        // الخلفية الليلية تملأ الشاشة كلها، والمحتوى داخل الحواف الآمنة
        Box(Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { } }) {
            NightBackground()
            Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
                WelcomeScreen(prefs, say) { goJourney ->
                    prefs.edit().putBoolean("onboarded", true).apply()
                    onboarding = false
                    if (goJourney) screen = Screen.Journey
                }
            }
        }
    }
    if (splash) SplashOverlay { splash = false }
    }
}

private var greeted = false

class HomeTile(val emoji: String, val label: String, val color: Color, val to: Screen)

class HomeSection(val title: String, val tiles: List<HomeTile>)

@Composable
fun HomeScreen(say: (String) -> Unit, prefs: SharedPreferences, stars: Int, go: (Screen) -> Unit) {
    val sections = listOf(
        HomeSection("📖 القُرْآنُ وَدِينِي", listOf(
            HomeTile("📖", "القُرْآنُ الكَرِيم", Teal, Screen.Quran),
            HomeTile("🤲", "الأَدْعِيَة", Color(0xFF2E7D6B), Screen.Cards(1)),
            HomeTile("📚", "قَصَصُ الأَنْبِيَاء", Color(0xFF7B5EA7), Screen.Cards(3)),
            HomeTile("🌟", "أَسْمَاءُ اللَّه", DarkGold, Screen.Cards(2)),
            HomeTile("🕌", "دِينِي الجَمِيل", Plum, Screen.Cards(0)),
            HomeTile("🚿", "الوُضُوء", Color(0xFF2E86AB), Screen.Cards(4)),
            HomeTile("🕋", "الصَّلَاة", Color(0xFF3B6E5F), Screen.Cards(5)),
            HomeTile("📿", "الأَذْكَار", Color(0xFF1F7A8C), Screen.Cards(6)),
            HomeTile("🌸", "أَخْلَاقِي", Rose, Screen.Cards(7)),
            HomeTile("⭐", "قِصَصُ الصَّحَابَة", Color(0xFFB86B00), Screen.Cards(8)),
            HomeTile("🌙", "السِّيرَةُ النَّبَوِيَّة", Color(0xFF16627A), Screen.Cards(9)),
            HomeTile("🛌", "قِصَصُ النَّوْم", Color(0xFF3F3D8F), Screen.Cards(13))
        )),
        HomeSection("⚖️ فِقْهِي (المَذْهَبُ المَالِكِيّ)", listOf(
            HomeTile("🧓", "أُصُولُ مَذْهَبِي", Color(0xFF7A4B2A), Screen.Cards(14)),
            HomeTile("💧", "فِقْهُ الطَّهَارَة", Color(0xFF2D9CDB), Screen.Cards(15)),
            HomeTile("🕌", "فِقْهُ الصَّلَاة", Color(0xFF16627A), Screen.Cards(16)),
            HomeTile("🌙", "الصِّيَامُ وَالزَّكَاةُ وَالحَجّ", Color(0xFF8E44AD), Screen.Cards(17)),
            HomeTile("🌸", "آدَابٌ وَأَحْكَام", Color(0xFFD35400), Screen.Cards(18)),
            HomeTile("🚿", "فِقْهُ الغُسْل", Color(0xFF1ABC9C), Screen.Cards(19)),
            HomeTile("🕊️", "أَحْكَامُ الجَنَائِز", Color(0xFF5D6D7E), Screen.Cards(20)),
            HomeTile("🎉", "أَحْكَامُ العِيدَيْن", Color(0xFFE67E22), Screen.Cards(21)),
            HomeTile("🛒", "المُعَامَلَات", Color(0xFF27AE60), Screen.Cards(22)),
            HomeTile("🧠", "اِخْتِبَارُ الفِقْه", Color(0xFF9B59B6), Screen.FiqhGame)
        )),
        HomeSection("🔤 أَتَعَلَّم", listOf(
            HomeTile("🔤", "الحُرُوف", Rose, Screen.Letters),
            HomeTile("🔢", "الأَرْقَام", Orange, Screen.Numbers),
            HomeTile("🐰", "عَالَمُ الكَلِمَات", Green, Screen.Words),
            HomeTile("🔡", "الحَرَكَات", Color(0xFF6C5CE7), Screen.Harakat),
            HomeTile("✏️", "الرَّسْم", Brown, Screen.Draw),
            HomeTile("📅", "الأَيَّامُ وَالفُصُول", Color(0xFF2D9CDB), Screen.Cards(10)),
            HomeTile("🗓️", "الشُّهُور", Color(0xFF9B51E0), Screen.Cards(11)),
            HomeTile("😊", "مَشَاعِرِي", Color(0xFFE67E22), Screen.Cards(12))
        )),
        HomeSection("🎮 أَلْعَبُ وَأَتَحَدَّى", listOf(
            HomeTile("🎮", "الأَلْعَاب", Blue, Screen.Games),
            HomeTile("🏁", "الاِخْتِبَارُ الشَّامِل", Color(0xFF8E44AD), Screen.FinalQuiz),
            HomeTile("🔁", "مُرَاجَعَةُ اليَوْم", Color(0xFF2F80ED), Screen.Review),
            HomeTile("✅", "عَادَاتِي", Green, Screen.Habits),
            HomeTile("🎁", "المُلْصَقَات", Color(0xFFD35400), Screen.Stickers)
        ))
    )
    val age = Age.value
    val little = Age.isLittle()
    val cc = UiPrefs.cols(if (little) 2 else 3)
    val littleSection = HomeSection("🧸 صَغِيرَتِي", listOf(
        HomeTile("🔤", "الحُرُوف", Rose, Screen.Letters),
        HomeTile("🔢", "الأَرْقَام", Orange, Screen.Numbers),
        HomeTile("🐰", "عَالَمُ الكَلِمَات", Green, Screen.Words),
        HomeTile("🤲", "الأَدْعِيَة", Color(0xFF2E7D6B), Screen.Cards(1)),
        HomeTile("📖", "القُرْآنُ الكَرِيم", Teal, Screen.Quran),
        HomeTile("✏️", "الرَّسْم", Brown, Screen.Draw),
        HomeTile("😊", "مَشَاعِرِي", Color(0xFFE67E22), Screen.Cards(12)),
        HomeTile("🎮", "الأَلْعَاب", Blue, Screen.Games),
        HomeTile("🛌", "قِصَصُ النَّوْم", Color(0xFF3F3D8F), Screen.Cards(13)),
        HomeTile("🎁", "المُلْصَقَات", Color(0xFFD35400), Screen.Stickers)
    ))
    // المحتوى يكبر مع عمر الطفل: 5 فأقل بسيط، 6 يضيف التعلّم والدين، 7 يضيف القصص، 8 فأكثر كل شيء
    val shown = when {
        little -> listOf(littleSection)
        age == 6 -> listOf(
            HomeSection(sections[0].title, sections[0].tiles.filterIndexed { i, _ -> i != 9 && i != 10 }),
            sections[2], sections[3]
        )
        age == 7 -> listOf(sections[0], sections[2], sections[3])
        else -> sections
    }
    LaunchedEffect(Unit) {
        if (!greeted) { greeted = true; say("السَّلَامُ عَلَيْكُمْ. بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ") }
    }
    val last = prefs.getInt("last_surah", -1)
    val hadith = remember { HADITHS[java.util.Calendar.getInstance().get(java.util.Calendar.DAY_OF_YEAR) % HADITHS.size] }
    MLazyGrid(
        GridCells.Fixed(cc), Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 12.dp)
    ) {
        item(span = { GridItemSpan(cc) }) {
            Box(
                Modifier.fillMaxWidth()
                    .softShadow(10.dp, RoundedCornerShape(22.dp), ambientColor = Teal.copy(alpha = 0.30f), spotColor = Teal.copy(alpha = 0.45f))
                    .clip(RoundedCornerShape(22.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFF2E2A66), Color(0xFF433488), Color(0xFF5B46B0)))).border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(22.dp))
            ) {
                IslamicPattern(Modifier.matchParentSize())
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Mascot(Progress.avatar(prefs)) { say(praise()) }
                        Column {
                            Text("السَّلَامُ عَلَيْكُم", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            val hctx = LocalContext.current
                            Text(if (Profiles.names(hctx).size > 1) Profiles.activeName(hctx) else "بِسْمِ اللَّهِ نَبْدَأ", fontSize = 14.sp, color = Color(0xFFFFE9B0))
                        }
                    }
                    Pill(if (Cfg.girl) "👧 بِنْت" else "👦 وَلَد", Plum) { setGender(!Cfg.girl) }
                }
            }
        }
        item(span = { GridItemSpan(cc) }) { HomeStatus(prefs, stars) }
        item(span = { GridItemSpan(cc) }) {
            val jd = Journey.done(prefs)
            Row(
                Modifier.fillMaxWidth().bounceClick { go(Screen.Journey) }
                    .clip(RoundedCornerShape(20.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFF6E57C8), Color(0xFF9B82E0))))
                    .padding(horizontal = 14.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Bouncy("🗺️", 32)
                Column(Modifier.weight(1f)) {
                    Text("رحلتي", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    Text(
                        if (jd >= LETTERS.size) "أتممت كل الحروف 🏆" else "الحرف التالي: ${LETTERS[jd].ch}  (${jd}/${LETTERS.size})",
                        fontSize = 15.sp, color = Color(0xFFEDE6FA)
                    )
                }
                Text("➜", fontSize = 24.sp, color = Color.White)
            }
        }
        if (last in SURAHS.indices) {
            item(span = { GridItemSpan(cc) }) { ContinueCard(prefs, last) { go(Screen.Memorize(last)) } }
        }
        if (!little) item(span = { GridItemSpan(cc) }) { DailySurprise(say) }
        item(span = { GridItemSpan(cc) }) {
            Row(
                Modifier.fillMaxWidth().glass(20.dp, Color(0xFFFFF0CC))
                    .focusClick { say("قَالَ رَسُولُ اللَّهِ ﷺ: $hadith") }.padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Bouncy("🌟", 30)
                Column {
                    Text("حَدِيثُ اليَوْم ﷺ", fontSize = 15.sp, color = DarkGold, fontWeight = FontWeight.Bold)
                    Text(hadith, fontSize = 17.sp, color = Plum, fontWeight = FontWeight.Bold)
                }
            }
        }
        var n = 0
        for (sec in shown) {
            item(span = { GridItemSpan(cc) }) { SectionTitle(sec.title) }
            sec.tiles.forEach { t ->
                val idx = n
                n += 1
                item(span = { GridItemSpan(1) }) {
                    Tile(
                        t.emoji, t.label, t.color,
                        Modifier.aspectRatio(1f).appear(idx),
                        chip = if (little) 68.dp else 46.dp, emojiSize = if (little) 40.sp else 26.sp, labelSize = if (little) 19.sp else 15.sp, radius = 20.dp
                    ) { say(t.label); go(t.to) }
                }
            }
        }
    }
}
