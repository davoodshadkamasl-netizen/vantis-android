# طرح طراحی پنل شخصی خصوصی بر پایه فورک BPB

**وضعیت:** سند طراحی؛ هنوز هیچ کد یا تنظیمی تغییر نکرده است.  
**مخزن کاری:** davoodshadkamasl-netizen/vantis-android  
**شاخه مبنا:** dev  
**مبنای فنی:** مخزن‌های رسمی [BPB-Worker-Panel](https://github.com/bia-pain-bache/BPB-Worker-Panel) و [BPB-Wizard](https://github.com/bia-pain-bache/BPB-Wizard)، با ارجاع به فایل و محدوده خطوط.  
**فرض طراحی:** هر فرد حساب Cloudflare خودش را دارد و Worker مستقل خودش را از داشبورد همان حساب ایجاد می‌کند؛ هیچ حساب، توکن، Worker یا کلید خصوصی مشترکی بین افراد وجود ندارد.

> **وضعیت قراردادی، با تفکیک نسخه‌ها:** سند مربوط **Cloudflare Self-Serve Subscription Agreement** است، نه Service-Specific Terms. در نسخه‌ای که در تاریخ این بازبینی (۲۱ دسامبر ۲۰۲۶) از صفحه رسمی Terms به‌عنوان نسخه جاری نمایش داده می‌شود، بند **2.2.1(j)** زیر عنوان **2.2 Use of Services → 2.2.1 Restrictions** آمده است. متن بند: “use the Services to provide a virtual private network or other similar proxy services.” مقدمه بند 2.2.1 می‌گوید موارد فهرست‌شده ممنوع‌اند، مگر آنکه Cloudflare صریحاً و کتبی اجازه داده باشد. نسخه به‌روزشده‌ای که از **۱۵ ژانویه ۲۰۲۷** اجرا می‌شود نیز همین ممنوعیت را در بند 2.2.1(j) حفظ کرده است. بنابراین تا زمان دریافت اجازه کتبی برای کاربرد مشخص یا انتخاب میزبان مجاز دیگر، استقرار تونل VPN/Proxy روی Workers در این طرح متوقف می‌ماند.  
> منابع رسمی: [نسخه جاری Self-Serve Subscription Agreement، بند 2.2.1(j)](https://www.cloudflare.com/terms/) · [نسخه به‌روزشده، مؤثر از ۱۵ ژانویه ۲۰۲۷](https://www.cloudflare.com/terms-update/)

---

## ۱. چیزهایی که از فورک حذف می‌شوند

حذف باید کامل باشد؛ پنهان‌کردن دکمه در رابط کافی نیست. مسیرهای API، توابع backend، تنظیمات، وابستگی‌ها و متن‌های راهنما نیز باید حذف شوند.

| جزء | حذف دقیق | مدرک در سورس BPB |
|---|---|---|
| BPB-Wizard و نصب‌کننده | تمام ارجاع‌ها و لینک‌های Wizard، مسیر نصب یک‌کلیکی، رمزگشایی Private Link، فرم دریافت API Token و منطق استقرار از Wizard | [Wizard Web، دریافت Token و اجرای Deploy](https://github.com/bia-pain-bache/BPB-Wizard/blob/main/web/src/index.ts#L12-L65) · [RELEASE.md، الزام Wizard و نبود نصب دستی](https://github.com/bia-pain-bache/BPB-Worker-Panel/blob/main/RELEASE.md#L1-L8) |
| هر نوع Cloudflare API Token | حذف apiToken، accID و accEmail از تنظیمات Embed‌شده، کد Worker و همه درخواست‌های Cloudflare API؛ هیچ Token در KV، Secret، سورس یا مرورگر ذخیره نشود | [settings.ts، خواندن EMBEDED_SETTINGS و apiToken](https://github.com/bia-pain-bache/BPB-Worker-Panel/blob/main/src/settings/settings.ts#L20-L60) · [workers.ts، Bearer Token برای Deploy و Delete](https://github.com/bia-pain-bache/BPB-Worker-Panel/blob/main/src/api/workers.ts#L1-L90) |
| به‌روزرسانی از داخل پنل | حذف دکمه Update، مسیر panel/update-panel، تابع updatePanel، دریافت خودکار آخرین Release از GitHub و هر کد بازنویسی Worker | [panel.ts، updatePanel route و handler](https://github.com/bia-pain-bache/BPB-Worker-Panel/blob/main/src/handlers/panel.ts#L15-L110) · [script.js، checkVersion و فراخوانی اولیه](https://github.com/bia-pain-bache/BPB-Worker-Panel/blob/main/src/assets/panel/script.js#L18-L100) |
| حذف Worker از داخل پنل | حذف دکمه Delete، مسیر panel/delete-panel، تابع deletePanel و درخواست DELETE به Cloudflare API؛ حذف Worker فقط از داشبورد مالک حساب انجام شود | [panel.ts، deletePanel route و handler](https://github.com/bia-pain-bache/BPB-Worker-Panel/blob/main/src/handlers/panel.ts#L20-L125) · [workers.ts، deleteWorker](https://github.com/bia-pain-bache/BPB-Worker-Panel/blob/main/src/api/workers.ts#L65-L100) |
| ربات تلگرام | حذف UI، ذخیره Bot Token، Webhook، فرمان‌ها، ارسال Subscription/QR/کانفیگ و هشدار مصرف | [telegram.ts](https://github.com/bia-pain-bache/BPB-Worker-Panel/blob/main/src/api/telegram.ts#L1-L80) · [panel.ts، اتصال تنظیمات Telegram](https://github.com/bia-pain-bache/BPB-Worker-Panel/blob/main/src/handlers/panel.ts#L130-L185) |
| آمار مصرف | حذف getUsage، مسیر panel/usage، کد نمایش آمار و درخواست GraphQL به Cloudflare | [usage.ts](https://github.com/bia-pain-bache/BPB-Worker-Panel/blob/main/src/api/usage.ts#L1-L90) · [script.js، getUsage و فراخوانی آن](https://github.com/bia-pain-bache/BPB-Worker-Panel/blob/main/src/assets/panel/script.js#L1-L70) |
| GeoJS و icanhazip | حذف درخواست‌های دریافت IP عمومی و IP خروجی Cloudflare از مرورگر | [script.js، fetchIPInfo](https://github.com/bia-pain-bache/BPB-Worker-Panel/blob/main/src/assets/panel/script.js#L220-L270) |
| ip-api | حذف تمام درخواست‌های http://ip-api.com، شامل دریافت موقعیت IP و Batch lookup | [panel.ts، getMyIP](https://github.com/bia-pain-bache/BPB-Worker-Panel/blob/main/src/handlers/panel.ts#L225-L255) · [proxy-ip.ts، geoLookupBatch](https://github.com/bia-pain-bache/BPB-Worker-Panel/blob/main/src/handlers/proxy-ip.ts#L1-L115) |
| Proxy IP عمومی | حذف میزبان پیش‌فرض bpb.yousef.isegaro.com، فهرست IPهای عمومی، Proxy IP page، scanner و test؛ فقط endpointهایی که مالکشان خود کاربر است قابل استفاده‌اند | [settings.ts، _public_proxy_ip_ و مقدار پیش‌فرض](https://github.com/bia-pain-bache/BPB-Worker-Panel/blob/main/src/settings/settings.ts#L10-L55) · [proxy-ip.ts](https://github.com/bia-pain-bache/BPB-Worker-Panel/blob/main/src/handlers/proxy-ip.ts#L1-L150) |
| کلیدهای ثابت WARP | حذف هر دو Private Key و تمام fallbackهای کلید/حساب ثابت؛ در صورت شکست ثبت‌نام، خطا برگردد و حساب ساختگی یا مشترک استفاده نشود | [settings.ts، default warpAccounts](https://github.com/bia-pain-bache/BPB-Worker-Panel/blob/main/src/settings/settings.ts#L95-L130) · [warp.ts، fallback به defaultWarpAccounts](https://github.com/bia-pain-bache/BPB-Worker-Panel/blob/main/src/api/warp.ts#L1-L65) |
| شناسه‌های پیش‌فرض و تنظیمات مخفی | حذف هر Proxy IP، UUID، Trojan Password، Fallback یا DNS پنهان و ثابت؛ همه مقادیر حساس باید در زمان نصب توسط همان مالک تنظیم شوند | [settings.ts، EMBEDED_SETTINGS و defaults](https://github.com/bia-pain-bache/BPB-Worker-Panel/blob/main/src/settings/settings.ts#L20-L60) · [RELEASE.md، ثابت‌های hardcoded](https://github.com/bia-pain-bache/BPB-Worker-Panel/blob/main/RELEASE.md#L1-L25) |

**معیار تکمیل حذف:** جست‌وجوی کل مخزن نباید هیچ ارجاع اجرایی به apiToken، CF_ACCOUNT_ID، api.cloudflare.com، api.telegram.org، geojs.io، icanhazip.com، ip-api.com، bpb.yousef.isegaro.com، مسیرهای update/delete یا کلیدهای WARP ثابت باقی بگذارد. موارد صرفاً مستنداتی باید توضیح دهند چرا حذف شده‌اند، نه اینکه راه‌اندازی مجددشان را پیشنهاد کنند.

## ۲. قابلیت‌هایی که می‌مانند

### ۲.۱ VLESS

**تصمیم: نگه‌داری در لایه ساخت پروفایل، مشروط به میزبان مجاز.**

- VLESS یکی از دو پروتکل پیش‌فرض سورس فعلی است.
- فقط یک مسیر ساده برای ساخت، نمایش، کپی و لغو UUID هر کاربر باقی بماند.
- UUID برای هر کاربر مستقل و تصادفی باشد؛ یک UUID مشترک بین نزدیکان استفاده نشود.
- مسیرهای Fragment، UDP Noise، Chain Proxy، Upstream Proxy، Proxy IP عمومی و تنظیمات آزمایشی در نسخه پایه حذف شوند؛ افزودن دوباره نیازمند توجیه و تست مستقل است.

مدرک وجود پروتکل: [settings.ts، protocols و subscription categories](https://github.com/bia-pain-bache/BPB-Worker-Panel/blob/main/src/settings/settings.ts#L125-L175) · [subscription.ts، مسیر Normal](https://github.com/bia-pain-bache/BPB-Worker-Panel/blob/main/src/handlers/subscription.ts#L1-L55)

### ۲.۲ Trojan

**تصمیم: نگه‌داری به‌عنوان گزینه دوم، مشروط به میزبان مجاز.**

- رمز Trojan برای هر کاربر مستقل و تصادفی باشد.
- رمز در خروجی Subscription/کانفیگ فقط به همان کاربر تحویل داده شود.
- هیچ رمز پیش‌فرض یا یکسانی برای همه کاربران وجود نداشته باشد.
- Trojan صرفاً به‌خاطر داشتن نام پروتکل، امنیت بیشتری از VLESS ایجاد نمی‌کند؛ انتخاب آن باید بر اساس سازگاری و تست باشد.

مدرک وجود Trojan در پروتکل‌های فعلی: [settings.ts، مقدار protocols](https://github.com/bia-pain-bache/BPB-Worker-Panel/blob/main/src/settings/settings.ts#L185-L220)

### ۲.۳ رمز پنل با هش امن

**تصمیم: نگه‌داری، اما پیاده‌سازی فعلی باید جایگزین شود.**

کد فعلی رمز را به‌صورت متن ساده در KV ذخیره می‌کند و مقدار ورودی را مستقیماً با آن مقایسه می‌کند؛ این روش قابل قبول نیست.  
[auth.ts، مقایسه مستقیم رمز](https://github.com/bia-pain-bache/BPB-Worker-Panel/blob/main/src/auth/auth.ts#L15-L45) · [auth.ts، ذخیره مستقیم رمز در KV](https://github.com/bia-pain-bache/BPB-Worker-Panel/blob/main/src/auth/auth.ts#L65-L105)

الزام نسخه جدید:

1. رمز خام پس از ثبت اولیه ذخیره نشود.
2. برای هر رمز Salt تصادفی و یکتا ساخته شود.
3. الگوریتم ترجیحی Argon2id با حداقل تنظیم پیشنهادی OWASP یعنی 19 MiB حافظه، دو دور و یک درجه موازی‌سازی باشد.
4. اگر Argon2id در Runtime انتخابی قابل استفاده نبود، الگوریتم جایگزین باید با مستندات و تست انتخاب شود؛ PBKDF2-HMAC-SHA-256 با 600,000 تکرار گزینه‌ای است که OWASP برای شرایط نیازمند FIPS ذکر می‌کند، نه جایگزین خودکار و بدون تست.
5. محدودیت CPU پلن رایگان Workers برابر 10 ms برای هر درخواست است؛ سازگاری و زمان اجرای KDF باید روی Runtime واقعی اندازه‌گیری شود. اگر از سقف عبور کرد، نباید با کاهش بی‌ضابطه تعداد تکرارها امنیت را قربانی کرد.
6. محدودسازی تلاش ورود، زمان‌سنجی امن مقایسه، Cookie با HttpOnly، Secure، SameSite=Strict و انقضای نشست الزامی است.

منابع: [OWASP Password Storage Cheat Sheet](https://cheatsheetseries.owasp.org/cheatsheets/Password_Storage_Cheat_Sheet.html) · [Cloudflare Workers limits](https://developers.cloudflare.com/workers/platform/limits/) · [کد فعلی auth.ts](https://github.com/bia-pain-bache/BPB-Worker-Panel/blob/main/src/auth/auth.ts#L15-L105)

### ۲.۴ WARP و WARP Pro

**تصمیم: مشروط؛ در نسخه پایه خاموش و خارج از محدوده استقرار اولیه.**

WARP باید برای هر فرد یک حساب مستقل داشته باشد؛ هیچ Private Key، Public Key، client_id، reserved یا IPv6 بین کاربران به اشتراک گذاشته نشود.

طرح فنی پیشنهادی برای هر فرد:

1. روی دستگاه یا محیط امن همان فرد یک جفت‌کلید X25519 تازه تولید شود.
2. Private Key همان‌جا باقی بماند و هرگز به پنل مرکزی یا کاربر دیگر ارسال نشود.
3. فقط Public Key برای ثبت‌نام همان فرد ارسال شود.
4. پاسخ ثبت‌نام، در صورت معتبر بودن، اطلاعات اختصاصی همان حساب مانند peer public key، آدرس و client_id را برگرداند.
5. reserved از داده ثبت‌نام همان فرد استخراج شود؛ مقدار ثابت یا کپی‌شده مجاز نیست.
6. در صورت شکست ثبت‌نام، WARP برای همان فرد غیرفعال بماند؛ fallback ثابت وجود نداشته باشد.
7. کلید خصوصی فقط در دستگاه صاحب حساب یا فضای رمزنگاری‌شده‌ای که خود او کنترل می‌کند ذخیره شود.

**محدودیت مهم:** سورس فعلی دو جفت‌کلید را در سمت Worker تولید و حساب‌ها را در KV ذخیره می‌کند؛ این با مدل «هر فرد مالک کلید خودش» یکسان نیست.  
[warp.ts، تولید کلید و ثبت‌نام](https://github.com/bia-pain-bache/BPB-Worker-Panel/blob/main/src/api/warp.ts#L1-L80)

endpoint فعلی https://api.cloudflareclient.com/v0a4005/reg در کد استفاده شده، اما مستند رسمی عمومی Cloudflare برای قرارداد، پایداری و مجازبودن استفاده برنامه‌ای از آن در این سناریو پیدا نشد: **تأیید نشد**. تا تأیید مستقل API و شرایط استفاده، ساخت حساب خودکار WARP نباید فعال شود.

**WARP Pro حساب یا طرح اشتراک جداگانه Cloudflare نیست؛ در کد BPB نام یک دسته خروجی/روش ساخت کانفیگ‌های WARP با ترکیب‌های متفاوت است.** بنابراین هر خروجی Pro نیز باید از حساب WARP اختصاصی همان کاربر استفاده کند و نباید به کلید مشترک متکی باشد.  
[subscription.ts، تفکیک مسیرهای warp و warp-pro](https://github.com/bia-pain-bache/BPB-Worker-Panel/blob/main/src/handlers/subscription.ts#L35-L95)

---

## ۳. استقرار دستی بدون Token

### ۳.۱ اصل معماری

- هر فرد با حساب Cloudflare خودش وارد داشبورد می‌شود.
- Worker را خودش ایجاد و Deploy می‌کند.
- پروژه هیچ API Token، OAuth Token یا دسترسی مدیریتی به حساب Cloudflare نمی‌گیرد.
- هیچ نصب‌کننده، Wizard، لینک خصوصی نصب یا سرویس Deploy شخص ثالث وجود ندارد.
- عملیات تغییر یا حذف Worker فقط از داشبورد همان مالک انجام می‌شود.
- اتصال GitHub به Cloudflare برای Deploy خودکار در نسخه اول استفاده نمی‌شود؛ فایل نهایی را مالک به‌صورت دستی وارد می‌کند.

**توجه:** راهنمای زیر فقط مراحل عمومی داشبورد را توضیح می‌دهد. استقرار Worker برای عبور ترافیک VPN/Proxy تا زمانی که Cloudflare کتبی مجاز ندانسته، نباید انجام شود. اگر Cloudflare این کاربرد را مجاز نداند، میزبان بخش داده/تونل باید جدا از Workers انتخاب شود.

### ۳.۲ چرا فایل آماده فعلی قابل چسباندن نیست؟

نسخه فعلی BPB v5 صریحاً می‌گوید نصب دستی پشتیبانی نمی‌شود و فقط از Wizard آنلاین نصب می‌شود. همچنین init در نبود EMBEDED_SETTINGS خطا می‌دهد.  
[RELEASE.md](https://github.com/bia-pain-bache/BPB-Worker-Panel/blob/main/RELEASE.md#L1-L8) · [settings.ts، شرط EMBEDED_SETTINGS](https://github.com/bia-pain-bache/BPB-Worker-Panel/blob/main/src/settings/settings.ts#L20-L45)

مخزن TypeScript چندفایلی است و فایل‌های خام src/*.ts را نمی‌توان به‌جای یک Worker کامل در ویرایشگر داشبورد چسباند. اسکریپت Build با esbuild و پردازش Assetها یک فایل dist/worker.js تولید می‌کند.  
[package.json، دستور build](https://github.com/bia-pain-bache/BPB-Worker-Panel/blob/main/package.json#L1-L25) · [scripts/build.js، تولید dist/worker.js](https://github.com/bia-pain-bache/BPB-Worker-Panel/blob/main/scripts/build.js#L1-L100)

پس قبل از راهنمای نصب واقعی، فورک باید اصلاح شود تا:
- به Wizard و EMBEDED_SETTINGS وابسته نباشد؛
- مقادیر را از Environment Variables، Secrets و KV binding دریافت کند؛
- هیچ Cloudflare API Token نداشته باشد؛
- Build یک فایل قابل استقرار و قابل کپی تولید کند.

### ۳.۳ راهنمای ساده برای مالک Worker

این مراحل پس از آماده‌شدن نسخه دستی و فقط برای کاربردی که Cloudflare کتبی اجازه داده باشد قابل اجرا هستند:

1. وارد داشبورد حساب Cloudflare خودتان شوید.
2. از بخش **Workers & Pages** گزینه **Create application** و سپس **Create Worker** را انتخاب کنید و Worker اولیه را Deploy کنید.  
   [راهنمای رسمی ساخت Worker از داشبورد](https://developers.cloudflare.com/workers/get-started/dashboard/)
3. از بخش **Workers KV** یک Namespace جدید بسازید؛ نام پیشنهادی private-panel-data است.  
   [راهنمای رسمی ساخت KV Namespace](https://developers.cloudflare.com/kv/concepts/kv-namespaces/)
4. وارد Worker شوید و به **Settings → Bindings → Add → KV Namespace** بروید. نام Binding را دقیقاً kv بگذارید و Namespace ساخته‌شده را انتخاب کنید. سپس Deploy کنید.  
   [راهنمای رسمی KV Binding در داشبورد](https://developers.cloudflare.com/kv/concepts/kv-namespaces/)
5. در **Settings → Variables and Secrets** مقادیر لازم را اضافه کنید. نام‌ها در طراحی پیشنهادی زیر آمده‌اند؛ تا قبل از پیاده‌سازی کد جدید، این نام‌ها در BPB فعلی کار نمی‌کنند.
6. وارد **Edit code** شوید، کد اولیه را کامل جایگزین کنید و فقط فایل نهایی Build‌شده یعنی dist/worker.js را از Release فورک خودتان Paste کنید. فایل‌های TypeScript خام یا کد Wizard را Paste نکنید.
7. Save و Deploy را بزنید؛ سپس صفحه پنل را باز کنید و آزمون ورود، ذخیره KV و تولید خروجی را انجام دهید.
8. برای به‌روزرسانی، نسخه جدید را از Release بررسی‌شده دریافت و دستی در همان Worker جایگزین کنید. برای حذف، Worker را از داشبورد Cloudflare همان حساب Delete کنید.

مبنای مراحل داشبورد: [Create Worker](https://developers.cloudflare.com/workers/get-started/dashboard/) · [Edit code و Deploy](https://developers.cloudflare.com/workers/versions-and-deployments/gradual-deployments/) · [KV Binding](https://developers.cloudflare.com/kv/concepts/kv-namespaces/)

### ۳.۴ متغیرها و Secretهای پیشنهادی

این نام‌ها **طرح پیشنهادی** هستند و هنوز در کد فعلی تعریف نشده‌اند.

| نام | نوع پیشنهادی | کاربرد |
|---|---|---|
| kv | KV Namespace Binding | ذخیره داده‌های غیرحساس پنل، فهرست کاربران و تنظیمات |
| PANEL_USERNAME | Variable | شناسه ورود مدیر همان Worker |
| PANEL_PASSWORD_HASH | Secret | Hash رمز پنل؛ نه رمز خام |
| PANEL_SESSION_SECRET | Secret | امضای نشست‌ها |
| PANEL_PATH | Secret | مسیر تصادفی ورود پنل، اگر در طراحی نهایی حفظ شود |
| VLESS_UUID | Secret | شناسه اختصاصی اتصال VLESS |
| TROJAN_PASSWORD | Secret | رمز اختصاصی Trojan |
| PUBLIC_HOST | Variable | نام میزبان انتخاب‌شده و مجاز، در صورت نیاز |

هیچ‌کدام از موارد زیر نباید وجود داشته باشند: CF_API_TOKEN، apiToken، CF_ACCOUNT_ID یا accID.

برای افزودن Variable یا Secret در داشبورد: **Worker → Settings → Variables and Secrets → Add**؛ داده محرمانه باید از نوع Secret باشد، نه Text Variable.  
[مستند رسمی Variables](https://developers.cloudflare.com/workers/configuration/environment-variables/) · [مستند رسمی Secrets](https://developers.cloudflare.com/workers/configuration/secrets/)

برای دسترسی به KV باید Binding ساخته شود؛ صرف ساخت Namespace کافی نیست.  
[مستند رسمی KV Bindings](https://developers.cloudflare.com/kv/concepts/kv-bindings/)

**نکته سازگاری:** تنظیمات فعلی Deploy از nodejs_compat استفاده می‌کند. نسخه نهایی باید Compatibility Date و Flags را در مستند Release اعلام کند؛ این تنظیمات را نباید حدس زد یا از نسخه‌ای به نسخه دیگر کپی کورکورانه کرد.  
[workers.ts، compatibility_flags](https://github.com/bia-pain-bache/BPB-Worker-Panel/blob/main/src/api/workers.ts#L1-L30) · [Cloudflare Node.js compatibility](https://developers.cloudflare.com/workers/runtime-apis/nodejs/)

---

## ۴. مدل تهدید و حریم خصوصی

### ۴.۱ چه کسی چه چیزی را می‌بیند؟

| طرف | اطلاعاتی که می‌تواند ببیند | محدودیت/توضیح |
|---|---|---|
| Cloudflare | IP مبدأ اتصال به Worker، زمان و حجم درخواست‌ها، متادیتای شبکه، کد Worker، داده‌های ذخیره‌شده در سرویس‌های خودش و لاگ‌های فعال | حذف GeoIP و Telegram، دید Cloudflare نسبت به ترافیک و Runtime را حذف نمی‌کند. قرارداد Cloudflare امکان پایش Network Data برای ارائه سرویس و امنیت شبکه را تصریح می‌کند. |
| ISP یا اپراتور اینترنت کاربر | IP مقصد اتصال، زمان، حجم و الگوی ترافیک؛ ممکن است نوع اتصال را از متادیتا حدس بزند | در صورت رمزنگاری صحیح، محتوای رمز‌شده را مستقیماً نمی‌خواند؛ اما رمزنگاری، متادیتا و مقصد IP را پنهان نمی‌کند. |
| صاحب همان Worker | سورس و تنظیمات Worker، داده‌های KV، مقادیر پیکربندی، خروجی‌های Subscription و هر لاگی که در حسابش فعال باشد | مالک Worker می‌تواند کد را تغییر دهد؛ بنابراین می‌تواند نسخه‌ای بسازد که اطلاعات را ثبت یا ارسال کند. |
| کاربر دیگر | فقط اطلاعاتی که عمداً در اختیارش قرار می‌گیرد؛ در معماری مستقل نباید به KV یا Secret فرد دیگر دسترسی داشته باشد | اشتراک‌گذاری فایل کانفیگ، UUID، رمز Trojan یا Private Key باعث از دست‌رفتن این جداسازی می‌شود. |

منابع Cloudflare:  
[SSA، بند 2.5.5 درباره Network Data و پایش ترافیک شبکه](https://www.cloudflare.com/terms/#:~:text=Cloudflare%20may%20monitor%20and%20inspect%20the%20traffic) · [Workers Logs](https://developers.cloudflare.com/workers/observability/logs/workers-logs/) · [Cloudflare Privacy Policy](https://www.cloudflare.com/privacypolicy/)

### ۴.۲ خطرهای باقی‌مانده

1. **اعتماد به میزبان:** حذف Token شخص ثالث، Cloudflare را از زنجیره اعتماد حذف نمی‌کند؛ Worker و KV همچنان روی زیرساخت Cloudflare اجرا و ذخیره می‌شوند.
2. **لاگ‌ها:** باید وضعیت Workers Logs و هر نوع Logpush/Observability در هر حساب بررسی شود. خاموش‌بودن کامل ثبت داده در تمام مسیرها: **تأیید نشد**.
3. **مالک Worker:** هر شخصی که دسترسی مدیریتی به حساب Cloudflare داشته باشد می‌تواند کد، Secret و KV همان Worker را تغییر دهد یا حذف کند.
4. **نشت کانفیگ:** لینک Subscription، UUID و رمز Trojan مانند Credential هستند؛ افشای آن‌ها امکان استفاده غیرمجاز می‌دهد. باید قابلیت لغو و تعویض مستقل وجود داشته باشد.
5. **حمله به پنل:** رمز قوی، Hash مناسب، محدودیت تلاش ورود، Cookie امن، کنترل CSRF و اعتبارسنجی ورودی لازم‌اند.
6. **وابستگی زنجیره تأمین:** فایل Buildشده باید از Commit مشخص و Release نسخه‌بندی‌شده تولید شود؛ فایل آماده ناشناس یا latest بدون بازبینی پذیرفته نیست.
7. **محدودیت پلن:** Workers Free طبق مستند فعلی سقف CPU برابر 10 ms برای هر درخواست و محدودیت تعداد درخواست دارد؛ تناسب عملکرد پنل و الگوریتم Hash با این سقف باید آزمایش شود.  
   [Workers Limits](https://developers.cloudflare.com/workers/platform/limits/)
8. **محدودیت KV:** KV یک Binding است و داده‌ها در زیرساخت Cloudflare ذخیره می‌شوند؛ «ذخیره محلی روی دستگاه» محسوب نمی‌شود.  
   [KV overview](https://developers.cloudflare.com/kv/concepts/kv-bindings/)

### ۴.۳ شرایط استفاده Cloudflare؛ متن دقیق، دامنه و استثنا

**نام سند:** Cloudflare Self-Serve Subscription Agreement. این ممنوعیت در سند اصلی اشتراک Self-Serve آمده است؛ برای استناد به آن نباید نام Service-Specific Terms را به‌عنوان منبع بند معرفی کرد. بند 1 قرارداد می‌گوید استفاده از Services علاوه بر این توافق‌نامه تابع Service-Specific Terms و محدودیت‌های طرح/محصول نیز هست، اما ممنوعیت مورد بحث مستقیماً در خود توافق‌نامه Self-Serve قرار دارد.

**نسخه جاری در تاریخ بازبینی (۲۱ دسامبر ۲۰۲۶):** صفحه رسمی [Cloudflare Terms](https://www.cloudflare.com/terms/) در ابتدای سند اعلام می‌کند نسخه به‌روزشده از ۱۵ ژانویه ۲۰۲۷ مؤثر می‌شود؛ بنابراین متن نمایش‌داده‌شده پیش از آن تاریخ نسخه جاری است. محل دقیق بند: **2.2 Use of Services → 2.2.1 Restrictions → (j)**. متن انگلیسی بند (نقل کوتاه): “use the Services to provide a virtual private network or other similar proxy services.” ترجمه خلاصه: استفاده از Services برای ارائه VPN یا خدمات پراکسی مشابه ممنوع است. مقدمه بند 2.2.1 دامنه استثنا را مشخص می‌کند: مگر آنکه Cloudflare صریحاً و کتبی اجازه داده باشد. [منبع رسمی، بند 2.2.1(j)](https://www.cloudflare.com/terms/)

**نسخه بعدی:** [نسخه به‌روزشده قرارداد](https://www.cloudflare.com/terms-update/) با تاریخ اجرای **۱۵ ژانویه ۲۰۲۷** نیز همین متن را در بند 2.2.1(j) دارد. این نسخه در تاریخ بازبینی هنوز آینده‌نگر است و نباید به‌جای نسخه جاری معرفی شود.

**آیا استفاده شخصی و طرح رایگان مستثنا هستند؟**
- در متن بند 2.2.1(j) هیچ استثنای صریحی برای استفاده شخصی، خصوصی، خانوادگی یا تعداد کم کاربران نوشته نشده است.
- ممنوعیت به‌صورت کلی درباره استفاده از “Services” نوشته شده است. بند 1، Services را تعریف می‌کند و بند 2.6 نیز Free Services را به‌عنوان خدمات رایگان Cloudflare ذیل همین توافق‌نامه تعریف می‌کند. در بند 2.2.1(j) عبارت «فقط طرح پولی» یا استثنای Free plan وجود ندارد؛ بنابراین رایگان‌بودن پلن به‌خودی‌خود مجوز یا استثنا ایجاد نمی‌کند.
- با این حال، متن بند از فعل “provide” استفاده می‌کند و صریحاً مثال «استفاده شخصیِ صرفاً برای خود فرد» را جداگانه تعریف نکرده است. بنابراین از متن به‌تنهایی نمی‌توان با قطعیت حقوقی نتیجه گرفت که هر نوع تونل شخصیِ صرفاً self-use حتماً مصداق “provide a virtual private network” است یا نیست. **نتیجه دقیق: استثنای شخصی در متن وجود ندارد؛ شمول قطعی هر سناریوی صرفاً self-use بدون تفسیر رسمی Cloudflare تأیید نشد.**
- اگر Worker برای دسترسی VPN/Proxy به نزدیکان یا اشخاص دیگر سرویس بدهد، علاوه بر بند (j)، بند **2.2.1(a)** نیز باید جداگانه بررسی شود؛ آن بند اجاره، قرض‌دادن یا فروش دسترسی به Services به اشخاص ثالث و ثبت‌نام به نمایندگی از شخص ثالث را، مگر با اجازه کتبی، منع می‌کند. متن، «نزدیکان» را به‌عنوان استثنای مستقل نام نمی‌برد.

**استثنا:** تنها استثنایی که خود بند 2.2.1 بیان می‌کند، اجازه صریح و کتبی Cloudflare است. در منابع رسمی بررسی‌شده، استثنای عمومی برای استفاده شخصی، خانوادگی یا Free plan پیدا نشد. مجازبودن سناریوی دقیق این پروژه بدون پاسخ کتبی Cloudflare: **تأیید نشد**.

**تصمیم اجرایی:** این متن برای متوقف‌کردن استقرار Workerهای VPN/Proxy تا زمان دریافت اجازه کتبی یا انتخاب میزبان مجاز کافی است؛ اما سند نباید ادعا کند که قرارداد صریحاً همه استفاده‌های صرفاً شخصی را با قطعیت پوشش می‌دهد. تغییر نام پروتکل، مسیر یا پورت نیز مجوز قراردادی ایجاد نمی‌کند. اگر اجازه کتبی صادر نشود، باید میزبان دیگری که این نوع استفاده را مجاز می‌داند انتخاب شود؛ هزینه و امکان گزینه رایگان: **تأیید نشد**.

---

## ۵. تکلیف GPL-3.0 برای استفاده خودم و نزدیکان

هر دو مخزن BPB-Worker-Panel و BPB-Wizard فایل GPL-3.0 دارند. برای این فورک، مجوز BPB-Worker-Panel و مجوز هر وابستگی ثالث باید جداگانه حفظ و بررسی شوند.  
[BPB-Worker-Panel LICENSE](https://github.com/bia-pain-bache/BPB-Worker-Panel/blob/main/LICENSE) · [BPB-Wizard LICENSE](https://github.com/bia-pain-bache/BPB-Wizard/blob/main/LICENSE)

- اگر فقط خودم یک نسخه را اجرا و تغییر دهم و هیچ نسخه‌ای به شخص دیگری تحویل ندهم، GPL-3.0 الزام انتشار عمومی تغییرات خصوصی ایجاد نمی‌کند.
- اگر فایل Worker، فایل Buildشده، سورس یا نسخه تغییر‌یافته را به نزدیکان بدهم تا هرکدام روی حساب خود Deploy کنند، این تحویل نسخه نرم‌افزار است و الزامات توزیع GPL-3.0 مطرح می‌شود.
- در توزیع باید متن GPL-3.0، اعلان‌های Copyright و License موجود حفظ شوند؛ تغییرات و تاریخ تغییر اعلام شوند؛ گیرنده به Corresponding Source همان نسخه و حقوق GPL دسترسی داشته باشد.
- نسخه مشتق‌شده‌ای که توزیع می‌شود باید تحت GPL-3.0 و بدون محدودیت اضافی ناسازگار عرضه شود.
- صرف دسترسی نزدیکان به یک سرویس از طریق شبکه، بدون تحویل کپی برنامه، در GPL-3.0 به‌تنهایی الزام متناظر AGPL ایجاد نمی‌کند؛ اما این پروژه با فرض Worker مستقل برای هر نفر، کپی Build یا سورس را به هر فرد تحویل می‌دهد.

مستندات: [GPL-3.0، بخش 0 و تعریف Convey](https://www.gnu.org/licenses/gpl-3.0.html#section0) · [بخش 4، انتقال کپی‌های عیناً مشابه](https://www.gnu.org/licenses/gpl-3.0.html#section4) · [بخش 5، نسخه‌های تغییر‌یافته](https://www.gnu.org/licenses/gpl-3.0.html#section5) · [بخش 6، انتقال Object Code](https://www.gnu.org/licenses/gpl-3.0.html#section6)

این جمع‌بندی توضیح مجوز است، نه نظر حقوقی اختصاصی درباره وضعیت قضایی یا قوانین کشور محل استفاده.

---

## ۶. برآورد PRهای کوچک و ترتیب اجرا

**این سند به‌تنهایی هیچ کدی را تغییر نمی‌دهد.** برآورد زیر فقط برنامه پیشنهادی پس از تأیید معماری و حل مانع شرایط Cloudflare است.

| ترتیب | PR پیشنهادی | محدوده کوچک | شرط پذیرش |
|---:|---|---|---|
| 1 | حذف Wizard و وابستگی به Token | حذف Wizard، Private Link، apiToken، accID، accEmail و تمام Cloudflare API calls مدیریتی | جست‌وجوی سورس هیچ Token یا مسیر Deploy/Delete مبتنی بر API باقی نگذارد |
| 2 | حذف Update/Delete و ارتباطات بیرونی | حذف updater، Telegram، Usage، GeoIP، IP-checker، Proxy IP و میزبان عمومی | تست شبکه نشان دهد این درخواست‌ها از پنل ارسال نمی‌شوند |
| 3 | اصلاح احراز هویت | حذف رمز خام، افزودن Hash+Salt، محدودیت تلاش ورود و نشست امن | تست ذخیره‌سازی نشان دهد رمز خام در KV/Logs وجود ندارد؛ KDF روی پلن هدف زیر محدودیت Runtime کار کند |
| 4 | آماده‌سازی نصب دستی | جداسازی تنظیمات از EMBEDED_SETTINGS، استفاده از KV binding و Secrets/Variables، تولید dist/worker.js قابل Deploy از داشبورد | Deploy دستی از حساب خود مالک بدون API Token و بدون Wizard انجام شود؛ فقط در کاربرد مجاز |
| 5 | ساده‌سازی VLESS/Trojan | نگه‌داشتن دو مسیر اصلی، حذف گزینه‌های اضافه، UUID و رمز مستقل برای هر کاربر | تولید و لغو کانفیگ برای هر کاربر مستقل تست شود؛ میزبان استفاده مجاز داشته باشد |
| 6 | WARP مستقل، در صورت تأیید | تولید کلید مستقل برای هر نفر، حذف fallback ثابت، ثبت‌نام و نگهداری مجزا؛ ارزیابی جداگانه WARP Pro | مستند رسمی/معتبر API و شرایط استفاده پیدا شود؛ اتصال واقعی و جداسازی کلیدها تست شود |

**برآورد:** ۵ PR اصلی برای نسخه پایه بدون WARP؛ PR ششم فقط در صورت تأیید فنی و حقوقی WARP. این تعداد برآورد مهندسی است، نه تعهد زمانی.

**ترتیب توقف:** اگر Cloudflare استفاده از Workers برای ارائه VPN/Proxy را کتبی مجاز نکند، PRهای مربوط به Deploy پروکسی روی Workers متوقف می‌شوند و باید میزبان مجاز دیگری انتخاب شود. تغییر نام یا حذف Token این محدودیت قراردادی را برطرف نمی‌کند.

---

## نتیجه

طرح مورد نظر از نظر معماری مدیریت دسترسی روشن است: هر فرد Worker و داده‌های خودش را دارد؛ هیچ Wizard، Token مدیریتی مشترک، ربات، آمار، GeoIP، Proxy IP عمومی یا کلید WARP مشترکی وجود ندارد.

اما مانع قراردادی مشخصی وجود دارد: بند 2.2.1(j) در Cloudflare Self-Serve Subscription Agreement استفاده از Services برای ارائه VPN یا Proxy مشابه را، مگر با اجازه صریح و کتبی Cloudflare، منع می‌کند. متن بند استثنای صریحی برای Free plan یا استفاده شخصی ندارد؛ با این حال شمول قطعی آن بر سناریوی صرفاً self-use در متن جداگانه روشن نشده و **تأیید نشد**. بنابراین این سند استقرار تونل VLESS/Trojan/WARP روی Workers را تا دریافت پاسخ کتبی Cloudflare یا انتخاب میزبان مجاز تأیید نمی‌کند. راهنمای دستی داشبورد فقط پس از حل این مانع و آماده‌شدن Build مستقل قابل استفاده خواهد بود.

**وضعیت‌های تأییدنشده:** مجازبودن استفاده موردنظر از Workers بدون استثنای کتبی، پایداری و مجازبودن API ثبت‌نام WARP، کارایی Argon2id/PBKDF2 در محدودیت CPU پلن رایگان، و وجود گزینه میزبانی رایگان جایگزین: **تأیید نشد**.

**دامنه تغییر این PR:** فقط همین سند طراحی؛ هیچ کد برنامه، موتور، وابستگی، Build، تنظیمات یا Artifact تغییر نمی‌کند.
