"""Builds the Orrery and Cosmic Wish models and their flat icons from the block geometry of GPT's wish study.

python tools/build-wish-models.py <folder with the first Cosmic Wish's holo_*.json>
The holograms are in the repository's history up to alpha.64, in models/item/wish_motion.

File: int colours, each 4 x rgb (one per wish kind), alpha, glow, phase; int parts, each a name, int quads,
and per quad 12 shorts (four corners, 32767 = one block), 3 signed bytes (normal) and an unsigned short (colour).
"""
import json, math, struct, sys
from pathlib import Path
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / 'src/main/resources/assets/cobbleserverutils'
KINDS = ('gacha', 'solar', 'lunar', 'verdant')
DIRS = ((1, 0, 0), (-1, 0, 0), (0, 1, 0), (0, -1, 0), (0, 0, 1), (0, 0, -1))
sin, cos, pi, tau = math.sin, math.cos, math.pi, math.tau


def rgb(text): return tuple(int(text[i:i + 2], 16) for i in (0, 2, 4))
def linear(c): return tuple((v / 255 / 12.92 if v / 255 <= .04045 else ((v / 255 + .055) / 1.055) ** 2.4) for v in c)
def srgb(c): return tuple(max(0, min(255, round(255 * (12.92 * v if v <= .0031308 else 1.055 * max(0, v) ** (1 / 2.4) - .055)))) for v in c)


class Model:
    def __init__(self, scale, merge=True):
        self.scale, self.merge, self.colours, self.known, self.parts = scale, merge, [], {}, {}

    def colour(self, kinds, alpha=255, glow=0, phase=0):
        key = (tuple(kinds) if len(kinds) == 4 and isinstance(kinds[0], tuple) else (tuple(kinds),) * 4, alpha, glow, phase)
        if key not in self.known:
            self.known[key] = len(self.colours)
            self.colours.append(key)
        return self.known[key]

    def quad(self, part, points, normal, colour, turn=None):
        if turn: points, normal = [turn(p) for p in points], turn(normal)
        a, b, c = points[0], points[1], points[2]
        u, v = [b[i] - a[i] for i in range(3)], [c[i] - a[i] for i in range(3)]
        cross = (u[1] * v[2] - u[2] * v[1], u[2] * v[0] - u[0] * v[2], u[0] * v[1] - u[1] * v[0])
        if sum(cross[i] * normal[i] for i in range(3)) < 0: points = points[::-1]
        self.parts.setdefault(part, []).append((points, normal, colour))

    def box(self, part, centre, size, colour, skip=(), turn=None):
        for n, d in enumerate(DIRS):
            if n not in skip: self.face(part, centre, size, n, colour, turn)

    def face(self, part, centre, size, n, colour, turn=None):
        k = n >> 1
        u, v = (k + 1) % 3, (k + 2) % 3
        points = []
        for i, j in ((-1, -1), (1, -1), (1, 1), (-1, 1)):
            p = list(centre)
            p[k] += size[k] * (.5 if n % 2 == 0 else -.5)
            p[u] += size[u] * i * .5
            p[v] += size[v] * j * .5
            points.append(tuple(p))
        self.quad(part, points, DIRS[n], colour, turn)

    def cells(self, part, cells, step, low, high, n, colour, turn=None):
        """Faces of grid cells: cells is {(x, y)} of a layer between low and high in z. Equal neighbours become one face."""
        left = set(cells)
        # Along which way the faces may grow.
        grow = ((1, 0), (0, 1)) if n > 3 else ((0, 1),) if n < 2 else ((1, 0),)
        while left:
            x, y = min(left, key=lambda c: (c[1], c[0]))
            w = h = 1
            if self.merge:
                if (1, 0) in grow:
                    while (x + w, y) in left: w += 1
                if (0, 1) in grow:
                    while all((x + i, y + h) in left for i in range(w)): h += 1
            for i in range(w):
                for j in range(h): left.discard((x + i, y + j))
            self.face(part, ((x + (w - 1) / 2) * step, (y + (h - 1) / 2) * step, (low + high) / 2), (w * step, h * step, high - low), n, colour, turn)

    def ring(self, part, step, inner, outer, low, high, colour, faces=(4, 5), under=None, tick=None, turn=None, sides=True):
        reach = math.ceil(outer / step)
        ring = {(x, y) for x in range(-reach, reach + 1) for y in range(-reach, reach + 1) if inner * inner <= (x * x + y * y) * step * step < outer * outer}
        for n in faces: self.cells(part, ring - (under or set()), step, low, high, n, colour, turn)
        if sides:
            for n in range(4):
                i, j, _ = DIRS[n]
                plain, marked = set(), set()
                for x, y in ring:
                    if (x + i, y + j) in ring: continue
                    edge = tick is not None and math.hypot(x + i, y + j) > outer / step and abs(x) > 2 and abs(y) > 2 and abs(sin(math.atan2(y, x) * 16)) < .33
                    (marked if edge else plain).add((x, y))
                self.cells(part, plain, step, low, high, n, colour, turn)
                if marked: self.cells(part, marked, step, low, high, n, tick, turn)
        return ring

    def save(self, path):
        out = bytearray(struct.pack('>i', len(self.colours)))
        for kinds, alpha, glow, phase in self.colours:
            for c in kinds: out += bytes(c)
            out += bytes((alpha, glow, phase))
        out += struct.pack('>i', len(self.parts))
        for name, quads in self.parts.items():
            out += struct.pack('>H', len(name)) + name.encode() + struct.pack('>i', len(quads))
            for points, normal, colour in quads:
                for p in points: out += struct.pack('>3h', *(max(-32767, min(32767, round(v * self.scale * 32767))) for v in p))
                out += struct.pack('>3bH', *(round(v * 127) for v in normal), colour)
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_bytes(out)
        print(path.name, {name: len(quads) for name, quads in self.parts.items()}, sum(map(len, self.parts.values())))


