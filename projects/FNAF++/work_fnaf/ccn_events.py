import struct
import sys

PATH = r"D:\APK-Reverse\projects\FNAF++\work_fnaf\build\application.ccn"

def u16(d, o):
    return struct.unpack_from("<H", d, o)[0]

def i32(d, o):
    return struct.unpack_from("<i", d, o)[0]

def dump_er_block(d, off, label):
    print("=" * 70)
    print("block @%d  %s" % (off, label))
    assert d[off:off + 4] == b"ER>>", "bad marker"
    p = off + 4
    max_obj = u16(d, p); p += 2
    max_oi = u16(d, p); p += 2
    n_players = u16(d, p); p += 2
    cond_counts = [u16(d, p + 2 * i) for i in range(17)]
    p += 34
    n_qual = u16(d, p); p += 2
    print("  maxObjects=%d maxOi=%d nPlayers=%d nQualifiers=%d" % (max_obj, max_oi, n_players, n_qual))
    print("  nConditions[17]=%s" % cond_counts)
    for _ in range(n_qual):
        q_oi = u16(d, p); q_type = u16(d, p + 2); p += 4
        n_lists = u16(d, p); p += 2
        print("  qualifier oi=%d type=%d lists=%d" % (q_oi, q_type, n_lists))
        for _ in range(n_lists):
            n_objs = u16(d, p); p += 2 + 2 * n_objs
    # chunk walk
    while True:
        mark = d[p:p + 4]
        if mark == b"<<RE":
            print("  <<RE terminator at %d" % p)
            return p + 4
        if mark == b"ERop":
            val = i32(d, p + 4)
            print("  ERop  val=%d" % val)
            p += 8
        elif mark == b"ERes":
            size = i32(d, p + 4); count = i32(d, p + 8)
            payload = d[p + 12:p + 12 + size]
            print("  ERes  size=%d count=%d" % (size, count))
            show_strings(payload, count)
            p += 12 + size
        elif mark == b"ERev":
            size = i32(d, p + 4); count = i32(d, p + 8)
            print("  ERev  size=%d count=%d  -> events at %d" % (size, count, p + 12))
            p += 12 + size
        else:
            print("  unknown mark %r at %d" % (mark, p))
            return None


def show_strings(payload, count):
    # Fusion stores these as length-prefixed strings; dump printable runs
    runs = []
    cur = bytearray()
    for b in payload:
        if 32 <= b < 127:
            cur.append(b)
        else:
            if len(cur) >= 3:
                runs.append(cur.decode("latin1"))
            cur = bytearray()
    if len(cur) >= 3:
        runs.append(cur.decode("latin1"))
    print("    printable runs (%d): %s" % (len(runs), runs[:40]))


def main():
    d = open(PATH, "rb").read()
    offs = []
    start = 0
    while True:
        i = d.find(b"ER>>", start)
        if i < 0:
            break
        offs.append(i)
        start = i + 1
    print("found %d ER>> blocks" % len(offs))
    for k, off in enumerate(offs):
        dump_er_block(d, off, "frame block #%d" % (k + 1))


if __name__ == "__main__":
    main()
