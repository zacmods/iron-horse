"""Station dressing: station name sign, platform canopy and column, ticket office window, luggage
trolley and milk churns. Run after lineside.py (and before guide.py)."""
import os

from PIL import Image

import generate as g
import textures as tx
from generate import NS, ASSETS, DATA, box, write_json, save_png, facing_variants
from expansion import merge_json
from lineside import FONT, lettered

T = lambda name: f'{NS}:block/{name}'
MC = lambda name: f'minecraft:block/{name}'
ROT = {'north': 0, 'east': 90, 'south': 180, 'west': 270}
FONT.setdefault('C', ['.XXX.', 'X...X', 'X....', 'X....', 'X....', 'X...X', '.XXX.'])
FONT.setdefault('E', ['XXXXX', 'X....', 'X....', 'XXXX.', 'X....', 'X....', 'XXXXX'])
FONT.setdefault('K', ['X...X', 'X..X.', 'X.X..', 'XX...', 'X.X..', 'X..X.', 'X...X'])
FONT.setdefault('T', ['XXXXX', '..X..', '..X..', '..X..', '..X..', '..X..', '..X..'])

ENAMEL, WHITE, IRON, GREEN, CREAM = '#1f3f8a', '#f2f2ec', '#26292d', '#2f4f36', '#efe6c8'


def textures():
    imgs = {}
    # Enamel board: the 44 x 10 band at the top of a 64 x 64 texture, white line inside the edge.
    board = Image.new('RGBA', (64, 64), tx.hexc(ENAMEL))
    tx.rect(board, 1, 1, 42, 1, WHITE); tx.rect(board, 1, 8, 42, 8, WHITE)
    tx.rect(board, 1, 1, 1, 8, WHITE); tx.rect(board, 42, 1, 42, 8, WHITE)
    imgs['name_board'] = board
    column = tx.new(GREEN); tx.jitter(column, 5, 11)
    tx.rect(column, 0, 0, 15, 0, '#24402b'); tx.rect(column, 0, 15, 15, 15, '#24402b')
    imgs['column_green'] = column
    soffit = tx.new(CREAM)
    for y in range(0, 16, 4):
        tx.rect(soffit, 0, y, 15, y, '#d6caa6')
    imgs['canopy_soffit'] = soffit
    valance = tx.new(CREAM)
    for x in range(0, 16, 2):
        tx.rect(valance, x, 0, x, 15, '#ddd2b0')
    imgs['canopy_valance'] = valance
    imgs['ticket_sign'] = lettered('TICKETS', 64, 12, CREAM, '#4a2c1a', top=3)
    glass = tx.new('#1d2a33')
    for k in range(5):
        tx.rect(glass, 3 + k, 2 + k, 4 + k, 2 + k, '#3d5566')
    imgs['ticket_glass'] = glass
    frame = tx.new('#5b3820'); tx.jitter(frame, 6, 23)
    imgs['ticket_frame'] = frame
    for name, base, strap in (('trunk_brown', '#6b3d22', '#3b2010'), ('trunk_green', '#33513a', '#1e3224'), ('suitcase_tan', '#b08a57', '#7a5a33')):
        img = tx.new(base); tx.jitter(img, 6, len(name))
        tx.rect(img, 0, 0, 15, 0, strap); tx.rect(img, 0, 15, 15, 15, strap)
        tx.rect(img, 4, 0, 4, 15, strap); tx.rect(img, 11, 0, 11, 15, strap)
        imgs[name] = img
    steel = tx.new('#c7cbcf'); tx.jitter(steel, 5, 31)
    tx.rect(steel, 0, 3, 15, 3, '#9ea3a8'); tx.rect(steel, 0, 11, 15, 11, '#9ea3a8')
    imgs['churn_steel'] = steel
    for name, img in imgs.items():
        save_png(img, 'block/' + name)

    icon = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    tx.rect(icon, 1, 9, 2, 15, IRON); tx.rect(icon, 13, 9, 14, 15, IRON)
    tx.rect(icon, 0, 3, 15, 9, ENAMEL); tx.rect(icon, 0, 2, 15, 2, IRON)
    for x in range(3, 13, 2):
        tx.rect(icon, x, 5, x, 7, WHITE)
    save_png(icon, 'item/station_name_sign')


