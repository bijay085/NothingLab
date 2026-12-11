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


def fireworks(m):
    rnd = random.Random(5)
    bursts = [(rnd.uniform(-0.4, 0.4) * m.c, rnd.uniform(-0.5, 0.2) * m.c) for _ in range(3)]
    n = 45
    frames = []
    for t in range(n):
        px = []
        for (x, y) in m.cells:
            b = 0.0
            for i, (bx, by) in enumerate(bursts):
                lt = (t - i * 14) / 16
                if 0 <= lt <= 1:
                    d = math.hypot(x - m.c - bx, y - m.c - by)
                    r = lt * m.c * 0.75
                    b = max(b, math.exp(-((d - r) / (0.12 * m.c + 0.4)) ** 2) * (1 - lt))
            px.append(round(255 * clamp(b)))
        frames.append((px, 55))
    return frames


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


def digital_rain(m):
    rnd = random.Random(3)
    length = m.side + 12
    cols = {}
    for (x, y) in m.cells:
        cols.setdefault(x, (rnd.randrange(length), rnd.choice([1, 1, 2])))
    frames = []
    for t in range(length):
        px = []
        for (x, y) in m.cells:
            off, sp = cols[x]
            head = (off + t * sp) % length
            k = (head - y) % length
            b = (1 - k / 10) ** 2 if k < 10 else 0.0
            if k == 0:
                b = 1.0
            px.append(round(255 * b))
        frames.append((px, 55))
    return frames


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


def clock(m):
    def f(x, y, u):
        r = math.hypot(x, y)
        b = 0.0
        if abs(r - m.c * 0.95) < 0.7:
            b = 0.25
        for (ang, ln, w) in ((2 * math.pi * u - math.pi / 2, 0.85, 0.7), (2 * math.pi * u / 12 - math.pi / 2, 0.5, 0.9)):
            for s in range(0, 20):
                p = ln * m.c * s / 19
                d = math.hypot(x - p * math.cos(ang), y - p * math.sin(ang))
                b = max(b, clamp(1.2 - d / (w * (0.12 * m.c + 0.4))))
        return b
    return img(m, f, 60, 100)


def fire(m):
    rnd = random.Random(4)
    n = 30
    seeds = [[rnd.random() for _ in range(m.side)] for _ in range(n)]
    def f_t(t):
        def f(x, y, u):
            xi = int(x + m.c)
            yy = (y + m.c) / (m.side - 1)
            width = 1 - abs(x) / (m.c * 0.9)
            height = 0.45 + 0.4 * seeds[t][xi] * width + 0.15 * math.sin(2 * math.pi * (t / n) * 3 + xi)
            top = 1 - yy
            return clamp((height * width - top * 0.9) * 2.2) if width > 0 else 0.0
        return f
    frames = []
    for t in range(n):
        frames.append(([round(255 * clamp(f_t(t)(x - m.c, y - m.c, 0))) for (x, y) in m.cells], 60))
    return frames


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


def bubbles(m):
    rnd = random.Random(12)
    n = 48
    bs = [(rnd.uniform(-0.7, 0.7) * m.c, rnd.uniform(0, 1), rnd.uniform(0.9, 1.7) if m.side == 13 else rnd.uniform(1.6, 3.2), rnd.choice([1, 2])) for _ in range(5 if m.side == 13 else 7)]
    frames = []
    for t in range(n):
        px = []
        for (x, y) in m.cells:
            b = 0.0
            for (bx, ph, rr, sp) in bs:
                cy = m.c * 1.3 - ((t / n * sp + ph) % 1) * m.c * 2.7
                cx = bx + math.sin((t / n + ph) * 2 * math.pi * 2) * 0.8
                d = math.hypot(x - m.c - cx, y - m.c - cy)
                b = max(b, clamp(1 - abs(d - rr) / 0.9))
            px.append(round(255 * b))
        frames.append((px, 60))
    return frames


ANIMATIONS = [
    ("gen_pulse_ring", "Pulse Ring", "A ring that pulses out from the centre", pulse_ring),
    ("gen_scanline", "Scanline", "A line scanning down the matrix", scanline),
    ("gen_equalizer", "Equalizer", "Music equalizer bars", equalizer),
    ("gen_plasma_flow", "Plasma Flow", "Slow flowing plasma", plasma_flow),
    ("gen_fireworks", "Fireworks", "Bursts of fireworks", fireworks),
    ("gen_orbit", "Orbit", "Three dots orbiting the centre", orbit),
    ("gen_checker", "Checkerboard", "A checkerboard that flips", checker),
    ("gen_digital_rain", "Digital Rain", "Falling green-screen code", digital_rain),
    ("gen_lightning", "Lightning", "A bolt of lightning", lightning),
    ("gen_dot_loader", "Dot Loader", "A ring loader chasing its tail", dot_loader),
    ("gen_clock", "Clock", "A turning clock", clock),
    ("gen_fire", "Fire", "Flickering flames", fire),
    ("gen_diagonal_wipe", "Diagonal Wipe", "A diagonal wipe across", diagonal_wipe),
    ("gen_tunnel", "Tunnel", "Rings rushing in", tunnel),
    ("gen_pinwheel", "Pinwheel", "A spinning pinwheel", pinwheel),
    ("gen_eye", "Eye", "An eye that blinks", eye),
    ("gen_diamonds", "Diamonds", "Diamond ripples", diamonds),
    ("gen_comet", "Comet", "A comet with a tail", comet),
    ("gen_spinner", "Spinner", "A rotating arc loader", spinner),
    ("gen_bubbles", "Rising Bubbles", "Bubbles floating up", bubbles),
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
