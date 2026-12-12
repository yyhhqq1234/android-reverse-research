# CLAUDE.md — 安卓逆向项目集

> 工作区：`D:\APK-Reverse`（Windows + 中文路径）。本文件给 Claude / Claude Code 看：先读 `AGENTS.md`（协作协议与 DoD），再读本文件（实操命令与坑位），再读子项目文档。
> 公开仓库：<https://github.com/yyhhqq1234/android-reverse-research>（PUBLIC，MIT；收"文本产物"——文档/脚本/反编译与解包树，判据：文本 + 单文件 ≤ 2 MB；APK/密钥/二进制不入库）。发布边界与检查清单以 `AGENTS.md` §6 为准。

## 1. 这是什么地方

安卓逆向 + 改包工作区，**9 个项目**共用一套工具链（6 个已完结封存 + **3 条活跃开发线**）：

**活跃开发线（本地未入库，禁止当完结项目清理，产物只写各自 `work_*`）：**

- `projects/DickCat/`（DickCat 3.0.3，`com.DickCat.chat`）：Flutter AOT + 腾讯云 IM，payload AES（`FBEncryptionService8`），无 SSL Pinning；产出在 `work_dickcat/`，先读 `work_dickcat/REPORT.md`。`mitm/`、`crypto/`、`replay_*.json` 含 token/密钥，已 gitignore，禁止入库外传。另有 `角色卡创作/` 文档线（`ROLECARD_CREATION_GUIDE.md` V2.14 + 2 张成品卡）。
- `projects/DZMM/`（DZMM 1.1.5，`com.dzmm.app`）：Kotlin/Java + WebView 混合壳，无自研 so（仅 Sentry 崩溃库）；核心是 ECDSA P-256 域名清单 + 44 域名池 + 多节点测速选路 + Cookie 跨域迁移。报告在 `work_dzmm/`，先读 `DZMM_REVERSE_REPORT.md`（壳层）→ `DZMM_WEB_AI_CARD_REPORT.md`（Web 前端：tRPC/SSE 扣费、角色卡 V3、酒馆兼容矩阵）。
- `projects/TXBM/`（天下布魔 初始养成版 1.5 修复2.0，`com.pinkcore.tkfm.erolabt.offline.growth`）：Unity 2022.3.62f2 IL2CPP + 爱加密 AppGuard。加密面已破（明文 so + 明文 metadata），自研 `mkdump.py` 出 13976 类 / 65260 字段带偏移 / 103882 方法带地址；内置菜单 v1 已进包并在 MuMu 实测生效（银币/魔晶石/体力/母性点）。成品 `work_txbm/build/txbm_menu_signed.apk`（380,629,959 B，v1+v2+v3），先读 `work_txbm/TXBM_收口报告.md`；菜单 UI 与作弊检测压制待续。**注意**：本机 frida 对该包不可用（Houdini 下 arm64 server 段错误、x64 agent 注不进），走"重打包 + 自带 arm64 .so"路线。

**完结项目（封存，只做复现/验证）：**

