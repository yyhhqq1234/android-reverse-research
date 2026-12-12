import re
import sys

path = sys.argv[1]
s = open(path, encoding="utf-8", errors="ignore").read()
pat = re.compile(r'<node[^>]*?text="([^"]*)"[^>]*?bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"[^>]*?clickable="(\w+)"')
for m in pat.finditer(s):
    t, x1, y1, x2, y2, c = m.groups()
    if t.strip():
        print("%-28r box=(%s,%s)-(%s,%s) clickable=%s" % (t, x1, y1, x2, y2, c))
