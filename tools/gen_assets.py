#!/usr/bin/env python3
"""초간단독서기록 런처 아이콘·스토어 에셋 생성 (PIL).

아이콘 원본: downloads/reading-icons/01-blue-open-book.png
(파란 배경 + 펼친 흰 책 + 노란 책갈피 — 사용자가 고른 1번 시안, 1024×1024 풀블리드)
"""
import os
import numpy as np
from PIL import Image, ImageDraw, ImageFilter

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RES = os.path.join(ROOT, "app", "src", "main", "res")
OUT_STORE = "/workspace/downloads/reading-log-store-v1.0.0"
SRC = "/workspace/downloads/reading-icons/01-blue-open-book.png"
PREVIEW_DIR = "/workspace/tmp/reading-log-icon-preview"

BG_HEX = "#3485F1"
BG_RGB = (52, 133, 241)

# 적응형 아이콘(108dp 캔버스)에서 아트워크(책이 든 원본 정사각)를 86dp 로 배치 → 책 폭 ≈ 66dp(72dp 안전 영역 안).
ADAPTIVE_ART_DP = 86.0
ADAPTIVE_CANVAS_DP = 108.0


def load_src():
    return Image.open(SRC).convert("RGB")


def book_cutout(src):
    """파란 배경을 투명하게 지운 책 RGBA (그림자 가장자리는 부드럽게)."""
    a = np.asarray(src).astype(np.float32)
    bg = np.array(BG_RGB, dtype=np.float32)
    d = np.abs(a - bg).sum(axis=2)
    alpha = np.clip((d - 18.0) / 45.0, 0.0, 1.0)
    rgba = np.dstack([a, alpha * 255.0]).astype(np.uint8)
    return Image.fromarray(rgba, "RGBA")


def rounded_mask(size, radius_frac=0.223, kind="rounded"):
    s4 = size * 4
    m = Image.new("L", (s4, s4), 0)
    d = ImageDraw.Draw(m)
    if kind == "circle":
        d.ellipse([0, 0, s4 - 1, s4 - 1], fill=255)
    else:
        d.rounded_rectangle([0, 0, s4 - 1, s4 - 1], radius=int(s4 * radius_frac), fill=255)
    return m.resize((size, size), Image.LANCZOS)


def make_legacy_icon(src, size, kind="rounded"):
    img = src.resize((size, size), Image.LANCZOS).convert("RGBA")
    img.putalpha(rounded_mask(size, radius_frac=0.223, kind=kind))
    return img


def make_foreground(cutout, canvas_px):
    """108dp 캔버스 가운데에 배경색을 깔고 책 아트워크를 86dp 로 배치."""
    out = Image.new("RGBA", (canvas_px, canvas_px), BG_RGB + (255,))
    art_px = int(round(canvas_px * ADAPTIVE_ART_DP / ADAPTIVE_CANVAS_DP))
    art = cutout.resize((art_px, art_px), Image.LANCZOS)
    off = (canvas_px - art_px) // 2
    out.alpha_composite(art, (off, off))
    return out


def make_monochrome(cutout, canvas_px):
    """테마 아이콘용 모노크롬 글리프 — 흰 책·노란 책갈피 부분만 흰 실루엣으로."""
    art_px = int(round(canvas_px * ADAPTIVE_ART_DP / ADAPTIVE_CANVAS_DP))
    im = cutout.resize((art_px, art_px), Image.LANCZOS)
    a = np.asarray(im).astype(np.float32)
    R, G, B, A = a[..., 0], a[..., 1], a[..., 2], a[..., 3]
    lum = 0.299 * R + 0.587 * G + 0.114 * B
    glyph = ((lum > 175) & (A > 128)).astype(np.float32) * 255.0
    glyph_img = Image.fromarray(glyph.astype(np.uint8), "L").filter(ImageFilter.GaussianBlur(max(0.5, art_px / 400.0)))
    white = Image.new("RGBA", (art_px, art_px), (255, 255, 255, 255))
    white.putalpha(glyph_img)
    out = Image.new("RGBA", (canvas_px, canvas_px), (0, 0, 0, 0))
    off = (canvas_px - art_px) // 2
    out.alpha_composite(white, (off, off))
    return out


