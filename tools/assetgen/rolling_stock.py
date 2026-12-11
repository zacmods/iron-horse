"""Round 5: diesel shunter, electric locomotive, dining / sleeping / observation cars, mail van,
and painted (dyed) variants of every engine and coach. Run after freight.py."""
import json
import os

import generate as g
import textures as tx
from generate import NS, ASSETS, DATA, box, write_json, save_png
from expansion import merge_json, chassis
from freight import box_van

T = lambda name: f'{NS}:block/{name}'

# Livery textures that dye recolours, with each one's livery colour.
LIVERIES = {
    'loco_boiler': '#1f3b2b', 'loco_cab': '#1f3b2b',
    'diesel_hood': '#2b4f7c', 'diesel_cab': '#2b4f7c',
    'electric_side': '#8a2b2b', 'electric_end': '#8a2b2b',
    'coach_side': '#6e1a26', 'caboose_side': '#a8322d',
    'dining_side': '#5a3a22', 'sleeper_side': '#1f2b4f', 'observation_side': '#2c5a5a',
}

PAINTABLE = ['locomotive_body', 'locomotive_cab_view', 'diesel_shunter_body', 'diesel_shunter_cab_view',
             'electric_locomotive_body', 'electric_locomotive_cab_view', 'passenger_coach_body',
             'caboose_body', 'dining_car_body', 'sleeping_car_body', 'observation_car_body']


def bogie_wheels(e, axles, tex='wheel', top=5, bottom=-3):
    for (x0, x1, outer) in ((-3.5, -2.5, 'west'), (18.5, 19.5, 'east')):
        for (z0, z1) in axles:
            e.append(box((x0, bottom, z0), (x1, top, z1), 'dark', {outer: tex}, full_uv=(outer,)))


def buffers(e, beam='red'):
    for z0, z1 in ((22, 23.5), (-7.5, -6)):
        e.append(box((-2, 3, z0), (18, 7, z1), beam))
    for x0 in (1, 12):
        e.append(box((x0, 4, 23.5), (x0 + 3, 6.5, 25), 'iron'))
        e.append(box((x0, 4, -9), (x0 + 3, 6.5, -7.5), 'iron'))


# ------------------------------------------------------------------ diesel shunter (front is +Z)

def diesel_shunter(cab_view=False):
    """Long hood in front, cab in the middle (where the driver sits), short hood behind."""
    t = {'particle': T('diesel_hood'), 'hood': T('diesel_hood'), 'cab': T('diesel_cab'),
         'grille': T('diesel_grille'), 'stripes': T('loader_stripes'), 'iron': T('loco_iron'),
         'dark': T('loco_dark'), 'wheel': T('loco_wheel'), 'lamp': T('loco_lamp'), 'roof': T('loco_roof'),
         'brass': T('loco_brass')}
    e = [box((-1, 3, -6), (17, 6, 22), 'iron')]
    buffers(e, 'stripes')
    # long hood with radiator grille, headlamp, and (outside the cab view) the exhaust stack
    e.append(box((3, 6, 14), (13, 17, 21.5), 'hood', {'south': 'grille'}, full_uv=('south',)))
    e.append(box((6.5, 12.5, 21.5), (9.5, 15.5, 22.3), 'dark', {'south': 'lamp'}, full_uv=('south',), shade=False))
    if not cab_view:
        e.append(box((7, 17, 17), (9, 20.5, 19), 'dark'))
    # short hood behind
    e.append(box((3, 6, -6), (13, 14, 1), 'hood', {'north': 'grille'}, full_uv=('north',)))
    e.append(box((6.5, 10, -6.8), (9.5, 13, -6), 'dark', {'north': 'lamp'}, full_uv=('north',), shade=False))
    # cab (z 1..14), floor and roof
    e.append(box((1, 6, 1), (15, 7, 14), 'iron'))
    top = 16 if cab_view else 27
    for x0 in (0, 15):
        e.append(box((x0, 6, 1), (x0 + 1, top, 14), 'cab', full_uv=('east', 'west')))
    if cab_view:
        # corner pillars, so the driver can see out over the hoods
        for x0 in (0, 15):
            for z0 in (1, 13):
                e.append(box((x0, 16, z0), (x0 + 1, 27, z0 + 1), 'iron'))
    else:
        e.append(box((1, 17, 13), (15, 27, 14), 'cab', full_uv=('north', 'south')))
        e.append(box((1, 14, 1), (15, 27, 2), 'cab', full_uv=('north', 'south')))
    e.append(box((-0.5, 27, 0.5), (16.5, 28, 14.5), 'roof'))
    # three axles with coupling rods
    bogie_wheels(e, ((-4, 2), (5, 11), (14, 20)), top=5, bottom=-3)
    for x0, x1 in ((-3.8, -3.5), (19.5, 19.8)):
        e.append(box((x0, 0, -2), (x1, 1.2, 18), 'brass'))
    return g.model(t, e)


