# Crowline – Straight Line Challenge

Set a straight line from A to B on the map, walk it, and see how closely you stayed on the line.

## Architecture

Android-only, following Google's [guide to app architecture](https://developer.android.com/topic/architecture)
with a unidirectional data flow (MVI-style `UiState` per screen).

| Module | Type | Responsibility |
|---|---|---|
| `app` | Android app | Hilt entry point, Navigation 3 back stack, wires features together |
| `core:model` | Kotlin/JVM | Plain domain models (`Route`, `Mission`, `GeoPoint`) |
| `core:domain` | Kotlin/JVM | Repository/tracker interfaces and use cases. No Android dependencies, so it can become a KMP module later |
| `core:data` | Android lib | Repository implementations (offline only, no backend) |
| `core:database` | Android lib | Room database, entities, DAOs |
| `core:location` | Android lib | Fused location (`LocationTracker`) and platform reverse geocoding (`ReverseGeocoder`) |
| `core:map` | Android lib | `CrowlineMap` composable: MapLibre with free OpenFreeMap tiles, draws the A→B line |
| `core:testing` | Kotlin/JVM | Shared fakes and test rules, used only from test source sets |
| `core:designsystem` | Android lib | Material 3 theme and shared UI components |
| `feature:planner` | Feature | Set A/B on the map, manage routes |
| `feature:mission` | Feature | Live tracking, deviation, voice alerts |
| `feature:history` | Feature | Past missions and scores |
| `feature:settings` | Feature | Voice alert settings (DataStore), about & safety notes |
| `feature:onboarding` | Feature | First-start welcome with the safety notice that must be accepted |

Rules:
- Features depend on `core:*` only, never on other features.
- `core:domain` and `core:model` stay free of Android APIs.
- Build configuration lives in `build-logic` convention plugins (`crowline.*`).

## Build

```bash
./gradlew assembleDebug        # build
./gradlew testDebugUnitTest :core:model:test :core:domain:test   # unit tests
./gradlew detekt lintDebug     # static analysis
```

## Third-party assets

- Fonts: [Space Grotesk](https://github.com/floriankarsten/space-grotesk) and [Inter](https://github.com/rsms/inter), bundled as variable fonts under the SIL Open Font License 1.1 (see `core/designsystem/fonts-licenses/`).
- Map data © OpenStreetMap contributors, tiles by [OpenFreeMap](https://openfreemap.org).
