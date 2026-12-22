"""Pixel-art textures for Iron Horse, drawn procedurally at 16x16."""
import random
from PIL import Image

def hexc(h, a=255):
    h = h.lstrip('#')
    return (int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16), a)

def new(fill='#000000', size=16):
    return Image.new('RGBA', (size, size), hexc(fill))

def jitter(img, amount, seed, box=None):
    """Subtle per-pixel brightness noise so flat areas don't look like plastic."""
    rnd = random.Random(seed)
    px = img.load()
    w, h = img.size
    x0, y0, x1, y1 = box or (0, 0, w, h)
    for y in range(y0, y1):
        for x in range(x0, x1):
            r, g, b, a = px[x, y]
            if a == 0:
                continue
            d = rnd.randint(-amount, amount)
            px[x, y] = (max(0, min(255, r + d)), max(0, min(255, g + d)), max(0, min(255, b + d)), a)
    return img

def rect(img, x0, y0, x1, y1, color):
    px = img.load()
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            if 0 <= x < img.width and 0 <= y < img.height:
                px[x, y] = hexc(color) if isinstance(color, str) else color

def dot(img, x, y, color):
    rect(img, x, y, x, y, color)

def circle(img, cx, cy, r, color, ring=None):
    px = img.load()
    for y in range(img.height):
        for x in range(img.width):
            d = ((x + 0.5 - cx) ** 2 + (y + 0.5 - cy) ** 2) ** 0.5
            if ring is not None:
                if r - ring <= d <= r:
                    px[x, y] = hexc(color)
            elif d <= r:
                px[x, y] = hexc(color)

# ---------------------------------------------------------------- locomotive

def loco_iron():
    img = new('#3a3d42')
    jitter(img, 6, 1)
    rect(img, 0, 0, 15, 0, '#4a4e55')
    rect(img, 0, 15, 15, 15, '#25272b')
    rect(img, 0, 7, 15, 7, '#2c2f33')
    for x in (2, 6, 10, 14):
        dot(img, x, 2, '#5d626a'); dot(img, x, 12, '#5d626a')
        dot(img, x, 3, '#1f2124'); dot(img, x, 13, '#1f2124')
    return img

def loco_boiler():
    # Deep Brunswick green, with a highlight band so the square boiler reads as round.
    img = new('#1f3b2b')
    rows = ['#12251a', '#183022', '#1f3b2b', '#27493a', '#2f5645', '#356150', '#2f5645', '#27493a',
            '#1f3b2b', '#1f3b2b', '#183022', '#183022', '#12251a', '#12251a', '#0d1b13', '#0d1b13']
    for y, c in enumerate(rows):
        rect(img, 0, y, 15, y, c)
    jitter(img, 3, 2)
    rect(img, 0, 0, 15, 0, '#b08d3a')  # brass beading at the seam
    rect(img, 7, 1, 7, 15, '#14281c')  # plate seam
    return img

def loco_smokebox():
    img = new('#1b1c1f')
    jitter(img, 4, 3)
    circle(img, 8, 8, 7.2, '#2b2d31')
    circle(img, 8, 8, 7.2, '#55585e', ring=1.1)
    circle(img, 8, 8, 2.0, '#6a6e75')
    rect(img, 3, 8, 12, 8, '#3c3f44')   # door handle bar
    dot(img, 8, 1, '#8a8f96')
    rect(img, 6, 14, 10, 14, '#a01d1d') # number plate
    rect(img, 7, 14, 9, 14, '#e8c15a')
    return img

