# -*- coding: utf-8 -*-
"""审计语录库里还有多少「孪生句」：只差几个字的成对出现。"""
import re
import sys


def levenshtein(a, b, cap=8):
    if abs(len(a) - len(b)) > cap:
        return cap + 1
    prev = list(range(len(b) + 1))
    for i, ca in enumerate(a, 1):
        cur = [i]
        for j, cb in enumerate(b, 1):
            cur.append(min(prev[j] + 1, cur[j - 1] + 1, prev[j - 1] + (ca != cb)))
        prev = cur
    return prev[-1]


cap = int(sys.argv[2]) if len(sys.argv) > 2 else 5
text = open(sys.argv[1], encoding='utf-8').read()
items = re.findall(r'^        "(.+)"', text, re.M)
print("条数:", len(items))

near = []
for i in range(len(items)):
    for j in range(i + 1, len(items)):
        d = levenshtein(items[i], items[j], cap=cap)
        if d <= cap:
            near.append((d, items[i], items[j]))

shared_prefix = [(a, b) for i, a in enumerate(items) for b in items[i + 1:] if a[:8] == b[:8]]
print(f"开头 8 字相同的对数: {len(shared_prefix)}")
for a, b in shared_prefix[:5]:
    print(f"    {a}`n    {b}")
near.sort()
print(f"编辑距离 <={cap} 的对数: {len(near)}")
for d, a, b in near[:10]:
    print(f"  d={d}  {a}\n         {b}")
