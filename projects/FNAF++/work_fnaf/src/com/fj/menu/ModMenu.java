package com.fj.menu;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** In-game overlay menu: live inspection + value editing of the Fusion runtime. */
public final class ModMenu {

    private static final String TAG = "FJMOD";
    private static final int BG = 0xE6101418;
    private static final int FG = 0xFFE8F6FF;
    private static final int ACCENT = 0xFF00E5A0;
    private static final int DIM = 0xFF8FA3B0;
    private static final int BTN = 0xFF23303A;

    /** Known FNAF++ object names (from runtime dumps). */
    private static final String[] POWER_OBJS = {"Counter 22", "Counter 26"};
    private static final String CLOCK_OBJ = "CLOCKS";
    private static final String[] AI_TIMER_OBJS = {
            "Counter 4", "Counter 5", "Counter 8", "Counter 11", "Counter 13",
            "Counter 15", "Counter 16", "Counter 17", "Counter 18", "Counter 19",
            "Counter 20", "Counter 23", "Counter 24", "Counter 14"
    };
    private static final String[] HOUR_TIMER_OBJS = {"Counter 21", "Counter 9", "Counter 6", "Counter 10"};
    /** Custom Night sliders (verified by differential test 2026-12-12):
     *  FREDDY -> Freddy, FREDDY 2 -> Bonnie, FREDDY 3 -> Chica, FREDDY 4 -> Foxy. */
    private static final String[] AI_SLIDERS = {"FREDDY", "FREDDY 2", "FREDDY 3", "FREDDY 4"};
    private static final String FOXY_STATE = "FOXYCHANGE";

    private final Activity mActivity;
    private final Handler mHandler = new Handler(Looper.getMainLooper());

    private FrameLayout.LayoutParams mButtonLp;
    private FrameLayout.LayoutParams mPanelLp;
    private int mScreenW;
    private int mScreenH;
    private TextView mButton;
    private LinearLayout mPanel;
    private LinearLayout mContent;
    private TextView mHint;
    private TextView[] mTabs;
    private String[] mTabNames;
    private ScrollView mScroll;

    private int mTab = 0;
    private boolean mAttached;
    private TextView mQuickStats;
    private EspRadar mRadar;
    private TextView mEspLines;
    private TextView mEspFlags;

    private final Map<String, Double> mFreeze = new LinkedHashMap<String, Double>();
    private final Map<Integer, Double> mFreezeG = new LinkedHashMap<Integer, Double>();

    private String mLastHint = "";
    /** 门控已按操作者要求移除（2026-12-12 手动实测：写 leftdooranim 防不住跳杀） */
    private final java.util.HashMap<String, int[]> mSnap = new java.util.HashMap<String, int[]>();
    /** 免跳杀：每 100ms 把 Counter 18 钉回 0（静态分析：换帧只在 Counter18==6 时触发） */
    private boolean mNoDeath = false;
    private int mNoDeathCount = 0;
    private long mGuardLogTs = 0;

    private static final String[] SCARE_KEYS = {
            "jumpscare", "scary", "scream", "grab", "death", "kill",
            "foxy", "freddy", "bonnie", "chica", "golden", "endoskeleton", "run"
    };

    private boolean isScareName(String n) {
        if (n == null) {
            return false;
        }
        String s = n.toLowerCase();
        for (int i = 0; i < SCARE_KEYS.length; i++) {
            if (s.contains(SCARE_KEYS[i])) {
                return true;
            }
        }
        return false;
    }

