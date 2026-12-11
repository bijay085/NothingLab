"""Second batch of generated Glyph animations; reuses the Matrix setup from gen_glyphs.py."""
import json, math, os, random

src = open(os.path.join(os.path.dirname(os.path.abspath(__file__)), "gen_glyphs.py"), encoding="utf-8").read()
exec(src.split("def rain(m)")[0])  # Matrix, M4A, M3, clamp, tri, ASSETS


def img(m, fn, n, d):
    frames = []
    for t in range(n):
        frames.append(([round(255 * clamp(fn(x - m.c, y - m.c, t / n))) for (x, y) in m.cells], d))
    return frames


def pulse_ring(m):
    return img(m, lambda x, y, u: math.exp(-((math.hypot(x, y) - u * m.c * 1.2) / (0.1 * m.c + 0.5)) ** 2) * (1 - u), 24, 50)


def scanline(m):
    return img(m, lambda x, y, u: max(0, 1 - abs(y - (u * 2 - 1) * (m.c + 2)) / 1.6) ** 1.5, 30, 45)


def equalizer(m):
    def f(x, y, u):
        col = int(round(x + m.c))
        h = (math.sin(2 * math.pi * (u * (1 + col % 3) + col * 0.37)) + 1) / 2
        top = m.c - h * (m.c * 1.8)
        return 1.0 if y >= top and col % 2 == 0 else 0.0
    return img(m, f, 24, 70)


def plasma_flow(m):
    return img(m, lambda x, y, u: ((math.sin(x * 0.9 / (m.c / 6) * 0.6 + 2 * math.pi * u) + math.sin(y * 0.7 / (m.c / 6) * 0.6 + 4 * math.pi * u) + math.sin(math.hypot(x, y) * 0.5 / (m.c / 6) + 2 * math.pi * u)) / 3 + 1) / 2 ** 1, 30, 60)


def orbit(m):
    def f(x, y, u):
        b = 0.0
        for k in range(3):
            a = 2 * math.pi * (u + k / 3)
            r = m.c * 0.6
            d = math.hypot(x - r * math.cos(a), y - r * math.sin(a))
            b = max(b, clamp(1.4 - d / (0.12 * m.c + 0.3)))
        return b
    return img(m, f, 36, 45)


def checker(m):
    k = 2 if m.side == 13 else 4
    return img(m, lambda x, y, u: 1.0 if (int(math.floor((x + m.c) / k)) + int(math.floor((y + m.c) / k)) + (1 if u >= 0.5 else 0)) % 2 == 0 else 0.0, 2, 450)


def lightning(m):
    rnd = random.Random(9)
    bolt = []
    x = 0.0
    for yy in range(m.side):
        x += rnd.uniform(-1, 1) * (m.side / 13)
        x = max(-m.c * 0.5, min(m.c * 0.5, x))
        bolt.append(x)
    seq = [0, 0, 0, 1.0, 0.3, 0.8, 0.1, 0, 0, 0]
    frames = []
    for lvl in seq:
        px = []
        for (x0, y0) in m.cells:
            d = abs((x0 - m.c) - bolt[y0])
            b = clamp(1.3 - d / (0.1 * m.c + 0.5)) * lvl
            b = max(b, 0.25 * lvl * (1 - math.hypot(x0 - m.c, y0 - m.c) / m.c))
            px.append(round(255 * clamp(b)))
        frames.append((px, 70 if lvl else 250))
    return frames


def dot_loader(m):
    n = 12

    def f(x, y, u):
        a = math.atan2(y, x) / (2 * math.pi) % 1
        r = math.hypot(x, y) / m.c
        if abs(r - 0.7) > 0.5 / m.c * 2.4:
            return 0.0
        k = int(a * n)
        head = int(u * n)
        behind = (head - k) % n
        return (1 - behind / 6) if behind < 6 else 0.1
    return img(m, f, n, 80)


def diagonal_wipe(m):
    return img(m, lambda x, y, u: 1.0 if (x + y) < (u * 2.4 - 1.2) * m.side else (0.4 if (x + y) < (u * 2.4 - 1.2) * m.side + 3 else 0.0), 30, 45)


def tunnel(m):
    return img(m, lambda x, y, u: (math.cos(2 * math.pi * (math.hypot(x, y) / m.c * 2.5 + u)) + 1) / 2 if True else 0, 24, 55)