# ------------------------------------------------------------------ electric locomotive (box cab, both ends alike)

def electric_locomotive(cab_view=False):
    t = {'particle': T('electric_side'), 'side': T('electric_side'), 'end': T('electric_end'),
         'iron': T('loco_iron'), 'dark': T('loco_dark'), 'wheel': T('loco_wheel'), 'lamp': T('loco_lamp'),
         'roof': T('loco_roof'), 'red': T('loco_red')}
    e = [box((-1, 3, -6), (17, 6, 22), 'iron')]
    buffers(e)
    if cab_view:
        # the body below the driver's eye line, pillars and the ends' lower half
        e.append(box((0, 6, -6), (16, 16, 22), 'side', {'north': 'end', 'south': 'end'}, full_uv=('north', 'south')))
        for x0 in (0, 15):
            for z0 in (-6, 21):
                e.append(box((x0, 16, z0), (x0 + 1, 24, z0 + 1), 'dark'))
    else:
        e.append(box((0, 6, -6), (16, 24, 22), 'side', {'north': 'end', 'south': 'end'},
                     full_uv=('north', 'south', 'east', 'west')))
    for z0, z1 in ((22, 22.6), (-6.6, -6)):
        for x0 in (2, 12):
            e.append(box((x0, 8, z0), (x0 + 2, 10, z1), 'dark', {'south': 'lamp', 'north': 'lamp'}, shade=False))
    e.append(box((-0.5, 24, -6.5), (16.5, 25, 22.5), 'roof'))
    e.append(box((3, 25, -1), (13, 26, 3), 'dark'))      # roof equipment
    e.append(box((3, 25, 13), (13, 26, 17), 'dark'))
    # pantograph: insulators, two arms meeting at the contact bar
    for x0 in (4, 11):
        e.append(box((x0, 25, 3.5), (x0 + 1, 27, 4.5), 'iron'))
        e.append(box((x0, 25, 11.5), (x0 + 1, 27, 12.5), 'iron'))
    e.append(box((7.5, 26.5, 4), (8.5, 27.5, 12), 'dark', rotation={'origin': [8, 27, 4], 'axis': 'x', 'angle': -45}))
    e.append(box((7.5, 26.5, 4), (8.5, 27.5, 12), 'dark', rotation={'origin': [8, 27, 12], 'axis': 'x', 'angle': 45}))
    e.append(box((3, 31, 7.5), (13, 32, 8.5), 'iron'))
    # two bogies of two axles
    bogie_wheels(e, ((-5, 0), (1, 6), (10, 15), (16, 21)), top=4, bottom=-3)
    return g.model(t, e)


# ------------------------------------------------------------------ coaches (open sided, like the passenger coach)

def _coach_shell(t, side, wall_top=15, posts=(-6, 2.5, 12.5, 21), roof_y=29):
    e = chassis(t, ((-5, 0), (0.5, 5.5), (10.5, 15.5), (16, 21)))
    e.append(box((0, 6, -6), (16, 7, 22), 'planks'))
    e += [box((0, 7, -6), (1, wall_top, 22), side), box((15, 7, -6), (16, wall_top, 22), side),
          box((1, 7, -6), (15, wall_top, -5), side), box((1, 7, 21), (15, wall_top, 22), side)]
    for x in (0, 15):
        for z in posts:
            e.append(box((x, wall_top, z), (x + 1, roof_y, z + 1), 'iron'))
    e.append(box((-1, roof_y, -7), (17, roof_y + 1, 23), 'roof'))
    return e


