package dev.aam.wrapper;

import android.app.*;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import android.util.Log;

// Same-window experiment. No dependencies on the sample activity or its view IDs.
public final class Wrapper extends Application implements Application.ActivityLifecycleCallbacks {
    public void onCreate() {
        super.onCreate();
        registerActivityLifecycleCallbacks(this);
    }

    public void onActivityPostCreated(Activity activity, Bundle state) {
        ViewGroup content = activity.findViewById(android.R.id.content);
        if (content == null || content.getChildCount() != 1) return;
        View original = content.getChildAt(0);
        ViewGroup.LayoutParams params = original.getLayoutParams();
        LinearLayout shell = new LinearLayout(activity);
        shell.setOrientation(LinearLayout.VERTICAL);
        TextView header = new TextView(activity);
        header.setBackgroundColor(0xff123f46);
        header.setTextColor(0xffffffff);
        header.setTextSize(15);
        header.setGravity(Gravity.CENTER);
        header.setText("AAM6    /    " + activity.getClass().getSimpleName());
        int height = Math.round(48 * getResources().getDisplayMetrics().density);
        shell.addView(header, -1, height);
        FrameLayout body = new FrameLayout(activity);
        shell.addView(body, new LinearLayout.LayoutParams(-1, 0, 1));
        content.removeView(original);
        body.addView(original, params);
        content.addView(shell, -1, -1);
        Log.i("AAM6", "Wrapped " + activity.getClass().getSimpleName() +
                " original=" + (original == body.getChildAt(0)));
    }

    public void onActivityCreated(Activity a, Bundle b) {}
    public void onActivityStarted(Activity a) {}
    public void onActivityResumed(Activity a) { Log.i("AAM6", "Resumed " + a.getLocalClassName()); }
    public void onActivityPaused(Activity a) { Log.i("AAM6", "Paused " + a.getLocalClassName()); }
    public void onActivityStopped(Activity a) { Log.i("AAM6", "Stopped " + a.getLocalClassName()); }
    public void onActivitySaveInstanceState(Activity a, Bundle b) {}
    public void onActivityDestroyed(Activity a) {}
}
