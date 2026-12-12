# 02 架构 — 目录真相与核心链路

## 目录真相（按磁盘实测写，不按设想写）

| 顶层 | 存什么 | 入库 | 给谁看 |
|---|---|---|---|
| `projects/DickCat/` | 原包 + 解包树（`DickCat_3.0.3/`）+ `work_dickcat/`（`jadx_out` 43 MB、`apktool_out` 234 MB、`unpacked_libapp` 13 MB、`mitm/`、`crypto/`、`artifacts/`）+ `角色卡创作/` | 否（全量本地） | 活跃开发 |
| `projects/DZMM/` | 原包 + 解包树（`DZMM_1.1.5/`）+ `work_dzmm/`（`apktool_out` 58 MB、`jadx_out` 34 MB、`web_js` 3 MB + 2 份 md） | 否（全量本地） | 活跃开发 |
| `projects/TXBM/` | 原包 + `天下布魔-修复2.0/` 解包树 + `r3-resources.tar`（10.7 GB）+ `work_txbm/`（`dump/`、`src/`、`build/`、`scripts/`、`tools/` + 6 份 md） | 否（`dump/`、`build/*.so`、`keystore*` 强制排除） | 活跃开发 |
| `projects/FNAF++/` | 原包 + zip 直解树（601 MB）+ `FNAF_初勘报告.md` | 报告可入，树不入 | 新接 |
| `projects/BREM/` | 原包 + 最终包 + `backup_original/` + `说明.txt` + `debug.jks` | 仅 `说明.txt` | 复现/验证 |
| `projects/GRANNY/` | 原包 + `work_granny/`（结项报告、`decompile/` 补丁脚本、`dump/` 类型表、`build/apk/` 成品） | 脚本与 md 可入，成品不入 | 复现/验证 |
| `projects/NECR/` | 原包 + `work_necr/`（4 份 md + `release_stable/` + `repack/`） | md 可入，`release_stable/`/`repack/` 不入 | 复现/验证 |
| `projects/SUBR/` | 3 份报告 + `esp_mod/`（`jni/hack.cpp`、`smali/ModBridge.smali`、构建与签名脚本）+ addr/py 清单 | 是（92 个文本文件） | 复现/验证 |
| `projects/WZRY/` | `_unpacked/`（解包树 + `patcher/` + `REPORT*.md` + `build/wzry-v45.apk`）+ `manifest.txt` | `_unpacked/` 默认忽略，`-f` 可强制 | 复现/验证 |
| `docs/` | 本文件集 01–06 + `CLEANUP-20261201.md` | 是 | 全体 |
| `tools/` | adb / build-tools / jadx / jre / `_unified/{scripts,jars}` / installers / MuMu | 仅 `_unified/scripts` 与 `connect-ceserver.ps1` | 全体 |

## 核心链路（每项目一条主链）

**DickCat（Flutter AOT）**
原包 → `unzip` → `lib/arm64-v8a/libapp.so`（12.6 MB Dart snapshot）→ `unpack_libapp.py` 抽 isolate snapshot / 字符串
→ `jadx_out` 看 Java 胶水 → MITM（hosts 劫持 `10.0.2.2 api.dickcat.xyz` + 自签 CA + iptables DNAT 443→8443 + `proxy.mjs`）
→ payload 用 `FBEncryptionService8` AES 解 → `replay_*.json` 重放验证。

**DZMM（WebView 壳）**
原包 → `apktool_out`（manifest/资源/smali）+ `jadx_out`（`defpackage.*` 混淆类）
→ 壳层：`NaApplication` 读 `signed_domain_manifest` → `m21` 静态域名池 → `vs0` 远端拉取 → `gv0` ECDSA 验签 → `rr` 持久化
→ `MainActivity` WebView + `NativeApp` JSBridge(9 方法) + 自动容灾（30 s 冷却 / 3 次熔断）+ `uk` Cookie 跨域迁移。
Web 面：`web_js/BGx_OQe-.js`(1.74 MB) + chunks → tRPC `/api/trpc`、`POST /api/chat`(SSE)、`credits.*` 双轨计费、`studio.importCharacter`。

**TXBM（IL2CPP + AppGuard）**
原包 → 静态判死（`libil2cpp.so` 58.8 MB 全零、metadata magic 非 `FAB11BAF`）
→ `adb root` 直读 `/proc/pid/mem` → 明文 arm64 ELF + 明文 metadata（v31, 12,365,016 B）
→ `derelocate.py` 反重定位 → 自研 `mkdump.py` 按「段长 ÷ 结构尺寸 = 条数」反推结构体尺寸，出全量符号
→ `src/jni` 写 `libTkfmMenu.so` → 重打包注入 → `zipalign` + `apksigner` → MuMu 实测。
★ 偏移坐标系：`types_fields.tsv` 是**对象相对**（含 16 B 对象头），写静态结构体要 **−16**。

**FNAF++（libGDX + 插件宿主）**
原包 → zip 直解 → `classes.dex`(libGDX) + `lib/`(5 so × 4 ABI) + `res/`(285 MB 资源) + `assets/modplugin/`
→ 插件宿主：`loader/*.apk` 引导 → `main/com.mod.plugin.main.apk`(v1.4.4) → 读 `mod.json`/`mod_config`（混淆字节流，待解）
→ manifest 已注入 `FakeProvider` / `ghprovider` / Play Core AssetPack 服务。

**BREM / GRANNY / NECR / SUBR / WZRY**
见各自报告；签名对齐链统一：`d8`（如需合 dex）→ `zipalign -f 4` → `apksigner --v1 --v2`。

## 产物归位（硬约束）

| 项目 | 只写这里 | 绝不覆盖 |
|---|---|---|
| DickCat | `projects/DickCat/work_dickcat/`、`projects/DickCat/角色卡创作/` | 原包 `DickCat_3.0.3.apk` |
| DZMM | `projects/DZMM/work_dzmm/` | 原包 `DZMM_1.1.5.apk` |
| TXBM | `projects/TXBM/work_txbm/` | 原包 `天下布魔-修复2.0.apk` |
| FNAF++ | `projects/FNAF++/`（报告）+ `.tmp/` 暂存 | 原包 `…_1.0.apk` |
| BREM | `projects/BREM/`（先备份写点位） | `别惹恶魔_无冷却无消耗_安卓16_最终版.apk` |
| GRANNY | `work_granny/` | `build/apk/granny_scale_v3_20x.apk` |
| NECR | `work_necr/` | 原包 `Necromancer.apk` |
| SUBR | `esp_mod/` | — |
| WZRY | `_unpacked/` | `_unpacked/build/wzry-v45.apk` |

## 命名对照（历史名 → 现名）

| 旧 | 现 | 说明 |
|---|---|---|
| `DWRG/`、`DWRG(Test)/` | —（已删） | 第五人格项目移除 |
| `XCPD/`（香肠派对） | —（从未入库） | 旧断点内容作废 |
| `D:\安卓逆向\` | `D:\APK-Reverse\` | 根目录迁移，脚本内硬编码已改 |

命名规范见 `04-dev.md`：新目录/文件小写 kebab-case；项目目录名（`BREM`/`NECR`/`SUBR`/`WZRY`/`GRANNY`/`DickCat`/`DZMM`/`TXBM`/`FNAF++`）为已发布名，保持不动；工作区统一 `work_*` 下划线。
