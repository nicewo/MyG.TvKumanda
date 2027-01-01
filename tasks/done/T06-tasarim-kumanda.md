---
model: sonnet
max_turns: 28
---
# Tasarım: kumanda ekranı (1/2)

Amaç: Kumanda ekranı şık ve tek elle kullanılır olsun.

## Dosyalar
- app/src/main/java/com/myg/tvkumanda/MainActivity.kt: `kumanda()`, `basili()`, `dugme()`, `kutu()`
- app/src/main/java/com/myg/tvkumanda/Gorunum.kt: yeni, çizim sınıfları

## Yapılacak
- Zemin koyu antrasit #14171C, vurgu elektrik mavisi #1E90FF ve turuncu #FF7A1A.
- Yuvarlak yön tuşu halkası, ortada OK; ses dikey çubuk; geri, ana ekran, sessiz, oynat simgeleri vektör çizim. Güç düğmesi küçük ve yanlış basılmayacak yerde.
- Basınca hafif küçülme ve titreşim. TalkBack için her düğmeye `contentDescription`.
- Üstte bağlantı durumu renkli nokta + yazı.

## Kabul
- Mevcut tüm tuşlar ve kısayol satırı çalışır.
- Küçük ekranda (360dp) taşma yok.

## Verify
`powershell -NoProfile -Command "$env:JAVA_HOME=(Get-ChildItem 'C:\Program Files\Android\openjdk' -Directory | Sort-Object Name | Select-Object -Last 1).FullName; .\gradlew.bat -q :app:testDebugUnitTest :app:assembleRelease"`
