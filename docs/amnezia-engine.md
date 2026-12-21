# بررسی فنی موتور AmneziaWG برای حالت WARP در VANTIS

**وضعیت:** پژوهش مستند؛ هیچ کد، وابستگی، AAR، تنظیم Build یا Workflow در این PR تغییر نکرده است.  
**مخزن:** `davoodshadkamasl-netizen/vantis-android`  
**شاخه مبنا:** `dev`  
**فرض اجرایی:** تنها WARP باید از AmneziaWG استفاده کند؛ تمام پروفایل‌های دیگر باید با موتور فعلی sing-box باقی بمانند. Merge فقط با مالک پروژه است. APK ساخته نمی‌شود.

## نتیجه تست WARP در WG Tunnel

طبق گزارش آزمایش عملی مالک VANTIS، کانفیگ WARP تولیدشده توسط VANTIS در WG Tunnel با پارامترهای زیر متصل شده است:

```ini
Jc = 4
Jmin = 40
Jmax = 70
S1 = 0
S2 = 0
H1 = 1
H2 = 2
H3 = 3
H4 = 4
```

در این تست `I1` و `I2` وجود نداشته‌اند. این نتیجه به‌عنوان **تست گزارش‌شده توسط کاربر** ثبت می‌شود؛ این PR آن را مستقلاً تکرار نکرده است. نتیجه عملی، مشکل قالب خروجی را از مظنون اصلی خارج می‌کند و بررسی را روی پشتیبانی موتور VANTIS متمرکز می‌سازد.

