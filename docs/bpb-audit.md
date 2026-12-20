# ممیزی امنیت، حریم خصوصی و مجوز BPB Panel و BPB Wizard

**تاریخ ممیزی:** ۲۰ دسامبر ۲۰۲۶  
**مبنای بررسی:** شاخه main مخزن‌های رسمی BPB-Worker-Panel و BPB-Wizard در زمان بررسی.  
**دامنه:** بررسی ایستا و مستندات عمومی؛ اجرای زنده، ترافیک واقعی، تنظیمات حساب Cloudflare و لاگ‌های سرویس‌دهنده بررسی نشده‌اند. بنابراین این گزارش گواهی امنیت یا تضمین نبود رفتار پنهان نیست.

## جمع‌بندی اجرایی

**BPB در وضعیت فعلی بدون تغییر برای نیاز «پنل کاملاً خصوصی من و نزدیکانم» مناسب نیست.** دلایل اصلی:

1. Wizard آنلاین توکن Cloudflare را در سمت سرور دریافت و رمزگشایی می‌کند؛ سپس همان توکن را داخل کد Worker نصب‌شده قرار می‌دهد.
2. توکن Wizard دسترسی ویرایش Workers، KV، Pages و DNS را با دامنهٔ انتخاب همهٔ حساب‌ها و همهٔ Zoneها درخواست می‌کند.
3. پنل هنگام بازشدن، IP را از سرویس‌های GeoJS و icanhazip می‌گیرد و برای جزئیات مکانی به ip-api می‌فرستد. آمار مصرف نیز از Cloudflare GraphQL خوانده می‌شود.
4. ربات تلگرام اختیاری است، اما در صورت فعال‌سازی اطلاعات پیکربندی و آمار را از طریق Telegram Bot API ارسال می‌کند.
5. در مسیر WARP، اگر ثبت‌نام حساب ناموفق شود، کد به دو حساب پیش‌فرض با کلیدهای خصوصی ثابت برمی‌گردد.
6. رمز ورود پنل در KV به‌صورت متن ساده ذخیره و با مقایسه مستقیم بررسی می‌شود.
7. در نسخه فعلی، مسیر نصب اعلام‌شده از سوی پروژه فقط Wizard آنلاین است؛ نصب دستی و Wizard CLI برای این نسخه پشتیبانی نمی‌شوند.

**تصمیم پیشنهادی:** از Wizard عمومی برای نصب اصلی استفاده نشود. ابتدا باید مسیر نصب قابل ممیزی و تحت کنترل خودمان، توکن محدود به یک حساب، حذف درخواست‌های غیرضروری، حذف کلیدهای مشترک WARP و اصلاح ذخیره رمز عبور فراهم شود.

---

## ۱. مجوز BPB-Worker-Panel و BPB-Wizard

### نوع مجوز

