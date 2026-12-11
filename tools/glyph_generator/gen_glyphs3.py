"""Third batch: Nothing Lab's own notification, trigger and general (animated and still) Glyphs, drawn natively for each phone's matrix.

Notification Glyphs use simple generic symbols (chat bubble, envelope, play button...), not app logos.
Reuses the Matrix setup from gen_glyphs.py. Run: python tools/glyph_generator/gen_glyphs3.py
"""
import json, math, os

src = open(os.path.join(os.path.dirname(os.path.abspath(__file__)), "gen_glyphs.py"), encoding="utf-8").read()
exec(src.split("def rain(m)")[0])  # Matrix, M4A, M3, clamp, tri, ASSETS

TAU = 2 * math.pi


# ---- tiny vector drawing in unit coordinates (-1..1, y down) -------------------------------
def seg_dist(x, y, a, b):
    ax, ay = a
    bx, by = b
    dx, dy = bx - ax, by - ay
    t = 0.0 if dx == dy == 0 else clamp(((x - ax) * dx + (y - ay) * dy) / (dx * dx + dy * dy))
    return math.hypot(x - ax - t * dx, y - ay - t * dy)


def poly_dist(x, y, pts, closed):
    n = len(pts)
    last = n if closed else n - 1
    return min(seg_dist(x, y, pts[i], pts[(i + 1) % n]) for i in range(last))


def inside(x, y, pts):
    hit = False
    j = len(pts) - 1
    for i in range(len(pts)):
        xi, yi = pts[i]
        xj, yj = pts[j]
        if (yi > y) != (yj > y) and x < (xj - xi) * (y - yi) / (yj - yi) + xi:
            hit = not hit
        j = i
    return hit


def sd_round_box(x, y, cx, cy, hx, hy, r):
    qx, qy = abs(x - cx) - (hx - r), abs(y - cy) - (hy - r)
    return math.hypot(max(qx, 0), max(qy, 0)) + min(max(qx, qy), 0) - r


def in_arc(x, y, cx, cy, a0, a1):
    ang = math.degrees(math.atan2(y - cy, x - cx))
    return (ang - a0) % 360 <= (a1 - a0) % 360


def coverage(prim, x, y, px, t):
    """0..1 coverage of one primitive at (x, y). px = size of one LED in unit coordinates."""
    kind, p = prim[0], prim[1]
    if kind == "p":
        d = poly_dist(x, y, p[0], p[1])
        return clamp(0.5 + (t / 2 - d) / (0.6 * px))
    if kind == "r":
        cx, cy, r = p
        return clamp(0.5 + (t / 2 - abs(math.hypot(x - cx, y - cy) - r)) / (0.6 * px))
    if kind == "d":
        cx, cy, r = p
        return clamp(0.5 - (math.hypot(x - cx, y - cy) - r) / px)
    if kind == "a":
        cx, cy, r, a0, a1 = p
        if in_arc(x, y, cx, cy, a0, a1):
            d = abs(math.hypot(x - cx, y - cy) - r)
        else:
            e0 = (cx + r * math.cos(math.radians(a0)), cy + r * math.sin(math.radians(a0)))
            e1 = (cx + r * math.cos(math.radians(a1)), cy + r * math.sin(math.radians(a1)))
            d = min(math.hypot(x - e0[0], y - e0[1]), math.hypot(x - e1[0], y - e1[1]))
        return clamp(0.5 + (t / 2 - d) / (0.6 * px))
    if kind == "b":
        cx, cy, hx, hy, rad = p
        return clamp(0.5 + (t / 2 - abs(sd_round_box(x, y, cx, cy, hx, hy, rad))) / (0.6 * px))
    if kind == "f":  # filled polygon, optionally only below y = ymin
        pts, ymin = p
        if y < ymin or not inside(x, y, pts):
            return 0.0
        return 1.0
    if kind == "c":  # crescent: outer disk minus inner disk
        ox, oy, orad, ix, iy, irad = p
        outer = clamp(0.5 - (math.hypot(x - ox, y - oy) - orad) / px)
        inner = clamp(0.5 - (math.hypot(x - ix, y - iy) - irad) / px)
        return clamp(outer - inner)
    raise ValueError(kind)


def P(pts, closed=False, g=1.0):
    return ("p", (pts, closed), g)


def R(cx, cy, r, g=1.0):
    return ("r", (cx, cy, r), g)


def D(cx, cy, r, g=1.0):
    return ("d", (cx, cy, r), g)


def A(cx, cy, r, a0, a1, g=1.0):
    return ("a", (cx, cy, r, a0, a1), g)


def B(cx, cy, hx, hy, rad, g=1.0):
    return ("b", (cx, cy, hx, hy, rad), g)


def F(pts, ymin=-9.0, g=1.0):
    return ("f", (pts, ymin), g)


def C(ox, oy, orad, ix, iy, irad, g=1.0):
    return ("c", (ox, oy, orad, ix, iy, irad), g)


# ---- notification icons: simple pixel-friendly versions of each app's icon ------------------
def handset(cx, cy, s):
    return [P([(cx - 0.3 * s, cy - 0.3 * s), (cx + 0.3 * s, cy + 0.3 * s)]),
            D(cx - 0.3 * s, cy - 0.3 * s, 0.13 * s), D(cx + 0.3 * s, cy + 0.3 * s, 0.13 * s)]


def solid_handset(cx, cy, s, g=1.0):
    ccx, ccy, r, hw = cx + 0.3 * s, cy - 0.3 * s, 0.5 * s, 0.17 * s
    angs = [95 + 5 * k for k in range(0, 18)]  # 95..180 degrees, bowed toward the lower left
    outer = [(ccx + (r + hw) * math.cos(math.radians(a)), ccy + (r + hw) * math.sin(math.radians(a))) for a in angs]
    inner = [(ccx + (r - hw) * math.cos(math.radians(a)), ccy + (r - hw) * math.sin(math.radians(a))) for a in angs]
    pads = []
    for a in (95, 180):  # earpiece and mouthpiece, pushed in toward the bend
        ex, ey = ccx + r * math.cos(math.radians(a)), ccy + r * math.sin(math.radians(a))
        ix, iy = ccx - ex, ccy - ey
        n = math.hypot(ix, iy)
        pads.append(D(ex + 0.12 * s * ix / n, ey + 0.12 * s * iy / n, 0.27 * s, g))
    return [F(outer + inner[::-1], -9.0, g)] + pads


def whatsapp(u):
    return [R(0, -0.05, 0.72), P([(-0.5, 0.45), (-0.72, 0.84), (-0.2, 0.64)])] + handset(0, -0.05, 0.62)


def viber(u):
    return [B(0, -0.1, 0.74, 0.6, 0.3), P([(-0.35, 0.44), (-0.5, 0.84), (-0.05, 0.48)])] + handset(0, -0.1, 0.62)


def messenger(u):
    return [R(0, -0.05, 0.72), P([(-0.5, 0.48), (-0.7, 0.82), (-0.2, 0.64)]),
            P([(0.12, -0.42), (-0.2, 0.0), (0.2, 0.0), (-0.12, 0.38)])]


