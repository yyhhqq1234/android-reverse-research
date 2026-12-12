import struct
import re

PATH = r"D:\APK-Reverse\projects\FNAF++\work_fnaf\build\application.ccn"

def u16(d, o):
    return struct.unpack_from("<H", d, o)[0]

def i32(d, o):
    return struct.unpack_from("<i", d, o)[0]

def er_strings(d, off):
    p = off + 4
    p += 2 + 2 + 2 + 34
    n_qual = u16(d, p); p += 2
    for _ in range(n_qual):
        p += 4
        n_lists = u16(d, p); p += 2
        for _ in range(n_lists):
            n_objs = u16(d, p); p += 2 + 2 * n_objs
    assert d[p:p + 4] == b"ERop", d[p:p + 4]
    p += 8
    assert d[p:p + 4] == b"ERes", d[p:p + 4]
    size = i32(d, p + 4)
    count = i32(d, p + 8)
    payload = d[p + 12:p + 12 + size]
    return payload, count, p + 12 + size

def utf16_strings(payload, minlen=2):
    out = []
    # walk u16 code units, collect printable runs
    n = len(payload) // 2
    cur = []
    for i in range(n):
        ch = payload[2 * i] | (payload[2 * i + 1] << 8)
        if ch == 0:
            if cur:
                s = "".join(cur)
                if len(s) >= minlen:
                    out.append(s)
                cur = []
        elif 32 <= ch < 0xffff and ch not in (0xfffe, 0xfeff):
            cur.append(chr(ch))
        else:
            if cur:
                s = "".join(cur)
                if len(s) >= minlen:
                    out.append(s)
                cur = []
    if cur:
        out.append("".join(cur))
    return out

def main():
    d = open(PATH, "rb").read()
    off = d.find(b"ER>>")
    # find the 5th block = night frame (maxOi 121)
    offs = []
    s = 0
    while True:
        i = d.find(b"ER>>", s)
        if i < 0:
            break
        offs.append(i); s = i + 1
    for k, o in enumerate(offs):
        payload, count, nxt = er_strings(d, o)
        strs = utf16_strings(payload)
        max_oi = u16(d, o + 6)
        print("frame block #%d @%d maxOi=%d ERes count=%d strings=%d next=%d mark=%r"
              % (k + 1, o, max_oi, count, len(strs), nxt, d[nxt:nxt + 4]))
        if max_oi == 121:
            print("  --- night frame strings (first 120) ---")
            for s_ in strs[:120]:
                print("    %r" % s_)

if __name__ == "__main__":
    main()
