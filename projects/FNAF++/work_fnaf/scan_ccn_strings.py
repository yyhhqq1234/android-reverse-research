import re
p=r"D:\APK-Reverse\.tmp\application.ccn"
CH=16*1024*1024
u16=set(); asc=set()
pat16=re.compile(rb'(?:[\x20-\x7e]\x00){4,}')
pat8=re.compile(rb'[\x20-\x7e]{8,}')
with open(p,'rb') as f:
    prev=b''
    while True:
        chunk=f.read(CH)
        if not chunk: break
        buf=prev+chunk
        prev=buf[-8192:]
        for m in pat16.finditer(buf):
            u16.add(m.group().decode('utf-16-le',errors='ignore'))
        for m in pat8.finditer(buf):
            asc.add(m.group().decode('latin1'))
open('notes/ccn_utf16_all.txt','w',encoding='utf-8').writelines(s+'\n' for s in sorted(u16))
open('notes/ccn_ascii_all.txt','w',encoding='utf-8').writelines(s+'\n' for s in sorted(asc))
print("utf16",len(u16),"ascii",len(asc))
