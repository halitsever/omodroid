---
title: Omoda 5 multimedya ekranına omodroid uygulamalarını kurma
description: omodroid'in uygulama tepsisini ve duvar kağıdı uygulamasını Omoda 5 (2023) multimedya ekranına Windows, macOS ya da Linux bir bilgisayardan Wi-Fi ile kurma ve kaldırma adımları.
lang: tr
sheet: 2
---

# Omoda 5 multimedya ekranına omodroid uygulamalarını kurma

omodroid başlatıcısı henüz planlanıyor, ama projenin araştırmasından çıkan iki prototip uygulamayı bugün kurabilirsin. İkisi tek pakette geliyor. Paketteki kurulum programı bilgisayarında çalışıyor ve multimedya ünitesine Wi-Fi üzerinden bağlanıyor.

[English version of this page](/install)

<p class="download"><a class="btn primary" href="https://github.com/halitsever/omodroid/releases/latest/download/omodroid-apps.zip">omodroid-apps.zip dosyasını indir</a></p>

::: warning Resmi değil, risk sana ait
Bu uygulamaları Chery ya da Omoda yapmıyor, desteklemiyor da. Uygulama tepsisi tek bir Omoda 5 (2023) multimedya ünitesinde çalıştı; duvar kağıdı kurulumu ve kurulum programları henüz bir ünitede denenmedi. Kurulumu araç park halindeyken yap. Duvar kağıdı kurulumu ünitenin sistem alanına yazıyor, bayi bunu araca yapılmış bir değişiklik sayabilir.
:::

## Pakette neler var

| Uygulama            | Ne işe yarıyor                                                                                                                                                          |
| ------------------- | ----------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| Uygulama tepsisi    | Her ekranın üstünde duran yüzen bir düğme. Ana ekranı açıyor, senin kurduğun uygulamaları listeliyor, onları kapatıyor, istediğinde birini kaldırıyor.                  |
| Duvar kağıdı        | Chery ana ekranının arkasına kendi seçtiğin bir resmi koyuyor. Resmi sürükleyip yerleştiriyor, istersen karartıyorsun. Deneysel, bir kerelik bir kurulum adımı istiyor. |
| Kurulum programları | Windows için `install.cmd`, macOS ve Linux için `install.sh`.                                                                                                           |
| Pakette olmayan     | Egzoz sesi uygulaması. Çaldığı motor kayıtlarının paylaşılmasına izin yok.                                                                                              |

İki uygulama da ünite hangi dildeyse o dilde açılıyor: İngilizce, Türkçe, Almanca, İspanyolca, İtalyanca, Lehçe, Portekizce, Rusça, Ukraynaca, Arapça, İbranice, Endonezce, Tayca ya da Çince. Türkçe bir ünitede uygulama tepsisi Kullanıcı Uygulamaları, duvar kağıdı uygulaması da Duvar Kağıdı adıyla görünüyor.

## Neye ihtiyacın var

- Windows, macOS ya da Linux bir bilgisayar.
- Android SDK Platform-Tools, yani Google'ın ücretsiz dağıttığı ve içinde `adb` olan paket. [Platform-Tools sayfasından](https://developer.android.com/tools/releases/platform-tools) indirip paket klasörüne çıkar, `platform-tools` klasörü kurulum programının yanında dursun. Bilgisayarında `adb` zaten varsa kurulum programı onu kullanıyor.
- Hem ünitenin hem bilgisayarın bağlanabileceği bir Wi-Fi ağı. En kolayı telefonunun kişisel erişim noktası (hotspot).

Projenin incelediği ünitede ADB, Wi-Fi üzerinden 5555 numaralı portu zaten dinliyordu ve bağlanan bilgisayara onay sormuyordu. Başka yazılım sürümlerinde durum farklı olabilir.

## Kurulum

1. `omodroid-apps.zip` dosyasını bir klasöre çıkar, Platform-Tools'u da aynı klasöre çıkar.
2. Ünitenin Wi-Fi ayarlarından telefonunun erişim noktasına bağlan, bilgisayarı da aynı erişim noktasına bağla.
3. Ünitenin IP adresini erişim noktasının bağlı cihazlar listesinde bul. iPhone erişim noktasında bu adres `172.20.10.` ile başlıyor.
4. Kurulum programını başlat. Windows'ta `install.cmd` dosyasına çift tıkla, macOS ya da Linux'ta bir terminalde `./install.sh` komutunu çalıştır. Adresi komuta da verebilirsin: `./install.sh 172.20.10.5`.
5. Programın sorularını yanıtla. Her uygulamadan önce ve duvar kağıdı kurulumundan önce soruyor, uygulamalara gereken izinleri de kendisi veriyor. Sorular İngilizce: evet için Enter'a bas, hayır için `n` yaz.

