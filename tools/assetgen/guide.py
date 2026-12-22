"""Writes the Iron Horse Railway Guide: lays the text out into written-book pages (by Minecraft's
font widths), builds the contents page, and writes the pages to the language file, the recipe
for a new copy, and the page count into GuideBook.java. Run after rolling_stock.py."""
import json
import os
import re
import sys

from generate import NS, ASSETS, DATA, write_json
from expansion import merge_json

ROOT = sys.argv[1]
TITLE = 'Iron Horse Railway Guide'
PAGE_WIDTH = 112      # pixels; the real limit is 114, a little slack for safety
PAGE_LINES = 14

# Pixel advance of each character in Minecraft's default font (most are 6).
NARROW = {'i': 2, '.': 2, ',': 2, ':': 2, ';': 2, '!': 2, "'": 2, '|': 2, 'l': 3, '`': 3,
          't': 4, 'I': 4, ' ': 4, '"': 4, '(': 4, ')': 4, '[': 4, ']': 4, '{': 4, '}': 4, '*': 4,
          'f': 5, 'k': 5, '<': 5, '>': 5, '@': 7, '~': 7}


def width(text):
    """Pixel width of a line, following § formatting codes (bold adds a pixel a character)."""
    w, bold, i = 0, False, 0
    while i < len(text):
        c = text[i]
        if c == '§' and i + 1 < len(text):
            code = text[i + 1]
            bold = code == 'l' or (bold and code not in 'r0123456789abcdef')
            i += 2
            continue
        w += NARROW.get(c, 6) + (1 if bold else 0)
        i += 1
    return w


def active_format(text, start=''):
    """The § codes still in force at the end of the text."""
    state = start
    for code in re.findall('§(.)', text):
        state = '' if code == 'r' else ('§' + code if code in '0123456789abcdef' else state + '§' + code)
    return state


def wrap(paragraph):
    """Splits a paragraph into lines no wider than a page, at spaces. Bold carried over a line
    break is measured as bold."""
    lines, line, carried = [], '', ''
    for word in paragraph.split(' '):
        trial = word if not line else line + ' ' + word
        if width(carried + trial) <= PAGE_WIDTH:
            line = trial
        else:
            lines.append(line)
            carried = active_format(line, carried)
            line = word
    lines.append(line)
    return lines


H = '§4§l'   # heading: dark red, bold
B = '§l'     # bold
# Back to plain black text. (A reset, §r, would turn book text white.)
R = '§0'

