# Move Coach — Architecture & Design Document (v1.0)

**Status:** Initial implementation  
**Target:** Older Android smartphones (`minSdk 21`, portrait stand, zero AndroidX/Compose/Play Services dependencies)  
**Virtual Framebuffer:** Adaptive `180 × virtualH` (`virtualH ∈ 320..400`) nearest-neighbor integer-scaled  

---

## 1. System Architecture

Move Coach follows the same pure-Kotlin / software-framebuffer / thin-Android-shell split as `clock` and `weather-station`, enabling 100% JVM unit testing without an emulator or AndroidX:

```mermaid
flowchart TB
    CORE["com.movecoach.core<br/>(zero android.* imports)<br/>Models, MoveCatalog (28), DailyCoverageLog,<br/>MoveScheduler, SessionStateMachine,<br/>ProximityGestureDetector, AutoDimController, ChimeSynth"]
    RIG["com.movecoach.rig<br/>(zero android.* imports)<br/>Skeleton2D, Pose, PoseEvaluator,<br/>MoveChoreographies (28 + idle + celebrate)"]
    REN["com.movecoach.render<br/>(zero android.* imports)<br/>Palettes (4 OLED-safe), PixelBuffer, BitmapFonts,<br/>ParticleSystem, RigRasterizer, CoachRenderer"]
    AND["com.movecoach.android<br/>CoachStore, AudioCues, CoachView,<br/>MainActivity, CoachDreamService"]

    CORE --> REN
    RIG --> REN
    CORE --> AND
    RIG --> AND
    REN --> AND
```

| Package | Pure Kotlin? | Contents |
| :--- | :---: | :--- |
| `com.movecoach.core` | Yes | Data models, 28-move catalog, coverage-balancing scheduler, session state machine, proximity wave detector, ambient-light auto-dim controller, PCM chime synth |
| `com.movecoach.rig` | Yes | 17-joint 2D forward-kinematics skeleton, easing, shortest-angle interpolation, horizontal mirroring, ground-pin solver, declarative keyframe choreographies |
| `com.movecoach.render` | Yes | 4 indexed 26-slot palettes, integer framebuffer (`drawCapsule`, `drawCircleFilled`, `drawLine`), `5×7` bitmap font with word wrap, particles, depth-sorted character + prop rasterizer, adaptive portrait UI & hit-testing |
| `com.movecoach.android` | No | `SharedPreferences` store, API 21 `AudioTrack` (`MODE_STATIC`) playback, adaptive `View` with OLED burn-in orbit, sticky fullscreen `Activity`, interactive `DreamService` |

---

## 2. Adaptive Portrait Resolution

```kotlin
val scale = maxOf(1, minOf(w / 180, h / 320))
val virtualW = 180
val virtualH = (h / scale).coerceIn(320, 400)
```

- **Header:** `y = 0..25` (`HH:MM`, daily completed count or `MOVE!`/`QUIET`, gesture badge `W`).
- **Stage:** `y = 27 .. virtualH - 117` (framed wall/floor, animated FK rig, phase/countdown bar, celebration particles).
- **Bottom Deck:** `y = virtualH - 116 .. virtualH - 1` (context-aware deck for `IDLE`, `ALERT`, `ACTIVE`, `COMPLETE`).
- **Adaptive Frame Pacing:** `4 fps` in `IDLE` (saves power/heat on old SoCs), `24 fps` in `ALERT`, `ACTIVE`, `COMPLETE`, or when Settings overlay is open.

---

## 3. Procedural 2D FK Rig (`com.movecoach.rig`)

- **Angle convention:** World-space degrees where `0° = straight down (+y)`, `+90° = right (+x)`, `-90° = left (-x)`, `180° / -180° = straight up (-y)`. Neutral upright torso/head segments sit at `180°`.
- **Mirroring:** `Pose.mirrorX()` negates all angles and `pelvisDx`, swaps L/R limbs, and flips `SIDE_RIGHT ↔ SIDE_LEFT`—giving exact bilateral symmetry for unilateral holds and alternating lunges.
- **Auto Ground Pin:** When `autoGroundPin = true`, shifts the evaluated skeleton vertically so its lowest joint/foot tip sits flush on `groundY - 2.5px`.
- **Two-Pass Rasterization:** Pass 1 draws an expanded dark outline capsule silhouette; Pass 2 draws depth-sorted filled limbs (`far arm → far leg → torso + belt → head with directional eye cue → near leg → near arm`), pulsing focus joint ring, and directional `CueArrow`.