def gmail(u):
    return [P([(-0.8, 0.52), (-0.8, -0.52), (0, 0.12), (0.8, -0.52), (0.8, 0.52)]),
            P([(-0.8, 0.52), (-0.55, 0.52)]), P([(0.55, 0.52), (0.8, 0.52)])]


def outlook(u):
    return [B(0, 0, 0.8, 0.72, 0.16), R(0.0, 0.0, 0.34)]


def instagram(u):
    return [B(0, 0, 0.78, 0.78, 0.34), R(0, 0, 0.3), D(0.5, -0.5, 0.06)]


def facebook(u):
    return [P([(0.12, 0.78), (0.12, -0.3), (0.25, -0.6), (0.55, -0.66)]), P([(-0.28, -0.02), (0.55, -0.02)])]


def discord(u):
    return [B(0, -0.05, 0.78, 0.52, 0.32), D(-0.28, -0.05, 0.14), D(0.28, -0.05, 0.14),
            P([(-0.55, 0.45), (-0.72, 0.8)]), P([(0.55, 0.45), (0.72, 0.8)])]


def xbox(u):
    return [R(0, 0, 0.78), P([(-0.34, -0.34), (0.34, 0.34)]), P([(0.34, -0.34), (-0.34, 0.34)])]


def youtube(u):
    return [B(0, 0, 0.82, 0.56, 0.26), F([(-0.2, -0.3), (0.32, 0), (-0.2, 0.3)])]


def reddit(u):
    return [R(0, 0.2, 0.55), D(-0.22, 0.14, 0.1), D(0.22, 0.14, 0.1), P([(-0.24, 0.38), (0, 0.5), (0.24, 0.38)]),
            D(-0.6, -0.05, 0.12), D(0.6, -0.05, 0.12), P([(0, -0.36), (0.2, -0.78)]), D(0.3, -0.8, 0.09)]


def x_cross(u):
    return [P([(-0.62, -0.62), (0.62, 0.62)]), P([(0.62, -0.62), (-0.62, 0.62)])]


def twitch(u):
    return [P([(-0.65, -0.7), (0.65, -0.7), (0.65, 0.15), (0.2, 0.15), (-0.05, 0.55), (-0.05, 0.15), (-0.65, 0.15)], True),
            P([(-0.2, -0.4), (-0.2, -0.05)]), P([(0.28, -0.4), (0.28, -0.05)])]


def threads(u):
    return [A(0, 0, 0.76, 40, 320), R(0.02, 0.1, 0.3)]


def tiktok(u):
    def note(dx, dy, g):
        return [D(-0.25 + dx, 0.5 + dy, 0.27, g), P([(0.0 + dx, 0.5 + dy), (0.0 + dx, -0.7 + dy)], False, g),
                P([(0.0 + dx, -0.7 + dy), (0.12 + dx, -0.45 + dy), (0.32 + dx, -0.36 + dy), (0.58 + dx, -0.32 + dy)], False, g)]
    return note(-0.2, 0.0, 0.22) + note(0.2, 0.0, 0.22) + note(0.0, 0.0, 1.0)

def linkedin(u):
    return [D(-0.55, -0.6, 0.13), P([(-0.55, -0.25), (-0.55, 0.75)]), P([(-0.05, -0.25), (-0.05, 0.75)]), P([(-0.05, 0.15), (0.15, -0.2), (0.6, -0.15), (0.6, 0.75)])]


def telegram(u):
    return [P([(-0.85, -0.02), (0.85, -0.6), (0.25, 0.78), (-0.12, 0.18)], True), P([(-0.12, 0.18), (0.85, -0.6)])]


def teams(u):
    return [P([(-0.62, -0.5), (0.62, -0.5)]), P([(0, -0.5), (0, 0.72)]), D(0.5, 0.35, 0.1)]


def spotify(u):
    return [D(0, 0, 0.86, 0.28), R(0, 0, 0.86, 0.75)] + [A(0, 0.7, r, -135, -45, g) for r, g in ((1.05, 1.0), (0.7, 0.85), (0.36, 0.7))]

def phonepe(u):
    return [P([(-0.3, 0.8), (-0.3, -0.7), (0.25, -0.7), (0.58, -0.45), (0.58, -0.1), (0.25, 0.15), (-0.3, 0.15)])]


def snapchat(u):
    return [A(0, -0.1, 0.5, -180, 0), P([(-0.5, -0.1), (-0.5, 0.6), (-0.25, 0.4), (0, 0.6), (0.25, 0.4), (0.5, 0.6), (0.5, -0.1)]),
            D(-0.2, -0.1, 0.07), D(0.2, -0.1, 0.07)]


def google(u):
    return [A(0, 0, 0.74, 0, 320), P([(0.04, 0), (0.74, 0)])]


def messages(u):
    return [B(0, -0.1, 0.76, 0.52, 0.22), P([(-0.35, 0.4), (-0.5, 0.8), (-0.05, 0.44)]),
            P([(-0.42, -0.25), (0.42, -0.25)]), P([(-0.42, 0.02), (0.1, 0.02)])]


def phone_call(u):
    return solid_handset(-0.18, 0.2, 1.15) + [A(0.12, -0.12, r, -85, -5, g) for r, g in ((0.55, 0.9), (0.85, 0.55))]

def calendar(u):
    return [B(0, 0.12, 0.76, 0.66, 0.12), P([(-0.76, -0.2), (0.76, -0.2)]), P([(-0.4, -0.72), (-0.4, -0.38)]),
            P([(0.4, -0.72), (0.4, -0.38)]), D(0.22, 0.32, 0.12)]


def slack(u):
    return [P([(-0.2, -0.75), (-0.38, 0.75)]), P([(0.38, -0.75), (0.2, 0.75)]), P([(-0.72, -0.28), (0.72, -0.28)]),
            P([(-0.72, 0.28), (0.72, 0.28)])]


def signal(u):
    return [R(0, 0, 0.5), P([(-0.38, 0.38), (-0.55, 0.62), (-0.2, 0.52)])] + \
        [D(0.84 * math.cos(TAU * k / 8), 0.84 * math.sin(TAU * k / 8), 0.07) for k in range(8)]


def paytm(u):
    return [rect(-0.7, -0.35, 0.7, 0.6)._replace(2, 0.28) if False else F([(-0.7, -0.3), (0.7, -0.3), (0.7, 0.6), (-0.7, 0.6)], -9.0, 0.28),
            B(0, 0.15, 0.78, 0.55, 0.14), P([(-0.5, -0.5), (0.35, -0.5)], False, 0.8), D(0.42, 0.15, 0.13)]

def amazon(u):
    return [R(-0.05, -0.18, 0.36), P([(0.31, -0.5), (0.31, 0.2)]), A(0, 0.15, 0.72, 25, 155), P([(0.52, 0.5), (0.7, 0.34)])]

def pinterest(u):
    return [R(0, 0, 0.82, 0.55), P([(-0.1, -0.15), (-0.28, 0.62)]),
            P([(-0.18, -0.5), (0.12, -0.5), (0.3, -0.3), (0.28, -0.02), (0.08, 0.15), (-0.14, 0.12)])]


