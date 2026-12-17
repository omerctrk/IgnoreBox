# IgnoreBox 0.1.5 geliştirme notları

Bu dal, [0.1.2 kaynak kodu](https://github.com/omerctrk/IgnoreBox/tree/2d92dc5820ed93e0c425f6dcc79bd00d42f5d54c) üzerinden geliştirildi. Amaç, YouTube Shorts açılırken kullanıcı kaydırdığında korumanın takılmasını önlemek ve başarısız müdahaleleri ölçebilmek.

## Neler değişti?

| Aşama | Değişiklik |
| --- | --- |
| 0.1.3 | Kalıcı engelleme bayrağını kaldırdık. Başarısız tıklama ve zaman aşımından sonra kontrollü tekrar denemesi ekledik. |
| 0.1.4 | Son 50 işlemi, sonuç dağılımını ve süreleri gösteren tanılama ekranını ekledik. Kullanıcı raporu metin dosyasına kaydedebilir veya yerel kayıtları temizleyebilir. |
| 0.1.5 | Shorts sekmesi açılırken erken tıklamayı erteledik. Sekmeler geçici olarak kaybolduğunda ekranı yeniden kontrol ediyoruz. Beş giriş yolu için cihaz test aracı ve yeni birim testleri ekledik. |

Uygulama yeni Android izni istemiyor. Tanılama kayıtlarında video başlığı, bağlantı veya ekran metni tutulmuyor. Dışa aktarılan raporda işlem zamanları yer alıyor.

## Kaydırma hatası nasıl oluşuyordu?

Galaxy A55 üzerinde Shorts açılırken hemen yukarı kaydırınca bazen oynatıcı hazır olmadan Ana Sayfa düğmesine basılıyordu. Ardından sekmeler kayboluyor ve servis ekranı UNKNOWN olarak sınıflandırıyordu. Bu durumda uygulama tıklayabileceği bir hedef bulamıyordu.

Seçili Shorts sekmesi algılandığında ilk müdahale için en az 320 ms bekleniyor. Kaydırma olayından sonra 180 ms sakinleşme süresi uygulanıyor. Servis geçiş sırasında 3,2 saniyeye kadar yeni ekran verisi bekleyebiliyor. Bu sürelerin bir kısmı çakışabilir. Ana sayfada da görülen reel_time_bar tek başına tıklama başlatmıyor.

İlk başarısızlıkta 350 ms sonra yeniden kontrol yapılıyor. İkinci başarısızlıktan sonra yeni bir girişim için en az 3 saniye ve yeni bir olay gerekiyor. Ana sayfa düğmesi geri gelmezse Shorts açık kalabilir. Uygulama sistemin Geri tuşuna basmıyor.

## Nasıl doğruladık?

[Derleme](../../README.md#derleme) ve [telefona kurulum](../../README.md#telefona-kurulum) adımlarından sonra proje kökünde çalıştırılabilecek kontroller aşağıda.

```powershell
.\gradlew.bat assembleDebug testDebugUnitTest lintDebug
python tools/ignorebox_test.py selftest
python tools/ignorebox_test.py check
```

İlk iki komut için telefon gerekmez. Son komut için USB hata ayıklama yetkisi verilmiş bir cihaz, kurulu 0.1.5 debug sürümü ve açık koruma gerekir. Senaryo adımları [cihaz testi kılavuzunda](../../tools/TESTLER.md) bulunuyor.

- 31 JVM testi ve test aracının 10 kontrolü geçti. 0.1.2 sürümünde 17 JVM testi vardı.
- Android Lint 0 hata ve 3 uyarı bildirdi. İki eklenti güncellemesi ve Android 12 öncesi yedekleme yapılandırması bu dalda değiştirilmedi.
- Galaxy A55, Türkçe YouTube 21.47.483 üzerinde son doğrulama serisinde 16 girişin tamamında ana sayfa ve sayaç birlikte doğrulandı.

| Senaryo | Başarılı tur | Ortalama müdahale süresi |
| --- | --- | --- |
| Açılışta yukarı kaydırma | 10/10 | 525 ms |
| Hızlı çift dokunma | 3/3 | 394 ms |
| Ana sayfa önerisi | 1/1 | 341 ms |
| Arama sonucu | 1/1 | 350 ms |
| Harici Android ACTION_VIEW bağlantısı | 1/1 | 464 ms |

Süreler müdahale kararından ana sayfa doğrulamasına kadar ölçüldü. İlk dokunuş ile karar arasındaki süre dahil edilmedi. Harici bağlantı testi doğrudan YouTube uygulamasını hedefledi.

0.1.4 sürümünde kaydırma 9/10 sonuçlanmıştı. Ara derlemelerde de hata tekrarlandı. Son seriden önce bir turda sayaç arttı ancak ekran ilk okumada doğrulanamadı. Bu tur tabloya dahil edilmedi. Test aracı artık gerekirse ikinci bir ekran okuması yapıyor.

## Açık kalan işler

- Farklı cihazlarda, İngilizce arayüzde ve yeni YouTube sürümlerinde aynı testleri tekrarlamak.
- Normal video, tam ekran ve uzun kullanımda pil tüketimini yeniden kontrol etmek.
- 0.1.4 elle kurulurken görülen Play Protect uyarısını ayrıca değerlendirmek. 0.1.5 cihaz testi ADB üzerinden yapıldı.

## Kodda nereden başlamalı?

- [Policy.kt](../../app/src/main/java/dev/ignorebox/Policy.kt) ekran sınıflandırmasını, bekleme ve tekrar kurallarını içeriyor.
- [GuardService.kt](../../app/src/main/java/dev/ignorebox/GuardService.kt) görünür öğeleri inceliyor ve hedefi yeniden doğruluyor.
- [Diagnostics.kt](../../app/src/main/java/dev/ignorebox/Diagnostics.kt) sayaçları ve kayıt geçmişini yönetiyor.
- [JVM testleri](../../app/src/test/java/dev/ignorebox/) ekran sinyalleri ve müdahale kararlarını örnek verilerle sınar.
