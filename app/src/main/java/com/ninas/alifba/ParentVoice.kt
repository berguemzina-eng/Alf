package com.ninas.alifba

import android.content.Context
import android.content.Intent
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.core.content.FileProvider
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

// تسجيل جمل التطبيق بصوت الأم أو الأب: صوت إنسان حقيقي يحل محل الصوت الآلي
object ParentRecorder {
    private var rec: MediaRecorder? = null
    private var player: MediaPlayer? = null
    private var tmp: File? = null
    private var target: File? = null

    @Suppress("DEPRECATION")
    private fun newRecorder(c: Context): MediaRecorder =
        if (Build.VERSION.SDK_INT >= 31) MediaRecorder(c) else MediaRecorder()

    fun start(c: Context, seg: String): Boolean {
        val out = VoiceBank.recFile(seg) ?: return false
        stopAll()
        val t = File(out.parentFile, "rec_tmp.m4a")
        return try {
            t.delete()
            val r = newRecorder(c)
            r.setAudioSource(MediaRecorder.AudioSource.MIC)
            r.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            r.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            r.setAudioChannels(1)
            r.setAudioSamplingRate(44100)
            // 64kbps أحادي: واضح للكلام وصغير الحجم (ليسهل رفعه إلى GitHub)
            r.setAudioEncodingBitRate(64000)
            r.setOutputFile(t.absolutePath)
            r.prepare()
            r.start()
            rec = r
            tmp = t
            target = out
            true
        } catch (e: Exception) {
            try { rec?.release() } catch (x: Exception) { }
            rec = null
            false
        }
    }

    // يوقف التسجيل ويحفظه مكان التسجيل القديم (إن نجح فقط). يعيد ملف التسجيل أو null
    fun stop(): File? {
        val r = rec ?: return null
        var ok = true
        try { r.stop() } catch (e: Exception) { ok = false }
        try { r.release() } catch (e: Exception) { }
        rec = null
        val t = tmp
        val out = target
        tmp = null
        target = null
        if (!ok || t == null || out == null || !t.exists() || t.length() < 1500) {
            t?.delete()
            return null
        }
        out.delete()
        if (!t.renameTo(out)) return null
        VoiceBank.reloadRecorded()
        return out
    }

    val recording: Boolean get() = rec != null

    fun play(f: File, onDone: () -> Unit = { }) {
        stopPlaying()
        try {
            val p = MediaPlayer()
            p.setDataSource(f.absolutePath)
            p.setOnCompletionListener { onDone() }
            p.setOnErrorListener { _, _, _ -> onDone(); true }
            p.setOnPreparedListener { it.start() }
            p.prepareAsync()
            player = p
        } catch (e: Exception) {
            onDone()
        }
    }

    fun delete(seg: String) {
        stopAll()
        VoiceBank.recFile(seg)?.delete()
        VoiceBank.reloadRecorded()
    }

    private fun stopPlaying() {
        try { player?.stop() } catch (e: Exception) { }
        try { player?.release() } catch (e: Exception) { }
        player = null
    }

    fun stopAll() {
        if (rec != null) {
            try { rec?.stop() } catch (e: Exception) { }
            try { rec?.release() } catch (e: Exception) { }
            rec = null
            tmp?.delete()
            tmp = null
            target = null
        }
        stopPlaying()
    }

    // كل التسجيلات في ملف zip واحد (للنقل إلى هاتف آخر أو لوضعها في GitHub داخل assets/voice/rec)
    fun exportZip(c: Context): File? {
        val dir = VoiceBank.recDir ?: return null
        val files = dir.listFiles()?.filter { it.name.endsWith(".m4a") && it.name != "rec_tmp.m4a" } ?: return null
        if (files.isEmpty()) return null
        val outDir = File(c.cacheDir, "share")
        outDir.mkdirs()
        val zip = File(outDir, "sawti.zip")
        ZipOutputStream(zip.outputStream()).use { z ->
            for (f in files) {
                z.putNextEntry(ZipEntry(f.name))
                f.inputStream().use { it.copyTo(z) }
                z.closeEntry()
            }
        }
        return zip
    }

