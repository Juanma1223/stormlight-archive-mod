#!/usr/bin/env python3
"""
Generates all assets (3D Shardblade JSON models, textures, armor layers, entity skin,
blockstates, lang) and 1.21.1 data files (recipes, loot_table, tags/block, worldgen)
for the Stormlight Archive NeoForge 1.21.1 mod.
"""
import json
import math
from pathlib import Path
from PIL import Image, ImageDraw

RES = Path(__file__).resolve().parent.parent / "src" / "main" / "resources"
ASSETS = RES / "assets" / "stormlight"
DATA = RES / "data" / "stormlight"
MC_DATA = RES / "data" / "minecraft"


def ensure_parent(path: Path):
    path.parent.mkdir(parents=True, exist_ok=True)


def write_json(path: Path, obj):
    ensure_parent(path)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(obj, f, indent=2)


def hex_to_rgba(h: int, a: int = 255):
    return ((h >> 16) & 255, (h >> 8) & 255, h & 255, a)


def blend(c1, c2, t):
    return tuple(int(c1[i] * (1 - t) + c2[i] * t) for i in range(4))


def lighten(rgba, amt=0.35):
    return blend(rgba, (255, 255, 255, rgba[3]), amt)


def darken(rgba, amt=0.35):
    return blend(rgba, (15, 20, 30, rgba[3]), amt)


POLESTONES = [
    ("diamond", "Diamond", 0xDDF4FF, 0x7A8B94),
    ("garnet", "Garnet", 0x9E1B32, 0x4D1722),
    ("ruby", "Ruby", 0xE62238, 0x6B1822),
    ("sapphire", "Sapphire", 0x1F6BFF, 0x1A346B),
    ("emerald", "Emerald", 0x1CC95B, 0x175C31),
    ("heliodor", "Heliodor", 0xF5D742, 0x756621),
    ("topaz", "Topaz", 0xF29422, 0x734717),
    ("zircon", "Zircon", 0x35D4E8, 0x1F5E66),
    ("amethyst", "Amethyst", 0xA242F5, 0x4D2373),
    ("smokestone", "Smokestone", 0x7C6A82, 0x3B343E),
]


# ---------------------------------------------------------------------------
# 1. TEXTURE GENERATORS
# ---------------------------------------------------------------------------

def make_blade_texture(path: Path, blade_hex: int, edge_hex: int, hilt_hex: int, gem_hex: int, glow=False):
    """
    32x32 atlas texture for 3D Shardblade models:
      Top-left (0..16, 0..16): Metallic blade surface with beveled edges & fuller sheen
      Top-right (16..32, 0..16): Guard / hilt / grip metal & leather wrap
      Bottom-left (0..16, 16..32): Glowing/runed fuller & accent trim
      Bottom-right (16..32, 16..32): Faceted pommel gemstone / radiant core
    """
    img = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    px = img.load()
    base = hex_to_rgba(blade_hex)
    edge = hex_to_rgba(edge_hex)
    hilt = hex_to_rgba(hilt_hex)
    gem = hex_to_rgba(gem_hex)

    # Quadrant 1: Blade metal (0..15, 0..15)
    for y in range(16):
        for x in range(16):
            dist_edge = min(x, 15 - x) / 7.5
            sheen = 0.12 * math.sin((x + y) * 0.45)
            col = blend(edge, base, min(1.0, dist_edge + 0.15))
            if abs(x - 7.5) < 1.5:
                col = darken(col, 0.22)  # central fuller line
            elif sheen > 0:
                col = lighten(col, sheen)
            px[x, y] = col

    # Quadrant 2: Hilt & wrapped grip (16..31, 0..15)
    for y in range(16):
        for x in range(16, 32):
            lx = x - 16
            if y % 3 == 0:
                col = darken(hilt, 0.28)
            elif lx in (0, 1, 14, 15):
                col = lighten(hilt, 0.22)
            else:
                col = hilt
            px[x, y] = col

    # Quadrant 3: Accent / radiant filigree (0..15, 16..31)
    for y in range(16, 32):
        for x in range(16):
            ly = y - 16
            stripe = ((x + ly) % 4 == 0)
            col = lighten(edge, 0.35 if glow else 0.15) if stripe else blend(base, edge, 0.5)
            px[x, y] = col

    # Quadrant 4: Pommel gem / core (16..31, 16..31)
    for y in range(16, 32):
        for x in range(16, 32):
            lx, ly = x - 16, y - 16
            d = math.hypot(lx - 7.5, ly - 7.5) / 10.5
            col = blend(lighten(gem, 0.55), darken(gem, 0.3), min(1.0, d))
            if lx in (5, 6) and ly in (4, 5):
                col = (255, 255, 255, 255)
            px[x, y] = col

    ensure_parent(path)
    img.save(path)


def make_polestone_texture(path: Path, color_hex: int):
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = img.load()
    c = hex_to_rgba(color_hex)
    hi = lighten(c, 0.55)
    lo = darken(c, 0.42)
    outline = darken(c, 0.65)
    for y in range(2, 14):
        for x in range(3, 13):
            dx = abs(x - 7.5)
            dy = abs(y - 7.5)
            if dx + dy <= 7.2:
                if dx + dy >= 6.2 or x in (3, 12) or y in (2, 13):
                    px[x, y] = outline
                elif x < 7 and y < 7:
                    px[x, y] = hi
                elif x > 8 and y > 8:
                    px[x, y] = lo
                else:
                    px[x, y] = c
    px[6, 5] = (255, 255, 255, 255)
    px[7, 5] = lighten(c, 0.75)
    px[6, 6] = lighten(c, 0.75)
    ensure_parent(path)
    img.save(path)


