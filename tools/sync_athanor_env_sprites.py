#!/usr/bin/env python3
"""Sincronizza e deriva gli sprite ambiente di Athanor dagli asset vanilla di Mindustry (GPLv3).

Legge da: exports/reference_repos/Mindustry/core/assets-raw/sprites/blocks/environment/
Scrive in: assets/sprites/blocks/environment/
"""

from __future__ import annotations

from collections import deque
from pathlib import Path

from PIL import Image

REPO_ROOT = Path(__file__).resolve().parent.parent
VANILLA_ENV_DIR = (
    REPO_ROOT
    / "exports"
    / "reference_repos"
    / "Mindustry"
    / "core"
    / "assets-raw"
    / "sprites"
    / "blocks"
    / "environment"
)
TARGET_ENV_DIR = REPO_ROOT / "assets" / "sprites" / "blocks" / "environment"

OBSOLETE_FILES = [
    "athanor-rock.png",
    "athanor-cliff.png",
    "athanor-oil-shale.png",
    "athanor-irradiated-ground.png",
    "ore-iron-poor.png",
    "ore-iron.png",
    "ore-iron-rich.png",
    "ore-copper-poor.png",
    "ore-copper.png",
    "ore-copper-rich.png",
    "ore-coal-poor.png",
    "ore-coal.png",
    "ore-coal-rich.png",
    "ore-bauxite-poor.png",
    "ore-bauxite.png",
    "ore-bauxite-rich.png",
    "ore-lead-poor.png",
    "ore-lead.png",
    "ore-lead-rich.png",
    "ore-titanium-poor.png",
    "ore-titanium.png",
    "ore-titanium-rich.png",
    "ore-uranium-poor.png",
    "ore-uranium.png",
    "ore-uranium-rich.png",
    "ore-mineral-salt.png",
    "ore-wall-iron.png",
    "ore-wall-copper.png",
    "ore-wall-bauxite.png",
    "ore-wall-titanium.png",
]

DIRECT_COPIES: dict[str, str] = {
    "athanor-rock1.png": "carbon-stone1.png",
    "athanor-rock2.png": "carbon-stone2.png",
    "athanor-rock3.png": "carbon-stone3.png",
    "athanor-rock4.png": "carbon-stone4.png",
    "athanor-cliff1.png": "carbon-wall1.png",
    "athanor-cliff2.png": "carbon-wall2.png",
    "salt-flat.png": "salt.png",
    "athanor-oil-shale1.png": "shale1.png",
    "athanor-oil-shale2.png": "shale2.png",
    "athanor-oil-shale3.png": "shale3.png",
    "athanor-crude-oil.png": "tar.png",
    "shallow-brine.png": "shallow-water.png",
    "deep-brine.png": "deep-water.png",
    # Filoni identici al vanilla (varianti normal)
    "ore-coal1.png": "ore-coal1.png",
    "ore-coal2.png": "ore-coal2.png",
    "ore-coal3.png": "ore-coal3.png",
    "ore-lead1.png": "ore-lead1.png",
    "ore-lead2.png": "ore-lead2.png",
    "ore-lead3.png": "ore-lead3.png",
    "ore-copper1.png": "ore-copper1.png",
    "ore-copper2.png": "ore-copper2.png",
    "ore-copper3.png": "ore-copper3.png",
    "ore-titanium1.png": "ore-titanium1.png",
    "ore-titanium2.png": "ore-titanium2.png",
    "ore-titanium3.png": "ore-titanium3.png",
}

RECOLOR_SPECS: list[tuple[str, str, tuple[str, str, str]]] = [
    ("ore-iron", "ore-tungsten", ("#5c5f6b", "#989aa4", "#c8cdd5")),
    ("ore-bauxite", "ore-beryllium", ("#6e412c", "#a66b4e", "#cc9274")),
    ("ore-uranium", "ore-thorium", ("#385723", "#5c8a3c", "#9be564")),
    ("ore-mineral-salt", "ore-crystal-thorium", ("#bdb3ad", "#e2d7d1", "#faf5f2")),
    ("ore-wall-iron", "ore-wall-tungsten", ("#5c5f6b", "#989aa4", "#c8cdd5")),
    ("ore-wall-copper", "ore-wall-beryllium", ("#9e573a", "#d37f5a", "#f0ad88")),
    ("ore-wall-bauxite", "ore-wall-thorium", ("#6e412c", "#a66b4e", "#cc9274")),
    ("ore-wall-titanium", "ore-wall-graphite", ("#465f9e", "#6d8bd4", "#a3bbf2")),
]

PURITY_ORES = ["iron", "copper", "coal", "bauxite", "lead", "titanium", "uranium"]


def hex_to_rgb(value: str) -> tuple[int, int, int]:
    h = value.lstrip("#")
    return (int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16))


def clamp_u8(val: float) -> int:
    return max(0, min(255, int(round(val))))


