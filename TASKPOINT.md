# TASKPOINT — 项目级任务断点

> 保存时间：2026-11-25 00:20（UTC+8）
> 项目根目录：D:\APK-Reverse
> 分支/版本：main @ aaff8ac3c（2026-11-24 docs(WZRY): REPORT14 与 v45 取证样本入库）

## 1. 任务目标
- 一句话目标：**XCPD（香肠派对 25.51 / `com.sofunny.Sausage`）** —— 判定 `HIV（香肠派对）` native Mod 工程在 25.51 上还能不能用；不能用则给出证据链与等价可用路线，并尽量把 arm64 il2cpp 布局解出来。
- 验收标准：
  - [x] 判定结论（能 / 不能直接用 HIV）+ 静态 + 动态双向证据
  - [x] il2cpp metadata 解出（v29）、结构自洽、字段偏移链路打通（arm64）
  - [x] 真机（MuMu arm64）验证 `0x9A72C60` 锚点
  - [ ] 可选：补 `CodeRegistration` → 完整 arm64 `dump.cs`
  - [ ] 可选：用 25.51 现存相机类重建链 → ESP 出框

## 2. 背景与现状
- 工作区 `D:\APK-Reverse`，本次主线在 `projects/XCPD/`。上一会话 `session-0ad31c7b-fd3a-43c8-b804-b5a571b2ab4a`（工作区 `E:\GameReverse`）的会话正文不可直读（`session_trace`/`session_event_search` 返回 `session target is outside the caller workspace`），改以 `projects/XCPD/会话交接.md` 作等价交割物；本轮已重写该文件为本版现状。
- 目标包：`projects/XCPD/CXPD.apk`（252,711,999 B，md5 `014905fb61889b597b27a8b685f6e447`，`com.sofunny.Sausage` versionName 25.51 / versionCode 2551 / minSdk 24 / targetSdk 33）。
- 目标进程实测：`TARGET_PKG = com.sofunny.Sausage`，`TARGET_SO = libil2cpp.so`（arm64，252,205,592 B，合法 ELF64 DYN/AArch64，entry `0x515B474`，25 节）；另有 `libunity.so` 26 MB、`libtersafe2.so` 5.6 MB（TerSafe 反作弊）、`libmsaoaidsec.so` 602 KB。
- HIV 工程现状（静态）：`il2cpp` 全局零赋值、`ToolsMain()` 零调用、无构建产物（`obj/` 21 MB 比源码旧）、36 个功能开关零引用 → **不能直接用**。
- 环境：MuMu 12（`NTH_AN00`，Android 12，x86_64 + houdini/libnb arm64 转译），`adb connect 127.0.0.1:16384`，`adb root` 已可（`uid=0`）；**MuMu 上 `su -c` 不可执行**。
- 变更记录：本文件旧版（2026-10-08 19:15，WZRY 元歌任务，660 行）按操作者指示不再保留，已整体替换为本版；旧版临时副本在 `.tmp/TASKPOINT.before-20261125-0015.md`（仅本机，可删）。

## 3. 总体计划
1. 静态接手：核对接手文档 18 条事实 + 盘点新增资产（`CXPD.apk` / `XCPD资料/`）—— 已完成。
2. 路径 1：真机验 `libil2cpp + 0x9A72C60` 三跳锚点 —— 已完成，结论失效。
3. 路径 3：抽 `libil2cpp.so` + `global-metadata.dat` → Il2CppDumper —— metadata 侧已完成，so 侧 CodeRegistration 未过。
4. 路径 B：绕过 CodeRegistration，直读运行时 `Il2CppMetadataRegistration` 取 fieldOffsets —— 已完成。
5. 关键核查：目标类 `CameraMove` 是否存在 —— 已完成，**25.51 中不存在**。
6. 收口判定：HIV 不可用 + 给出三条后续路线 —— 已完成。
7. 可选下一步：补 CodeRegistration 出完整 dump.cs / 换相机类重建锚点。

## 4. 团队模式
- 是否采用团队模式：否
- 单 Agent 执行（工具侧：adb / pwsh / Il2CppDumper / od 直读 `/proc/<pid>/mem` / MuMu 12）。

