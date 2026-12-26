# Blinky

A cheerful banana that helps you scroll less. Blinky counts the reels you swipe past, measures how far your thumb travels, and checks in when you've had enough.

**[How to install](#install)** · [All versions](../../releases) · [Privacy](#privacy)

Free and open source. Needs Android 9 or later. There is no iPhone version.

## Install

There are two ways. Both keep your history when you update.

| | [From a computer](#install-from-a-computer) | [With Obtainium](#install-with-obtainium) |
|---|---|---|
| What you need | A computer and a USB cable, once | Only your phone |
| Bank and ID apps | Just open, because Blinky is off outside apps like Instagram | Blinky switches off when one opens, and you switch it back on |
| Google Play Protect | Usually lets it through | May block it |

## Install from a computer

You only do this once. It installs Blinky and lets it look after its own switch, which Android only allows from a computer.

1. On your phone, open **Settings > About phone** and tap **Build number** seven times.
2. Search Settings for **USB debugging** and turn it on. On Xiaomi, Redmi and Poco phones, also turn on **Install via USB** and **USB debugging (Security settings)**.
3. Connect the phone to your computer with a USB cable.
4. Copy everything in the box for your computer, paste it and press Enter.

   Mac, in Terminal:

   ```
   mkdir -p /tmp/blinky && cd /tmp/blinky && curl -LO https://dl.google.com/android/repository/platform-tools-latest-darwin.zip && unzip -oq platform-tools-latest-darwin.zip && curl -fLo blinky.apk https://github.com/vikasbhxtti/blinky/releases/download/v1.3/blinky-1.3.apk && ./platform-tools/adb wait-for-device install -r blinky.apk && ./platform-tools/adb shell "pm grant com.thumbmiles.app android.permission.WRITE_SECURE_SETTINGS && appops set com.thumbmiles.app GET_USAGE_STATS allow && dumpsys deviceidle whitelist +com.thumbmiles.app && am start -n com.thumbmiles.app/.MainActivity"
   ```

   Windows, in PowerShell:

   ```
   cd $env:TEMP; curl.exe -Lo pt.zip https://dl.google.com/android/repository/platform-tools-latest-windows.zip; Expand-Archive pt.zip blinky -Force; curl.exe -fLo blinky.apk https://github.com/vikasbhxtti/blinky/releases/download/v1.3/blinky-1.3.apk; $adb = ".\blinky\platform-tools\adb.exe"; & $adb wait-for-device install -r blinky.apk; & $adb shell "pm grant com.thumbmiles.app android.permission.WRITE_SECURE_SETTINGS && appops set com.thumbmiles.app GET_USAGE_STATS allow && dumpsys deviceidle whitelist +com.thumbmiles.app && am start -n com.thumbmiles.app/.MainActivity"
   ```

5. Tap **Allow** on your phone when it asks about USB debugging. Blinky opens by itself when it's done.
6. Choose how much is enough for one day, then tap **Agree and start**.
7. Turn USB debugging off again, because some bank apps object to that too.

The setup survives updates and restarts. If you uninstall Blinky, you need to do it again.

## Install with Obtainium

**Obtainium** is a free, open-source app that installs apps straight from GitHub and tells you when there's an update.

### 1. Get Obtainium

1. On your phone, open the [latest Obtainium release](https://github.com/ImranR98/Obtainium/releases/latest).
2. Under **Assets**, tap **app-release.apk**.
3. Open the download. If Android asks, allow your browser to install apps.

### 2. Add Blinky

1. Open Obtainium and tap **Add App**.
2. Paste this address and tap **Add**:

   ```
   https://github.com/vikasbhxtti/blinky
   ```

3. Tap **Install**. If Android asks, allow Obtainium to install apps.

### 3. Set up Blinky

1. Open Blinky and choose how much is enough for one day, in reels or in time.
2. Tap **Agree and open settings**.
3. Find Blinky in the list and switch it on. On some phones it's under **Downloaded apps** or **Installed apps**.
4. Scroll a few reels. A small counter should appear at the top of the screen. It only shows in apps made for scrolling, such as Instagram, YouTube, X and Reddit.

Blinky needs this accessibility access to notice scrolling. [See what it can and can't see](#privacy).

## If something gets in the way

**The Accessibility switch is greyed out.** Android does this for some apps from outside the Play Store.

1. Tap the greyed-out switch once and close the message.
2. Open **Settings > Apps > Blinky**.
3. Tap **⋮** in the top corner, then **Allow restricted settings**.
4. Go back and switch Blinky on.

**"App blocked to protect your device".** Google Play Protect can block apps from outside the Play Store if they use accessibility access. This is common in India. Obtainium gets past it on some phones but not all. If yours still blocks Blinky, [install it from a computer](#install-from-a-computer), which usually works with Play Protect on.

**The counter doesn't appear or stops.** Check that Blinky is still switched on in Accessibility settings. Some phones close apps to save battery, so also try setting Blinky's battery use to **Unrestricted** in its app info.

**A bank or ID app won't open.** Some refuse to run while any accessibility service is on.

- **If you installed Blinky from a computer,** it's already off in your bank app. Check that USB debugging is off and that no other accessibility service is on. Some banks also object to any app from outside the Play Store, which Blinky can't change.
- **If you didn't,** Blinky switches itself off when it notices a bank or ID app. Close the app and open it again. Afterwards, tap Blinky's notification to switch it back on. To never think about it again, do the [setup from a computer](#install-from-a-computer) over the top. Your history stays.

**Something else?** [Open an issue](../../issues) with your phone's make and Android version.

## Updates

- **With Obtainium,** it shows when a new version is out. Tap **Update**.
- **From a computer,** repeat the [same steps](#install-from-a-computer), or add Blinky to Obtainium and update there. The one-time setup stays in place either way.

Your history stays both ways.

**Don't uninstall Blinky to update it.** Uninstalling erases your history, because it's only kept on your phone.

## Privacy

Blinky has no internet permission, so your history can't leave your phone. Android tells it when something scrolls and which app is open. It can't read what's on your screen or what you type. There are no accounts, ads or tracking.

## What it does

- **Today.** A living banana shows how the day is going. It ripens as you near your limit, reacts when poked, and falls asleep under a night sky once the limit is reached. The big number is what's left. Below are your last seven days, your time on reels and where you scrolled.
- **This week.** A bar for each day with its banana on top, plus time on reels, screen time and apps. The arrows go back to earlier weeks.
- **History.** A calendar coloured by how ripe each day got. Swipe or use the arrows to go to any month. Past days are judged by your current limits.
- **All time.** Whether your days are getting lighter, your averages, lifetime totals, and doom mode, where a banana climbs landmarks by everything you've ever scrolled.
- **Five tabs.** Tap one, swipe the page, or drag along the bar. The banana and the sheet move with you.
- **Text size.** Settings has its own text size, from 80% to 130%, on top of the phone's font size.
- **Limits.** One daily limit, in reels or in minutes spent on them, starting at 50 reels. There's an optional distance limit too, off to start with.
- **Floating counter.** Shows distance, reels and your current streak while you scroll apps made for it, such as Instagram, YouTube, X and Reddit. It stays hidden over chats and everything else. Drag it to move it, or tap it to resize it or open the app. It starts at the top center at 80% size, and **Use default** in Settings puts it back.
- **Check-ins.** Every 20 reels, a smiling banana fills the screen with a question or a better idea until you press a button. At the reel limit it brings a quote. There are three animations, picked at random and never the same one twice running. A single piano note plays with each one, at the media volume, unless the phone is on silent or vibrate.

Everything shown over other apps can be turned off in Settings, where you can also preview it. If animations are turned off in Android's settings, the messages appear without movement.

## How it works

- **Distance.** An accessibility service receives Android's scroll events from every app. Each event says how many pixels moved, and the screen's DPI turns pixels into metres. Up and down both count. Scrolling inside Blinky doesn't, but chats, menus and other apps do, without the counter showing. After the setup from a computer, only apps made for scrolling count, because Blinky is off everywhere else.
- **Reels.** In TikTok, Instagram, YouTube, Facebook and Snapchat, a reel is counted when the content moves by about one screen and lands on a new item. Apps that never say which item is showing, such as YouTube, are recognised by swipes that land exactly the same distance away each time, so the first two reels are only counted when the third begins.
- **Time on reels.** Counted from one swipe to the next, up to a minute each. The last reel before a break isn't counted.
- **Going back.** Only reels further along than any you've seen are counted. This resets when the app loads new reels, or after five minutes without scrolling in it.
- **Repeated reports.** Some apps report one scroll several times, once for each view it passes through. `EchoFilter` counts it once.
- **Switching itself on and off.** After the setup from a computer, a small background service checks which app is open. It turns the accessibility service on inside apps made for scrolling and off everywhere else, and leaves other accessibility services alone. If you switch Blinky off yourself, it stays off.
- **Overlay.** Drawn by the same accessibility service, so it needs no extra permission. 

Totals are saved per app per day in a database on the phone. The app has no internet permission.

## Limitations

- Reel counts are estimates. The apps can change how they report scrolling at any time.
- YouTube's scroll reports were recorded from its Shorts screen without a video playing. Counting real Shorts, and reels in TikTok, Instagram, Facebook and Snapchat, is still untested.
- Distance depends on what each app reports. Some games and custom-drawn screens report nothing, and some lists report rounded positions.
- Google Play restricts apps that use accessibility services for other purposes. Publishing there needs a declaration and review.

## Build and test

    ./gradlew :app:testDebugUnitTest     # unit tests
    ./gradlew :app:assembleRelease       # app/build/outputs/apk/release/app-release.apk

Set `sdk.dir` in `local.properties` to your Android SDK. The release build is signed with `signing/thumb-miles.keystore` and the password in `signing/password.txt` if both are there, and with your local debug key if not. Neither file is in this repository. Android only installs an update over an app signed with the same key, so your own build won't install over a downloaded one.

`reelsim` is a stand-in for a reels app. It logs exactly how far it scrolled, so you can compare that with what Blinky recorded. Only debug builds of Blinky count its reels.

Blinky used to be called Thumb Miles. The app ID and code folders still say `thumbmiles`, because changing the ID would make Android treat it as a different app and leave everyone's history behind.

## Where things are

| Path in `app/src/main/java/com/thumbmiles/app` | What it does |
|---|---|
| `tracking/ScrollTrackerService.kt` | Receives scroll events |
| `tracking/TravelCalculator.kt` | Turns an event into pixels, and pixels into metres |
| `tracking/ReelDetector.kt` | Decides what counts as a reel, and lists the supported apps |
| `tracking/AutoSwitchService.kt` | Keeps Blinky on only inside apps made for scrolling, after the setup from a computer |
| `tracking/SwitchRules.kt` | Decides when to switch on or off |
| `tracking/ServiceSwitch.kt` | Does the switching |
| `tracking/PrivateApps.kt` | Recognises the bank and ID apps that pause Blinky without that setup |
| `tracking/FeedApps.kt` | Lists the apps the counter and pop-ups may appear over |
| `tracking/EchoFilter.kt` | Ignores the same scroll reported twice |
| `tracking/StreakCounter.kt` | Reels in a row |
| `facts/Limits.kt` | When a limit is reached |
| `facts/Nudges.kt` | The check-in questions and the quotes |
| `facts/Comparisons.kt` | Bananas and other comparisons |
| `facts/Habits.kt` | Ripeness, fresh days in a row and the trade-ins |
| `overlay/` | The counter, check-ins and pop-up shown over other apps |
| `data/` | Storage and settings |
| `ui/` | Screens, colours, fonts and the banana |

## Licence

The code is under the [MIT licence](LICENSE). The Lexend font is under the SIL Open Font License, in `licenses/`.
