"""Round 3: points lever, plus text for automatic running and signals. Run after expansion.py."""
import os

import textures as tx
from generate import NS, ASSETS, DATA, box, write_json, save_png, facing_variants
import generate as g
from expansion import merge_json

T = lambda name: f'{NS}:block/{name}'


def points_lever(reversed_):
    """Ground frame: a post carrying a target disc, with the lever thrown one way or the other."""
    t = {'particle': T('signal_metal'), 'metal': T('signal_metal'), 'black': T('signal_black'),
         'red': T('loco_red'), 'disc': T('target_yellow' if reversed_ else 'target_green')}
    angle = 22.5 if reversed_ else -22.5
    e = [box((3, 0, 4), (13, 1.5, 12), 'metal'),
         box((7, 1.5, 7), (9, 10, 9), 'black'),
         box((4.5, 9.5, 7.5), (11.5, 16, 8.5), 'black', {'north': 'disc', 'south': 'disc'}, full_uv=('north', 'south')),
         box((10.5, 1.5, 6), (13, 3.5, 10), 'black'),
         box((11.25, 2.5, 7.5), (12.25, 12.5, 8.5), 'red',
             rotation={'origin': [11.75, 2.5, 8], 'axis': 'z', 'angle': angle})]
    return g.model(t, e)


def main():
    save_png(tx.target_disc('#2fb24c'), 'block/target_green')
    save_png(tx.target_disc('#f3c623'), 'block/target_yellow')
    mdir = os.path.join(ASSETS, 'models/block')
    write_json(os.path.join(mdir, 'points_lever_normal.json'), points_lever(False))
    write_json(os.path.join(mdir, 'points_lever_reverse.json'), points_lever(True))
    write_json(os.path.join(ASSETS, 'blockstates/points_lever.json'), facing_variants(
        lambda c: T('points_lever_reverse') if c['powered'] == 'true' else T('points_lever_normal'),
        {'powered': ['false', 'true']}))
    write_json(os.path.join(ASSETS, 'items/points_lever.json'),
               {'model': {'type': 'minecraft:model', 'model': T('points_lever_normal')}})

    merge_json(os.path.join(ASSETS, 'lang/en_us.json'), {
        'block.zacs_ironhorse.points_lever': 'Points Lever',
        'hud.zacs_ironhorse.signal_hold': 'Held at red signal',
        'hud.zacs_ironhorse.auto_running': 'Automatic',
        'hud.zacs_ironhorse.auto_waiting': 'Automatic: departing in %ss',
        'message.zacs_ironhorse.auto_on': 'Automatic running on: stops at stations, obeys signals, reverses at buffer stops.',
        'message.zacs_ironhorse.auto_off': 'Automatic running off.',
        'message.zacs_ironhorse.auto_takeover': 'You have the controls: automatic running off.',
    })

    write_json(os.path.join(DATA, NS, 'recipe/points_lever.json'), {
        'type': 'minecraft:crafting_shaped', 'category': 'redstone',
        'key': {'D': 'minecraft:lime_dye', 'L': 'minecraft:lever', 'I': 'minecraft:iron_ingot'},
        'pattern': ['D', 'L', 'I'],
        'result': {'id': f'{NS}:points_lever'},
    })
    write_json(os.path.join(DATA, NS, 'loot_table/blocks/points_lever.json'), {
        'type': 'minecraft:block',
        'pools': [{
            'condition': {'type': 'minecraft:survives_explosion'},
            'entries': [{'type': 'minecraft:item', 'name': f'{NS}:points_lever'}],
            'rolls': 1,
        }],
    })
    merge_json(os.path.join(DATA, 'minecraft/tags/block/mineable/pickaxe.json'), {'values': [f'{NS}:points_lever']})
    print('round 3 assets written')


if __name__ == '__main__':
    main()
