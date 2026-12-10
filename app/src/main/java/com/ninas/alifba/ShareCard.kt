package com.ninas.alifba

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream

// يرسم بطاقة إنجاز جميلة كصورة ويشاركها (واتساب، صور...)
object ShareCard {
    fun share(ctx: Context, name: String, level: Int, title: String, stars: Int, streak: Int, memorized: Int) {
        val w = 1080
        val h = 1350
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val bg = Paint(Paint.ANTI_ALIAS_FLAG)
        bg.shader = LinearGradient(0f, 0f, w.toFloat(), h.toFloat(), 0xFF0B4A52.toInt(), 0xFF2B8C8F.toInt(), Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bg)

        // نقش هندسي خفيف
        val line = Paint(Paint.ANTI_ALIAS_FLAG)
        line.style = Paint.Style.STROKE
        line.strokeWidth = 3f
        line.color = 0x1AFFFFFF
        var y = 0f
        var row = 0
        while (y < h + 120) {
            var x = if (row % 2 == 0) 0f else 70f
            while (x < w + 120) {
                c.drawRect(x - 40f, y - 40f, x + 40f, y + 40f, line)
                c.save()
                c.rotate(45f, x, y)
                c.drawRect(x - 40f, y - 40f, x + 40f, y + 40f, line)
                c.restore()
                x += 140f
            }
            y += 70f
            row++
        }

        // بطاقة زجاجية في الوسط
        val card = Paint(Paint.ANTI_ALIAS_FLAG)
        card.color = 0xE6FFF9EE.toInt()
        c.drawRoundRect(80f, 260f, (w - 80).toFloat(), 1130f, 70f, 70f, card)

        fun text(s: String, yy: Float, size: Float, color: Long, bold: Boolean = true) {
            val p = Paint(Paint.ANTI_ALIAS_FLAG)
            p.textAlign = Paint.Align.CENTER
            p.textSize = size
            p.color = color.toInt()
            AppTypeface.tf?.let { p.typeface = it }
            p.isFakeBoldText = bold
            c.drawText(s, w / 2f, yy, p)
        }

        text("🌙 أَلِف بَاء", 170f, 96f, 0xFFFFD36E)
        text(name, 400f, 84f, 0xFF4A2C5A)
        text("المُسْتَوَى $level", 520f, 76f, 0xFF0F5C63)
        text(title, 610f, 54f, 0xFFE08A2E)
        text("⭐ $stars نَجْمَة", 770f, 64f, 0xFF4A2C5A)
        text("🔥 $streak أَيَّامٌ مُتَتَالِيَة", 880f, 64f, 0xFF4A2C5A)
        text("📖 $memorized سُوَرٌ مَحْفُوظَة", 990f, 64f, 0xFF4A2C5A)
        text("مَا شَاءَ اللَّه 🌟", 1260f, 70f, 0xFFFFE9B0)

        val dir = File(ctx.cacheDir, "share")
        dir.mkdirs()
        val f = File(dir, "alifba_card.png")
        FileOutputStream(f).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        val uri = FileProvider.getUriForFile(ctx, ctx.packageName + ".fileprovider", f)
        val i = Intent(Intent.ACTION_SEND)
        i.type = "image/png"
        i.putExtra(Intent.EXTRA_STREAM, uri)
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        ctx.startActivity(Intent.createChooser(i, "مشاركة الإنجاز"))
    }
}