    /** 高频压制：Counter18 钉 0（阻断 GameOver 换帧） */
    private final Runnable mScareTick = new Runnable() {
        public void run() {
            if (mNoDeath) {
                try {
                    Object app = app();
                    if (app != null) {
                        Fusion.Obj c16 = Fusion.findObject(app, "Counter 16");
                        Fusion.Obj c18 = Fusion.findObject(app, "Counter 18");
                        Fusion.Obj c7 = Fusion.findObject(app, "Counter 7");
                        Fusion.Obj c12 = Fusion.findObject(app, "Counter 12");
                        // 死亡标志：置 6 才换帧
                        if (c16 != null && c16.counter && Fusion.counterGet(c16) != 0) {
                            mNoDeathCount++;
                            if (mNoDeathCount <= 8) {
                                Log.i(TAG, "NO-DEATH Counter16 " + Fusion.counterGet(c16) + " -> 0 (#" + mNoDeathCount + ")");
                            }
                            Fusion.counterSet(c16, 0);
                        }
                        // Foxy 推进门槛与计时：压低就不推进
                        if (c18 != null && c18.counter && Fusion.counterGet(c18) >= 300) {
                            Fusion.counterSet(c18, 0);
                        }
                        if (c7 != null && c7.counter && Fusion.counterGet(c7) != 0) {
                            Fusion.counterSet(c7, 0);
                        }
                        if (c12 != null && c12.counter && Fusion.counterGet(c12) != 0) {
                            Fusion.counterSet(c12, 0);
                        }
                        Fusion.Obj c20 = Fusion.findObject(app, "Counter 20");
                        if (c20 != null && c20.counter && Fusion.counterGet(c20) >= 300) {
                            Fusion.counterSet(c20, 0);
                        }
                        // 兜底：所有"AI 计时器"型计数器一旦进入 [340,470] 就清零
                        // 排除：小时计时器(6/9/10/21)、电量(22/26)、CLOCKS
                        List<Fusion.Obj> allC = Fusion.objects(app);
                        for (int i = 0; i < allC.size(); i++) {
                            Fusion.Obj o = allC.get(i);
                            if (!o.counter) {
                                continue;
                            }
                            String n = o.name;
                            if (n == null) {
                                continue;
                            }
                            if (n.equals("Counter 6") || n.equals("Counter 9") || n.equals("Counter 10")
                                    || n.equals("Counter 21") || n.equals("Counter 22")
                                    || n.equals("Counter 26") || n.equals("CLOCKS")) {
                                continue;
                            }
                            int v = Fusion.counterGet(o);
                            if (v >= 340 && v <= 470) {
                                Fusion.counterSet(o, 0);
                                if (mNoDeathCount <= 12) {
                                    Log.i(TAG, "NO-DEATH clamp " + n + " " + v + " -> 0");
                                }
                            }
                        }
                        long now = System.currentTimeMillis();
                        if (now - mGuardLogTs > 2000) {
                            mGuardLogTs = now;
                            List<Fusion.Obj> all = Fusion.objects(app);
                            StringBuilder g = new StringBuilder();
                            for (int i = 0; i < all.size(); i++) {
                                Fusion.Obj o = all.get(i);
                                if (!o.counter) {
                                    continue;
                                }
                                int v = Fusion.counterGet(o);
                                if (v >= 340 && v <= 470) {
                                    g.append(' ').append(o.name).append('=').append(v);
                                }
                            }
                            if (g.length() > 0) {
                                Log.i(TAG, "GUARD-NEAR" + g);
                            }
                        }
                    }
                } catch (Throwable t) {
                    Log.e(TAG, "deathTick", t);
                }
                mHandler.postDelayed(this, 100);
            }
        }
    };

    ModMenu(Activity activity) {
        mActivity = activity;
    }

    /* ------------------------------------------------------------------ */

    void attachTo(ViewGroup decor) {
        if (mAttached && mPanel != null && mPanel.getParent() == decor) {
            return;
        }
        build(decor);
        mAttached = true;
        mHandler.removeCallbacks(mTick);
        mHandler.post(mTick);
        mHandler.removeCallbacks(mStateLog);
        mHandler.postDelayed(mStateLog, 3000);
    }

    void detach() {
        mHandler.removeCallbacks(mTick);
        mAttached = false;
        try {
            if (mPanel != null && mPanel.getParent() != null) {
                ((ViewGroup) mPanel.getParent()).removeView(mPanel);
            }
            if (mButton != null && mButton.getParent() != null) {
                ((ViewGroup) mButton.getParent()).removeView(mButton);
            }
        } catch (Throwable ignored) {
        }
        mPanel = null;
        mButton = null;
    }

    /* ------------------------------------------------------------------ */

