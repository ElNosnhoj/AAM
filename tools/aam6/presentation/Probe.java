package dev.aam.compare;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.hardware.display.*;
import android.media.*;
import android.os.*;
import android.util.Log;
import android.view.*;
import android.widget.*;

public final class Probe extends Activity {
    static final String TAG = "AAM6Probe";
    final Handler main = new Handler(Looper.getMainLooper());
    final Output[] outputs = new Output[2];
    Presentation presentation;
    TextView status;
    static final int W = 800, H = 400;

    static final class Tile extends Button implements Runnable {
        final String name;
        int ticks, taps;
        Tile(Context c, String name) {
            super(c);
            this.name = name;
            setTextColor(Color.WHITE);
            setTextSize(24);
            setOnClickListener(v -> Log.i(TAG, name + " click=" + ++taps));
        }
        protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            run();
        }
        protected void onDetachedFromWindow() {
            removeCallbacks(this);
            super.onDetachedFromWindow();
        }
        public void run() {
            ticks++;
            setBackgroundColor(Color.rgb(30 + ticks % 180, 75, 108));
            setText(name + "   Frame " + ticks + "   Taps " + taps);
            postDelayed(this, 200);
        }
    }

    final class Output {
        final ImageReader reader = ImageReader.newInstance(W, H, PixelFormat.RGBA_8888, 3);
        final VirtualDisplay vd;
        int frames, changes, previous;
        Output(String name) {
            reader.setOnImageAvailableListener(r -> {
                try (Image image = r.acquireLatestImage()) {
                    if (image == null) return;
                    Image.Plane plane = image.getPlanes()[0];
                    int pixel = plane.getBuffer().getInt(100 * plane.getRowStride() + 120 * plane.getPixelStride());
                    if (frames++ > 0 && previous != pixel) changes++;
                    previous = pixel;
                }
            }, main);
            vd = getSystemService(DisplayManager.class).createVirtualDisplay("AAM6-" + name,
                    W, H, 160, reader.getSurface(), DisplayManager.VIRTUAL_DISPLAY_FLAG_PRESENTATION
                    | DisplayManager.VIRTUAL_DISPLAY_FLAG_OWN_CONTENT_ONLY);
            Log.i(TAG, name + " id=" + vd.getDisplay().getDisplayId());
        }
        String stats() {
            return frames + "/" + changes;
        }
        void close() {
            vd.release();
            reader.close();
        }
    }

    protected void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        status = new TextView(this);
        status.setTextSize(18);
        status.setPadding(32, 80, 32, 32);
        root.addView(status);
        Tile reused = new Tile(this, "B");
        root.addView(reused);
        setContentView(root);
        main.postDelayed(() -> {
            if (isFinishing()) return;
            Log.i(TAG, "B attached before move=" + reused.isAttachedToWindow());
            root.removeView(reused);
            outputs[0] = new Output("A");
            outputs[1] = new Output("B");
            presentation = new Presentation(this, outputs[1].vd.getDisplay());
            presentation.setContentView(reused);
            presentation.show();
            reused.post(() -> Log.i(TAG, "B same view=" + (reused.isAttachedToWindow()
                    && reused.getDisplay().getDisplayId() == outputs[1].vd.getDisplay().getDisplayId())));
            // A is launched by the emulator test runner after display creation.
            report();
        }, 800);
    }
    void report() {
        String line = "interactive=" + getSystemService(PowerManager.class).isInteractive()
                + " A=" + outputs[0].stats() + " B=" + outputs[1].stats();
        Log.i(TAG, line);
        status.setText("AAM6   /   Window test\n\nFrames received / pixel changes\n\nA   Activity\nB   Presentation\n\n" + line);
        main.postDelayed(this::report, 1000);
    }
    protected void onStop() {
        Log.i(TAG, "Host stopped");
        super.onStop();
    }
    protected void onDestroy() {
        main.removeCallbacksAndMessages(null);
        if (presentation != null) presentation.dismiss();
        for (Output output : outputs) if (output != null) output.close();
        super.onDestroy();
    }
    public static final class Target extends Activity {
        protected void onCreate(Bundle state) {
            super.onCreate(state);
            setContentView(new Tile(this, "A"));
        }
        protected void onStop() {
            Log.i(TAG, "A stopped");
            super.onStop();
        }
        protected void onResume() {
            super.onResume();
            Log.i(TAG, "A resumed");
        }
    }
}
