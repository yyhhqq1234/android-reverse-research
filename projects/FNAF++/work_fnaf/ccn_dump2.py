"""Dump night-frame event groups with resynchronisation.

The record layout is known (group 16B, condition/action 16B, then params), but a
few param payload sizes are still uncertain, so a strict walk desyncs. Here we
validate each next record header and, when it looks wrong, scan forward to the
next plausible one, recording the number of resyncs.
"""
import json
import os
import struct

BASE = r"D:\APK-Reverse\projects\FNAF++\work_fnaf"
d = open(os.path.join(BASE, "build", "application.ccn"), "rb").read()
SCHEMA = {int(k): v for k, v in json.load(open(os.path.join(BASE, "param_schema.json"), encoding="utf-8")).items()}

u8 = lambda o: d[o]
i16 = lambda o: struct.unpack_from("<h", d, o)[0]
u16 = lambda o: struct.unpack_from("<H", d, o)[0]
i32 = lambda o: struct.unpack_from("<i", d, o)[0]

EXPR = {t for t, v in SCHEMA.items() if v["class"] == "PARAM_EXPRESSION"}
STRT = {t for t, v in SCHEMA.items() if v["class"] == "PARAM_STRING"}


def skip_expr(p):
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


def skip_str(p):
    while p < len(d) and d[p] != 0:
        p += 1
    return p + 1


def read_param(p):
    ptyp = i16(p + 2)
    pid = i16(p)
    p += 4
    if ptyp in EXPR:
        return skip_expr(p + 2), ptyp, pid
    if ptyp in STRT:
        return skip_str(p), ptyp, pid
    info = SCHEMA.get(ptyp)
    if info and info["size"] is not None:
        return p + info["size"], ptyp, pid
    return p, ptyp, pid


def plausible_record(p):
    if p + 16 > len(d):
        return False
    code = i32(p + 2)
    npar = u8(p + 12)
    deft = u8(p + 13)
    if code < -1 or code > 0x00FFFFFF:
        return False
    if npar > 24 or deft > 8:
        return False
    return True


def plausible_group(p):
    if p + 16 > len(d):
        return False
    nc = u8(p + 2)
    na = u8(p + 3)
    flags = u16(p + 4)
    line = i16(p + 6)
    if nc > 24 or na > 96:
        return False
    if line < 0 or line > 20000:
        return False
    if flags & 0x8000:
        return False
    return True


def walk_record(p, is_action=False):
    """Parse one condition/action record; returns (fields, next_pos, ok).

    Rule discovered in CAct.create (:sswitch_e7 == code 0): such an action has a
    sub-block. nParams is decremented by one, three shorts are read, and the
    stream seeks to (position before those shorts) + firstShort.
    """
    lead = i16(p)
    code = i32(p + 2)
    oi = i16(p + 6)
    oil = i16(p + 8)
    fl = u8(p + 10)
    fl2 = u8(p + 11)
    npar = u8(p + 12)
    deft = u8(p + 13)
    ident = i16(p + 14)
    q = p + 16
    params = []
    try:
        if is_action and code == 0:
            npar -= 1
            base = q
            skip_len = i16(q)
            q = base + skip_len
            if q <= base or q > len(d):
                return None, p + 2, False
        for _ in range(max(0, npar)):
            q, ptyp, pid = read_param(q)
            params.append((ptyp, pid))
    except Exception:
        return None, p + 2, False
    return (code, oi, oil, fl, fl2, npar, deft, ident, params), q, True


def main():
    offs = []
    s = 0
    while True:
        i = d.find(b"ER>>", s)
        if i < 0:
            break
        offs.append(i)
        s = i + 1
    off = [o for o in offs if u16(o + 6) == 121][0]
    p = off + 4 + 2 + 2 + 2 + 34 + 2
    p += 8  # ERop
    assert d[p:p + 4] == b"ERes"
    p += 12
    assert d[p:p + 4] == b"ERev"
    size = i32(p + 4)
    ngroups = i32(p + 8)
    body = p + 12
    end = body + size

    out = []
    resyncs = 0
    p = body
    gi = 0
    while p + 16 < end and gi < ngroups:
        if not plausible_group(p):
            # resync to next plausible group header
            q = p
            while q + 16 < end and not plausible_group(q):
                q += 2
            if q + 16 >= end:
                break
            resyncs += 1
            p = q
        nc = u8(p + 2)
        na = u8(p + 3)
        gflags = u16(p + 4)
        line = i16(p + 6)
        gstart = p
        p += 16
        conds = []
        for _ in range(nc):
            rec, nxt, ok = walk_record(p, False)
            if ok and plausible_record(nxt) or ok and na == 0:
                conds.append(rec)
                p = nxt
            else:
                resyncs += 1
                q = p + 2
                while q + 16 < end and not plausible_record(q):
                    q += 2
                p = q
        acts = []
        for _ in range(na):
            rec, nxt, ok = walk_record(p, True)
            if ok:
                acts.append(rec)
                p = nxt
            else:
                resyncs += 1
                break
        out.append({"group": gi, "at": gstart, "nCond": nc, "nAct": na, "line": line,
                    "conds": conds, "acts": acts})
        gi += 1

    print("groups parsed=%d / %d, resyncs=%d, end pos=%d (expected %d)" % (len(out), ngroups, resyncs, p, end))
    tot_c = sum(len(g["conds"]) for g in out)
    tot_a = sum(len(g["acts"]) for g in out)
    print("conditions=%d actions=%d" % (tot_c, tot_a))
    dst = os.path.join(BASE, "events_night.json")
    json.dump(out, open(dst, "w", encoding="utf-8"), indent=1)
    print("written", dst)

    print("\n== sample: first 5 groups ==")
    for g in out[:5]:
        print("group#%d @%d line=%d (%dc/%da)" % (g["group"], g["at"], g["line"], g["nCond"], g["nAct"]))
        for c in g["conds"]:
            print("   CND code=0x%06x oi=%d npar=%d params=%s" % (c[0] & 0xFFFFFF, c[1], c[5], c[8]))
        for a in g["acts"][:4]:
            print("   ACT code=0x%06x oi=%d npar=%d params=%s" % (a[0] & 0xFFFFFF, a[1], a[5], a[8]))


if __name__ == "__main__":
    main()
