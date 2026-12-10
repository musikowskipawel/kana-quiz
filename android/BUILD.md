# Build notes (Termux)

## Prerequisites
- `openjdk` (java / javac / keytool)
- Termux packages: `aapt2`, `aapt` (bundles `zipalign`), `apksigner`
- Android SDK: build-tools (for `d8`) and `platforms/android-34/android.jar`
  (set `ANDROID_HOME`, default `$HOME/android-sdk`)

## Build
```bash
cd android
bash build.sh
# -> android/kana.apk (signed & verified)
```

## Pitfalls (learned the hard way)
- **Use d8 from build-tools 35.0.0**, not 34. The R8 in 34 throws
  `NullPointerException: Cannot invoke "String.length()" ...` on some inner-class
  bytecode (e.g. classes calling `WebView.evaluateJavascript`). `build.sh` uses 35.
- **Don't hand-roll `resources.arsc` / binary manifest.** Produce them with real
  `aapt2 link` (as `build.sh` does). A hand-made resource table installs as
  "There was a problem parsing the package".
- **Ground truth = `aapt dump badging kana.apk`** — it must print the package and
  `launchable-activity` with no error. If it errors, the APK won't install.
- The SDK's native `aapt`/`aapt2`/`zipalign` are x86_64-only and fail on arm64
  devices ("EM_X86_64"). Use the Termux (ARM-native) ones on `$PATH`.
- `pm install` from Termux can't read files in `$HOME` or `/storage/emulated/0`
  (SELinux/fuse). Deliver by opening the `.apk` from Downloads with the system
  installer instead.

## Rebuilding after app changes
`build.sh` copies `../app/index.html` into the APK, so just edit the web app and
re-run `bash build.sh`.
