#!/usr/bin/env python3
"""Cut the 白い熊 速記 launcher icon and launch animation from the chosen mark.

The mark is 白い熊's pick off the round-8 preview sheet (2026-12-29, variant 2.7): the kanji 速
in the brush hand of the 李旭科 font, drawn larger and a little wider, swelled by 1.4 units and
traced as a yellow outline on black — the house look of the sister apps. One outline round the
whole kanji, so the strokes merge as if written in one swipe.

Writes, into app/src/main/res:
  drawable/ic_launcher_sk_background.xml   plain black
  drawable/ic_launcher_sk_foreground.xml   the traced 速, #FFFF00
  drawable/ic_launcher_sk_monochrome.xml   the same outline, for Material You themed icons
  drawable-nodpi/xnotes_frame_NN.png       24 launch-animation frames, 540 px
and tools/icon/sokki-icon.png, the icon as the README shows it.

The outline is real geometry, not a stroke drawn over a black fill: the glyph is dilated by
SWELL and by SWELL + LINE with skia-pathops, and the ring is their difference. That keeps the
monochrome layer a ring too (the system tints its alpha, so a black fill would show as a blob).

The launch animation writes the kanji: a broad brush follows the ten strokes of 速 from KanjiVG
(CC BY-SA 3.0, Ulrich Apel and contributors) in stroke order and uncovers the outline beneath it.

Needs: fontTools, skia-pathops, pycairo, Pillow; the font Li_Xuke_Regular.ttf (李旭科书法, free
for commercial use) and KanjiVG's 0901f.svg. Paths below; pass a repo root as argv[1].
A contact strip of the frames goes to the path in $SOKKI_STRIP if that is set.

Re-runnable: same input, same bytes out.
"""
import math
import os
import re
import sys

import cairo
import pathops
from fontTools.pens.svgPathPen import SVGPathPen
from fontTools.pens.transformPen import TransformPen
from fontTools.ttLib import TTFont

HERE = os.path.dirname(os.path.abspath(__file__))
REPO = sys.argv[1] if len(sys.argv) > 1 else os.path.dirname(os.path.dirname(HERE))
RES = os.path.join(REPO, "app/src/main/res")

FONT = os.path.expanduser("~/.local/share/fonts/Unknown Vendor/TrueType/Li Xuke/Li_Xuke_Regular.ttf")
KANJIVG = os.path.join(HERE, "kanjivg-0901f.svg")

CHAR = "速"
# Sized like the sister apps' marks (応用管理's 応: about 60 of the 108 units, a 2.4 line):
# 白い熊's launcher shows the whole adaptive layer unmasked, and at 72/108 of this the mark
# looked small and thin beside them (+001).
SIZE = 66.0     # glyph height, swell included
WIDTH = 80.0    # the widest the glyph may get
SWELL = 1.5     # how far the brush strokes are fattened
LINE = 2.5      # the traced line
WIDEN = 1.12          # horizontal stretch
INK = "#FFFF00"

# ------------------------------------------------------------------ geometry --


def glyph_path():
    font = TTFont(FONT)
    gs = font.getGlyphSet()
    name = font.getBestCmap()[ord(CHAR)]
    probe = pathops.Path()
    gs[name].draw(probe.getPen())
    x0, y0, x1, y1 = probe.bounds
    h = SIZE - 2 * SWELL
    k = h / max(x1 - x0, y1 - y0)
    k = min(k, (WIDTH - 2 * SWELL) / ((x1 - x0) * WIDEN))
    mx, my = (x0 + x1) / 2, (y0 + y1) / 2
    # font units (y up) -> layer units (y down), centred on 54,54
    m = (k * WIDEN, 0, 0, -k, 54 - mx * k * WIDEN, 54 + my * k)
    out = pathops.Path()
    gs[name].draw(TransformPen(out.getPen(), m))
    out.simplify()
    return out


def dilate(path, d):
    s = pathops.Path()
    s.addPath(path)
    s.stroke(2 * d, pathops.LineCap.ROUND_CAP, pathops.LineJoin.ROUND_JOIN, 4)
    s.convertConicsToQuads()
    return pathops.op(path, s, pathops.PathOp.UNION)


def ring():
    g = glyph_path()
    outer = dilate(g, SWELL + LINE)
    inner = dilate(g, SWELL)
    r = pathops.op(outer, inner, pathops.PathOp.DIFFERENCE)
    r.simplify()
    return r


def svg_d(path):
    pen = SVGPathPen(None, ntos=lambda v: f"{v:.2f}".rstrip("0").rstrip("."))
    path.draw(pen)
    return pen.getCommands()


# ------------------------------------------------------------------ vectors --