def dining_car():
    t = {'particle': T('dining_side'), 'side': T('dining_side'), 'roof': T('loco_roof'),
         'planks': 'minecraft:block/spruce_planks', 'cloth': 'minecraft:block/white_wool',
         'lamp': T('lamp_warm'), 'chair': 'minecraft:block/dark_oak_planks'}
    e = _coach_shell(t, 'side')
    e.append(box((3, 30, -6), (13, 31.5, 22), 'roof'))
    e.append(box((11.5, 30, 17), (13, 32, 18.5), 'dark'))        # kitchen stove pipe
    # a table for two by each window at both ends, chairs either side; the middle stays free
    for x0, x1 in ((1, 6), (10, 15)):
        for zc in (-1.5, 17.5):
            e.append(box((x0, 11, zc - 2), (x1, 11.8, zc + 2), 'cloth'))
            e.append(box(((x0 + x1) / 2 - 0.5, 7, zc - 0.5), ((x0 + x1) / 2 + 0.5, 11, zc + 0.5), 'chair'))
            for dz in (-3.5, 2.5):
                e.append(box((x0 + 0.5, 7, zc + dz), (x1 - 0.5, 9.5, zc + dz + 1), 'chair'))
                back = zc + dz + (0 if dz < 0 else 0.6)
                e.append(box((x0 + 0.5, 9.5, back), (x1 - 0.5, 14, back + 0.4), 'chair'))
    for zc in (-1.5, 17.5):                                       # lamps over the tables
        for xc in (3.5, 12.5):
            e.append(box((xc - 0.25, 26, zc - 0.25), (xc + 0.25, 29, zc + 0.25), 'dark'))
            e.append(box((xc - 1.25, 24, zc - 1.25), (xc + 1.25, 26, zc + 1.25), 'lamp', shade=False))
    return g.model(t, e)


def sleeping_car():
    t = {'particle': T('sleeper_side'), 'side': T('sleeper_side'), 'roof': T('loco_roof'),
         'planks': 'minecraft:block/spruce_planks', 'blanket': 'minecraft:block/red_wool',
         'pillow': 'minecraft:block/white_wool'}
    e = _coach_shell(t, 'side', posts=(-6, -1, 4, 11, 16, 21))
    # upper band above the windows
    e += [box((0, 23, -6), (1, 29, 22), 'side'), box((15, 23, -6), (16, 29, 22), 'side'),
          box((1, 7, -6), (15, 29, -5), 'side'), box((1, 7, 21), (15, 29, 22), 'side')]
    e.append(box((3, 30, -6), (13, 31, 22), 'roof'))
    # two-tier bunks along one side at the back and the other side at the front
    for (x0, x1, z0, z1) in ((1, 6, -5, 6), (10, 15, 10, 21)):
        for y in (8, 17):
            e.append(box((x0, y, z0), (x1, y + 1.5, z1), 'planks'))
            e.append(box((x0, y + 1.5, z0), (x1, y + 2.5, z1), 'blanket'))
            pz = (z0, z0 + 2.5) if z0 < 0 else (z1 - 2.5, z1)
            e.append(box((x0 + 0.5, y + 2.5, pz[0]), (x1 - 0.5, y + 3.3, pz[1]), 'pillow'))
        e.append(box((x0, 7, z0 if z0 < 0 else z1 - 1), (x0 + 1, 23, (z0 + 1) if z0 < 0 else z1), 'planks'))
    return g.model(t, e)


