# Monograph 🖋️ — Paper & Ink for Android

*A little machine. A page of your own.*

Monograph is a tactile typewriter journal for Android, rebuilt from the ground up as a native Kotlin + Jetpack Compose app and inspired by the quiet, obsessive craft of **Platen — Paper & Ink** on iOS. Textured paper, imperfect ink, a real mechanical rail with a capsule that rides your cursor, synthesised typewriter sounds and per-key haptics — with **unlimited pages and unlimited length**, stored privately on your device.

> Not affiliated with Platen or Rafikki Studio. Built as a love letter to the typewriter and to great interface design.

---

## ✨ What's inside

### The writing room
- **Arched paper sheet** on a dark desk, with procedural paper grain, fibres, cloudy pulp, edge vignette and a warm lamp pool. Flat or curved sheets.
- **The rail & capsule** — a metal rail spans the page and the capsule (with its little hammer) follows your cursor, line by line, with spring physics. Long-press the capsule to switch between day and night writing.
- **Imperfect ink** — four ribbon profiles (Fresh, Seasoned, Worn, Clean) with adjustable darkness, soft ink bleed and typewriter type (Courier Prime).
- **Real typewriter feel** — every character gets its own strike: synthesised key click, space thunk, carriage return with a little margin bell, and matching haptic primitives through the phone's vibrator. Volume and strength are adjustable.
- **Night writing** — the sheet turns dark and the capsule becomes a desk lamp: a warm cone of light with adjustable intensity, spread, reach and warmth.
- **Type & layout** — type size, margins, left or centred alignment.
- **Unlimited** — no character limits, no page limits, no accounts. Every keystroke autosaves to its own file.

### The Box (library)
- Day / Week / Month grouping with named sections (Today, Yesterday, This week, …).
- Search across every page.
- Pinned pages, word counts, writing streak, sheet and word totals.
- Paper-slip cards with real paper textures; long-press for quick actions (pin, export, duplicate, delete).
- **Recently Deleted** — restore pages or delete them for good.

### Share & export
- Dedicated Share screen with a live print preview.
- **PDF** at A4, US Letter or A5, 150 dpi — multi-page pagination, textured paper, daylight or night sheets, title header and page numbers. Long pages spill onto as many sheets as they need; pages are streamed so even book-length entries export safely.
- **PNG images** of every page, shared together.
- **Plain text** sharing.
- **Archive PDF** — export the entire box with a generated cover page.

### Studio (all unlocked)
- Paper tones: Cream, Ivory, Air Mail, Kraft, Smoke.
- Capsule shapes: Classic, Voxel, Volcanic rock, Sea glass — with 12 colours.
- Rail finishes: Graphite, Brass, Silver.
- Paper, ink, lamp, sound, haptics and box settings in one on-paper settings room.

---

## 📱 Screens

| The Box | Writing room | Night writing | Settings |
| --- | --- | --- | --- |
| Library with streak/word stats, search, grouping and pinned pages | Arched sheet, rail + capsule following the caret, glass quick bar | Dark sheet with the lamp cone and capsule glow | Capsule, rail, sound & touch, box and export controls |

---

## 🛠️ Technical architecture

- **Language:** Kotlin, single Activity, 100% Jetpack Compose (no WebView, no HTML).
- **UI:** custom Canvas drawing for paper, grain, lamp light, rail, capsule and vector glyph icons.
- **Storage:** one JSON file per sheet in app-private storage (`filesDir/sheets`), atomic temp-file writes, debounced background persistence. No database limits, no network, no analytics.
- **Audio:** no audio assets — key, space, backspace and carriage-return samples are synthesised as PCM WAV at first launch and played through `SoundPool`.
- **Haptics:** `VibrationEffect` compositions using the device's click/thud/tick primitives (API 30+) with waveform fallback.
- **Export:** native `PdfDocument` + `Canvas` pagination, `StaticLayout` for correct wrapping, `FileProvider` + system share sheet.
- **Fonts:** Courier Prime (SIL OFL 1.1) bundled for body/UI; Special Elite (Apache 2.0) for the wordmark. See [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).

### Project layout

```
app/src/main/java/com/dlox/monograph/
├── MonographApplication.kt     # owns the store
├── MainActivity.kt             # edge-to-edge single activity
├── data/                       # Entry, AppSettings, JSON store, date grouping
├── audio/SoundEngine.kt        # synthesised typewriter samples + SoundPool
├── haptics/HapticEngine.kt     # per-key vibration compositions
├── export/Exporter.kt          # streaming PDF/PNG rendering + sharing
└── ui/
    ├── MonographApp.kt         # navigation (Library, Editor, Export, Settings, Trash)
    ├── components/             # Paper sheet/texture, rail & capsule, glyphs, sheets, sliders
    ├── screens/                # Library, Editor, EditorSheets, Export, Settings, Trash
    └── theme/Theme.kt          # fonts, desk palette, paper palettes, ink profiles
```

---

## 🚀 Build & install

The repository ships with a GitHub Actions workflow that builds a debug APK on every push.

1. Push to `main` (or run **Actions → Build Monograph APK → Run workflow**).
2. Open the latest run and download the **Monograph-Debug-APK** artifact.
3. On Android, allow installing from unknown sources and open `app-debug.apk`.

Local build (needs JDK 17 and the Android SDK with platform 34):

```bash
./gradlew assembleDebug
# or, as used in CI:
gradle assembleDebug
```

Minimum Android version: **8.0 (API 26)** · Target: **Android 14 (API 34)** · Portrait.

---

## 🔒 Privacy

Everything lives on your device in the app's private storage. Monograph has no internet permission, no accounts, no telemetry and no subscriptions. Exports only leave the app when you choose to share them through Android's system share sheet.

---

## 💡 Tips

- Long-press the capsule on the rail to flip between day and night while writing.
- Tapping bare paper brings the keyboard back.
- The character counter sits in the top-right corner (you can hide it in Settings); it shows `/ ∞` because there is no limit.
- Pin important pages — they float to a Pinned section above the date groups.
- Use the box menu (long-press a card) → **Export or share** for a single page, or **Settings → Export the whole box as PDF** for an archive with cover.
