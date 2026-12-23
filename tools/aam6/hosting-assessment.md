# AAM6 hosting assessment

**Decision.** Keep AAM5 unchanged. The phone wrapper passed its same-window tests. No documented Android Auto interface reviewed accepts an arbitrary phone screen alongside active navigation while driving.

## What the evidence shows

- The AAM6 View Test preserved the original View and its listeners inside the same Activity. It never moved the View into a car host or another window.
- Xtream Player Free 2.6.22 returns MainCarActivity from its regular CarService. The inherited setContentView path hands a View to CarActivityHost. FS Play Advanced has its own navigation service. Static analysis cannot establish which path runs on a particular vehicle or whether an unrelated app could use the same host.
- Original Nuvio 1.1 arm64 declares PlayerNowPlayingService. It exposes no standard media browser or Media3 library service intent filter. Its DEX includes Media3 and Compose references. Library references alone do not expose a catalog.
- In the [previous media experiment](../media-experiment/NowPlayingBrowser.java), onLoadChildren returns zero or one playable item at the root and no children elsewhere. A full catalog would need a data source and handlers connecting selections to playback.

## Hosting choices

- [Android Auto media](https://developer.android.com/training/cars/media) supports audio browsing and playback. [Templated media](https://developer.android.com/training/cars/apps/media) offers layouts managed by the car host. Neither contract accepts the existing phone Activity as its screen. A media integration need not claim navigation ownership. Simultaneous guidance still needs a runtime test.
- [Map surfaces](https://developer.android.com/training/cars/apps/library/draw-maps) support navigation, POI and weather map content. Changing categories does not establish support for a general app screen.
- [Parked activities](https://developer.android.com/training/cars/parked/auto) can display eligible apps' interfaces under parked-mode constraints.
- Xtream's CarActivityHost is absent from the [public integration paths reviewed](https://developer.android.com/training/cars). This does not prove it is unavailable on every host. No evidence establishes a public compatibility contract for third-party wrappers.

## Decision criteria

Reopen the generic wrapper proposal if a documented host accepts an app-supplied UI in the intended mode. Require a second, unrelated app and a live test in which Maps retains the route without needing Start again. Check screen sleep separately from session restoration.

If audio browsing becomes an acceptable separate objective, first test a multi-item sample catalog and verify that selecting another item changes playback without ending guidance. Nuvio catalog integration would be separate work.