HEADER = '<?xml version="1.0" encoding="utf-8"?>\n'
VECTOR_OPEN = ('<vector xmlns:android="http://schemas.android.com/apk/res/android"\n'
               '    android:width="108dp"\n'
               '    android:height="108dp"\n'
               '    android:viewportWidth="108"\n'
               '    android:viewportHeight="108">\n')


def write(rel, text):
    full = os.path.join(RES, rel)
    os.makedirs(os.path.dirname(full), exist_ok=True)
    with open(full, "w") as fh:
        fh.write(text)
    print("wrote", rel)


def vector_path(d, color, fill_type):
    return (f'  <path\n      android:pathData="{d}"\n      android:fillColor="{color}"\n'
            f'      android:fillType="{fill_type}"/>\n')


def emit_vectors(r):
    d = svg_d(r)
    ft = "evenOdd" if r.fillType in (pathops.FillType.EVEN_ODD,) else "nonZero"
    write("drawable/ic_launcher_sk_background.xml", HEADER + """<!-- shiroikuma-sokki fork: the plain black the 白い熊 速記 mark sits on (tools/icon/emit_icon.py). -->
""" + VECTOR_OPEN + """  <path
      android:pathData="M0,0h108v108h-108z"
      android:fillColor="#FF000000"/>
</vector>
""")
    write("drawable/ic_launcher_sk_foreground.xml", HEADER + """<!-- shiroikuma-sokki fork: the 白い熊 速記 mark — the kanji 速 in a heavy brush hand, traced
     as one yellow outline on black, as the sister apps' marks are.

     The brush is the 李旭科 font (free for commercial use), drawn larger and a little wider and
     swelled; the outline is the difference of two dilations of it. Generated by
     tools/icon/emit_icon.py — edit that, not this file. -->
""" + VECTOR_OPEN + vector_path(d, INK, ft) + "</vector>\n")
    write("drawable/ic_launcher_sk_monochrome.xml", HEADER + """<!-- shiroikuma-sokki fork: the 白い熊 速記 mark for Material You themed icons (Android 13+).
     The same outline as the foreground; the system tints it. Generated by tools/icon/emit_icon.py. -->
""" + VECTOR_OPEN + vector_path(d, "#FF000000", ft) + "</vector>\n")


# ------------------------------------------------------------------ loader --

FRAME = 540
FRAMES = 24
WRITE_END = 16          # frames 0..15 write the ten strokes
HOLD = 21               # held until here
FADE = [0.60, 0.34, 0.14]


def kanjivg_strokes():
    txt = open(KANJIVG).read()
    strokes = []
    for d in re.findall(r' d="([^"]*)"', txt):
        toks = re.findall(r"[MmCcSs]|-?\d*\.?\d+", d)
        i, cur, last, pts, cmd = 0, (0.0, 0.0), None, [], None
        while i < len(toks):
            if toks[i].isalpha():
                cmd = toks[i]
                i += 1
            rel = cmd.islower()

            def p():
                nonlocal i
                x, y = float(toks[i]), float(toks[i + 1])
                i += 2
                return (cur[0] + x, cur[1] + y) if rel else (x, y)
            C = cmd.upper()
            if C == "M":
                cur = p()
                pts.append(cur)
                last = None
                continue
            if C == "C":
                a, b, e = p(), p(), p()
            else:  # S
                a = (2 * cur[0] - last[0], 2 * cur[1] - last[1]) if last else cur
                b, e = p(), p()
            for n in range(1, 13):
                t = n / 12
                u = 1 - t
                pts.append((u ** 3 * cur[0] + 3 * u * u * t * a[0] + 3 * u * t * t * b[0] + t ** 3 * e[0],
                            u ** 3 * cur[1] + 3 * u * u * t * a[1] + 3 * u * t * t * b[1] + t ** 3 * e[1]))
            last, cur = b, e
        strokes.append(pts)
    return strokes


def cairo_path(ctx, path):
    for verb, pts in path.segments:
        if verb == "moveTo":
            ctx.move_to(*pts[0])
        elif verb == "lineTo":
            ctx.line_to(*pts[0])
        elif verb == "curveTo":
            ctx.curve_to(*pts[0], *pts[1], *pts[2])
        elif verb == "qCurveTo":
            x0, y0 = ctx.get_current_point()
            q, e = pts[0], pts[-1]
            ctx.curve_to(x0 + 2 / 3 * (q[0] - x0), y0 + 2 / 3 * (q[1] - y0),
                         e[0] + 2 / 3 * (q[0] - e[0]), e[1] + 2 / 3 * (q[1] - e[1]), *e)
        elif verb == "closePath":
            ctx.close_path()


