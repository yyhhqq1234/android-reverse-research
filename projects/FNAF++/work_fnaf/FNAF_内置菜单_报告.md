# FNAF++ 内置修改菜单 — 逆向与实现报告

> 目标包：`projects/FNAF++/玩具熊的五夜后宫（高清加强版）_1.0.apk`（310,287,323 B，SHA-256 `C4F0282C…E5E1A0D`，**未改动**）
> 成品包：`projects/FNAF++/work_fnaf/build/fnaf_mod_v14_signed.apk`（309,869,533 B，含雷达/ESP + 自定义夜 AI 直写 + 小屏适配）
> 签名：本地测试 keystore `work_fnaf/keys/fnaf_test.keystore`（`CN=fj_local_test`，v1+v2+v3）
> 验证机：MuMu Player 12 · Android 12（SDK 32）· x86_64 · 包名 `com.lostpawplay.fnafplusfanmade` v1.0
> 日期：2026-12-12 · 状态：**✅ 已完结封存**（菜单 v14 收口，只做复现/验证）

---

## 0. 一句话结论

这个包不是 Unity、不是 IL2CPP，而是 **Clickteam Fusion 2.5 的 Android 运行时**（libGDX 渲染 + Java 解释器 + `res/raw/application.ccn` 游戏数据）。
所以「内置菜单」不走 il2cpp hook、也不改 `.ccn` 字节码，而是 **在 Java 运行时里反射拿游戏对象树，往计数器上写值**——
等价于官方的「计数器对象 → 设置值」事件，游戏逻辑与显示同步生效，不需要动资源与 manifest。

已实现并在实机验证：

| 功能 | 实现方式 | 实测 |
|---|---|---|
| 电量锁定 100% | 冻结 `Counter 22` / `Counter 26`（= POWER 显示值） | ✅ 整夜 POWER 恒 100，时钟照常前进 |
| 时间 +1 小时 | `CLOCKS` 计数器 +1 | ✅ 12AM→1AM→2AM，HUD 同步 |
| 直接拖到 6:00（跳夜） | `CLOCKS` = 6 | ✅ 当夜直接结算，主菜单出现 `CONTINUE NIGHT 2` |
| AI/移动计时归零（免袭击·实验性） | 14 个移动/动画类计数器钉 0 | ✅ 整夜跑到 6AM 无袭击、无崩溃（副作用：办公室小动画静止） |
| 计数器 / 全局值 / 对象 三个调试页 | 运行时实时读写 | ✅ 全量枚举 + 单项加减 + 冻结 |
| **敌人位置雷达（ESP）** | 读 `bonniepoint`/`chicapoint`/`freddypoint` 的 `hoX/hoY`，按最近邻映射到 13 个 `Cam*` 节点，画成小地图 | ✅ 4AM 实测抓到 Chica 从 CAM 2 → CAM 7 |
| **自定义夜 AI 直写** | 直接写 `FREDDY`/`FREDDY 2`/`FREDDY 3`/`FREDDY 4` 四个计数器（= 四只 AI），面板里一键 20/0 | ✅ 差分测试钉死映射，一键把四个滑块刷成 20 |

---

## 1. 引擎与代码面认定（修正初勘报告）

初勘只写了「Java + libGDX」，这轮把引擎坐实了：

| 证据 | 结论 |
|---|---|
| `res/raw/application.ccn` 272,184,337 B，头部 `50 41 4D 55`（`PAMU`）+ 版本 `02 03` | Clickteam Fusion 2.5 **编译后的应用块**（PAMU = 未压缩 Application 块） |
| `.ccn` 内 UTF-16 明文：`C:\Users\LostPawPlay\Desktop\fnafplus android.mfa`、`Layer.mfx`/`Perspective.mfx`/`Android.mfx`/`MultipleTouch.mfx`、`Five Nights at Freddys Plus`、`LostPawPlay` | 作者工程路径与所用 Fusion 扩展（Layer/Perspective/Android/MultipleTouch） |
| `classes.dex` 里 `RunLoop/CRun`、`Application/CRunApp`、`Objects/CCounter`、`Values/CRVal`、`Events/CEventProgram`、`Actions/ACT_SETVARG`… 共 636 个非第三方类 | **Fusion Android 运行时本体**（Java 解释器）|
| `lib/arm64-v8a/libgdx.so` + `libES1/2/3Renderer.so` + `libRuntimeNative.so` | libGDX 渲染 + Fusion 原生支撑层 |
| `Runtime/MMFRuntime extends android.app.Activity`，`com.lostpawplay.fnafplusfanmade.Main extends MMFRuntime` | 游戏 Activity 基类 |
| manifest `android:debuggable=true` | 包本身可调试（本轮也顺便用上了） |

**游戏逻辑 = `.ccn` 里编译好的事件程序**，由 `RunLoop/CRun` 解释执行；所有可见数值都是 `Objects/CCounter` 实例或全局值 `CValue`。
→ 这就是菜单的着力点：**改运行时对象，不改二进制逻辑**。

---

## 2. 运行时数据结构（反射路径，全部实测打通）

```
Activity(Main)
  └─ field app : Application.CRunApp          // public
       ├─ currentFrame : int                  // 帧号（1=菜单, 4=夜晚, 8=6AM结算…）
       ├─ run : RunLoop.CRun                  // 主循环
       │    ├─ rhObjectList : Objects.CObject[]   // 全部对象实例（数组长 rhMaxObjects=1000）
       │    ├─ rhNObjects / rhMaxObjects / rhMaxOI
       │    └─ rhEvtProg : Events.CEventProgram
       ├─ getNGlobalValues() : int
       ├─ getGlobalValueAt(i) : Expressions.CValue     // 全局值（本包只有 2 个）
       └─ getNGlobalStrings() / getGlobalStringAt(i)

CObject
  ├─ hoOiList : RunLoop.CObjInfo
  │     └─ oilName : String        // 对象类型名，如 "Counter 22" / "CLOCKS" / "bonnie2"
  ├─ hoX / hoY / hoLayer / hoFlags （位置、层级、显示状态）
  ├─ rov : Values.CRVal            // 可变值（rvValues[] / rvStrings[]）
  └─ （若为 Objects.CCounter）
        rsValue : Expressions.CValue   // 计数器显示值 ← 菜单改这里
        rsMini/rsMaxi/rsFont/rsColor1/2 …
```

`CValue` 提供 `getInt()/getDouble()/getString()/forceInt()/forceDouble()/forceString()` —— 写入用 `forceInt`/`forceDouble`，
和 Fusion 的「设置计数器 = X」动作（`CCounter.cpt_*` / `ACT_SETVARG` → `CRunApp.setGlobalValueAt`）走的是同一个对象，因此**写进去立刻被事件程序读到**。

---

## 3. 实测对象/计数器语义表（本包 Night 1–2 采样）

菜单帧（`frame=1`，41 个对象）：`FREDDY` / `FREDDY 2..4` / `bonnie4` / `chicachange` / `FOXYCHANGE` / `nightlevelmegacool` / `customwork` / `PANORAMA EFFECT` / `Counter`(=128) 等 —— 这些是菜单/自定义夜的参数位。