- `projects/BREM/`（别惹恶魔）：smali 层改包 —— ✅ **已完结**。最终成品 `projects/BREM/别惹恶魔_无冷却无消耗_安卓16_最终版.apk` 可直接用，不要再动。
- `projects/NECR/`（Necromancer）：Unity IL2CPP + 360 DynCryptor 企业版壳 —— ✅ **已完结封存**（`release_stable` v19 在用，只做复现/验证，不开新改包）。
- `projects/WZRY/`（王者荣耀离线测试版）：Unity Mono + `libGameCore.so`，战斗数值/技能表改造 —— ✅ **已完结**（2026-12-02 收口），入口 `projects/WZRY/_unpacked/INDEX.md` + `REPORT*.md`；**基线包 = `_unpacked/build/wzry-v45.apk`**（v1+v2+v3、zipalign 4 已验，2041.8 MB；原包 `wzry.apk` 2026-12-01 已删），只做复现/验证，禁止覆盖。
- `projects/SUBR/`（自研 IL2CPP 靶标）：`esp_mod/` JNI 改包链（jadx/apktool 反编译树与 `tools/` 已于 2026-12-01 清理，可重建） —— ✅ **已完结封存**（静态审计 + 改包链闭环，只做复现/验证），入口 `projects/SUBR/REPORT.md`。
- `projects/GRANNY/`（奶奶 共存版 1.7.0，`com.dvloper.granny.clone`）：Unity 2018.2 **Mono** 包，dnlib 直改 `Assembly-CSharp.dll` IL 做 **OutWitt 菜单放大 2.0x** + 跳过 token 页 —— ✅ **已完结**。成品 `work_granny/build/apk/granny_scale_v3_20x.apk`（v1+v2+v3、zipalign 4），K80 Pro/Android16 实测通过；技术细节与复工指南见 `work_granny/00_结项报告.md`，MuMu 跑不了的原因见 `work_granny/GRANNY_实测记录.md`。
- `projects/FNAF++/`（玩具熊的五夜后宫 高清加强版 1.0，`com.lostpawplay.fnafplusfanmade`）：**Clickteam Fusion 2.5 Android 运行时**（Java 解释器 + libGDX 渲染 + `res/raw/application.ccn` 272 MB 游戏数据），签名 `CN=by_wxw`（二改包）—— ✅ **已完结**（2026-12-12 菜单 v9 收口）。内置修改菜单：电量锁定 / 时间+1h / 直达 6AM / 免袭击 / 敌人位置雷达 / 自定义夜 AI 直写；成品 `work_fnaf/build/fnaf_mod_v9_signed.apk`（309,869,533 B，v1+v2+v3）；改包链 `work_fnaf/build_all.ps1`（ECJ→d8→zip 手术→zipalign→apksigner，本机无 JDK 走 ECJ）。反射链与计数器语义见 `work_fnaf/FNAF_内置菜单_报告.md`；`assets/modplugin/` 已是死重（插件壳 dex 被替换）。

> `projects/DWRG/`（第五人格）已移除，仅 `docs/CLEANUP-20261201.md` 留档。

- 工具链（只用不用改）：`tools/platform-tools/`（adb）、`tools/build-tools-win/android-14/`（aapt2/d8/apksigner/zipalign）、`tools/jadx/`、`tools/jre/`；自研脚本统一在 `tools/_unified/scripts/`。

子项目必读（按顺序）：

1. `projects/FNAF++/work_fnaf/FNAF_内置菜单_报告.md` — 已完结线：Fusion 运行时反射链、计数器语义表、雷达与 AI 直写、构建链与雷区（初勘报告 `FNAF_初勘报告.md` 只作历史留档）。
2. `projects/BREM/说明.txt` — BREM 改了哪三处。
3. `projects/NECR/work_necr/00_准备状态_必读.md` — NECR 工具链现状与“等用户动手”清单。
4. `projects/NECR/work_necr/NECR_IL2CPP改包报告.md` — dump.cs 导读、L0–L3 四条改包路线、E1–E20 失败战报。
5. `projects/NECR/work_necr/release_stable/PATCHES_v1.md` — 去壳 v1 的 P1–P4 补丁与复刻步骤（仅本机，公开仓库不收 `release_stable/`）。
6. `ADB_INSTALL_REPORT.txt` — adb 来源与版本校验。

## 2. 常用命令（PowerShell）

所有路径含中文，优先双引号包裹；apktool / Il2CppDumper 失败时先换英文暂存路径再试。

```powershell
# 设备确认（任何 adb 活之前先跑；测试机固定 16384，提权走 adb root）
D:\APK-Reverse\tools\platform-tools\adb.exe connect 127.0.0.1:16384
D:\APK-Reverse\tools\platform-tools\adb.exe -s 127.0.0.1:16384 root
D:\APK-Reverse\tools\platform-tools\adb.exe devices

# 安装 / 拉取（NECR 流程：用户开机并手动进主界面后，Agent 接管）
D:\APK-Reverse\tools\platform-tools\adb.exe install "D:\APK-Reverse\projects\NECR\work_necr\repack\necr_unshelled.apk"
D:\APK-Reverse\tools\platform-tools\adb.exe pull /sdcard/Download "D:\APK-Reverse\projects\NECR\work_necr\prod\"

# 反编译 / 回编（apktool 3.0.3 实际位置：tools/_unified/jars/apktool.jar，已 gitignore）
java -jar "D:\APK-Reverse\tools\_unified\jars\apktool.jar" d "D:\APK-Reverse\projects\NECR\Necromancer.apk" -o D:\tmp\necr_src
java -jar "D:\APK-Reverse\tools\_unified\jars\apktool.jar" b D:\tmp\necr_src -o D:\tmp\necr_repack.apk

# G1 校验门（内存 dump 自检）
python "D:\APK-Reverse\tools\_unified\scripts\g1_gate.py" "D:\APK-Reverse\projects\NECR\work_necr\prod\"

# 接法A（CE 做数值/dump，全局脚本）：6 步全自动，末端验活 127.0.0.1:52734
powershell -ExecutionPolicy Bypass -File "D:\APK-Reverse\tools\connect-ceserver.ps1" -CeserverBin "D:\APK-Reverse\tools\installers\ceserver75\ceserver_x86_64"

# 去壳组装 / IAP 补丁（按 PATCHES.md 来，不要改脚本内 SO 路径约定）
python "D:\APK-Reverse\tools\_unified\scripts\assemble_unshelled.py" build/dex/classes.dex
python "D:\APK-Reverse\tools\_unified\scripts\patch_iap.py"

# 签名对齐链（tools/build-tools-win/android-14）
.\tools\build-tools-win\android-14\zipalign.exe -f 4 in.apk aligned.apk
.\tools\build-tools-win\android-14\apksigner.bat sign --ks <keystore> --v1-signing-enabled true --v2-signing-enabled true aligned.apk
```

