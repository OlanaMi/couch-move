# Move Coach (Android — Portrait Pixel-Art Desk Appliance)

Turn an older Android smartphone (`Android 5.0+ / minSdk 21`, zero AndroidX/Compose/Play Services dependencies) into a dedicated portrait desk movement coach. It reminds you to move at configurable intervals, balances coverage across body zones, **demonstrates every move in real time** with a procedurally animated 2D forward-kinematics pixel character, and supports touch-free **proximity hand-wave gestures**.

See [DESIGN.md](DESIGN.md) for architecture, rig math, scheduler design, and state machine contracts.

## Features
- **28 Curated Movements:** 8 seated desk drills, 8 standing mobility stretches, 6 standing micro-strength "exercise snacks", 4 floor mat drills, and 2 eye/breath resets (`20-20-20` & `Box Breathing`).
- **Handcrafted RPG Pixel-Art Rig:** Exact `1:1` handcrafted `28×28` silver-haired head sprites on an `~80` art-pixel character, integer-upscaled (`2×..6×`, zero mixels, zero blur) to fill the `360 × virtualH` (`600..800`) portrait panel with material-aware sel-out outlines, spine-oriented jacket tailoring, stepped pose-to-pose motion, halftone ghost afterimages, and bold block motion arrows.
- **Coverage-Balancing Scheduler:** Tracks daily completions across 7 body zones (`NCK`, `SHD`, `WRS`, `SPN`, `HIP`, `LEG`, `EYE`) and weights selections away from recently hit zones and skipped moves.
- **Touch-Free Wave Gestures:** Optional proximity-sensor wave (`40–900 ms` pulse) starts a due break from `ALERT` and completes an active move (after 3 s)—ignored in `IDLE` to avoid accidental desk-reach triggers.
- **Zero-Asset PCM Chimes:** Soft felt-mallet synthesized chimes for `ALERT`, `START`, `SWITCH`, and `COMPLETE` with a 180 ms speaker-amp wake pad.
- **OLED-Safe Appliance Shell:** 4 palettes (`Workshop`, `Amber`, `Red`, `Phosphor`), smooth ambient-light auto-dimming (`Sensor.TYPE_LIGHT`), subtle idle burn-in orbit, sticky fullscreen, and interactive `DreamService` screensaver mode.

## Controls on the Device
- **Tap the stage or `MOVE NOW`** — Start a micro-break immediately.
- **`SET`** — Open the pure-pixel settings overlay (`INTERVAL`, `WINDOW`, `POSTURE`, `MIX`, `THEME`, `CHIME`, `WAVE`, `AUTO DIM`, and `TEST ALERT`).
- **During `ALERT`:** `START` (or wave hand), `SWAP`, `+10M` (snooze).
- **During `ACTIVE`:** `PAUSE`/`RESUME`, `SWAP`, `DONE` (or wave hand after 3 s).

## Building & Testing
Configure `local.properties` with your local `sdk.dir`, then run:
```bash
gradle :app:testDebugUnitTest :app:assembleDebug :app:jacocoTestReport
```
Install on a connected phone:
```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n com.movecoach/.android.MainActivity
```

### Screensaver Mode (Optional)
On the device, go to **Settings → Display → Screen saver** and select **Move Coach**.
