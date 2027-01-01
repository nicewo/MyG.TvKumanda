---
model: sonnet
max_turns: 30
---
# Telefondan yazı: TV alıcısı (1/2)

Amaç: Alıcı, telefondan gelen Türkçe metni TV'de odaktaki kutuya yapıştırsın.

## Dosyalar
- app/src/main/java/com/myg/tvkumanda/Sunucu.java: `hizmet()` döngüsü, değişecek
- app/src/main/java/com/myg/tvkumanda/Hid.kt: `yaz()`, `gonder()`, `soket`, değişecek
- app/src/main/java/com/myg/tvkumanda/Metin.kt: yeni
- app/src/test/java/com/myg/tvkumanda/MetinTest.kt: yeni

## Yapılacak
- Çerçeve `[uzunluk 1 bayt][tür][veri]`; tür 1-4 HID raporudur. Yeni tür `0xF0` = UTF-8 metin parçası, `0xF1` = metin bitti.
- Metin.kt: `fun parcala(s: String): List<ByteArray>`; parça en çok 240 bayt, UTF-8 karakter ortadan bölünmez, toplam en çok 4000 bayt.
- Hid.kt: `fun metin(s: String)`; yalnız Wi-Fi bağlıyken `gonderici` üzerinden yollar.
- Sunucu app_process ile shell yetkisinde çalışır, Context yok. Panoya yazma: `ServiceManager.getService("clipboard")` + yansıma ile `IClipboard.setPrimaryClip` (Android 14: ClipData, "com.android.shell", null, 0, 0; eski imzaları da dene). Sonra `KEYCODE_PASTE` (279): `new ProcessBuilder("input","keyevent","279")`.
- Metin günlüğe yazılmaz. Hata oturumu düşürmez.

## Kabul
- MetinTest: Türkçe harf, emoji, 4000 bayt sınırı.
- HID raporları eskisi gibi çalışır.

## Verify
`powershell -NoProfile -Command "$env:JAVA_HOME=(Get-ChildItem 'C:\Program Files\Android\openjdk' -Directory | Sort-Object Name | Select-Object -Last 1).FullName; .\gradlew.bat -q :app:testDebugUnitTest :app:assembleRelease"`
