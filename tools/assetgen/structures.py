"""Round 6: water tower, coaling stage, tunnel portal, girder bridge, bridge pier, departure board,
turntable. Run after rolling_stock.py (and before guide.py)."""
import os

from PIL import Image

import generate as g
import textures as tx
from generate import NS, ASSETS, DATA, box, write_json, save_png, facing_variants
from expansion import merge_json

T = lambda name: f'{NS}:block/{name}'
MC = lambda name: f'minecraft:block/{name}'

# ------------------------------------------------------------------ pixel fonts for the departure board

FONT5 = {
    'D': ['XXXX.', 'X...X', 'X...X', 'X...X', 'X...X', 'X...X', 'XXXX.'],
    'U': ['X...X', 'X...X', 'X...X', 'X...X', 'X...X', 'X...X', '.XXX.'],
    'E': ['XXXXX', 'X....', 'X....', 'XXXX.', 'X....', 'X....', 'XXXXX'],
    'H': ['X...X', 'X...X', 'X...X', 'XXXXX', 'X...X', 'X...X', 'X...X'],
    'R': ['XXXX.', 'X...X', 'X...X', 'XXXX.', 'X.X..', 'X..X.', 'X...X'],
    'G': ['.XXX.', 'X...X', 'X....', 'X.XXX', 'X...X', 'X...X', '.XXX.'],
    'O': ['.XXX.', 'X...X', 'X...X', 'X...X', 'X...X', 'X...X', '.XXX.'],
    'N': ['X...X', 'XX..X', 'X.X.X', 'X..XX', 'X...X', 'X...X', 'X...X'],
    '-': ['.....', '.....', '.....', 'XXXXX', '.....', '.....', '.....'],
    'X': ['X...X', 'X...X', '.X.X.', '..X..', '.X.X.', 'X...X', 'X...X'],
    'T': ['XXXXX', '..X..', '..X..', '..X..', '..X..', '..X..', '..X..'],
    'A': ['.XXX.', 'X...X', 'X...X', 'XXXXX', 'X...X', 'X...X', 'X...X'],
    'I': ['.XXX.', '..X..', '..X..', '..X..', '..X..', '..X..', '.XXX.'],
    ' ': ['.....'] * 7,
}
FONT3 = {
    'N': ['X.X', 'XXX', 'XXX', 'X.X', 'X.X'], 'E': ['XXX', 'X..', 'XX.', 'X..', 'XXX'],
    'X': ['X.X', 'X.X', '.X.', 'X.X', 'X.X'], 'T': ['XXX', '.X.', '.X.', '.X.', '.X.'],
    'R': ['XX.', 'X.X', 'XX.', 'X.X', 'X.X'], 'A': ['.X.', 'X.X', 'XXX', 'X.X', 'X.X'],
    'I': ['XXX', '.X.', '.X.', '.X.', 'XXX'], ' ': ['...'] * 5,
}
SEGMENTS = {  # seven-segment digits: a b c d e f g
    0: 'abcdef', 1: 'bc', 2: 'abged', 3: 'abgcd', 4: 'fgbc', 5: 'afgcd', 6: 'afgedc', 7: 'abc', 8: 'abcdefg', 9: 'abcdfg'}


def text_image(text, font, size, colour, top, background='#0d0e10'):
    img = tx.new(background, size)
    px = img.load()
    glyph_w = len(next(iter(font.values()))[0])
    total = len(text) * (glyph_w + 1) - 1
    x0 = (size - total) // 2
    for k, ch in enumerate(text):
        for y, row in enumerate(font[ch]):
            for x, bit in enumerate(row):
                if bit == 'X':
                    px[x0 + k * (glyph_w + 1) + x, top + y] = tx.hexc(colour)
    return img


