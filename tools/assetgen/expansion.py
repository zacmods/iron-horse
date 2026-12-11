"""Expansion pack: rolling stock, station pieces and lineside gadgets. Run after generate.py."""
import json
import os

import generate as g
import textures as tx
from generate import NS, ASSETS, DATA, box, write_json, save_png, facing_variants, child

T = lambda name: f'{NS}:block/{name}'


def merge_json(path, update):
    with open(path) as f:
        data = json.load(f)
    if isinstance(data, dict) and 'values' in data:
        data['values'] = sorted(set(data['values']) | set(update['values']))
    else:
        data.update(update)
    write_json(path, data)


# ------------------------------------------------------------------ shared wagon running gear
# Same layout as the locomotive: +Z is one end, X across the cart, scaled 75% into the minecart.

def chassis(textures, bogies):
    textures.update({'iron': T('loco_iron'), 'red': T('loco_red'), 'wwheel': T('wagon_wheel'), 'dark': T('loco_dark')})
    e = [box((-1, 3, -6), (17, 6, 22), 'iron')]
    for z0, z1 in ((22, 23.5), (-7.5, -6)):
        e.append(box((-2, 3, z0), (18, 7, z1), 'red'))
    for x0 in (1, 12):
        e.append(box((x0, 4, 23.5), (x0 + 3, 6.5, 25), 'iron'))
        e.append(box((x0, 4, -9), (x0 + 3, 6.5, -7.5), 'iron'))
    for (x0, x1, outer) in ((-3.5, -2.5, 'west'), (18.5, 19.5, 'east')):
        for (z0, z1) in bogies:
            e.append(box((x0, -3, z0), (x1, 4, z1), 'dark', {outer: 'wwheel'}, full_uv=(outer,)))
    return e


def passenger_coach_body():
    t = {'particle': T('coach_side'), 'side': T('coach_side'), 'roof': T('loco_roof'),
         'planks': 'minecraft:block/spruce_planks'}
    e = chassis(t, ((-5, 0), (0.5, 5.5), (10.5, 15.5), (16, 21)))
    e.append(box((0, 6, -6), (16, 7, 22), 'planks'))
    e += [box((0, 7, -6), (1, 15, 22), 'side'), box((15, 7, -6), (16, 15, 22), 'side'),
          box((1, 7, -6), (15, 15, -5), 'side'), box((1, 7, 21), (15, 15, 22), 'side')]
    # facing pairs of bench seats at both ends; the rider sits in the open middle
    e += [box((1, 10, -4), (15, 11, 0), 'planks'), box((1, 11, -5), (15, 16, -4), 'planks'),
          box((1, 10, 16), (15, 11, 20), 'planks'), box((1, 11, 20), (15, 16, 21), 'planks')]
    for x in (0, 15):
        for z in (-6, 2.5, 12.5, 21):
            e.append(box((x, 15, z), (x + 1, 29, z + 1), 'iron'))
    e.append(box((-1, 29, -7), (17, 30, 23), 'roof'))
    e.append(box((3, 30, -6), (13, 31.5, 22), 'roof'))
    return g.model(t, e)


def caboose_body():
    t = {'particle': T('caboose_side'), 'side': T('caboose_side'), 'roof': T('loco_roof'),
         'lamp': T('lamp_red_on'), 'planks': 'minecraft:block/spruce_planks'}
    e = chassis(t, ((-1, 5), (11, 17)))
    e.append(box((0, 6, -6), (16, 7, 22), 'planks'))
    e += [box((0, 7, -6), (1, 16, 22), 'side'), box((15, 7, -6), (16, 16, 22), 'side'),
          box((1, 7, -6), (15, 16, -5), 'side'), box((1, 7, 21), (15, 16, 22), 'side')]
    for x in (0, 15):
        for z in (-6, 21):
            e.append(box((x, 16, z), (x + 1, 28, z + 1), 'iron'))
    e.append(box((-1, 28, -7), (17, 29, 23), 'roof'))
    e.append(box((3, 29, 2), (13, 32, 14), 'side'))            # cupola
    e.append(box((2.5, 31.5, 1.5), (13.5, 32, 14.5), 'roof'))
    e.append(box((11, 29, 16), (12.5, 32, 17.5), 'dark'))      # stove pipe
    for x0 in (0.5, 13.5):                                     # tail lamps
        e.append(box((x0, 16, -7), (x0 + 2, 18, -6), 'dark', {'north': 'lamp'}, full_uv=('north',), shade=False))
    return g.model(t, e)


