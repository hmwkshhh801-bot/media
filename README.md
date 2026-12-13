# Media — المرحلة الأولى

هيكل مشروع Android كامل بـ Kotlin وJetpack Compose وMaterial 3 وHilt، مع شاشة رئيسية
وتنقل سفلي وخمس شاشات، وواجهة عربية (افتراضية) وإنجليزية، ووضع داكن وفاتح.

## البناء من الهاتف

```bash
cd Media
./gradlew :app:assembleDebug
```

الناتج: `app/build/outputs/apk/debug/app-debug.apk`

المتطلبات: JDK 17، وAndroid SDK فيه منصة API 37 وBuild-Tools 36.0.0.

## ما لم يُختبر

لم يُبنَ هذا المشروع في بيئة فيها Android SDK أو Gradle، لذلك لا يوجد APK مرفق،
ولم يُشغَّل أي اختبار. راجع الصفحة المرفقة للتفاصيل.