def digit_image(d):
    img = tx.new('#0d0e10')
    on, off = '#ffb21e', '#2a1d0a'
    seg = {'a': (5, 1, 10, 2), 'b': (10, 2, 11, 7), 'c': (10, 8, 11, 13), 'd': (5, 13, 10, 14),
           'e': (4, 8, 5, 13), 'f': (4, 2, 5, 7), 'g': (5, 7, 10, 8)}
    for name, (x0, y0, x1, y1) in seg.items():
        tx.rect(img, x0, y0, x1, y1, on if name in SEGMENTS[d] else off)
    return img


def girder_steel():
    img = tx.new('#3b4a44')
    tx.jitter(img, 4, 61)
    tx.rect(img, 0, 0, 15, 0, '#566a61'); tx.rect(img, 0, 15, 15, 15, '#2a3531')
    for x in (2, 6, 10, 14):
        for y in (2, 13):
            tx.dot(img, x, y, '#7d8f86')
    return img


def turntable_top():
    img = tx.new('#7d7d79')
    px = img.load()
    for y in range(16):
        for x in range(16):
            d = ((x - 7.5) ** 2 + (y - 7.5) ** 2) ** 0.5
            if d < 6.6:
                px[x, y] = tx.hexc('#6b4a2b' if (y % 3) else '#523720')   # timber deck
            elif d < 7.6:
                px[x, y] = tx.hexc('#2b2d31')                               # gap round the deck
    tx.rect(img, 7, 7, 8, 8, '#a3a6ab')                                     # pivot
    return img


def turntable_side():
    img = tx.new('#7d7d79')
    tx.jitter(img, 5, 62)
    tx.rect(img, 0, 0, 15, 1, '#55585e')
    tx.rect(img, 0, 2, 15, 2, '#2b2d31')
    return img


def item_water_tower():
    rows = [
        "....rrrrrrr.....",
        "...rrrrrrrrr....",
        "...TTTTTTTTT....",
        "...TbbbbbbbT....",
        "...TTTTTTTTT....",
        "...TbbbbbbbT....",
        "...TTTTTTTTTdd..",
        "....p.p.p.p..d..",
        "....p.p.p.p.....",
        "....pxp.pxp.....",
        "....p.pxp.p.....",
        "....p.p.p.p.....",
        "....pxp.pxp.....",
        "....p.p.p.p.....",
        "...sssssssss....",
        "................",
    ]
    pal = {'r': '#3c3f44', 'T': '#7a5a3a', 'b': '#2b2d31', 'd': '#2b2d31', 'p': '#5a4630', 'x': '#3e2f1f', 's': '#9a9a96'}
    return tx.sprite(rows, pal)


def item_tunnel_portal():
    rows = [
        "cccccccccccccccc",
        "SSSSSSSSSSSSSSSS",
        "SSSSSSSkkSSSSSSS",
        "SSSSSrrkkrrSSSSS",
        "SSSSr......rSSSS",
        "SSSr........rSSS",
        "SSr..........rSS",
        "SSr..........rSS",
        "SSr..........rSS",
        "SSr..........rSS",
        "SSr..........rSS",
        "SSr..........rSS",
        "SSr..........rSS",
        "SSr.=======..rSS",
        "SSr..........rSS",
        "pppp........pppp",
    ]
    pal = {'c': '#a9a9a4', 'S': '#7c7c78', 'k': '#c9c9c4', 'r': '#a9a9a4', '.': '#1a1a1c', '=': '#6b4a2b', 'p': '#6c6c68'}
    return tx.sprite(rows, pal)


# ------------------------------------------------------------------ models (face north: the track is at -Z)