def observation_car():
    t = {'particle': T('observation_side'), 'side': T('observation_side'), 'roof': T('loco_roof'),
         'planks': 'minecraft:block/spruce_planks', 'glass': T('lamp_glass'),
         'chair': 'minecraft:block/green_wool', 'brass': T('loco_brass'), 'lamp': T('lamp_red_on')}
    e = chassis(t, ((-5, 0), (0.5, 5.5), (10.5, 15.5), (16, 21)))
    e.append(box((0, 6, -6), (16, 7, 22), 'planks'))
    # saloon (z 0..22) with low sides; open balcony behind it (z -6..0) with a brass railing
    e += [box((0, 7, 0), (1, 15, 22), 'side'), box((15, 7, 0), (16, 15, 22), 'side'),
          box((1, 7, 21), (15, 15, 22), 'side')]
    for x in (0, 15):
        for z in (0, 10.5, 21):
            e.append(box((x, 15, z), (x + 1, 26, z + 1), 'iron'))
    e += [box((0, 13, -6), (16, 14, -5), 'brass'), box((0, 13, -6), (1, 14, 0), 'brass'),
          box((15, 13, -6), (16, 14, 0), 'brass')]
    for x in (0.25, 3.5, 7.5, 11.5, 15):
        e.append(box((x, 7, -6), (x + 0.75, 13, -5.25), 'brass'))
    e.append(box((-1, 26, -7), (17, 27, 23), 'roof'))
    # glazed observation dome over the middle
    e.append(box((2, 27, 3), (14, 31, 15), 'glass', skip=('down',)))
    for x in (2, 13):
        for z in (3, 14):
            e.append(box((x, 27, z), (x + 1, 31.5, z + 1), 'iron'))
    e.append(box((1.5, 31, 2.5), (14.5, 32, 15.5), 'roof'))
    # armchairs facing the balcony, and a tail lamp
    for x0 in (1.5, 10.5):
        for z0 in (2, 15):
            e.append(box((x0, 7, z0), (x0 + 4, 10, z0 + 4), 'chair'))
            e.append(box((x0, 10, z0 + 3), (x0 + 4, 14, z0 + 4), 'chair'))
    e.append(box((7, 14, -6.6), (9, 16, -6), 'dark', {'north': 'lamp'}, full_uv=('north',), shade=False))
    return g.model(t, e)


def mail_van(open_):
    m = box_van(open_)
    swap = {T('van_side'): T('mail_side'), T('van_door'): T('mail_door')}
    m['textures'] = {k: swap.get(v, v) for k, v in m['textures'].items()}
    if open_:
        m['textures']['crate'] = T('sack')       # mail sacks rather than crates
    return m


# ------------------------------------------------------------------ painted variants

def painted(model_json, dye):
    m = json.loads(json.dumps(model_json))
    m['textures'] = {k: (f'{v}_{dye}' if v.startswith(f'{NS}:block/') and v.split('/')[-1] in LIVERIES else v)
                     for k, v in m['textures'].items()}
    return m


