# Installation


Lade die passende APK aus den GitHub Releases oder dem bereitgestellten Downloadordner herunter.

- Auf dem Smartphone öffnest du die APK und erlaubst dem verwendeten Browser oder Dateimanager bei Bedarf **Unbekannte Apps installieren**.
- Auf Fire TV und Android TV kannst du über ADB installieren. Verbinde Computer und Fernseher mit demselben Netzwerk, aktiviere auf dem Fernseher ADB-Debugging und bestätige die Verbindungsanfrage.

```sh
adb connect GERAETE_IP:5555
adb install -r AniWorld-FireTV-armeabi-v7a.apk
```

Für die anderen Ausgaben verwende den jeweiligen Dateinamen. `adb shell getprop ro.product.cpu.abilist` zeigt die unterstützten ABIs. Wähle die APK mit `armeabi-v7a` oder `arm64-v8a` passend zur Ausgabe des Geräts. Die WebView-Ausgabe ist universell für unterstützte Geräte. Vega-OS-Geräte können Android-APKs nicht installieren.

`Requested internal only, but not enough space` bedeutet, dass interner Speicher für die Installation fehlt. Neben der APK benötigen temporäre Installationsdateien und entpackte Browserbibliotheken Platz. Unter **Einstellungen → Anwendungen → Installierte Apps verwalten** kannst du nicht benötigte Apps entfernen oder deren Cache leeren.

[Amazon-Anleitung zur ADB-Verbindung](https://developer.amazon.com/docs/fire-tv/connecting-adb-to-device)

