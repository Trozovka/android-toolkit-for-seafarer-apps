# Android Toolkit for seafarer apps

A small Android library module, shared across John Winsome Munar's offline-first Android
apps ([GPS Server for OpenCPN](https://github.com/Trozovka/gps-server-for-opencpn-free), PocketVDR, and
whatever comes next) so the same pattern is not written again in each project.

Developed by **John Winsome Munar**, Master Mariner ([captainmunar.com](https://captainmunar.com) · [GitHub](https://github.com/Trozovka)).

---

## For seafarers

You do not need to download this. It is not an app. It is a set of parts used inside my Android apps: the part that keeps an app running when the phone screen is off. If you use GPS Server for OpenCPN or PocketVDR, this is already inside them.

---

## For developers

The module is described below.

### `:reliability`

The permission/service pattern needed by any Android app that has to keep doing real work with
the screen off and Doze active:

- `WakeLockController` -- acquire/release a single partial wake lock keyed by a tag, scoped to one
  foreground service's lifecycle.
- `BatteryOptimizationHelper` -- check whether the app is exempt from battery optimization, and
  build the system settings intent to request the exemption.
- `LocationReliabilityPermissionFlow` -- the full fine/coarse location -> background location ->
  `POST_NOTIFICATIONS` -> battery-optimization-exemption permission chain as a single reusable
  class, wired up via `ActivityResultContracts`. Construct it as an Activity property (not inside
  `onCreate`, since Activity Result registration requires that timing), call `begin()`, get an
  `onReady` callback once every step is satisfied.

Ships its own `AndroidManifest.xml` declaring the permissions it uses (`ACCESS_FINE_LOCATION`,
`ACCESS_COARSE_LOCATION`, `ACCESS_BACKGROUND_LOCATION`, `FOREGROUND_SERVICE`,
`FOREGROUND_SERVICE_LOCATION`, `WAKE_LOCK`, `POST_NOTIFICATIONS`,
`REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`) -- these merge automatically into any app that depends on
this module.

### Using this from another repo

The apps include this repo as a **git submodule** and resolve
the module by path in `settings.gradle.kts`, e.g.:

```kotlin
include(":reliability")
project(":reliability").projectDir = file("trozovka-android-toolkit/reliability")
```

Bugfixes and improvements go into this repo and get pulled into consumers via
`git submodule update --remote` -- never patched separately in a consumer's own copy.

### Where this pattern came from

The module was taken out of the [GPS Server for OpenCPN](https://github.com/Trozovka/gps-server-for-opencpn-free)
project after the second app (PocketVDR) needed the same foreground-service logic, so there is one copy to maintain.

## Licence

GNU General Public License, version 3. See [LICENSE](LICENSE) for the full text.

Copyright (c) 2026 John Winsome Munar. Not a fork of, or derived from, any other project's source.

In plain words: you may read, build, change and share this code. If you pass on or publish a changed version,
or an app built with it, you must publish your source code under the same licence and keep the copyright notice.

Versions before 6 December 2026 were under the MIT licence, and those copies stay under it.
