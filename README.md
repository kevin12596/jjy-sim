# JJY-Sim：用手機幫電波錶對時

在台灣（或其他收不到日本 JJY 電波的地方）用 Android 手機 + 有線耳機，模擬日本 JJY 標準電波，讓電波錶強制收訊對時。

不用額外硬體，裝 App、插耳機就能試。

> English summary at the bottom.

## 原理

電波錶裡有一根鐵氧體棒天線，只聽 40kHz（JJY 福島）或 60kHz（JJY 九州）。JJY 每秒送 1 個位元，用載波「強」的時間長短編碼：

- 強 0.8 秒 = 0
- 強 0.5 秒 = 1
- 強 0.2 秒 = 標記（marker）

60 秒送完一組完整時間碼（分、時、年中第幾天、年、星期、同位檢查）。

手機音訊最高約 20kHz，本來發不出 40/60kHz，這個 App 是借兩個副作用：

- **三次諧波**：13,333Hz × 3 ≈ 40kHz、20,000Hz × 3 = 60kHz
- **取樣鏡像**：DAC 以 48kHz 取樣時，輸出 f 會同時出現 48k ± f 的鏡像，48k − 8k = 40kHz、48k + 12k = 60kHz

App 依 JJY 時間碼把這個聲音開開關關，耳機的發聲單體（就是一個小線圈）就會在很近的距離發出微弱的 40/60kHz 磁場，剛好讓錶的天線收到。

另外：

- 開機時用 NTP 校正手機時間（time.google.com / time.stdtime.gov.tw / pool.ntp.org）
- 用 `AudioTrack` 時間戳自動補償音訊延遲，讓每秒的邊界準確地從耳機出來
- 送出的是日本標準時間 JST（UTC+9）

## 安裝

到 [Releases](../../releases) 下載 `JJY-Sim.apk`，在 Android 手機上安裝（要允許「安裝未知來源的應用程式」）。

最低支援 Android 6.0（API 23）。

## 使用方式

⚠️ 會發出很大的高頻聲，**耳機絕對不要戴在耳朵上**。

1. 打開 App，按「NTP 校時」
2. 插上**有線**耳機（3.5mm 或 USB-C 轉接都可以），按「音量調最大」
3. 錶切到日本時區（+9 / TYO），讓錶收 JJY
4. 按「開始發送」
5. 把錶的天線那一側（多數錶在 9 點鐘側）**直接貼在耳塞的發聲單體上**，兩顆耳塞夾住錶更好
6. 在錶上執行強制收訊（通常是按住按鈕幾秒，請看你的錶的說明書），保持不動 6～15 分鐘
7. 收不到就換頻率選項，依序試：
   - 40kHz ← 13,333Hz 三次諧波
   - 60kHz ← 20,000Hz 三次諧波
   - 60kHz ← 12,000Hz 鏡像
   - 40kHz ← 8,000Hz 鏡像
   - 也可以勾「左右聲道反相」再試
8. 成功後錶會顯示日本時間，用錶的時區功能切回台灣（+8）

### 小提醒

- **藍牙耳機幾乎不會成功**：藍牙會壓縮音訊，20kHz 以上的成分直接被丟掉
- 不要把錶「繞在耳機線上」：線裡電流一去一回，磁場會互相抵消，要貼發聲單體
- 近場磁場隨距離三次方衰減，差 1cm 跟 3cm 就差 27 倍，一定要貼緊
- 成不成功很看手機的音訊晶片：晶片的濾波器越好，越會把 20kHz 以上的成分濾乾淨，反而越難成功。每個選項都試過還是收不到，可能就是那支手機的硬體限制

## 其他方法

- **收中國 BPC（68.5kHz）**：如果你的錶支援 BPC，錶切到 +8，晚上放在朝西北的窗邊讓它自動收訊。台灣在 BPC 的收訊範圍內，但距離偏遠，鋼筋水泥大樓裡可能要試好幾晚
- **自製發射器**：用 ESP32 之類的開發板接線圈，直接發真的 40/60kHz，成功率比手機高

## 自己編譯

不用 Gradle，只需要 JDK 17 跟 Android SDK（build-tools 34.0.0、platform android-34）：

```bash
ANDROID_SDK=/path/to/android-sdk ./build.sh
# 產出 build/JJY-Sim.apk
```

第一次編譯會在本機產生一把簽章金鑰（`release.keystore`，已被 `.gitignore` 排除）。要用自己的金鑰，設定 `KS` 和 `KS_PASS` 環境變數。

## 法規與免責

App 發出的磁場極弱，只在幾公分內有效，跟正式電台完全不能比。請只用來幫自己的錶對時，不要拿去干擾別人。

本軟體以 MIT 授權「現狀」提供，不保證一定能讓你的錶收訊成功，使用造成的任何問題請自行負責。

## License

[MIT](LICENSE)

---

## English summary

JJY-Sim is a tiny Android app that turns a phone and a pair of **wired** earphones into a very-short-range JJY (Japanese time signal) transmitter, so radio-controlled watches can sync where the real JJY signal can't be received.

Phones can't output 40/60kHz directly, so the app uses the 3rd harmonic of a 13.333kHz/20kHz tone, or DAC sampling images (48k ± f), keyed with the JJY time code (JST). NTP correction and `AudioTrack` timestamp latency compensation keep the second edges accurate.

Put the watch's antenna side directly against the earbud driver (not the cable), max volume, start a forced reception on the watch, and cycle through the presets if it fails. Bluetooth earphones won't work. Whether it works depends heavily on the phone's audio hardware.

**Never wear the earphones while transmitting.** Licensed under MIT.
