# JJY-Sim: Sync your radio-controlled watch with a phone

[繁體中文](README.md) | **English**

> Your Japanese radio-controlled watch never picks up a signal where you live, so it keeps drifting?
> Install this app, plug in wired earphones, hold the watch against an earbud, and it can sync in a few minutes.

[⬇️ Download the APK (Android)](../../releases/latest)

---

## What is this?

A **radio-controlled watch** (for example SEIKO, CITIZEN or CASIO "radio wave" / "Wave Ceptor" / "Multi-Band" models) sets itself by receiving a government time signal over long-wave radio, so it should always be exact.

The problem: those signals only reach a limited area. A watch made for Japan listens to the Japanese **JJY** station, and outside Japan (Taiwan, Hong Kong, Southeast Asia and so on) it usually can't hear it. The watch slowly drifts and the radio feature becomes useless.

JJY-Sim is an Android app that makes your phone and a pair of **wired** earphones act as a **tiny JJY transmitter with a range of a few centimetres**. The watch thinks it is in Japan and syncs normally.

- ✅ No extra hardware, just a phone and wired earphones
- ✅ Corrects the phone clock over the internet (NTP) first, so the time it sends is accurate
- ✅ Supports JJY 40kHz (east Japan) and 60kHz (west Japan)
- ✅ Free and open source (MIT). The app collects no data

## Who is it for?

- People outside Japan who own a watch that receives **JJY**. The manual will mention "JJY", "40kHz / 60kHz" or "Japan"
- You have an **Android 6.0+** phone and **wired** earphones (3.5mm jack or USB-C)

❌ Not supported: iPhone (no iOS version yet), Bluetooth-only earphones, watches that only receive WWVB (USA) or DCF77 (Europe)

## What you need

1. An Android phone (6.0 or later)
2. **Wired** earphones: 3.5mm, or USB-C earphones / a USB-C to 3.5mm adapter
3. Your watch and its manual (you need to know how to start a manual/forced reception and how to check the reception result)

## Install

1. On your phone, open the [Releases page](../../releases/latest) and download `JJY-Sim.apk`
2. Open the downloaded file to install it. If Android blocks "unknown apps", allow your browser to install apps when prompted
3. An app called "JJY 電波對時" appears on your home screen

> Why not Google Play? This is a small personal project, so it is distributed as an APK. All source code is here and you can build it yourself (see below).

## The app is in Chinese: what the buttons mean

| On screen | Meaning |
|---|---|
| 發射頻率 / 方式 | Transmit frequency / method (preset list) |
| 時間微調（毫秒） | Time offset in milliseconds (leave at 0 for wired earphones) |
| 低電平保留 10% | Keep 10% carrier during "low" (standard JJY). Off (0%) usually works better |
| 左右聲道反相 | Invert the right channel (sometimes gives a stronger signal) |
| NTP 校時 | Sync the phone clock over NTP |
| 音量調最大 | Set volume to maximum |
| 開始發送 / 停止發送 | Start / stop transmitting |
| 東日本 / 西日本 | East Japan (40kHz) / West Japan (60kHz) |
| 三次諧波 / 取樣鏡像 | 3rd harmonic / sampling image (see "How it works") |

## How to use it

> ⚠️ **Safety: the app plays a loud high-frequency tone at full volume. Never wear the earphones while it is transmitting!**

### 1. Set the watch to Japan time
Set the watch's time zone to **Japan (+9 / TYO)** so that it listens for JJY.
(Every model is different, so check the manual. On many analog watches you pull the crown out one step and the second hand shows the time zone.)

### 2. Prepare the app
1. Tap **NTP 校時** (NTP sync). The app shows the phone's clock error and corrects it
2. Plug in the wired earphones
3. Tap **音量調最大** (max volume)

### 3. Position the watch (the most important step)
- Put the side of the watch where the **antenna** is directly against the **earbud driver** (the part that goes in your ear)
- On most analog watches the antenna is at the **9 o'clock** side. Check your manual if unsure
- Sandwiching the watch between both earbuds works even better
- ❌ **Don't** wrap the earphone cable around the watch: the current flows out and back in the same cable, so the magnetic fields cancel

### 4. Transmit + forced reception
1. Tap **開始發送** (start)
2. Start a **manual / forced reception** on the watch (usually by holding a button for a few seconds)
3. Leave the phone and watch on a table **without moving them** for 6 to 15 minutes
4. The app shows the Japan time and the time code it is sending, so you can see that it is running

### 5. Check the result
Use the watch's "reception result" function (usually a short button press) to see whether it succeeded.

