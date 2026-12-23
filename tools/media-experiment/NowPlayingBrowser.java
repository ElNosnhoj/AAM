package experiment.media;

import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.media.MediaDescription;
import android.media.MediaMetadata;
import android.media.browse.MediaBrowser.MediaItem;
import android.media.session.MediaController;
import android.media.session.MediaSession;
import android.media.session.PlaybackState;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Process;
import android.service.media.MediaBrowserService;
import android.util.Log;

import java.lang.ref.Reference;
import java.lang.reflect.Field;
import java.util.Collections;
import java.util.List;

/** Read only this build's in-process player. No notification access or other apps' sessions. */
public final class NowPlayingBrowser extends MediaBrowserService {
    private static final String TAG = "NuvioMediaDebug";
    private static final String ROOT = "now";
    private static final String ITEM = "current";
    private static final String AUTO = "com.google.android.projection.gearhead";
    private final Handler main = new Handler(Looper.getMainLooper());
    private MediaSession bridge;
    private MediaController player;
    private Field ownerRef;
    private Field sessionField;
    private boolean failed;
    private MediaItem item;

    private final Runnable discover = new Runnable() {
        @Override public void run() {
            if (bridge == null) return;
            connect();
            if (!failed) main.postDelayed(this, 1500);
        }
    };

    private final MediaController.Callback updates = new MediaController.Callback() {
        @Override public void onMetadataChanged(MediaMetadata ignored) { publishItem(); }
        @Override public void onPlaybackStateChanged(PlaybackState ignored) { publishState(); }
        @Override public void onSessionDestroyed() { connect(); }
    };

    @Override public void onCreate() {
        super.onCreate();
        // A browser can set its token only once. Nuvio replaces its own session
        // when a player is recreated, so keep a stable transport endpoint.
        bridge = new MediaSession(this, TAG);
        bridge.setCallback(new MediaSession.Callback() {
            @Override public void onPlay() { send(PlaybackState.ACTION_PLAY, 0); }
            @Override public void onPause() { send(PlaybackState.ACTION_PAUSE, 0); }
            @Override public void onSeekTo(long pos) { send(PlaybackState.ACTION_SEEK_TO, pos); }
            @Override public void onPlayFromMediaId(String id, Bundle extras) {
                if (ITEM.equals(id)) onPlay();
            }
        }, main);
        setSessionToken(bridge.getSessionToken());
        // Do not take global media buttons or audio focus away from the real player.
        publishState();
        main.post(discover);
    }

    @Override public BrowserRoot onGetRoot(String pkg, int uid, Bundle hints) {
        if (uid != Process.myUid() && uid != Process.SYSTEM_UID) {
            if (!AUTO.equals(pkg)) return null;
            try {
                if (getPackageManager().getPackageUid(AUTO, 0) != uid) return null;
            } catch (PackageManager.NameNotFoundException e) { return null; }
        }
        Log.i(TAG, "Browser connected");
        return new BrowserRoot(ROOT, null);
    }

    @Override public void onLoadChildren(String id, Result<List<MediaItem>> result) {
        if (!ROOT.equals(id)) {
            result.sendResult(Collections.emptyList());
            return;
        }
        connect();
        result.sendResult(item == null ? Collections.emptyList() : Collections.singletonList(item));
    }

    @Override public void onLoadItem(String id, Result<MediaItem> result) {
        result.sendResult(ITEM.equals(id) ? item : null);
    }

    private MediaController findPlayer() {
        if (failed) return null;
        try {
            // These two fields are specific to versionCode 160. Nuvio's own
            // PlayerNowPlayingActionReceiver uses the same weak reference.
            if (ownerRef == null) {
                ownerRef = Class.forName("ifb").getDeclaredField("s");
                ownerRef.setAccessible(true);
                sessionField = Class.forName("ti").getDeclaredField("f");
                sessionField.setAccessible(true);
            }
            Reference<?> ref = (Reference<?>) ownerRef.get(null);
            Object owner = ref == null ? null : ref.get();
            if (owner == null) return null;
            MediaSession source = (MediaSession) sessionField.get(owner);
            return source != null && source.isActive() ? source.getController() : null;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError error) {
            Log.e(TAG, "Player lookup failed", error);
            failed = true;
            return null;
        }
    }

