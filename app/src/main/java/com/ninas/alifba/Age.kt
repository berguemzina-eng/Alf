package com.ninas.alifba

import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue

// عمر الطفل: يُختار مرة واحدة ثم يكبر تلقائيًا مع مرور السنوات، فيكبر المحتوى معه.
// القيمة 0 تعني: كل الأقسام بلا تحديد عمر.
object Age {
    private const val YEAR_MS = 31_557_600_000L // 365.25 يومًا

    var value by mutableIntStateOf(0)

    // العمر الحالي = العمر المختار + السنوات الكاملة التي مرّت منذ اختياره
    fun current(prefs: SharedPreferences): Int {
        val base = prefs.getInt("age", 0)
        if (base <= 0) return 0
        val t0 = prefs.getLong("age_t", 0L)
        val years = if (t0 > 0L) ((System.currentTimeMillis() - t0) / YEAR_MS).toInt() else 0
        return base + years.coerceAtLeast(0)
    }

    // عند فتح التطبيق: يقرأ العمر (ويحوّل الخيار القديم «وضع صغيرتي» إلى عمر 5)
    fun load(prefs: SharedPreferences) {
        if (prefs.getInt("age", 0) <= 0 && prefs.getBoolean("little", false)) set(prefs, 5)
        value = current(prefs)
    }

    fun set(prefs: SharedPreferences, age: Int) {
        if (age <= 0) {
            prefs.edit().putInt("age", 0).remove("age_t").apply()
        } else {
            prefs.edit().putInt("age", age).putLong("age_t", System.currentTimeMillis()).putBoolean("little", false).apply()
        }
        value = current(prefs)
    }

    // مستوى الشاشة الرئيسية بحسب العمر
    fun isLittle(): Boolean = value in 1..5
}
