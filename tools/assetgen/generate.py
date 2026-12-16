"""Writes every Iron Horse asset and data file into the mod's resources folder."""
import json
import os
import sys

import textures as tx

ROOT = sys.argv[1]
NS = 'zacs_ironhorse'
ASSETS = os.path.join(ROOT, 'common/src/main/resources/assets', NS)
DATA = os.path.join(ROOT, 'common/src/main/resources/data')


def write_json(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8') as f:
        json.dump(obj, f, indent=2, ensure_ascii=False)
        f.write('\n')


def save_png(img, rel):
    path = os.path.join(ASSETS, 'textures', rel + '.png')
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img.save(path)


# ------------------------------------------------------------------ model helpers

FACES = ('north', 'south', 'east', 'west', 'up', 'down')


def face_dims(frm, to, face):
    dx, dy, dz = (to[i] - frm[i] for i in range(3))
    if face in ('north', 'south'):
        return dx, dy
    if face in ('east', 'west'):
        return dz, dy
    return dx, dz


def box(frm, to, tex, overrides=None, full_uv=(), rotation=None, skip=(), uvs=None, face_rot=None, shade=True):
    """A cuboid. `tex` is the texture variable for every face; `overrides` maps face to
    another variable. UVs stay inside 0..16 so nothing samples neighbouring atlas sprites.
    `uvs` gives explicit UVs per face, `face_rot` rotates a face's texture (0/90/180/270)."""
    overrides = overrides or {}
    uvs = uvs or {}
    face_rot = face_rot or {}
    faces = {}
    for f in FACES:
        if f in skip:
            continue
        w, h = face_dims(frm, to, f)
        if f in uvs:
            uv = uvs[f]
        elif f in full_uv:
            uv = [0, 0, 16, 16]
        else:
            if face_rot.get(f) in (90, 270):
                w, h = h, w
            uv = [0, 0, round(min(max(w, 0.5), 16), 3), round(min(max(h, 0.5), 16), 3)]
        face = {'uv': uv, 'texture': '#' + overrides.get(f, tex)}
        if f in face_rot:
            face['rotation'] = face_rot[f]
        faces[f] = face
    el = {'from': list(frm), 'to': list(to), 'faces': faces}
    if rotation:
        el['rotation'] = rotation
    if not shade:
        el['shade'] = False
    return el


def model(textures, elements, parent='minecraft:block/block', ao=True):
    m = {'parent': parent, 'textures': textures, 'elements': elements}
    if not ao:
        m['ambientocclusion'] = False
    return m


# ------------------------------------------------------------------ locomotive body
# Block-space layout: +Z (south) is the front of the engine, X is across the cart, Y up.
# The minecart renderer scales this to 75% and lines block Z up with the direction of travel.

def locomotive_body(cab_view=False):
    """cab_view leaves out the chimney, dome and lamp: what the driver sees in first person."""
    t = {
        'particle': f'{NS}:block/loco_boiler',
        'iron': f'{NS}:block/loco_iron', 'boiler': f'{NS}:block/loco_boiler',
        'smokebox': f'{NS}:block/loco_smokebox', 'brass': f'{NS}:block/loco_brass',
        'red': f'{NS}:block/loco_red', 'wheel': f'{NS}:block/loco_wheel',
        'cab': f'{NS}:block/loco_cab', 'roof': f'{NS}:block/loco_roof',
        'lamp': f'{NS}:block/loco_lamp', 'dark': f'{NS}:block/loco_dark',
    }
    e = []
    # running plate / chassis
    e.append(box((-1, 3, -6), (17, 6, 22), 'iron'))
    # buffer beams and buffers, front and back
    e.append(box((-2, 3, 22), (18, 7, 23.5), 'red'))
    e.append(box((1, 4, 23.5), (4, 6.5, 25), 'iron'))
    e.append(box((12, 4, 23.5), (15, 6.5, 25), 'iron'))
    e.append(box((-2, 3, -7.5), (18, 7, -6), 'red'))
    e.append(box((1, 4, -9), (4, 6.5, -7.5), 'iron'))
    e.append(box((12, 4, -9), (15, 6.5, -7.5), 'iron'))
    # boiler, smokebox, headlamp
    e.append(box((3, 6, 11), (13, 16, 21), 'boiler', {'north': 'dark'}))
    e.append(box((2.5, 5.5, 20.5), (13.5, 16.5, 22.5), 'dark', {'south': 'smokebox'}, full_uv=('south',)))
    if not cab_view:
        e.append(box((6, 16.5, 20.5), (10, 19.5, 23), 'brass', {'south': 'lamp'}, full_uv=('south',)))
    # brass boiler bands
    e.append(box((2.8, 5.8, 13.5), (13.2, 16.2, 14.2), 'brass'))
    e.append(box((2.8, 5.8, 17.5), (13.2, 16.2, 18.2), 'brass'))
    # chimney with a flared cap, and the steam dome
    if not cab_view:
        e.append(box((6, 16, 16), (10, 24, 19.5), 'dark'))
        e.append(box((5, 24, 15), (11, 25.5, 20.5), 'iron'))
        e.append(box((6, 16, 12), (10, 19, 15), 'brass'))
    # cab: firebox backhead, side sheets, rear sheet, roof on four posts
    e.append(box((1, 6, 10), (15, 12, 11), 'iron', {'north': 'dark'}))
    e.append(box((0, 6, -6), (1, 16, 11), 'cab'))
    e.append(box((15, 6, -6), (16, 16, 11), 'cab'))
    e.append(box((1, 6, -6), (15, 14, -5), 'cab'))
    for x in (0, 15):
        e.append(box((x, 16, 10), (x + 1, 31, 11), 'iron'))
        e.append(box((x, 16, -6), (x + 1, 31, -5), 'iron'))
    e.append(box((-1, 31, -7), (17, 32, 12), 'roof'))
    # driving wheels and coupling rods, outside the minecart's sides
    for (x0, x1, outer) in ((-3.5, -2.5, 'west'), (18.5, 19.5, 'east')):
        for (z0, z1) in ((2, 9), (12.5, 19.5)):
            e.append(box((x0, -4, z0), (x1, 6, z1), 'dark', {outer: 'wheel'}, full_uv=(outer,)))
        rod_x = (x0 - 0.3, x0) if outer == 'west' else (x1, x1 + 0.3)
        e.append(box((rod_x[0], 0, 4), (rod_x[1], 1.2, 17.5), 'brass'))
    return model(t, e)


# ------------------------------------------------------------------ buffer stop (faces north)

def buffer_stop():
    t = {
        'particle': f'{NS}:block/buffer_stripes', 'stripes': f'{NS}:block/buffer_stripes',
        'iron': f'{NS}:block/loco_iron', 'dark': f'{NS}:block/loco_dark',
        'sleeper': f'{NS}:block/sleeper',
    }
    e = [
        box((0, 0, 3), (16, 2.5, 15), 'sleeper'),
        box((2, 2.5, 9), (4, 11, 11), 'iron'),
        box((12, 2.5, 9), (14, 11, 11), 'iron'),
        box((2, 2.5, 11), (4, 5, 15), 'iron'),
        box((12, 2.5, 11), (14, 5, 15), 'iron'),
        box((0, 7.5, 6), (16, 12, 9), 'stripes', full_uv=('north', 'south')),
        box((1.5, 8.5, 3.5), (4.5, 11.5, 6), 'iron'),
        box((11.5, 8.5, 3.5), (14.5, 11.5, 6), 'iron'),
        box((1, 8, 2.5), (5, 12, 3.5), 'dark'),
        box((11, 8, 2.5), (15, 12, 3.5), 'dark'),
    ]
    return model(t, e)


# ------------------------------------------------------------------ crossing signal (faces north and south)

def crossing_signal_base():
    t = {
        'particle': f'{NS}:block/signal_metal', 'metal': f'{NS}:block/signal_metal',
        'black': f'{NS}:block/signal_black', 'board': f'{NS}:block/crossbuck',
    }
    e = [
        box((5, 0, 5), (11, 1, 11), 'metal'),
        box((7, 1, 7), (9, 16, 9), 'metal'),
        box((1, 6.5, 7.25), (15, 7.5, 8.75), 'metal'),
    ]
    for (x0, var) in ((1.5, 'left'), (10.5, 'right')):
        x1 = x0 + 4
        e.append(box((x0, 5, 6), (x1, 9, 10), 'black', {'north': var, 'south': var}, full_uv=('north', 'south')))
        e.append(box((x0, 9, 4.5), (x1, 9.5, 6), 'black'))
        e.append(box((x0, 9, 10), (x1, 9.5, 11.5), 'black'))
    for angle in (45, -45):
        e.append(box((1, 14, 7.4), (15, 16, 8.6), 'board', full_uv=('north', 'south'),
                     rotation={'origin': [8, 15, 8], 'axis': 'z', 'angle': angle}))
    return {'parent': 'minecraft:block/block', 'textures': t, 'elements': e}


# ------------------------------------------------------------------ railway signal (faces north)

def railway_signal_base():
    t = {
        'particle': f'{NS}:block/signal_metal', 'metal': f'{NS}:block/signal_metal',
        'black': f'{NS}:block/signal_black',
    }
    e = [
        box((6, 0, 6), (10, 1, 10), 'metal'),
        box((7, 1, 7), (9, 16, 9), 'metal'),
        box((4.5, 6, 6), (11.5, 16, 10), 'black'),
        box((5.5, 11.5, 5.5), (10.5, 15.5, 6), 'black', {'north': 'top'}, full_uv=('north',)),
        box((5.5, 6.5, 5.5), (10.5, 10.5, 6), 'black', {'north': 'bottom'}, full_uv=('north',)),
        box((5.5, 15.5, 3.5), (10.5, 16, 6), 'black'),
        box((5.5, 10.5, 3.5), (10.5, 11, 6), 'black'),
    ]
    return {'parent': 'minecraft:block/block', 'textures': t, 'elements': e}


def child(parent, textures):
    return {'parent': parent, 'textures': textures}


def facing_variants(model_for, extra_props=None):
    """Blockstate variants for a horizontal FACING property (model faces north)."""
    rot = {'north': 0, 'east': 90, 'south': 180, 'west': 270}
    variants = {}
    combos = [dict()]
    for name, values in (extra_props or {}).items():
        combos = [dict(c, **{name: v}) for c in combos for v in values]
    for facing, y in rot.items():
        for c in combos:
            key = ','.join([f'facing={facing}'] + [f'{k}={v}' for k, v in sorted(c.items())])
            entry = {'model': model_for(c)}
            if y:
                entry['y'] = y
            variants[key] = entry
    return {'variants': variants}


def main():
    # ---------------- textures
    blocks = {
        'loco_iron': tx.loco_iron(), 'loco_boiler': tx.loco_boiler(), 'loco_smokebox': tx.loco_smokebox(),
        'loco_brass': tx.loco_brass(), 'loco_red': tx.loco_red(), 'loco_wheel': tx.loco_wheel(),
        'loco_cab': tx.loco_cab(), 'loco_roof': tx.loco_roof(), 'loco_lamp': tx.loco_lamp(),
        'loco_dark': tx.loco_dark(), 'buffer_stripes': tx.buffer_stripes(), 'sleeper': tx.sleeper(),
        'signal_metal': tx.signal_metal(), 'signal_black': tx.signal_black(), 'crossbuck': tx.crossbuck(),
        'lamp_red_off': tx.lens('#4a1414', off=True), 'lamp_red_on': tx.lens('#ff3b2b', glow='#ffb3a8'),
        'lamp_green_off': tx.lens('#123a1c', off=True), 'lamp_green_on': tx.lens('#3bff6a', glow='#c8ffd6'),
    }
    for name, img in blocks.items():
        save_png(img, 'block/' + name)
    loco_item = tx.item_locomotive()
    save_png(loco_item, 'item/locomotive')
    save_png(tx.item_coupler(), 'item/coupler')
    icon_path = os.path.join(ASSETS, 'icon.png')
    tx.icon(loco_item).save(icon_path)

    # ---------------- block models
    mdir = os.path.join(ASSETS, 'models/block')
    write_json(os.path.join(mdir, 'locomotive_body.json'), locomotive_body())
    write_json(os.path.join(mdir, 'locomotive_cab_view.json'), locomotive_body(cab_view=True))
    write_json(os.path.join(mdir, 'buffer_stop.json'), buffer_stop())

    write_json(os.path.join(mdir, 'crossing_signal_base.json'), crossing_signal_base())
    cs = f'{NS}:block/crossing_signal_base'
    write_json(os.path.join(mdir, 'crossing_signal_off.json'),
               child(cs, {'left': f'{NS}:block/lamp_red_off', 'right': f'{NS}:block/lamp_red_off'}))
    write_json(os.path.join(mdir, 'crossing_signal_left.json'),
               child(cs, {'left': f'{NS}:block/lamp_red_on', 'right': f'{NS}:block/lamp_red_off'}))
    write_json(os.path.join(mdir, 'crossing_signal_right.json'),
               child(cs, {'left': f'{NS}:block/lamp_red_off', 'right': f'{NS}:block/lamp_red_on'}))

    write_json(os.path.join(mdir, 'railway_signal_base.json'), railway_signal_base())
    rs = f'{NS}:block/railway_signal_base'
    write_json(os.path.join(mdir, 'railway_signal_stop.json'),
               child(rs, {'top': f'{NS}:block/lamp_red_on', 'bottom': f'{NS}:block/lamp_green_off'}))
    write_json(os.path.join(mdir, 'railway_signal_clear.json'),
               child(rs, {'top': f'{NS}:block/lamp_red_off', 'bottom': f'{NS}:block/lamp_green_on'}))

    # ---------------- blockstates
    bs = os.path.join(ASSETS, 'blockstates')
    write_json(os.path.join(bs, 'locomotive_body.json'), {'variants': {'': {'model': f'{NS}:block/locomotive_body'}}})
    write_json(os.path.join(bs, 'locomotive_cab_view.json'), {'variants': {'': {'model': f'{NS}:block/locomotive_cab_view'}}})
    write_json(os.path.join(bs, 'buffer_stop.json'), facing_variants(lambda c: f'{NS}:block/buffer_stop'))

    def crossing_model(c):
        if c['powered'] == 'false':
            return f'{NS}:block/crossing_signal_off'
        return f'{NS}:block/crossing_signal_right' if c['flash'] == 'true' else f'{NS}:block/crossing_signal_left'
    write_json(os.path.join(bs, 'crossing_signal.json'),
               facing_variants(crossing_model, {'powered': ['false', 'true'], 'flash': ['false', 'true']}))
    write_json(os.path.join(bs, 'railway_signal.json'),
               facing_variants(lambda c: f'{NS}:block/railway_signal_clear' if c['powered'] == 'true'
                               else f'{NS}:block/railway_signal_stop', {'powered': ['false', 'true']}))

    # ---------------- item models and item model definitions
    idir = os.path.join(ASSETS, 'models/item')
    for name in ('locomotive', 'coupler'):
        write_json(os.path.join(idir, name + '.json'),
                   {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'{NS}:item/{name}'}})
    items = {
        'locomotive': f'{NS}:item/locomotive',
        'coupler': f'{NS}:item/coupler',
        'buffer_stop': f'{NS}:block/buffer_stop',
        'crossing_signal': f'{NS}:block/crossing_signal_left',
        'railway_signal': f'{NS}:block/railway_signal_stop',
    }
    for name, m in items.items():
        write_json(os.path.join(ASSETS, 'items', name + '.json'), {'model': {'type': 'minecraft:model', 'model': m}})

    # ---------------- sounds.json
    write_json(os.path.join(ASSETS, 'sounds.json'), {
        'locomotive_whistle': {'subtitle': f'subtitles.{NS}.locomotive_whistle', 'sounds': [f'{NS}:locomotive_whistle']},
        'locomotive_chuff': {'subtitle': f'subtitles.{NS}.locomotive_chuff',
                             'sounds': [f'{NS}:locomotive_chuff_1', f'{NS}:locomotive_chuff_2', f'{NS}:locomotive_chuff_3']},
        'crossing_bell': {'subtitle': f'subtitles.{NS}.crossing_bell', 'sounds': [f'{NS}:crossing_bell']},
    })

    # ---------------- language
    write_json(os.path.join(ASSETS, 'lang/en_us.json'), {
        'itemGroup.zacs_ironhorse': 'Iron Horse',
        'item.zacs_ironhorse.locomotive': 'Steam Locomotive',
        'item.zacs_ironhorse.coupler': 'Train Coupler',
        'entity.zacs_ironhorse.locomotive': 'Steam Locomotive',
        'block.zacs_ironhorse.locomotive_body': 'Locomotive Body',
        'block.zacs_ironhorse.locomotive_cab_view': 'Locomotive Cab View',
        'block.zacs_ironhorse.buffer_stop': 'Buffer Stop',
        'block.zacs_ironhorse.crossing_signal': 'Crossing Signal',
        'block.zacs_ironhorse.railway_signal': 'Railway Signal',
        'hud.zacs_ironhorse.forward': 'Forward %s',
        'hud.zacs_ironhorse.reverse': 'Reverse %s',
        'hud.zacs_ironhorse.idle': 'Idle',
        'hud.zacs_ironhorse.fuel': 'Fuel %s%%',
        'hud.zacs_ironhorse.no_fuel': 'Out of fuel: right-click with coal',
        'message.zacs_ironhorse.selected': 'Cart selected. Now use the coupler on the cart that should follow it.',
        'message.zacs_ironhorse.coupled': 'Coupled!',
        'message.zacs_ironhorse.uncoupled': 'Uncoupled.',
        'message.zacs_ironhorse.not_coupled': "This cart isn't coupled to anything.",
        'message.zacs_ironhorse.too_far': 'Too far apart to couple (4 blocks at most).',
        'message.zacs_ironhorse.already_has_leader': 'That cart is already coupled behind another cart.',
        'message.zacs_ironhorse.already_has_follower': 'The first cart already has a cart coupled behind it.',
        'message.zacs_ironhorse.loop': "Can't couple a train into a loop.",
        'message.zacs_ironhorse.fuel_full': 'The firebox is full.',
        'subtitles.zacs_ironhorse.locomotive_whistle': 'Locomotive whistles',
        'subtitles.zacs_ironhorse.locomotive_chuff': 'Locomotive chuffs',
        'subtitles.zacs_ironhorse.crossing_bell': 'Crossing bell rings',
    })

    # ---------------- recipes
    rdir = os.path.join(DATA, NS, 'recipe')
    write_json(os.path.join(rdir, 'locomotive.json'), {
        'type': 'minecraft:crafting_shaped', 'category': 'misc',
        'key': {'I': 'minecraft:iron_ingot', 'F': 'minecraft:furnace_minecart', 'B': 'minecraft:iron_block'},
        'pattern': ['I  ', 'IFI', 'BBB'],
        'result': {'id': f'{NS}:locomotive'},
    })
    write_json(os.path.join(rdir, 'coupler.json'), {
        'type': 'minecraft:crafting_shaped', 'category': 'misc',
        'key': {'C': 'minecraft:iron_chain', 'I': 'minecraft:iron_ingot'},
        'pattern': [' I', 'C '],
        'result': {'id': f'{NS}:coupler'},
    })
    write_json(os.path.join(rdir, 'buffer_stop.json'), {
        'type': 'minecraft:crafting_shaped', 'category': 'misc',
        'key': {'R': 'minecraft:red_concrete', 'I': 'minecraft:iron_ingot', 'L': '#minecraft:logs'},
        'pattern': ['RRR', 'I I', 'LLL'],
        'result': {'id': f'{NS}:buffer_stop'},
    })
    write_json(os.path.join(rdir, 'crossing_signal.json'), {
        'type': 'minecraft:crafting_shaped', 'category': 'redstone',
        'key': {'W': 'minecraft:white_concrete', 'L': 'minecraft:redstone_lamp', 'I': 'minecraft:iron_ingot'},
        'pattern': ['W W', 'LIL', ' I '],
        'result': {'id': f'{NS}:crossing_signal'},
    })
    write_json(os.path.join(rdir, 'railway_signal.json'), {
        'type': 'minecraft:crafting_shaped', 'category': 'redstone',
        'key': {'R': 'minecraft:red_stained_glass', 'G': 'minecraft:lime_stained_glass',
                'T': 'minecraft:redstone_torch', 'I': 'minecraft:iron_ingot'},
        'pattern': [' R ', 'ITI', ' G '],
        'result': {'id': f'{NS}:railway_signal'},
    })

    # ---------------- loot tables and tags
    for name in ('buffer_stop', 'crossing_signal', 'railway_signal'):
        write_json(os.path.join(DATA, NS, 'loot_table/blocks', name + '.json'), {
            'type': 'minecraft:block',
            # Same shape as the 26.3 reference mod's generated block loot tables.
            'pools': [{
                'condition': {'type': 'minecraft:survives_explosion'},
                'entries': [{'type': 'minecraft:item', 'name': f'{NS}:{name}'}],
                'rolls': 1,
            }],
        })
    write_json(os.path.join(DATA, 'minecraft/tags/block/mineable/pickaxe.json'), {
        'replace': False,
        'values': [f'{NS}:buffer_stop', f'{NS}:crossing_signal', f'{NS}:railway_signal'],
    })

    print('assets written to', ASSETS)


if __name__ == '__main__':
    main()