def coal_wagon_body():
    t = {'particle': T('wagon_planks'), 'planks': T('wagon_planks'), 'coal': 'minecraft:block/coal_block'}
    e = chassis(t, ((-1, 5), (11, 17)))
    e += [box((0, 6, -6), (1, 18, 22), 'planks'), box((15, 6, -6), (16, 18, 22), 'planks'),
          box((1, 6, -6), (15, 18, -5), 'planks'), box((1, 6, 21), (15, 18, 22), 'planks')]
    # heaped coal, kept below a rider's eye line
    e.append(box((1, 6, -5), (15, 15, 21), 'coal'))
    e.append(box((3, 15, 0), (13, 16.5, 16), 'coal'))
    e.append(box((5, 16.5, 4), (11, 17.5, 12), 'coal'))
    return g.model(t, e)


def log_wagon_body():
    t = {'particle': 'minecraft:block/spruce_log', 'log': 'minecraft:block/spruce_log',
         'log_top': 'minecraft:block/spruce_log_top', 'planks': 'minecraft:block/spruce_planks'}
    e = chassis(t, ((-1, 5), (11, 17)))
    e.append(box((-1, 6, -6), (17, 7.5, 22), 'planks'))
    for x0 in (-1.5, 16.5):
        for z in (-5, 7.5, 20):
            e.append(box((x0, 7.5, z), (x0 + 1, 17, z + 1), 'dark'))
    # logs lie along the wagon: end grain on the ends, bark turned to run lengthways
    side_rot = {'east': 90, 'west': 90}
    # kept below a rider's eye line
    for frm, to in (((0, 7.5, -6), (7.5, 13, 22)), ((8.5, 7.5, -6), (16, 13, 22)), ((4.5, 13, -4.5), (11.5, 18, 20.5))):
        e.append(box(frm, to, 'log', {'north': 'log_top', 'south': 'log_top'}, full_uv=('north', 'south'), face_rot=side_rot))
    return g.model(t, e)


# ------------------------------------------------------------------ station and lineside blocks (face north)

def crossing_gate(down):
    t = {'particle': T('signal_metal'), 'metal': T('signal_metal'), 'black': T('signal_black'), 'arm': T('gate_arm')}
    e = [box((5, 0, 5), (11, 1, 11), 'metal'),
         box((6.5, 1, 6.5), (9.5, 12, 9.5), 'metal'),
         box((5.5, 9, 5.5), (10.5, 14, 10.5), 'black')]
    if down:
        # arm lowered across the road, to the right as you face the gate
        e.append(box((-16, 10.5, 4), (9, 12.5, 5.5), 'arm', uvs={'north': [0, 0, 16, 4], 'south': [0, 0, 16, 4],
                                                                 'up': [0, 0, 16, 4], 'down': [0, 0, 16, 4]}))
        e.append(box((9, 9.5, 3.5), (13, 13.5, 6), 'black'))
        e.append(box((-15.5, 12.5, 4.25), (-14, 14, 5.25), 'black'))  # tip lamp housing
    else:
        rot = {f: 90 for f in ('north', 'south', 'east', 'west')}
        e.append(box((6.5, 12, 4), (8.5, 32, 5.5), 'arm', face_rot=rot,
                     uvs={f: [0, 0, 16, 4] for f in ('north', 'south', 'east', 'west')}))
        e.append(box((6, 5, 3.5), (9, 10, 6), 'black'))
    return g.model(t, e)


def lineside_board_base(post_top, board_from, board_to, board_uv):
    t = {'particle': T('signal_metal'), 'metal': T('signal_metal'), 'black': T('signal_black')}
    e = [box((6, 0, 6), (10, 1, 10), 'metal'),
         box((7, 1, 7), (9, post_top, 9), 'metal'),
         box(board_from, board_to, 'black', {'north': 'board', 'south': 'board'},
             uvs={'north': board_uv, 'south': board_uv})]
    return {'parent': 'minecraft:block/block', 'textures': t, 'elements': e}


