# 安卓逆向项目集

Android 逆向分析与改包研究的工作区。当前 **9 个项目**：5 个已完结封存、4 条活跃开发线，共用一套工具链。
仓库（PUBLIC，MIT）收录**文本产物**——研究文档、自研脚本、反编译/解包树，判据是「文本 + 单文件 ≤ 2 MB」；APK / 密钥 / 二进制不入库。

- 公开仓库：<https://github.com/yyhhqq1234/android-reverse-research>（`main`）
- 当前入库：**438 个文件 / 37 篇 markdown**（全文本；活跃项目的 `work_*` 工作区在本机未入库，见 [仓库边界](#仓库边界)）

---

## 项目矩阵

| 项目 | 目标包 | 技术面 | 状态 |
|---|---|---|---|
| **DickCat** | `com.DickCat.chat` 3.0.3 | Flutter 3.x AOT（`libapp.so`）+ 腾讯云 IM | 🔧 **活跃** |
| **DZMM** | `com.dzmm.app` 1.1.5 | Kotlin/Java + WebView 混合壳 + ECDSA 域名清单 | 🔧 **活跃** |
| **TXBM** | `com.pinkcore.tkfm.erolabt.offline.growth` 修复2.0 | Unity IL2CPP + 爱加密 AppGuard | 🔧 **活跃**（已收口，菜单迭代中） |
| **FNAF++** | `com.lostpawplay.fnafplusfanmade` 1.0 | Java + libGDX（资源重包）+ 内嵌 mod 插件框架 | 🆕 **新接**（初勘完成） |
| **BREM** | 别惹恶魔 | 纯 smali 改包 | ✅ **已完结** |
| **GRANNY** | `com.dvloper.granny.clone` 1.7.0 | Unity 2018.2 **Mono** + dnlib 改 IL | ✅ **已完结** |
| **NECR** | Necromancer | Unity IL2CPP + 360 DynCryptor 企业壳 | ✅ **已完结封存** |
| **SUBR** | `com.pro.game.FreeSurvivalUnknownBattle` | 自研 IL2CPP 靶标 + JNI 改包链 | ✅ **已完结封存** |
| **WZRY** | 王者荣耀 离线测试版 | Unity Mono + `libGameCore.so` | ✅ **已完结**（v45 基线） |

> 原 `projects/DWRG/`（第五人格）已于清理中移除，仅 `docs/CLEANUP-20261201.md` 留档。

---

## 目录结构

```
.
├── README.md / LICENSE / .gitignore / AGENTS.md / CLAUDE.md / TASKPOINT.md
├── ADB_INSTALL_REPORT.txt          # platform-tools 安装来源与 SHA256
├── docs/                           # 事实底稿 01–06 + 清理留档
├── projects/
│   ├── DickCat/                    # 活跃：3.0.3 原包 + 解包/反编译树 + work_dickcat + 角色卡创作
│   ├── DZMM/                       # 活跃：1.1.5 原包 + work_dzmm（apktool/jadx/web_js + 2 份报告）
│   ├── TXBM/                       # 活跃：修复2.0 原包 + work_txbm（dump/build/src + 6 份报告）
│   ├── FNAF++/                     # 新接：1.0 原包 + 解包树 + FNAF_初勘报告.md
│   ├── BREM/                       # 完结：原包 + 最终包 + 说明.txt
│   ├── GRANNY/                     # 完结：原包 + work_granny（结项报告 + dnlib 补丁脚本 + 成品）
│   ├── NECR/                       # 完结：原包 + work_necr（4 份报告 + release_stable）
│   ├── SUBR/                       # 完结：3 份报告 + esp_mod/ 改包链
│   └── WZRY/                       # 完结：_unpacked（解包树 + patcher + REPORT 链）
└── tools/
    ├── connect-ceserver.ps1        # CE ceserver 一键接法
    ├── platform-tools/             # 官方 adb（只用不改）
    ├── build-tools-win/android-14/ # aapt2 / d8 / zipalign / apksigner
    ├── jadx/ · jre/                # 反编译器 + JDK
    └── _unified/scripts/           # 跨项目自研脚本
```

---

## 活跃项目

四个活跃项目的 `work_*` 工作区**只在本机**（未纳入版本控制，体积与敏感度都不适合入库）。
> 下表中的文件链接**仅在本机工作区有效**；公开仓库里这些路径不存在，属预期（活跃线尚未入库）。

### DickCat — `com.DickCat.chat` 3.0.3 🔧

120,862,334 B。**FurryBar（`com.furrybar` 命名空间）的换皮重发布包**：Flutter 3.x AOT 单活动壳，
业务 100% 在 `lib/arm64-v8a/libapp.so`（12.6 MB Dart AOT snapshot），Java 层是 11 行空 `MainActivity`。
payload 走 `FBEncryptionService8` AES，**无 SSL Pinning、无 root/模拟器/Frida 检测**，MITM 无阻碍。

- 入口：[`REPORT.md`](projects/DickCat/work_dickcat/REPORT.md)（静态总报告）· [`UNPACK_REPORT.md`](projects/DickCat/work_dickcat/UNPACK_REPORT.md)
- 协议/业务：[`api_routes.md`](projects/DickCat/work_dickcat/api_routes.md) · [`AI_AND_ROLECARD_ANALYSIS.md`](projects/DickCat/work_dickcat/AI_AND_ROLECARD_ANALYSIS.md)
- 卡密与礼包：[`CDK_ANALYSIS.md`](projects/DickCat/work_dickcat/CDK_ANALYSIS.md) · [`CDK_DYNAMIC_REPORT.md`](projects/DickCat/work_dickcat/CDK_DYNAMIC_REPORT.md) · [`GIFT_DYNAMIC_REPORT.md`](projects/DickCat/work_dickcat/GIFT_DYNAMIC_REPORT.md) · [`PAYLOAD_GIFT_RUN.md`](projects/DickCat/work_dickcat/PAYLOAD_GIFT_RUN.md) · [`CREDIT_SOURCES.md`](projects/DickCat/work_dickcat/CREDIT_SOURCES.md)
- 抓包与环境恢复：[`MITM_ROUND.md`](projects/DickCat/work_dickcat/MITM_ROUND.md) · [`RECOVERY_2026-10-29.md`](projects/DickCat/work_dickcat/RECOVERY_2026-10-29.md)
- 角色卡创作线：[`ROLECARD_CREATION_GUIDE.md`](projects/DickCat/角色卡创作/ROLECARD_CREATION_GUIDE.md)（V2.14）+ 两张成品卡（`天启墨家` / `御兽之巅`）
- ⚠️ `work_dickcat/mitm|`、`crypto/`、`replay_*.json` 含 token/密钥，已 gitignore，**禁止入库或外传**。

### DZMM — `com.dzmm.app` 1.1.5 🔧

10,631,951 B，SHA-256 `42AF94C5…BF609`，仅 v2 签名（`O=Naai`）。
**纯原生 Kotlin/Java + Android System WebView 混合壳**，无自研 `.so`（仅 Sentry 崩溃库）。
核心看点不是壳，而是**抗封锁设计**：ECDSA P-256 签名的域名清单 + 44 域名池 + 多节点测速选路 + Cookie 跨域迁移。

- 壳层报告：[`DZMM_REVERSE_REPORT.md`](projects/DZMM/work_dzmm/DZMM_REVERSE_REPORT.md)（Manifest / 组件 / JSBridge / 域名体系 / 自更新 / SP 全表）
- Web 前端报告：[`DZMM_WEB_AI_CARD_REPORT.md`](projects/DZMM/work_dzmm/DZMM_WEB_AI_CARD_REPORT.md)（积分扣费双轨制 / SSE 协议 / 角色卡 V3 体系 / 酒馆兼容矩阵）
- 产物：`work_dzmm/{apktool_out, jadx_out, web_js}`（`web_js/` 含 1.74 MB 主入口 bundle 与业务分片）

### TXBM — 天下布魔 初始养成版 1.5 修复2.0 🔧

380,630,070 B，SHA-256 `5A3E2B12…A3412`（`work_txbm/BASELINE.txt`）。
Unity 2022.3.62f2 IL2CPP + 爱加密 AppGuard：原包 `libil2cpp.so` 91 MB 有 64% 填 0、`global-metadata.dat` 熵 8.0。

**加密面已破**：运行期 root 直读 `/proc/pid/mem` 拿到明文 so + 明文 metadata（version 31），
自研 `mkdump.py` 出 **13,976 类 / 65,260 字段带偏移 / 103,882 方法带地址**；
内置菜单 v1 已进包并在 MuMu 实测生效（银币 / 魔晶石 / 体力 / 母性点四项）。

- 必读：[`TXBM_收口报告.md`](projects/TXBM/work_txbm/TXBM_收口报告.md)（路线演进 + 关键坐标 + 偏移坐标系坑）
- 结构面：[`TXBM_分析报告.md`](projects/TXBM/work_txbm/TXBM_分析报告.md) · [`TXBM_逆向详细计划.md`](projects/TXBM/work_txbm/TXBM_逆向详细计划.md)
- 菜单面：[`TXBM_修改菜单方案.md`](projects/TXBM/work_txbm/TXBM_修改菜单方案.md) · [`菜单功能说明.md`](projects/TXBM/work_txbm/菜单功能说明.md)
- 成品：`work_txbm/build/txbm_menu_signed.apk`（380,629,959 B，v1+v2+v3）
- 待续：菜单 UI 扩展、作弊检测压制；`frida` 对本包不可用（Houdini 下 arm64 server 段错误），只能走「重打包 + 自带 arm64 .so」。

### FNAF++ — 玩具熊的五夜后宫 高清加强版 1.0 🆕

310,287,323 B，`com.lostpawplay.fnafplusfanmade`，minSdk 19 / targetSdk 31，4 ABI 齐全。
Java + **libGDX**（`libgdx.so` + `libES1/2/3Renderer.so` + `libRuntimeNative.so`），无 Unity/IL2CPP；
285 MB 资源全在 `res/`。签名 `CN=by_wxw` —— **本身就是第三方重签的二改包**。

最大发现：`assets/modplugin/` 带一套别人的插件宿主 —— `loader`(138 KB) + `main`(`com.mod.plugin.main` v1.4.4, 4.9 MB) +
`mod.json`(34 B) + `mod_config`(1,301 B)，后两者为混淆字节流（单字节 XOR / 词表重复钥 / 单字节加减全试过，未破）。

- 必读：[`FNAF_初勘报告.md`](projects/FNAF++/FNAF_初勘报告.md)（指纹 / 体积构成 / 插件框架 / 加密面试探 / 三条路 / 雷区）
- 下一步：反编译 loader dex 定位 `mod_config` 解密例程 → 剥掉插件框架做干净基线。

---

## 完结项目（封存，只做复现/验证）

| 项目 | 成果 | 入口 |
|---|---|---|
| **BREM** 别惹恶魔 | 恶魔部署真 0 ms + 法术 1 ms 无怒气 + 闪退判空；成品 `别惹恶魔_无冷却无消耗_安卓16_最终版.apk`（21,433,707 B，v1+v2+v3） | [`说明.txt`](projects/BREM/说明.txt) |
| **GRANNY** 奶奶共存版 1.7.0 | dnlib 直改 `Assembly-CSharp.dll` IL：OutWitt 菜单放大 2.0x + 跳过 token 页；成品 `granny_scale_v3_20x.apk`（127,045,029 B），K80 Pro/Android16 实测 | [`00_结项报告.md`](projects/GRANNY/work_granny/00_结项报告.md) · [`GRANNY_实测记录.md`](projects/GRANNY/work_granny/GRANNY_实测记录.md) |
| **NECR** Necromancer | 去壳拼图 + P1–P4 补丁（金币 9999 / 钻石 ×1024 / IAP 绕过 / 文本等长替换），`release_stable` v19 在用 | [`00_准备状态_必读.md`](projects/NECR/work_necr/00_准备状态_必读.md) · [`NECR_IL2CPP改包报告.md`](projects/NECR/work_necr/NECR_IL2CPP改包报告.md) |
| **SUBR** 自研 IL2CPP 靶标 | 静态审计 + JNI 改包链闭环（native → zip surgery → zipalign → apksigner → 装机） | [`REPORT.md`](projects/SUBR/REPORT.md) · [`STATIC_AUDIT_20261003.md`](projects/SUBR/STATIC_AUDIT_20261003.md) · [`esp_mod/STATUS.md`](projects/SUBR/esp_mod/STATUS.md) |
| **WZRY** 王者荣耀离线测试版 | Mono.Cecil 补丁器挂 `WzFix` 到战斗更新链，运行期改写 databin 与演员属性；基线包 `_unpacked/build/wzry-v45.apk` | [`INDEX.md`](projects/WZRY/_unpacked/INDEX.md) · [`README-WZRY.md`](projects/WZRY/_unpacked/README-WZRY.md) · [`DUMP-REPORT.md`](projects/WZRY/_unpacked/DUMP-REPORT.md) |

---

## 工具链（版本钉死，不要升级）

| 工具 | 版本 | 位置 |
|---|---|---|
| adb / platform-tools | 1.0.41 (37.0.1) | `tools/platform-tools/`，来源见 [`ADB_INSTALL_REPORT.txt`](ADB_INSTALL_REPORT.txt) |
| build-tools | android-14（aapt/aapt2 / d8 / zipalign / apksigner） | `tools/build-tools-win/android-14/` |
| apktool | 3.0.3（`--version` 实测） | `tools/_unified/jars/apktool.jar`（仅本机，已 gitignore） |
| jadx | 1.5.0（`--version` 实测） | `tools/jadx/` |
| JDK | `jdk-21.0.4+7-jre` | `tools/jre/`（apksigner 需 `JAVA_HOME`） |
| Il2CppDumper | 6.7.46 | 本机（按需自取） |
| frida-server | 17.18.0（须与 PC `frida` 17.18.0 一致，CLI 用 `python -m frida`） | 本机 |

测试机固定 `adb connect 127.0.0.1:16384`（MuMu 12），提权走 `adb root`（`su -c` 在该模拟器静默失败）。
CE 接法见 [`tools/connect-ceserver.ps1`](tools/connect-ceserver.ps1)。

签名链固定：`d8`（如需合 dex）→ `zipalign -f 4` → `apksigner --v1 --v2`（targetSdk 31 必须带 v2）。

---

## 仓库边界

**收录**：研究文档、自研脚本、反编译与解包产生的**文本产物**（`.md/.txt/.java/.smali/.py/.ps1/.bat/.js/.json/.xml/.h/.cpp/.cs/.log/.properties`），单文件 ≤ 2 MB。

**不收录**（[`.gitignore`](.gitignore) 强制）：

- 安装包与二进制：`*.apk/*.aab/*.dex/*.so/*.dll/*.exe/*.jar/*.zip/*.xz/*.dat/*.bin/*.class`
- 签名材料：`*.jks/*.keystore/*.pass/*.idsig/*.pem` 及任何明文口令
- 素材与仿真：`*.png/*.jpg/*.webp/*.ttf/*.otf/*.tar/*.assets/*.resource/*.vdi/*.pcap/*.npk/*.wpk/*.fsb`
- 第三方发行树：`tools/{platform-tools,build-tools-win,jadx,jre,installers,MuMu Player 12}`、`tools/_unified/{bin,jars}`、`vendor/`（Cpp2IL / dnlib 本地工具）
- 本地运行态：`.agent-teams/`、`storages/`、`configs/reverse-hybrid/`、`.dsh-kitty/`
- 活跃项目工作区：`projects/{DickCat,DZMM,TXBM,FNAF++}/` 全量未入库；DickCat 的 `mitm/`、`crypto/`、`replay_*.json` 属敏感材料，**永不入库**

## 敏感信息处理

- 仓库内签名口令一律环境变量占位，脚本里不出现明文：
  `NECR_KEYSTORE_PASS` · `SUBR_KEYSTORE_PASS` · `FJD_KEYSTORE_PASS` · `WZRY_KEYSTORE_PASS` · `FNAF_KEYSTORE_PASS`
- 第三方应用内硬编码的云服务凭据（WZRY 反编译树中的 Tencent Cloud `SECRET_ID`/`SECRET_KEY`）已替换为 `<REDACTED-…>`。
- 提交前检查：`git status --short` 干净、`git ls-files -o --exclude-standard` 为空、`git grep --text` 无明文口令/私钥、`git ls-tree -r -l HEAD` 无二进制与 > 2 MB 文件。
- GitHub 侧有 **Push Protection**：命中真实凭据会直接拒推，先脱敏再推。

---

## 许可

本项目作者编写的文档与脚本按 [MIT License](LICENSE) 发布。
第三方工具、样本、商标与目标应用内容不在本许可授予范围内，且未随仓库发布——入库的反编译文本仅为研究取证留档，不构成对目标软件任何权利的授予。

## 免责声明

本仓库用于**合法授权**的软件安全研究、互操作性研究和个人学习。请勿将其中方法用于未经授权的篡改、绕过付费机制、侵犯版权或违反目标软件服务条款的行为。
