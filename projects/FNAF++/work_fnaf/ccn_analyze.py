"""Analyse the parsed night-frame events: map OI -> object name, rank reads/writes,
and dump the event groups that touch a given object.

Usage:
  python ccn_analyze.py            # ranking
  python ccn_analyze.py <oi> ...   # dump groups touching those OIs
"""
import collections
import json
import os
import re
import struct
import sys

BASE = r"D:\APK-Reverse\projects\FNAF++\work_fnaf"
DUMP = os.path.join(BASE, "notes", "dump_night_a.txt")
EVENTS = os.path.join(BASE, "events_night.json")


def load_names():
    names = {}
    for line in open(DUMP, encoding="utf-8", errors="ignore"):
        if not line.startswith("OBJ"):
            continue
        m = re.search(r"idx=(\d+) name=(.*?) cls=(\S+) x=(-?\d+) y=(-?\d+)", line)
        if m:
            names[int(m.group(1))] = (m.group(2), m.group(3), int(m.group(4)), int(m.group(5)))
    return names


def expr_tokens(hx):
    b = bytes.fromhex(hx)
    p = 0
    out = []
    while p + 4 <= len(b):
        t = struct.unpack_from("<i", b, p)[0]
        p += 4
        if t == 0:
            break
        if p + 2 > len(b):
            break
        n = struct.unpack_from("<h", b, p)[0]
        p += 2
        pay = b[p:p + max(0, n - 6)]
        ints = [struct.unpack_from("<i", pay, i)[0] for i in range(0, len(pay) - 3, 4)]
        out.append({"type": t, "len": n, "ints": ints})
        p += max(0, n - 6)
    return out


def main():
    names = load_names()
    groups = json.load(open(EVENTS, encoding="utf-8"))
    reads = collections.Counter()
    writes = collections.Counter()
    for g in groups:
        for c in g["conds"]:
            if c["objectType"] != -1:
                reads[c["objectInfo"]] += 1
        for a in g["acts"]:
            if a["objectType"] != -1:
                writes[a["objectInfo"]] += 1

    if len(sys.argv) == 1:
        print("== objects READ by conditions (state candidates) ==")
        for oi, n in reads.most_common(25):
            nm, cls, x, y = names.get(oi, ("?", "?", 0, 0))
            print("  oi=%3d read=%-3d write=%-3d %-20s %-10s @%d,%d"
                  % (oi, n, writes.get(oi, 0), nm, cls, x, y))
        print()
        print("== objects WRITTEN by actions (top) ==")
        for oi, n in writes.most_common(15):
            nm, cls, x, y = names.get(oi, ("?", "?", 0, 0))
            print("  oi=%3d write=%-3d read=%-3d %-20s %-10s @%d,%d"
                  % (oi, n, reads.get(oi, 0), nm, cls, x, y))
        return

    want = {int(a) for a in sys.argv[1:]}
    for gi, g in enumerate(groups):
        hit = any(c["objectInfo"] in want and c["objectType"] != -1 for c in g["conds"]) or \
              any(a["objectInfo"] in want and a["objectType"] != -1 for a in g["acts"])
        if not hit:
            continue
        print("group %d line=%d %dc/%da" % (gi, g["line"], g["nCond"], g["nAct"]))
        for c in g["conds"]:
            tag = ">>" if c["objectInfo"] in want and c["objectType"] != -1 else "  "
            nm = names.get(c["objectInfo"], ("?",))[0]
            print("   %s C num=%-4d oi=%-3d %s" % (tag, c["num"], c["objectInfo"], nm))
            for p in c["params"]:
                if p["kind"] == "expr":
                    print("        expr:", [(t["type"], t["ints"][:3]) for t in expr_tokens(p["raw"])])
        for a in g["acts"]:
            tag = ">>" if a["objectInfo"] in want and a["objectType"] != -1 else "  "
            nm = names.get(a["objectInfo"], ("?",))[0]
            print("   %s A num=%-4d oi=%-3d %s" % (tag, a["num"], a["objectInfo"], nm))


if __name__ == "__main__":
    main()
