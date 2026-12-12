package com.fj.menu;

import android.app.Activity;
import android.content.Context;
import android.util.Log;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.util.List;
import java.util.Map;

/** Writes a snapshot of the live Fusion runtime into a text file for offline analysis. */
public final class AutoDump {

    private static final String TAG = "FJMOD";

    private AutoDump() {
    }

    public static File dir(Context ctx) {
        File d = null;
        try {
            d = ctx.getExternalFilesDir(null);
        } catch (Throwable ignored) {
        }
        if (d == null) {
            d = ctx.getFilesDir();
        }
        return d;
    }

    public static void run(Activity activity, String tag) {
        StringBuilder sb = new StringBuilder();
        try {
            Object app = Fusion.app(activity);
            sb.append("# tag=").append(tag).append('\n');
            sb.append("# activity=").append(activity.getClass().getName()).append('\n');
            if (app == null) {
                sb.append("app=null\n");
            } else {
                sb.append("# appClass=").append(app.getClass().getName()).append('\n');
                sb.append("frame=").append(Fusion.frameIndex(app)).append('\n');
                Object run = Fusion.run(app);
                sb.append("run=").append(run).append('\n');
                if (run != null) {
                    sb.append("rhNObjects=").append(Fusion.intField(run, "rhNObjects"))
                            .append(" rhMaxObjects=").append(Fusion.intField(run, "rhMaxObjects"))
                            .append(" rhMaxOI=").append(Fusion.intField(run, "rhMaxOI")).append('\n');
                }
                int ng = Fusion.globalCount(app);
                int ngs = Fusion.globalStringCount(app);
                sb.append("globals=").append(ng).append(" gstrings=").append(ngs).append('\n');
                for (int i = 0; i < ng; i++) {
                    Object cv = Fusion.globalValue(app, i);
                    sb.append("G").append(i).append('=').append(Fusion.globalGet(app, i))
                            .append(" type=").append(Fusion.call(cv, "getType"))
                            .append(" str=\"").append(Fusion.call(cv, "getString")).append("\"\n");
                }
                for (int i = 0; i < ngs; i++) {
                    sb.append("S").append(i).append("=\"").append(Fusion.globalString(app, i)).append("\"\n");
                }
                List<Fusion.Obj> objs = Fusion.objects(app);
                sb.append("objects=").append(objs.size()).append('\n');
                Object[] oil = Fusion.oiList(app);
                if (oil != null) {
                    sb.append("oicount=").append(oil.length).append('\n');
                    for (int i = 0; i < oil.length; i++) {
                        if (oil[i] == null) {
                            continue;
                        }
                        sb.append("OI i=").append(i)
                                .append(" name=").append(String.valueOf(Fusion.field(oil[i], "oilName")))
                                .append(" type=").append(Fusion.intField(oil[i], "oilType"))
                                .append('\n');
                    }
                }
                for (int i = 0; i < objs.size(); i++) {
                    Fusion.Obj o = objs.get(i);
                    sb.append("OBJ idx=").append(o.index)
                            .append(" oi=").append(Fusion.oilIndex(o))
                            .append(" name=").append(o.name)
                            .append(" cls=").append(o.raw.getClass().getSimpleName())
                            .append(" x=").append(Fusion.intField(o.raw, "hoX"))
                            .append(" y=").append(Fusion.intField(o.raw, "hoY"))
                            .append(" vis=").append(Fusion.visible(o) ? 1 : 0)
                            .append(" flags=").append(Fusion.intField(o.raw, "hoFlags"))
                            .append(" rsf=").append(Fusion.intField(Fusion.field(o.raw, "ros"), "rsFlags"));
                    if (o.counter) {
                        sb.append(" value=").append(Fusion.counterGet(o));
                    }
                    // alterable values of the object (rov -> rvValues)
                    Object rov = Fusion.field(o.raw, "rov");
                    Object rvValues = rov == null ? null : Fusion.field(rov, "rvValues");
                    if (rvValues instanceof Object[]) {
                        Object[] arr = (Object[]) rvValues;
                        sb.append(" alt=[");
                        for (int k = 0; k < arr.length && k < 12; k++) {
                            if (k > 0) {
                                sb.append(',');
                            }
                            sb.append(arr[k] == null ? "null" : String.valueOf(Fusion.call(arr[k], "getInt")));
                        }
                        sb.append(']');
                    }
                    sb.append('\n');
                }
            }
        } catch (Throwable t) {
            sb.append("EXCEPTION: ").append(t).append('\n');
            Log.e(TAG, "dump", t);
        }

        // logcat, truncated
        String[] lines = sb.toString().split("\n");
        for (int i = 0; i < lines.length && i < 120; i++) {
            Log.i(TAG, lines[i]);
        }

        // file
        File d = dir(activity);
        if (d != null) {
            File f = new File(d, "fnaf_dump_" + tag + ".txt");
            try {
                if (!d.exists()) {
                    d.mkdirs();
                }
                FileOutputStream fos = new FileOutputStream(f, false);
                OutputStreamWriter w = new OutputStreamWriter(fos, "UTF-8");
                w.write(sb.toString());
                w.flush();
                w.close();
                fos.close();
                Log.i(TAG, "dump written: " + f.getAbsolutePath());
            } catch (Throwable t) {
                Log.e(TAG, "dump write failed: " + f, t);
            }
        }
    }
}
