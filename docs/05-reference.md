# 05 速查 — 版本 / 路径 / 包指纹 / 脚本

## 1. 工具链（版本钉死，不要升级）

| 项 | 值 | 位置 |
|---|---|---|
| adb / platform-tools | 1.0.41 (37.0.1)，SHA256 见档案 | `tools/platform-tools/adb.exe` |
| build-tools | android-14：`aapt.exe` / `aapt2.exe` / `d8.bat` / `zipalign.exe` / `apksigner.bat` | `tools/build-tools-win/android-14/` |
| apktool | **3.0.3**（`--version` 实测） | `tools/_unified/jars/apktool.jar`（本机，已 gitignore） |
| jadx | **1.5.0**（`--version` 实测，输出 `1.5.0`） | `tools/jadx/bin/jadx.bat` |
| JDK | `jdk-21.0.4+7-jre` | `tools/jre/`（`apksigner` 必须设 `JAVA_HOME`） |
| Il2CppDumper | 6.7.46 | 本机（按需） |
| frida | server 17.18.0 == PC 17.18.0（CLI `python -m frida`，frida-tools 14.10.4） | `projects/TXBM/work_txbm/tools/frida-server-*` |
| Cpp2IL | 2.x（TXBM 备用） | `projects/TXBM/work_txbm/tools/Cpp2IL*.exe` |
| 测试机 | MuMu 12，`adb connect 127.0.0.1:16384` | `tools/MuMu Player 12/` |

## 2. 包指纹（实测/报告记录）

| 项目 | 包名 / 版本 | 原包大小 | SHA-256 |
|---|---|---|---|
| DickCat | `com.DickCat.chat` 3.0.3 (30003) | 120,862,334 B | `A991EEB3A03CCC118284FDAEB8C56559BFF4E27A3F02777928B93627E081AEC7` |
| DZMM | `com.dzmm.app` 1.1.5 (388) | 10,631,951 B | `42AF94C5068575CC90EA5B30CC772E4D5F38E03EE367E9AA9CE9FA1A9EEBF609` |
| TXBM | `com.pinkcore.tkfm.erolabt.offline.growth` 修复2.0 | 380,630,070 B | `5A3E2B125F2A1B09FBDD16290CD5498B61676709ADBB97B4459C258D8DDA3412` |
| FNAF++ | `com.lostpawplay.fnafplusfanmade` 1.0 (1) | 310,287,323 B | `C4F0282CA032D18F86F6DC6F2060CB4B2514BE70A9C52AD8C92DBA8ABE5E1A0D` |
| GRANNY | `com.dvloper.granny.clone` 1.7.0 | 126,963,418 B | `EDB654E28A5F6CE49303C1CBA3527E4916A31ADDBE258D7088BD6444B2DF1283` |
| BREM | 别惹恶魔 | 21,442,058 B | `A5A03A16…`（前缀，见 `说明.txt`） |
| NECR | Necromancer | 52,336,519 B | `91F35185…896024`（前缀） |
| WZRY | `com.tencent.tmgp.sgameceg` 0.43.10.6 | 基线包 2,141,000,031 B | 未整体哈希（> 2 GB） |

## 3. SDK / 签名面速查

| 项目 | minSdk / targetSdk | 签名 | 备注 |
|---|---|---|---|
| DZMM | 26 / 34 | 仅 v2（DN `O=Naai`，SHA-256 `bdf2add9…`) | WebView 需 ≥ 75 主版本 |
| DickCat | 24 / 40 | — | Flutter AOT，`libapp.so` 12.6 MB |
| TXBM | — | 自签 v1+v2+v3 | 成品 380,629,959 B |
| FNAF++ | 19 / 31 | `CN=by_wxw`（第三方重签） | 4 ABI，`res/` 285 MB |
| GRANNY | — | v1+v2+v3、zipalign 4 | 成品 127,045,029 B |
| WZRY | 16 / 22 | v1+v2+v3、zipalign 4 | 基线 v45 |

