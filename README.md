# NAJM STORE – متجر نجم

متجر تطبيقات أندرويد متكامل مع لوحة تحكم المالك، ورفع وفحص ملفات APK مباشرة عبر Storage Access Framework، والتحقق من بصمة SHA-256 وشهادات التوقيع، وحسابات الناشرين التجاريين، والموقع الإلكتروني الرسمي المربوط بالروابط العميقة (App Links).

## المعمارية والمكونات

- **تطبيق Android (`/app`)**: Kotlin + Jetpack Compose + Material 3 + Navigation Compose + Coil + DataStore + Firebase Auth (Credential Manager Google Sign-In) + Cloud Firestore + Firebase Storage + FCM + `PackageInstaller`.
- **حزمة التطبيق (`applicationId`)**: `com.aistudio.najmstore.vxqrmk`
- **هوية المالك الرئيسية الموثّقة**: `tiknegm@gmail.com`
- **الموقع الرسمي (`/web`)**: React + Vite + TypeScript + Firebase Web SDK مع صفحة تفاصيل قابلة للمشاركة (`/app/<appId>`) تدعم الفتح المباشر في تطبيق متجر نجم عبر `najmstore://app/<appId>` وملف `web/public/.well-known/assetlinks.json`.
- **الوظائف السحابية (`/functions`)**: Firebase Cloud Functions v2 لإسناد Custom Claims، وإرسال إشعارات FCM الغنية عند نشر التطبيقات أو التحديثات أو طلبات الحساب التجاري، وإعادة حساب متوسط التقييمات.
- **قواعد الأمان**: `firestore.rules` و`storage.rules` واختبارات المحاكي `firestore.test.js`.

## التشغيل والبناء محلياً

1. تأكد من وجود `.env` (يمكن نسخه من `.env.example`) ووجود `app/google-services.json`.
2. لتشغيل اختبارات قواعد Firestore:
   ```bash
   firebase emulators:start --only firestore
   FIRESTORE_EMULATOR_HOST="127.0.0.1:8085" node --test firestore.test.js
   ```
3. لتشغيل اختبارات Android والوحدة (Unit + Robolectric):
   ```bash
   gradle :app:testDebugUnitTest
   ```
4. لبناء حزمة Debug APK:
   ```bash
   gradle :app:assembleDebug
   ```

## نشر الموقع الرسمي والوظائف السحابية

الموقع الرسمي جاهز في مجلد `/web` ومتصل بقاعدة البيانات `ai-studio-android-najmstor-ad69cbed-9e0f-4b19-8ea0-7d968dd13bde` بمشروع `gen-lang-client-0776019211`. لنشره على Firebase Hosting:

```bash
cd web && npm install && npm run build && cd ..
cd functions && npm install && npm run build && cd ..
firebase deploy --only hosting,functions,storage,firestore
```

بعد النشر يصبح الرابط الرسمي متاحاً على:
`https://gen-lang-client-0776019211.web.app`

## بناء النسخة الموقعة للإصدار (Release Signing via GitHub Secrets)

يدعم مسار `.github/workflows/build-apk.yml` كلاً من `assembleDebug` و`assembleRelease` / `bundleRelease` عند ضبط الأسرار التالية في مستودع GitHub:
- `KEYSTORE_BASE64`
- `STORE_PASSWORD`
- `KEY_PASSWORD`
- `GOOGLE_SERVICES_JSON_BASE64` (اختياري إذا لم يكن الملف مضمّناً)
- `FIREBASE_SERVICE_ACCOUNT` (لنشر الموقع التلقائي عبر `.github/workflows/deploy-web.yml`)
