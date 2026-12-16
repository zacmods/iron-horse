"""1.4.0: one-way station stop boards, LATE on the departure board, Coal Wagon as tender, goods
chute settings messages. Run after station.py (and before guide.py)."""
import copy
import json
import os

from generate import NS, ASSETS, write_json, save_png, facing_variants
from expansion import merge_json
from structures import text_image, FONT5, board_panel

T = lambda name: f'{NS}:block/{name}'


def main():
    mdir = os.path.join(ASSETS, 'models/block')
    bs = os.path.join(ASSETS, 'blockstates')

    # One-way stop boards: the board reads STOP (or GO) on the front only; its back is plain.
    with open(os.path.join(mdir, 'station_stop_board_base.json')) as f:
        base = json.load(f)
    one_way = copy.deepcopy(base)
    for element in one_way['elements']:
        if element['faces'].get('north', {}).get('texture') == '#board':
            element['faces']['south']['texture'] = '#black'
            element['faces']['south'].pop('uv', None)
    write_json(os.path.join(mdir, 'station_stop_board_one_way_base.json'), one_way)
    for word in ('stop', 'go'):
        write_json(os.path.join(mdir, f'station_stop_board_{word}_one_way.json'),
                   {'parent': T('station_stop_board_one_way_base'), 'textures': {'board': T(f'{word}_board')}})
    write_json(os.path.join(bs, 'station_stop_board.json'), facing_variants(
        lambda c: T('station_stop_board_' + ('go' if c['powered'] == 'true' else 'stop') + ('_one_way' if c['one_way'] == 'true' else '')),
        {'powered': ['false', 'true'], 'one_way': ['false', 'true']}))

    # Departure board: LATE when an automatic train nearby has run out of fuel.
    FONT5.setdefault('L', ['X....', 'X....', 'X....', 'X....', 'X....', 'X....', 'XXXXX'])
    save_png(text_image('LATE', FONT5, 32, '#ff5a3c', 6), 'block/board_status_4')
    write_json(os.path.join(mdir, 'departure_board_status_4.json'),
               board_panel('board_status_4', (1, 7.5, 6.9), (9, 12.5, 7), [0, 0, 16, 10]))
    path = os.path.join(bs, 'departure_board.json')
    with open(path) as f:
        board = json.load(f)
    parts = board['multipart']
    added = []
    for part in parts:
        if part['apply']['model'] == T('departure_board_status_3'):
            late = copy.deepcopy(part)
            late['when']['status'] = '4'
            late['apply']['model'] = T('departure_board_status_4')
            added.append(late)
    if not any(p['apply']['model'] == T('departure_board_status_4') for p in parts):
        parts.extend(added)
    write_json(path, board)

    merge_json(os.path.join(ASSETS, 'lang/en_us.json'), {
        'message.zacs_ironhorse.loader_filter': 'This chute now moves only %s.',
        'message.zacs_ironhorse.loader_everything': 'This chute now moves everything.',
        'message.zacs_ironhorse.loader_hold_full': 'Automatic trains now wait here until the wagon is full.',
        'message.zacs_ironhorse.loader_hold_empty': 'Automatic trains now wait here until the wagon is empty.',
        'message.zacs_ironhorse.loader_no_hold': 'Automatic trains now leave once the goods stop moving.',
        'message.zacs_ironhorse.stop_board_one_way': 'One way: only trains heading %s stop here.',
        'message.zacs_ironhorse.stop_board_both_ways': 'Both ways: trains stop here whichever way they are going.',
        'direction.zacs_ironhorse.north': 'north',
        'direction.zacs_ironhorse.south': 'south',
        'direction.zacs_ironhorse.east': 'east',
        'direction.zacs_ironhorse.west': 'west',
    })
    print('1.4.0 assets written')


if __name__ == '__main__':
    main()
