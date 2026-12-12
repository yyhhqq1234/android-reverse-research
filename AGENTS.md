# AGENTS.md — 安卓逆向项目集

> 工作区根目录：`D:\APK-Reverse`（Windows，含中文路径）
> 面向在此目录下协作的所有 Agent：进场先读本文件，再读 `CLAUDE.md` 与各子项目说明。
> 公开仓库：<https://github.com/yyhhqq1234/android-reverse-research>（PUBLIC，MIT；收"文本产物"——文档/脚本/反编译与解包树，**判据：文本 + 单文件 ≤ 2 MB**；APK/密钥/二进制/安装包一律不进仓库，详见 §6 与 `README.md`）。

## 1. 项目集一览

| 项目 / 目录 | 说明 | 状态 |
|---|---|---|
| `projects/DickCat/`（DickCat 3.0.3） | `com.DickCat.chat`：Flutter 3.x AOT（`libapp.so`）+ 腾讯云 IM，payload 走 `FBEncryptionService8` AES，无 SSL Pinning；产出在 `work_dickcat/`（`REPORT.md` / `api_routes.md` / CDK / GIFT / MITM 报告）+ `角色卡创作/` | 🔧 **活跃开发线**（本地，未入库） |
| `projects/DZMM/`（DZMM 1.1.5） | `com.dzmm.app`：Kotlin/Java + WebView 混合壳，无自研 so；核心是 ECDSA 域名清单 + 44 域名池 + 多节点选路 + Cookie 跨域迁移；另有 Web 前端（React/tRPC/SSE）积分扣费与角色卡 V3 体系分析。报告在 `work_dzmm/` | 🔧 **活跃开发线**（本地，未入库） |
| `projects/TXBM/`（天下布魔 初始养成版 1.5 修复2.0） | `com.pinkcore.tkfm.erolabt.offline.growth`：Unity 2022.3.62f2 IL2CPP + 爱加密 AppGuard（`libil2cpp.so`/`global-metadata.dat` 加密）。**加密面已破**（明文 so + 明文 metadata + 自研 dumper 出 13976 类/65260 字段/103882 方法）；**内置菜单 v1 已进包实测生效**（银币/魔晶石/体力/母性点）。成品 `work_txbm/build/txbm_menu_signed.apk`（380,629,959 B，v1+v2+v3），先读 `work_txbm/TXBM_收口报告.md` | 🔧 **活跃**（本地，未入库；菜单 UI 与作弊检测压制待续） |
| `projects/FNAF++/`（玩具熊的五夜后宫 高清加强版 1.0） | `com.lostpawplay.fnafplusfanmade`：**Clickteam Fusion 2.5 Android 运行时**（Java 解释器 + libGDX 渲染 + `res/raw/application.ccn` 272 MB 游戏数据）；签名 `CN=by_wxw`（二改包）；`assets/modplugin/` 是死重（壳已被替换）。**内置修改菜单 v22 已收口**（电量锁定/时间+1h/直达6AM/免袭击/敌人位置雷达(同点分组)/自定义夜 AI 直写/小屏适配），成品 `work_fnaf/build/fnaf_mod_v22_signed.apk`（309,869,533 B，v1+v2+v3），先读 `work_fnaf/FNAF_内置菜单_报告.md` | ✅ **已完结**（2026-12-12 菜单 v22 收口） |
| `projects/BREM/`（别惹恶魔） | 纯 smali 改包：恶魔部署真 0ms + 法术 1ms 无怒气 + 闪退判空修复 | ✅ **已完结**，最终包可用 |
| `projects/NECR/`（Necromancer 死灵法师） | Unity IL2CPP + 360 DynCryptor 企业版壳 | ✅ **已完结封存**，`release_stable` v19 在用，只做复现/验证 |
| `projects/SUBR/`（自研 IL2CPP 靶标） | Unity IL2CPP：jadx/apktool 反编译树 + native 模块改包链 | ✅ **已完结封存**，静态审计 + 改包链闭环，只做复现/验证 |
| `projects/GRANNY/`（奶奶 共存版 1.7.0） | `com.dvloper.granny.clone`：Unity 2018.2 **Mono** 包；dnlib 直改 `Assembly-CSharp.dll` IL——**OutWitt mod 菜单放大 2.0x** + 跳过 token 页；成品 `work_granny/build/apk/granny_scale_v3_20x.apk`（v1+v2+v3） | ✅ **已完结**，K80 Pro/Android16 实测；只做复现/验证 |
| `projects/WZRY/`（王者荣耀离线测试版） | Unity Mono + `libGameCore.so`：战斗数值 / 技能表改造 | ✅ **已完结**（2026-12-02 收口）；可用包 = `_unpacked/build/wzry-v45.apk`（原包 `wzry.apk` 已于 2026-12-01 删除），只做复现/验证 |
| `docs/` | 全检重建文档（01–06，≤6 个） | 事实底稿，只信代码与实测 |
| `tools/installers/` | 本机散装安装器归档（MuMu/GG/launcher） | 仅本机，不进仓库 |
| `tools/platform-tools/` | 官方 Android SDK Platform-Tools（adb/fastboot/sqlite3 等） | 基础设施，只用不用改 |
| `tools/build-tools-win/android-14/` | aapt/aapt2、d8、apksigner、zipalign | 基础设施，只用不用改 |
| `tools/jadx/` | dex 反编译（`bin/` + `lib/`） | 基础设施 |
| `tools/jre/jdk-21.0.4+7-jre/` | jadx / apktool 等的 Java 运行环境 | 基础设施 |
| `tools/MuMu Player 12/`（安卓测试机，已安装在岗） | MuMu 模拟器本体（含 `vms/`/`configs/`） | 需用户手动开机，Agent 只做 adb 接管 |
| `tools/installers/` 内 `GameGuardian-101.2.apk` / `MuMu4.0旧版本.exe` | GG 修改器 / 模拟器旧版归档 | 仅本机，不要改名删除 |
| `ADB_INSTALL_REPORT.txt` | platform-tools 安装来源与校验记录 | 只读档案 |
| `.agent-teams/` | Agent Teams 工作区（含 `necr-dump-plan`） | 按团队协议使用 |

