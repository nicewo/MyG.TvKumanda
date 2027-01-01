---
model: sonnet
max_turns: 25
---
# Tasarım: fare ve oyun ekranı (2/2)

Amaç: Fare ve oyun ekranı aynı görünüme gelsin.

## Dosyalar
- app/src/main/java/com/myg/tvkumanda/MainActivity.kt: `fare()`, `oyun()`, üst sekmeler
- app/src/main/java/com/myg/tvkumanda/Gorunum.kt: önceki işteki çizimler, kullan
- app/src/main/res/drawable/ikon.xml: yalnız bak

## Yapılacak
- Renkler: #14171C, #1E90FF, #FF7A1A. Üst sekmelerde seçili olan belirgin.
- Oyun: gaz ve fren dik pedal görünümünde, A/B/X/Y baklava dizilimi, ortada dönen direksiyon göstergesi.
- Fare: geniş dokunma alanı, altta "Hava faresi" büyük düğme.

## Kabul
- Çoklu dokunma (gaz + A) bozulmaz.
- Hassasiyet ayarları erişilir kalır.

## Verify
`powershell -NoProfile -Command "$env:JAVA_HOME=(Get-ChildItem 'C:\Program Files\Android\openjdk' -Directory | Sort-Object Name | Select-Object -Last 1).FullName; .\gradlew.bat -q :app:testDebugUnitTest :app:assembleRelease"`
