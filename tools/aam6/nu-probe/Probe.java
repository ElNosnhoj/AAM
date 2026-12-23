package dev.aam.diagnostics;

import android.app.*;
import android.content.*;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.*;
import java.util.*;

public final class Probe extends ContentProvider implements Application.ActivityLifecycleCallbacks {
    private final Set<View> seen = Collections.newSetFromMap(new WeakHashMap<View, Boolean>());
    private static void log(String s) { Log.i("NuvioProbe", s); }
    private static String id(Object o) { return o.getClass().getName()+"@"+System.identityHashCode(o); }
    public boolean onCreate() {
        ((Application)getContext().getApplicationContext()).registerActivityLifecycleCallbacks(this);
        log("registered");
        return true;
    }
    private void watch(View v) {
        if (!seen.add(v)) return;
        log("found "+id(v)+" attached="+v.isAttachedToWindow());
        v.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            public void onViewAttachedToWindow(View view) { log("attached "+id(view)); }
            public void onViewDetachedFromWindow(View view) { log("detached "+id(view)); }
        });
        if (v instanceof SurfaceView) {
            SurfaceHolder holder = ((SurfaceView)v).getHolder();
            log("surface valid="+holder.getSurface().isValid());
            holder.addCallback(new SurfaceHolder.Callback() {
                public void surfaceCreated(SurfaceHolder h) { log("surface created"); }
                public void surfaceDestroyed(SurfaceHolder h) { log("surface destroyed"); }
                public void surfaceChanged(SurfaceHolder h, int f, int w, int height) { log("surface "+w+"x"+height); }
            });
        }
    }
    private void scan(View v) {
        if (v.getClass().getName().contains("AndroidComposeView") || v instanceof SurfaceView
                || v instanceof TextureView) watch(v);
        if (v instanceof ViewGroup) {
            ViewGroup group = (ViewGroup)v;
            for (int i=0; i<group.getChildCount(); i++) scan(group.getChildAt(i));
        }
    }
    public void onActivityCreated(Activity a, Bundle state) {
        log("created "+id(a)+" restored="+(state!=null));
    }
    public void onActivityPostCreated(Activity a, Bundle state) {
        ViewGroup root = a.findViewById(android.R.id.content);
        if (root == null) return;
        Runnable inspect = () -> {
            for (int i=0; i<root.getChildCount(); i++) watch(root.getChildAt(i));
            scan(root);
        };
        root.getViewTreeObserver().addOnGlobalLayoutListener(inspect::run);
        inspect.run();
    }
    public void onActivityStarted(Activity a) { log("started "+id(a)); }
    public void onActivityResumed(Activity a) { log("resumed "+id(a)); }
    public void onActivityPaused(Activity a) { log("paused "+id(a)); }
    public void onActivityStopped(Activity a) { log("stopped "+id(a)); }
    public void onActivityDestroyed(Activity a) { log("destroyed "+id(a)); }
    public void onActivitySaveInstanceState(Activity a, Bundle b) { log("saving "+id(a)); }
    public String getType(Uri u) { return null; }
    public Cursor query(Uri u,String[] p,String s,String[] args,String order) { return null; }
    public int delete(Uri u,String s,String[] args) { return 0; }
    public int update(Uri u,ContentValues v,String s,String[] args) { return 0; }
    public Uri insert(Uri u,ContentValues v) { return null; }
}
