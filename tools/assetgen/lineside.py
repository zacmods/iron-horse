"""Lineside: telegraph poles and wires, mile post, gradient post, lineside fence, lever frame and
signal box nameboard. Also makes the railway signal's blockstate know about lever frames.
Run after structures.py (and before guide.py)."""
import os

import generate as g
import textures as tx
from generate import NS, ASSETS, DATA, box, write_json, save_png, facing_variants
from expansion import merge_json

T = lambda name: f'{NS}:block/{name}'
MC = lambda name: f'minecraft:block/{name}'
ROT = {'north': 0, 'east': 90, 'south': 180, 'west': 270}

FONT = {
    'A': ['.XXX.', 'X...X', 'X...X', 'XXXXX', 'X...X', 'X...X', 'X...X'],
    'B': ['XXXX.', 'X...X', 'X...X', 'XXXX.', 'X...X', 'X...X', 'XXXX.'],
    'G': ['.XXX.', 'X...X', 'X....', 'X.XXX', 'X...X', 'X...X', '.XXX.'],
    'I': ['.XXX.', '..X..', '..X..', '..X..', '..X..', '..X..', '.XXX.'],
    'L': ['X....', 'X....', 'X....', 'X....', 'X....', 'X....', 'XXXXX'],
    'N': ['X...X', 'XX..X', 'X.X.X', 'X..XX', 'X...X', 'X...X', 'X...X'],
    'O': ['.XXX.', 'X...X', 'X...X', 'X...X', 'X...X', 'X...X', '.XXX.'],
    'S': ['.XXXX', 'X....', 'X....', '.XXX.', '....X', '....X', 'XXXX.'],
    'X': ['X...X', 'X...X', '.X.X.', '..X..', '.X.X.', 'X...X', 'X...X'],
    '0': ['.XXX.', 'X...X', 'X..XX', 'X.X.X', 'XX..X', 'X...X', '.XXX.'],
    '1': ['..X..', '.XX..', '..X..', '..X..', '..X..', '..X..', '.XXX.'],
    '2': ['.XXX.', 'X...X', '....X', '...X.', '..X..', '.X...', 'XXXXX'],
    '3': ['XXXX.', '....X', '....X', '.XXX.', '....X', '....X', 'XXXX.'],
    '4': ['...X.', '..XX.', '.X.X.', 'X..X.', 'XXXXX', '...X.', '...X.'],
    '5': ['XXXXX', 'X....', 'XXXX.', '....X', '....X', 'X...X', '.XXX.'],
    '6': ['.XXX.', 'X....', 'X....', 'XXXX.', 'X...X', 'X...X', '.XXX.'],
    '7': ['XXXXX', '....X', '...X.', '..X..', '.X...', '.X...', '.X...'],
    '8': ['.XXX.', 'X...X', 'X...X', '.XXX.', 'X...X', 'X...X', '.XXX.'],
    '9': ['.XXX.', 'X...X', 'X...X', '.XXXX', '....X', '....X', '.XXX.'],
    ' ': ['.....'] * 7,
}

WHITE, INK = '#f4f4f0', '#1b1c1f'
FIGURES = ['50', '100', '200', '330']


def lettered(text, size, band_h, fg, bg, border=None, top=None, scale=1):
    """A texture whose top band (size x band_h pixels) carries centred text."""
    img = tx.new(bg, size)
    px = img.load()
    if border:
        tx.rect(img, 0, 0, size - 1, 0, border); tx.rect(img, 0, band_h - 1, size - 1, band_h - 1, border)
        tx.rect(img, 0, 0, 0, band_h - 1, border); tx.rect(img, size - 1, 0, size - 1, band_h - 1, border)
    total = (len(text) * 6 - 1) * scale
    x0 = (size - total) // 2
    y0 = (band_h - 7 * scale) // 2 if top is None else top
    for k, ch in enumerate(text):
        for y, row in enumerate(FONT[ch]):
            for x, bit in enumerate(row):
                if bit == 'X':
                    for sy in range(scale):
                        for sx in range(scale):
                            px[x0 + (k * 6 + x) * scale + sx, y0 + y * scale + sy] = tx.hexc(fg)
    return img