SECTIONS = [
    ('Getting started', [
        'Lay a line of rails. Place a ' + B + 'Steam Locomotive' + R + ' on them like a minecart, right-click it with coal, then climb aboard.',
        B + 'W' + R + ' opens the throttle a notch at a time, ' + B + 'S' + R + ' closes it. ' + B + 'Space' + R + ' blows the whistle and ' + B + 'Shift' + R + ' gets off.',
        'Get off and the throttle closes by itself, like a dead man\'s switch.',
    ]),
    ('Driving', [
        'The throttle has 5 forward and 3 reverse notches. Each notch is a set speed: the engine speeds up to it and holds it there.',
        'To brake, pull the throttle back towards the other direction.',
        'The front of the engine is the way you first looked along the track. To turn it round, stop, sneak and right-click it with an empty hand.',
        'Mobs on the line are thrown aside and hurt. Players and tame pets only get a shove.',
        'Your screen shows your speed in miles an hour, and the next station ahead, or the station you are standing at.',
        'At night and in tunnels the headlamp comes on while someone drives or the engine runs itself. Diesels and electrics light the end that leads.',
    ]),
    ('Fuel and power', [
        B + 'Steam Locomotive:' + R + ' coal, charcoal or coal blocks. One coal is two minutes of work.',
        B + 'Diesel Shunter:' + R + ' anything a furnace burns, worth what a furnace gets from it. Slower than steam, quicker off the mark.',
        B + 'Electric Locomotive:' + R + ' no fuel. It charges on a powered rail that is switched on. A few powered rails at a station make a charging point.',
        B + 'Tender:' + R + ' couple a ' + B + 'Coal Wagon' + R + ' (or a chest or hopper minecart) right behind the engine and fill it with fuel. The engine takes fuel from it as it needs it. Goods wagons are left alone.',
        'Your screen shows the fuel or charge left while you drive.',
    ]),
    ('Making up a train', [
        'Use the ' + B + 'Train Coupler' + R + ' on one cart, then on the next. Start with the engine and work back car by car.',
        'Any minecart can join a train: chest, hopper and TNT minecarts too.',
        'Sneak and use the coupler on a cart to uncouple it.',
        'Each car follows the path of the car in front, round curves and when the engine pushes.',
    ]),
    ('Rolling stock', [
        B + 'Passenger Coach,' + R + ' ' + B + 'Dining Car,' + R + ' ' + B + 'Sleeping Car' + R + ' and ' + B + 'Observation Car:' + R + ' right-click to ride. The observation car goes at the back.',
        B + 'Caboose:' + R + ' a brake van for the end of the train.',
        B + 'Villagers and pets' + R + ' ride in coaches and the caboose, one to a car. A villager who walks into an empty coach gets in. A tame pet follows you aboard when you ride the train.',
        'Leading an animal on a lead? Right-click an empty coach and it gets in; you get the lead back. Sneak and right-click the coach with an empty hand to let it off.',
        B + 'Coal Wagon:' + R + ' the tender, with 9 slots. Right-click to open it. A coaling stage fills it too.',
        B + 'Log Wagon:' + R + ' a wagon with a load you can see.',
        'Freight wagons and engines have their own pages.',
    ]),
    ('Freight', [
        B + 'Open Goods Wagon,' + R + ' ' + B + 'Box Van,' + R + ' ' + B + 'Mail Van' + R + ' (27 stacks each) and ' + B + 'Container Flat' + R + ' (36) hold goods. Right-click to open one. Hoppers work with them.',
        'The load shows: crates pile up, containers appear, and van doors open while one is worked.',
        B + 'Goods Loader:' + R + ' place it beside the track while looking at the rails, with a chest behind it. It fills the stopped wagon under its chute.',
        B + 'Goods Unloader:' + R + ' empties the stopped wagon into the chest behind it, or under it.',
        'Redstone pauses them. A comparator next to one reads how full the wagon is.',
    ]),
    ('Loading trains', [
        'Right-click a loader or unloader with an item and it moves only that item, shown above it. Right-click it with an empty hand and it moves everything again.',
        'An automatic train with more goods wagons than chutes edges forward one wagon at a time, so one loader can fill a whole train.',
        'It leaves once the goods stop coming. Sneak-click a loader and trains wait there until the wagon is full. Sneak-click an unloader and they wait until it is empty.',
    ]),
    ('Running itself', [
        'Right-click an engine with a ' + B + 'clock' + R + ' and it runs on its own, the way you are looking.',
        'It stops at each station stop board for as long as the board says (8 seconds unless you change it) and waits at red signals. At a buffer stop it waits, then heads back.',
        'It also waits while it is loaded, unloaded, fuelled or watered.',
        'Clock it again to stop it. If you are riding it, press W or S to take over.',
        'A train running on its own keeps the land round it loaded, so it carries on while you are far away. To stop that, turn off the ' + B + 'Trains keep chunks loaded' + R + ' game rule.',
    ]),
    ('Signals and points', [
        B + 'Railway Signal:' + R + ' red unless powered, or cleared from a lever frame. A train stops at a red signal facing it and goes when it turns green. Wire it to a lever, button or detector rail.',
        'Signals facing away from a train are ignored, so put one on each side for each direction.',
        B + 'Points Lever:' + R + ' put it next to a junction rail and pull it to switch the route. Green disc: main line. Yellow: branch.',
        B + 'Buffer Stop:' + R + ' a proper end to the line.',
        B + 'Whistle Post:' + R + ' engines whistle as they pass it.',
        B + 'Crossing Signal' + R + ' and ' + B + 'Crossing Gate:' + R + ' wire them to a detector rail. The lamps flash, the bell rings and the arm comes down.',
    ]),
    ('Lineside', [
        B + 'Telegraph Pole:' + R + ' stack as many as you like and cap them with a ' + B + 'Telegraph Pole Top.' + R + ' Wires string themselves to the next pole top along the line, up to 12 blocks away and 3 up or down.',
        'A pole top lines up with one already in range. Otherwise the line runs the way you look.',
        B + 'Mile Post:' + R + ' right-click to count its number up, sneak-click to count down (0 to 99).',
        B + 'Gradient Post:' + R + ' right-click an arm to change it: L for level, or 1 in 50, 100, 200 or 330, up or down. Sneak-click to go back.',
        B + 'Lineside Fence:' + R + ' joins up like a fence and keeps mobs off the line.',
    ]),
    ('Signal box', [
        'Build the box from any blocks. Put a ' + B + 'Signal Box Nameboard' + R + ' on the front wall.',
        B + 'Lever Frame:' + R + ' four levers, numbered 1 to 4 from the left. Each can work a railway signal or a points lever up to 64 blocks away, with no redstone to run.',
        'To link a lever, click it with the ' + B + 'Train Coupler,' + R + ' then click the signal or points lever. Sneak-click the lever with the coupler to unlink it.',
        'Pull a lever (right-click) to clear its signal or switch its points. Pull it back to put them back. Red levers are usually signals and blue ones points, but any lever works either.',
    ]),
    ('Station dressing', [
        B + 'Station Name Sign:' + R + ' a board three blocks wide. Rename it in an anvil before you place it, or click it with a named name tag, and it shows that name on both sides.',
        B + 'Platform Canopy:' + R + ' squares of roof that join up, with a valance round the open edges. Hold it up with ' + B + 'Canopy Columns.' + R,
        B + 'Ticket Office Window:' + R + ' hang it on a wall. Hand it a piece of paper and get a ticket to the nearest station.',
        B + 'Luggage Trolley:' + R + ' holds 9 stacks. ' + B + 'Milk Churns:' + R + ' place up to 4 in one spot.',
    ]),
    ('Stations', [
        B + 'Station Stop Board:' + R + ' trains on the track beside it stop with a chime. Power it to wave trains through. Sneak-click it to make it one-way: only trains going the way you look stop.',
        'Right-click a stop board with an empty hand to set how long automatic trains wait there: 5, 8, 10, 15, 20, 30, 45 or 60 seconds.',
        B + 'Departure Board:' + R + ' shows the next train. See Gadgets.',
        B + 'Platform Edge,' + R + ' ' + B + 'Platform Lamp,' + R + ' ' + B + 'Platform Bench' + R + ' and ' + B + 'Station Clock' + R + ' finish off a platform.',
    ]),
    ('Structures', [
        B + 'Water Tower:' + R + ' two blocks tall. Place it beside the line while looking at the rails. A steam engine stopping under the spout takes water.',
        B + 'Coaling Stage:' + R + ' put a chest of fuel behind it. A steam or diesel engine stopped under its chute is fuelled from it. A comparator reads the engine\'s fuel.',
        B + 'Tunnel Portal:' + R + ' place it in the block just above the rail where your tunnel starts, facing out. Trains pass through it.',
        B + 'Girder Bridge:' + R + ' place it looking along the line and lay rails on top. ' + B + 'Bridge Piers' + R + ' hold it up.',
    ]),
    ('Gadgets', [
        B + 'Departure Board:' + R + ' put it on the platform. It shows DUE with the seconds until a train arrives, HERE while one stands at the platform, and GONE when it has left. LATE means an automatic train nearby has run out of fuel.',
        'A comparator reads it: 15 for HERE, 10 for DUE, 5 for GONE. It can work crossing gates for you.',
        B + 'Turntable:' + R + ' lay a straight rail on it and stop an engine there. Right-click it, or power it, to turn rail and engine a quarter turn. Sneak to turn it back. Twice turns the engine round. Uncouple first.',
    ]),
    ('Paint', [
        'Right-click an engine or coach with any dye to paint it that colour. A water bucket washes the paint off.',
        'Goods wagons keep their working colours.',
    ]),
    ('Recipes 1', [
        B + 'Steam Locomotive:' + R + ' furnace minecart, 3 iron ingots, 3 iron blocks.',
        B + 'Diesel Shunter:' + R + ' minecart, furnace, 2 pistons, 5 iron ingots.',
        B + 'Electric Locomotive:' + R + ' minecart, lightning rod, copper block, 2 redstone, 4 iron ingots.',
        B + 'Train Coupler:' + R + ' iron chain and iron ingot.',
        B + 'Passenger Coach:' + R + ' minecart, 3 iron ingots, 2 planks.',
        B + 'Dining, Sleeping' + R + ' and ' + B + 'Observation Car:' + R + ' passenger coach and a smoker, a bed or a spyglass.',
    ]),
    ('Recipes 2', [
        B + 'Caboose:' + R + ' minecart, 2 red dye, iron ingot, 2 planks.',
        B + 'Coal Wagon:' + R + ' minecart, coal block, 5 iron ingots.',
        B + 'Log Wagon:' + R + ' minecart, 3 logs, 2 iron ingots.',
        B + 'Open Goods Wagon:' + R + ' minecart, chest, 2 planks, 2 iron ingots.',
        B + 'Box Van:' + R + ' minecart, chest, 5 planks, 2 iron ingots.',
        B + 'Mail Van:' + R + ' box van, paper and red dye.',
        B + 'Container Flat:' + R + ' minecart, 2 chests, 3 iron ingots.',
    ]),
    ('Recipes 3', [
        B + 'Goods Loader:' + R + ' hopper, yellow dye, 4 iron ingots.',
        B + 'Goods Unloader:' + R + ' hopper, blue dye, 4 iron ingots.',
        B + 'Coaling Stage:' + R + ' hopper, coal block, 2 planks, 2 iron ingots.',
        B + 'Water Tower:' + R + ' cauldron, 2 planks, 4 sticks.',
        B + 'Tunnel Portal:' + R + ' 5 stone bricks in an arch.',
        B + 'Girder Bridge:' + R + ' 5 iron ingots make 4.',
        B + 'Bridge Pier:' + R + ' 3 stone bricks in a column make 3.',
    ]),
    ('Recipes 4', [
        B + 'Departure Board:' + R + ' 3 iron ingots, 2 glowstone dust, a comparator.',
        B + 'Turntable:' + R + ' 3 rails, a piston, 2 smooth stone.',
        B + 'Railway Signal:' + R + ' red and lime stained glass, redstone torch, 2 iron ingots.',
        B + 'Points Lever:' + R + ' lime dye, lever, iron ingot.',
        B + 'Station Stop Board:' + R + ' 2 red concrete, white dye, 2 sticks.',
        B + 'Whistle Post:' + R + ' 2 white concrete, black dye, 2 sticks.',
    ]),
    ('Recipes 5', [
        B + 'Buffer Stop:' + R + ' 3 red concrete, 2 iron ingots, 3 logs.',
        B + 'Crossing Signal:' + R + ' 2 white concrete, 2 redstone lamps, 2 iron ingots.',
        B + 'Crossing Gate:' + R + ' 2 red concrete, white concrete, 2 iron ingots.',
        B + 'Platform Edge:' + R + ' 3 yellow dye, 6 smooth stone (makes 6).',
        B + 'Platform Lamp,' + R + ' ' + B + 'Bench' + R + ' and ' + B + 'Clock:' + R + ' lantern on iron bars, wooden slabs and iron nuggets, clock on an iron ingot.',
        'Lost this guide? A book and a rail make a new one.',
    ]),
    ('Recipes 6', [
        B + 'Telegraph Pole:' + R + ' 3 logs in a column make 3.',
        B + 'Telegraph Pole Top:' + R + ' telegraph pole, stick, 4 iron nuggets.',
        B + 'Mile Post:' + R + ' white dye, iron ingot, stick.',
        B + 'Gradient Post:' + R + ' 2 iron ingots, white dye, stick.',
        B + 'Lineside Fence:' + R + ' 4 smooth stone, 2 string (makes 6).',
        B + 'Lever Frame:' + R + ' 3 levers, 2 iron ingots, redstone.',
        B + 'Signal Box Nameboard:' + R + ' 3 planks, red dye.',
    ]),
    ('Recipes 7', [
        B + 'Station Name Sign:' + R + ' 2 iron ingots, a sign, blue dye.',
        B + 'Platform Canopy:' + R + ' 3 wooden slabs, 2 iron ingots (makes 4).',
        B + 'Canopy Column:' + R + ' 2 iron ingots, green dye (makes 2).',
        B + 'Ticket Office Window:' + R + ' sign, iron bars, glass pane in a column.',
        B + 'Luggage Trolley:' + R + ' chest, 2 planks, 2 iron nuggets.',
        B + 'Milk Churns:' + R + ' bucket, 2 iron ingots (makes 2).',
    ]),
]