def ball(count, radius):
    inside = lambda x, y, z: x * x + y * y + z * z < (count + .5) ** 2
    h = radius / (count + .5)
    for x in range(-count, count + 1):
        for y in range(-count, count + 1):
            for z in range(-count, count + 1):
                if not inside(x, y, z): continue
                for n, (i, j, k) in enumerate(DIRS):
                    if not inside(x + i, y + j, z + k): yield x, y, z, n, h


def turned(x=0, y=0, z=0):
    """The rotation Rx * Ry * Rz."""
    def turn(p):
        a, b, c = p
        a, b = a * cos(z) - b * sin(z), a * sin(z) + b * cos(z)
        a, c = a * cos(y) + c * sin(y), -a * sin(y) + c * cos(y)
        b, c = b * cos(x) - c * sin(x), b * sin(x) + c * cos(x)
        return a, b, c
    return turn


# ---------------------------------------------------------------- Orrery

PALETTES = (('efa32f', 'ffe8a2', '100e38', '4412b3', '0051c7', '13dfff', 'ecffff', 'fc5cab'),
            ('ff922e', 'ffef93', '511732', 'bf1643', 'ff4614', 'ffb21c', 'fffab3', 'fff381'),
            ('ced4ff', 'fffaff', '241652', '702cdd', 'aa51ff', 'e592ff', 'fffffc', '79faff'),
            ('f9c574', 'fff6b8', '063336', '005e68', '00bb87', '7dffae', 'f0ffdf', 'dcff69'))
GLYPHS = (('....#....', '....#....', '...###...', '..#####..', '#########', '..#####..', '...###...', '....#....', '....#....'),
          ('....#....', '.#..#..#.', '..#####..', '..#####..', '#########', '..#####..', '..#####..', '.#..#..#.', '....#....'),
          ('...####..', '..###....', '.###.....', '.##......', '.##......', '.###.....', '..###...#', '...#####.', '....###..'),
          ('......###', '....#####', '...######', '..#######', '..######.', '.######..', '.#####...', '.###.....', '#........'))
BANDS = ((1.125, .15, 15), (1.342, .17, 18), (1.562, .19, 21))


