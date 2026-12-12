package com.ninas.alifba

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

// حد وقت اللعب اليومي: يضبطه الوالدان، ويُحسب الوقت أثناء بقاء التطبيق أمام الطفل فقط
object ScreenTime {
    var locked by mutableStateOf(false)
    const val STEP = 10 // ثوانٍ لكل نبضة

    fun limitMin(ctx: Context): Int = Profiles.meta(ctx).getInt("lim_min", 0)

    fun setLimit(ctx: Context, min: Int) {
        Profiles.meta(ctx).edit().putInt("lim_min", min).apply()
    }

    fun usedSec(prefs: SharedPreferences): Int = prefs.getInt("tm_" + Progress.today(), 0)

    private fun extraSec(prefs: SharedPreferences): Int = prefs.getInt("tx_" + Progress.today(), 0)

    fun addTick(prefs: SharedPreferences) {
        val k = "tm_" + Progress.today()
        prefs.edit().putInt(k, prefs.getInt(k, 0) + STEP).apply()
    }

    fun check(ctx: Context, prefs: SharedPreferences) {
        val lim = limitMin(ctx)
        locked = lim > 0 && usedSec(prefs) >= lim * 60 + extraSec(prefs)
    }

    // يمنح الوالدان وقتًا إضافيًا لليوم الحالي
    fun grantExtra(ctx: Context, prefs: SharedPreferences, minutes: Int) {
        val k = "tx_" + Progress.today()
        prefs.edit().putInt(k, prefs.getInt(k, 0) + minutes * 60).apply()
        check(ctx, prefs)
    }
}
