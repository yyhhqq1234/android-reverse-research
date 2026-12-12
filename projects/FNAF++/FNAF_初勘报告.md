# FNAF++（玩具熊的五夜后宫 高清加强版）初勘报告

> **历史留档**：本文件是 2026-12-12 接案当天的初勘记录。项目已于同日以「内置修改菜单 v9」收口完结，
> **最终结论请看 [`work_fnaf/FNAF_内置菜单_报告.md`](work_fnaf/FNAF_内置菜单_报告.md)**。
> 修正一处：本报告 §2 把引擎写成「Java + libGDX」，实际坐实为 **Clickteam Fusion 2.5 Android 运行时**
> （libGDX 只是它的渲染后端，游戏逻辑在 `res/raw/application.ccn` 里由 Java 解释器执行）；
> §3 里「配置解不开」的卡点也已绕过——直接换掉插件壳的 `classes2.dex`，不必再解 `mod_config`。

> 分析对象：`projects/FNAF++/玩具熊的五夜后宫（高清加强版）_1.0.apk`（310,287,323 B）
> 解包树：`projects/FNAF++/玩具熊的五夜后宫（高清加强版）_1.0/`（zip 直解，非 apktool 产物，601 MB）
> 初勘时间：2026-12-12 · 阶段：接案 / 静态初勘（未做动态、未改包）

---

## 1. 包体指纹（aapt 实测）

| 项 | 值 |
|---|---|
| package | `com.lostpawplay.fnafplusfanmade` |
| versionName / versionCode | `1.0` / `1` |
| 应用名 | 玩具熊的五夜后宫（高清加强版） |
| APK 大小 | 310,287,323 B |
| SHA-256 | `C4F0282CA032D18F86F6DC6F2060CB4B2514BE70A9C52AD8C92DBA8ABE5E1A0D` |
| minSdk / targetSdk | 19 / 31 |
| ABI（4 档） | `arm64-v8a` `armeabi-v7a` `x86` `x86_64` |
| 入口 Activity | `com.lostpawplay.fnafplusfanmade.Main` |
| 权限（仅 3 项） | `INTERNET`、`FOREGROUND_SERVICE`、`QUERY_ALL_PACKAGES` |
| 签名 | `CN=by_wxw`（非原厂，**第三方重签**）<br>SHA-256 `3fd6ffdb59e237fe0d612dce84ac4140b76911e4e2cc9d232c124cefafa2add9` |

### 1.1 体积构成（解包树实测）

| 目录 | 大小 | 说明 |
|---|---|---|
| `res/` | 285.0 MB | **游戏资源主体**（37 个 res 子目录，drawable/raw 系列） |
| `lib/` | 10.4 MB | 4 ABI × 5 个 .so |
| `assets/` | 4.8 MB | **只有 `modplugin/`**，无游戏素材 |
| `classes.dex` | 3,729,544 B | 主 dex（Java/libGDX） |
| `classes2.dex` | 16,460 B | 极小，插件胶水 |

> 结论：这是**资源重包型**改造包——资源全塞 `res/`，代码层只有薄薄一层 Java。

---

## 2. 引擎与代码面

- **框架**：libGDX（`classes.dex` 中命中 `com/badlogic/gdx/math/*`、`com/badlogic/gdx/physics/box2d/*` 等类路径）。
- **native 清单**（每 ABI 各 5 个）：

| 库 | arm64 大小 | 角色推断 |
|---|---|---|
| `libgdx.so` | 236,024 B | libGDX core JNI |
| `libES1Renderer.so` | 697,144 B | GLES1 渲染后端 |
| `libES2Renderer.so` | 740,600 B | GLES2 渲染后端 |
| `libES3Renderer.so` | 741,896 B | GLES3 渲染后端 |
| `libRuntimeNative.so` | 275,216 B | 运行时支撑层 |

- **Java 面**：无 Unity / 无 IL2CPP / 无 Flutter / 无 RN；逻辑量小，改造面主要在资源与配置，不在 dex。

---

## 3. ★ 关键发现：包内已带第三方 Mod 插件框架

`assets/modplugin/` 不是原厂物，是**别人二次打包时塞进去的插件宿主**：