def make_sphere_textures():
    """Generates glass shell (dun + infused glow) and inner gem masks for Chip, Mark, Broam."""
    sizes = {"chip": (4.6, 2.0), "mark": (5.6, 2.9), "broam": (6.6, 3.8)}
    for denom, (r_glass, r_gem) in sizes.items():
        img_g = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
        img_gi = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
        img_m = Image.new("RGBA", (16, 16), (0, 0, 0, 0))

        pg, pgi, pm = img_g.load(), img_gi.load(), img_m.load()
        cx, cy = 7.5, 7.5
        for y in range(16):
            for x in range(16):
                d = math.hypot(x - cx, y - cy)
                if r_glass < d <= r_glass + 1.8:
                    alpha = int(125 * (1.0 - (d - r_glass) / 1.9))
                    pgi[x, y] = (175, 235, 255, max(0, alpha))
                if d <= r_glass:
                    if d >= r_glass - 1.0:
                        pg[x, y] = (165, 195, 215, 225)
                        pgi[x, y] = (220, 248, 255, 245)
                    else:
                        pg[x, y] = (210, 232, 245, 125)
                        pgi[x, y] = (230, 250, 255, 165)
                if math.hypot(x - (cx - r_glass * 0.35), y - (cy - r_glass * 0.35)) < 1.35:
                    pg[x, y] = (255, 255, 255, 230)
                    pgi[x, y] = (255, 255, 255, 255)
                if d <= r_gem:
                    shade = int(255 - (d / max(0.1, r_gem)) * 55)
                    if x < cx and y < cy:
                        shade = min(255, shade + 25)
                    pm[x, y] = (shade, shade, shade, 255)

        for name, im in [
            (f"sphere_{denom}_glass.png", img_g),
            (f"sphere_{denom}_glass_infused.png", img_gi),
            (f"sphere_{denom}_gem.png", img_m),
        ]:
            p = ASSETS / "textures" / "item" / name
            ensure_parent(p)
            im.save(p)


def make_spren_bond_textures():
    # Honorspren Ribbon
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    pts = [(3, 13), (5, 10), (9, 9), (12, 6), (11, 3), (8, 3), (6, 6), (8, 11), (12, 13)]
    for i in range(len(pts) - 1):
        d.line([pts[i], pts[i + 1]], fill=(60, 175, 255, 255), width=2)
        d.line([pts[i], pts[i + 1]], fill=(205, 245, 255, 255), width=1)
    p = ASSETS / "textures" / "item" / "honorspren_ribbon.png"
    ensure_parent(p)
    img.save(p)

    # Cryptic Pattern
    img2 = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d2 = ImageDraw.Draw(img2)
    d2.polygon([(8, 1), (14, 8), (8, 14), (1, 8)], outline=(45, 20, 35, 255), fill=(90, 28, 52, 220))
    d2.rectangle([4, 4, 11, 11], outline=(225, 85, 125, 255))
    d2.polygon([(8, 4), (11, 8), (8, 11), (4, 8)], outline=(255, 195, 215, 255), fill=(30, 14, 24, 255))
    d2.point((8, 8), fill=(255, 240, 245, 255))
    p2 = ASSETS / "textures" / "item" / "cryptic_pattern.png"
    ensure_parent(p2)
    img2.save(p2)

    # Cultivationspren Vine
    img3 = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d3 = ImageDraw.Draw(img3)
    d3.arc([2, 2, 13, 13], 20, 320, fill=(45, 205, 115, 255), width=2)
    d3.arc([5, 5, 11, 11], 60, 340, fill=(165, 255, 200, 255), width=1)
    for lx, ly in [(4, 4), (11, 5), (10, 11), (4, 10)]:
        d3.rectangle([lx, ly, lx + 1, ly + 1], fill=(120, 255, 175, 255))
    p3 = ASSETS / "textures" / "item" / "cultivationspren_vine.png"
    ensure_parent(p3)
    img3.save(p3)


def make_shardplate_icons_and_armor_layers():
    steel = (118, 132, 152, 255)
    steel_hi = (176, 194, 214, 255)
    steel_lo = (62, 72, 88, 255)
    glow = (95, 228, 255, 255)

    # Helm
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    d.polygon([(4, 3), (11, 3), (13, 6), (13, 12), (10, 14), (5, 14), (2, 12), (2, 6)], fill=steel, outline=steel_lo)
    d.line([(4, 4), (11, 4)], fill=steel_hi)
    d.line([(4, 8), (11, 8)], fill=glow, width=2)
    d.line([(7, 3), (8, 3), (8, 6)], fill=glow)
    p = ASSETS / "textures" / "item" / "shardplate_helm.png"
    ensure_parent(p)
    im.save(p)

    # Cuirass
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    d.polygon([(2, 3), (6, 2), (8, 4), (10, 2), (14, 3), (14, 8), (12, 8), (12, 14), (4, 14), (4, 8), (2, 8)], fill=steel, outline=steel_lo)
    d.line([(5, 6), (10, 6)], fill=steel_hi)
    d.line([(8, 5), (8, 13)], fill=glow)
    d.line([(5, 9), (10, 9)], fill=glow)
    im.save(ASSETS / "textures" / "item" / "shardplate_cuirass.png")

    # Greaves
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    d.rectangle([3, 2, 12, 6], fill=steel, outline=steel_lo)
    d.rectangle([3, 6, 6, 14], fill=steel, outline=steel_lo)
    d.rectangle([9, 6, 12, 14], fill=steel, outline=steel_lo)
    d.line([(4, 4), (11, 4)], fill=glow)
    d.line([(4, 10), (5, 10)], fill=glow)
    d.line([(10, 10), (11, 10)], fill=glow)
    im.save(ASSETS / "textures" / "item" / "shardplate_greaves.png")

    # Sabatons
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    d.rectangle([2, 6, 6, 13], fill=steel, outline=steel_lo)
    d.rectangle([1, 11, 6, 14], fill=steel_hi, outline=steel_lo)
    d.rectangle([9, 6, 13, 13], fill=steel, outline=steel_lo)
    d.rectangle([9, 11, 14, 14], fill=steel_hi, outline=steel_lo)
    d.line([(3, 9), (5, 9)], fill=glow)
    d.line([(10, 9), (12, 9)], fill=glow)
    im.save(ASSETS / "textures" / "item" / "shardplate_sabatons.png")

    # Worn Armor Layer 1 (64x32) & Layer 2 (64x32)
    for layer_idx in (1, 2):
        arm = Image.new("RGBA", (64, 32), (0, 0, 0, 0))
        px = arm.load()
        for y in range(32):
            for x in range(64):
                in_region = False
                if layer_idx == 1:
                    if (y < 16 and x < 32) or (y >= 16 and x < 56):
                        in_region = True
                else:
                    if y >= 16 and x < 40:
                        in_region = True
                if not in_region:
                    continue
                border = (x % 8 == 0 or y % 8 == 0)
                seam = (x % 16 == 4 and y % 8 in (3, 4)) or (layer_idx == 1 and 9 <= x <= 14 and y == 11)
                if seam:
                    px[x, y] = glow
                elif border:
                    px[x, y] = steel_lo
                elif (x + y) % 5 == 0:
                    px[x, y] = steel_hi
                else:
                    px[x, y] = steel
        out = ASSETS / "textures" / "models" / "armor" / f"shardplate_layer_{layer_idx}.png"
        ensure_parent(out)
        arm.save(out)