def loco_brass():
    img = new('#b8913b')
    for y in range(16):
        shade = ['#e7c66a', '#d9b558', '#c9a44a', '#b8913b', '#a7812f', '#946f25'][min(5, abs(y - 4) // 2)]
        rect(img, 0, y, 15, y, shade)
    jitter(img, 5, 4)
    return img

def loco_red():
    img = new('#9e1f1f')
    jitter(img, 6, 5)
    rect(img, 0, 0, 15, 0, '#c43030')
    rect(img, 0, 15, 15, 15, '#6a1212')
    rect(img, 0, 0, 0, 15, '#6a1212'); rect(img, 15, 0, 15, 15, '#6a1212')
    return img

def loco_wheel():
    rows = [
        "......TTTT......",
        "....TTRRRRTT....",
        "...TRRrRRrRRT...",
        "..TRrRRrRRrRRT..",
        ".TRRRrRrRrRrRRT.",
        ".TRrrRRrrRRrrRT.",
        "TRRRRrrHHrrRRRRT",
        "TRrrrrrHHHrrrrRT",
        "TRrrrrrHHHrrrrRT",
        "TRRRRrrHHrrPPRRT",
        ".TRrrRRrrRRPPRT.",
        ".TRRRrRrRrRrRRT.",
        "..TRrRRrRRrRRT..",
        "...TRRrRRrRRT...",
        "....TTRRRRTT....",
        "......TTTT......",
    ]
    pal = {'T': '#141518', 'R': '#8e1a1a', 'r': '#c23030', 'H': '#d6d6d6', 'P': '#efe3b0'}
    img = sprite(rows, pal)
    bg = new('#24262a')
    bg.alpha_composite(img)
    return bg

def loco_cab():
    img = new('#1f3b2b')
    jitter(img, 3, 6)
    rect(img, 0, 0, 15, 0, '#b08d3a')
    rect(img, 0, 15, 15, 15, '#0d1b13')
    rect(img, 0, 0, 0, 15, '#12251a'); rect(img, 15, 0, 15, 15, '#12251a')
    # lining
    rect(img, 2, 2, 13, 2, '#c9a44a'); rect(img, 2, 13, 13, 13, '#c9a44a')
    rect(img, 2, 2, 2, 13, '#c9a44a'); rect(img, 13, 2, 13, 13, '#c9a44a')
    return img

def loco_roof():
    img = new('#2a2b2e')
    for x in range(0, 16, 4):
        rect(img, x, 0, x, 15, '#38393d')
    jitter(img, 4, 7)
    return img

def loco_lamp():
    """The headlamp unlit: brass rim, clear glass over a dark reflector."""
    img = new('#3a3d42')
    circle(img, 8, 8, 7.6, '#b8913b')
    circle(img, 8, 8, 6.0, '#8f8a78')
    circle(img, 8, 8, 4.2, '#6d6a5e')
    circle(img, 7, 7, 1.6, '#d8d4c4')
    return img

def loco_lamp_lit():
    """A lit headlamp, drawn full bright over the lamp face: warm white glass, hottest in the middle."""
    img = new('#6b6152')                # the lamp body, lit by its own glow
    circle(img, 8, 8, 7.6, '#f0c66a')
    circle(img, 8, 8, 6.0, '#ffe9a6')
    circle(img, 8, 8, 4.6, '#fff4cf')
    circle(img, 8, 8, 3.0, '#fffdf2')
    circle(img, 8, 8, 1.6, '#ffffff')
    return img

def loco_dark():
    img = new('#18191c')
    jitter(img, 3, 8)
    return img

# ---------------------------------------------------------------- railway blocks

def buffer_stripes():
    img = new('#f2f2f2')
    px = img.load()
    for y in range(16):
        for x in range(16):
            if ((x + y) // 4) % 2 == 0:
                px[x, y] = hexc('#c62a2a')
    jitter(img, 4, 9)
    rect(img, 0, 0, 15, 0, '#2b2b2b'); rect(img, 0, 15, 15, 15, '#2b2b2b')
    return img

def signal_metal():
    img = new('#5b5f66')
    for y in range(16):
        rect(img, 0, y, 15, y, ['#6c7078', '#5b5f66', '#4e5258', '#5b5f66'][y % 4])
    jitter(img, 4, 10)
    return img

def signal_black():
    img = new('#16171a')
    jitter(img, 3, 11)
    rect(img, 0, 0, 15, 0, '#2a2b2f')
    return img

def lens(on_color, off=False, glow=None):
    img = new('#16171a')
    if off:
        circle(img, 8, 8, 7.0, '#2a2b2f')
        circle(img, 8, 8, 5.8, on_color)
        circle(img, 6, 6, 1.2, '#5a5a5a')
    else:
        circle(img, 8, 8, 7.0, '#2a2b2f')
        circle(img, 8, 8, 5.8, on_color)
        circle(img, 8, 8, 3.8, glow)
        circle(img, 6.5, 6.5, 1.4, '#ffffff')
    return img

def crossbuck():
    img = new('#f4f4f0')
    jitter(img, 3, 12)
    rect(img, 0, 0, 15, 0, '#1a1a1a'); rect(img, 0, 15, 15, 15, '#1a1a1a')
    rect(img, 0, 0, 0, 15, '#1a1a1a'); rect(img, 15, 0, 15, 15, '#1a1a1a')
    # suggestion of black lettering
    for x in range(2, 14):
        if x % 3 != 1:
            dot(img, x, 7, '#2a2a2a'); dot(img, x, 8, '#2a2a2a')
    return img

def sleeper():
    img = new('#4a3423')
    for y in range(16):
        rect(img, 0, y, 15, y, ['#4a3423', '#533b28', '#45301f', '#4a3423'][y % 4])
    jitter(img, 6, 13)
    for x in (3, 11):
        dot(img, x, 4, '#2a1c11'); dot(img, x, 11, '#2a1c11')
    return img

# ---------------------------------------------------------------- items

T = (0, 0, 0, 0)

def sprite(rows, palette):
    img = Image.new('RGBA', (16, 16), T)
    px = img.load()
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch != '.':
                px[x, y] = hexc(palette[ch])
    return img

def item_locomotive():
    rows = [
        "................",
        ".kkkk...........",
        "..ss......RRRRR.",
        "..ss......R...R.",
        "..ss..dd..RwwwR.",
        ".sGGGGGGGGRwwwR.",
        "LsGGGGGGGGRRRRR.",
        "LsgggggggggggggR",
        ".sgggggggggggggR",
        "riiiiiiiiiiiiiir",
        "..WWWW.WWWW..WW.",
        ".WhhhhWhhhhW.WhW",
        ".WhccbbbbccbbWhW",
        ".WhhhhWhhhhW.WhW",
        "..WWWW.WWWW..WW.",
        "................",
    ]
    pal = {
        'k': '#6b6b6b', 's': '#2b2d31', 'd': '#e7c66a', 'b': '#b8913b', 'y': '#fff4c2',
        'L': '#fff4c2', 'G': '#2f5645', 'g': '#1f3b2b', 'R': '#9e1f1f', 'w': '#9fd3e8',
        'i': '#3a3d42', 'I': '#25272b', 'r': '#c62a2a', 'W': '#141518', 'h': '#b62828',
        'c': '#d8d8d8',
    }
    return sprite(rows, pal)

def item_coupler():
    rows = [
        "................",
        "..........aaa...",
        ".........a...a..",
        ".........a...a..",
        "..........aaa...",
        ".........bb.....",
        "........bb......",
        ".......aaa......",
        "......a...a.....",
        "......a...a.....",
        ".......aaa......",
        "......bb........",
        "...HHHb.........",
        "..H..HH.........",
        "..HH.H..........",
        "...HH...........",
    ]
    pal = {'a': '#8a9099', 'b': '#5b616b', 'H': '#c62a2a'}
    return sprite(rows, pal)

def icon(loco):
    big = Image.new('RGBA', (128, 128), hexc('#7fb2d9'))
    px = big.load()
    for y in range(128):
        t = y / 127
        c = (int(127 + (230 - 127) * t), int(178 + (196 - 178) * t), int(217 + (140 - 217) * t), 255)
        for x in range(128):
            px[x, y] = c
    for y in range(104, 128):
        for x in range(128):
            px[x, y] = hexc('#5a4632') if (x // 8) % 2 == 0 else hexc('#4a3a29')
    for y in (102, 103):
        for x in range(128):
            px[x, y] = hexc('#9aa0a8')
    scaled = loco.resize((112, 112), Image.NEAREST)
    big.alpha_composite(scaled, (8, -6))
    return big


# ================================================================ expansion: rolling stock + station

def coach_side():
    img = new('#6e1a26')  # crimson lake
    jitter(img, 4, 21)
    rect(img, 0, 0, 15, 1, '#f0e3c0')    # cream top rail
    rect(img, 0, 2, 15, 2, '#c9a44a')    # gold lining
    rect(img, 0, 13, 15, 13, '#c9a44a')
    rect(img, 0, 14, 15, 15, '#3e0d15')
    for x in (0, 8):
        rect(img, x, 3, x, 12, '#55121c')  # panel joins
    return img

def caboose_side():
    img = new('#a8322d')
    for x in range(0, 16, 3):
        rect(img, x, 0, x, 15, '#8c2723')  # vertical boards
    jitter(img, 5, 22)
    rect(img, 0, 0, 15, 0, '#5a1512')
    rect(img, 0, 15, 15, 15, '#5a1512')
    rect(img, 0, 7, 15, 8, '#f2efe6')     # white lettering band
    for x in range(2, 14, 2):
        dot(img, x, 7, '#a8322d')
    return img

def wagon_planks():
    img = new('#6b6258')
    for y in range(0, 16, 4):
        rect(img, 0, y, 15, y, '#4f4840')
    jitter(img, 7, 23)
    for x in (0, 15):
        rect(img, x, 0, x, 15, '#26272a')   # iron corner straps
    rect(img, 7, 0, 8, 15, '#2e3034')        # middle strap
    for y in (2, 6, 10, 14):
        dot(img, 7, y, '#55585e'); dot(img, 0, y, '#55585e'); dot(img, 15, y, '#55585e')
    return img

def wagon_wheel():
    rows = [
        "......TTTT......",
        "....TTSSSSTT....",
        "...TSSkSSkSST...",
        "..TSkSSkSSkSST..",
        ".TSSSkSkSkSkSST.",
        ".TSkkSSkkSSkkST.",
        "TSSSSkkHHkkSSSST",
        "TSkkkkkHHHkkkkST",
        "TSkkkkkHHHkkkkST",
        "TSSSSkkHHkkSSSST",
        ".TSkkSSkkSSkkST.",
        ".TSSSkSkSkSkSST.",
        "..TSkSSkSSkSST..",
        "...TSSkSSkSST...",
        "....TTSSSSTT....",
        "......TTTT......",
    ]
    pal = {'T': '#0f1012', 'S': '#2b2d31', 'k': '#44474d', 'H': '#9aa0a8'}
    bg = new('#1b1c1f')
    bg.alpha_composite(sprite(rows, pal))
    return bg

def gate_arm():
    img = new('#f2f2f2')
    for x in range(16):
        if (x // 4) % 2 == 0:
            rect(img, x, 0, x, 15, '#c62a2a')
    jitter(img, 3, 24)
    rect(img, 0, 0, 15, 0, '#1a1a1a'); rect(img, 0, 15, 15, 15, '#1a1a1a')
    return img

def lamp_glass():
    img = new('#ffd46b')
    circle(img, 8, 8, 9.5, '#ffe08f')
    circle(img, 8, 8, 6.0, '#fff0c4')
    circle(img, 8, 8, 3.0, '#fffbea')
    rect(img, 7, 0, 8, 15, '#3a2c12')     # glazing bars
    rect(img, 0, 7, 15, 8, '#3a2c12')
    return img

def platform_top():
    img = new('#a9aba8')
    jitter(img, 6, 25)
    rect(img, 0, 0, 15, 2, '#f3c623')     # yellow safety line (north edge)
    rect(img, 0, 3, 15, 3, '#8e908d')
    for x in range(1, 16, 3):              # tactile paving dots
        dot(img, x, 5, '#c9cbc7'); dot(img, x + 1 if x + 1 < 16 else x, 7, '#c9cbc7')
    return img

def platform_side():
    img = new('#9c9e9b')
    jitter(img, 6, 26)
    rect(img, 0, 0, 15, 2, '#6b6d6a')     # overhanging coping
    rect(img, 0, 3, 15, 3, '#4a4b49')
    for y in range(6, 16, 5):
        rect(img, 0, y, 15, y, '#8b8d8a')
    return img

# ---------------------------------------------------------------- 32x32 signs (lettering needs the extra pixels)

GLYPHS = {
    'S': ["#####", "#....", "#....", "#####", "....#", "....#", "....#", "#####"],
    'T': ["#####", "..#..", "..#..", "..#..", "..#..", "..#..", "..#..", "..#.."],
    'O': ["#####", "#...#", "#...#", "#...#", "#...#", "#...#", "#...#", "#####"],
    'P': ["#####", "#...#", "#...#", "#####", "#....", "#....", "#....", "#...."],
    'G': ["#####", "#....", "#....", "#.###", "#...#", "#...#", "#...#", "#####"],
    'W': ["#.....#", "#.....#", "#..#..#", "#..#..#", ".#.#.#.", ".#.#.#.", "..#.#..", "..#.#.."],
}

def text(img, word, x, y, color, scale=1):
    px = img.load()
    for ch in word:
        g = GLYPHS[ch]
        for gy, row in enumerate(g):
            for gx, c in enumerate(row):
                if c == '#':
                    for sy in range(scale):
                        for sx in range(scale):
                            px[x + gx * scale + sx, y + gy * scale + sy] = hexc(color)
        x += (len(g[0]) + 1) * scale

def board(bg, fg, word, scale=1):
    """32x32 sign. The board shows uv rows 4..12 (pixels 8..23) of the texture."""
    img = new('#16171a', 32)
    rect(img, 0, 8, 31, 23, fg)
    rect(img, 1, 9, 30, 22, bg)
    w = sum((len(GLYPHS[c][0]) + 1) * scale for c in word) - scale
    text(img, word, (32 - w) // 2, 12, fg, scale)
    return img

def whistle_board():
    img = new('#16171a', 32)
    rect(img, 6, 8, 25, 23, '#16171a')
    rect(img, 7, 9, 24, 22, '#f2f2ee')
    # The 7x8 glyph drawn double-width so it reads at a distance.
    g = GLYPHS['W']
    px = img.load()
    for gy, row in enumerate(g):
        for gx, c in enumerate(row):
            if c == '#':
                for sx in range(2):
                    px[9 + gx * 2 + sx, 12 + gy] = hexc('#16171a')
    return img

def clock_face():
    import math
    img = new('#16171a', 32)
    circle(img, 16, 16, 15.5, '#26272b')
    circle(img, 16, 16, 13.5, '#f4f1e8')
    px = img.load()
    for h in range(12):
        a = h * math.pi / 6
        for r in ((11.5, 12.5) if h % 3 else (10.0, 12.5)):
            x = int(round(16 - 0.5 + math.sin(a) * r)); y = int(round(16 - 0.5 - math.cos(a) * r))
            px[x, y] = hexc('#1a1a1a')
    def hand(angle, length, color, width=1):
        for i in range(int(length * 2)):
            t = i / 2
            x = 16 - 0.5 + math.sin(angle) * t; y = 16 - 0.5 - math.cos(angle) * t
            for wx in range(width):
                px[int(round(x)) + wx, int(round(y))] = hexc(color)
    hand(math.radians(10 / 12 * 360 + 5), 7, '#1a1a1a', 2)   # hour hand, about ten past ten
    hand(math.radians(2 / 12 * 360), 10.5, '#1a1a1a', 1)     # minute hand
    hand(math.radians(250), 10.5, '#c62a2a', 1)              # second hand
    circle(img, 16, 16, 1.5, '#c62a2a')
    return img

# ---------------------------------------------------------------- item sprites

def item_passenger_coach():
    rows = [
        "................",
        "................",
        "...gggggggggg...",
        "..GGGGGGGGGGGG..",
        "..p.p..p..p.p...",
        "..p.p..p..p.p...",
        "..p.p..p..p.p...",
        "..cccccccccccc..",
        "..MMMMMMMMMMMM..",
        "..MyMMMMMMMMyM..",
        "..MMMMMMMMMMMM..",
        "riiiiiiiiiiiiiir",
        "..WW.WW..WW.WW..",
        ".WhhWhhW.WhhWhhW",
        "..WW.WW..WW.WW..",
        "................",
    ]
    pal = {'g': '#55585e', 'G': '#3c3f44', 'p': '#25272b', 'c': '#f0e3c0', 'M': '#6e1a26', 'y': '#c9a44a',
           'r': '#c62a2a', 'i': '#2b2d31', 'W': '#141518', 'h': '#55585e'}
    return sprite(rows, pal)

def item_caboose():
    rows = [
        "................",
        ".....DDDDDD.....",
        ".....RwwwwR.....",
        "..DDDDDDDDDDDD..",
        "..p..........p..",
        "..p..........p..",
        "..RRRRRRRRRRRR..",
        "..RwwRRRRRRwwR..",
        "..RwwRRRRRRwwR..",
        "..RRRRRRRRRRRR.L",
        "..RRRRRRRRRRRR..",
        "riiiiiiiiiiiiiir",
        "...WWW....WWW...",
        "..WhhhW..WhhhW..",
        "...WWW....WWW...",
        "................",
    ]
    pal = {'D': '#3c2a22', 'R': '#a8322d', 'w': '#f2efe6', 'p': '#25272b', 'L': '#ff3b2b',
           'r': '#c62a2a', 'i': '#2b2d31', 'W': '#141518', 'h': '#55585e'}
    return sprite(rows, pal)

def item_coal_wagon():
    rows = [
        "................",
        "................",
        "................",
        ".....kkkkkk.....",
        "...kkKkkkKkkk...",
        "..PPPPPPPPPPPP..",
        "..PbPPPPbPPPbP..",
        "..PPPPPPPPPPPP..",
        "..BBBBBBBBBBBB..",
        "..PbPPPPbPPPbP..",
        "..PPPPPPPPPPPP..",
        "riiiiiiiiiiiiiir",
        "...WWW....WWW...",
        "..WhhhW..WhhhW..",
        "...WWW....WWW...",
        "................",
    ]
    pal = {'k': '#1c1c1e', 'K': '#3a3a3e', 'P': '#6b6258', 'b': '#2e3034', 'B': '#4f4840',
           'r': '#c62a2a', 'i': '#2b2d31', 'W': '#141518', 'h': '#55585e'}
    return sprite(rows, pal)

def item_log_wagon():
    rows = [
        "................",
        "................",
        "................",
        "................",
        ".....LLLLLL.....",
        "....LlllllLo....",
        ".s..LLLLLLLO..s.",
        ".sLLLLLLLLLLL.s.",
        ".sLllllLllllLos.",
        ".sLLLLLLLLLLLOs.",
        ".PPPPPPPPPPPPPP.",
        "riiiiiiiiiiiiiir",
        "...WWW....WWW...",
        "..WhhhW..WhhhW..",
        "...WWW....WWW...",
        "................",
    ]
    pal = {'L': '#5a3d24', 'l': '#3f2a17', 'o': '#c8a26a', 'O': '#a8854f', 's': '#26272a',
           'P': '#7a5a3a', 'r': '#c62a2a', 'i': '#2b2d31', 'W': '#141518', 'h': '#55585e'}
    return sprite(rows, pal)


# ================================================================ round 3: points lever

def target_disc(fill, ring='#16171a'):
    img = new('#16171a')
    circle(img, 8, 8, 7.8, '#f2f2ee')
    circle(img, 8, 8, 6.6, ring)
    circle(img, 8, 8, 5.6, fill)
    circle(img, 6.5, 6.5, 1.2, '#ffffff')
    return img


# ================================================================ round 4: freight

def goods_planks():
    img = new('#7c3a26')  # red oxide
    for y in range(0, 16, 4):
        rect(img, 0, y, 15, y, '#5e2a1b')
    jitter(img, 6, 41)
    for x in (0, 15):
        rect(img, x, 0, x, 15, '#26272a')
    rect(img, 7, 0, 8, 15, '#2e3034')
    for y in (2, 6, 10, 14):
        dot(img, 7, y, '#55585e'); dot(img, 0, y, '#55585e'); dot(img, 15, y, '#55585e')
    return img

def crate():
    img = new('#b08850')
    for y in range(0, 16, 5):
        rect(img, 0, y, 15, y, '#8d6a3b')
    jitter(img, 7, 42)
    rect(img, 0, 0, 15, 1, '#5c4022'); rect(img, 0, 14, 15, 15, '#5c4022')
    rect(img, 0, 0, 1, 15, '#5c4022'); rect(img, 14, 0, 15, 15, '#5c4022')
    for i in range(2, 14):
        rect(img, i, 15 - i, i, 15 - i, '#6e4e2a')     # diagonal brace
    for (x, y) in ((1, 1), (14, 1), (1, 14), (14, 14)):
        dot(img, x, y, '#a3a6ab')
    return img

def sack():
    img = new('#c9b58a')
    px = img.load()
    for y in range(16):
        for x in range(16):
            if (x + y) % 2 == 0:
                r, g, b, a = px[x, y]; px[x, y] = (r - 12, g - 12, b - 12, a)
    jitter(img, 6, 43)
    rect(img, 0, 3, 15, 3, '#a3906a')
    rect(img, 5, 7, 10, 10, '#7d5d3a')   # stencilled mark
    rect(img, 6, 8, 9, 9, '#c9b58a')
    return img

def container_side(base, dark, light):
    img = new(base)
    for x in range(0, 16, 2):
        rect(img, x, 1, x, 14, dark)        # corrugation
        rect(img, x + 1, 1, x + 1, 14, light)
    jitter(img, 4, 44)
    rect(img, 0, 0, 15, 0, '#2a2b2e'); rect(img, 0, 15, 15, 15, '#2a2b2e')
    rect(img, 0, 0, 0, 15, '#2a2b2e'); rect(img, 15, 0, 15, 15, '#2a2b2e')
    return img

def container_end(base, dark):
    img = new(base)
    jitter(img, 4, 45)
    rect(img, 0, 0, 15, 0, '#2a2b2e'); rect(img, 0, 15, 15, 15, '#2a2b2e')
    rect(img, 0, 0, 0, 15, '#2a2b2e'); rect(img, 15, 0, 15, 15, '#2a2b2e')
    rect(img, 7, 1, 8, 14, dark)          # door split
    for x in (3, 5, 10, 12):
        rect(img, x, 1, x, 14, '#8a8d92')  # locking bars
        dot(img, x, 7, '#c9a44a')
    return img

def van_side():
    img = new('#6e4a2e')
    for x in range(0, 16, 3):
        rect(img, x, 0, x, 15, '#57391f')
    jitter(img, 5, 46)
    rect(img, 0, 0, 15, 0, '#2a2b2e'); rect(img, 0, 15, 15, 15, '#2a2b2e')
    return img

def van_door():
    img = new('#7a5334')
    for x in range(0, 16, 3):
        rect(img, x, 0, x, 15, '#603f24')
    jitter(img, 5, 47)
    rect(img, 0, 0, 15, 1, '#2a2b2e'); rect(img, 0, 14, 15, 15, '#2a2b2e')
    rect(img, 0, 0, 1, 15, '#2a2b2e'); rect(img, 14, 0, 15, 15, '#2a2b2e')
    for i in range(2, 14):
        rect(img, i, i, i, i, '#3a3b3e')      # Z brace
    rect(img, 11, 7, 12, 9, '#a3a6ab')       # handle
    return img

def van_interior():
    img = new('#241a12')
    jitter(img, 4, 48)
    return img

def hazard_stripes(a, b):
    img = new(a)
    px = img.load()
    for y in range(16):
        for x in range(16):
            if ((x + y) // 4) % 2 == 0:
                px[x, y] = hexc(b)
    return img

def arrow_sign(up, fg):
    img = new('#1b1c1f')
    rect(img, 0, 0, 15, 0, '#8a8d92'); rect(img, 0, 15, 15, 15, '#8a8d92')
    rect(img, 0, 0, 0, 15, '#8a8d92'); rect(img, 15, 0, 15, 15, '#8a8d92')
    shaft = (6, 5, 9, 12) if not up else (6, 3, 9, 10)
    rect(img, *shaft, fg)
    for i in range(5):
        y = 12 - i if not up else 3 + i
        rect(img, 3 + i, y, 12 - i, y, fg)
    return img

def item_goods_wagon():
    rows = [
        "................",
        "................",
        "................",
        "....CCCC.SSSS...",
        "....CccC.SSSS...",
        "..OOOOOOOOOOOO..",
        "..ObOOOOOOOObO..",
        "..OOOOOOOOOOOO..",
        "..ddddddddddddd.",
        "..ObOOOOOOOObO..",
        "..OOOOOOOOOOOO..",
        "riiiiiiiiiiiiiir",
        "...WWW....WWW...",
        "..WhhhW..WhhhW..",
        "...WWW....WWW...",
        "................",
    ]
    pal = {'O': '#7c3a26', 'b': '#2e3034', 'd': '#5e2a1b', 'C': '#5c4022', 'c': '#b08850', 'S': '#c9b58a',
           'r': '#c62a2a', 'i': '#2b2d31', 'W': '#141518', 'h': '#55585e'}
    return sprite(rows, pal)

def item_container_flat():
    rows = [
        "................",
        "................",
        "..BBBBBB.AAAAAA.",
        "..BbBbBB.AaAaAA.",
        "..BbBbBB.AaAaAA.",
        "..BbBbBB.AaAaAA.",
        "..BbBbBB.AaAaAA.",
        "..BbBbBB.AaAaAA.",
        "..BBBBBB.AAAAAA.",
        "..kkkkkkkkkkkkk.",
        "..iiiiiiiiiiiii.",
        "riiiiiiiiiiiiiir",
        "...WWW....WWW...",
        "..WhhhW..WhhhW..",
        "...WWW....WWW...",
        "................",
    ]
    pal = {'B': '#2f5d8a', 'b': '#24486c', 'A': '#b4532a', 'a': '#8f3f1f', 'k': '#3a3b3e',
           'r': '#c62a2a', 'i': '#2b2d31', 'W': '#141518', 'h': '#55585e'}
    return sprite(rows, pal)

def item_box_van():
    rows = [
        "................",
        "...gggggggggg...",
        "..gggggggggggg..",
        "..VVVVVVVVVVVV..",
        "..VvVVvDDDDvVV..",
        "..VvVVvDdDDvVV..",
        "..VvVVvDDdDvVV..",
        "..VvVVvDDDdvVV..",
        "..VvVVvDDDDvVV..",
        "..VVVVVVVVVVVV..",
        "..kkkkkkkkkkkk..",
        "riiiiiiiiiiiiiir",
        "...WWW....WWW...",
        "..WhhhW..WhhhW..",
        "...WWW....WWW...",
        "................",
    ]
    pal = {'g': '#55585e', 'V': '#6e4a2e', 'v': '#57391f', 'D': '#7a5334', 'd': '#3a3b3e', 'k': '#2a2b2e',
           'r': '#c62a2a', 'i': '#2b2d31', 'W': '#141518', 'h': '#55585e'}
    return sprite(rows, pal)


# ================================================================ round 5: rolling stock

def diesel_hood():
    img = new('#2b4f7c')  # rail blue
    jitter(img, 4, 51)
    for y in (3, 5, 7, 9, 11):
        rect(img, 3, y, 12, y, '#1d3756')     # louvres
    rect(img, 0, 15, 15, 15, '#1a2b40')
    rect(img, 0, 0, 15, 0, '#3d6798')
    return img

def diesel_cab():
    img = new('#2b4f7c')
    jitter(img, 4, 52)
    rect(img, 2, 2, 13, 8, '#c9cdd2')       # window frame
    rect(img, 3, 3, 12, 7, '#1c2a33')       # glass
    rect(img, 4, 3, 5, 4, '#3a5566')        # glint
    rect(img, 0, 15, 15, 15, '#1a2b40')
    return img

def diesel_grille():
    img = new('#1b1c1f')
    for y in range(1, 15, 2):
        rect(img, 1, y, 14, y, '#4a4d52')
    rect(img, 0, 0, 15, 0, '#2b4f7c'); rect(img, 0, 15, 15, 15, '#2b4f7c')
    rect(img, 0, 0, 0, 15, '#2b4f7c'); rect(img, 15, 0, 15, 15, '#2b4f7c')
    return img

def electric_side():
    img = new('#8a2b2b')  # crimson
    jitter(img, 4, 53)
    for x0 in (1, 6, 11):
        rect(img, x0, 2, x0 + 3, 6, '#1c2a33')   # windows
        dot(img, x0, 2, '#3a5566')
    rect(img, 0, 9, 15, 10, '#c9cdd2')          # silver stripe
    rect(img, 0, 15, 15, 15, '#4a1414')
    rect(img, 0, 0, 15, 0, '#a33a3a')
    return img

def electric_end():
    img = new('#8a2b2b')
    jitter(img, 4, 54)
    rect(img, 1, 2, 6, 6, '#1c2a33'); rect(img, 9, 2, 14, 6, '#1c2a33')  # windscreens
    dot(img, 2, 3, '#3a5566'); dot(img, 10, 3, '#3a5566')
    rect(img, 0, 9, 15, 10, '#c9cdd2')
    rect(img, 7, 8, 8, 14, '#5a1c1c')          # gangway door
    return img

def dining_side():
    img = new('#5a3a22')  # umber lower panels
    jitter(img, 4, 55)
    rect(img, 0, 0, 15, 1, '#efe2c0')          # cream top rail
    rect(img, 0, 2, 15, 2, '#c9a44a')          # gold line
    rect(img, 0, 9, 15, 9, '#c9a44a')
    rect(img, 0, 14, 15, 15, '#2e1d10')
    for x in (0, 8):
        rect(img, x, 3, x, 8, '#472d1a')
    return img

def sleeper_side():
    img = new('#1f2b4f')  # midnight blue
    jitter(img, 4, 56)
    rect(img, 0, 1, 15, 1, '#c9a44a')
    rect(img, 0, 14, 15, 14, '#c9a44a')
    for x in (0, 8):
        rect(img, x, 2, x, 13, '#16203b')
    return img

def observation_side():
    img = new('#2c5a5a')  # deep teal
    jitter(img, 4, 57)
    rect(img, 0, 0, 15, 1, '#efe2c0')
    rect(img, 0, 2, 15, 2, '#c9a44a')
    rect(img, 0, 14, 15, 15, '#1a3838')
    return img

def mail_side():
    img = new('#b31b1b')  # post office red
    jitter(img, 4, 58)
    for x in range(0, 16, 3):
        rect(img, x, 0, x, 15, '#9a1616')
    rect(img, 0, 11, 15, 15, '#1b1c1f')        # black lower band
    rect(img, 0, 10, 15, 10, '#c9a44a')
    rect(img, 3, 3, 12, 5, '#c9a44a')          # gold crest band
    rect(img, 4, 4, 11, 4, '#b31b1b')
    return img

def mail_door():
    img = new('#a31919')
    jitter(img, 4, 59)
    rect(img, 0, 0, 15, 1, '#1b1c1f'); rect(img, 0, 14, 15, 15, '#1b1c1f')
    rect(img, 0, 0, 1, 15, '#1b1c1f'); rect(img, 14, 0, 15, 15, '#1b1c1f')
    rect(img, 5, 5, 10, 6, '#1b1c1f')          # letter slot
    rect(img, 5, 5, 10, 5, '#c9a44a')
    rect(img, 11, 8, 12, 10, '#c9a44a')        # handle
    return img

def lamp_warm():
    img = new('#f6d27a')
    circle(img, 8, 8, 6, '#fff1c4')
    circle(img, 8, 8, 3, '#ffffff')
    rect(img, 0, 0, 15, 0, '#8a6a2a'); rect(img, 0, 15, 15, 15, '#8a6a2a')
    return img


# vanilla dye colours, in DyeColor order (paint 1..16)
DYES = [('white', '#f9fffe'), ('orange', '#f9801d'), ('magenta', '#c74ebd'), ('light_blue', '#3ab3da'),
        ('yellow', '#fed83d'), ('lime', '#80c71f'), ('pink', '#f38baa'), ('gray', '#474f52'),
        ('light_gray', '#9d9d97'), ('cyan', '#169c9c'), ('purple', '#8932b8'), ('blue', '#3c44aa'),
        ('brown', '#835432'), ('green', '#5e7c16'), ('red', '#b02e26'), ('black', '#1d1d21')]


def repaint(img, livery, dye):
    """Recolours the livery colour of a texture to a dye colour, keeping its shading. Pixels in
    other colours (lining, windows, lamps, black ironwork) are left alone."""
    import colorsys
    lr, lg, lb, _ = hexc(livery)
    lh, ls, lv = colorsys.rgb_to_hsv(lr / 255, lg / 255, lb / 255)
    dr, dg, db, _ = hexc(dye)
    out = img.copy()
    px = out.load()
    for y in range(out.height):
        for x in range(out.width):
            r, g, b, a = px[x, y]
            h, s_, v = colorsys.rgb_to_hsv(r / 255, g / 255, b / 255)
            dh = min(abs(h - lh), 1 - abs(h - lh))
            if dh > 0.06 or s_ < ls * 0.45 or v < 0.04:
                continue
            shade = v / lv if lv > 0 else 1.0
            px[x, y] = (min(255, int(dr * shade)), min(255, int(dg * shade)), min(255, int(db * shade)), a)
    return out


def item_diesel_shunter():
    rows = [
        "................",
        "...gggggg.......",
        "...BBBBBB.......",
        "...BwwwwB....d..",
        "...BwwwwB....d..",
        "...BBBBBBbbbbbb.",
        "...BBBBBBblblbB.",
        "...BBBBBBblblbB.",
        "..SSSSSSSSSSSSS.",
        "..iiiiiiiiiiiii.",
        "rSiiiiiiiiiiiiSr",
        "...WWW.WWW.WWW..",
        "..WhhhWhhhWhhhW.",
        "...WWW.WWW.WWW..",
        "................",
        "................",
    ]
    pal = {'g': '#55585e', 'B': '#2b4f7c', 'b': '#1d3756', 'l': '#3d6798', 'w': '#1c2a33', 'd': '#1b1c1f',
           'S': '#e8b923', 'r': '#1b1c1f', 'i': '#2b2d31', 'W': '#141518', 'h': '#55585e'}
    return sprite(rows, pal)

def item_electric_locomotive():
    rows = [
        "......d.d.......",
        ".....d...d......",
        "....dddddddd....",
        "..gggggggggggg..",
        "..RRRRRRRRRRRR..",
        "..RwwRwwRwwRwR..",
        "..RwwRwwRwwRwR..",
        "..RRRRRRRRRRRR..",
        "..ssssssssssss..",
        "..RRRRRRRRRRRR..",
        "riiiiiiiiiiiiiir",
        "..WW.WW..WW.WW..",
        ".WhhWhhW.WhhWhhW",
        "..WW.WW..WW.WW..",
        "................",
        "................",
    ]
    pal = {'d': '#2b2d31', 'g': '#55585e', 'R': '#8a2b2b', 'w': '#1c2a33', 's': '#c9cdd2',
           'r': '#c62a2a', 'i': '#2b2d31', 'W': '#141518', 'h': '#55585e'}
    return sprite(rows, pal)

def _coach_sprite(body, band, extra=None):
    rows = [
        "................",
        "................",
        "...gggggggggg...",
        "..GGGGGGGGGGGG..",
        "..p.p..p..p.p...",
        "..p.p..p..p.p...",
        "..p.p..p..p.p...",
        "..cccccccccccc..",
        "..MMMMMMMMMMMM..",
        "..MyMMMMMMMMyM..",
        "..MMMMMMMMMMMM..",
        "riiiiiiiiiiiiiir",
        "..WW.WW..WW.WW..",
        ".WhhWhhW.WhhWhhW",
        "..WW.WW..WW.WW..",
        "................",
    ]
    if extra:
        for (r, c, ch) in extra:
            row = list(rows[r]); row[c] = ch; rows[r] = ''.join(row)
    pal = {'g': '#55585e', 'G': '#3c3f44', 'p': '#25272b', 'c': band, 'M': body, 'y': '#c9a44a',
           'r': '#c62a2a', 'i': '#2b2d31', 'W': '#141518', 'h': '#55585e', 'L': '#f6d27a', 'R': '#c4302b',
           'D': '#8fb8c8'}
    return sprite(rows, pal)

def item_dining_car():
    return _coach_sprite('#5a3a22', '#efe2c0', [(5, 4, 'L'), (5, 10, 'L'), (1, 11, 'p'), (2, 11, 'p')])

def item_sleeping_car():
    return _coach_sprite('#1f2b4f', '#c9a44a', [(6, 3, 'R'), (6, 4, 'R'), (6, 10, 'R'), (6, 11, 'R'),
                                                 (4, 3, 'p'), (4, 5, 'p'), (4, 8, 'p'), (4, 10, 'p')])

def item_observation_car():
    return _coach_sprite('#2c5a5a', '#efe2c0', [(1, 5, 'D'), (1, 6, 'D'), (1, 7, 'D'), (1, 8, 'D'), (1, 9, 'D'),
                                                 (2, 2, 'D'), (2, 3, 'D')])

def item_mail_van():
    rows = [
        "................",
        "...gggggggggg...",
        "..gggggggggggg..",
        "..MMMMMMMMMMMM..",
        "..MyyyyyyyyyyM..",
        "..MMMMDDDDMMMM..",
        "..MMMMDkkDMMMM..",
        "..MMMMDDDDMMMM..",
        "..yyyyyyyyyyyy..",
        "..bbbbbbbbbbbb..",
        "..bbbbbbbbbbbb..",
        "riiiiiiiiiiiiiir",
        "...WWW....WWW...",
        "..WhhhW..WhhhW..",
        "...WWW....WWW...",
        "................",
    ]
    pal = {'g': '#55585e', 'M': '#b31b1b', 'y': '#c9a44a', 'D': '#a31919', 'k': '#1b1c1f', 'b': '#1b1c1f',
           'r': '#c62a2a', 'i': '#2b2d31', 'W': '#141518', 'h': '#55585e'}
    return sprite(rows, pal)
