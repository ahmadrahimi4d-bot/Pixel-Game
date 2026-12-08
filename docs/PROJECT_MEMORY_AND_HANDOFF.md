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
3. `/docs/Pixel_Production_Roadmap.pdf` — نقشه راه فازبندی ۱۳ گام تولید.
4. `/docs/Pixel_Game_Design_v8.pdf` و `/docs/Pixel_Storyline_Silent_Pulse.pdf` — طراحی بازی و داستان.
5. شیت‌های مرجع شخصیت در `/public/assets/aistudio/`: `Pixel_ReferenceSheet_120a0633.png`, `Narang_ReferenceSheet_60953b68.png`, `Hoho_ReferenceSheet_920639e8.png`, `FG_Studio_717aa9c7.jpg`, `PixelGame_Icon_06974582.png`.

---

## ۳. قوانین طلایی و استانداردهای تثبیت‌شده (نقض نکن)
1. **تطابق دقیق پیکسل‌به‌پیکسل با PDF و خودارزیابی بصری قبل از تحویل:**
   - کاربر انتظار دارد صفحات دقیقاً مطابق با پروپوزال‌های PDF تاییدشده باشند (رنگ `#F1EDE8` عاجی، پس‌زمینه‌ی تیره Obsidian-Slate `#080B0F`–`#0C1015`، قاب‌های هشت‌ضلعیِ پخ‌خورده‌ی سه‌لایه با کانال فرورفته‌ی تیره، نوارهای مورب `SlantedHudMetricBar` با اعداد با حاشیه‌ی تیره، بدون کارت/دکمه پیش‌فرض Material).
   - **روش خودارزیابی بصری در محیط بدون امولاتور:** هنگام تغییر UI، می‌توان با تست Robolectric و `@GraphicsMode(GraphicsMode.Mode.NATIVE)` و `@Config(sdk = [36], qualifiers = "w800dp-h380dp-xhdpi")` روی `decorView` خروجی PNG (`1600×760`) گرفت، با `view_file` مستقیماً چک کرد و سپس فایل تست موقت خروجی عکس را پاک کرد تا کد تمیز بماند.
2. **استفاده از `img_forest_menu_backdrop` به عنوان پس‌زمینه ثابت پشت پنجره‌های تمام‌صفحه** تا زمانی که صحنه ۳بعدی مجدداً به HUD متصل شود.
3. **حفظ ماژول‌های آفلاین + ابری آماده:**
   - بازی پیش‌فرض آفلاین با `GameRepository(context, cloudSyncEnabled = false)` و `SharedPreferences` (`LOCAL_USER_ID`) اجرا می‌شود.
   - فایل‌های `app/google-services.json`, `firestore.rules`, `FirestoreModels.kt`, `FirestoreErrorHandler.kt` و بخش ابری `GameRepository` برای فعال‌سازی آینده در تنظیمات حفظ شده‌اند.

---

## ۴. وضعیت دقیق کدهای فعلی (به‌روزشده در ۲۰۲۶-۱۲-۰۶)
### ۱) HUD اصلی بازی (`GameHudScreen.kt` + `components/Hud*.kt`) — بازطراحی مینیمال `#F1EDE8` ✅
- `app/src/main/java/com/example/ui/GameHudScreen.kt` — نمایشگر HUD مینیمال مطابق `HUD_Main_Screen_Proposal.pdf`:
  - بالا-چپ (`HudPlayerStatusCluster`): نوار سلامت قرمز مورب، نوار باریک XP سفید، عدد سطح.
  - بالا-وسط (`HudTargetHealthBar`): نوار سلامت هدف پویا.
  - بالا-راست: نشان طلایی `VIP` (`HudVipBadge`)، رادار (`HudRadarMinimap`) و آیکون تنظیمات.
  - میانه-چپ: دفترچه کاوشگر (`EXPLORER_NOTEBOOK`) و مأموریت‌ها (`MISSIONS` -> باز شدن `CharacterBackpackHubScreen` در تب مأموریت‌ها).
  - میانه-راست: گرید ایزومتریک طراحی و کارگاه (`WORKSHOP`).
  - پایین-چپ: دکمه `Auto` و جوی‌استیک (`HudPixelJoystick`).
  - پایین-راست: آیکون‌های فروشگاه (`SHOP`)، ساخت‌وساز (`CRAFT`)، کوله‌پشتی (`BACKPACK`) و کلاستر اکشن (`HudActionCluster`).

