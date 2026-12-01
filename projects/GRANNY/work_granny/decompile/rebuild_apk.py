# -*- coding: utf-8 -*-
"""Rebuild GRANNY apk replacing one entry, preserving per-entry compress_type and order."""
import sys, zipfile, shutil, os, hashlib

def build(src_apk, dst_apk, replacements):
    """replacements: {arcname: local_file}"""
    zin = zipfile.ZipFile(src_apk, 'r')
    tmp = dst_apk + '.tmp'
    with zipfile.ZipFile(tmp, 'w', allowZip64=True) as zout:
        for info in zin.infolist():
            data = None
            if info.filename in replacements:
                with open(replacements[info.filename], 'rb') as f:
                    data = f.read()
                print(f"  REPLACE {info.filename}: {info.file_size} -> {len(data)} bytes")
            else:
                data = zin.read(info.filename)
            ni = zipfile.ZipInfo(info.filename, date_time=info.date_time)
            ni.compress_type = info.compress_type
            ni.external_attr = info.external_attr
            ni.create_system = info.create_system
            ni.internal_attr = info.internal_attr
            zout.writestr(ni, data)
    zin.close()
    if os.path.exists(dst_apk):
        os.remove(dst_apk)
    os.replace(tmp, dst_apk)
    print(f"built {dst_apk} ({os.path.getsize(dst_apk)} bytes)")

if __name__ == '__main__':
    src, dst = sys.argv[1], sys.argv[2]
    repl = {}
    for pair in sys.argv[3:]:
        arc, local = pair.split('=', 1)
        repl[arc] = local
    build(src, dst, repl)