## 2. 子项目速览

### 2.1 BREM（别惹恶魔）— 已完结，不要 regression

- 原版：`projects/BREM/别惹恶魔.apk`（21442058 B）
- 最终版：`projects/BREM/别惹恶魔_无冷却无消耗_安卓16_最终版.apk`（21433707 B，v1+v2+v3 签名，已 zipalign，配套 `.idsig`）
- 已改解包目录：~~`projects/BREM/别惹恶魔/`~~（2026-12-01 清理时删除，需要时从 `别惹恶魔.apk` 重解包；见 `docs/CLEANUP-20261201.md`）
- 原始备份：`projects/BREM/backup_original/`（`*.magic` / `*.it` 资源备份）
- 本地测试签名 key：`projects/BREM/debug.jks`（仅本机，公开仓库不收录，见 §6）
- 改动要点（详见 `projects/BREM/说明.txt`）：
  - 恶魔部署：`smali a/c.smali` 中 `B=1 e=1`，真 0ms（`dv/d*.orz` 的 n 值是硬编码，改 shop/des 无效，必须改源码层）
  - 法术：`ma/*` 改 `1/0/1`，1ms 无怒气
  - 闪退：`e.java` 加判空
- Agent 守则：BREM 只允许复现/验证类任务，任何新改动必须先备份、写明 smali 点位，禁止直接覆盖最终版 APK。

### 2.2 NECR（Necromancer）— 已完结封存，只做复现/验证

