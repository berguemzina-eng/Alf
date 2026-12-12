// أحدث الإصدارات المستقرة (ديسمبر 2026)
// AGP 9 يتضمّن Kotlin مدمجًا: لا نحتاج إضافة org.jetbrains.kotlin.android.
// إصدار إضافة Compose يحدّد إصدار Kotlin المستعمل (2.5.0).
plugins {
    id("com.android.application") version "9.5.3" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.5.0" apply false
}
