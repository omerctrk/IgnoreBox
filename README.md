# IgnoreBox

IgnoreBox, Android için kişisel bir YouTube Shorts engelleyicisidir. Koruma açıkken resmî YouTube uygulamasında Shorts oynatıcısını algılar ve YouTube ana sayfasına döner. Günlük engelleme sayısını yalnızca IgnoreBox içinde gösterir.

## Uyumluluk ve kurulum

Deneysel sürüm 0.1.2, Android 8 ve üzerini hedefler. Galaxy A32 (Android 13), Türkçe YouTube 21.47.483 üzerinde 0.1.1 ile Shorts sekmesi, 0.1.2 ile arama ve ana sayfa önerileri denendi. Bu sürümde koruma varsayılan olarak kapalıdır.

YouTube arayüz güncellemeleri algılamayı etkileyebilir. Tabletler ve İngilizce arayüz henüz cihazda doğrulanmadı. Tarayıcıda oynatılan videolar kapsam dışındadır.

## Derleme

JDK 21 ve Android SDK (Platform 36, Build Tools 37.0.0) kurulu olmalıdır. JAVA_HOME ve ANDROID_HOME ayarlarını yaptıktan sonra proje dizininde aşağıdaki komutu çalıştırın.

```sh
./gradlew assembleDebug testDebugUnitTest
```

Windows PowerShell için `./gradlew` yerine `.\gradlew.bat` kullanın. APK dosyası `app/build/outputs/apk/debug/app-debug.apk` konumunda oluşur.

## İlk deneme

1. Debug APK dosyasını telefona kur. USB üzerinden kurulum için yetkilendirilmiş tek cihazla `adb install -r app/build/outputs/apk/debug/app-debug.apk` çalıştırılabilir.
2. IgnoreBox içinden erişilebilirlik ayarlarını aç. Yüklü uygulamalar veya hizmetler bölümünde IgnoreBox'ı seç. Erişilebilirlik izni ekrandaki öğeleri okuyup etkileşime girmeyi sağlar. Yalnızca güvendiğin derlemeye ver.
3. IgnoreBox'a dön. Hizmet bağlı görünürken anahtarı aç. Anahtar kapanırsa bekleyen kontrol iptal edilir. İzni tamamen kaldırmak için sistem ayarlarını kullan.
4. YouTube ana sayfasında önerilere, ardından normal bir videoya bak. Her ikisinde de müdahale olmamalı. Shorts sekmesini dene. Ana sayfaya dönülürse sesi, küçük oynatıcıyı ve IgnoreBox içindeki sayacı kontrol et.
5. Başarısızlıkta YouTube sürümü, arayüz dili, giriş yolu ve IgnoreBox'taki son gözlem bilgilerini not et. Video adı, hesap veya yorum içeriği gerekmez.

## Teknik kararlar

- Minimum API 26 (Android 8) seçildi. Yerel tarih için java.time doğrudan kullanılabiliyor. İlk test hedefi Android 13, Galaxy A32. Derleme ve hedef API 36.
- JDK 21, JVM hedefi 17, Gradle 8.13, Android Gradle Plugin 8.13.2, Kotlin 2.2.21, Build Tools 37.0.0. JAVA_HOME ve ANDROID_HOME tanımlı bir Windows ortamında proje dizininden `.\gradlew.bat assembleDebug testDebugUnitTest lintDebug` çalıştır.
- Tek ekran için Android Views ve az sayıdaki yerel ayar için SharedPreferences kullanıldı. Etkinlik telefonun açılış sayısına bağlıdır. Günlük sayaç yerel tarih değişince sıfır görünür. Aynı gün yeniden başlatmada korunur.
- GuardService yalnızca resmî YouTube olaylarını dinler. Ham metin kaydı, ağ izni, bildirim, koordinat tıklaması ve sistem geri/ana ekran eylemi yok. Son gözlemin özeti servis belleğinde kalır. Bu debug sürümü ekran sınıfını, teknik işaretlerin varlığını ve eylem kodunu Android tanılama günlüğüne yazar.
- Policy.kt içindeki YouTube işaretleri deneysel adaylardır. reel_watch_fragment_root ile oynatıcı alt öğesi veya seçili Shorts sekmesi aranır. Yedek kural, oynatıcı veya seçili sekme ile üç eylem işareti kullanır. Alt gezinme çubuğunda (pivot_bar) tek tıklanabilir Ana Sayfa hedefi ve Shorts sekmesi gerekir. flagIncludeNotImportantViews ile kapsayıcı öğeler dahil edilir. Arama ve önerilerde Ana Sayfa seçili kalsa da oynatıcı kökü ve sayfası birlikte görülürse sekmeye yeniden dokunulur. Sayım için oynatıcı kaybolmalı, Ana Sayfa seçilmeli ve home_tabs_bar veya youtube_logo görünmelidir. Bu kontrol sesin durduğunu kanıtlamaz.
- Düğme gizliyse, yorum/paylaşım paneli açıksa veya etiketler farklıysa giriş kaçabilir. Başarısız tıklama veya zaman aşımı sonrası ana sayfa görülene ya da denetim sıfırlanana kadar yeniden tıklanmaz. Instagram uygulanmadı.

## Doğrulama

17 JVM testi sentetik verilerle algılama, yanlış tetikleme, iptal, zaman aşımı, yinelenen olay, sayaç ve açılış oturumu mantığını kapsıyor. Test raporu `app/build/reports/tests/testDebugUnitTest/index.html` altında.

### Galaxy A32 cihaz testleri

Türkçe YouTube arayüzünde gözlenen sonuçlar aşağıdadır. Örnek sayısı sınırlıdır.

| Deneme | Sonuç |
| --- | --- |
| Shorts sekmesi (0.1.1) | Ana sayfaya döndü |
| Arama sonuçları (0.1.2) | 2/2 dönüş |
| Ana sayfa önerileri (0.1.2) | 2/2 dönüş |
| WhatsApp bağlantısı ve Android ACTION_VIEW (0.1.2) | Her iki yolda birer başarılı dönüş |
| İki normal video (0.1.2) | Standart oynatıcı ve tam ekranda yanlış engelleme gözlenmedi |
| Korumayı kapatıp yeniden açma (0.1.2) | Kapalıyken Shorts oynadı, yeniden açıldığında engellendi |

Her doğrulanmış dönüşte sayaç bir arttı. Arama, öneri ve bağlantı denemelerinde servisin tıklama kararı ile ana sayfayı doğrulaması arasında 609–730 ms geçti. Bu süre videonun açılmasından önceki yüklemeyi ve algılamayı kapsamaz.

Yeniden başlatma, servis bağlantısının kesilmesi, uzun süreli pil tüketimi ve farklı cihazlardaki davranış için ek test gerekiyor.
