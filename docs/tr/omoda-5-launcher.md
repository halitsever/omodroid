---
title: "Omoda 5 Ekranına Uygulama Yükleme: omodroid"
titleTemplate: false
description: omodroid, Omoda 5 (2023) multimedya ekranı için planlanan açık kaynak bir başlatıcı. Bugün neler biliniyor, neler bilinmiyor ve ilk sürüm nasıl takip edilir.
lang: tr
faq:
  - q: omodroid ile Omoda 5 ekranına bugün uygulama yükleyebilir miyim?
    a: Evet, ama yalnızca projenin iki prototip uygulamasını. Bunlar bir uygulama tepsisi ve bir duvar kağıdı uygulaması; ikisi de bir bilgisayardan Wi-Fi üzerinden kuruluyor. Adımlar bu sitedeki Türkçe kurulum rehberinde. Başlatıcının ise henüz kodu ve sürümü yok.
  - q: Başlatıcıda hangi özellikler olacak?
    a: Yayımlanmış bir özellik listesi yok. README hedefi tek cümleyle anlatıyor, Omoda 5 (2023) multimedya ekranı için bir Android başlatıcı ve ekran katmanı. Yol haritası da henüz yok.
  - q: omodroid Chery ya da Omoda tarafından mı yapılıyor?
    a: Hayır. Halit Sever'in bağımsız açık kaynak projesi. Chery ya da Omoda ile bir bağlantısı, onayı ya da desteği yok.
---

# Omoda 5 multimedya ekranı için planlanan açık kaynak başlatıcı

Omoda 5 multimedya ekranına uygulama yüklemenin bir yolunu arıyorsan, omodroid bu ekran için planlanan bir Android başlatıcı (launcher) ve ekran katmanı (overlay) projesi. Başlatıcının henüz kodu yok. Projenin araştırmasından çıkan iki prototip uygulamayı ise bugün kurabilirsin: her ekranın üstünde duran bir uygulama tepsisi ve Chery ana ekranının arkasına kendi resmini koyan bir duvar kağıdı uygulaması. Adımlar [kurulum rehberinde](/tr/install). Bu sayfa projenin ne olduğunu, ekran hakkında neyin bilindiğini ve başlatıcının ilk sürümünü nasıl takip edeceğini anlatıyor.

## omodroid neyi hedefliyor?

README hedefi tek cümleyle yazıyor: Omoda 5 (2023) multimedya ekranı için bir Android başlatıcı ve ekran katmanı.

- **Başlatıcı:** Ana ekran tuşuna basınca açılan, diğer uygulamaları başlatan uygulama.
- **Ekran katmanı:** Başka bir uygulama açıkken üstte görünmeye devam eden küçük bir pencere. Örneğin bir bilgi ya da kontrol düğmesi için.

Başlatıcı için yayımlanmış plan bu kadar. Özellik listesi, yol haritası ya da çıkış tarihi yok; bu sayfa da uydurmuyor.

## Ekran hakkında bilinenler

Chery'nin model için yayımladığı en ayrıntılı belge olan [Chery Avustralya OMODA 5 broşürüne](https://cherymotor.com.au/sites/default/files/2025-01/OMODA-5-Brochure-MY24-JAN2025.pdf) göre araçta iki adet 10,25 inç ekran, kablolu ve kablosuz Apple CarPlay ile Android Auto, "Hello Chery" sesli komutu ve önde veri taşıyan bir USB Type-A girişi var. Türkiye'deki donanım model yılına göre farklı olabilir. Ayrıntılar [Omoda 5 multimedya ekranı](/blog/omoda-5-multimedya) yazısında.

## Bilinmeyenler

Chery, multimedya ekranında hangi yazılımın çalıştığını ya da ekrana uygulama yüklenip yüklenemeyeceğini belgelerinde yazmıyor. Proje tek bir Omoda 5 (2023) ünitesini inceledi. Uygulama tepsisi, bir bilgisayardan Wi-Fi üzerinden kurulduktan sonra o ünitede çalışıyor. Açık kalan sorular şunlar:

- Başka ünitelerin ve yazılım sürümlerinin aynı şekilde davranıp davranmadığı.
- Başlatıcının hangi yazılım sürümleriyle çalışacağı. Başlatıcı henüz yazılmadı ve denenmedi.

Forumlarda dolaşan yöntemler aracın yazılımını bozabilir ve garantiyi etkileyebilir. Bu sitede anlatılmıyor.

## Bugün ne kullanabilirsin?

Telefonundaki harita ve müziği ekranda görmek istiyorsan aracın kendi telefon yansıtma özelliğini kullan. Bağlantı sorunları için Google'ın yardım sayfalarına dayanan [Android Auto kontrol listesi](/blog/android-auto-not-working) İngilizce olarak sitede var.

Multimedya ünitesinin kendisine bir şey eklemek istiyorsan projenin iki prototip uygulamasını kurabilirsin. Neye ihtiyacın olduğu ve kurulumun ünitede neyi değiştirdiği [kurulum rehberinde](/tr/install) yazıyor.

## İlk sürümü takip et

- GitHub'daki [depoyu](https://github.com/halitsever/omodroid) izle (Watch) ve sürüm bildirimlerini seç.
- Soru ve önerilerin için [issue](https://github.com/halitsever/omodroid/issues) aç.
- Katkı vermek istersen [proje durumu](/status) sayfasına bak.

## Sık sorulan sorular

### omodroid ile Omoda 5 ekranına bugün uygulama yükleyebilir miyim?

Evet, ama yalnızca projenin iki prototip uygulamasını. Bunlar bir uygulama tepsisi ve bir duvar kağıdı uygulaması; ikisi de bir bilgisayardan Wi-Fi üzerinden kuruluyor. Adımlar bu sitedeki Türkçe kurulum rehberinde. Başlatıcının ise henüz kodu ve sürümü yok.

### Başlatıcıda hangi özellikler olacak?

Yayımlanmış bir özellik listesi yok. README hedefi tek cümleyle anlatıyor, Omoda 5 (2023) multimedya ekranı için bir Android başlatıcı ve ekran katmanı. Yol haritası da henüz yok.

### omodroid Chery ya da Omoda tarafından mı yapılıyor?

Hayır. Halit Sever'in bağımsız açık kaynak projesi. Chery ya da Omoda ile bir bağlantısı, onayı ya da desteği yok.

[English version of this page](/omoda-5-launcher)
