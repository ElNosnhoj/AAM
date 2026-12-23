# Experiment 4 — Compose catalog

This is a standalone synthetic Android test. It has no Android Auto entry or Android Auto host. It does not patch other apps.

On the Android 13 AAM6 emulator, the same ComposeView moved from display 0 to a private presentation and back. The search for 1 narrowed 60 items to 15. Scrolling moved the first visible index to 1. Opening Track 11 started the local H.264 test pattern. The center-region change counter advanced from 7 to 72 in 5.35 seconds. Back returned to the same index. During a second transfer, shell text input on the secondary display changed the query to 12. The host stopped on Home and resumed when reopened, and returning the view showed the single result. Image elements used tinted Android artwork. Image fidelity was not separately measured.

The presentation received an existing View, but the app supplied lifecycle, saved-state and ViewModel owners and kept list and query state outside the composition. The View kept density 2.0 on the 160 dpi destination. The video started after transfer. This does not establish seamless migration of active playback, process recreation, secure-lock behavior for Compose, or compatibility with arbitrary APKs.

Build with the repository Android Gradle wrapper using -p tools/aam6/catalog assembleDebug and JDK 17. Run check.py on the dedicated unsecured 720 × 1280 AAM6 emulator on port 5596 for the primary transfer and video trace. The second transfer and Home test were separate manual checks. The test clip is four seconds of locally generated FFmpeg testsrc2 at 320 × 180 and 12 fps.

Decision: stop adding sample screens. The remaining product question is whether a documented Android Auto host can accept an existing UI without interrupting Maps. See [hosting assessment](../hosting-assessment.md).
