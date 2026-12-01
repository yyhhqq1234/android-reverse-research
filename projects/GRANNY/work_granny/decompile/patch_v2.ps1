param(
    [string]$In    = "D:\APK-Reverse\projects\GRANNY\work_granny\build\Assembly-CSharp.orig.dll",
    [string]$Out   = "D:\APK-Reverse\projects\GRANNY\work_granny\build\Assembly-CSharp.v2.dll",
    [single]$Scale = 1.35
)
$ErrorActionPreference = "Stop"
Add-Type -Path "D:\APK-Reverse\vendor\dnlib\pkg\lib\net45\dnlib.dll"
$C = [dnlib.DotNet.Emit.Code]
$E = [dnlib.DotNet.Emit.OpCodes]

$mod = [dnlib.DotNet.ModuleDefMD]::Load($In)
try {
    $menu = $mod.Find("Menu", $false)
    $field = $menu.FindField("menuScale")
    $set = $menu.FindMethod("SetScale")
    $verifiedField = $menu.FindField("verified")

    # ---------- P1: SetScale 里 oButton 不参与缩放 ----------
    $ss = $set.Body.Instructions
    $getOne = $null
    for ($k = 0; $k -lt $ss.Count; $k++) {
        if ($ss[$k].OpCode.Code -eq $C::Call -and $ss[$k].Operand -and $ss[$k].Operand.Name -eq "get_one") {
            $getOne = $ss[$k].Operand
            break
        }
    }
    if (-not $getOne) { throw "Vector3.get_one not found" }
    $p1 = 0
    for ($i = 0; $i -lt $ss.Count - 2; $i++) {
        $isBtn = ($ss[$i].OpCode.Code -eq $C::Ldsfld) -and ($ss[$i].Operand -and $ss[$i].Operand.Name -eq "oButton")
        $isTr = ($ss[$i + 1].OpCode.Code -eq $C::Callvirt) -and ($ss[$i + 1].Operand -and $ss[$i + 1].Operand.Name -eq "get_transform")
        $isLoc = ($ss[$i + 2].OpCode.Code -eq $C::Ldloc_0)
        if ($isBtn -and $isTr -and $isLoc) {
            $ss[$i + 2] = [dnlib.DotNet.Emit.Instruction]::Create($E::Call, $getOne)
            Write-Host "[P1] SetScale: oButton.localScale -> Vector3.one"
            $set.Body.OptimizeMacros()
            $p1++
            break
        }
    }
    if ($p1 -eq 0) { throw "P1 pattern not found" }

    # ---------- P2: menuScale 常量 1f -> Scale（含嵌套类型） ----------
    $all = New-Object System.Collections.ArrayList
    [void]$all.Add($menu)
    $q = 0
    while ($q -lt $all.Count) { foreach ($nt in $all[$q].NestedTypes) { [void]$all.Add($nt) }; $q++ }
    $p2 = 0
    foreach ($t in $all) {
        foreach ($m in $t.Methods) {
            if (-not $m.HasBody) { continue }
            $ins = $m.Body.Instructions
            for ($k = 0; $k -lt $ins.Count - 1; $k++) {
                $isLdc = ($ins[$k].OpCode.Code -eq $C::Ldc_R4)
                $isSt = ($ins[$k + 1].OpCode.Code -eq $C::Stsfld) -and ($ins[$k + 1].Operand -eq $field)
                if ($isLdc -and $isSt -and ([single]$ins[$k].Operand -eq [single]1.0)) {
                    $ins[$k].Operand = [single]$Scale
                    $m.Body.OptimizeMacros()
                    Write-Host ("[P2] {0}::{1} menuScale 1 -> {2}" -f $t.Name, $m.Name, $Scale)
                    $p2++
                }
            }
        }
    }
    Write-Host "P2 patched: $p2"

    # ---------- P3: ToggleMenu 开头注入 SetScale(menuScale) ----------
    $tm = $menu.FindMethod("ToggleMenu")
    $ti = $tm.Body.Instructions
    [void]$ti.Insert(0, [dnlib.DotNet.Emit.Instruction]::Create($E::Call, $set))
    [void]$ti.Insert(0, [dnlib.DotNet.Emit.Instruction]::Create($E::Ldsfld, $field))
    [void]$ti.Insert(0, [dnlib.DotNet.Emit.Instruction]::Create($E::Ldarg_0))
    $tm.Body.OptimizeMacros()
    Write-Host "[P3] ToggleMenu: SetScale(menuScale) injected"

    # ---------- P4: ResetVars 跳过 token 页 ----------
    $rv = $menu.FindMethod("ResetVars")
    $ri = $rv.Body.Instructions
    $p4 = 0
    for ($k = 0; $k -lt $ri.Count - 1; $k++) {
        $isLd = ($ri[$k].OpCode.Code -eq $C::Ldsfld) -and ($ri[$k].Operand -eq $verifiedField)
        $isBr = ($ri[$k + 1].OpCode.Code -eq $C::Brtrue) -or ($ri[$k + 1].OpCode.Code -eq $C::Brtrue_S)
        if ($isLd -and $isBr) {
            $ri[$k] = [dnlib.DotNet.Emit.Instruction]::Create($E::Ldc_I4_1)
            Write-Host "[P4] ResetVars: verified => true (menuPage 恒 1, 跳过 token 页)"
            $rv.Body.OptimizeMacros()
            $p4++
            break
        }
    }
    if ($p4 -eq 0) { Write-Host "[P4] WARN: verified pattern not found in ResetVars" }

    $mod.Write($Out)
    Write-Host ("written: {0} ({1} bytes)" -f $Out, (Get-Item $Out).Length)
}
finally { $mod.Dispose() }