def make_block_and_entity_textures():
    for is_deepslate in (False, True):
        img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
        px = img.load()
        base = (125, 125, 128, 255) if not is_deepslate else (72, 72, 78, 255)
        for y in range(16):
            for x in range(16):
                n = ((x * 37 + y * 17) % 19) - 9
                px[x, y] = (max(0, min(255, base[0] + n)),
                            max(0, min(255, base[1] + n)),
                            max(0, min(255, base[2] + n)), 255)
        gems = [
            ((3, 4), (31, 107, 255, 255)),
            ((11, 3), (28, 201, 91, 255)),
            ((7, 9), (230, 34, 56, 255)),
            ((12, 12), (245, 215, 66, 255)),
            ((3, 12), (162, 66, 245, 255)),
        ]
        for (gx, gy), col in gems:
            px[gx, gy] = lighten(col, 0.45)
            px[gx + 1, gy] = col
            px[gx, gy + 1] = col
            px[gx + 1, gy + 1] = darken(col, 0.25)
        name = "deepslate_polestone_ore.png" if is_deepslate else "polestone_ore.png"
        out = ASSETS / "textures" / "block" / name
        ensure_parent(out)
        img.save(out)

    for infused in (False, True):
        img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
        d = ImageDraw.Draw(img)
        frame = (58, 66, 78, 255)
        trim = (112, 124, 142, 255)
        core = (155, 242, 255, 255) if infused else (75, 86, 98, 255)
        core_hi = (235, 252, 255, 255) if infused else (105, 118, 130, 255)
        d.rectangle([0, 0, 15, 15], fill=core)
        d.rectangle([3, 3, 12, 12], fill=core_hi)
        d.rectangle([0, 0, 15, 2], fill=frame)
        d.rectangle([0, 13, 15, 15], fill=frame)
        d.rectangle([0, 0, 2, 15], fill=frame)
        d.rectangle([13, 0, 15, 15], fill=frame)
        d.line([(7, 2), (7, 13)], fill=trim)
        d.line([(8, 2), (8, 13)], fill=frame)
        name = "sphere_lantern_infused.png" if infused else "sphere_lantern_dun.png"
        out = ASSETS / "textures" / "block" / name
        ensure_parent(out)
        img.save(out)

    skin = Image.new("RGBA", (64, 64), (175, 225, 255, 150))
    px = skin.load()
    for y in range(64):
        for x in range(64):
            shimmer = 22 if (x + y) % 4 == 0 else 0
            px[x, y] = (min(255, 185 + shimmer), min(255, 215 + shimmer), 255, 155)
    px[10, 11] = (255, 255, 255, 240)
    px[13, 11] = (255, 255, 255, 240)
    out = ASSETS / "textures" / "entity" / "illusion_decoy.png"
    ensure_parent(out)
    skin.save(out)


# ---------------------------------------------------------------------------
# 2. 3D SHARDBLADE JSON MODEL BUILDERS
# ---------------------------------------------------------------------------

def uv_box(frm, to, uv_rect, tex="#blade", rot=None):
    el = {
        "from": frm,
        "to": to,
        "faces": {
            face: {"uv": uv_rect, "texture": tex}
            for face in ("north", "east", "south", "west", "up", "down")
        },
    }
    if rot:
        el["rotation"] = rot
    return el


UV_BLADE = [0, 0, 8, 8]
UV_HILT = [8, 0, 16, 8]
UV_ACCENT = [0, 8, 8, 16]
UV_GEM = [8, 8, 16, 16]

SHARDBLADE_DISPLAY = {
    "thirdperson_righthand": {"rotation": [0, -90, 0], "translation": [0, 6.0, 1.5], "scale": [1.05, 1.05, 1.05]},
    "thirdperson_lefthand": {"rotation": [0, 90, 0], "translation": [0, 6.0, 1.5], "scale": [1.05, 1.05, 1.05]},
    "firstperson_righthand": {"rotation": [-8, -82, 8], "translation": [2.2, 4.5, -1.0], "scale": [0.85, 0.85, 0.85]},
    "firstperson_lefthand": {"rotation": [-8, 98, -8], "translation": [2.2, 4.5, -1.0], "scale": [0.85, 0.85, 0.85]},
    "ground": {"rotation": [0, 0, 45], "translation": [0, 4.5, 0], "scale": [0.65, 0.65, 0.65]},
    "gui": {"rotation": [20, 35, -40], "translation": [0.5, -1.8, 0], "scale": [0.44, 0.44, 0.44]},
    "fixed": {"rotation": [0, 0, -45], "translation": [0, -1.5, 0], "scale": [0.55, 0.55, 0.55]},
}

