#!/usr/bin/env pwsh
# Rebuild the modded FNAF++ APK: ECJ javac -> d8 dex -> zip surgery -> zipalign -> apksigner
param(
    [string]$Tag = "v2"
)
$ErrorActionPreference = "Stop"
$root = "D:\APK-Reverse\projects\FNAF++\work_fnaf"
$java = "D:\APK-Reverse\tools\jre\jdk-21.0.4+7-jre\bin\java.exe"
$env:JAVA_HOME = "D:\APK-Reverse\tools\jre\jdk-21.0.4+7-jre"
$aj = "D:\APK-Reverse\tools\_unified\jars\android.jar"
$bt = "D:\APK-Reverse\tools\build-tools-win\android-14"
$ecj = "$root\toolchain\ecj-3.33.0.jar"
if (-not (Test-Path $ecj)) {
    Write-Host "      ecj 缺失，重新下载 3 MB ..."
    New-Item -ItemType Directory -Path "$root\toolchain" -Force | Out-Null
    Invoke-WebRequest -Uri "https://repo1.maven.org/maven2/org/eclipse/jdt/ecj/3.33.0/ecj-3.33.0.jar" -OutFile $ecj -UseBasicParsing
}

Write-Host "[1/6] clean"
Remove-Item -Recurse -Force "$root\build\classes" -ErrorAction SilentlyContinue
New-Item -ItemType Directory -Path "$root\build\classes" -Force | Out-Null

Write-Host "[2/6] compile"
$srcs = Get-ChildItem "$root\src" -Recurse -Filter *.java | ForEach-Object { $_.FullName }
& $java -jar $ecj -source 1.8 -target 1.8 -nowarn -bootclasspath $aj -d "$root\build\classes" @srcs
if ($LASTEXITCODE -ne 0) { throw "javac/ecj failed" }

Write-Host "[3/6] d8"
Remove-Item -Recurse -Force "$root\build\dex" -ErrorAction SilentlyContinue
New-Item -ItemType Directory -Path "$root\build\dex" -Force | Out-Null
$cls = Get-ChildItem -Recurse "$root\build\classes" -Filter *.class | ForEach-Object { $_.FullName }
& "$bt\d8.bat" --min-api 21 --lib $aj --output "$root\build\dex" @cls
if ($LASTEXITCODE -ne 0) { throw "d8 failed" }
$dex = "$root\build\dex\classes.dex"
Write-Host ("      dex = {0} bytes" -f (Get-Item $dex).Length)

Write-Host "[4/6] zip surgery"
$unsigned = "$root\build\fnaf_mod_${Tag}_unsigned.apk"
python "$root\build_apk.py" "D:\APK-Reverse\.tmp\fnaf.apk" $dex $unsigned | Select-Object -Last 4

Write-Host "[5/6] zipalign"
$aligned = "$root\build\fnaf_mod_${Tag}_aligned.apk"
& "$bt\zipalign.exe" -f -p 4 $unsigned $aligned
if ($LASTEXITCODE -ne 0) { throw "zipalign failed" }

Write-Host "[6/6] sign"
$signed = "$root\build\fnaf_mod_${Tag}_signed.apk"
Copy-Item $aligned $signed -Force
# 口令一律走环境变量，脚本里只留占位（AGENTS.md §6）
$ksPass = if ($env:FNAF_KEYSTORE_PASS) { $env:FNAF_KEYSTORE_PASS } else { "CHANGE_ME" }
& "$bt\apksigner.bat" sign --ks "$root\keys\fnaf_test.keystore" --ks-pass "pass:$ksPass" `
    --key-pass "pass:$ksPass" --ks-key-alias fnaf `
    --v1-signing-enabled true --v2-signing-enabled true --v3-signing-enabled true $signed
if ($LASTEXITCODE -ne 0) { throw "apksigner failed" }
& "$bt\apksigner.bat" verify --print-certs $signed | Select-Object -First 3

Get-ChildItem "$root\build" -Filter "fnaf_mod_${Tag}_*" | Select-Object Name, Length
Write-Host "DONE -> $signed"
