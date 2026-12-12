# حافظه و سند تحویل پروژه — بازی «پیکسل: پالسِ خاموش» (Pixel: Silent Pulse)

> **دستورالعمل برای چت جدید:**
> اگر کاربر این پروژه را در یک گفت‌وگوی تازه ادامه می‌دهد، **ابتدا این فایل و اسناد `/docs/` (`HUD_Main_Screen_Proposal.pdf`، `Character_Backpack_Panel_Proposal.pdf` و `Pixel_Production_Roadmap.pdf`) را مطالعه کن** تا کل تاریخچه، قوانین سخت‌گیرانه UI/UX، ساختار فعلی کدها و نقطه‌ی دقیق ادامه‌ی کار بدون هیچ افتی منتقل شود.

---

## ۱. هویت پروژه و تنظیمات پایه (تغییر نده)
- **نام نمایشی (App Name):** `پیکسل` (`app/src/main/res/values/strings.xml` و `metadata.json`)
- **عنوان کامل بازی:** پیکسل: پالسِ خاموش (Pixel: Silent Pulse)
- **استودیو سازنده:** `FG Studio` (نمایش لوگوی استودیو در Splash Screen اولیه به مدت ۱.۵ ثانیه یا با لمس برای عبور)
- **Application ID:** `com.aistudio.pixelgame.kxmpzq` *(ثابت و غیرقابل تغییر)*
- **Namespace:** `com.example`
- **جهت صفحه:** کاملاً افقی (`android:screenOrientation="sensorLandscape"` در `AndroidManifest.xml`)
- **پلتفرم فعلی:** Android (Kotlin + Jetpack Compose + Material 3 با تم سفارشی بازی)
- **فونت:** `VazirmatnFontFamily` (`vazirmatn.ttf` و `vazirmatn_bold.ttf` — RTL کامل برای متون فارسی همراه با چیدمان فیزیکی LTR برای جایگاه دقیق کنترلرها در HUD و پنل‌ها)
- **آیکون لانچر:** آیکون سفارشی Pixel نصب و پیکربندی شده است (`mipmap` + `ic_launcher_foreground.xml`).
- **نکته‌ی سازگاری Android Studio:** در `TitleMenuScreen.kt` از `resolveDefaultWebClientId(context)` و الگوی `when` کامل (`GameFullScreenPage.CHARACTER_BACKPACK_HUB` و `NONE`) استفاده شده است؛ هرگز مستقیم به `R.string.default_web_client_id` ارجاع نده و `signingConfigs` یا `compileSdk`/`targetSdk`/`minSdk` را دست نزن.

---

## ۲. شخصیت‌ها و اسناد مرجع اصلی
### شیت‌های مرجع تصویر کاربر (در `/public/assets/aistudio/` و `/docs/`):
1. `/docs/HUD_Main_Screen_Proposal.pdf` — مرجع اصلی HUD مینیمال گیم‌پلی.
2. `/docs/Character_Backpack_Panel_Proposal.pdf` (و تصویر رسترشده صفحه ۱ در `/public/assets/aistudio/image_fd083099.png`) — مرجع دقیق تمام‌صفحه هاب شخصیت و کوله‌پشتی (`1600×760`).
3. `/docs/Build_Craft_Panel_Proposal.pdf` — مرجع تب ساخت وسایل (`CRAFT`).
4. `/docs/Workshop_Panel_Proposal.pdf` — مرجع تب کارگاه‌ها (`WORKSHOP`).
5. `/docs/Mission_Panel_Proposal.pdf` — مرجع تب مأموریت‌ها (`MISSIONS`).
6. `/docs/Shop_Panel_Proposal.pdf` — مرجع مدل الف فروشگاه (`SHOP`).
7. `/docs/Explorer_Notebook_Panel_Proposal.pdf` — مرجع تاییدشده دفترچه کاوش (با قانون بدون اسپویل لوح‌ها و مناطق قفل‌شده).
8. `/docs/Settings_Panel_Proposal.pdf` — مرجع تاییدشده پنل تنظیمات و حساب کاوشگر.
9. `/docs/Pixel_Production_Roadmap.pdf` — نقشه راه فازبندی ۱۳ گام تولید.
10. `/docs/Pixel_Game_Design_v8.pdf` و `/docs/Pixel_Storyline_Silent_Pulse.pdf` — طراحی بازی و داستان.
11. شیت‌های مرجع شخصیت در `/public/assets/aistudio/`: `Pixel_ReferenceSheet_120a0633.png`, `Narang_ReferenceSheet_60953b68.png`, `Hoho_ReferenceSheet_920639e8.png`, `FG_Studio_717aa9c7.jpg`, `PixelGame_Icon_06974582.png`.