SPEAR_DISPLAY = {
    "thirdperson_righthand": {"rotation": [0, -90, 0], "translation": [0, 5.0, 1.5], "scale": [1.08, 1.08, 1.08]},
    "thirdperson_lefthand": {"rotation": [0, 90, 0], "translation": [0, 5.0, 1.5], "scale": [1.08, 1.08, 1.08]},
    "firstperson_righthand": {"rotation": [-12, -85, 10], "translation": [2.0, 4.0, -0.5], "scale": [0.82, 0.82, 0.82]},
    "firstperson_lefthand": {"rotation": [-12, 95, -10], "translation": [2.0, 4.0, -0.5], "scale": [0.82, 0.82, 0.82]},
    "ground": {"rotation": [0, 0, 45], "translation": [0, 4.0, 0], "scale": [0.62, 0.62, 0.62]},
    "gui": {"rotation": [15, 30, -42], "translation": [0.8, -1.8, 0], "scale": [0.42, 0.42, 0.42]},
    "fixed": {"rotation": [0, 0, -45], "translation": [0, -1.5, 0], "scale": [0.52, 0.52, 0.52]},
}


def build_alethi_shardblade_elements():
    return [
        uv_box([6.8, -10.5, 6.8], [9.2, -8.5, 9.2], UV_HILT),
        uv_box([7.1, -11.6, 7.1], [8.9, -10.2, 8.9], UV_GEM),
        uv_box([7.2, -8.5, 7.2], [8.8, -1.0, 8.8], UV_HILT),
        uv_box([6.5, -1.0, 6.8], [9.5, 0.8, 9.2], UV_HILT),
        uv_box([2.2, -0.4, 7.0], [7.2, 1.1, 9.0], UV_HILT, rot={"origin": [7.0, 0.3, 8.0], "axis": "z", "angle": 22.5}),
        uv_box([8.8, -0.4, 7.0], [13.8, 1.1, 9.0], UV_HILT, rot={"origin": [9.0, 0.3, 8.0], "axis": "z", "angle": -22.5}),
        uv_box([6.2, 0.8, 7.55], [9.8, 12.0, 8.45], UV_BLADE),
        uv_box([7.3, 0.8, 7.3], [8.7, 16.0, 8.7], UV_ACCENT),
        uv_box([6.4, 12.0, 7.6], [9.9, 22.0, 8.4], UV_BLADE),
        uv_box([6.8, 22.0, 7.65], [9.6, 27.5, 8.35], UV_BLADE),
        uv_box([7.3, 27.5, 7.7], [9.1, 31.2, 8.3], UV_BLADE, rot={"origin": [8.0, 27.5, 8.0], "axis": "z", "angle": -22.5}),
    ]


def build_oathbringer_elements():
    return [
        uv_box([6.4, -11.0, 6.6], [9.6, -8.5, 9.4], UV_HILT),
        uv_box([7.0, -12.2, 7.0], [9.0, -10.8, 9.0], UV_GEM),
        uv_box([7.1, -8.5, 7.1], [8.9, -0.8, 8.9], UV_HILT),
        uv_box([1.8, -0.8, 6.8], [14.2, 1.2, 9.2], UV_HILT),
        uv_box([1.5, 0.5, 7.0], [3.5, 2.8, 9.0], UV_HILT, rot={"origin": [2.5, 1.0, 8.0], "axis": "z", "angle": -22.5}),
        uv_box([12.5, 0.5, 7.0], [14.5, 2.8, 9.0], UV_HILT, rot={"origin": [13.5, 1.0, 8.0], "axis": "z", "angle": 22.5}),
        uv_box([5.4, 1.2, 7.45], [10.6, 13.0, 8.55], UV_BLADE),
        uv_box([7.1, 1.2, 7.2], [8.9, 19.0, 8.8], UV_ACCENT),
        uv_box([5.6, 13.0, 7.5], [10.8, 23.0, 8.5], UV_BLADE),
        uv_box([9.5, 20.5, 7.55], [12.8, 23.5, 8.45], UV_BLADE, rot={"origin": [10.0, 22.0, 8.0], "axis": "z", "angle": 22.5}),
        uv_box([6.2, 23.0, 7.6], [10.0, 28.5, 8.4], UV_BLADE),
        uv_box([6.9, 28.5, 7.7], [9.1, 31.8, 8.3], UV_BLADE),
    ]


def build_sunraiser_elements():
    return [
        uv_box([6.8, -10.5, 6.8], [9.2, -8.8, 9.2], UV_HILT),
        uv_box([7.1, -11.7, 7.1], [8.9, -10.3, 8.9], UV_GEM),
        uv_box([7.3, -8.8, 7.3], [8.7, -0.6, 8.7], UV_HILT),
        uv_box([5.8, -0.8, 6.9], [10.2, 1.4, 9.1], UV_HILT),
        uv_box([2.0, -0.1, 7.2], [6.2, 1.1, 8.8], UV_ACCENT, rot={"origin": [6.0, 0.5, 8.0], "axis": "z", "angle": 22.5}),
        uv_box([9.8, -0.1, 7.2], [14.0, 1.1, 8.8], UV_ACCENT, rot={"origin": [10.0, 0.5, 8.0], "axis": "z", "angle": -22.5}),
        uv_box([3.2, 1.2, 7.3], [6.0, 2.2, 8.7], UV_ACCENT, rot={"origin": [5.8, 1.4, 8.0], "axis": "z", "angle": 45}),
        uv_box([10.0, 1.2, 7.3], [12.8, 2.2, 8.7], UV_ACCENT, rot={"origin": [10.2, 1.4, 8.0], "axis": "z", "angle": -45}),
        uv_box([6.5, 1.4, 7.55], [9.5, 13.5, 8.45], UV_BLADE),
        uv_box([7.5, 1.4, 7.35], [8.5, 24.0, 8.65], UV_ACCENT),
        uv_box([6.8, 13.5, 7.6], [9.7, 24.0, 8.4], UV_BLADE),
        uv_box([7.3, 24.0, 7.68], [9.4, 31.4, 8.32], UV_BLADE, rot={"origin": [8.2, 24.0, 8.0], "axis": "z", "angle": -22.5}),
    ]


