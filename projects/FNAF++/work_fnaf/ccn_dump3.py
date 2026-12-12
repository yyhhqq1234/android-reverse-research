"""Dump Fusion .ccn event groups using the layout from CTFAK's Events.cs.

Reference (CTFAK2.0, Core/CTFAK.Core/CCN/Chunks/Frame/Events/Events.cs):

  EventGroup.Read : int16 size(negative) u8 nCond u8 nAct u16 flags
                    [build>=284 && !mfa] int16 line int32 isRestricted int32 restrictCpt
                    conditions... actions...
                    seek(currentPosition + -size)          # size is stored negative

  Condition.Read  : u16 size i16 objectType i16 num u16 objectInfo i16 objectInfoList
                    i8 flags i8 otherFlags u8 nParams u8 defType i16 identifier
                    params... seek(currentPosition + size)

  Action.Read     : u16 size i16 objectType i16 num u16 objectInfo i16 objectInfoList
                    i8 flags i8 otherFlags u8 nParams u8 defType
                    params...   (no identifier)

  Parameter.Read  : i16 size i16 code payload seek(currentPosition + size)
"""
import json
import os
import struct

BASE = r"D:\APK-Reverse\projects\FNAF++\work_fnaf"
CCN = os.path.join(BASE, "build", "application.ccn")
d = open(CCN, "rb").read()

u8 = lambda o: d[o]
i8 = lambda o: struct.unpack_from("<b", d, o)[0]
i16 = lambda o: struct.unpack_from("<h", d, o)[0]
u16 = lambda o: struct.unpack_from("<H", d, o)[0]
i32 = lambda o: struct.unpack_from("<i", d, o)[0]

# parameter code -> payload kind (from CTFAK Parameter.LoadParameter)
CODE_MAP = {
    1: "object", 2: "time", 42: "time",
    3: "short", 4: "short", 10: "short", 11: "short", 12: "short", 17: "short",
    26: "short", 31: "short", 43: "short", 57: "short", 58: "short", 60: "short", 61: "short",
    5: "int", 25: "int", 29: "int", 34: "int", 48: "int", 56: "int", 67: "int", 70: "int",
    6: "sample", 7: "sample", 35: "sample", 36: "sample",
    9: "create", 21: "create", 13: "every", 14: "key", 44: "key",
    15: "expr", 22: "expr", 23: "expr", 27: "expr", 28: "expr", 45: "expr", 46: "expr",
    52: "expr", 53: "expr", 54: "expr", 59: "expr", 62: "expr",
    16: "position", 18: "shoot", 19: "zone", 24: "colour", 40: "filename", 50: "alterable",
    32: "click", 33: "program", 55: "extension", 38: "group", 39: "grouppointer",
    49: "globalvalue", 41: "string", 64: "string", 47: "twoshorts", 51: "twoshorts",
    68: "multivar", 69: "childevent",
}


def read_param(p):
    start = p
    size = i16(p)
    code = i16(p + 2)
    end = start + size
    if size <= 0 or end > len(d):
        raise ValueError("bad param size %d at %d" % (size, start))
    kind = CODE_MAP.get(code, "?")
    raw = d[start + 4:end]
    return {"at": start, "size": size, "code": code, "kind": kind, "raw": raw.hex()}, end


def read_condition(p):
    start = p
    size = u16(p)
    rec = {
        "at": start,
        "size": size,
        "objectType": i16(p + 2),
        "num": i16(p + 4),
        "objectInfo": u16(p + 6),
        "objectInfoList": i16(p + 8),
        "flags": i8(p + 10),
        "otherFlags": i8(p + 11),
        "nParams": u8(p + 12),
        "defType": u8(p + 13),
        "identifier": i16(p + 14),
        "params": [],
    }
    q = p + 16
    for _ in range(rec["nParams"]):
        prm, q = read_param(q)
        rec["params"].append(prm)
    return rec, start + size


def read_action(p):
    start = p
    size = u16(p)
    rec = {
        "at": start,
        "size": size,
        "objectType": i16(p + 2),
        "num": i16(p + 4),
        "objectInfo": u16(p + 6),
        "objectInfoList": i16(p + 8),
        "flags": i8(p + 10),
        "otherFlags": i8(p + 11),
        "nParams": u8(p + 12),
        "defType": u8(p + 13),
        "params": [],
    }
    q = p + 14
    for _ in range(rec["nParams"]):
        prm, q = read_param(q)
        rec["params"].append(prm)
    return rec, start + size


def read_group(p):
    start = p
    size = i16(p)
    rec = {
        "at": start,
        "size": size,
        "nCond": u8(p + 2),
        "nAct": u8(p + 3),
        "flags": u16(p + 4),
        "line": i16(p + 6),
        "isRestricted": i32(p + 8),
        "restrictCpt": i32(p + 12),
        "conds": [],
        "acts": [],
    }
    q = p + 16
    for _ in range(rec["nCond"]):
        c, q = read_condition(q)
        rec["conds"].append(c)
    for _ in range(rec["nAct"]):
        a, q = read_action(q)
        rec["acts"].append(a)
    return rec, start - size  # size is stored negative


def block_of(max_oi):
    offs = []
    s = 0
    while True:
        i = d.find(b"ER>>", s)
        if i < 0:
            break
        offs.append(i)
        s = i + 1
    for o in offs:
        if u16(o + 6) == max_oi:
            return o
    raise SystemExit("block not found")


def main():
    off = block_of(121)
    p = off + 4 + 2 + 2 + 2 + 34 + 2
    p += 8                      # ERop + int32
    assert d[p:p + 4] == b"ERes"
    p += 12                     # ERes + size + count  (Android: no payload)
    assert d[p:p + 4] == b"ERev", d[p:p + 4]
    size = i32(p + 4)
    # CTFAK, Settings.Android: size += 4; endPosition = Tell() + size; then skip 4 bytes
    size += 4
    end = p + 8 + size
    body = p + 12
    print("night frame block @%d  ERev size=%d body=%d end=%d" % (off, size, body, end))
    groups = []
    q = body
    while q < end:
        g, nq = read_group(q)
        groups.append(g)
        if nq <= q:
            print("  !! no progress at %d" % q)
            break
        q = nq
    print("groups=%d  final pos=%d (expected %d) delta=%d" % (len(groups), q, end, q - end))
    tot_c = sum(len(g["conds"]) for g in groups)
    tot_a = sum(len(g["acts"]) for g in groups)
    print("conditions=%d actions=%d" % (tot_c, tot_a))
    json.dump(groups, open(os.path.join(BASE, "events_night.json"), "w", encoding="utf-8"), indent=1)
    print("written events_night.json")
    for g in groups[:4]:
        print("group @%d line=%d %dc/%da" % (g["at"], g["line"], g["nCond"], g["nAct"]))
        for c in g["conds"]:
            print("   CND num=%d ot=%d oi=%d npar=%d codes=%s"
                  % (c["num"], c["objectType"], c["objectInfo"], c["nParams"], [p["code"] for p in c["params"]]))
        for a in g["acts"][:5]:
            print("   ACT num=%d ot=%d oi=%d npar=%d codes=%s"
                  % (a["num"], a["objectType"], a["objectInfo"], a["nParams"], [p["code"] for p in a["params"]]))


if __name__ == "__main__":
    main()
