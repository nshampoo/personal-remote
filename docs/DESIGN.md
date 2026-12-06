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

## Feature ideas

From you:
- TV + Spotify switch: one button per person, plays their Spotify on the TV.
- AC units: on/off, temperature, mode.

More ideas:
- Scenes: "Movie night" (TV on, lights dim, AC to 70), "Leaving" (everything off), "Bedtime".
- Lights and smart plugs (Hue, Kasa, Govee).
- Now playing screen with album art and play/pause/skip, whoever's account it is.
- Volume knob: use the phone's physical volume buttons for TV volume.
- Idle screen: clock, weather, MTA train arrivals, Citi Bike dock counts nearby.
- Kitchen timers and a shared grocery list.
- Wake-on-LAN for a PC, or run a Shortcut on the Mac.
- Guest Wi-Fi QR code on screen.
- Doorbell or camera view.
- Night mode: screen dims and goes red after a set hour.

## Known risks

- **Spotify switching.** The Web API only controls devices registered to the account making the call. If the TV's Spotify app is logged into one account, the other account may not see it. Each person needs their own OAuth token, and only Premium accounts can control playback. Since Feb 2026 a Development Mode app needs a Premium owner and allows up to 5 users, which is enough for two. Needs a spike on the real TV before we build on it.
- **AC control.** Window units and mini-splits usually only speak infrared. Some older phones (many Samsung Galaxy S4-S6, LG G-series, Xiaomi) have a built-in IR blaster, which would make this free. Otherwise a Wi-Fi IR bridge (Broadlink RM4 mini, about $30) or a smart AC's cloud API.
- **Old Android version.** Very old phones may not run current Kotlin/Compose (needs Android 5.0+, API 21).

## Phased plan

0. Gather facts: phone model and Android version, TV model, AC models. Test Spotify device switching by hand.
1. Kiosk app skeleton on the phone: boots into our app, big buttons, screen always on.
2. First real device: TV power and inputs.
3. Spotify per-person buttons.
4. AC control (IR or bridge).
5. Scenes, idle screen, polish. Revisit hub vs direct.

## Decided

- 2026-12-06: Keep Android rather than write a new OS. Start with stock Android in kiosk mode.

## Open decisions

- Phone model and Android version. Does it have an IR blaster? Is LineageOS available for it?
- TV brand and model, and how Spotify runs on it (built-in app, Chromecast, Apple TV).
- AC units: brand, window vs mini-split, any Wi-Fi.
- Stack approval: Kotlin + Compose native app.
- Direct vs Hub, and whether an always-on box is worth buying.
