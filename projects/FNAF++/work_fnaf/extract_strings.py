import sys, os
def scan(path, limit=None, minlen=5):
    out=[]
    with open(path,'rb') as f:
        data=f.read() if limit is None else f.read(limit)
    cur=bytearray()
    i=0
    n=len(data)
    printable=set(range(0x20,0x7f))
    while i<n:
        b=data[i]
        if b in printable or b==9:
            cur.append(b)
            i+=1
        else:
            if len(cur)>=minlen: out.append(cur.decode('latin1'))
            cur=bytearray()
            i+=1
    if len(cur)>=minlen: out.append(cur.decode('latin1'))
    return out
if __name__=='__main__':
    p=sys.argv[1]; lim=int(sys.argv[2]) if len(sys.argv)>2 else 0
    ss=scan(p, lim if lim>0 else None)
    seen=[]
    for s in ss:
        if s not in seen: seen.append(s)
    print("total",len(ss),"unique",len(seen))
    for s in seen: print(s)
