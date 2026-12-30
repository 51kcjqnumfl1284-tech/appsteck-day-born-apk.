# LifeAI Coach — تطبيق Android حقيقي (APK)

تطبيق **LifeAI Coach** (`com.aistudio.lifeaicoach.vpygxt`) هو تطبيق Android أصلي مبني باستخدام **Kotlin + Jetpack Compose + Room SQLite**، متوافق مع **Android 7.0 حتى Android 16 (بما يشمل Android 14/15/16 وهواتف Samsung One UI)**.

## روابط التنزيل المباشر (بعد رفع المشروع إلى GitHub)

- **نسخة Release موقّعة (موصى بها للتثبيت الشخصي):**
  ```text
  https://github.com/appsteck/day-born-apk/releases/latest/download/LifeAI-Coach-release.apk
  ```
- **نسخة Debug:**
  ```text
  https://github.com/appsteck/day-born-apk/releases/latest/download/LifeAI-Coach-debug.apk
  ```

## خطوات التثبيت على هاتف Android / Samsung

1. حمّل ملف **`LifeAI-Coach-release.apk`** على الهاتف.
2. افتح الملف من **مدير الملفات (My Files)** أو إشعارات المتصفح.
3. إذا ظهرت رسالة أمان، اضغط **الإعدادات (Settings)** وفعّل **السماح بالتثبيت من هذا المصدر (Install unknown apps)**.
4. اضغط **تثبيت (Install)** ثم **فتح (Open)** — التطبيق يعمل بشكل مستقل تماماً ويحفظ بياناتك محلياً داخل قاعدة بيانات Room على الهاتف.

## المزايا المضمّنة في التطبيق

- أيقونة مخصصة باللون الأسود والذهبي (Adaptive + Round لجميع الكثافات).
- شاشة بداية أصلية (Splash Screen) متوافقة مع Android 12–16 وهواتف Samsung.
- دعم كامل لجميع أحجام الشاشات واللوحيات والهواتف القابلة للطي.
- دعم زر الرجوع (Back) ولوحة مفاتيح Samsung (`adjustResize` + `imePadding`).
- حفظ محلي دائم لجميع بيانات المستخدم (الملف الشخصي، الروتين، الوجبات، الماء، الخطوات، والمحادثات).
- تحسين أداء نسخة Release بتعطيل سجلات الشبكة التفصيلية (`HttpLoggingInterceptor.Level.NONE`).

## إعداد GitHub Secrets الاختياري

- لتفعيل الذكاء الاصطناعي المباشر داخل الـ APK: أضف **`GEMINI_API_KEY`** في **Settings → Secrets and variables → Actions**.
- للاحتفاظ بنفس مفتاح توقيع الـ Release عبر التحديثات المستقبلية: أضف **`RELEASE_KEYSTORE_BASE64`** و**`RELEASE_STORE_PASSWORD`** و**`RELEASE_KEY_PASSWORD`** (اختياري؛ وبدونها ينشئ البناء تلقائياً مفتاح توقيع Release جاهز للتثبيت الشخصي).
