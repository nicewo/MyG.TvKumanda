# MyG TV Kumanda

Android telefonu Vestel Android TV için kumanda, hava faresi ve jiroskoplu oyun koluna çevirir.

- **Kumanda:** yön halkası, ses, oynatma, TV'deki uygulamalara kısayollar. Aç/kapat tuşuna basılı tutulur.
- **TV'ye yaz:** telefonda yazılan, TV'deki kutuya anında geçer (Türkçe harfler dahil). TV'de yazı alanı açılınca klavye kendiliğinden gelir.
- **Fare:** dokunmatik yüzey (iki parmak kaydırma, basılı tutup sürükleme) ve hava faresi. Yüzeyin sağ kenarındaki şeritte tek parmakla (başparmak) sayfa kaydırılır: parmak aşağı, sayfa aşağı; hızlı bırakınca kısa süre kaymaya devam eder. Ayarlardan kapatılabilir.
- **Oyun:** yarış (direksiyon, analog gaz/fren) ve çift çubuklu kol.
- **Paylaş > TV'de aç:** telefondaki bağlantı TV'de MYG Orbit'te açılır.

## Yollar
- **Wi-Fi (varsayılan):** Telefon, TV'ye ağ üzerinden ADB (5555) ile bağlanır, kendi APK'sindeki `Sunucu` sınıfını `app_process` ile başlatır. `Sunucu` `/dev/uhid` ile sanal klavye+fare+kol açar. Raporlar her telefon için ayrı boş bir TCP portundan, her oturumda yeni üretilen anahtarla gider. Ölçülen ek gecikme ort. 2-6 ms.
- **Bluetooth (yedek):** `BluetoothHidDevice`. Hat boşta 450 ms aralıklı sniff moduna geçtiği için tuşlar gecikir; uygulamadan engellenemiyor.

## Gerekenler
- TV'de geliştirici seçeneklerinde ağ üzerinden hata ayıklama açık olmalı. İlk kurulum:
  1. TV ile telefon aynı ağda olsun.
  2. TV'de Ayarlar > Cihaz Tercihleri > Hakkında > Derleme numarası üstüne 7 kez bas.
  3. Geliştirici seçenekleri içinde USB/ağ hata ayıklamayı aç.
  4. Bağlanırken TV'de çıkan onay penceresinde izin ver.

  Menü adları TV'ye göre değişebilir; bazı TV'lerde 5555 ağ bağlantısı hiç olmayabilir. Yalnız tanıdığın cihazı onayla, portu internete açma, işin bitince hata ayıklamayı kapatabilirsin.
- TV kendiliğinden bulunamazsa uygulamada bağlantı penceresinden "TV adresini elle gir" (yalnız yerel ağ IPv4). Aynı yerdeki "Nasıl bağlanırım?" bu adımları gösterir.
- TV eşleşmiş telefondan gelen HID bağlantısını reddederse (`Reject unexpected incoming HID Connection`) `tvbagla` bir kez TV'ye kurulup çalıştırılır:
  `adb shell am instrument -w --no-hidden-api-checks -e mac TELEFON_BT_MAC com.myg.tvbagla/.Bagla`

## Uyuyan TV'yi açma (Wake-on-LAN)
Wi-Fi modunda aç/kapat tuşu basılı tutulduğunda TV uykudaysa ağdan uyandırma paketi gönderilir (TV Ethernet ile bağlı olmalı). Önce TV açıkken bir kez bağlanmak gerekir; MAC adresi o sırada kaydedilir.
- TV'nin Wake-on-LAN / ağ beklemesi desteği olmalı ve ayarlardan açık olmalı.
- Fişten çekili TV açılmaz.

## Derleme
`kur.ps1` derler ve kablosuz ADB'deki telefona kurar.
Gecikme ölçümü: `am start -n com.myg.tvkumanda/.MainActivity --es test olc` + TV'de `getevent -lt`.

`main`'e gönderilen her değişiklik GitHub Actions'ta derlenip imzalanır ve Release olarak yayınlanır; uygulama açılışta yeni sürümü sorar.

## Güvenlik
- Yazılan metin günlüğe kaydedilmez. Türkçe harfler TV panosu üzerinden yapıştırılır, son parça panoda kalabilir.
- TV'de ağ üzerinden hata ayıklama açık olduğunda yalnızca TV ekranında onayladığın cihazlar bağlanabilir. Tanımadığın cihazı onaylama, portu internete açma.
- Alıcı yalnızca uygulama bağlıyken çalışır, her oturumda yeni rastgele anahtar ister. Trafik şifreli değildir; güvendiğin ev ağında kullan.
- `tvtus`: TV'ye kurulan erişilebilirlik hizmeti; yalnızca EXIT (KEYCODE_TV) tuşunu ana ekrana çevirir, kayıt tutmaz, internet izni yoktur.
