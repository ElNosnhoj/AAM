# AAM6 window comparison

This test renders synthetic content into two 800 × 400 private virtual displays. Both use PRESENTATION and OWN_CONTENT_ONLY. Neither requests a wake lock. No phone, car host or network service is involved.

A is a separate Activity. Android 13 denied a normal app launch on this virtual display, so the runner starts the exported test Activity using the emulator shell. B is a Presentation made by the test app. The app first attaches a button to its main window, then moves that same button into B. Both buttons change color and text every 200 ms. Each ImageReader counts received frames and changes to a background pixel independently.

## Android 13 emulator results

Window Manager confirmed BASE_APPLICATION for A and PRIVATE_PRESENTATION for B. The main Activity stopped. The emulator reported Asleep and secure=false. From 10:24:06.149 to 10:24:14.205, while interactive=false, A advanced from 76/72 to 116/112 frames/changes. B advanced from 106/103 to 146/143. Both produced 40 changed frames over roughly eight seconds. A did not log a stop.

Both windows logged one click before sleep. Neither logged a click from the shell taps during sleep. Separate taps after waking increased both counts to two. This tests shell input only. It does not test Android Auto input forwarding.

The result demonstrates View reuse and continued rendering on this emulator. It does not demonstrate a Presentation advantage or reproduce the secure Pixel lock condition. Device, OS, host and lock state all differ. A useful next comparison would run both tests under the same secure lock conditions with synthetic content only.

## Experiment 3 — temporary PIN on the same Android 13 emulator

The installed probe and display flags were unchanged. Lock settings showed no credential before the test, a PIN during it and no credential after cleanup. Window policy initially reported secure=true during startup even without a credential, so the test checked the credential type separately. Each interval below had the same wakefulness and keyguard visibility at both endpoints.

| State | Emulator time | A frames / pixel changes | B frames / pixel changes |
| --- | --- | --- | --- |
| Awake, unlocked | 10:34:28–32 | 39/14 → 59/34 | 35/34 → 55/54 |
| Asleep, locked | 10:34:41–45 | 72/46 → 72/46 | 100/99 → 120/119 |
| Awake, still locked | 10:34:47–51 | 72/46 → 72/46 | 130/129 → 149/148 |
| Awake, unlocked again | 10:34:56–10:35:01 | 77/50 → 102/75 | 174/173 → 199/198 |

The host stopped at 10:34:34.671 and Activity A stopped at 10:34:34.984. A resumed at 10:34:55.773 after PIN entry. B continued changing its output even while its host was stopped. Waking alone did not restore A. This reproduces the rendering difference with synthetic content. It does not establish interactive input during lock, support for complex app screens, or Android Auto compatibility. The original compare.py runs the unsecured test only.

## Reproduction

On Windows with JDK 17, SDK platform 33 and Build Tools 34.0.0, run build.ps1 in this directory. The APK is a test fixture, not a patcher. With only the dedicated AAM6 emulator on port 5596, install export/AAM6-Window-Test.apk using adb -s emulator-5596 install -r and run compare.py with Python. The runner checks the emulator name, restarts the sample, launches A, sends taps and sleeps and wakes the emulator. Run against the test emulator only.
