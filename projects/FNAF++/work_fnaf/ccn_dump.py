"""Dump Fusion .ccn event groups (conditions/actions) using the runtime's own layout.

Layout derived from the runtime smali:
  CEventGroup.create : short len, u8 nCond, u8 nAct, short evgFlags, short evgLine,
                       int evgInhibit, int evgInhibitCpt, then conds then acts
  CCnd.create        : short, int code, short evtOi, short evtOiList, byte evtFlags,
                       byte evtFlags2, byte evtNParams, byte evtDefType, short evtIdentifier,
                       evtNParams * CParam
  CAct.create        : same shape
  CParam.create      : short id, short type, payload(type)
  payload            : fixed per PARAM_* class; EXPRESSION = 2 + token-scan; STRING = NUL-scan
"""
import json
import os
import re
import struct
import sys

BASE = r"D:\APK-Reverse\projects\FNAF++\work_fnaf"
CCN = os.path.join(BASE, "build", "application.ccn")
SMALI = os.path.join(BASE, "apktool_out", "smali")
SCHEMA = os.path.join(BASE, "param_schema.json")

d = open(CCN, "rb").read()


def u16(o):
    return struct.unpack_from("<H", d, o)[0]


def i16(o):
    return struct.unpack_from("<h", d, o)[0]


def u8(o):
    return d[o]


def i32(o):
    return struct.unpack_from("<i", d, o)[0]


# ---------- code -> class name ----------
def switch_map(path, data_label=":sswitch_data_0"):
    src = open(path, encoding="utf-8").read()
    # sparse switch table
    m = re.search(re.escape(data_label) + r".*?\.sparse-switch(.*?)\.end sparse-switch", src, re.S)
    table = {}
    if m:
        for code, lab in re.findall(r"(0x[0-9a-fA-F]+|-?\d+)\s*->\s*:(sswitch_\w+)", m.group(1)):
            table[int(code, 0)] = lab
    # label -> class
    body = src[: src.find(data_label)]
    out = {}
    for code, lab in table.items():
        idx = body.find(":" + lab + "\n")
        if idx < 0:
            out[code] = None
            continue
        window = body[idx: idx + 700]
        nm = re.search(r"new-instance [vp]\d+, L(Conditions|Actions)/(\w+);", window)
        out[code] = nm.group(2) if nm else None
    return out


CND = switch_map(os.path.join(SMALI, "Conditions", "CCnd.smali"))
ACT = switch_map(os.path.join(SMALI, "Actions", "CAct.smali"))

SCHEMA_MAP = {}
if os.path.exists(SCHEMA):
    for k, v in json.load(open(SCHEMA, encoding="utf-8")).items():
        SCHEMA_MAP[int(k)] = v

EXPR_TYPES = {t for t, v in SCHEMA_MAP.items() if v["class"] == "PARAM_EXPRESSION"}
STR_TYPES = {t for t, v in SCHEMA_MAP.items() if v["class"] == "PARAM_STRING"}


def skip_expr(p):
    """CParamExpression token stream: int; 0 -> end; else short n; if n>6 skip n-6."""
    while p + 4 <= len(d):
        v = i32(p)
        p += 4
        if v == 0:
            return p
        if p + 2 > len(d):
            return p
        n = i16(p)
        p += 2
        if n > 6:
            p += n - 6
    return p


def skip_string(p):
    j = p
    while j < len(d) and d[j] != 0:
        j += 1
    return j + 1


def read_param(p):
    pid = i16(p)
    ptyp = i16(p + 2)
    p += 4
    info = SCHEMA_MAP.get(ptyp)
    if ptyp in EXPR_TYPES:
        p += 2
        p = skip_expr(p)
        return (pid, ptyp, "expr", p)
    if ptyp in STR_TYPES:
        j = p
        while j < len(d) and d[j] != 0:
            j += 1
        return (pid, ptyp, "str", j + 1)
    if info is None:
        raise ValueError("unknown param type %d at %d" % (ptyp, p))
    size = info["size"]
    if size is None:
        raise ValueError("var size param type %d (%s)" % (ptyp, info["class"]))
    return (pid, ptyp, info["class"], p + size)


