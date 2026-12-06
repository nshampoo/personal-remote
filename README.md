# personal-remote

Turn a spare Android phone into a dedicated home remote: one screen for the TV, music, AC, subway times, and Citi Bike.

Status: phase 3. Three tabs. Home: a map of the blocks around home with live pins for downtown trains at 72 St (1 local, 2/3 express), alerts, and two nearby Citi Bike docks (tap a pin for the full tile), plus the Spotify account switch, quick TV keys, and a guest Wi-Fi QR. Remote: D-pad and TV keys over ADB, plus the Govee TV lights. The phone's volume buttons change TV volume in steps of 5. Apps: every app on the TV, favorites first. See [docs/DESIGN.md](docs/DESIGN.md).

<img src="docs/screenshots/on-the-stand.jpg" alt="The remote in hand, with the TV and its backlight behind it" width="360">

| Home | Subway | Remote | TV lights | Apps |
| --- | --- | --- | --- | --- |
| ![Home](docs/screenshots/home.png) | ![Subway sheet](docs/screenshots/subway.png) | ![Remote](docs/screenshots/remote.png) | ![TV lights sheet](docs/screenshots/lights.png) | ![Apps](docs/screenshots/apps.png) |

Home is a map of the blocks around home with live train and Citi Bike pins. Tapping the train pin opens the full 72 St tile. Remote and Apps drive the Fire TV over ADB, and the lights sheet controls the Govee strip behind it.

## Develop

Needs Android Studio (for its bundled Java and the Android SDK).

```
export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
./gradlew :core:test          # pure logic tests
./gradlew :app:assembleDebug  # build the APK
```

For the guest Wi-Fi QR and the Govee lights, add to `local.properties` (gitignored):

```
wifi.ssid=YourNetwork
wifi.password=YourPassword
govee.apiKey=KeyFromGoveeHomeApp
```

## Deploy

Install on the phone over USB with debugging on (`-t` because debug builds are test-only, which keeps kiosk mode removable):

```
adb install -r -t app/build/outputs/apk/debug/app-debug.apk
```

Kiosk mode, once, on a freshly reset phone with no accounts added:

```
adb shell dpm set-device-owner com.shampoe.remote/.AdminReceiver
```

Long-press the clock to step out of kiosk mode. To remove it completely: `adb shell dpm remove-active-admin com.shampoe.remote/.AdminReceiver`.

## Layout

| Path | What |
| --- | --- |
| `core/` | Pure Kotlin: MTA protobuf decoder, arrivals, alerts, Citi Bike counts, TV commands, Spotify account switch, Govee commands, Wi-Fi QR payload, place IDs. Unit tested. |
| `app/` | Android app: Compose UI (tokens in `Theme.kt`, shared pieces in `Ui.kt`, one file per tab or sheet), network fetches, TV control over ADB (`dadb`) |
| `docs/DESIGN.md` | Goal, options, phased plan, decisions |
| `docs/UX.md` | Visual design: themes, tokens, screens, components |
| `docs/ux/mockups.html` | Clickable mockups of every screen, open in a browser |
| `docs/screenshots/` | Screenshots of the app and a photo of it in use, for this README |
