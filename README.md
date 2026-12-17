# PrankCall

Vishal ka apna prank app: phone pe ek **fake incoming call** aata hai — jis naam, number aur photo se
tum chaho. Answer karne pe ek fake "in call" screen khulti hai jisme timer chalta hai, mute aur
speaker ke button hain, aur chaho to tumhari chuni hui audio file bajti hai (jaise koi bol raha ho).
Decline ya End dabao to sab band.

**Made by Vishal**

## Ye app kya nahi karta (saaf saaf)

- Koi asli call nahi lagti. Ye sirf tumhare phone ki screen aur awaaz hai.
- Kisi doosre ke phone pe kuch nahi bajta — na uske phone pe call jaati hai, na wahan koi ring hoti hai.
- Koi internet permission nahi hai, koi call/telephony permission nahi hai. App poora offline chalta hai.
  Sirf `VIBRATE` permission hai (vibration ke liye).
- Answer karne ke baad in-call screen pe ek chhota **PRANK** tag dikhta hai, taaki uska screenshot
  asli call jaisa na lage.

## Kya kar sakte ho

| Cheez | Detail |
| --- | --- |
| Caller naam | koi bhi naam (Papa, Boss, GF 😂) |
| Number | jo dikhana ho, koi bhi digits |
| Photo | gallery se (optional) — na do to naam ke initials dikhte hain |
| Delay | Abhi / 5s / 10s / 30s / custom seconds |
| Awaaz | koi audio file (optional), answer karne pe loop me bajti hai |
| Incoming screen | ringtone + vibration, Answer / Decline, Vivo dialer style yellow band with the number, fake status strip |
| In-call screen | dialer-style grey panel: Notes, Add call, Mute / Record, Contacts, Hold / keypad, red end pill, speaker; running timer; PRANK line |
| Dark / light | phone ki theme follow karta hai |

## Install

1. Release se `PrankCall-v1.1.apk` download karo.
2. File manager se kholo. Play Protect aaye to "Scan app" karke install karo.
3. Settings → Apps → PrankCall → Notifications/Volume ki zaroorat nahi; bas phone ki **volume on** rakho.

## Build

GitHub Actions khud build karta hai (`.github/workflows/build.yml` → `.ci/build.sh`), ya locally:

```bash
gradle assembleDebug
# app/build/outputs/apk/debug/app-debug.apk
```

Koi keystore ya password repo me nahi hai — debug build debug key se sign hota hai.
