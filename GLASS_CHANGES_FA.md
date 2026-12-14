# تغییرات نسخه‌ی Glass (گزارش توسعه)

## چه چیزی اضافه شد (همه افزودنی؛ صفحه‌های قبلی دست‌نخورده)
- `glass/`: GlassTheme، توکن‌های روز/شب، BlurPolicy، GlassCard/TopBar/BottomBar/Button/Dialog/BottomSheet. فقط `GlassBlur.kt` به Haze (0.7.1) وصل است.
- `region/`: صفحه‌ی «مشخصات و ریجن گوشی» (Dest.PROFILE، از Tools باز می‌شود)، خواندن CSC با منبع و سطح اطمینان، جدول `CscMap.kt`.
- `glance/`: سه ویجت شیشه‌ای (کوچک/متوسط/بزرگ)، Config Activity، WorkManager (هر ۳۰ دقیقه، فقط وقتی ویجت روی صفحه است).
- Quick Settings Tile، SplashScreen API، Predictive Back (فلگ مانیفست)، Haptic در GlassButton، چیدمان Adaptive (گرید تطبیقی).
- Settings: دو گزینه‌ی جدید (شدت blur، Dynamic Color). ذخیره‌سازی همان SharedPreferences فعلی (`Prefs`) است.

## فایل‌های موجود که ویرایش شدند (حداقلی)
`MainActivity.kt` (Dest.PROFILE در انتهای enum، یک when، intent، splash)، `PhoneScreens.kt` (یک کارت در Tools)، `Screens.kt` (دو dropdown در Settings)، `AndroidManifest.xml`، `app/build.gradle.kts`، `strings.xml` (en/fa).

## محدودیت‌ها (صریح)
- ویجت‌ها blur واقعی ندارند؛ شیشه‌ای‌بودن شبیه‌سازی است (گرادیان نیمه‌شفاف، گوشه‌ی سیستمی، بوردر).
- صفحه‌های قدیمیِ View همان ظاهر قبلی را دارند؛ Haze فقط روی صفحه‌های Compose جدید کار می‌کند. Dynamic Color فقط روی صفحه‌های جدید اثر دارد.
- blur زیر Android 12 وجود ندارد (فال‌بک گرادیان). با Battery Saver یا حذف انیمیشن‌ها هم مات ساده می‌شود.
- ریجن CSC: API رسمی ندارد. SystemProperties با reflection (محدودیت hidden API از Android 9) و بعد `getprop`؛ بعضی گوشی‌ها SELinux مانع می‌شود. جدول کدها از دانش عمومی است و موارد نامطمئن `[uncertain]` دارند.
- `navigation_mode` کلید غیررسمی است [uncertain].
- Edge-to-Edge و Themed icon عمداً اضافه نشدند (ریسک تغییر صفحه‌های فعلی / نیاز به asset تک‌رنگ). Per-app language از قبل وجود داشت.

## کامپایل و تست
این تغییرات در محیط بدون شبکه نوشته شد و **کامپایل نشده است**. نسخه‌ها را چک کن: Compose BOM 2024.06.00، compiler 1.5.14 (Kotlin 1.9.24)، Haze 0.7.1، Glance 1.1.0، WorkManager 2.9.0.
تست دستی: Tools > «مشخصات و ریجن گوشی»؛ تم روز/شب؛ API زیر 31؛ Battery Saver؛ افزودن هر سه ویجت و Config؛ Tile؛ بازشدن اپ با Splash؛ بازگشت (Back).

## بهینه‌سازی
- R8: پیش‌فرض خاموش. تست: `./gradlew assembleRelease -PenableR8=true` (قوانین در `proguard-rules.pro`).
- متریک Compose: `-PcomposeMetrics=true` (خروجی در `app/build/compose_metrics`).
- Immutable روی مدل‌های صفحه، key در گرید، یک کارت blur در صفحه.
- Baseline Profile / Macrobenchmark: ماژول جدا لازم است؛ برای نگرفتن ریسک CI اضافه نشد. چک‌لیست: ماژول `baselineprofile` + Macrobenchmark برای زمان شروع و اسکرول صفحه‌ی پروفایل.