def platform_lamp():
    t = {'particle': T('signal_black'), 'black': T('signal_black'), 'metal': T('signal_metal'), 'glass': T('lamp_glass')}
    e = [box((5, 0, 5), (11, 1, 11), 'metal'),
         box((7, 1, 7), (9, 9, 9), 'black'),
         box((5.5, 9, 5.5), (10.5, 10, 10.5), 'black'),
         box((6, 10, 6), (10, 14.5, 10), 'glass', full_uv=('north', 'south', 'east', 'west'), shade=False),
         box((5, 14.5, 5), (11, 15.5, 11), 'black'),
         box((7, 15.5, 7), (9, 16.5, 9), 'black')]
    return g.model(t, e, ao=False)


def platform_bench():
    t = {'particle': 'minecraft:block/spruce_planks', 'planks': 'minecraft:block/spruce_planks', 'iron': T('signal_black')}
    e = []
    for x0 in (1, 14):
        e.append(box((x0, 0, 5), (x0 + 1, 7, 12), 'iron'))
        e.append(box((x0, 7, 11), (x0 + 1, 14, 12), 'iron'))
    e.append(box((0, 6, 5), (16, 7.5, 11), 'planks'))
    e.append(box((0, 8.5, 11.5), (16, 13.5, 12.5), 'planks'))
    return g.model(t, e)


def station_clock():
    t = {'particle': T('signal_black'), 'black': T('signal_black'), 'face': T('clock_face')}
    e = [box((6, 0, 6), (10, 1, 10), 'black'),
         box((7, 1, 7), (9, 7, 9), 'black'),
         box((6, 6, 6), (10, 7, 10), 'black'),
         box((3, 7, 6.5), (13, 17, 9.5), 'black', {'north': 'face', 'south': 'face'}, full_uv=('north', 'south'))]
    return g.model(t, e)