## 5. 步骤规划
| # | 步骤 | 负责人 | 状态 | 备注 |
|---|------|--------|------|------|
| 1 | XCPD 静态接手：18 条事实复核 + 新增资产盘点 | 石井 | 已完成 | `接手分析.md` |
| 2 | 路径1：真机验 `0x9A72C60` 锚点 | 石井 | 已完成 | 读出指令非指针 → 失效 |
| 3 | 路径3：解 metadata → Il2CppDumper | 石井 | 部分完成 | metadata v29 已解；CodeRegistration 未定位 |
| 4 | 路径B：运行时 Registration 直读 | 石井 | 已完成 | fieldOffsets 46,501 已定位 |
| 5 | `CameraMove` 类存在性核查 | 石井 | 已完成 | 25.51 无此类 |
| 6 | 判定与报告收口 | 石井 | 已完成 | `路径1-3实测报告.md` / `路径B-实录.md` |
| 7 | （可选）补 CodeRegistration 出完整 dump.cs | 待接 | 待办 | Ghidra 找 `s_Il2CppCodeRegistration` |
| 8 | （可选）换 `BattleRoleCameraComponent`/`FreeCamera` 重建链 | 待接 | 待办 | fieldOffsets 已可取 |
| 9 | （可选）GG G64 加载 lua 脚本验通路 | 待接 | 待办 | 需 UI 操作 |

## 6. 已完成步骤（已验证事实）
- [x] **接手复核**：18 条硬事实全部站得住；补漏两条 —— `内插.h:26` 实为 `uintptr_t unity, il2cpp, tersafe2;`（三变量同行，故 `grep "uintptr_t il2cpp"` 无命中）；`main.cpp:336` 的 `准心地址 = Read_Pointers(il2cpp + 0x9A72C60, 0xB8, 0x1C8, 0)` 这条 3 跳根链文档漏记。（验证：`接手分析.md`）
- [x] **新增资产盘清**：`CXPD.apk`；`XCPD资料/香肠派对私服dump相关2026.11.1(1)/`（`完整类.cs` 97,557 行 = **32 位** il2cpp dump，字段偏移 4 字节步进；`大类.cs` 60,797；`吃鸡常用类速查.cs` 2,420；`各类.cs` 1,160）；`XCPD资料/香肠派对私服脚本/`（`香肠派对私服.lua` 1,533 行；`修改器2.apk` = 猫羽雫・G64 `com.android.mlyyds64` 带 arm64+x86_64；`修改器用这个.apk` 与 `脚本绘制专用.apk` **MD5 相同** `0D40DDBF3FEDCD2E3B2FF04726C27900` = GG.Basil v1010）。
- [x] **设备链路**：adb daemon 初起失败（`Temp\adb.log` 不可写）→ 设 `TMP/TEMP=D:\APK-Reverse\.tmp` 后成功；MuMu 12 连接成功；`adb root` 得 `uid=0`；`su -c` 在该模拟器返回 `Permission denied`，故一律走 adb root shell。
- [x] **装包与位数**：`CXPD.apk` 默认装成 `armeabi-v7a`；`pm uninstall` + `adb install --abi arm64-v8a` 后 `primaryCpuAbi=arm64-v8a`，映射 `/lib/arm64/libil2cpp.so`，基址 `0x7C3380D00000`，pid 3124。
- [x] **路径1 锚点验证**：`base+0x9A72C60 = 0x7C338A772C60` 读出 `0x9703399837000048`（两条 ARM64 指令），且该区间在 RX LOAD（`vaddr 0x515B474–0xE065F00`）→ **偏移对 25.51 失效**。
- [x] **路径3 静态校验**：ELF64 合法；`0x1192FF8` 落 **`.rela.dyn`**（不是函数入口）；`0x6755AFC` / `0x6755BC8` 落 il2cpp AX 大节。
- [x] **metadata 加密破解**：magic `0x12724394`（非 `0xFAB11BAF`）；**密钥 = 逐字节 XOR 0x66**，且**仅 `[0, 0x7914B0)` 被加密**（= `eventsOffset`：header + stringLiteral + stringLiteralData + string 区），其后数值表明文；头 8 字节需回写 `AF 1B B1 FA | 1D 00 00 00`（v29）。验证：header 的 offset/size 逐对首尾相接，末对 `0x025BC5BC + 0x24C4 = 39,578,240` = 文件大小；`string[0] = "Assembly-CSharp"`。产物 `xc_work/global-metadata.fix.dat`。
- [x] **Il2CppDumper**：解出 metadata 后 `Metadata Version: 29`，186 images / 46,501 types / 224,200 fields；so 侧 `ERROR: This file may be protected`、`CodeRegistration : 0`（无 `.init_proc`），`MetadataRegistration : e56e690` 已定位。
- [x] **运行时直读绕过**：`0x7C338F26E690` = Il2CppMetadataRegistration → `genericClasses` 34,282、`genericInsts` 29,141、`genericMethodTable` 343,543@`0x7C3383667108`、`types` 116,116@`0x7C338F307540`、`methodSpecs` 400,038@`0x7C33831D3140`、**`fieldOffsets` 46,501@`0x7C338F5E1B18`**、`typeDefinitionsSizes` 46,501@`0x7C338F63C840`。
- [x] **typeDefs 结构验证**：v29 = 88 字节；前 8 项实读为 `<Module>` / `<>f__AnonymousType0`3` / `<>f__AnonymousType1`2` / `Microsoft.CodeAnalysis.EmbeddedAttribute` / `IsUnmanagedAttribute` / `ZstdUtils` / `CSLogSeverity` / `LogCallbackDelegate` → 解析链正确。
- [x] **关键否定结论**：全扫 46,501 typeDef，名字含 "Camera" 仅 29 个（`CameraPermissionHelper`/`DeviceCamera`/`DeviceCameraController`/`BattleRoleCameraComponent`(13 字段)/`FreeCamera`(19)/`CameraDict`/`CameraUtility`/`CameraPlayable`…），**没有 `CameraMove`** → HIV 链挂靠的类在 25.51 已被拆除或改名。
- [x] **运行时内存落盘**：6 段（240.52 / 81.34 / 143.03 / 8.47 / 7.60 / 0.07 MB）→ `xc_work/rw-0..5-*.bin`。
- [x] **判定交付**：HIV **不能直接用**；四条硬伤 = 绑定缺失 / 偏移失效且目标类不存 / 无构建产物 / 36 项开关空壳。报告 `路径1-3实测报告.md` + `路径B-实录.md`。

