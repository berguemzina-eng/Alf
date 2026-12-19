package com.ninas.alifba

import android.app.Activity
import android.app.ActivityManager
import android.app.admin.DeviceAdminReceiver
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.UserManager

// وضع الجهاز المخصص (Kiosk): يعمل فقط إذا ثُبّت التطبيق «مالكًا للجهاز» عبر رمز QR عند أول تشغيل.
// على الهاتف والتلفاز العاديين لا يفعل شيئًا.

class KioskAdminReceiver : DeviceAdminReceiver()

// يطلبه النظام أثناء الإعداد الأول (أندرويد 9 فما فوق) ليقبل التطبيق مالكًا للجهاز
class ProvisionActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (intent?.action == "android.app.action.GET_PROVISIONING_MODE") {
            val r = Intent()
            r.putExtra("android.app.extra.PROVISIONING_MODE", 1)
            setResult(RESULT_OK, r)
        } else {
            Kiosk.setup(this)
            setResult(RESULT_OK)
        }
        finish()
    }
}

object Kiosk {
    private val RESTRICTIONS = listOf(
        UserManager.DISALLOW_INSTALL_APPS,
        UserManager.DISALLOW_INSTALL_UNKNOWN_SOURCES,
        UserManager.DISALLOW_UNINSTALL_APPS,
        UserManager.DISALLOW_FACTORY_RESET,
        UserManager.DISALLOW_SAFE_BOOT,
        UserManager.DISALLOW_ADD_USER,
        UserManager.DISALLOW_MODIFY_ACCOUNTS,
        UserManager.DISALLOW_DEBUGGING_FEATURES,
        UserManager.DISALLOW_USB_FILE_TRANSFER
    )

    private fun dpm(c: Context) = c.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
    private fun admin(c: Context) = ComponentName(c, KioskAdminReceiver::class.java)
    private fun home(c: Context) = ComponentName(c, "com.ninas.alifba.KioskHome")
    private fun sp(c: Context) = c.getSharedPreferences("kiosk", Context.MODE_PRIVATE)

    fun isOwner(c: Context): Boolean = try {
        dpm(c).isDeviceOwnerApp(c.packageName)
    } catch (e: Exception) {
        false
    }

    fun isOn(c: Context): Boolean = isOwner(c) && sp(c).getBoolean("on", true)

    // يضبط القيود والشاشة الرئيسية (لا يحتاج شاشة مفتوحة)
    fun setup(c: Context) {
        if (!isOwner(c)) return
        val d = dpm(c)
        val a = admin(c)
        try { d.setLockTaskPackages(a, arrayOf(c.packageName)) } catch (e: Exception) { }
        for (r in RESTRICTIONS) {
            try { d.addUserRestriction(a, r) } catch (e: Exception) { }
        }
        try { d.setKeyguardDisabled(a, true) } catch (e: Exception) { }
        try { d.setStatusBarDisabled(a, true) } catch (e: Exception) { }
        if (Build.VERSION.SDK_INT >= 28) {
            try { d.setLockTaskFeatures(a, 0) } catch (e: Exception) { }
        }
        try {
            c.packageManager.setComponentEnabledSetting(home(c), PackageManager.COMPONENT_ENABLED_STATE_ENABLED, PackageManager.DONT_KILL_APP)
            val f = IntentFilter(Intent.ACTION_MAIN)
            f.addCategory(Intent.CATEGORY_HOME)
            f.addCategory(Intent.CATEGORY_DEFAULT)
            d.addPersistentPreferredActivity(a, f, home(c))
        } catch (e: Exception) { }
        sp(c).edit().putBoolean("on", true).putBoolean("done", true).apply()
    }

    // يُستدعى عند كل عودة للتطبيق
    fun apply(act: Activity) {
        if (!isOn(act)) return
        if (!sp(act).getBoolean("done", false)) setup(act)
        try {
            val am = act.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            if (am.lockTaskModeState == ActivityManager.LOCK_TASK_MODE_NONE) act.startLockTask()
        } catch (e: Exception) { }
    }

    // وضع الصيانة: يفتح القفل مؤقتًا لتحديث التطبيق أو تغيير الإعدادات
    fun release(act: Activity) {
        if (!isOwner(act)) return
        val d = dpm(act)
        val a = admin(act)
        try { act.stopLockTask() } catch (e: Exception) { }
        try { d.setLockTaskPackages(a, arrayOf()) } catch (e: Exception) { }
        for (r in RESTRICTIONS) {
            try { d.clearUserRestriction(a, r) } catch (e: Exception) { }
        }
        try { d.setKeyguardDisabled(a, false) } catch (e: Exception) { }
        try { d.setStatusBarDisabled(a, false) } catch (e: Exception) { }
        try { d.clearPackagePersistentPreferredActivities(a, act.packageName) } catch (e: Exception) { }
        try {
            act.packageManager.setComponentEnabledSetting(home(act), PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP)
        } catch (e: Exception) { }
        sp(act).edit().putBoolean("on", false).putBoolean("done", false).apply()
    }

    // إلغاء الجهاز المخصص نهائيًا (يعود التابلت عاديًا)
    fun removeOwner(act: Activity) {
        release(act)
        try {
            val d = dpm(act)
            d.javaClass.getMethod("clearDeviceOwnerApp", String::class.java).invoke(d, act.packageName)
        } catch (e: Exception) { }
    }
}
