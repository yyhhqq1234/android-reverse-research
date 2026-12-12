import struct

PATH = r"D:\APK-Reverse\projects\FNAF++\work_fnaf\build\application.ccn"
d = open(PATH, "rb").read()


def u16(o):
    return struct.unpack_from("<H", d, o)[0]


def i16(o):
    return struct.unpack_from("<h", d, o)[0]


def i32(o):
    return struct.unpack_from("<i", d, o)[0]


def block_of(night=True):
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


off = block_of()
print("night block @", off)
p = off + 4
p += 2 + 2 + 2 + 34
n_qual = u16(p); p += 2
for _ in range(n_qual):
    p += 4
    n_lists = u16(p); p += 2
    for _ in range(n_lists):
        n_objs = u16(p); p += 2 + 2 * n_objs

assert d[p:p + 4] == b"ERop", d[p:p + 4]
p += 8
assert d[p:p + 4] == b"ERes", d[p:p + 4]
eres_size = i32(p + 4); eres_count = i32(p + 8)
p += 12 + eres_size
assert d[p:p + 4] == b"ERev", d[p:p + 4]
erev_size = i32(p + 4); erev_count = i32(p + 8)
body = p + 12
print("ERes size=%d count=%d | ERev size=%d count=%d body=%d" % (eres_size, eres_count, erev_size, erev_count, body))
print("first 64 bytes of ERev body:")
print(" ".join("%02x" % b for b in d[body:body + 64]))

# try parse a few event groups per CEventGroup.create
q = body
for gi in range(6):
    start = q
    _len = u16(q); q += 2
    n_cond = d[q]; q += 1
    n_act = d[q]; q += 1
    flags = i16(q); q += 2
    line = i16(q); q += 2
    inh = i32(q); q += 4
    inhc = i32(q); q += 4
    print("group#%d @%d len=%d nCond=%d nAct=%d flags=0x%04x line=%d inh=%d inhCpt=%d  head=%s"
          % (gi + 1, start, _len, n_cond, n_act, flags & 0xffff, line, inh, inhc,
             " ".join("%02x" % b for b in d[start:start + 16])))
    # we do not know condition/action sizes yet -> stop after first group
    break
