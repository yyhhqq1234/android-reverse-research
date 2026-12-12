import io
import sys

p = r"D:\APK-Reverse\projects\FNAF++\work_fnaf\src\com\fj\menu\ModMenu.java"
s = io.open(p, encoding="utf-8").read()

# 1) fields
s = s.replace(
    "    private boolean mNoDeath = false;\n"
    "    private int mNoDeathCount = 0;\n"
    "    private long mGuardLogTs = 0;\n", "")

# 2) mScareTick + mFastTick block
start = s.index("    /** 高频压制：Counter18 钉 0（阻断 GameOver 换帧） */")
marker = "    private int mFastTick = 0;"
end = s.index(marker) + len(marker) + 1
s = s[:start] + s[end:]

# 3) slowGuard method (up to the constructor)
start = s.index("    private void slowGuard(Object app) {")
end = s.index("    ModMenu(Activity activity) {")
s = s[:start] + s[end:]

# 4) the toggle button in buildQuickTab
start = s.index("        mContent.addView(wideBtn((mNoDeath ?")
end = s.index("        }));", start) + len("        }));\n")
s = s[:start] + s[end:]

io.open(p, "w", encoding="utf-8").write(s)
print("mNoDeath:", s.count("mNoDeath"), "slowGuard:", s.count("slowGuard"), "mScareTick:", s.count("mScareTick"))
