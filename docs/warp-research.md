# پژوهش فنی: ثبت حساب Cloudflare WARP و استفاده از WireGuard در VANTIS

**وضعیت:** تحقیق و گزارش؛ هیچ کدی تغییر نمی‌کند و این سند به‌تنهایی مجوز پیاده‌سازی یا استفاده تجاری از WARP نیست.  
**تاریخ بررسی:** 2026-12-20  
**مبنای مخزن:** `dev` در زمان ایجاد شاخه.  
**نسخه موتور مورد ادعا:** sing-box `v1.15.0-beta.3`. فایل‌های AAR در درخت Git فعلی مخزن وجود ندارند؛ بنابراین نسخه داخل باینری AAR از خود فایل باینری مستقلانه استخراج و تأیید نشد. مبنای ساختار پیکربندی در این گزارش مستندات upstream است و انطباق دقیق باینری AAR باید جداگانه تأیید شود.

## خلاصه نتیجه

- از نظر فنی، ساخت یک حساب WireGuard-compatible WARP با الگوی ثبت‌نام مورد استفاده wgcf و تبدیل پاسخ به WireGuard endpoint در sing-box امکان‌پذیر به نظر می‌رسد.
- ثبت‌نام رسمی و مستند عمومی برای توسعه‌دهندگانِ کلاینت ثالث، در منابع بررسی‌شده پیدا نشد. API و schema مورد استفاده wgcf، غیررسمی و وابسته به رفتار کلاینت Cloudflare است؛ تضمین پایداری یا مجازبودن آن وجود ندارد.
- کلید خصوصی WireGuard باید روی خود گوشی تولید شود و هرگز به Cloudflare یا سرور VANTIS ارسال نشود. کلید عمومی برای ثبت‌نام ارسال می‌شود.
- پاسخ ثبت‌نام شامل شناسه‌ها، توکن، داده حساب و پیکربندی تونل از جمله آدرس‌های رابط، peer public key و endpoint است. این اطلاعات حساس‌اند.
- برای ایران، امکان ثبت‌نام یا اتصال از شبکه‌های مختلف **تأیید نشد**. باید دو مرحله جداگانه آزمایش شوند: دسترسی HTTPS به API ثبت‌نام و دسترسی UDP به endpoint.
- مسیر جایگزین عملی، ورود دستی فایل/متن WireGuard توسط کاربر است؛ این روش نیازمند ثبت‌نام خودکار WARP نیست، اما فقط با کانفیگ معتبر و مجاز کار می‌کند.

## 1. ثبت حساب WARP بر اساس wgcf

### 1.1 ماهیت API

