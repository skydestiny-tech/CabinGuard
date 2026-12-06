# CabinGuard: the cabin that notices first

CabinGuard is a cabin active safety system for long-haul aircraft. It joins what the cabin already knows (seat
belts, seat recline, bins, lavatory locks, carts, doors) with what passengers' phones can measure (battery heat,
motion) and turns it into **one short, specific task for the right cabin crew member**, with a seat number, a door
and a deadline.

The whole system is one **Kotlin Multiplatform** core. The same rules run on **Android, desktop (JVM) and the web
(Kotlin/Wasm)**, and a **Compose Multiplatform** UI on top shows the cabin, a crew member's phone, a passenger's
phone, an evacuation planner and the arrival report. A scripted, deterministic six-minute demo flight drives it all.

> **Concept prototype.** CabinGuard is not connected to any aircraft system and is not certified. All thresholds and
> timings are demo values. Real crews follow their airline's procedures.

**Try it:** web demo at **https://skydestiny-tech.github.io/CabinGuard/** (Chrome, Edge, Firefox, or Safari 18.2+;
iPhone works too).

**Android APK and Windows installer:** open the [latest successful build](https://github.com/skydestiny-tech/CabinGuard/actions/workflows/build.yml?query=branch%3Amain+is%3Asuccess),
click the newest run and download from **Artifacts** at the bottom of the page: `CabinGuard-android` (APK),
`CabinGuard-windows-installer` (MSI) or `CabinGuard-windows-jar` (runs with Java 17+). GitHub asks you to sign in
before it lets you download artifacts.

---

## The demo flight (about 6 minutes, then it starts again)

An A350-900 with 312 seats and 263 passengers on a night flight. Use **Jump to** to skip to any chapter; tap
**Acknowledge** and **Done** yourself, or let the crew do it.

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
| Cabin model (A350 layout, doors, lavatories, bins, crew zones), sensing rules, alert book, turbulence planner, secure-cabin round, belongings tracker, cleaning planner, evacuation simulator, demo flight | `shared/src/commonMain` | 1,840 |
| Tests (36) | `shared/src/commonTest` | 363 |
| All UI: cabin map, 5 screens, theme, English and Chinese strings | `composeApp/src/commonMain` | 1,167 |
| Android: the phone's own battery temperature, thermal status and accelerometer | `composeApp/src/androidMain` | 88 |
| Desktop and web entry points | `desktopMain`, `wasmJsMain` | 15 |

\*Non-blank, non-comment lines. **About 97 % of the code is common.** The only platform abstraction is
`DeviceSensors`; on Android the **Passenger** screen runs the phone's real sensors through the same shared
`ThermalTrendRule` and turbulence thresholds as the simulated cabin.

`shared` has no UI and no platform code, so it can go into a crew app, a cabin server or a purser tablet unchanged.

```mermaid
flowchart LR
    subgraph shared["shared (pure Kotlin)"]
        S[Sensing rules<br/>thermal trend, turbulence consensus,<br/>activity inference]
        A[AlertBook<br/>dedupe, escalate, hold in critical phase]
        P[Planners<br/>turbulence, secure cabin, belongings,<br/>cleaning, evacuation]
        D[DemoFlight<br/>deterministic 100 ms steps]
        S --> A
        P --> A
        D --> S
        D --> P
        D -- immutable DemoSnapshot --> UI
    end
    subgraph composeApp["composeApp (Compose Multiplatform)"]
        UI[Cabin · Crew phone · Passenger · Evacuation · Report]
    end
    Android[Android sensors] -- DeviceSensors --> UI
```

The UI never touches the simulator's internals: each frame it reads one immutable `DemoSnapshot`, and every button
calls one method on `DemoFlight`. Replacing the simulator with a real cabin feed would leave the UI unchanged.

## Ideas worth looking at in the code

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

## Build and run

JDK 17 or newer. On Windows use `gradlew.bat` instead of `./gradlew`.

| Target | Command |
|---|---|
| Desktop | `./gradlew :composeApp:run` |
| Web | `./gradlew :composeApp:wasmJsBrowserDevelopmentRun`, then open the printed URL |
| Android | open in Android Studio and run `composeApp`, or `./gradlew :composeApp:installDebug` |
| Tests | `./gradlew :shared:jvmTest :shared:testDebugUnitTest :shared:wasmJsNodeTest` |

Every push runs `.github/workflows/build.yml`: the shared tests on the JVM, as Android unit tests and on Kotlin/Wasm
in Node.js; the Android APK; a Windows jar and installer; and the web app, published to GitHub Pages. To turn the web
demo on once: **Settings → Pages → Source: GitHub Actions**.

The UI follows the system language: English, or Chinese (`values-zh`); the web version also has an English / 中文 button in the header. The browser build has no Chinese font of its
own, so the app bundles Noto Sans SC cut down to the 792 characters it can show (about 260 KB per weight,
`tools/subset_font.py`; SIL Open Font License, see `licenses/`).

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
  demo/         DemoFlight (the scripted flight) and its snapshot model
shared/src/commonTest/   36 tests
composeApp/src/commonMain/kotlin/io/github/cabinguard/
  App.kt        navigation and the frame clock
  ui/           cabin map and the five screens
composeApp/src/commonMain/composeResources/   strings (English, Chinese)
composeApp/src/androidMain/   MainActivity, AndroidDeviceSensors
composeApp/src/desktopMain/   desktop window
composeApp/src/wasmJsMain/    browser entry point
```

## License

MIT, see [LICENSE](LICENSE).
