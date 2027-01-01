---
model: sonnet
max_turns: 25
---
# Telefondan Orbit'e adres gönder

Amaç: Tarayıcıda Paylaş ile bağlantı TV'de MYG Orbit'te açılsın.

## Dosyalar
- app/src/main/java/com/myg/tvkumanda/Sunucu.java: `hizmet()`
- app/src/main/java/com/myg/tvkumanda/Hid.kt: `adres(url)` ekle
- app/src/main/java/com/myg/tvkumanda/MainActivity.kt: `onCreate`, `onNewIntent`
- app/src/main/AndroidManifest.xml: MainActivity

## Yapılacak
- Manifest: `ACTION_SEND` `text/plain` süzgeci. Gelen metinden ilk http/https adresi alınır, "TV'de açılsın mı?" diye sorulur.
- Yeni çerçeve `0xF3` = adres parçası, `0xF4` = bitti (en çok 2000 bayt, parça en çok 240 bayt).
- Alıcı yalnız http/https şemasını kabul eder; kabuksuz `ProcessBuilder("am","start","-n","com.mygtech.orbit/.MainActivity","-a","android.intent.action.VIEW","-d",adres)`.
- Bağlı değilse adres bekletilir, bağlanınca gönderilir.

## Kabul
- http/https dışındaki adres reddedilir.

## Verify
`powershell -NoProfile -Command "$env:JAVA_HOME=(Get-ChildItem 'C:\Program Files\Android\openjdk' -Directory | Sort-Object Name | Select-Object -Last 1).FullName; .\gradlew.bat -q :app:testDebugUnitTest :app:assembleRelease"`