Uygulama tepsisinin düğmesi kurulur kurulmaz ekranda beliriyor. İki uygulamayı ünitenin uygulama listesinde de bulabilirsin.

## Duvar kağıdı kurulumu

Chery ana ekranı yalnızca kendi iki resmini gösteriyor, bir dosyayı arka plan yapacak bir ayarı da yok. Duvar kağıdı uygulaması bu resimleri bir kaynak katmanıyla (resource overlay) değiştiriyor, Chery'nin kendi temaları da aynı yolu kullanıyor. Android 10 ana ekran için böyle bir katmanı ancak ilk kopyası ünitenin vendor bölümünde duruyorsa kabul ediyor.

Kuruluma evet dediğinde kurulum programı şunları yapıyor:

1. ADB'yi root moduna geçiriyor,
2. yalnızca `OmodroidWallpaper.apk` dosyasını `/vendor/overlay/OmodroidWallpaper/` klasörüne kopyalıyor,
3. üniteyi yeniden başlatıp açılmasını bekliyor,
4. katmanı açıyor.

Bundan sonra duvar kağıdı uygulaması kendi başına çalışıyor. Uygulamayı aç, **Resim seç** düğmesiyle ünitedeki dosyalardan bir resim aç, resmi sürükleyip yerine oturt, **Karartma** ayarından ne kadar koyulaşacağını belirle ve **Uygula** düğmesine bas. Android her değişiklikte senden onay istiyor. **Varsayılan** düğmesi Chery'nin kendi resmini geri getiriyor.

Bu adım şimdiye kadar yalnızca bir bilgisayarda sınandı, ünitede denenmedi. Yeniden başlatmadan sonra ünite açılmazsa birkaç dakika bekle ve kurulum programını yeniden çalıştır.

## Uygulamaları kaldırma

İstediğin uygulamayı ünitenin uygulama ayarlarından ya da bilgisayardan kaldırabilirsin:

```sh
adb connect 172.20.10.5:5555
adb uninstall dev.omodroid.overlay
adb uninstall dev.omodroid.wallpaper
```

Duvar kağıdı katmanını da kaldırmak için önce duvar kağıdı uygulamasında **Varsayılan** düğmesine bas, sonra şunları çalıştır:

```sh
adb uninstall dev.omodroid.wallpaper.launcher
adb root
adb connect 172.20.10.5:5555
adb shell "mount -o rw,remount /vendor || mount -o rw,remount /"
adb shell rm -r /vendor/overlay/OmodroidWallpaper
adb reboot
```

`172.20.10.5` yerine kendi ünitenin adresini yaz.

## Bir şey ters giderse

| Mesaj ya da sorun                                                            | Ne yapmalı                                                                                                                      |
| ---------------------------------------------------------------------------- | ------------------------------------------------------------------------------------------------------------------------------- |
| "adb was not found"                                                          | Platform-Tools'u paket klasörüne, kurulum programının yanına çıkar.                                                             |
| "Could not reach the unit over ADB"                                          | Ünitenin açık olduğuna, iki cihazın da aynı erişim noktasına bağlı olduğuna ve adresin doğru olduğuna bak.                      |
| "This does not look like the Omoda 5 (2023)"                                 | Ünitede başka bir Android sürümü ya da başka bir ana ekran var. Uygulamaların ona uyduğunu bilmiyorsan devam etme.              |
| Kurulum `UPDATE_INCOMPATIBLE` hatasıyla bitiyor                              | Ünitede başka bir anahtarla imzalanmış eski bir sürüm var. Önce o uygulamayı kaldır, sonra kurulum programını yeniden çalıştır. |
| Duvar kağıdı uygulaması "Duvar kağıdı katmanı bu ünitede kurulu değil" diyor | Kurulum programını yeniden çalıştır ve duvar kağıdı kurulumuna evet de.                                                         |

Başka her şey için bir [issue](https://github.com/halitsever/omodroid/issues) aç. Aracının seri numaralarını ve adreslerini yazma.

## Üniteyi kendi ağında tut

Ünitenin ADB'si aynı Wi-Fi ağındaki her bilgisayarı sormadan kabul ediyor. O ağa katılan herkes üniteye uygulama kurabilir ya da verilerini okuyabilir. Üniteyi kendi erişim noktanda tut, herkese açık ya da ortak kullanılan Wi-Fi ağlarına bağlı bırakma.
