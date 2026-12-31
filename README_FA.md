<div align="center">

<img src="assets/blindspot-banner.jpg" alt="Blindspot — پلاگین متن‌باز ضد X-Ray، ESP و Freecam" width="100%" />

<h3>🛡️ پلاگین همه‌کاره ضد X-Ray، ESP و Freecam — کاملاً متن‌باز، بدون DRM و آفلاین</h3>

سازگار با **CraftBukkit · Bukkit · Spigot · Paper · Purpur · Leaf · Folia**

<br />

[![Release](https://img.shields.io/github/v/release/ParhamAl/Blindspot?style=for-the-badge&labelColor=0f172a&color=06b6d4&label=Release)](https://github.com/ParhamAl/Blindspot/releases/latest)
[![Build & Test](https://img.shields.io/github/actions/workflow/status/ParhamAl/Blindspot/build.yml?style=for-the-badge&labelColor=0f172a&color=10b981&label=CI)](https://github.com/ParhamAl/Blindspot/actions/workflows/build.yml)
![Tests Passing](https://img.shields.io/badge/Tests-40%2F40%20Passing-14b8a6?style=for-the-badge&labelColor=0f172a)
![Zero DRM](https://img.shields.io/badge/DRM-Zero%20%C2%B7%20Offline-8b5cf6?style=for-the-badge&labelColor=0f172a)

![Minecraft](https://img.shields.io/badge/Minecraft-1.16.5%20--%2026.x-6366f1?style=for-the-badge&labelColor=0f172a&logo=minecraft&logoColor=white)
![Java 8+ Bytecode](https://img.shields.io/badge/Bytecode-Java%208%2B-f59e0b?style=for-the-badge&labelColor=0f172a&logo=openjdk&logoColor=white)
![PacketEvents Bundled](https://img.shields.io/badge/PacketEvents-Bundled-0ea5e9?style=for-the-badge&labelColor=0f172a)
[![AGPL-3.0 License](https://img.shields.io/badge/License-AGPL--3.0-f43f5e?style=for-the-badge&labelColor=0f172a)](LICENSE)

<br />

[![English](https://img.shields.io/badge/Lang-English-0ea5e9?style=flat-square&labelColor=0f172a)](README.md)
[![Persian](https://img.shields.io/badge/Lang-Persian%20(FA)-10b981?style=flat-square&labelColor=0f172a)](README_FA.md)
[![Download v1.0.7](https://img.shields.io/badge/Download-v1.0.7%20JAR-8b5cf6?style=flat-square&labelColor=0f172a&logo=github)](https://github.com/ParhamAl/Blindspot/releases/latest)
[![Changelog](https://img.shields.io/badge/Changelog-v1.0.7-06b6d4?style=flat-square&labelColor=0f172a)](CHANGELOG.md)
[![Report Bug](https://img.shields.io/badge/Report-Bug-f43f5e?style=flat-square&labelColor=0f172a)](https://github.com/ParhamAl/Blindspot/issues/new?template=bug_report.md)
[![Request Feature](https://img.shields.io/badge/Request-Feature-f59e0b?style=flat-square&labelColor=0f172a)](https://github.com/ParhamAl/Blindspot/issues/new?template=feature_request.md)

<br />

[معرفی](#-چرا-blindspot) · [نحوه عملکرد](#-نحوه-عملکرد-پلاگین) · [ماژول‌ها](#-ماژول‌های-اصلی-محافظت) · [حالت‌های Freecam](#-حالت‌های-anti-freecam-در-غار) · [آلرت‌ها](#-سیستم-آلرت-ادمین-بدون-خطای-کاذب) · [دستورات](#-دستورات-و-پرمیشن‌ها) · [کانفیگ](#-فایل‌های-تنظیمات-ماژولار) · [تست‌ها](#-تست‌ها-و-کیفیت) · [نصب](#-نصب-سریع-و-بیلد-از-سورس) · [سوالات متداول](#-سوالات-متداول-و-رفع-اشکال) · [مشارکت‌کنندگان](#-مشارکت‌کنندگان)

</div>

---

<div dir="rtl">

## ✨ چرا Blindspot؟

پلاگین **Blindspot** یک افزونه امنیتی همه‌کاره و متن‌باز در قالب یک فایل JAR است که در سطح پکت جلوی **تکسچرپک و مودهای X-Ray، غاریاب (Cave Finder)، چست/ماب/پلیر ESP، فری‌کم (Freecam) و نشت اطلاعات** را می‌گیرد — کاملاً **بدون DRM، بدون لودر آنلاین، بدون آپدیت خودکار مخفی و بدون تله‌متری**.

- **۱۰۰٪ متن‌باز (AGPL-3.0) و کاملاً آفلاین** — بدون هیچ درخواست اینترنتی، بدون سرور لایسنس و بدون مشکل Cloudflare هنگام استارت سرور.
- **پشتیبانی همگانی از هسته‌ها و نسخه‌ها** — کامپایل‌شده روی `spigot-api:1.16.5-R0.1-SNAPSHOT` با بایت‌کد **Java 8 (`major version 52`)** برای اجرای یکپارچه روی **CraftBukkit، Bukkit، Spigot، Paper، Purpur، Leaf و Folia** از **1.16.5 تا 26.x**.
- **باندل و ایزوله‌سازی کامل PacketEvents و FoliaLib** — شامل **PacketEvents 2.14.0** (`dev.blindspot.libs.packetevents.*`) و **FoliaLib 0.5.1** (`dev.blindspot.libs.folialib.*`) بدون نیاز به هیچ پلاگین اجباری و بدون تداخل با `PacketEvents.jar` خارجی.
- **مهندسی پرسرعت و چندنخی (Thread-Safe)** — پول‌های ترد اختصاصی برای raycast و ماسک‌کردن چانک‌ها، بیت‌ست بدون قفل (`AtomicLongArray`) در `ChunkIndex`، بیت‌ست پراکنده در `CaveVisibilitySolver` و دسته‌بندی پکت‌ها با `MultiBlockChange`.
- **مهندسی ضد Ghost Block** — استفاده از epoch چانک، تأیید ارسال چانک، اصلاح فوری `DigValidator`، قابلیت `sticky-reveal`، رفرش آنی روی تغییر گیم‌مود/تلپورت و تأخیر بستن غار (`strict-close-delay-ms`).
- **Anti-ESP برگشت‌پذیر و امن برای Vanish** — فقط انتیتی‌هایی که خود Blindspot مخفی کرده را مدیریت می‌کند؛ بنابراین بازیکنان و ماب‌ها هنگام بازگشت به خط دید یا خاموش شدن پلاگین کامل برمی‌گردند و **استف‌های vanishشده هرگز لو نمی‌روند**.
- **ارتفاع دنیای پویا و کش هوشمند بلاک‌ها** — پشتیبانی کامل از `0..256` (نسخه 1.16) و `-64..320+` (نسخه‌های 1.17+).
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
| **حذف TileEntity / NBT** | محدود | متغیر | **بله (`CHUNK_DATA` + `BLOCK_ENTITY_DATA`)** |
| **Anti-Freecam پیشرفته** | خیر | ساده (`hide-level`) | **بله (`CONNECTED_CAVERN` / `ALWAYS` / `SURFACE_ONLY`)** |
| **Anti-ESP برگشت‌پذیر** | خیر | متغیر | **بله (امن برای Vanish + Combat Grace)** |
| **آلرت دقیق بدون خطای کاذب** | خیر | معمولاً پرنویز | **بله (`[X-Ray]` / `[Freecam]` / `[ESP]` / `[Client]`)** |
| **پشتیبانی Folia** | بله | متغیر | **بله (`FoliaLib` ایزوله‌شده)** |
| **پشتیبانی `1.16.5 – 26.x` در یک JAR** | وابسته به نسخه | اکثراً فقط `1.21+` | **بله (بایت‌کد Java 8)** |
| **زبان فارسی داخلی** | — | خیر | **بله (`en` و `fa`)** |

---

## 🧠 نحوه عملکرد پلاگین

</div>

```mermaid
flowchart LR
    A["دنیا و چانک‌های سرور"] --> B["PacketBridge (Netty)"]
    B --> C["ChunkMasker\n(ضد X-Ray + Hide-Level\n+ حذف TileEntity)"]
    C --> D["ChunkIndex\n(بدون قفل AtomicLongArray)"]
    D --> E["WorkerPool (Async)"]
    E --> F["XrayRevealEngine\n(3D DDA + بازکردن رگه)"]
    E --> G["CaveVisibilitySolver\n(CONNECTED_CAVERN BFS)"]
    E --> H["AntiEspEngine\n(خط دید چندنقطه‌ای)"]
    F --> I["MultiBlockChange\nبچ‌کردن سکشن‌ها"]
    G --> I
    H --> J["مخفی/نمایش برگشت‌پذیر\nو جلوگیری از نشت"]
    I --> K["کلاینت بازیکن"]
    J --> K
```

<div dir="rtl">

1. **ماسک‌کردن اولیه چانک‌ها:** حتی اولین پکت‌های `CHUNK_DATA` هنگام ورود به سرور (قبل از `PlayerJoinEvent`) رهگیری می‌شوند تا هیچ سنگ قیمتی، چست، اسپانر، استراکچر زیرزمینی یا غاری زیر `hide-level` لو نرود.
2. **حذف کامل TileEntity:** اطلاعات `TileEntity` در `CHUNK_DATA` و پکت‌های `BLOCK_ENTITY_DATA` برای بلاک‌های مخفی حذف/لغو می‌شوند تا ChestESP و SpawnerESP نتوانند NBT آن‌ها را بخوانند.
3. **بازکردن در تردهای پس‌زمینه:** `WorkerPool` بدون دست‌زدن به چانک‌های Bukkit (۱۰۰٪ امن برای Folia) فقط از اسنپ‌شات `ChunkIndex` می‌خواند و تغییرات هر سکشن `16×16×16` را به‌صورت یکجا با `WrapperPlayServerMultiBlockChange` ارسال می‌کند.
4. **همگام‌سازی فوری گیم‌مود و تلپورت:** روی `PlayerGameModeChangeEvent` بلافاصله از `event.getNewGameMode()` وضعیت بایپس به‌روزرسانی می‌شود، کش پاک و چانک‌ها تا شعاع `min(12, max(6, viewDistance + 2))` رفرش می‌شوند. روی `PlayerTeleportEvent` هم مختصات و ارتفاع دنیا پیش از ارسال چانک مقصد همگام می‌شود.

---

## 🧩 ماژول‌های اصلی محافظت

| ماژول | امکانات کلیدی |
| :--- | :--- |
| **⛏️ ضد X-Ray** | مخفی‌سازی سنگ‌های معدن، فضاهای ذخیره‌سازی (چست، بشکه، شالکر، هاپر، کرفتر، کاپر چست)، اسپانر، رداستون، میزهای کار، استراکچرهای زیرزمینی (Trial Chambers، sculk، amethyst، ریل — فقط زیر `hide-level` تا سازه‌های سطحی تغییر نکنند)، لاوای مخفی، بلاک‌های کاستوم و skybaseها (`Y >= 256`). مجهز به ری‌کست ۳بعدی DDA، پیش‌بینی حرکت، باز شدن یکجای رگه معدن، `sticky-reveal`، نمایش با کلیک راست و `DigValidator`. |
| **👁️ ضد Freecam** | تنظیم **Hide Level** برای هر دنیا (پیش‌فرض `52` در overworld، `120` در nether و `-64` در end)، ۳ حالت هوشمند (`CONNECTED_CAVERN`، `ALWAYS`، `SURFACE_ONLY`)، `strict-close-delay-ms: 10000` و پشتیبانی کامل از شنا/خزیدن/گلاید. سازنده پک اختیاری `ShaderPackServer` (پیش‌فرض خاموش). |
| **🧱 ضد ESP** | بررسی خط دید چندنقطه‌ای (سر، میانه و پا + محافظ دیوار ۱‌بلاکی)، اسکن پلکانی (`12`/`32`/`128`)، **۶۰ ثانیه Combat Grace**، استثنای **Glowing**، محدودیت دید در **Blindness/Darkness**، احترام به vanish و بازگردانی کامل بازیکنان و ماب‌ها هنگام disable/off/bypass. |
| **🔇 جلوگیری از نشت اطلاعات** | مسدودکردن صداها، پارتیکل‌ها، انفجارها، انیمیشن برداشتن آیتم و لغو کامل `ENTITY_EQUIPMENT` از راه دور (به‌جای ارسال لیست خالی غیرقانونی که باعث کیک GrimAC می‌شود). دارای **SeedVeil** (مخفی‌کردن hashed seed)، **گمراه‌کردن `/locate`** (`256..768`) و ارسال کدهای fair-play برای **Xaero's / VoxelMap / JourneyMap**. |
| **🪤 تله‌ها و تشخیص تقلب** | تله‌های مجازی سنگ معدن و چست در هر چانک، پوشه قالب‌های بیس فیک (`bases/` با پشتیبانی `.schem/.litematic/.nbt`)، امتیازدهی مشکوک، آمار **z-score** (فقط برای اورهای مدفون)، هشدار نرخ استخراج ۵ دقیقه‌ای، بلک‌لیست برند و کانال `REGISTER` کلاینت‌ها. |
| **📣 هشدارها و پنل وب** | هشدار لحظه‌ای دسته‌بندی‌شده برای OPها و استف‌ها، تاریخچه تخلف‌ها، وب‌هوک ناهمزمان **Discord** (بچ‌کردن تا ۱۰ embed)، مجازات خودکار **پیش‌فرض خاموش** و پنل وب اختیاری با توکن (`127.0.0.1:8765`). |
| **🔌 یکپارچه‌سازی‌ها** | پشتیبانی اختیاری از `PlaceholderAPI`، `Geyser/Floodgate` و `WorldEdit/FAWE` (با هوک تأخیری امن پس از لود پلاگین‌های `POSTWORLD`). |

---

## 🕳️ حالت‌های Anti-Freecam در غار

تنظیم `strict-cave.mode` در فایل `plugins/Blindspot/anti-freecam.yml`:

| حالت | نحوه عملکرد | مناسب برای |
| :--- | :--- | :--- |
| **`CONNECTED_CAVERN`** *(پیش‌فرض)* | Flood-Fill خالص ۶-جهته از هوای متصل به بدن واقعی بازیکن تا شعاع `64` بلاک (حداکثر `80`) بدون محدودیت زاویه (`dot`) یا بریدگی پشت ستون‌ها. وقتی زیر `hide-level` هستید، گسترش روی `hide-level` متوقف می‌شود تا فری‌کم نتواند از چاله `1×2` به آسمان و غار دیگری بپرد. | **پیشنهادی برای اکثر سرورهای SMP/Survival.** هم فری‌کم زیر زمین را ۱۰۰٪ می‌بندد و هم غار بزرگی که داخلش هستید روان و یکپارچه باز می‌شود. |
| **`ALWAYS`** | حالت سخت‌گیرانه‌تر BFS سه‌بعدی همراه با خط دید (تا شعاع `48` و `bend-allowance: 2`) در سطح و زیر زمین. | سرورهایی که حداکثر سخت‌گیری حتی داخل تونل‌های طولانی را می‌خواهند. |
| **`SURFACE_ONLY`** | فقط وقتی بازیکن روی سطح زمین است زیرزمین را ماسک می‌کند و پس از پایین‌رفتن به زیر `hide-level` (با هیسترزیس `8` بلاک) کل هوای غار را یکجا باز می‌کند. Anti-Xray و Anti-ESP همچنان ۱۰۰٪ فعال می‌مانند. | سرورهایی که کمترین آپدیت بلاک در غار برایشان اولویت بیشتری از مسدودکردن فری‌کم زیرزمینی دارد. |

---

## 🚨 سیستم آلرت ادمین (بدون خطای کاذب)

هشدارها برای **تمام OPها (`isOp()`)**، دارندگان پرمیشن `blindspot.alerts` یا `blindspot.admin` و همچنین در کنسول سرور ارسال می‌شوند:

</div>

```text
[Blindspot] [X-Ray | MEDIUM] PlayerName -> xray-hidden-dig (Repeatedly dug masked block without LOS) @ world (124, -32, -88) Score: 60.0
```

<div dir="rtl">

| دسته | چک‌ها |
| :--- | :--- |
| **`[X-Ray]`** | `xray-hidden-dig` (حداقل **۲ بار** کندن تأییدشده بدون خط دید در ۶۰ ثانیه)، `ore-ratio` (فقط اورهای مدفون — دایمندهای پیدای داخل غار آلرت نمی‌دهند)، `ore-rate` |
| **`[Freecam]`** | `freecam-interact` (تعامل از فاصله بیشتر از `6.5` یا کلیک روی چست/سوئیچ پشت دیوار)، `freecam-dig` (کندن از خارج محدوده بدن) |
| **`[ESP]`** | `esp-interact` (ضربه یا تعامل با انتیتی مخفی‌شده توسط Anti-ESP) |
| **`[Client]`** | `client-brand` (برند لیست‌سیاه)، `client-mod` (کانال `REGISTER` مودهای چیت — بدون آلرت روی مودهای مجاز مثل Fabric، Sodium، Iris، Xaero و Voicechat) |

- **معافیت‌های هوشمند ضد خطای کاذب:** Spectator، Creative، پرواز (`isFlying()`)، **۵ ثانیه** بعد از تغییر گیم‌مود، **۳ ثانیه** بعد از تلپورت، و بازیکنان Bedrock (در صورت فعال بودن گزینه).
- **ضد اسپم:** cooldown **۱۰ ثانیه‌ای** برای هر بازیکن روی هر چک (ثبت تاریخچه تخلف‌ها همچنان انجام می‌شود).

---

## ⌨️ دستورات و پرمیشن‌ها

دستور اصلی: `/blindspot` (نام‌های مستعار: `/bs`، `/antixray`)

<details open>
<summary><strong>🛡️ دستورات مدیریت و بررسی</strong></summary>

| دستور | پرمیشن | توضیح |
| :--- | :--- | :--- |
| `/bs help` | `blindspot.command` | نمایش راهنمای دستورات |
| `/bs reload` | `blindspot.reload` | بارگذاری مجدد ۵ فایل کانفیگ و رفرش چانک همه بازیکنان آنلاین |
| `/bs on \| off` | `blindspot.admin` | روشن/خاموش‌کردن لحظه‌ای محافظت و رفرش چانک‌ها |
| `/bs menu` | `blindspot.admin` | باز کردن منوی گرافیکی مدیریت |
| `/bs stats` | `blindspot.command` | نمایش نسخه، TPS، تردها، چانک‌های ماسک‌شده، TileEntityهای حذف‌شده، آیدی دیسگایز و آمار Anti-ESP |
| `/bs score <player>` | `blindspot.violations` | مشاهده امتیاز مشکوک بودن و تعداد تخلف‌ها |
| `/bs violations <player>` | `blindspot.violations` | نمایش تخلف‌های اخیر با دنیا و مختصات |
| `/bs clear <player>` | `blindspot.violations.clear` | پاک‌کردن تخلف‌ها و امتیاز بازیکن |
| `/bs bypass [player]` | `blindspot.admin` | تغییر وضعیت بایپس دستی و رفرش فوری چانک‌ها |
| `/bs togglereveal <category>` | `blindspot.admin` | تغییر حالت نمایش موقت دسته‌ها (`ores`, `storage`, `spawners`, `redstone`, `workstations`, `structures`, `caves`, `freecam`, `all`) |
| `/bs alerts` | `blindspot.alerts` | روشن/خاموش‌کردن هشدارهای ادمین |
| `/bs debug [player]` | `blindspot.command` | نمایش دقیق وضعیت محافظت و برند کلاینت |
| `/bs why [player]` | `blindspot.command` | توضیح علت فعال یا رد شدن محافظت |
| `/bs testmode` | `blindspot.admin` | خاموش‌کردن موقت بایپس خودتان برای تست |
| `/bs preview` | `blindspot.preview` | تغییر حالت پیش‌نمایش دید چیتر |
| `/bs detections` | `blindspot.admin` | باز کردن منوی تشخیص برند و کانال مود کلاینت‌ها |
| `/bs bases` | `blindspot.admin` | نمایش قالب‌های بیس فیک موجود در `bases/` |
| `/bs panel` | `blindspot.panel` | نمایش آدرس و توکن پنل وب داخلی |

</details>

<details>
<summary><strong>🔑 نودهای پرمیشن</strong></summary>

تمام بررسی‌ها به‌شکل `sender.isOp() || sender.hasPermission(node) || sender.hasPermission("blindspot.admin")` انجام می‌شوند.

| پرمیشن | پیش‌فرض | توضیح |
| :--- | :--- | :--- |
| `blindspot.admin` | `op` | دسترسی کامل به تمام دستورات مدیریتی و هشدارها |
| `blindspot.command` | `op` | دسترسی پایه به `/blindspot` |
| `blindspot.reload` | `op` | ریلود تنظیمات |
| `blindspot.alerts` | `op` | دریافت آلرت‌های لحظه‌ای |
| `blindspot.violations` | `op` | مشاهده امتیاز و تخلف‌ها |
| `blindspot.violations.clear` | `op` | پاک‌کردن تخلف‌ها |
| `blindspot.preview` | `op` | استفاده از `/bs preview` |
| `blindspot.panel` | `op` | مشاهده آدرس و توکن پنل وب |
| `blindspot.bypass` | `false` | بایپس کل پلاگین (پیش‌فرض برای OP هم غیرفعال است) |
| `blindspot.bypass.antixray` | `false` | بایپس Anti-Xray |
| `blindspot.bypass.antifreecam` | `false` | بایپس Anti-Freecam |
| `blindspot.bypass.antiesp` | `false` | بایپس Anti-ESP |
| `blindspot.bypass.detections` | `false` | معافیت از تشخیص و مجازات |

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

## ⚙️ فایل‌های تنظیمات ماژولار

همه فایل‌ها داخل پوشه `plugins/Blindspot/` قرار دارند:

| فایل | تنظیمات اصلی |
| :--- | :--- |
| `config.yml` | زبان (`en`/`fa`)، قوانین دنیاها (`enabled-worlds` با wildcard، regex و `!exclude`)، تنظیمات بایپس (`op-bypass: false`)، تردها، TPS governor، تنظیمات Bedrock و پنل وب |
| `anti-xray.yml` | پریست‌ها (`PERFORMANCE`/`BALANCED`/`PRECISE`/`CUSTOM`)، `mining.*`، `lava.enabled: true`، دیسگایز `AUTO` و `match-neighbors`، دسته‌ها، بلاک‌های کاستوم و `skybase.*` |
| `anti-freecam.yml` | `hide-level` هر دنیا (`world: 52`)، `strict-cave.mode` (`CONNECTED_CAVERN` / `ALWAYS` / `SURFACE_ONLY`)، `shell-radius: 16`، `view-radius: 64`، `max-visited-voxels: 100000`، `max-packets-per-scan: 16384` و `shader-blackout.*` |
| `anti-esp.yml` | فاصله‌های پلکانی (`12`/`32`/`128`)، `hitbox-padding: 0.5`، `combat-grace-seconds: 60`، گروه‌های انتیتی، `glowing`/`vanish`، `seed-veil`، `locate-spoof`، `minimap-guard` و حذف صدا/پارتیکل/تجهیزات پشت دیوار |
| `detection.yml` | دکوی‌ها، وزن‌های امتیازدهی، آستانه‌های `30`/`60`/`100`، آمار z-score، هشدار نرخ ۵ دقیقه‌ای، بلک‌لیست کلاینت، مجازات (پیش‌فرض خاموش) و Discord webhook |
| `messages/en.yml` · `messages/fa.yml` | ترجمه‌های کامل انگلیسی و فارسی شامل `alert-format` |

---

## ✅ تست‌ها و کیفیت

هر نسخه با **`40/40` تست واحد JUnit 5** (`0` خطا، `0` شکست) بررسی می‌شود:

| مجموعه تست | تعداد | پوشش |
| :--- | :---: | :--- |
| `CaveVisibilitySolverTest` | 9 | تونل‌های طولانی، دیوار ۱‌بلاکی، جداسازی سطح از غار، دهانه غار، راهروی L‌شکل، گوشه مورب، غار بزرگ پشت ستون‌ها (`CONNECTED_CAVERN`) و ضد فرار چاله `1×2` |
| `AntiEspEngineTest` | 7 | رفع نشت `wall-padding`، استثنای Glowing، Combat Grace، Blindness/Darkness و همزمانی بدون قفل |
| `AlertAndDetectionTest` | 5 | هیسترزیس زیرزمینی، شرط ۲ بار کندن مخفی، cooldown ده‌ثانیه‌ای آلرت، دسته‌بندی چک‌ها و معافیت‌ها |
| `VoxelRaycasterTest` | 5 | ری‌کست ۳بعدی DDA و تشخیص وجوه |
| `PlayerStateAndChunkEpochTest` | 4 | پاک‌سازی unload چانک، اورراید `ALL`، بودجه اسکن اسپان و فلگ‌های آنی گیم‌مود |
| `ChunkKeyAndIndexTest` | 3 | کلیدهای فشرده و ایندکس بدون قفل `AtomicLongArray` |
| `LeakGuardTest` | 3 | SeedVeil قطعی، مخفی‌سازی افکت‌ها و محدوده `/locate` |
| `SuspicionTrackerTest` | 3 | آمار z-score، انقضای پنجره نرخ و بودجه TPS governor |
| `WorldMatcherTest` | 1 | تطبیق دقیق، wildcard، regex و `!exclude` |

---

## 🚀 نصب سریع و بیلد از سورس

### پیش‌نیازها
- **Java 17+** برای بیلد از سورس (فایل JAR نهایی با بایت‌کد **Java 8** برای سرورهای `1.16.5 – 26.x` ساخته می‌شود)
- **بدون نیاز به هیچ پلاگین اجباری** — `PacketEvents 2.14.0` و `FoliaLib 0.5.1` داخل JAR ایزوله شده‌اند.

### نصب روی سرور
1. فایل `Blindspot-1.0.7.jar` را از **[آخرین نسخه (Release)](https://github.com/ParhamAl/Blindspot/releases/latest)** دانلود کنید.
2. فایل را داخل پوشه `plugins/` سرور قرار دهید.
3. Anti-Xray داخلی Paper/Spigot را در `config/paper-world-defaults.yml` (`anticheat.anti-xray.enabled: false`) یا `paper.yml`/`spigot.yml` خاموش کنید تا چانک‌ها دوبار پردازش نشوند.
4. سرور را یک بار اجرا کنید تا تمام ۵ فایل کانفیگ و فایل‌های زبان `en.yml` و `fa.yml` ساخته شوند.
5. لیست `enabled-worlds` در `config.yml` را بررسی کرده و `/bs reload` را اجرا کنید.
6. برای تست واقعی با یک اکانت غیرادمین (یا `/bs testmode`) وارد شوید.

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

خروجی نهایی در مسیر `build/libs/Blindspot-1.0.7.jar` ساخته می‌شود.

> **نکته ویندوز:** هنگام کلون‌کردن روی ویندوز، از قرار دادن پروژه داخل پوشه‌ای که کاراکتر `&` در نامش دارد خودداری کنید (چون `cmd.exe` روی `&` دستور را قطع می‌کند).

---

## ❓ سوالات متداول و رفع اشکال

<details>
<summary><strong>چرا بعد از برگشتن از Spectator به Creative هنوز غارها دیده می‌شدند؟</strong></summary>

به **`v1.0.4+`** آپدیت کنید. از این نسخه با `PlayerGameModeChangeEvent` بلافاصله پس از خروج از Spectator کش پاک و چانک‌ها رفرش می‌شوند.
</details>

<details>
<summary><strong>چرا با وجود OP بودن هنوز اورها/غارها برایم مخفی می‌شوند؟</strong></summary>

عمداً `bypass.op-bypass` به‌صورت پیش‌فرض `false` است تا ادمین‌ها هنگام تست دقیقاً دید بازیکن عادی را ببینند. برای بایپس موقت از `/bs bypass` استفاده کنید یا `op-bypass: true` را در `config.yml` فعال کنید.
</details>

<details>
<summary><strong>آیا با GrimAC یا پلاگین خارجی PacketEvents تداخل دارد؟</strong></summary>

خیر. نسخه داخلی `PacketEvents 2.14.0` به `dev.blindspot.libs.packetevents.*` منتقل شده و پکت‌های `ENTITY_EQUIPMENT` مخفی به‌جای ارسال لیست خالی (که باعث کیک `IndexOutOfBoundsException` در GrimAC می‌شد) به‌طور کامل لغو می‌شوند.
</details>

<details>
<summary><strong>چرا Antigravity و Gemini در ستون سمت راست GitHub (Contributors) نمایش داده نمی‌شوند؟</strong></summary>

ابزار بومی **Contributors** در سایدبار گیت‌هاب به‌صورت خودکار اکانت‌های `[bot]` (مثل `antigravity-for-github[bot]` و `gemini-code-assist[bot]`) را حتی در صورت وجود در `Co-authored-by:` فیلتر می‌کند. نام هر دو در کامیت‌ها و بخش زیر درج شده است.
</details>

</div>

---

## 👥 مشارکت‌کنندگان (Contributors)

<div align="center">

[![ParhamAl](https://img.shields.io/badge/ParhamAl-Creator%20%26%20Maintainer-06b6d4?style=for-the-badge&labelColor=0f172a&logo=github)](https://github.com/ParhamAl)
[![Antigravity](https://img.shields.io/badge/Antigravity-AI%20Co--Author%20(bot)-8b5cf6?style=for-the-badge&labelColor=0f172a&logo=google)](https://github.com/apps/antigravity-for-github)
[![Gemini](https://img.shields.io/badge/Gemini-AI%20Co--Author%20(bot)-10b981?style=for-the-badge&labelColor=0f172a&logo=googlegemini)](https://github.com/apps/gemini-code-assist)

<br />

<sub>توسعه و نگهداری توسط **ParhamAl** — هم‌نویسندگی کد، دیباگ، تست و مستندسازی با **Antigravity** (`antigravity-for-github[bot]`) و **Gemini** (`gemini-code-assist[bot]`).</sub>

<br /><br />

<p>
  <a href="CHANGELOG.md">تاریخچه تغییرات (CHANGELOG)</a> · <a href="CONTRIBUTING.md">راهنمای مشارکت (CONTRIBUTING)</a> · <a href="SECURITY.md">سیاست امنیتی (SECURITY)</a> · <a href="LICENSE">لایسنس AGPL-3.0</a>
</p>

<br />

⭐ **اگر این پروژه به کارتان آمد، با دادن ستاره (Star) از آن حمایت کنید!**

</div>
