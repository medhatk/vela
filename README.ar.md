<div align="center" dir="rtl">

<img src="docs/assets/vela-icon.png" alt="أيقونة لانشر Vela" width="128" height="128" />

# Vela · فيلا

**لانشر أندرويد مفتوح المصدر، مكتوب بالكامل بـ Kotlin و Jetpack Compose — تنقّل بأسلوب الأجهزة، خلفيات متحركة، مركز وسائط مدمج، مركز تحكّم، وشاشة استعداد، على الموبايل والتابلت والأجهزة المحمولة.**

**العربية** · [English](README.md)

<p align="center">
  <a href="https://github.com/medhatk/vela/releases/latest"><img alt="Release" src="https://img.shields.io/github/v/release/medhatk/vela?style=for-the-badge&label=Release&color=7F52FF"></a>
  <a href="https://github.com/medhatk/vela/releases"><img alt="Downloads" src="https://img.shields.io/github/downloads/medhatk/vela/total?style=for-the-badge&label=Downloads&color=2ea44f"></a>
  <a href="LICENSE"><img alt="License" src="https://img.shields.io/github/license/medhatk/vela?style=for-the-badge&label=License&color=blue"></a>
  <a href="#التنزيل-والتثبيت"><img alt="Android" src="https://img.shields.io/badge/Android-8.0%2B-3DDC84?style=for-the-badge&logo=android&logoColor=white"></a>
  <a href="https://kotlinlang.org"><img alt="Kotlin" src="https://img.shields.io/badge/Kotlin-2.2.10-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white"></a>
  <a href="https://github.com/medhatk/vela/stargazers"><img alt="Stars" src="https://img.shields.io/github/stars/medhatk/vela?style=for-the-badge&label=Stars&color=yellow"></a>
</p>