---

## 4. Curated 28-Move Catalog (`MoveCatalog`)

Covers 7 body zones (`NECK`, `SHOULDERS_CHEST`, `WRISTS_FOREARMS`, `THORACIC_SPINE`, `HIPS_GLUTES`, `LEGS_ANKLES`, `EYES_BREATH`), 3 postures (`SEATED`, `STANDING`, `FLOOR`), and 3 modalities (`MOBILITY`, `STRENGTH`, `RESET`):

- **8 Seated:** Chin Tucks, Lateral Neck Tilt, Shoulder Rolls, Wrist Flexor Stretch, Prayer Wrist Press, Seated Spine Twist, Seated Chest Opener, Seated Figure-4.
- **8 Standing Mobility:** Wall Pec Opener, Thoracic Windmills, Hip Flexor Lunge, Hamstring Hinge, Standing Quad Pull, Wall Calf Stretch, Overhead Side Bend, Ankle Circles.
- **6 Standing Micro-Strength:** Air Squats, Calf Raises, Desk Pushups, Reverse Lunges, Wall Angels, Hip Good Mornings.
- **4 Floor Mat:** Cat-Cow Flow, Glute Bridge, Child's Pose, Forearm Plank.
- **2 Eyes & Breath:** 20-20-20 Eye Reset, Box Breathing (4-4-4-4 square pacer).

Titles are `<= 22` characters and cues are `<= 46` characters to guarantee crisp 1–2 line wrapping within `164px`.

---

## 5. Scheduler, State Machine & Proximity Gesture

### Coverage-Balancing Scheduler (`MoveScheduler`)
- Filters by `PostureFilter` and `ModalityFilter` (with graceful fallback to posture-only then full catalog).
- Excludes the last 2 completed moves when alternatives exist.
- Weights each candidate by `1 / (1 + todayZoneCount * 2.5)`, multiplying by `0.20` for same-zone back-to-back and `0.15` for recently skipped/snoozed moves.

### Session State Machine (`SessionStateMachine`)
`IDLE → ALERT → ACTIVE → COMPLETE → IDLE`
- Active window gating (`08–18`, `09–18`, `09–21`, `ALL DAY`).
- One optional gentle re-chime after `300s` in `ALERT`.
- Unilateral `BilateralHold` emits `AudioCue.SWITCH` at the `LEFT → SWITCH → RIGHT` boundary.
- Automatic local midnight rollover via `DailyCoverageLog.ensureDay(dayKey)`.

### Proximity Hand-Wave Gesture (`ProximityGestureDetector`)
- Accepts `FAR → NEAR (40..900ms) → FAR` with `1200ms` cooldown.
- Threshold `distance < min(maxRange, 5.0f) * 0.5f` (works across `1f`, `5f`, and `8f` old Android proximity sensors).
- Ignores initial sticky occluded baseline and sustained covers (`> 900ms`).
- **Safety gating in state machine:** Ignored in `IDLE` to avoid accidental triggers while reaching across the desk; starts a break from `ALERT`; completes early in `ACTIVE` only after `>= 3.0s` elapsed; dismisses `COMPLETE`.

---

## 6. Verification

Pure-Kotlin unit tests in `app/src/test/java/com/movecoach/`:
- `MoveCatalogAndRigTest` — choreography resolution, text wrap bounds (`<= 164px`, `<= 2` lines), full 24 fps timeline bounds & finite joint checks across all 28 moves (L & R).
- `MoveSchedulerTest` — filtering, non-repetition, skip suppression, 1,000-day coverage balance simulation.
- `SessionStateMachineTest` — full lifecycle, active window, snooze, swap, pause/resume, bilateral switch cue, proximity gating, midnight rollover.
- `ProximityGestureDetectorTest` — wave pulse window, baseline, occlusion & glitch rejection, cooldown, sensor ranges.
- `ChimeAndAutoDimTest` — `180ms` lead silence & bounded PCM across all 4 cues, `AutoDimController` settle & ramp.
- `RendererSmokeTest` — renders all 4 states, all 28 active moves, and Settings overlay across all 4 palettes at `180×320` and `180×400` with hit-target overlap and routing checks.