- BPB-Worker-Panel: فایل LICENSE با عنوان GNU General Public License نسخه ۳ مورخ ۲۹ ژوئن ۲۰۰۷ آغاز می‌شود؛ package.json نیز مجوز GPL-3.0 را اعلام می‌کند.  
  [LICENSE](https://github.com/bia-pain-bache/BPB-Worker-Panel/blob/main/LICENSE#L1-L12) · [package.json](https://github.com/bia-pain-bache/BPB-Worker-Panel/blob/main/package.json)
- BPB-Wizard: فایل LICENSE نیز GNU GPL نسخه ۳ است.  
  [LICENSE](https://github.com/bia-pain-bache/BPB-Wizard/blob/main/LICENSE#L1-L12)

### استفاده شخصی، فورک و تغییر

**مجاز است، با رعایت شرایط مجوز:**

- GPL-3.0 اجازه می‌دهد نسخه را اجرا و نسخه خصوصی خود را تغییر دهید؛ برای نسخه‌ای که به دیگران منتقل نمی‌کنید، تعهدات توزیع بخش‌های ۴ تا ۶ فعال نمی‌شود.  
  [GPL-3.0، بخش ۲ و تعریف Convey در بخش ۰](https://github.com/bia-pain-bache/BPB-Worker-Panel/blob/main/LICENSE#L115-L194)
- فورک عمومی یا خصوصی و تغییر کد مجاز است. اگر نسخه تغییریافته یا کپی کد را به دیگران تحویل دهید، باید اعلان تغییر و تاریخ را درج کنید، مجوز و اعلان‌های حق‌نشر را حفظ کنید و نسخه مشتق‌شده را مطابق GPL-3.0 منتشر کنید.  
  [GPL-3.0، بخش ۴ و ۵](https://github.com/bia-pain-bache/BPB-Worker-Panel/blob/main/LICENSE#L195-L244)
- اگر نسخه اجرایی/کامپایل‌شده را به دیگران بدهید، الزامات ارائه Corresponding Source در بخش ۶ نیز مطرح می‌شود.  
  [GPL-3.0، بخش ۶](https://github.com/bia-pain-bache/BPB-Worker-Panel/blob/main/LICENSE#L245-L330)
- صرف استفاده نزدیکان از پنل از طریق شبکه، بدون دریافت کپی نرم‌افزار، طبق تعریف GPL لزوماً «انتقال نسخه» محسوب نمی‌شود. تحویل فایل سورس یا نسخه اجرایی موضوع متفاوتی است.  
  [متن GPL-3.0](https://www.gnu.org/licenses/gpl-3.0.html)

**نتیجه:** استفاده شخصی و میزبانی برای خود و نزدیکان از نظر مجوز GPL-3.0 مجاز است. اگر سورس یا نسخه تغییر‌یافته را بین آن‌ها توزیع کنیم، باید الزامات GPL رعایت شود. مجوز کتابخانه‌ها و وابستگی‌های ثالث نیز باید جداگانه بررسی شود؛ GPL مخزن به‌تنهایی مجوز تمام وابستگی‌ها را تعیین نمی‌کند.

---

## ۲. ارتباطات خروجی، به‌روزرسانی و رفتارهای ناسازگار با حریم خصوصی

### ۲.۱ بررسی نسخه و به‌روزرسانی پنل

- هنگام بازشدن رابط پنل، تابع checkVersion فایل package.json را از شاخه main مخزن GitHub می‌خواند تا نسخه جدید را تشخیص دهد. این درخواست از مرورگر کاربر به raw.githubusercontent.com انجام می‌شود.  
  [script.js، فراخوانی اولیه و checkVersion](https://github.com/bia-pain-bache/BPB-Worker-Panel/blob/main/src/assets/panel/script.js#L18-L90)
- طبق RELEASE.md بررسی نسخه در پس‌زمینه انجام می‌شود؛ در کد رابط، این بررسی هنگام بارگذاری صفحه اجرا می‌شود. شواهدی از زمان‌بندی دوره‌ای مستقل یا Cron برای این بررسی در فایل بررسی‌شده پیدا نشد.  
  [RELEASE.md](https://github.com/bia-pain-bache/BPB-Worker-Panel/blob/main/RELEASE.md#L1-L18)
- به‌روزرسانی خود Worker با درخواست احراز‌شده به endpoint پنل انجام می‌شود. تابع buildScript فایل worker.js را از آخرین Release گیت‌هاب می‌گیرد و آن را برای استقرار مجدد به Cloudflare می‌فرستد.  
  [panel.ts، updatePanel](https://github.com/bia-pain-bache/BPB-Worker-Panel/blob/main/src/handlers/panel.ts#L77-L110) · [main.ts، buildScript](https://github.com/bia-pain-bache/BPB-Worker-Panel/blob/main/src/settings/main.ts#L92-L140)

**تصمیم:** بررسی نسخه فقط دستی و با نمایش نسخه/تغییرات باقی بماند؛ به‌روزرسانی خودکار یا دریافت بی‌قیدوشرط آخرین نسخه حذف شود. نسخه باید Pin شود و قبل از استقرار، Release و تغییرات سورس بررسی شوند.

### ۲.۲ IP، موقعیت مکانی و سرویس‌های جانبی

در بارگذاری صفحه پنل، دو درخواست مستقیم از مرورگر اجرا می‌شود:

- https://ipv4.geojs.io/v1/ip.json برای دریافت IP عمومی.
- https://ipv4.icanhazip.com/ برای دریافت IP مسیر Cloudflare.

سپس IPها برای دریافت کشور، شهر و ISP به endpoint پنل فرستاده می‌شوند؛ backend درخواست را به http://ip-api.com/json/... می‌فرستد. این درخواست آخر با HTTP است، نه HTTPS.  
[script.js، fetchIPInfo](https://github.com/bia-pain-bache/BPB-Worker-Panel/blob/main/src/assets/panel/script.js#L230-L260) · [panel.ts، getMyIP](https://github.com/bia-pain-bache/BPB-Worker-Panel/blob/main/src/handlers/panel.ts#L231-L246)

صفحه Proxy IP نیز IPهای resolve‌شده برای میزبان پیش‌فرض را به http://ip-api.com/batch ارسال می‌کند تا شهر، کشور و ISP آن‌ها را بگیرد.  
[proxy-ip.ts](https://github.com/bia-pain-bache/BPB-Worker-Panel/blob/main/src/handlers/proxy-ip.ts#L35-L105)

در تنظیمات سورس، میزبان پیش‌فرض Proxy IP به‌صورت Base64 پنهان شده و مقدار رمزگشایی‌شده آن bpb.yousef.isegaro.com است. این میزبان تحت مالکیت یا کنترل حساب Cloudflare کاربر معرفی نشده است.  
[settings.ts، مقدار پیش‌فرض و استفاده از آن](https://github.com/bia-pain-bache/BPB-Worker-Panel/blob/main/src/settings/settings.ts#L20-L52)

**تصمیم:** نمایش IP و GeoIP و صفحه Proxy IP حذف شوند. میزبان عمومی پیش‌فرض حذف شود؛ هیچ مسیر ترافیکی نباید بدون انتخاب و تأیید صریح کاربر به یک Proxy IP متعلق به شخص دیگر وابسته باشد.

### ۲.۳ آمار مصرف

در بارگذاری پنل، getUsage اجرا می‌شود. backend برای دریافت تعداد درخواست‌های ۲۴ ساعت اخیر، درخواست GraphQL به api.cloudflare.com/client/v4/graphql می‌فرستد. درخواست شامل شناسه حساب، نام Worker و بازه زمانی است و با API Token احراز هویت می‌شود.  
[script.js، getUsage](https://github.com/bia-pain-bache/BPB-Worker-Panel/blob/main/src/assets/panel/script.js#L18-L80) · [usage.ts](https://github.com/bia-pain-bache/BPB-Worker-Panel/blob/main/src/api/usage.ts#L12-L76)

این بخش یک اتصال واقعی به Cloudflare است، نه Google Analytics. در جست‌وجوی سورس، ادغام مشخص Google Analytics پیدا نشد؛ **نبود همه انواع ردیابی یا ثبت داده در تمام شرایط تأیید نشد.**

**تصمیم:** آمار مصرف داخل پنل حذف شود؛ مشاهده آمار از داشبورد رسمی Cloudflare برای مالک حساب کافی است.

### ۲.۴ ربات تلگرام

در صورت تنظیم ربات:

- توکن Bot و شناسه عددی کاربر در KV ذخیره می‌شوند.
- پنل برای ثبت Webhook و فرمان‌ها به api.telegram.org درخواست می‌فرستد.
- Webhook پیام‌های تلگرام را دریافت می‌کند.
- ربات می‌تواند Subscription، QR، فایل کانفیگ، فهرست کلاینت‌ها و آمار مصرف را ارسال کند.
- بررسی آستانه مصرف نیز پس از دریافت پیام یا Callback اجرا می‌شود.  
  [telegram.ts، راه‌اندازی و ذخیره توکن](https://github.com/bia-pain-bache/BPB-Worker-Panel/blob/main/src/api/telegram.ts#L7-L65) · [Webhook و ارسال پیام](https://github.com/bia-pain-bache/BPB-Worker-Panel/blob/main/src/api/telegram.ts#L184-L205) · [پردازش Webhook و هشدار مصرف](https://github.com/bia-pain-bache/BPB-Worker-Panel/blob/main/src/api/telegram.ts#L418-L520)

**تصمیم:** حذف کامل ربات تلگرام. برای پنل شخصی، این اتصال غیرضروری است و سطح افشای اطلاعات را افزایش می‌دهد.

### ۲.۵ ثبت حساب WARP

پنل برای ساخت حساب‌های WARP، کلید X25519 تولید می‌کند و به endpoint زیر درخواست می‌فرستد:

https://api.cloudflareclient.com/v0a4005/reg

پاسخ شامل اطلاعات پیکربندی WARP است و داده‌ها در KV ذخیره می‌شوند. اگر درخواست شکست بخورد، تابع به حساب‌های پیش‌فرض موجود در سورس برمی‌گردد.  
[warp.ts](https://github.com/bia-pain-bache/BPB-Worker-Panel/blob/main/src/api/warp.ts#L10-L70) · [کلیدهای ثابت پیش‌فرض](https://github.com/bia-pain-bache/BPB-Worker-Panel/blob/main/src/settings/settings.ts#L105-L124)

برای endpoint ثبت‌نام مذکور، مستند رسمی عمومی Cloudflare که قرارداد، پایداری و شرایط استفاده آن را تضمین کند پیدا نشد؛ **رسمی و پایدار بودن این API تأیید نشد.**

**ریسک مهم:** دو حساب پیش‌فرض دارای Private Key ثابت داخل سورس قرار دارند و در صورت شکست ثبت‌نام، همان‌ها برگردانده می‌شوند. این کلیدها برای استفاده خصوصی قابل قبول نیستند.

**تصمیم:** fallback کلیدهای ثابت حذف شود و در صورت شکست ثبت‌نام، WARP غیرفعال بماند. پشتیبانی WARP فقط پس از بررسی روش ثبت‌نام، تولید کلید و اعتبارسنجی مستقل باقی بماند.

### ۲.۶ DNS و DoH

- مقدار پیش‌فرض remoteDNS در تنظیمات https://8.8.8.8/dns-query است.
- مقدار پیش‌فرض DoH دیگر در تنظیمات اصلی https://cloudflare-dns.com/dns-query است.
- درخواست DoH از endpoint پنل به مقصد درخواست‌شده Forward می‌شود؛ این به معنی Resolver مستقل و محرمانه تحت کنترل کاربر نیست.  
  [settings.ts، DNS پیش‌فرض](https://github.com/bia-pain-bache/BPB-Worker-Panel/blob/main/src/settings/settings.ts#L186-L205) · [DoH handler](https://github.com/bia-pain-bache/BPB-Worker-Panel/blob/main/src/handlers/doh.ts#L1-L20)

**تصمیم:** فقط یک DNS/DoH انتخابی و مستند باقی بماند. مقصد DNS باید قابل مشاهده و قابل تغییر باشد؛ عبارت «Private DoH» نباید به معنی ناشناس‌بودن در برابر ارائه‌دهنده DNS تلقی شود.

### ۲.۷ رمز ورود و محدوده کاربران

- نام کاربری ورود، ایمیل حساب Cloudflare است.
- رمز عبور از KV خوانده می‌شود و با مقدار ورودی مقایسه مستقیم می‌شود.
- رمز عبور با همان مقدار ورودی در KV ذخیره می‌شود؛ در کد، Hash یا Password KDF برای آن دیده نمی‌شود.
- نشست JWT تا ۲۴ ساعت اعتبار دارد.  
  [auth.ts](https://github.com/bia-pain-bache/BPB-Worker-Panel/blob/main/src/auth/auth.ts#L15-L42) · [ذخیره رمز و احراز هویت](https://github.com/bia-pain-bache/BPB-Worker-Panel/blob/main/src/auth/auth.ts#L52-L103)

**تصمیم:** ورود حفظ شود، اما ذخیره رمز باید با الگوریتم مناسب و Salt انجام شود. برای استفاده خانوادگی، حساب‌های مجزای کاربران و امکان لغو دسترسی هر فرد بهتر از یک رمز مشترک است. این قابلیت در وضعیت فعلی تأیید نشد.

### ۲.۸ لاگ‌های Cloudflare

Cloudflare اعلام می‌کند Workers Logs برای Workerهای جدید به‌طور پیش‌فرض فعال است و می‌تواند invocation، خطاها و اطلاعات درخواست/پاسخ را ثبت کند. این قابلیت لزوماً تله‌متری اختصاصی BPB نیست، اما مانع ادعای «هیچ داده‌ای خارج از دستگاه ثبت نمی‌شود» است.  
[Cloudflare Workers Logs](https://developers.cloudflare.com/workers/observability/logs/workers-logs/) · [Cloudflare Wrangler Observability](https://developers.cloudflare.com/workers/wrangler/configuration/#observability)

کد Wizard در تنظیمات استقرار Worker، override صریحی برای غیرفعال‌کردن Observability نشان نمی‌دهد. وضعیت نهایی تنظیمات Logging در حساب نصب‌شده باید در داشبورد Cloudflare بررسی شود؛ **خاموش بودن آن تأیید نشد.**

---

## ۳. ممیزی BPB-Wizard

### ۳.۱ مجوزهای دقیق توکن

Wizard CLI و Web این پنج Permission Group را پیشنهاد می‌کنند:

| کلید | سطح | معنی عملی |
|---|---|---|
| workers_scripts | Edit | ایجاد، خواندن، تغییر و حذف اسکریپت‌های Workers |
| workers_kv_storage | Edit | مدیریت فضای ذخیره‌سازی KV |
| page | Edit | ایجاد و مدیریت پروژه‌های Cloudflare Pages |
| dns | Edit | تغییر رکوردهای DNS در Zoneها |
| user_details | Read | خواندن جزئیات حساب کاربری |

مبنای مستقیم:  
[app.go، BuildTokenURL](https://github.com/bia-pain-bache/BPB-Wizard/blob/main/internal/app.go#L246-L270) · [نسخه Web همین مجوزها](https://github.com/bia-pain-bache/BPB-Wizard/blob/main/web/assets/app.js#L8-L25)

Wizard همچنین پارامترهای زیر را در لینک ساخت توکن قرار می‌دهد:

- accountId = *
- zoneId = all

یعنی درخواست ساخت توکن به همه حساب‌ها و همه Zoneهای قابل دسترسی کاربر محدود نمی‌شود.  
[app.go](https://github.com/bia-pain-bache/BPB-Wizard/blob/main/internal/app.go#L255-L270)

Cloudflare توضیح می‌دهد Permissionها در سطح Account، Zone و User تعریف می‌شوند و Edit دسترسی نوشتن/تغییر می‌دهد.  
[مستند رسمی Permission Groups](https://developers.cloudflare.com/fundamentals/api/reference/permissions/) · [ساخت API Token](https://developers.cloudflare.com/fundamentals/api/get-started/create-token/)

**ارزیابی حداقل دسترسی:**

- برای Worker معمولی: Workers Scripts Edit و Workers KV Storage Edit لازم‌اند.
- برای Pages: Pages Edit لازم است.
- برای Custom Domain و تغییر DNS: DNS Edit ممکن است لازم شود.
- برای خواندن ایمیل کاربر: User Details Read لازم است.
- برای نصب ساده روی یک حساب و workers.dev، Pages Edit و DNS Edit ضروری به نظر نمی‌رسند.
- محدوده همه حساب‌ها و Zoneها برای استفاده شخصی بیش از نیاز است.

این تفکیک با عملیات موجود در کد Wizard تطبیق دارد: بررسی توکن، فهرست حساب‌ها، ایجاد KV و استقرار Worker یا Pages.  
[api.ts، اعتبارسنجی و ایجاد منابع](https://github.com/bia-pain-bache/BPB-Wizard/blob/main/web/src/api.ts#L15-L60) · [استقرار Worker و Pages](https://github.com/bia-pain-bache/BPB-Wizard/blob/main/web/src/api.ts#L95-L165)

**تصمیم:** توکن عمومی پیشنهادی Wizard برای استفاده روزمره پذیرفته نشود. توکن اختصاصی با حداقل Permission و محدود به همان حساب مورد استفاده ساخته شود. برای استقرار Worker معمولی، Pages و DNS تا زمانی که واقعاً لازم نشده‌اند فعال نشوند.

### ۳.۲ Wizard CLI: محل ذخیره توکن

- CLI توکن را در ساختار JSON شامل ایمیل، شناسه حساب و خود Token نگه می‌دارد.
- مسیر فایل: مسیر UserConfigDir سیستم‌عامل، سپس پوشه bpb-wizard و فایل store.json.
- هنگام ذخیره، JSON به فایل نوشته می‌شود.
- مجوز فایل 0600 و پوشه 0700 تنظیم می‌شود.
- هیچ رمزنگاری برنامه‌ای برای Token در این فایل دیده نمی‌شود؛ محدودیت دسترسی فایل جای رمزنگاری را نمی‌گیرد.  
  [token_store.go](https://github.com/bia-pain-bache/BPB-Wizard/blob/main/internal/token_store.go#L10-L100) · [ذخیره Token در main.go](https://github.com/bia-pain-bache/BPB-Wizard/blob/main/main.go#L48-L90)

**نتیجه:** در CLI، توکن روی دستگاه ذخیره می‌شود اما رمزنگاری‌شده نیست. هر کسی که به فایل یا حساب سیستم‌عامل دسترسی کافی داشته باشد می‌تواند آن را بخواند.

### ۳.۳ Wizard Web: توکن کجا می‌رود؟

مسیر واقعی نصب آنلاین:

1. مرورگر درخواست POST به endpoint مسیر /api/deploy در Worker خود Wizard می‌فرستد.
2. Token از فرم دریافت می‌شود؛ اگر Private Link استفاده شود، مقدار key با SECRET سمت سرور رمزگشایی می‌شود.
3. Wizard توکن را اعتبارسنجی می‌کند، حساب‌ها را فهرست می‌کند و ایمیل کاربر را می‌خواند.
4. یک KV Namespace می‌سازد.
5. فایل worker.js را از GitHub Release مخزن BPB-Worker-Panel دریافت می‌کند.
6. Token، شناسه و ایمیل حساب را در EMBEDED_SETTINGS قرار می‌دهد.
7. Worker را به حساب Cloudflare کاربر Deploy می‌کند.
8. در پایان، Panel URL و یک Token رمز‌شده برای Private Link برمی‌گرداند.  
   [index.ts، دریافت Token و شروع Deploy](https://github.com/bia-pain-bache/BPB-Wizard/blob/main/web/src/index.ts#L12-L65) · [script.ts، دریافت worker.js و قرار دادن Token در سورس Worker](https://github.com/bia-pain-bache/BPB-Wizard/blob/main/web/src/script.ts#L18-L62) · [api.ts، ارسال Worker به Cloudflare](https://github.com/bia-pain-bache/BPB-Wizard/blob/main/web/src/api.ts#L95-L125)

**نکته قطعی:** Token در نصب آنلاین فقط داخل مرورگر باقی نمی‌ماند. کد Wizard آن را در سمت سرور دریافت می‌کند و سپس در سورس Worker نصب‌شده قرار می‌دهد.

### ۳.۴ رمزنگاری Private Link

- Wizard برای رمزنگاری Token از AES-GCM استفاده می‌کند.
- کلید AES از SHA-256 مقدار SECRET ساخته می‌شود.
- Token رمز‌شده در خروجی نصب به‌صورت key برگردانده می‌شود و در Private Link قرار می‌گیرد.
- هنگام استفاده مجدد از Private Link، Wizard سمت سرور key را با SECRET رمزگشایی می‌کند.  
  [encryption.ts](https://github.com/bia-pain-bache/BPB-Wizard/blob/main/web/src/encryption.ts#L1-L50) · [index.ts، رمزگشایی و تولید Private Link](https://github.com/bia-pain-bache/BPB-Wizard/blob/main/web/src/index.ts#L24-L35) · [خروجی Private Link](https://github.com/bia-pain-bache/BPB-Wizard/blob/main/web/src/index.ts#L70-L135)

این روش به معنی Zero-Knowledge نیست؛ سرور Wizard به SECRET دسترسی دارد و می‌تواند Token را رمزگشایی کند. Private Link نیز باید مانند یک راز دسترسی محافظت شود. در کد بررسی‌شده ذخیره دائمی Token در پایگاه داده Wizard مشاهده نشد؛ اما وضعیت لاگ‌ها، نگهداری عملیاتی و سیاست retention سرویس میزبانی **تأیید نشد**.

### ۳.۵ اعتماد لازم برای نصب یک‌کلیکی

برای استفاده از نسخه عمومی Wizard باید به این موارد اعتماد کرد:

1. کد و Release مخزن BPB-Wizard.
2. Worker آنلاین Wizard و SECRET تحت کنترل میزبان آن.
3. فایل worker.js دریافت‌شده از Release مخزن BPB-Worker-Panel.
4. Cloudflare به‌عنوان میزبان Wizard، پنل، KV و پردازش درخواست‌ها.
5. GitHub به‌عنوان منبع دریافت کد و Release.

در نسخه جاری BPB Panel، RELEASE.md می‌گوید نصب این نسخه فقط از Wizard آنلاین یک‌کلیکی پشتیبانی می‌شود و نصب دستی و Wizard CLI برای آن کار نمی‌کنند.  
[RELEASE.md](https://github.com/bia-pain-bache/BPB-Worker-Panel/blob/main/RELEASE.md#L1-L8)

همچنین در Web Wizard، حساب اولی که از فهرست حساب‌های API برمی‌گردد انتخاب می‌شود؛ انتخاب صریح حساب در این مسیر دیده نشد. اگر کاربر چند حساب Cloudflare داشته باشد، این رفتار باید پیش از اجرا بررسی شود.  
[api.ts، accounts.result[0]](https://github.com/bia-pain-bache/BPB-Wizard/blob/main/web/src/api.ts#L15-L30)

**تصمیم:** نصب یک‌کلیکی عمومی برای این پروژه پذیرفته نشود. مسیر مناسب، نسخه‌ای از Wizard است که از سورس بررسی‌شده و تحت حساب خودمان اجرا شود، یا نصب‌کننده مستقل با Token محدود و قابل ممیزی ساخته شود. تا زمانی که این مسیر آماده نشده، نصب را شروع نکنیم.

---

## ۴. قابلیت‌ها و تصمیم نگه‌داری یا حذف

معیار: فقط قابلیت ضروری برای اتصال شخصی امن و قابل ممیزی باقی بماند.

| قابلیت | تصمیم | دلیل |
|---|---|---|
| VLESS | **نگه‌دار** | پروتکل اصلی پیشنهادی؛ یک مسیر پیکربندی و اشتراک ساده کافی است. |
| Trojan | **اختیاری؛ پیش‌فرض حذف** | فقط در صورت نیاز واقعی به سازگاری کلاینت یا مسیر جایگزین نگه داشته شود. وجود هم‌زمان آن با VLESS به‌خودی‌خود امنیت بیشتری ایجاد نمی‌کند. |
| WARP معمولی | **مشروط** | فقط با حساب/کلید مستقل و معتبر؛ ثبت‌نام خودکار فعلی و fallback کلید ثابت باید حذف یا بازطراحی شود. |
| WARP Pro | **حذف** | مسیرهای Xray-knocker، Amnezia و تنظیمات اضافه برای اتصال شخصی پایه ضروری نیستند و پیچیدگی و سطح خطا را زیاد می‌کنند. |
| Subscription و Raw config | **نگه‌دار** | خروجی ضروری برای واردکردن تنظیمات در کلاینت؛ لینک اشتراک باید محرمانه و قابل تعویض باشد. |
| احراز هویت پنل | **نگه‌دار، بازطراحی** | ضروری است؛ ذخیره رمز به‌صورت متن ساده و یک رمز مشترک قابل قبول نیست. |
| Secure Path | **نگه‌دار، فقط لایه مکمل** | مسیر تصادفی مزاحمت اسکن را کم می‌کند اما جایگزین احراز هویت نیست. |
| DoH | **اختیاری و محدود** | فقط با Resolver مشخص و مورد اعتماد؛ درخواست DNS همچنان به ارائه‌دهنده مقصد می‌رسد. |
| آمار مصرف داخل پنل | **حذف** | برای اتصال شخصی ضروری نیست و درخواست جداگانه GraphQL ایجاد می‌کند. |
| ربات تلگرام | **حذف** | ارتباط بیرونی و ارسال کانفیگ/آمار به Telegram را اضافه می‌کند. |
| GeoIP و نمایش IP | **حذف** | برای تولید یا اتصال کانفیگ لازم نیست و به سرویس‌های بیرونی درخواست می‌فرستد. |
| Proxy IP عمومی پیش‌فرض | **حذف قطعی** | وابستگی به میزبان شخص ثالث است؛ فقط IP تحت کنترل خودمان قابل قبول است. |
| Proxy IP scanner/test | **حذف** | برای اتصال پایه ضروری نیست و به سرویس GeoIP وابسته است. |
| Fragment و UDP Noise | **حذف در نسخه پایه** | فقط در صورت اثبات نیاز روی شبکه مشخص و با تست جداگانه اضافه شوند. |
| Chain Proxy و Upstream Proxy | **حذف** | مسیرهای خروجی و وابستگی‌های بیشتر ایجاد می‌کنند؛ برای استفاده شخصی پایه لازم نیستند. |
| Routing و Bypass/Block lists | **حذف در نسخه پایه** | پیچیدگی سیاست ترافیک و نگهداری فهرست‌ها را اضافه می‌کنند. |
| Import/Export و Remote Settings | **حذف** | انتقال تنظیمات می‌تواند مسیر ورود کانفیگ یا داده ناخواسته ایجاد کند. |
| Supported Clients و لینک دانلود | **حذف** | برای ساخت و اتصال کانفیگ لازم نیست؛ لینک‌های دانلود مستقل از پروژه‌اند. |
| Custom Domain | **اختیاری، بعداً** | برای شروع با workers.dev ضروری نیست و مجوز DNS اضافه می‌خواهد. |
| Pages deployment | **حذف در نسخه پایه** | Workers برای این کاربرد کافی است؛ Pages مجوز اضافه و مسیر استقرار دوم ایجاد می‌کند. |
| به‌روزرسانی نسخه | **دستی و Pin‌شده** | دریافت خودکار آخرین Release بدون بازبینی، زنجیره تأمین را به GitHub و انتشار upstream وابسته می‌کند. |

منبع قابلیت‌ها و مسیرهای Subscription:  
[settings.ts، دسته‌های Normal/Fragment/Raw/Warp/Warp Pro](https://github.com/bia-pain-bache/BPB-Worker-Panel/blob/main/src/settings/settings.ts#L125-L164) · [پروتکل‌های پیش‌فرض و گزینه‌های DNS/Fragment/WARP](https://github.com/bia-pain-bache/BPB-Worker-Panel/blob/main/src/settings/settings.ts#L186-L230) · [مسیر تولید کانفیگ‌ها](https://github.com/bia-pain-bache/BPB-Worker-Panel/blob/main/src/handlers/subscription.ts#L1-L90)

---

## ۵. معماری پیشنهادی برای نسخه شخصی

1. فقط یک Cloudflare Account مشخص و یک Worker؛ در شروع از Pages و Custom Domain استفاده نشود.
2. Token محدود به همان Account و فقط Permissionهای مورد نیاز؛ نه همه حساب‌ها و همه Zoneها.
3. توکن مدیریتی در سورس Worker قرار نگیرد؛ از روش امن‌تر مدیریت Secret/Token و حداقل دسترسی استفاده شود.
4. هیچ ارتباطی با Telegram، GeoIP، IP-checker، Proxy IP عمومی یا سرویس آمار ثالث وجود نداشته باشد.
5. هیچ WARP key ثابت یا مشترکی در سورس یا fallback وجود نداشته باشد.
6. VLESS به‌عنوان مسیر اصلی؛ Trojan فقط در صورت نیاز واقعی؛ WARP فقط بعد از اعتبارسنجی مستقل.
7. برای هر فرد دسترسی و کانفیگ قابل لغو مستقل تعریف شود؛ اشتراک یک رمز و یک UUID برای همه افراد انتخاب مطلوبی نیست.
8. به‌روزرسانی فقط پس از بررسی Release، Pin کردن نسخه و بازبینی تغییرات انجام شود.
9. وضعیت Cloudflare Workers Logs و Observability صریحاً تعیین شود؛ ادعای «بدون ثبت لاگ» بدون بررسی تنظیمات حساب قابل قبول نیست.

## نتیجه نهایی

BPB-Worker-Panel یک پایه فنی قابل بررسی برای ساخت پنل شخصی است، اما نسخه فعلی را نباید بدون تغییر و با Wizard عمومی، «کاملاً خصوصی» نامید. مهم‌ترین مانع‌ها، توکن پرمجوز، قرارگرفتن Token در سورس Worker، ارتباطات GeoIP/Telegram/آمار، رمز عبور متن ساده و کلیدهای ثابت WARP هستند.

**وضعیت مواردی که صرفاً از روی سورس قابل اثبات نیستند:** سیاست نگهداری لاگ Wizard آنلاین، نحوه نگهداری عملیاتی داده‌ها در سرویس میزبانی، نبود هر نوع تله‌متری در تمام مسیرهای اجرایی و رسمی/پایدار بودن API ثبت‌نام WARP: **تأیید نشد**.

این فایل گزارش ممیزی است؛ هیچ کد برنامه، موتور VANTIS، AAR، تنظیمات Build یا وابستگی‌ای در این تغییر دست‌کاری نشده است.