frida 注意：本机 pip 是 frida-tools 14.10.4 + frida-py 17.18.0，CLI 不在 PATH，用 `python -m frida`；frida-server 必须用 `tools/` 下 17.18.0（`frida-server-x86/x86_64`），PC 与 server 版本必须一致。

## 3. 版本钉死（不要升级）

- adb 1.0.41 / 37.0.1（`ADB_INSTALL_REPORT.txt` 有 SHA256）
- apktool 3.0.3 / Il2CppDumper 6.7.46 / AssetStudioMod v0.19.0 / BlackDex v3.2
- frida-server 17.18.0 == PC frida 17.18.0
- NECR 参照 Unity 2021.3.18f1（changeset `3129e69bc0c7`）
- NECR / BREM 本地测试签名用的 keystore / jks 与口令仅保存在本机，不提交到公开仓库；`assemble_unshelled.py` / `build_menu.py` 用环境变量 `NECR_KEYSTORE_PASS`（默认 `CHANGE_ME` 占位）。

## 4. 红线与坑位

- 原包只读：`projects/BREM/别惹恶魔.apk`、`projects/NECR/Necromancer.apk`、`projects/GRANNY/奶奶（共存版）_1.7.0.apk`、`projects/DickCat/DickCat_3.0.3.apk`、`projects/DZMM/DZMM_1.1.5.apk`、`projects/TXBM/天下布魔-修复2.0.apk`、`projects/FNAF++/玩具熊的五夜后宫（高清加强版）_1.0.apk`、`projects/BREM/backup_original/`。动手前备份，完事复核原包 SHA256（NECR 前缀 `91F35185…`；活跃线原包 SHA256 见各 `work_*/BASELINE.txt` 或报告首表）。
- 中文路径坑：apktool / Il2CppDumper / 部分签名步骤用英文暂存路径中转。
- targetSdk 31：v1-only 签名装不上，必须 v1+v2；先 zipalign 再 apksigner；v2 不覆盖 EOCD 注释。
- 360 壳：换签必死解密期（`memset` 写穿，见改包报告 §5），别再试“换签保壳”路线；要改就走 L0–L3 或 `assemble_unshelled.py` 去壳拼图。
- BREM smali 经验：数值可能是硬编码（如 `dv/d*.orz` 的 n），改配置表无效时直接看源码层。
- 模拟器分工：开机、点进主界面、装 GG 跑 dump 由用户做；Claude 只做 adb 命令 + `prod/` 落盘 + G1 门 + 对照分析。先 `adb devices`，别假设在线。
- 密钥只做本地测试签名，不上传、不改口令；脚本口令一律走环境变量（`NECR_KEYSTORE_PASS`/`SUBR_KEYSTORE_PASS`/`FJD_KEYSTORE_PASS`/`WZRY_KEYSTORE_PASS`/`FNAF_KEYSTORE_PASS`），禁止写回真实口令。TXBM 的 `work_txbm/txbm.keystore*` 已 gitignore，不得入库。
- 公开仓库红线：2026-10-09 起 §6 放宽为"文本全收"——文档/脚本/反编译树/解包树均可入库，**判据是文本 + 单文件 ≤ 2 MB**；APK/DEX/SO/密钥/第三方发行树/仿真磁盘/PNG 素材仍不入库。提交前跑 `git status --short` + `git ls-files -o --exclude-standard`（须为空），并确认无明文口令（一律环境变量占位）。
- 产物归位：NECR 产物只写 `projects/NECR/work_necr/`（2026-12-01 清理后仅剩 md + `release_stable/` + `repack/`；`src`/`tools`/`build`/`prod`/`trial`/`logs`/`save`/`trans`/`toolchain` 已删，需要时重建），报告更新到子目录 md，不散落根目录。清理明细见 `docs/CLEANUP-20261201.md`。公开侧根目录有 `README.md` / `LICENSE` / `.gitignore` / `AGENTS.md` / `CLAUDE.md`；本机根目录另有工具链与模拟器目录，仅本机使用。

