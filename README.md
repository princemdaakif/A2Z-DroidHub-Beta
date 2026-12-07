# A2Z DroidHub

**Device info, open-source apps, phone clone, media tools, and Shizuku Pro utilities in one clean dashboard.**

By **Mohammed Aakif** (`@princemdaakif`)

- **Application ID**: `com.deviceinfo.aakif`
- **Module**: `:app`
- **Minimum Android**: Android 9.0 (API 28) · **Target SDK**: 36
- **Privacy**: Offline-first, zero ads, zero trackers, zero analytics, no user accounts.

## Download & Editions
- **Lite (`lite`) — Recommended Default** -> [`A2Z-DroidHub-lite.apk`](https://github.com/princemdaakif/A2Z-DroidHub/releases/latest/download/A2Z-DroidHub-lite.apk) *(Installs most smoothly; excludes SMS, notification-listener, and accessibility tools)*
- **Full (`full`)** -> [`A2Z-DroidHub-full.apk`](https://github.com/princemdaakif/A2Z-DroidHub/releases/latest/download/A2Z-DroidHub-full.apk) *(Includes every tool; same package ID `com.deviceinfo.aakif` and same signing key — switch seamlessly anytime)*
- **Checksums** -> `SHA256SUMS.txt` attached to every GitHub Release.

## Dashboard & Core Features
- **Category-Wise Material 3 Home & Live Device Summary**: Top bar, My Phone summary card, up to 6 Favorites, and all 11 tool categories in a borderless tonal 2-column grid with Material Symbols Rounded icons, sub-category filter chips, 60/90/120/144 Hz display modes, monochrome Android 13+ themed icon, and JankStats smooth scrolling.
- **Privacy First & Non-Blocking First-Run Setup**: Optional first-run permission page with per-step **Skip** and **"Skip all"** (never blocks launch); **Save recent history** defaults to OFF.
- **App Store (Open Source)**: Open-source essentials, F-Droid & GitHub releases, pre-patched ReVanced YouTube & Morphe YouTube with 2-step MicroG install, version rollback, and 6-hour update checks.
- **Quick Share & Phone Clone**: Offline encrypted (AES-256-GCM + SHA-256) transfer over Wi-Fi Direct, LocalOnlyHotspot, or same Wi-Fi with QR + 6-digit pairing, Web Receive, and default-SMS restore.

## Tools

### Device & Hardware
- Phone health check, Used-phone checker, Two-source accuracy check, Offline phone specs lookup
- Hardware tests, Hardware diagnostics suite (touch heatmap, buttons, burn-in, wattage rank)
- Display info & tests, Sensor tools (compass, spirit level, barometer), Signal info, Security check
- Live floating stats overlay, Export device info (text report & high-res spec image)

### Battery & Charging
- Battery tools (usage stats, charging history, health estimate)
- Charger tester (live voltage, current, wattage graph)
- Thermal log (temperature timeline & hottest apps)

### App Store (Open Source) & Package Tools
- App Manager, Bulk uninstaller, Installed app timeline, Disabled & hidden apps
- Screen-time stats & usage limits, Background app monitor, App lock (PIN/biometric)
- APK backup, APK / Split APK installer (`.apk`, `.apks`, `.xapk`), APK share over Wi-Fi

### Network & Privacy
- Private DNS switcher (11 providers + speed test), Local Ad & Tracker Blocker VPN
- App permission audit, Private vault (AES-256 Keystore), Permission Center
- Speed test / Ping / IP, Wi-Fi info, Wi-Fi analyzer, Wi-Fi QR share, Network scanner
- Data usage monitor, Traceroute & DNS lookup, Whois & SSL checker, Bluetooth scanner, IP & DNS leak test, Transfer diagnostics

### Storage & Files
- **Storage Cleaner** (animated ring + category breakdown, app cache & temp, large files > 50 MB, SHA-256 duplicates with Keep One lock, old Downloads APKs, empty folders/.tmp/.log, old screenshots & WhatsApp media aged 30/90/180 days, Apps list sorted by size & last used, 7-day MediaStore Trash, weekly WorkManager scan alerts)
- File manager (zip / 7z), Secure delete
- PC Link & FTP server (browse/upload/download storage from PC browser or FTP)

### Media & Camera
- Video Downloader (yt-dlp, FFmpeg, aria2c — YouTube, Instagram, Facebook, X, TikTok, Reddit, Vimeo, Pinterest, Threads, Snapchat, LinkedIn, SoundCloud & more)
- GIF & Video trimmer, Background remover (ML Kit Subject Segmentation), Image compressor, Video compressor (Media3)
- Camera info, Audio tools, Decibel meter, Color picker, Screen mirror

### Utilities & Automation
- **PDF Toolkit (100% Offline, 18+ Tools)**: Organize (Merge, Split ranges/selected pages, Rotate 90/180/270, Delete pages, Reorder pages, Insert images in PDF), Convert to PDF (JPG to PDF, Text to PDF with 10 fonts, CSV/Excel `.csv`/`.xlsx`/`.xls` to PDF, Word `.docx` to PDF, PPT `.pptx` to PDF), Convert from PDF (PDF to JPG with DPI/quality, PDF to Word `.docx`, PDF to PPT `.pptx`, PDF to Excel `.xlsx`), Optimize & Secure (Compress Low/Med/High with before/after size, Protect & Unlock password, Watermark text/image), Image helper (Resize JPG), plus Document Scanner, ID Card Mode, Sign PDF, Searchable OCR PDF, Android Share/Open-With integration, and built-in offline Self-Test.
- **Price Tracker**: Amazon, Flipkart, Meesho, Myntra, Ajio, Croma, Reliance Digital & Tata CLiQ URL/Search/Share tracking, Discount Checker, Vico price history graph, Target/Drop alerts & optional 1-min Live Mode foreground service
- **Edge Panel v2 (100% Offline, No Accessibility Service)**: Configurable thin edge handle (`4–16 dp`, left/right, height, Y%, opacity, haptics, fullscreen UsageStats auto-hide), 5-tab panel (`Apps` 20 pinned, `Contacts` 8 favorites with call/long-press WhatsApp, `Tools` floating Calculator/Notes/Timer/Stopwatch/Unit Converter/Torch/QR, `Clipboard` 30 items/search/pin, `Quick Settings` + Shizuku Pro toggles), draggable/resizable/minimizable floating mini-windows with drag-to-close target, Light/Dark/AMOLED/Material You themes, Android 12+ blur, JSON backup/restore & boot resume
- **Automatic GitHub Self-Updater & Update Test**: Configurable modes (`Off`, `Notify only`, `Download on Wi-Fi then ask` default, `Install automatically when possible`), Wi-Fi & charging toggles, twice-daily WorkManager + 6h app-start checks with ETag cache, SHA-256 + signing-certificate verification, `UPDATE_PACKAGES_WITHOUT_USER_ACTION` + `PACKAGE_SOURCE_STORE` in-place updates, post-update `MY_PACKAGE_REPLACED` service & widget restore, **Switch to Lite** option on Full builds, fallback-only Play Protect guide, Migration Assistant for signing-key changes, and **Settings -> About -> Update test** diagnostics.
- **Home Screen Widgets (13 responsive Glance widgets)**: Battery, RAM & Storage, CPU & Temp, Network & DNS, Combined Dashboard, Quick Actions, App Store (Open Source), Screen Time, Data Usage, Storage Cleaner, PDF Tools, Price Tracker, Edge Panel — with Transparent (0-100%), Glass, Solid, Outline & Dynamic styles
- QR scanner & generator (ML Kit + vCard + Room history)
- Clipboard history, Flashlight (SOS/strobe), Stopwatch/timer/world clock, Unit converter & calculator
- Password generator, Quick notes, Text tools & hashes, Screen filters (blue light / extra dim), Quick shortcuts
- Ready-made & custom 3-step Automation (`WHEN -> ONLY IF -> THEN`) with run history

## Release & Signing Workflow
- Single canonical workflow: `.github/workflows/build-apk.yml` (runs on published GitHub Releases and manual `workflow_dispatch`, never commits back to the repository).
- Requires `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, and `KEY_PASSWORD` secrets on Releases, builds with JDK 17 + `gradle/actions/setup-gradle@v4`, passes `RELEASE_TAG`, uploads `build.log` and `**/build/reports/**` on failure, and attaches `A2Z-DroidHub.apk` and `SHA256SUMS.txt` via `gh release upload`.

## Pro mode (optional, needs Shizuku)
- Component blocker (disable boot receivers, background services & ad trackers, search & Restore all)
- Advanced installer (silent install, batch `.apk`/`.apks`/`.xapk`/`.apkm`, runtime permission grant, downgrade & low-target-SDK bypass flags)
- Doze & standby manager (standby buckets, deep-sleep whitelist, Aggressive/Balanced/Relaxed presets, deep sleep test with undo)
- Wakeup inspector (idle CPU wakeups, alarms & wakelock drain reports)
- Background job manager (inspect, run now, restrict or cancel scheduled jobs)
- Real Battery Saver toggle, Auto Charge Turn-off (10-second verified hardware charge limit with Alert Mode fallback)
- Force Stop, App Freeze & Batch Permission Grant with protected-app safeguards
- Wireless ADB pairing helper, Hidden Settings launcher, Pro actions log & one-tap Undo snapshots, Pro & Install Tutorials

## Credits
- **By Mohammed Aakif** (`@princemdaakif`)
- WhatsApp Community available inside **Settings -> About & Community**.
