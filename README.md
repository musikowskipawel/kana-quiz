# Kana Quiz かな

A focused, ad-free, offline trainer for Japanese **hiragana, katakana, kanji and
compound words**, wrapped as a small Android app (WebView shell).

It's a single self-contained `app/index.html` (HTML + CSS + JS + all data, no
frameworks, no external requests) plus a tiny native Android wrapper that adds
Japanese TTS, haptics, immersive fullscreen, and the display-cutout handling.

## Features

**Decks**
- **Kana** — Hiragana / Katakana / Both.
- **Kanji** — 155 common kanji taught as words (kanji + reading + meaning),
  split into Basic / Intermediate / Advanced sections (non-overlapping),
  with a picker grid.
- **Compounds** — ~86 common multi-kanji words (日本, 時間, 電車 …).

**Directions / modes**
- Meaning ➜ Kanji, Kanji ➜ Meaning, Kanji ➜ Reading, and 🔊 Listen (word decks).
- Kana: Romaji ➜ Kana, Kana ➜ Romaji, ⌨ Type romaji (auto-submit), 🔊 Listen.
- Focus (kana): selected groups, 😣 Trouble only, 🧿 Similar lookalikes,
  🎓 No Guess, 🔤 Combos (きゃ/しゃ…).

**Learning aids**
- Trouble list with configurable thresholds (add after N misses, clear after N
  correct in a row); correct answers chip away at the streak.
- Streak 🔥 and speed ⚡ (answers/min) meters; best streak saved.
- Undo (multi-level in No Guess), abandon quiz anywhere, auto-advance toggle.
- Native Japanese TTS audio + haptic feedback (with a strength slider & preview).
- 6 themes (4 light, 2 dark), safe-area aware, hidden scrollbars, custom icon.

Everything is stored locally (settings, trouble log, selections) via
`localStorage` — no accounts, no network, no tracking.

## Run in a browser

Open `app/index.html` in any modern browser. (Audio/haptics use the native
bridge and only work in the Android build; everything else works in-browser.)

## Build the Android APK

The wrapper is in `android/`. From a **Termux** environment with the Android
SDK build-tools and the Termux packages `aapt2`, `aapt` (includes `zipalign`)
and `apksigner` installed:

```bash
cd android
bash build.sh          # -> android/kana.apk
```

Then install on a device (copy to shared storage and open it, or use your
package manager). Details and pitfalls are in [`android/BUILD.md`](android/BUILD.md).

## Project layout

```
app/index.html                         the whole web app (single file)
android/
  AndroidManifest.xml                  app manifest
  build.sh                             APK build script
  make_icon.js                         generates res/mipmap/ic_launcher.png
  res/mipmap/ic_launcher.png           launcher icon
  src/com/example/kana/MainActivity.java  WebView wrapper + TTS/haptics JS bridge
  BUILD.md                             build notes
```

## License

MIT License

Copyright (c) 2026 musikowskipawel

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.