## 5. 接活默认流程

1. 读 `AGENTS.md` §4 任务路由，确认属于**活跃线**（DickCat / DZMM / TXBM）还是**完结线**（BREM / NECR / SUBR / GRANNY / WZRY / FNAF++），或工具链问题。
2. 活跃线：先读该项目 `work_*` 主报告（见 §1），产物只写该项目 `work_*`；DickCat 的 `mitm|crypto|replay_*`、TXBM 的 `keystore*`/`build/*.so` 不得入库。
3. BREM：读 `projects/BREM/说明.txt`，小步改 + 回装验证，禁止覆盖最终版 APK。
4. NECR：已完结封存，只做复现/验证（按 `00_准备状态_必读.md` → 改包报告 → `PATCHES.md` 顺序读，复用现有脚本，不开新改包）。
5. SUBR：已完结封存，只做复现/验证（读 `projects/SUBR/REPORT.md` + `esp_mod/STATUS.md`，复用 `esp_mod/` 构建链）。
6. GRANNY：只做复现/验证，改倍数走 `patch_v2.ps1 -Scale N`；MuMu 跑不了，测试走真机。
7. WZRY：只做复现/验证，基线包 `_unpacked/build/wzry-v45.apk` 禁止覆盖。
8. FNAF++：**已完结（2026-12-12 菜单 v9 收口）**，只做复现/验证；改包链 `work_fnaf/build_all.ps1`，禁止覆盖 `work_fnaf/build/fnaf_mod_v9_signed.apk`；本机无 JDK，编译走 ECJ（`D:\APK-Reverse\.tmp\ecj\ecj.jar`，丢了就重新下 3 MB）。
9. 汇报按 `AGENTS.md` §5 DoD：成品（文件名/大小/签名/对齐/验证机型/回滚路径）或分析产物（路径/校验结果/下一步），失败给日志路径与复现步骤；涉及公开仓库时另按 §6 检查清单复核。

## 6. 活跃线常用命令（本机实测）

```powershell
# FNAF++：中文路径下 aapt 会报 Illegal byte sequence，先拷到 ASCII 暂存路径
$env:JAVA_HOME = "D:\APK-Reverse\tools\jre\jdk-21.0.4+7-jre"
Copy-Item "D:\APK-Reverse\projects\FNAF++\玩具熊的五夜后宫（高清加强版）_1.0.apk" "D:\APK-Reverse\.tmp\fnaf.apk" -Force
& "D:\APK-Reverse\tools\build-tools-win\android-14\aapt.exe" dump badging "D:\APK-Reverse\.tmp\fnaf.apk"
& "D:\APK-Reverse\tools\build-tools-win\android-14\apksigner.bat" verify --print-certs "D:\APK-Reverse\.tmp\fnaf.apk"
Remove-Item "D:\APK-Reverse\.tmp\fnaf.apk" -Force   # 用完即删，310 MB

# DZMM：apktool 解包 + jadx 反编译（产物只写 work_dzmm/）
java -jar "D:\APK-Reverse\tools\_unified\jars\apktool.jar" d "D:\APK-Reverse\projects\DZMM\DZMM_1.1.5.apk" -o "D:\APK-Reverse\projects\DZMM\work_dzmm\apktool_out"

# TXBM：构建链与成品复核
Get-ChildItem "D:\APK-Reverse\projects\TXBM\work_txbm\build" | Select-Object Name,Length
& "D:\APK-Reverse\tools\platform-tools\adb.exe" -s 127.0.0.1:16384 install -r "D:\APK-Reverse\projects\TXBM\work_txbm\build\txbm_menu_signed.apk"

# DickCat：Flutter AOT 提取（unpack_libapp.py 已就位）
python "D:\APK-Reverse\projects\DickCat\work_dickcat\unpack_libapp.py"
```