- 原包：`projects/NECR/Necromancer.apk`（只读！SHA256 前缀 `91F35185…`，改前先复核，详见 `projects/NECR/work_necr/` 下报告）
- 旧解包：~~`projects/NECR/Necromancer/`~~（2026-12-01 清理时删除）
- 工作区：`projects/NECR/work_necr/`，所有产出只写这里（2026-12-01 已清空可重造中间物，现存 5 份 md + `release_stable/` + `repack/`；见 `docs/CLEANUP-20261201.md`）：
  - `00_准备状态_必读.md` — 工具链与待办（先读）
  - `NECR_IL2CPP改包报告.md` — dump.cs 导读 + L0–L3 可改点 + E1–E20 补丁战报（必读）
  - `release_stable/PATCHES_v1.md` — 去壳 v1 补丁清单 P1–P4（必读，仅本机；`release_stable/` 不进公开仓库）
  - ~~`tools/`~~ / ~~`src/`~~ / ~~`build/`~~ / ~~`prod/`~~ / ~~`trial/`~~ / ~~`logs/`~~ / ~~`save/`~~ / ~~`trans/`~~ / ~~`toolchain/`~~ — 均已清理；需要时按改包报告重新解包/重建（本机 `tools/` 已含 apktool/jadx/JRE，工具副本不必再存）
- 关键结论（不要重复踩坑）：
  - 纯离线单机 Unity 游戏，Java 层是薄胶水，真逻辑在 `libil2cpp.so` + `global-metadata.dat`（`dump.cs` 约 30 万行 / 5896 类，游戏自有 160 类）
  - 360 企业版 DynCryptor 用运行期签名派生密钥：换签后解密期 `memset(dest,0,2.5亿)` 写穿崩溃（E1–E20 全灭记录见改包报告 §5），静态找不到密钥孔
  - 可走路线只剩四条：L0 GG 动态改内存 / L1 存档 XML 直改 / L2 资源表改数值 / L3 SO 补丁；重打包走“去壳拼图”（`tools/assemble_unshelled.py`）
  - `release_stable` 已验证：P1 金币强制 9999、P2 钻石 ×1024、P3 IAP 全 PIC 绕过、P4 文本等长替换；签名 `repack/necr.keystore`（本地密钥，未随仓库发布）
- 版本钉死（勿动）：frida-server 17.18.0 == PC frida 17.18.0（本机 pip 是 frida-tools 14.10.4 + frida-py 17.18.0，CLI 用 `python -m frida`）、Il2CppDumper 6.7.46、apktool 3.0.3、AssetStudioMod v0.19.0、BlackDex v3.2、Unity 2021.3.18f1（changeset `3129e69bc0c7`，备用 dex 合成参照）

### 2.3 SUBR（自研 IL2CPP 靶标）— ✅ 已完结封存，只做复现/验证

- 性质：操作者自建靶标 `com.pro.game.FreeSurvivalUnknownBattle`，非第三方商业包。
- 产物：~~`projects/SUBR/jadx_out/`~~、~~`projects/SUBR/apktool_out/`~~、~~`projects/SUBR/il2cpp_dump/`~~、~~`projects/SUBR/tools/`~~、~~`projects/SUBR/SUBR*.apk`~~（2026-12-01 清理时删除，需要时从原始靶标重建）；**保留** `projects/SUBR/esp_mod/`（`jni/hack.cpp`、`libs/libSUBRESP.so`、`smali/ModBridge.smali`、patch_*.py、构建+签名脚本）、`REPORT.md`、`STATIC_AUDIT_20261003.md`、`AUDIT_BOX_SKEL_AIM.md` 与根 `.py`/addr 清单，见 `docs/CLEANUP-20261201.md`。
- 结论：静态审计完成，改包链（native → zip surgery → zipalign → apksigner → 装机）闭环，项目封存。
- 守则：只做复现/验证；改包链复用 `esp_mod/`，不新开改包线。

### 2.4 已完成项目一览（封存，勿 regression）