TITLE_PAGE = [
    '', H + '   IRON HORSE' + R, B + '   Railway Guide' + R, '',
] + wrap('Everything you need to run your own railway: engines, coaches, freight, signals and stations.') + [
    '', ] + wrap('Turn the page for the contents.')


def heading_name(name):
    return 'Recipes' if name.startswith('Recipes') else name


def paginate():
    """Pages as lists of lines. Every section starts a new page; paragraphs that don't fit run
    on to the next page."""
    pages, starts = [], {}
    for name, paragraphs in SECTIONS:
        title = heading_name(name)
        page = [H + title + R] if title not in starts else []
        starts.setdefault(title, None)
        first_page_of_section = len(pages)
        for k, paragraph in enumerate(paragraphs):
            lines = wrap(paragraph)
            gap = [''] if page and not (len(page) == 1 and page[0].startswith(H)) else []
            if len(page) + len(gap) + len(lines) > PAGE_LINES:
                room = PAGE_LINES - len(page) - len(gap)
                if len(lines) > PAGE_LINES - 1 or (len(lines) >= 5 and room >= 3 and len(lines) - room >= 2):
                    take = PAGE_LINES - len(page) - len(gap)
                    page += gap + lines[:take]
                    lines = lines[take:]
                    gap = []
                pages.append(page)
                page = []
                gap = []
            page += gap + lines
        pages.append(page)
        if starts[title] is None:
            starts[title] = first_page_of_section
    return pages, starts