---

## ۳. قوانین طلایی و استانداردهای تثبیت‌شده (نقض نکن)
1. **تطابق دقیق پیکسل‌به‌پیکسل با PDF و خودارزیابی بصری قبل از تحویل:**
   - کاربر انتظار دارد صفحات دقیقاً مطابق با پروپوزال‌های PDF تاییدشده باشند (رنگ `#F1EDE8` عاجی، پس‌زمینه‌ی تیره Obsidian-Slate `#080B0F`–`#0C1015`، قاب‌های هشت‌ضلعیِ پخ‌خورده‌ی سه‌لایه با کانال فرورفته‌ی تیره، نوارهای مورب `SlantedHudMetricBar` با اعداد با حاشیه‌ی تیره، بدون کارت/دکمه پیش‌فرض Material).
   - **روش خودارزیابی بصری در محیط بدون امولاتور:** هنگام تغییر UI، می‌توان با تست Robolectric و `@GraphicsMode(GraphicsMode.Mode.NATIVE)` و `@Config(sdk = [36], qualifiers = "w800dp-h380dp-xhdpi")` روی `decorView` خروجی PNG (`1600×760`) گرفت، با `view_file` مستقیماً چک کرد و سپس فایل تست موقت خروجی عکس را پاک کرد تا کد تمیز بماند.
2. **قانون بدون اسپویل دفترچه کاوش:**
   - برای الواح کشف‌نشده فقط شماره و وضعیت قفل نمایش داده می‌شود (`لوح X • کشف‌نشده` و `رمزنگاری‌شده`) و نام محل کشف، عنوان واقعی لوح، نام منطقه‌های قفل‌شده و نیروی تهدید بعدی (`نیروی ناشناخته`) پیش از باز شدن هرگز لو داده نمی‌شوند.
3. **استفاده از `img_forest_menu_backdrop` به عنوان پس‌زمینه ثابت پشت پنجره‌های تمام‌صفحه** تا زمانی که صحنه ۳بعدی مجدداً به HUD متصل شود.
4. **حفظ ماژول‌های آفلاین + ابری آماده:**
   - بازی پیش‌فرض آفلاین با `GameRepository(context, cloudSyncEnabled = false)` و `SharedPreferences` (`LOCAL_USER_ID`) اجرا می‌شود.
   - فایل‌های `app/google-services.json`, `firestore.rules`, `FirestoreModels.kt`, `FirestoreErrorHandler.kt` و بخش ابری `GameRepository` برای فعال‌سازی آینده در تنظیمات حفظ شده‌اند.
5. **کسب اجازه قبل از ساخت هر فایل (حتی PDF) — الزامی:**
   - برای ساخت هر فایل جدیدی (فایل کد، PDF، تصویر یا سند) حتماً ابتدا از کاربر اجازه گرفته شود و بدون اجازه هیچ فایلی ساخته نشود.
6. **ظاهر HUD و رابط کاربری با نظر مستقیم کاربر:**
   - ظاهر HUD و صفحات جدید را خود کاربر مشخص می‌کند؛ قبل از تعیین جزئیات ظاهری توسط کاربر یا دریافت تایید او، طراحی جدید یا فایل پروپوزال ساخته نشود.

---

## ۴. وضعیت دقیق کدهای فعلی (به‌روزشده در ۲۰۲۶-۱۲-۱۱)
### ۱) HUD اصلی بازی (`GameHudScreen.kt` + `components/Hud*.kt`) — ✅
- `app/src/main/java/com/example/ui/GameHudScreen.kt` — نمایشگر HUD مینیمال مطابق `HUD_Main_Screen_Proposal.pdf` متصل به هاب ۵تب، دفترچه کاوش، تنظیمات (`onReturnToMainMenu` و `onReplayPrologue`) و نشان طلایی `VIP` متصل به تب ویژه فروشگاه.

### ۲) هاب تمام‌صفحه‌ی شخصیت و کوله‌پشتی (`CharacterBackpackHubScreen.kt`) — همه ۵ تب پیاده‌سازی‌شده ✅
- **`CRAFT` (`CraftBlueprintsPanel.kt`):** پنل کامل ساخت وسایل با جزئیات، شانس بحرانی، مواد لازم و مسیریابی `+` به فروشگاه.
- **`WORKSHOP` (`WorkbenchesListPanel.kt`):** فهرست کارگاه‌ها با ردیف ۵ اسلاتی هم‌تراز، دکمه ساخت و نمایش سطح نیاز.
- **`MISSIONS` (`MissionsPanel.kt`):** تب‌های «داستانی» و «روزانه»، پیگیری مأموریت و دریافت جایزه.
- **`SHOP` (`ShopPanel.kt` + `ShopPanelCards.kt`):** تب‌های «ویژه و VIP»، «بازارچه هوهو» با سقف خرید روزانه و «سکه و بسته‌ها».
- **`BACKPACK` (`CharacterAndBackpackPanels.kt` + `CharacterBackpackPrimitives.kt`):** شخصیت، تجهیزات، شبکه ۵×۵ کوله‌پشتی و اکشن‌های استفاده/تقسیم/حذف/افزایش فضا.