def lerp_rgb(
    c0: tuple[int, int, int], c1: tuple[int, int, int], t: float
) -> tuple[int, int, int]:
    return (
        clamp_u8(c0[0] + (c1[0] - c0[0]) * t),
        clamp_u8(c0[1] + (c1[1] - c0[1]) * t),
        clamp_u8(c0[2] + (c1[2] - c0[2]) * t),
    )


def luminance(r: int, g: int, b: int) -> float:
    return 0.2126 * r + 0.7152 * g + 0.0722 * b


def load_vanilla_rgba(filename: str) -> Image.Image:
    path = VANILLA_ENV_DIR / filename
    if not path.is_file():
        raise FileNotFoundError(f"Sprite vanilla mancante: {path}")
    img = Image.open(path).convert("RGBA")
    if img.size != (32, 32):
        raise ValueError(f"Dimensione inattesa per {path.name}: {img.size} != (32, 32)")
    return img


def make_irradiated_ground(src: Image.Image) -> Image.Image:
    base_tint = hex_to_rgb("#5c8a3c")
    vein_tint = hex_to_rgb("#8ab858")
    out = src.copy()
    px = out.load()
    w, h = out.size

    lums = [luminance(*px[x, y][:3]) for y in range(h) for x in range(w)]
    lum_min, lum_max = min(lums), max(lums)
    lum_span = max(1.0, lum_max - lum_min)

    for y in range(h):
        for x in range(w):
            r, g, b, a = px[x, y]
            norm = (luminance(r, g, b) - lum_min) / lum_span
            nr, ng, nb = lerp_rgb((r, g, b), base_tint, 0.22)
            if norm > 0.72:
                vein_t = min(0.45, (norm - 0.72) / 0.28 * 0.45)
                nr, ng, nb = lerp_rgb((nr, ng, nb), vein_tint, vein_t)
            px[x, y] = (nr, ng, nb, a)
    return out


def recolor_ore(
    src: Image.Image, dark_hex: str, mid_hex: str, light_hex: str
) -> Image.Image:
    dark = hex_to_rgb(dark_hex)
    mid = hex_to_rgb(mid_hex)
    light = hex_to_rgb(light_hex)

    out = src.copy()
    px = out.load()
    w, h = out.size

    opaque_lums = [
        luminance(*px[x, y][:3])
        for y in range(h)
        for x in range(w)
        if px[x, y][3] > 0
    ]
    if not opaque_lums:
        raise ValueError("Sprite ore sorgente completamente trasparente")
    lum_min = min(opaque_lums)
    lum_max = max(opaque_lums)
    lum_span = max(1.0, lum_max - lum_min)

    for y in range(h):
        for x in range(w):
            r, g, b, a = px[x, y]
            if a == 0:
                continue
            t = (luminance(r, g, b) - lum_min) / lum_span
            if t < 0.5:
                nr, ng, nb = lerp_rgb(dark, mid, t * 2.0)
            else:
                nr, ng, nb = lerp_rgb(mid, light, (t - 0.5) * 2.0)
            px[x, y] = (nr, ng, nb, a)
    return out


def connected_components_8(img: Image.Image) -> list[list[tuple[int, int]]]:
    px = img.load()
    w, h = img.size
    visited = [[False] * w for _ in range(h)]
    components: list[list[tuple[int, int]]] = []

    for sy in range(h):
        for sx in range(w):
            if visited[sy][sx] or px[sx, sy][3] == 0:
                continue
            queue: deque[tuple[int, int]] = deque([(sx, sy)])
            visited[sy][sx] = True
            comp: list[tuple[int, int]] = []
            while queue:
                cx, cy = queue.popleft()
                comp.append((cx, cy))
                for dy in (-1, 0, 1):
                    for dx in (-1, 0, 1):
                        if dx == 0 and dy == 0:
                            continue
                        nx, ny = cx + dx, cy + dy
                        if 0 <= nx < w and 0 <= ny < h and not visited[ny][nx]:
                            if px[nx, ny][3] > 0:
                                visited[ny][nx] = True
                                queue.append((nx, ny))
            components.append(comp)
    return components


def transparent_ratio(img: Image.Image) -> float:
    alpha = list(img.getdata(3))
    return sum(1 for a in alpha if a == 0) / len(alpha)