夜晚帧（`frame=4`，约 116–121 个对象，42 个计数器），35 秒两次采样差分：

| 计数器 | 观测 | 判定 |
|---|---|---|
| `Counter 22` / `Counter 26` | 95 → 87（与 HUD `POWER: xx%` 同步） | **电量**（两个实例：显示 + 逻辑） |
| `CLOCKS` | 0 → 1（HUD 12AM → 1AM） | **小时索引 0..6** |
| `Counter 21` / `Counter 9` / `Counter 6` | +2250 / 35s（≈64/s） | 小时计时器 |
| `Counter 14` | 1403 → 1374（递减） | 移动/袭击节拍 |
| `Counter 4/5/8/11/13/15/16/17/18/19/20/23/24` | 夜里多为 0，随动画变化 | 动画/移动计时 |
| `TabletAnimation`(15) / `leftdooranim`(0) | 静态 | 平板/门动画状态 |
| `nightlevelmegacool` / `customwork` | 0 | 夜数/自定义夜标记（未深挖） |

> 原始采样：`work_fnaf/notes/dump_menu.txt`、`dump_night_a.txt`、`dump_night_b.txt`（AutoDump 产物，含每个对象的 x/y/可变值）。

---

## 4. 改包方案（为什么这样最省事、最稳）

第三方二改包在 `classes2.dex`（16,460 B）里塞了一个 **插件壳**：`com.mod.plugin.shell.provider.FakeProvider` 等 84 个类，
manifest 里已登记该 provider（authority `com.lostpawplay.fnafplusfanmade.ghprovider`，`initOrder=101`）。

**关键点：Android 在 `Application.onCreate` 之前就会实例化 manifest 里所有 provider。**
于是我们直接把 `classes2.dex` 整个换掉，用**同名类**接管这个入口：

```
FakeProvider.onCreate()
   └─ MenuHook.install(Application)
        └─ registerActivityLifecycleCallbacks(...)
             └─ onActivityResumed: 反射 Activity.app != null（= Fusion 的 Main）
                  └─ ModMenu.attachTo(getWindow().getDecorView())
```

好处：
- **不动 `classes.dex`**（3.7 MB Fusion 运行时一行没改）
- **不动 `AndroidManifest.xml` / `resources.arsc` / `res/`**（285 MB 资源原封不动）
- 只换一个 30 KB 的 dex，zip 级替换，回滚 = 换回原 `classes2.dex`
- 菜单画在 DecorView 上，天然位于 SurfaceView 之上；游戏触摸不受影响（只有面板区域吃点击）

### 4.1 代码结构（`work_fnaf/src/`）

| 文件 | 作用 |
|---|---|
| `com/mod/plugin/shell/provider/FakeProvider.java` | 入口（沿用原壳类名/包名），拿 Application → 装 hook |
| `com/fj/menu/MenuHook.java` | 生命周期回调、首个 Activity 附着、延迟自动 dump（等 runtime 起来再采样） |
| `com/fj/menu/Fusion.java` | 纯反射桥：字段/CValue/全局值/对象枚举，**零编译期依赖**（不引用游戏类） |
| `com/fj/menu/ModMenu.java` | 悬浮 UI：MOD 圆钮（可拖动）+ 面板（快捷键 / 计数器 / 全局值 / 对象 四页）+ 冻结引擎 |
| `com/fj/menu/AutoDump.java` | 把当前帧全量对象、计数器、全局值、可变值写成 `fnaf_dump_<tag>.txt` |

UI 全部用系统 `TextView/LinearLayout/ScrollView` 代码构建，无资源依赖；`dp` 换算、圆角 `GradientDrawable` 现画。

### 4.2 冻结引擎

`Map<对象名, 值>`（全局值用 `Map<index, 值>`），主线程 `Handler` 每 **400 ms** 重放一次：
枚举 `rhObjectList` → 名字命中 → `rsValue.forceInt(v)`。
按「对象类型名」做键，所以换帧重建对象后依然有效（帧切换期间名字不存在就自动跳过）。

---

## 5. 构建链（本机可复现）

```powershell
# 一键：ECJ 编译 → d8 出 dex → zip 手术 → zipalign → apksigner(v1+v2+v3)
powershell -ExecutionPolicy Bypass -File "D:\APK-Reverse\projects\FNAF++\work_fnaf\build_all.ps1" -Tag v4
```

| 步骤 | 工具 | 说明 |
|---|---|---|
| 编译 | `work_fnaf` 无 JDK，改用 **ECJ 3.33**（`D:\APK-Reverse\.tmp\ecj\ecj.jar`）+ `tools/_unified/jars/android.jar`，`-source 8 -target 8 -bootclasspath` | 本机 `tools/jre` 是 JRE（无 javac）；Adoptium 全量 JDK 下载太慢，ECJ 3 MB 够用 |
| 转 dex | `d8.bat --min-api 21 --lib android.jar` | 产物 31,472 B |
| zip 手术 | `work_fnaf/build_apk.py` | 保留原条目压缩方式；**丢弃旧签名**（`META-INF/WXW.SF/.RSA/MANIFEST.MF`，本包是 `CN=by_wxw` 二改签）；替换 `classes2.dex` |
| 对齐 | `zipalign -f -p 4` | 310 MB，约 20 s |
| 签名 | `apksigner sign --v1 --v2 --v3` | 口令走环境变量 `FNAF_KEYSTORE_PASS`（本地测试 key，不入库） |

安装：
```powershell
adb -s 127.0.0.1:16384 install -r "...\build\fnaf_mod_v4_signed.apk"
adb -s 127.0.0.1:16384 shell am start -n com.lostpawplay.fnafplusfanmade/com.lostpawplay.fnafplusfanmade.Main
```

---

## 6. 实测记录（截图在 `work_fnaf/notes/`）

| 截图 | 现场 |
|---|---|
| `s1.png` | 原版主菜单，左上出现绿色 `MOD` 钮（证明 overlay 在 SurfaceView 之上） |
| `s2.png` | 面板首版：`帧 #1 · 对象 41 · 全局 2` |
| `dump_menu.txt` | 菜单帧 41 个对象全表（`FREDDY`…`customwork`） |
| `s3.png` | 进 Night 1：`帧 #4 · 对象 118`，POWER 97%、12AM |
| `s5/s6/s7.png` | 点「电量锁定 100%」：POWER 96→100 并保持；`dump_night_a/b.txt` 差分抓出 `Counter 22/26`、`CLOCKS` |
| `s8.png` | 「时间 +1 小时」：1AM→2AM，面板 `CLOCKS=2` |
| `s9.png` | 「直接拖到 6:00」：画面切 `帧 #8`（结算），POWER 冻结仍生效 |
| `s10.png` | 结算后回主菜单，出现 `CONTINUE NIGHT 2`（跳夜成功的最硬证据） |
| `s20.png` | 计数器页：全量对象名 + 实时值 + `±1/±10/锁` |
| `s22.png` | 冻结 16 项（电量+移动计时）+ 时钟自然走到 5AM，POWER 恒 100，无崩溃 |
| `s23.png` | 该夜跑到 6AM 自然结束（`帧 #8`），说明冻结不破坏结算逻辑 |

