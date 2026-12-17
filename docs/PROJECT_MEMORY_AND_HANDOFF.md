# حافظه و سند تحویل پروژه — بازی «پیکسل: پالسِ خاموش» (Pixel: Silent Pulse)

> **دستورالعمل برای چت جدید:**
> اگر کاربر این پروژه را در یک گفت‌وگوی تازه ادامه می‌دهد، **ابتدا این فایل و سند مرجع اصلی `/docs/Pixel_Silent_Pulse_Master_Design_Doc.md` (یا نسخه‌ی چاپی `/docs/Pixel_Silent_Pulse_Master_Design_Doc.pdf`) را مطالعه کن** تا کل تاریخچه، قوانین سخت‌گیرانه UI/UX، وضعیت واقعی بخش‌ها (کامل بودن HUD در برابر نیاز به بازسازی کامل اسپلش و مقدمه) و نقطه‌ی دقیق ادامه‌ی کار در ۳۶ مرحله‌ی اتمیک بدون هیچ افتی منتقل شود.

---

## ۱. هویت پروژه و تنظیمات پایه (تغییر نده)
- **نام نمایشی (App Name):** `پیکسل` (`app/src/main/res/values/strings.xml` و `metadata.json`)
- **عنوان کامل بازی:** پیکسل: پالسِ خاموش (Pixel: Silent Pulse)
- **استودیو سازنده:** `FG Studio` (نمایش لوگوی رسمی بدون پس‌زمینه استودیو در Splash Screen اولیه به مدت ۴ ثانیه همراه با ۳ بار پویش نورانی و بدون عبور با لمس)
- **Application ID:** `com.fgstudio.pixelgame` *(نام پکیج رسمی بازی برای انتشار در مایکت/بازار)*
- **Namespace:** `com.example`
- **جهت صفحه:** کاملاً افقی (`android:screenOrientation="sensorLandscape"` در `AndroidManifest.xml`)
- **پلتفرم فعلی:** Android (Kotlin + Jetpack Compose + Material 3 با تم سفارشی بازی)
- **فونت:** `VazirmatnFontFamily` (`vazirmatn.ttf` و `vazirmatn_bold.ttf` — RTL کامل برای متون فارسی همراه با چیدمان فیزیکی LTR برای جایگاه دقیق کنترلرها در HUD و پنل‌ها)
- **آیکون لانچر:** آیکون سفارشی Pixel نصب و پیکربندی شده است (`mipmap` + `ic_launcher_foreground.xml`).
- **نکته‌ی سازگاری Android Studio:** در `TitleMenuScreen.kt` الگوی `when` کامل (`GameFullScreenPage.CHARACTER_BACKPACK_HUB` و `NONE`) حفظ شده و کدهای قدیمی `AuthScreen` / `resolveDefaultWebClientId` در مرحله ۲ حذف شده‌اند؛ هرگز مستقیم به `R.string.default_web_client_id` ارجاع نده و `signingConfigs` یا `compileSdk`/`targetSdk`/`minSdk` را دست نزن.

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
9. `/docs/Main_Menu_Proposal.pdf` — مرجع تأییدشده و پیاده‌سازی‌شده **مرحله ۲ (منوی اصلی بازی — مدل ۱: دروازه‌ی دیده‌بان جنگل)**؛ ۲ صفحه، بدون کادر فصل و بدون سقف سطح/لوح/اقلیم.
10. `/docs/Pixel_Silent_Pulse_Master_Design_Doc.md` و `/docs/Pixel_Silent_Pulse_Master_Design_Doc.pdf` (**۳۵ صفحه**) — **سند جامع مرجع، معماری و نقشه‌راه اتمیک ۳۶ مرحله‌ای (v2.1)**؛ مرجع اصلی ادامه‌ی تولید.
11. `/docs/Pixel_Production_Roadmap.pdf` — نقشه راه اولیه (منسوخ‌شده/ادغام‌شده در سند جامع ۳۶ مرحله‌ای).
12. `/docs/Pixel_Game_Design_v8.pdf` و `/docs/Pixel_Storyline_Silent_Pulse.pdf` — طراحی بازی و داستان.
13. شیت‌های مرجع شخصیت در `/public/assets/aistudio/`: `Pixel_ReferenceSheet_120a0633.png`, `Narang_ReferenceSheet_60953b68.png`, `Hoho_ReferenceSheet_920639e8.png`, `FG_Studio_717aa9c7.jpg`, `PixelGame_Icon_06974582.png`.