def emit_loader(r):
    strokes = kanjivg_strokes()
    # KanjiVG's 109 box -> the glyph's box in layer units
    gx0, gy0, gx1, gy1 = r.bounds
    sx0 = min(p[0] for s in strokes for p in s); sx1 = max(p[0] for s in strokes for p in s)
    sy0 = min(p[1] for s in strokes for p in s); sy1 = max(p[1] for s in strokes for p in s)
    mapk = lambda p: (gx0 + (p[0] - sx0) / (sx1 - sx0) * (gx1 - gx0),
                      gy0 + (p[1] - sy0) / (sy1 - sy0) * (gy1 - gy0))
    strokes = [[mapk(p) for p in s] for s in strokes]
    lens = [sum(math.dist(s[i], s[i + 1]) for i in range(len(s) - 1)) for s in strokes]
    total = sum(lens)
    # the view: the finished mark with 14 % air round it
    cx, cy = (gx0 + gx1) / 2, (gy0 + gy1) / 2
    half = max(gx1 - gx0, gy1 - gy0) / 2 * 1.14
    scale = FRAME / (2 * half)
    out = os.path.join(RES, "drawable-nodpi")
    frames = []
    for f in range(FRAMES):
        done = total * min(1.0, (0.5 - 0.5 * math.cos(math.pi * min(1.0, f / (WRITE_END - 1)))))
        k = 1.0 if f < HOLD else FADE[min(f - HOLD, len(FADE) - 1)]
        surf = cairo.ImageSurface(cairo.FORMAT_RGB24, FRAME, FRAME)
        ctx = cairo.Context(surf)
        ctx.set_source_rgb(0, 0, 0)
        ctx.paint()
        ctx.translate(FRAME / 2, FRAME / 2)
        ctx.scale(scale, scale)
        ctx.translate(-cx, -cy)
        # the brush that uncovers the outline: the written part of each stroke, broad
        mask = cairo.ImageSurface(cairo.FORMAT_A8, FRAME, FRAME)
        m = cairo.Context(mask)
        m.set_matrix(ctx.get_matrix())
        m.set_line_width(0.27 * (gy1 - gy0))
        m.set_line_cap(cairo.LINE_CAP_ROUND)
        m.set_line_join(cairo.LINE_JOIN_ROUND)
        left = done
        for s, L in zip(strokes, lens):
            if left <= 0:
                break
            m.move_to(*s[0])
            run = 0.0
            for a, b in zip(s, s[1:]):
                seg = math.dist(a, b)
                if run + seg >= left:
                    t = (left - run) / seg if seg else 1
                    m.line_to(a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t)
                    break
                m.line_to(*b)
                run += seg
            m.stroke()
            left -= L
        if f >= WRITE_END - 1:
            m.set_source_rgba(0, 0, 0, 1)
            m.paint()
        cairo_path(ctx, r)
        ctx.set_fill_rule(cairo.FILL_RULE_EVEN_ODD if r.fillType == pathops.FillType.EVEN_ODD
                          else cairo.FILL_RULE_WINDING)
        ctx.clip()
        ctx.identity_matrix()
        ctx.set_source_rgb(k, k, 0)
        ctx.mask_surface(mask, 0, 0)
        path = os.path.join(out, f"xnotes_frame_{f:02d}.png")
        surf.write_to_png(path)
        frames.append(path)
    print(f"wrote {FRAMES} frames to drawable-nodpi/")
    strip = os.environ.get("SOKKI_STRIP")
    if strip:
        from PIL import Image
        t = FRAME // 4
        im = Image.new("RGB", (t * 8, t * 3))
        for i, p in enumerate(frames):
            im.paste(Image.open(p).convert("RGB").resize((t, t)), ((i % 8) * t, (i // 8) * t))
        im.save(strip)
        print("contact strip:", strip)


def emit_readme_icon(r, px=512):
    """The icon as the README shows it: the whole layer on a black rounded square."""
    surf = cairo.ImageSurface(cairo.FORMAT_ARGB32, px, px)
    ctx = cairo.Context(surf)
    rad = px * 0.22
    ctx.new_sub_path()
    ctx.arc(px - rad, rad, rad, -math.pi / 2, 0)
    ctx.arc(px - rad, px - rad, rad, 0, math.pi / 2)
    ctx.arc(rad, px - rad, rad, math.pi / 2, math.pi)
    ctx.arc(rad, rad, rad, math.pi, 1.5 * math.pi)
    ctx.close_path()
    ctx.set_source_rgb(0, 0, 0)
    ctx.fill()
    ctx.scale(px / 108, px / 108)
    cairo_path(ctx, r)
    ctx.set_source_rgb(1, 1, 0)
    ctx.fill()
    surf.write_to_png(os.path.join(HERE, "sokki-icon.png"))
    print("wrote tools/icon/sokki-icon.png")


if __name__ == "__main__":
    r = ring()
    emit_vectors(r)
    emit_loader(r)
    emit_readme_icon(r)