def main():
    blocks = {'diesel_hood': tx.diesel_hood(), 'diesel_cab': tx.diesel_cab(), 'diesel_grille': tx.diesel_grille(),
              'electric_side': tx.electric_side(), 'electric_end': tx.electric_end(),
              'dining_side': tx.dining_side(), 'sleeper_side': tx.sleeper_side(),
              'observation_side': tx.observation_side(), 'mail_side': tx.mail_side(), 'mail_door': tx.mail_door(),
              'lamp_warm': tx.lamp_warm()}
    for name, img in blocks.items():
        save_png(img, 'block/' + name)

    tex_dir = os.path.join(ASSETS, 'textures/block')
    from PIL import Image
    for name, livery in LIVERIES.items():
        base = Image.open(os.path.join(tex_dir, name + '.png')).convert('RGBA')
        for dye, colour in tx.DYES:
            save_png(tx.repaint(base, livery, colour), f'block/{name}_{dye}')

    items = {'diesel_shunter': tx.item_diesel_shunter(), 'electric_locomotive': tx.item_electric_locomotive(),
             'dining_car': tx.item_dining_car(), 'sleeping_car': tx.item_sleeping_car(),
             'observation_car': tx.item_observation_car(), 'mail_van': tx.item_mail_van()}
    for name, img in items.items():
        save_png(img, 'item/' + name)
        write_json(os.path.join(ASSETS, 'items', name + '.json'),
                   {'model': {'type': 'minecraft:model', 'model': f'{NS}:item/{name}'}})
        write_json(os.path.join(ASSETS, 'models/item', name + '.json'),
                   {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'{NS}:item/{name}'}})

    mdir = os.path.join(ASSETS, 'models/block')
    bs = os.path.join(ASSETS, 'blockstates')
    new_models = {
        'diesel_shunter_body': diesel_shunter(), 'diesel_shunter_cab_view': diesel_shunter(True),
        'electric_locomotive_body': electric_locomotive(), 'electric_locomotive_cab_view': electric_locomotive(True),
        'dining_car_body': dining_car(), 'sleeping_car_body': sleeping_car(), 'observation_car_body': observation_car(),
        'mail_van_body_closed': mail_van(False), 'mail_van_body_open': mail_van(True),
    }
    for name, m in new_models.items():
        write_json(os.path.join(mdir, name + '.json'), m)
    write_json(os.path.join(bs, 'mail_van_body.json'),
               {'variants': {f'load={n}': {'model': T('mail_van_body_open' if n else 'mail_van_body_closed')} for n in range(5)}})

    for body in PAINTABLE:
        with open(os.path.join(mdir, body + '.json')) as f:
            base_model = json.load(f)
        variants = {'paint=0': {'model': T(body)}}
        for k, (dye, _) in enumerate(tx.DYES):
            write_json(os.path.join(mdir, f'{body}_{dye}.json'), painted(base_model, dye))
            variants[f'paint={k + 1}'] = {'model': T(f'{body}_{dye}')}
        write_json(os.path.join(bs, body + '.json'), {'variants': variants})

    rdir = os.path.join(DATA, NS, 'recipe')
    def shaped(name, pattern, key):
        write_json(os.path.join(rdir, name + '.json'), {
            'type': 'minecraft:crafting_shaped', 'category': 'misc', 'key': key, 'pattern': pattern,
            'result': {'id': f'{NS}:{name}'}})
    def shapeless(name, ingredients):
        write_json(os.path.join(rdir, name + '.json'), {
            'type': 'minecraft:crafting_shapeless', 'category': 'misc', 'ingredients': ingredients,
            'result': {'id': f'{NS}:{name}'}})
    shaped('diesel_shunter', ['III', 'PFP', 'IMI'],
           {'I': 'minecraft:iron_ingot', 'P': 'minecraft:piston', 'F': 'minecraft:furnace', 'M': 'minecraft:minecart'})
    shaped('electric_locomotive', ['ILI', 'RCR', 'IMI'],
           {'I': 'minecraft:iron_ingot', 'L': 'minecraft:lightning_rod', 'R': 'minecraft:redstone',
            'C': 'minecraft:copper_block', 'M': 'minecraft:minecart'})
    shapeless('dining_car', [f'{NS}:passenger_coach', 'minecraft:smoker'])
    shapeless('sleeping_car', [f'{NS}:passenger_coach', '#minecraft:beds'])
    shapeless('observation_car', [f'{NS}:passenger_coach', 'minecraft:spyglass'])
    shapeless('mail_van', [f'{NS}:box_van', 'minecraft:paper', 'minecraft:red_dye'])

    sounds_path = os.path.join(ASSETS, 'sounds.json')
    merge_json(sounds_path, {
        name: {'subtitle': f'subtitles.{NS}.{name}', 'sounds': [f'{NS}:{name}']}
        for name in ('diesel_horn', 'diesel_engine', 'electric_hum')})

    lang = {
        'subtitles.zacs_ironhorse.diesel_horn': 'Diesel horn sounds',
        'subtitles.zacs_ironhorse.diesel_engine': 'Diesel engine runs',
        'subtitles.zacs_ironhorse.electric_hum': 'Electric engine hums',
        'hud.zacs_ironhorse.charge': 'Charge %s%%',
        'hud.zacs_ironhorse.charging': 'Charging %s%%',
        'hud.zacs_ironhorse.no_charge': 'No charge: run onto a powered rail',
    }
    for name, title in (('diesel_shunter', 'Diesel Shunter'), ('electric_locomotive', 'Electric Locomotive'),
                        ('dining_car', 'Dining Car'), ('sleeping_car', 'Sleeping Car'),
                        ('observation_car', 'Observation Car'), ('mail_van', 'Mail Van')):
        lang[f'item.zacs_ironhorse.{name}'] = title
        lang[f'entity.zacs_ironhorse.{name}'] = title
    for body, title in (('diesel_shunter_body', 'Diesel Shunter'), ('diesel_shunter_cab_view', 'Diesel Shunter'),
                        ('electric_locomotive_body', 'Electric Locomotive'),
                        ('electric_locomotive_cab_view', 'Electric Locomotive'), ('dining_car_body', 'Dining Car'),
                        ('sleeping_car_body', 'Sleeping Car'), ('observation_car_body', 'Observation Car'),
                        ('mail_van_body', 'Mail Van')):
        lang[f'block.zacs_ironhorse.{body}'] = title
    merge_json(os.path.join(ASSETS, 'lang/en_us.json'), lang)
    print('rolling stock assets written')


if __name__ == '__main__':
    main()
