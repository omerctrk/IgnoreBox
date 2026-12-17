# IgnoreBox

IgnoreBox, Android için kişisel bir YouTube Shorts engelleyicisidir. Koruma açıkken resmî YouTube uygulamasında Shorts oynatıcısını algılar ve YouTube ana sayfasına döner. Günlük engelleme sayısını yalnızca IgnoreBox içinde gösterir.

[0.1.5 geliştirme notları](docs/0.1.5/README.md) kaydırma hatasının nedenini, 0.1.2’den bu yana yapılan değişiklikleri ve Galaxy A55 test sonuçlarını açıklıyor.

## Uyumluluk ve kurulum

Deneysel sürüm 0.1.5, Android 8 ve üzerini hedefler. Galaxy A32 (Android 13), Türkçe YouTube 21.47.483 üzerinde 0.1.1 ile Shorts sekmesi, 0.1.2 ile arama ve ana sayfa önerileri denendi. Bu sürümde koruma varsayılan olarak kapalıdır.

YouTube arayüz güncellemeleri algılamayı etkileyebilir. Tabletler ve İngilizce arayüz henüz cihazda doğrulanmadı. Tarayıcıda oynatılan videolar kapsam dışındadır.

## Derleme

JDK 21 ve Android SDK (Platform 36, Build Tools 37.0.0) kurulu olmalıdır. JAVA_HOME ve ANDROID_HOME ayarlarını yaptıktan sonra proje dizininde aşağıdaki komutu çalıştırın.

```sh
./gradlew assembleDebug testDebugUnitTest
```

Windows PowerShell için `./gradlew` yerine `.\gradlew.bat` kullanın. APK dosyası `app/build/outputs/apk/debug/app-debug.apk` konumunda oluşur.

## Telefona kurulum

Bu rehber Android 8 ve üzeri telefonlar içindir. Menü adları markaya ve Android sürümüne göre değişebilir. Bir ayarı bulamazsanız Ayarlar uygulamasındaki aramayı kullanın.

### 1. APK dosyasını hazırlayın

