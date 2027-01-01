---
model: sonnet
max_turns: 25
---
# Uygulama kısayolları

Amaç: Telefondan tek dokunuşla YouTube, Netflix, Orbit, Disney+, Prime, tabii açılsın.

## Dosyalar
- app/src/main/java/com/myg/tvkumanda/Sunucu.java: `hizmet()`, değişecek
- app/src/main/java/com/myg/tvkumanda/Hid.kt: `gonder()` yanına `uygulama(paket)`
- app/src/main/java/com/myg/tvkumanda/MainActivity.kt: `kumanda()`

## Yapılacak
- Yeni çerçeve türü `0xF2` = paket adı (ASCII). Alıcı yalnız `^[A-Za-z0-9_.]{3,120}$` kabul eder.
- Açma kabuksuz: `ProcessBuilder("monkey","-p",paket,"-c","android.intent.category.LEANBACK_LAUNCHER","1")`. Metin birleştirip kabuğa verme.
- Paketler: com.google.android.youtube.tv, com.netflix.ninja, com.mygtech.orbit, com.disney.disneyplus, com.amazon.amazonvideo.livingroom, com.trt.tabii.android.
- Kumanda ekranının altına yatay kayan kısayol satırı; logo çizme, yalnız yazı.

## Kabul
- Geçersiz paket adı yok sayılır, bağlantı düşmez.

## Verify
`powershell -NoProfile -Command "$env:JAVA_HOME=(Get-ChildItem 'C:\Program Files\Android\openjdk' -Directory | Sort-Object Name | Select-Object -Last 1).FullName; .\gradlew.bat -q :app:testDebugUnitTest :app:assembleRelease"`
