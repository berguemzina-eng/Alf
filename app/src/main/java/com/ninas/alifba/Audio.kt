package com.ninas.alifba

import android.content.Context
import android.media.MediaPlayer
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.Locale

class Clip(val surahNo: Int, val ayahNo: Int, val text: String)

// جسر بين الواجهة (Compose) والنشاط الذي يملك الصوت
object Audio {
    var playAyah: (Int, Int, String) -> Unit = { _, _, _ -> }
    var playSurah: (Int) -> Unit = { }
    var downloadSurah: (Int, (Boolean) -> Unit) -> Unit = { _, _ -> }
    var stop: () -> Unit = { }
    var voiceNames: () -> List<String> = { emptyList() }
    var chooseVoice: (Int) -> Unit = { }
    var applyTts: () -> Unit = { }
    var save: () -> Unit = { }
    var ding: () -> Unit = { }
    var curSurah = 0
    var curAyah = 0
    fun playCurrent(text: String) = playAyah(curSurah, curAyah, text)
}

// صوت بشري عصبي (اختياري) عبر Azure Speech: يحتاج مفتاحًا مجانيًا، ويُخزَّن كل مقطع بعد أول مرة
object Cloud {
    fun enabled(): Boolean = Cfg.cloudKey.isNotBlank()

    fun voiceName(): String = when {
        Cfg.cloudAccent == "MA" && Cfg.girl -> "ar-MA-MounaNeural"
        Cfg.cloudAccent == "MA" -> "ar-MA-JamalNeural"
        Cfg.girl -> "ar-SA-ZariyahNeural"
        else -> "ar-SA-HamedNeural"
    }

    private fun ratePct(): Int = ((Cfg.rate - 0.9f) * 100).toInt()

    fun cacheFile(ctx: Context, text: String): File {
        val raw = voiceName() + "|" + ratePct() + "|" + text
        val h = MessageDigest.getInstance("SHA-1").digest(raw.toByteArray(Charsets.UTF_8)).joinToString("") { b -> "%02x".format(b) }
        return File(File(ctx.filesDir, "tts"), "$h.mp3")
    }

    private fun esc(t: String): String =
        t.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;").replace("'", "&apos;")

    // يُستدعى من خيط خلفي
    fun fetch(text: String, out: File): Boolean {
        try {
            out.parentFile?.mkdirs()
            val loc = if (Cfg.cloudAccent == "MA") "ar-MA" else "ar-SA"
            val pct = ratePct()
            val rate = (if (pct >= 0) "+" else "") + pct + "%"
            val ssml = "<speak version='1.0' xmlns='http://www.w3.org/2001/10/synthesis' xml:lang='" + loc + "'>" +
                "<voice name='" + voiceName() + "'><prosody rate='" + rate + "'>" + esc(text) + "</prosody></voice></speak>"
            val conn = URL("https://" + Cfg.cloudRegion.trim() + ".tts.speech.microsoft.com/cognitiveservices/v1").openConnection() as HttpURLConnection
            conn.requestMethod = "POST"
            conn.doOutput = true
            conn.connectTimeout = 10000
            conn.readTimeout = 20000
            conn.setRequestProperty("Ocp-Apim-Subscription-Key", Cfg.cloudKey.trim())
            conn.setRequestProperty("Content-Type", "application/ssml+xml")
            conn.setRequestProperty("X-Microsoft-OutputFormat", "audio-24khz-48kbitrate-mono-mp3")
            conn.setRequestProperty("User-Agent", "AlifBa")
            conn.outputStream.use { o -> o.write(ssml.toByteArray(Charsets.UTF_8)) }
            if (conn.responseCode != 200) {
                conn.disconnect()
                return false
            }
            val tmp = File(out.parentFile, out.name + ".part")
            conn.inputStream.use { input -> tmp.outputStream().use { o -> input.copyTo(o) } }
            conn.disconnect()
            return tmp.renameTo(out) && out.length() > 500
        } catch (e: Exception) {
            return false
        }
    }
}

