"""Auto-correct param payload sizes by requiring the event stream to stay in sync.

Idea: start from param_schema.json sizes, walk the frame-1 event block (small,
5 groups, exact end known) with a DFS that may adjust a param type's payload
size by a small delta whenever the next header does not look plausible.
Anchor: the walk must close exactly on the declared block end.
"""
import itertools
import json
import os
import struct
import sys

BASE = r"D:\APK-Reverse\projects\FNAF++\work_fnaf"
d = open(os.path.join(BASE, "build", "application.ccn"), "rb").read()
BASE_SCHEMA = {int(k): v for k, v in json.load(open(os.path.join(BASE, "param_schema.json"), encoding="utf-8")).items()}

u8 = lambda o: d[o]
i16 = lambda o: struct.unpack_from("<h", d, o)[0]
u16 = lambda o: struct.unpack_from("<H", d, o)[0]
i32 = lambda o: struct.unpack_from("<i", d, o)[0]

EXPR = {t for t, v in BASE_SCHEMA.items() if v["class"] == "PARAM_EXPRESSION"}
STRT = {t for t, v in BASE_SCHEMA.items() if v["class"] == "PARAM_STRING"}
DELTAS = (0, 2, -2, 4, -4, 6, -6, 8, -8, 10, -10)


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


def plaus_param(p):
    if p + 4 > len(d):
        return False
    ptyp = i16(p + 2)
    return 0 <= ptyp <= 0x40


def plaus_record(p):
    if p + 16 > len(d):
        return False
    code = i32(p + 2)
    npar = u8(p + 12)
    if code < -1 or code > 0x00FFFFFF:
        return False
    if npar > 32:
        return False
    return True


def plaus_group(p):
    if p + 16 > len(d):
        return False
    nc = u8(p + 2)
    na = u8(p + 3)
    flags = u16(p + 4)
    line = i16(p + 6)
    if nc > 32 or na > 96:
        return False
    if flags & 0x8000:
        return False
    if line < 0 or line > 30000:
        return False
    return True


def size_of(t, deltas):
    if t in EXPR or t in STRT:
        return None
    info = BASE_SCHEMA.get(t)
    if not info or info["size"] is None:
        return 0
    return max(0, info["size"] + deltas.get(t, 0))


def read_param(p, deltas):
    pid = i16(p)
    ptyp = i16(p + 2)
    q = p + 4
    if ptyp in EXPR:
        return skip_expr(q + 2), ptyp
    if ptyp in STRT:
        return skip_str(q), ptyp
    return q + size_of(ptyp, deltas), ptyp


def block_range(off):
    p = off + 4 + 2 + 2 + 2 + 34 + 2
    p += 8  # ERop
    assert d[p:p + 4] == b"ERes"
    p += 12
    assert d[p:p + 4] == b"ERev"
    size = i32(p + 4)
    ngroups = i32(p + 8)
    body = p + 12
    return body, body + size, ngroups


def dfs_groups(body, end, ngroups, deltas, budget, used):
    """Return True if the group stream from body closes exactly on end."""
    if budget[0] <= 0:
        return False
    budget[0] -= 1
    p = body
    for gi in range(ngroups):
        if not plaus_group(p):
            return False
        nc = u8(p + 2)
        na = u8(p + 3)
        p += 16
        for _ in range(nc + na):
            if not plaus_record(p):
                return False
            npar = u8(p + 12)
            q = p + 16
            types = []
            for _ in range(npar):
                nq, t = read_param(q, deltas)
                if nq > end:
                    return False
                types.append(t)
                q = nq
            # after params the next thing must be a record or the next group
            if not (plaus_record(q) or plaus_group(q)):
                # try adjusting one of the types used here
                for t in set(types):
                    if t in EXPR or t in STRT:
                        continue
                    for dl in DELTAS:
                        if dl == 0:
                            continue
                        nd = dict(deltas)
                        nd[t] = nd.get(t, 0) + dl
                        if size_of(t, nd) is None or size_of(t, nd) < 0:
                            continue
                        key = tuple(sorted(nd.items()))
                        if key in used:
                            continue
                        used.add(key)
                        if dfs_groups(p, end, ngroups - gi, nd, budget, used):
                            deltas.clear()
                            deltas.update(nd)
                            return True
                return False
            p = q
    return p == end


def main():
    frame1 = 56516
    body, end, ng = block_range(frame1)
    print("frame1 body=%d end=%d groups=%d" % (body, end, ng))
    deltas = {}
    used = set()
    budget = [200000]
    ok = dfs_groups(body, end, ng, deltas, budget, used)
    print("closed exactly:", ok, "deltas:", deltas, "budget left:", budget[0])
    if ok:
        night = [o for o in find_blocks() if u16(o + 6) == 121][0]
        nb, ne, ngn = block_range(night)
        print("night body=%d end=%d groups=%d" % (nb, ne, ngn))
        q = nb
        parsed = 0
        for gi in range(ngn):
            if not plaus_group(q):
                print("  night desync at group", gi, "pos", q)
                break
            nc = u8(q + 2)
            na = u8(q + 3)
            q += 16
            bad = False
            for _ in range(nc + na):
                if not plaus_record(q):
                    bad = True
                    break
                npar = u8(q + 12)
                q2 = q + 16
                for _ in range(npar):
                    q2, t = read_param(q2, deltas)
                q = q2
            if bad:
                print("  night record desync in group", gi)
                break
            parsed += 1
        print("night groups parsed=%d/%d endpos=%d expected=%d delta=%d"
              % (parsed, ngn, q, ne, q - ne))


def find_blocks():
    offs = []
    s = 0
    while True:
        i = d.find(b"ER>>", s)
        if i < 0:
            break
        offs.append(i)
        s = i + 1
    return offs


if __name__ == "__main__":
    main()
