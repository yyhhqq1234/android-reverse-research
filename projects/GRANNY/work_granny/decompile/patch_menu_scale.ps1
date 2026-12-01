param(
    [string]$In  = "D:\APK-Reverse\projects\GRANNY\work_granny\build\Assembly-CSharp.orig.dll",
    [string]$Out = "D:\APK-Reverse\projects\GRANNY\work_granny\build\Assembly-CSharp.patched.dll",
    [single]$Scale = 1.6,
    [single]$Step  = 0.25
)
$ErrorActionPreference = "Stop"
Add-Type -Path "D:\APK-Reverse\vendor\dnlib\pkg\lib\net45\dnlib.dll"
$E = [dnlib.DotNet.Emit.OpCodes]

$mod  = [dnlib.DotNet.ModuleDefMD]::Load($In)
try {
    $menu  = $mod.Find("Menu", $false)
    $field = $menu.FindField("menuScale")
    $set   = $menu.FindMethod("SetScale")

    # 收集 Menu 及其全部嵌套类型
    $all = New-Object System.Collections.ArrayList
    [void]$all.Add($menu)
    $i = 0
    while ($i -lt $all.Count) {
        foreach ($nt in $all[$i].NestedTypes) { [void]$all.Add($nt) }
        $i++
    }
    Write-Host ("types scanned: {0}" -f $all.Count)

    $patched = 0
    foreach ($t in $all) {
        foreach ($m in $t.Methods) {
            if (-not $m.HasBody) { continue }
            $ins = $m.Body.Instructions
            for ($k = 0; $k -lt $ins.Count - 1; $k++) {
                if ($ins[$k].OpCode.Code -ne [dnlib.DotNet.Emit.Code]::Ldc_R4) { continue }
                if ($ins[$k+1].OpCode.Code -ne [dnlib.DotNet.Emit.Code]::Stsfld) { continue }
                if ($ins[$k+1].Operand -ne $field) { continue }
                $v = [single]$ins[$k].Operand
                if ($v -eq [single]1.0) {
                    $ins[$k].Operand = [single]$Scale
                    $m.Body.OptimizeMacros()
                    Write-Host ("  menuScale: {0}::{1} @{2} 1 -> {3}" -f $t.Name, $m.Name, $ins[$k].Offset.ToString('X4'), $Scale)
                    $patched++
                }
                else {
                    Write-Host ("  skip    : {0}::{1} @{2} value={3}" -f $t.Name, $m.Name, $ins[$k].Offset.ToString('X4'), $v)
                }
            }
        }
    }
    Write-Host "menuScale assignments patched: $patched"

    # + / - 步进
    $steps = 0
    foreach ($m in $menu.Methods) {
        if (-not $m.HasBody) { continue }
        $ins = $m.Body.Instructions
        for ($k = 0; $k -lt $ins.Count; $k++) {
            if ($ins[$k].OpCode.Code -eq [dnlib.DotNet.Emit.Code]::Ldc_R4 -and [single]$ins[$k].Operand -eq [single]0.1) {
                $ins[$k].Operand = [single]$Step
                $m.Body.OptimizeMacros()
                Write-Host ("  step: {0} 0.1 -> {1}" -f $m.Name, $Step)
                $steps++
            }
        }
    }
    Write-Host "step increments patched: $steps"

    # Awake 注入
    $aw = $menu.FindMethod("Awake")
    $ai = $aw.Body.Instructions
    $at = -1
    for ($k = 0; $k -lt $ai.Count - 1; $k++) {
        if ($ai[$k].OpCode.Code -eq [dnlib.DotNet.Emit.Code]::Ldarg_0 -and
            $ai[$k+1].OpCode.Code -eq [dnlib.DotNet.Emit.Code]::Call -and
            $ai[$k+1].Operand.Name -eq "DrawPage") { $at = $k; break }
    }
    if ($at -lt 0) { throw "Awake: DrawPage call not found" }
    $seq = @(
        [dnlib.DotNet.Emit.Instruction]::Create($E::Ldarg_0),
        [dnlib.DotNet.Emit.Instruction]::Create($E::Ldc_R4, [single]$Scale),
        [dnlib.DotNet.Emit.Instruction]::Create($E::Stsfld, $field),
        [dnlib.DotNet.Emit.Instruction]::Create($E::Ldarg_0),
        [dnlib.DotNet.Emit.Instruction]::Create($E::Ldsfld, $field),
        [dnlib.DotNet.Emit.Instruction]::Create($E::Call, $set)
    )
    for ($k = 0; $k -lt $seq.Count; $k++) { [void]$ai.Insert($at + $k, $seq[$k]) }
    $aw.Body.OptimizeMacros()
    Write-Host "  Awake: SetScale injected"

    $mod.Write($Out)
    Write-Host ("written: {0} ({1} bytes)" -f $Out, (Get-Item $Out).Length)
}
finally { $mod.Dispose() }
