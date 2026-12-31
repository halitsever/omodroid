---
title: "Android Auto Not Working? Find the Fix by Symptom"
titleTemplate: false
description: "Android Auto not working, not connecting or dropping out? Pick what goes wrong and get the steps in order, for cable and wireless, from Google and Samsung."
headline: "Android Auto not working or not connecting: a checklist"
date: "2026-11-28"
updated: "2026-12-30"
keyword: "android auto not working"
faq:
  [
    {
      "q": "Which Android version does Android Auto need?",
      "a": "Google's Android Auto requirements page lists Android 11.0 or higher with an active data plan for a wired connection, and a compatible phone with 5 GHz Wi-Fi for wireless.",
    },
    {
      "q": "Why did Android Auto stop working when it worked before?",
      "a": "Google's troubleshooting page says that if Android Auto worked properly before and no longer does, replacing the USB cable will likely fix it.",
    },
    {
      "q": "Why does my phone charge but Android Auto does not start?",
      "a": "The phone may be in charging mode, or the cable or port may not carry data. On a Samsung phone, tap the USB charging notification and choose Transferring files/Android Auto. Then try another port and a short cable.",
    },
    {
      "q": "How do I clear the Android Auto cache?",
      "a": "On a Samsung phone, open Settings, then Apps, Android Auto, Storage, and tap Clear cache. Names differ a little on other phones.",
    },
    {
      "q": "How do I reset Android Auto for one car?",
      "a": "Unplug the phone, open Settings, then Connected devices, Connection preferences, Android Auto, Previously connected cars, open the menu and choose Forget all cars. Then plug the phone in again.",
    },
  ]
---

# Android Auto not working or not connecting: a checklist

<p class="post-meta">By <a href="https://halit.org">Halit Sever</a> · <time datetime="2026-11-28">28 November 2026</time></p>

<p class="lead">Restart the phone and the car's screen first, and with a cable, swap the cable. If that does not help, pick what goes wrong below. The steps come from the help pages of Google and Samsung, with the source next to each one.</p>

<SymptomFinder />

The rest of this page explains the same checks in more detail.

## 1. Check the phone

Google's [Android Auto requirements page](https://support.google.com/androidauto/answer/6348019) sets the minimum:

- **Wired:** an Android phone with Android 11.0 or higher and an active data plan. Some phone models are not supported.
- **Wireless:** a compatible Android phone with an active data plan and 5 GHz Wi-Fi support.

Install the latest Android update. Android Auto is part of the phone, so there is nothing to download, but it still gets updates through the Play Store: search for it there and tap **Update**. Google's [Android Auto setup page](https://support.google.com/androidauto/answer/6348029) says the phone may ask you to update Android Auto the first time you connect. Keep the phone in mobile data range during setup.

## 2. Check that the car supports it

A USB port is not enough. Google's [Android Auto troubleshooting page](https://support.google.com/androidauto/answer/6348190) says Android Auto won't work on all cars equipped with a USB port. Look your car or stereo up on Google's [compatible cars and stereos list](https://www.android.com/auto/compatibility/), or ask the manufacturer. For wireless, the car itself has to support wireless Android Auto. The [supported cars post](/blog/android-auto-supported-cars) explains how to read that list.

Android Auto is also limited by country. Google's requirements page lists the countries where it is available and says most features won't work outside them.

## 3. Check the USB cable

This is the step Google is most specific about:

- If Android Auto worked before and stopped, replace the USB cable. Google says that will likely fix it.
- Use a cable shorter than 1 metre (3 feet).
- Do not use USB hubs or extension cables.
- Try the cable that came with your phone. Other cables can work if they meet USB Implementers Forum standards and were certified in the past two years.