def main():
    # ---------------- textures
    blocks = {
        'coach_side': tx.coach_side(), 'caboose_side': tx.caboose_side(), 'wagon_planks': tx.wagon_planks(),
        'wagon_wheel': tx.wagon_wheel(), 'gate_arm': tx.gate_arm(), 'lamp_glass': tx.lamp_glass(),
        'platform_top': tx.platform_top(), 'platform_side': tx.platform_side(),
        'stop_board': tx.board('#c62a2a', '#f2f2ee', 'STOP'), 'go_board': tx.board('#1f8a3a', '#f2f2ee', 'GO'),
        'whistle_board': tx.whistle_board(), 'clock_face': tx.clock_face(),
    }
    for name, img in blocks.items():
        save_png(img, 'block/' + name)
    sprites = {'passenger_coach': tx.item_passenger_coach(), 'caboose': tx.item_caboose(),
               'coal_wagon': tx.item_coal_wagon(), 'log_wagon': tx.item_log_wagon()}
    for name, img in sprites.items():
        save_png(img, 'item/' + name)

    # ---------------- models
    mdir = os.path.join(ASSETS, 'models/block')
    bodies = {'passenger_coach_body': passenger_coach_body(), 'caboose_body': caboose_body(),
              'coal_wagon_body': coal_wagon_body(), 'log_wagon_body': log_wagon_body()}
    for name, m in bodies.items():
        write_json(os.path.join(mdir, name + '.json'), m)
        write_json(os.path.join(ASSETS, 'blockstates', name + '.json'), {'variants': {'': {'model': f'{NS}:block/{name}'}}})

    write_json(os.path.join(mdir, 'crossing_gate_up.json'), crossing_gate(False))
    write_json(os.path.join(mdir, 'crossing_gate_down.json'), crossing_gate(True))

    write_json(os.path.join(mdir, 'station_stop_board_base.json'),
               lineside_board_base(8, (0, 8, 7.25), (16, 16, 8.75), [0, 4, 16, 12]))
    write_json(os.path.join(mdir, 'station_stop_board_stop.json'), child(f'{NS}:block/station_stop_board_base', {'board': T('stop_board')}))
    write_json(os.path.join(mdir, 'station_stop_board_go.json'), child(f'{NS}:block/station_stop_board_base', {'board': T('go_board')}))
    whistle = lineside_board_base(8, (3, 8, 7.25), (13, 16, 8.75), [3, 4, 13, 12])
    whistle['textures']['board'] = T('whistle_board')
    write_json(os.path.join(mdir, 'whistle_post.json'), whistle)

    write_json(os.path.join(mdir, 'platform_edge.json'), {
        'parent': 'minecraft:block/cube',
        'textures': {'particle': 'minecraft:block/smooth_stone', 'down': 'minecraft:block/smooth_stone',
                     'up': T('platform_top'), 'north': T('platform_side'), 'south': 'minecraft:block/smooth_stone',
                     'east': 'minecraft:block/smooth_stone', 'west': 'minecraft:block/smooth_stone'},
    })
    write_json(os.path.join(mdir, 'platform_lamp.json'), platform_lamp())
    write_json(os.path.join(mdir, 'platform_bench.json'), platform_bench())
    write_json(os.path.join(mdir, 'station_clock.json'), station_clock())

    # ---------------- blockstates
    bs = os.path.join(ASSETS, 'blockstates')
    powered = {'powered': ['false', 'true']}
    write_json(os.path.join(bs, 'crossing_gate.json'), facing_variants(
        lambda c: T('crossing_gate_down') if c['powered'] == 'true' else T('crossing_gate_up'), powered))
    write_json(os.path.join(bs, 'station_stop_board.json'), facing_variants(
        lambda c: T('station_stop_board_go') if c['powered'] == 'true' else T('station_stop_board_stop'), powered))
    for name in ('whistle_post', 'platform_edge', 'platform_lamp', 'platform_bench', 'station_clock'):
        write_json(os.path.join(bs, name + '.json'), facing_variants(lambda c, n=name: T(n)))

    # ---------------- items
    idir = os.path.join(ASSETS, 'models/item')
    for name in sprites:
        write_json(os.path.join(idir, name + '.json'),
                   {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'{NS}:item/{name}'}})
        write_json(os.path.join(ASSETS, 'items', name + '.json'),
                   {'model': {'type': 'minecraft:model', 'model': f'{NS}:item/{name}'}})
    block_items = {'crossing_gate': 'crossing_gate_up', 'station_stop_board': 'station_stop_board_stop',
                   'whistle_post': 'whistle_post', 'platform_edge': 'platform_edge', 'platform_lamp': 'platform_lamp',
                   'platform_bench': 'platform_bench', 'station_clock': 'station_clock'}
    for name, m in block_items.items():
        write_json(os.path.join(ASSETS, 'items', name + '.json'), {'model': {'type': 'minecraft:model', 'model': T(m)}})

    # ---------------- sounds, lang
    merge_json(os.path.join(ASSETS, 'sounds.json'), {
        'station_chime': {'subtitle': f'subtitles.{NS}.station_chime', 'sounds': [f'{NS}:station_chime']},
    })
    merge_json(os.path.join(ASSETS, 'lang/en_us.json'), {
        'item.zacs_ironhorse.passenger_coach': 'Passenger Coach',
        'item.zacs_ironhorse.caboose': 'Caboose',
        'item.zacs_ironhorse.coal_wagon': 'Coal Wagon',
        'item.zacs_ironhorse.log_wagon': 'Log Wagon',
        'entity.zacs_ironhorse.passenger_coach': 'Passenger Coach',
        'entity.zacs_ironhorse.caboose': 'Caboose',
        'entity.zacs_ironhorse.coal_wagon': 'Coal Wagon',
        'entity.zacs_ironhorse.log_wagon': 'Log Wagon',
        'block.zacs_ironhorse.passenger_coach_body': 'Passenger Coach Body',
        'block.zacs_ironhorse.caboose_body': 'Caboose Body',
        'block.zacs_ironhorse.coal_wagon_body': 'Coal Wagon Body',
        'block.zacs_ironhorse.log_wagon_body': 'Log Wagon Body',
        'block.zacs_ironhorse.crossing_gate': 'Crossing Gate',
        'block.zacs_ironhorse.station_stop_board': 'Station Stop Board',
        'block.zacs_ironhorse.whistle_post': 'Whistle Post',
        'block.zacs_ironhorse.platform_edge': 'Platform Edge',
        'block.zacs_ironhorse.platform_lamp': 'Platform Lamp',
        'block.zacs_ironhorse.platform_bench': 'Platform Bench',
        'block.zacs_ironhorse.station_clock': 'Station Clock',
        'hud.zacs_ironhorse.station_braking': 'Braking for station',
        'hud.zacs_ironhorse.at_station': 'At station',
        'message.zacs_ironhorse.arrived': 'Arrived at the station. Press W to depart.',
        'subtitles.zacs_ironhorse.station_chime': 'Station chime',
        'death.attack.zacs_ironhorse.train': '%1$s was run over by %2$s',
        'death.attack.zacs_ironhorse.train.item': '%1$s was run over by %2$s',
        'death.attack.zacs_ironhorse.train.player': '%1$s was run over by a train while fighting %2$s',
        'message.zacs_ironhorse.turned_around': 'Engine turned around: forward now drives the other way.',
        'message.zacs_ironhorse.stop_to_turn': 'Stop the engine and close the throttle before turning it around.',
    })

    # ---------------- recipes
    rdir = os.path.join(DATA, NS, 'recipe')
    def shaped(name, pattern, key, count=1, category='misc'):
        result = {'id': f'{NS}:{name}'}
        if count > 1:
            result['count'] = count
        write_json(os.path.join(rdir, name + '.json'), {
            'type': 'minecraft:crafting_shaped', 'category': category, 'key': key, 'pattern': pattern, 'result': result})
    shaped('passenger_coach', ['III', 'PMP'], {'I': 'minecraft:iron_ingot', 'P': '#minecraft:planks', 'M': 'minecraft:minecart'})
    shaped('caboose', ['RIR', 'PMP'], {'R': 'minecraft:red_dye', 'I': 'minecraft:iron_ingot', 'P': '#minecraft:planks', 'M': 'minecraft:minecart'})
    shaped('coal_wagon', ['ICI', 'IMI'], {'I': 'minecraft:iron_ingot', 'C': 'minecraft:coal_block', 'M': 'minecraft:minecart'})
    shaped('log_wagon', ['LLL', 'IMI'], {'L': '#minecraft:logs', 'I': 'minecraft:iron_ingot', 'M': 'minecraft:minecart'})
    shaped('crossing_gate', ['RWR', 'I  ', 'I  '], {'R': 'minecraft:red_concrete', 'W': 'minecraft:white_concrete', 'I': 'minecraft:iron_ingot'}, category='redstone')
    shaped('station_stop_board', ['RWR', ' S ', ' S '], {'R': 'minecraft:red_concrete', 'W': 'minecraft:white_dye', 'S': 'minecraft:stick'}, category='redstone')
    shaped('whistle_post', ['WBW', ' S ', ' S '], {'W': 'minecraft:white_concrete', 'B': 'minecraft:black_dye', 'S': 'minecraft:stick'})
    shaped('platform_edge', ['YYY', 'SSS', 'SSS'], {'Y': 'minecraft:yellow_dye', 'S': 'minecraft:smooth_stone'}, count=6, category='building')
    shaped('platform_lamp', ['L', 'I', 'I'], {'L': 'minecraft:lantern', 'I': 'minecraft:iron_bars'})
    shaped('platform_bench', ['SSS', 'N N'], {'S': '#minecraft:wooden_slabs', 'N': 'minecraft:iron_nugget'}, count=2)
    shaped('station_clock', ['C', 'I'], {'C': 'minecraft:clock', 'I': 'minecraft:iron_ingot'})

    # ---------------- loot tables and mining tags
    new_blocks = ['crossing_gate', 'station_stop_board', 'whistle_post', 'platform_edge',
                  'platform_lamp', 'platform_bench', 'station_clock']
    for name in new_blocks:
        write_json(os.path.join(DATA, NS, 'loot_table/blocks', name + '.json'), {
            'type': 'minecraft:block',
            'pools': [{
                'condition': {'type': 'minecraft:survives_explosion'},
                'entries': [{'type': 'minecraft:item', 'name': f'{NS}:{name}'}],
                'rolls': 1,
            }],
        })
    merge_json(os.path.join(DATA, 'minecraft/tags/block/mineable/pickaxe.json'),
               {'values': [f'{NS}:{n}' for n in new_blocks if n != 'platform_bench']})
    write_json(os.path.join(DATA, 'minecraft/tags/block/mineable/axe.json'),
               {'replace': False, 'values': [f'{NS}:platform_bench']})
    print('expansion written')


if __name__ == '__main__':
    main()
