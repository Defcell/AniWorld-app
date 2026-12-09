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

### Größenoptimierte Testversionen

Für einen separaten arm64-v8a-Testbuild mit R8-Codeoptimierung und Entfernung ungenutzter Ressourcen:

```sh
./gradlew -PcompactMobile64=true :app:assembleMobile64Compact :app:lintMobile64Compact
```

Mit `-PcompactApps=true` werden optimierte Testbuilds für alle fünf Ausgaben verfügbar:

```sh
./gradlew -PcompactApps=true :app:assembleFiretv32Compact :app:lintFiretv32Compact
./gradlew -PcompactApps=true :app:assembleFiretv64Compact :app:lintFiretv64Compact
./gradlew -PcompactApps=true :app:assembleWebviewCompact :app:lintWebviewCompact
./gradlew -PcompactApps=true :app:assembleMobile32Compact :app:lintMobile32Compact
./gradlew -PcompactApps=true :app:assembleMobile64Compact :app:lintMobile64Compact
```

Die APKs liegen jeweils unter `app/build/outputs/apk/VARIANTE/compact/`. Die optionalen Builds verwenden dieselbe App-ID und Version sowie den lokalen Debug-Schlüssel. Die normalen Builds bleiben unverändert. GeckoViews mitgelieferte Regeln schützen die benötigten Java-/JNI-Schnittstellen; Browser-Engine, Codecs und Werbefilter werden beibehalten. Vor einer Veröffentlichung müssen die optimierten APKs auf passenden Geräten getestet werden. Die R8-Zuordnungen für Fehlerberichte liegen unter `app/build/outputs/mapping/VARIANTECompact/`.

Weitere Testbuilds und die spätere Veröffentlichung benötigen einen höheren `versionCode`, damit sie auch über bereits installierte Testversionen aktualisiert werden können. Der sichtbare `versionName` kann dabei gleich bleiben.

## Updates

Ab Version 1.0.2 prüft die App veröffentlichte GitHub-Releases. Ein Release benötigt zusätzlich zu den fünf APKs die Datei `AniWorld-update.json`. Sie enthält Versionscode, Paketname, Ausgabe, Mindestversion von Android, Downloadadresse, Dateigröße und SHA-256-Prüfsumme. Der Updater prüft außerdem die APK-Signatur und die in der APK gespeicherte Ausgabe. Alle späteren Updates müssen mit dem bisherigen Schlüssel signiert sein.

Die Manifestdatei wird aus den fertigen APKs erzeugt:

```sh
python tools/create_update_manifest.py /pfad/zu/den/apks --tag v1.0.2 --aapt "$ANDROID_HOME/build-tools/37.0.0/aapt" --notes "Update-Hinweise und Verbesserungen"
```

Die Update-Prüfung lädt keine APK automatisch herunter. Erst „Installieren“ startet den Download; die abschließende Installation bestätigt der Nutzer im Android-Paketinstaller. Bereits vorhandene Versionen ohne Update-Prüfung müssen einmal manuell aktualisiert werden.
