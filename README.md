# CabinGuard: the cabin that notices first

CabinGuard is a cabin active safety system for long-haul aircraft. It joins what the cabin already knows (seat
belts, seat pads, bins, lavatory locks and presence radar, carts, doors) with what passengers' phones can measure
(battery heat, motion) and turns it into **one short, specific task for the right cabin crew member**, with a seat
number, a door and a deadline.

Everything is one **Kotlin Multiplatform** project. The rules, the simulated flight, the evacuation simulator and
even the **3D digital twin of the cabin** are common Kotlin; a **Compose Multiplatform** UI with 14 pages runs the
same code on **Android, desktop (JVM: Windows, macOS, Linux) and the web (Kotlin/Wasm)**. About **98 % of the code is
shared**.

| | |
|---|---|
| ![Cabin overview: the 3D digital twin of an A350-900 with zone turbulence, flight data and the guided demo](docs/overview.jpg) | ![Close-up: passengers in their seats; the beam marks the phone heating up at 34B](docs/twin.jpg) |

> **Concept prototype.** CabinGuard is not connected to any aircraft system and is not certified. All thresholds and
> timings are demo values. Real crews follow their airline's procedures.

## Try it now: no install, no account, no API keys

**Web demo: https://skydestiny-tech.github.io/CabinGuard/** (Chrome, Edge, Firefox, or Safari 18.2+; phones work
too). Everything runs in the browser: there is no server, no sign-in and no third-party service. It opens in English; the header has an
**English / 中文** button.

