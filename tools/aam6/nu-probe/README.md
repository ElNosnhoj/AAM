# Nuvio runtime baseline for AAM6

The supplied import/nuvio1-1-arm64-v8a-release.apk identifies itself as com.nuvio.app 1.0.1 (160). Its SHA-256 is 17b40a124b8b238e25c6e5831e66dca49772f35bea145e5e6ec5499668848957. The diagnostic copy adds an unexported observer and classes5.dex, retains the package ID and uses a local test signature. All 25 original native and DEX entries compared byte-for-byte equal. Use only on the isolated test emulator.

## Observations

- Android 13 x86-64 rejected the ARM64 package. Android 11 Google APIs x86-64 with ARM64 translation accepted it. This was a phone-window test with no Android Auto host or secure PIN.
- Guest profile AAMTest loaded the local four-second pattern through the ordinary add-on catalog, details, stream selection and player. HTTP requests included the full clip and a byte range. The player reached 00:04 / 00:04.
- Root ta1@257692721 attached at startup. AndroidComposeView@190153920 was present. Opening the player added an Android SurfaceView and an n00 view with two 1280 by 720 surfaces. Their roles were not identified.
- With the finished player open, Home and sleep each paused Activity 74189348. Both surfaces were destroyed before stop and recreated after resume. No Compose detach was logged. PID 5852 and the visible layout signature survived both transitions. The signature compares component types, resource IDs and bounds. This does not establish uninterrupted playback.
- The first background process termination request left the player process running. After closing the player, a second request ended it. Returning to the task created PID 7720, Activity 232495441 with saved state, root ta1@254454512 and AndroidComposeView@117913005. The clip details page returned. A cached root reference alone cannot handle this case.

## Reproduction

Use build.py from this directory with Windows SDK Build Tools 34, platform 33, JDK 17 and the repository ARSCLib. The signed file goes to the temporary directory. On a clean AAM6Native emulator on port 5594, install that APK and use adb reverse for tcp:18939 on that emulator only. Run fixture.py, select Continue Without Account, create a local profile and add http://127.0.0.1:18939/manifest.json through Content & Discovery. Play the local pattern. Run check.py for the Home and sleep checks. Process recreation was a separate manual test. Stop the fixture and remove the port mapping afterward.

This establishes the unmodified activity behavior under observation. No View was moved into a presentation. The test provides no evidence of car host compatibility, Maps coexistence or locked-screen playback.