def netflix(u):
    return [P([(-0.38, 0.7), (-0.38, -0.7)], False, 0.7), P([(0.38, -0.7), (0.38, 0.7)], False, 0.7),
            F([(-0.38, -0.7), (-0.18, -0.7), (0.38, 0.7), (0.18, 0.7)])]


def zoom(u):
    return [F([(-0.75, -0.38), (0.3, -0.38), (0.3, 0.38), (-0.75, 0.38)], -9.0, 0.28), B(-0.22, 0, 0.53, 0.4, 0.1),
            F([(0.42, -0.1), (0.85, -0.42), (0.85, 0.42), (0.42, 0.1)])]


def skype(u):
    return [R(0, 0, 0.84, 0.5),
            P([(0.32, -0.32), (0.18, -0.48), (-0.18, -0.48), (-0.36, -0.28), (-0.18, -0.05), (0.18, 0.05), (0.36, 0.28),
               (0.18, 0.48), (-0.18, 0.48), (-0.32, 0.32)])]


def uber(u):
    return [B(0, 0, 0.82, 0.82, 0.18, 0.55),
            P([(-0.28, -0.42), (-0.28, 0.12), (-0.14, 0.4), (0.14, 0.4), (0.28, 0.12), (0.28, -0.42)])]


# ---- trigger symbols (animated through u) ---------------------------------------------------
def rect(x0, y0, x1, y1):
    return F([(x0, y0), (x1, y0), (x1, y1), (x0, y1)])


# Triggers keep at least one empty LED between separate parts, so nothing merges on the 13x13 matrix.
def desk(u):
    # screen with two lines of text typed one after the other, then a blinking cursor
    l1 = min(1.0, u / 0.35)
    l2 = min(1.0, max(0.0, (u - 0.4) / 0.35))
    prims = [B(0, -0.15, 0.8, 0.5, 0.08), P([(0, 0.35), (0, 0.62)]), P([(-0.4, 0.68), (0.4, 0.68)])]
    if l1 > 0.05:
        prims.append(P([(-0.55, -0.33), (-0.55 + 1.1 * l1, -0.33)]))
    if l2 > 0.05:
        prims.append(P([(-0.55, 0.0), (-0.55 + 0.7 * l2, 0.0)]))
    if u > 0.78 and (u * 4) % 1 < 0.5:
        prims.append(rect(0.2, -0.05, 0.3, 0.05))
    return prims


def cup(u):
    # open mug: walls and base only, steam leaves through the mouth
    prims = [P([(-0.45, -0.05), (-0.45, 0.45), (-0.3, 0.7), (0.3, 0.7), (0.45, 0.45), (0.45, -0.05)]),
             A(0.45, 0.2, 0.27, -90, 90)]
    for k, x in enumerate((-0.2, 0.2)):
        ph = (u + k / 2) % 1
        pts = [(x + 0.07 * math.sin(TAU * (ph * 2 + j / 3)), -0.3 - 0.6 * j / 3) for j in range(4)]
        prims.append(P(pts, False, 0.3 + 0.7 * math.sin(math.pi * ph)))
    return prims


def dumbbell(u):
    y = -0.4 * (1 - math.cos(TAU * u)) / 2  # rests low, lifts up, comes back
    return [rect(-0.75, y - 0.4, -0.42, y + 0.4), rect(0.42, y - 0.4, 0.75, y + 0.4),
            rect(-0.42, y - 0.08, 0.42, y + 0.08)]


def moon(u):
    tw = lambda k: 0.5 + 0.5 * (math.sin(TAU * (u + k / 3)) + 1) / 2
    return [C(0, 0, 0.78, 0.32, -0.1, 0.62), D(0.55, -0.62, 0.09, tw(0)), D(0.62, 0.0, 0.09, tw(1)),
            D(0.8, 0.65, 0.09, tw(2))]


def droplet(u):
    pts = [(0, -0.82)] + [(0.52 * math.cos(math.radians(a)), 0.2 + 0.52 * math.sin(math.radians(a)))
                          for a in range(-25, 206, 15)]
    level = 0.75 - 1.3 * u
    return [P(pts, True), F(pts, level)]


def cigarette(u):
    ember = 0.4 + 0.6 * ((math.sin(TAU * u * 2) + 1) / 2)
    prims = [rect(-0.82, 0.42, 0.45, 0.75), ("f", ([(0.6, 0.42), (0.75, 0.42), (0.75, 0.75), (0.6, 0.75)], -9.0), ember)]
    for k in range(2):  # two puffs, one after the other, both leaving the glowing tip
        ph = (u + k / 2) % 1
        pts = [(0.68 + 0.1 * math.sin(TAU * (ph * 2 + j / 3)), 0.2 - 0.9 * j / 3) for j in range(4)]
        prims.append(P(pts, False, 0.5 + 0.5 * math.sin(math.pi * ph)))
    return prims


# ---- general Glyphs: animated loops and still designs ---------------------------------------
def solid(pts, fill=0.4):
    """A shape with a dim fill and a bright outline."""
    return [F(pts, -9.0, fill), P(pts, True)]


def circle_pts(cx, cy, r, a0=0, a1=360, step=15):
    return [(cx + r * math.cos(math.radians(a)), cy + r * math.sin(math.radians(a))) for a in range(a0, a1 + 1, step)]


def wifi(u):
    lit = int(u * 4)  # 0 = dot only ... 3 = all arcs
    prims = [D(0, 0.55, 0.11)]
    for k, r in enumerate((0.4, 0.75, 1.1)):
        prims.append(A(0, 0.55, r, -135, -45, 1.0 if k < lit else 0.18))
    return prims


def sun(u):
    prims = [D(0, 0, 0.36)]
    for k in range(8):
        a = TAU * k / 8 + u * TAU / 8
        prims.append(P([(0.58 * math.cos(a), 0.58 * math.sin(a)), (0.9 * math.cos(a), 0.9 * math.sin(a))], False,
                       0.55 + 0.45 * (1 + math.sin(TAU * (u * 2 + k / 8))) / 2))
    return prims


def helix(u):
    a, b = [], []
    for i in range(25):
        x = -0.9 + 1.8 * i / 24
        a.append((x, 0.5 * math.sin(TAU * (x * 0.55 + u))))
        b.append((x, 0.5 * math.sin(TAU * (x * 0.55 + u) + math.pi)))
    return [P(a, False, 1.0), P(b, False, 0.45)]


def chomper(u):
    mouth = 5 + 40 * abs(math.sin(TAU * u * 2))
    pts = [(-0.25, 0.0)] + circle_pts(-0.25, 0.0, 0.62, int(mouth), int(360 - mouth), 10)
    prims = [F(pts), D(-0.3, -0.3, 0.07, 0.0)]
    for k in range(2):
        x = 0.95 - 0.55 * ((u * 2 + k / 2) % 1)
        prims.append(D(x, 0.0, 0.1, 1.0 if x > 0.5 else 0.0))
    return prims


def chevrons(u):
    prims = []
    for k in range(3):
        ph = (u + k / 3) % 1
        y = 0.75 - 1.5 * ph
        prims.append(P([(-0.5, y + 0.22), (0, y - 0.22), (0.5, y + 0.22)], False, math.sin(math.pi * ph)))
    return prims


