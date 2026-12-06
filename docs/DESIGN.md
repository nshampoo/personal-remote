# Design

## Goal

Repurpose a spare Android phone as a single-purpose home remote. It boots straight into one app, stays plugged in on a stand, and triggers things around the apartment with one tap.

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

### Stack

- Android app in Kotlin with Jetpack Compose (`app/`), later set as the home launcher.
- Pure logic in a plain Kotlin module (`core/`) with unit tests.
- Gradle 9.8.2, AGP 9.5.0, Kotlin 2.4.21, Compose BOM 2026.11.01. compileSdk 37.2 (required by this Compose version), targetSdk 36, minSdk 26.
- MTA protobuf is read by a small hand-written decoder in `core/`, not a protobuf library.
- No server, no AWS, no cost in phase 1.

### Stock Android kiosk setup (option A)

1. Factory reset. Skip adding a Google account (device owner mode requires no accounts on the phone).
2. Enable Developer options and USB debugging. Install our APK from the Mac with `adb install`.
3. Make the app device owner: `adb shell dpm set-device-owner <package>/.AdminReceiver`.
4. As device owner the app can, without prompts: enter lock task mode (no status bar, home, or recents), stay awake while plugged in, skip the lock screen, and start on boot.
5. Our app also declares itself a home launcher, so pressing home always comes back to it.

Escape hatch: a hidden gesture plus PIN in our app calls `stopLockTask()`. Removing device owner needs `adb` or a factory reset.

Battery: a phone on a charger 24/7 can swell its battery. Turn on Samsung's "Protect battery" (stops charging at 80%), check it now and then, and keep it on an open stand.

## Phone

Samsung Galaxy A05s (SM-A057G), Android 15 (API 35), security patch 2026-05, 1080x2400 screen. Modern enough for current Kotlin and Compose, so the stock Android approach fits well and LineageOS is not needed. No IR blaster. Has NFC.

It still has personal accounts signed in (Samsung, Google, and others), so device owner mode needs a factory reset first. Back up anything wanted before that.

## TV: Fire TV

Our TV is a smart TV with Fire TV built in (Fire TV Edition, model AMZ_K24NE5_4k65M600A, device AFTTIFF43, Fire OS 7, which is based on Android 9), not a stick. The TV itself runs Fire OS, so ADB over Wi-Fi (port 5555) controls the whole TV: any remote key, power, volume, HDMI inputs, and launching apps.

Tested from the Mac: volume keys work, and in standby the TV stays on the network. `KEYCODE_WAKEUP` turns it on and `KEYCODE_SLEEP` turns it off.

Setup checklist:
- Unlock Developer options (on newer Fire OS: Settings > My Fire TV > About, click the device name 7 times), then turn on ADB debugging.
- Give the Fire TV a fixed IP with a DHCP reservation on the router, so the remote always finds it.
- Approve the first ADB connection on screen, with "always allow".

Spotify on Fire TV: the TV's Spotify app holds both accounts and has a "Who's listening?" picker (avatar, top right).

### Spotify switching

The picker always lists the current account first with focus on it. The app's UI is a web view, so we can't read it; we drive it with key presses and read one screenshot.

A two-sided switch (Shampoe | Isabel) in the TV section. Tapping a side, over ADB:
1. Force-stop and relaunch Spotify, so it starts on its home screen. Wait 10 s for it to load.
2. Up x4, Right x6 (to the avatar), OK: the picker opens.
3. Screenshot the TV and measure the white name under the first avatar: "Shampoe" is about 159 px wide, "Isabel" about 95 px (1920x1080). That says who is on now.
4. OK to stay, or Right, OK to switch.

About 20 s. The switch remembers who it set and when. After an hour, or after a failed switch, neither side is lit and a "?" sits in the middle, since someone may have switched on the TV. Tapping the side that's already lit does nothing.

Risks: a Spotify update that moves the avatar or restyles the picker breaks it. It fails safe with a message rather than picking the wrong person.

Rejected: the Spotify Web API. It needs OAuth tokens for both accounts on the phone and a Premium-owned developer app, and it moves playback between devices rather than switching the TV app's account.

## Govee TV backlight

H6199 (DreamView T1), "Main Room TV" in the Govee app. No LAN Control option on this model, and it ignores LAN scans, so we use Govee's cloud API (`openapi.api.govee.com`, free key, 10,000 calls a day). The key lives in the gitignored `local.properties` as `govee.apiKey` and is built into the APK, never into git. Each command takes about 1.6 to 1.9 s round trip.

What the API offers for this strip: power, brightness, RGB color, white temperature (2000 to 9000 K), 240 scenes, music modes, DIY scenes. DreamView (match the TV picture) is listed but the API refuses it ("does not has DreamView"), a known Govee API bug for this model. Workaround: camera mode was saved as a snapshot ("Movie mode") in the Govee app, and the panel's "Match TV" button recalls that snapshot. Any look saved as a snapshot can get a button the same way.

