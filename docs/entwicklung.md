# Entwicklung


```text
app/src/
  main/       Gemeinsame Ressourcen, TV-WebView und Filter
  gecko/      Gemeinsamer GeckoView-Code und Browser-Erweiterungen
  firetv32/   Launcher-Konfiguration für den armeabi-v7a-TV-Build
  firetv64/   Launcher-Konfiguration für den arm64-v8a-TV-Build
  webview/    Launcher-Konfiguration für die WebView-Ausgabe
  mobile/     Gemeinsame Ressourcen beider Smartphone-Builds
app/build.gradle
build.gradle
settings.gradle
gradle/wrapper/
gradlew
gradlew.bat
tests/
```

## Bauen

Vorausgesetzt sind JDK 21, Android SDK Platform 37.2 und Build-Tools 37.0.0. Setze `JAVA_HOME` und `ANDROID_HOME` für deine Installation. Beide Smartphone-Ausgaben haben Android 15 / API 35 als Mindestversion und API 37 als Zielversion. `AniWorld-Android-armeabi-v7a.apk` enthält armeabi-v7a, `AniWorld-Android-arm64-v8a.apk` enthält arm64-v8a.

```sh
./gradlew :app:assembleFiretv32Debug
./gradlew :app:assembleFiretv64Debug
./gradlew :app:assembleWebviewDebug
./gradlew :app:assembleMobile32Debug
./gradlew :app:assembleMobile64Debug
```

Unter Windows verwende `gradlew.bat`. Die APKs liegen jeweils in `app/build/outputs/apk/VARIANTE/debug/`. Die Debug-Builds werden mit dem Android-Debug-Schlüssel des Build-Rechners signiert. Für dauerhaft aktualisierbare veröffentlichte Builds verwende einen eigenen, gesicherten Signaturschlüssel.

Die Android-Codeprüfung läuft über die entsprechenden Aufgaben `lintFiretv32Debug`, `lintFiretv64Debug`, `lintWebviewDebug`, `lintMobile32Debug` und `lintMobile64Debug`.

## Updates

Ab Version 1.0.2 prüft die App veröffentlichte GitHub-Releases. Ein Release benötigt zusätzlich zu den fünf APKs die Datei `AniWorld-update.json`. Sie enthält Versionscode, Paketname, Ausgabe, Mindestversion von Android, Downloadadresse, Dateigröße und SHA-256-Prüfsumme. Der Updater prüft außerdem die APK-Signatur und die in der APK gespeicherte Ausgabe. Alle späteren Updates müssen mit dem bisherigen Schlüssel signiert sein.

Die Manifestdatei wird aus den fertigen APKs erzeugt:

```sh
python tools/create_update_manifest.py /pfad/zu/den/apks --tag v1.0.2 --aapt "$ANDROID_HOME/build-tools/37.0.0/aapt" --notes "Update-Hinweise und neue Smartphone-Navigation"
```

Die Update-Prüfung lädt keine APK automatisch herunter. Erst „Installieren“ startet den Download; die abschließende Installation bestätigt der Nutzer im Android-Paketinstaller. Bereits vorhandene Versionen ohne Update-Prüfung müssen einmal manuell aktualisiert werden.