---

## ۳. قوانین طلایی و استانداردهای تثبیت‌شده (نقض نکن)
1. **تطابق دقیق پیکسل‌به‌پیکسل با PDF و خودارزیابی بصری قبل از تحویل:**
   - کاربر انتظار دارد صفحات دقیقاً مطابق با پروپوزال‌های PDF تاییدشده باشند (رنگ `#F1EDE8` عاجی، پس‌زمینه‌ی تیره Obsidian-Slate `#080B0F`–`#0C1015`، قاب‌های هشت‌ضلعیِ پخ‌خورده‌ی سه‌لایه با کانال فرورفته‌ی تیره، نوارهای مورب `SlantedHudMetricBar` با اعداد با حاشیه‌ی تیره، بدون کارت/دکمه پیش‌فرض Material).
   - **روش خودارزیابی بصری در محیط بدون امولاتور:** هنگام تغییر UI، می‌توان با تست Robolectric و `@GraphicsMode(GraphicsMode.Mode.NATIVE)` و `@Config(sdk = [36], qualifiers = "w800dp-h380dp-xhdpi")` روی `decorView` خروجی PNG (`1600×760`) گرفت، با `view_file` مستقیماً چک کرد و سپس فایل تست موقت خروجی عکس را پاک کرد تا کد تمیز بماند.
2. **قانون بدون اسپویل دفترچه کاوش:**
   - برای الواح کشف‌نشده فقط شماره و وضعیت قفل نمایش داده می‌شود (`لوح X • کشف‌نشده` و `رمزنگاری‌شده`) و نام محل کشف، عنوان واقعی لوح، نام منطقه‌های قفل‌شده و نیروی تهدید بعدی (`نیروی ناشناخته`) پیش از باز شدن هرگز لو داده نمی‌شوند.
3. **استفاده از `img_forest_menu_backdrop` به عنوان پس‌زمینه ثابت پشت پنجره‌های تمام‌صفحه** تا زمانی که صحنه ۳بعدی مجدداً به HUD متصل شود.
4. **انتشار بومی، ذخیره آفلاین ۱۰۰٪ + بکاپ و ابر ضدتحریم (بدون گوگل‌پلی):**
   - بازی روی **مایکت (`Myket Billing SDK`)** (با واسط `StoreBillingAdapter` آماده‌ی **کافه‌بازار** در آینده) و با تبلیغات پاداشی اختیاری **`Tapsell SDK`** منتشر می‌شود.
   - هسته‌ی بازی در نسخه‌ی ۱.۰ کاملاً آفلاین با `SharedPreferences` و **فایل بکاپ رمزنگاری‌شده (`.pixel`)** کار می‌کند و رابط `CloudSaveProvider` برای سرور ابری ضدتحریم (`Appwrite / PocketBase` پس از درآمدزایی) در مرحله ۲۰ آماده می‌شود (بدون وابستگی به Google Sign-In/Firebase یا VPN).
   - پلاگین `google-services` در `app/build.gradle.kts` به‌دلیل تغییر نام پکیج به `com.fgstudio.pixelgame` و انتشار آفلاین در مایکت غیرفعال (کامنت) شده و فایل‌های باقیمانده (`app/google-services.json`, `firestore.rules`, `FirestoreModels.kt` و وابستگی‌های Firebase) تا پاک‌سازی رسمی در مراحل ۲۰ و ۳۵ فعلاً دست‌نخورده باقی می‌مانند.
5. **کسب اجازه قبل از ساخت هر فایل (حتی PDF) — الزامی:**
   - برای ساخت هر فایل جدیدی (فایل کد، PDF، تصویر یا سند) حتماً ابتدا از کاربر اجازه گرفته شود و بدون اجازه هیچ فایلی ساخته نشود.
