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
- تشترط Google Play منذ 31 أغسطس 2026 أن تستهدف التطبيقات الجديدة والتحديثات Android 16 (API 36)، وقد رفعنا المشروع إلى `compileSdk = 36` و`targetSdk = 36` مع AGP 8.13.2 وGradle 8.13. وبسبب ذلك صار التطبيق يرسم تحت أشرطة النظام، وأضفنا هوامش الأمان (WindowInsets) في الواجهة.
- قد تشترط الحسابات الشخصية الجديدة اختبارًا مغلقًا بعدد محدد من المختبرين لعدة أيام قبل الإنتاج. راجع شروط حسابك.
- جرّب النسخة على هاتف حقيقي قبل النشر (الصوت، الميكروفون، الإشعارات).