| 项目 | 完结时点 | 状态口径 |
|---|---|---|
| BREM | 最终版包可用 | 只做复现/验证，禁止覆盖最终版 APK |
| NECR | `release_stable` v19 | 只做复现/验证，不开新改包 |
| SUBR | 改包链闭环 | 只做复现/验证，复用 `esp_mod/` |
| GRANNY | OutWitt 菜单放大 2.0x（dnlib 改 Mono dll + 跳 token） | 只做复现/验证，禁止覆盖成品 APK |
| WZRY | `wzry-v45.apk` 可用（2026-12-02 收口） | 只做复现/验证，禁止覆盖 v45 基线包 |
| FNAF++ | 内置菜单 v22 收口（2026-12-12）：电量锁定 / 时间+1h / 直达 6AM / 免袭击 / 敌人位置雷达（同点分组）/ 自定义夜 AI 直写 / 小屏适配；成品 `work_fnaf/build/fnaf_mod_v22_signed.apk`（309,869,533 B，v1+v2+v3） | 只做复现/验证，禁止覆盖 v22 成品；改包链 `work_fnaf/build_all.ps1` |

> `projects/DWRG/`（第五人格）已于清理中移除，仅 `docs/CLEANUP-20261201.md` 留档，不再作为项目引用。

### 2.5 活跃开发线（本地未入库，禁止当完结项目清理）

| 项目 | 卡点 / 当前进度 | 先读 |
|---|---|---|
| `projects/DickCat/` | Flutter AOT 静态 + MITM 全链打通（CDK / GIFT / 积分来源均已还原）；另有 `角色卡创作/` 文档线（V2.14 指南 + 2 张成品卡） | `work_dickcat/REPORT.md` |
| `projects/DZMM/` | 壳层（ECDSA 域名清单 + 节点选路 + Cookie 迁移）+ Web 前端（tRPC/SSE 扣费、角色卡 V3、酒馆兼容矩阵）双报告已完成 | `work_dzmm/DZMM_REVERSE_REPORT.md` |
| `projects/TXBM/` | 加固已破、自研 dumper 已出全量符号、菜单 v1 已实测生效；待续菜单 UI 与作弊检测压制 | `work_txbm/TXBM_收口报告.md` |

## 3. 基础设施用法

- ADB：`D:\APK-Reverse\tools\platform-tools\adb.exe`（v1.0.41 / 37.0.1），`ADB_INSTALL_REPORT.txt` 有来源与 SHA256。不要换第三方 adb。测试机固定 `adb connect 127.0.0.1:16384`，提权走 `adb root`（`su -c` 非交互静默失败）。
- 构建签名标准链：`d8`（如需合 dex）→ `zipalign` → `apksigner`（全部在 `tools/build-tools-win/android-14/`）。targetSdk 31 的包 v1-only 不可安装，必须带 v2；v2 不覆盖 EOCD 注释（64KB 自由空间可用）。
- 反编译：jadx 看 Java 逻辑；Il2CppDumper 看 `dump.cs`（原 NECR trial 产物 `trial/out_vanilla/` 已于 2026-12-01 清理，需要时重新 dump）。
- Java：优先用自带 `tools/jre/` 或 `projects/NECR/work_necr/toolchain/jdk-17.0.11+9`（NECR 构建链绑定的版本），不要乱升级。
- CE 接法A（全局脚本，不归属任何项目）：`tools/connect-ceserver.ps1`（ceserver 推入测试机 + 拉起 + 验活 `127.0.0.1:52734`，二进制 `tools/installers/ceserver75/ceserver_x86_64`）。

## 4. Agent 工作协议

