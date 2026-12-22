"""1.5.0: villagers and pets in coaches, a wait time on each station stop board, and speed and the
next station on the driver's HUD, and a controls hint the first few times you board an engine. Run after v14.py (and before guide.py)."""
from generate import ASSETS
from expansion import merge_json
import os


def main():
    merge_json(os.path.join(ASSETS, 'lang/en_us.json'), {
        'message.zacs_ironhorse.stop_board_wait': 'Automatic trains wait %s seconds here.',
        'message.zacs_ironhorse.passenger_off': 'Your passenger gets off.',
        'hud.zacs_ironhorse.speed': '%s mph',
        'hud.zacs_ironhorse.station_next': 'Next: %s',
        'hud.zacs_ironhorse.station_here': 'At %s',
        'message.zacs_ironhorse.cab_hint': 'Driving: %s / %s throttle, %s %s, %s get off. Use a clock on the engine to make it run itself. More in your Railway Guide.',
        'message.zacs_ironhorse.cab_hint_whistle': 'whistle',
        'message.zacs_ironhorse.cab_hint_horn': 'horn',
    })
    print('1.5.0 assets written')


if __name__ == '__main__':
    main()