After a successful sync the watch shows **Japan time**. Switch the watch's time zone back to your local time and you're done.

### It didn't work?
Try each preset in **發射頻率 / 方式** (frequency / method) in this order:

| Order | Preset | Notes |
|---|---|---|
| 1 | 40kHz ← 13,333Hz 3rd harmonic | Default, try first |
| 2 | 60kHz ← 20,000Hz 3rd harmonic | |
| 3 | 60kHz ← 12,000Hz sampling image | |
| 4 | 40kHz ← 8,000Hz sampling image | |
| 5 | 40kHz ← 4,100Hz sampling image (44.1k) | |
| 6 | 40 / 60kHz direct at 192kHz | Only for phones or external DACs with hi-res output |

Also try:
- Tick **左右聲道反相** (invert channel) and try again
- Use different earphones (in-ear buds with larger drivers tend to work better)
- Move away from computers, chargers, routers and fluorescent lights

## FAQ

**Why wired earphones? Won't Bluetooth work?**
No. Bluetooth compresses the audio and throws away everything above about 20kHz, which is exactly what this app relies on.

**I tried every preset and it still fails.**
It depends a lot on the phone's audio chip. Ironically, phones with cleaner audio filter out more of the ultrasonic content, so they are harder to use. Try another phone, another USB-C adapter, or see "Other options" below.

**The watch is off by exactly one hour (or a few hours).**
The app sends Japan Standard Time (UTC+9). After a successful sync, set the watch's time zone to your local zone.

**Do I need to set the time offset?**
With wired earphones, leave it at 0. The app measures and compensates audio latency automatically.

**Is this legal? Will it interfere with anything?**
The magnetic field is extremely weak and only reaches a few centimetres, nothing like a real broadcast station. Under normal use it won't affect anyone else. Only use it to set your own watch.

**Do I need internet?**
Only for NTP sync. Without internet the app still transmits, using the phone's own clock.

## How it works (for the curious)

A radio-controlled watch has a small ferrite-rod antenna tuned to one frequency. JJY transmits on 40kHz (Fukushima) and 60kHz (Kyushu). It sends one bit per second, encoded by how long the carrier is "high":

- 0.8 s high = 0
- 0.5 s high = 1
- 0.2 s high = marker

A full frame (minute, hour, day of year, year, day of week, parity) takes 60 seconds, so reception takes at least a few minutes.

Phone audio tops out around 20kHz, so it can't play 40/60kHz directly. The app uses two side effects instead:

- **3rd harmonic**: an imperfect sine wave also produces energy at 3× its frequency. 13,333Hz × 3 ≈ 40kHz, 20,000Hz × 3 = 60kHz
- **Sampling images**: a DAC running at 48kHz that outputs f also produces images at 48k ± f. 48k − 8k = 40kHz, 48k + 12k = 60kHz

The app keys this tone on and off following the JJY time code. The earbud driver is a small coil, so it radiates a weak 40/60kHz magnetic field within a few centimetres, just enough for the watch antenna. The near field falls off roughly with the cube of distance (1cm vs 3cm is about 27× weaker), which is why the watch must touch the earbud.

Other details:
- NTP corrects the phone's clock error
- Android `AudioTrack` timestamps measure the real playback latency, which is compensated so that each second starts on time at the earphone

## Other options

If no phone setup works:

- **Use another time station**: if your watch also supports China's BPC (68.5kHz), WWVB, DCF77 or MSF and you live within range, set the matching time zone and leave the watch by a window overnight. Night-time reception is much better
- **Build a transmitter**: a microcontroller board such as an ESP32 with a coil can generate a true 40/60kHz signal and is far more reliable than a phone

## Build from source

No Gradle needed, only JDK 17 and the Android SDK (build-tools 34.0.0, platform android-34):

```bash
ANDROID_SDK=/path/to/android-sdk ./build.sh
# output: build/JJY-Sim.apk
```

The first build generates a local signing key (`release.keystore`, git-ignored, never commit it). To use your own key, set the `KS` and `KS_PASS` environment variables.

Code layout:

- `JjyEncoder.java`: JJY time-code encoder
- `JjyPlayer.java`: modulated audio output with latency compensation
- `Sntp.java`: minimal NTP client
- `MainActivity.java`: UI

## Feedback welcome

Please share successes and failures in [Issues](../../issues). Include your **phone model, earphone type, watch model and which preset worked**. That helps others know whether their setup will work.

## Disclaimer

This software is provided "as is" under the MIT License, with no guarantee that it will sync every watch. Mind the volume to protect your hearing and your earphones. Use at your own risk.

## License

[MIT](LICENSE)
