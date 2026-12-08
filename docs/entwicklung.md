# Entwicklung


```text
app/src/
  main/       Gemeinsame Ressourcen, TV-WebView und Filter
  gecko/      Gemeinsamer GeckoView-Code, uBlock Origin und Browser-Erweiterung
  firetv32/   Launcher-Konfiguration für den 32-Bit-TV-Build
  firetv64/   Launcher-Konfiguration für den 64-Bit-TV-Build
  webview/    Launcher-Konfiguration für die WebView-Ausgabe
  mobile/     Gemeinsame Ressourcen beider Handy-Builds
app/build.gradle
build.gradle
settings.gradle
gradle/wrapper/
gradlew
gradlew.bat
tests/
```

## Bauen

Vorausgesetzt sind JDK 21, Android SDK Platform 37.2 und Build-Tools 37.0.0. Setze `JAVA_HOME` und `ANDROID_HOME` für deine Installation. Beide Handy-Ausgaben haben Android 15 / API 35 als Mindestversion und API 37 als Zielversion. `AniWorld-Android-32bit.apk` enthält ARMv7, `AniWorld-Android-64bit.apk` enthält ARM64.

```sh
./gradlew :app:assembleFiretv32Debug
./gradlew :app:assembleFiretv64Debug
./gradlew :app:assembleWebviewDebug
./gradlew :app:assembleMobile32Debug
./gradlew :app:assembleMobile64Debug
```

Unter Windows verwende `gradlew.bat`. Die APKs liegen jeweils in `app/build/outputs/apk/VARIANTE/debug/`. Die Debug-Builds werden mit dem Android-Debug-Schlüssel des Build-Rechners signiert. Für dauerhaft aktualisierbare veröffentlichte Builds verwende einen eigenen, gesicherten Signaturschlüssel.

Die Android-Codeprüfung läuft über die entsprechenden Aufgaben `lintFiretv32Debug`, `lintFiretv64Debug`, `lintWebviewDebug`, `lintMobile32Debug` und `lintMobile64Debug`.

