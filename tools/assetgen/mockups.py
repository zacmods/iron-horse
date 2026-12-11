"""Mockups (not part of the mod): models for proposed Station Dressing and Lineside pieces, shown
in game with item_display entities. Writes models, textures and item model definitions only."""
import os

import textures as tx
import generate as g
from generate import NS, ASSETS, box, write_json, save_png

T = lambda name: f'{NS}:block/{name}'
MC = lambda name: f'minecraft:block/{name}'

FONT = {
    'A': ['.XXX.', 'X...X', 'X...X', 'XXXXX', 'X...X', 'X...X', 'X...X'],
    'B': ['XXXX.', 'X...X', 'X...X', 'XXXX.', 'X...X', 'X...X', 'XXXX.'],
    'C': ['.XXX.', 'X...X', 'X....', 'X....', 'X....', 'X...X', '.XXX.'],
    'D': ['XXXX.', 'X...X', 'X...X', 'X...X', 'X...X', 'X...X', 'XXXX.'],
    'E': ['XXXXX', 'X....', 'X....', 'XXXX.', 'X....', 'X....', 'XXXXX'],
    'G': ['.XXX.', 'X...X', 'X....', 'X.XXX', 'X...X', 'X...X', '.XXX.'],
    'I': ['.XXX.', '..X..', '..X..', '..X..', '..X..', '..X..', '.XXX.'],
    'K': ['X...X', 'X..X.', 'X.X..', 'XX...', 'X.X..', 'X..X.', 'X...X'],
    'L': ['X....', 'X....', 'X....', 'X....', 'X....', 'X....', 'XXXXX'],
    'N': ['X...X', 'XX..X', 'X.X.X', 'X..XX', 'X...X', 'X...X', 'X...X'],
    'O': ['.XXX.', 'X...X', 'X...X', 'X...X', 'X...X', 'X...X', '.XXX.'],
    'R': ['XXXX.', 'X...X', 'X...X', 'XXXX.', 'X.X..', 'X..X.', 'X...X'],
    'S': ['.XXXX', 'X....', 'X....', '.XXX.', '....X', '....X', 'XXXX.'],
    'T': ['XXXXX', '..X..', '..X..', '..X..', '..X..', '..X..', '..X..'],
    '0': ['.XXX.', 'X...X', 'X..XX', 'X.X.X', 'XX..X', 'X...X', '.XXX.'],
    '1': ['..X..', '.XX..', '..X..', '..X..', '..X..', '..X..', '.XXX.'],
    '2': ['.XXX.', 'X...X', '....X', '...X.', '..X..', '.X...', 'XXXXX'],
    ' ': ['.....'] * 7,
}


def lettered(text, size, band_h, fg, bg, border=None, top=None):
    """A texture whose top band (size x band_h pixels) carries centred text."""
    img = tx.new(bg, size)
    px = img.load()
    if border:
        tx.rect(img, 0, 0, size - 1, 0, border); tx.rect(img, 0, band_h - 1, size - 1, band_h - 1, border)
        tx.rect(img, 0, 0, 0, band_h - 1, border); tx.rect(img, size - 1, 0, size - 1, band_h - 1, border)
    total = len(text) * 6 - 1
    x0 = (size - total) // 2
    y0 = (band_h - 7) // 2 if top is None else top
    for k, ch in enumerate(text):
        for y, row in enumerate(FONT[ch]):
            for x, bit in enumerate(row):
                if bit == 'X':
                    px[x0 + k * 6 + x, y0 + y] = tx.hexc(fg)
    return img


