package com.ninas.alifba

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool

// مؤثرات صوتية لطيفة للأطفال (ملفات assets/sfx مولّدة بـ tools/make_sfx.py)
object Sfx {
    private var pool: SoundPool? = null
    private val ids = HashMap<String, Int>()
    var on = true

    fun init(ctx: Context) {
        if (pool != null) return
        try {
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val p = SoundPool.Builder().setMaxStreams(3).setAudioAttributes(attrs).build()
            for (n in listOf("success", "wrong", "levelup", "pop", "chest")) {
                try {
                    ctx.assets.openFd("sfx/$n.wav").use { fd -> ids[n] = p.load(fd, 1) }
                } catch (e: Exception) { }
            }
            pool = p
        } catch (e: Exception) { }
    }

    fun play(name: String, volume: Float = 0.8f) {
        if (!on) return
        val id = ids[name] ?: return
        try { pool?.play(id, volume, volume, 1, 0, 1f) } catch (e: Exception) { }
    }

    fun release() {
        try { pool?.release() } catch (e: Exception) { }
        pool = null
        ids.clear()
    }
}
