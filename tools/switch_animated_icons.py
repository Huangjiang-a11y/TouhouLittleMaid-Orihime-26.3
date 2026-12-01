#!/usr/bin/env python3
"""把「竖向拼帧」图标的物品模型换成自写渲染器 touhou_little_maid:animated_icon。

对每个物品：
  1. 读 PNG 头算出帧数（高 / 16）
  2. 把 items/<name>.json 里指向 touhou_little_maid:item/<name> 的叶子模型
     换成 {"type":"touhou_little_maid:animated_icon","texture":…,"frames":N,"frametime":4}
     （display_context / condition 等外层逻辑原样保留）
  3. 删掉 <name>.png.mcmeta —— 让图集把整条当普通 sprite 打包，我们才能按帧切 v
"""
import json
import os
import struct
import sys

ASSETS = 'src/main/resources/assets/touhou_little_maid'
TEX = f'{ASSETS}/textures/item'
ITEMS = f'{ASSETS}/items'
FRAMETIME = 4

NAMES = [
    'camera', 'drown_protect_bauble', 'explosion_protect_bauble', 'fall_protect_bauble',
    'favorability_tool_add', 'favorability_tool_full', 'favorability_tool_reduce',
    'fire_protect_bauble', 'item_magnet_bauble', 'kappa_compass', 'keyboard',
    'magic_protect_bauble', 'nimble_fabric', 'projectile_protect_bauble',
    'reborn_maid', 'scarecrow', 'smart_slab_has_maid', 'spawn_box', 'wireless_io',
]


def frame_count(png):
    with open(png, 'rb') as fp:
        head = fp.read(24)
    w, h = struct.unpack('>II', head[16:24])
    if w != 16 or h % 16:
        raise SystemExit(f'{png}: 不是 16 宽的整数帧')
    return h // 16


def switch(name):
    png = f'{TEX}/{name}.png'
    if not os.path.exists(png):
        return f'{name}: 跳过（没有竖条纹理）'
    frames = frame_count(png)
    leaf = {"type": "touhou_little_maid:animated_icon",
            "texture": f"touhou_little_maid:item/{name}",
            "frames": frames,
            "frametime": FRAMETIME}
    path = f'{ITEMS}/{name}.json'
    item = json.load(open(path))

    def walk(node):
        if isinstance(node, dict):
            if node.get("type") == "minecraft:model" and node.get("model") == f"touhou_little_maid:item/{name}":
                return dict(leaf)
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
    only = sys.argv[1:]
    for n in (only or NAMES):
        print(switch(n))
