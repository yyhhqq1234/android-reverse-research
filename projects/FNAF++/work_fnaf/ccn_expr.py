"""Decode Fusion expression parameters (thresholds) for chosen OIs.

Layout (CTFAK Expression.cs / ExpressionParameter.cs):
  ExpressionParameter : int16 comparaison, then Expression... until (ObjectType==0 && Num==0)
  Expression          : int16 objectType, int16 num, if both 0 -> end
                        int16 size, then payload, seek(start + size)
      objectType == System(-1):
          num 0  -> LongExp      : int32 literal
          num 3  -> StringExp    : universal string
          num 23 -> DoubleExp    : double + float
          num 24 / 50 -> GlobalCommon : int32 pad + int32 value
      objectType >= 2 or == -7:
          uint16 objectInfo, int16 objectInfoList
          num 16/19 -> ExtensionExp : int16
          else -> int32
  comparaison: 0 '==' 1 '!=' 2 '<=' 3 '<' 4 '>=' 5 '>'
"""
import json
import os
import re
import struct
import sys

BASE = r"D:\APK-Reverse\projects\FNAF++\work_fnaf"
DUMP = os.path.join(BASE, "notes", "dump_night_a.txt")
EVENTS = os.path.join(BASE, "events_night.json")

CMP = {0: "==", 1: "!=", 2: "<=", 3: "<", 4: ">=", 5: ">"}
SYSTEM = -1


def load_names():
    names = {}
    for line in open(DUMP, encoding="utf-8", errors="ignore"):
        if line.startswith("OBJ"):
            m = re.search(r"idx=(\d+) name=(.*?) cls=(\S+)", line)
            if m:
                names[int(m.group(1))] = m.group(2)
    return names


def read_yuniversal(b, p):
    """Fusion universal string: byte len (0xFF => unicode marker) etc."""
    if p >= len(b):
        return "", p
    n = b[p]
    p += 1
    if n == 0xFF:
        return "<unicode>", p
    s = b[p:p + n]
    return s.decode("latin1", "replace"), p + n


def decode_expr_param(hx, names):
    b = bytes.fromhex(hx)
    p = 0
    out = {"cmp": None, "items": []}
    if len(b) < 2:
        return out
    out["cmp"] = struct.unpack_from("<h", b, 0)[0]
    p = 2
    while p + 4 <= len(b):
        ot, num = struct.unpack_from("<hh", b, p)
        p += 4
        if ot == 0 and num == 0:
            break
        if p + 2 > len(b):
            break
        size = struct.unpack_from("<h", b, p)[0]
        p += 2
        end = p + size - 6
        if end > len(b):
            end = len(b)
        payload = b[p:end]
        item = {"ot": ot, "num": num}
        if ot == SYSTEM:
            if num == 0:
                item["kind"] = "literal"
                item["value"] = struct.unpack_from("<i", payload, 0)[0] if len(payload) >= 4 else None
            elif num == 23:
                item["kind"] = "double"
                item["value"] = struct.unpack_from("<d", payload, 0)[0] if len(payload) >= 8 else None
            elif num in (24, 50):
                item["kind"] = "global"
                item["value"] = struct.unpack_from("<i", payload, 4)[0] if len(payload) >= 8 else None
            else:
                item["kind"] = "sys%d" % num
                item["raw"] = payload.hex()
        else:
            if len(payload) >= 4:
                oi, oil = struct.unpack_from("<Hh", payload, 0)
                item["oi"] = oi
                item["oiList"] = oil
                item["kind"] = "object"
                item["name"] = names.get(oi, "?")
                rest = payload[4:]
                if num in (16, 19) and len(rest) >= 2:
                    item["sub"] = struct.unpack_from("<h", rest, 0)[0]
                elif len(rest) >= 4:
                    item["sub"] = struct.unpack_from("<i", rest, 0)[0]
            else:
                item["kind"] = "objraw"
                item["raw"] = payload.hex()
        out["items"].append(item)
        p = end
    return out


def describe(items, names):
    parts = []
    for it in items:
        if it["kind"] == "literal":
            parts.append(str(it.get("value")))
        elif it["kind"] == "double":
            parts.append(str(it.get("value")))
        elif it["kind"] == "global":
            parts.append("G[%s]" % it.get("value"))
        elif it["kind"] == "object":
            s = "%s" % it.get("name")
            if "sub" in it:
                s += ".av%d" % it["sub"] if it["num"] not in (16, 19) else "(ext)"
            parts.append(s)
        else:
            parts.append(it.get("kind", "?"))
    return " ".join(parts) if parts else "?"


def main():
    names = load_names()
    groups = json.load(open(EVENTS, encoding="utf-8"))
    want = {int(a) for a in sys.argv[1:]} or {94}
    for gi, g in enumerate(groups):
        hits = [c for c in g["conds"] if c["objectInfo"] in want and c["objectType"] != -1]
        hits += [a for a in g["acts"] if a["objectInfo"] in want and a["objectType"] != -1]
        if not hits:
            continue
        print("group %d  line=%d" % (gi, g["line"]))
        for c in g["conds"]:
            tag = ">>" if c["objectInfo"] in want and c["objectType"] != -1 else "  "
            extra = ""
            for p in c["params"]:
                if p["code"] in (15, 22, 23, 27, 28, 45, 46, 52, 53, 54, 59, 62):
                    d = decode_expr_param(p["raw"], names)
                    extra = "  [%s %s]" % (CMP.get(d["cmp"], d["cmp"]), describe(d["items"], names))
            print("   %s C num=%-4d oi=%-3d %-16s%s"
                  % (tag, c["num"], c["objectInfo"], names.get(c["objectInfo"], "?"), extra))
        for a in g["acts"]:
            tag = ">>" if a["objectInfo"] in want and a["objectType"] != -1 else "  "
            extra = ""
            for p in a["params"]:
                if p["code"] in (15, 22, 23, 27, 28, 45, 46, 52, 53, 54, 59, 62):
                    d = decode_expr_param(p["raw"], names)
                    extra = "  = %s" % describe(d["items"], names)
                elif p["code"] == 50 and len(p["raw"]) >= 4:
                    extra += "  av=%d" % struct.unpack_from("<h", bytes.fromhex(p["raw"]), 0)[0]
            print("   %s A num=%-4d oi=%-3d %-16s%s"
                  % (tag, a["num"], a["objectInfo"], names.get(a["objectInfo"], "?"), extra))


if __name__ == "__main__":
    main()
