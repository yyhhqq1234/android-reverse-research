# 03 用法 — 安装/启动/常用命令（本机实测）

> 路径含中文一律双引号包裹；aapt/aapt2/apksigner 遇中文路径会报 `Illegal byte sequence`，先拷到 `.tmp/`（ASCII）再跑，用完即删。

## 0. 环境前置

```powershell
$env:JAVA_HOME = "D:\APK-Reverse\tools\jre\jdk-21.0.4+7-jre"   # apksigner / apktool 都依赖
$adb = "D:\APK-Reverse\tools\platform-tools\adb.exe"
$bt  = "D:\APK-Reverse\tools\build-tools-win\android-14"
```

## 1. 设备（MuMu 12）

```powershell
& $adb connect 127.0.0.1:16384
& $adb -s 127.0.0.1:16384 root
& $adb devices            # 预期：127.0.0.1:16384  device
& $adb -s 127.0.0.1:16384 shell id    # 预期：uid=0(root)
```

坑：`adb start-server` 若报 `cannot open …\Temp\adb.log: Permission denied`，先把 `$env:TMP=$env:TEMP='D:\APK-Reverse\.tmp'` 再起。
坑：MuMu 上 `su -c '…'` 会 `Permission denied`，一律用 `adb root` 后的 shell，不要套 `su`。

## 2. 包指纹（不改包就看这些）

```powershell
# 中文路径必须先中转
Copy-Item "<APK>" "D:\APK-Reverse\.tmp\t.apk" -Force
& "$bt\aapt.exe"   dump badging "D:\APK-Reverse\.tmp\t.apk" | Select-Object -First 12
& "$bt\apksigner.bat" verify --print-certs "D:\APK-Reverse\.tmp\t.apk"
Get-FileHash -Algorithm SHA256 -LiteralPath "D:\APK-Reverse\.tmp\t.apk"
Remove-Item "D:\APK-Reverse\.tmp\t.apk" -Force
```

## 3. 反编译 / 回编

```powershell
# apktool 3.0.3（实际位置：tools/_unified/jars/apktool.jar）
java -jar "D:\APK-Reverse\tools\_unified\jars\apktool.jar" d "<APK>" -o "<OUT_DIR>"
java -jar "D:\APK-Reverse\tools\_unified\jars\apktool.jar" b "<SRC_DIR>" -o "<OUT_APK>"

# jadx 1.5.0
& "D:\APK-Reverse\tools\jadx\bin\jadx.bat" -d "<JADX_OUT>" --no-res "<APK>"
```

## 4. 签名对齐链（固定顺序，反了必装不上）

```powershell
& "$bt\zipalign.exe" -f 4 in.apk aligned.apk
& "$bt\apksigner.bat" sign --ks <keystore> --ks-pass env:NECR_KEYSTORE_PASS `
    --v1-signing-enabled true --v2-signing-enabled true --out signed.apk aligned.apk
& "$bt\apksigner.bat" verify --verbose signed.apk
```

targetSdk ≥ 30 的包 v1-only 装不上，必须带 v2/v3；`apksigner` 不覆盖 EOCD 注释（64 KB 自由空间可用）。

## 5. 装包

```powershell
& $adb -s 127.0.0.1:16384 install -r "<SIGNED_APK>"
& $adb -s 127.0.0.1:16384 shell "pm dump <PKG> | grep primaryCpuAbi"   # 位数必须核对
& $adb -s 127.0.0.1:16384 install --abi arm64-v8a -r "<APK>"           # 需要强 64 位时
```

坑：默认会装成 `armeabi-v7a`，arm64 偏移全废；先 `pm uninstall` 再 `install --abi arm64-v8a`。

## 6. 活跃线专用

```powershell
# FNAF++：初勘（报告已存 projects/FNAF++/FNAF_初勘报告.md）
Copy-Item "D:\APK-Reverse\projects\FNAF++\玩具熊的五夜后宫（高清加强版）_1.0.apk" "D:\APK-Reverse\.tmp\fnaf.apk" -Force
& "$bt\aapt.exe" dump badging "D:\APK-Reverse\.tmp\fnaf.apk"
& "$bt\apksigner.bat" verify --print-certs "D:\APK-Reverse\.tmp\fnaf.apk"

# TXBM：成品复核 + 装机
Get-ChildItem "D:\APK-Reverse\projects\TXBM\work_txbm\build" | Select-Object Name,Length
& $adb -s 127.0.0.1:16384 install -r "D:\APK-Reverse\projects\TXBM\work_txbm\build\txbm_menu_signed.apk"

# DickCat：Flutter AOT 提取
python "D:\APK-Reverse\projects\DickCat\work_dickcat\unpack_libapp.py"
```

## 7. CE / 内存（接法A，全局脚本）

```powershell
powershell -ExecutionPolicy Bypass -File "D:\APK-Reverse\tools\connect-ceserver.ps1" `
  -CeserverBin "D:\APK-Reverse\tools\installers\ceserver75\ceserver_x86_64"
# 末端验活：127.0.0.1:52734
```

## 8. frida

```powershell
python -m frida --version          # 本机 17.18.0（frida-tools 14.10.4）
& $adb push "D:\APK-Reverse\projects\TXBM\work_txbm\tools\frida-server-x86_64" /data/local/tmp/fs
& $adb shell "chmod 755 /data/local/tmp/fs; /data/local/tmp/fs &"
```

版本必须 PC == server（17.18.0）。TXBM 例外：Houdini 下 arm64 server 段错误、x64 agent 注不进，只能重打包。

## 9. 校验脚本

```powershell
python "D:\APK-Reverse\tools\_unified\scripts\g1_gate.py" "<dir>"      # ELF/metadata/dex 自检
python "D:\APK-Reverse\tools\_unified\scripts\axml_dump.py" "<file>"   # 二进制 AndroidManifest 解码
python -m py_compile "<script>.py"                                     # 语法门，退出 0
```