def build_sylblade_elements():
    return [
        uv_box([7.1, -10.8, 7.1], [8.9, -8.6, 8.9], UV_GEM),
        uv_box([7.35, -8.6, 7.35], [8.65, -0.6, 8.65], UV_HILT),
        uv_box([6.4, -0.7, 7.0], [9.6, 1.1, 9.0], UV_HILT),
        uv_box([2.2, 0.0, 7.3], [6.8, 1.2, 8.7], UV_ACCENT, rot={"origin": [6.6, 0.5, 8.0], "axis": "z", "angle": 22.5}),
        uv_box([9.2, -0.2, 7.3], [13.8, 1.0, 8.7], UV_ACCENT, rot={"origin": [9.4, 0.4, 8.0], "axis": "z", "angle": 22.5}),
        uv_box([7.3, -0.3, 6.8], [8.7, 0.9, 9.2], UV_GEM),
        uv_box([6.6, 1.1, 7.6], [9.4, 15.0, 8.4], UV_BLADE),
        uv_box([7.55, 1.1, 7.4], [8.45, 25.0, 8.6], UV_ACCENT),
        uv_box([6.9, 15.0, 7.65], [9.1, 25.5, 8.35], UV_BLADE),
        uv_box([7.3, 25.5, 7.7], [8.7, 31.6, 8.3], UV_BLADE),
    ]


def build_sylspear_elements():
    return [
        uv_box([7.2, -14.5, 7.2], [8.8, -11.5, 8.8], UV_GEM),
        uv_box([7.45, -11.5, 7.45], [8.55, 16.5, 8.55], UV_HILT),
        uv_box([7.2, 1.0, 7.2], [8.8, 2.2, 8.8], UV_ACCENT),
        uv_box([7.2, 11.0, 7.2], [8.8, 12.2, 8.8], UV_ACCENT),
        uv_box([6.4, 16.0, 7.0], [9.6, 18.2, 9.0], UV_HILT),
        uv_box([4.2, 16.8, 7.4], [6.8, 18.0, 8.6], UV_ACCENT, rot={"origin": [6.6, 17.4, 8.0], "axis": "z", "angle": 45}),
        uv_box([9.2, 16.8, 7.4], [11.8, 18.0, 8.6], UV_ACCENT, rot={"origin": [9.4, 17.4, 8.0], "axis": "z", "angle": -45}),
        uv_box([6.3, 18.2, 7.55], [9.7, 23.5, 8.45], UV_BLADE),
        uv_box([6.8, 23.5, 7.62], [9.2, 27.8, 8.38], UV_BLADE),
        uv_box([7.35, 27.8, 7.7], [8.65, 31.9, 8.3], UV_BLADE),
        uv_box([7.6, 18.2, 7.35], [8.4, 29.0, 8.65], UV_GEM),
    ]


def build_patternblade_elements():
    return [
        uv_box([7.0, -10.8, 7.0], [9.0, -8.6, 9.0], UV_GEM, rot={"origin": [8.0, -9.7, 8.0], "axis": "z", "angle": 45}),
        uv_box([7.35, -8.6, 7.35], [8.65, -0.8, 8.65], UV_HILT),
        uv_box([5.2, -2.0, 7.2], [10.8, 3.6, 8.8], UV_HILT, rot={"origin": [8.0, 0.8, 8.0], "axis": "z", "angle": 45}),
        uv_box([6.5, -0.7, 6.9], [9.5, 2.3, 9.1], UV_GEM, rot={"origin": [8.0, 0.8, 8.0], "axis": "z", "angle": 45}),
        uv_box([6.6, 1.8, 7.6], [9.4, 15.5, 8.4], UV_BLADE),
        uv_box([7.55, 1.8, 7.38], [8.45, 24.5, 8.62], UV_ACCENT),
        uv_box([7.0, 15.5, 7.65], [9.0, 25.5, 8.35], UV_BLADE),
        uv_box([7.4, 25.5, 7.72], [8.6, 31.4, 8.28], UV_BLADE),
    ]


def build_wyndleblade_elements():
    return [
        uv_box([6.6, -13.5, 6.6], [9.4, -10.8, 9.4], UV_GEM, rot={"origin": [8.0, -12.0, 8.0], "axis": "z", "angle": 45}),
        uv_box([7.25, -10.8, 7.25], [8.75, 24.5, 8.75], UV_BLADE),
        uv_box([6.9, -4.0, 6.9], [9.1, -2.2, 9.1], UV_ACCENT),
        uv_box([6.9, 5.0, 6.9], [9.1, 6.8, 9.1], UV_ACCENT),
        uv_box([6.9, 15.0, 6.9], [9.1, 16.8, 9.1], UV_ACCENT),
        uv_box([6.3, 24.5, 7.1], [9.7, 26.8, 8.9], UV_HILT),
        uv_box([5.2, 26.2, 7.3], [7.2, 30.8, 8.7], UV_GEM, rot={"origin": [6.5, 26.5, 8.0], "axis": "z", "angle": 22.5}),
        uv_box([8.8, 26.2, 7.3], [10.8, 30.8, 8.7], UV_GEM, rot={"origin": [9.5, 26.5, 8.0], "axis": "z", "angle": -22.5}),
        uv_box([7.2, 26.5, 7.2], [8.8, 31.5, 8.8], UV_ACCENT),
    ]