def orrery(merge=True):
    m = Model(1 / 3.4, merge)
    mat = lambda i, glow=0: m.colour(tuple(rgb(p[i]) for p in PALETTES), glow=glow)
    for x, y, z, n, h in ball(12, .81):
        u, v = abs(x), abs(y)
        d = max(u, v) + 3 * min(u, v)
        if abs(z) >= 9 and d <= 8:
            part = 2 if d == 8 else 5 if d < 2 else 1 if (x * y >= 0) == (u > v) else 0
            colour = mat(part, 1 if part == 5 else 2 if part < 2 else 0)
        else:
            c = [(a + DIRS[n][i] * .5) * h for i, a in enumerate((x, y, z))]
            f = abs(sin(c[0] * 417 + c[1] * 301 + c[2] * 155) * 8724) % 1
            t, light = max(0, min(.999, .45 + .48 * c[1] + .1 * sin(5 * c[0] + 2 * c[1]) + .13 * (f - .5))) * 5, .7 + f * .4
            i = int(t)
            kinds = []
            for palette in PALETTES:
                stops = [linear(rgb(palette[k])) for k in (7, 3, 2, 4, 5, 6)]
                kinds.append(srgb(tuple((stops[i][k] * (1 - t + i) + stops[i + 1][k] * (t - i)) * light for k in range(3))))
            colour = m.colour(tuple(kinds), glow=2)
        m.face('heart', (x * h, y * h, z * h), (h, h, h), n, colour)
    for i, (r, width, count) in enumerate(BANDS):
        step = r / (count + .5)
        limit = r - step * .12
        m.ring(f'band{i}', step, limit - step * 1.68, limit, -width / 2, width / 2, mat(2), faces=(), tick=mat(1))
        for s in (-1, 1):
            low, high = sorted((s * width / 2, s * (width / 2 + .032)))
            m.ring(f'band{i}', step, limit - step * 1.68, limit, low, high, mat(0), faces=(4 if s > 0 else 5,))
        d = width * .102
        for kind, glyph in enumerate(GLYPHS):
            for k in range(4):
                turn = turned(z=k * pi / 2)
                rows = {}
                for y, row in enumerate(glyph):
                    for x, v in enumerate(row):
                        if v == '.': continue
                        c = (5 if math.hypot(x - 4, y - 4) < 2.6 else 4) if kind == 1 else (6 if x + y == 8 else 5 if x + y < 8 else 4) if kind == 3 else 6 if x + y < 6 else 5 if x < 4 else 4
                        rows.setdefault(c, set()).add((x - 4, 4 - y))
                for c, cells in rows.items():
                    colour = mat(c, 1)
                    for x, y in cells:
                        # Lying on the outside of the band: the glyph's up points along the axis.
                        m.face(f'stones{i}_{KINDS[kind]}', (x * d * 1.22, r + .006, -y * d), (d * 1.22, .013, d), 2, colour, turn)
    return m


# ---------------------------------------------------------------- Cosmic Wish

NEBULA = ((0x321792, 0x00d9ff, 0xff41cb), (0x941328, 0xffab18, 0xff5a13), (0x291086, 0xc77aff, 0x519aff), (0x02415c, 0x24ffb0, 0xbafb68))
BASES = ((0, 0, 0), (pi / 2, 0, 0), (0, pi / 2, pi / 2))


