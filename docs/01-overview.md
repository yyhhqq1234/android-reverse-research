# 01 总览 — 安卓逆向项目集

> 根目录：`D:\APK-Reverse`（Windows，含中文路径）· 分支 `main` · 复核：2026-12-12

## 是什么

Android 逆向 + 改包研究的工作区。**9 个项目**共用一套工具链：5 个已完结封存、4 条活跃开发线。
公开仓库只收文本产物——文档、自研脚本、反编译/解包树，单文件 ≤ 2 MB。

- 公开仓库：<https://github.com/yyhhqq1234/android-reverse-research>（PUBLIC，`main`，MIT 仅自研文档/脚本）
- 当前入库：438 个文件 / 37 篇 markdown（活跃线工作区在本机，未入库）

## 给谁用

本机操作者 + 协作 Agent。读序固定：`AGENTS.md`（协议与边界）→ `CLAUDE.md`（命令与坑位）→ 本文件集 → 子项目报告。

## 项目矩阵

| 项目 | 目标包 | 技术面 | 状态 |
|---|---|---|---|
| DickCat | `com.DickCat.chat` 3.0.3 | Flutter AOT + 腾讯云 IM | 🔧 活跃 |
| DZMM | `com.dzmm.app` 1.1.5 | Kotlin/Java + WebView 壳 + ECDSA 域名清单 | 🔧 活跃 |
| TXBM | `com.pinkcore.tkfm.erolabt.offline.growth` 修复2.0 | Unity IL2CPP + 爱加密 AppGuard | 🔧 活跃 |
| FNAF++ | `com.lostpawplay.fnafplusfanmade` 1.0 | Java + libGDX + 内嵌 mod 插件框架 | 🆕 新接 |
| BREM | 别惹恶魔 | smali 改包 | ✅ 完结 |
| GRANNY | `com.dvloper.granny.clone` 1.7.0 | Unity Mono + dnlib 改 IL | ✅ 完结 |
| NECR | Necromancer | Unity IL2CPP + 360 DynCryptor | ✅ 完结封存 |
| SUBR | `com.pro.game.FreeSurvivalUnknownBattle` | 自研 IL2CPP 靶标 + JNI 链 | ✅ 完结封存 |
| WZRY | 王者荣耀 离线测试版 | Unity Mono + `libGameCore.so` | ✅ 完结 |

## 现状完成度（可验证的部分）

**完结线（成品在手，禁改）**

- BREM：`projects/BREM/别惹恶魔_无冷却无消耗_安卓16_最终版.apk`（21,433,707 B，v1+v2+v3，已 zipalign）；
  原包 21,442,058 B SHA-256 `A5A03A16…` 未动。
- GRANNY：`work_granny/build/apk/granny_scale_v3_20x.apk`（127,045,029 B，v1+v2+v3）；K80 Pro / Android 16 实测。
- NECR：`work_necr/release_stable` v19（P1 金币 9999 / P2 钻石 ×1024 / P3 IAP 绕过 / P4 文本等长替换）。
- SUBR：`esp_mod/` 改包链闭环（native → zip surgery → zipalign → apksigner → 装机）。
- WZRY：`_unpacked/build/wzry-v45.apk`（2,141,000,031 B）为唯一基线。

**活跃线（正在推进）**

- DickCat：静态报告 + MITM 全链（hosts/CA/DNAT 持久化）+ CDK/GIFT/积分来源还原；角色卡文档线到 V2.14。
- DZMM：壳层（ECDSA 清单 + 44 域名池 + 节点选路 + Cookie 迁移）与 Web 前端（tRPC/SSE 扣费、角色卡 V3）双报告。
- TXBM：加固面已破（明文 so + 明文 metadata），自研 dumper 出 13,976 类 / 65,260 字段 / 103,882 方法；菜单 v1 实测生效。
- FNAF++：初勘完成（指纹 / 体积构成 / 引擎 / 内嵌插件框架 / 加密面试探），下一步解 `mod_config`。

## 不在这里的东西

- `projects/DWRG/`（第五人格）已移除，只在 `CLEANUP-20261201.md` 留档。
- 任何 APK / SO / DEX / 密钥 / 素材：本机留存，永不入库。