def heart_still(u=0):
    pts = []
    for a in range(0, 360, 10):
        t = math.radians(a)
        pts.append((0.053 * 16 * math.sin(t) ** 3,
                    -0.053 * (13 * math.cos(t) - 5 * math.cos(2 * t) - 2 * math.cos(3 * t) - math.cos(4 * t)) + 0.1))
    return solid(pts, 0.5)


def smile_still(u=0):
    return [R(0, 0, 0.86), D(-0.3, -0.25, 0.11), D(0.3, -0.25, 0.11), A(0, 0.02, 0.5, 25, 155)]


def star_still(u=0):
    pts = []
    for k in range(10):
        r = 0.92 if k % 2 == 0 else 0.4
        a = -math.pi / 2 + k * math.pi / 5
        pts.append((r * math.cos(a), r * math.sin(a) + 0.05))
    return solid(pts, 0.5)


def bolt_still(u=0):
    return solid([(0.2, -0.9), (-0.5, 0.15), (-0.08, 0.15), (-0.22, 0.9), (0.5, -0.2), (0.08, -0.2)], 0.55)


def home_still(u=0):
    return [P([(-0.85, -0.05), (0.0, -0.8), (0.85, -0.05)]), P([(-0.6, -0.05), (-0.6, 0.78), (0.6, 0.78), (0.6, -0.05)]),
            F([(-0.15, 0.2), (0.15, 0.2), (0.15, 0.78), (-0.15, 0.78)], -9.0, 0.6)]


def lock_still(u=0):
    return [F([(-0.52, -0.02), (0.52, -0.02), (0.52, 0.8), (-0.52, 0.8)], -9.0, 0.5), B(0, 0.39, 0.52, 0.41, 0.08),
            A(0, -0.12, 0.34, 180, 360), P([(-0.34, -0.12), (-0.34, -0.02)]), P([(0.34, -0.12), (0.34, -0.02)]),
            D(0, 0.35, 0.1)]


def check_still(u=0):
    return [R(0, 0, 0.86, 0.5), P([(-0.5, 0.0), (-0.15, 0.38), (0.5, -0.4)])]


# ---- animation ------------------------------------------------------------------------------
def notification(symbol):
    def make(m):
        px = 1 / m.c
        t = (1.1 if m.c < 10 else 1.7) * px
        pos = {cell: i for i, cell in enumerate(m.cells)}
        n, frames = 30, []
        for f in range(n):
            u = f / n
            s = 1 + 0.07 * math.sin(TAU * u)
            gain = 0.78 + 0.22 * math.sin(TAU * u + math.pi / 2)
            prims = symbol(u)
            icon = []
            for (cx, cy) in m.cells:
                x, y = (cx - m.c) / m.c, (cy - m.c) / m.c
                icon.append(max(coverage(p, x / s, y / s, px / s, t) * p[2] for p in prims) * gain)
            # The ripple only lights LEDs that are not on or next to the icon, so the icon stays clean.
            ring_r = 0.72 + 0.5 * u
            out = []
            for i, (cx, cy) in enumerate(m.cells):
                near = max(icon[pos[(cx + dx, cy + dy)]] for dx in (-1, 0, 1) for dy in (-1, 0, 1)
                           if (cx + dx, cy + dy) in pos)
                v = icon[i]
                if near < 0.05:
                    x, y = (cx - m.c) / m.c, (cy - m.c) / m.c
                    v = 0.4 * (1 - u) * clamp(0.5 + (t / 2 - abs(math.hypot(x, y) - ring_r)) / px)
                out.append(round(255 * clamp(v)))
            frames.append((out, 50))
        return frames
    return make


def trigger(symbol):
    def make(m):
        px = 1 / m.c
        t = (1.1 if m.c < 10 else 1.7) * px
        n, frames = 40, []
        for f in range(n):
            u = f / n
            prims = symbol(u)
            out = []
            for (cx, cy) in m.cells:
                x, y = (cx - m.c) / m.c, (cy - m.c) / m.c
                out.append(round(255 * clamp(max(coverage(p, x, y, px, t) * p[2] for p in prims))))
            frames.append((out, 60))
        return frames
    return make


def spin_square(u):
    def sq(r, a, g):
        return P([(r * math.cos(a + k * math.pi / 2), r * math.sin(a + k * math.pi / 2)) for k in range(4)], True, g)
    return [sq(0.95, math.pi / 4 + u * math.pi / 2, 1.0), sq(0.45, math.pi / 4 - u * math.pi / 2, 0.55)]


def dot_wave(u):
    return [D(-0.8 + 0.4 * k, 0.4 * math.sin(TAU * (u - k / 5)), 0.15) for k in range(5)]


def pong(u):
    t = (u * 2) % 1
    bx, by = 0.6 * (4 * abs(t - 0.5) - 1), 0.5 * math.sin(TAU * u * 3)
    return [D(bx, by, 0.12), rect(-0.97, by * 0.7 - 0.3, -0.8, by * 0.7 + 0.3), rect(0.8, by * 0.7 - 0.3, 0.97, by * 0.7 + 0.3)]


def ecg(u):
    key = [(0, 0), (0.3, 0), (0.35, -0.25), (0.4, 0), (0.44, 0), (0.48, -0.85), (0.53, 0.5), (0.57, 0), (1, 0)]
    def f(v):
        for (x0, y0), (x1, y1) in zip(key, key[1:]):
            if x0 <= v <= x1:
                return y0 + (y1 - y0) * (v - x0) / (x1 - x0)
        return 0.0
    return [P([(-0.95 + 1.9 * i / 48, f(((i / 48) - u) % 1)) for i in range(49)])]


def typing(u):
    return [D(-0.5 + 0.5 * k, -0.3 * max(0.0, math.sin(TAU * (u - k / 6))), 0.15) for k in range(3)]


def crescent_still(u=0):
    return [C(0, 0, 0.78, 0.32, -0.1, 0.62)]


def sunshine_still(u=0):
    prims = [D(0, 0, 0.38)]
    for k in range(8):
        a = TAU * k / 8
        prims.append(P([(0.62 * math.cos(a), 0.62 * math.sin(a)), (0.92 * math.cos(a), 0.92 * math.sin(a))], False, 0.85))
    return prims


def envelope_still(u=0):
    return [F([(-0.78, -0.5), (0.78, -0.5), (0.78, 0.5), (-0.78, 0.5)], -9.0, 0.3), B(0, 0, 0.82, 0.58, 0.08),
            P([(-0.8, -0.5), (0, 0.08), (0.8, -0.5)])]


def camera_still(u=0):
    return [B(0, 0.12, 0.85, 0.55, 0.12), R(0, 0.12, 0.28), F([(-0.3, -0.58), (0.3, -0.58), (0.4, -0.35), (-0.4, -0.35)], -9.0, 0.8),
            D(0.58, -0.08, 0.06)]


def key_still(u=0):
    return [R(-0.45, 0, 0.32), P([(-0.13, 0), (0.85, 0)]), P([(0.5, 0), (0.5, 0.35)]), P([(0.85, 0), (0.85, 0.35)])]


