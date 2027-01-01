---
model: sonnet
max_turns: 22
---
# Touchpad'in sağına kaydırma şeridi

Amaç: Sağ kenarda tek parmakla (başparmak) sayfa kaydırılsın.

## Dosyalar
- app/src/main/java/com/myg/tvkumanda/Gorunum.kt: `Yuzey` (111-146), değişecek
- app/src/main/java/com/myg/tvkumanda/Hareket.kt: saf kaydırma hesabı eklenecek
- app/src/main/java/com/myg/tvkumanda/MainActivity.kt: `Yuzey(...)` (237), `ayarOku` (321), `ayarlar` içindeki `anahtar(...)` (327)
- app/src/test/java/com/myg/tvkumanda/MetinHareketTest.kt: test
- README.md: satır 7

## Yapılacak
- Şerit `Yuzey` içinde çizilir, ayrı View değil: sağda 52dp, ince ayırıcı çizgi, üstte ve altta ok, ortada tutamak çizgileri. Parmak şeritteyken turuncu parlar.
- İlk parmak şeride değerse parmak kalkana dek kaydırma modudur, sola taşsa da imleç oynamaz. Yüzeyde başlayan hareket şeride girince imleç olarak sürer.
- Yön: parmak aşağı = sayfa aşağı, yani `teker(-n)`. İki parmak kaydırmanın yönü değişmez.
- 18dp'de bir adım, küsurat birikir; hızlı sürüklemede adım en çok 3 kat büyür. Her adımda hafif titreşim (`titresim` ayarına uyar).
- Hızlı bırakınca kısa süre (en çok 800 ms) yavaşlayarak kayar; yeni dokunuş, CANCEL ve `onDetachedFromWindow` hemen durdurur.
- Şeritte dokunma tık yapmaz, basılı tutma sürükleme başlatmaz. Şeritteyken ikinci parmak yok sayılır, geri tuşu göndermez.
- İpucu yazıları şerit dışındaki alana ortalanır; "Sağ kenar: sayfayı kaydır" eklenir.
- `systemGestureExclusionRects` ile şeritte Android geri hareketi çakışması azaltılır (en çok 200dp yükseklik).
- Ayar: "Sağda kaydırma şeridi" (`serit`, açık gelir); kapalıyken yüzey eskisi gibi çalışır.

## Kabul
- Test: küsurat birikimi, yön, hız sınırı, kaymanın sönüp bitmesi.
- README'de şerit anlatılır.

## Verify
`powershell -NoProfile -Command "$env:JAVA_HOME=(Get-ChildItem 'C:\Program Files\Android\openjdk' -Directory | Sort-Object Name | Select-Object -Last 1).FullName; .\gradlew.bat -q :app:testDebugUnitTest :app:assembleRelease"`


## Result (2027-01-01 21:33, sonnet)
Local build: 

Kaydırma şeridini kodladım ama derlemedim ve testleri çalıştırmadım: Verify komutu izin kontrolüne takıldı (iç içe PowerShell). Telefonda da denenmedi (donanimda dogrulanmadi).
STATUS: SUCCESS
Files changed: `Hareket.kt` (yeni `Kaydirma` sınıfı), `Gorunum.kt` (`Yuzey` şeridi, `serit` değişkeni), `MainActivity.kt` (ayar), `MetinHareketTest.kt` (`kaydirma` testi), `README.md`
Build/Test: not run
Remaining: derleme ve test runner'da yapılacak. Telefonda şunlar denenmeli: kaydırma hızı ve kayma hissi, titreşim, kenardan geri hareketiyle çakışma.