Prebuilt **Android APK** and **Windows installer / jar**: open the
[latest successful build](https://github.com/skydestiny-tech/CabinGuard/actions/workflows/build.yml?query=branch%3Amain+is%3Asuccess),
click the newest run and download from **Artifacts** at the bottom of the page (GitHub asks you to sign in first).

## Install and run on every target

**What you need to build from source:** Git and **JDK 17 or newer**. The Gradle wrapper (8.14.3) is in the repository
and downloads everything else on the first build. Android additionally needs the Android SDK (easiest: Android
Studio). Kotlin 2.2.21, Compose Multiplatform 1.9.3. No API keys or configuration of any kind.

```bash
git clone https://github.com/skydestiny-tech/CabinGuard.git
cd CabinGuard
```

On Windows use `gradlew.bat` instead of `./gradlew`.

| Target | Prebuilt | From source |
|---|---|---|
| **Web** (Kotlin/Wasm) | the web demo link above | `./gradlew :composeApp:wasmJsBrowserDevelopmentRun`, then open the URL it prints (usually http://localhost:8080) |
| **Desktop** (Windows, macOS, Linux) | Windows: `CabinGuard-windows-installer` (MSI; it is not code-signed, so choose **More info → Run anyway**) or `CabinGuard-windows-jar` (`java -jar <file>.jar`, Java 17+) | `./gradlew :composeApp:run` |
| **Android** 7.0+ | `CabinGuard-android` (APK; allow installing from this source when asked) | open the project in Android Studio and run `composeApp`, or `./gradlew :composeApp:installDebug` with a device or emulator attached |
| **Tests** | | `./gradlew :shared:jvmTest :shared:testDebugUnitTest :shared:wasmJsNodeTest` (49 common tests, run on the JVM, as Android unit tests and on Wasm in Node.js) |

Every push runs `.github/workflows/build.yml`: the tests on all three runtimes, the Android APK, the Windows jar and
installer, and the web app, which it publishes to GitHub Pages.

## A five-minute tour of the key features

The app plays a **six-minute demo flight** on its own and starts again at the end. You can pause it in the header,
or jump to any chapter.

1. **Cabin overview → Cabin digital twin.** 312 seats with the passengers in them, crew in uniform, carts, doors and
   lavatories. **Drag** to turn it, **pinch** or use the **zoom slider**, switch **3D / Top / Side**, and pick what
   the seats show in **Show**: phones, activity, seat belts, cabin climate, hygiene, belongings, exits. Click a cabin
   card (Business, Premium economy …) and the camera flies there; **click a seat** for its details.
2. **Watch it live.** The **guided demo** caption under the twin says what is happening; **Jump to** skips to a
   chapter. Top left: turbulence and temperature per zone. Right: altitude, vertical speed, gear and both engines'
   N1, which change all the time (see **Aircraft systems** further down the page).
3. **Be the cabin crew.** Open **Crew alerts**. Each alert names a seat, a crew member and the nearest door.
   **Acknowledge**, **Done**, or **Show** to fly the twin to it. The **Crew phone** page is the same list on a
   crew member's phone.
4. **Turbulence watch.** Jump to *Turbulence*: a forecast arrives, CabinGuard plans what has to happen before the
   bumps (carts back and braked, crew seated) and the passengers' phones confirm it zone by zone.
5. **Lavatories.** Jump to *Lavatory*: someone inside who did not lock the door, then stops moving. The fusion table
   explains lock + door contact + presence radar.
6. **Doors & evacuation.** Pick a scenario (fire on the right, blocked doors, a slide that fails) and run it: every
   passenger gets a door, re-balanced as queues build up, against everyone running to the nearest door.
7. **Cabin climate, Hygiene, Belongings, Meal service, Blankets, Attendant panel, Arrival report.** Each page has
   **Show on the twin** to see the same data on the 3D cabin.
8. **Passenger app.** On Android it reads the phone's own battery temperature and accelerometer and runs them
   through the same shared rules as the simulated cabin.

### The demo flight

An A350-900 with 312 seats and 263 passengers on a night flight.

| Time | Chapter | What CabinGuard does |
|---|---|---|
| 0:00 | Phone overheating | A phone at 34B heats up. The **rate of rise**, not one temperature, raises a CAUTION; it escalates to WARNING while still rising, goes to the crew member for that zone, and closes into the incident report. |
| 0:46 | Turbulence | Moderate turbulence forecast 20 s ahead. A **time-budget plan**: stop hot drinks, return each cart (rows × 0.9 s), latch, seat belt sign, lavatories empty, crew seated. Phones confirm the turbulence zone by zone; one phone alone is never a consensus. |
| 1:34 | Lavatory | Someone is in lavatory E without locking it. The lock says vacant; the presence sensor knows better. No movement for a while: the crew is asked to knock. |
| 1:59 | Medical | A medical call names the **nearest registered medical volunteer**. A passenger who feels unwell gets the seats around them marked for disinfection. |
| 2:24 | Landing | The **secure-cabin round fills itself** from the seats, bins, lavatories and carts. Each crew member reports only their own zone; the purser reports to the flight deck when all 8 zones are green. Door L2 is still **armed at the gate**: alert before anyone touches the handle. |
| 3:18 | Deplaning | Items left in seat pockets and bins are matched to their owner (a bag tag still finds the owner in the wrong bin). App, then SMS, then a call; otherwise lost and found with a reference. The **cleaning plan** is ready before the cleaners board. |
| 4:05 | Evacuation | Next flight, rejected take-off, fire on the right side. Every phone shows **its own door**, and doors are re-balanced every 2 s as queues build up. Everyone is out in 1:21 instead of 2:21. |

During critical phases (take-off, landing) **only safety alerts get through**. Everything else is held and delivered
afterwards.

## Evacuation: same passengers, three ways to choose a door

From `Evacuation.plan`, 263 people, the demo's occupants (the **Evacuation** screen runs all of these live):

| Scenario | Nearest door (no guidance) | Balanced at start | CabinGuard live | Saved |
|---|---|---|---|---|
| All doors usable | 1:23 | 0:50 | **0:48** | 0:35 |
| Fire on the right side | 2:21 | 1:21 | **1:21** | 1:00 |
| L2 and R3 blocked | 2:11 | 1:02 | **1:01** | 1:10 |
| Right-side fire, L2 slide fails at 20 s | 3:11 | 2:19 | **1:41** | 1:31 |

The last row is why the guidance is live: when a slide fails, people already walking to it are sent elsewhere at once
(54 re-assignments). Queue model with demo values (walking speed, reaction time, 1.05 s per person per slide); it
compares strategies and certifies nothing. The 90-second figure is the certification target with half the exits.

## What is shared

| Part | Where | Lines* |
|---|---|---|
| Cabin model (A350 layout, doors, lavatories, bins, crew zones), sensing rules, alert book, turbulence planner, secure-cabin round, belongings tracker, cleaning planner, evacuation simulator, climate, flight model, **3D twin renderer**, demo flight | `shared/src/commonMain` | 3,072 |
| Tests (49) | `shared/src/commonTest` | 603 |
| All UI: navigation, 14 pages, 3D twin canvas, 2D seat map, theme, English and Chinese strings | `composeApp/src/commonMain` | 3,266 |
| Android: the phone's own battery temperature, thermal status and accelerometer | `composeApp/src/androidMain` | 111 |
| Desktop and web entry points | `desktopMain`, `wasmJsMain` | 25 |

\*Non-blank, non-comment lines. **About 98 % of the code is common.** The only platform abstraction is
`DeviceSensors`; on Android the **Passenger app** page runs the phone's real sensors through the same shared
`ThermalTrendRule` and turbulence thresholds as the simulated cabin.

`shared` has no UI and no platform code, so it can go into a crew app, a cabin server or a purser tablet unchanged.

```mermaid
flowchart LR
    subgraph shared["shared (pure Kotlin)"]
        S[Sensing rules<br/>thermal trend, turbulence consensus,<br/>activity inference]
        A[AlertBook<br/>dedupe, escalate, hold in critical phase]
        P[Planners<br/>turbulence, secure cabin, belongings,<br/>cleaning, evacuation]
        F[FlightModel<br/>altitude, engines, cabin pressure]
        D[DemoFlight<br/>deterministic 100 ms steps]
        T[TwinRenderer<br/>camera, projection, painter]
        S --> A
        P --> A
        D --> S
        D --> P
        D --> F
        D -- immutable DemoSnapshot --> T
        D -- immutable DemoSnapshot --> UI
        T -- polygons, lines, labels --> UI
    end
    subgraph composeApp["composeApp (Compose Multiplatform)"]
        UI[Cabin overview with 3D twin<br/>13 more pages]
    end
    Android[Android sensors] -- DeviceSensors --> UI
```

The UI never touches the simulator's internals: each frame it reads one immutable `DemoSnapshot`, and every button
calls one method on `DemoFlight`. Replacing the simulator with a real cabin feed would leave the UI unchanged.

## Ideas worth looking at in the code

- `twin/Twin3D.kt`, `twin/TwinScene.kt`: the 3D digital twin is **common code**. A small camera, perspective projector
  and painter turn the snapshot into polygons, lines and labels (face culling, depth sorting, level of detail); each
  platform only paints the list with Compose. Seat taps are answered by the same frame (`TwinFrame.seatAt`).
- `flight/FlightModel.kt`: turns the scripted flight into instruments that move: altitude hold, turbulence, vertical
  speed, two engines with spool lag and reverse thrust, cabin pressure with lag, gear travel. Deterministic, so tests
  can check it.
- `sensing/Sensing.kt`: `ThermalTrendRule` alerts on a least-squares slope (°C per minute), so a phone that is heating
  fast is found before it is hot. `TurbulenceConsensus` needs half the reporting phones in a zone to agree.
- `turbulence/TurbulencePlanner.kt`: turns a forecast lead time into ordered steps and checks that they fit.
- `secure/CabinSecure.kt`: the secure-cabin checklist is computed from readings; a zone can only be reported when it
  is clear, the cabin only when all 8 zones are.
- `alerts/Alerts.kt`: one alert per place and type, escalation reopens an acknowledged alert, and non-safety alerts
  are held during critical phases.
- `belongings/Belongings.kt`: app → SMS (6 s) → call (14 s) → lost and found (24 s) with a reference number.
- `evacuation/Evacuation.kt`: door assignment by expected queue, then a step-by-step queue simulation with live
  re-balancing and slide failure.

## Privacy

A passenger phone shares three things, only after opting in: phone temperature, a motion level, and the seat number.
Never location, contacts, camera or microphone. Activity is inferred in the seat from belt, recline, screen and
motion, with no camera and no microphone. Sharing stops at the gate.

## Languages and font

The Android and desktop apps follow the system language: English, or Chinese (`values-zh`). The web version opens
in English and has an English / 中文 button in the header. The browser has no Chinese font of its own, so the app bundles Noto Sans SC cut down to the
792 characters it can show (about 320 KB per weight, `tools/subset_font.py`; SIL Open Font License, see `licenses/`).

## Project structure

```
shared/src/commonMain/kotlin/io/github/cabinguard/core/
  cabin/        A350 layout, doors, lavatories, bins; crew zones and equipment
  sensing/      thermal trend, turbulence consensus, activity inference
  alerts/       alert types, places, AlertBook
  turbulence/   turbulence planner
  secure/       secure-cabin checklist and round
  belongings/   left-item tracker and owner contact
  hygiene/      cleaning planner
  evacuation/   door assignment and queue simulation
  climate/      zone climate and cabin altitude
  flight/       FlightModel: the aircraft's instruments
  twin/         3D camera, projector, painter and the cabin scene
  demo/         DemoFlight (the scripted flight) and its snapshot model
shared/src/commonTest/   49 tests
composeApp/src/commonMain/kotlin/io/github/cabinguard/
  App.kt        navigation, the frame clock, demo state
  ui/           shell (sidebar, header), cabin overview, the other pages, 3D twin canvas, seat map
composeApp/src/commonMain/composeResources/   strings (English, Chinese), font
composeApp/src/androidMain/   MainActivity, AndroidDeviceSensors
composeApp/src/desktopMain/   desktop window
composeApp/src/wasmJsMain/    browser entry point, index.html
tools/          strings.py (strings table), keys.py (string checks), subset_font.py
```

## License

MIT, see [LICENSE](LICENSE). © 2026 Chenji Lu.
