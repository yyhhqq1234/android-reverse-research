param(
    [string]$Dll = "D:\APK-Reverse\projects\GRANNY\work_granny\build\Assembly-CSharp.orig.dll"
)
$ErrorActionPreference = "Stop"
Add-Type -Path "D:\APK-Reverse\vendor\dnlib\pkg\lib\net45\dnlib.dll"
$mod = [dnlib.DotNet.ModuleDefMD]::Load($Dll)
try {
    $menu = $mod.Find("Menu", $false)
    foreach ($n in @("LoadStyle", "SetScale")) {
        $m = $menu.FindMethod($n)
        if ($m) {
            Write-Host "---- $n instr=$($m.Body.Instructions.Count) ----"
            $arr = $m.Body.Instructions
            for ($i = 0; $i -lt $arr.Count; $i++) { "  $($arr[$i].Offset.ToString('X4')): $($arr[$i])" }
        }
    }
    $aw = $menu.FindMethod("Awake")
    Write-Host "---- Awake TAIL ----"
    $a = $aw.Body.Instructions
    for ($i = [Math]::Max(0, $a.Count - 30); $i -lt $a.Count; $i++) { "  $($a[$i].Offset.ToString('X4')): $($a[$i])" }
}
finally { $mod.Dispose() }