def textures():
    imgs = {'signal_box_board': lettered('SIGNAL BOX', 64, 10, WHITE, '#7a1f1f', top=1)}
    plate = tx.new(WHITE)
    for x0, y0, x1, y1 in ((3, 4, 12, 4), (3, 11, 12, 11), (3, 4, 3, 11), (12, 4, 12, 11)):
        tx.rect(plate, x0, y0, x1, y1, INK)
    imgs['mile_post_plate'] = plate
    for d in range(10):
        imgs[f'mile_post_digit_{d}'] = lettered(str(d), 16, 16, INK, WHITE, top=1, scale=2)
    imgs['gradient_l'] = lettered('L', 32, 9, INK, WHITE, top=1)
    for f in FIGURES:
        imgs[f'gradient_{f}'] = lettered(f, 32, 9, INK, WHITE, top=1)
    imgs['insulator'] = tx.new('#dfe8e4')
    tx.rect(imgs['insulator'], 0, 5, 15, 6, '#b9c4c0'); tx.rect(imgs['insulator'], 0, 10, 15, 11, '#b9c4c0')
    imgs['telegraph_wire'] = tx.new('#202225')
    concrete = tx.new('#b8b6ae'); tx.jitter(concrete, 6, 81)
    imgs['fence_concrete'] = concrete
    for name, img in imgs.items():
        save_png(img, 'block/' + name)

    # The nameboard is three blocks wide; in the inventory it shows as a flat board.
    from PIL import Image
    icon = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    tx.rect(icon, 0, 5, 15, 10, '#7a1f1f'); tx.rect(icon, 0, 5, 15, 5, '#4d1212'); tx.rect(icon, 0, 10, 15, 10, '#4d1212')
    for x in range(1, 15, 2):
        tx.rect(icon, x, 7, x, 8, WHITE)
    save_png(icon, 'item/signal_box_nameboard')


# ------------------------------------------------------------------ models (north-facing)

def pole():
    t = {'particle': MC('dark_oak_log'), 'pole': MC('dark_oak_log'), 'end': MC('dark_oak_log_top')}
    return g.model(t, [box((6.5, 0, 6.5), (9.5, 16, 9.5), 'pole', {'up': 'end', 'down': 'end'})])


def pole_top():
    """Line runs along X: the crossarm crosses it, along Z."""
    t = {'particle': MC('dark_oak_log'), 'pole': MC('dark_oak_log'), 'end': MC('dark_oak_log_top'),
         'arm': MC('dark_oak_planks'), 'ins': T('insulator'), 'iron': T('loco_dark')}
    e = [box((6.5, 0, 6.5), (9.5, 12, 9.5), 'pole', {'up': 'end', 'down': 'end'}),
         box((7, 8, -2), (9, 10, 18), 'arm'),
         box((7.5, 5, 4), (8.5, 8, 5), 'iron'), box((7.5, 5, 11), (8.5, 8, 12), 'iron')]
    for z in (0, 4, 12, 16):
        e.append(box((7.3, 10, z - 0.7), (8.7, 12, z + 0.7), 'ins'))
    return g.model(t, e)


def wires():
    """Four wires along X, one under each insulator. The display entity stretches it."""
    t = {'particle': T('telegraph_wire'), 'w': T('telegraph_wire')}
    return g.model(t, [box((0, -0.2, z - 0.2), (16, 0.2, z + 0.2), 'w') for z in (0, 4, 12, 16)], ao=False)


def mile_post_base():
    t = {'particle': T('loco_dark'), 'iron': T('loco_dark'), 'plate': T('mile_post_plate')}
    e = [box((7, 0, 7), (9, 9, 9), 'iron'),
         box((3, 7, 7.5), (13, 15, 8.5), 'iron', {'north': 'plate', 'south': 'plate'},
             uvs={'north': [3, 4, 13, 12], 'south': [3, 4, 13, 12]})]
    return g.model(t, e)


