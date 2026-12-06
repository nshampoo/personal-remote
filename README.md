# personal-remote

Turn a spare Android phone into a dedicated home remote: one screen for the TV, music, AC, subway times, and Citi Bike.

Status: phase 1. The app shows downtown 1/2/3 arrivals at 72 St and two nearby Citi Bike stations. See [docs/DESIGN.md](docs/DESIGN.md).

## Develop

Needs Android Studio (for its bundled Java and the Android SDK).

```
export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
./gradlew :core:test          # pure logic tests
./gradlew :app:assembleDebug  # build the APK
```

## Deploy

Install on the phone over USB with debugging on:

```
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## Layout

| Path | What |
| --- | --- |
| `core/` | Pure Kotlin: MTA protobuf decoder, arrivals, Citi Bike counts, place IDs. Unit tested. |
| `app/` | Android app: Compose UI and network fetches |
| `docs/DESIGN.md` | Goal, options, phased plan, decisions |