`logcat` 全程无 `FATAL EXCEPTION`；`FJMOD` 日志正常输出 attach / dump 信息。

---

## 7. 坑位（下一轮别再踩）

1. **中文路径**：`aapt`/部分工具直接 `Illegal byte sequence`，一律先拷 `D:\APK-Reverse\.tmp\fnaf.apk`（ASCII）再跑。
2. **本机没有 JDK**：`tools/jre/jdk-21.0.4+7-jre` 只有 JRE；`tools/_unified/bin/javac.exe` 是残件（缺 `lib/jvm.cfg`）。走 ECJ。
3. **`apksigner` 要 `JAVA_HOME`**；`d8.bat` 同样要。
4. **adb 在受限 shell 里起不来**（`cannot open %TEMP%\adb.log`），改在普通 pwsh 里跑。
5. **`apktool d -r` 不还原 manifest**（`Copying raw AndroidManifest.xml`），要看 manifest 用 `aapt dump xmltree`。
6. **UI 自动化别猜坐标**：`adb shell uiautomator dump /sdcard/ui.xml` + 解析 `bounds` 最稳。本轮一开始点标签页一直「没反应」，实际是 y 取了文字中心上方 11 px，落在按钮外 —— 白折腾两轮。
7. **面板放在 `mContent` 里比放在 `mPanel` 里更好**：同一套触摸路径，实测一致。
8. **不要把 `assets/modplugin/*` 当依赖**：换掉 `classes2.dex` 后那个插件壳已经死了，`main/com.mod.plugin.main.apk`（4.9 MB）与 `mod.json`/`mod_config` 现在是死重（可删，本轮保留以求回滚干净）。

---

## 8. 回滚与签名说明

- **原包零改动**：`projects/FNAF++/玩具熊的五夜后宫（高清加强版）_1.0.apk` SHA-256 复核 = `C4F0282CA032D18F86F6DC6F2060CB4B2514BE70A9C52AD8C92DBA8ABE5E1A0D`（与初勘一致）。
- 回滚 = 重装原包（会因签名不同需先卸载）：`adb uninstall com.lostpawplay.fnafplusfanmade` → 装原 APK。
- 本包原有签名是 `CN=by_wxw`（二改签），**不能沿用**（无 key），因此另起本地测试签名线 `CN=fj_local_test`；覆盖安装必须先卸载。
- keystore 与口令仅在本机 `work_fnaf/keys/`，不入库；`build_all.ps1` 读环境变量 `FNAF_KEYSTORE_PASS`（缺省 `CHANGE_ME` 占位）。

---

## 9. 文件清单

```
projects/FNAF++/work_fnaf/
├─ FNAF_内置菜单_报告.md          ← 本文件
├─ build/fnaf_mod_v14_signed.apk  ← 成品（309,869,533 B，v1+v2+v3，含雷达+AI直写+小屏适配）
├─ build/fnaf_mod_v14_signed.apk.idsig
├─ build_all.ps1                  ← 一键构建（ECJ→d8→zip→align→sign）
├─ build_apk.py                   ← zip 手术（换 classes2.dex、剥旧签名）
├─ src/…                          ← 6 个 Java 源文件（含 EspRadar）
├─ keys/fnaf_test.keystore        ← 本地测试签名（不入库）
├─ notes/dump_*.txt               ← 运行时对象全表采样
├─ notes/s*.png / esp_t*.png      ← 实测截图（含雷达三次采样）
└─ apktool_out/（已清理）          ← 2026-12-12 收口时删除（328 MB）；
                                    需要时 `apktool d -f -r --no-debug-info` 从原包重建
```

---

## 10. 雷达：读取敌人位置并显示（ESP）

### 10.1 原理

FNAF 类游戏的"敌人在哪"在 Fusion 里不是抽象的 AI 状态，而是**三个实体位置标记对象**：
`bonniepoint` / `chicapoint` / `freddypoint`（`Objects.CActive`）。
游戏每次判定"某只换房间"，就把对应 point 的 `hoX/hoY` 设成那张摄像头在地图上的坐标——
也就是说，**读这两个字段就等于读它的房间**。

地图节点也全是对象：`Cam1a / Cam1b / Cam1c / Cam2..Cam10`（13 个），坐标实测：

| 节点 | 坐标 | 节点 | 坐标 |
|---|---|---|---|
| CAM 1A | 2761,591 | CAM 6 | 2790,862 |
| CAM 1B | 3080,705 | CAM 7 | 3232,898 |
| CAM 1C | 2883,734 | CAM 8 | 2791,992 |
| CAM 2 | 2885,548 | CAM 9A | 2897,933 |
| CAM 3 | 3260,538 | CAM 9B | 3055,933 |
| CAM 4 | 2725,735 | CAM 10 | 3162,992 |
| CAM 5 | 3224,638 | | |

算法：每个 pin 与全部节点算欧氏距离取最近，`d=0` 表示正好站在那台摄像头的房间；
面板里同时打印原始 `x,y` 与 `d`，进办公室这类"跑出地图"的情况靠 `d` 变大来识别。

### 10.2 实现

- `EspRadar.java`：自定义 `View`，`onDraw` 里把节点按包围盒等比缩放进 250dp 区域，
  节点画灰圈 + 名称，pin 画彩点（B 紫 / C 黄 / F 棕 / Foxy 红）+ 连线到最近节点。
- `ModMenu` 新增「雷达」页：`mTick` 每 400 ms 重采一次并 `invalidate()`，附文本清单与"抓取位置快照到文件"。
- 另附「房间旗标」一行，直接打出 `bonnie001..bonnie6 / chicachange / FOXYCHANGE / bonnie office` 的实时值。

### 10.3 实测（`notes/esp_t0.png` / `esp_t1.png` / `esp_t2.png`）

| 时刻 | 时钟 | Bonnie | Chica | Freddy |
|---|---|---|---|---|
| t0 | 12 AM | CAM 2 @2885,548 | CAM 2 @2885,548 | CAM 2 @2885,548 |
| t1 | 2 AM | CAM 2 | CAM 2 | CAM 2 |
| t2 | 4 AM | CAM 2 | **CAM 7 @3232,898** | CAM 2 |

4 AM 那张图上黄色 `C` 点已经落在 CAM 7，并自动连了一条线到 CAM 7 节点——
**位置是游戏自己改的，雷达只是读**，这就是"读敌人位置并显示"的闭环证据。

### 10.4 Foxy 标定：`FOXYCHANGE` 是进度量，读内存就能看（2026-12-12 定稿）

**结论：`FOXYCHANGE` 就是 Foxy 的进攻进度计数，读它不需要开监控；盯着 CAM 1C 会把它卡住（游戏机制）。**

证据：

1. **强制写入 → 1C 画面联动**：把 `FOXYCHANGE` 打回 0 再逐级 +1，每级截 CAM 1c
   （`notes/fox_stage_0…8,14.png`）。逐级差分：0→1 差 221 点（噪声级），0→2 差 **22,904**，0→3 差 19,847，0→4 差 5,570
   → 这个值直接决定 1C 里 Foxy 露多少。
