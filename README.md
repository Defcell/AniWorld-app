# AniWorld App

![AniWorld App für TV und Android](docs/bilder/banner.png)

[![Version](https://img.shields.io/github/v/release/Defcell/AniWorld-app?include_prereleases&label=Version)](https://github.com/Defcell/AniWorld-app/releases)
![Plattformen](https://img.shields.io/badge/Plattformen-TV%20%26%20Android-1f6feb)
[![Issues](https://img.shields.io/github/issues/Defcell/AniWorld-app)](https://github.com/Defcell/AniWorld-app/issues)
[![Stars](https://img.shields.io/github/stars/Defcell/AniWorld-app)](https://github.com/Defcell/AniWorld-app/stargazers)

AniWorld auf **Fire TV, Android TV und Android-Handys**. Mit Bedienung per Fernbedienung oder Touch, Vollbildunterstützung und Werbefilter.

[Downloads](#downloads) · [Installation](#installation) · [Funktionen](#funktionen) · [Hilfe](#hilfe)

## Installation

1. Wähle unter [GitHub Releases](https://github.com/Defcell/AniWorld-app/releases) die passende APK für dein Gerät.
2. Erlaube die Installation aus der verwendeten Quelle und installiere die APK.
3. Öffne **AniWorld**.

Auf Fire TV und Android TV kannst du die APK auch über ADB installieren. Die [Installationsanleitung](docs/installation.md) erklärt die Schritte und die Auswahl zwischen 32 und 64 Bit.

## Funktionen

- **TV:** Fernbedienungssteuerung mit dauerhaft aktivem Mauszeiger und drei Geschwindigkeiten.
- **Handy:** Touch-Bedienung im Hoch- und Querformat, Zurück und Start.
- **Werbefilter:** uBlock Origin in den GeckoView-Ausgaben, EasyList-Filter in der WebView-Ausgabe.
- **Vollbild:** Unterstützung für die Videoplayer der Website.

## Downloads

**Version 1.0.1** · [Alle Release-Dateien](https://github.com/Defcell/AniWorld-app/releases)

| Ausgabe | Voraussetzung | Grundlage | APK |
| --- | --- | --- | --- |
| [TV · 32 Bit](docs/apps/tv-32bit.md) | Fire OS 7+ oder Android TV 8+, 32-Bit-ARM-Unterstützung | GeckoView und uBlock Origin | `AniWorld-FireTV-32bit.apk` |
| [TV · 64 Bit](docs/apps/tv-64bit.md) | Fire OS 7+ oder Android TV 8+, 64-Bit-ARM-System | GeckoView und uBlock Origin | `AniWorld-FireTV-64bit.apk` |
| [TV · WebView](docs/apps/tv-webview.md) | Android 6+ oder entsprechendes Fire OS mit System-WebView | System-WebView und EasyList | `AniWorld-WebView.apk` |
| [Handy · 32 Bit](docs/apps/android-32bit.md) | Android 15+, Unterstützung für 32-Bit-ARM-Apps | GeckoView und uBlock Origin | `AniWorld-Android-32bit.apk` |
| [Handy · 64 Bit](docs/apps/android-64bit.md) | Android 15+, 64-Bit-ARM-System | GeckoView und uBlock Origin | `AniWorld-Android-64bit.apk` |

Ein 64-Bit-Prozessor bedeutet nicht automatisch, dass ein 64-Bit-System installiert ist. Fire-TV-Geräte mit Vega OS unterstützen diese Android-APKs nicht.

### TV-Ausgaben

| 32 Bit | 64 Bit | WebView |
| --- | --- | --- |
| [![TV · 32 Bit](docs/bilder/tv-32bit.png)](docs/apps/tv-32bit.md) | [![TV · 64 Bit](docs/bilder/tv-64bit.png)](docs/apps/tv-64bit.md) | [![TV · WebView](docs/bilder/tv-webview.png)](docs/apps/tv-webview.md) |

### Handy-Ausgaben

| 32 Bit | 64 Bit |
| --- | --- |
| [![Android · 32 Bit](docs/bilder/android-32bit.png)](docs/apps/android-32bit.md) | [![Android · 64 Bit](docs/bilder/android-64bit.png)](docs/apps/android-64bit.md) |

## Hilfe

Bei Problemen bitte ein [Issue erstellen](https://github.com/Defcell/AniWorld-app/issues/new/choose) und Gerätemodell, Systemversion sowie die verwendete App-Ausgabe angeben.

[Installation](docs/installation.md) · [Entwicklung](docs/entwicklung.md) · [Drittanbieter und Lizenzen](docs/drittanbieter.md)

Die App ist ein inoffizieller Client für die Live-Website. Internetverbindung erforderlich. Die Verfügbarkeit von Seiten und Videos hängt von externen Anbietern und dem Gerät ab.