    // استيراد ملف zip من تصدير سابق. يعيد عدد الجمل المستوردة
    fun importZip(c: Context, uri: Uri): Int {
        val dir = VoiceBank.recDir ?: return 0
        val ok = Regex("^[0-9a-f]{40}\\.m4a$")
        var n = 0
        try {
            c.contentResolver.openInputStream(uri)?.use { input ->
                ZipInputStream(input).use { z ->
                    var e = z.nextEntry
                    while (e != null) {
                        val name = e.name.substringAfterLast('/')
                        if (!e.isDirectory && ok.matches(name)) {
                            File(dir, name).outputStream().use { z.copyTo(it) }
                            n++
                        }
                        z.closeEntry()
                        e = z.nextEntry
                    }
                }
            }
        } catch (e: Exception) { }
        VoiceBank.reloadRecorded()
        return n
    }
}

private class Phrase(val group: String, val text: String)

private fun loadPhrases(c: Context): List<Phrase> = try {
    c.assets.open("phrases.txt").bufferedReader(Charsets.UTF_8).readLines().mapNotNull { line ->
        val i = line.indexOf('\t')
        if (i <= 0) null else Phrase(line.substring(0, i), line.substring(i + 1).trim())
    }.filter { it.text.isNotEmpty() }
} catch (e: Exception) {
    emptyList()
}

