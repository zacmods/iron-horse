"""Round 4: freight wagons, goods loader and unloader. Run after run_itself.py."""
import os

import generate as g
import textures as tx
from generate import NS, ASSETS, DATA, box, write_json, save_png, facing_variants
from expansion import merge_json, chassis

T = lambda name: f'{NS}:block/{name}'


# ------------------------------------------------------------------ wagons (+Z is one end, X across)

def goods_wagon(load):
    t = {'particle': T('goods_planks'), 'planks': T('goods_planks'), 'crate': T('crate'), 'sack': T('sack'),
         'floor': 'minecraft:block/spruce_planks'}
    e = chassis(t, ((-1, 5), (11, 17)))
    e.append(box((1, 6, -5), (15, 7, 21), 'floor'))
    e += [box((0, 6, -6), (1, 15, 22), 'planks'), box((15, 6, -6), (16, 15, 22), 'planks'),
          box((1, 6, -6), (15, 15, -5), 'planks'), box((1, 6, 21), (15, 15, 22), 'planks')]
    crates, sacks = [], []
    if load >= 1:
        crates += [((1.5, 7, -4.5), (7.5, 13, 1.5)), ((8.5, 7, 14.5), (14.5, 13, 20.5))]
    if load >= 2:
        sacks += [((2, 7, 3), (8, 11, 8)), ((8.5, 7, 8.5), (14, 11, 13.5))]
        crates += [((8.5, 7, -4.5), (14.5, 13, 1.5))]
    if load >= 3:
        crates += [((1.5, 7, 14.5), (7.5, 13, 20.5)), ((1.5, 7, 9), (7.5, 13, 14))]
        sacks += [((8.5, 7, 2), (14, 11, 8)), ((2, 13, -4), (7, 16, 1))]
    if load >= 4:
        crates += [((4.5, 13, 3), (11.5, 19, 9.5)), ((9, 13, 14.5), (14.5, 18, 20)), ((2, 11, 3.5), (8, 15, 8))]
        sacks += [((4.5, 13, 10), (11, 16, 14.5)), ((8.5, 13, -4), (14, 16, 1.5)), ((8.5, 11, 3), (14, 14, 8))]
    for frm, to in crates:
        e.append(box(frm, to, 'crate', full_uv=('north', 'south', 'east', 'west', 'up')))
    for frm, to in sacks:
        e.append(box(frm, to, 'sack'))
    return g.model(t, e)


def container_flat(count, colours=('blue', 'orange')):
    t = {'particle': T('loco_iron'), 'deck': T('loco_iron')}
    e = chassis(t, ((-1, 5), (11, 17)))
    e.append(box((-0.5, 6, -6.5), (16.5, 7.5, 22.5), 'deck'))
    for k, (z0, z1) in enumerate(((-6, 7.5), (8.5, 22))[:count]):
        side, end = f'side{k}', f'end{k}'
        t[side] = T(f'container_side_{colours[k]}')
        t[end] = T(f'container_end_{colours[k]}')
        e.append(box((0.25, 7.5, z0), (15.75, 22, z1), side, {'north': end, 'south': end, 'up': side},
                     full_uv=('north', 'south', 'east', 'west', 'up')))
    return g.model(t, e)


def box_van(open_):
    t = {'particle': T('van_side'), 'side': T('van_side'), 'door': T('van_door'), 'roof': T('loco_roof'),
         'inside': T('van_interior'), 'crate': T('crate'), 'floor': 'minecraft:block/spruce_planks'}
    e = chassis(t, ((-1, 5), (11, 17)))
    e.append(box((0, 6, -6), (16, 7, 22), 'floor'))
    # ends, and the sides either side of the door opening (z 4..12)
    e += [box((0, 7, -6), (16, 23, -5), 'side'), box((0, 7, 21), (16, 23, 22), 'side')]
    for x0, x1 in ((0, 1), (15, 16)):
        e += [box((x0, 7, -5), (x1, 23, 4), 'side'), box((x0, 7, 12), (x1, 23, 21), 'side'),
              box((x0, 19, 4), (x1, 23, 12), 'side')]
    e.append(box((-1, 23, -7), (17, 24, 23), 'roof'))
    e.append(box((2, 24, -6), (14, 25, 22), 'roof'))
    if open_:
        # doors slid back along the outside, the dark interior and its crates showing
        for x0, x1 in ((-1, 0), (16, 17)):
            e.append(box((x0, 7, 12), (x1, 19, 20), 'door', full_uv=('east', 'west')))
        e.append(box((1, 7, -5), (15, 19, -4.9), 'inside'))
        e.append(box((1, 7, 20.9), (15, 19, 21), 'inside'))
        e.append(box((1, 18.9, -5), (15, 19, 21), 'inside'))
        for frm, to in (((2, 7, 4.5), (8, 13, 10.5)), ((8.5, 7, 5), (14, 12, 11)), ((4, 13, 5.5), (9, 17, 10))):
            e.append(box(frm, to, 'crate', full_uv=('north', 'south', 'east', 'west', 'up')))
    else:
        for x0, x1 in ((-0.5, 0), (16, 16.5)):
            e.append(box((x0, 7, 4), (x1, 19, 12), 'door', full_uv=('east', 'west')))
        e.append(box((1, 7, 4), (15, 19, 12), 'inside'))
    return g.model(t, e)


