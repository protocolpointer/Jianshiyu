# -*- coding: utf-8 -*-
"""
把一张方形插画转成 Android 启动图标资源。

自适应图标（API 26+）：
  - 背景层：纯白（和原图底色一致，裁切后看不出接缝）
  - 前景层：画布 108dp，插画缩到 78% 居中，保证落在 72dp 安全区内
传统图标（API < 26）：按 48/72/96/144/192 直接输出方形整图，另出一份圆形版。
"""
import sys
from pathlib import Path
from PIL import Image, ImageDraw

SRC = Path(sys.argv[1])
RES = Path(sys.argv[2])

BG = (255, 255, 255, 255)

DENSITIES = {
    "mdpi": 1.0,
    "hdpi": 1.5,
    "xhdpi": 2.0,
    "xxhdpi": 3.0,
    "xxxhdpi": 4.0,
}

# 自适应图标画布 108dp；前景内容占 78%
ADAPTIVE_DP = 108
CONTENT_RATIO = 0.78
# 传统图标 48dp
LEGACY_DP = 48


def load_square(path: Path) -> Image.Image:
    img = Image.open(path).convert("RGBA")
    w, h = img.size
    side = min(w, h)
    left = (w - side) // 2
    top = (h - side) // 2
    return img.crop((left, top, left + side, top + side))


def make_adaptive_foreground(src: Image.Image, px: int) -> Image.Image:
    canvas = Image.new("RGBA", (px, px), BG)
    inner = int(round(px * CONTENT_RATIO))
    art = src.resize((inner, inner), Image.LANCZOS)
    offset = (px - inner) // 2
    canvas.alpha_composite(art, (offset, offset))
    return canvas


def make_legacy(src: Image.Image, px: int, circle: bool) -> Image.Image:
    art = src.resize((px, px), Image.LANCZOS)
    if not circle:
        return art
    mask = Image.new("L", (px * 4, px * 4), 0)
    ImageDraw.Draw(mask).ellipse((0, 0, px * 4 - 1, px * 4 - 1), fill=255)
    mask = mask.resize((px, px), Image.LANCZOS)
    out = Image.new("RGBA", (px, px), (0, 0, 0, 0))
    out.paste(art, (0, 0), mask)
    return out


def main() -> None:
    src = load_square(SRC)

    for density, scale in DENSITIES.items():
        fg_dir = RES / f"drawable-{density}"
        fg_dir.mkdir(parents=True, exist_ok=True)
        fg_px = int(round(ADAPTIVE_DP * scale))
        make_adaptive_foreground(src, fg_px).save(fg_dir / "ic_launcher_foreground.png")

        mip_dir = RES / f"mipmap-{density}"
        mip_dir.mkdir(parents=True, exist_ok=True)
        legacy_px = int(round(LEGACY_DP * scale))
        make_legacy(src, legacy_px, circle=False).save(mip_dir / "ic_launcher.png")
        make_legacy(src, legacy_px, circle=True).save(mip_dir / "ic_launcher_round.png")

    print("icon assets generated")


if __name__ == "__main__":
    main()