def digit_panels(d, front_x, back_x):
    """A digit on the front (north) and back (south) of the mile post plate. Seen from the
    front, higher X is on the left; from the back, on the right."""
    t = {'particle': T('loco_dark'), 'd': T(f'mile_post_digit_{d}')}
    uv = [3, 1, 13, 15]
    return g.model(t, [
        box((front_x, 8.2, 7.4), (front_x + 4, 13.8, 7.5), 'd', uvs={'north': uv}, skip=('south', 'east', 'west', 'up', 'down')),
        box((back_x, 8.2, 8.5), (back_x + 4, 13.8, 8.6), 'd', uvs={'south': uv}, skip=('north', 'east', 'west', 'up', 'down')),
    ])


def mile_post_blockstate():
    parts = []
    for facing, y in ROT.items():
        def part(model, **when):
            entry = {'model': T(model)}
            if y:
                entry['y'] = y
            return {'when': dict(facing=facing, **when), 'apply': entry}
        parts.append(part('mile_post_base'))
        for d in range(10):
            parts.append(part(f'mile_post_single_{d}', tens='0', ones=str(d)))
            parts.append(part(f'mile_post_ones_{d}', tens='1|2|3|4|5|6|7|8|9', ones=str(d)))
            if d:
                parts.append(part(f'mile_post_tens_{d}', tens=str(d)))
    return {'multipart': parts}


def setting(s):
    """Gradient arm setting: (figure texture, tilt) with tilt +1 up, -1 down, 0 level."""
    if s == 0:
        return 'gradient_l', 0
    return f'gradient_{FIGURES[(s - 1) // 2]}', 1 if (s - 1) % 2 == 0 else -1


def gradient_post_base():
    t = {'particle': T('loco_dark'), 'iron': T('loco_dark')}
    return g.model(t, [box((7.25, 0, 7.25), (8.75, 16, 8.75), 'iron'), box((6.75, 14, 6.75), (9.25, 15, 9.25), 'iron')])


def gradient_arm(side, s):
    """The left arm (seen from the front) sticks out towards +X, the right arm towards -X.
    Rotating about Z by a positive angle lifts a +X end and drops a -X end."""
    tex, tilt = setting(s)
    t = {'particle': T('loco_dark'), 'iron': T('loco_dark'), 'f': T(tex)}
    uv = {'north': [0, 0, 16, 4.5], 'south': [0, 0, 16, 4.5]}
    if side == 'left':
        frm, to, origin, angle = (8.75, 11.5, 7.5), (15, 13.5, 8.5), [8.75, 12.5, 8], 22.5 * tilt
    else:
        frm, to, origin, angle = (1, 11.5, 7.5), (7.25, 13.5, 8.5), [7.25, 12.5, 8], -22.5 * tilt
    el = box(frm, to, 'iron', {'north': 'f', 'south': 'f'}, uvs=uv)
    if angle:
        el['rotation'] = {'origin': origin, 'axis': 'z', 'angle': angle}
    return g.model(t, [el])


def gradient_post_blockstate():
    parts = []
    for facing, y in ROT.items():
        def part(model, **when):
            entry = {'model': T(model)}
            if y:
                entry['y'] = y
            return {'when': dict(facing=facing, **when), 'apply': entry}
        parts.append(part('gradient_post_base'))
        for s in range(9):
            parts.append(part(f'gradient_post_left_{s}', left=str(s)))
            parts.append(part(f'gradient_post_right_{s}', right=str(s)))
    return {'multipart': parts}


def fence_post():
    t = {'particle': T('fence_concrete'), 'post': T('fence_concrete')}
    return g.model(t, [box((6.5, 0, 6.5), (9.5, 16, 9.5), 'post'), box((6, 15, 6), (10, 16, 10), 'post')])


def fence_side():
    """Three strands from the post to the north edge of the block."""
    t = {'particle': T('fence_concrete'), 'w': T('telegraph_wire')}
    return g.model(t, [box((7.8, y, 0), (8.2, y + 0.4, 6.5), 'w') for y in (4, 8.5, 13)], ao=False)


def fence_inventory():
    t = {'particle': T('fence_concrete'), 'post': T('fence_concrete'), 'w': T('telegraph_wire')}
    e = [box((6.5, 0, 0), (9.5, 16, 3), 'post'), box((6.5, 0, 13), (9.5, 16, 16), 'post')]
    e += [box((7.8, y, 3), (8.2, y + 0.4, 13), 'w') for y in (4, 8.5, 13)]
    m = g.model(t, e)
    m['display'] = {'gui': {'rotation': [30, 135, 0], 'scale': [0.625, 0.625, 0.625]}}
    return m