## 4. 活跃线关键坐标（省得重新挖）

| 项目 | 坐标 / 结论 |
|---|---|
| TXBM | `g_CodeRegistration` RVA `0x4dc0c08`；`g_MetadataRegistration` RVA `0x4f8aa68`；metadata v31 运行时位于 `rw-p [anon]`，12,365,016 B；`Il2CppTypeDefinition` 88 B / `FieldDefinition` 12 B / `MethodDefinition` 36 B |
| TXBM | 静态结构体偏移 = `types_fields.tsv` 偏移 **− 16**（对象头）；银币 88→72、魔晶石 104→88、母性点 112→96、体力 116→100 |
| TXBM | `libil2cpp.so` 91,283,704 B SHA `9FDD1FD6…`（解包树）；`r3-resources.tar` 10,733,516,800 B |
| DZMM | 域名池 44 主域 / 10 入口 / 6 轮换 / 5 黑名单；验签 `ES256`，`kid=4d4e11211374613d`；防回滚 `issued_at >= 1790277956`；`GET /api/health` 要求 `status=="healthy"` |
| DZMM | JSBridge `window.NativeApp` 9 方法；UA 追加 ` NEKOAPP_DEMO/1.1.5+388`；请求头 `App-Version: 388` |
| DickCat | payload AES（`FBEncryptionService8`）；API `https://api.dickcat.xyz/`；MITM 靠 hosts `10.0.2.2` + CA `efd2cd9e.0` + DNAT 443→8443 |
| FNAF++ | `assets/modplugin/`：loader 138,599 B / main 4,932,483 B（`com.mod.plugin.main` 1.4.4, code 10404）/ `mod.json` 34 B / `mod_config` 1,301 B（均混淆字节流） |

## 5. 脚本速查（只列实测存在）

| 脚本 | 用途 | 状态 |
|---|---|---|
| `tools/_unified/scripts/g1_gate.py` | ELF/metadata/dex 自检门 | 通过 |
| `tools/_unified/scripts/axml_dump.py` | 二进制 AndroidManifest 解码（纯 Python） | 通过 |
| `tools/_unified/scripts/assemble_unshelled.py` | NECR 去壳拼图（需 `NECR_KEYSTORE_PASS`） | 存在 |
| `tools/connect-ceserver.ps1` | CE ceserver 推入 + 拉起 + 验活 | 通过 |
| `projects/GRANNY/work_granny/decompile/patch_v2.ps1` | Mono IL 菜单放大（`-Scale N`） | 通过 |
| `projects/GRANNY/work_granny/decompile/rebuild_apk.py` | 回编 + 对齐 + 签名 | 通过 |
| `projects/TXBM/work_txbm/scripts/derelocate.py` | 反重定位（运行时 → 静态 so） | 通过 |
| `projects/TXBM/work_txbm/scripts/mkdump.py` | 自研 IL2CPP dumper（结构尺寸反推） | 通过 |
| `projects/DickCat/work_dickcat/unpack_libapp.py` | Flutter AOT snapshot 提取 | 通过 |
| `projects/DickCat/work_dickcat/decrypt_payload.mjs` | `FBEncryptionService8` payload 解密 | 通过 |

## 6. 环境变量

| 变量 | 用途 |
|---|---|
| `JAVA_HOME` | `D:\APK-Reverse\tools\jre\jdk-21.0.4+7-jre`（apksigner / apktool 必需） |
| `NECR_KEYSTORE_PASS` | NECR 签名口令（脚本默认 `CHANGE_ME`） |
| `SUBR_KEYSTORE_PASS` / `FJD_KEYSTORE_PASS` / `WZRY_KEYSTORE_PASS` / `FNAF_KEYSTORE_PASS` | 各自签名线口令占位 |
| `TMP` / `TEMP` | adb daemon 起不来时指向 `D:\APK-Reverse\.tmp` |
