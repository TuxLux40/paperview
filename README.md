# PaperView

Leichtgewichtiger, 100 % offline-fähiger Android-Standard-Viewer für `.txt`, `.md`, `.html`, `.json` und Syslog/Logs, mit eigenständiger Gestaltung: kobaltblaues Farbsystem und ein Dokument-mit-Auge als Markenzeichen.

- **Paket:** `io.github.tuxlux40.paperview`
- **Version:** `0.3.0` (`minSdk 26`, `targetSdk 35`)
- **Berechtigungen:** Keine (`INTERNET`, Speicherzugriff und Backup deaktiviert)

## Unterstützte Formate

| Format | Endungen | MIME-Types | Renderer |
| --- | --- | --- | --- |
| Text | `.txt`, `.text`, `.ini`, `.cfg`, `.conf` | `text/plain` | `TextRenderer` (Monospace/Sans, Zeilenumbruch, Zeilennummern, Suche) |
| Markdown | `.md`, `.markdown`, `.mdown`, `.mkd` | `text/markdown`, `text/x-markdown` | `MarkdownRenderer` (Offline GFM -> HTML + Quelltext-Toggle) |
| HTML | `.html`, `.htm`, `.xhtml` | `text/html`, `application/xhtml+xml` | `HtmlRenderer` (Isolierter Offline-WebView, JS standardmäßig aus + Quelltext-Toggle) |
| JSON | `.json`, `.jsonl`, `.ndjson` | `application/json`, `text/json`, `application/x-ndjson`, `application/jsonlines` | `JsonRenderer` (Baum, Pretty-Print, Filter, Quelltext) |
| Syslog / Logs | `.log`, `.syslog`, `.out`, `.err` | `text/x-log`, `application/x-syslog` | `SyslogRenderer` (Level-, Dienst- und Textfilter, Kompakt/Voll, Sortierung) |

## Weitere Dateitypen ergänzen

1. `DocumentFormat` in `core/DocumentFormat.kt` definieren.
2. Eigenen Renderer (`DocumentRenderer`) unter `renderers/` anlegen.
3. In `RendererRegistry.init` registrieren.
4. Bei Bedarf MIME-Type / `pathPattern` in `AndroidManifest.xml` ergänzen.

## Build

```bash
export ANDROID_HOME=/opt/android-sdk
./gradlew --no-daemon assembleDebug
```

## Schriftlizenz

Bundled: *Plus Jakarta Sans* (SIL Open Font License 1.1, siehe `FONT_LICENSE.txt`).