def water_tower(upper):
    t = {'particle': MC('spruce_planks'), 'post': MC('spruce_log'), 'tank': MC('spruce_planks'),
         'dark': T('loco_dark'), 'roof': T('loco_roof'), 'base': MC('smooth_stone'), 'band': T('loco_iron')}
    e = []
    for x0 in (1, 13):
        for z0 in (1, 13):
            e.append(box((x0, 0, z0), (x0 + 2, 16, z0 + 2), 'post'))
    for z0 in (1.5, 13.5):
        e.append(box((3, 7, z0), (13, 8, z0 + 1), 'post'))
    for x0 in (1.5, 13.5):
        e.append(box((x0, 7, 3), (x0 + 1, 8, 13), 'post'))
    e.append(box((7, 0, 7), (9, 16, 9), 'dark'))           # rising main
    if not upper:
        e.append(box((0, 0, 0), (16, 1, 16), 'base'))
        return g.model(t, e)
    e.append(box((-2, 16, -2), (18, 30, 18), 'tank', full_uv=('north', 'south', 'east', 'west')))
    for y in (18.5, 26.5):
        e.append(box((-2.3, y, -2.3), (18.3, y + 1, 18.3), 'band'))
    e.append(box((-2.5, 30, -2.5), (18.5, 31, 18.5), 'roof'))
    e.append(box((2, 31, 2), (14, 32, 14), 'roof'))
    # spout swung out over the track, and its nozzle (kept above the tallest engine's roof)
    e.append(box((7, 14.5, -12), (9, 16, -2), 'dark'))
    e.append(box((6.5, 13.5, -10.5), (9.5, 14.5, -5.5), 'dark'))
    e.append(box((7.5, 16, -3), (8.5, 22, -2), 'dark'))    # chain to the spout
    return g.model(t, e)


def coaling_stage():
    t = {'particle': MC('spruce_planks'), 'post': MC('spruce_log'), 'planks': MC('spruce_planks'),
         'coal': MC('coal_block'), 'iron': T('loco_iron'), 'dark': T('loco_dark')}
    e = []
    for x0 in (1, 13):
        for z0 in (4, 13):
            e.append(box((x0, 0, z0), (x0 + 2, 12, z0 + 2), 'post'))
    e.append(box((1, 12, 3), (15, 29, 15), 'planks', full_uv=('north', 'south', 'east', 'west')))
    for y in (15, 24):
        e.append(box((0.7, y, 2.7), (15.3, y + 1, 15.3), 'dark'))
    e.append(box((2, 29, 4), (14, 30, 14), 'coal'))
    e.append(box((4, 30, 6), (12, 30.8, 12), 'coal'))
    # chute out over the track, high enough to clear the engines' roofs
    e.append(box((5.5, 29.5, -11), (10.5, 30.5, 3), 'iron'))
    e.append(box((5, 30.5, -11), (5.5, 32, 3), 'iron'))
    e.append(box((10.5, 30.5, -11), (11, 32, 3), 'iron'))
    return g.model(t, e)


def tunnel_portal():
    t = {'particle': MC('stone_bricks'), 'wall': MC('stone_bricks'), 'ring': MC('smooth_stone'),
         'key': MC('chiseled_stone_bricks')}
    e = []
    # opening rows (y from, y to, x from, x to), local y -16 is rail level
    rows = [(-16, 10, -9, 25), (10, 14, -8, 24), (14, 17, -6, 22), (17, 19.5, -3, 19), (19.5, 21, 1, 15)]
    e.append(box((-16, -16, 0), (-9, 30, 4), 'wall'))
    e.append(box((25, -16, 0), (32, 30, 4), 'wall'))
    for y0, y1, x0, x1 in rows[1:]:
        e.append(box((-9, y0, 0), (x0, y1, 4), 'wall'))
        e.append(box((x1, y0, 0), (25, y1, 4), 'wall'))
    e.append(box((-9, 21, 0), (25, 30, 4), 'wall'))
    # voussoir ring standing proud of the face
    for y0, y1, x0, x1 in rows:
        e.append(box((x0 - 1.5, y0, -0.6), (x0, y1, 0), 'ring'))
        e.append(box((x1, y0, -0.6), (x1 + 1.5, y1, 0), 'ring'))
    e.append(box((1, 21, -0.6), (15, 22.5, 0), 'ring'))
    e.append(box((6.5, 20.5, -1.2), (9.5, 25, 0), 'key'))
    # coping and plinths
    e.append(box((-16, 30, -1), (32, 32, 4), 'ring'))
    e.append(box((-16, -16, -1), (-9, -12, 0), 'ring'))
    e.append(box((25, -16, -1), (32, -12, 0), 'ring'))
    return g.model(t, e)