2. **可见对象集合不变**：`foxychange=0/1/2/3/4` 四种取值下 `vis[...]` 与坐标完全一致 →
   不是切精灵/挪坐标，是 1C 那段动画帧，**没有独立位置对象**（这就是为什么雷达上只有 B/C/F 三个点）。
3. **自然爬升**：不开监控、只在办公室待机，`FOXYCHANGE` 12 → 18（约 +1/分）；中途开平板盯 1C 的那段是停住的
   —— 与"看住他就不推进"的机制吻合。
4. **全量计数器时间序列**（`notes/log_cnt.txt`，69 个采样 × 每 2.5s）：确定了夜帧里会自己动的量
   （`Counter 21` 小时钟、`Counter 4/6/10/12/14` 一组倒计时、`CLOCKS` 小时数、`bonnie001/bonnie2` 随机计时），
   Foxy 的进度就在 `FOXYCHANGE` 这一个上，其他都是别家/别用的计时。

菜单显示（v14）：

```
X (Foxy) 进度=18 · 快出来了（读内存，无需看 1C；盯 1C 会暂停推进）
```

带「每分钟速率」：值一变就按 `Δ值/Δ分钟` 更新，能看出"他推进得有多快"。
分档（经验，来自强制写入时的画面）：`0–1` 幕闭/刚启动 · `2–6` 探头 · `7–12` 探头加深 · `13+` 快出来了。

> **测试守则（血泪）**：测 Foxy 一定先把**左门关上**再等，否则他直接跳杀、一轮测试白跑；
> 关门后他会撞门（bang）而不是杀你，这时候才是收「出击阈值」的时机。本轮有两次测试就是因为没关门被打断。

> 仍未标定：**"到几才真的出击"**（撞门那一刻的 `FOXYCHANGE`）。要关门跑满一夜，记录撞门瞬间的值即可补齐。

### 10.5 同点多敌：全部画出来

三只常一起待在 CAM 2（开局 Show Stage），早期版本后画的点会把先画的盖掉。现在按「最近节点/坐标簇」分组：

- 组内 >1 个：引脚**围成一圈**（半径 `15 + 2×n` px）均匀散开，每个点单独连线 + 单独标签；
- 文本区加一行汇总：`同点 · CAM 2 → B+F`；
- 实测：`notes/v12_group_night.png`（B、F 同点 CAM 2，两个点两个标签都可见；C 单独在 CAM 5）。

---

## 11. 小屏适配（v11–v12）

之前面板是「360dp 固定宽 + 430dp 固定高 + 固定 topMargin」，小屏横屏时下面一半看不见，标签栏还会跟着内容滚走。现在：

| 项 | 现在 |
|---|---|
| 面板宽 | `min(360dp, 屏宽 - 16dp)`，下限 200dp |
| 面板高 | 屏高 - 顶边距 - 10dp（整块贴满可用高度） |
| 顶边距 | `屏高/9`，夹在 6–100dp |
| 内容区 | `ScrollView` 高度 `0 + weight 1` → 吃掉剩余高度并真正可滚 |
| 标签栏 | 移回面板固定区（**不随内容滚动**），随时可切页 |
| 标题条 | 可拖动，整块面板跟着走；位置夹在屏幕内 |
| MOD 钮 | 拖动同样夹边，不会拖出屏幕 |
| 雷达图 | 高度 `min(250dp, 屏高×38%)`，小屏不再挤爆 |

实测：`notes/small_000.png`（1280×720 @320dpi 开机）、`small_open.png`（面板贴满）、
`small_scroll.png`（滚到「自定义夜 AI 全 20 / 导出对象表」）、`small_radar2.png`（雷达页 + 固定标签栏）。

复现：`adb shell wm size 1280x720 && adb shell wm density 320`，验完 `wm size reset && wm density reset`。

---

## 12. 自定义夜 AI 直写（已闭环）

### 12.1 差分标定法

自定义夜四个卡片下面各有一个数字，之前只能靠点 ▲ 一下一下加。为了知道**哪个计数器就是那只怪的 AI**，
用"改一个、看一个"的差分法（每步都在同一屏内可观测，不用猜）：

| 步骤 | 写的计数器 | 结果（屏幕上） | 判定 |
|---|---|---|---|
| 基线 | — | FREDDY 0 / BONNIE 0 / CHICA 0 / FOXY 0 | — |
| ① | `FREDDY 2` = 20 | **BONNIE = 20**（`bonnie4` 同步变 20） | `FREDDY 2` → Bonnie |
| ② | `FREDDY 3` = 20 | **CHICA = 20**（`chicachange` 同步变 20） | `FREDDY 3` → Chica |
| ③ | `FREDDY 4` = 20 | **FOXY = 20**（`FOXYCHANGE` 同步变 20） | `FREDDY 4` → Foxy |
| ④ | `FREDDY` = 21 | **FREDDY = 21** | `FREDDY` → Freddy |

**映射表（写死进菜单）：**

| 计数器 | 对应 | 备注 |
|---|---|---|
| `FREDDY` | Freddy | 直接显示，未做 20 上限钳制（写 21 就显示 21） |
| `FREDDY 2` | Bonnie | 同步镜像到 `bonnie4` |
| `FREDDY 3` | Chica | 同步镜像到 `chicachange` |
| `FREDDY 4` | Foxy | 同步镜像到 `FOXYCHANGE` |

### 12.2 实现

```java
private static final String[] AI_SLIDERS = {"FREDDY", "FREDDY 2", "FREDDY 3", "FREDDY 4"};
// 快捷键页两个按钮：循环 counterSet(o, 20) / counterSet(o, 0)
```

### 12.3 实测

`notes/ai_all20.png`：点一下「自定义夜 AI 全 20」，面板关掉后四个卡片全部 `20`——
一次写完，不用再点 80 下箭头。

> 未闭环的一点：`BEGIN>>` 在模拟器上点不动（BACK、箭头、滑块的点击都正常，只有 BEGIN 不响应，
> 多种按法/多点扫描都试过）。怀疑该扇页的 BEGIN 事件在二改包里没接上（或对输入有额外判定）。
> 与 AI 直写本身无关——直写已经用"滑块数字实时变化"验证到位。

---

## 13. 免跳杀：两次尝试失败，但把死亡机制抓清楚了（2026-12-12）

**结论：目前没有可用的免跳杀；死亡的实现是「换帧」，不是对象显隐。**

用差分探针（v15 起 `CHG` 日志：位置/可见位/可变值逐帧差分）抓到死亡瞬间：

| 时刻 | 事件 |
|---|---|
| 16:47:08.796 | `f=4` 夜战 |
| 16:48:07.019 | **`f=4 → f=6`（Game Over 帧）**；同一采样 `Active 3@0,0→960,540`、`Active 3.a0: 0→128`、`Counter 2` 变为可见 |
| 16:48:14.692 | `f=1` 回主菜单 |

