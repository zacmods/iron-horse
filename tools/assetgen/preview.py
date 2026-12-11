"""Software renderer for Minecraft block-model JSON: textured faces, painter's algorithm."""
import json
import math
import os
import sys

import numpy as np
from PIL import Image, ImageDraw

RES = sys.argv[1]  # .../assets/zacs_ironhorse
OUT = sys.argv[2]


def load_model(name):
    with open(os.path.join(RES, 'models/block', name + '.json')) as f:
        m = json.load(f)
    textures = dict(m.get('textures', {}))
    elements = m.get('elements')
    parent = m.get('parent', '')
    if parent.startswith('zacs_ironhorse:'):
        pt, pe = load_model(parent.split('/')[-1])
        pt.update(textures)
        textures = pt
        elements = elements or pe
    if elements is None and parent == 'minecraft:block/cube':
        elements = [{'from': [0, 0, 0], 'to': [16, 16, 16],
                     'faces': {f: {'uv': [0, 0, 16, 16], 'texture': '#' + f} for f in ('north', 'south', 'east', 'west', 'up', 'down')}}]
    return textures, elements


def resolve(textures, ref):
    while ref.startswith('#'):
        ref = textures[ref[1:]]
    ns, path = ref.split(':')
    if ns == 'minecraft':
        colors = {'block/coal_block': (28, 28, 30), 'block/spruce_log': (78, 56, 34), 'block/spruce_log_top': (150, 112, 70),
                  'block/spruce_planks': (115, 85, 52), 'block/smooth_stone': (160, 160, 160)}
        im = Image.new('RGBA', (16, 16), colors.get(path, (120, 90, 60)) + (255,))
        if path == 'block/spruce_log':
            for x in range(0, 16, 3):
                for y in range(16):
                    im.putpixel((x, y), (60, 42, 25, 255))
        return im
    return Image.open(os.path.join(RES, 'textures', path + '.png')).convert('RGBA')


def face_quad(frm, to, face):
    x0, y0, z0 = frm
    x1, y1, z1 = to
    # corners in order: top-left, top-right, bottom-right, bottom-left as seen from outside
    return {
        'north': [(x1, y1, z0), (x0, y1, z0), (x0, y0, z0), (x1, y0, z0)],
        'south': [(x0, y1, z1), (x1, y1, z1), (x1, y0, z1), (x0, y0, z1)],
        'west': [(x0, y1, z0), (x0, y1, z1), (x0, y0, z1), (x0, y0, z0)],
        'east': [(x1, y1, z1), (x1, y1, z0), (x1, y0, z0), (x1, y0, z1)],
        'up': [(x0, y1, z0), (x1, y1, z0), (x1, y1, z1), (x0, y1, z1)],
        'down': [(x0, y0, z1), (x1, y0, z1), (x1, y0, z0), (x0, y0, z0)],
    }[face]


NORMALS = {'north': (0, 0, -1), 'south': (0, 0, 1), 'west': (-1, 0, 0), 'east': (1, 0, 0), 'up': (0, 1, 0), 'down': (0, -1, 0)}
SHADE = {'up': 1.0, 'down': 0.5, 'north': 0.8, 'south': 0.8, 'east': 0.6, 'west': 0.6}


def rotate(p, rot):
    if not rot:
        return p
    ox, oy, oz = rot['origin']
    a = math.radians(rot['angle'])
    x, y, z = p[0] - ox, p[1] - oy, p[2] - oz
    c, s = math.cos(a), math.sin(a)
    if rot['axis'] == 'z':
        x, y = x * c - y * s, x * s + y * c
    elif rot['axis'] == 'y':
        x, z = x * c + z * s, -x * s + z * c
    else:
        y, z = y * c - z * s, y * s + z * c
    return (x + ox, y + oy, z + oz)


def perspective_coeffs(dst, src):
    a = []
    b = []
    for (x, y), (u, v) in zip(dst, src):
        a.append([x, y, 1, 0, 0, 0, -u * x, -u * y]); b.append(u)
        a.append([0, 0, 0, x, y, 1, -v * x, -v * y]); b.append(v)
    return np.linalg.solve(np.array(a, float), np.array(b, float)).tolist()