LEVER_X = [8 + (1.5 - i) * 3.5 for i in range(4)]       # lever 1 is on the left, seen from the front
LEVER_COLOUR = ['red', 'red', 'blue', 'blue']


def lever_frame_base():
    t = {'particle': T('loco_dark'), 'iron': T('loco_dark'), 'bright': T('loco_iron')}
    e = [box((1, 0, 4), (15, 1, 12), 'iron'), box((1.5, 1, 5), (14.5, 4, 11), 'iron'),
         box((1.5, 4, 7.25), (14.5, 4.5, 8.75), 'bright')]
    return g.model(t, e)


def lever(i, pulled):
    """Normal: leaning back, away from the front. Pulled: leaning out towards the player."""
    c = LEVER_X[i]
    angle = -22.5 if pulled else 22.5
    t = {'particle': T('loco_dark'), 'rod': T('loco_red') if LEVER_COLOUR[i] == 'red' else MC('blue_concrete'),
         'bright': T('loco_iron')}
    rot = {'origin': [c, 4, 8], 'axis': 'x', 'angle': angle}
    return g.model(t, [box((c - 0.5, 4, 7.5), (c + 0.5, 14, 8.5), 'rod', rotation=rot),
                       box((c - 0.7, 13, 7.3), (c + 0.7, 15, 8.7), 'bright', rotation=rot)])


def lever_frame_blockstate():
    parts = []
    for facing, y in ROT.items():
        def part(model, **when):
            entry = {'model': T(model)}
            if y:
                entry['y'] = y
            return {'when': dict(facing=facing, **when), 'apply': entry}
        parts.append(part('lever_frame_base'))
        for i in range(4):
            parts.append(part(f'lever_frame_lever_{i + 1}_normal', **{f'lever_{i + 1}': 'false'}))
            parts.append(part(f'lever_frame_lever_{i + 1}_pulled', **{f'lever_{i + 1}': 'true'}))
    return {'multipart': parts}


def nameboard():
    """Hangs on the wall behind it (south) and overhangs a block each side."""
    t = {'particle': T('signal_box_board'), 'board': T('signal_box_board'), 'wood': MC('dark_oak_planks')}
    return g.model(t, [box((-16, 4, 15), (32, 11, 16), 'board', {'east': 'wood', 'west': 'wood', 'up': 'wood', 'down': 'wood', 'south': 'wood'},
                           uvs={'north': [0, 0, 16, 2.5]})])