Elinizde güvendiğiniz bir APK varsa doğrudan 2. adıma geçin. Kaynak koddan oluşturmak için [Derleme](#derleme) bölümündeki araçları kurun. Windows PowerShell’de proje klasörünü açıp şu komutu çalıştırın.

```powershell
.\gradlew.bat assembleDebug testDebugUnitTest
```

Derleme başarılı olunca APK dosyasını `app/build/outputs/apk/debug/app-debug.apk` konumunda bulabilirsiniz.

### 2. Kurulum yöntemini seçin

**Telefondan kurulum**

1. APK dosyasını USB kablosuyla telefonun **İndirilenler** klasörüne kopyalayın.
2. Telefonda **Dosyalar** veya **Dosya yöneticisi** uygulamasını açın.
3. **İndirilenler** klasöründeki APK dosyasına dokunun.
4. Kaynağa güveniyorsanız ve Android isterse yalnızca bu dosya yöneticisine yükleme izni verin.
5. **Yükle** veya **Güncelle** seçeneğine dokunun. Kurulumdan sonra verdiğiniz yükleme iznini geri alın.
6. [Korumayı açma](#korumayi-acma) bölümüne geçin. Bu yöntemde USB hata ayıklama gerekmez.

> Play Protect kurulumu engellerse durun ve korumayı açık tutun. Uyarıyı geliştiriciye iletin. [Google’ın uyarı ve inceleme rehberi](https://developers.google.com/android/play-protect/warning-dev-guidance) olası nedenleri açıklar.

**Bilgisayardan USB ile geliştirme ve test kurulumu**

Kendi derlemenizi [Android Debug Bridge (ADB)](https://developer.android.com/tools/adb) ile test etmek için aşağıdaki adımları izleyin.

1. Bilgisayara [Android SDK Platform-Tools](https://developer.android.com/tools/releases/platform-tools) kurun. Windows’ta indirdiğiniz ZIP dosyasını açın.
2. Telefonda **Ayarlar → Telefon hakkında** bölümüne girin. Gerekirse **Yazılım bilgileri** bölümünü açın.
3. **Yapım numarası** veya **Derleme numarası** satırına 7 kez dokunun. İstenirse ekran kilidi PIN’inizi telefonda girin.
4. Ayarlara dönün. **Geliştirici seçenekleri** menüsünü açın. Bazı telefonlarda bu menü **Sistem** altındadır.
5. **USB hata ayıklama** seçeneğini açın ve uyarıyı okuyup onaylayın.
6. Telefonun kilidini açıp veri aktarabilen bir USB kablosuyla kendi bilgisayarınıza bağlayın.
7. Bilgisayarda `adb.exe` dosyasını içeren `platform-tools` klasörünü açın. Windows’ta klasörün adres çubuğuna `powershell` yazıp Enter’a basın.
8. Bağlantıyı kontrol edin.

    ```powershell
    .\adb.exe devices -l
    ```

9. Telefonda **USB hata ayıklamasına izin verilsin mi?** sorusu çıktığında yalnızca kendi bilgisayarınız için **İzin ver** seçeneğine dokunun.
10. Aynı komutu tekrar çalıştırın. Tek bir cihazın yanında `device` görünüyorsa bağlantı hazırdır.

    | Çıktı | Ne yapmalısınız? |
    | --- | --- |
    | Liste boş | USB internet paylaşımını kapatın. USB bildiriminden **Dosya aktarımı** seçeneğini deneyin. Kabloyu, USB bağlantı noktasını ve gerekirse [Windows USB sürücüsünü](https://developer.android.com/studio/run/oem-usb) kontrol edin. |
    | `unauthorized` | Telefonun kilidini açın ve izin penceresini kontrol edin. Pencere görünmezse kabloyu çıkarıp yeniden bağlayın. |
    | `offline` | Kabloyu yeniden bağlayın ve bağlantı komutunu tekrarlayın. |

11. APK dosyasını bilgisayarda `adb.exe` ile aynı klasöre kopyalayın. Aşağıdaki komutta dosya adı farklıysa kendi APK dosyanızın adını kullanın.

    ```powershell
    .\adb.exe install -r ".\app-debug.apk"
    ```

12. Kurulumun sonunda `Success` yazısını kontrol edin. Kurulu sürümü görmek için şu komutu çalıştırın.

    ```powershell
    .\adb.exe shell dumpsys package dev.ignorebox | Select-String "versionName="
    ```

Bu dalın sürümü `versionName=0.1.5` olarak görünür. Güncelleme için mevcut uygulama ile yeni APK’nın imzaları aynı olmalıdır. İmza uyuşmazlığında uygulamayı kaldırmadan önce mevcut verilerin silinebileceğini unutmayın.

<a id="korumayi-acma"></a>
### 3. Korumayı açın

1. Telefonda **IgnoreBox** uygulamasını açın.
2. **Erişilebilirlik ayarlarını aç** düğmesine dokunun.
3. **Yüklü uygulamalar**, **İndirilen uygulamalar** veya **Yüklü hizmetler** bölümünden **IgnoreBox** hizmetini seçin.
4. Açıklamayı okuyun. Erişilebilirlik izni ekrandaki öğeleri okumaya ve bunlarla etkileşim kurmaya olanak verir. Yalnızca güvendiğiniz derlemeye izin verin.
5. Hizmeti etkinleştirin. IgnoreBox’a dönüp hizmetin bağlı olduğunu doğrulayın.
6. **Shorts’u engelle** anahtarını açın. **Koruma açık** yazısını kontrol edin.

### 4. Çalıştığını kontrol edin

1. Resmî YouTube uygulamasında normal bir video açın. IgnoreBox müdahale etmemelidir.
2. **Shorts** sekmesine dokunun. Uygulama sizi YouTube ana sayfasına döndürmeye çalışır.
3. Sesin durduğunu ve küçük oynatıcının açık kalmadığını kontrol edin.
4. IgnoreBox’a dönün. Başarılı dönüşte günlük sayaç bir artmalıdır. Sorun varsa **Tanılama ve işlem geçmişi** bölümünde son sonucu inceleyin.

Telefon yeniden başlatıldığında koruma kapanır. Tekrar kullanmak için IgnoreBox’taki anahtarı açın. Erişilebilirlik iznini tamamen kaldırmak için sistem ayarlarında IgnoreBox hizmetini kapatın.

### 5. USB hata ayıklamayı kapatın

Bu adımlar yalnızca ADB ile kurulum yaptıysanız gereklidir.

1. USB kablosunu çıkarın.
2. **Ayarlar → Geliştirici seçenekleri** bölümünü açın.
3. Bilgisayarlara verdiğiniz önceki yetkileri de kaldırmak istiyorsanız **USB hata ayıklama yetkilerini iptal et** seçeneğini kullanın. Bu işlem diğer yetkili bilgisayarları da etkiler.
4. **USB hata ayıklama** seçeneğini kapatın.
5. İsterseniz sayfanın üstündeki ana anahtarla geliştirici seçeneklerini de kapatın.

IgnoreBox’ın çalışması için USB bağlantısı veya hata ayıklama gerekmez.

## Teknik kararlar

- Minimum API 26 (Android 8) seçildi. Yerel tarih için java.time doğrudan kullanılabiliyor. İlk test hedefi Android 13, Galaxy A32. Derleme ve hedef API 36.
- JDK 21, JVM hedefi 17, Gradle 8.13, Android Gradle Plugin 8.13.2, Kotlin 2.2.21, Build Tools 37.0.0. JAVA_HOME ve ANDROID_HOME tanımlı bir Windows ortamında proje dizininden `.\gradlew.bat assembleDebug testDebugUnitTest lintDebug` çalıştır.
- Tek ekran için Android Views ve az sayıdaki yerel ayar için SharedPreferences kullanıldı. Etkinlik telefonun açılış sayısına bağlıdır. Günlük sayaç yerel tarih değişince sıfır görünür. Aynı gün yeniden başlatmada korunur.
- GuardService yalnızca resmî YouTube olaylarını dinler. Ham metin kaydı, ağ izni, bildirim, koordinat tıklaması ve sistem geri/ana ekran eylemi yok. Son gözlemin özeti servis belleğinde kalır. Bu debug sürümü ekran sınıfını, teknik işaretlerin varlığını ve eylem kodunu Android tanılama günlüğüne yazar.
- Policy.kt içindeki YouTube işaretleri deneysel adaylardır. reel_watch_fragment_root ile oynatıcı alt öğesi veya seçili Shorts sekmesi aranır. Yedek kural, oynatıcı veya seçili sekme ile üç eylem işareti kullanır. Alt gezinme çubuğunda (pivot_bar) tek tıklanabilir Ana Sayfa hedefi ve Shorts sekmesi gerekir. flagIncludeNotImportantViews ile kapsayıcı öğeler dahil edilir. Arama ve önerilerde Ana Sayfa seçili kalsa da oynatıcı kökü ve sayfası birlikte görülürse sekmeye yeniden dokunulur. Sayım için oynatıcı kaybolmalı, Ana Sayfa seçilmeli ve home_tabs_bar veya youtube_logo görünmelidir. Bu kontrol sesin durduğunu kanıtlamaz.
- Düğme gizliyse, yorum/paylaşım paneli açıksa veya etiketler farklıysa giriş kaçabilir. İlk başarısız tıklama veya zaman aşımında 350 ms sonra ekran yeniden değerlendirilir. İkinci başarısızlıktan sonra en az 3 saniye beklenir. Yeni bir olay olmadan döngü başlatılmaz. Instagram uygulanmadı.

## Kaydırma ve tanılama (0.1.5)

Shorts algılandıktan sonra geçici olarak kaybolan sekmeler için en fazla 3,2 saniyelik bir izleme aralığı kullanılır. Kaydırma olayından sonra 180 ms sakinleşme süresi tanınır. Bu aralıkta gerektiğinde ekran ağacı 120 ms sonra yeniden okunur. reel_time_bar ana sayfada da görülebildiği için tek başına tıklama başlatmaz ve ana sayfa doğrulamasını engellemez. Seçili Shorts sekmesiyle birlikte normal video işaretleri yoksa ek algılama sinyali olur. Gezinme çubuğu hiç dönmezse uygulama sistem geri tuşuna basmaz ve engelleme kaçabilir.

**Tanılama ve işlem geçmişi** son 50 sonucu ve temizlemeden itibaren biriken sayaçları cihazda saklar. Tarih, saat, işlem sonucu, tekrar bilgisi ve başarılı müdahalenin süresi kaydedilir. Video adı, bağlantısı veya ekran metni saklanmaz. Kullanıcı isterse raporu sistem dosya seçicisiyle kaydeder. Paylaşmadan önce zaman kayıtlarını gözden geçirin. Tanılama verilerini temizlemek günlük sayacı değiştirmez.

Başarı oranı sonuçlanan tıklama girişimlerine aittir. Tekrarlar ayrı sayılır. Başarılı süreler müdahale kararından doğrulamaya kadar ölçülür. Algılanmayan videolar ve videonun görünür kaldığı toplam süre ölçülmez.

[ADB test kılavuzu](tools/TESTLER.md) hızlı çift dokunma, kaydırma, öneriler, arama ve harici bağlantı girişlerini kapsar. Araç debug derlemesi gerektirir. Testler YouTube geçmişini ve günlük sayacı etkileyebilir.

Galaxy A55 üzerinde 0.1.4 APK dosyası elle yüklenirken Play Protect hassas erişim uyarısı gösterdi. Uyarı alınırsa korumayı açık tutun. [Google inceleme süreci](https://developers.google.com/android/play-protect/warning-dev-guidance) kullanılabilir.

## Doğrulama

31 JVM testi sentetik verilerle algılama, yanlış tetikleme, iptal, zaman aşımı, yinelenen olay, sayaç ve açılış oturumu mantığını kapsıyor. Test raporu `app/build/reports/tests/testDebugUnitTest/index.html` altında.

### Galaxy A55 cihaz testleri

Türkçe YouTube 21.47.483 üzerinde 0.1.4 sürümünde kaydırma 9/10 sonuçlandı. Ara 0.1.5 derlemelerinde iki doğrulama zaman aşımı görüldü ve başka bir serinin 9. turunda gezinme kaybı tekrarlandı. Son değişiklikte, Shorts sekmesi seçili algılanırsa ilk tıklama için en az 320 ms beklenir. Bu gecikme aşağıdaki müdahale sürelerine dahil değildir.

| Son 0.1.5 doğrulama serisi | Dönüş | Ortalama müdahale |
| --- | --- | --- |
| Açılışta yukarı kaydırma | 10/10 | 525 ms |
| Hızlı çift dokunma | 3/3 | 394 ms |
| Ana sayfa önerisi | 1/1 | 341 ms |
| Arama sonucu | 1/1 | 350 ms |
| Harici ACTION_VIEW bağlantısı | 1/1 | 464 ms |

Seriden önce bir kaydırma denemesinde sayaç arttı ancak ilk ekran okumasında dönüş doğrulanamadı. Daha sonra ana sayfa görüldü. Bu deneme tabloya dahil edilmedi. Test aracı artık gerekirse ekranı ikinci kez okuyor. Son seride sayaç 62’den 78’e çıktı. Cihaz testi hareket komutunu ve dönüşü doğrular, kaydırmayı hangi öğenin aldığını belirleyemez. Bir cihazdaki bu küçük örneklem diğer YouTube sürümlerine genellenemez.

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