def textures():
    imgs = {
        'mock_name_board': lettered('IRONBRIDGE', 64, 16, '#f4f4f0', '#1d3a6e', border='#f4f4f0'),
        'mock_box_board': lettered('IRONBRIDGE', 64, 10, '#f4f4f0', '#7a1f1f', top=1),
        'mock_ticket_sign': lettered('TICKETS', 64, 10, '#1b1c1f', '#e8d9a8', border='#1b1c1f', top=1),
        'mock_milepost': lettered('12', 16, 16, '#1b1c1f', '#f4f4f0', border='#1b1c1f', top=4),
        'mock_grad_100': lettered('100', 32, 9, '#1b1c1f', '#f4f4f0', top=1),
        'mock_grad_l': lettered('L', 16, 9, '#1b1c1f', '#f4f4f0', top=1),
    }
    iron = tx.new('#2d4a3a'); tx.jitter(iron, 4, 71); tx.rect(iron, 0, 0, 15, 0, '#3d6150')
    imgs['mock_cast_iron'] = iron
    soffit = tx.new('#e8e0c8'); [tx.rect(soffit, 0, y, 15, y, '#d2c8aa') for y in range(0, 16, 4)]
    imgs['mock_soffit'] = soffit
    val = tx.new('#e8e0c8')
    px = val.load()
    for y in range(16):
        for x in range(16):
            # dagger board: square-topped boards ending in points
            board = x % 4
            depth = 10 + (1 - abs(board - 1.5)) * 4
            if y > depth:
                px[x, y] = (0, 0, 0, 0)
            elif board == 0:
                px[x, y] = tx.hexc('#cfc4a2')
    tx.rect(val, 0, 0, 15, 1, '#2d4a3a')
    imgs['mock_valance'] = val
    grille = tx.new('#1c2a33')
    for x in range(0, 16, 3):
        tx.rect(grille, x, 0, x, 15, '#8a8d92')
    tx.rect(grille, 0, 11, 15, 15, '#3a2a1a')
    imgs['mock_grille'] = grille
    trunk = tx.new('#6b3f22'); tx.jitter(trunk, 5, 72)
    for x in (3, 12):
        tx.rect(trunk, x, 0, x, 15, '#2b1a0e')
    tx.rect(trunk, 0, 0, 15, 1, '#b08d3a'); tx.rect(trunk, 0, 14, 15, 15, '#b08d3a')
    imgs['mock_trunk'] = trunk
    case = tx.new('#c4a47a'); tx.jitter(case, 4, 73); tx.rect(case, 0, 7, 15, 8, '#8a6d48'); tx.rect(case, 6, 0, 9, 1, '#4a3a2a')
    imgs['mock_suitcase'] = case
    churn = tx.new('#b9bec4'); tx.jitter(churn, 5, 74); tx.rect(churn, 0, 4, 15, 5, '#8c9197'); tx.rect(churn, 0, 12, 15, 13, '#8c9197')
    imgs['mock_churn'] = churn
    imgs['mock_insulator'] = tx.new('#dfe8e4')
    wire = tx.new('#1b1c1f')
    imgs['mock_wire'] = wire
    for name, img in imgs.items():
        save_png(img, 'block/' + name)


def name_sign():
    t = {'particle': T('mock_cast_iron'), 'post': T('mock_cast_iron'), 'board': T('mock_name_board')}
    e = [box((-11, 0, 8.75), (-9, 24, 10.75), 'post'), box((25, 0, 8.75), (27, 24, 10.75), 'post'),
         box((-16, 12, 7.25), (32, 24, 8.75), 'board', uvs={'north': [0, 0, 16, 4], 'south': [0, 0, 16, 4]}),
         box((-16, 24, 7), (32, 24.6, 10.75), 'post')]
    return g.model(t, e)


def canopy():
    """One bay of platform canopy: roof over three blocks' depth with a dagger-board valance."""
    t = {'particle': T('mock_soffit'), 'roof': T('loco_roof'), 'soffit': T('mock_soffit'),
         'valance': T('mock_valance'), 'iron': T('mock_cast_iron')}
    e = [box((0, 10, -14), (16, 12, 30), 'roof', {'down': 'soffit'}),
         box((0, 3, -14), (16, 10, -13.5), 'valance', uvs={'north': [0, 0, 16, 16], 'south': [0, 0, 16, 16]}, skip=('up', 'down', 'east', 'west')),
         box((0, 3, 29.5), (16, 10, 30), 'valance', uvs={'north': [0, 0, 16, 16], 'south': [0, 0, 16, 16]}, skip=('up', 'down', 'east', 'west')),
         box((7, 8, -13), (9, 10, 29), 'iron')]
    return g.model(t, e)