[التنزيلات](https://github.com/medhatk/vela/releases) · [آخر التغييرات](CHANGELOG.md) · [المساهمة](CONTRIBUTING.md) · [الأمان](SECURITY.md) · [البناء من المصدر](#البناء-من-المصدر) · [الرخصة](#الرخصة)

</div>

---

<div dir="rtl">

**Vela** (`org.medhatk.vela`) لانشر أندرويد حر ومفتوح المصدر، مبني من الصفر بـ Kotlin و Jetpack Compose، ويشتغل على الموبايلات والتابلتات وأجهزة الألعاب المحمولة من **أندرويد 8.0 (API 26)** وطالع. فكرته إنه يرجّع إحساس كونسول الألعاب لواجهة الأندرويد: بطاقات كبيرة للّعب والتطبيقات، تنقّل بالـ D-pad أو الذراع أو الكيبورد، خلفيات متحركة، ومشغّل ألعاب قديمة مدمج، من غير أي تتبّع أو إعلانات.

---

## لقطات الشاشة

مُلتقطة من جهاز أندرويد حقيقي (الوضع الأفقي):

| الرئيسية · خلفية غلاف اللعبة | التطبيقات · خلفية متحركة |
| :---: | :---: |
| <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1-home.png" alt="الشاشة الرئيسية مع خلفية غلاف لعبة PSP بملء الشاشة" width="100%" /> | <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/2-apps.png" alt="كاروسيل التطبيقات مع تلوين محيطي وخلفية موجية متحركة" width="100%" /> |

| المكتبة | مركز الوسائط · الموسيقى |
| :---: | :---: |
| <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/3-library.png" alt="شبكة مكتبة التطبيقات والألعاب الموحّدة" width="100%" /> | <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/4-media-music.png" alt="مشغّل الموسيقى المدمج بتصميم عمودين مع بطاقة الآن يُشغّل" width="100%" /> |

| مركز التحكّم | شاشة الاستعداد (OLED) |
| :---: | :---: |
| <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/5-control-center.png" alt="مركز التحكّم مع بلاطات النظام السريعة وأشرطة الصوت والسطوع والتشغيل" width="100%" /> | <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/6-standby.png" alt="شاشة الاستعداد الموفّرة لشاشات OLED مع الساعة وبطاقة التشغيل" width="100%" /> |

| المحاكاة · معلومات اللعبة | الإعدادات |
| :---: | :---: |
| <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/7-about-game.png" alt="قارئ بيانات ROM أوفلاين يعرض الناشر وسنة الإصدار والنواة المدمجة وخانات الحفظ" width="100%" /> | <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/8-settings.png" alt="شاشة إعدادات النظام في لانشر Vela" width="100%" /> |

---

## المميزات

- **شاشة رئيسية للّعب والتطبيقات:** كاروسيل بطاقات متجاوب — بطاقة كبيرة 16:9 في الوضع الأفقي للمحمول والتابلت، وتصميم عمودي للموبايل — بطاقات نضيفة بهالة بيضاء خفيفة، تبويبات شفافة بلون الثيم، تلوين محيطي مستخرج من أيقونة التطبيق، تثبيت، إعادة ترتيب بحرّكات لمس، تحديد يدوي إن كان العنصر لعبة أم تطبيق، صور غلاف مخصّصة لكل بطاقة (منتقي صور عبر SAF)، وأزرار سريعة لمعلومات التطبيق وإلغاء التثبيت.
- **محاكاة مدمجة وقابلة للتوسّع (PS1 و N64 و GBA و PSP و SNES):** محاكي LibretroDroid (`GPL-3.0`) مدمج مع نوى **PCSX-ReARMed** (`GPL-2.0-or-later`، PS1)، **Mupen64Plus-Next GLES3** (`GPL-2.0-or-later`، N64)، **mGBA** (`MPL-2.0`، GBA)، **PPSSPP** (`GPL-2.0-or-later`، PSP)، و**Beetle Supafaust** (`GPL-2.0-or-later`، SNES) — وكل نواة بيظهر لها تبويب خاص في الشريط العلوي (`Games | PS1 | N64 | GBA | PSP | SNES | Apps | Library | Media`). مع اختيار مجلد BIOS عبر SAF (مع بدائل HLE)، ومسح مجلدات ROM واستيراد ملفات فردية، وإعدادات جودة ورزوليوشن وشيدرز حيّة (Sharp / LCD / CRT)، ومحرّر تخطيط لمس لكل جهاز، وقارئ بيانات ROM أوفلاين (About game)، ومزامنة أغلفة وبيانات الألعاب المحلية والأونلاين تلقائيًا، وحفظ SRAM تلقائي، و3 خانات Save State.
- **شاشة إقلاع للألعاب:** شاشة بداية مستوحاة من الكونسول ونغمة إقلاع متناغمة مُولّدة برمجيًا عند تشغيل أي لعبة (بتحترم Reduce Motion وبتنفع تتخطاها بلمسة).
- **المكتبة والتصنيفات والبحث:** مكتبة كاملة لكل التطبيقات (بما فيها بروفايل العمل عبر `LauncherApps`)، ترتيب بالاسم أو بأحدث إضافة، تصنيفات مخصّصة بصور خلفية اختيارية، وبحث حيّ مرتّب بيعرض الألعاب والتطبيقات في شبكة 4 أعمدة.
- **مركز وسائط مدمج:**
  - **موسيقى:** تصميم بعمودين (المكتبة شمالًا والآن يُشغّل يمينًا) على AndroidX Media3 (`ExoPlayer`) مع خدمة `MediaSessionService` في المقدّمة، وتبويبات Tracks و Albums و Folders، وأغلفة مدمجة أو `cover.jpg`، وخلط عشوائي، وسحب للتقديم/التأخير (`-10s` / `+10s`)، وإشعار ميديا، وإدارة تركيز الصوت، وكبسولة تشغيل صغيرة في الشريط العلوي.
  - **صور:** معرض متجاوب وعارض ملء الشاشة بالسحب أو الـ D-pad، وخلفية داخلية للانشر (من غير ما تلمس خلفية النظام).
  - **فيديو:** مشغّل Media3 ملء الشاشة، بيوقف الموسيقى تلقائيًا، تقديم بـ10 ثوانٍ، وحفظ موضع المشاهدة عبر Room.
- **مركز تحكّم:** لوحة سريعة بفتح وانتقال ناعم وشبكة بلاطات موحّدة، تحكّم حقيقي في صوت الوسائط عبر `AudioManager`، سطوع عبر `WRITE_SETTINGS` أو داخل النافذة، اختصارات نظام حقيقية عبر `Settings.Panel` (Wi-Fi، بلوتوث، الصوت، الإعدادات)، أزرار تشغيل مباشرة، واختصارات للإعدادات والثيمات — من غير أي زر وهمي.
- **شاشة استعداد:** ساعة بأسلوب الثيم أو أسود خالص لتوفير شاشة OLED، بنظام 12/24 ساعة أو وقت النظام، مع التاريخ ومؤشر البطارية والشحن، وأزرار Media3، و`FLAG_KEEP_SCREEN_ON`، وتعتيم وإرجاع السطوع داخل التطبيق، وتحديث متزامن مع الدقيقة، وإزاحة خفيفة ضد احتراق الشاشة في AMOLED.
- **18 ثيم أصلي وصوت وإقلاع:** 18 ثيم متوافقة مع WCAG 2.1 AA، وخلفيات بـ AGSL `RuntimeShader` على أندرويد 13+ وبديل Canvas من غير تخصيص ذاكرة على أندرويد 8–12، ومحرّك أصوات واجهة بـ25 نغمة PCM مُولّدة بالكامل بـ Kotlin (من غير أي ملف صوتي مرفق)، وتسلسل إقلاع موجي قابل للتخطي والإيقاف.
- **10 لغات وإتاحة:** ترجمات كاملة لـ `en, sv, de, fr, es, it, nl, pt, ru, ja`، ولغة لكل تطبيق، ودعم TalkBack، وتحجيم خط لحد 200%، ووضع Reduce Motion.
- **إضافات أندرويد اختيارية بالكامل:**
  - **قفل/سكرين شوت عبر Accessibility (أندرويد 9+):** مقفول افتراضيًا ومخفي من الواجهة لحد ما تفعّله بنفسك، و`canRetrieveWindowContent="false"`.
  - **مستمع الإشعارات:** مقفول افتراضيًا، بيعرض اللي شغال في تطبيقات تانية لما مشغّل Vela ساكت.
  - **مدير ملفات SAF:** تصفّح مجلدات محدّدة، إنشاء مجلدات، نسخ مع معالجة التعارض وتقدّم، وحذف عبر Storage Access Framework.
  - **معاينات الألعاب:** مقفولة افتراضيًا.

---

## التنزيل والتثبيت

| الطريقة | إزاي | ملاحظات |
| :--- | :--- | :--- |
| **GitHub Releases** | [أحدث إصدار](https://github.com/medhatk/vela/releases/latest) | نزّل ملف `.apk` وثبّته — لازم تسمح بالتثبيت من مصدر غير معروف |
| **F-Droid** | لسه مش منشور | البناء متوافق مع شروط F-Droid (`GPL-3.0-or-later` وبناء قابل لإعادة الإنتاج) |
| **من المصدر** | [البناء من المصدر](#البناء-من-المصدر) | أضمن طريقة لو عايز تبني بنفسك |

بعد التثبيت، اضغط زر الهوم واختار **Vela** كلانشر افتراضي.

> **ملاحظة:** التطبيق لسه في مرحلة ألفا (`0.1.0-alpha`)، فممكن تلاقي حاجات ناقصة أو بتتغيّر.

---

## البناء من المصدر

### المتطلبات

- JDK 17 أو أحدث (متجرّب على JDK 21 و Android Studio JBR 25)
- Android SDK Platform 37 و `build-tools;36.0.0`

### أمر واحد للبناء والتحقق

```sh
./gradlew detekt testDebugUnitTest compileDebugAndroidTestKotlin lintDebug assembleDebug assembleRelease
```

المخرجات:

- APK للتطوير: `app/build/outputs/apk/debug/app-debug.apk`
- APK إصدار غير موقّع (R8 مصغّر، متوافق مع إعادة بناء F-Droid): `app/build/outputs/apk/release/app-release-unsigned.apk`

### بناء إصدار موقّع (مفتاح التوقيع بره الريبو)

مترفعش `.jks` أو `.keystore` أو `keystore.properties` على Git (كلهم في `.gitignore`). حطّ بيانات التوقيع في `keystore.properties` في جذر المشروع أو في متغيّرات بيئة:

```sh
VELA_KEYSTORE_PATH=/path/to/vela-release.jks \
VELA_KEYSTORE_PASSWORD='...' \
VELA_KEY_ALIAS='vela' \
VELA_KEY_PASSWORD='...' \
./gradlew assembleRelease
```

شوف [`docs/release-checklist.md`](docs/release-checklist.md) لخطوات إنشاء مفتاح التوقيع وبصمات SHA-256 والتقديم على F-Droid و IzzyOnDroid وفحوصات Google Play، و[`docs/qa-checklist.md`](docs/qa-checklist.md) لمصفوفة اختبار الأجهزة الحقيقية، و[`docs/porting-notes.md`](docs/porting-notes.md) لمرجع المعمارية ونقل التصميم.

---

## التقنيات المستخدمة

| الطبقة | التقنية |
| :--- | :--- |
| **اللغة** | Kotlin `2.2.10` |
| **الواجهة** | Jetpack Compose (BOM `2025.05.00`) + Material 3 |
| **إدارة الحالة** | ViewModel و Lifecycle `2.9.0` و Coroutines `1.10.2` |
| **التخزين** | Room `2.8.5` (عبر KSP `2.3.15`) و DataStore Preferences `1.3.0` |
| **الوسائط** | AndroidX Media3 / ExoPlayer `1.6.1` |
| **المحاكاة** | LibretroDroid `0.13.2` مع نوى PS1 و N64 و GBA و PSP و SNES |
| **الرسومات** | AGSL `RuntimeShader` على أندرويد 13+، وبديل Canvas على أندرويد 8–12 |
| **البناء** | Gradle Kotlin DSL و AGP `9.1.1` |
| **الجودة** | Detekt `2.0.0-alpha.8` و Android Lint و JUnit `4.13.2` |
| **الأهداف** | `compileSdk 37` · `targetSdk 37` · `minSdk 26` |

---

## الخصوصية والصلاحيات

- **صفر تتبّع، صفر إعلانات، صفر تحليلات:** Vela مفيهاش telemetry ولا analytics ولا crash reporter ولا حسابات ولا SDKs مقفولة.
- **صلاحيتا `INTERNET` و`ACCESS_NETWORK_STATE` لغرض واحد بس (أغلفة وبيانات الألعاب فقط):** لاكتشاف اتصال الإنترنت وتحميل أغلفة الألعاب القديمة الناقصة عبر HTTPS من أرشيف **Libretro Thumbnails** (`https://thumbnails.libretro.com`) وبيانات الألعاب من **Libretro Database** (`https://github.com/libretro/libretro-database`). الأغلفة (`filesDir/emulation/covers/`) والبيانات (`filesDir/emulation/metadata/`) بتتخزّن دايمًا على جهازك فكل حاجة بتشتغل أوفلاين بعدها، ومفيش أي بيانات شخصية أو معرّفات جهاز بتتبعت.
- **أقل صلاحيات ممكنة:**
  - `LauncherApps` بدل `QUERY_ALL_PACKAGES`.
  - Storage Access Framework (`OpenDocument` / `OpenDocumentTree`) بدل `MANAGE_EXTERNAL_STORAGE`.
  - قراءة الوسائط (`READ_MEDIA_*` / `READ_EXTERNAL_STORAGE`) و`POST_NOTIFICATIONS` و`WRITE_SETTINGS` و Accessibility ومستمع الإشعارات كلها اختيارية وبتتطلب بس لما تختار تستخدم الميزة.
- **كل حاجة تانية أوفلاين:** التطبيقات والمحاكاة والوسائط والإعدادات والحفظ والصور المخصّصة كلها بتشتغل على الجهاز بدون إنترنت.

---

## المساهمة

المساهمات مرحّب بيها، بشرط الحفاظ على مبادئ المشروع:

1. **حر ومفتوح بس (GPL-3.0-or-later ومتوافق مع F-Droid):** ممنوع SDKs مقفولة أو باينري مغلق أو Google Play Services أو اعتماديات غير حرة.
2. **اتصال لغرض واحد وصفر تتبّع:** ممنوع إضافة أي اتصالات شبكة إضافية خارج جلب وتخزين أغلفة وبيانات Libretro، وصفر تحليلات أو telemetry أو مكتبات إبلاغ عن الأعطال.
3. **أصول أصلية وخالية من العلامات التجارية:** ممنوع نسخ رسومات أو أيقونات أو خطوط أو أصوات أو أسماء تجارية (زي PlayStation أو PSP أو DualSense) في الكود أو النصوص أو الثيمات.
4. **تكامل أندرويد صادق:** مكتبات AndroidX القياسية و`LauncherApps` (مش `QUERY_ALL_PACKAGES`) و Storage Access Framework (مش `MANAGE_EXTERNAL_STORAGE`)، وأي صلاحية حسّاسة تفضل اختيارية ومخفية وهي مقفولة.

قبل ما تفتح Pull Request، شغّل مجموعة التحقق كاملة ولازم تعدّي بـ **0 مشاكل Detekt** و**0 أخطاء Android Lint** و**كل الاختبارات ناجحة**:

```sh
./gradlew detekt testDebugUnitTest compileDebugAndroidTestKotlin lintDebug assembleDebug assembleRelease
```

- النصوص الافتراضية في `app/src/main/res/values/strings.xml`، ولازم تضيف ترجمة لكل اللغات التسعة التانية أو تحط `translatable="false"`.
- أي ثيم جديد أو معدّل لازم يعدّي `ThemeContrastTest` (WCAG 2.1 AA بنسبة `>= 4.5:1`).
- حدّث [`CHANGELOG.md`](CHANGELOG.md) تحت `[Unreleased]` لأي تغيير المستخدم هيحسّه.

اقرأ [`CONTRIBUTING.md`](CONTRIBUTING.md) للتفاصيل الكاملة.

---

## الرخصة

صادر تحت **GNU General Public License v3.0 or later** (`GPL-3.0-or-later`) — شوف [`LICENSE`](LICENSE) و [`NOTICE.md`](NOTICE.md).

- **المطوّر:** [medhatk](https://github.com/medhatk)
- **الخط المرفق:** Plus Jakarta Sans (SIL OFL 1.1)
- **محاكاة:** LibretroDroid (`GPL-3.0`) ونوى PCSX-ReARMed (`GPL-2.0-or-later`) و Mupen64Plus-Next (`GPL-2.0-or-later`) و mGBA (`MPL-2.0`) و PPSSPP (`GPL-2.0-or-later`) و Beetle Supafaust (`GPL-2.0-or-later`)، بالإضافة لأغلفة وبيانات Libretro Thumbnails و Libretro Database — التفاصيل في [`NOTICE.md`](NOTICE.md).
- **إلهام:** Vela مكتوب من الصفر بـ Kotlin و Jetpack Compose، ومستلهم في أفكار التخطيط والتنقّل من [PSP5 REMAKE](https://github.com/medhatk/PSP5-REMAKE) بتاع medhatk نفسه.
- كل كود الأندرويد والثيمات والأيقونات والشيدرز والأصوات المُولّدة في Vela أصلية بالكامل. Vela مستقل ومش تابع ولا معتمد من Sony Interactive Entertainment Inc. ولا Valve Corporation ولا Google LLC.

---

## روابط وتواصل

<p align="center" dir="rtl">
  <a href="https://github.com/medhatk"><img alt="GitHub" src="https://img.shields.io/badge/GitHub-medhatk-181717?style=for-the-badge&logo=github&logoColor=white"></a>
  <a href="https://www.linkedin.com/in/medhat-karam"><img alt="LinkedIn" src="https://img.shields.io/badge/LinkedIn-Medhat%20Karam-0A66C2?style=for-the-badge&logo=linkedin&logoColor=white"></a>
  <a href="https://www.instagram.com/medhatkaram7.7/"><img alt="Instagram" src="https://img.shields.io/badge/Instagram-medhatkaram7.7-E4405F?style=for-the-badge&logo=instagram&logoColor=white"></a>
  <a href="https://www.facebook.com/medhat.karam.549/"><img alt="Facebook" src="https://img.shields.io/badge/Facebook-Medhat%20Karam-1877F2?style=for-the-badge&logo=facebook&logoColor=white"></a>
  <a href="https://portfolio-medhat-karam-qdsm.vercel.app/"><img alt="Portfolio" src="https://img.shields.io/badge/Portfolio-Medhat%20Karam-000000?style=for-the-badge&logo=vercel&logoColor=white"></a>
  <a href="mailto:medhatkaram76@outlook.com"><img alt="Email" src="https://img.shields.io/badge/Email-medhatkaram76%40outlook.com-0078D4?style=for-the-badge&logo=microsoftoutlook&logoColor=white"></a>
</p>

## دعم المشروع

<p align="center" dir="rtl">
  <a href="https://paypal.me/Medhtkaram"><img alt="Donate with PayPal" src="https://img.shields.io/badge/Donate-PayPal-00457C?style=for-the-badge&logo=paypal&logoColor=white"></a>
</p>

Vela مجاني ومفتوح المصدر بالكامل، من غير إعلانات ولا تتبّع ولا نسخة مدفوعة. لو حابب تدعم استمرار تطويره، أي تبرع بيفرق.

</div>
