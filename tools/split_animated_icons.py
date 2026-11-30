#!/usr/bin/env python3
"""把 19 张「竖向拼帧」的物品图标拆成逐帧 PNG + 逐帧 item/generated 模型，
再把这些物品的 items/*.json 改成 range_dispatch（和原版钟表同一套写法）。

原版 26.3 里没有任何物品靠 .png.mcmeta 的贴图动画显示（assets/minecraft/textures/item
下一个 mcmeta 都没有），钟表/指南针是「每帧一张贴图 + 一个模型 + range_dispatch 按值选模型」。
我们照抄这个做法：动画帧数固定、值来自 touhou_little_maid:game_time_cycle 属性。
"""
import hashlib
import json
import os
import struct
import zlib

ASSETS = 'src/main/resources/assets/touhou_little_maid'
TEX = f'{ASSETS}/textures/item'
MODELS = f'{ASSETS}/models/item'
ITEMS = f'{ASSETS}/items'
FRAMETIME = 4

ANIMATED = [
    'camera', 'drown_protect_bauble', 'explosion_protect_bauble', 'fall_protect_bauble',
    'favorability_tool_add', 'favorability_tool_full', 'favorability_tool_reduce',
    'fire_protect_bauble', 'item_magnet_bauble', 'kappa_compass', 'keyboard',
    'magic_protect_bauble', 'nimble_fabric', 'projectile_protect_bauble',
    'reborn_maid', 'scarecrow', 'smart_slab_has_maid', 'spawn_box', 'wireless_io',
]


def decode_png(path):
    data = open(path, 'rb').read()
    pos = 8
    width = height = depth = ctype = None
    palette = b''
    trns = b''
    idat = b''
    while pos < len(data):
        size = struct.unpack('>I', data[pos:pos + 4])[0]
        kind = data[pos + 4:pos + 8]
        body = data[pos + 8:pos + 8 + size]
        if kind == b'IHDR':
            width, height, depth, ctype = struct.unpack('>IIBB', body[:10])
        elif kind == b'PLTE':
            palette = body
        elif kind == b'tRNS':
            trns = body
        elif kind == b'IDAT':
            idat += body
        pos += 12 + size
    if depth != 8:
        raise SystemExit(f'{path}: 只支持 8bit，实际 {depth}')
    channels = {0: 1, 2: 3, 3: 1, 4: 2, 6: 4}[ctype]
    stride = width * channels
    raw = zlib.decompress(idat)
    rows = []
    prev = bytearray(stride)
    i = 0
    for _ in range(height):
        f = raw[i]
        i += 1
        line = bytearray(raw[i:i + stride])
        i += stride
        if f == 1:
            for x in range(channels, stride):
                line[x] = (line[x] + line[x - channels]) & 255
        elif f == 2:
            for x in range(stride):
                line[x] = (line[x] + prev[x]) & 255
        elif f == 3:
            for x in range(stride):
                a = line[x - channels] if x >= channels else 0
                line[x] = (line[x] + ((a + prev[x]) >> 1)) & 255
        elif f == 4:
            for x in range(stride):
                a = line[x - channels] if x >= channels else 0
                b = prev[x]
                c = prev[x - channels] if x >= channels else 0
                p = a + b - c
                pa, pb, pc = abs(p - a), abs(p - b), abs(p - c)
                pr = a if (pa <= pb and pa <= pc) else (b if pb <= pc else c)
                line[x] = (line[x] + pr) & 255
        rows.append(bytes(line))
        prev = line
    return width, height, ctype, channels, palette, trns, rows


def to_rgba(width, ctype, channels, palette, trns, rows):
    out = []
    for line in rows:
        if ctype == 6:
            out.append(line)
        elif ctype == 2:
            px = bytearray()
            for x in range(width):
                px += line[x * 3:x * 3 + 3] + b'\xff'
            out.append(bytes(px))
        elif ctype == 0:
            px = bytearray()
            for x in range(width):
                v = line[x]
                px += bytes((v, v, v, trns[1] if len(trns) > 1 else 255))
            out.append(bytes(px))
        elif ctype == 3:
            px = bytearray()
            for x in range(width):
                idx = line[x]
                px += palette[idx * 3:idx * 3 + 3]
                px.append(trns[idx] if idx < len(trns) else 255)
            out.append(bytes(px))
        else:
            raise SystemExit(f'不支持的 color type {ctype}')
    return out


def encode_png(width, height, rows):
    def chunk(kind, body):
        c = kind + body
        return struct.pack('>I', len(body)) + c + struct.pack('>I', zlib.crc32(c) & 0xffffffff)
    raw = b''.join(b'\x00' + r for r in rows)
    return (b'\x89PNG\r\n\x1a\n'
            + chunk(b'IHDR', struct.pack('>IIBBBBB', width, height, 8, 6, 0, 0, 0))
            + chunk(b'IDAT', zlib.compress(raw, 9))
            + chunk(b'IEND', b''))


def split(name):
    src = f'{TEX}/{name}.png'
    width, height, ctype, channels, palette, trns, rows = decode_png(src)
    if width != 16 or height % 16:
        raise SystemExit(f'{src}: 不是 16 宽的整数帧')
    rows = to_rgba(width, ctype, channels, palette, trns, rows)
    frames = height // 16
    unique = {}
    order = []
    for f in range(frames):
        seg = rows[f * 16:(f + 1) * 16]
        digest = hashlib.md5(b''.join(seg)).hexdigest()
        if digest not in unique:
            unique[digest] = len(unique)
            os.makedirs(TEX, exist_ok=True)
            open(f'{TEX}/{name}_f{unique[digest]:02d}.png', 'wb').write(encode_png(16, 16, seg))
        order.append(unique[digest])
    for idx in range(len(unique)):
        model = {"parent": "item/generated",
                 "textures": {"layer0": f"touhou_little_maid:item/{name}_f{idx:02d}"}}
        with open(f'{MODELS}/{name}_f{idx:02d}.json', 'w') as fp:
            json.dump(model, fp, indent=2)
            fp.write('\n')
    entries = [{"threshold": float(t), "model": {"type": "minecraft:model",
                                                 "model": f"touhou_little_maid:item/{name}_f{uniq:02d}"}}
               for t, uniq in enumerate(order)]
    dispatch = {"type": "minecraft:range_dispatch",
                "property": "touhou_little_maid:game_time_cycle",
                "frametime": FRAMETIME,
                "frames": frames,
                "entries": entries}
    # 只替换指向本物品贴图的叶子节点，保住 display_context / condition 等外层逻辑
    path = f'{ITEMS}/{name}.json'
    item = json.load(open(path))
    leaf = {"type": "minecraft:model", "model": f"touhou_little_maid:item/{name}"}

    def walk(node):
        if isinstance(node, dict):
            if node.get("type") == leaf["type"] and node.get("model") == leaf["model"]:
                return dict(dispatch)
            return {k: walk(v) for k, v in node.items()}
        if isinstance(node, list):
            return [walk(v) for v in node]
        return node

    replaced = walk(item)
    with open(path, 'w') as fp:
        json.dump(replaced, fp, indent=2)
        fp.write('\n')
    os.remove(f'{TEX}/{name}.png')
    os.remove(f'{TEX}/{name}.png.mcmeta')
    return frames, len(unique)


if __name__ == '__main__':
    total = 0
    for n in ANIMATED:
        frames, uniq = split(n)
        total += uniq
        print(f'{n}: {frames} 帧，去重后 {uniq}')
    print('唯一帧总数', total)