def canopy_column():
    t = {'particle': T('mock_cast_iron'), 'iron': T('mock_cast_iron')}
    e = [box((5, 0, 5), (11, 2, 11), 'iron'), box((6.5, 2, 6.5), (9.5, 29, 9.5), 'iron'),
         box((5, 29, 5), (11, 31, 11), 'iron'), box((7, 31, -6), (9, 32, 22), 'iron')]
    # spandrel brackets under the roof beam
    e.append(box((7.25, 24, 1), (8.75, 25, 15), 'iron'))
    return g.model(t, e)


def ticket_window():
    """Hangs on the north face of a wall block (the display sits inside the wall)."""
    t = {'particle': T('mock_cast_iron'), 'frame': T('mock_cast_iron'), 'glass': T('mock_grille'),
         'ledge': MC('spruce_planks'), 'sign': T('mock_ticket_sign')}
    e = [box((1, 2, -1), (15, 3, 0), 'frame'), box((1, 14, -1), (15, 15, 0), 'frame'),
         box((1, 3, -1), (2, 14, 0), 'frame'), box((14, 3, -1), (15, 14, 0), 'frame'),
         box((2, 3, -0.4), (14, 14, 0), 'glass', skip=('up', 'down', 'east', 'west', 'south')),
         box((0, 4, -3.5), (16, 5, 0), 'ledge'),
         box((-2, 15.5, -1), (18, 19, 0), 'sign', uvs={'north': [0, 0, 16, 2.5]}, skip=('south',))]
    # mirror onto the other face too, so it shows whichever way the display turns the model
    e += [mirror_z(el) for el in e]
    return g.model(t, e)


def mirror_z(el):
    import copy
    m = copy.deepcopy(el)
    m['from'][2], m['to'][2] = 16 - el['to'][2], 16 - el['from'][2]
    faces = m.get('faces', {})
    if 'north' in faces or 'south' in faces:
        n, so = faces.pop('north', None), faces.pop('south', None)
        if n is not None: faces['south'] = n
        if so is not None: faces['north'] = so
    return m


def luggage_trolley():
    t = {'particle': MC('spruce_planks'), 'bed': MC('spruce_planks'), 'iron': T('loco_dark'),
         'trunk': T('mock_trunk'), 'case': T('mock_suitcase')}
    e = [box((1, 3, 2), (15, 4, 14), 'bed'), box((15, 4, 2.5), (16, 14, 3.5), 'iron'),
         box((15, 4, 12.5), (16, 14, 13.5), 'iron'), box((15, 13, 3.5), (16, 14, 12.5), 'iron')]
    for x0 in (2, 11):
        for z0 in (1.5, 13.5):
            e.append(box((x0, 0, z0), (x0 + 3, 3, z0 + 1), 'iron'))
    e += [box((2, 4, 3), (9, 10, 13), 'trunk'), box((9.5, 4, 4), (14.5, 7.5, 12), 'case'),
          box((3, 10, 4.5), (8, 13, 11), 'case'), box((10, 7.5, 5), (14, 10, 10), 'trunk')]
    return g.model(t, e)


def milk_churns():
    t = {'particle': T('mock_churn'), 'churn': T('mock_churn'), 'lid': T('loco_iron')}
    e = []
    for cx, cz, h in ((4.5, 4.5, 0), (11, 5, 0), (7.5, 11.5, 0)):
        e += [box((cx - 2.5, 0, cz - 2.5), (cx + 2.5, 8, cz + 2.5), 'churn'),
              box((cx - 2, 8, cz - 2), (cx + 2, 9, cz + 2), 'churn'),
              box((cx - 1.5, 9, cz - 1.5), (cx + 1.5, 11, cz + 1.5), 'churn'),
              box((cx - 2, 11, cz - 2), (cx + 2, 12, cz + 2), 'lid')]
    return g.model(t, e)


def pole(top):
    t = {'particle': MC('dark_oak_log'), 'pole': MC('dark_oak_log'), 'arm': MC('dark_oak_planks'),
         'ins': T('mock_insulator'), 'iron': T('loco_dark')}
    if not top:
        return g.model(t, [box((6.5, 0, 6.5), (9.5, 32, 9.5), 'pole')])
    e = [box((6.5, 0, 6.5), (9.5, 12, 9.5), 'pole'), box((7, 8, -2), (9, 10, 18), 'arm'),
         box((7.5, 5, 4), (8.5, 8, 5), 'iron'), box((7.5, 5, 11), (8.5, 8, 12), 'iron')]
    for z in (0, 4, 12, 16):
        e.append(box((7.3, 10, z - 0.7), (8.7, 12, z + 0.7), 'ins'))
    return g.model(t, e)


