# واتساب أبو يمن بلس — نسخة Firebase (بدون سيرفر)

التطبيق يعتمد على Firebase: تسجيل الدخول (Google + رقم الجوال) وقاعدة Firestore للرسائل. لا يوجد سيرفر ولا MySQL.

## 1) إنشاء مشروع Firebase (من الجوال عبر المتصفح)
1. console.firebase.google.com ← Add project.
2. Project settings ← Add app ← Android:
   - Package name: يجب أن يطابق `applicationId` في `app/build.gradle` (حالياً الاسم الموجود في google-services.json)
   - أضف بصمة **SHA-1** (وSHA-256) للمفتاح الذي يوقّع به Klencod الـ APK. بدونها يفشل دخول Google وتحقق الجوال.
3. حمّل **google-services.json** وضعه في المسار: `app/google-services.json` داخل المشروع (بجانب `app/build.gradle`).

## 2) تفعيل تسجيل الدخول
Authentication ← Sign-in method:
- فعّل **Google**.
- فعّل **Phone**.
- ملاحظة: رسائل SMS الحقيقية تتطلب خطة **Blaze** (الدفع حسب الاستخدام). على الخطة المجانية Spark استخدم «أرقام اختبار» (Phone ← Phone numbers for testing). Google يعمل مجاناً.
- بعد إضافة بصمة جديدة أو تفعيل Google نزّل google-services.json من جديد.

## 3) قاعدة البيانات
Firestore Database ← Create database (Production mode) ← اختر أقرب منطقة.
ثم تبويب **Rules**: الصق محتوى ملف `firestore.rules` كاملاً واضغط Publish.

## 4) البناء
بدون `google-services.json` ينجح البناء لكن التطبيق يعرض رسالة «أضف الملف» ولا يعمل الدخول. للتشغيل الفعلي الملف إلزامي.
ارفع المشروع (مع google-services.json) إلى Klencod IDE وابنِ الـ APK.

## 5) سياسة الخصوصية للمتجر
ملف `privacy.html` جاهز؛ انشره على أي استضافة ثابتة (مثل GitHub Pages) وضع رابطه في `Config.PRIVACY_URL`. حتى ذلك الحين يعرض التطبيق النص داخلياً.

## ملاحظات
- أسعار الخطة المجانية وحدودها تتغير؛ راجع صفحة Firebase Pricing. التحديث لحظي بدون استعلام دوري فيقلّ استهلاك القراءات.
- تسجيل الدخول بالجوال وبـ Google يُنشئان حسابين منفصلين حتى لو كان الشخص نفسه.
- إشعارات الخلفية غير مضمّنة (تحتاج Firebase Cloud Messaging ودالة سحابية).
- الرسائل غير مشفّرة من طرف إلى طرف.
- AGP 8.2.2 وJDK 17: عدّل إن كان Klencod يستخدم إصداراً آخر. Firebase BoM 33.7.0.
- الاسم يحتوي «واتساب» وهو علامة تجارية؛ قد يرفض المتجر التطبيق به (غيّره من strings.xml).

## مفتاح التوقيع والبصمة
المشروع يتضمن مفتاحاً ثابتاً `app/klencod-stable.jks` لبناء Debug حتى لا تتغير البصمة في كل بناء. أضف بصمتيه (SHA-1 وSHA-256) في Firebase ← Project settings ← تطبيقك، ثم نزّل google-services.json الجديد واستبدله. كلمة مروره علنية (`android`)، فلا تستخدمه للنشر في المتجر.