1. **只读红线**：原包（`projects/BREM/别惹恶魔.apk`、`projects/NECR/Necromancer.apk`、`projects/GRANNY/奶奶（共存版）_1.7.0.apk`、`projects/DickCat/DickCat_3.0.3.apk`、`projects/DZMM/DZMM_1.1.5.apk`、`projects/TXBM/天下布魔-修复2.0.apk`、`projects/FNAF++/玩具熊的五夜后宫（高清加强版）_1.0.apk`）、`backup_original/`、`tools/platform-tools/`、`tools/build-tools-win/`、`tools/jadx/`、`tools/jre/`、`tools/MuMu Player 12/` 一律只读。改前 pull/复制备份，改后复核原包 SHA256（活跃线原包 SHA256 见各项目 `work_*/BASELINE.txt` 或报告首表）。
2. **中文路径坑**：apktool / Il2CppDumper / 部分签名工具在中文路径下会失败，操作 NECR 时用英文暂存路径中转，成品再拷回。
3. **模拟器分工**：雷电/MuMu 的开机、手动点进主界面、装 GG 并跑 dump 脚本由用户做；Agent 负责 adb 命令、pull 回 `work_necr/prod/`、跑 G1 门与对照分析。不要假设模拟器已开机，先 `adb devices` 确认。
4. **任务路由**：
   - BREM 相关 → 复现/验证优先，读 `projects/BREM/说明.txt`，小步 smali 修改 + 回装验证。
   - NECR 相关 → 已完结封存，只做复现/验证（读 `00_准备状态_必读.md` + 改包报告 + `PATCHES.md`，复用现有脚本，不开新改包）。
   - SUBR 相关 → 已完结封存，只做复现/验证（读 `projects/SUBR/REPORT.md` + `STATIC_AUDIT_20261003.md` + `esp_mod/STATUS.md`，复用 `esp_mod/` 构建链，不开新改包）。
   - WZRY 相关 → **已完结（2026-12-02 收口），只做复现/验证**：读 `projects/WZRY/_unpacked/INDEX.md` + `REPORT*.md`；**基线包 = `_unpacked/build/wzry-v45.apk`**（v1+v2+v3 签名、zipalign 4 已验，原包已删），禁止覆盖；如需复刻改 `patcher/Program.cs` 后走 `build-mod.bat` 链从 v45 解包回装。
   - GRANNY 相关 → **已完结，只做复现/验证**：读 `work_granny/00_结项报告.md`（技术细节 + 复工指南）；改倍数用 `work_granny/decompile/patch_v2.ps1 -Scale N` → `rebuild_apk.py` → `zipalign` → `apksigner`；禁止覆盖 `work_granny/build/apk/granny_scale_v3_20x.apk`。**MuMu 跑不了这个包**（32 位 ARM 转译死循环，原版同样崩），原因见 `work_granny/GRANNY_实测记录.md`，测试走真机。
   - FNAF++ 相关 → **已完结（2026-12-12 菜单 v22 收口），只做复现/验证**：读 `work_fnaf/FNAF_内置菜单_报告.md`（引擎=Fusion 2.5 Android 运行时，反射链与计数器语义全在里面）；改包链 `work_fnaf/build_all.ps1`（ECJ→d8→zip 手术→zipalign→apksigner），禁止覆盖 `work_fnaf/build/fnaf_mod_v22_signed.apk`；本包已是第三方重签二改包，不得拿「原包 SHA256」当基线校验，改动另起签名线（`CN=fj_local_test`）。
   - **活跃开发线（3 条）→ 未纳版本控制，禁止当完结项目清理，产物只写各自 `work_*`**：
     - DickCat 先读 `work_dickcat/REPORT.md`（后续 `api_routes.md` / `CDK_ANALYSIS.md` / `GIFT_DYNAMIC_REPORT.md` / `AI_AND_ROLECARD_ANALYSIS.md`）；`work_dickcat/mitm/`、`crypto/`、`replay_*.json` 含 token/密钥，已被 `.gitignore` 排除，不得入库或外传。
     - DZMM 先读 `work_dzmm/DZMM_REVERSE_REPORT.md` → `DZMM_WEB_AI_CARD_REPORT.md`；产物只写 `work_dzmm/`，`web_js/` 为前端 bundle 文本可入库、不得外传业务抓包。
     - TXBM 先读 `work_txbm/TXBM_收口报告.md` → `TXBM_分析报告.md` → `TXBM_修改菜单方案.md`；`work_txbm/dump/`、`build/*.so`、`txbm.keystore*` 一律不入库。
   - 工具链/环境问题 → 查 `ADB_INSTALL_REPORT.txt` 与版本钉死清单，不要擅自升级。