失败的两条路（实测，别重踩）：

1. **压制跳杀对象**：把 `Jumpscare` 按回 (1440,0) 并 `CRun.objectHide`；或把名字含
   `jumpscare/scary/grab/foxy/freddy/run…` 的对象每 80 ms 挪到 (-2000,-2000) 并隐藏 —— **照样死**。
   死亡不看精灵，看事件程序里的换帧。
2. **拦换帧信号**：每 80 ms 清零 `CRun.rhQuit` / `rhQuitBis` / `rhQuitParam`（Fusion GOTOLEVEL(3) 走这里）
   —— **零命中**，说明这个二改包的换帧不走 `rhQuit`，走 `CRunApp.nextFrame` / `endFrame`。

下一步（明确）：
- 在 `CRunApp` 侧拦：每 tick 读 `currentFrame`，一旦变 GameOver 帧就写回 4（会打断加载，需实测稳定性）；
- 或用 `CHG` 探针继续找「谁把帧设成 6」的那个变量，钉死在安全值；
- 测试必须**先关左门**（不关门狐狸开局秒杀），门控 API 还没摸到，先手动关。

菜单按钮已改名为 **「拦换帧：开/关 — 实验项（实测仍会死）」**，不谎报能力。

> **门控试过并已移除（2026-12-12）**：v21 曾加过「左门强制关闭 / 回开 / 每 200ms 锁门」三键，
> 写 `leftdooranim` / `leftdooranim 2` 企图把门钉在关闭态。**操作者手动实测：防不住跳杀**。
> 已按操作者要求从 v22 起整体删除（源码仅留一行注释记录原因），菜单不再保留失效按钮。

---

## 14. 静态分析：.ccn 事件表结构（2026-12-12，进行中）

动态没抓到 Foxy 的状态量，改从 `.ccn` 里的**编译后事件程序**下手。运行时加载器就在 dex 里（`Events/CEventProgram.load`），读它就能反推二进制布局。

### 14.1 已确证的结构

`.ccn` 里每个帧各有一段事件块，以 ASCII **`ER>>`** 开头，全包共 **11 段**（正好 11 帧）：

```
56516  59884  78188  80282  86928 154478 157126 160184 169130 171932 174284
```

块内布局（按 `Events/CEventProgram.load` 的读取顺序，已在文件上逐字段对齐）：

| 字段 | 宽度 | 实测（夜晚帧，maxOi=121，块 @86928） |
|---|---|---|
| `ER>>` | 4 B | 标记 |
| maxObjects | short | 1000（<300 时运行时会强制 300） |
| maxOi | short | **121** |
| nPlayers | short | 1 |
| nConditions[17] | 17×short | `7,13,24,9,11,10,44,0,0,85,0,84,0,0,82,0,85`（11 帧全一致，是内置条件计数） |
| nQualifiers | short | 0 |
| qualifiers[] | 变长 | 每项 `oi:short, type:short, nLists:short` + 每 list `nObjs:short` + `nObjs×short` |
| `ERop` + int | 8 B | 1 |
| `ERes` + int size + int count | 12 B | @86982：size=65886，count=**334** |
| `ERev` + int size + int count | 12 B | @86994：size=61598，count=**280**（真正的 280 个事件组，body 从 87006 起） |
| `<<RE` | 4 B | 结束标记 |

> 坑：`ERes` 没有 payload，它只声明事件区大小/数量；真正的组数据在紧随其后的 `ERev` body 里。
> 组头（按 `Events/CEventGroup.create`）：`short(未用)`、`u8 nCond`、`u8 nAct`、`short evgFlags`、`short evgLine`、`int evgInhibit`、`int evgInhibitCpt`。
> 实测第一组：`nCond=1 nAct=35 line=1` —— 布局对上了。

### 14.2 条件/动作的记录格式（已从 smali 读出，可直接实现）

`Conditions/CCnd.create`：

```
short  (未用/可能是 oi)
int    code            ← sparse-switch 分派到 CND_* 子类
…参数…                  ← 由具体 CND_* 子类的 load() 按顺序读 CParam.create
```

`Actions/CAct.create` 同构（`short` + `int code` → `ACT_*`）。

`Params/CParam.create`：`short(未用)` + `short type` → 按 type 实例化 PARAM_* 再 `load()`；各类型载荷（实测 smali）：

| param 类型 | 载荷 |
|---|---|
| `PARAM_SHORT` | 1×short（value） |
| `PARAM_OBJECT` | 3×short（oiList / oi / type） |
| `PARAM_EXPRESSION` | 1×short（comparaison）+ 表达式 token（后处理另读） |
| `PARAM_STRING` | 1×CFile 字符串（长度前缀） |

**结论：参数绝大多数是定长的**，所以只要有「code → 参数序列」这张表，就能完整走完 280 个事件组。

### 14.5 又挖到一条规则：`code==0` 的动作有子块跳转（2026-12-12 夜）

`CAct.create` 的 `:sswitch_e7` 分支（**只在 code == 0 时命中**，见 sparse-switch `0x0 -> :sswitch_e7`）：

```
evtNParams -= 1
pos0 = filePointer            // 三个 short 之前的位置
skipLen = readAShort()
readAShort(); readAShort()    // 后两个 short 里第三个是"特殊动作类"编号
seek(pos0 + skipLen)          // 整段子块直接跳过
之后才读剩下的 (nParams-1) 个参数
```

这就是之前"一遇到某种动作就整体错位"的根源。已把它写进 `ccn_dump2.py`（`walk_record(..., is_action=True)`）。

**但仍然没到全量**：加了这条规则后夜晚帧只稳走 68/280 组（之前 110/280，说明这条规则本身方向对，但还有别的细节没对——例如 code==0 时 `nParams` 是否为 0、seek 基准点是否含那 6 字节）。

### 14.7 突破：拉 CTFAK 参考实现后 280 组全量解出（delta=0）

`CTFAK2.0` 的 `Core/CTFAK.Core/CCN/Chunks/Frame/Events/Events.cs` 直接给出真布局，我们之前所有"尺寸猜测"都是多余的 —— **每条记录/每个参数都自带长度前缀**：

```
EventGroup : int16 size(负数) u8 nCond u8 nAct u16 flags
             int16 line int32 isRestricted int32 restrictCpt
             conditions… actions…
             seek(start + -size)

Condition  : u16 size i16 objectType i16 num u16 objectInfo i16 objectInfoList
             i8 flags i8 otherFlags u8 nParams u8 defType i16 identifier
             params… seek(start + size)

Action     : u16 size i16 objectType i16 num u16 objectInfo i16 objectInfoList
             i8 flags i8 otherFlags u8 nParams u8 defType
             params… seek(start + size)          ← 没有 identifier，比 Condition 短 2 字节

Parameter  : int16 size int16 code payload seek(start + size)
```

另外 **Android 构建的 ERev 走特殊分支**：`size += 4`，并且读完 size 后再多读一个 int32 才是数据体
（这正是我一直看到的 `01 00 00 00`）。`ERes` 之后没有 payload。

**实测结果（夜晚帧）**：

