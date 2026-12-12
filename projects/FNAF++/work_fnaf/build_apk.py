#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""Rebuild the FNAF++ APK with a replacement classes2.dex (mod menu) using zip surgery.

Usage: python build_apk.py <src.apk> <new_classes2.dex> <out.apk>
"""
import os
import shutil
import sys
import zipfile

SIG_SUFFIX = (".RSA", ".DSA", ".EC", ".SF")


def is_signature_entry(name: str) -> bool:
    if not name.startswith("META-INF/"):
        return False
    base = name.rsplit("/", 1)[-1].upper()
    if base == "MANIFEST.MF":
        return True
    return base.endswith(SIG_SUFFIX)


def main() -> int:
    if len(sys.argv) != 4:
        print(__doc__)
        return 2
    src, new_dex, out = sys.argv[1], sys.argv[2], sys.argv[3]
    if not os.path.isfile(src):
        print("missing src", src)
        return 1
    if not os.path.isfile(new_dex):
        print("missing dex", new_dex)
        return 1
    if os.path.abspath(src) == os.path.abspath(out):
        print("refuse to overwrite source")
        return 1

    with open(new_dex, "rb") as f:
        dex_bytes = f.read()
    print("inject dex: %d bytes" % len(dex_bytes))

    replaced = False
    total = 0
    with zipfile.ZipFile(src, "r") as zin, zipfile.ZipFile(out, "w") as zout:
        for info in zin.infolist():
            name = info.filename
            if is_signature_entry(name):
                print("drop signature:", name)
                continue
            zi = zipfile.ZipInfo(name, date_time=info.date_time)
            zi.compress_type = info.compress_type
            zi.external_attr = info.external_attr
            zi.create_system = info.create_system
            if name == "classes2.dex":
                zout.writestr(zi, dex_bytes)
                replaced = True
                print("replace classes2.dex -> %d bytes" % len(dex_bytes))
                continue
            with zin.open(info) as fsrc:
                if info.compress_type == zipfile.ZIP_STORED:
                    # store as-is, stream
                    with zout.open(zi, "w") as fdst:
                        shutil.copyfileobj(fsrc, fdst, 1024 * 1024)
                else:
                    with zout.open(zi, "w") as fdst:
                        shutil.copyfileobj(fsrc, fdst, 1024 * 1024)
            total += info.file_size
    if not replaced:
        print("WARN: classes2.dex not found, adding at end")
    print("rebuilt -> %s (%d bytes, payload %d)" % (out, os.path.getsize(out), total))
    return 0


if __name__ == "__main__":
    sys.exit(main())
