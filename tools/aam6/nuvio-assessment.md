# AAM6 decision for Nuvio 1.1 arm64

**Hold the general-purpose patcher.** The installed interface could be a candidate for a same-app View experiment. No verified host was found for the complete interface alongside Maps. The phone prototype alone does not establish that path.

## Static evidence

Examined the DEX method references in import/nuvio1-1-arm64-v8a-release.apk. The short names below are specific to this build.

- MainActivity.onCreate inspects its content container, reuses or constructs ta1 with MainActivity as context, calls setParentCompositionContext and setContent, and installs the view using setContentView. It checks three owner references on the decor view and installs missing tags. ta1 extends p0, a ViewGroup with Compose composition strategy, attachment and window-token handling. Reparenting does not replace the original activity context or transfer those decor tags.
- The [catalog experiment](catalog/README.md) explicitly provided owners and kept state outside the composition. It did not test how Nuvio restores a composition after detachment.
- jm6 constructs a Media3 PlayerView. Media3 has a SurfaceView path. The APK also contains an mpv SurfaceView with surfaceCreated, surfaceChanged and surfaceDestroyed callbacks. Static references do not identify the active player for any specific clip. Moving a menu would not establish that an existing video surface survives.
- PlayerNowPlayingService extends android.app.Service. MainActivity has picture-in-picture callbacks. No direct CarActivityHost call or Presentation constructor call was found in the decoded method references. Dynamic behavior was not tested.

## Decision criteria

A supported Android Auto host for the required UI, continued Maps guidance, and evidence from another unrelated app are all missing. See the [hosting assessment](hosting-assessment.md). No APK was modified or installed. A media browser would be a separate product decision because it would replace the original browsing UI.