def wire():
    t = {'particle': T('mock_wire'), 'w': T('mock_wire')}
    return g.model(t, [box((0, 7.85, 7.85), (16, 8.15, 8.15), 'w')])


def milepost():
    t = {'particle': T('loco_dark'), 'iron': T('loco_dark'), 'plate': T('mock_milepost')}
    e = [box((7, 0, 7), (9, 9, 9), 'iron'),
         box((3, 7, 7.5), (13, 15, 8.5), 'iron', {'north': 'plate', 'south': 'plate'}, full_uv=('north', 'south'))]
    return g.model(t, e)


def gradient_post():
    t = {'particle': T('loco_dark'), 'iron': T('loco_dark'), 'l': T('mock_grad_l'), 'n': T('mock_grad_100')}
    e = [box((7.25, 0, 7.25), (8.75, 16, 8.75), 'iron'),
         box((8.75, 12.5, 7.5), (15, 14.5, 8.5), 'iron', {'north': 'l', 'south': 'l'}, uvs={'north': [0, 0, 16, 9], 'south': [0, 0, 16, 9]}),
         box((1, 12.5, 7.5), (7.25, 14.5, 8.5), 'iron', {'north': 'n', 'south': 'n'}, uvs={'north': [0, 0, 16, 4.5], 'south': [0, 0, 16, 4.5]},
             rotation={'origin': [7.25, 14.5, 8], 'axis': 'z', 'angle': 22.5})]
    return g.model(t, e)


def fence():
    """Concrete post and three wire strands, running along X."""
    t = {'particle': MC('smooth_stone'), 'post': MC('smooth_stone'), 'w': T('mock_wire')}
    e = [box((0, 0, 7), (2, 14, 9), 'post')]
    for y in (4, 8, 12):
        e.append(box((0, y, 7.8), (16, y + 0.4, 8.2), 'w'))
    return g.model(t, e)


def lever_frame():
    t = {'particle': T('loco_dark'), 'iron': T('loco_dark'), 'red': T('loco_red'), 'blue': MC('blue_concrete'),
         'black': MC('black_concrete'), 'bright': T('loco_iron')}
    e = [box((1, 0, 5), (15, 4, 11), 'iron')]
    for k, colour in enumerate(('red', 'red', 'blue', 'black')):
        x = 2.5 + k * 3.2
        e.append(box((x, 4, 7.5), (x + 1, 14, 8.5), colour,
                     rotation={'origin': [x + 0.5, 4, 8], 'axis': 'x', 'angle': -22.5 if k % 2 else 22.5}))
        e.append(box((x - 0.2, 13, 7.3), (x + 1.2, 15, 8.7), 'bright',
                     rotation={'origin': [x + 0.5, 4, 8], 'axis': 'x', 'angle': -22.5 if k % 2 else 22.5}))
    return g.model(t, e)


def box_nameboard():
    t = {'particle': T('mock_box_board'), 'board': T('mock_box_board')}
    return g.model(t, [box((-16, 4, 7.5), (32, 11, 8.5), 'board', uvs={'north': [0, 0, 16, 2.5], 'south': [0, 0, 16, 2.5]})])


def main():
    textures()
    mdir = os.path.join(ASSETS, 'models/block')
    models = {'name_sign': name_sign(), 'canopy': canopy(), 'canopy_column': canopy_column(),
              'ticket_window': ticket_window(), 'luggage_trolley': luggage_trolley(), 'milk_churns': milk_churns(),
              'pole_base': pole(False), 'pole_top': pole(True), 'wire': wire(), 'milepost': milepost(),
              'gradient_post': gradient_post(), 'fence': fence(), 'lever_frame': lever_frame(),
              'box_nameboard': box_nameboard()}
    for name, m in models.items():
        write_json(os.path.join(mdir, 'mockup_' + name + '.json'), m)
        write_json(os.path.join(ASSETS, 'items', 'mockup_' + name + '.json'),
                   {'model': {'type': 'minecraft:model', 'model': T('mockup_' + name)}})
    print('mockups:', ', '.join(models))


if __name__ == '__main__':
    main()
