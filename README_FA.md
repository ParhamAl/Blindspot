<div align="center">

<img src="assets/blindspot-banner.jpg" alt="Blindspot — پلاگین متن‌باز ضد X-Ray، ESP و Freecam" width="100%" />

<h3>🛡️ پلاگین همه‌کاره ضد X-Ray، ESP و Freecam — کاملاً متن‌باز، بدون DRM و آفلاین</h3>

سازگار با **CraftBukkit · Bukkit · Spigot · Paper · Purpur · Leaf · Folia**

<br />

[![Release](https://img.shields.io/github/v/release/ParhamAl/Blindspot?style=for-the-badge&labelColor=0f172a&color=06b6d4&label=Release)](https://github.com/ParhamAl/Blindspot/releases/latest)
[![Build & Test](https://img.shields.io/github/actions/workflow/status/ParhamAl/Blindspot/build.yml?style=for-the-badge&labelColor=0f172a&color=10b981&label=CI)](https://github.com/ParhamAl/Blindspot/actions/workflows/build.yml)
![Tests Passing](https://img.shields.io/badge/Tests-32%2F32%20Passing-14b8a6?style=for-the-badge&labelColor=0f172a)
![Zero DRM](https://img.shields.io/badge/DRM-Zero%20%C2%B7%20Offline-8b5cf6?style=for-the-badge&labelColor=0f172a)

![Minecraft](https://img.shields.io/badge/Minecraft-1.16.5%20--%2026.x-6366f1?style=for-the-badge&labelColor=0f172a&logo=minecraft&logoColor=white)
![Java 8+ Bytecode](https://img.shields.io/badge/Bytecode-Java%208%2B-f59e0b?style=for-the-badge&labelColor=0f172a&logo=openjdk&logoColor=white)
![PacketEvents Bundled](https://img.shields.io/badge/PacketEvents-Bundled-0ea5e9?style=for-the-badge&labelColor=0f172a)
[![AGPL-3.0 License](https://img.shields.io/badge/License-AGPL--3.0-f43f5e?style=for-the-badge&labelColor=0f172a)](LICENSE)

<br />

[![English](https://img.shields.io/badge/Lang-English-0ea5e9?style=flat-square&labelColor=0f172a)](README.md)
[![Persian](https://img.shields.io/badge/Lang-Persian%20(FA)-10b981?style=flat-square&labelColor=0f172a)](README_FA.md)
[![Download v1.0.5](https://img.shields.io/badge/Download-v1.0.5%20JAR-8b5cf6?style=flat-square&labelColor=0f172a&logo=github)](https://github.com/ParhamAl/Blindspot/releases/latest)
[![Changelog](https://img.shields.io/badge/Changelog-v1.0.5-06b6d4?style=flat-square&labelColor=0f172a)](CHANGELOG.md)
[![Report Bug](https://img.shields.io/badge/Report-Bug-f43f5e?style=flat-square&labelColor=0f172a)](https://github.com/ParhamAl/Blindspot/issues/new?template=bug_report.md)
[![Request Feature](https://img.shields.io/badge/Request-Feature-f59e0b?style=flat-square&labelColor=0f172a)](https://github.com/ParhamAl/Blindspot/issues/new?template=feature_request.md)

</div>

---

<div dir="rtl">

## ✨ چرا Blindspot؟

پلاگین **Blindspot** یک افزونه امنیتی همه‌کاره و متن‌باز در قالب یک فایل JAR است که در سطح پکت جلوی **تکسچرپک و مودهای X-Ray، غاریاب (Cave Finder)، چست/ماب/پلیر ESP، فری‌کم (Freecam) و نشت اطلاعات** را می‌گیرد — کاملاً **بدون DRM، بدون لودر آنلاین، بدون آپدیت خودکار مخفی و بدون تله‌متری**.

- **۱۰۰٪ متن‌باز (AGPL-3.0) و کاملاً آفلاین** — بدون هیچ درخواست اینترنتی، بدون سرور لایسنس و بدون مشکل Cloudflare هنگام استارت سرور.
- **پشتیبانی همگانی از هسته‌ها و نسخه‌ها** — کامپایل‌شده روی `spigot-api:1.16.5-R0.1-SNAPSHOT` با بایت‌کد **Java 8 (`major version 52`)** برای اجرای یکپارچه روی **CraftBukkit، Bukkit، Spigot، Paper، Purpur، Leaf و Folia** از **1.16.5 تا 1.21+**.
- **باندل و ایزوله‌سازی کامل PacketEvents و FoliaLib** — بدون نیاز به نصب پلاگین اضافی و بدون تداخل با `PacketEvents.jar` خارجی روی سرور.
- **مهندسی ضد Ghost Block** — استفاده از epoch چانک، تأیید ارسال چانک، اصلاح فوری `DigValidator`، قابلیت `sticky-reveal` و تأخیر بستن غار (`strict-close-delay-ms`).
- **Anti-ESP برگشت‌پذیر و امن برای Vanish** — استفاده از `hidePlayer`/`showPlayer` (و `hideEntity`/`showEntity` روی 1.18+) فقط برای انتیتی‌هایی که خود Blindspot مخفی کرده است؛ بنابراین بازیکنان/ماب‌ها هنگام بازگشت به خط دید با آرمور و نام کامل دوباره ظاهر می‌شوند و **استف‌های vanishشده هرگز لو نمی‌روند**.
- **ارتفاع دنیای پویا و کش هوشمند بلاک‌ها** — پشتیبانی کامل از `0..256` (نسخه 1.16) و `-64..320+` (نسخه‌های 1.17+) همراه با کش پویای `BlockStateCache`.
- **زبان فارسی و انگلیسی داخلی** — فایل‌های پیام ماژولار در `plugins/Blindspot/messages/`.

---

## 📊 مقایسه با گزینه‌های دیگر

| قابلیت | Anti-Xray داخلی Paper | پلاگین‌های تجاری لودردار | Blindspot (AGPL-3.0) |
| :--- | :---: | :---: | :---: |
| **لایسنس و قفل (DRM)** | آزاد (Paper) | لودر آنلاین + لایسنس | **۱۰۰٪ AGPL-3.0 و بدون DRM** |
| **اجرای آفلاین** | بله | با قطعی API/Cloudflare مشکل دارد | **همیشه آفلاین بالا می‌آید** |
| **امنیت آپدیت خودکار** | — | معمولاً پیش‌فرض روشن | **پیش‌فرض خاموش** |
| **ساختار پوشه در لینوکس** | — | دو پوشه با حروف کوچک/بزرگ | **فقط یک پوشه `plugins/Blindspot/`** |
| **تنظیم پیش‌فرض OP** | — | `op-bypass: true` (سردرگم‌کننده در تست) | **`op-bypass: false` به‌صورت پیش‌فرض** |
| **Anti-Xray با خط دید** | خیر (بدون LOS) | بله | **بله (3D DDA + AUTO + تطبیق سنگ کناری)** |
| **Anti-Freecam** | خیر | بله | **بله (بازشدن خودکار غار هنگام پایین‌رفتن)** |
| **Anti-ESP برگشت‌پذیر** | خیر | بله | **بله (امن برای Vanish + Combat Grace)** |
| **پشتیبانی Folia** | بله | بله | **بله (`FoliaLib` ایزوله‌شده)** |
| **پشتیبانی `1.16.5 – 1.21+` در یک JAR** | وابسته به نسخه | اکثراً فقط `1.21+` | **بله (بایت‌کد Java 8)** |
| **زبان فارسی داخلی** | — | خیر | **بله (`en` و `fa`)** |

---

## 🧩 ماژول‌های اصلی محافظت

| ماژول | امکانات کلیدی |
| :--- | :--- |
| **⛏️ ضد X-Ray** | مخفی‌سازی سنگ‌های معدن، فضاهای ذخیره‌سازی (چست، بشکه، شالکر، هاپر، کرفتر، کاپر چست)، اسپانر، رداستون، میزهای کار، بلاک‌های کاستوم و skybaseها (`Y >= 256`). مجهز به ری‌کست ۳بعدی DDA، پیش‌بینی حرکت، باز شدن یکجای رگه معدن، `sticky-reveal`، نمایش با کلیک راست و `DigValidator`. |
| **👁️ ضد Freecam** | تنظیم **Hide Level** برای هر دنیا (پیش‌فرض `Y=16`)، پرکردن فضاهای عمیق خارج از محدوده واقعی بدن بازیکن و **بازکردن مجدد و روان غارها** هنگام پایین‌رفتن با `strict-close-delay-ms: 10000` و پشتیبانی کامل از شنا/خزیدن/گلاید. سازنده پک اختیاری `ShaderPackServer` (پیش‌فرض خاموش). |
| **🧱 ضد ESP** | بررسی خط دید چندنقطه‌ای (سر، میانه و پا + padding هیت‌باکس) با اسکن پلکانی (`12`/`32`/`128`)، **۶۰ ثانیه Combat Grace**، استثنای **Glowing**، محدودیت دید در **Blindness/Darkness**، احترام به vanish و بازگردانی کامل هنگام disable. |
| **🔇 جلوگیری از نشت اطلاعات** | مسدودکردن صداها، پارتیکل‌ها، انفجارها، تجهیزات از راه دور و انیمیشن برداشتن آیتم پشت دیوار. دارای **SeedVeil** (مخفی‌کردن hashed seed)، **گمراه‌کردن `/locate`** و ارسال کدهای fair-play برای **Xaero's / VoxelMap**. |
| **🪤 تله‌ها و تشخیص تقلب** | تله‌های مجازی سنگ معدن و چست در هر چانک، پوشه قالب‌های بیس فیک (`bases/` با پشتیبانی `.schem/.litematic/.nbt`)، امتیازدهی مشکوک، آمار **z-score**، هشدار نرخ استخراج ۵ دقیقه‌ای، بلک‌لیست برند کلاینت و چک‌های reach (با ردکردن خودکار Bedrock). |
| **📣 هشدارها و پنل وب** | هشدار لحظه‌ای برای ادمین‌ها، تاریخچه تخلف‌ها، وب‌هوک ناهمزمان **Discord** (بچ‌کردن تا ۱۰ embed)، مجازات خودکار **پیش‌فرض خاموش** و پنل وب اختیاری با توکن (`127.0.0.1`). |
| **🔌 یکپارچه‌سازی‌ها** | پشتیبانی اختیاری از `PlaceholderAPI`، `Geyser/Floodgate` و `WorldEdit/FAWE` (با هوک تأخیری امن پس از لود پلاگین‌های `POSTWORLD`). |

---

## ⌨️ دستورات و پرمیشن‌ها

دستور اصلی: `/blindspot` (نام‌های مستعار: `/bs`، `/antixray`)

<details open>
<summary><strong>🛡️ دستورات مدیریت و بررسی</strong></summary>

| دستور | پرمیشن | توضیح |
| :--- | :--- | :--- |
| `/bs help` | `blindspot.command` | نمایش راهنمای دستورات |
| `/bs reload` | `blindspot.reload` | بارگذاری مجدد و امن تمام ۵ فایل کانفیگ |
| `/bs on \| off` | `blindspot.command` | روشن/خاموش‌کردن لحظه‌ای محافظت |
| `/bs menu` | `blindspot.command` | باز کردن منوی گرافیکی مدیریت |
| `/bs stats` | `blindspot.command` | نمایش وضعیت نسخه، TPS، تردها و تعداد چانک‌ها |
| `/bs score <player>` | `blindspot.command` | مشاهده امتیاز مشکوک بودن و تعداد تخلف‌ها |
| `/bs violations <player>` | `blindspot.violations` | نمایش تخلف‌های اخیر با دنیا و مختصات |
| `/bs clear <player>` | `blindspot.violations.clear` | پاک‌کردن تخلف‌ها و امتیاز بازیکن |
| `/bs bypass [player]` | `blindspot.command` | تغییر وضعیت بایپس دستی |
| `/bs togglereveal <category>` | `blindspot.command` | تغییر حالت نمایش موقت دسته‌ها (`ores`, `storage`, `spawners`, `redstone`, `workstations`, `structures`, `caves`, `freecam`, `all`) |
| `/bs alerts` | `blindspot.alerts` | روشن/خاموش‌کردن هشدارهای ادمین |
| `/bs debug [player]` | `blindspot.command` | نمایش دقیق وضعیت محافظت بازیکن |
| `/bs why [player]` | `blindspot.command` | توضیح علت فعال یا رد شدن محافظت |
| `/bs testmode` | `blindspot.command` | خاموش‌کردن موقت بایپس خودتان برای تست |
| `/bs preview` | `blindspot.command` | تغییر حالت پیش‌نمایش دید چیتر |
| `/bs detections` | `blindspot.command` | باز کردن منوی تشخیص برند کلاینت‌ها |
| `/bs bases` | `blindspot.command` | نمایش قالب‌های بیس فیک موجود در `bases/` |
| `/bs panel` | `blindspot.panel` | نمایش آدرس و توکن پنل وب داخلی |

</details>

---

## 🏷️ پلیس‌هولدرهای PlaceholderAPI

| پلیس‌هولدر | خروجی |
| :--- | :--- |
| `%blindspot_score%` | امتیاز مشکوک بودن (یک رقم اعشار) |
| `%blindspot_score_int%` | امتیاز صحیح |
| `%blindspot_level%` / `%blindspot_confidence%` | `CLEAN` / `LOW` / `MEDIUM` / `HIGH` |
| `%blindspot_violations%` | تعداد تخلف‌های ثبت‌شده |
| `%blindspot_alerts%` | `on` یا `off` |
| `%blindspot_tps%` | مقدار TPS نمونه‌برداری‌شده |

---

## 🚀 نصب سریع و بیلد از سورس

### پیش‌نیازها
- **Java 17+** برای بیلد از سورس (فایل JAR نهایی با بایت‌کد **Java 8** برای سرورهای `1.16.5 – 1.21+` ساخته می‌شود)
- **بدون نیاز به هیچ پلاگین اجباری** — `PacketEvents 2.14.0` و `FoliaLib 0.5.1` داخل JAR ایزوله شده‌اند.

### نصب روی سرور
1. فایل `Blindspot-1.0.0.jar` را از **[آخرین نسخه (Release)](https://github.com/ParhamAl/Blindspot/releases/latest)** دانلود کنید.
2. فایل را داخل پوشه `plugins/` سرور قرار دهید.
3. سرور را یک بار اجرا کنید تا تمام ۵ فایل کانفیگ و فایل‌های زبان `en.yml` و `fa.yml` ساخته شوند.
4. لیست `enabled-worlds` در `config.yml` را بررسی کرده و Anti-Xray داخلی Paper/Spigot را خاموش کنید تا چانک‌ها دوبار پردازش نشوند.
5. برای تست واقعی، با یک اکانت غیرادمین (یا با دستور `/bs testmode`) وارد شوید.

### بیلد از سورس

</div>

<div dir="ltr">

```bash
git clone https://github.com/ParhamAl/Blindspot.git
cd Blindspot
./gradlew build
```

</div>

<div dir="rtl">

خروجی نهایی در مسیر `build/libs/Blindspot-1.0.0.jar` ساخته می‌شود.

> **نکته ویندوز:** هنگام کلون‌کردن روی ویندوز، از قرار دادن پروژه داخل پوشه‌ای که کاراکتر `&` در نامش دارد خودداری کنید (چون `cmd.exe` روی `&` دستور را قطع می‌کند).

</div>

---

<div align="center">

<p>
  <a href="CHANGELOG.md">تاریخچه تغییرات (CHANGELOG)</a> · <a href="CONTRIBUTING.md">راهنمای مشارکت (CONTRIBUTING)</a> · <a href="SECURITY.md">سیاست امنیتی (SECURITY)</a> · <a href="LICENSE">لایسنس AGPL-3.0</a>
</p>

<br />

⭐ **اگر این پروژه به کارتان آمد، با دادن ستاره (Star) از آن حمایت کنید!**

</div>