## 7. 进行中 / 下一步（新对话先干这个）
- 当前卡点：`CodeRegistration` 未定位 —— `libil2cpp.so` 有保护（`WARNING: find .init_proc` → `This file may be protected`），离线 `.data` 是初值，运行时值是绝对地址与 dumper 的 relocation 语义冲突（覆盖 RW 段 / 减 base 归一化都试过，前者 `CodeRegistration: 0`，后者 `SymbolSearch` 越界）。
- 下一步动作（二选一，可直接执行）：
  1. **Ghidra/IDA 打开 `xc_work/libil2cpp.mem.so`** → 找 `il2cpp_init` 内对 `s_Il2CppCodeRegistration` 的引用 → 取 RVA → `Il2CppDumper.exe <so> global-metadata.fix.dat <out>` 手动模式喂 CodeRegistration → 出完整 arm64 `dump.cs`（注：部分类名仍有二级混淆）。
  2. **换锚点**：用 `BattleRoleCameraComponent`(13) / `FreeCamera`(19) 替代已消失的 `CameraMove` —— 改 `xc_work/dumpclass2.ps1` 的 `-Classes` 取 arm64 字段偏移，再在真机 root 扫实例。
- 待验证假设：
  - `CameraMove` 是在 25.51 被**改名**而非删除（若是改名，需要按字段指纹反查）。
  - string 表存在**二级混淆**（部分 typeDef 名乱码），解密规则未定。
  - MuMu 的 houdini 转译是否会污染实例扫描结果（真机 arm64 需复核）。
- 回滚/清理：`xc_work/` 约 1.0 GB，可整目录删除，`CXPD.apk` 不受影响；MuMu 已装 `com.sofunny.Sausage`(arm64) + `com.android.mlyyds64`(G64)，游戏进程 3124。