| 文件 | 大小 | 说明 |
|---|---|---|
| `loader/com.mod.plugin.loader.apk` | 138,599 B | 引导器（仅 `classes.dex` 119,028 B + manifest） |
| `main/com.mod.plugin.main.apk` | 4,932,483 B | 插件主体：`com.mod.plugin.main` **v1.4.4**（code 10404），minSdk 21 / targetSdk 29 |
| `mod.json` | 34 B | **混淆字节流**（非明文 JSON） |
| `mod_config` | 1,301 B | **混淆字节流**（不可直接当文本读） |

配套注入到主 manifest 的组件：

- `com.mod.plugin.shell.provider.FakeProvider` —— 插件壳的 provider 占位（借壳加载用）
- `com.lostpawplay.fnafplusfanmade.ghprovider` —— 包内自定义 provider
- `com.google.android.play.core.assetpacks.AssetPackExtractionService` —— 原厂 Play Core 残留

### 3.1 `mod.json` / `mod_config` 的加密面（已试过，未破）

- 单字节 XOR（0x01–0xFF 全扫）：**无命中**，无任何可读明文倾向。
- 按词表做重复钥 XOR（`mod_config` / `com.mod.plugin` / `modplugin` / `fnaf` 等）：**无命中**。
- 单字节加减（`sub`/`add` 0x01–0xFF）：**无命中**。
- `loader/classes.dex` 里 `mod_config` 字符串命中 1 次，但**无 `AES`/`XOR`/`RC4`/`Base64`/`decrypt` 明文标记** → 解密例程被混淆，需反编译 loader dex 才能定位算法与 key。

> 现状判定：**框架看得见、配置解不开**。这是本项目的第一个技术卡点。

---

## 4. 当前可走的三条路（按性价比排序）

1. **反编译 `com.mod.plugin.loader.apk`（119 KB dex，成本最低）**
   → 定位 `mod_config` 读取点 → 还原解混淆算法与 key → 得到明文 `mod_config` 结构。
   拿到结构后就等于拿到「这套 mod 框架支持哪些功能开关」的完整说明书。
2. **静态改包（绕开插件框架）**
   → 资源在 `res/`，脚本/数值若在资源或配置里，走「解包树改 → apktool 回编 → zipalign → apksigner v1+v2」。
   注意：本包已第三方重签（`CN=by_wxw`），**不能覆盖原始签名**，只能另起签名线自测。
3. **动态观察插件加载链**
   → 装包后 hook `FakeProvider` / `ghprovider` / `AssetPackExtractionService` 的调用，看插件 apk 何时被 DexClassLoader 拉起。
   MuMu 可跑（4 ABI 齐全，x86_64 直接命中，不吃 Houdini 转译）。

---

## 5. 待确认 / 下一步

- [ ] 反编译 loader dex，定位 `mod_config` 解密例程（首推，1 次会话可出结论）
- [ ] 确认 `com.mod.plugin.main` 的功能面（是否已含作弊菜单/内置 UI）
- [ ] 确认游戏数值存放位置：`res/raw`、`res/drawable` 贴图包、还是 dex 内常量
- [ ] 判断能否**剥掉插件框架**做干净基线包（做改造前的对照基准）
- [ ] 定签名线：沿用本包 `CN=by_wxw` 不复签，还是新起本地 keystore

---

## 6. 雷区（本包特有）

- **中文路径**：`aapt dump badging` 对 `projects/FNAF++/玩具熊的五夜后宫（高清加强版）_1.0.apk` 直接报 `Illegal byte sequence`；必须拷到英文 ASCII 路径再跑（本次用 `.tmp/fnaf.apk`），用完即删。
- **apksigner 依赖 JAVA_HOME**：不设 `JAVA_HOME=D:\APK-Reverse\tools\jre\jdk-21.0.4+7-jre` 会报 `JAVA_HOME is not set`。
- **`assets/` 只有 modplugin**：别以为素材在 assets 里找不到了就是解包失败——素材在 `res/`（285 MB）。
- **重签包不可当原厂基线**：任何「原包 SHA256 未变」类校验对本包无意义，原包本身就是二改产物。