def build_jezrien_honorblade_elements():
    return [
        uv_box([7.1, -11.2, 7.1], [8.9, -8.8, 8.9], UV_GEM),
        uv_box([7.35, -8.8, 7.35], [8.65, -0.8, 8.65], UV_HILT),
        uv_box([6.2, -0.8, 6.9], [9.8, 1.2, 9.1], UV_HILT),
        uv_box([1.8, 0.2, 7.25], [6.6, 1.4, 8.75], UV_ACCENT, rot={"origin": [6.4, 0.6, 8.0], "axis": "z", "angle": 22.5}),
        uv_box([9.4, 0.2, 7.25], [14.2, 1.4, 8.75], UV_ACCENT, rot={"origin": [9.6, 0.6, 8.0], "axis": "z", "angle": -22.5}),
        uv_box([2.6, 1.4, 7.35], [6.0, 2.4, 8.65], UV_GEM, rot={"origin": [5.8, 1.6, 8.0], "axis": "z", "angle": 45}),
        uv_box([10.0, 1.4, 7.35], [13.4, 2.4, 8.65], UV_GEM, rot={"origin": [10.2, 1.6, 8.0], "axis": "z", "angle": -45}),
        uv_box([6.7, 1.2, 7.62], [9.3, 14.5, 8.38], UV_BLADE),
        uv_box([7.6, 1.2, 7.42], [8.4, 25.5, 8.58], UV_GEM),
        uv_box([7.0, 14.5, 7.66], [9.2, 25.5, 8.34], UV_BLADE),
        uv_box([7.4, 25.5, 7.72], [9.0, 31.6, 8.28], UV_BLADE, rot={"origin": [8.1, 25.5, 8.0], "axis": "z", "angle": -22.5}),
    ]


def generate_all_3d_shardblades():
    specs = [
        ("alethi_shardblade", 0x9EB2C4, 0xD8E8F5, 0x4A5463, 0x1CC95B, False, build_alethi_shardblade_elements, SHARDBLADE_DISPLAY),
        ("oathbringer", 0x8F98A3, 0xD2D8E0, 0x9C7A3C, 0xE62238, False, build_oathbringer_elements, SHARDBLADE_DISPLAY),
        ("sunraiser", 0xD9C896, 0xFFF2B8, 0xD4A22A, 0xF5D742, True, build_sunraiser_elements, SHARDBLADE_DISPLAY),
        ("sylblade", 0x8ED8FF, 0xE6F9FF, 0x4F90C8, 0x26A9FF, True, build_sylblade_elements, SHARDBLADE_DISPLAY),
        ("sylspear", 0x8ED8FF, 0xE6F9FF, 0x4A88BE, 0x3BD5FF, True, build_sylspear_elements, SPEAR_DISPLAY),
        ("patternblade", 0x433B4A, 0xC9B8D4, 0x2B1E2E, 0xD93860, True, build_patternblade_elements, SHARDBLADE_DISPLAY),
        ("wyndleblade", 0x80E0A8, 0xD6FFE8, 0x3C8A5C, 0x26D96B, True, build_wyndleblade_elements, SPEAR_DISPLAY),
        ("jezrien_honorblade", 0xD8F2FF, 0xFFFFFF, 0xA8C8E0, 0x7AE6FF, True, build_jezrien_honorblade_elements, SHARDBLADE_DISPLAY),
    ]

    for blade_id, blade_hex, edge_hex, hilt_hex, gem_hex, glow, builder, display in specs:
        tex_path = ASSETS / "textures" / "item" / f"{blade_id}.png"
        make_blade_texture(tex_path, blade_hex, edge_hex, hilt_hex, gem_hex, glow=glow)

        model = {
            "credit": "Stormlight Archive Mod — 3D Shardblade",
            "textures": {
                "blade": f"stormlight:item/{blade_id}",
                "particle": f"stormlight:item/{blade_id}",
            },
            "elements": builder(),
            "display": display,
        }
        write_json(ASSETS / "models" / "item" / f"{blade_id}.json", model)


# ---------------------------------------------------------------------------
# 3. MODELS, BLOCKSTATES, LANG, RECIPES, LOOT, TAGS, WORLDGEN
# ---------------------------------------------------------------------------

