"""Generates the Nothing Lab Glyph animations natively for each phone's matrix (no scaling between phones)."""
import json, math, os

ASSETS = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "app", "src", "main", "assets")
W_4A = [5, 9, 11, 11, 13, 13, 13, 13, 13, 11, 11, 9, 5]


class Matrix:
    def __init__(self, side, widths, version, folder, suffix_note):
        self.side, self.widths, self.version, self.folder = side, widths, version, folder
        self.c = (side - 1) / 2
        self.cells = []
        for row, width in enumerate(widths):
            start = (side - width) // 2
            for col in range(width):
                self.cells.append((start + col, row))  # (x, y)


def phone3_widths():
    return [sum(1 for x in range(25) if (x - 12) ** 2 + (y - 12) ** 2 <= 153) for y in range(25)]


M4A = Matrix(13, W_4A, 4, "glyph", "4a")
M3 = Matrix(25, phone3_widths(), 1, "glyph_phone3", "p3")
assert len(M4A.cells) == 137 and len(M3.cells) == 489


def clamp(v):
    return 0.0 if v < 0 else 1.0 if v > 1 else v


def tri(u):
    return 2 * abs(2 * (u % 1) - 1) - 1


def rain(m):
    trail = 5 if m.side == 13 else 9
    length = m.side + trail
    frames = []
    for t in range(length):
        px = []
        for (x, y) in m.cells:
            step = 1 + (x % 2)
            head = ((x * 7 + 3) * 5 + step * t) % length
            k = (head - y) % length
            b = 0.0
            if k <= trail:
                b = (1 - k / trail) ** 1.5
            px.append(round(255 * b))
        frames.append((px, 60))
    return frames


def ripples(m):
    n, rings = 32, 3
    rmax = m.c * 1.25
    w = 0.14 * m.c
    frames = []
    for t in range(n):
        px = []
        for (x, y) in m.cells:
            d = math.hypot(x - m.c, y - m.c)
            b = 0.0
            for k in range(rings):
                r = ((t / n) + k / rings) % 1 * rmax
                fade = 1 - r / rmax
                b = max(b, fade * math.exp(-(((d - r) / w) ** 2)))
            px.append(round(255 * clamp(b * 1.1)))
        frames.append((px, 60))
    return frames


def spiral(m):
    n = 24
    arms = 2 if m.side == 13 else 3
    frames = []
    for t in range(n):
        phase = 2 * math.pi * t / n
        px = []
        for (x, y) in m.cells:
            dx, dy = x - m.c, y - m.c
            theta = math.atan2(dy, dx)
            rn = math.hypot(dx, dy) / m.c
            v = math.cos(arms * theta + 5 * rn - phase)
            b = clamp((v - 0.15) / 0.85) ** 1.4
            px.append(round(255 * b))
        frames.append((px, 55))
    return frames


def bouncing_ball(m):
    n = 60
    rb = 1.3 if m.side == 13 else 2.4
    lim = m.c - rb - 0.6

    def pos(t):
        x = lim * tri(3 * t / n)
        y = lim * tri(2 * t / n + 0.13)
        d = math.hypot(x, y)
        if d > lim:
            x, y = x * lim / d, y * lim / d
        return x, y

    frames = []
    for t in range(n):
        balls = [(pos(t), 1.0), (pos(t - 1), 0.45), (pos(t - 2), 0.2)]
        px = []
        for (x, y) in m.cells:
            b = 0.0
            for ((bx, by), weight) in balls:
                d = math.hypot(x - m.c - bx, y - m.c - by)
                b = max(b, weight * clamp((rb + 0.5 - d) / 1.0))
            px.append(round(255 * b))
        frames.append((px, 50))
    return frames


def radar(m):
    n = 36
    frames = []
    for t in range(n):
        sweep = 2 * math.pi * t / n
        px = []
        for (x, y) in m.cells:
            dx, dy = x - m.c, y - m.c
            ang = math.atan2(dy, dx)
            behind = (sweep - ang) % (2 * math.pi)
            b = (1 - behind / (math.pi * 0.9)) ** 2 if behind < math.pi * 0.9 else 0.0
            rn = math.hypot(dx, dy) / m.c
            ring = 0.25 if abs(rn - 0.5) < 0.5 / m.c * 1.2 or abs(rn - 1.0) < 0.9 / m.c else 0.0
            px.append(round(255 * clamp(max(b, ring))))
        frames.append((px, 50))
    return frames