```
block @86928  ERev body=87006  end=148604
groups = 280   final pos = 148604   delta = 0        ← 精确闭合
conditions = 580   actions = 904
```

脚本 `ccn_dump3.py`，产物 `events_night.json`。

### 14.10 Foxy 机制定案（静态证据，2026-12-12 夜）

事件表里 group 72–77 完整给出 Foxy 的推进逻辑：

**① 推进计时器 = `Counter 19`（oi=91，@3776,-42）**

```
group 72 条件：
   Always(oi=0, 表达式 == sys65 5000 sys-3 10000 sys-2)   ← 每 5000 帧（≈ 每 5 秒）触发
   Counter 15(oi=79) 某条件成立
   Active 35(oi=0) 条件成立
   officespeed(oi=47) 条件成立
   Counter 23(oi=93) >= 350                              ← 看 1C 的计时；到了就锁死推进
   动作：A num=81 → Counter 19 = <表达式>
```

**② 阶段 = `Active 34`（oi=92，@3070,795，紧挨 CAM 1c）由 `Counter 19` 分档**

| Counter 19 | Active 34（阶段） | 备注 |
|---|---|---|
| `< 10000` | **0** | 幕闭 |
| `10000 – 14999` | **1** | 探头 |
| `15000 – 19999` | **2** | 探头加深 |
| `20000 – 29999` | **3** | 快出来了 |
| `≥ 30000` | **4** | 出来（同时 `Active 43 = 1`） |

**③ 每档另有表现动作**：group 78–82 在 `Counter 15` 条件下按 `Active 34 == 0/1/2/3/4` 分别对 `Cam5`(oi=52) 执行 `A num=17 / num=23`（切换动画/帧）。

**④ 与"盯着就不推进"对得上**：group 72 的增量被 `Counter 23 >= 350` 卡住 —— `Counter 23` 就是"玩家盯 1C 的累计"，
到 350 之后 Counter 19 不再增长，阶段自然停住。这正是操作者说的机制。

**结论（可直接用于菜单）**：
- **真正的状态量 = `Counter 19`（计时）→ 阶段 = `Active 34`（0..4）**
- `FOXYCHANGE` 是死量（读 0 次），`Counter 24`/`Active 16` 是二值开关（0/1），都不是阶段
- 读这两个量**不需要开监控**，雷达可以直接显示「Foxy 阶段 N（Counter19=xxxxx）」

### 14.12 免跳杀可行性（静态结论）+ v23 实现

夜帧里「换帧动作」`A num=2 oi=0 (Active 35)` 一共 **7 处**，各自的条件守卫：

| group | 守卫条件 | 判定 |
|---|---|---|
| 276 | `Counter 18 == 6` + `Active 2 == 0` | **跳杀死亡**（Foxy 等） |
| 277 | `Counter 18 == 6` + `Active 2 == 1` | **跳杀死亡**（另一分支） |
| 107 | `Active 44 (oi=109) >= 50` | 待判定（可能是 6AM / 结束） |
| 131 | `Ini (oi=119) >= 70` | 待判定 |
| 176 | `oi=131 >= 450` + `oi=132` 取反 | 待判定 |
| 275 | `oi=145 == 0` | 待判定 |
| 279 | `oi=132` 取反 | 待判定 |

**结论：跳杀这条链是干净的 —— `Counter 18` 到 6 才换帧。**
把 `Counter 18` 每 100ms 钉回 0，group 276/277 永不成立 → 不会因跳杀换帧。

v23 已实现：

- **雷达 Foxy 行改读真值**：`Counter 19` 按 10000/15000/20000/30000 分档成 0..4，
  再带 `Counter 23`（盯 1C 计时，≥350 显示"已锁死推进"）
- **「免跳杀」按钮**：开起来后每 100ms 把 `Counter 18` 写 0，日志打 `NO-DEATH pin Counter18 x -> 0`

> 未验证：v23 编译签名完成，但 MuMu 当前离线（`connect 16384` 拒绝），没做运行时验证。
> 其余 6 处换帧守卫尚未逐一定性（可能包含正常的 6AM/换夜逻辑，误钉会卡关）。

### 14.14 重大更正：OI 映射之前是错的（v27/v28）

`CObjInfo.oilIndex` **不是** `rhOiList` 的数组下标。真正的 OI 表是 `CRun.rhOiList:[CObjInfo]`，按数组下标读 `oilName` 才准。v27 已把整张表 dump 出来：

```
oicount=120
OI i=0   Counter 19      OI i=81  Counter 15     OI i=89  Counter 16
OI i=1   bonnie4         OI i=90  Counter 17     OI i=91  Counter 7
OI i=2   FOXYCHANGE      OI i=92  Counter 12     OI i=93  Counter 18
OI i=3   chicachange     ...                     OI i=111 Counter 24
```

**用正确表重读事件后，结论全变了：**

| 之前（错） | 现在（对） |
|---|---|
| oi=91 = Counter 19 | oi=91 = **Counter 7** |
| oi=92 = Active 34 | oi=92 = **Counter 12** |
| oi=89 = Counter 18 | oi=89 = **Counter 16** |
| oi=93 = Counter 23 | oi=93 = **Counter 18** |

正确的 Foxy 链条（group 72–77）：

```
group 72  条件：Counter19==5000/10000（节拍）+ Counter13 + Active15 + Counter18>=350
          动作：累加 Counter 7
group 73-77  Counter 7 <10000 / 10000-15000 / 15000-20000 / 20000-30000 / >=30000
          →  Counter 12 = 0 / 1 / 2 / 3 / 4     ← 这才是阶段
group 276/277  Counter 16 == 6 → 换帧（Game Over 分支之一）
```

v28 已改成钉 `Counter 16` 并显示 `Counter 7/12`，但实测：**开了之后"已拦 0 次"**，夜 5 依然被秒。
说明死亡**不走** `Counter 16`（至少夜 5 不是）。

### 14.15 `oi >= 120` 是什么：qualifier，不是对象

7 处换帧里熊那条的守卫是 `oi=131 >= 450`。OI 表只有 120 项（0..119），
而 Fusion 的 **qualifier（对象组）编号从 0x80=128 起** —— `131 = 0x83` 就是**第 3 个 qualifier**。
所以它根本不是一个具体对象，`findObject(name)` 永远找不到，按名字钉死这条路到此为止。

### 14.16 结论：只剩 B 方案

- **A（按名字钉）已到头**：熊的守卫是 qualifier 组，不是具名对象；
- **B（封换帧动作）**：7 处换帧动作都是 `A num=2 ot=-3 oi=0`，宿主是 `ot=-3` 的伪对象。
  要么让这些事件的条件永不成立（需要逐个压 qualifier 组的计数器），
  要么在运行时拦「换帧」这个动作本身（回到最早试过的 `rhQuit`/`nextFrame` 方向，但现在知道了
  触发点是这 7 条事件，可以只在这 7 条成立时拦，误伤面小）。

**建议**：把 `Counter 16`、`Counter 18`、qualifier 组的计数器一起"监控 + 到阈值前清零"，
即"看到任何一个死亡守卫接近阈值就清零"，而不是只钉一个。