### ۲) هاب تمام‌صفحه‌ی شخصیت و کوله‌پشتی (`CharacterBackpackHubScreen.kt`) — منطبق با صفحه ۱ PDF ✅
- **`app/src/main/java/com/example/ui/CharacterBackpackHubScreen.kt`**:
  - تمام‌صفحه روی `img_forest_menu_backdrop` با لایه تاریک `Color(0xDC080B0F) -> Color(0xE806080B)`.
  - ریل عمودی سمت چپ (`47.dp`): دکمه بستن `X` (`ic_cb_close` بدون خط جداکننده افقی زیرش) + ۵ تب عمودی (`کوله‌پشتی`، `ساخت وسایل`، `ساخت کارگاه`، `مأموریت‌ها`، `فروشگاه`)؛ تب فعال با قاب پخ‌خورده سه‌لایه و الماس سفید هم‌تراز روی خط جداکننده‌ی عمودی.
  - پیام اعلان (`hub_feedback_pill`) فقط در رویدادهای واقعی (خانه قفل، استفاده، تقسیم، حذف، افزایش فضا، مرتب‌سازی) و در `top = 34.dp` زیر ردیف هدر ظاهر می‌شود تا نام «پیکسل» و کپسول سکه را نپوشاند.
  - پشتیبانی از پنجره ویرایش نام بازیکن (`PlayerRenameOverlay`) با لمس نام «پیکسل» یا آیکون مداد (`ic_cb_pencil`).
  - *تب‌های غیر از کوله‌پشتی (`CRAFT`, `WORKSHOP`, `MISSIONS`, `SHOP`) فعلاً دارای `HubTabStagePlaceholder` تمیز و دکمه بازگشت هستند و طراحی اختصاصی صفحات ۲ به بعد PDF برای آن‌ها در گام‌های بعدی انجام می‌شود.*
- **`app/src/main/java/com/example/ui/CharacterAndBackpackPanels.kt`**:
  - **پنل چپ (شخصیت):** هدر (`سطح ۵` در چپ، `پیکسل` + مداد در راست)، نوار سلامت قرمز مورب (`۷۸ / ۱۰۰`) + نوار باریک XP، ۳ جایگاه ابزار چپ (`49.dp`) + محفظه تیره مرکزی نمایش شخصیت با نور پس‌زمینه نرم (بدون برش دایره‌ای)، تصویر `img_pixel_character.png` (`0.90f` ارتفاع) روی تصویر پایه مداری اختصاصی `ui_cb_pedestal_robot.png` + ۲ جایگاه سلاح راست، و دو نوار پایین انرژی (`۸۴ / ۱۰۰`) و روغن (`۶۲ / ۱۰۰`).
  - **پنل راست (کوله‌پشتی):** هدر (کپسول تکی سکه با `ic_coin_fg_silver` و عدد `۲۴۰` در چپ + عنوان `کوله‌پشتی` و آیکون مرتب‌سازی `ic_cb_sort` معکوس در راست)، شبکه ۵×۵ با خانه‌های مربعی دقیق ۱:۱ هم‌عرض با هدر و دکمه‌های پایین (۱۰ خانه قفل‌گشایی‌شده + ۱۵ خانه قفل‌شده مشکی مطلق)، و ۴ دکمه اکشن پایین (`افزایش فضا | پاک کردن | تقسیم | استفاده` با ارتفاع `29.dp` و تصاویر `ui_cb_btn_active.png` و `ui_cb_btn_standard.png`).