def main():
    textures()
    mdir = os.path.join(ASSETS, 'models/block')
    bs = os.path.join(ASSETS, 'blockstates')
    W = lambda name, m: write_json(os.path.join(mdir, name + '.json'), m)
    W('telegraph_pole', pole())
    W('telegraph_pole_top', pole_top())
    W('telegraph_wires', wires())
    W('mile_post_base', mile_post_base())
    for d in range(10):
        W(f'mile_post_tens_{d}', digit_panels(d, 8.3, 3.7))
        W(f'mile_post_ones_{d}', digit_panels(d, 3.7, 8.3))
        W(f'mile_post_single_{d}', digit_panels(d, 6, 6))
    W('gradient_post_base', gradient_post_base())
    for s in range(9):
        W(f'gradient_post_left_{s}', gradient_arm('left', s))
        W(f'gradient_post_right_{s}', gradient_arm('right', s))
    W('lineside_fence_post', fence_post())
    W('lineside_fence_side', fence_side())
    W('lineside_fence_inventory', fence_inventory())
    W('lever_frame_base', lever_frame_base())
    for i in range(4):
        W(f'lever_frame_lever_{i + 1}_normal', lever(i, False))
        W(f'lever_frame_lever_{i + 1}_pulled', lever(i, True))
    W('signal_box_nameboard', nameboard())

    # item models: the block with a mile post showing 1, a gradient post showing L and 1 in 100 up
    W('mile_post_item', {'parent': 'minecraft:block/block', 'textures': mile_post_base()['textures'] | {'d': T('mile_post_digit_1')},
                         'elements': mile_post_base()['elements'] + digit_panels(1, 6, 6)['elements']})
    W('gradient_post_item', {'parent': 'minecraft:block/block',
                             'textures': {'particle': T('loco_dark'), 'iron': T('loco_dark'), 'f': T('gradient_l'), 'g': T('gradient_100')},
                             'elements': gradient_post_base()['elements'] + gradient_arm('left', 0)['elements']
                             + [dict(gradient_arm('right', 3)['elements'][0],
                                     faces={k: dict(v, texture='#g' if v['texture'] == '#f' else v['texture'])
                                            for k, v in gradient_arm('right', 3)['elements'][0]['faces'].items()})]})
    W('lever_frame_item', {'parent': 'minecraft:block/block', 'textures': {
        'particle': T('loco_dark'), 'iron': T('loco_dark'), 'bright': T('loco_iron'), 'red': T('loco_red'), 'blue': MC('blue_concrete')},
        'elements': lever_frame_base()['elements'] + [
            dict(el, faces={k: dict(v, texture='#bright' if v['texture'] == '#bright' else '#' + LEVER_COLOUR[i]) for k, v in el['faces'].items()})
            for i in range(4) for el in lever(i, i % 2 == 1)['elements']]})

    write_json(os.path.join(bs, 'telegraph_pole.json'), {'variants': {'': {'model': T('telegraph_pole')}}})
    write_json(os.path.join(bs, 'telegraph_pole_top.json'), {'variants': {
        'axis=x': {'model': T('telegraph_pole_top')}, 'axis=z': {'model': T('telegraph_pole_top'), 'y': 90}}})
    write_json(os.path.join(bs, 'telegraph_wires.json'), {'variants': {'': {'model': T('telegraph_wires')}}})
    write_json(os.path.join(bs, 'mile_post.json'), mile_post_blockstate())
    write_json(os.path.join(bs, 'gradient_post.json'), gradient_post_blockstate())
    write_json(os.path.join(bs, 'lever_frame.json'), lever_frame_blockstate())
    write_json(os.path.join(bs, 'signal_box_nameboard.json'), facing_variants(lambda c: T('signal_box_nameboard')))
    fence = [{'apply': {'model': T('lineside_fence_post')}}]
    for side, y in ROT.items():
        entry = {'model': T('lineside_fence_side')}
        if y:
            entry['y'] = y
        fence.append({'when': {side: 'true'}, 'apply': entry})
    write_json(os.path.join(bs, 'lineside_fence.json'), {'multipart': fence})
    # the railway signal can now be held clear by a lever frame as well as by redstone
    write_json(os.path.join(bs, 'railway_signal.json'), facing_variants(
        lambda c: T('railway_signal_clear') if c['powered'] == 'true' else T('railway_signal_stop'),
        {'powered': ['false', 'true'], 'lever': ['false', 'true']}))

    items = {'telegraph_pole': 'telegraph_pole', 'telegraph_pole_top': 'telegraph_pole_top', 'mile_post': 'mile_post_item',
             'gradient_post': 'gradient_post_item', 'lineside_fence': 'lineside_fence_inventory', 'lever_frame': 'lever_frame_item'}
    for name, model in items.items():
        write_json(os.path.join(ASSETS, 'items', name + '.json'), {'model': {'type': 'minecraft:model', 'model': T(model)}})
    write_json(os.path.join(ASSETS, 'items', 'signal_box_nameboard.json'),
               {'model': {'type': 'minecraft:model', 'model': f'{NS}:item/signal_box_nameboard'}})
    write_json(os.path.join(ASSETS, 'models/item', 'signal_box_nameboard.json'),
               {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'{NS}:item/signal_box_nameboard'}})

    names = ('telegraph_pole', 'telegraph_pole_top', 'mile_post', 'gradient_post', 'lineside_fence', 'lever_frame', 'signal_box_nameboard')
    for name in names:
        write_json(os.path.join(DATA, NS, 'loot_table/blocks', name + '.json'), {
            'type': 'minecraft:block',
            'pools': [{'condition': {'type': 'minecraft:survives_explosion'},
                       'entries': [{'type': 'minecraft:item', 'name': f'{NS}:{name}'}], 'rolls': 1}]})
    merge_json(os.path.join(DATA, 'minecraft/tags/block/mineable/pickaxe.json'),
               {'values': [f'{NS}:{n}' for n in ('mile_post', 'gradient_post', 'lineside_fence', 'lever_frame')]})
    merge_json(os.path.join(DATA, 'minecraft/tags/block/mineable/axe.json'),
               {'values': [f'{NS}:{n}' for n in ('telegraph_pole', 'telegraph_pole_top', 'signal_box_nameboard')]})
    fences = os.path.join(DATA, 'minecraft/tags/block/fences.json')
    if not os.path.exists(fences):
        write_json(fences, {'replace': False, 'values': []})
    merge_json(fences, {'values': [f'{NS}:lineside_fence']})

    rdir = os.path.join(DATA, NS, 'recipe')
    def shaped(name, pattern, key, count=1, category='building'):
        result = {'id': f'{NS}:{name}'}
        if count > 1:
            result['count'] = count
        write_json(os.path.join(rdir, name + '.json'), {
            'type': 'minecraft:crafting_shaped', 'category': category, 'key': key, 'pattern': pattern, 'result': result})
    shaped('telegraph_pole', ['L', 'L', 'L'], {'L': '#minecraft:logs'}, count=3)
    shaped('telegraph_pole_top', ['NSN', 'NPN'], {'N': 'minecraft:iron_nugget', 'S': 'minecraft:stick', 'P': f'{NS}:telegraph_pole'}, count=1)
    shaped('mile_post', ['W', 'I', 'S'], {'W': 'minecraft:white_dye', 'I': 'minecraft:iron_ingot', 'S': 'minecraft:stick'})
    shaped('gradient_post', ['IWI', ' S '], {'I': 'minecraft:iron_ingot', 'W': 'minecraft:white_dye', 'S': 'minecraft:stick'})
    shaped('lineside_fence', ['SWS', 'SWS'], {'S': 'minecraft:smooth_stone', 'W': 'minecraft:string'}, count=6)
    shaped('lever_frame', ['LLL', 'IRI'], {'L': 'minecraft:lever', 'I': 'minecraft:iron_ingot', 'R': 'minecraft:redstone'}, category='redstone')
    shaped('signal_box_nameboard', ['PPP', ' D '], {'P': '#minecraft:planks', 'D': 'minecraft:red_dye'})

    merge_json(os.path.join(ASSETS, 'lang/en_us.json'), {
        'block.zacs_ironhorse.telegraph_pole': 'Telegraph Pole',
        'block.zacs_ironhorse.telegraph_pole_top': 'Telegraph Pole Top',
        'block.zacs_ironhorse.telegraph_wires': 'Telegraph Wires',
        'block.zacs_ironhorse.mile_post': 'Mile Post',
        'block.zacs_ironhorse.gradient_post': 'Gradient Post',
        'block.zacs_ironhorse.lineside_fence': 'Lineside Fence',
        'block.zacs_ironhorse.lever_frame': 'Lever Frame',
        'block.zacs_ironhorse.signal_box_nameboard': 'Signal Box Nameboard',
        'message.zacs_ironhorse.lever_picked': 'Lever %s picked. Now click the railway signal or points lever it should work.',
        'message.zacs_ironhorse.lever_linked_signal': 'Lever %s now works this signal.',
        'message.zacs_ironhorse.lever_linked_points': 'Lever %s now works these points.',
        'message.zacs_ironhorse.lever_unlinked': 'Lever %s is no longer linked.',
        'message.zacs_ironhorse.lever_pick_first': 'First click a lever on a lever frame with the Train Coupler.',
        'message.zacs_ironhorse.lever_too_far': 'Too far: a lever frame works signals and points up to 64 blocks away.',
        'message.zacs_ironhorse.lever_frame_gone': 'That lever frame is not there any more.',
        'message.zacs_ironhorse.lever_not_linked': 'Lever %s is not linked yet. Click it with the Train Coupler, then click a signal or points lever.',
        'message.zacs_ironhorse.lever_target_gone': 'The signal or points lever for lever %s is missing.',
    })
    print('lineside written')


if __name__ == '__main__':
    main()
