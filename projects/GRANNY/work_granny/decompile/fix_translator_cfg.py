import subprocess, sys, os

ADB = r"D:\APK-Reverse\tools\platform-tools\adb.exe"
SER = "127.0.0.1:16384"
TMP = r"D:\APK-Reverse\projects\GRANNY\work_granny\build\cfg"

def sh(*args):
    return subprocess.run([ADB, "-s", SER] + list(args), capture_output=True, text=True)

os.makedirs(TMP, exist_ok=True)

# ---------- abi-select ----------
remote_abi = "/system/etc/mumu-configs/abi-select-android12.config"
local_abi = os.path.join(TMP, "abi-select.config")
sh("pull", remote_abi, local_abi)

with open(local_abi, "r", encoding="utf-8", errors="replace") as f:
    lines = f.read().splitlines()

# 删掉所有 granny 旧规则
lines = [l for l in lines if "dvloper" not in l.lower() and "GRANNY-clone" not in l]
lines.append(r"com\.dvloper\.granny\.clone.*   arm64-v8a   # GRANNY-clone")
with open(local_abi, "w", encoding="utf-8", newline="\n") as f:
    f.write("\n".join(lines) + "\n")

# ---------- translator ----------
remote_tr = "/system/etc/mumu-configs/translator.config"
local_tr = os.path.join(TMP, "translator.config")
sh("pull", remote_tr, local_tr)

with open(local_tr, "r", encoding="utf-8", errors="replace") as f:
    tl = f.read().splitlines()
tl = [l for l in tl if "dvloper" not in l.lower() and "GRANNY-clone" not in l]
tl.append(r".*dvloper\.granny.*  :12_0_1_y_Netease_ev2:H:arm64:N:1  #GRANNY-clone")
with open(local_tr, "w", encoding="utf-8", newline="\n") as f:
    f.write("\n".join(tl) + "\n")

# ---------- push ----------
sh("shell", "mount -o rw,remount /")
r1 = sh("push", local_abi, remote_abi)
r2 = sh("push", local_tr, remote_tr)
print("push abi:", r1.stdout.strip(), r1.stderr.strip())
print("push translator:", r2.stdout.strip(), r2.stderr.strip())
print(sh("shell", f"tail -1 {remote_abi}").stdout.strip())
print(sh("shell", f"tail -1 {remote_tr}").stdout.strip())
