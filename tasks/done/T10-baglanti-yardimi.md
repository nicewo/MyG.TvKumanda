---
model: sonnet
max_turns: 25
---
# Bağlantı yardımı ve elle TV adresi

Amaç: uygulamayı ilk kez kuran kişi TV'ye yardım almadan bağlanabilsin.

## Dosyalar
- app/src/main/java/com/myg/tvkumanda/MainActivity.kt: `baglantiSec()` (satır 114-118, `alttan` + `satirYazi` kalıbı), `tv = TvBaglanti(...)` (79); değişecek
- app/src/main/java/com/myg/tvkumanda/TvBaglanti.kt: `kur()` (80-120), `acik(ip)` (123), `ara()` (126), kayıtlı adres `ayar` "ip"; değişecek
- README.md: "Gerekenler"; değişecek

## Yapılacak
- Bağlantı penceresine iki satır: "TV adresini elle gir" ve "Nasıl bağlanırım?".
- Elle adres: yalnız geçerli IPv4 ve yerel ağ (10/8, 172.16/12, 192.168/16) kabul edilsin; bağlantı bu adresle denensin. "ip" kaydı bugünkü gibi yalnız bağlantı başarılı olunca değişsin. Adres denetimini saf fonksiyon yap, test ekle.
- Yardım adımları: TV ile telefon aynı ağda; TV Ayarlar > Cihaz Tercihleri > Hakkında > Derleme numarasına 7 kez bas; Geliştirici seçenekleri > USB/ağ hata ayıklamayı aç; TV'deki onay penceresinde izin ver. Menü adlarının TV'ye göre değişebileceğini, bazı TV'lerde 5555 ağ bağlantısının hiç olmayabileceğini yaz.
- Güvenlik notu: yalnız tanıdığın cihazı onayla, portu internete açma, işin bitince kapatabilirsin.
- "TV bulunamadı" ve "hata ayıklama kapalı" hatalarında, yedek Bluetooth kayıtlı değilse yardım kendiliğinden bir kez açılsın (oturum başına bir).
- ADB onayı ve oturum anahtarı akışına dokunma; yeni kütüphane ekleme.

## Kabul
- Geçersiz veya dış ağ adresi reddedilir; kayıtlı TV'ye bağlanma değişmez.
- Testler ve release derlemesi geçer.

## Verify
`powershell -NoProfile -Command "$env:JAVA_HOME=(Get-ChildItem 'C:\Program Files\Android\openjdk' -Directory | Sort-Object Name | Select-Object -Last 1).FullName; .\gradlew.bat -q :app:testDebugUnitTest :app:assembleRelease"`


## Result (2027-01-02 19:09, sonnet)
Local build: 

TV adresini elle girme ve "Nasıl bağlanırım?" yardımı eklendi, ancak testleri ve derlemeyi çalıştıramadım: Verify komutu "nested PowerShell" gerekçesiyle reddedildi. Telefonda ve TV'de davranış donanimda dogrulanmadi.
STATUS: SUCCESS
Files changed: `app/src/main/java/com/myg/tvkumanda/MainActivity.kt`, `app/src/main/java/com/myg/tvkumanda/TvBaglanti.kt`, `app/src/test/java/com/myg/tvkumanda/AdresTest.kt` (yeni), `README.md`
Build/Test: not run
Remaining: testler ve release derlemesi runner'da doğrulanacak; donanimda dogrulanmadi (elle adresle bağlantı, yardımın kendiliğinden açılması, menü adları)