def generate_blocks_and_items_models():
    for pid, _, infused_hex, _ in POLESTONES:
        make_polestone_texture(ASSETS / "textures" / "item" / f"{pid}_polestone.png", infused_hex)
        write_json(ASSETS / "models" / "item" / f"{pid}_polestone.json", {
            "parent": "minecraft:item/generated",
            "textures": {"layer0": f"stormlight:item/{pid}_polestone"},
        })

    for denom in ("chip", "mark", "broam"):
        write_json(ASSETS / "models" / "item" / f"sphere_{denom}.json", {
            "parent": "minecraft:item/generated",
            "textures": {
                "layer0": f"stormlight:item/sphere_{denom}_glass",
                "layer1": f"stormlight:item/sphere_{denom}_gem",
            },
            "overrides": [
                {
                    "predicate": {"stormlight:infused": 1},
                    "model": f"stormlight:item/sphere_{denom}_infused",
                }
            ],
        })
        write_json(ASSETS / "models" / "item" / f"sphere_{denom}_infused.json", {
            "parent": "minecraft:item/generated",
            "textures": {
                "layer0": f"stormlight:item/sphere_{denom}_glass_infused",
                "layer1": f"stormlight:item/sphere_{denom}_gem",
            },
        })

    simple_items = [
        "honorspren_ribbon", "cryptic_pattern", "cultivationspren_vine",
        "shardplate_helm", "shardplate_cuirass", "shardplate_greaves", "shardplate_sabatons",
    ]
    for item_id in simple_items:
        write_json(ASSETS / "models" / "item" / f"{item_id}.json", {
            "parent": "minecraft:item/generated",
            "textures": {"layer0": f"stormlight:item/{item_id}"},
        })

    for ore in ("polestone_ore", "deepslate_polestone_ore"):
        write_json(ASSETS / "blockstates" / f"{ore}.json", {
            "variants": {"": {"model": f"stormlight:block/{ore}"}}
        })
        write_json(ASSETS / "models" / "block" / f"{ore}.json", {
            "parent": "minecraft:block/cube_all",
            "textures": {"all": f"stormlight:block/{ore}"},
        })
        write_json(ASSETS / "models" / "item" / f"{ore}.json", {
            "parent": f"stormlight:block/{ore}"
        })

    write_json(ASSETS / "blockstates" / "sphere_lantern.json", {
        "variants": {
            "infused=false": {"model": "stormlight:block/sphere_lantern_dun"},
            "infused=true": {"model": "stormlight:block/sphere_lantern_infused"},
        }
    })
    for variant in ("dun", "infused"):
        tex = f"stormlight:block/sphere_lantern_{variant}"
        write_json(ASSETS / "models" / "block" / f"sphere_lantern_{variant}.json", {
            "parent": "minecraft:block/block",
            "textures": {"all": tex, "particle": tex},
            "elements": [
                uv_box([3, 0, 3], [13, 2, 13], [0, 13, 16, 16], tex="#all"),
                uv_box([4, 2, 4], [12, 11, 12], [0, 0, 16, 16], tex="#all"),
                uv_box([3, 11, 3], [13, 13, 13], [0, 0, 16, 3], tex="#all"),
                uv_box([6, 13, 7], [10, 15, 9], [0, 0, 4, 4], tex="#all"),
            ],
        })
    write_json(ASSETS / "models" / "item" / "sphere_lantern.json", {
        "parent": "stormlight:block/sphere_lantern_infused"
    })


def generate_lang():
    lang = {
        "itemGroup.stormlight": "Stormlight Archive",
        "key.categories.stormlight": "Stormlight Archive",
        "key.stormlight.draw_stormlight": "Draw Stormlight from Spheres",
        "key.stormlight.cycle_surge": "Cycle Active Surge",
        "key.stormlight.cast_surge": "Cast / Toggle Active Surge",
        "key.stormlight.toggle_shardblade": "Summon / Dismiss Shardblade (Shift: Morph)",
        "key.stormlight.oath_status": "Radiant Oath Status & Words",

        "block.stormlight.sphere_lantern": "Sphere Lantern (Infusion Cage)",
        "block.stormlight.polestone_ore": "Polestone Ore",
        "block.stormlight.deepslate_polestone_ore": "Deepslate Polestone Ore",

        "item.stormlight.sphere_chip": "Rosharan Chip",
        "item.stormlight.sphere_mark": "Rosharan Mark",
        "item.stormlight.sphere_broam": "Rosharan Broam",

        "item.stormlight.honorspren_ribbon": "Honorspren Ribbon",
        "item.stormlight.cryptic_pattern": "Cryptic Pattern",
        "item.stormlight.cultivationspren_vine": "Cultivationspren Vine",

        "item.stormlight.alethi_shardblade": "Alethi Shardblade",
        "item.stormlight.oathbringer": "Oathbringer",
        "item.stormlight.sunraiser": "Sunraiser",
        "item.stormlight.sylblade": "Sylblade",
        "item.stormlight.sylspear": "Sylspear",
        "item.stormlight.patternblade": "Patternblade",
        "item.stormlight.wyndleblade": "Cultivationspren Shardrod",
        "item.stormlight.jezrien_honorblade": "Jezrien's Honorblade",

        "item.stormlight.shardplate_helm": "Shardplate Helm",
        "item.stormlight.shardplate_cuirass": "Shardplate Cuirass",
        "item.stormlight.shardplate_greaves": "Shardplate Greaves",
        "item.stormlight.shardplate_sabatons": "Shardplate Sabatons",

        "entity.stormlight.illusion_decoy": "Lightweaving Illusion",
    }
    for pid, pname, _, _ in POLESTONES:
        lang[f"item.stormlight.{pid}_polestone"] = f"{pname} Polestone"

    write_json(ASSETS / "lang" / "en_us.json", lang)


