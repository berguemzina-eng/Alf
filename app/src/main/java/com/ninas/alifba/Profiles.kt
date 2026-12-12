package com.ninas.alifba

import android.content.Context
import android.content.SharedPreferences
import android.util.Base64
import org.json.JSONObject

// ملفات الأطفال: لكل طفل بياناته (نجوم، حفظ، عادات...) في ملف إعدادات خاص به
object Profiles {
    const val MAX = 5

    fun meta(ctx: Context): SharedPreferences = ctx.getSharedPreferences("alifba_meta", Context.MODE_PRIVATE)

    fun names(ctx: Context): List<String> {
        val raw = meta(ctx).getString("names", null)
        return if (raw.isNullOrBlank()) listOf("طِفْلِي") else raw.split("|")
    }

    fun active(ctx: Context): Int = meta(ctx).getInt("active", 0).coerceIn(0, names(ctx).size - 1)

    fun prefsName(idx: Int): String = if (idx == 0) "alifba" else "alifba_p$idx"

    fun activePrefs(ctx: Context): SharedPreferences = ctx.getSharedPreferences(prefsName(active(ctx)), Context.MODE_PRIVATE)

    fun activeName(ctx: Context): String = names(ctx)[active(ctx)]

    fun add(ctx: Context, name: String): Boolean {
        val n = names(ctx)
        val clean = name.trim().replace("|", " ")
        if (clean.isEmpty() || n.size >= MAX) return false
        meta(ctx).edit().putString("names", (n + clean).joinToString("|")).apply()
        return true
    }

    fun rename(ctx: Context, idx: Int, name: String) {
        val n = names(ctx).toMutableList()
        val clean = name.trim().replace("|", " ")
        if (clean.isEmpty() || idx !in n.indices) return
        n[idx] = clean
        meta(ctx).edit().putString("names", n.joinToString("|")).apply()
    }

    fun switchTo(ctx: Context, idx: Int) {
        meta(ctx).edit().putInt("active", idx).apply()
    }
}

// نسخة احتياطية نصية يمكن مشاركتها (واتساب، ملاحظات...) واسترجاعها لاحقًا
object Backup {
    private const val TAG = "ALIFBA1"

    fun export(prefs: SharedPreferences): String {
        val o = JSONObject()
        for ((k, v) in prefs.all) {
            when (v) {
                is Boolean -> o.put("b:$k", v)
                is Int -> o.put("i:$k", v)
                is Long -> o.put("l:$k", v)
                is Float -> o.put("f:$k", v.toDouble())
                is String -> o.put("s:$k", v)
            }
        }
        return TAG + Base64.encodeToString(o.toString().toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
    }

    fun restore(prefs: SharedPreferences, text: String): Boolean {
        val t = text.trim()
        if (!t.startsWith(TAG)) return false
        return try {
            val json = JSONObject(String(Base64.decode(t.removePrefix(TAG), Base64.NO_WRAP), Charsets.UTF_8))
            val e = prefs.edit()
            val keys = json.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val name = key.substring(2)
                when (key.substring(0, 1)) {
                    "b" -> e.putBoolean(name, json.getBoolean(key))
                    "i" -> e.putInt(name, json.getInt(key))
                    "l" -> e.putLong(name, json.getLong(key))
                    "f" -> e.putFloat(name, json.getDouble(key).toFloat())
                    "s" -> e.putString(name, json.getString(key))
                }
            }
            e.apply()
            true
        } catch (ex: Exception) {
            false
        }
    }
}
