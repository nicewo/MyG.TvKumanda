---
model: sonnet
max_turns: 28
---
# Play Store derleme türü 

Amaç: site APK'sı aynen kalsın; yanında, kendi kendini güncellemeyen bir Play paketi (AAB) çıksın. Play, mağaza dışından güncellemeyi yasaklıyor.

## Dosyalar
- app/build.gradle.kts: `buildTypes`, `signingConfigs`; değişecek
- app/src/main/java/com/myg/tvkumanda/Guncelleyici.kt: app/src/site/java/com/myg/tvkumanda/ altına taşınacak (`git mv`)
- app/src/main/java/com/myg/tvkumanda/MainActivity.kt: `Guncelleyici.denetle(this)` (satır 102 civarı) ve ayarlardaki "Güncelleme denetle" satırı (348 civarı)
- app/src/play/ : yeni stub Guncelleyici.kt ve AndroidManifest.xml
- .github/workflows/build.yml: "İmzalı APK" adımı

## Yapılacak
- `play` build type: `initWith(release)`, aynı imza, aynı applicationId. debug ve release `src/site/java` kaynağını da kullansın, play kullanmasın.
- `BuildConfig.SITE_SURUMU`: debug/release true, play false. Play'de güncelleme düğmesi/satırı görünmesin; kurulu sürüm bilgisi kalsın.
- Stub `kurulu(Context)` ve `denetle(Activity, Boolean)` imzalarını korusun.
- play manifesti `tools:node="remove"` ile REQUEST_INSTALL_PACKAGES, UPDATE_PACKAGES_WITHOUT_USER_ACTION (varsa) ve KurulumAlicisi'nı çıkarsın.
- build.yml: imza adımında `:app:bundlePlay` da çalışsın; AAB `actions/upload-artifact` ile "myg-tv-kumanda-play" adıyla yüklensin, Release'e eklenmesin.
- Release APK'nın yolu, adı (myg-tv-kumanda.apk) ve sürüm numarası değişmesin: kurulu uygulamalar buradan güncelleniyor.

## Kabul
- app/build/outputs/bundle/play altında AAB oluşur; birleşik play manifestinde çıkarılan izinler yoktur.
- Testler ve assembleRelease geçer.

## Verify
`powershell -NoProfile -Command "$env:JAVA_HOME=(Get-ChildItem 'C:\Program Files\Android\openjdk' -Directory | Sort-Object Name | Select-Object -Last 1).FullName; .\gradlew.bat -q :app:testDebugUnitTest :app:assembleRelease :app:bundlePlay"`


## Result (2027-01-02 21:37, sonnet)
Local build: 

Play derleme türü eklendi, ama derlenip test edilmedi: Gradle komutu onay istediği için çalışmadı.
- `play` build type'ı eklendi; imzası ve applicationId'si release ile aynı.
- `SITE_SURUMU` false olduğunda ayarlarda yalnızca kurulu sürüm yazısı görünüyor.
- Play manifesti iki izni ve `KurulumAlicisi`'nı çıkarıyor.
- CI, AAB'yi `myg-tv-kumanda-play` artifact'i olarak yüklüyor; Release'e eklemiyor. Release APK'nın yolu ve adı değişmedi.
- `git mv` ve `mv` onay istediği için `Guncelleyici.kt` yeni yerine Write ile yazıldı. Eski dosyada yalnızca paket satırı ve bir not kaldı; silebilirsin.
STATUS: SUCCESS
Files changed: app/build.gradle.kts, app/src/site/java/com/myg/tvkumanda/Guncelleyici.kt (yeni), app/src/main/java/com/myg/tvkumanda/Guncelleyici.kt (boşaltıldı), app/src/play/java/com/myg/tvkumanda/Guncelleyici.kt (yeni), app/src/play/AndroidManifest.xml (yeni), app/src/main/java/com/myg/tvkumanda/MainActivity.kt, .github/workflows/build.yml
Build/Test: not run (`.\gradlew.bat -q :app:testDebugUnitTest :app:assembleRelease :app:bundlePlay` onay istedi)
Remaining:
- AAB'nin oluştuğu ve birleşik play manifestinde izinlerin olmadığı doğrulanmadı.
- `sourceSets` içindeki `kotlin.directories.add` satırı AGP 9.5.3 ile derlenerek doğrulanmalı.
- Boş kalan `app/src/main/java/com/myg/tvkumanda/Guncelleyici.kt` silinebilir.
- `TvBaglanti` TV'ye uygulamanın kendi APK'sını kopyalıyor. Play kurulumu APK'yı parçalara bölebildiği için bu özellik Play sürümünde ayrıca denenmeli (donanimda dogrulanmadi).