The Govee button opens a panel: On/Off, Match TV, a brightness slider in 10% steps, color swatches (two whites and eight colors), and a few scenes (Movie, Sunset, Aurora, Fire, Starry Sky, Deep sea, Candlelight, Rainbow, Christmas). It reads the strip's state when it opens and lights the matching buttons. Scene IDs are hard-coded from the API's scene list. The slider sends while you drag, only when it crosses a 10% step: one request at a time, skipping steps passed during a send, and the step you let go on always lands.

## Data sources

| What | Source | Details |
| --- | --- | --- |
| Subway | MTA GTFS-realtime, `https://api-endpoint.mta.info/Dataservice/mtagtfsfeeds/nyct%2Fgtfs` (1-7 lines) | Free, no key. Protobuf. Stop `123S` is 72 St, downtown, served by the 1/2/3. |
| Subway alerts | MTA alerts feed, `https://api-endpoint.mta.info/Dataservice/mtagtfsfeeds/camsys%2Fsubway-alerts.json` | Free, no key, JSON (also offered as protobuf). Filter by route `1`/`2`/`3`, active period, and stops near us. A test pull had 29 alerts touching the 1/2/3, most of them in Brooklyn, so filtering matters. |
| Citi Bike | GBFS, `https://gbfs.citibikenyc.com/gbfs/en/station_status.json` | Free, no key, JSON. Riverside Dr & W 72 St: `66dd4d70-0aca-11e7-82f6-3863bb44ef7c`. W 70 St & Amsterdam Ave (closest to 71st and Amsterdam): `66dd52c8-0aca-11e7-82f6-3863bb44ef7c`. |

## Feature ideas

