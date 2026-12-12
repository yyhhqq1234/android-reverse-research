"""Tile the frame-1 event block exactly: find group boundaries + param sizes.

Frame 1 is tiny (5 groups, body 56594, end 57300), so we can do an exhaustive
tiling search instead of a greedy walk:
  - a group = 16B header + nCond + nAct records
  - records tile [start+16, next_group_start) exactly
  - sizes come from param_schema.json but may be corrected by small deltas
"""
import json
import os
import struct
import sys

BASE = r"D:\APK-Reverse\projects\FNAF++\work_fnaf"
d = open(os.path.join(BASE, "build", "application.ccn"), "rb").read()
SCHEMA0 = {int(k): v for k, v in json.load(open(os.path.join(BASE, "param_schema.json"), encoding="utf-8")).items()}

u8 = lambda o: d[o]
i16 = lambda o: struct.unpack_from("<h", d, o)[0]
u16 = lambda o: struct.unpack_from("<H", d, o)[0]
i32 = lambda o: struct.unpack_from("<i", d, o)[0]

EXPR = {t for t, v in SCHEMA0.items() if v["class"] == "PARAM_EXPRESSION"}
STRT = {t for t, v in SCHEMA0.items() if v["class"] == "PARAM_STRING"}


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


def rec_ends(p, npar, sizes):
    """All end positions reachable by reading npar params from p (with expression
    and string types taking their natural length)."""
    cur = {p}
    for _ in range(npar):
        nxt = set()
        for q in cur:
            if q + 4 > len(d):
                continue
            t = i16(q + 2)
            r = q + 4
            if t in EXPR:
                r = skip_expr(r + 2)
            elif t in STRT:
                r = skip_str(r)
            else:
                sz = sizes.get(t)
                if sz is None:
                    info = SCHEMA0.get(t)
                    sz = (info or {}).get("size") or 0
                r = r + sz
            if 0 < r <= len(d):
                nxt.add(r)
        cur = nxt
        if not cur:
            return set()
    return cur


def main():
    body, end, ngroups = 56594, 57300, 5
    sizes = {}
    # search: group boundaries + record tiling
    groups = []
    pos = body
    for gi in range(ngroups):
        nc = u8(pos + 2)
        na = u8(pos + 3)
        nrec = nc + na
        print("group %d @%d nCond=%d nAct=%d" % (gi, pos, nc, na))
        groups.append((pos, nrec))
        pos += 16
        # find the first record chain
        cur = {pos}
        for ri in range(nrec):
            nxt = set()
            for q in cur:
                if q + 16 > len(d):
                    continue
                npar = u8(q + 12)
                for e in rec_ends(q + 16, npar, sizes):
                    nxt.add(e)
            cur = nxt
            if not cur:
                print("  ! record %d unreachable (start %d)" % (ri, pos))
                return
        cand = sorted(cur)
        print("  record chain ends at:", cand[:8], "..." if len(cand) > 8 else "")
        if not cand:
            return
        # pick the candidate that is followed by a plausible group header
        pick = None
        for c in cand:
            if c == end and gi == ngroups - 1:
                pick = c
                break
            if 0 <= c <= len(d) - 16:
                n1 = u8(c + 2)
                n2 = u8(c + 3)
                if n1 <= 32 and n2 <= 96:
                    pick = c
                    break
        if pick is None:
            pick = cand[0]
        pos = pick
        print("  -> next group at", pos)
    print("final pos", pos, "expected", end, "delta", pos - end)


if __name__ == "__main__":
    main()
