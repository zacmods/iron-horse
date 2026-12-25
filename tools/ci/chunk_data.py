"""For the world upgrade test: puts a station name and a goods loader setting into a saved chunk the
way Iron Horse saves them (on NeoForge, the way it first did on 1.21.1), or checks that a saved chunk
still has them. Forge doesn't save what mods attach to chunks: there, Iron Horse keeps it in the world's own data.

    chunk_data.py put|check WORLD LOADER"""
import gzip
import struct
import sys
import zlib

X, Y, Z = 20, -60, -6                     # the station name sign
NAME = 'Upgrade Town'
SETTING = 'minecraft:coal'


def key(x, y, z):
    n = ((x & 0x3FFFFFF) << 38) | ((z & 0x3FFFFFF) << 12) | (y & 0xFFF)
    return str(n - (1 << 64) if n >= 1 << 63 else n)


def text(s):
    b = s.encode()
    return struct.pack('>H', len(b)) + b


def check(nbt):
    ok = True
    for what, value in (('station_names', NAME), ('loader_settings', SETTING)):
        at = nbt.find(f'zacs_ironhorse:{what}'.encode())
        found = at >= 0 and value.encode() in nbt[at:at + 200]
        print(f'{what}: {"kept" if found else "LOST"}')
        ok &= found
    sys.exit(0 if ok else 1)


def main():
    mode, world, loader = sys.argv[1:4]
    maps = b''.join(
        b'\x0a' + text(f'zacs_ironhorse:{what}') + b'\x08' + text(key(X + dx, Y, Z)) + text(value) + b'\x00'
        for what, dx, value in (('station_names', 0, NAME), ('loader_settings', 2, SETTING)))

    if loader == 'forge':
        path = f'{world}/data/capabilities.dat'
        with gzip.open(path) as f:
            nbt = f.read()
        if mode == 'check':
            check(nbt)
        data = b'\x0a' + text('zacs_ironhorse:data')
        assert nbt.count(data) == 1 and b'station_names' not in nbt
        chunks = b'\x0a' + text('chunks') + b'\x0a' + text(f'{X >> 4},{Z >> 4}') + maps + b'\x00\x00'
        with gzip.open(path, 'wb') as f:
            f.write(nbt.replace(data, data + chunks))
        print("put a station name and a loader setting in the world's data")
        return

    cx, cz = X >> 4, Z >> 4
    path = f'{world}/region/r.{cx >> 5}.{cz >> 5}.mca'
    slot = 4 * ((cx & 31) + (cz & 31) * 32)
    with open(path, 'rb') as f:
        region = bytearray(f.read())
    start = (struct.unpack_from('>I', region, slot)[0] >> 8) * 4096
    length, kind = struct.unpack_from('>IB', region, start)
    assert kind == 2, f'compression {kind}'
    nbt = zlib.decompress(bytes(region[start + 5:start + 4 + length]))

    if mode == 'check':
        check(nbt)

    assert nbt[:3] == b'\x0a\x00\x00' and b'station_names' not in nbt
    nbt = nbt[:3] + b'\x0a' + text(f'{loader}:attachments') + maps + b'\x00' + nbt[3:]
    packed = zlib.compress(nbt)
    chunk = struct.pack('>IB', len(packed) + 1, 2) + packed
    sectors = -(-len(chunk) // 4096)
    region += b'\x00' * (-len(region) % 4096)
    struct.pack_into('>I', region, slot, (len(region) // 4096) << 8 | sectors)
    region += chunk + b'\x00' * (-len(chunk) % 4096)
    with open(path, 'wb') as f:
        f.write(region)
    print('put a station name and a loader setting in the chunk')


if __name__ == '__main__':
    main()
