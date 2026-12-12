#!/usr/bin/env pwsh
# Rebuild the modded FNAF++ APK: ECJ javac -> d8 dex -> zip surgery -> zipalign -> apksigner
# Usage: build_all.ps1 -Tag v10 -SrcApk "D:\path\to\original.apk"
# NOTE: keep this file ASCII-only. Windows PowerShell 5.1 mis-decodes UTF-8 CJK
#       and the script fails to parse; pass CJK paths via parameters instead.
param(
    [string]$Tag = "v10",
    [string]$SrcApk = ""
)
$ErrorActionPreference = "Stop"
$root = "D:\APK-Reverse\projects\FNAF++\work_fnaf"
$java = "D:\APK-Reverse\tools\jre\jdk-21.0.4+7-jre\bin\java.exe"
$env:JAVA_HOME = "D:\APK-Reverse\tools\jre\jdk-21.0.4+7-jre"
$aj = "D:\APK-Reverse\tools\_unified\jars\android.jar"
$bt = "D:\APK-Reverse\tools\build-tools-win\android-14"
$ecj = "$root\toolchain\ecj-3.33.0.jar"

if (-not $SrcApk) { throw "missing -SrcApk (original APK path, may contain CJK)" }
if (-not (Test-Path $SrcApk)) { throw "original APK not found: $SrcApk" }

if (-not (Test-Path $ecj)) {
    Write-Host "      ecj missing, downloading 3 MB ..."
    New-Item -ItemType Directory -Path "$root\toolchain" -Force | Out-Null
    Invoke-WebRequest -Uri "https://repo1.maven.org/maven2/org/eclipse/jdt/ecj/3.33.0/ecj-3.33.0.jar" -OutFile $ecj -UseBasicParsing
}

Write-Host "[1/6] clean"
Remove-Item -Recurse -Force "$root\build\classes" -ErrorAction SilentlyContinue
New-Item -ItemType Directory -Path "$root\build\classes" -Force | Out-Null

Write-Host "[2/6] compile"
$srcs = Get-ChildItem "$root\src" -Recurse -Filter *.java | ForEach-Object { $_.FullName }
& $java -jar $ecj -source 1.8 -target 1.8 -nowarn -bootclasspath $aj -d "$root\build\classes" @srcs
if ($LASTEXITCODE -ne 0) { throw "ecj failed" }

Write-Host "[3/6] d8"
Remove-Item -Recurse -Force "$root\build\dex" -ErrorAction SilentlyContinue
New-Item -ItemType Directory -Path "$root\build\dex" -Force | Out-Null
$cls = Get-ChildItem -Recurse "$root\build\classes" -Filter *.class | ForEach-Object { $_.FullName }
& "$bt\d8.bat" --min-api 21 --lib $aj --output "$root\build\dex" @cls
if ($LASTEXITCODE -ne 0) { throw "d8 failed" }
$dex = "$root\build\dex\classes.dex"
Write-Host ("      dex = {0} bytes" -f (Get-Item $dex).Length)

Write-Host "[4/6] zip surgery"
$tmpApk = "$root\build\_src.apk"
Copy-Item $SrcApk $tmpApk -Force
$unsigned = "$root\build\fnaf_mod_${Tag}_unsigned.apk"
python "$root\build_apk.py" $tmpApk $dex $unsigned | Select-Object -Last 4
Remove-Item $tmpApk -Force -ErrorAction SilentlyContinue
if (-not (Test-Path $unsigned)) { throw "zip surgery produced nothing: $unsigned" }

Write-Host "[5/6] zipalign"
$aligned = "$root\build\fnaf_mod_${Tag}_aligned.apk"
& "$bt\zipalign.exe" -f -p 4 $unsigned $aligned
if ($LASTEXITCODE -ne 0) { throw "zipalign failed" }

Write-Host "[6/6] sign"
$signed = "$root\build\fnaf_mod_${Tag}_signed.apk"
Copy-Item $aligned $signed -Force
# password comes from env only (AGENTS.md 6); script keeps a placeholder
$ksPass = if ($env:FNAF_KEYSTORE_PASS) { $env:FNAF_KEYSTORE_PASS } else { "CHANGE_ME" }
& "$bt\apksigner.bat" sign --ks "$root\keys\fnaf_test.keystore" --ks-pass "pass:$ksPass" `
    --key-pass "pass:$ksPass" --ks-key-alias fnaf `
    --v1-signing-enabled true --v2-signing-enabled true --v3-signing-enabled true $signed
if ($LASTEXITCODE -ne 0) { throw "apksigner failed" }
& "$bt\apksigner.bat" verify --print-certs $signed | Select-Object -First 3

Get-ChildItem "$root\build" -Filter "fnaf_mod_${Tag}_*" | Select-Object Name, Length
Write-Host "DONE -> $signed"
