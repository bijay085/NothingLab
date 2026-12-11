"""Hero set: Nothing Lab's own original superhero-style Glyphs (spider, web, bat, reactor).

Original drawings made from simple shapes; they are not copies of any studio's official logos.
Reuses the drawing helpers and phone matrices from gen_glyphs3.py. Run: python tools/glyph_generator/gen_glyphs_heroes.py
"""
import json, math, os, sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from gen_glyphs3 import (M4A, M3, ASSETS, TAU, P, R, D, solid, ngon, loop)


def spider(u):
    w = math.sin(TAU * u)
    prims = [D(0, 0.2, 0.24), D(0, -0.18, 0.15)]
    legs = [(-0.22, (0.5, -0.6), (0.92, -0.38)), (-0.08, (0.62, -0.28), (0.98, -0.02)),
            (0.08, (0.62, 0.22), (0.95, 0.5)), (0.26, (0.45, 0.62), (0.7, 0.96))]
    for k, (y0, knee, foot) in enumerate(legs):
        dy = 0.07 * math.sin(TAU * u * 2 + k * 1.3)
        for s in (-1, 1):
            prims.append(P([(s * 0.12, y0 + 0.2), (s * knee[0], knee[1]), (s * foot[0], foot[1] + dy)], False, 0.85))
    return prims


def web(u):
    prims = [P([(0, 0), (math.cos(a), math.sin(a))], False, 0.55) for a in (TAU * k / 8 for k in range(8))]
    for i, r in enumerate((0.32, 0.62, 0.92)):
        wave = 0.5 + 0.5 * math.sin(TAU * (u - i / 3))
        prims.append(P(ngon(r, 8, 0.0), True, 0.45 + 0.55 * wave))
    return prims


def bat(u):
    half = [(0, -0.28), (0.09, -0.58), (0.2, -0.3), (0.5, -0.38), (0.98, -0.2), (0.86, 0.0),
            (0.72, -0.04), (0.56, 0.18), (0.38, 0.02), (0.16, 0.32), (0, 0.22)]
    flap = 0.4 * math.sin(TAU * u)
    right = [(x, y - flap * max(0.0, abs(x) - 0.2)) for x, y in half]
    left = [(-x, y) for x, y in reversed(right)]
    return solid(right + left, 0.2)


def reactor(u):
    glow = 0.5 + 0.5 * math.sin(TAU * u)
    return [R(0, 0, 0.95), R(0, 0, 0.64, 0.7)] + solid(ngon(0.42, 3, -math.pi / 2), 0.3 + 0.5 * glow) + [D(0, 0.03, 0.12, 0.6 + 0.4 * glow)]



ANIMATIONS = [
    ("gen_hero_spider", "Spider", "A spider with wiggling legs", loop(spider, 40, 60)),
    ("gen_hero_web", "Spider Web", "A web with a ripple running outward", loop(web, 40, 60)),
    ("gen_hero_bat", "Bat", "A bat flapping its wings", loop(bat, 40, 60)),
    ("gen_hero_reactor", "Reactor", "A glowing reactor core", loop(reactor, 40, 60)),
]

if __name__ == "__main__":
    for (aid, title, desc, fn) in ANIMATIONS:
        for m in (M4A, M3):
            frames = fn(m)
            n_led = len(m.cells)
            assert all(len(p) == n_led and all(0 <= v <= 255 for v in p) for p, _ in frames), aid
            assert any(max(p) > 0 for p, _ in frames), aid
            data = {"v": m.version, "meta": {"title": title, "description": desc, "author": "Nothing Lab"},
                    "frames": [{"d": d, "p": p} for p, d in frames]}
            with open(os.path.join(ASSETS, m.folder, aid + ".json"), "w", encoding="utf-8") as f:
                json.dump(data, f, separators=(",", ":"))
    print("ok", len(ANIMATIONS))
