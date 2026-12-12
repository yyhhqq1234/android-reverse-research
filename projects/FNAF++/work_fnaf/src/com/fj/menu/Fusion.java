package com.fj.menu;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

/**
 * Clickteam Fusion 2.5 Android runtime bridge (pure reflection, no compile-time deps).
 *
 * Chain: Activity.app (CRunApp) -> CRunApp.run (CRun)
 *        CRun.rhObjectList : CObject[]
 *        CObject.hoOiList   : CObjInfo  -> oilName (object type name)
 *        Objects.CCounter.rsValue : Expressions.CValue
 *        CRunApp.getGlobalValueAt(i) : CValue
 *        CRunApp.getGlobalStringAt(i) : String
 */
public final class Fusion {

    public static final class Obj {
        public final int index;
        public final String name;
        public final Object raw;
        public final Object info;
        public final boolean counter;

        Obj(int index, String name, Object raw, Object info) {
            this.index = index;
            this.name = name;
            this.raw = raw;
            this.info = info;
            this.counter = raw.getClass().getName().endsWith(".CCounter");
        }
    }

    private Fusion() {
    }

    /* ---------------- reflection helpers ---------------- */

    public static Object field(Object o, String name) {
        if (o == null) {
            return null;
        }
        try {
            Class<?> c = o.getClass();
            while (c != null && c != Object.class) {
                try {
                    Field f = c.getDeclaredField(name);
                    f.setAccessible(true);
                    return f.get(o);
                } catch (NoSuchFieldException e) {
                    c = c.getSuperclass();
                }
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    public static boolean setField(Object o, String name, Object v) {
        if (o == null) {
            return false;
        }
        try {
            Class<?> c = o.getClass();
            while (c != null && c != Object.class) {
                try {
                    Field f = c.getDeclaredField(name);
                    f.setAccessible(true);
                    f.set(o, v);
                    return true;
                } catch (NoSuchFieldException e) {
                    c = c.getSuperclass();
                }
            }
        } catch (Throwable ignored) {
        }
        return false;
    }

    public static int intField(Object o, String name) {
        Object v = field(o, name);
        if (v instanceof Number) {
            return ((Number) v).intValue();
        }
        return 0;
    }

    /**
     * Fusion visibility: objectShow() sets CRSpr.rsFlags bit 0x20, objectHide() clears it.
     * (verified against Actions/ACT_EXTHIDE -> CRun.objectHide / objectShow)
     */
    public static boolean visible(Obj o) {
        Object ros = field(o.raw, "ros");
        if (ros == null) {
            return false;
        }
        return (intField(ros, "rsFlags") & 0x20) != 0;
    }

    /** CValue.forceInt(int)：写可变值的整数值 */
    public static void forceInt(Object value, int v) {
        call(value, "forceInt", new Class<?>[]{int.class}, new Object[]{Integer.valueOf(v)});
    }

    public static Object call(Object o, String name) {
        return call(o, name, new Class<?>[0], new Object[0]);
    }

    public static Object call(Object o, String name, Class<?>[] sig, Object[] args) {
        if (o == null) {
            return null;
        }
        try {
            Method m = o.getClass().getMethod(name, sig);
            m.setAccessible(true);
            return m.invoke(o, args);
        } catch (Throwable ignored) {
        }
        return null;
    }

    /** 对象在帧里的 OI 序号（事件表里的 objectInfo 就是它） */
    /** 帧的 OI 表（事件里的 objectInfo 就是它的下标） */
    public static Object[] oiList(Object app) {
        Object run = run(app);
        Object arr = run == null ? null : field(run, "rhOiList");
        return arr instanceof Object[] ? (Object[]) arr : null;
    }

    public static int oilIndex(Obj o) {
        Object oil = field(o.raw, "hoOiList");
        return oil == null ? -1 : intField(oil, "oilIndex");
    }

    public static int callInt(Object o, String name) {
        Object v = call(o, name);
        return v instanceof Integer ? ((Integer) v).intValue() : 0;
    }

    /** 反射调用运行时的静态方法（例如 RunLoop.CRun.objectHide / objectShow） */
    public static Object callStatic(String className, String method, String argClass, Object arg) {
        try {
            Class<?> owner = Class.forName(className);
            Class<?> argT = Class.forName(argClass);
            java.lang.reflect.Method m = owner.getMethod(method, argT);
            m.setAccessible(true);
            return m.invoke(null, arg);
        } catch (Throwable ignored) {
            return null;
        }
    }

    /** 调 CRun.objectHide(CObject)：清可见位 0x20 并触发 obHide() */
    public static boolean hide(Object rawObject) {
        return callStatic("RunLoop.CRun", "objectHide", "Objects.CObject", rawObject) != null;
    }

    /* ---------------- app / run ---------------- */

    public static Object app(Object activity) {
        return field(activity, "app");
    }

    public static Object run(Object app) {
        return field(app, "run");
    }

    /** True when the activity carries the Fusion runtime app object. */
    public static boolean isFusionActivity(Object activity) {
        return app(activity) != null;
    }

    /* ---------------- objects ---------------- */

    public static List<Obj> objects(Object app) {
        List<Obj> out = new ArrayList<Obj>();
        Object run = run(app);
        if (run == null) {
            return out;
        }
        Object[] list = (Object[]) field(run, "rhObjectList");
        if (list == null) {
            return out;
        }
        for (int i = 0; i < list.length; i++) {
            Object o = list[i];
            if (o == null) {
                continue;
            }
            Object info = field(o, "hoOiList");
            Object nm = info == null ? null : field(info, "oilName");
            String name = nm instanceof String ? (String) nm : ("obj#" + i);
            out.add(new Obj(i, name, o, info));
        }
        return out;
    }

    public static Obj findObject(Object app, String name) {
        List<Obj> list = objects(app);
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).name.equals(name)) {
                return list.get(i);
            }
        }
        return null;
    }