5. **输出规范**：改包任务必须给出——改了哪个文件偏移/ smali 点位、原字节→补丁字节、签名方式（v1+v2）、zipalign 与否、安装验证结果；失败任务必须给出 tombstone/日志路径与复现步骤。
6. **密钥与敏感信息**：本地测试签名用的 keystore / jks 与口令仅保存在本机，不上传、不改口令、不提交到外部仓库（公开仓库已通过 `.gitignore` 排除）。`assemble_unshelled.py` / `build_menu.py` 的签名口令走环境变量 `NECR_KEYSTORE_PASS`（默认 `CHANGE_ME` 占位），禁止把真实口令写回脚本或文档。
7. **团队协作**：经 AgentTeams 协作时，NECR dump/分析类任务沿用 `.agent-teams/necr-dump-plan` 的分工，不另起互斥计划。

## 5. DoD（完成定义）

- 新/改 APK：给出文件名 + 大小 + 签名方案 + 对齐状态 + 安装验证（机型/Android 版本）+ 回滚方式（备份路径）。
- 分析任务：给出产物路径（`work_necr/prod/` 或 `trial/` 下）+ 校验结果（G1 门 / SHA256 / dump 行数等）+ 下一步建议。
- 所有任务：原包 SHA256 未变，备份可回滚，报告写入对应子目录 md 而不是散落根目录。
- 涉及公开仓库的任务：`git status` 干净且符合 §6 边界，`git grep` 无口令/token 残留，已说明本地产物回滚路径。

## 6. 公开仓库边界（必守）

- 地址与许可：<https://github.com/yyhhqq1234/android-reverse-research>，PUBLIC，分支 `main`；自研文档/脚本按 MIT 发布，第三方工具与目标应用内容不授权、也不随仓库发布。
- 只收（**2026-10-09 起放宽为"文本全收"**）：根文档（`README.md`/`LICENSE`/`.gitignore`/`AGENTS.md`/`CLAUDE.md`/`ADB_INSTALL_REPORT.txt`/`TASKPOINT.md`）、`docs/`、`projects/**` 与 `tools/_unified/scripts/` 下的**文本产物**（`.md/.txt/.java/.smali/.py/.ps1/.bat/.js/.json/.xml/.h/.cpp/.cs/.log/.properties` 等），以及 `tools/connect-ceserver.ps1`。即：反编译树、解包树、审计报告、自研脚本均可入库，**判据是"文本 + 单文件 ≤ 2 MB"**。
- 不收：`*.apk/*.aab/*.so/*.dex/*.jks/*.keystore/*.idsig/*.exe/*.dll/*.jar/*.xz/*.zip/*.dat/*.bin`、`*.pcap/*.wpk/*.npk/*.fsb/*.unity3d/*.resource/*.vdi/*.a/*.o/*.lib/*.class`、`*.png` 等素材与仿真磁盘；第三方发行树 `tools/{platform-tools,build-tools-win,jadx,jre,MuMu Player 12,installers,_unified/bin,_unified/jars}`、`projects/SUBR/tools/ndk`、`projects/NECR/work_necr/toolchain`；本地运行态 `.agent-teams/`、`storages/`、`configs/reverse-hybrid/`、`.dsh-kitty/`；以及任何 > 2 MB 的文本 dump（如 `il2cpp_dump/` 内大文件）。
- 发布前必查：① `git status --short` 干净、`git ls-files -o --exclude-standard` 为空（本地无"该进没进"的文件）；② `git grep --text -nE "pass:android|pass:fjdirect|-storepass [A-Za-z]|BEGIN [A-Z ]*PRIVATE KEY|AKID[0-9A-Za-z]{12,}"` 无命中（口令一律走环境变量：`NECR_KEYSTORE_PASS`/`SUBR_KEYSTORE_PASS`/`FJD_KEYSTORE_PASS`/`WZRY_KEYSTORE_PASS`/`FNAF_KEYSTORE_PASS`）；③ `git ls-tree -r -l HEAD` 无二进制/密钥、无单文件 > 2 MB；④ `gh repo view` 确认 `visibility: PUBLIC`。注意 GitHub 侧有 **Push Protection**：命中真实凭据会直接拒推，需先脱敏再推。
- 根目录说明：公开侧根目录有 `README.md` / `LICENSE` / `.gitignore` / `AGENTS.md` / `CLAUDE.md`；本机根目录另有工具链与模拟器目录，仅本机使用。







