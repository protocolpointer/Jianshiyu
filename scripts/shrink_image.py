# -*- coding: utf-8 -*-
"""把截图缩到指定宽度，避免仓库里堆积大图。"""
import sys
from pathlib import Path
from PIL import Image

src = Path(sys.argv[1])
width = int(sys.argv[2]) if len(sys.argv) > 2 else 720

img = Image.open(src).convert("RGB")
ratio = width / img.width
height = int(round(img.height * ratio))
img = img.resize((width, height), Image.LANCZOS)
img.save(src, format="PNG", optimize=True)
print(f"{src.name} -> {width}x{height}, {src.stat().st_size // 1024} KB")
