# UX design

## Goal

Make the remote look like a colorful, finished product instead of a stock Android app. It sits on a stand in the living room, so it has to read from across the room and look good when nobody is touching it.

Mockups: [ux/mockups.html](ux/mockups.html). Open it in a browser and use the switch at the top to compare themes.

## Principles

- Color means something. Each kind of thing has one color everywhere: subway warm red, Citi Bike blue, TV and music purple to pink, lights amber, Wi-Fi green.
- One big number per tile. The next train, e-bikes at each dock (classic bikes and open docks are the small line). Read it from the couch without walking over.
- Big targets. Nothing smaller than 56 dp to tap. Primary actions 64 dp or more.
- Few words. Labels, not sentences. Errors are one short line.
- Calm at night. When the room is dark, only the clock and next train stay, in dim red.

## Navigation

A bottom tab bar with three tabs: Home, Remote, Apps. Everything else is a sheet or full-screen overlay that closes with a tap outside, a swipe down, or back.

| Screen | Opens from | Notes |
| --- | --- | --- |
| Home | Default, and after 60 s idle on any tab | Clock, Wi-Fi button, subway, Citi Bike, now playing, quick TV keys |
| Alerts | Alert chip on the subway tile | Bottom sheet over dimmed Home |
| Remote | Tab | D-pad, power, back/home/menu, media, volume, Type on TV, Lights button |
| Apps | Tab | Search bar on top, then all TV apps as brand-colored tiles |
| Type on TV | Remote, Apps search bar, long-press an app | Phone keyboard, big mirrored text field, Clear and Search |
| Now playing | Home tile | Full screen, background tinted from album art |
| Wi-Fi | Home button | Full screen green, QR on white |
| TV lights | Lights button on Remote, bulb key on Home | Bottom sheet over Remote. Glowing TV preview, on/off, swatches, brightness, scenes |
| Night | Automatic when the room is dark | Dim red clock and next train, tap to wake |

## Themes

Three directions are drawn in the mockups. **A · Candy** is the chosen one. B and C stay in the mockups for reference.

- **A · Candy.** Deep ink-purple background, saturated gradient tiles, white text. The most colorful, and the dark background suits a screen that's on all evening.
- **B · Daylight.** Warm cream background, pastel gradient tiles, dark text. Friendly in a bright room, but glares at night.
- **C · Neon.** Near-black background, dark tiles with glowing colored outlines. Moody and great at night, less color overall.

### Tokens for A · Candy

| Token | Value |
| --- | --- |
| Background | `#120F22` |
| Surface (cards, keys) | `#1D1934` |
| Surface 2 (pressed, dividers) | `#2A2547` |
| Text | `#FFFFFF` |
| Muted text | `#A9A3CC` |
| Accent | `#FF4FA3` |
| Power | `#E11D48` |
| Subway gradient | `#E11D48` to `#C2410C` |
| Citi Bike gradient | `#2563EB` to `#0E7490` |
| TV gradient | `#7C3AED` to `#DB2777` |
| Lights gradient | `#B45309` to `#DB2777` |
| Wi-Fi gradient | `#047857` to `#0E7490` |
| Night text | `#8A1F1F` on `#000000` |
| Route bullet | MTA red `#EE352E`, white numeral, white ring on red tiles |

Gradients run at 135 degrees (top left to bottom right). Every stop keeps white text at 4.5:1 or better. Tile labels are white at 90%. The mockups still use the original, brighter stops. Tiles have a faint white circle in one corner for depth.

### Type

Outfit (Google Fonts, OFL license), bundled as font files in `res/font`. Falls back to the system font.

| Use | Size / weight |
| --- | --- |
| Clock | 64 sp Light |
| Hero number (next train) | 52 sp Bold |
| Tile number (bikes) | 44 sp Bold |
| Screen title | 28 sp Bold |
| Body, buttons | 17 to 19 sp Medium |
| Tile label | 15 sp SemiBold, muted |
| Small print | 13 to 14 sp |

### Shape and spacing

- Tiles: 28 dp corners, 18 dp padding. Buttons and keys: 22 dp corners. Chips and pills: fully round.
- Screen padding 18 dp, gap between tiles 12 to 18 dp.
- Tab bar 84 dp high, current tab has a filled pill and accent icon.

## Components

- **Tile**: gradient background in its category color, label at top left, one big number or line.
- **Chip**: translucent white pill on tiles (`#FFFFFF` at 20%), for alerts and secondary arrivals.
- **Route bullet**: 28, 40, or 64 dp circle.
- **Key**: Surface color, icon centered, haptic tick on press, briefly lightens when pressed.
- **Sheet**: rounded top (32 dp), grabber, scrim with blur behind.
- **App tile**: brand color with a lettermark (N, S, D+), never the real logo. The app open on the TV gets an accent ring and an "On TV" tag.

## Motion

- Tab changes cross-fade (150 ms). Sheets slide up (250 ms).
- Numbers that change (minutes, bikes) roll to the new value instead of jumping.
- Night mode fades in over 2 s.

## Building it (notes for the builder)