**免跳杀：实测有效 ✅**

```
开「免跳杀」后空转 150s：
NO-DEATH pin Counter18 1 -> 0   (#1 #2 #3 #4 #5 #6)
12 AM → 3 AM 全程存活，帧号始终 f=4（夜战未中断）
截图：notes/v23_alive.png（3 AM / POWER 62% / 面板显示"免跳杀：开（已拦 4 次）"）
```

机制与静态结论一致：死亡流程把 `Counter 18` 从 0 置 1、再置 6；我们每 100ms 把它按回 0，
group 276/277（`Counter18 == 6` 才换帧）永不成立。

**雷达 Foxy 行：读真值 ✅**（`notes/v23_radar.png` / `v24_radar.png`）

```
v23: X (Foxy) 阶段=0/4 · 幕闭  Counter19=17 · 盯1C=11606/350（已锁死推进）
v24: X (Foxy) 阶段=0/4 · 幕闭  Counter19=17 · Counter23=0（未达推进门槛 350）
```

**修正一处解读错误**：`Counter 23 >= 350` 在 group 72 里是**推进的前提条件**（满足才允许涨），
不是"看久了就锁死"。v23 里写成"已锁死推进"是错的，v24 已改成「未达推进门槛 350 / 推进门槛已满足」。
新开局 `Counter23=0`、`Counter19=17` → 阶段 0，逻辑自洽。

**仍未定性**：另外 6 处换帧守卫（group 107/131/176/275/279）未逐一验证，
可能是正常的 6AM / 换夜逻辑，误钉会卡关。

### 14.17 v31：多守卫兜底清零 —— **整夜存活并 6AM 正常结算**（2026-12-12 22:00）

做法（免跳杀开关里）：

1. `Counter 16 == 0`（死亡标志位）；
2. `Counter 18 < 300`（Foxy 推进门槛）；
3. `Counter 7 = 0`、`Counter 12 = 0`（Foxy 计时/阶段）；
4. `Counter 20 < 300`；
5. **兜底**：所有计数器只要进入 **[340, 470]** 就清零，排除小时计时器（`Counter 6/9/10/21`）、电量（`Counter 22/26`）、`CLOCKS`。

实测（夜 5，之前 60 秒内必死）：

```
21:54:51 f=4   夜战开始
22:00:53 f=8   6 AM 结算      ← 全程 f=6(GameOver) 出现 0 次
22:01:06 f=1   回菜单
累计存活 ≈ 6 分钟（整夜），期间 clamp 日志：
  NO-DEATH clamp bonnie001 403 -> 0 / Counter 8 341 -> 0 …
```

**结论：多守卫兜底清零可用** —— 不是钉死某一个量，而是把所有"AI 计时器型"计数器在触到死亡阈值前清零。
副作用：其余怪的 AI 也被一起冻住（本来就要"无敌"），但小时钟/电量/CLOCKS 排除在外，所以**该到 6AM 照样正常过夜**。

### 14.18 v37：菜单精简 + 「整夜无敌」二次实测通过（2026-12-12 23:09）

**菜单精简**（按操作者要求）

| 保留 | 移除 |
|---|---|
| 电量锁定 100% / 解除 | 清空 CLOCKS 冻结 |
| 时间 +1 小时 / 直接拖到 6:00 | 解除袭击冻结 / 冻结小时计时器 / 清空全部冻结 |
| AI/移动计时归零 | 自定义夜 AI 全 20 / 全 0 |
| **免跳杀（整夜无敌）** | Foxy 状态 +1 / 归零（死量，无意义）|
| 雷达（同点分组）| 抓取位置快照 / 清空快照标记 / 导出对象表 |
| 计数器 / 全局值 / 对象 三页 | — |

**「整夜无敌」二次实测（夜 5，12AM 起全程空转）**

```
t=+300s  f=4 -> f=8        （6 AM 正常结算）
f=6(GameOver) 出现次数：0
f=8(6AM) 出现次数：5
```

结论：**免跳杀 = 真正的整夜无敌**，不跳夜、不冻时间，正常到 6AM 结算。按钮文案已改成「免跳杀：开/关 — 整夜无敌（实测 6AM 正常结算）」。

**雷达 Foxy 行**改成如实描述：

```
X (霍斯/Foxy) 1C 无独立对象 —— 画面由 Perspective 全景绘制  P2alt=[...]  FOXYCHANGE=..(条件读 0 次)
```

`P2alt` 是 `Perspective 2` 扩展的可变值快照（静态里它是唯一被事件写入 0/1/2 的全景状态），留给下一步对齐阶段用。

### 14.19 v42：整夜无敌已按操作者要求移除（2026-12-12 23:35）

`免跳杀 / 整夜无敌` 整块功能（按钮 + 100ms/16ms 定时器 + 守卫清零逻辑）已全部删除。
原因：**只对"办公桌静止空转"有效**（两次实测 300s 到 6AM），一旦**移动视角**（切镜头/开平板/左右看）
3–5 轮内必死；且排除了 Counter16、Active16、Counter12/13/15/24 等守卫后仍找不到真正那条，
按名字钉这条路已穷尽。

**最终菜单（v42）**

| 页 | 内容 |
|---|---|
| 快捷键 | 电量锁定 100% / 解除电量锁定 / 时间 +1 小时 / 直接拖到 6:00 / AI/移动计时归零 / **解除 AI 计时冻结** |
| 雷达 | 13 个 CAM 节点 + B/C/F 三只位置（同点分组）+ 霍斯说明行 |
| 计数器 / 全局值 / 对象 | 调试三页（保留）|

**保留的静态成果**（仍在报告里可查）：
`.ccn` 事件表完整解析（280 组 / 580 条件 / 904 动作，delta=0）、OI→对象名全表（含 OI≥120，
经帧实例块 chunk 13112 + handle 反查）、死亡守卫清单（7 处换帧动作及其条件）。

```
python ccn_analyze.py            # 全帧读写排名（找状态量候选）
python ccn_analyze.py 94 93 77   # 指定 OI 的全部事件
python ccn_expr.py 92            # 指定 OI 的事件 + 解出比较符与常量（阈值）
```

### 14.9 OI → 对象名映射后的读数排名（2026-12-12 夜）

用 `notes/dump_night_a.txt`（夜帧 120 个对象，idx 0..120）做 OI→名字表，统计夜帧 280 组事件里的读写：

**被「条件」读取最多（= 真正的状态量候选）**

| oi | 读 | 写 | 对象 | 类型 | 位置 |
|---|---|---|---|---|---|
| 0 | 146 | 80 | Active 35 | CActive | 0,0（多为框架/计时驱动） |
| **47** | **75** | 2 | **officespeed** | CCounter | 1440,0 |
| 115 | 27 | 3 | Active 47 | CActive | 1440,0 |
| 112 | 23 | 7 | Active 46 | CActive | 1440,0 |
| 46 | 13 | 2 | Counter 2 | CCounter | 1440,1 |
| 91 | 12 | 2 | **Counter 19** | CCounter | 3776,-42 |
| **94** | **12** | 7 | **Counter 24** | CCounter | 3393,-142 |
| 79 | 9 | 16 | Counter 15 | CCounter | 3060,-66 |
| 77 | 7 | 16 | bonnie4 | CCounter | 3434,-300 |

