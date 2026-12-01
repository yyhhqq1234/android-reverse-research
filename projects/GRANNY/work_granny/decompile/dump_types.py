# -*- coding: utf-8 -*-
"""Dump .NET assembly type/method inventory from a Unity Mono DLL (dnfile)."""
import sys, os
import dnfile

def main(path):
    pe = dnfile.dnPE(path)
    md = pe.net.mdtables
    print(f"# FILE: {os.path.basename(path)}")
    print(f"# Streams: {[s.decode() for s in (pe.net.metadata.streams.keys() if pe.net.metadata.streams else [])]}")
    print(f"# AssemblyRefs: {len(md.AssemblyRef.rows) if md.AssemblyRef else 0}")
    methods = md.MethodDef.rows if md.MethodDef else []
    print(f"# TypeDef: {len(md.TypeDef.rows)}  MethodDef: {len(methods)}")
    print("#" + "=" * 78)
    for row in md.TypeDef.rows:
        ns = row.TypeNamespace or ''
        name = row.TypeName or ''
        full = f"{ns}.{name}" if ns else name
        idxs = [i.row_index for i in row.MethodList] if row.MethodList else []
        mnames = []
        for i in idxs:
            if 1 <= i <= len(methods):
                mnames.append(methods[i - 1].Name)
        fv = getattr(row.Flags, 'value', 0)
        print(f"{full}  [{len(mnames)}] flags=0x{fv:08X}")
        for m in mnames:
            print(f"    .{m}")

if __name__ == '__main__':
    main(sys.argv[1])