# ------------------------------------------------------------------ gantry (faces north: the track is at -Z)

def gantry(stripes, sign, loader):
    t = {'particle': T(stripes), 'stripes': T(stripes), 'metal': T('signal_metal'), 'black': T('signal_black'),
         'sign': T(sign), 'base': 'minecraft:block/smooth_stone'}
    e = [box((2, 0, 4), (14, 2, 14), 'base'),
         box((6, 2, 9), (10, 31, 13), 'stripes'),
         box((6.5, 28, -13), (9.5, 31, 9), 'metal'),          # arm over the track
         box((5.5, 31, -13.5), (10.5, 32, 13), 'black'),
         box((7, 8, 8.5), (9, 26, 9), 'black'),               # ladder rail
         box((5, 12, 8.4), (11, 18, 8.9), 'black', {'north': 'sign'}, full_uv=('north',))]
    if loader:
        # hopper and spout hanging over the wagon
        e += [box((4, 24.5, -12.5), (12, 28, -4.5), 'stripes'),
              box((6, 21.5, -10.5), (10, 24.5, -6.5), 'metal'),
              box((7, 20, -9.5), (9, 21.5, -7.5), 'black')]
    else:
        # suction hood and pipe back to the store
        e += [box((4, 22, -12.5), (12, 24, -4.5), 'stripes'),
              box((6.5, 24, -9.5), (9.5, 28, -6.5), 'metal'),
              box((10, 2, 9.5), (12, 26, 11.5), 'metal')]
    return g.model(t, e)


