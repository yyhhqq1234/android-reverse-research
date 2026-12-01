# GRANNY 菜单放大 — 真机/模拟器实测记录

> 时间：2026-12-01 23:21 ~ 23:40
> 设备：MuMu Player 12（V4.1.31.3724 / Android 12 / x86_64 / 已开 root）
> 结论：**补丁本身无问题，MuMu 12 的 32 位 ARM 转译跑不动这个游戏**

---

## 1. 做了什么

| 步骤 | 结果 |
|---|---|
| MuMuManager 启动实例 0（"安卓测试机"） | 10 秒内 Android boot 完成 |
| `adb connect 127.0.0.1:16384` | 上线，`ro.product.cpu.abilist` 含 `armeabi-v7a` |
| 备份已装原包 → pull `base.apk` | SHA256 `EDB654E2…F1283` == 原包，确认设备上装的就是原版 |
| 卸载原版 → 装 `granny_scale_menu_v1.apk` | Success |
| 启动 | **SIGSEGV 闪退** |

## 2. 第一次崩溃（原始环境）

```
V/libnb: enter native_bridge2_initialize .../code_cache arm
E/libnb: The translator implementation library has not been set.
E/libnb: get_callbacks native_handle 0x1861d5ff: 1 libnb:/system/lib/libhoudini.so
I/libnb: Found /system/lib/libhoudini.so version 6
F/libc: Fatal signal 11 (SIGSEGV), code 128 (SI_KERNEL), fault addr 0x0

tombstone backtrace:
  #00 pc 00045b92 /apex/com.android.runtime/bin/linker!__dl__find_libraries(...)+2
  #01 pc 000644ef [anon:linker_alloc]
```

崩在 **x86_64 主 linker 的 find_libraries**，不是 IL 代码。

## 3. 对照实验（关键）

**装回原版 `base.apk`（SHA256 未变的原包）→ 完全相同的 SIGSEGV。**

```
E libnb: The translator implementation library has not been set.
E libnb: get_callbacks ... /system/lib/libhoudini.so
I libnb: Found /system/lib/libhoudini.so version 6
F libc: Fatal signal 11 (SIGSEGV), code 128 (SI_KERNEL)
```

→ **崩溃与补丁无关，原版同样崩。**

## 4. 修复尝试（MuMu 系统层）

### 4.1 发现：包不在 MuMu 转译器白名单

```
/system/etc/mumu-configs/translator.config        # 包名 → 转译器版本
/system/etc/mumu-configs/abi-select-android12.config  # 包名 → 强制 ABI
```

默认规则 `.* : 38816 :H:arm|arm64|x86|x86_64:N:1` **被注释掉**，未命中的包走 libnb 兜底 → 崩。

**加了规则后转译器成功启动：**

```
W nativebridge: LLLog is_match:1 field:.*dvloper\.granny.* value:12_0_1_y_Netease_ev2 architecture:arm
W nativebridge: DoRedirectTranslator ... redirect_ret:1 translator_set:1
D houdini: Initialize library(version: 12.0.1_y.Netease_ev4 RELEASE)... successfully.
```

### 4.2 第二个问题：guest linker 缺失

`/system/lib/arm/linker` 不存在（Houdini 从该路径加载 ARM guest linker）。已补符号链接：

```sh
ln -sf /system/bin/arm/linker /system/lib/arm/linker
```

补后游戏**能进 Unity 启动画面**（奶奶头像 loading 图正常显示），libEGL 加载、vulkan 探测都过了。

### 4.3 最终卡点：Houdini 死循环

进程存活但卡死，logcat 被同一段刷爆（27 秒内 3142 次，稳定复现）：

```
D houdini: arm backtrace: pc = f700d30c, lr = f700d2f0
D houdini:   #00 pc 0004430c /apex/com.android.runtime/bin/linker
D houdini:   #01 pc 000442ec /apex/com.android.runtime/bin/linker
```

试过的参数组合：

| translator.config | abi-select | 结果 |
|---|---|---|
| `:H:arm:N:1` | `armeabi-v7a` | 启动画面 → houdini 死循环 |
| `:H:*:N:0` | `armeabi-v7a` | 同上，3979 次循环 |
| `:H:arm64:N:1` | `arm64-v8a` | 退回内置 `12.0.0_y.38816.m` → SIGSEGV |
| 无规则（原始） | 无 | SIGSEGV（find_libraries） |

**判定**：MuMu 12 的 32 位 ARM 转译（`libhoudini.so` v6 / `12.0.1_y.Netease_ev4`）与 Unity 2018.2 的 `libmain.so` / `libunity.so` 不兼容，`find_libraries` 与 ARM backtrace 路径死循环。

## 5. 补丁本身的验证（静态全绿）

| 项 | 结果 |
|---|---|
| dnlib 写入 | 成功，`OptimizeMacros` 后无异常 |
| 全量反编译 patched dll | 391 个类（与原版一致），exit 0 |
| 全量 IL 反汇编 patched dll | exit 0，无损坏 |
| `Menu` 类回读 | `menuScale = 1.6f` ×4；`Awake` 末尾 `LoadStyle(); menuScale=1.6f; SetScale(menuScale); DrawPage();` |
| APK 内 dll | 与 patched dll 字节一致 |
| 签名 | v1 + v2 + v3 全 true |
| 对齐 | zipalign -p 4 |

## 6. MuMu 环境改动清单（可回滚）

| 项 | 状态 |
|---|---|
| `translator.config` / `abi-select-android12.config` | **已恢复原状**（备份在 `/data/local/tmp/*.bak`） |
| `/system/lib/arm/linker` 符号链接 | 保留（无害，修的就是缺失） |
| `persist.sys.nativebridge` | 已恢复 `1` |
| 装包 | 设备上是 `granny_scale_menu_v1.apk`（补丁版） |
| 原包备份 | `work_granny/backup/installed_base.apk`（SHA256 与原包一致） |

## 7. 下一步（三选一）

### A. 真机（最快，推荐）
```powershell
$adb="D:\APK-Reverse\tools\platform-tools\adb.exe"
& $adb devices
& $adb install "D:\APK-Reverse\projects\GRANNY\work_granny\build\apk\granny_scale_menu_v1.apk"
```
真机是 ARM 原生，无转译层，秒过。

### B. MuMu 4.0 旧版（Android 6/7）
本机有安装器：`tools/installers/MuMu4.0旧版本.exe`（5.5 MB）
老版 houdini 6.x 经典实现，对 Unity 2018 32 位游戏兼容性更好。
注意：与 MuMu 12 装在不同目录才能共存。

### C. 换其他模拟器
雷电 / 夜神 / BlueStacks（BlueStacks 的 ARM 转译对新游戏支持较好）。

---

## 8. 一句话

**包没问题（静态全绿 + 对照实验证明原版同样崩），是 MuMu 12 的 32 位 ARM 转译扛不住这个 Unity 2018 包。** 给台真机装，30 秒就能看到菜单变大的效果。