def girder_bridge():
    """Track runs along Z. Deck girders below the rail, low Warren trusses either side."""
    t = {'particle': T('girder_steel'), 'steel': T('girder_steel'), 'deck': MC('spruce_planks')}
    e = [box((0, 15, 0), (16, 16, 16), 'deck')]
    for x0 in (2, 11):
        e.append(box((x0, 0, 0), (x0 + 3, 2, 16), 'steel'))
        e.append(box((x0 + 1, 2, 0), (x0 + 2, 13, 16), 'steel'))
        e.append(box((x0, 13, 0), (x0 + 3, 15, 16), 'steel'))
    e.append(box((-6, 12, 7), (22, 14, 9), 'steel'))           # cross girder carrying the trusses
    for x0 in (-6, 20):
        e.append(box((x0, 14, 0), (x0 + 2, 16, 16), 'steel'))  # bottom chord
        e.append(box((x0, 27, 0), (x0 + 2, 29, 16), 'steel'))  # top chord
        e.append(box((x0, 16, 0), (x0 + 2, 27, 1.5), 'steel'))  # vertical
        e.append(box((x0 + 0.25, 15, 0.5), (x0 + 1.75, 16.5, 17.5), 'steel',
                     rotation={'origin': [x0 + 1, 15.75, 0.5], 'axis': 'x', 'angle': -45}))
    return g.model(t, e)


def bridge_pier():
    t = {'particle': MC('stone_bricks'), 'wall': MC('stone_bricks'), 'cap': MC('smooth_stone')}
    return g.model(t, [box((3, 0, 3), (13, 13, 13), 'wall'), box((1, 13, 1), (15, 16, 15), 'cap')])


def turntable():
    return {'parent': 'minecraft:block/cube', 'textures': {
        'particle': T('turntable_side'), 'up': T('turntable_top'), 'down': MC('smooth_stone'),
        'north': T('turntable_side'), 'south': T('turntable_side'), 'east': T('turntable_side'), 'west': T('turntable_side')}}


def board_base():
    t = {'particle': T('signal_black'), 'black': T('signal_black'), 'metal': T('signal_metal'),
         'header': T('board_header')}
    e = [box((1, 0, 7.5), (2.5, 7, 8.5), 'metal'), box((13.5, 0, 7.5), (15, 7, 8.5), 'metal'),
         box((0, 6, 7), (16, 16, 9), 'black'),
         box((1, 13.5, 6.9), (15, 15.5, 7), 'header', uvs={'north': [0, 0, 16, 2]}, skip=('south', 'east', 'west', 'up', 'down'),
             shade=False)]
    return g.model(t, e)


def board_panel(tex, frm, to, uv):
    t = {'particle': T('signal_black'), 'panel': T(tex)}
    return g.model(t, [box(frm, to, 'panel', uvs={'north': uv}, skip=('south', 'east', 'west', 'up', 'down'), shade=False)])


def departure_board_blockstate():
    rot = {'north': 0, 'east': 90, 'south': 180, 'west': 270}
    parts = []
    for facing, y in rot.items():
        def part(model, **when):
            entry = {'model': T(model)}
            if y:
                entry['y'] = y
            return {'when': dict(facing=facing, **when), 'apply': entry}
        parts.append(part('departure_board_base'))
        for s in range(4):
            parts.append(part(f'departure_board_status_{s}', status=str(s)))
        # digits only while a train is due or here; no leading zero
        for d in range(10):
            if d > 0:
                parts.append(part(f'departure_board_tens_{d}', tens=str(d), status='1|2'))
            parts.append(part(f'departure_board_ones_{d}', ones=str(d), status='1|2'))
    return {'multipart': parts}


