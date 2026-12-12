"""Brute-force the exact event-record layout by anchoring on the block end.

We know: 280 groups, body starts at 87006, ERev size 61598 -> must end at 87006+61598.
Try small layout variations (leading short present or not, extra bytes for
extension records) until the walk consumes exactly the declared size.
"""
import json
import os
import struct

BASE = r"D:\APK-Reverse\projects\FNAF++\work_fnaf"
d = open(os.path.join(BASE, "build", "application.ccn"), "rb").read()
SCHEMA = {int(k): v for k, v in json.load(open(os.path.join(BASE, "param_schema.json"), encoding="utf-8")).items()}

u16 = lambda o: struct.unpack_from("<H", d, o)[0]
i16 = lambda o: struct.unpack_from("<h", d, o)[0]
i32 = lambda o: struct.unpack_from("<i", d, o)[0]
u8 = lambda o: d[o]

EXPR = {t for t, v in SCHEMA.items() if v["class"] == "PARAM_EXPRESSION"}
STRT = {t for t, v in SCHEMA.items() if v["class"] == "PARAM_STRING"}


def skip_expr(p):
    while p + 4 <= len(d):
        v = i32(p); p += 4
        if v == 0:
            return p
        if p + 2 > len(d):
            return p
        n = i16(p); p += 2
        if n > 6:
            p += n - 6
    return p


def skip_str(p):
    while p < len(d) and d[p] != 0:
        p += 1
    return p + 1


class Bad(Exception):
    pass


def read_param(p):
    if p + 4 > len(d):
        raise Bad("eof")
    ptyp = i16(p + 2)
    p += 4
    if ptyp in EXPR:
        p += 2
        return skip_expr(p)
    if ptyp in STRT:
        return skip_str(p)
    info = SCHEMA.get(ptyp)
    if info is None or info["size"] is None:
        # unknown / unused param types: CParam.create falls through, only the
        # 4-byte header is consumed
        return p
    return p + info["size"]


def walk(body, n_groups, lead_c, lead_a, ext_c, ext_a, verbose=False):
    p = body
    for gi in range(n_groups):
        if p + 16 > len(d):
            raise Bad("group %d eof" % gi)
        n_cond = u8(p + 2)
        n_act = u8(p + 3)
        p += 16
        for _ in range(n_cond):
            p += lead_c
            if p + 4 > len(d):
                raise Bad("cond hdr eof")
            code = i32(p)
            p += 4
            if code == -1:
                p += ext_c
            p += 10
            npar = u8(p - 6)
            if npar > 60:
                raise Bad("npar %d (group %d)" % (npar, gi))
            for _ in range(npar):
                p = read_param(p)
        for _ in range(n_act):
            p += lead_a
            if p + 4 > len(d):
                raise Bad("act hdr eof")
            code = i32(p)
            p += 4
            if code == -1:
                p += ext_a
            p += 10
            npar = u8(p - 6)
            if npar > 60:
                raise Bad("npar %d (act, group %d)" % (npar, gi))
            for _ in range(npar):
                p = read_param(p)
    return p


def main():
    # locate night block + ERev
    offs = []
    s = 0
    while True:
        i = d.find(b"ER>>", s)
        if i < 0:
            break
        offs.append(i); s = i + 1
    off = [o for o in offs if u16(o + 6) == 121][0]
    p = off + 4 + 2 + 2 + 2 + 34 + 2
    assert d[p:p + 4] == b"ERop"
    p += 8
    assert d[p:p + 4] == b"ERes"
    p += 12
    assert d[p:p + 4] == b"ERev"
    size = i32(p + 4); ngroups = i32(p + 8)
    body = p + 12
    end = body + size
    print("body=%d size=%d groups=%d end=%d" % (body, size, ngroups, end))
    best = []
    for lead_c in (0, 2):
        for lead_a in (0, 2):
            for ext_c in (0, 2, 4, 6, 8, 10, 12, 14, 16):
                for ext_a in (0, 2, 4, 6, 8, 10, 12, 14, 16):
                    try:
                        q = walk(body, ngroups, lead_c, lead_a, ext_c, ext_a)
                    except Bad as e:
                        continue
                    delta = q - end
                    best.append((abs(delta), delta, lead_c, lead_a, ext_c, ext_a))
    best.sort()
    for b in best[:12]:
        print("  |delta|=%d delta=%d lead_c=%d lead_a=%d ext_c=%d ext_a=%d"
              % (b[0], b[1], b[2], b[3], b[4], b[5]))
    if not best:
        print("  no combination completed 280 groups without error")


if __name__ == "__main__":
    main()