# ------------------------------------------------------------------ models (north-facing)

def name_sign_lower():
    """The two end posts, a block either side; the board is in the top half."""
    t = {'particle': T('loco_dark'), 'iron': T('loco_dark')}
    return g.model(t, [box((-16, 0, 7), (-14, 16, 9), 'iron'), box((30, 0, 7), (32, 16, 9), 'iron')])


def name_sign_upper():
    """Board 3 blocks wide on the end posts; the name is put on both faces by text displays."""
    t = {'particle': T('name_board'), 'board': T('name_board'), 'iron': T('loco_dark')}
    uv = {'north': [0, 0, 11, 2.5], 'south': [0, 0, 11, 2.5]}
    return g.model(t, [
        box((-14, 1, 7.25), (30, 11, 8.75), 'iron', {'north': 'board', 'south': 'board'}, uvs=uv),
        box((-16, 0, 7), (-14, 13, 9), 'iron'), box((30, 0, 7), (32, 13, 9), 'iron'),
        box((-14, 11, 7.5), (30, 11.5, 8.5), 'iron'), box((-14, 0.5, 7.5), (30, 1, 8.5), 'iron'),
    ])


def canopy_roof():
    t = {'particle': MC('deepslate_tiles'), 'top': MC('deepslate_tiles'), 'under': T('canopy_soffit'), 'edge': T('loco_dark')}
    return g.model(t, [box((0, 0, 0), (16, 3, 16), 'edge', {'up': 'top', 'down': 'under'})])


def canopy_valance():
    """Valance along the north edge: a board with a row of dagger points below it."""
    t = {'particle': T('canopy_valance'), 'v': T('canopy_valance')}
    e = [box((0, -3.5, 0), (16, 0, 0.5), 'v')]
    for k in range(8):
        e.append(box((2 * k + 0.5, -5, 0), (2 * k + 1.5, -3.5, 0.5), 'v'))
    return g.model(t, e, ao=False)


def column():
    t = {'particle': T('column_green'), 'c': T('column_green')}
    return g.model(t, [box((6.5, 0, 6.5), (9.5, 16, 9.5), 'c'), box((5.5, 0, 5.5), (10.5, 2, 10.5), 'c'),
                       box((5.5, 13, 5.5), (10.5, 16, 10.5), 'c'), box((6, 12, 6), (10, 13, 10), 'c')])


def ticket_window():
    """Hangs on the wall behind it (south)."""
    t = {'particle': T('ticket_frame'), 'f': T('ticket_frame'), 'glass': T('ticket_glass'), 'sign': T('ticket_sign'),
         'bar': T('loco_dark'), 'ledge': MC('dark_oak_planks')}
    e = [box((1, 1, 14), (3, 12, 16), 'f'), box((13, 1, 14), (15, 12, 16), 'f'),
         box((1, 12, 13.5), (15, 15.5, 16), 'f', {'north': 'sign'}, uvs={'north': [2, 0, 14, 3]}),
         box((3, 3, 15.5), (13, 12, 16), 'glass'),
         box((2, 2, 11), (14, 3, 16), 'ledge')]
    for x in (4.5, 6.5, 8.5, 10.5):
        e.append(box((x, 3, 14.5), (x + 0.6, 12, 15), 'bar'))
    e.append(box((3, 7, 14.5), (13, 7.6, 15), 'bar'))
    return g.model(t, e)


def trolley():
    t = {'particle': MC('spruce_planks'), 'deck': MC('spruce_planks'), 'iron': T('loco_dark'),
         'brown': T('trunk_brown'), 'green': T('trunk_green'), 'tan': T('suitcase_tan')}
    e = [box((1, 3, 3), (14, 4, 13), 'deck')]
    for x in (2, 11.5):
        for z in (3, 12):
            e.append(box((x, 0, z), (x + 2.5, 3, z + 1), 'iron'))
    e += [box((14, 4, 4), (15, 11, 5), 'iron'), box((14, 4, 11), (15, 11, 12), 'iron'), box((14, 10, 4), (15, 11, 12), 'iron'),
          box((2, 4, 4), (9, 8, 12), 'brown'), box((9, 4, 5), (13.5, 7, 11), 'tan'), box((3, 8, 5), (8, 11, 11), 'green')]
    return g.model(t, e)