def main():
    body, starts = paginate()
    # page 1: title; page 2 (and 3 if needed): contents; then the body
    contents_entries = list(dict.fromkeys(heading_name(n) for n, _ in SECTIONS))
    contents_pages = 1 if len(contents_entries) + 1 <= PAGE_LINES else 2
    offset = 1 + contents_pages
    contents_lines = [H + 'Contents' + R]
    for name in contents_entries:
        number = starts[name] + offset + 1
        contents_lines.append(f'{number:>2}  {name}' if number >= 10 else f' {number}   {name}')
    contents = [contents_lines[i:i + PAGE_LINES] for i in range(0, len(contents_lines), PAGE_LINES)]
    assert len(contents) == contents_pages, (len(contents), contents_pages)
    pages = [TITLE_PAGE] + contents + body
    for n, page in enumerate(pages, 1):
        assert len(page) <= PAGE_LINES, (n, page)
        carried = ''
        for line in page:
            assert width(carried + line) <= PAGE_WIDTH + 2, (n, line, width(carried + line))
            carried = active_format(line, carried)

    lang = {f'book.{NS}.guide.{n}': '\n'.join(page) for n, page in enumerate(pages, 1)}
    lang[f'message.{NS}.guide_given'] = 'You have been given the Iron Horse Railway Guide. Read it to get your railway going!'
    path = os.path.join(ASSETS, 'lang/en_us.json')
    with open(path) as f:
        data = json.load(f)
    for key in [k for k in data if k.startswith(f'book.{NS}.guide.')]:
        del data[key]
    data.update(lang)
    write_json(path, data)

    write_json(os.path.join(DATA, NS, 'recipe/railway_guide.json'), {
        'type': 'minecraft:crafting_shapeless', 'category': 'misc',
        'ingredients': ['minecraft:book', 'minecraft:rail'],
        'result': {'id': 'minecraft:written_book', 'components': {'minecraft:written_book_content': {
            'title': TITLE, 'author': 'Iron Horse', 'resolved': True,
            'pages': [{'translate': f'book.{NS}.guide.{n}'} for n in range(1, len(pages) + 1)]}}},
    })

    java = os.path.join(ROOT, 'common/src/main/java/com/zacmods/ironhorse/train/GuideBook.java')
    src = open(java).read()
    src = re.sub(r'public static final int PAGE_COUNT = \d+;', f'public static final int PAGE_COUNT = {len(pages)};', src)
    open(java, 'w').write(src)
    print(f'guide: {len(pages)} pages')
    return pages


if __name__ == '__main__':
    pages = main()
    if '--show' in sys.argv:
        for n, page in enumerate(pages, 1):
            print(f'--- page {n}')
            for line in page:
                print(re.sub('§.', '', line))
