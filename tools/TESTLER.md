# IgnoreBox 0.1.5 cihaz testleri

Windows PowerShell'de bu klasörde terminal aç. Python 3.10+ ve tek bir yetkili Android telefonu gerekir. Araç, deponun yanındaki sdk/platform-tools/adb.exe dosyasını otomatik bulur. Başka bir konumda adb.exe dosyasını PATH'e ekle veya $env:ADB değişkenine tam yolunu yaz.

    python ignorebox_test.py selftest
    python ignorebox_test.py check

İlk komut örnek verilerle çalışır. İkincisi telefondaki 0.1.5 debug sürümünü, erişilebilirlik bağlantısını, korumayı ve kayıtları kontrol eder.

## Her senaryoyu ayrı çalıştır

Telefon dikey, ekran açık ve kilitsiz olsun. Otomatik testler sırasında ekrana dokunma. Gerçek videolar açılabilir, ses duyulabilir, YouTube geçmişi ve IgnoreBox sayacı değişebilir.

1. YouTube ana sayfasını aç. Shorts sekmesine iki kez hızlı dokunmayı üç tur dene.

       python ignorebox_test.py rapid --repeat 3

2. YouTube ana sayfasını aç. Shorts sekmesine dokunduktan sonra yukarı kaydırarak sonraki videoya geçmeyi dene.

       python ignorebox_test.py swipe

3. YouTube ana sayfasında Shorts önerilerini görünür hâle getir. Komutu çalıştır ve SIMDI yazınca önerilerden tek bir Shorts seç.

       python ignorebox_test.py feed

4. YouTube arama sonuçlarında bir Shorts bul. Komutu çalıştır ve SIMDI yazınca o videoya dokun.

       python ignorebox_test.py search

5. Telefonun ana ekranına dön. Aşağıdaki 11 karakterlik örnek kimliği gerçek bir Shorts kimliğiyle değiştir. Bu test Android VIEW isteğini doğrudan YouTube'a gönderir. WhatsApp'ın kendi bağlantı işleme davranışını sınamaz.

       python ignorebox_test.py link https://www.youtube.com/shorts/XXXXXXXXXXX

## Sonuç

GECTI için sayaç bir artmalı, YouTube ana sayfası seçili görünmeli ve oynatıcı işaretleri kaybolmalı. TEKRARLA GECTI ek deneme gerektiğini gösterir. BELIRSIZ tek dönüşle eşleştirilemeyen kayıt demektir. BASARISIZ, dönüşün doğrulanamadığını belirtir. TEST DURDU ise önkoşulları ve ekranı kontrol et. Sorunlu denemede seri durur.

Süre başarılı müdahale kararından dönüş doğrulamasına kadardır. İlk dokunuştan itibaren geçen süreyi ölçmez. Çift dokunuş tek senaryodur. İkinci dokunuşun veya kaydırmanın oynatıcıya ulaştığı garanti edilemez. Hareket sırasında ana sayfaya dönülürse hareket oraya uygulanabilir. Elle seçilen videonun kaynağı kullanıcı tarafından doğrulanır. Araç ekran XML'ini bellekte işler, dosyaya yazmaz.
