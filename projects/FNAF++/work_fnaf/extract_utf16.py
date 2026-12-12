import sys
def scan16(data,minlen=4):
    out=[];cur=[]
    for i in range(0,len(data)-1,1):
        b=data[i]
        if 0x20<=b<0x7f:
            cur.append(chr(b))
        else:
            if len(cur)>=minlen: out.append(''.join(cur))
            cur=[]
    if len(cur)>=minlen: out.append(''.join(cur))
    return out
p=sys.argv[1]; lim=int(sys.argv[2])
d=open(p,'rb').read(lim)
# proper utf16: take even/odd alignment
res=[]
for off in (0,1):
    b=d[off:]
    n=len(b)//2
    buf=bytearray()
    cur=[]
    for i in range(n):
        lo=b[2*i]; hi=b[2*i+1]
        if hi==0 and 0x20<=lo<0x7f:
            cur.append(chr(lo))
        else:
            if len(cur)>=4: res.append(''.join(cur))
            cur=[]
    if len(cur)>=4: res.append(''.join(cur))
seen=[]
for s in res:
    if s not in seen: seen.append(s)
print("utf16 strings:",len(res),"unique:",len(seen))
for s in seen: print(s)
