# -*- coding: utf-8 -*-
"""测量语录卡片（secondaryContainer 底色）在屏幕上的上下边界，用来确认高度是否固定。"""
import sys
from PIL import Image

X = 720  # 屏幕中线

for path in sys.argv[1:]:
    img = Image.open(path).convert("RGB")
    w, h = img.size
    # 取卡片区域附近的一条竖线，找连续同色段
    # secondaryContainer 是浅薄荷绿，先用卡片内一点采样
    runs = []
    prev = None
    start = 0
    for y in range(200, h // 2):
        px = img.getpixel((X, y))
        if prev is None:
            prev, start = px, y
        elif px != prev:
            if y - start > 40:
                runs.append((start, y - 1, prev))
            prev, start = px, y
    print(f"{path}: 高度>40px 的色块 {[(a, b, b - a + 1) for a, b, _ in runs]}")
