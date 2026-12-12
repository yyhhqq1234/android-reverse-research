# 04 开发 — 流程 / 命名 / 约束

## 1. 接活流程

1. 读 `AGENTS.md` §4 任务路由：确认是 **活跃线**（DickCat / DZMM / TXBM / FNAF++）、**完结线**（BREM / NECR / SUBR / GRANNY / WZRY），还是工具链问题。
2. 活跃线：读该项目 `work_*` 主报告 → 只在该项目 `work_*` 内产出 → 改动前先备份原包/树。
3. 完结线：**只做复现/验证**；要改动先说明理由并新建副本，绝不覆盖成品包。
4. 交付按 §5 DoD；失败给日志路径 + 复现步骤。

## 2. 分支与版本

- 分支：`main`（PUBLIC）。本地改动先 `git status --short` 留证，不擅自 stash。
- 活跃线工作区不进版本控制（`.gitignore` 全量排除），需要入库时按「文本 + 单文件 ≤ 2 MB」逐文件判断。
- 提交粒度：一次一件事（一个项目的文档对齐 / 一个项目的代码改动），不混提。

## 3. 命名规范

- 新目录/文件：小写 kebab-case（`patch-menu.py`，不用 `PatchMenu` / `patch_menu` / `补丁`）。
- 文档：`NN-name.md`（`01-overview.md`）；脚本：`verb-object.py/ps1`（`patch-gacha.py`）。
- 测试：`*.test.*` 或 `test_*`。
- 禁止：`tmp|temp|bak|old|new|final|misc|other|stuff|新建文件夹`，以及单复数混用。
- **例外（保留原名）**：项目目录 `BREM`/`NECR`/`SUBR`/`WZRY`/`GRANNY`/`DickCat`/`DZMM`/`TXBM`/`FNAF++` 为已发布名；工作区统一 `work_*`（`work_dickcat`/`work_dzmm`/`work_txbm`/`work_granny`/`work_necr`），保持下划线。

## 4. 工程约束

- **原包只读**：见 `03-usage.md` §0 与 `AGENTS.md` §4.1 的清单；改前备份，改后复核 SHA256。
- **签名链固定**：`d8`（如需合 dex）→ `zipalign -f 4` → `apksigner --v1 --v2`；顺序反了必装不上。
- **中文路径**：aapt/aapt2/apksigner/apktool 在中文路径下会炸；用 `.tmp/` 英文暂存，成品拷回。
- **版本钉死**：adb 1.0.41 / apktool 3.0.3 / jadx 1.5.0 / JDK 21 / Il2CppDumper 6.7.46 / frida 17.18.0。不擅自升级。
- **口令**：只走环境变量（`NECR_KEYSTORE_PASS` / `SUBR_KEYSTORE_PASS` / `FJD_KEYSTORE_PASS` / `WZRY_KEYSTORE_PASS` / `FNAF_KEYSTORE_PASS`），脚本里默认 `CHANGE_ME` 占位。
- **多 dex / 大包**：> 2 GB 的 APK（如 WZRY v45）不要整体哈希/整体拷贝，按需取子文件。

## 5. DoD（完成定义）

| 类型 | 必须给出 |
|---|---|
| 新/改 APK | 文件名 + 大小 + SHA256 + 签名方案（v1/v2/v3）+ 对齐状态 + 装机验证（机型/Android 版本）+ 回滚路径 |
| 分析任务 | 产物路径 + 校验结果（行数/类数/SHA256/门禁） + 下一步建议 |
| 文档任务 | 变更文件清单 + 与磁盘事实的对应关系（引用了哪个文件/哪次实测） |
| 失败任务 | 日志路径（tombstone/logcat/构建日志）+ 最小复现步骤 |
| 涉及公开仓库 | `git status --short` 干净、`git ls-files -o --exclude-standard` 为空、无明文口令、无 > 2 MB 文件 |

## 6. 提交前检查（逐条跑）

```powershell
git status --short
git ls-files -o --exclude-standard          # 须为空
git grep --text -nE "pass:android|pass:fjdirect|-storepass [A-Za-z]|BEGIN [A-Z ]*PRIVATE KEY|AKID[0-9A-Za-z]{12,}"
git ls-tree -r -l HEAD | Where-Object { $_ -match '\.(apk|so|dex|jks|keystore|png)$' }   # 须为空
```

## 7. 协作

- AgentTeams 协作时，NECR dump/分析类任务沿用 `.agent-teams/necr-dump-plan` 的分工，不另起互斥计划。
- 多 Agent 同时写同一项目：每人只写自己负责的子目录，冲突由主 Agent 统一合并后复核 diff。