def heartbeat(m):
    n = 30
    frames = []
    shape = lambda dx, dy: (dx * dx + dy * dy - 1) ** 3 - dx * dx * dy ** 3
    for t in range(n):
        u = t / n
        beat = max(math.exp(-((u - 0.1) / 0.06) ** 2), 0.75 * math.exp(-((u - 0.28) / 0.07) ** 2))
        s = 0.62 + 0.18 * beat
        px = []
        for (x, y) in m.cells:
            dx = (x - m.c) / (m.c * s * 1.25)
            dy = -(y - m.c + m.c * 0.08) / (m.c * s * 1.25)
            v = shape(dx, dy)
            b = clamp(1 - v * 6) if v < 0.15 else 0.0
            px.append(round(255 * clamp(b * (0.55 + 0.45 * beat + 0.2))))
        frames.append((px, 55))
    return frames


def waves(m):
    n = 32
    frames = []
    for t in range(n):
        ph = 2 * math.pi * t / n
        px = []
        for (x, y) in m.cells:
            nx = (x - m.c) / m.c
            ny = (y - m.c) / m.c
            surface = 0.25 * math.sin(3 * nx * math.pi / 1.5 + ph) + 0.12 * math.sin(5 * nx + 2 * ph)
            d = ny - surface
            b = clamp(0.35 + 0.65 * (1 - abs(d) * 4)) if d > 0 else 0.0
            b = max(b, clamp(1 - abs(d) * m.c / 1.1) if abs(d) * m.c < 1.1 else 0.0)
            px.append(round(255 * clamp(b) * (1 if d > 0 and d < 0.9 else 1)))
        frames.append((px, 55))
    return frames


def twinkle(m):
    import random
    rnd = random.Random(7 if m.side == 13 else 11)
    n = 40
    stars = []
    for (x, y) in m.cells:
        if rnd.random() < 0.22:
            stars.append((rnd.random(), 0.5 + rnd.random() * 0.5))
        else:
            stars.append(None)
    frames = []
    for t in range(n):
        px = []
        for s in stars:
            if s is None:
                px.append(0)
                continue
            phase, amp = s
            v = (math.sin(2 * math.pi * (t / n + phase)) + 1) / 2
            px.append(round(255 * amp * v ** 2))
        frames.append((px, 70))
    return frames


def snowfall(m):
    trail = 1
    length = m.side + 2
    frames = []
    for t in range(length * 2):
        px = []
        for (x, y) in m.cells:
            speed = 1 if (x * 5) % 3 else 2
            off = (x * 11 + 4) % length
            pos = (off + t * speed // 2) % length if speed == 1 else (off + t // 2 * 1) % length
            sway = int(round(math.sin((t + x) / 5.0)))
            b = 0.0
            if (y - pos) % length == 0:
                b = 1.0
            elif (y - pos) % length == length - 1:
                b = 0.3
            px.append(round(255 * b) if (x + sway) % 3 != 1 else 0)
        frames.append((px, 90))
    return frames


def breathing(m):
    n = 40
    frames = []
    for t in range(n):
        u = (1 - math.cos(2 * math.pi * t / n)) / 2
        r = m.c * (0.25 + 0.75 * u)
        px = []
        for (x, y) in m.cells:
            d = math.hypot(x - m.c, y - m.c)
            b = clamp((r + 0.7 - d) / 1.4)
            px.append(round(255 * b * (0.4 + 0.6 * u)))
        frames.append((px, 60))
    return frames


ANIMATIONS = [
    ("gen_rain", "Rain", "Raindrops falling down the matrix", rain),
    ("gen_ripples", "Ripples", "Rings spreading from the centre", ripples),
    ("gen_spiral", "Spiral", "A slowly turning spiral", spiral),
    ("gen_bouncing_ball", "Bouncing Ball", "A ball bouncing around the circle", bouncing_ball),
    ("gen_radar", "Radar", "A radar sweep turning around the circle", radar),
    ("gen_heartbeat", "Heartbeat", "A heart that beats", heartbeat),
    ("gen_waves", "Waves", "Water waves rolling across", waves),
    ("gen_twinkle", "Twinkle", "Stars twinkling", twinkle),
    ("gen_snowfall", "Snowfall", "Snow drifting down", snowfall),
    ("gen_breathing", "Breathing", "A glow that grows and fades slowly", breathing),
]

for (aid, title, desc, fn) in ANIMATIONS:
    for m in (M4A, M3):
        frames = fn(m)
        n_led = len(m.cells)
        assert all(len(p) == n_led and all(0 <= v <= 255 for v in p) for p, _ in frames)
        data = {
            "v": m.version,
            "meta": {"title": title, "description": desc, "author": "Nothing Lab"},
            "frames": [{"d": d, "p": p} for p, d in frames],
        }
        path = os.path.join(ASSETS, m.folder, aid + ".json")
        with open(path, "w", encoding="utf-8") as f:
            json.dump(data, f, separators=(",", ":"))
        print(path, len(frames), "frames", os.path.getsize(path), "bytes")
