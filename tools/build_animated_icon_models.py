#!/usr/bin/env python3
"""纯数据版动画图标：每帧一个 cuboid 模型，range_dispatch 按帧号选模型。

不新增任何贴图：原来那张 16x(16N) 的竖条图保留，删掉 .png.mcmeta 让它以整条
普通 sprite 打包，然后每帧一个模型，面 uv 直接指到 v 轴上的第 f 段。
帧号来自 touhou_little_maid:game_time_cycle（gameTime / frametime % frames）。
"""
import json
import os
import struct
import sys

ASSETS = 'src/main/resources/assets/touhou_little_maid'
TEX = f'{ASSETS}/textures/item'
MODELS = f'{ASSETS}/models/item'
ITEMS = f'{ASSETS}/items'
FRAMETIME = 4

ALL = [
    'camera', 'drown_protect_bauble', 'explosion_protect_bauble', 'fall_protect_bauble',
    'favorability_tool_add', 'favorability_tool_full', 'favorability_tool_reduce',
    'fire_protect_bauble', 'item_magnet_bauble', 'kappa_compass', 'keyboard',
    'magic_protect_bauble', 'nimble_fabric', 'projectile_protect_bauble',
    'reborn_maid', 'scarecrow', 'smart_slab_has_maid', 'spawn_box', 'wireless_io',
]

# item/generated 的 display 段（ground/head/thirdperson/gui…），cuboid 模型要自己带上
DISPLAY = {
    "ground": {"rotation": [0, 0, 0], "translation": [0, 2, 0], "scale": [0.5, 0.5, 0.5]},
    "head": {"rotation": [0, 180, 0], "translation": [0, 13, 7], "scale": [1, 1, 1]},
    "thirdperson_righthand": {"rotation": [0, 0, 0], "translation": [0, 3, 1], "scale": [0.55, 0.55, 0.55]},
    "firstperson_righthand": {"rotation": [0, -90, 25], "translation": [1.13, 3.2, 1.13], "scale": [0.68, 0.68, 0.68]},
    "gui": {"rotation": [0, 0, 0], "translation": [0, 0, 0], "scale": [1, 1, 1]},
    "fixed": {"rotation": [0, 180, 0], "translation": [0, 0, 0], "scale": [1, 1, 1]},
}


def frame_count(png):
    with open(png, 'rb') as fp:
        head = fp.read(24)
    w, h = struct.unpack('>II', head[16:24])
    if w != 16 or h % 16:
        raise SystemExit(f'{png}: 不是 16 宽的整数帧')
    return h // 16


def build(name):
    png = f'{TEX}/{name}.png'
    frames = frame_count(png)
    tex = f'touhou_little_maid:item/{name}'
    entries = []
    for f in range(frames):
        model_id = f'touhou_little_maid:item/{name}_f{f:02d}'
        model = {
            "gui_light": "front",
            "textures": {"particle": tex, "layer0": tex, "0": tex},
            "display": DISPLAY,
            "elements": [{
                "from": [0, 0, 7.5],
                "to": [16, 16, 8.5],
                "faces": {
                    "north": {"uv": [0, 16 * f, 16, 16 * (f + 1)], "texture": "#layer0"},
                    "south": {"uv": [0, 16 * f, 16, 16 * (f + 1)], "texture": "#layer0"},
                },
            }],
        }
        with open(f'{MODELS}/{name}_f{f:02d}.json', 'w') as fp:
            json.dump(model, fp, indent=2)
            fp.write('\n')
        entries.append({"threshold": float(f),
                        "model": {"type": "minecraft:model", "model": model_id}})

    dispatch = {"type": "minecraft:range_dispatch",
                "property": "touhou_little_maid:game_time_cycle",
                "frametime": FRAMETIME,
                "frames": frames,
                "entries": entries}
    path = f'{ITEMS}/{name}.json'
    item = json.load(open(path))

    def walk(node):
        if isinstance(node, dict):
            if (node.get("type") == "minecraft:model" and node.get("model") == tex) \
                    or node.get("type") == "touhou_little_maid:animated_icon":
                return dict(dispatch)
            return {k: walk(v) for k, v in node.items()}
        if isinstance(node, list):
            return [walk(v) for v in node]
        return node

    with open(path, 'w') as fp:
        json.dump(walk(item), fp, indent=2)
        fp.write('\n')
    mcmeta = png + '.mcmeta'
    if os.path.exists(mcmeta):
        os.remove(mcmeta)
    return f'{name}: {frames} 帧'


if __name__ == '__main__':
    for n in (sys.argv[1:] or ALL):
        print(build(n))
