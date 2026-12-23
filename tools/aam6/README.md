# AAM6 view reuse experiment

This standalone phone APK tests whether an existing Android screen can be placed inside a wrapper without rewriting the screen. It has no Android Auto service or connection to AAM5. It requests no permissions.

## Findings

In the supplied Xtream Player Free 2.6.22 APK, regular CarService.getCarActivity returns MainCarActivity. Its base class inflates a layout and passes a View through setContentView to Google's CarActivityHost. Its cursor helper calls View.dispatchTouchEvent. FS Play Advanced uses a separate navigation service whose AdvancedScreen creates a virtual display. The regular entry path inspected did not directly call Shizuku or the accessibility service. Other parts of the APK include related code. Static inspection cannot establish which paths execute on a specific head unit.

Wrapper.java observes activity creation within its own process. It moves a single existing content child into a frame in the same activity window. It leaves the original listeners and state intact. Sample.java contains two ordinary screens and has no dependency on Wrapper. Multiple content children are skipped. A later setContentView can replace the wrapper.

On a fresh Android 13 emulator, the test passed text entry, scrolling, selecting a track, a second activity, Back, and restoration of scroll position and text after sleep/wake. During sleep the activity paused and stopped. No continued rendering was demonstrated.

## Feasibility

The current prototype only has access to its own activity. It cannot transfer an arbitrary app window to the car. Android's [cross-app activity embedding](https://developer.android.com/develop/ui/views/layout/activity-embedding) requires the target app to allow embedding and is a different mechanism. The [documented car templates](https://developer.android.com/design/ui/cars/guides/templates/overview) do not expose a general-purpose View host for this use. The old CarActivityHost path remains unverified as a supported third-party API.

Keep AAM5 separate. There is no evidence yet that wrapping arbitrary APKs this way will preserve Maps navigation or fix locked-screen rendering. Compose, video surfaces, real APK injection, process death, DHU and hardware were not tested.

## Reproduce on Windows

Run tools/aam6/build.ps1 with JDK 17, Android SDK platform 33 and Build Tools 34.0.0. The script uses a disposable local signing key under TEMP and writes export/AAM6-View-Test.apk. Use only for testing.

With a dedicated Android 13 emulator named AAM6 running on port 5596 at 720 by 1280 pixels and 320 dpi, run `python tools/aam6/smoke.py`. The test installs the sample, enters text, switches screens, sleeps and wakes that emulator. It checks the emulator name before installation.