    private int dp(float v) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v,
                mActivity.getResources().getDisplayMetrics());
    }

    private GradientDrawable bg(int color, float radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(radius);
        return d;
    }

    private TextView tv(String text, float size, int color, boolean bold) {
        TextView t = new TextView(mActivity);
        t.setText(text);
        t.setTextSize(size);
        t.setTextColor(color);
        if (bold) {
            t.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        }
        t.setIncludeFontPadding(false);
        return t;
    }

    private LinearLayout row() {
        LinearLayout l = new LinearLayout(mActivity);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        l.setPadding(0, dp(2), 0, dp(2));
        return l;
    }

    private TextView btn(String label, final Runnable action) {
        TextView b = tv(label, 11, FG, false);
        b.setGravity(Gravity.CENTER);
        b.setPadding(dp(6), dp(4), dp(6), dp(4));
        b.setBackground(bg(BTN, dp(4)));
        b.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                try {
                    action.run();
                } catch (Throwable t) {
                    Log.e(TAG, "action", t);
                }
            }
        });
        return b;
    }

    private View wideBtn(String label, final Runnable action) {
        TextView b = btn(label, action);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(3);
        b.setLayoutParams(lp);
        return b;
    }

    private void build(ViewGroup decor) {
        android.util.DisplayMetrics dm = mActivity.getResources().getDisplayMetrics();
        mScreenW = dm.widthPixels;
        mScreenH = dm.heightPixels;

        mButton = tv("MOD", 12, Color.BLACK, true);
        mButton.setGravity(Gravity.CENTER);
        mButton.setBackground(bg(ACCENT, dp(20)));
        mButtonLp = new FrameLayout.LayoutParams(dp(52), dp(30));
        mButtonLp.gravity = Gravity.TOP | Gravity.LEFT;
        mButtonLp.leftMargin = dp(8);
        mButtonLp.topMargin = dp(64);
        mButton.setAlpha(0.75f);
        mButton.setOnTouchListener(new View.OnTouchListener() {
            private float downX, downY;
            private int startLeft, startTop;
            private boolean moved;

            public boolean onTouch(View v, MotionEvent e) {
                switch (e.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        downX = e.getRawX();
                        downY = e.getRawY();
                        startLeft = mButtonLp.leftMargin;
                        startTop = mButtonLp.topMargin;
                        moved = false;
                        v.setAlpha(1f);
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        float dx = e.getRawX() - downX;
                        float dy = e.getRawY() - downY;
                        if (Math.abs(dx) > dp(6) || Math.abs(dy) > dp(6)) {
                            moved = true;
                        }
                        if (moved) {
                            int l = clamp(startLeft + (int) dx, 0, Math.max(0, mScreenW - dp(52)));
                            int t = clamp(startTop + (int) dy, 0, Math.max(0, mScreenH - dp(30)));
                            mButtonLp.leftMargin = l;
                            mButtonLp.topMargin = t;
                            mButton.setLayoutParams(mButtonLp);
                        }
                        return true;
                    case MotionEvent.ACTION_UP:
                        v.setAlpha(0.75f);
                        if (!moved) {
                            togglePanel();
                        }
                        return true;
                    case MotionEvent.ACTION_CANCEL:
                        v.setAlpha(0.75f);
                        return true;
                }
                return false;
            }
        });
        decor.addView(mButton, mButtonLp);

        mPanel = new LinearLayout(mActivity);
        mPanel.setOrientation(LinearLayout.VERTICAL);
        mPanel.setBackground(bg(BG, dp(10)));
        mPanel.setPadding(dp(10), dp(8), dp(10), dp(8));
        mPanel.setVisibility(View.GONE);

        LinearLayout head = row();
        TextView title = tv("FNAF++ MOD", 13, ACCENT, true);
        head.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        head.addView(btn("×", new Runnable() {
            public void run() {
                mPanel.setVisibility(View.GONE);
            }
        }));
        mPanel.addView(head);
        // 只让标题条吃拖拽，× 按钮仍可点
        makePanelDraggable(title);

        mHint = tv("", 10, DIM, false);
        mHint.setPadding(0, dp(2), 0, dp(4));
        mPanel.addView(mHint);

        String[] names = {"快捷键", "雷达", "计数器", "全局值", "对象"};
        mTabNames = names;
        mTabs = new TextView[names.length];
        LinearLayout tabs = row();
        for (int i = 0; i < names.length; i++) {
            final int idx = i;
            mTabs[i] = btn(names[i], new Runnable() {
                public void run() {
                    mTab = idx;
                    rebuild();
                }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            if (i > 0) {
                lp.leftMargin = dp(3);
            }
            tabs.addView(mTabs[i], lp);
        }
        mPanel.addView(tabs, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        mScroll = new ScrollView(mActivity);
        mScroll.setFillViewport(true);
        mContent = new LinearLayout(mActivity);
        mContent.setOrientation(LinearLayout.VERTICAL);
        mScroll.addView(mContent, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        // 内容区吃掉剩余高度并滚动：小屏横屏也能看全
        mPanel.addView(mScroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        int topMargin = clamp(mScreenH / 9, dp(6), dp(100));
        int panelW = Math.min(dp(360), Math.max(dp(200), mScreenW - dp(16)));
        int panelH = Math.max(dp(160), mScreenH - topMargin - dp(10));
        mPanelLp = new FrameLayout.LayoutParams(panelW, panelH);
        mPanelLp.gravity = Gravity.TOP | Gravity.LEFT;
        mPanelLp.leftMargin = dp(8);
        mPanelLp.topMargin = topMargin;
        decor.addView(mPanel, mPanelLp);
    }

    private int clamp(int v, int lo, int hi) {
        return v < lo ? lo : (v > hi ? hi : v);
    }

    /** 拖标题栏即可移动面板，位置夹在屏幕内；小屏可拖到不挡字的位置 */
    private void makePanelDraggable(View handle) {
        handle.setOnTouchListener(new View.OnTouchListener() {
            private float downX, downY;
            private int startLeft, startTop;
            private boolean moved;

            public boolean onTouch(View v, MotionEvent e) {
                switch (e.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        downX = e.getRawX();
                        downY = e.getRawY();
                        startLeft = mPanelLp.leftMargin;
                        startTop = mPanelLp.topMargin;
                        moved = false;
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        float dx = e.getRawX() - downX;
                        float dy = e.getRawY() - downY;
                        if (Math.abs(dx) > dp(6) || Math.abs(dy) > dp(6)) {
                            moved = true;
                        }
                        if (moved) {
                            mPanelLp.leftMargin = clamp(startLeft + (int) dx, 0,
                                    Math.max(0, mScreenW - dp(120)));
                            mPanelLp.topMargin = clamp(startTop + (int) dy, 0,
                                    Math.max(0, mScreenH - dp(80)));
                            mPanel.setLayoutParams(mPanelLp);
                        }
                        return true;
                    case MotionEvent.ACTION_UP:
                    case MotionEvent.ACTION_CANCEL:
                        return moved;
                }
                return false;
            }
        });
    }

    private void togglePanel() {
        if (mPanel == null) {
            return;
        }
        boolean show = mPanel.getVisibility() != View.VISIBLE;
        mPanel.setVisibility(show ? View.VISIBLE : View.GONE);
        if (show) {
            rebuild();
        }
    }

    /* ------------------------------------------------------------------ */

    private Object app() {
        return Fusion.app(mActivity);
    }

    private static String fmt(double v) {
        if (v == Math.rint(v)) {
            return String.valueOf((long) v);
        }
        return String.format("%.2f", v);
    }

    private void setTabStyle() {
        for (int i = 0; i < mTabs.length; i++) {
            boolean on = i == mTab;
            mTabs[i].setBackground(bg(on ? ACCENT : BTN, dp(4)));
            mTabs[i].setTextColor(on ? Color.BLACK : FG);
        }
    }

    private void rebuild() {
        if (mPanel == null || mContent == null) {
            return;
        }
        mContent.removeAllViews();
        setTabStyle();
        switch (mTab) {
            case 0:
                buildQuickTab();
                break;
            case 1:
                buildEspTab();
                break;
            case 2:
                buildCounterTab();
                break;
            case 3:
                buildGlobalTab();
                break;
            default:
                buildObjectTab();
                break;
        }
        mScroll.scrollTo(0, 0);
    }

    private Fusion.Obj find(String name) {
        Object app = app();
        return app == null ? null : Fusion.findObject(app, name);
    }

    private int valueOf(String name) {
        Fusion.Obj o = find(name);
        if (o != null && o.counter) {
            return Fusion.counterGet(o);
        }
        Double d = mFreeze.get(name);
        return d == null ? -1 : d.intValue();
    }

    private void freezeValue(String name, double v) {
        mFreeze.put(name, Double.valueOf(v));
        Fusion.Obj o = find(name);
        if (o != null && o.counter) {
            Fusion.counterSet(o, v);
        }
    }

    private void buildQuickTab() {
        Object app = app();
        if (app == null) {
            mContent.addView(tv("Fusion app 未就绪", 11, DIM, false));
            return;
        }

        mQuickStats = tv("", 11, FG, true);
        mContent.addView(mQuickStats);
        refreshQuickStats();

        mContent.addView(wideBtn("电量锁定 100%", new Runnable() {
            public void run() {
                for (String n : POWER_OBJS) {
                    freezeValue(n, 100);
                }
                mLastHint = "";
                rebuild();
            }
        }));
        mContent.addView(wideBtn("解除电量锁定", new Runnable() {
            public void run() {
                for (String n : POWER_OBJS) {
                    mFreeze.remove(n);
                }
                mLastHint = "";
                rebuild();
            }
        }));
        mContent.addView(wideBtn("时间 +1 小时", new Runnable() {
            public void run() {
                int h = valueOf(CLOCK_OBJ);
                Fusion.Obj o = find(CLOCK_OBJ);
                if (o != null) {
                    Fusion.counterSet(o, h + 1);
                }
                mLastHint = "";
                rebuild();
            }
        }));
        mContent.addView(wideBtn("直接拖到 6:00 (CLOCKS=6)", new Runnable() {
            public void run() {
                Fusion.Obj o = find(CLOCK_OBJ);
                if (o != null) {
                    Fusion.counterSet(o, 6);
                }
                mLastHint = "";
                rebuild();
            }
        }));
        mContent.addView(wideBtn("清空 CLOCKS 冻结", new Runnable() {
            public void run() {
                mFreeze.remove(CLOCK_OBJ);
                mLastHint = "";
                rebuild();
            }
        }));
        mContent.addView(wideBtn("AI/移动计时归零 (免袭击·实验性)", new Runnable() {
            public void run() {
                for (String n : AI_TIMER_OBJS) {
                    freezeValue(n, 0);
                }
                mLastHint = "";
                rebuild();
            }
        }));
        mContent.addView(wideBtn("解除袭击冻结", new Runnable() {
            public void run() {
                for (String n : AI_TIMER_OBJS) {
                    mFreeze.remove(n);
                }
                mLastHint = "";
                rebuild();
            }
        }));
        mContent.addView(wideBtn("冻结小时计时器", new Runnable() {
            public void run() {
                for (String n : HOUR_TIMER_OBJS) {
                    freezeValue(n, valueOf(n) < 0 ? 0 : valueOf(n));
                }
                mLastHint = "";
                rebuild();
            }
        }));
        mContent.addView(wideBtn("清空全部冻结 (" + mFreeze.size() + ")", new Runnable() {
            public void run() {
                mFreeze.clear();
                mFreezeG.clear();
                mLastHint = "";
                rebuild();
            }
        }));
        mContent.addView(wideBtn("自定义夜 AI 全 20", new Runnable() {
            public void run() {
                for (String n : AI_SLIDERS) {
                    Fusion.Obj o = find(n);
                    if (o != null && o.counter) {
                        Fusion.counterSet(o, 20);
                    }
                }
                mLastHint = "";
                rebuild();
            }
        }));
        mContent.addView(wideBtn("自定义夜 AI 全 0", new Runnable() {
            public void run() {
                for (String n : AI_SLIDERS) {
                    Fusion.Obj o = find(n);
                    if (o != null && o.counter) {
                        Fusion.counterSet(o, 0);
                    }
                }
                mLastHint = "";
                rebuild();
            }
        }));
        mContent.addView(wideBtn((mNoDeath ? "免跳杀：开 (已拦 " + mNoDeathCount + " 次)" : "免跳杀：关")
                        + " — 钉 Counter18（静态分析：==6 才换帧）",
                new Runnable() {
                    public void run() {
                        mNoDeath = !mNoDeath;
                        mHandler.removeCallbacks(mScareTick);
                        if (mNoDeath) {
                            mHandler.post(mScareTick);
                        } else {
                            mNoDeathCount = 0;
                        }
                        mLastHint = "";
                        rebuild();
                    }
                }));
        mContent.addView(wideBtn("导出对象表到文件", new Runnable() {
            public void run() {
                AutoDump.run(mActivity, "manual");
                mLastHint = "已导出 fnaf_dump_manual.txt";
                rebuild();
            }
        }));
    }

    /* ---------------- ESP / radar ---------------- */

    private static final String[][] PIN_DEFS = {
            {"bonniepoint", "B", "Bonnie", "0xFFB388FF"},
            {"chicapoint", "C", "Chica", "0xFFFFD54F"},
            {"freddypoint", "F", "Freddy", "0xFFA1887F"},
    };

    private boolean isCamNode(String name) {
        if (name == null || name.length() < 4 || !name.startsWith("Cam")) {
            return false;
        }
        char c = name.charAt(3);
        return c >= '0' && c <= '9';
    }

    private List<EspRadar.Node> gatherNodes(Object app) {
        List<EspRadar.Node> out = new ArrayList<EspRadar.Node>();
        List<Fusion.Obj> all = Fusion.objects(app);
        for (int i = 0; i < all.size(); i++) {
            Fusion.Obj o = all.get(i);
            if (!isCamNode(o.name)) {
                continue;
            }
            EspRadar.Node n = new EspRadar.Node();
            n.name = o.name.replace("Cam", "CAM ").toUpperCase();
            n.x = Fusion.intField(o.raw, "hoX");
            n.y = Fusion.intField(o.raw, "hoY");
            out.add(n);
        }
        return out;
    }

    private List<EspRadar.Pin> gatherPins(Object app, List<EspRadar.Node> nodes) {
        List<EspRadar.Pin> out = new ArrayList<EspRadar.Pin>();
        List<Fusion.Obj> all = Fusion.objects(app);
        for (int i = 0; i < all.size(); i++) {
            Fusion.Obj o = all.get(i);
            String label = null;
            String color = null;
            for (int k = 0; k < PIN_DEFS.length; k++) {
                if (PIN_DEFS[k][0].equals(o.name)) {
                    label = PIN_DEFS[k][1];
                    color = PIN_DEFS[k][3];
                    break;
                }
            }
            if (label == null && o.name.toLowerCase().contains("foxy") && o.raw.getClass().getSimpleName().endsWith("CActive")) {
                label = "X";
                color = "0xFFFF5252";
            }
            if (label == null) {
                continue;
            }
            EspRadar.Pin p = new EspRadar.Pin();
            p.name = o.name;
            p.label = label;
            p.x = Fusion.intField(o.raw, "hoX");
            p.y = Fusion.intField(o.raw, "hoY");
            p.color = (int) Long.parseLong(color.substring(2), 16);
            // 位置标记对象（*point）从不参与绘制，rsFlags 可见位恒为 0，
            // 因此这里只按坐标判定"是否就位"。
            p.hidden = (p.x == 0 && p.y == 0);
            int bd = Integer.MAX_VALUE;
            for (int k = 0; k < nodes.size(); k++) {
                EspRadar.Node n = nodes.get(k);
                int dx = n.x - p.x;
                int dy = n.y - p.y;
                int d = dx * dx + dy * dy;
                if (d < bd) {
                    bd = d;
                    p.nearest = n.name;
                }
            }
            p.dist = bd == Integer.MAX_VALUE ? -1 : (int) Math.sqrt((double) bd);
            out.add(p);
        }
        return out;
    }

    private void buildEspTab() {
        Object app = app();
        if (app == null) {
            mContent.addView(tv("Fusion app 未就绪", 11, DIM, false));
            return;
        }
        mRadar = new EspRadar(mActivity);
        int radarH = Math.min(dp(250), Math.max(dp(130), mScreenH * 38 / 100));
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, radarH);
        rlp.topMargin = dp(2);
        mContent.addView(mRadar, rlp);

        mEspLines = tv("", 11, FG, true);
        mEspLines.setPadding(0, dp(4), 0, 0);
        mContent.addView(mEspLines);

        mEspFlags = tv("", 10, DIM, false);
        mContent.addView(mEspFlags);

        mContent.addView(wideBtn("抓取位置快照到文件", new Runnable() {
            public void run() {
                AutoDump.run(mActivity, "esp");
                mLastHint = "已导出 fnaf_dump_esp.txt";
                rebuild();
            }
        }));
        mContent.addView(wideBtn("Foxy 状态 +1（标定用）", new Runnable() {
            public void run() {
                Fusion.Obj o = find(FOXY_STATE);
                if (o != null && o.counter) {
                    Fusion.counterSet(o, Fusion.counterGet(o) + 1);
                }
                mLastHint = "";
                rebuild();
            }
        }));
        mContent.addView(wideBtn("Foxy 状态归零", new Runnable() {
            public void run() {
                Fusion.Obj o = find(FOXY_STATE);
                if (o != null && o.counter) {
                    Fusion.counterSet(o, 0);
                }
                mLastHint = "";
                rebuild();
            }
        }));
        mContent.addView(wideBtn("清空快照标记", new Runnable() {
            public void run() {
                mLastHint = "";
                rebuild();
            }
        }));
        refreshEsp();
    }

    private void refreshEsp() {
        Object app = app();
        if (app == null || mRadar == null) {
            return;
        }
        List<EspRadar.Node> nodes = gatherNodes(app);
        List<EspRadar.Pin> pins = gatherPins(app, nodes);
        mRadar.setData(nodes, pins);

        StringBuilder sb = new StringBuilder();
        Map<String, StringBuilder> byPlace = new LinkedHashMap<String, StringBuilder>();
        for (int i = 0; i < pins.size(); i++) {
            EspRadar.Pin p = pins.get(i);
            if (i > 0) {
                sb.append('\n');
            }
            sb.append(p.label).append(" (").append(p.name).append(")  ")
                    .append(p.hidden ? "未就位" : p.nearest + "  d=" + p.dist)
                    .append("  @").append(p.x).append(',').append(p.y);
            String place = p.hidden ? "未就位" : p.nearest;
            StringBuilder g = byPlace.get(place);
            if (g == null) {
                g = new StringBuilder();
                byPlace.put(place, g);
            }
            if (g.length() > 0) {
                g.append('+');
            }
            g.append(p.label);
        }
        if (pins.isEmpty()) {
            sb.append("当前帧没有位置标记对象");
        }
        // 同点多敌：一行汇总，避免重叠看不见
        for (Map.Entry<String, StringBuilder> e : byPlace.entrySet()) {
            if (e.getValue().toString().indexOf('+') >= 0) {
                sb.append("\n同点 · ").append(e.getKey()).append(" → ").append(e.getValue());
            }
        }
        Fusion.Obj fx = Fusion.findObject(app, FOXY_STATE);
        Fusion.Obj c7 = Fusion.findObject(app, "Counter 7");
        Fusion.Obj c12 = Fusion.findObject(app, "Counter 12");
        if (c7 != null && c7.counter) {
            int t = Fusion.counterGet(c7);
            int stage = t < 10000 ? 0 : (t < 15000 ? 1 : (t < 20000 ? 2 : (t < 30000 ? 3 : 4)));
            String[] stageName = {"幕闭", "探头", "探头加深", "快出来了", "已出来"};
            StringBuilder fl = new StringBuilder();
            fl.append("\nX (Foxy) 阶段=").append(stage).append("/4 · ").append(stageName[stage])
                    .append("  Counter7=").append(t);
            if (c12 != null && c12.counter) {
                fl.append(" · Counter12=").append(Fusion.counterGet(c12));
            }
            fl.append("  [静态阈值 10000/15000/20000/30000]");
            sb.append(fl);
        } else if (fx != null && fx.counter) {
            sb.append("\nX (Foxy) 无位置对象 · FOXYCHANGE=").append(Fusion.counterGet(fx))
                    .append("（死量：条件读 0 次）");
        }
        if (!sb.toString().equals(mEspLines.getText().toString())) {
            mEspLines.setText(sb.toString());
        }

        StringBuilder fl = new StringBuilder("房间旗标: ");
        String[] flags = {"bonnie001", "bonnie2", "bonnie3", "bonnie4", "bonnie5", "bonnie6",
                "chicachange", "FOXYCHANGE", "bonnie office"};
        boolean any = false;
        for (int i = 0; i < flags.length; i++) {
            Fusion.Obj o = Fusion.findObject(app, flags[i]);
            if (o == null) {
                continue;
            }
            any = true;
            if (o.counter) {
                fl.append(flags[i]).append('=').append(Fusion.counterGet(o)).append("  ");
            } else {
                fl.append(flags[i]).append("@")
                        .append(Fusion.intField(o.raw, "hoX")).append(',')
                        .append(Fusion.intField(o.raw, "hoY")).append("  ");
            }
        }
        if (!any) {
            fl.append("无");
        }
        if (!fl.toString().equals(mEspFlags.getText().toString())) {
            mEspFlags.setText(fl.toString());
        }
    }

    private void refreshQuickStats() {        if (mQuickStats == null) {
            return;
        }
        int p = valueOf(POWER_OBJS[0]);
        int c = valueOf(CLOCK_OBJ);
        int ai = valueOf("Counter 14");
        String s = "POWER=" + (p < 0 ? "-" : String.valueOf(p))
                + "   CLOCKS=" + (c < 0 ? "-" : String.valueOf(c))
                + "   移动计时=" + (ai < 0 ? "-" : String.valueOf(ai))
                + (mFreeze.isEmpty() ? "" : "   冻结" + mFreeze.size());
        if (!s.equals(mQuickStats.getText().toString())) {
            mQuickStats.setText(s);
        }
    }

    private void buildCounterTab() {        Object app = app();
        if (app == null) {
            return;
        }
        List<Fusion.Obj> all = Fusion.objects(app);
        int shown = 0;
        for (int i = 0; i < all.size(); i++) {
            final Fusion.Obj o = all.get(i);
            if (!o.counter) {
                continue;
            }
            shown++;
            final LinearLayout r = row();
            Double fr = mFreeze.get(o.name);
            TextView name = tv(o.name, 11, fr != null ? ACCENT : FG, false);
            r.addView(name, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            final TextView val = tv(fr != null ? fmt(fr.doubleValue()) : String.valueOf(Fusion.counterGet(o)),
                    11, fr != null ? ACCENT : FG, true);
            val.setGravity(Gravity.RIGHT);
            val.setPadding(0, 0, dp(6), 0);
            r.addView(val, new LinearLayout.LayoutParams(dp(56), ViewGroup.LayoutParams.WRAP_CONTENT));
            r.addView(btn("-10", new Runnable() {
                public void run() {
                    Fusion.counterSet(o, Fusion.counterGet(o) - 10);
                    mFreeze.remove(o.name);
                    rebuild();
                }
            }));
            r.addView(btn("-1", new Runnable() {
                public void run() {
                    Fusion.counterSet(o, Fusion.counterGet(o) - 1);
                    mFreeze.remove(o.name);
                    rebuild();
                }
            }));
            r.addView(btn("+1", new Runnable() {
                public void run() {
                    Fusion.counterSet(o, Fusion.counterGet(o) + 1);
                    mFreeze.remove(o.name);
                    rebuild();
                }
            }));
            r.addView(btn("+10", new Runnable() {
                public void run() {
                    Fusion.counterSet(o, Fusion.counterGet(o) + 10);
                    mFreeze.remove(o.name);
                    rebuild();
                }
            }));
            final String nm = o.name;
            r.addView(btn(fr == null ? "锁" : "解锁", new Runnable() {
                public void run() {
                    if (mFreeze.containsKey(nm)) {
                        mFreeze.remove(nm);
                    } else {
                        mFreeze.put(nm, Double.valueOf(Fusion.counterGet(o)));
                    }
                    rebuild();
                }
            }));
            mContent.addView(r);
        }
        if (shown == 0) {
            mContent.addView(tv("当前帧没有计数器（菜单帧或无对象）", 10, DIM, false));
        }
    }

    private void buildGlobalTab() {
        Object app = app();
        if (app == null) {
            return;
        }
        int n = Fusion.globalCount(app);
        for (int i = 0; i < n; i++) {
            final int gi = i;
            final LinearLayout r = row();
            r.addView(tv("G" + i + " = " + Fusion.globalGet(app, i), 11, FG, false),
                    new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            r.addView(btn("-1", new Runnable() {
                public void run() {
                    Fusion.globalSet(app(), gi, Fusion.globalGet(app(), gi) - 1);
                    mFreezeG.remove(gi);
                    rebuild();
                }
            }));
            r.addView(btn("+1", new Runnable() {
                public void run() {
                    Fusion.globalSet(app(), gi, Fusion.globalGet(app(), gi) + 1);
                    mFreezeG.remove(gi);
                    rebuild();
                }
            }));
            r.addView(btn(mFreezeG.containsKey(i) ? "解锁" : "锁", new Runnable() {
                public void run() {
                    if (mFreezeG.containsKey(gi)) {
                        mFreezeG.remove(gi);
                    } else {
                        mFreezeG.put(gi, Double.valueOf(Fusion.globalGet(app(), gi)));
                    }
                    rebuild();
                }
            }));
            mContent.addView(r);
        }
        if (n == 0) {
            mContent.addView(tv("无全局值", 10, DIM, false));
        }
    }

    private void buildObjectTab() {
        Object app = app();
        if (app == null) {
            return;
        }
        List<Fusion.Obj> all = Fusion.objects(app);
        Set<String> seen = new HashSet<String>();
        for (int i = 0; i < all.size(); i++) {
            Fusion.Obj o = all.get(i);
            if (!seen.add(o.name)) {
                continue;
            }
            LinearLayout r = row();
            r.addView(tv(o.name, 11, FG, false),
                    new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            r.addView(tv(o.raw.getClass().getSimpleName() + "  x" + Fusion.intField(o.raw, "hoX")
                    + " y" + Fusion.intField(o.raw, "hoY"), 9, DIM, false));
            mContent.addView(r);
        }
        mContent.addView(tv("共 " + all.size() + " 个实例 / " + seen.size() + " 种对象", 10, DIM, false));
    }

    /* ------------------------------------------------------------------ */

    private final Runnable mTick = new Runnable() {
        public void run() {
            try {
                Object app = app();
                if (app != null && (!mFreeze.isEmpty() || !mFreezeG.isEmpty())) {
                    List<Fusion.Obj> all = Fusion.objects(app);
                    for (int i = 0; i < all.size(); i++) {
                        Fusion.Obj o = all.get(i);
                        if (!o.counter) {
                            continue;
                        }
                        Double v = mFreeze.get(o.name);
                        if (v != null) {
                            Fusion.counterSet(o, v.doubleValue());
                        }
                    }
                    for (Map.Entry<Integer, Double> e : mFreezeG.entrySet()) {
                        Fusion.globalSet(app, e.getKey().intValue(), e.getValue().doubleValue());
                    }
                }
                if (app != null && mPanel != null && mPanel.getVisibility() == View.VISIBLE) {
                    if (mTab == 0) {
                        refreshQuickStats();
                    } else if (mTab == 1) {
                        refreshEsp();
                    }
                    String hint = "帧 #" + Fusion.frameIndex(app) + " · 对象 "
                            + Fusion.objects(app).size() + " · 冻结 " + mFreeze.size();
                    if (!mLastHint.equals("")) {
                        hint = mLastHint;
                    }
                    if (!hint.equals(mHint.getText().toString())) {
                        mHint.setText(hint);
                    }
                }
            } catch (Throwable t) {
                Log.e(TAG, "tick", t);
            }
            mHandler.postDelayed(this, 400);
        }
    };

    private final Runnable mStateLog = new Runnable() {
        public void run() {
            try {
                Object app = app();
                if (app != null) {
                    StringBuilder sb = new StringBuilder();
                    sb.append("STATE f=").append(Fusion.frameIndex(app));
                    Fusion.Obj foxy = Fusion.findObject(app, FOXY_STATE);
                    if (foxy != null && foxy.counter) {
                        sb.append(" foxychange=").append(Fusion.counterGet(foxy));
                    }
                    List<Fusion.Obj> all = Fusion.objects(app);
                    sb.append(" vis[");
                    int n = 0;
                    for (int i = 0; i < all.size() && n < 48; i++) {
                        Fusion.Obj o = all.get(i);
                        if (!Fusion.visible(o)) {
                            continue;
                        }
                        if (o.name.startsWith("Cam")) {
                            continue;
                        }
                        if (n > 0) {
                            sb.append(' ');
                        }
                        sb.append(o.name).append('@').append(Fusion.intField(o.raw, "hoX"))
                                .append(',').append(Fusion.intField(o.raw, "hoY"));
                        n++;
                    }
                    sb.append(']');
                    // 全量计数器快照（idx:value），用来抓"没人看时自己在动"的那个
                    StringBuilder cnt = new StringBuilder(" CNT");
                    int nc = 0;
                    for (int i = 0; i < all.size(); i++) {
                        Fusion.Obj o = all.get(i);
                        if (!o.counter) {
                            continue;
                        }
                        cnt.append(' ').append(o.index).append(':').append(Fusion.counterGet(o));
                        nc++;
                    }
                    if (nc > 0) {
                        sb.append(cnt);
                    }
                    Object g0 = Fusion.globalValue(app, 0);
                    Object g1 = Fusion.globalValue(app, 1);
                    if (g0 != null || g1 != null) {
                        sb.append(" G=").append(Fusion.callInt(g0, "getInt"))
                                .append('/').append(Fusion.callInt(g1, "getInt"));
                    }
                    Log.i(TAG, sb.toString());

                    // —— 差分探针：只打"这一步变了什么"（位置/可见位/可变值）——
                    StringBuilder chg = new StringBuilder();
                    for (int i = 0; i < all.size(); i++) {
                        Fusion.Obj o = all.get(i);
                        String pk = o.index + ":p";
                        int px = Fusion.intField(o.raw, "hoX");
                        int py = Fusion.intField(o.raw, "hoY");
                        int vis = Fusion.visible(o) ? 1 : 0;
                        int[] pv = mSnap.get(pk);
                        if (pv == null) {
                            mSnap.put(pk, new int[]{px, py, vis});
                        } else if (pv[0] != px || pv[1] != py || pv[2] != vis) {
                            chg.append(' ').append(o.name)
                                    .append('@').append(pv[0]).append(',').append(pv[1])
                                    .append("->").append(px).append(',').append(py)
                                    .append(" v").append(pv[2]).append('>').append(vis);
                            pv[0] = px;
                            pv[1] = py;
                            pv[2] = vis;
                        }
                        Object rv = Fusion.field(o.raw, "rov");
                        Object arr = rv == null ? null : Fusion.field(rv, "rvValues");
                        if (arr instanceof Object[]) {
                            Object[] vals = (Object[]) arr;
                            int altN = Math.min(8, vals.length);
                            String ak = o.index + ":a";
                            int[] cur = new int[altN];
                            for (int k = 0; k < altN; k++) {
                                cur[k] = vals[k] == null ? 0 : Fusion.callInt(vals[k], "getInt");
                            }
                            int[] av = mSnap.get(ak);
                            if (av == null || av.length != altN) {
                                mSnap.put(ak, cur);
                            } else {
                                for (int k = 0; k < altN; k++) {
                                    if (av[k] != cur[k]) {
                                        chg.append(' ').append(o.name).append(".a").append(k)
                                                .append(':').append(av[k]).append("->").append(cur[k]);
                                        av[k] = cur[k];
                                    }
                                }
                            }
                        }
                        if (chg.length() > 1400) {
                            chg.append(" ...");
                            break;
                        }
                    }
                    if (chg.length() > 0) {
                        Log.i(TAG, "CHG" + chg);
                    }
                }
            } catch (Throwable t) {
                Log.e(TAG, "statelog", t);
            }
            mHandler.postDelayed(this, 2500);
        }
    };

    static void autoDump(Activity activity) {
        AutoDump.run(activity, "auto");
    }
}