def sh(pts, dx=0.0, dy=0.0):
    return [(x + dx, y + dy) for x, y in pts]


def ngon(r, n, a0):
    return [(r * math.cos(a0 + TAU * k / n), r * math.sin(a0 + TAU * k / n)) for k in range(n)]


def rocket(u):
    off = 0.06 * math.sin(TAU * u * 2)
    body = sh([(0, -0.85), (0.26, -0.35), (0.26, 0.3), (-0.26, 0.3), (-0.26, -0.35)], 0, off)
    return solid(body, 0.55) + [F(sh([(0.26, 0.05), (0.52, 0.4), (0.26, 0.3)], 0, off), -9.0, 0.8),
                                F(sh([(-0.26, 0.05), (-0.52, 0.4), (-0.26, 0.3)], 0, off), -9.0, 0.8),
                                F(sh([(-0.14, 0.45), (0.14, 0.45), (0, 0.75 + 0.2 * abs(math.sin(TAU * u * 3)))], 0, off), -9.0, 0.75)]


def wind(u):
    prims = []
    for k, y in enumerate((-0.5, 0.0, 0.5)):
        prims.append(P([(x / 10, y + 0.14 * math.sin(TAU * (x / 14 - u + k / 3))) for x in range(-9, 10)], False,
                       0.55 + 0.45 * (k % 2)))
    return prims


def drop(u):
    if u < 0.5:
        return [D(0, -0.8 + 1.6 * (u / 0.5) ** 1.5, 0.13)]
    ph = (u - 0.5) / 0.5
    return [R(0, 0.5, 0.15 + 0.8 * ph, 1 - ph)]


def butterfly(u):
    w = 0.12 + 0.88 * abs(math.cos(TAU * u))
    up = [(0.06, -0.12), (0.85, -0.7), (0.9, -0.1)]
    lo = [(0.06, 0.0), (0.6, 0.72), (0.5, 0.1)]
    prims = [P([(0, -0.5), (0, 0.55)])]
    for sg in (1, -1):
        for pts in (up, lo):
            prims += solid([(sg * x * w, y) for x, y in pts][::sg], 0.5)
    return prims


def cradle(u):
    sw = math.sin(TAU * u)
    a = [max(0.0, sw) * 0.55, 0, 0, 0, max(0.0, -sw) * 0.55]
    prims = [P([(-0.85, -0.8), (0.85, -0.8)], False, 0.6)]
    for k in range(5):
        x = -0.68 + 0.34 * k
        bx = x - 1.15 * math.sin(a[k]) if k == 0 else (x + 1.15 * math.sin(a[k]) if k == 4 else x)
        by = -0.7 + 1.15 * math.cos(a[k])
        prims += [P([(x, -0.8), (bx, by)], False, 0.4), D(bx, by, 0.11)]
    return prims


def signal_bars(u):
    lit = int(u * 5)
    prims = []
    for k in range(4):
        x, h = -0.6 + 0.4 * k, 0.35 + 0.3 * k
        prims.append(F([(x - 0.08, 0.8 - h), (x + 0.08, 0.8 - h), (x + 0.08, 0.8), (x - 0.08, 0.8)], -9.0, 1.0 if k < lit else 0.18))
    return prims


