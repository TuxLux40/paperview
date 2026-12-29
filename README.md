# PaperView

**A lightweight, privacy-first Android offline file viewer for TXT, Markdown, HTML, JSON and log files, including Android logcat and syslog.**

[![Latest Release](https://img.shields.io/github/v/release/TuxLux40/paperview?label=release&color=2563EB)](https://github.com/TuxLux40/paperview/releases/latest)
[![Android 8.0+](https://img.shields.io/badge/Android-8.0%2B%20(API%2026%2B)-3DDC84?logo=android&logoColor=white)](https://developer.android.com/about/versions/oreo)
[![Target SDK 35](https://img.shields.io/badge/target%20SDK-35-3DDC84)](https://developer.android.com/tools/releases/platforms)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.x-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org/)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white)](https://developer.android.com/compose)
[![Zero permissions](https://img.shields.io/badge/permissions-none%20%C2%B7%20100%25%20offline-0F172A)](#privacy-and-permissions)

PaperView opens text documents straight from your file manager or the share sheet and renders them in a clean, readable view. It works completely offline, requests no permissions, and can be set as the default viewer for text-based files.

<p align="center">
  <a href="https://github.com/TuxLux40/paperview/releases/latest"><b>Download the latest APK</b></a>
</p>

## Highlights

- **Android offline file viewer** with no internet access and no storage permission.
- **Markdown viewer for Android** with GitHub Flavored Markdown: tables, task lists, code blocks and links.
- **HTML viewer** that renders pages in a sandboxed offline WebView with JavaScript disabled by default.
- **JSON tree viewer for Android** with a collapsible tree, formatted output, key and value filtering, and JSON Lines support.
- **Android logcat viewer** and **syslog viewer** with zebra striping, colored severity badges, colored tags, and severity, service and text filters.
- One-tap format switcher to view any file as Text, Markdown, HTML, JSON or Log.
- Built with Kotlin, Jetpack Compose and Material 3, with dynamic colors and an OLED-black dark mode.

## Supported formats and features

| Format | Extensions | Viewer features |
| --- | --- | --- |
| Plain text | `.txt`, `.text`, `.ini`, `.cfg`, `.conf` | Monospace or sans-serif font, word wrap, line numbers, search |
| Markdown | `.md`, `.markdown`, `.mdown`, `.mkd` | Rendered GFM preview, source view toggle, search |
| HTML | `.html`, `.htm`, `.xhtml` | Sandboxed offline preview, optional local JavaScript, source view toggle |
| JSON | `.json`, `.jsonl`, `.ndjson` | Collapsible tree, formatted view, filter, expand or collapse all, copy, parse error with line and column |
| Logs | `.log`, `.syslog`, `.out`, `.err`, `syslog`, `messages`, `dmesg`, rotated logs, logcat dumps saved as `.txt` | Severity filters with counts, service filters, text filter, compact or full rows, newest or oldest first |

### Log and logcat viewer

PaperView detects Android logcat dumps by content, even when they are saved as `.txt` files, for example bug reports that start with `type: logcat` or `--------- beginning of main`. It parses the threadtime, time and brief logcat formats as well as RFC 3164, RFC 5424 and ISO 8601 syslog lines.

Each log row shows:

- Alternating row backgrounds (zebra striping) in light and OLED dark mode, with a subtle tint on errors and warnings.
- A colored severity bar on the left edge.
- A severity badge such as `FEHLER`, `WARN`, `INFO` or `DEBUG`.
- The tag or service name before the colon in bold, with a stable color per tag.
- Stack traces kept together with the log entry they belong to.
- Header and buffer divider lines as subtle section rows.

### Common viewer tools

- Full-text search with match navigation.
- Adjustable font size, theme (automatic, light or dark), word wrap and line numbers.
- Recently opened files on the start screen.

## Privacy and permissions

PaperView is a FOSS app that declares **zero permissions**:

- No `INTERNET` permission, so documents never leave the device.
- No storage permission. Files are opened through the Storage Access Framework or the URI granted by the calling app.
- No analytics, no tracking, no ads, and backups are disabled.

## Installation

1. Download `paperview-vX.Y.Z.apk` from the [latest GitHub release](https://github.com/TuxLux40/paperview/releases/latest).
2. Open the APK and allow installation from your browser or file manager if Android asks.

To receive updates automatically, add this repository to [ObtainX](https://github.com/bikram-agarwal/ObtainX) or [Obtainium](https://github.com/ImranR98/Obtainium):

```
https://github.com/TuxLux40/paperview
```

## Setting PaperView as the default viewer

Android assigns default apps per file type when a file is opened:

1. In your file manager, tap a `.txt`, `.md`, `.html`, `.json` or `.log` file.
2. Choose **PaperView** in the **Open with** dialog.
3. Tap **Always**.

You can also open the **Als Standard einstellen** card on the PaperView start screen. It opens the Android app settings, where **Open by default** lists the supported file types, and explains these steps.

## Modular renderer architecture

Each file format is a `DocumentRenderer` with a `DocumentFormat` descriptor that declares its extensions, MIME types and supported viewer controls.

```
app/src/main/java/io/github/tuxlux40/paperview/
├── core/          Format detection, document loading, preferences, renderer registry
├── renderers/     Text, Markdown, HTML, JSON and log renderers with their parsers
└── ui/            Compose screens, components and the PaperView theme
```

To add a format:

1. Define a `DocumentFormat` in `core/DocumentFormat.kt`.
2. Implement `DocumentRenderer` under `renderers/`.
3. Register it in `RendererRegistry.init`.
4. Add the MIME type and `pathPattern` entries to `AndroidManifest.xml` if the format should appear in **Open with**.

`FormatDetector` picks the renderer by file name, extension, MIME type and content sniffing, in that order.

## Build

```bash
export ANDROID_HOME=/path/to/android-sdk
./gradlew --no-daemon testDebugUnitTest assembleDebug
```

The APK is written to `app/build/outputs/apk/debug/app-debug.apk`. Pushing a `v*` tag builds and publishes a GitHub release through GitHub Actions.

- Package: `io.github.tuxlux40.paperview`
- Minimum Android version: 8.0 (API 26)
- Target SDK: 35

## Font license

The bundled font *Plus Jakarta Sans* is licensed under the SIL Open Font License 1.1 (see `FONT_LICENSE.txt`).