6. **ظاهر HUD و رابط کاربری با نظر مستقیم کاربر:**
   - ظاهر HUD و صفحات جدید را خود کاربر مشخص می‌کند؛ قبل از تعیین جزئیات ظاهری توسط کاربر یا دریافت تایید او، طراحی جدید یا فایل پروپوزال ساخته نشود.

---

## ۴. وضعیت دقیق کدهای فعلی (به‌روزشده در ۲۰۲۶-۱۲-۱۶)
### ۰) وضعیت فاز ۰ (دروازه‌ی ورود، منو و مقدمه) — 🔨
- **اسپلش استودیو (`StudioSplashScreen.kt` + `FgStudioVectorLogo.kt`):** ✅ **تأییدشده در مرحله ۱** — با تم تله‌متری اسکن‌لاین، دارایی‌های رسمی و بدون پس‌زمینه‌ی استودیو (`fg_studio_icon.png`, `fg_studio_text.png`, `fg_studio_tagline.png` در `res/drawable-nodpi/`)، زمان‌بندی ۴ ثانیه‌ای، ۳ بار تکرار پویش نورانی و بدون عبور با لمس تکمیل و تأیید شد.
- **منوی شروع (`TitleMenuScreen.kt`):** ✅ **تکمیل و تأییدشده در مرحله ۲** — بازسازی کامل مطابق `/docs/Main_Menu_Proposal.pdf` (مدل ۱: «دروازه‌ی دیده‌بان جنگل») با `ChamferedHudSurface`، حذف کامل `AuthScreen` و ورود گوگل، حذف برچسب فصل و سقف‌های اسپویل‌کننده (بدون `/ ۱۰۰` و مجموع الواح/اقلیم‌ها)، نمایش کاراکتر پیکسل روی سکوی مداری، کارت کاوشگر با نوار XP، پنل فرماندهی و تست‌های کامل Robolectric.
- **مقدمه‌ی داستانی (`PrologueScreen.kt`):** ساختار فعلی **نیاز به بازسازی کامل دارد** (**مرحله ۳** سند جامع — گام بعدی در صف).

### ۱) HUD اصلی بازی (`GameHudScreen.kt` + `components/Hud*.kt`) — ✅ تنها بخش کامل در گیم‌پلی
- `app/src/main/java/com/example/ui/GameHudScreen.kt` — نمایشگر HUD مینیمال مطابق `HUD_Main_Screen_Proposal.pdf` **کامل و تاییدشده**؛ متصل به هاب ۵تب، دفترچه کاوش، تنظیمات (`onReturnToMainMenu` و `onReplayPrologue`) و نشان طلایی `VIP`، آماده‌ی اتصال به صحنه‌ی زنده سه‌بعدی در **مراحل ۴ تا ۱۰**.

### ۲) هاب تمام‌صفحه‌ی شخصیت و کوله‌پشتی (`CharacterBackpackHubScreen.kt`) — لایه UI ۵ تب پیاده‌سازی‌شده ✅
- **`CRAFT` (`CraftBlueprintsPanel.kt`):** پنل ساخت وسایل با جزئیات، شانس بحرانی، مواد لازم و مسیریابی `+` به فروشگاه.
- **`WORKSHOP` (`WorkbenchesListPanel.kt`):** فهرست کارگاه‌ها با ردیف ۵ اسلاتی هم‌تراز، دکمه ساخت و نمایش سطح نیاز.
- **`MISSIONS` (`MissionsPanel.kt`):** تب‌های «داستانی» و «روزانه»، پیگیری مأموریت و دریافت جایزه.
- **`SHOP` (`ShopPanel.kt` + `ShopPanelCards.kt`):** تب‌های «ویژه و VIP»، «بازارچه هوهو» با سقف خرید روزانه و «سکه و بسته‌ها».
- **`BACKPACK` (`CharacterAndBackpackPanels.kt` + `CharacterBackpackPrimitives.kt`):** شخصیت، تجهیزات، شبکه ۵×۵ کوله‌پشتی و اکشن‌های استفاده/تقسیم/حذف/افزایش فضا.
*(منطق زنده‌ی تایمر کارگاه‌ها، انبار مستقل هر پایگاه و اتصال فروشگاه واقعی در مراحل ۱۷ تا ۲۳ و ۳۵ کامل می‌شود.)*