    /* ---------------- counter value ---------------- */

    public static int counterGet(Obj o) {
        Object cv = field(o.raw, "rsValue");
        return callInt(cv, "getInt");
    }

    public static double counterGetD(Obj o) {
        Object cv = field(o.raw, "rsValue");
        Object v = call(cv, "getDouble");
        return v instanceof Double ? ((Double) v).doubleValue() : 0d;
    }

    public static boolean counterSet(Obj o, double value) {
        Object cv = field(o.raw, "rsValue");
        if (cv == null) {
            return false;
        }
        Class<?> cvClass = cv.getClass();
        if (value == Math.rint(value) && Math.abs(value) < 2.0e9d) {
            Object r = call(cv, "forceInt", new Class<?>[]{int.class}, new Object[]{Integer.valueOf((int) value)});
            if (r != null) {
                return true;
            }
        }
        Object r = call(cv, "forceDouble", new Class<?>[]{double.class}, new Object[]{Double.valueOf(value)});
        return r != null;
    }

    /* ---------------- global values / strings ---------------- */

    public static int globalCount(Object app) {
        return callInt(app, "getNGlobalValues");
    }

    public static int globalStringCount(Object app) {
        return callInt(app, "getNGlobalStrings");
    }

    public static Object globalValue(Object app, int i) {
        return call(app, "getGlobalValueAt", new Class<?>[]{int.class}, new Object[]{Integer.valueOf(i)});
    }

    public static int globalGet(Object app, int i) {
        return callInt(globalValue(app, i), "getInt");
    }

    public static boolean globalSet(Object app, int i, double v) {
        Object cv = globalValue(app, i);
        if (cv == null) {
            return false;
        }
        if (v == Math.rint(v) && Math.abs(v) < 2.0e9d) {
            Object r = call(cv, "forceInt", new Class<?>[]{int.class}, new Object[]{Integer.valueOf((int) v)});
            if (r != null) {
                return true;
            }
        }
        Object r = call(cv, "forceDouble", new Class<?>[]{double.class}, new Object[]{Double.valueOf(v)});
        return r != null;
    }

    public static String globalString(Object app, int i) {
        Object v = call(app, "getGlobalStringAt", new Class<?>[]{int.class}, new Object[]{Integer.valueOf(i)});
        return v instanceof String ? (String) v : "";
    }

    /* ---------------- frame info ---------------- */

    public static int frameIndex(Object app) {
        return intField(app, "currentFrame");
    }

    public static String frameName(Object app, int idx) {
        Object frame = field(app, "frame");
        Object nm = frame == null ? null : field(frame, "name");
        return nm instanceof String ? (String) nm : "";
    }
}
