# النشر على Google Play

## 1) إنشاء مفتاح التوقيع (مرة واحدة، احتفظ به جيدًا!)
على حاسوبك (يحتاج Java):

    keytool -genkeypair -v -keystore release.jks -alias alifba -keyalg RSA -keysize 2048 -validity 10000

احفظ الملف وكلمتي المرور في مكان آمن. إن ضاع المفتاح لن تستطيع تحديث التطبيق.

## 2) تحويل المفتاح إلى نص ورفعه إلى GitHub Secrets
- لينكس/ماك: `base64 -w0 release.jks`
- ويندوز PowerShell: `[Convert]::ToBase64String([IO.File]::ReadAllBytes("release.jks"))`

من GitHub: Settings ← Secrets and variables ← Actions ← New repository secret، وأضف:
`KEYSTORE_BASE64` و`STORE_PASSWORD` و`KEY_ALIAS` (مثلًا alifba) و`KEY_PASSWORD`.

## 3) بناء النسخة الموقّعة
GitHub ← Actions ← "Build signed release" ← Run workflow. ثم حمّل `app-release.aab` (للمتجر) و`app-release.apk` (للتجربة).

## 4) سياسة الخصوصية
ارفع `store/privacy-policy.html` على رابط عام (مثلًا GitHub Pages) وضع بريدك مكان YOUR_EMAIL، ثم ضع الرابط في Play Console.

## 5) في Play Console
- أنشئ تطبيقًا جديدًا ← عبّئ البيانات من `store/store-listing.md`.
- فئة "تعليم" وبرنامج الأسر (Families) لأن التطبيق للأطفال.
- نموذج أمان البيانات: لا بيانات تُجمع (راجع store/store-listing.md).
- ارفع الأيقونة 512 ولقطات الشاشة من هاتفك.
- ارفع ملف الـ AAB على مسار الاختبار الداخلي أولًا.

## 6) ملاحظات مهمة
- تشترط Google Play أن تستهدف التطبيقات الجديدة والتحديثات Android 16 (API 36) على الأقل. المشروع الآن يستهدف Android 17 (`compileSdk = 37` و`targetSdk = 37`) مع AGP 9.5.3 وGradle 9.9.1 وKotlin 2.5.0، ويرسم تحت أشرطة النظام مع هوامش الأمان (WindowInsets).
- في Android 17 تتجاهل الأجهزة اللوحية الكبيرة قفل الاتجاه العمودي، فجرّب التطبيق على تابلت إن أمكن.
- ارفع `versionCode` في `app/build.gradle.kts` مع كل تحديث تنشره على المتجر.
- قد تشترط الحسابات الشخصية الجديدة اختبارًا مغلقًا بعدد محدد من المختبرين لعدة أيام قبل الإنتاج. راجع شروط حسابك.
- جرّب النسخة على هاتف حقيقي قبل النشر (الصوت، الميكروفون، الإشعارات).