منبع ساختار گزینه‌های AmneziaWG و تفکیک نسل‌های پروتکل: [درخواست رسمی پشتیبانی AmneziaWG 3.1 در sing-box، شامل Jc/Jmin/Jmax و S/H/I](https://github.com/SagerNet/sing-box/issues/4728) و [مخزن رسمی amneziawg-go](https://github.com/amnezia-vpn/amneziawg-go).

## ۱. آیا AAR فعلی sing-box از Jc/Jmin/Jmax پشتیبانی می‌کند؟

### وضعیت AAR همین مخزن

در `app/build.gradle.kts` شاخه `dev`، وابستگی موتور به‌صورت فایل محلی تعریف شده است:

- `app/libs/libbox.aar` برای flavorهای `play` و `other`
- `app/libs/libbox-legacy.aar` برای `otherLegacy`

در این فایل نسخه، tag، commit یا URL منبعی برای این AARها ثبت نشده است. بنابراین **نسخه دقیق و منشأ باینری AAR فعلی از تنظیمات Gradle قابل اثبات نیست؛ تأیید نشد**. صرف نام فایل `libbox.aar` نسخه sing-box را مشخص نمی‌کند.

منبع مستقیم وضعیت وابستگی: [app/build.gradle.kts در شاخه dev](https://github.com/davoodshadkamasl-netizen/vantis-android/blob/dev/app/build.gradle.kts).

### وضعیت upstream رسمی sing-box

در ۲۱ دسامبر ۲۰۲۶، درخواست پشتیبانی AmneziaWG 3.1 در مخزن رسمی sing-box با شماره #4728 همچنان با وضعیت **Open** دیده می‌شود. متن درخواست صریحاً فیلدهای نسل قدیمی شامل `Jc`، `Jmin`، `Jmax`، `S1-S4` و `H1-H4` را درخواست می‌کند. این مدرک نشان می‌دهد پشتیبانی این فیلدها در API رسمی upstream، قابلیت تثبیت‌شده و مستندشده‌ای نیست. وجود یک Issue به‌تنهایی اثبات نمی‌کند هیچ fork یا build سفارشی‌ای این قابلیت را ندارد.

منبع اولیه: [SagerNet/sing-box issue #4728](https://github.com/SagerNet/sing-box/issues/4728).

**نتیجه:** پشتیبانی AAR فعلی VANTIS از این پارامترها **تأیید نشد**؛ در upstream رسمی نیز قابلیت درخواستی هنوز در قالب Issue باز ثبت شده است. تا زمان بررسی باینری دقیق یا سورس سازنده AAR، نباید ادعا کرد نسخه فعلی این گزینه‌ها را می‌شناسد.

### فورک دارای پیاده‌سازی AWG

مخزن رسمی [amnezia-vpn/amnezia-box](https://github.com/amnezia-vpn/amnezia-box) فورکی از sing-box است که endpoint مربوط به AWG را اضافه می‌کند. مستند مصرف‌کنندگان آن می‌گوید مسیر ماژول همچنان `github.com/sagernet/sing-box` است و ساخت با build tagهای `with_awg` و برای userspace TUN با `with_gvisor` انجام می‌شود. این مسیر به‌جای افزودن یک فرستنده بسته مستقل به اپ، قابلیت AWG را در خود موتور sing-box ادغام می‌کند.

منابع:
- [مخزن amnezia-box و معرفی فورک AWG](https://github.com/amnezia-vpn/amnezia-box)
- [راهنمای رسمی مصرف amnezia-box از پروژه دیگر](https://github.com/amnezia-vpn/amnezia-box/blob/master/docs/amnezia/consumer.md)
- [سیاست انتشار سورس و نبود باینری/AAR منتشرشده در فرایند انتشار آن](https://github.com/amnezia-vpn/amnezia-box/blob/master/docs/amnezia/release.md)

نکته مهم: مستند amnezia-box ساخت کتابخانه موبایل را توضیح می‌دهد، اما یک AAR آماده و نسخه‌بندی‌شده برای جایگزینی مستقیم AAR فعلی VANTIS منتشر نمی‌کند. سازگاری API خروجی موبایل آن با کلاس‌های فعلی `io.nekohasekai.libbox` در VANTIS **تأیید نشد** و باید در مرحله فنی جداگانه با تطبیق API و build واقعی بررسی شود.

## ۲. کتابخانه رسمی AmneziaWG برای Android و Go

### مجوزها

| جزء | مجوز اعلام‌شده | نتیجه برای VANTIS |
|---|---|---|
| [amneziawg-android](https://github.com/amnezia-vpn/amneziawg-android) | Apache-2.0 | قابل ادغام با رعایت فایل مجوز و اعلان‌های کپی‌رایت |
| [amneziawg-go](https://github.com/amnezia-vpn/amneziawg-go) | MIT | قابل استفاده و تغییر با حفظ اعلان کپی‌رایت و مجوز |

منابع اولیه مجوز:
- [صفحه رسمی amneziawg-android و Apache-2.0](https://github.com/amnezia-vpn/amneziawg-android)
- [فایل LICENSE در amneziawg-go](https://github.com/amnezia-vpn/amneziawg-go/blob/master/LICENSE)

این دو مجوز به‌خودی‌خود هزینه مجوز نرم‌افزار ایجاد نمی‌کنند. بااین‌حال، مجوز تمام زیرماژول‌ها و وابستگی‌های Native/C/C++ نیز باید قبل از ادغام بررسی شود؛ نتیجه بررسی تک‌تک وابستگی‌های transitive در این سند **تأیید نشد**.

### نسخه پایدار و قابلیت اتکا به نسخه

آخرین نسخه Release قابل مشاهده در مخزن Android، تگ [v3.1.20260814](https://github.com/amnezia-vpn/amneziawg-android/releases/tag/v3.1.20260814) است. این Release با امضای تأییدشده GitHub منتشر شده و توضیح انتشار آن به‌روزرسانی نسخه awg-go را ذکر می‌کند.

اما مخزن [amneziawg-go](https://github.com/amnezia-vpn/amneziawg-go/releases) صفحه Release نسخه‌دار ندارد؛ بنابراین نمی‌توان برای آن یک شماره نسخه پایدار مستقل و رسمی اعلام کرد. روش قابل دفاع، pin کردن commit دقیق زیرماژول Go از همان تگ Android و ثبت SHA کامل آن در مخزن VANTIS است، نه وابستگی به شاخه متغیر `master`.

همچنین Issue شماره [#114 در مخزن Android](https://github.com/amnezia-vpn/amneziawg-android/issues/114) درباره ناهماهنگی نام Release و شماره نسخه گزارش شده است؛ بنابراین انتخاب نهایی باید با SHA کامل commit و SHA زیرماژول انجام شود، نه فقط رشته نام تگ.

### ساختار واقعی کتابخانه Android

مخزن رسمی Android دو ماژول اصلی دارد: `tunnel` و `ui`. برای VANTIS، رابط کاربری کامل Amnezia لازم نیست؛ بخش مورد بررسی ماژول `tunnel` و backend آن است. ساخت این ماژول به زنجیره Native شامل CMake، NDK و Go متکی است؛ این یک وابستگی ساده Maven نیست.

منابع:
- [ساختار ماژول‌ها و دستور ساخت رسمی](https://github.com/amnezia-vpn/amneziawg-android)
- [تنظیمات ساخت tunnel و اهداف Native](https://github.com/amnezia-vpn/amneziawg-android/blob/master/tunnel/build.gradle.kts)
- [AndroidManifest ماژول tunnel و سرویس GoBackend.VpnService](https://github.com/amnezia-vpn/amneziawg-android/blob/master/tunnel/src/main/AndroidManifest.xml)
- [Issue رسمی درخواست انتشار tunnel به‌صورت Maven artifact](https://github.com/amnezia-vpn/amneziawg-android/issues/100)

در حال حاضر نمی‌توان روی یک artifact رسمی Maven با نسخه ثابت حساب کرد؛ Issue شماره 100 دقیقاً نبود چنین artifact رسمی را مطرح می‌کند. مسیر قابل کنترل، واردکردن سورس ماژول tunnel به‌صورت submodule با commit ثابت یا vendoring کنترل‌شده است. انتخاب نهایی پس از ممیزی وابستگی‌ها انجام می‌شود.

### ادغام در VANTIS بدون دست‌زدن به بقیه sing-box

در VANTIS فعلی، سرویس `app/src/main/java/io/nekohasekai/sfa/bg/VPNService.kt` از `BoxService` و `libbox` استفاده می‌کند. تابع `openTun()` در همین سرویس با `VpnService.Builder.establish()` رابط TUN را می‌سازد و file descriptor را به libbox تحویل می‌دهد.

منابع داخل VANTIS:
- [VPNService.kt](https://github.com/davoodshadkamasl-netizen/vantis-android/blob/dev/app/src/main/java/io/nekohasekai/sfa/bg/VPNService.kt)
- [BoxService.kt](https://github.com/davoodshadkamasl-netizen/vantis-android/blob/dev/app/src/main/java/io/nekohasekai/sfa/bg/BoxService.kt)
- [AndroidManifest.xml](https://github.com/davoodshadkamasl-netizen/vantis-android/blob/dev/app/src/main/AndroidManifest.xml)

دو راه اجرایی وجود دارد:

1. **Backend مستقل Amnezia برای WARP:** ماژول tunnel رسمی و backend آن به flavorهای موردنیاز اضافه شود. پروفایل WARP به backend Amnezia هدایت شود؛ سایر پروفایل‌ها همان مسیر BoxService/libbox را حفظ کنند. در این طرح AAR فعلی sing-box و منطق پروفایل‌های غیر WARP تغییر نمی‌کند.
2. **یک VpnService مشترک با دو موتور:** سرویس فعلی حفظ شود و backend Amnezia طوری بازطراحی شود که TUN descriptor را از همان سرویس دریافت کند، نه اینکه یک VPN interface دوم بسازد. این طرح از نظر کنترل چرخه عمر پیچیده‌تر است و API عمومی آماده برای تحویل descriptor از backend رسمی Amnezia در منابع بررسی‌شده پیدا نشد؛ **تأیید نشد**.

برای مرحله اول، راه اول کم‌ریسک‌تر است؛ با این شرط که تعویض موتور به‌صورت ترتیبی انجام شود: ابتدا BoxService متوقف شود و file descriptor آن بسته شود؛ سپس سرویس Amnezia شروع شود. هنگام بازگشت به پروفایل غیر WARP، backend Amnezia متوقف و پس از آزادشدن TUN، BoxService دوباره شروع شود. اتصال بدون وقفه یا handover بی‌درنگ در این طراحی وعده داده نمی‌شود.

### تداخل VpnService در Android

Android برای هر کاربر/پروفایل فقط یک VPN فعال در یک زمان در نظر می‌گیرد. ایجاد VPN جدید، رابط فعال قبلی را غیرفعال می‌کند. مستند رسمی Android همچنین توضیح می‌دهد که `VpnService.prepare()` مجوز کاربر را بررسی می‌کند و `Builder.establish()` رابط TUN را ایجاد می‌کند؛ file descriptor باید هنگام پایان اتصال بسته شود.

منابع رسمی:
- [Android VpnService API](https://developer.android.com/reference/android/net/VpnService)
- [راهنمای رسمی ساخت VPN برای Android](https://developer.android.com/develop/connectivity/vpn)
- [VpnService.Builder.establish و مدیریت file descriptor](https://developer.android.com/reference/android/net/VpnService.Builder#establish())

پس ثبت دو کلاس Service در Manifest به‌تنهایی ممنوع نیست؛ اما اجرای هم‌زمان دو رابط VPN مستقل مجاز نیست. باید فقط یکی از backendها مالک رابط فعال TUN باشد. در طراحی دو سرویس، قطع و وصل کوتاه در زمان تغییر پروتکل اجتناب‌ناپذیر و باید در UI نمایش داده شود.

## ۳. مقایسه سه معماری

### الف) موتور Amnezia فقط برای WARP؛ sing-box برای بقیه

**طرح:** ماژول tunnel رسمی Amnezia فقط برای پروفایل‌های WARP اضافه شود. پروفایل‌های VLESS، Trojan و سایر فرمت‌های فعلی بدون تغییر از sing-box عبور کنند. در حالت WARP، BoxService متوقف و سپس backend Amnezia فعال شود؛ در حالت‌های دیگر، ترتیب معکوس اجرا شود.

**مزیت‌ها**
- AAR فعلی و موتور sing-box برای پروفایل‌های غیر WARP دست‌نخورده می‌مانند.
- محدوده تغییر محدود به انتخاب backend، چرخه عمر سرویس و تبدیل/اعتبارسنجی کانفیگ WARP است.
- امکان بازگشت به موتور قبلی با خاموش‌کردن مسیر آزمایشی WARP وجود دارد.
- مجوز Android module و Go core روشن و permissive است.

**ریسک‌ها**
- دو backend در برنامه نگهداری می‌شوند.
- باید stop/close/start دقیق باشد تا دو TUN هم‌زمان ساخته نشود.
- هنگام جابه‌جایی موتور، اتصال قطع و دوباره برقرار می‌شود.
- ادغام ماژول Native و pin کردن زیرماژول‌ها از یک dependency Maven ساده پیچیده‌تر است.
- پشتیبانی همه ABIهای VANTIS و flavorهای `play`، `other` و `otherLegacy` باید جداگانه بررسی شود؛ حداقل SDK ماژول رسمی Android برابر 24 است و با flavor قدیمی VANTIS که minSdk=21 دارد، بدون شرط‌گذاری یا حذف قابلیت در آن flavor سازگار نیست.

منابع: [تنظیم minSdk و NDK پروژه Amnezia](https://github.com/amnezia-vpn/amneziawg-android/blob/master/settings.gradle.kts) و [تنظیم flavorها و minSdkهای VANTIS](https://github.com/davoodshadkamasl-netizen/vantis-android/blob/dev/app/build.gradle.kts).

**ارزیابی:** بهترین گزینه برای حفظ رفتار فعلی VANTIS و محدودکردن ریسک به WARP؛ مشروط به پذیرش وقفه کوتاه هنگام تعویض backend.

### ب) جایگزینی کامل libbox با فورک amnezia-box

**طرح:** به‌جای افزودن backend مستقل، نسخه موبایل sing-box از فورک amnezia-box با `with_awg` ساخته و جایگزین libbox فعلی شود. از آنجا که amnezia-box فورک خود sing-box است، هدف حفظ پروتکل‌ها و قابلیت‌های قبلی همراه با endpoint جدید AWG است.

**مزیت‌ها**
- یک موتور و یک چرخه عمر VpnService باقی می‌ماند.
- انتخاب WARP و سایر پروفایل‌ها در همان معماری sing-box انجام می‌شود.
- نیازی به اجرای backend دوم و handoff بین دو سرویس نیست.
- مسیر build tag رسمی `with_awg` در مستند خود فورک توضیح داده شده است.

**ریسک‌ها**
- AAR فعلی دیگر موتور نهایی نخواهد بود و باید از سورس فورک ساخته شود.
- فورک باید با upstream همگام نگه داشته شود؛ فاصله گرفتن از sing-box رسمی ریسک نگهداری بلندمدت دارد.
- سازگاری API موبایل فورک با تمام کلاس‌های فعلی VANTIS **تأیید نشد**.
- تمام پروتکل‌های فعلی، DNS، routing، TUN، ABIها و flavorها باید دوباره تست شوند.
- مستند انتشار amnezia-box می‌گوید فرایند انتشار آن باینری/AAR آماده منتشر نمی‌کند؛ ساخت و نگهداری باینری به عهده پروژه مصرف‌کننده است.

منابع: [راهنمای مصرف amnezia-box](https://github.com/amnezia-vpn/amnezia-box/blob/master/docs/amnezia/consumer.md) و [سیاست انتشار](https://github.com/amnezia-vpn/amnezia-box/blob/master/docs/amnezia/release.md).

**ارزیابی:** از نظر معماری نهایی تمیزتر، اما پرریسک‌تر و پرهزینه‌تر از گزینه الف. برای اولین اصلاح WARP توصیه نمی‌شود.

### ج) حفظ sing-box و افزودن فرستنده ساده بسته‌های مزاحم

**طرح فرضی:** قبل از handshake وایرگارد، چند UDP datagram از سمت برنامه ارسال شود تا الگوی قابل تشخیص WireGuard تغییر کند.

**مشکل فنی:** AmneziaWG فقط «چند بسته تصادفی قبل از handshake» نیست. فرمت و اندازه بسته‌های مزاحم باید با پارامترهای سمت سرور سازگار باشد و موتور باید تولید، ترتیب، ارسال و پردازش آن‌ها را در همان مسیر WireGuard کنترل کند. در sing-box upstream، درخواست افزودن این فیلدها هنوز به‌صورت Issue باز است. یک UDP socket جداگانه از بیرون موتور، تضمین نمی‌کند بسته‌ها از همان socket، پورت مبدأ و چرخه handshake ارسال شوند؛ بنابراین یک راه‌حل ساده و قابل اتکا برای این کار پیدا نشد.

منابع: [Issue رسمی sing-box #4728](https://github.com/SagerNet/sing-box/issues/4728) و [پیاده‌سازی مرجع amneziawg-go](https://github.com/amnezia-vpn/amneziawg-go).

**نتیجه:** راه ساده مستقل از موتور **تأیید نشد**. ارسال دستی datagramهای ساختگی، بدون اصلاح موتور و کنترل socket، توصیه نمی‌شود. اگر حفظ sing-box شرط قطعی باشد، باید AWG در خود fork موتور ادغام شود؛ این دیگر گزینه «ساده» نیست و از نظر هزینه نگهداری به گزینه ب نزدیک می‌شود.

## ۴. پیشنهاد اجرایی و برآورد PRها

### پیشنهاد نهایی

**گزینه الف** برای اولین پیاده‌سازی انتخاب شود: AmneziaWG فقط در حالت WARP و sing-box برای تمام پروفایل‌های دیگر. علت انتخاب، محدودماندن سطح تغییر و امکان دست‌نخورده نگه‌داشتن AAR و مسیرهای فعلی sing-box است. گزینه ب به‌عنوان مسیر جایگزین بلندمدت ثبت شود، نه تغییر فوری. گزینه ج تا زمانی که پیاده‌سازی درون موتور وجود نداشته باشد کنار گذاشته شود.

### توالی پیشنهادی

| مرحله | محدوده یک PR | خروجی قابل بررسی | برآورد مهندسی |
|---|---|---|---|
| PR 1 | ممیزی و pin کردن سورس Amnezia tunnel، زیرماژول awg-go، مجوزها، ABIها و flavorها؛ بدون فعال‌کردن اتصال | وابستگی ثابت و گزارش زنجیره تأمین | کوچک تا متوسط؛ ۱ تا ۲ روز کاری |
| PR 2 | افزودن backend آزمایشی WARP و انتخاب backend بر اساس نوع پروفایل؛ sing-box برای سایر پروفایل‌ها بدون تغییر | WARP فقط به Amnezia هدایت شود؛ مسیرهای دیگر همچنان sing-box | متوسط تا بزرگ؛ ۳ تا ۵ روز کاری |
| PR 3 | هماهنگی stop/close/start دو سرویس، مدیریت خطا و بازگشت به sing-box | بدون دو TUN هم‌زمان؛ رفتار مشخص هنگام تغییر پروفایل و شکست اتصال | متوسط؛ ۲ تا ۴ روز کاری |
| PR 4 | تست دستگاهی و ثبت نتایج: WARP با پارامترهای گزارش‌شده، اتصال مجدد، تغییر Wi-Fi/دیتا، توقف، برگشت به VLESS/Trojan، هر ABI و flavor | شواهد تست قابل بازبینی؛ بدون ادعای موفقیت پیش از اجرای واقعی | متوسط؛ ۲ تا ۴ روز کاری به‌علاوه زمان تست |

این برآوردها تخمین مهندسی‌اند، نه زمان تضمین‌شده. اگر build زنجیره Go/NDK یا سازگاری backend مانع ایجاد کند، زمان افزایش می‌یابد. برای flavor با minSdk پایین‌تر از 24 باید تصمیم جداگانه گرفته شود؛ نباید با تغییر بی‌سروصدای حداقل Android، پشتیبانی دستگاه‌های قدیمی حذف شود.

### ترتیب کار برای مالک غیر برنامه‌نویس

1. PRهای مستند و کوچک را یکی‌یکی بررسی و Merge کند؛ هیچ Merge خودکاری انجام نشود.
2. پس از PR وابستگی، پیش از هر APK باید نتیجه ساخت روی محیط توسعه و نسخه/ABIهای هدف مشخص باشد.
3. بعد از PRهای اتصال و مدیریت سرویس، APK فقط توسط مالک در Android Studio ساخته شود.
4. تست واقعی روی گوشی انجام شود؛ صرف Build موفق یا نمایش وضعیت Connected به معنی عبور ترافیک نیست.
5. تا ثبت تست موفق WARP و تست برگشت پروتکل‌های دیگر، قابلیت جدید پیش‌فرض یا انتشار عمومی نشود.

### مواردی که هنوز تأیید نشده‌اند

- نسخه و commit دقیق AARهای فعلی VANTIS: **تأیید نشد**.
- پشتیبانی Jc/Jmin/Jmax در همان باینری AAR: **تأیید نشد**.
- سازگاری API فورک amnezia-box با API فعلی libbox: **تأیید نشد**.
- انتشار رسمی Maven artifact برای tunnel ماژول Amnezia: در مخزن رسمی به‌عنوان درخواست باز مطرح شده و artifact رسمی پیدا نشد.
- امکان تحویل مستقیم TUN descriptor از backend رسمی Amnezia به VpnService فعلی VANTIS بدون بازطراحی: **تأیید نشد**.
- راه ساده و مستقل از موتور برای ارسال صحیح junk packetهای AWG: **تأیید نشد**.

## منابع اصلی

1. [AmneziaWG Android](https://github.com/amnezia-vpn/amneziawg-android)
2. [AmneziaWG Android Releases](https://github.com/amnezia-vpn/amneziawg-android/releases)
3. [AmneziaWG Android tunnel build](https://github.com/amnezia-vpn/amneziawg-android/blob/master/tunnel/build.gradle.kts)
4. [AmneziaWG Android tunnel manifest](https://github.com/amnezia-vpn/amneziawg-android/blob/master/tunnel/src/main/AndroidManifest.xml)
5. [AmneziaWG Go](https://github.com/amnezia-vpn/amneziawg-go)
6. [AmneziaWG Go LICENSE](https://github.com/amnezia-vpn/amneziawg-go/blob/master/LICENSE)
7. [Amnezia Box](https://github.com/amnezia-vpn/amnezia-box)
8. [Amnezia Box consumer guide](https://github.com/amnezia-vpn/amnezia-box/blob/master/docs/amnezia/consumer.md)
9. [Amnezia Box release policy](https://github.com/amnezia-vpn/amnezia-box/blob/master/docs/amnezia/release.md)
10. [sing-box issue #4728: AmneziaWG 3.1 support](https://github.com/SagerNet/sing-box/issues/4728)
11. [Android VpnService API](https://developer.android.com/reference/android/net/VpnService)
12. [Android VPN developer guide](https://developer.android.com/develop/connectivity/vpn)
13. [VANTIS VPNService.kt](https://github.com/davoodshadkamasl-netizen/vantis-android/blob/dev/app/src/main/java/io/nekohasekai/sfa/bg/VPNService.kt)
14. [VANTIS BoxService.kt](https://github.com/davoodshadkamasl-netizen/vantis-android/blob/dev/app/src/main/java/io/nekohasekai/sfa/bg/BoxService.kt)
15. [VANTIS app/build.gradle.kts](https://github.com/davoodshadkamasl-netizen/vantis-android/blob/dev/app/build.gradle.kts)