Done: downtown 1/2/3 arrivals at 72 St, 1/2/3 service alerts, Citi Bike docks at the two nearby stations, guest Wi-Fi QR, TV remote and power, TV volume in steps of 5 (on screen and the phone's volume buttons), TV app grid (favorites first), Spotify per-person switch, Govee TV lights.

Short term:
- Type on the TV from the phone: when a search box is focused on the TV, type it on the phone and send it with `adb shell input text`. App tiles could get a search action that opens search and hands off to the phone keyboard.
- Now playing widget. First try `dumpsys media_session` over ADB, which could cover Netflix and YouTube as well as Spotify with no tokens. Fall back to the Spotify Web API.
- HDMI input switching.
- AC units: on/off, temperature, mode.

Long term:
- NFC keychain tags: tap your tag on the remote to play your Spotify on the TV. Needs tags bought (cheap NTAG215 stickers).
- Shared Apple calendar on the idle screen (see Open decisions).
- Apartment buzzer: show when someone buzzes and buzz them in from the remote. Needs hardware wired to the intercom handset (for example a Ring Intercom or an ESP32 board), so it depends on the intercom model and the building.

Not doing:
- Guest jukebox page. Spotify Jams already cover guests adding songs.

Parked ideas: scenes, lights and plugs, idle clock and weather, leave-now countdown, rain warning, TV sleep timer, pick-up-for-remote-mode, light-sensor night mode, kitchen timers, Mac Shortcuts, doorbell view.

## Known risks

- **Spotify switching.** Depends on the TV Spotify app's layout and picker staying the same. See Spotify switching above.
- **AC control.** Window units and mini-splits usually only speak infrared. Our phone has no IR blaster, so this needs a Wi-Fi IR bridge (Broadlink RM4 mini, about $30) or a smart AC's cloud API.

## Phased plan

0. Gather facts: phone, TV, AC models (phone and TV done). Spotify switching spike done.
1. App on the phone: full screen, screen always on, clock. Done. Kiosk lockdown waits for the factory reset.
2. Info panels: subway arrivals, 1/2/3 alerts, Citi Bike docks, and Wi-Fi QR. Done.
3. Fire TV over ADB: power, remote keys, and app grid done. Left: inputs, type from phone, now playing.
4. Spotify per-person switch. Done.
5. AC control (IR or bridge).
6. Scenes, idle screen, polish. Revisit hub vs direct.

## Decided

- 2026-12-06: Taps buzz the phone's motor directly for 70 ms on touch-down (35 ms was too faint) (`Vibrator`, `VIBRATE` permission). `performHapticFeedback` never reached the motor on this phone, and the motor has no strength control, so length is the only knob.
- 2026-12-06: TV keys are written as raw input events in one `printf` to the remote's input device, replacing `sendevent` (one process per event). A press takes about 0.1 s instead of 0.45 s. Volume keys send 5 presses (the TV's volume is 0 to 100, 1 per press), so +5 takes 0.1 s instead of 1.8 s. The phone's volume buttons control TV volume while the app is in front. Spotify picker keys keep a 0.4 s gap, since its UI is a web view.
- 2026-12-06: TV app list is hard-coded from the TV's LEANBACK_LAUNCHER activities (22 apps, system ones like AirPlay left out) rather than read live over ADB. It rarely changes, and favorites and brand colors are picked by hand anyway.
- 2026-12-06: App restyled to the Candy design in docs/UX.md. Tokens in `Theme.kt`, shared tiles, keys, and sheets in `Ui.kt`.
- 2026-12-06: Match TV button recalls a Govee snapshot of camera mode, since the API's DreamView switch fails on the H6199.
- 2026-12-06: Govee brightness is a slider that snaps to 10% steps and sends live while dragging (one request in flight, latest step wins).
- 2026-12-06: Govee H6199 controlled through Govee's cloud API (no LAN Control on this model). Key in `local.properties`. Panel with power, brightness, colors, and scenes.
- 2026-12-06: Spotify switch built as two sides that act like a switch, with a "?" when unknown (over an hour since the last switch, or it failed). Reads who is on from a TV screenshot of the picker. Tested both directions from the phone.
- 2026-12-06: TV keys go to the Fire TV remote's input device ("Amazon Fire TV Remote", found by name), not the IR receiver. The IR receiver's keylayout has no Home or OK; the remote's keylayout (`Vendor_0171_Product_0414.kl`) has every button. OK is code 96.
- 2026-12-06: Factory reset is on hold until Isabel can enter the phone's PIN.
- 2026-12-06: TV keys sent as raw IR receiver events (`sendevent` on `/dev/input/event0`) instead of `input keyevent`. `input` starts a Java process and took 2.3 to 3.7 s per press on the TV; raw events take about 0.45 s. Power is the remote's own power key now.
- 2026-12-06: Kiosk code in place (device owner, lock task, persistent home, no keyguard or status bar, stay awake on charger). Activates after the factory reset and `dpm set-device-owner`. Debug builds are `testOnly` so device owner can be removed without a reset. Escape hatch: long-press the clock.
- 2026-12-06: Both Spotify accounts are signed in on the TV's Spotify app (it supports multiple accounts).
- 2026-12-06: Phone paired with the TV (ADB key approved with Always allow). TV buttons confirmed working from the phone.
- 2026-12-06: Full-screen TV remote: D-pad with OK, back, home, menu, rewind, play/pause, fast forward, volume rocker, mute, power, and brand-colored app keys. Icons are drawn in code, no icon library. Subway alerts collapsed into a badge that opens a list. Govee button was a placeholder with a red cross until Govee control was built.
- 2026-12-06: Added `zxing-core` 3.5.4 for the Wi-Fi QR and `dadb` 2.0.0 for ADB from the phone. Wi-Fi name and password come from the gitignored `local.properties` (`wifi.ssid`, `wifi.password`) and are baked into the APK, never into git.
- 2026-12-06: Phone on Wi-Fi, time zone set to New York. Subway, alerts, Citi Bike, and the Wi-Fi QR verified live on the phone. Layout compacted to fit one screen.
- 2026-12-06: First TV buttons: power toggle, volume, mute, app launchers, play, home, back. `dadb` verified against the TV from the Mac.
- 2026-12-06: Keep Android rather than write a new OS. Start with stock Android in kiosk mode.
- 2026-12-06: TV is a Fire TV Edition smart TV on Fire OS 7, so ADB should work. Subway times, Citi Bike docks, and a Wi-Fi QR code are wanted features.
- 2026-12-06: Phone is a Galaxy A05s on Android 15. Stock Android kiosk, no custom ROM.
- 2026-12-06: Subway is 72 St 1/2/3 downtown. Citi Bike stations are Riverside Dr & W 72 St and W 70 St & Amsterdam Ave.
- 2026-12-06: TV wakes and sleeps over ADB from standby.
- 2026-12-06: Short term features: 1/2/3 alerts, Wi-Fi QR, type on TV from phone, now playing. NFC tags long term. No guest jukebox, Spotify Jams cover it.
- 2026-12-06: Stack approved: Kotlin + Compose native app. Android Studio installed.
- 2026-12-06: Hand-wrote the protobuf decoder instead of adding a library. Only a handful of GTFS-realtime fields are needed.
- 2026-12-06: Phase 1 app built and installed on the phone. Subway decoding verified against the live feed. Phone still needs to join Wi-Fi.
- 2026-12-06: ADB over Wi-Fi confirmed from the Mac (device AFTTIFF43, Android 9). Volume key events work. Spotify (`com.spotify.tv.android`), Netflix, Hulu, and YouTube are installed. About 20 streaming apps in all (Netflix, Hulu, Disney+, Max, Peacock, Paramount+, Apple TV, YouTube, Twitch, Tubi, MLB, NBA, NFL, Fubo, and others).
- 2026-12-06: TV app grid on the remote is a short term feature.
- 2026-12-06: Govee TV backlight is short term. Apartment buzzer is long term.

## Open decisions

- When to factory reset the phone (needed for device owner mode). Needs Isabel's PIN.
- AC units: brand, window vs mini-split, any Wi-Fi.
- Shared Apple calendar: a public iCloud calendar link (read-only `.ics`, URL kept out of git) or CalDAV with an app-specific password. Recurring events (RRULE) are the hard part of parsing `.ics` by hand.
- Buzzer: intercom model, and what hardware can safely connect to it.
- Direct vs Hub, and whether an always-on box is worth buying.