def snake(u):
    prims = []
    for k in range(7):
        sp = (u * 6.0 - k * 0.42) % 6.0
        seg, r = int(sp // 1.5), sp % 1.5 - 0.75
        x, y = [(r, -0.75), (0.75, r), (-r, 0.75), (-0.75, -r)][seg]
        prims.append(D(x, y, 0.13, max(0.2, 1 - 0.13 * k)))
    return prims


def traffic_light(u):
    on = int(u * 3)
    return [B(0, 0, 0.42, 0.9, 0.12, 0.6)] + [D(0, -0.52 + 0.52 * k, 0.2, 1.0 if k == on else 0.15) for k in range(3)]


def hexagon(u):
    return [P(ngon(0.92, 6, u * math.pi / 3), True), P(ngon(0.45, 6, -u * math.pi / 3), True, 0.55)]


def triangle(u):
    return [P(ngon(0.92, 3, -math.pi / 2 + u * TAU / 3), True), P(ngon(0.4, 3, math.pi / 2 - u * TAU / 3), True, 0.55)]


def bounce(u):
    y = 0.68 - 1.3 * 4 * u * (1 - u)
    return [D(0, y, 0.2), P([(-0.5, 0.95), (0.5, 0.95)], False, 0.4)]


def zigzag(u):
    tri = lambda v: 2 * abs(2 * (v % 1) - 1) - 1
    return [P([(-0.95 + 1.9 * i / 40, 0.4 * tri(-0.95 / 0.6 + 1.9 * i / 40 / 0.6 + u)) for i in range(41)])]


def wiper(u):
    th = math.radians(-90 + 55 * math.sin(TAU * u))
    return [D(0, 0.8, 0.1), P([(0, 0.8), (0.95 * math.cos(th), 0.8 + 0.95 * math.sin(th))]), A(0, 0.8, 1.15, -145, -35, 0.3)]


def bar_chart(u):
    prims = []
    for k in range(4):
        h = 0.3 + 1.0 * (1 + math.sin(TAU * (u + k / 4))) / 2
        x = -0.6 + 0.4 * k
        prims.append(F([(x - 0.09, 0.85 - h), (x + 0.09, 0.85 - h), (x + 0.09, 0.85), (x - 0.09, 0.85)], -9.0, 1.0))
    return prims


def dot_ring(u):
    prims = []
    for k in range(8):
        d = (u * 8 - k) % 8
        a = TAU * k / 8
        prims.append(D(0.7 * math.cos(a), 0.7 * math.sin(a), 0.14, max(0.12, 1 - d / 6)))
    return prims


def refresh(u):
    prims = []
    base = u * math.pi
    for k in range(2):
        a0 = base + k * math.pi
        e = a0 + math.radians(120)
        tip = (0.62 * math.cos(e), 0.62 * math.sin(e))
        tan, nor = (-math.sin(e), math.cos(e)), (math.cos(e), math.sin(e))
        prims += [A(0, 0, 0.62, math.degrees(a0), math.degrees(e)),
                  P([(tip[0] - 0.26 * tan[0] + 0.2 * nor[0], tip[1] - 0.26 * tan[1] + 0.2 * nor[1]), tip,
                     (tip[0] - 0.26 * tan[0] - 0.2 * nor[0], tip[1] - 0.26 * tan[1] - 0.2 * nor[1])])]
    return prims


def sparkle_still(u=0):
    return solid([(0, -0.9), (0.18, -0.18), (0.9, 0), (0.18, 0.18), (0, 0.9), (-0.18, 0.18), (-0.9, 0), (-0.18, -0.18)], 0.6)


def crown_still(u=0):
    return solid([(-0.8, 0.45), (-0.8, -0.4), (-0.4, 0.0), (0, -0.6), (0.4, 0.0), (0.8, -0.4), (0.8, 0.45)], 0.5) + \
        [P([(-0.8, 0.8), (0.8, 0.8)])]


def umbrella_still(u=0):
    return solid(circle_pts(0, 0, 0.88, 180, 360, 15), 0.5) + [P([(0, 0), (0, 0.7)]), A(-0.17, 0.7, 0.17, 0, 180)]


def tree_still(u=0):
    return solid([(0, -0.9), (0.45, -0.3), (-0.45, -0.3)], 0.5) + solid([(0, -0.15), (0.7, 0.5), (-0.7, 0.5)], 0.5) + \
        [rect(-0.1, 0.62, 0.1, 0.9)]


def fish_still(u=0):
    body = [(-0.1 + 0.62 * math.cos(math.radians(a)), 0.38 * math.sin(math.radians(a))) for a in range(0, 360, 15)]
    return solid(body, 0.4) + solid([(0.55, 0), (0.92, -0.36), (0.92, 0.36)], 0.4) + [D(-0.38, -0.08, 0.07)]


def gamepad_still(u=0):
    return [B(0, 0.1, 0.88, 0.48, 0.26), P([(-0.45, -0.08), (-0.45, 0.28)]), P([(-0.63, 0.1), (-0.27, 0.1)]),
            D(0.38, 0.0, 0.09), D(0.6, 0.22, 0.09)]


def sad_still(u=0):
    return [R(0, 0, 0.86), D(-0.3, -0.2, 0.11), D(0.3, -0.2, 0.11), A(0, 0.78, 0.45, 205, 335)]


def cat_still(u=0):
    return [R(0, 0.1, 0.62), P([(-0.58, -0.2), (-0.6, -0.85), (-0.15, -0.5)]), P([(0.58, -0.2), (0.6, -0.85), (0.15, -0.5)]),
            D(-0.24, 0.05, 0.09), D(0.24, 0.05, 0.09), D(0, 0.3, 0.06, 0.8)]


def robot_still(u=0):
    return [B(0, 0.2, 0.65, 0.55, 0.1), P([(0, -0.35), (0, -0.7)]), D(0, -0.82, 0.08), D(-0.25, 0.1, 0.12), D(0.25, 0.1, 0.12),
            P([(-0.3, 0.45), (0.3, 0.45)]), rect(-0.88, 0.05, -0.72, 0.4), rect(0.72, 0.05, 0.88, 0.4)]


def flag_still(u=0):
    return [P([(-0.6, -0.9), (-0.6, 0.9)])] + solid([(-0.5, -0.8), (0.75, -0.55), (-0.5, 0.05)], 0.55)


def hourglass(u):
    # sand runs down, then the glass turns over and the next round starts from the same picture
    run = 0.78
    q = min(1.0, u / run)
    ang = 0.0
    if u > run:
        s = (u - run) / (1 - run)
        ang = math.pi * s * s * (3 - 2 * s)
    prims = [P([(-0.55, -0.85), (0.55, -0.85)]), P([(-0.55, 0.85), (0.55, 0.85)]),
             P([(-0.45, -0.8), (0.45, -0.8), (0.0, -0.05)], True, 0.7), P([(-0.45, 0.8), (0.45, 0.8), (0.0, 0.05)], True, 0.7),
             F([(-0.3, -0.7), (0.3, -0.7), (0.0, -0.1)], -0.7 + 0.6 * q, 0.9),
             F([(-0.3, 0.7), (0.3, 0.7), (0.0, 0.7 - 0.6 * q)], -9.0, 0.9)]
    if u < run and q < 0.95:
        prims.append(P([(0, -0.05), (0, 0.5)], False, 0.8))
    return prims, ang


def flame(u):
    tip = 0.1 * math.sin(TAU * u * 2)
    pts = [(tip, -0.9 + 0.05 * math.sin(TAU * u * 3))] + circle_pts(0, -0.3, 0.38, -35, 215, 15)
    return solid(pts, 0.6) + [D(0, -0.25, 0.1, 0.3), rect(-0.2, 0.2, 0.2, 0.68), P([(-0.55, 0.78), (0.55, 0.78)])]


def flower(u):
    prims = [D(0, -0.3, 0.15)]
    for k in range(6):
        a = TAU * k / 6 + u * TAU / 6
        prims.append(D(0.5 * math.cos(a), -0.3 + 0.5 * math.sin(a), 0.14, 0.85))
    prims.append(P([(0, 0.42), (0, 0.92)], False, 0.8))
    return prims


def coin_flip(u):
    p = (u * 2) % 2  # two faces per loop; each face is held flat and readable, then flips fast
    face, f = int(p), p - int(p)
    if f < 0.15:
        w = math.sin(math.pi / 2 * f / 0.15)
    elif f < 0.85:
        w = 1.0
    else:
        w = math.cos(math.pi / 2 * (f - 0.85) / 0.15)
    pts = [(0.92 * max(w, 0.08) * math.cos(math.radians(a)), 0.92 * math.sin(math.radians(a))) for a in range(0, 360, 15)]
    prims = solid(pts, 0.2)
    if w > 0.5:
        if face == 0:  # heads: H
            prims += [P([(-0.34 * w, -0.55), (-0.34 * w, 0.55)]), P([(0.34 * w, -0.55), (0.34 * w, 0.55)]),
                      P([(-0.34 * w, 0), (0.34 * w, 0)])]
        else:  # tails: T
            prims += [P([(-0.42 * w, -0.55), (0.42 * w, -0.55)]), P([(0, -0.55), (0, 0.55)])]
    return prims


def dice(u):
    face = int(u * 6) + 1
    pos = {1: [(0, 0)], 2: [(-1, -1), (1, 1)], 3: [(-1, -1), (0, 0), (1, 1)], 4: [(-1, -1), (1, -1), (-1, 1), (1, 1)],
           5: [(-1, -1), (1, -1), (0, 0), (-1, 1), (1, 1)], 6: [(-1, -1), (1, -1), (-1, 0), (1, 0), (-1, 1), (1, 1)]}[face]
    # pips sit on every other LED so they never touch each other or the edge
    return [B(0, 0, 0.88, 0.88, 0.18)] + [D(0.5 * x, 0.5 * y, 0.09) for x, y in pos]


def gear(u):
    pts = []
    for k in range(8):
        a = k * 45 + u * 45
        for off, r in ((-11, 0.62), (-7, 0.95), (7, 0.95), (11, 0.62)):
            ar = math.radians(a + off)
            pts.append((r * math.cos(ar), r * math.sin(ar)))
    return [F(pts), D(0, 0, 0.24, -1.0)]


def fire(u):
    def tongue(cx, W, h, ph, g):
        sway = 0.16 * math.sin(TAU * (u * 2 + ph))
        hh = h * (1 + 0.1 * math.sin(TAU * (u * 3 + ph)))
        left, right = [], []
        for i in range(0, 13):
            tt = i / 12
            hw = W * (1 - tt) ** 1.1 * (0.35 + 0.65 * math.sin(min(tt * 4, 1) * math.pi / 2))
            x, y = cx + sway * tt * tt, 0.9 - tt * hh
            left.append((x - hw, y))
            right.append((x + hw, y))
        return F(left + right[::-1], -9.0, g)
    prims = [tongue(-0.55, 0.34, 1.05, 0.3, 0.75), tongue(0.55, 0.34, 1.25, 0.65, 0.75), tongue(0.0, 0.6, 1.75, 0.0, 0.85),
             tongue(0.0, 0.3, 1.0, 0.15, 1.0), P([(-0.85, 0.93), (0.85, 0.93)], False, 0.6)]
    for k in range(3):
        ph = (u + k / 3) % 1
        prims.append(D(-0.3 + 0.3 * k + 0.08 * math.sin(TAU * (ph * 2 + k)), -0.2 - 0.6 * ph, 0.07, math.sin(math.pi * ph)))
    return prims


def fireworks(u):
    prims = []
    for cx, cy, start in ((-0.25, -0.3, 0.0), (0.3, -0.1, 0.5)):
        if (u - start) % 1.0 >= 0.5:
            continue
        s = ((u - start) % 1.0) * 2
        if s < 0.3:  # rocket climbing with a short trail
            y = 0.95 + (cy - 0.95) * (s / 0.3)
            prims += [D(cx, y, 0.08), P([(cx, y + 0.45), (cx, y + 0.1)], False, 0.45)]
        else:  # starburst: rays shoot out, then droop and fade
            t = (s - 0.3) / 0.7
            fade = (1 - t) ** 0.6
            head = 0.62 * (1 - (1 - t) ** 2)
            tail = max(0.0, head - 0.4 * (1 - t))
            drop = 0.35 * t * t
            for k in range(12):
                a = TAU * k / 12 + 0.26
                prims.append(P([(cx + tail * math.cos(a), cy + tail * math.sin(a) + drop),
                                (cx + head * math.cos(a), cy + head * math.sin(a) + drop)], False, fade))
    return prims


def cloud_outline(scale=1.0, dx=0.0, dy=0.0):
    """Bumpy-topped, flat-bottomed cloud: the outline of a few overlapping discs and a base."""
    discs = [(-0.5, 0.15, 0.28), (-0.15, -0.15, 0.38), (0.3, -0.05, 0.3), (0.55, 0.18, 0.24)]

    def inside(x, y):
        return any(math.hypot(x - cx, y - cy) <= r for cx, cy, r in discs) or (-0.5 <= x <= 0.55 and 0.15 <= y <= 0.43)
    pts = []
    for a in range(0, 360, 6):
        c, s = math.cos(math.radians(a)), math.sin(math.radians(a))
        for k in range(140, -1, -1):
            r = k * 0.01
            if inside(0.02 + r * c, 0.1 + r * s):
                pts.append(((0.02 + r * c) * scale + dx, (0.1 + r * s) * scale + dy))
                break
    return pts


def cloud_still(u=0):
    return solid(cloud_outline(1.1, 0.0, -0.05), 0.5)


def cloud_rain(u):
    prims = solid(cloud_outline(0.85, 0.0, -0.4), 0.5)
    for k, x in enumerate((-0.45, 0.0, 0.45)):
        ph = (u + k / 3) % 1
        y = 0.25 + 0.55 * ph
        prims.append(P([(x, y), (x - 0.04, y + 0.2)], False, math.sin(math.pi * ph)))
    return prims


def alien_still(u=0):
    pts = []
    for a in range(0, 360, 10):
        r = math.radians(a)
        pts.append((0.74 * math.cos(r) * (1 - 0.5 * max(0.0, math.sin(r)) ** 1.5), -0.1 + (0.72 if math.sin(r) < 0 else 0.9) * math.sin(r)))
    return solid(pts, 0.75) + [F([(-0.66, -0.3), (-0.1, 0.02), (-0.2, 0.32), (-0.55, 0.1)], -9.0, -1.0),
                               F([(0.66, -0.3), (0.1, 0.02), (0.2, 0.32), (0.55, 0.1)], -9.0, -1.0),
                               D(0, 0.55, 0.07, -1.0)]


def loop(symbol, n=40, ms=60):
    def make(m):
        px = 1 / m.c
        t = (1.1 if m.c < 10 else 1.7) * px
        cells = [((cx - m.c) / m.c, (cy - m.c) / m.c) for (cx, cy) in m.cells]
        frames = []
        for f in range(n):
            res = symbol(f / n)
            prims, ang = res if isinstance(res, tuple) else (res, 0.0)
            pos = [p for p in prims if p[2] >= 0]
            holes = [p for p in prims if p[2] < 0]
            ca, sa = math.cos(ang), math.sin(ang)
            row = []
            for x, y in cells:
                xr, yr = x * ca + y * sa, -x * sa + y * ca  # sample the picture turned back by ang
                v = max((coverage(p, xr, yr, px, t) * p[2] for p in pos), default=0.0)
                for h in holes:
                    v *= 1 - coverage(h, xr, yr, px, t)
                row.append(round(255 * clamp(v)))
            frames.append((row, ms))
        return frames
    return make


def still(symbol):
    return loop(symbol, 1, 1000)


ANIMATIONS = [
    ("gen_hourglass", "Hourglass", "Sand running through an hourglass", loop(hourglass, 40, 80)),
    ("gen_wifi", "Wi-Fi", "Signal arcs lighting up one by one", loop(wifi, 32, 90)),
    ("gen_sun", "Sun", "A sun with turning rays", loop(sun, 40, 70)),
    ("gen_helix", "Helix", "Two strands twisting", loop(helix, 40, 60)),
    ("gen_chomper", "Chomper", "A chomping mouth eating dots", loop(chomper, 40, 70)),
    ("gen_gear", "Gear", "A turning gear", loop(gear, 36, 60)),
    ("gen_chevrons", "Chevrons", "Arrows rising up", loop(chevrons, 40, 60)),
    ("gen_static_heart", "Heart", "A still heart", still(heart_still)),
    ("gen_static_smile", "Smile", "A still smiley", still(smile_still)),
    ("gen_static_star", "Star", "A still star", still(star_still)),
    ("gen_static_bolt", "Lightning Bolt", "A still lightning bolt", still(bolt_still)),
    ("gen_static_home", "Home", "A still house", still(home_still)),
    ("gen_static_lock", "Lock", "A still padlock", still(lock_still)),
    ("gen_static_check", "Check", "A still check mark", still(check_still)),
    ("gen_spin_square", "Spinning Square", "Two squares turning in opposite ways", loop(spin_square, 40, 60)),
    ("gen_dot_wave", "Dot Wave", "A wave of bouncing dots", loop(dot_wave, 40, 60)),
    ("gen_candle", "Candle Flame", "A flickering candle flame", loop(flame, 40, 70)),
    ("gen_pong", "Pong", "A ball bouncing between two paddles", loop(pong, 40, 60)),
    ("gen_ecg", "ECG", "A heart monitor line", loop(ecg, 40, 60)),
    ("gen_typing", "Typing", "Three dots bouncing like someone typing", loop(typing, 36, 60)),
    ("gen_flower", "Flower", "A flower with turning petals", loop(flower, 36, 60)),
    ("gen_static_crescent", "Crescent", "A still crescent moon", still(crescent_still)),
    ("gen_static_sunshine", "Sunshine", "A still sun", still(sunshine_still)),
    ("gen_static_envelope", "Envelope", "A still envelope", still(envelope_still)),
    ("gen_static_camera", "Camera", "A still camera", still(camera_still)),
    ("gen_static_key", "Key", "A still key", still(key_still)),
    ("gen_rocket", "Rocket", "A rocket with a flickering flame", loop(rocket, 40, 70)),
    ("gen_wind", "Wind", "Wind lines drifting by", loop(wind, 40, 60)),
    ("gen_drop", "Water Drop", "A drop falling and rippling", loop(drop, 40, 60)),
    ("gen_butterfly", "Butterfly", "A butterfly flapping its wings", loop(butterfly, 32, 50)),
    ("gen_cradle", "Cradle", "A swinging balls cradle", loop(cradle, 40, 50)),
    ("gen_signal_bars", "Signal Bars", "Signal bars filling up", loop(signal_bars, 30, 100)),
    ("gen_coin_flip", "Coin Flip", "A coin spinning on its edge", loop(coin_flip, 32, 50)),
    ("gen_snake", "Snake", "A snake circling the edge", loop(snake, 48, 50)),
    ("gen_traffic_light", "Traffic Light", "A traffic light changing", loop(traffic_light, 30, 150)),
    ("gen_hexagon", "Hexagon", "Two hexagons turning against each other", loop(hexagon, 40, 60)),
    ("gen_triangle", "Triangle", "Two triangles turning against each other", loop(triangle, 40, 60)),
    ("gen_bounce", "Bounce", "A ball bouncing on the floor", loop(bounce, 30, 40)),
    ("gen_zigzag", "Zigzag", "A zigzag line sliding by", loop(zigzag, 40, 50)),
    ("gen_wiper", "Wiper", "A windshield wiper sweeping", loop(wiper, 40, 50)),
    ("gen_dice", "Dice", "A die rolling through its faces", loop(dice, 30, 150)),
    ("gen_bar_chart", "Bar Chart", "Bars rising and falling", loop(bar_chart, 40, 60)),
    ("gen_dot_ring", "Dot Ring", "A ring of dots chasing each other", loop(dot_ring, 32, 60)),
    ("gen_refresh", "Refresh", "Two arrows chasing round", loop(refresh, 40, 60)),
    ("gen_static_sparkle", "Sparkle", "A still sparkle", still(sparkle_still)),
    ("gen_static_crown", "Crown", "A still crown", still(crown_still)),
    ("gen_static_umbrella", "Umbrella", "A still umbrella", still(umbrella_still)),
    ("gen_static_tree", "Tree", "A still pine tree", still(tree_still)),
    ("gen_static_fish", "Fish", "A still fish", still(fish_still)),
    ("gen_static_gamepad", "Gamepad", "A still game controller", still(gamepad_still)),
    ("gen_static_sad", "Sad Face", "A still sad face", still(sad_still)),
    ("gen_static_cat", "Cat", "A still cat face", still(cat_still)),
    ("gen_static_robot", "Robot", "A still robot", still(robot_still)),
    ("gen_static_flag", "Flag", "A still flag", still(flag_still)),
    ("gen_rainy_cloud", "Rainy Cloud", "A cloud with falling rain", loop(cloud_rain, 40, 60)),
    ("gen_static_cloud", "Cloud", "A still cloud", still(cloud_still)),
    ("gen_static_alien", "Alien", "A still alien", still(alien_still)),
    ("gen_fire", "Fire", "Flickering flames with rising sparks", loop(fire, 40, 60)),
    ("gen_fireworks", "Fireworks", "Rockets rising and bursting into sparks", loop(fireworks, 48, 60)),
    ("whatsapp_notification", "WhatsApp notification", "A chat bubble with a phone", notification(whatsapp)),
    ("gmail_notification", "Gmail notification", "An envelope with an M", notification(gmail)),
    ("instagram_notification", "Instagram notification", "A camera icon", notification(instagram)),
    ("facebook_notification", "Facebook notification", "The f in a square", notification(facebook)),
    ("messenger_notification", "Messenger notification", "A chat bubble with a bolt", notification(messenger)),
    ("discord_notification", "Discord notification", "A friendly face", notification(discord)),
    ("google_notification", "Google notification", "A G", notification(google)),
    ("xbox_notification", "Xbox notification", "A ring with a cross", notification(xbox)),
    ("youtube_notification", "YouTube notification", "A play button", notification(youtube)),
    ("reddit_notification", "Reddit notification", "A friendly alien face", notification(reddit)),
    ("viber_notification", "Viber notification", "A bubble with a phone", notification(viber)),
    ("outlook_notification", "Outlook notification", "An O in a square", notification(outlook)),
    ("x_notification", "X notification", "An X", notification(x_cross)),
    ("twitch_notification", "Twitch notification", "A chat box", notification(twitch)),
    ("linkedin_notification", "LinkedIn notification", "The in badge", notification(linkedin)),
    ("tiktok_notification", "TikTok notification", "A music note", notification(tiktok)),
    ("telegram_notification", "Telegram notification", "A paper plane in a circle", notification(telegram)),
    ("teams_notification", "Teams notification", "A T in a square", notification(teams)),
    ("spotify_notification", "Spotify notification", "A circle with sound waves", notification(spotify)),
    ("threads_notification", "Threads notification", "A looping @", notification(threads)),
    ("phonepe_notification", "PhonePe notification", "A P in a square", notification(phonepe)),
    ("snapchat_notification", "Snapchat notification", "A ghost", notification(snapchat)),
    ("messages_notification", "Messages notification", "A text message", notification(messages)),
    ("phone_notification", "Phone notification", "A ringing phone", notification(phone_call)),
    ("calendar_notification", "Calendar notification", "A calendar page", notification(calendar)),
    ("slack_notification", "Slack notification", "A hash sign", notification(slack)),
    ("signal_notification", "Signal notification", "A bubble with a dotted ring", notification(signal)),
    ("paytm_notification", "Paytm notification", "A wallet", notification(paytm)),
    ("amazon_notification", "Amazon notification", "An a with a smile", notification(amazon)),
    ("pinterest_notification", "Pinterest notification", "A P in a ring", notification(pinterest)),
    ("netflix_notification", "Netflix notification", "An N", notification(netflix)),
    ("zoom_notification", "Zoom notification", "A video camera", notification(zoom)),
    ("skype_notification", "Skype notification", "An S in a ring", notification(skype)),
    ("uber_notification", "Uber notification", "A U in a square", notification(uber)),
    ("work_notification_trigger", "Work time", "A desk screen with a blinking cursor", trigger(desk)),
    ("coffee_trigger", "Coffee/Tea time", "A cup with rising steam", trigger(cup)),
    ("cigarette_puff_trigger", "Cigarette Puff", "A cigarette with drifting smoke", trigger(cigarette)),
    ("weight_training_trigger", "Weight Training", "A dumbbell being lifted", trigger(dumbbell)),
    ("night_night_trigger", "Night Night", "A moon with twinkling stars", trigger(moon)),
    ("water_reminder_trigger", "Water reminder", "A drop filling with water", trigger(droplet)),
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