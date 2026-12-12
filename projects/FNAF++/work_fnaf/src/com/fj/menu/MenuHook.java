package com.fj.menu;

import android.app.Activity;
import android.app.Application;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.ViewGroup;
import android.view.Window;

/**
 * Installs the mod menu on the game activity through the application lifecycle.
 * No compile-time dependency on the game classes: the Fusion app object is found
 * by reflecting the public field MMFRuntime.app.
 */
public final class MenuHook implements Application.ActivityLifecycleCallbacks {

    private static final String TAG = "FJMOD";
    private static MenuHook sInstance;

    private final Handler mHandler = new Handler(Looper.getMainLooper());
    private ModMenu mMenu;
    private boolean mDumped;

    private MenuHook() {
    }

    public static void install(Application app) {
        try {
            if (sInstance != null) {
                return;
            }
            sInstance = new MenuHook();
            app.registerActivityLifecycleCallbacks(sInstance);
            Log.i(TAG, "MenuHook installed");
        } catch (Throwable t) {
            Log.e(TAG, "install failed", t);
        }
    }

    private void attach(Activity activity) {
        try {
            Object app = Fusion.app(activity);
            if (app == null) {
                return;
            }
            Window w = activity.getWindow();
            if (w == null) {
                return;
            }
            ViewGroup decor = (ViewGroup) w.getDecorView();
            if (decor == null) {
                return;
            }
            if (mMenu == null) {
                mMenu = new ModMenu(activity);
            }
            mMenu.attachTo(decor);
            Log.i(TAG, "attached to " + activity.getClass().getName());
        } catch (Throwable t) {
            Log.e(TAG, "attach failed", t);
        }
    }

    /** Dump once the runtime is actually running (objects present), retry a few times. */
    private void scheduleDump(final Activity activity, final int attempt) {
        if (mDumped) {
            return;
        }
        mHandler.postDelayed(new Runnable() {
            public void run() {
                try {
                    Object app = Fusion.app(activity);
                    int n = app == null ? 0 : Fusion.objects(app).size();
                    int frame = app == null ? -1 : Fusion.frameIndex(app);
                    // 夜战帧（4）对象多，等它到了再 dump，才能拿到全部 OI
                    if (frame == 4 && n > 50) {
                        mDumped = true;
                        AutoDump.run(activity, "night");
                        Log.i(TAG, "night dump at attempt " + attempt + " objects=" + n);
                    } else if (attempt < 120) {
                        scheduleDump(activity, attempt + 1);
                    }
                } catch (Throwable t) {
                    Log.e(TAG, "dump retry", t);
                }
            }
        }, 2500);
    }

    @Override
    public void onActivityCreated(Activity activity, Bundle b) {
    }

    @Override
    public void onActivityStarted(Activity activity) {
    }

    @Override
    public void onActivityResumed(Activity activity) {
        attach(activity);
        if (!mDumped) {
            scheduleDump(activity, 0);
        }
    }

    @Override
    public void onActivityPaused(Activity activity) {
    }

    @Override
    public void onActivityStopped(Activity activity) {
    }

    @Override
    public void onActivitySaveInstanceState(Activity activity, Bundle b) {
    }

    @Override
    public void onActivityDestroyed(Activity activity) {
        if (mMenu != null) {
            mMenu.detach();
        }
    }
}