- **`app/src/main/java/com/example/ui/components/CharacterBackpackPrimitives.kt`**:
  - پیاده‌سازی `CharacterBackpackSlotBox` با تصاویر اختصاصی `res/drawable/` (`ui_cb_slot_unlocked.png`، `ui_cb_slot_selected.png`، `ui_cb_slot_locked.png`) و `BackpackActionButton` با `ui_cb_btn_active.png` / `ui_cb_btn_standard.png`، به همراه `ChamferedHudSurface`، `SlantedHudMetricBar` با اعداد خط‌دورگیری‌شده (`HudOutlinedText`) و `CharacterBackpackItemGlyph`. (تب فعال ریل عمودی چپ نیز از `ui_cb_slot_selected.png` استفاده می‌کند.)
- **`app/src/main/java/com/example/ui/FullScreenSubPages.kt`**:
  - صفحات تمام‌صفحه دفترچه کاوشگر (`FullScreenExplorerNotebookPage`) و تنظیمات (`FullScreenSettingsPage` شامل سوییچ لرزش، ذرات محیطی، شفافیت HUD و بازپخش مقدمه).

### ۳) داده‌ها و منطق بازی (`data/` و `game/` و `viewmodel/` و `scene3d/`)
- **`FirestoreModels.kt` & `GameRepository.kt`:**
  - مقادیر پایه فعلی مطابق PDF با مهاجرت یک‌باره `KEY_PDF_BASELINE_STATS_V1`: `level = 5L`, `xp = 140L`, `hp = 78.0`, `maxHp = 100.0`, `energy = 84.0`, `maxEnergy = 100.0`, `oil = 62.0`, `coins = 240L`.
  - شروع بازی تازه در `ensureInitialProfile`: سلاح `wooden_club` در جایگاه سلاح ۰ (`slottedWeaponSlots`) قرار دارد؛ جایگاه‌های ابزار و کوله‌پشتی در شروع خالی هستند و هنگام جمع‌آوری/ساخت پر می‌شوند.
- **`GameViewModel.kt`:** مدیریت کامل `slotEquipmentItem`, `unslotEquipmentItem`, `moveBackpackItem`, `expandBackpackCapacity`, `renamePlayer`, `sortBackpackInventory`, `splitBackpackSlot`, `deleteBackpackEntry`, `useBackpackEntry` و چرخه‌ی گیم‌پلی/مأموریت.
- **`scene3d/` & `app/src/main/assets/models/`:** موتور Google Filament `1.69.0` و فایل‌های `.glb` جنگل و حیات‌وحش روی پروژه باقی مانده‌اند و برای اتصال مجدد مرحله صحنه سه‌بعدی آماده هستند.

---

## ۵. وضعیت آخرین بیلد و تست‌ها (تاییدشده)
- `compile_applet`: **موفق ✅** (`Build succeeded - the applet is compiled`)
- `gradle :app:testDebugUnitTest`: **موفق ✅** (`BUILD SUCCESSFUL` — شامل تست‌های `ExampleRobolectricTest`)
- خروجی بصری `CharacterBackpackHubScreen` در هر دو حالت پیش‌فرض و خانه‌های پر/انتخاب‌شده با Robolectric Native Graphics (`1600×760`) رندر و با `/public/assets/aistudio/image_fd083099.png` مقایسه و همسان‌سازی شده است.

---

## ۶. نقطه ادامه برای چت بعدی
در چت بعدی طبق دستور کاربر یکی از مسیرهای زیر ادامه داده می‌شود:
1. طراحی و پیاده‌سازی صفحات اختصاصی سایر تب‌های هاب طبق PDFهای پروژه:
   - تب **ساخت وسایل (`CRAFT`)**
   - تب **ساخت کارگاه (`WORKSHOP`)**
   - تب **مأموریت‌ها (`MISSIONS`)**
   - تب **فروشگاه (`SHOP`)**
2. یا اتصال مجدد صحنه‌ی سه‌بعدی `FilamentForestSceneView` زیر HUD مینیمال جدید و ادامه‌ی گام **۲-۳ نقشه راه** (سیستم ساخت‌وساز گریدمحور).