- Compose: tiles are `Box` with `Brush.linearGradient`. Keep tokens in one `Theme.kt` so switching themes later is one file.
- Icons: simple line icons, 24 dp, 2 dp stroke. The mockups use hand-drawn SVG paths, so draw them as Compose `ImageVector`s like the existing `Glyphs.kt`. No icon library needed.
- Album art tint: average the art's colors ourselves, or add `androidx.palette` (a dependency to approve).
- The QR in the mockups is a placeholder. The real one comes from the existing `WifiQr.kt`.

## Review against Apple's guidelines (proposals, 2026-12-06)

Apple's Human Interface Guidelines are for Apple platforms; Android's counterpart is Material Design 3. Most of the principles below hold on both. Nothing here is decided. Ordered by value for effort.

1. **Contrast on gradient tiles.** Done. White text on the light end of most gradients is below 3:1, the minimum even for large bold text (Apple asks for 4.5:1, 7:1 for small text). Worst: Citi Bike cyan `#22D3EE` 1.8:1, lights amber `#F59E0B` 2.2:1, subway orange `#FF8A3D` 2.4:1, Wi-Fi 2.4 to 2.5:1. The small "3 bikes · 5 docks" line is the hardest to read from the couch. Fix: darken the light stops (for example cyan to `#0891B2`), or keep the colors and add a soft dark scrim behind text. Muted text on the background is fine (7.9:1).
2. **Labels for icon-only keys.** Done. No `contentDescription` anywhere, so TalkBack and voice access read power, volume, D-pad, and the bulb as unlabeled buttons. One string each.
3. **Show nothing wrong while loading.** The lights sheet shows live controls at defaults (off, 50%) for about 4 s until Govee answers. Show the last known state right away (cached), dimmed until confirmed, and block taps until then.
4. **Say how old the data is.** Trains and bikes show "Offline" when a fetch fails, but old numbers look as fresh as new ones. Grey out pins and add "2 min ago" when data is over a minute stale.
5. **Haptics with meaning.** Every touch is the same 70 ms buzz. Apple's advice is short, consistent haptics where each pattern means one thing. Keep the tap buzz; add a distinct double buzz when the TV is unreachable or a switch fails, and a longer one when the Spotify switch lands. The motor only has length, so patterns are timing.
6. **Use the empty space.** Remote leaves the bottom fifth empty and puts power in the hardest corner; Apps leaves the bottom half empty. Move the D-pad down toward the thumb, and give the space to Type on TV (already planned). On Apps, show more apps inline before "More apps".
7. **Regular weight clock.** Apple says avoid Light weights, especially from a distance. Try the clock at Regular.
8. **Progressive disclosure on lights (optional).** Ten swatches and nine scenes is a lot at once. Could show Match TV, brightness, four favorites, and "More". The current sheet works, so low priority.

## Decided

- 2026-12-06: Gradient stops darkened so white text is 4.5:1 or better everywhere (was as low as 1.8:1 on Citi Bike cyan). Tile labels white at 90%, up from 78%.
- 2026-12-06: Icon-only keys, color swatches, and the lights switch have TalkBack labels. The lights switch tap area grew to 56 dp.

- 2026-12-06: Map won the A/B test. Home shows the map; the switch is gone. Tapping the subway card opens the full local/express tile in a sheet, and tapping a bike card opens both dock tiles.
- 2026-12-06: A/B test on Home: a Tiles | Map switch (remembered across restarts). Map is a schematic of the blocks from Riverside to Amsterdam, 68th to 75th, drawn on the street grid, with home, the 72 St station (next 1 and next 2/3), and both bike docks (e-bikes, bikes, docks) pinned. Drawn in code: no map library, key, or tile server.
- 2026-12-06: Subway tile shows two rows: the 1 (local) and the 2/3 (express), each with its next train big and the two after it as chips.
- 2026-12-06: Apps tab lists every app on the TV, hard-coded from its launcher list. Nine favorites (picked from the TV's usage stats) as big tiles; the other 13 fold under "More apps". Moving an app between them is the `favorite` flag in `Places.TV_APPS`.
- 2026-12-06: Candy UI built in the app: tab bar (Home, Remote, Apps), back to Home after 60 s idle, alerts and lights as sheets, full-screen green Wi-Fi. The Spotify switch takes the now-playing tile's spot on Home until now playing exists. Not built yet: Type on TV, now playing, the "On TV" ring, night mode. System font until the font is picked. Sheets close by swiping the grabber strip, since the content scrolls.
- 2026-12-06: Bottom tab bar with Home, Remote, Apps. Overlays for alerts, Wi-Fi, now playing, typing, and TV lights.
- 2026-12-06: Lights are a button on the Remote, not a tab. There is one set (behind the TV), so they belong with the TV. Revisit if more lights are added.
- 2026-12-06: Each category has one color across the app.
- 2026-12-06: Theme is A · Candy.
- 2026-12-06: Citi Bike tiles lead with e-bikes.

## Open decisions

- Font: Outfit, or another rounded geometric face.
- Album art tint: hand-rolled average or `androidx.palette`.
- How the room going dark is detected for night mode: light sensor or a fixed time.