@Composable
fun ParentVoiceScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val all = remember { loadPhrases(ctx) }
    val groups = remember { all.map { it.group }.distinct() }
    var group by remember { mutableStateOf<String?>(null) }
    var onlyNew by remember { mutableStateOf(true) }
    var idx by remember { mutableIntStateOf(0) }
    var recording by remember { mutableStateOf(false) }
    val count = VoiceBank.recCount

    val list = remember(group, onlyNew, count) {
        all.filter { (group == null || it.group == group) && (!onlyNew || !VoiceBank.isRecorded(it.text)) }
    }
    val i = if (list.isEmpty()) 0 else idx.coerceIn(0, list.size - 1)
    val cur = list.getOrNull(i)

    DisposableEffect(Unit) {
        Audio.stop()
        onDispose { ParentRecorder.stopAll() }
    }

    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val n = ParentRecorder.importZip(ctx, uri)
            Toast.makeText(ctx, if (n > 0) "تم استيراد $n تسجيل ✅" else "لم أجد تسجيلات في الملف", Toast.LENGTH_LONG).show()
        }
    }

    var stopping by remember { mutableStateOf(false) }
    fun stopRec() {
        if (stopping) return
        stopping = true
        scope.launch {
            // نترك ثلث ثانية حتى لا تُقطع آخر كلمة
            delay(350)
            val f = ParentRecorder.stop()
            recording = false
            stopping = false
            if (f != null) {
                ParentRecorder.play(f)
            } else {
                Toast.makeText(ctx, "التسجيل قصير جدا، أعد المحاولة", Toast.LENGTH_SHORT).show()
            }
        }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(Modifier.fillMaxWidth()) {
            Pill("→ رجوع", Slate) { ParentRecorder.stopAll(); onBack() }
        }
        SettingCard("🎙️ صوتك في التطبيق") {
            Text(
                "سجّل جمل التطبيق بصوتك (الأم أو الأب) فيسمعها الطفل بصوت إنسان حقيقي بدل الصوت الآلي. " +
                    "ما لم تسجّله يبقى بالصوت الآلي، فابدأ بالأهم.",
                fontSize = 15.sp, color = Color.Gray
            )
            Text("✅ سجّل ${count} من ${all.size}", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Teal)
            val frac = if (all.isEmpty()) 0f else (count.toFloat() / all.size).coerceIn(0f, 1f)
            Box(Modifier.fillMaxWidth().height(12.dp).clip(RoundedCornerShape(6.dp)).background(Color(0x22000000))) {
                Box(Modifier.fillMaxWidth(frac).fillMaxHeight().clip(RoundedCornerShape(6.dp)).background(Green))
            }
            Text("نصائح: مكان هادئ، الهاتف قريب من فمك، تكلّم ببطء ووضوح وبفرح كأنك تكلّم طفلك.", fontSize = 14.sp, color = Color.Gray)
        }

        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Choice("الكل", group == null) { group = null; idx = 0 }
            for (g in groups) {
                Choice(g, group == g) { group = g; idx = 0 }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Choice("غير المسجّل فقط", onlyNew) { onlyNew = true; idx = 0 }
            Choice("الكل لمراجعته", !onlyNew) { onlyNew = false; idx = 0 }
        }

        Column(
            Modifier.fillMaxWidth().glass(24.dp).padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (cur == null) {
                Text(if (all.isEmpty()) "قائمة الجمل غير موجودة" else "🎉 سجّلت كل جمل هذا القسم!", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Teal, textAlign = TextAlign.Center)
            } else {
                Text("${i + 1} / ${list.size}  ·  ${cur.group}", fontSize = 14.sp, color = Color.Gray)
                Text(cur.text, fontSize = 30.sp, lineHeight = 46.sp, fontWeight = FontWeight.Bold, color = Plum, textAlign = TextAlign.Center)
                Text(if (VoiceBank.isRecorded(cur.text)) "✅ مسجّلة بصوتك" else "⚪ لم تسجل بعد", fontSize = 15.sp, color = Color.Gray)

                // زر التسجيل الكبير
                Box(
                    Modifier.size(96.dp).clip(CircleShape)
                        .background(if (recording) Color(0xFFD64545) else Rose)
                        .bounceClick {
                            if (recording) {
                                stopRec()
                            } else {
                                MyVoice.askMic { ok ->
                                    if (!ok) {
                                        Toast.makeText(ctx, "اسمح للتطبيق باستعمال الميكروفون", Toast.LENGTH_LONG).show()
                                    } else {
                                        Audio.stop()
                                        recording = ParentRecorder.start(ctx, cur.text)
                                        if (!recording) Toast.makeText(ctx, "تعذّر بدء التسجيل", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(if (recording) "⏹" else "🎙️", fontSize = 40.sp)
                }
                Text(if (recording) "🔴 جارٍ التسجيل… اضغط للإيقاف" else "اضغط وابدأ الكلام", fontSize = 15.sp, color = if (recording) Color(0xFFD64545) else Color.Gray)

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Pill("⏮ السابق", Slate) {
                        if (!recording && i > 0) idx = i - 1
                    }
                    if (VoiceBank.isRecorded(cur.text)) {
                        Pill("▶ اسمع", Blue) {
                            VoiceBank.recFile(cur.text)?.let { ParentRecorder.play(it) }
                        }
                        Pill("🗑", Slate) {
                            if (!recording) ParentRecorder.delete(cur.text)
                        }
                    }
                    Pill("التالي ⏭", Teal) {
                        if (!recording && i < list.size - 1) idx = i + 1
                    }
                }
            }
        }

        SettingCard("📦 نقل التسجيلات") {
            Text(
                "لتكون تسجيلاتك داخل التطبيق في كل الهواتف: اضغط تصدير، ثم ارفع ملف sawti.zip كما هو " +
                    "إلى مجلد voice_rec في GitHub وأعد البناء. ويفيد التصدير أيضًا كنسخة احتياطية.",
                fontSize = 14.sp, color = Color.Gray
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Pill("📤 تصدير", Blue) {
                    val z = ParentRecorder.exportZip(ctx)
                    if (z == null) {
                        Toast.makeText(ctx, "لا توجد تسجيلات بعد", Toast.LENGTH_SHORT).show()
                    } else {
                        val uri = FileProvider.getUriForFile(ctx, ctx.packageName + ".fileprovider", z)
                        val send = Intent(Intent.ACTION_SEND)
                        send.type = "application/zip"
                        send.putExtra(Intent.EXTRA_STREAM, uri)
                        send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        ctx.startActivity(Intent.createChooser(send, "تسجيلات صوتي"))
                    }
                }
                Pill("📥 استيراد", Orange) {
                    importer.launch(arrayOf("application/zip", "application/octet-stream", "*/*"))
                }
            }
        }
    }
}