### ۳) تنظیمات و دفترچه کاوش تمام‌صفحه — لایه UI پیاده‌سازی‌شده ✅
- **`SettingsPanelPage.kt` & `FullScreenSubPages.kt` (`FullScreenSettingsPage`):** هدر راست‌چین، اسلایدر شفافیت HUD (`۴۵٪` تا `۱۰۰٪`)، سوییچ‌های لرزش و ذرات، کارت کاوشگر، بازپخش مقدمه، بازگشت به منوی اصلی و بازگردانی به پیش‌فرض.
- **`ExplorerNotebookPage.kt`, `ExplorerNotebookSecondaryTabs.kt` & `FullScreenSubPages.kt`:** ۳ تب «الواح باستانی»، «جهان و شخصیت‌ها» و «دانشنامه بقا» با قانون قطعی **بدون اسپویل**.

### ۴) داده‌ها و منطق بازی (`data/` و `game/` و `viewmodel/` و `scene3d/`)
- **`FirestoreModels.kt`, `GameRepository.kt`, `GameItemCatalog.kt`, `GameViewModel.kt`:** آماده؛ نیازمند هم‌ترازی با تصمیم‌های قطعی نسخه `۲.۱` در مراحل آتی طبق سند جامع: دوام سنگی `۹۰` و **حذف کامل داس (`stone_sickle`)** در مرحله ۸/۱۳، برداشت `۱` واحد سنگ/چخماق/شاخه و `۲` واحد الیاف با دست در مرحله ۹، تفکیک `ریسمان (۳ الیاف)` از `طناب (۳ ریسمان)` در مرحله ۹/۱۷، منحنی ۴فازه‌ی XP تا **`لول ۱۰۰`** (`100` ← `~1.57M`) و اسکیل جان `+۳`/لول پیکسل و `+۴٪`/لول دشمن در مراحل ۹ و ۱۲.
- **`scene3d/` & `app/src/main/assets/models/`:** موتور Google Filament `1.69.0` و فایل‌های `.glb` جنگل و حیات‌وحش روی پروژه آماده برای اتصال در مراحل ۴ به بعد.

---

## ۵. وضعیت آخرین بیلد و تست‌ها (تاییدشده)
- `compile_applet` و `./gradlew :app:testDebugUnitTest`: **موفق ✅**
- مستندات جامع ۳۶ مرحله‌ای (`v2.1`): `/docs/Pixel_Silent_Pulse_Master_Design_Doc.md` و `/docs/Pixel_Silent_Pulse_Master_Design_Doc.pdf` (**۳۵ صفحه**).

---

## ۶. نقطه ادامه برای چت بعدی
**مرحله فعلی در صف (با کسب اجازه قبل از هر کدنویسی یا فایل پروپوزال جدید):**
1. **مرحله ۱ (فاز ۰):** ✅ **تکمیل و تأییدشده** — اسپلش استودیو (`FG Studio`) با ۴ ثانیه، ۳ پویش نورانی و بدون عبور با لمس نهایی شد.
2. **مرحله ۲ (فاز ۰):** ✅ **تکمیل و تأییدشده** — منوی اصلی در `TitleMenuScreen.kt` مطابق `/docs/Main_Menu_Proposal.pdf` (مدل ۱: «دروازه‌ی دیده‌بان جنگل» بدون کادر فصل و بدون سقف آمار) بازسازی شد، `AuthScreen` حذف گردید و تست‌های Robolectric و بیلد تأیید شدند.
3. **مرحله ۳ (فاز ۰ — گام بعدی در صف):** بازسازی کامل **مقدمه‌ی ۳پرده‌ای داستانی (`PrologueScreen.kt`)**.
4. **مرحله ۴ به بعد (فاز ۱ تا ۵):** اتصال صحنه‌ی سه‌بعدی `FilamentForestSceneView` زیر HUD کامل فعلی و پیشروی گام‌به‌گام تا مرحله ۳۶.