**Foxy 区域计数器（x≈2900–3600）逐个看**

| oi | 名字 | 读 | 写 | 判定 |
|---|---|---|---|---|
| 81 | **FOXYCHANGE** | **0** | 2 | **死的**——没人读它，与操作者实测一致 |
| 85 / 86 | Counter 16 / 17 | 0 | 0 | 纯显示位 |
| 7 / 8 | leftdooranim(2) | 0 | 0 | 纯显示 |
| 94 | **Counter 24** | **12** | 7 | **Foxy 区最活跃的读量**，重点 |
| 93 | Counter 23 | 1 | 3 | 次要 |
| 77 | bonnie4 | 7 | 16 | 疑似另一只的 AI |
| 79 | Counter 15 | 9 | 16 | 疑似另一只的 AI |

**Counter 24 的用法（实事件节选）**

- group 0（初始化）：`A num=3 oi=94`、`A num=40 oi=94` —— 与 `Active 16`(oi=95) 成对初始化
- group 83：`C num=-42（比较可变值）oi=94` → `A num=82（oi=96 Active 17）`
- group 84：`C num=-42 oi=94` → `A num=81（oi=96）`
- group 99：`C num=-28（oi=47 officespeed）+ C num=-14（oi=107）` → `A num=31（设置可变值）oi=94`

→ **Counter 24 是被读、被比较、被设置的那一个**，`FOXYCHANGE` 不是。

脚本：`ccn_analyze.py`（`python ccn_analyze.py` 出排名；`python ccn_analyze.py 94 93 77` 出指定对象的全部事件）。

**下一步**：解表达式常量（用 CTFAK 的 `Expressions/*.cs` 对齐 token 类型），把 `C num=-42 oi=94 比较 <常量>` 里的阈值读出来，即可给出「Counter 24 到几 = Foxy 到什么阶段」。

以 `dump_night_a.txt` 里的对象序号当作 OI 初值（`FOXYCHANGE idx=81`）反查：

| 结果 | 数量 |
|---|---|
| 引用 oi=81 的**条件**（读） | **0** |
| 引用 oi=81 的**动作**（写） | 2（num=26 / num=27，无参数，group 6 / 7 各一条） |

→ 与操作者实测一致：**`FOXYCHANGE` 不是被读取的状态量**，它更像一个只被偶尔写入的显示用计数器。

夜帧整体热度（供下一步定位）：

- 条件引用最多的 OI：`47`(75)、`115`(27)、`122`(27)、`112`(23)、`111`(18)
- 动作写最多的 OI：`53`(92)、`52`(88)、`61`(22)、`119`(18)、`68..78`(各 16)
- 条件类型：`Compare counter`(-81) 131 次、`Always`(-7) 115、`Compare alterable`(-42) 68
- 动作类型：`Set alterable`(31) 226 次、`Set counter`(26/27) 125 次

**下一步**：把 `objectInfo` 正确映射到对象名（CTFAK 用 `frame.Objects[objectInfo]`），
然后直接列出「1C 相关」与「Foxy 相关」的条件-动作链，定位真正的状态变量。

靠纯 smali 逐字节试出来已经到边际收益递减：`.ccn` 事件格式里有至少两处"隐式跳转/子块"（`code==0` 的 seek 是其一），继续盲试成本很高。

**推荐**：拿开源参考实现对照，一步到位 —— `CTFAK/CTFAK2.0`（C#，Fusion 反编译器）或 `NebulaFD` / `Anaconda` 里的 **event reader** 源码，
把它的 `ReadEvent/ReadCondition/ReadAction/ReadParam` 与我们的实现逐行对齐，就能立刻定位剩下的差异点，而不必继续猜。

拿到事件表之后的动作不变：搜 `FOXYCHANGE` 的 OI → 定位 Foxy 状态变量与阈值。

### 14.4 事件块与记录：已验证到什么程度（2026-12-12 晚）

**已 100% 确证（帧 1，菜单帧，与 smali 逐字段对齐）**

| 项 | 实测 |
|---|---|
| 块内 chunk 顺序 | `ER>>` → `ERop`(+4) → `ERes`(size,count) → **`ERev`(size,count) + 事件数据** |
| 帧 1 的 ERev | @56582，size=706，count=5 → 数据体 @56594，恰好结束在 57300（下一个 `ERev` @57300） |
| 夜晚帧的 ERev | @86994，size=61598，count=**280** → 数据体 @87006，末 148604 |
| 组头 | 16 B：`short(未用) u8 nCond u8 nAct short flags short line int inhibit int inhibitCpt` |
| 条件/动作头 | 16 B：`short int code short oi short oiList byte fl byte fl2 byte nParams byte defType short ident` |
| 参数头 | `short + short type`；表达式 token = `int type (0=结束) + short n + (n>6 时 n-6 字节)` |
| 参数类型表 | `param_schema.json`，44 项（PARAM_TIME=8、PARAM_GROUP=4、PARAM_OBJECT=6 …，均按各类 `load()` 核过） |

**尚未对齐的（卡点）**：帧 1 第 0 组能完整解出（1 条件 code=-1 + 1 动作 code=0x270002），
但从第 1 组开始组头位置对不上；对「条件/动作尾部额外字节」做了 0–60 的二维穷举，没有一组能精确落到 57300。
→ 说明**参数载荷表里仍有若干类型尺寸不对**（不是扩展字段问题：CCnd.create 里除了 16 字节头之外没有任何额外 read，
已用 grep 确认全文只有 9 处 `read*`）。

**下一步（纯机械）**：写逐类型校验器 —— 对类型表里的每一项，在事件流中找到使用该类型的参数，
检查其后的字节是否构成「合法参数头（id 小、type∈1..0x30）」；不合法就 ±2/±4 调整该类型尺寸，直到全表自洽。
表一旦自洽，280 组即可全量 dump。

脚本：`ccn_events.py`（块定位+头部）、`ccn_strings.py`（ERes 试探）、`ccn_group.py`（组头验证）。

---

## 15. 下一步（可选）

1. **Foxy 绝对阈值**：让 Foxy 真跑一次，标定「`FOXYCHANGE` 到几就出击」；目前只有经验分档。
2. **夜数直改**：`nightlevelmegacool` / `customwork` 语义未验，摸清后可做「一键跳到第 N 夜 / 解锁自定义夜」。
3. **真·免袭击**：目前是钉死移动/动画计时（实测整夜无袭击）。若要更彻底，可在 `Jumpscare` 对象出现瞬间置隐藏，或直接改 `.ccn` 里的 AI 初值。
4. **菜单美化**：现在纯 `TextView` 拼装，可换卡片式分组 + 冻结项可点删除列表。
5. **瘦包**：删 `assets/modplugin/`（4.9 MB 死重）+ 去掉未用 ABI，能压 ~10 MB。