def find_night_block():
    offs = []
    s = 0
    while True:
        i = d.find(b"ER>>", s)
        if i < 0:
            break
        offs.append(i)
        s = i + 1
    for o in offs:
        if u16(o + 6) == 121:
            return o
    return offs[0]


def main():
    off = find_night_block()
    p = off + 4 + 2 + 2 + 2 + 34
    nq = u16(p)
    p += 2
    for _ in range(nq):
        p += 4
        nl = u16(p)
        p += 2
        for _ in range(nl):
            no = u16(p)
            p += 2 + 2 * no
    assert d[p:p + 4] == b"ERop"
    p += 8
    assert d[p:p + 4] == b"ERes"
    p += 12
    assert d[p:p + 4] == b"ERev", d[p:p + 4]
    n_groups = i32(p + 8)
    p += 12
    print("night block @%d  groups=%d  body=%d" % (off, n_groups, p))
    total_cond = 0
    total_act = 0
    code_hist = {}
    groups = []
    for gi in range(n_groups):
        g_start = p
        glen = u16(p)
        n_cond = u8(p + 2)
        n_act = u8(p + 3)
        flags = i16(p + 4)
        line = i16(p + 6)
        p += 16
        conds = []
        for _ in range(n_cond):
            p += 2
            code = i32(p)
            p += 4
            oi = i16(p); oil = i16(p + 2)
            fl = u8(p + 4); fl2 = u8(p + 5); npar = u8(p + 6); deft = u8(p + 7)
            ident = i16(p + 8)
            p += 10
            params = []
            for _ in range(npar):
                pid, ptyp, cls, p = read_param(p)
                params.append((pid, ptyp, cls))
            conds.append((code, CND.get(code), oi, oil, fl, ident, params))
            total_cond += 1
            code_hist[("cnd", code)] = code_hist.get(("cnd", code), 0) + 1
        acts = []
        for _ in range(n_act):
            p += 2
            code = i32(p)
            p += 4
            oi = i16(p); oil = i16(p + 2)
            fl = u8(p + 4); fl2 = u8(p + 5); npar = u8(p + 6); deft = u8(p + 7)
            ident = i16(p + 8)
            p += 10
            params = []
            for _ in range(npar):
                pid, ptyp, cls, p = read_param(p)
                params.append((pid, ptyp, cls))
            acts.append((code, ACT.get(code), oi, oil, fl, ident, params))
            total_act += 1
            code_hist[("act", code)] = code_hist.get(("act", code), 0) + 1
        groups.append((gi, g_start, glen, line, flags, conds, acts))
        if p - g_start != glen and glen:
            print("  !! group %d length mismatch: header says %d, consumed %d (pos %d)" % (gi, glen, p - g_start, p))
            break
    print("parsed groups=%d conds=%d acts=%d  end=%d" % (len(groups), total_cond, total_act, p))
    print()
    print("== first 8 groups ==")
    for gi, gs, gl, line, flags, conds, acts in groups[:8]:
        print("group#%d line=%d flags=0x%x  (%d cnd / %d act)" % (gi, line, flags & 0xffff, len(conds), len(acts)))
        for c in conds:
            print("   CND code=0x%x %s oi=%d oiList=%d params=%s" % (c[0], c[1], c[2], c[3], c[6]))
        for a in acts[:6]:
            print("   ACT code=0x%x %s oi=%d oiList=%d params=%s" % (a[0], a[1], a[2], a[3], a[6]))
        if len(acts) > 6:
            print("   ... +%d acts" % (len(acts) - 6))
    print()
    print("== top cond/act codes ==")
    for (kind, code), n in sorted(code_hist.items(), key=lambda kv: -kv[1])[:25]:
        nm = (CND if kind == "cnd" else ACT).get(code)
        print("  %s code=0x%03x %-28s x%d" % (kind, code, nm, n))
    json.dump({"groups": len(groups), "conds": total_cond, "acts": total_act},
              open(os.path.join(BASE, "events_summary.json"), "w"), indent=1)


if __name__ == "__main__":
    main()
