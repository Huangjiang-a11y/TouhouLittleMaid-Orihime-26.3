#!/usr/bin/env python3
"""把 16x(16N) 竖条图标拆成逐帧 16x16 PNG + 每帧一个 item/generated 模型。

这是最后兜底的写法：模型类型用原版 item/generated（26.3 里最不容易出问题的一条），
选帧靠 range_dispatch + touhou_little_maid:game_time_cycle。
不修改原竖条图，帧图是从它里面解出来的派生贴图（每张 < 1KB）。
"""
import json
import os
import struct
import sys
import zlib

ASSETS = 'src/main/resources/assets/touhou_little_maid'
TEX = f'{ASSETS}/textures/item'
MODELS = f'{ASSETS}/models/item'
ITEMS = f'{ASSETS}/items'
FRAMETIME = 4


def decode_png(path):
    data = open(path, 'rb').read()
    pos, idat, palette, trns = 8, b'', b'', b''
    w = h = depth = ctype = None
    while pos < len(data):
        size = struct.unpack('>I', data[pos:pos + 4])[0]
        kind = data[pos + 4:pos + 8]
        body = data[pos + 8:pos + 8 + size]
        if kind == b'IHDR':
            w, h, depth, ctype = struct.unpack('>IIBB', body[:10])
        elif kind == b'PLTE':
            palette = body
        elif kind == b'tRNS':
            trns = body
        elif kind == b'IDAT':
            idat += body
        pos += 12 + size
    if depth != 8:
        raise SystemExit(f'{path}: 只支持 8bit')
    ch = {0: 1, 2: 3, 3: 1, 4: 2, 6: 4}[ctype]
    stride = w * ch
    raw = zlib.decompress(idat)
    rows, prev, i = [], bytearray(stride), 0
    for _ in range(h):
        f = raw[i]; i += 1
        line = bytearray(raw[i:i + stride]); i += stride
        if f == 1:
            for x in range(ch, stride):
                line[x] = (line[x] + line[x - ch]) & 255
        elif f == 2:
            for x in range(stride):
                line[x] = (line[x] + prev[x]) & 255
        elif f == 3:
            for x in range(stride):
                a = line[x - ch] if x >= ch else 0
                line[x] = (line[x] + ((a + prev[x]) >> 1)) & 255
        elif f == 4:
            for x in range(stride):
                a = line[x - ch] if x >= ch else 0
                b = prev[x]
                c = prev[x - ch] if x >= ch else 0
                p = a + b - c
                pa, pb, pc = abs(p - a), abs(p - b), abs(p - c)
                pr = a if (pa <= pb and pa <= pc) else (b if pb <= pc else c)
                line[x] = (line[x] + pr) & 255
        rows.append(bytes(line)); prev = line
    out = []
    for line in rows:
        if ctype == 6:
            out.append(line)
        elif ctype == 2:
            px = bytearray()
            for x in range(w):
                px += line[x * 3:x * 3 + 3] + b'\xff'
            out.append(bytes(px))
        elif ctype == 3:
            px = bytearray()
            for x in range(w):
                idx = line[x]
                px += palette[idx * 3:idx * 3 + 3]
                px.append(trns[idx] if idx < len(trns) else 255)
            out.append(bytes(px))
        else:
            raise SystemExit(f'不支持 color type {ctype}')
    return w, h, out


def encode_png(w, h, rows):
    def chunk(kind, body):
        c = kind + body
        return struct.pack('>I', len(body)) + c + struct.pack('>I', zlib.crc32(c) & 0xffffffff)
    raw = b''.join(b'\x00' + r for r in rows)
    return (b'\x89PNG\r\n\x1a\n'
            + chunk(b'IHDR', struct.pack('>IIBBBBB', w, h, 8, 6, 0, 0, 0))
            + chunk(b'IDAT', zlib.compress(raw, 9))
            + chunk(b'IEND', b''))