پروژه [wgcf](https://github.com/ViRb3/wgcf) یک ابزار خط فرمان غیررسمی است، نه SDK رسمی Cloudflare. README آن فرمان‌های `wgcf register` و `wgcf generate` را معرفی می‌کند و می‌گوید اطلاعات حساب در `wgcf-account.toml` و پروفایل WireGuard در `wgcf-profile.conf` ذخیره می‌شوند.

- [wgcf README](https://github.com/ViRb3/wgcf/blob/master/README.md)
- [wgcf cloudflare/api.go](https://github.com/ViRb3/wgcf/blob/master/cloudflare/api.go)
- [wgcf OpenAPI schema](https://github.com/ViRb3/wgcf/blob/master/openapi-spec.yml)

در پیاده‌سازی فعلی wgcf، ثبت‌نام با درخواست HTTP زیر انجام می‌شود:

`POST https://api.cloudflareclient.com/v0a5641/reg`

نسخه API و مقادیر User-Agent / CF-Client-Version در سورس wgcf تعریف شده‌اند و ممکن است در آینده تغییر کنند. این مسیر، قرارداد عمومی و تضمین‌شده برای توسعه‌دهندگان مستقل نیست.

### 1.2 داده‌های درخواست

در `registrationRequest` از wgcf این فیلدها ساخته می‌شوند:

| فیلد | مقدار/نقش در wgcf | توضیح |
|---|---|---|
| `key` | کلید عمومی WireGuard | از کلید خصوصی تولیدشده روی دستگاه مشتق می‌شود؛ خود private key ارسال نمی‌شود. |
| `key_type` | `curve25519` | نوع کلید برای WireGuard. |
| `tunnel_type` | `wireguard` | انتخاب تونل WireGuard، نه MASQUE. |
| `locale` | `en_US` | زبان/locale کلاینت. |
| `model` | مدل دستگاه | در wgcf به‌عنوان deviceModel ارسال می‌شود. |
| `os_version` | نسخه سیستم‌عامل | در سورس نمونه، نسخه نرمال‌شده Android است. |
| `tos` | timestamp | زمان پذیرش/ثبت Terms در قالب رشته timestamp؛ semantics دقیق سمت سرور فقط از schema به‌تنهایی روشن نیست. |
| `serial_number` | رشته خالی در wgcf | فیلد ارسال می‌شود، ولی مقدار خالی است. |
| `fcm_token` | رشته خالی در wgcf | wgcf توضیح می‌دهد که در اپ رسمی Android با Firebase پر می‌شود. |
| `install_id` | رشته خالی در wgcf | مشابه بالا؛ در کلاینت رسمی توسط Firebase پر می‌شود. |

این فهرست، رفتار سورس wgcf است؛ نباید فرض کرد Cloudflare در همه نسخه‌ها فیلدهای خالی را می‌پذیرد یا همین User-Agent و نسخه API را برای همیشه قبول می‌کند. در OpenAPI، برخی فیلدها در schema الزامی‌اند حتی اگر wgcf آن‌ها را خالی بفرستد.

### 1.3 پاسخ ثبت‌نام و اطلاعات نگه‌داری‌شدنی

OpenAPI موجود در wgcf برای پاسخ ثبت‌نام، ساختارهایی از این جنس تعریف می‌کند:

- شناسه منبع/دستگاه و شناسه نصب؛
- `token` و اطلاعات `account`؛
- نوع کلید و نوع تونل؛
- پیکربندی `config` شامل `client_id`، `interface`، `peers` و `services`.

در بخش WireGuard، اطلاعات مهم پیکربندی عبارت‌اند از:

- آدرس‌های IPv4 و IPv6 رابط (interface addresses)؛
- کلید عمومی peer؛
- endpoint peer که می‌تواند host یا آدرس v4/v6 و فهرست portها داشته باشد؛
- سایر مقادیر لازم برای وضعیت حساب و مدیریت دستگاه.

**مواردی که باید روی گوشی تولید یا نگه‌داری شوند:**

1. **Private key:** تولید تصادفی محلی با مولد امن سیستم‌عامل/کتابخانه WireGuard؛ فقط در فضای خصوصی اپ ذخیره شود. هرگز در لاگ، گزارش خطا، analytics، clipboard، فایل export ناخواسته یا درخواست HTTP قرار نگیرد.
2. **Public key:** از private key مشتق شود و فقط همین کلید عمومی در فیلد `key` ثبت‌نام ارسال شود.
3. **Device/account identifiers:** شناسه‌هایی که پاسخ ثبت‌نام برمی‌گرداند، برای شناسایی دستگاه/حساب و درخواست‌های بعدی لازم‌اند.
4. **Registration token:** محرمانه تلقی شود؛ به‌ویژه نباید در لاگ یا گزارش قابل اشتراک قرار بگیرد.
5. **Tunnel config:** آدرس‌های interface، peer public key، endpoint و ports از پاسخ معتبر دریافت و ذخیره شوند.
6. **License key (در صورت وجود):** داده حساس حساب است و نباید در UI/logs افشا شود.

در صورت پاک‌شدن داده اپ، از دست رفتن private key ممکن است نیازمند ثبت‌نام/تولید هویت WireGuard جدید باشد. پشتیبان‌گیری ابری از این رازها بدون طراحی رمزنگاری و رضایت روشن کاربر توصیه نمی‌شود.

**نکته امنیتی:** پاسخ API نباید بی‌قیدوشرط به کانفیگ اجرا تبدیل شود. آدرس‌ها، پورت‌ها، نوع کلید، طول کلید، reserved و مقادیر شبکه باید اعتبارسنجی شوند؛ endpoint نباید بتواند به مقصد دلخواه خارج از محدوده مورد انتظار تبدیل شود.

## 2. معادل پیکربندی در sing-box: WireGuard endpoint

از نسل sing-box 1.11، WireGuard به‌صورت endpoint تعریف می‌شود؛ ساختار مستند endpoint شامل `type: wireguard`، `address`، `private_key` و آرایه `peers` است.

منابع:
- [مستند WireGuard endpoint در sing-box](https://sing-box.sagernet.org/configuration/endpoint/wireguard/)
- [مستند مهاجرت WireGuard outbound به endpoint](https://sing-box.sagernet.org/migration/#migrate-wireguard-outbound-to-endpoint)
- [مستندات upstream در مخزن sing-box](https://github.com/SagerNet/sing-box/tree/v1.15.0-beta.3/docs/configuration/endpoint)

### 2.1 قالب پایه

قالب زیر، شکل مفهومی endpoint است؛ مقادیر داخل <> باید از پاسخ ثبت‌نام و کلید محلی واقعی پر شوند و این نمونه کانفیگ آماده اتصال نیست:

```json
{
  "endpoints": [
    {
      "type": "wireguard",
      "tag": "warp-wg",
      "system": false,
      "mtu": 1280,
      "address": [
        "<interface_ipv4_cidr>",
        "<interface_ipv6_cidr>"
      ],
      "private_key": "<device_private_key>",
      "peers": [
        {
          "address": "<peer_endpoint_host_or_ip>",
          "port": 2408,
          "public_key": "<peer_public_key>",
          "allowed_ips": [
            "0.0.0.0/0",
            "::/0"
          ],
          "persistent_keepalive_interval": 25,
          "reserved": [0, 0, 0]
        }
      ]
    }
  ]
}
```

توجه: در schema endpoint، `address` متعلق به interface است و آدرس مقصد peer در `peers[].address` قرار می‌گیرد. اشتباه گرفتن این دو باعث کانفیگ نادرست می‌شود.

### 2.2 reserved

`reserved` در سطح peer تعریف می‌شود و آرایه‌ای از سه بایت است؛ برای مثال `[0, 0, 0]`. اگر پاسخ/پروفایل صادرشده برای دستگاه مقادیر غیرصفر داده باشد، باید همان سه مقدار معتبر استفاده شوند. مقدار صفر را نباید کورکورانه جایگزین reserved دریافتی کرد.

در قالب WireGuard استاندارد، این فیلد جزو تنظیمات معمول فایل کانفیگ WireGuard نیست؛ برخی پیاده‌سازی‌های WARP و ابزارهای سازگار آن را برای metadata بسته‌ها نیاز دارند. منبع معتبر برای مقدار این دستگاه، پاسخ ثبت‌نام/پروفایل همان حساب است. اگر مقدار reserved در پاسخ موجود نباشد، مقدار صحیح برای آن حساب **تأیید نشد**.

### 2.3 آدرس‌ها، DNS و MTU

- آدرس‌های interface باید عیناً از پاسخ ثبت‌نام یا پروفایل تولیدشده استخراج شوند؛ مقدار ثابت عمومی برای همه حساب‌ها فرض نشود.
- DNS یک گزینه مستقل در پیکربندی DNS خود sing-box است و فیلد peer WireGuard نیست. DNS را باید در بخش `dns` کانفیگ اصلی تعریف و مسیر DNS را با routing و TUN هماهنگ کرد.
- wgcf برای سازگاری، MTU برابر **1280** در پروفایل تولیدی خود می‌گذارد و آن را مشابه مقدار کلاینت رسمی Android معرفی می‌کند. این انتخاب نقطه شروع محافظه‌کارانه است، نه تضمین بهترین سرعت برای همه شبکه‌ها.
- مستندات endpoint sing-box مقدار پیش‌فرض عمومی MTU را 1408 نشان می‌دهد؛ این پیش‌فرض sing-box را نباید با مقدار 1280 انتخاب‌شده توسط wgcf یکی دانست. برای سازگاری اولیه با پروفایل WARP تولیدشده توسط wgcf، 1280 قابل بررسی است؛ تست واقعی شبکه لازم است.

### 2.4 محدودیت تأیید نسخه

مخزن VANTIS در `app/build.gradle.kts` به فایل‌های محلی `app/libs/libbox.aar` و `app/libs/libbox-legacy.aar` ارجاع می‌دهد، اما این فایل‌های باینری در درخت Git بررسی‌شده موجود نبودند. بنابراین:
- نسخه دقیق موجود در AARها از خود AARها در این بررسی استخراج نشد؛
- کاربر نسخه `v1.15.0-beta.3` را مبنای کار اعلام کرده است؛
- وجود و سازگاری دقیق تمام فیلدهای نمونه با AARهای فعلی VANTIS **تأیید نشد** و باید با schema/سورس دقیق همان tag و در نهایت تست parse در خود libbox تأیید شود.

## 3. Endpointهای WARP و امتحان پورت‌ها

### 3.1 بهترین منبع endpoint

اولویت باید با endpoint و ports بازگشتی از API ثبت‌نام همان دستگاه باشد، نه IP و port هاردکدشده. schema wgcf برای endpoint فیلدهای `host`، `v4`، `v6` و `ports` را تعریف می‌کند و default فهرست پورت را `[2408, 500, 1701, 4500]` می‌داند.

در کد wgcf، اگر host موجود باشد از آن استفاده می‌شود؛ در غیر این صورت آدرس v4/v6 و پورت انتخاب می‌شود. این رفتار در [wgcf API source](https://github.com/ViRb3/wgcf/blob/master/cloudflare/api.go) و [OpenAPI schema](https://github.com/ViRb3/wgcf/blob/master/openapi-spec.yml) قابل بررسی است.

### 3.2 نام میزبان مصرف‌کننده و رنج‌ها

در ابزارها و پروفایل‌های WARP مصرف‌کننده، hostname متداول `engage.cloudflareclient.com` است و در گزارش‌های فنی عمومی به آدرس‌هایی مانند `162.159.192.1` اشاره شده است. با این حال، نباید آن را جایگزین endpoint پاسخ API کرد یا ثابت و همیشگی فرض نمود.

Cloudflare در مستندات Firewall برای Cloudflare One/Zero Trust، رنج WireGuard برابر `162.159.193.0/24` و `2606:4700:100::/48` و UDP پورت پیش‌فرض 2408 با fallbackهای 500، 1701 و 4500 را اعلام می‌کند. همان صفحه تصریح می‌کند رنج `162.159.192.0/24` ممکن است پیش از ورود به سازمان برای consumer WARP دیده شود و برای Zero Trust لازم نیست. این مستند عمدتاً برای Cloudflare One است؛ استفاده از رنج Zero Trust به‌عنوان فهرست قطعی consumer WARP صحیح نیست.

- [Cloudflare One Client firewall requirements](https://developers.cloudflare.com/cloudflare-one/team-and-resources/devices/cloudflare-one-client/deployment/firewall/)
- [Cloudflare WARP protocol research notes (غیررسمی)](https://github.com/caunt/WarpClient/blob/main/research_notes/Cloudflare%20WARP%20protocol%20internals/wireguard_transport.md)

### 3.3 روش آزمون endpoint و port

روش پیشنهادی برای عیب‌یابی، بدون ساخت اسکنر تهاجمی:

1. endpoint و portهای پاسخ API را در اولویت قرار دهید.
2. در صورت شکست، فقط همان آدرس endpoint معتبر را با پورت‌های اعلام‌شده در schema به‌ترتیب 2408، 500، 1701 و 4500 امتحان کنید.
3. برای هر تلاش، timeout محدود، یک اتصال در هر لحظه و ثبت نتیجه حداقلی (موفق/ناموفق، زمان، نوع خطا) استفاده شود؛ کلیدها و tokenها هرگز log نشوند.
4. IP را فقط در صورت نیاز به‌عنوان جایگزین DNS بررسی کنید؛ گواهی/کلید peer و هویت WireGuard باید همچنان اعتبارسنجی شوند.
5. پورت‌های تصادفی یا فهرست‌های طولانی community-scan را به‌عنوان تنظیم پیش‌فرض محصول وارد نکنید.

پورت‌های 2408/500/1701/4500 از schema wgcf و مستندات Cloudflare برای WireGuard مستند شده‌اند. موفقیت آن‌ها از ایران یا روی اپراتور خاص **تأیید نشد**.

## 4. ایران: ثبت‌نام/اتصال مسدود و جایگزین

هیچ منبع رسمی یا اندازه‌گیری زنده قابل اتکایی در این بررسی، وضعیت جاری دسترسی به API ثبت‌نام WARP یا endpointهای WireGuard را برای تمام اپراتورها و شبکه‌های ایران اثبات نمی‌کند. بنابراین گزاره‌هایی مانند «WARP در ایران همیشه کار می‌کند» یا «همیشه مسدود است» **تأیید نشد**.

دو مسیر مستقل باید سنجیده شوند:

- **ثبت‌نام:** دسترسی HTTPS به `api.cloudflareclient.com` و پاسخ موفق endpoint ثبت‌نام. ممکن است API مسدود باشد حتی اگر UDP تونل در دسترس باشد.
- **اتصال:** دسترسی UDP به endpoint و port برگشتی از ثبت‌نام. موفقیت HTTPS ثبت‌نام به معنی عبور UDP نیست.

### جایگزین: ورود دستی WireGuard

اگر ثبت‌نام خودکار در VANTIS شکست خورد، مسیر جایگزین کم‌ریسک‌تر این است که کاربر یک کانفیگ WireGuard معتبر را از منبعی که خودش به آن اعتماد دارد وارد کند. VANTIS باید آن را به‌عنوان پروفایل WireGuard معمولی پردازش کند، نه اینکه از کلید/endpoint عمومی تصادفی یا حساب ساختگی استفاده کند.

فیلدهای معمول فایل WireGuard:
- `[Interface]`: `PrivateKey`، `Address`، اختیاری `DNS` و `MTU`;
- `[Peer]`: `PublicKey`، `Endpoint`، `AllowedIPs`، اختیاری `PersistentKeepalive`.

اگر فایل دستی WARP باشد، ممکن است `Reserved` نیز در قالب توسعه‌یافته/کلاینت خاص وجود داشته باشد. واردکردن فایل WireGuard استاندارد به‌تنهایی تضمین نمی‌کند تمام metadataهای اختصاصی WARP حاضر باشند. [WireGuard Quick Start](https://www.wireguard.com/quickstart/) و [wgcf README](https://github.com/ViRb3/wgcf/blob/master/README.md).

**نکته:** این جایگزین فقط زمانی کار می‌کند که کاربر از قبل یک کانفیگ معتبر و مجاز در اختیار داشته باشد. این روش خودش راهی برای دورزدن محدودیت ثبت‌نام Cloudflare یا تولید حساب جدید نیست.

## 5. خطرها، شرایط استفاده و محدودیت‌های WARP رایگان

### 5.1 کلاینت غیررسمی و API

- wgcf صراحتاً ابزار غیررسمی است. استفاده از endpoint ثبت‌نامی که برای توسعه‌دهندگان عمومی مستند/تضمین نشده، می‌تواند با تغییر API، محدودسازی، rate limit، تغییر headerها یا رفتار سمت سرور از کار بیفتد.
- استفاده از API خصوصی/غیرمستند، به‌خودی‌خود اثبات نقض شرایط استفاده نیست؛ اما مجازبودن دقیق یک اپ ثالث که از این API برای ارائه سرویس VPN به کاربران دیگر استفاده کند، از منابع بررسی‌شده **تأیید نشد**.
- نباید حساب‌های متعدد خودکار، درخواست‌های انبوه، دورزدن quota یا فروش/واگذاری دسترسی انجام شود مگر اینکه مجوز صریح Cloudflare وجود داشته باشد.
- Terms عمومی Cloudflare که در این بررسی پیدا شد، در صفحه فعلی تاریخ اثر 15 ژانویه 2027 دارد که پس از تاریخ این گزارش است؛ بنابراین آن نسخه را نمی‌توان بدون بررسی نسخه جاری، سند قطعی حاکم بر 20 دسامبر 2026 دانست. [Cloudflare Self-Serve Subscription Agreement](https://www.cloudflare.com/terms-update/).
- [Cloudflare Website and Online Services Terms](https://www.cloudflare.com/policies/terms/) مربوط به خدمات عمومی آنلاین است و به‌تنهایی پاسخ حقوقی قطعی درباره بازاستفاده از WARP consumer API نمی‌دهد.

**نتیجه حقوقی:** پیش از عرضه قابلیت WARP در محصول توزیع‌شده یا white-label، اجازه/شرایط صریح Cloudflare برای این نوع استفاده باید از Cloudflare گرفته شود. در نبود آن، قابلیت باید آزمایشی و بدون ادعای تأیید یا حمایت Cloudflare تلقی شود. این گزارش مشاوره حقوقی نیست.

### 5.2 حدود نسخه رایگان

Cloudflare، WARP معمولی را در مستندات مصرف‌کننده به‌عنوان گزینه رایگان اپ 1.1.1.1 معرفی می‌کند و WARP+ Unlimited را اشتراک پولی جداگانه می‌داند. این به معنی تضمین سرعت، پهنای باند، SLA، uptime، دسترسی جغرافیایی یا حق استفاده تجاری از ظرفیت رایگان نیست.

مستندات رسمی می‌گویند WARP:
- ناشناس‌سازی کامل انجام نمی‌دهد؛
- برای تغییر کشور ظاهری کاربر طراحی نشده است؛
- ممکن است در throughput نسبت به اتصال مستقیم افت ایجاد کند؛
- همه برنامه‌ها/سناریوها را بدون استثنا پوشش نمی‌دهد.

منابع:
- [Cloudflare WARP modes and limitations](https://developers.cloudflare.com/warp-client/warp-modes/)
- [Cloudflare WARP FAQ](https://developers.cloudflare.com/warp-client/known-issues-and-faq/)
- [Cloudflare Android setup](https://developers.cloudflare.com/warp-client/get-started/android/)

### 5.3 ریسک‌های امنیتی VANTIS

1. نگه‌داری private key و token در Android Keystore/ذخیره‌سازی خصوصی رمزگذاری‌شده؛ بدون log و backup ناخواسته.
2. عدم ارسال private key به API ثبت‌نام، telemetry، crash reports یا backend شخص ثالث.
3. عدم استفاده از کلید خصوصی ثابت یا مشترک بین کاربران؛ هر نصب/هویت باید کلید مستقل داشته باشد.
4. محدودکردن درخواست‌های ثبت‌نام و جلوگیری از ایجاد حساب خودکار متعدد.
5. اعتبارسنجی سخت‌گیرانه پاسخ API و عدم اعتماد به endpoint/port/address دریافتی بدون کنترل.
6. نمایش شفاف به کاربر که WARP یک سرویس Cloudflare است و ترافیک خروجی به شبکه Cloudflare می‌رود؛ VANTIS نباید ادعای ناشناس‌بودن کند.
7. طراحی fallback به پروفایل WireGuard دستی بدون تغییر یا حذف پروفایل‌های دیگر.

## 6. موارد تأییدنشده و اقدام لازم پیش از پیاده‌سازی

| موضوع | وضعیت |
|---|---|
| دسترسی API ثبت‌نام از شبکه‌های ایران | **تأیید نشد** |
| عبور UDP endpointهای WARP از اپراتورهای ایران | **تأیید نشد** |
| پذیرش درخواست wgcf با فیلدهای خالی FCM و install ID در آینده | **تأیید نشد** |
| ثبات API version و headerهای wgcf | **تأیید نشد** |
| مجازبودن ارائه WARP رایگان از طریق اپ ثالث/white-label | **تأیید نشد** |
| مقدار reserved برای هر حساب، در صورت نبودن در پاسخ | **تأیید نشد** |
| وجود دقیق فیلدها در باینری AAR فعلی VANTIS | **تأیید نشد**؛ AARها در درخت Git موجود نبودند |
| امکان تضمین کیفیت، سرعت یا uptime WARP رایگان | **تأیید نشد** و نباید وعده داده شود |

## 7. منابع اصلی

1. [wgcf README](https://github.com/ViRb3/wgcf/blob/master/README.md) — ابزار غیررسمی، ثبت‌نام، تولید پروفایل، MTU و نگه‌داری فایل حساب.
2. [wgcf API implementation](https://github.com/ViRb3/wgcf/blob/master/cloudflare/api.go) — endpoint، headerها، ساخت درخواست ثبت‌نام و انتخاب endpoint.
3. [wgcf OpenAPI schema](https://github.com/ViRb3/wgcf/blob/master/openapi-spec.yml) — فیلدهای درخواست و پاسخ، account/device/config/peer/endpoint.
4. [sing-box WireGuard endpoint](https://sing-box.sagernet.org/configuration/endpoint/wireguard/) — ساختار و فیلدهای endpoint.
5. [sing-box migration: WireGuard outbound to endpoint](https://sing-box.sagernet.org/migration/#migrate-wireguard-outbound-to-endpoint) — تطبیق ساختار قدیمی و جدید.
6. [sing-box v1.15.0-beta.3 source/docs tag](https://github.com/SagerNet/sing-box/tree/v1.15.0-beta.3) — مرجع نسخه‌ای؛ انطباق AAR فعلی VANTIS با این tag در این PR مستقلانه اثبات نشده است.
7. [Cloudflare One Client firewall requirements](https://developers.cloudflare.com/cloudflare-one/team-and-resources/devices/cloudflare-one-client/deployment/firewall/) — رنج‌ها و پورت‌های رسمی WireGuard/MASQUE؛ بخش Zero Trust را نباید بدون تفکیک به consumer تعمیم داد.
8. [Cloudflare WARP modes](https://developers.cloudflare.com/warp-client/warp-modes/) — حالت‌ها و محدودیت‌های مصرف‌کننده.
9. [Cloudflare WARP FAQ](https://developers.cloudflare.com/warp-client/known-issues-and-faq/) — افت throughput، WebRTC و محدودیت‌ها.
10. [Cloudflare Android setup](https://developers.cloudflare.com/warp-client/get-started/android/) — روند راه‌اندازی رسمی و رایگان‌بودن اپ مصرف‌کننده.
11. [Cloudflare Self-Serve Subscription Agreement](https://www.cloudflare.com/terms-update/) — متن قرارداد؛ نسخه صفحه در زمان بررسی تاریخ اثر آینده دارد، پس برای وضعیت حقوقی روز گزارش سند قطعی تلقی نشده است.
12. [WireGuard Quick Start](https://www.wireguard.com/quickstart/) — مفاهیم کلید و پروفایل WireGuard.
13. [WARP protocol research notes](https://github.com/caunt/WarpClient/blob/main/research_notes/Cloudflare%20WARP%20protocol%20internals/wireguard_transport.md) — منبع پژوهشی ثالث، نه منبع رسمی؛ فقط برای زمینه endpointهای consumer استفاده شده است.

---
**جمع‌بندی:** پیاده‌سازی فنی ثبت‌نام/پیکربندی WireGuard در VANTIS از نظر معماری قابل بررسی است، اما پیش از کدنویسی باید دو مانع روشن شوند: (۱) تأیید دقیق سازگاری AAR موجود با schema نسخه مورد استفاده؛ (۲) تعیین تکلیف مجازبودن استفاده از API غیررسمی و عرضه دسترسی WARP از طریق اپ ثالث. بدون این دو، ادغام مستقیم به‌عنوان قابلیت پایدار یا قابل عرضه توصیه نمی‌شود.