## 8. 待办步骤
- [ ] （首要）补 `CodeRegistration`：Ghidra 找 `s_Il2CppCodeRegistration` → dumper 手动模式 → 完整 arm64 `dump.cs`
- [ ] 换锚点：取 `BattleRoleCameraComponent` / `FreeCamera` 的 arm64 字段偏移 + 真机找实例
- [ ] 判定 string 表二级混淆范围，决定是否需要二次解密
- [ ] GG G64 加载 `香肠派对私服.lua` 跑「透视」验通路（同时是读取/写入是否被 TerSafe 放行的快速判据）
- [ ] 若走 HIV 路线：补 `ToolsMain("com.sofunny.Sausage")` + `il2cpp = get_module_base("libil2cpp.so")` 后仍需重编（本机无 NDK，AIDE r29 路线）

## 9. 雷区（进行时必须避开）
- 现象/坑：`adb start-server` 报 `cannot open C:\...\Temp\adb.log: Permission denied`，daemon 起不来；原因：当前 shell 的 TEMP 不可写；正确做法：先 `$env:TMP=$env:TEMP='D:\APK-Reverse\.tmp'` 再起 adb。
- 现象/坑：MuMu 上 `su -c '...'` 报 `su: can't execute: Permission denied`；原因：该模拟器 su 策略/路径不同，尽管 `adb root` 后 `id` 已是 uid=0；正确做法：直接 `adb shell "od -An -tx8 -j <十进制> -N 8 /proc/<pid>/mem"`，不要套 su。
- 现象/坑：装完游戏跑成 32 位（`primaryCpuAbi=armeabi-v7a`），arm64 偏移全部对不上；原因：系统按 abilist 优先选 32 位；正确做法：`pm uninstall` 后 `adb install --abi arm64-v8a`，再 `pm dump | grep primaryCpuAbi` 复核。
- 现象/坑：`global-metadata.dat` 直接喂 Il2CppDumper 报 `Metadata file not found or encrypted`；原因：magic 被改 + 前段 XOR 0x66；正确做法：**只解 `[0, 0x7914B0)`**，其余保持原样 —— 本轮踩过：全文件 XOR 会把明文数值表（images/typeDefs）XOR 成 `0x6666xxxx` 垃圾。
- 现象/坑：解出的 metadata 版本字段不可信（原值被单独处理）；正确做法：按 header offset/size 链自洽性反推版本（本例 v29：`stringLiteralOffset=0x100`，末对 offset+size 恰等于文件大小）。
- 现象/坑：把运行时 RW 段覆盖进 so 再跑 dumper → `CodeRegistration : 0` 或 `SymbolSearch` 越界；原因：运行时指针是绝对地址（base+RVA），dumper 还会再套 relocation；正确做法：别在这条路连试，直接读 `Il2CppMetadataRegistration` 绕过。
- 现象/坑：把 MuMu 上的偏移结论当真机结论；原因：x86_64 + houdini 转译、且默认起 32 位；正确做法：任何偏移验证先确认 `primaryCpuAbi` 与 `/lib/arm64/` 映射。
- 现象/坑：bash 工具下 `rm`/`Get-FileHash` 对工作区路径报 Permission denied，pwsh 可以；正确做法：写/删统一走 pwsh 或 write/edit，bash 只做只读与设备侧命令。
- 现象/坑：PowerShell `$pid` 是只读自动变量，`$Pid=...` 直接报错；正确做法：用 `$gpid` / `$TargetPid`。
- 现象/坑：`[uint32]0xFAB11BAF` 被当负 int，`GetBytes` 抛错；正确做法：写字节数组 `(0xAF,0x1B,0xB1,0xFA)` 或用 `[Convert]::ToUInt64("FAB11BAF",16)`。
- 现象/坑：`for ($x in a,b,c)` 在 PowerShell 是语法错误；正确做法：`foreach ($x in @(a,b,c))`。
- 现象/坑：Il2CppDumper 的 `RequireAnyKey:true` 在后台会挂死；正确做法：`config.json` 改 `false`，或用 `Process` + `RedirectStandardInput` 喂 `0`。
- 现象/坑：目标带 `libtersafe2.so`（TerSafe），GG 与 native 改写都有检测面；正确做法：先在训练营/人机局验，别在主号排位直接跑。