def write_adaptive_xml():
    bg = f"""<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="108dp"
    android:height="108dp"
    android:viewportWidth="108"
    android:viewportHeight="108">
    <!-- 아이콘 원본 배경 실측색 {BG_HEX} -->
    <path
        android:fillColor="{BG_HEX}"
        android:pathData="M0,0h108v108h-108z" />
</vector>
"""
    dd = os.path.join(RES, "drawable")
    os.makedirs(dd, exist_ok=True)
    with open(os.path.join(dd, "ic_launcher_background.xml"), "w", encoding="utf-8") as f:
        f.write(bg)


def main():
    src = load_src()
    cutout = book_cutout(src)
    densities = {"mdpi": 1, "hdpi": 1.5, "xhdpi": 2, "xxhdpi": 3, "xxxhdpi": 4}
    for name, scale in densities.items():
        folder = os.path.join(RES, f"mipmap-{name}")
        os.makedirs(folder, exist_ok=True)
        legacy_size = int(round(48 * scale))
        fg_size = int(round(ADAPTIVE_CANVAS_DP * scale))
        make_legacy_icon(src, legacy_size, "rounded").save(os.path.join(folder, "ic_launcher.png"), optimize=True)
        make_legacy_icon(src, legacy_size, "circle").save(os.path.join(folder, "ic_launcher_round.png"), optimize=True)
        make_foreground(cutout, fg_size).save(os.path.join(folder, "ic_launcher_foreground.png"), optimize=True)
        make_monochrome(cutout, fg_size).save(os.path.join(folder, "ic_launcher_monochrome.png"), optimize=True)

    write_adaptive_xml()

    # Play 스토어 512 아이콘 — 정사각 풀블리드 RGB
    os.makedirs(OUT_STORE, exist_ok=True)
    icon512 = src.resize((512, 512), Image.LANCZOS).convert("RGB")
    icon512.save(os.path.join(OUT_STORE, "icon-512.png"), optimize=True)
    docs_dir = os.path.join(ROOT, "docs")
    os.makedirs(docs_dir, exist_ok=True)
    icon512.save(os.path.join(docs_dir, "icon-512.png"), optimize=True)

    # 미리보기(안드로이드 적응형 마스크 시뮬레이션)
    os.makedirs(PREVIEW_DIR, exist_ok=True)
    fg432 = make_foreground(cutout, 432)
    bg432 = Image.new("RGBA", (432, 432), BG_RGB + (255,))
    comp = Image.alpha_composite(bg432, fg432)
    visible = comp.crop((72, 72, 360, 360))  # 108dp 중 가운데 72dp(안전 영역) 크롭
    visible = visible.resize((432, 432), Image.LANCZOS)
    for kind in ("circle", "rounded"):
        m = rounded_mask(432, kind=kind)
        out = Image.new("RGBA", (432, 432), (242, 244, 246, 255))
        out.paste(comp, (0, 0), m)
        out.save(os.path.join(PREVIEW_DIR, f"preview_{kind}.png"))
        vis = Image.new("RGBA", (432, 432), (242, 244, 246, 255))
        vis.paste(visible, (0, 0), m)
        vis.save(os.path.join(PREVIEW_DIR, f"preview_visible_{kind}.png"))
    mono432 = make_monochrome(cutout, 432)
    out = Image.new("RGBA", (432, 432), (24, 24, 28, 255))
    tint = Image.new("RGBA", (432, 432), (214, 232, 255, 255))
    tint.putalpha(mono432.split()[3])
    Image.alpha_composite(out, tint).save(os.path.join(PREVIEW_DIR, "preview_monochrome.png"))
    print("icons done")


if __name__ == "__main__":
    main()