### ۳) تنظیمات و دفترچه کاوش تمام‌صفحه — پیاده‌سازی‌شده ✅
- **`SettingsPanelPage.kt` & `FullScreenSubPages.kt` (`FullScreenSettingsPage`):**
  - هدر راست‌چین با آیکون تنظیمات در لبه راست، اسلایدر تعاملی شفافیت HUD (`۴۵٪` تا `۱۰۰٪` با درجات مرجع)، سوییچ‌های پخ‌دار لرزش و ذرات محیطی، کارت پروفایل کاوشگر (حالت ذخیره محلی/همگام‌سازی ابری و آمار سطح/الواح)، بازپخش مقدمه، دکمه‌های شرطی «بازگشت به منوی اصلی» (هنگام ورود از HUD) و «خروج از حساب» (در حالت ابری)، و نوار پایینی یکپارچه شامل ذخیره‌ی خودکار و دکمه «بازگردانی به پیش‌فرض».
- **`ExplorerNotebookPage.kt`, `ExplorerNotebookSecondaryTabs.kt` & `FullScreenSubPages.kt` (`FullScreenExplorerNotebookPage`):**
  - سربرگ با آیکون کتاب، شمارنده‌ی الواح و نوار پیشرفت، و ۳ تب پخ‌دار:
    1. **«الواح باستانی»:** فهرست دسته‌بندی‌شده بر اساس پرده‌ها همراه اسکرول‌بار باریک + کارت مطالعه و «تحلیل میدانی پیکسل» + دکمه‌های `لوح قبلی` / `لوح بعدی` (کاملاً بدون اسپویل برای لوح‌ها و پرده‌های قفل).
    2. **«جهان و شخصیت‌ها»:** کارت‌های پیکسل، هوهو، نارنج و پرونده رمزنگاری‌شده‌ی «نیروی ناشناخته»، اطلس ۵ منطقه‌ی پالس خاموش (با ماسک `منطقه‌ی ناشناخته` برای مناطق بازنشده) و آرشیو ۳ صحنه‌ی مقدمه همراه دکمه‌ی فعال «بازبینی مقدمه».
    3. **«دانشنامه بقا»:** فیلترهای دسته‌بندی + شبکه‌ی ۳ستونه با آیکون‌های عاجی یکدست `CharacterBackpackItemGlyph` و نوار توضیحات کامل هر آیتم.

### ۴) داده‌ها و منطق بازی (`data/` و `game/` و `viewmodel/` و `scene3d/`)
- **`FirestoreModels.kt`, `GameRepository.kt`, `GameViewModel.kt`:** مدیریت ذخیره محلی/ابری، تنظیمات `GameUiSettings` (`hapticsEnabled`, `ambientParticles`, `hudOpacity`)، `returnToMainMenu()`, `replayPrologue()` و تمام منطق کوله‌پشتی، ساخت‌وساز، مأموریت‌ها و فروشگاه.
- **`scene3d/` & `app/src/main/assets/models/`:** موتور Google Filament `1.69.0` و فایل‌های `.glb` جنگل و حیات‌وحش روی پروژه آماده برای اتصال مجدد صحنه سه‌بعدی هستند.

---

## ۵. وضعیت آخرین بیلد و تست‌ها (تاییدشده)
- `compile_applet` و `./gradlew :app:testDebugUnitTest`: **موفق ✅** (شامل تست‌های Robolectric برای ساخت‌وساز، کارگاه، مأموریت‌ها، فروشگاه، تنظیمات و دفترچه کاوش بدون اسپویل).

---

## ۶. نقطه ادامه برای چت بعدی
**گام‌های پیش‌رو (با کسب اجازه قبل از تغییر):**
1. بازبینی و پولیش بصری احتمالی در اجرا (در صورت نیاز کاربر؛ از جمله به‌روزرسانی آیکون‌های اختصاصی یا ارتقای پنل تنظیمات).
2. اتصال مجدد صحنه‌ی سه‌بعدی `FilamentForestSceneView` زیر HUD و ادامه‌ی گام **۲-۳ نقشه راه** (سیستم ساخت‌وساز گریدمحور روی محیط بازی).
