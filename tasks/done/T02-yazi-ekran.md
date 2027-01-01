---
model: sonnet
max_turns: 20
---
# Telefondan yazı: ekran (2/2)

Amaç: Kumanda ekranına klavye düğmesi ekle.

## Dosyalar
- app/src/main/java/com/myg/tvkumanda/MainActivity.kt: `kumanda()`, `yolSec()`; değişecek
- app/src/main/java/com/myg/tvkumanda/Hid.kt: `metin(s)`, `tus(kod)`, `hazir`; yalnız bak

## Yapılacak
- Kumanda ekranına "⌨ Yaz" düğmesi. Basınca metin kutulu pencere açılır, telefon klavyesi hemen çıkar.
- "Gönder" `hid.metin(...)` çağırır. "Gönder ve ara" ardından `hid.tus(0x28)` basıp `hid.tus(0)` ile bırakır.
- Wi-Fi bağlı değilse "Yazı için Wi-Fi bağlantısı gerekli" mesajı.

## Kabul
- Diğer düğmelerin yeri ve işlevi bozulmaz.

## Verify
`powershell -NoProfile -Command "$env:JAVA_HOME=(Get-ChildItem 'C:\Program Files\Android\openjdk' -Directory | Sort-Object Name | Select-Object -Last 1).FullName; .\gradlew.bat -q :app:testDebugUnitTest :app:assembleRelease"`
