# -*- coding: utf-8 -*-
"""Extract #US (user strings) and #Strings from a .NET assembly."""
import sys, os
import dnfile

def main(path, out):
    pe = dnfile.dnPE(path)
    rows = []
    us = pe.net.user_strings
    if us:
        for s in us:
            try:
                v = s.value
                if isinstance(v, bytes):
                    v = v.decode('utf-16-le', errors='replace')
                v = (v or '').strip()
                if v:
                    rows.append(v)
            except Exception:
                pass
    with open(out, 'w', encoding='utf-8') as f:
        f.write(f"# {os.path.basename(path)} user strings: {len(rows)}\n")
        for r in rows:
            f.write(r.replace('\r', '\\r').replace('\n', '\\n') + "\n")
    print(f"wrote {len(rows)} strings -> {out}")

if __name__ == '__main__':
    main(sys.argv[1], sys.argv[2])
