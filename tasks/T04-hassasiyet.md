---
model: sonnet
max_turns: 28
---
# Hassasiyet ve ortala

Amaç: Hava faresi ve direksiyon ayarlanabilsin.

## Dosyalar
- app/src/main/java/com/myg/tvkumanda/MainActivity.kt: `onSensorChanged()`, `fare()`, `oyun()`, `sensorAyarla()`
- app/src/main/java/com/myg/tvkumanda/Hareket.kt: yeni, saf hesap
- app/src/test/java/com/myg/tvkumanda/HareketTest.kt: yeni

## Yapılacak
- Hareket.kt: fare kazancı (şimdiki 1100 = %100, aralık %30-%250), ölü bölge 0,02 rad/s, üstel yumuşatma; direksiyon tam kırış açısı (şimdiki 45°, aralık 20-90°), merkez kaydırma.
- Fare ekranına hız kaydırıcısı ve "yönü ters çevir (yatay/dikey)". Oyun ekranına açı kaydırıcısı ve "Ortala" (o anki açı merkez olur).
- Ayarlar SharedPreferences "ayar" içinde kalır.

## Kabul
- HareketTest: sınırlar, ölü bölge, ortala.
- Varsayılan davranış bugünküyle aynı.

## Verify
`powershell -NoProfile -Command "$env:JAVA_HOME=(Get-ChildItem 'C:\Program Files\Android\openjdk' -Directory | Sort-Object Name | Select-Object -Last 1).FullName; .\gradlew.bat -q :app:testDebugUnitTest :app:assembleRelease"`
