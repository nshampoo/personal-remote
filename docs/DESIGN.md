# Design

## Goal

Repurpose an old Android phone as a single-purpose home remote. It boots straight into one app, stays plugged in on a stand, and triggers things around the apartment with one tap.

## Problem 1: what runs on the phone

Writing a new OS from scratch is not realistic. Phone hardware (touchscreen, Wi-Fi, display) depends on closed vendor drivers that only ship inside the phone's own Android build. The real choice is how much of the existing OS to keep.

| Option | What it is | Effort | Notes |
| --- | --- | --- | --- |
| A. Stock Android, locked to one app | Factory reset, install our app, make it the launcher and pin it (kiosk / device-owner mode) | Low | Works on any phone. Recommended starting point. |
| B. LineageOS (custom Android) | Unlock bootloader, flash a clean Android build | Medium | Removes bloat and vendor apps, newer Android. Only if the model is supported. Can be done later, our app still runs. |
| C. postmarketOS (real Linux) | Replace Android with mainline Linux | High | Few phones fully work (touch, Wi-Fi, sleep often broken). Fun, but a side quest. |
| D. Web page in a kiosk browser | No app, the phone shows a web dashboard full screen | Lowest | Easy, but less control over the device (screen, IR blaster, buttons). |

Recommendation: A now, B optional later. The interesting work is the remote itself, not the OS.

## Problem 2: where the logic lives

| Option | How it works | Pros | Cons |
| --- | --- | --- | --- |
| Direct | The phone app talks straight to the TV, Spotify, and AC | No extra hardware, all our code | We write each device protocol ourselves. Secrets live on the phone. |
| Hub | Home Assistant on an always-on box does the device integrations. Our phone app is just the UI and calls its API | Hundreds of ready integrations (LG, Samsung, Roku, Broadlink, Midea, Spotify) | Needs an always-on machine (Pi about $60-80, or this Mac if it never sleeps). Less of our own code. |

Leaning: start Direct for the first one or two devices, to learn how each protocol works. Move to a Hub only if integrations pile up. Depends on the device models (see Open decisions).

### Likely stack (pending approval)

- Android app in Kotlin with Jetpack Compose, set as the home launcher.
- Pure logic (scenes, device commands, Spotify account switching) in a plain Kotlin module with unit tests.
- No server, no AWS, no cost in phase 1.

### Stock Android kiosk setup (option A)

1. Factory reset. Skip adding a Google account (device owner mode requires no accounts on the phone).
2. Enable Developer options and USB debugging. Install our APK from the Mac with `adb install`.
3. Make the app device owner: `adb shell dpm set-device-owner <package>/.AdminReceiver`.
4. As device owner the app can, without prompts: enter lock task mode (no status bar, home, or recents), stay awake while plugged in, skip the lock screen, and start on boot.
5. Our app also declares itself a home launcher, so pressing home always comes back to it.

Escape hatch: a hidden gesture plus PIN in our app calls `stopLockTask()`. Removing device owner needs `adb` or a factory reset.

Battery: a phone on a charger 24/7 can swell its battery. Use a charge limit if the phone has one, check it now and then, and keep it on an open stand.

## TV: Fire TV

Our TV is a smart TV with Fire TV built in (Fire TV Edition, model AMZ_K24NE5_4k65M600A, Fire OS 7, which is based on Android 9), not a stick. The TV itself runs Fire OS, so ADB controls the whole TV: power, volume, and HDMI inputs, with no CEC needed for the TV itself.

Fire TV models that run Fire OS are Android underneath and accept ADB over the network (Developer options, ADB debugging, port 5555, approve the Mac or phone once). Over ADB we can send any remote key, launch apps like Spotify, and use HDMI-CEC to turn the TV on and off. Some 2025 models (for example Fire TV Stick 4K Select) run Vega OS, which is Linux-based, and ADB may not work. Need the exact model.

Setup checklist:
- Unlock Developer options (on newer Fire OS: Settings > My Fire TV > About, click the device name 7 times), then turn on ADB debugging.
- Give the Fire TV a fixed IP with a DHCP reservation on the router, so the remote always finds it.
- Turn on HDMI-CEC on both the Fire TV and the TV (the TV may call it Anynet+, SimpLink, Bravia Sync, etc.).
- Approve the first ADB connection on screen, with "always allow".

To verify early: whether ADB stays reachable after the Fire TV sleeps, and whether the Spotify app is still supported on this model.

Spotify on Fire TV: the Fire TV Spotify app is a Spotify Connect device logged into one account. See Known risks.

## Feature ideas

Wanted:
- TV + Spotify switch: one button per person, plays their Spotify on the TV.
- AC units: on/off, temperature, mode.
- Nearby subway arrivals (MTA GTFS-realtime feeds, free).
- Nearby Citi Bike dock counts, bikes and e-bikes (Citi Bike GBFS feed, free, no key).
- Guest Wi-Fi QR code.

More ideas:
- Scenes: "Movie night" (TV on, lights dim, AC to 70), "Leaving" (everything off), "Bedtime".
- Lights and smart plugs (Hue, Kasa, Govee).
- Now playing screen with album art and play/pause/skip, whoever's account it is.
- Volume knob: use the phone's physical volume buttons for TV volume.
- Idle screen: clock and weather around the subway and Citi Bike panels.
- Kitchen timers and a shared grocery list.
- Wake-on-LAN for a PC, or run a Shortcut on the Mac.
- Doorbell or camera view.
- Night mode: screen dims and goes red after a set hour.

## Known risks

- **Spotify switching.** The Web API only controls devices registered to the account making the call. If the TV's Spotify app is logged into one account, the other account may not see it. Each person needs their own OAuth token, and only Premium accounts can control playback. Since Feb 2026 a Development Mode app needs a Premium owner and allows up to 5 users, which is enough for two. Needs a spike on the real TV before we build on it.
- **AC control.** Window units and mini-splits usually only speak infrared. Some older phones (many Samsung Galaxy S4-S6, LG G-series, Xiaomi) have a built-in IR blaster, which would make this free. Otherwise a Wi-Fi IR bridge (Broadlink RM4 mini, about $30) or a smart AC's cloud API.
- **Old Android version.** Very old phones may not run current Kotlin/Compose (needs Android 5.0+, API 21).

## Phased plan

0. Gather facts: phone model and Android version, TV model, AC models. Test Spotify device switching by hand.
1. Kiosk app skeleton on the phone: boots into our app, big buttons, screen always on.
2. Info panels: subway arrivals, Citi Bike docks, Wi-Fi QR. All read-only public data, no device control, a good first win.
3. Fire TV over ADB: power, inputs, launch Spotify.
4. Spotify per-person buttons.
5. AC control (IR or bridge).
6. Scenes, idle screen, polish. Revisit hub vs direct.

## Decided

- 2026-12-06: Keep Android rather than write a new OS. Start with stock Android in kiosk mode.
- 2026-12-06: TV is a Fire TV Edition smart TV on Fire OS 7, so ADB should work. Subway times, Citi Bike docks, and a Wi-Fi QR code are wanted features.
- 2026-12-06: ADB over Wi-Fi confirmed from the Mac (device AFTTIFF43, Android 9). Volume key events work. Spotify (`com.spotify.tv.android`), Netflix, Hulu, and YouTube are installed.

## Open decisions

- Phone model and Android version. Does it have an IR blaster? Is LineageOS available for it?
- Which subway stations and Citi Bike docks count as near us.
- AC units: brand, window vs mini-split, any Wi-Fi.
- Stack approval: Kotlin + Compose native app.
- Direct vs Hub, and whether an always-on box is worth buying.
