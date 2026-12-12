# TASKPOINT — 项目级任务断点

> 保存时间：2026-12-12（UTC+8）
> 项目根目录：`D:\APK-Reverse` · 分支：`main` · 当前 HEAD：`c08f23a58`（docs(GRANNY): 结项入库）
> 本次动作：按「5 完结 + 4 活跃」重排全部根文档与 `docs/01–06`，新增 FNAF++ 初勘报告

## 1. 任务目标

- 一句话目标：**维护 4 条活跃开发线（DickCat / DZMM / TXBM / FNAF++），5 个完结项目只做复现/验证。**
- 当前一轮的验收标准：
  - [x] 根文档与 `docs/01–06` 与磁盘实际状态一致（无 DWRG、无 XCPD 残留）
  - [x] FNAF++ 完成静态初勘并留下可执行的三条路线
  - [ ] FNAF++ `mod_config` / `mod.json` 解密例程定位（下一轮首要）
  - [ ] TXBM 菜单 v2（UI 扩展 + 作弊检测压制）
  - [ ] DickCat / DZMM 后续业务面推进（按各自报告 §下一步）

## 2. 项目状态总表（唯一真相源）

| 项目 | 包 / 版本 | 状态 | 断点 |
|---|---|---|---|
| `projects/DickCat/` | `com.DickCat.chat` 3.0.3 | 🔧 活跃 | 静态 + MITM + CDK/GIFT/积分来源全通；`角色卡创作/` 指南到 V2.14 |
| `projects/DZMM/` | `com.dzmm.app` 1.1.5 | 🔧 活跃 | 壳层 + Web 前端双报告完成；域名体系/扣费链路已还原 |
| `projects/TXBM/` | `com.pinkcore.tkfm.erolabt.offline.growth` 修复2.0 | 🔧 活跃 | 加固已破 + 自研 dumper + 菜单 v1 实测生效；菜单 UI / 检测压制待续 |
| `projects/FNAF++/` | `com.lostpawplay.fnafplusfanmade` 1.0 | 🆕 新接 | 初勘完成；卡在 `mod_config` 混淆字节流 |
| `projects/BREM/` | 别惹恶魔 | ✅ 完结 | 成品包可用，勿动 |
| `projects/GRANNY/` | `com.dvloper.granny.clone` 1.7.0 | ✅ 完结 | 2.0x 菜单成品，真机验过 |
| `projects/NECR/` | Necromancer | ✅ 完结封存 | `release_stable` v19 |
| `projects/SUBR/` | `com.pro.game.FreeSurvivalUnknownBattle` | ✅ 完结封存 | `esp_mod/` 改包链闭环 |
| `projects/WZRY/` | 王者荣耀 离线测试版 | ✅ 完结 | 基线 `_unpacked/build/wzry-v45.apk` |

> `projects/DWRG/`（第五人格）已移除；`projects/XCPD/`（香肠派对）从未成为正式项目，旧断点内容作废。

## 3. 团队模式

- 本轮：**单 Agent**（文档对齐 + 静态初勘，无需并发）。
- 后续如做 FNAF++ 加密面深挖，可按需起 AgentTeams；NECR dump 类任务沿用 `.agent-teams/necr-dump-plan`。

## 4. 本轮已完成（2026-12-12）

- [x] 盘点 9 个项目实际产物：完工包 / 工作区 / 报告，确认 DWRG 缺失、XCPD 不存在。
- [x] FNAF++ 静态初勘：aapt 指纹（`1.0`/code 1、minSdk 19/target 31、4 ABI）、签名 `CN=by_wxw`、
  体积构成（`res/` 285 MB / `lib/` 10.4 MB / `assets/` 仅 modplugin 4.8 MB）、引擎判定（libGDX）、
  内嵌插件框架（`com.mod.plugin.main` v1.4.4）。
- [x] `mod.json`(34 B) / `mod_config`(1,301 B) 加密面试探：单字节 XOR、词表重复钥 XOR、单字节加减全部排除；
  `loader/classes.dex`(119 KB) 有 `mod_config` 字符串但无 `AES/XOR/RC4/Base64/decrypt` 标记 → 算法被混淆。
- [x] 重写 `README.md`；更新 `AGENTS.md` §1/§2.4/§2.5/§4.1/§4.4/§6；更新 `CLAUDE.md` §1/§4/§5，新增 §6 活跃线命令。
- [x] 重建 `docs/01–06`；`.gitignore` 增补 `.tmp/`。
- [x] 修正工具链记录：apktool 实际位置 `tools/_unified/jars/apktool.jar`（3.0.3）、jadx 1.5.0。

## 5. 下一步（新对话先干这个）

1. **FNAF++ 解密例程**：`tools/jadx` 反编译 `assets/modplugin/loader/com.mod.plugin.loader.apk`（119 KB dex）
   → 搜 `mod_config` 引用 → 还原算法与 key → 得明文配置结构。
2. **FNAF++ 基线**：确认游戏数值/脚本落点（`res/raw`？`res/drawable` 贴图包？dex 常量？），
   并决定是否剥掉 `modplugin` 做干净基线包。
3. **TXBM 菜单 v2**：按 `work_txbm/TXBM_修改菜单方案.md` 扩 UI；检测面参考 `dump/CHEAT_TABLE.md`。
4. **DickCat**：按 `work_dickcat/REPORT.md` 尾部的下一步推进；角色卡线继续磨 `ROLECARD_CREATION_GUIDE.md`。
5. **DZMM**：域名清单验签链路若要复现，注意 `issued_at >= 1790277956` 防回滚条件。

## 6. 雷区（进行时必须避开）

- **中文路径 + aapt**：`aapt dump badging "…玩具熊…apk"` 直接 `Illegal byte sequence`；
  必须先拷到 ASCII 路径（`.tmp/`，已 gitignore），用完即删。
- **apksigner**：不设 `JAVA_HOME=D:\APK-Reverse\tools\jre\jdk-21.0.4+7-jre` 会直接报 `JAVA_HOME is not set`。
- **bash 写盘受限**：`.tmp` 这类新建目录在 bash 里可能 `Permission denied`，写/删统一走 pwsh 或 write/edit。
- **FNAF++ 不能拿原包当基线**：包本身已被第三方重签（`CN=by_wxw`），「原包 SHA256 未变」类校验对它无意义。
- **TXBM 的 frida 不可用**：Houdini 下 arm64 server 段错误、x64 agent 注不进；只能「重打包 + 自带 arm64 .so」。
- **GRANNY 不能上 MuMu**：32 位 ARM 转译死循环（原版同样崩），测试走真机。
- **签名链顺序**：`zipalign -f 4` → `apksigner v1+v2`；targetSdk 31 的包 v1-only 装不上。
- **敏感材料**：DickCat `mitm|crypto|replay_*`、TXBM `txbm.keystore*`、`work_txbm/dump/` 一律不入库。

## 7. 恢复指令

- 新对话先说 `/resume` 或直接读本文件；按 §5 顺序接手。
- 恢复后先跑一次只读盘点，确认状态未漂移：

```powershell
Get-ChildItem "D:\APK-Reverse\projects" -Directory | Select-Object Name
git -C "D:\APK-Reverse" status --short
git -C "D:\APK-Reverse" log --oneline -3
```