def generate_data_files():
    write_json(DATA / "recipe" / "sphere_lantern.json", {
        "type": "minecraft:crafting_shaped",
        "pattern": [" I ", "BGB", " I "],
        "key": {
            "I": {"item": "minecraft:iron_ingot"},
            "B": {"item": "minecraft:iron_bars"},
            "G": {"item": "minecraft:glass"},
        },
        "result": {"id": "stormlight:sphere_lantern", "count": 1},
    })

    write_json(DATA / "recipe" / "honorspren_ribbon.json", {
        "type": "minecraft:crafting_shaped",
        "pattern": [" S ", "LPL", " S "],
        "key": {
            "S": {"item": "minecraft:string"},
            "L": {"item": "minecraft:lapis_lazuli"},
            "P": {"item": "stormlight:sapphire_polestone"},
        },
        "result": {"id": "stormlight:honorspren_ribbon", "count": 1},
    })
    write_json(DATA / "recipe" / "cryptic_pattern.json", {
        "type": "minecraft:crafting_shaped",
        "pattern": [" O ", "APA", " O "],
        "key": {
            "O": {"item": "minecraft:obsidian"},
            "A": {"item": "minecraft:amethyst_shard"},
            "P": {"item": "stormlight:garnet_polestone"},
        },
        "result": {"id": "stormlight:cryptic_pattern", "count": 1},
    })
    write_json(DATA / "recipe" / "cultivationspren_vine.json", {
        "type": "minecraft:crafting_shaped",
        "pattern": [" V ", "EPE", " V "],
        "key": {
            "V": {"item": "minecraft:vine"},
            "E": {"item": "minecraft:emerald"},
            "P": {"item": "stormlight:emerald_polestone"},
        },
        "result": {"id": "stormlight:cultivationspren_vine", "count": 1},
    })

    for pid, _, _, _ in POLESTONES:
        gem_id = f"stormlight:{pid}_polestone"
        write_json(DATA / "recipe" / f"{pid}_chip.json", {
            "type": "minecraft:crafting_shaped",
            "pattern": [" G ", "GPG", " G "],
            "key": {"G": {"item": "minecraft:glass_pane"}, "P": {"item": gem_id}},
            "result": {
                "id": "stormlight:sphere_chip",
                "count": 2,
                "components": {"stormlight:sphere_data": {"polestone": pid, "stormlight": 0.0}},
            },
        })
        write_json(DATA / "recipe" / f"{pid}_mark.json", {
            "type": "minecraft:crafting_shaped",
            "pattern": [" G ", "GPG", " G "],
            "key": {"G": {"item": "minecraft:glass"}, "P": {"item": gem_id}},
            "result": {
                "id": "stormlight:sphere_mark",
                "count": 1,
                "components": {"stormlight:sphere_data": {"polestone": pid, "stormlight": 0.0}},
            },
        })
        write_json(DATA / "recipe" / f"{pid}_broam.json", {
            "type": "minecraft:crafting_shaped",
            "pattern": ["GPG", "PBP", "GPG"],
            "key": {
                "G": {"item": "minecraft:glass"},
                "P": {"item": gem_id},
                "B": {"item": "minecraft:gold_nugget"},
            },
            "result": {
                "id": "stormlight:sphere_broam",
                "count": 1,
                "components": {"stormlight:sphere_data": {"polestone": pid, "stormlight": 0.0}},
            },
        })

    write_json(DATA / "loot_table" / "blocks" / "sphere_lantern.json", {
        "type": "minecraft:block",
        "pools": [
            {
                "rolls": 1,
                "entries": [{"type": "minecraft:item", "name": "stormlight:sphere_lantern"}],
                "conditions": [{"condition": "minecraft:survives_explosion"}],
            }
        ],
    })

    ore_entries = [
        {"type": "minecraft:item", "name": f"stormlight:{pid}_polestone", "weight": 2 if pid in ("diamond", "emerald", "sapphire", "ruby") else 1}
        for pid, _, _, _ in POLESTONES
    ]
    for ore in ("polestone_ore", "deepslate_polestone_ore"):
        write_json(DATA / "loot_table" / "blocks" / f"{ore}.json", {
            "type": "minecraft:block",
            "pools": [
                {
                    "rolls": {"type": "minecraft:uniform", "min": 1, "max": 3},
                    "entries": ore_entries,
                    "functions": [
                        {
                            "function": "minecraft:apply_bonus",
                            "enchantment": "minecraft:fortune",
                            "formula": "minecraft:ore_drops",
                        },
                        {"function": "minecraft:explosion_decay"},
                    ],
                }
            ],
        })

    write_json(MC_DATA / "tags" / "block" / "mineable" / "pickaxe.json", {
        "replace": False,
        "values": [
            "stormlight:polestone_ore",
            "stormlight:deepslate_polestone_ore",
            "stormlight:sphere_lantern",
        ],
    })
    write_json(MC_DATA / "tags" / "block" / "needs_iron_tool.json", {
        "replace": False,
        "values": [
            "stormlight:polestone_ore",
            "stormlight:deepslate_polestone_ore",
        ],
    })

    write_json(DATA / "worldgen" / "configured_feature" / "polestone_ore.json", {
        "type": "minecraft:ore",
        "config": {
            "discard_chance_on_air_exposure": 0.0,
            "size": 6,
            "targets": [
                {
                    "target": {"predicate_type": "minecraft:tag_match", "tag": "minecraft:stone_ore_replaceables"},
                    "state": {"Name": "stormlight:polestone_ore"},
                },
                {
                    "target": {"predicate_type": "minecraft:tag_match", "tag": "minecraft:deepslate_ore_replaceables"},
                    "state": {"Name": "stormlight:deepslate_polestone_ore"},
                },
            ],
        },
    })
    write_json(DATA / "worldgen" / "placed_feature" / "polestone_ore.json", {
        "feature": "stormlight:polestone_ore",
        "placement": [
            {"type": "minecraft:count", "count": 9},
            {"type": "minecraft:in_square"},
            {
                "type": "minecraft:height_range",
                "height": {
                    "type": "minecraft:trapezoid",
                    "min_inclusive": {"absolute": -48},
                    "max_inclusive": {"absolute": 48},
                },
            },
            {"type": "minecraft:biome"},
        ],
    })
    write_json(DATA / "neoforge" / "biome_modifier" / "add_polestone_ore.json", {
        "type": "neoforge:add_features",
        "biomes": "#minecraft:is_overworld",
        "features": "stormlight:polestone_ore",
        "step": "underground_ores",
    })


def main():
    make_sphere_textures()
    make_spren_bond_textures()
    make_shardplate_icons_and_armor_layers()
    make_block_and_entity_textures()
    generate_all_3d_shardblades()
    generate_blocks_and_items_models()
    generate_lang()
    generate_data_files()
    print("Successfully generated all Stormlight assets, 3D Shardblade models, textures, recipes, loot tables, and worldgen!")


if __name__ == "__main__":
    main()