def make_poor(src: Image.Image) -> Image.Image:
    w, h = src.size
    comps = connected_components_8(src)
    if not comps:
        raise ValueError("Impossibile derivare ore poor da sprite vuoto")

    def comp_score(comp: list[tuple[int, int]]) -> tuple[float, int]:
        cx = sum(p[0] for p in comp) / len(comp)
        cy = sum(p[1] for p in comp) / len(comp)
        dist = ((cx - 15.5) ** 2 + (cy - 15.5) ** 2) ** 0.5
        return (dist, -len(comp))

    ordered = sorted(comps, key=comp_score)
    if len(ordered) == 1:
        # Un solo cluster: riduciamo in modo deterministico il bordo esterno
        out = src.copy()
        px = out.load()
        for x, y in ordered[0]:
            neighbors = [
                (x + dx, y + dy)
                for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))
                if 0 <= x + dx < w and 0 <= y + dy < h
            ]
            if any(src.getpixel((nx, ny))[3] == 0 for nx, ny in neighbors) and (x + y) % 2 == 0:
                px[x, y] = (0, 0, 0, 0)
            else:
                r, g, b, a = px[x, y]
                px[x, y] = (clamp_u8(r * 0.9), clamp_u8(g * 0.9), clamp_u8(b * 0.9), a)
        return out

    keep_count = max(1, min(len(ordered) - 1, int(round(len(ordered) * 0.55))))
    keep_pixels = {p for comp in ordered[:keep_count] for p in comp}

    out = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    src_px = src.load()
    out_px = out.load()
    for x, y in keep_pixels:
        r, g, b, a = src_px[x, y]
        out_px[x, y] = (clamp_u8(r * 0.9), clamp_u8(g * 0.9), clamp_u8(b * 0.9), a)

    if transparent_ratio(out) < 0.25:
        raise ValueError("Variante poor sotto la soglia di trasparenza del 25%")
    return out


def make_rich(src: Image.Image) -> Image.Image:
    w, h = src.size
    out = src.copy()
    src_px = src.load()
    out_px = out.load()

    opaque: list[tuple[float, int, int, tuple[int, int, int, int]]] = []
    for y in range(h):
        for x in range(w):
            r, g, b, a = src_px[x, y]
            if a > 0:
                opaque.append((luminance(r, g, b), x, y, (r, g, b, a)))
    if not opaque:
        raise ValueError("Impossibile derivare ore rich da sprite vuoto")

    opaque.sort(key=lambda item: (-item[0], item[2], item[1]))
    top_l, _, _, top_rgba = opaque[0]
    min_l = opaque[-1][0]
    upper_threshold = min_l + (top_l - min_l) * 0.60

    highlight = (
        clamp_u8(top_rgba[0] * 1.12),
        clamp_u8(top_rgba[1] * 1.12),
        clamp_u8(top_rgba[2] * 1.12),
        255,
    )

    # Schiarisci leggermente i pixel nella fascia superiore di luminanza
    for lum, x, y, (r, g, b, a) in opaque:
        if lum >= upper_threshold:
            out_px[x, y] = (
                clamp_u8(r * 1.08),
                clamp_u8(g * 1.08),
                clamp_u8(b * 1.08),
                a,
            )

    # Aggiungi fino a ~22% di pixel adiacenti sul lato superiore/destro dei pixel più luminosi
    target_add = max(1, int(round(len(opaque) * 0.22)))
    max_total_opaque = int(w * h * 0.72)  # garantisce >= 28% trasparente
    added = 0
    for _, x, y, _ in opaque:
        if added >= target_add or (len(opaque) + added) >= max_total_opaque:
            break
        for dx, dy in ((0, -1), (1, 0)):
            if added >= target_add or (len(opaque) + added) >= max_total_opaque:
                break
            nx, ny = x + dx, y + dy
            if 1 <= nx <= w - 2 and 1 <= ny <= h - 2 and out_px[nx, ny][3] == 0:
                out_px[nx, ny] = highlight
                added += 1

    if transparent_ratio(out) < 0.25:
        raise ValueError("Variante rich sotto la soglia di trasparenza del 25%")
    return out


def main() -> int:
    if not VANILLA_ENV_DIR.is_dir():
        raise SystemExit(f"Cartella sprite vanilla non trovata: {VANILLA_ENV_DIR}")
    TARGET_ENV_DIR.mkdir(parents=True, exist_ok=True)

    removed = 0
    for name in OBSOLETE_FILES:
        path = TARGET_ENV_DIR / name
        if path.is_file():
            path.unlink()
            removed += 1

    written = 0
    for dst_name, src_name in DIRECT_COPIES.items():
        img = load_vanilla_rgba(src_name)
        img.save(TARGET_ENV_DIR / dst_name)
        written += 1

    for idx in range(1, 5):
        src = load_vanilla_rgba(f"carbon-stone{idx}.png")
        img = make_irradiated_ground(src)
        img.save(TARGET_ENV_DIR / f"athanor-irradiated-ground{idx}.png")
        written += 1

    for dst_prefix, src_prefix, palette in RECOLOR_SPECS:
        for idx in range(1, 4):
            src = load_vanilla_rgba(f"{src_prefix}{idx}.png")
            img = recolor_ore(src, *palette)
            img.save(TARGET_ENV_DIR / f"{dst_prefix}{idx}.png")
            written += 1

    for ore_name in PURITY_ORES:
        for idx in range(1, 4):
            normal_path = TARGET_ENV_DIR / f"ore-{ore_name}{idx}.png"
            normal_img = Image.open(normal_path).convert("RGBA")
            make_poor(normal_img).save(TARGET_ENV_DIR / f"ore-{ore_name}-poor{idx}.png")
            make_rich(normal_img).save(TARGET_ENV_DIR / f"ore-{ore_name}-rich{idx}.png")
            written += 2

    print(f"Sync completato: {written} sprite scritti, {removed} placeholder rimossi.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