If the phone charges and nothing else happens, look at its USB mode. On a Samsung phone, pull down the notifications, tap the USB charging one and choose **Transferring files/Android Auto** ([Samsung's steps](https://www.samsung.com/us/support/troubleshoot/TSG10001557/)).

Plug into the car's USB port that is meant for data. Many cars have charge-only ports, and Chery's own brochures, for example, mark which ports carry data.

## 4. Check the car's infotainment system

From the same [Android Auto troubleshooting page](https://support.google.com/androidauto/answer/6348190):

1. Make sure Android Auto is turned on in the car's infotainment settings.
2. Restart the infotainment system.
3. With an aftermarket receiver, such as a Pioneer or Kenwood unit, check the maker's website for a firmware update.

Google's setup page also says to start the wired connection with the car in park and the infotainment system on.

## 5. Reset the connection to this car

If the phone has been connected to other cars, Google suggests clearing the list:

1. Unplug the phone.
2. Open **Settings**, then **Connected devices**, **Connection preferences**, **Android Auto**.
3. Open **Previously connected cars**, tap the menu in the top right corner and choose **Forget all cars**.
4. Plug the phone in again.

## 6. Wireless: redo the first pairing

The first wireless connection needs a Bluetooth pairing between the phone and the car. Google's setup page says to keep Bluetooth, Wi-Fi and Location Services on while you pair, and that in many cars you open the pairing menu by pressing and holding the voice command button on the steering wheel. After pairing, Android Auto should start within a few seconds, or you may need to tap its icon on the car's screen.

If wireless keeps failing, check whether your car supports wireless Android Auto at all. Cars that only support the wired version are the reason [wireless adapters](/blog/wireless-android-auto-adapter) exist.

## 7. Clear the cache

[Samsung's page for Galaxy phones](https://www.samsung.com/us/support/troubleshoot/TSG10010535/) lists this right after a restart. Open **Settings**, then **Apps**, **Android Auto**, **Storage**, and tap **Clear cache**. Other Android phones have the same button, sometimes under a slightly different name.

The same page covers a car that connects without sound or calls: in the Bluetooth settings, tap the gear next to the car and turn on **Calls** and **Audio**. If a switch does not stay on, unpair the car and pair it again.

## 8. Voice commands, sound and missing apps

Here Android Auto runs, but one part of it does not.

- **Voice commands:** hold the steering wheel button until you hear the tone. Google says a press that is too short can [close Android Auto](https://support.google.com/androidauto/answer/6348334).
- **Sound:** some cars keep [separate volume levels](https://support.google.com/androidauto/answer/6348334) for directions, music and voice. The owner's manual shows where to change each one.
- **A missing app:** Samsung phones put apps you have not used for a while to sleep, and then they [disappear from the car's screen](https://support.google.com/androidauto/answer/10007685). Open the app once on the phone.
- **Video apps:** they work only while parked, in some cars, with [Android 17 or newer](https://support.google.com/androidauto/answer/19093605).

## When none of this helps

If the car is on Google's list, the phone meets the requirements and a short, known-good cable does not work, the next step is the car maker or the stereo maker. Google's help pages send aftermarket owners to the manufacturer for firmware, and car owners to the dealer.

Omodroid, the project behind this site, is a planned launcher for one car's head unit and has nothing to do with fixing Android Auto. The difference between the two is explained in [Android Auto vs a head unit vs a launcher](/blog/android-auto-vs-head-unit).

## FAQ

### Which Android version does Android Auto need?

Google's Android Auto requirements page lists Android 11.0 or higher with an active data plan for a wired connection, and a compatible phone with 5 GHz Wi-Fi for wireless.

### Why did Android Auto stop working when it worked before?

Google's troubleshooting page says that if Android Auto worked properly before and no longer does, replacing the USB cable will likely fix it.

### Why does my phone charge but Android Auto does not start?

The phone may be in charging mode, or the cable or port may not carry data. On a Samsung phone, tap the USB charging notification and choose Transferring files/Android Auto. Then try another port and a short cable.

### How do I clear the Android Auto cache?

On a Samsung phone, open Settings, then Apps, Android Auto, Storage, and tap Clear cache. Names differ a little on other phones.

### How do I reset Android Auto for one car?

Unplug the phone, open Settings, then Connected devices, Connection preferences, Android Auto, Previously connected cars, open the menu and choose Forget all cars. Then plug the phone in again.

## Related posts

- [Android Auto, Android head units and car launchers compared](/blog/android-auto-vs-head-unit)
- [Android Auto wireless: do you need an adapter?](/blog/wireless-android-auto-adapter)
- [How to check whether your car supports Android Auto](/blog/android-auto-supported-cars)
- [All posts](/blog/)