    private void connect() {
        if (bridge == null) return;
        MediaController next = findPlayer();
        if (next == player || (next != null && player != null &&
                next.getSessionToken().equals(player.getSessionToken()))) return;
        if (player != null) player.unregisterCallback(updates);
        player = next;
        if (player != null) player.registerCallback(updates, main);
        Log.i(TAG, player == null ? "Player detached" : "Player connected");
        publishItem();
        publishState();
    }

    private void send(long action, long pos) {
        connect();
        if (player == null) return;
        PlaybackState state = player.getPlaybackState();
        if (state == null || (state.getActions() & action) == 0) return;
        MediaController.TransportControls controls = player.getTransportControls();
        if (action == PlaybackState.ACTION_PLAY) controls.play();
        if (action == PlaybackState.ACTION_PAUSE) controls.pause();
        if (action == PlaybackState.ACTION_SEEK_TO) controls.seekTo(Math.max(0, pos));
    }

    private void publishState() {
        if (bridge == null) return;
        PlaybackState state = player == null ? null : player.getPlaybackState();
        if (state == null) {
            bridge.setPlaybackState(new PlaybackState.Builder()
                .setState(PlaybackState.STATE_ERROR, 0, 0)
                .setErrorMessage("Start audio in Nuvio Media Debug on your phone while parked.").build());
            return;
        }
        long actions = state.getActions() & (PlaybackState.ACTION_PLAY | PlaybackState.ACTION_PAUSE
                | PlaybackState.ACTION_SEEK_TO | PlaybackState.ACTION_PLAY_PAUSE);
        if ((actions & PlaybackState.ACTION_PLAY) != 0) actions |= PlaybackState.ACTION_PLAY_FROM_MEDIA_ID;
        bridge.setPlaybackState(new PlaybackState.Builder().setActions(actions)
                .setState(state.getState(), state.getPosition(), state.getPlaybackSpeed(), state.getLastPositionUpdateTime())
                .setBufferedPosition(state.getBufferedPosition()).setErrorMessage(state.getErrorMessage()).build());
    }

    private void publishItem() {
        if (bridge == null) return;
        MediaMetadata meta = player == null ? null : player.getMetadata();
        item = null;
        if (meta != null) {
            MediaDescription desc = meta.getDescription();
            Bitmap art = desc.getIconBitmap();
            if (art != null && Math.max(art.getWidth(), art.getHeight()) > 256) {
                float factor = 256f / Math.max(art.getWidth(), art.getHeight());
                art = Bitmap.createScaledBitmap(art, Math.max(1, Math.round(factor * art.getWidth())),
                    Math.max(1, Math.round(factor * art.getHeight())), true);
            }
            MediaMetadata.Builder safe = new MediaMetadata.Builder()
                .putString(MediaMetadata.METADATA_KEY_MEDIA_ID, ITEM)
                .putText(MediaMetadata.METADATA_KEY_TITLE, desc.getTitle() == null ? "Now playing" : desc.getTitle())
                .putText(MediaMetadata.METADATA_KEY_ARTIST, desc.getSubtitle());
            if (meta.containsKey(MediaMetadata.METADATA_KEY_DURATION))
                safe.putLong(MediaMetadata.METADATA_KEY_DURATION, meta.getLong(MediaMetadata.METADATA_KEY_DURATION));
            if (art != null) safe.putBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART, art);
            meta = safe.build();
            item = new MediaItem(meta.getDescription(), MediaItem.FLAG_PLAYABLE);
        }
        bridge.setMetadata(meta);
        notifyChildrenChanged(ROOT);
    }

    @Override public void onDestroy() {
        main.removeCallbacks(discover);
        if (player != null) player.unregisterCallback(updates);
        bridge.release();
        bridge = null;
        player = null;
        super.onDestroy();
    }
}