def main():
    blocks = {
        'goods_planks': tx.goods_planks(), 'crate': tx.crate(), 'sack': tx.sack(),
        'container_side_blue': tx.container_side('#2f5d8a', '#24486c', '#3b6fa1'),
        'container_end_blue': tx.container_end('#2f5d8a', '#1d3a57'),
        'container_side_orange': tx.container_side('#b4532a', '#8f3f1f', '#c86536'),
        'container_end_orange': tx.container_end('#b4532a', '#6e2f16'),
        'van_side': tx.van_side(), 'van_door': tx.van_door(), 'van_interior': tx.van_interior(),
        'loader_stripes': tx.hazard_stripes('#e8b923', '#1b1c1f'),
        'unloader_stripes': tx.hazard_stripes('#2f6fb3', '#eef0f2'),
        'sign_load': tx.arrow_sign(False, '#e8b923'), 'sign_unload': tx.arrow_sign(True, '#4f9be0'),
    }
    for name, img in blocks.items():
        save_png(img, 'block/' + name)
    for name, img in {'goods_wagon': tx.item_goods_wagon(), 'container_flat': tx.item_container_flat(),
                      'box_van': tx.item_box_van()}.items():
        save_png(img, 'item/' + name)
        write_json(os.path.join(ASSETS, 'items', name + '.json'),
                   {'model': {'type': 'minecraft:model', 'model': f'{NS}:item/{name}'}})
        write_json(os.path.join(ASSETS, 'models/item', name + '.json'),
                   {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'{NS}:item/{name}'}})

    mdir = os.path.join(ASSETS, 'models/block')
    bs = os.path.join(ASSETS, 'blockstates')
    for n in range(5):
        write_json(os.path.join(mdir, f'goods_wagon_body_{n}.json'), goods_wagon(n))
    for n in range(3):
        write_json(os.path.join(mdir, f'container_flat_body_{n}.json'), container_flat(n))
    write_json(os.path.join(mdir, 'box_van_body_closed.json'), box_van(False))
    write_json(os.path.join(mdir, 'box_van_body_open.json'), box_van(True))
    flat_for = {0: 0, 1: 1, 2: 1, 3: 2, 4: 2}
    write_json(os.path.join(bs, 'goods_wagon_body.json'),
               {'variants': {f'load={n}': {'model': T(f'goods_wagon_body_{n}')} for n in range(5)}})
    write_json(os.path.join(bs, 'container_flat_body.json'),
               {'variants': {f'load={n}': {'model': T(f'container_flat_body_{flat_for[n]}')} for n in range(5)}})
    write_json(os.path.join(bs, 'box_van_body.json'),
               {'variants': {f'load={n}': {'model': T('box_van_body_open' if n else 'box_van_body_closed')} for n in range(5)}})

    for name, stripes, sign, loader in (('goods_loader', 'loader_stripes', 'sign_load', True),
                                        ('goods_unloader', 'unloader_stripes', 'sign_unload', False)):
        write_json(os.path.join(mdir, name + '.json'), gantry(stripes, sign, loader))
        write_json(os.path.join(bs, name + '.json'), facing_variants(lambda c, n=name: T(n), {'powered': ['false', 'true']}))
        write_json(os.path.join(ASSETS, 'items', name + '.json'),
                   {'model': {'type': 'minecraft:model', 'model': T(name)}})
        write_json(os.path.join(DATA, NS, 'loot_table/blocks', name + '.json'), {
            'type': 'minecraft:block',
            'pools': [{'condition': {'type': 'minecraft:survives_explosion'},
                       'entries': [{'type': 'minecraft:item', 'name': f'{NS}:{name}'}], 'rolls': 1}],
        })
    merge_json(os.path.join(DATA, 'minecraft/tags/block/mineable/pickaxe.json'),
               {'values': [f'{NS}:goods_loader', f'{NS}:goods_unloader']})

    rdir = os.path.join(DATA, NS, 'recipe')
    def shaped(name, pattern, key, category='misc'):
        write_json(os.path.join(rdir, name + '.json'), {
            'type': 'minecraft:crafting_shaped', 'category': category, 'key': key, 'pattern': pattern,
            'result': {'id': f'{NS}:{name}'}})
    shaped('goods_wagon', ['PCP', 'IMI'], {'P': '#minecraft:planks', 'C': 'minecraft:chest', 'I': 'minecraft:iron_ingot', 'M': 'minecraft:minecart'})
    shaped('box_van', ['PPP', 'PCP', 'IMI'], {'P': '#minecraft:planks', 'C': 'minecraft:chest', 'I': 'minecraft:iron_ingot', 'M': 'minecraft:minecart'})
    shaped('container_flat', ['CIC', 'IMI'], {'C': 'minecraft:chest', 'I': 'minecraft:iron_ingot', 'M': 'minecraft:minecart'})
    shaped('goods_loader', ['IYI', 'IHI'], {'I': 'minecraft:iron_ingot', 'Y': 'minecraft:yellow_dye', 'H': 'minecraft:hopper'}, 'redstone')
    shaped('goods_unloader', ['IBI', 'IHI'], {'I': 'minecraft:iron_ingot', 'B': 'minecraft:blue_dye', 'H': 'minecraft:hopper'}, 'redstone')

    merge_json(os.path.join(ASSETS, 'lang/en_us.json'), {
        'item.zacs_ironhorse.goods_wagon': 'Open Goods Wagon',
        'item.zacs_ironhorse.container_flat': 'Container Flat',
        'item.zacs_ironhorse.box_van': 'Box Van',
        'entity.zacs_ironhorse.goods_wagon': 'Open Goods Wagon',
        'entity.zacs_ironhorse.container_flat': 'Container Flat',
        'entity.zacs_ironhorse.box_van': 'Box Van',
        'block.zacs_ironhorse.goods_loader': 'Goods Loader',
        'block.zacs_ironhorse.goods_unloader': 'Goods Unloader',
        'block.zacs_ironhorse.goods_wagon_body': 'Open Goods Wagon',
        'block.zacs_ironhorse.container_flat_body': 'Container Flat',
        'block.zacs_ironhorse.box_van_body': 'Box Van',
        'hud.zacs_ironhorse.auto_loading': 'Automatic: loading',
    })
    print('freight assets written')


if __name__ == '__main__':
    main()