def pinwheel(m):
    def f(x, y, u):
        a = math.atan2(y, x) - 2 * math.pi * u
        return 1.0 if math.cos(4 * a) > 0.2 else 0.0
    return img(m, f, 24, 55)


def eye(m):
    seq = [1, 1, 1, 1, 1, 0.8, 0.5, 0.2, 0.05, 0.2, 0.5, 0.8, 1, 1, 1, 1]
    frames = []
    for o in seq:
        px = []
        for (x, y) in m.cells:
            dx, dy = (x - m.c) / m.c, (y - m.c) / m.c
            lid = o * 0.55
            inside = abs(dy) < lid * (1 - dx * dx) if True else False
            if inside:
                pupil = math.hypot(dx, dy) < 0.28
                px.append(255 if pupil else 90)
            else:
                outline = abs(abs(dy) - lid * (1 - dx * dx)) < 0.07 and abs(dx) < 0.95
                px.append(200 if outline else 0)
        frames.append((px, 100 if o > 0.9 else 60))
    return frames


def diamonds(m):
    return img(m, lambda x, y, u: (math.cos(2 * math.pi * ((abs(x) + abs(y)) / m.c * 1.5 - u)) + 1) / 2 ** 1, 24, 55)


def comet(m):
    n = 40
    frames = []
    for t in range(n):
        px = []
        for (x, y) in m.cells:
            b = 0.0
            for k in range(8):
                a = 2 * math.pi * ((t - k * 0.6) / n)
                r = m.c * (0.75 - 0.25 * math.sin(a * 2))
                d = math.hypot(x - m.c - r * math.cos(a), y - m.c - r * math.sin(a))
                b = max(b, (1 - k / 8) ** 1.5 * clamp(1.3 - d / (0.1 * m.c + 0.5)))
            px.append(round(255 * b))
        frames.append((px, 45))
    return frames


def spinner(m):
    def f(x, y, u):
        r = math.hypot(x, y) / m.c
        if abs(r - 0.7) > 0.12 + 0.6 / m.c:
            return 0.0
        a = (math.atan2(y, x) / (2 * math.pi) - u) % 1
        return (1 - a / 0.6) if a < 0.6 else 0.0
    return img(m, f, 30, 40)


ANIMATIONS = [
    ("gen_pulse_ring", "Pulse Ring", "A ring that pulses out from the centre", pulse_ring),
    ("gen_scanline", "Scanline", "A line scanning down the matrix", scanline),
    ("gen_equalizer", "Equalizer", "Music equalizer bars", equalizer),
    ("gen_plasma_flow", "Plasma Flow", "Slow flowing plasma", plasma_flow),
    ("gen_orbit", "Orbit", "Three dots orbiting the centre", orbit),
    ("gen_checker", "Checkerboard", "A checkerboard that flips", checker),
    ("gen_lightning", "Lightning", "A bolt of lightning", lightning),
    ("gen_dot_loader", "Dot Loader", "A ring loader chasing its tail", dot_loader),
    ("gen_diagonal_wipe", "Diagonal Wipe", "A diagonal wipe across", diagonal_wipe),
    ("gen_tunnel", "Tunnel", "Rings rushing in", tunnel),
    ("gen_pinwheel", "Pinwheel", "A spinning pinwheel", pinwheel),
    ("gen_eye", "Eye", "An eye that blinks", eye),
    ("gen_diamonds", "Diamonds", "Diamond ripples", diamonds),
    ("gen_comet", "Comet", "A comet with a tail", comet),
    ("gen_spinner", "Spinner", "A rotating arc loader", spinner),
]

for (aid, title, desc, fn) in ANIMATIONS:
    for m in (M4A, M3):
        frames = fn(m)
        n_led = len(m.cells)
        assert all(len(p) == n_led and all(0 <= v <= 255 for v in p) for p, _ in frames), aid
        assert any(max(p) > 0 for p, _ in frames), aid
        data = {"v": m.version, "meta": {"title": title, "description": desc, "author": "Nothing Lab"},
                "frames": [{"d": d, "p": p} for p, d in frames]}
        path = os.path.join(ASSETS, m.folder, aid + ".json")
        with open(path, "w", encoding="utf-8") as f:
            json.dump(data, f, separators=(",", ":"))
print("ok", len(ANIMATIONS))