def build(name, mode):
    png = f'{TEX}/{name}.png'
    w, h, rows = decode_png(png)
    frames = h // 16
    for f in range(frames):
        seg = rows[f * 16:(f + 1) * 16]
        open(f'{TEX}/{name}_f{f:02d}.png', 'wb').write(encode_png(16, 16, seg))
        model = {"parent": "item/generated",
                 "textures": {"layer0": f"touhou_little_maid:item/{name}_f{f:02d}"}}
        with open(f'{MODELS}/{name}_f{f:02d}.json', 'w') as fp:
            json.dump(model, fp, indent=2)
            fp.write('\n')

    path = f'{ITEMS}/{name}.json'
    item = json.load(open(path))
    tex = f'touhou_little_maid:item/{name}'
    if mode == 'static':
        leaf = {"type": "minecraft:model", "model": f"touhou_little_maid:item/{name}_f00"}
    else:
        leaf = {"type": "minecraft:range_dispatch",
                "property": "touhou_little_maid:game_time_cycle",
                "frametime": FRAMETIME,
                "frames": frames,
                "entries": [{"threshold": float(f),
                             "model": {"type": "minecraft:model",
                                       "model": f"touhou_little_maid:item/{name}_f{f:02d}"}}
                            for f in range(frames)],
                "fallback": {"type": "minecraft:model",
                             "model": f"touhou_little_maid:item/{name}_f00"}}

    def walk(node):
        if isinstance(node, dict):
            if (node.get("type") == "minecraft:model"
                    and isinstance(node.get("model"), str)
                    and (node["model"] == tex
                         or node["model"].startswith(f"touhou_little_maid:item/{name}_f"))) \
                    or node.get("type") == "touhou_little_maid:animated_icon" \
                    or node.get("type") == "minecraft:range_dispatch":
                return dict(leaf)
            return {k: walk(v) for k, v in node.items()}
        if isinstance(node, list):
            return [walk(v) for v in node]
        return node

    with open(path, 'w') as fp:
        json.dump(walk(item), fp, indent=2)
        fp.write('\n')
    return f'{name}: {frames} 帧, mode={mode}'


def alias(name, source):
    """物品 A 的图标复用物品 B 的竖条贴图（例如 smart_slab_init 用的是 has_maid 的图）。
    这种情况下不给 A 拆帧，直接把 A 的 items 定义指向 B 的帧模型。"""
    frames = len([f for f in os.listdir(TEX) if f.startswith(f'{source}_f') and f.endswith('.png')])
    if not frames:
        raise SystemExit(f'{source} 还没拆帧，先跑 {source}')
    leaf = {"type": "minecraft:range_dispatch",
            "property": "touhou_little_maid:game_time_cycle",
            "frametime": FRAMETIME,
            "frames": frames,
            "entries": [{"threshold": float(f),
                         "model": {"type": "minecraft:model",
                                   "model": f"touhou_little_maid:item/{source}_f{f:02d}"}}
                        for f in range(frames)],
            "fallback": {"type": "minecraft:model",
                         "model": f"touhou_little_maid:item/{source}_f00"}}
    path = f'{ITEMS}/{name}.json'
    item = json.load(open(path))
    item["model"] = leaf
    with open(path, 'w') as fp:
        json.dump(item, fp, indent=2)
        fp.write('\n')
    legacy = f'{MODELS}/{name}.json'
    if os.path.exists(legacy):
        with open(legacy, 'w') as fp:
            json.dump({"parent": "item/generated",
                       "textures": {"layer0": f"touhou_little_maid:item/{source}_f00"}}, fp, indent=2)
            fp.write('\n')
    return f'{name}: 复用 {source} 的 {frames} 帧'


if __name__ == '__main__':
    args = sys.argv[1:]
    if '--alias-of' in args:
        i = args.index('--alias-of')
        print(alias(args[0], args[i + 1]))
    else:
        print(build(args[0], args[1] if len(args) > 1 else 'dispatch'))