def main():
    blocks = {'girder_steel': girder_steel(), 'turntable_top': turntable_top(), 'turntable_side': turntable_side()}
    for d in range(10):
        blocks[f'board_digit_{d}'] = digit_image(d)
    for name, img in blocks.items():
        save_png(img, 'block/' + name)
    save_png(text_image('NEXT TRAIN', FONT5, 64, '#e8e8e8', 0), 'block/board_header')
    for s, (word, colour) in enumerate((('--', '#5a4a2a'), ('DUE', '#ffb21e'), ('HERE', '#5fe36b'), ('GONE', '#9a8f7a'))):
        save_png(text_image(word, FONT5, 32, colour, 6), f'block/board_status_{s}')

    mdir = os.path.join(ASSETS, 'models/block')
    bs = os.path.join(ASSETS, 'blockstates')
    W = lambda name, m: write_json(os.path.join(mdir, name + '.json'), m)
    W('water_tower_lower', water_tower(False))
    W('water_tower_upper', water_tower(True))
    W('coaling_stage', coaling_stage())
    W('tunnel_portal', tunnel_portal())
    W('girder_bridge', girder_bridge())
    W('bridge_pier', bridge_pier())
    W('turntable', turntable())
    W('departure_board_base', board_base())
    for s in range(4):
        W(f'departure_board_status_{s}', board_panel(f'board_status_{s}', (1, 7.5, 6.9), (9, 12.5, 7), [0, 0, 16, 10]))
    for d in range(10):
        # Seen from the front of a north-facing model, higher X is on the viewer's left:
        # so the tens digit sits at the higher X.
        W(f'departure_board_tens_{d}', board_panel(f'board_digit_{d}', (12.5, 7.5, 6.9), (15, 12.5, 7), [4, 0, 12, 16]))
        W(f'departure_board_ones_{d}', board_panel(f'board_digit_{d}', (9.5, 7.5, 6.9), (12, 12.5, 7), [4, 0, 12, 16]))

    write_json(os.path.join(bs, 'water_tower.json'), facing_variants(
        lambda c: T('water_tower_' + c['half']), {'half': ['lower', 'upper']}))
    write_json(os.path.join(bs, 'coaling_stage.json'), facing_variants(lambda c: T('coaling_stage'), {'powered': ['false', 'true']}))
    write_json(os.path.join(bs, 'tunnel_portal.json'), facing_variants(lambda c: T('tunnel_portal')))
    write_json(os.path.join(bs, 'girder_bridge.json'), {'variants': {
        'axis=z': {'model': T('girder_bridge')}, 'axis=x': {'model': T('girder_bridge'), 'y': 90}}})
    write_json(os.path.join(bs, 'bridge_pier.json'), {'variants': {'': {'model': T('bridge_pier')}}})
    write_json(os.path.join(bs, 'turntable.json'), {'variants': {
        'powered=false': {'model': T('turntable')}, 'powered=true': {'model': T('turntable')}}})
    write_json(os.path.join(bs, 'departure_board.json'), departure_board_blockstate())

    for name, model in (('coaling_stage', 'coaling_stage'), ('girder_bridge', 'girder_bridge'),
                        ('bridge_pier', 'bridge_pier'), ('turntable', 'turntable'),
                        ('departure_board', 'departure_board_base')):
        write_json(os.path.join(ASSETS, 'items', name + '.json'), {'model': {'type': 'minecraft:model', 'model': T(model)}})
    for name, img in (('water_tower', item_water_tower()), ('tunnel_portal', item_tunnel_portal())):
        save_png(img, 'item/' + name)
        write_json(os.path.join(ASSETS, 'items', name + '.json'),
                   {'model': {'type': 'minecraft:model', 'model': f'{NS}:item/{name}'}})
        write_json(os.path.join(ASSETS, 'models/item', name + '.json'),
                   {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'{NS}:item/{name}'}})

    names = ('water_tower', 'coaling_stage', 'tunnel_portal', 'girder_bridge', 'bridge_pier', 'departure_board', 'turntable')
    for name in names:
        entry = {'type': 'minecraft:item', 'name': f'{NS}:{name}'}
        if name == 'water_tower':
            # only the lower half drops, as with vanilla doors, so the tower comes back as one item
            entry['condition'] = {'type': 'minecraft:match_block', 'blocks': f'{NS}:water_tower', 'state': {'half': 'lower'}}
        write_json(os.path.join(DATA, NS, 'loot_table/blocks', name + '.json'), {
            'type': 'minecraft:block',
            'pools': [{'condition': {'type': 'minecraft:survives_explosion'}, 'entries': [entry], 'rolls': 1}]})
    merge_json(os.path.join(DATA, 'minecraft/tags/block/mineable/pickaxe.json'),
               {'values': [f'{NS}:{n}' for n in ('tunnel_portal', 'girder_bridge', 'bridge_pier', 'departure_board', 'turntable')]})
    merge_json(os.path.join(DATA, 'minecraft/tags/block/mineable/axe.json'),
               {'values': [f'{NS}:water_tower', f'{NS}:coaling_stage']})

    rdir = os.path.join(DATA, NS, 'recipe')
    def shaped(name, pattern, key, count=1, category='building'):
        result = {'id': f'{NS}:{name}'}
        if count > 1:
            result['count'] = count
        write_json(os.path.join(rdir, name + '.json'), {
            'type': 'minecraft:crafting_shaped', 'category': category, 'key': key, 'pattern': pattern, 'result': result})
    shaped('coaling_stage', ['IHI', 'PCP'], {'I': 'minecraft:iron_ingot', 'H': 'minecraft:hopper', 'P': '#minecraft:planks', 'C': 'minecraft:coal_block'}, category='redstone')
    shaped('water_tower', ['PCP', 'S S', 'S S'], {'P': '#minecraft:planks', 'C': 'minecraft:cauldron', 'S': 'minecraft:stick'})
    shaped('tunnel_portal', ['SSS', 'S S'], {'S': 'minecraft:stone_bricks'})
    shaped('girder_bridge', ['I I', 'III'], {'I': 'minecraft:iron_ingot'}, count=4)
    shaped('bridge_pier', ['S', 'S', 'S'], {'S': 'minecraft:stone_bricks'}, count=3)
    shaped('departure_board', ['III', 'GCG'], {'I': 'minecraft:iron_ingot', 'G': 'minecraft:glowstone_dust', 'C': 'minecraft:comparator'}, category='redstone')
    shaped('turntable', ['RRR', 'SPS'], {'R': 'minecraft:rail', 'S': 'minecraft:smooth_stone', 'P': 'minecraft:piston'}, category='redstone')

    merge_json(os.path.join(ASSETS, 'lang/en_us.json'), {
        'block.zacs_ironhorse.water_tower': 'Water Tower',
        'block.zacs_ironhorse.coaling_stage': 'Coaling Stage',
        'block.zacs_ironhorse.tunnel_portal': 'Tunnel Portal',
        'block.zacs_ironhorse.girder_bridge': 'Girder Bridge',
        'block.zacs_ironhorse.bridge_pier': 'Bridge Pier',
        'block.zacs_ironhorse.departure_board': 'Departure Board',
        'block.zacs_ironhorse.turntable': 'Turntable',
        'message.zacs_ironhorse.turntable_no_rail': 'Lay a straight, flat rail on the turntable first.',
        'message.zacs_ironhorse.turntable_moving': 'Wait for it to stop before turning it.',
        'message.zacs_ironhorse.turntable_coupled': 'Uncouple it first: the turntable turns one vehicle at a time.',
    })
    print('structures written')


if __name__ == '__main__':
    main()