def cosmic(holograms, core, merge=True):
    m = Model(1 / 16, merge)
    plain = lambda v, glow=0, alpha=255: m.colour(((v >> 16 & 255, v >> 8 & 255, v & 255),) * 4, alpha, glow)
    split = lambda v: (v >> 16 & 255, v >> 8 & 255, v & 255)
    gold, white = plain(0xffbf4c), plain(0xfffdea, 1)
    ivory, enamel = plain(0xffeda9), [plain(c) for c in (0x4b1c09, 0x071c54, 0x230750)]
    rims, energy = [gold, plain(0x93dfff), plain(0xc697ff)], [plain(c, 1) for c in (0xffbd35, 0x29ecff, 0xe482ff)]
    for i in range(3):
        turn = turned(*BASES[i])
        r = (6.35, 5.55, 4.83)[i]
        step = r / (37, 32, 28)[i]
        line = {(x, y) for x in range(-40, 41) for y in range(-40, 41) if (r - step * .59) ** 2 <= (x * x + y * y) * step * step < (r + step * .59) ** 2}
        m.ring(f'ring{i}', step, r - step * 1.55, r + step * 1.55, -.229, .229, rims[i], faces=(), tick=ivory, turn=turn)
        m.ring(f'ring{i}', step, r - step * 1.55, r + step * 1.55, -.229, .229, enamel[i], under=line, turn=turn, sides=False)
        m.ring(f'ring{i}', step, r - step * .59, r + step * .59, -.2555, .2555, energy[i], turn=turn, sides=False)
        for s in (-1, 1):
            for j in range(0, 12, 2):
                a = .018 * j
                m.box(f'runner{i}', (r, 0, .283 * s), (.21 - j * .01, .25, .115), white if j < 4 else energy[i], skip=(5 if s > 0 else 4,), turn=turned(z=a))
    # The glass: the two halves of the ball under a drifting nebula. Its light changes with the phase.
    halves = []
    for k, (a, b, c) in enumerate(NEBULA): halves.append((split(c), split(b)) if k else tuple(core))
    wave = lambda p: sum(x * y for x, y in zip(map(sin, p), map(cos, (p[2], p[0], p[1])))) * .33
    for x, y, z, n, h in ball(12, 3.55):
        if y == 0: continue
        p = [a + DIRS[n][i] * .5 for i, a in enumerate((x, y, z))]
        long = math.hypot(*p)
        p = [v / long for v in p]
        d = wave([v * 3.7 for v in p]) + .32 * wave([v * 7.2 for v in p]) + .13 * wave([v * 15 for v in p])
        mist = math.exp(-abs(d + p[1] * .55) * 8)
        kinds = []
        for k, (a, b, c) in enumerate(NEBULA):
            part, share = .5 + .5 * sin(4 * p[1]), .25 + .6 * mist
            glow = [split(c)[i] * (1 - part) + split(b)[i] * part for i in range(3)]
            kinds.append(tuple(min(255, round(halves[k][0 if y > 0 else 1][i] * (1 - share) + glow[i] * share + 40 * mist)) // 4 * 4 for i in range(3)))
        m.face('glass', (x * h, y * h, z * h), (h, h, h), n, m.colour(tuple(kinds), min(255, round(255 * (.22 + .2 * mist)) // 4 * 4), 1, round((d * 1.7 + p[1]) * 40) * 4 & 255))
    belt, step = turned(x=pi / 2), 3.55 / 12.5
    m.ring('belt', step, 3.18, 3.55, -.1595, .1595, enamel[1], faces=(), turn=belt)
    for s in (-1, 1):
        low, high = sorted((s * .1595, s * .2185))
        m.ring('belt', step, 3.18, 3.55, low, high, gold, faces=(4 if s > 0 else 5,), turn=belt)
        turn = turned(y=0 if s > 0 else pi)
        for r, z, colour in ((4, 0, enamel[1]), (3, .09, gold), (2, .17, enamel[1]), (1, .23, white)):
            m.ring('belt', .192, 0, (r + .45) * .192, 3.56 + z - .07, 3.56 + z + .07, colour, faces=(4,), turn=turn)
    seed = 53
    def rnd():
        nonlocal seed
        seed = seed * 16807 % 2147483647
        return seed / 2147483647
    for j in range(90):
        p = [rnd() - .5 for _ in range(3)]
        long, size = math.hypot(*p), .034 + .061 * rnd()
        away = 2.2 + rnd() * 1.1
        m.box('stars', [v / long * away for v in p], (size,) * 3, white if j % 2 else energy[1])
    for i in range(3):
        turn, r = turned(*BASES[i]), 7.12
        m.box(f'comet{i}', (r, 0, 0), (.34,) * 3, white, turn=turn)
        for strand in (-1, 0, 1):
            for k in range(26):
                u = k / 26
                a, b = -u * (.52 if strand else .74), r + strand * .26 * sin(u * 4)
                size = (.105 if strand else .24) * (1 - u * .78)
                m.box(f'comet{i}', (round(b * cos(a) * 8) / 8, b * sin(a), strand * .12 * u), (size, .212, size), energy[i], skip=(2, 3), turn=turn)
        for j in range(20):
            u = rnd()
            a, b = -u * .92, r + (rnd() - .5) * .73 * u
            m.box(f'comet{i}', (b * cos(a), b * sin(a), (rnd() - .5) * u * .7), (.05 + rnd() * .072,) * 3, white if j % 2 else energy[i], turn=turn)
    if holograms:
        pale = m.colour((255, 255, 255), glow=1)
        for species in ('pikachu', 'eevee', 'gengar', 'charizard', 'lucario', 'mew'):
            for e in json.loads((holograms / f'holo_{species}.json').read_text())['elements']:
                (a, b, _), (c, d, _) = e['from'], e['to']
                m.quad('holo_' + species, [(a - 8, b - 8, 0), (c - 8, b - 8, 0), (c - 8, d - 8, 0), (a - 8, d - 8, 0)], (0, 0, 1), pale)
    return m


# ---------------------------------------------------------------- flat icons

def icon(model, poses, kind, path, zoom, lean):
    size, quads = 640, []
    view = turned(*lean)
    for part, turn in poses:
        for points, normal, colour in model.parts[part]:
            kinds, alpha, glow, _ = model.colours[colour]
            points, normal = [view(turn(p)) for p in points], view(turn(normal))
            if normal[2] <= 0: continue
            shade = 1 if glow == 1 else min(1.15, .55 + .45 * max(0, normal[1] * .75 + normal[2] * .55 - normal[0] * .35) + (.1 if glow else 0))
            quads.append((min(p[2] for p in points) + max(p[2] for p in points), points, tuple(min(255, round(v * shade)) for v in kinds[kind]) + (alpha if alpha == 255 else 225,)))
    image = Image.new('RGBA', (size, size))
    # Solid parts first, then the glass over them.
    for glass in (False, True):
        layer = Image.new('RGBA', (size, size))
        draw = ImageDraw.Draw(layer)
        for depth, points, colour in sorted((q for q in quads if (q[2][3] < 255) == glass), key=lambda q: q[0]):
            if glass and depth < 0: continue
            draw.polygon([(size / 2 + p[0] * zoom * size, size / 2 - p[1] * zoom * size) for p in points], fill=colour)
        if glass:
            # Rings in front of the ball stay in front of its glass.
            front = Image.new('L', (size, size))
            mask = ImageDraw.Draw(front)
            for depth, points, colour in quads:
                if colour[3] == 255 and depth / 2 > 3.4: mask.polygon([(size / 2 + p[0] * zoom * size, size / 2 - p[1] * zoom * size) for p in points], fill=255)
            layer.paste((0, 0, 0, 0), mask=front)
        image = Image.alpha_composite(image, layer)
    small = image.resize((64, 64), Image.BOX)
    pixels = small.load()
    for x in range(64):
        for y in range(64):
            r, g, b, a = pixels[x, y]
            pixels[x, y] = (r, g, b, 0 if a < 70 else min(255, a * 2))
    small.save(path)


def motion(part, t):
    """The same curves as WishMotion."""
    return (turned(.1 * sin(t * .7), t * .32), turned(.42 * sin(t * .55) + .06 * sin(t * 1.1), .7 * sin(t * .38), t * .65 + .09 * sin(t * .92)),
            turned(t * .8 + .1 * sin(t * .74), .12 * sin(t * .48 + 1), .5 * sin(t * .62 + 1)),
            turned(.45 * sin(t * .5), -t * .72 + .08 * sin(t * .85), .13 * sin(t * .41 + 2)), turned(.4, 0, 2.25 * t + .34 * sin(2.25 * t)),
            turned(0, 1.8 - 2.8 * t - .3 * sin(2.8 * t), -.32), turned(3.6 + 1.95 * t + .28 * sin(1.95 * t), .38))[part]


def tilt(i):
    x, y, z = (.32, .88, -1.17)[i] + .145 * sin(i), (-.17, -.44, -.66)[i] + .13 * cos(i), (.1, .12, .22)[i] + .135 * sin(i)
    spin = turned(z=(.35, .74, -.85)[i])
    return lambda p: turned(z=z)(turned(y=y)(turned(x=x)(spin(p))))


def main():
    holograms = Path(sys.argv[1])
    # The colours GPT took from the first Cosmic Wish for the two halves of the ball.
    core = ((151, 29, 54), (165, 182, 194))
    orrery().save(ASSETS / 'wish/orrery.bin')
    cosmic(holograms, core).save(ASSETS / 'wish/cosmic.bin')
    textures = ASSETS / 'textures/item'
    still = lambda p: p
    first, second = orrery(False), cosmic(None, core, False)
    for k, kind in enumerate(KINDS):
        poses = [('heart', still)] + [(f'{part}{i}' + (f'_{kind}' if part == 'stones' else ''), tilt(i)) for i in range(3) for part in ('band', 'stones')]
        icon(first, poses, k, textures / f'wish_flat_orrery_{kind}.png', .285, (.08, -.14, 0))
        t = 1.18
        poses = [(name, motion(0, t)) for name in ('belt', 'stars', 'glass')] + [(f'ring{i}', motion(i + 1, t)) for i in range(3)] + [(f'comet{i}', motion(i + 4, t)) for i in range(3)]
        icon(second, poses, k, textures / f'wish_flat_cosmic_{kind}.png', 1 / 15.6, (0, 0, 0))
    glow = Image.new('RGBA', (32, 32))
    for x in range(32):
        for y in range(32):
            d = min(1, math.hypot(x - 15.5, y - 15.5) / 15.5)
            glow.putpixel((x, y), (255, 255, 255, round(255 * (1 - d) ** 2.4)))
    glow.save(ASSETS / 'textures/misc/wish_glow.png')


if __name__ == '__main__': main()
