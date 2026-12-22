"""Headlamps: an unlit lamp texture, the lit glass drawn full bright over it, and engine
blockstates with a `headlamp` property (0 off, 1 front, 2 rear). The glow is a separate model
part, so the 17 paint variants of each engine stay as they are. Run after v15.py."""
import json
import os

import textures as tx
from generate import NS, ASSETS, write_json, save_png, box

T = lambda name: f'{NS}:block/{name}'

# Each engine's lamp faces, as (from, to, face): a thin plate just proud of the whole lamp face.
# Steam: one lamp on the smokebox. Diesel: long hood (front) and short hood (rear). Electric: a
# pair at each end. The steam cab view leaves its lamp out, so it has no glow.
LAMPS = {
    'locomotive': {
        1: [((6, 16.5, 23.0), (10, 19.5, 23.05), 'south')],
    },
    'diesel_shunter': {
        1: [((6.5, 12.5, 22.3), (9.5, 15.5, 22.35), 'south')],
        2: [((6.5, 10.0, -6.85), (9.5, 13.0, -6.8), 'north')],
    },
    'electric_locomotive': {
        1: [((2, 8, 22.6), (4, 10, 22.65), 'south'), ((12, 8, 22.6), (14, 10, 22.65), 'south')],
        2: [((2, 8, -6.65), (4, 10, -6.6), 'north'), ((12, 8, -6.65), (14, 10, -6.6), 'north')],
    },
}
BODIES = {
    'locomotive_body': 'locomotive', 'locomotive_cab_view': None,
    'diesel_shunter_body': 'diesel_shunter', 'diesel_shunter_cab_view': 'diesel_shunter',
    'electric_locomotive_body': 'electric_locomotive', 'electric_locomotive_cab_view': 'electric_locomotive',
}


def glow_model(plates):
    elements = []
    for frm, to, face in plates:
        el = box(frm, to, 'glow', full_uv=(face,), skip=tuple(f for f in ('north', 'south', 'east', 'west', 'up', 'down') if f != face), shade=False)
        el['light_emission'] = 15
        elements.append(el)
    return {'textures': {'particle': T('loco_lamp_lit'), 'glow': T('loco_lamp_lit')}, 'ambientocclusion': False,
            'elements': elements}


def main():
    save_png(tx.loco_lamp(), 'block/loco_lamp')
    save_png(tx.loco_lamp_lit(), 'block/loco_lamp_lit')
    mdir = os.path.join(ASSETS, 'models/block')
    bs = os.path.join(ASSETS, 'blockstates')
    for engine, ends in LAMPS.items():
        for end, plates in ends.items():
            write_json(os.path.join(mdir, f'{engine}_headlamp_{"front" if end == 1 else "rear"}.json'), glow_model(plates))

    for body, engine in BODIES.items():
        path = os.path.join(bs, body + '.json')
        with open(path) as f:
            current = json.load(f)
        if 'variants' in current:
            parts = [{'when': {'paint': key.split('=')[1]}, 'apply': value} for key, value in current['variants'].items()]
        else:
            parts = [p for p in current['multipart'] if 'headlamp' not in p['when']]
        if engine:
            for end in LAMPS[engine]:
                parts.append({'when': {'headlamp': str(end)},
                              'apply': {'model': T(f'{engine}_headlamp_{"front" if end == 1 else "rear"}')}})
        write_json(path, {'multipart': parts})
    print('headlamp assets written')


if __name__ == '__main__':
    main()
