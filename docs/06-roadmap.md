# 06 路线 — 待办 / 雷区 / 下一步

> 与 `TASKPOINT.md` §5/§6 同源；只写当场能执行的动作，不写愿景。

## 1. 待办（按「不做就跑不起来 → 能跑但缺功能 → 优化」排序，≤ 8 条）

- [ ] **FNAF++ 解 `mod_config`**：用 `tools/jadx` 反编译 `assets/modplugin/loader/com.mod.plugin.loader.apk`（119 KB dex）→ 搜 `mod_config` 引用 → 还原算法与 key → 出明文配置结构。
- [ ] **FNAF++ 基线判定**：确认数值/脚本落点（`res/raw`？贴图包？dex 常量？），决定是否剥掉 `modplugin` 做干净基线。
- [ ] **TXBM 菜单 v2**：按 `work_txbm/TXBM_修改菜单方案.md` 扩 UI（当前只有 4 项数值）；检测面参考 `work_txbm/dump/CHEAT_TABLE.md`。
- [ ] **TXBM 检测压制**：AppGuard 运行时校验面未见完整评估，先在离线单机场景验证再谈对抗。
- [ ] **DickCat**：按 `work_dickcat/REPORT.md` 尾部清单推进；角色卡线继续磨 `ROLECARD_CREATION_GUIDE.md`（当前 V2.14）。
- [ ] **DZMM**：域名清单复现验证（`ES256` + `kid=4d4e11211374613d`），注意 `issued_at >= 1790277956` 防回滚。
- [ ] **公开仓库同步**：本轮文档改动提交前跑 `git status --short` + `git ls-files -o --exclude-standard`（活跃线工作区不应出现在待提交列表）。
- [ ] **工具链记录校正**：`03/05` 中 apktool 路径已改为 `tools/_unified/jars/apktool.jar`；若后续换机，先复核该文件是否存在。

## 2. 雷区（进行时必须避开）

| 现象 | 原因 | 正确做法 |
|---|---|---|
| `aapt dump badging` 报 `Illegal byte sequence` | 中文路径 | 拷到 `.tmp/`（ASCII）再跑，用完即删 |
| `apksigner` 报 `JAVA_HOME is not set` | 未设环境 | `$env:JAVA_HOME='D:\APK-Reverse\tools\jre\jdk-21.0.4+7-jre'` |
| bash 里新建 `.tmp/` 报 `Permission denied` | 沙箱/权限 | 写/删走 pwsh 或 write/edit，bash 只做只读与设备侧命令 |
| 装完游戏跑成 32 位（`primaryCpuAbi=armeabi-v7a`） | 系统优先选 32 位 | `pm uninstall` → `install --abi arm64-v8a` → `pm dump` 复核 |
| MuMu 上 `su -c` 失败 | 该模拟器 su 策略不同 | 只用 `adb root` 后的 shell |
| targetSdk 31 的包装不上 | v1-only 不满足 | 先 `zipalign -f 4` 再 `apksigner --v1 --v2` |
| NECR 换签后解密期崩溃 | 360 DynCryptor 用运行期签名派生密钥 | 放弃「换签保壳」，走 L0–L3 或去壳拼图 |
| GRANNY 上 MuMu 崩溃 | 32 位 ARM 转译死循环（原版同样崩） | 测试走真机 |
| TXBM frida 注入失败 | Houdini 下 arm64 server 段错误、x64 agent 注不进 | 走「重打包 + 自带 arm64 .so」 |
| TXBM 静态结构体写偏移错位 | `types_fields.tsv` 是对象相对（含 16 B 对象头） | 写入偏移 = 表值 **− 16** |
| FNAF++ 拿「原包 SHA256 未变」当校验 | 包已被第三方重签（`CN=by_wxw`） | 不做该校验；改动另起签名线 |
| 大包整体哈希/拷贝 | WZRY v45 有 2.14 GB | 按需取子文件，不做整体操作 |
| Powershell `$pid` 赋值报错 | `$pid` 是只读自动变量 | 用 `$TargetPid` / `$gpid` |

## 3. 下一步（新对话先干这个）

```powershell
# 1) 只读盘点，确认状态没漂
Get-ChildItem "D:\APK-Reverse\projects" -Directory | Select-Object Name
git -C "D:\APK-Reverse" status --short

# 2) FNAF++ 解密例程入口（首要）
& "D:\APK-Reverse\tools\jadx\bin\jadx.bat" -d "D:\APK-Reverse\.tmp\fnaf-loader" `
  "D:\APK-Reverse\projects\FNAF++\玩具熊的五夜后宫（高清加强版）_1.0\assets\modplugin\loader\com.mod.plugin.loader.apk"

# 3) TXBM 成品在位确认
Get-ChildItem "D:\APK-Reverse\projects\TXBM\work_txbm\build" | Select-Object Name,Length
```

## 4. 完结线守则（别再动）

- BREM / GRANNY / NECR / SUBR / WZRY：只做复现与验证；任何新想法先在副本上试，产出写各自 `work_*`，不覆盖成品/基线包。
- 需要重造中间物时按各自报告重来，不要从半成品继续（半成品的状态已不可信）。