// مشغّل التلاوة: يحمّل كل آية مرة واحدة من الإنترنت ثم يحفظها في الهاتف، وإن فشل يعود للصوت المولَّد
class AyahPlayer(private val ctx: Context, private val fallback: (String) -> Unit) {
    private val handler = Handler(Looper.getMainLooper())
    private var player: MediaPlayer? = null
    private var token = 0

    // نطق بصوت بشري عصبي إن وُجد مفتاح، وإلا يعود المستدعي لصوت الهاتف
    fun speakCloud(text: String) {
        stop()
        val my = token
        val f = Cloud.cacheFile(ctx, text)
        if (f.exists() && f.length() > 500) {
            start(f, my) { }
            return
        }
        Thread {
            val ok = Cloud.fetch(text, f)
            handler.post {
                if (my == token) {
                    if (ok) {
                        start(f, my) { }
                    } else {
                        Toast.makeText(ctx, "تعذّر الصوت البشري: تحقق من المفتاح والمنطقة والإنترنت", Toast.LENGTH_LONG).show()
                        fallback(text)
                    }
                }
            }
        }.start()
    }

    private fun nameOf(c: Clip): String = String.format(Locale.US, "%03d%03d.mp3", c.surahNo, c.ayahNo)
    private fun dirOf(reciter: String): File = File(ctx.filesDir, "rec/$reciter")

    fun stop() {
        token++
        release()
    }

    private fun release() {
        try { player?.stop() } catch (e: Exception) { }
        try { player?.release() } catch (e: Exception) { }
        player = null
    }

    fun play(clips: List<Clip>, reciter: String) {
        stop()
        step(clips, 0, reciter, token)
    }

    private fun step(clips: List<Clip>, i: Int, reciter: String, my: Int) {
        if (i >= clips.size || my != token) return
        fileFor(clips[i], reciter) { f ->
            if (my == token) {
                if (f == null) {
                    fallback(clips.drop(i).joinToString("... ") { it.text })
                } else {
                    start(f, my) { step(clips, i + 1, reciter, my) }
                }
            }
        }
    }

    private fun start(f: File, my: Int, done: () -> Unit) {
        release()
        try {
            val p = MediaPlayer()
            p.setDataSource(f.absolutePath)
            p.setOnCompletionListener { if (my == token) done() }
            p.setOnErrorListener { _, _, _ ->
                if (my == token) done()
                true
            }
            p.setOnPreparedListener { it.start() }
            p.prepareAsync()
            player = p
        } catch (e: Exception) {
            done()
        }
    }

    private fun fileFor(c: Clip, reciter: String, cb: (File?) -> Unit) {
        val f = File(dirOf(reciter), nameOf(c))
        if (f.exists() && f.length() > 1000) {
            cb(f)
            return
        }
        Thread {
            val ok = download(c, reciter)
            handler.post { cb(if (ok) f else null) }
        }.start()
    }

    // يُستدعى من خيط خلفي
    fun download(c: Clip, reciter: String): Boolean {
        try {
            val d = dirOf(reciter)
            d.mkdirs()
            val f = File(d, nameOf(c))
            if (f.exists() && f.length() > 1000) return true
            val conn = URL("https://everyayah.com/data/$reciter/${nameOf(c)}").openConnection() as HttpURLConnection
            conn.connectTimeout = 8000
            conn.readTimeout = 10000
            if (conn.responseCode != 200) {
                conn.disconnect()
                return false
            }
            val tmp = File(d, nameOf(c) + ".part")
            conn.inputStream.use { input -> tmp.outputStream().use { out -> input.copyTo(out) } }
            conn.disconnect()
            return tmp.renameTo(f) && f.length() > 1000
        } catch (e: Exception) {
            return false
        }
    }
}
