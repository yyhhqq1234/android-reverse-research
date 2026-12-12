"""Derive the CParam type -> (class, payload byte size) table from Fusion runtime smali.

Fusion .ccn event records:
  condition: short + int code + short evtOi + short evtOiList + byte evtFlags
             + byte evtFlags2 + byte evtNParams + byte evtDefType + short evtIdentifier
             + evtNParams * CParam
  param:     short id + short type + payload(type specific)

The param type -> class mapping lives in Params/CParam.create's packed-switch,
and each class's payload layout lives in its load() method.
"""
import json
import os
import re

SMALI = r"D:\APK-Reverse\projects\FNAF++\work_fnaf\apktool_out\smali"
PARAMS = os.path.join(SMALI, "Params")

READ_SIZES = {
    "readByte": 1,
    "readUnsignedByte": 1,
    "readAShort": 2,
    "readAInt": 4,
    "readALong": 8,
    "readDouble": 8,
    "readFloat": 4,
}


def class_of_label(text, label):
    """Return PARAM class instantiated in the pswitch branch `label`."""
    idx = text.find(label + "\n")
    if idx < 0:
        idx = text.find(label)
    if idx < 0:
        return None
    window = text[idx:idx + 900]
    # stop at next pswitch label
    m = re.search(r"\n\s*:pswitch_\w+", window[10:])
    if m:
        window = window[: 10 + m.start()]
    mm = re.search(r"new-instance [vp]\d+, LParams/(\w+);", window)
    return mm.group(1) if mm else None


def type_map():
    src = open(os.path.join(PARAMS, "CParam.smali"), encoding="utf-8").read()
    start = src.find(".packed-switch 0x1")
    end = src.find(".end packed-switch", start)
    block = src[start:end]
    labels = re.findall(r":pswitch_(\w+)", block)
    mapping = {}
    for i, lab in enumerate(labels):
        t = i + 1  # packed-switch starts at 0x1
        cls = class_of_label(src, ":pswitch_" + lab)
        if cls:
            mapping[t] = cls
    return mapping


def load_body(path):
    src = open(path, encoding="utf-8").read()
    m = re.search(r"\.method public load\(LApplication/CRunApp;\)V(.*?)\.end method", src, re.S)
    if not m:
        m = re.search(r"\.method public load\(LApplication/CRunApp;LServices/CFile;\)V(.*?)\.end method", src, re.S)
    return m.group(1) if m else ""


def payload_size(cls, depth=0):
    """Sum the bytes a PARAM_<cls>.load() consumes after the 4-byte header."""
    if depth > 4:
        return ("var", [])
    body = load_body(os.path.join(PARAMS, cls + ".smali"))
    if not body:
        return ("var", [])
    size = 0
    notes = []
    for line in body.splitlines():
        line = line.strip()
        m = re.search(r"LServices/CFile;->(\w+)\(", line)
        if m:
            name = m.group(1)
            if name == "readString" or name == "readCString":
                notes.append(name)
                size = None
            elif name in READ_SIZES and size is not None:
                size += READ_SIZES[name]
            continue
        m = re.search(r"LParams/(\w+);->load\(LApplication/CRunApp;LServices/CFile;\)V", line)
        if m and m.group(1) != cls:
            sub, subnotes = payload_size(m.group(1), depth + 1)
            notes.extend(subnotes)
            if sub is None or size is None:
                size = None
            else:
                size += sub
    return (size, notes)


def main():
    tm = type_map()
    out = {}
    print("param type -> class -> payload bytes")
    for t in sorted(tm):
        cls = tm[t]
        size, notes = payload_size(cls)
        out[t] = {"class": cls, "size": size, "notes": notes}
        print("  type=0x%02x %-22s payload=%s %s" % (t, cls, size, notes or ""))
    dst = os.path.join(os.path.dirname(SMALI), "..", "param_schema.json")
    with open(dst, "w", encoding="utf-8") as f:
        json.dump(out, f, indent=1)
    print("written", os.path.abspath(dst))


if __name__ == "__main__":
    main()