def render(name, yaw=-35, pitch=30, size=512, center=(8, 8, 8), scale=None, rot_y=0):
    textures, elements = load_model(name)
    cy, sy = math.cos(math.radians(yaw)), math.sin(math.radians(yaw))
    cp, sp = math.cos(math.radians(pitch)), math.sin(math.radians(pitch))

    def view(p):
        x, y, z = p[0] - center[0], p[1] - center[1], p[2] - center[2]
        if rot_y:
            a = math.radians(rot_y)
            x, z = x * math.cos(a) - z * math.sin(a), x * math.sin(a) + z * math.cos(a)
        x, z = x * cy - z * sy, x * sy + z * cy
        y, z = y * cp - z * sp, y * sp + z * cp
        return x, y, z

    faces = []
    for el in elements:
        for fname, f in el['faces'].items():
            quad = [view(rotate(p, el.get('rotation'))) for p in face_quad(el['from'], el['to'], fname)]
            n = view(np.add(rotate(NORMALS[fname], el.get('rotation') and {**el['rotation'], 'origin': [0, 0, 0]}), center))
            if n[2] > 0:  # facing away (camera looks down -z)
                continue
            depth = sum(q[2] for q in quad) / 4
            faces.append((depth, quad, fname, f))
    faces.sort(key=lambda t: -t[0])

    pts = [q for _, quad, _, _ in faces for q in quad]
    span = max(max(abs(p[0]) for p in pts), max(abs(p[1]) for p in pts)) + 1
    s = scale or (size * 0.45 / span)
    img = Image.new('RGBA', (size, size), (205, 222, 235, 255))
    for _, quad, fname, f in faces:
        dst = [(size / 2 - p[0] * s, size / 2 - p[1] * s) for p in quad]
        tex = resolve(textures, f['texture'])
        u0, v0, u1, v1 = f['uv']
        k = tex.width / 16
        src = [(u0 * k, v0 * k), (u1 * k, v0 * k), (u1 * k, v1 * k), (u0 * k, v1 * k)]
        try:
            coeffs = perspective_coeffs(dst, src)
        except np.linalg.LinAlgError:
            continue  # face seen exactly edge-on
        layer = tex.transform((size, size), Image.PERSPECTIVE, coeffs, Image.NEAREST)
        shade = SHADE[fname]
        arr = np.array(layer).astype(float)
        arr[..., :3] *= shade
        layer = Image.fromarray(arr.clip(0, 255).astype('uint8'))
        mask = Image.new('L', (size, size), 0)
        ImageDraw.Draw(mask).polygon(dst, fill=255)
        img.paste(layer, (0, 0), mask)
    return img


def texture_sheet():
    tdir = os.path.join(RES, 'textures')
    files = []
    for sub in ('block', 'item'):
        for fn in sorted(os.listdir(os.path.join(tdir, sub))):
            files.append((sub + '/' + fn[:-4], Image.open(os.path.join(tdir, sub, fn)).convert('RGBA')))
    cols = 7
    cell = 112
    rows = math.ceil(len(files) / cols)
    sheet = Image.new('RGBA', (cols * cell, rows * (cell + 16)), (60, 60, 64, 255))
    d = ImageDraw.Draw(sheet)
    for i, (name, im) in enumerate(files):
        x, y = (i % cols) * cell, (i // cols) * (cell + 16)
        sheet.alpha_composite(im.resize((96, 96), Image.NEAREST), (x + 8, y + 4))
        d.text((x + 4, y + 102), name.split('/')[-1][:18], fill=(230, 230, 230, 255))
    return sheet


if __name__ == '__main__':
    os.makedirs(OUT, exist_ok=True)
    texture_sheet().save(os.path.join(OUT, 'textures.png'))
    shots = []
    shots.append(render('locomotive_body', yaw=-140, pitch=22, center=(8, 12, 8)))   # front three-quarter
    shots.append(render('locomotive_body', yaw=-90, pitch=0, center=(8, 12, 8)))     # side
    shots.append(render('buffer_stop', yaw=30, pitch=25))
    shots.append(render('crossing_signal_left', yaw=20, pitch=12))
    shots.append(render('railway_signal_stop', yaw=25, pitch=12))
    shots.append(render('railway_signal_clear', yaw=25, pitch=12))
    w = 512
    sheet = Image.new('RGBA', (w * 3, w * 2), (255, 255, 255, 255))
    for i, s in enumerate(shots):
        sheet.paste(s, ((i % 3) * w, (i // 3) * w))
    sheet.save(os.path.join(OUT, 'models.png'))
    print('ok')
