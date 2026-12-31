# Lunar & Solar Movement — Android Widget (`v3.2.0`)

A lightweight, offline, Nothing OS / Ayana-inspired Android home screen widget displaying real-time lunar phase, **Nirayana (Sidereal) Panchanga Ayana**, sunrise/sunset/daylight, and a live 3D day/night Earth terminator centered on your location (defaults to **Bengaluru, Karnataka, India — IST / UTC+5:30**).

## Features

- **Dual Widget Layouts (shared engine & renderer)**
  - **Horizontal 2×4 (landscape):** Lunar panel on the left, Solar & Earth panel on the right.
  - **Vertical 4×2 (portrait):** Lunar panel on top, Solar & Earth panel on the bottom.
- **Ayana / Nothing OS Visuals**
  - Custom typography: **Space Grotesk** (display) + **JetBrains Mono** (labels & tabular numerals).
  - Double-bevel card shell with subtle dot-matrix accents and single restrained **Signal Red (`#D71921`)** accent.
  - Dynamic textured **Moon orb** shaded to real illumination percentage with orbital ring and cardinal phase markers.
  - High-contrast silver-slate monochrome **Earth globe** ray-cast from NASA equirectangular texture (`earth_day.jpg`) showing the live spherical day/night terminator, `18°` axial tilt guides, 28-tick Ayana journey arc, and city pin.
- **Themes & OS Appearance Sync**
  - **Surface styles:** `SOLID`, `FROST` (translucent glass bevel), and `TRANSPARENT` (clear over wallpaper with legibility shadows).
  - **Appearance:** `AUTO (OS)` (default — tracks Android Light/Dark mode automatically), `LIGHT`, or `DARK`.
- **100% Offline Ephemeris & Panchanga Logic**
  - Pure-Java Jean Meeus approximations (`AstronomyEngine.java`) — **zero `INTERNET` permission** required.
  - Computes lunar phase, illumination %, waxing/waning period, countdown to next Full/New Moon, moonrise/moonset (with after-midnight wraparound handling), sunrise/sunset, daylight duration, solar declination, sunlight coverage %, and subsolar coordinates.
  - Defaults to **Nirayana / Sidereal Lahiri Ayana** (`DAKSHINAYANA` until Makara Sankranti ~Jan 14/15; `UTTARAYANA` until Karkataka Sankranti ~Jul 16), toggleable to Tropical Solstice mode inside the app.
  - Preset city selector (Bengaluru default), custom Lat/Lon entry, cached GPS lookup (`getLastKnownLocation` only — no background GPS polling), 12h/24h toggle, and ±180-day interactive date preview scrubber.
- **Battery-Optimized Refresh**
  - Single Doze-aware `JobScheduler` periodic job (`30 min` interval, `10 min` flex, `setRequiresBatteryNotLow(true)`) — `updatePeriodMillis="0"` in widget XMLs to avoid duplicate wakeups.
  - Skips rendering when the screen is off (`!isInteractive()`) or Battery Saver is enabled (`isPowerSaveMode()`).
  - Ignores unrelated `CONFIGURATION_CHANGED` events (screen rotation, font scale, locale) and only redraws when the OS Light/Dark night-mode mask actually flips.
  - Synchronized Earth globe bitmap caching (`getCachedEarthGlobe`) prevents redundant per-pixel trig calculations across dual widgets and theme switches.
  - Background rendering runs on a single reusable executor thread off the main thread.
  - Visible top-right double-arrow sync pill (`⇄`) triggers an immediate silent refresh with a brief `"Synced"` toast confirmation (no animation loops).

## Project Structure

```text
LunarSolarWidget/
├── build.sh                                        # Offline APK build & signing script
└── app/src/main/
    ├── AndroidManifest.xml
    ├── java/com/lunarsolar/widget/
    │   ├── AstronomyEngine.java                    # Offline Meeus lunar/solar/Panchanga math
    │   ├── BaseWidgetProvider.java                 # Shared AppWidgetProvider + battery guards
    │   ├── HorizontalWidgetProvider.java           # Option A: 2x4 landscape receiver
    │   ├── VerticalWidgetProvider.java             # Option B: 4x2 portrait receiver
    │   ├── WidgetRefreshJobService.java            # Doze-aware 30m JobScheduler updater
    │   ├── WidgetRenderer.java                     # High-DPI Canvas renderer + theme engine
    │   ├── Prefs.java                              # SharedPreferences & dedup state tracking
    │   └── MainActivity.java                       # Companion preview & settings studio app
    └── res/
        ├── drawable-nodpi/                         # earth_day.jpg, moon_sphere.png, widget previews
        ├── font/                                   # space_grotesk.ttf, jetbrains_mono.ttf
        ├── layout/widget_lunar_solar.xml
        ├── mipmap-*/ic_launcher.png
        ├── values/ & values-night/
        └── xml/                                    # horizontal & vertical AppWidget metadata
```

## Build from Source (No Gradle/Internet Needed)

Requires **JDK 11+** (tested with OpenJDK 21), **`zip`**, and **Android SDK** (`platforms/android-35` + `build-tools/35.0.0`).

```bash
export ANDROID_HOME=/path/to/android-sdk
chmod +x build.sh
./build.sh
```

The script compiles resources with `aapt2`, compiles Java sources with `javac`, converts bytecode with `d8`, aligns with `zipalign`, generates a local `build/debug.keystore` if none exists, signs with `apksigner`, and outputs `LunarSolarWidget.apk`.

> **Signing note:** `build/debug.keystore` is excluded via `.gitignore` and never committed. For permanent upgrades across machines, back up your own keystore or generate a dedicated release keystore.

## Requirements

- **Android 8.0+** (`minSdk 26`, `targetSdk 35`)
- **Permissions:** `ACCESS_COARSE_LOCATION` (optional, cached on-demand only), `RECEIVE_BOOT_COMPLETED` (to reschedule the periodic job after reboot)
