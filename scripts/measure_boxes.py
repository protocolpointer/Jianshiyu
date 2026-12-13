# -*- coding: utf-8 -*-
"""量两个输入框的边界、圆角颜色，确认差在哪。"""
from PIL import Image
import sys

im = Image.open(sys.argv[1]).convert("RGB")
w, h = im.size
px = im.load()

# 在体重框/时间框所在的横向区间里，找「横向长线段」= 上下边框
x0, x1 = 660, 1090


def is_border(c):
    r, g, b = c
    return r < 200 and g < 200 and b < 200


rows = []
for y in range(1100, 1750):
    run = 0
    for x in range(x0, x1):
        if is_border(px[x, y]):
            run += 1
        else:
            run = 0
        if run > 300:
            rows.append(y)
            break

# 归纳成线段组
groups = []
for y in rows:
    if groups and y - groups[-1][-1] <= 2:
        groups[-1].append(y)
    else:
        groups.append([y])

print("检测到的横线（y 区间）:")
for g in groups:
    print(f"  y {g[0]}..{g[-1]}")

if len(groups) >= 4:
    box1 = (groups[0][0], groups[1][-1])
    box2 = (groups[2][0], groups[3][-1])
    print(f"体重框高 = {box1[1]-box1[0]} px，时间框高 = {box2[1]-box2[0]} px")
    mid1 = (box1[0] + 3)
    mid2 = (box2[0] + 3)
    print("体重框边框色:", px[x0 + 60, mid1])
    print("时间框边框色:", px[x0 + 60, mid2])