CHURN_SPOTS = {1: [(8, 8)], 2: [(5, 8), (11, 8)], 3: [(5, 5), (11, 5), (8, 11)], 4: [(5, 5), (11, 5), (5, 11), (11, 11)]}


def churns(n):
    t = {'particle': T('churn_steel'), 's': T('churn_steel'), 'iron': T('loco_dark')}
    e = []
    for cx, cz in CHURN_SPOTS[n]:
        e += [box((cx - 2.5, 0, cz - 2.5), (cx + 2.5, 8, cz + 2.5), 's'),
              box((cx - 2, 8, cz - 2), (cx + 2, 9.5, cz + 2), 's'),
              box((cx - 1.5, 9.5, cz - 1.5), (cx + 1.5, 11, cz + 1.5), 's'),
              box((cx - 2, 11, cz - 2), (cx + 2, 12, cz + 2), 'iron')]
    return g.model(t, e)


def main():
    textures()
    mdir = os.path.join(ASSETS, 'models/block')
    bs = os.path.join(ASSETS, 'blockstates')
    W = lambda name, m: write_json(os.path.join(mdir, name + '.json'), m)
    W('station_name_sign_lower', name_sign_lower())
    W('station_name_sign_upper', name_sign_upper())
    W('platform_canopy_roof', canopy_roof())
    W('platform_canopy_valance', canopy_valance())
    W('canopy_column', column())
    W('ticket_office_window', ticket_window())
    W('luggage_trolley', trolley())
    for n in range(1, 5):
        W(f'milk_churns_{n}', churns(n))
    W('platform_canopy_item', {'parent': 'minecraft:block/block', 'textures': canopy_roof()['textures'] | canopy_valance()['textures'],
                               'elements': canopy_roof()['elements'] + canopy_valance()['elements']})

    write_json(os.path.join(bs, 'station_name_sign.json'), facing_variants(lambda c: T('station_name_sign_' + c['half']), {'half': ['lower', 'upper']}))
    write_json(os.path.join(bs, 'ticket_office_window.json'), facing_variants(lambda c: T('ticket_office_window')))
    write_json(os.path.join(bs, 'luggage_trolley.json'), facing_variants(lambda c: T('luggage_trolley')))
    write_json(os.path.join(bs, 'canopy_column.json'), {'variants': {'': {'model': T('canopy_column')}}})
    write_json(os.path.join(bs, 'milk_churns.json'), {'variants': {f'churns={n}': {'model': T(f'milk_churns_{n}')} for n in range(1, 5)}})
    canopy = [{'apply': {'model': T('platform_canopy_roof')}}]
    for side, y in ROT.items():
        entry = {'model': T('platform_canopy_valance')}
        if y:
            entry['y'] = y
        canopy.append({'when': {side: 'true'}, 'apply': entry})
    write_json(os.path.join(bs, 'platform_canopy.json'), {'multipart': canopy})

    items = {'platform_canopy': 'platform_canopy_item', 'canopy_column': 'canopy_column', 'ticket_office_window': 'ticket_office_window',
             'luggage_trolley': 'luggage_trolley', 'milk_churns': 'milk_churns_2'}
    for name, model in items.items():
        write_json(os.path.join(ASSETS, 'items', name + '.json'), {'model': {'type': 'minecraft:model', 'model': T(model)}})
    write_json(os.path.join(ASSETS, 'items', 'station_name_sign.json'),
               {'model': {'type': 'minecraft:model', 'model': f'{NS}:item/station_name_sign'}})
    write_json(os.path.join(ASSETS, 'models/item', 'station_name_sign.json'),
               {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'{NS}:item/station_name_sign'}})

    loot = os.path.join(DATA, NS, 'loot_table/blocks')
    write_json(os.path.join(loot, 'station_name_sign.json'), {
        'type': 'minecraft:block',
        'pools': [{'condition': {'type': 'minecraft:survives_explosion'},
                   'entries': [{'type': 'minecraft:item', 'name': f'{NS}:station_name_sign',
                                'condition': {'type': 'minecraft:match_block', 'blocks': f'{NS}:station_name_sign', 'state': {'half': 'lower'}}}],
                   'rolls': 1}]})
    for name in ('platform_canopy', 'canopy_column', 'ticket_office_window', 'luggage_trolley'):
        write_json(os.path.join(loot, name + '.json'), {
            'type': 'minecraft:block',
            'pools': [{'condition': {'type': 'minecraft:survives_explosion'},
                       'entries': [{'type': 'minecraft:item', 'name': f'{NS}:{name}'}], 'rolls': 1}]})
    write_json(os.path.join(loot, 'milk_churns.json'), {
        'type': 'minecraft:block',
        'pools': [{'entries': [{'type': 'minecraft:item', 'name': f'{NS}:milk_churns', 'functions': [
            {'function': 'minecraft:set_count', 'count': n, 'add': False,
             'conditions': [{'condition': 'minecraft:block_state_property', 'block': f'{NS}:milk_churns', 'properties': {'churns': str(n)}}]}
            for n in (2, 3, 4)] + [{'function': 'minecraft:explosion_decay'}]}], 'rolls': 1}]})
    merge_json(os.path.join(DATA, 'minecraft/tags/block/mineable/pickaxe.json'),
               {'values': [f'{NS}:{n}' for n in ('station_name_sign', 'canopy_column', 'milk_churns')]})
    merge_json(os.path.join(DATA, 'minecraft/tags/block/mineable/axe.json'),
               {'values': [f'{NS}:{n}' for n in ('platform_canopy', 'ticket_office_window', 'luggage_trolley')]})

    rdir = os.path.join(DATA, NS, 'recipe')
    def shaped(name, pattern, key, count=1):
        result = {'id': f'{NS}:{name}'}
        if count > 1:
            result['count'] = count
        write_json(os.path.join(rdir, name + '.json'), {
            'type': 'minecraft:crafting_shaped', 'category': 'building', 'key': key, 'pattern': pattern, 'result': result})
    shaped('station_name_sign', ['ISI', ' B '], {'I': 'minecraft:iron_ingot', 'S': '#minecraft:signs', 'B': 'minecraft:blue_dye'})
    shaped('platform_canopy', ['SSS', 'I I'], {'S': '#minecraft:wooden_slabs', 'I': 'minecraft:iron_ingot'}, count=4)
    shaped('canopy_column', ['I', 'G', 'I'], {'I': 'minecraft:iron_ingot', 'G': 'minecraft:green_dye'}, count=2)
    shaped('ticket_office_window', ['S', 'B', 'G'], {'S': '#minecraft:signs', 'B': 'minecraft:iron_bars', 'G': 'minecraft:glass_pane'})
    shaped('luggage_trolley', ['PCP', 'N N'], {'P': '#minecraft:planks', 'C': 'minecraft:chest', 'N': 'minecraft:iron_nugget'})
    shaped('milk_churns', ['I', 'B', 'I'], {'I': 'minecraft:iron_ingot', 'B': 'minecraft:bucket'}, count=2)

    merge_json(os.path.join(ASSETS, 'lang/en_us.json'), {
        'block.zacs_ironhorse.station_name_sign': 'Station Name Sign',
        'block.zacs_ironhorse.platform_canopy': 'Platform Canopy',
        'block.zacs_ironhorse.canopy_column': 'Canopy Column',
        'block.zacs_ironhorse.ticket_office_window': 'Ticket Office Window',
        'block.zacs_ironhorse.luggage_trolley': 'Luggage Trolley',
        'block.zacs_ironhorse.milk_churns': 'Milk Churns',
        'container.zacs_ironhorse.luggage_trolley': 'Luggage Trolley',
        'item.zacs_ironhorse.ticket_to': 'Ticket to %s',
        'item.zacs_ironhorse.platform_ticket': 'Platform Ticket',
        'gamerule.zacs_ironhorse.trains_keep_chunks_loaded': 'Trains keep chunks loaded',
        'gamerule.zacs_ironhorse.trains_keep_chunks_loaded.description': 'Engines running automatically keep the chunks round them loaded, so trains carry on with nobody near.',
    })
    print('station dressing written')


if __name__ == '__main__':
    main()