## 10. 关键文件与修改
- `TASKPOINT.md`：本文件（整体重写为 XCPD 版，旧 WZRY 版弃用）。
- `projects/XCPD/会话交接.md`：本轮重写为 XCPD 交接（双字段 / 已验证事实 / 待确认 / 文件地图 / 下一步 / 禁忌 / 环境事实）。
- `projects/XCPD/接手分析.md`：18 条事实复核 + 新增资产盘点。
- `projects/XCPD/路径1-3实测报告.md`：路径 1（锚点验证）+ 路径 3（Il2CppDumper 受阻）。
- `projects/XCPD/路径B-实录.md`：metadata 加密破解全过程 + Registration 直读 + CameraMove 不存在结论。
- `projects/XCPD/xc_work/global-metadata.fix.dat`：**解密后的 v29 metadata（39.6 MB）**，可直接喂 Il2CppDumper。
- `projects/XCPD/xc_work/libil2cpp.so`：arm64 本体（252 MB）；`libunity.so`；`libtersafe2.so`。
- `projects/XCPD/xc_work/rw-0..5-*.bin`：运行时内存段（含 Il2CppMetadataRegistration 所在 RW 段）。
- `projects/XCPD/xc_work/` 脚本：`decode2.ps1`（解密）、`hdr.ps1`（头部解析）、`imgs.ps1`、`diag.ps1`（typeDefs 验证）、`findcls.ps1`（类名检索）、`dumpclass2.ps1`（字段偏移导出）、`memdump-rw.ps1`（内存段导出）、`norm.ps1`、`patch-so.ps1`、`elfsec.ps1`（节表探针）、`chain.ps1`（指针链走查）、`scan.sh`/`scan2.sh`（设备端模式扫描）、`findpat.ps1`、`mkvariants.ps1`、`findcr*.ps1`。
- `projects/XCPD/XCPD资料/`：2026.11.1 的 32 位 dump.cs 四件 + GG lua 脚本 + 三个修改器 APK（未改动）。
- `projects/XCPD/HIV（香肠派对）/`：native Mod 源码（未改动）；硬门槛 = `main.cpp:1027` 的 `screen_config();` 前插 `ToolsMain("com.sofunny.Sausage")` + `il2cpp = get_module_base("libil2cpp.so")`。

## 11. 验证方式
- 设备在线：`& 'D:\APK-Reverse\tools\platform-tools\adb.exe' -s 127.0.0.1:16384 shell id` → `uid=0(root)`。
- 装机与位数：`adb shell "pm dump com.sofunny.Sausage | grep primaryCpuAbi"` → `arm64-v8a`；`adb shell "ps -A -o PID,NAME | grep sofunny"` → 有 pid。
- 锚点判据：`od -An -tx8 -j <base+0x9A72C60 十进制> -N 8 /proc/<pid>/mem` → 25.51 读出的是指令（非 `0x7c3...` 指针）= 偏移失效。
- metadata 解密判据：`hdr.ps1 -File global-metadata.fix.dat -Key 0 -Dwords 64` → `idx0=0xFAB11BAF`、`idx1=29`、`idx2=256`，末对 offset+size = 39,578,240。
- Registration 判据：`od -An -tx8 -j 0x7C338F26E690 -N 128 /proc/<pid>/mem` → 第 6 对为 `0xB5A5 / 0x7C338F5E1B18`（fieldOffsets）。
- Dumper 判据：`Il2CppDumper.exe libil2cpp.so global-metadata.fix.dat out` → 出现 `Metadata Version: 29`。
- 类存在性判据：`findcls.ps1 -Needle Camera` → 29 条，无 `CameraMove`。

## 12. 恢复指令
- 新对话打开本项目后执行 `/resume`，Agent 读取本文件并从「§7 下一步」继续。
- 恢复后第一件事（按序）：
  1. `$env:TMP=$env:TEMP='D:\APK-Reverse\.tmp'`；`& $adb -s 127.0.0.1:16384 shell id` → 确认 `uid=0`。
  2. `adb shell "ps -A -o PID,NAME | grep sofunny"` → 不在则 `adb shell "monkey -p com.sofunny.Sausage -c android.intent.category.LAUNCHER 1"`，等 20s。
  3. `adb shell "pm dump com.sofunny.Sausage | grep primaryCpuAbi"` → 必须 `arm64-v8a`（否则 `pm uninstall` + `install --abi arm64-v8a`）。
  4. 取基址：`adb shell "cat /proc/<pid>/maps | grep libil2cpp"` 第一段 `r--p 00000000` 的 start。
  5. 继续 §7 两条路（Ghidra 找 CodeRegistration / 换相机类锚点）。
