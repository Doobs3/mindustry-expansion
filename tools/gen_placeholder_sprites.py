#!/usr/bin/env python3
"""Generatore di sprite e icone placeholder in formato PNG puro.

Usa esclusivamente la libreria standard Python (struct, zlib) senza dipendenze esterne
come Pillow/PIL, garantendo massima portabilità sia locale che in CI.
"""

from __future__ import annotations

import argparse
import struct
import sys
import zlib
from pathlib import Path


def create_png_rgba(width: int, height: int, pixels: list[tuple[int, int, int, int]]) -> bytes:
    """Genera i byte di un file PNG RGBA a 8-bit per canale."""
    if len(pixels) != width * height:
        raise ValueError(f"Attesi {width * height} pixel, ricevuti {len(pixels)}")

    # Intestazione standard PNG (8 byte)
    signature = b"\x89PNG\r\n\x1a\n"

    # Chunk IHDR (13 byte)
    # Width (4), Height (4), Bit depth (1), Color type (1: 6=RGBA),
    # Compression (1: 0), Filter (1: 0), Interlace (1: 0)
    ihdr_data = struct.pack(">IIBBBBB", width, height, 8, 6, 0, 0, 0)
    ihdr_crc = struct.pack(">I", zlib.crc32(b"IHDR" + ihdr_data) & 0xFFFFFFFF)
    ihdr_chunk = struct.pack(">I", len(ihdr_data)) + b"IHDR" + ihdr_data + ihdr_crc

    # Dati scanline con filtro None (0) per ogni riga
    raw_scanlines = bytearray()
    for y in range(height):
        raw_scanlines.append(0)  # Filter type 0
        row_start = y * width
        for x in range(width):
            r, g, b, a = pixels[row_start + x]
            raw_scanlines.extend((r & 0xFF, g & 0xFF, b & 0xFF, a & 0xFF))

    # Compressione zlib dei dati scanline (IDAT)
    idat_data = zlib.compress(bytes(raw_scanlines), level=9)
    idat_crc = struct.pack(">I", zlib.crc32(b"IDAT" + idat_data) & 0xFFFFFFFF)
    idat_chunk = struct.pack(">I", len(idat_data)) + b"IDAT" + idat_data + idat_crc

    # Chunk IEND (0 byte di dati)
    iend_crc = struct.pack(">I", zlib.crc32(b"IEND") & 0xFFFFFFFF)
    iend_chunk = struct.pack(">I", 0) + b"IEND" + iend_crc

    return signature + ihdr_chunk + idat_chunk + iend_chunk


def generate_icon_pixels(width: int = 64, height: int = 64) -> list[tuple[int, int, int, int]]:
    """Genera una texture per l'icona del mod Quintessence (sfondo scuro industriale e rombo quintessenza ciano/oro)."""
    pixels = []
    center_x = (width - 1) / 2.0
    center_y = (height - 1) / 2.0

    for y in range(height):
        for x in range(width):
            dx = abs(x - center_x)
            dy = abs(y - center_y)
            dist_manhattan = dx + dy
            dist_euclidean = (dx * dx + dy * dy) ** 0.5

            # Bordo esterno arrotondato
            if dist_euclidean > width * 0.48:
                pixels.append((0, 0, 0, 0))  # Trasparente
            elif dist_euclidean > width * 0.45:
                pixels.append((30, 35, 45, 255))  # Cornice esterna scura
            elif dist_manhattan < width * 0.28:
                # Nucleo / rombo centrale: ciano brillante con centro azzurro/bianco
                if dist_manhattan < width * 0.12:
                    pixels.append((220, 250, 255, 255))
                else:
                    pixels.append((0, 210, 230, 255))
            elif dist_manhattan < width * 0.35:
                # Bordo rombo oro/rame industriale
                pixels.append((220, 160, 60, 255))
            else:
                # Sfondo interno piastra scura
                # Sfumatura radiale sottile
                tone = max(20, min(50, int(45 - dist_euclidean * 0.5)))
                pixels.append((tone, tone + 5, tone + 12, 255))

    return pixels


def generate_flat_box_pixels(
    width: int, height: int, fill: tuple[int, int, int, int], border: tuple[int, int, int, int]
) -> list[tuple[int, int, int, int]]:
    """Genera un riquadro con bordo e riempimento per sprite di test."""
    pixels = []
    for y in range(height):
        for x in range(width):
            if x == 0 or y == 0 or x == width - 1 or y == height - 1:
                pixels.append(border)
            elif x == 1 or y == 1 or x == width - 2 or y == height - 2:
                pixels.append(border)
            else:
                pixels.append(fill)
    return pixels


def main() -> int:
    parser = argparse.ArgumentParser(description="Generatore sprite PNG placeholder per Mindustry")
    parser.add_argument("--test", action="store_true", help="Genera l'icona icon.png alla radice ed esegue self-check")
    parser.add_argument("--output", type=str, help="Percorso del file PNG di output")
    parser.add_argument("--width", type=int, default=32, help="Larghezza sprite (default: 32)")
    parser.add_argument("--height", type=int, default=32, help="Altezza sprite (default: 32)")
    parser.add_argument("--color", type=str, default="0,200,220,255", help="Colore RGBA virgola-separato")

    args = parser.parse_args()

    if args.test:
        icon_path = Path("icon.png")
        pixels = generate_icon_pixels(64, 64)
        png_bytes = create_png_rgba(64, 64, pixels)
        icon_path.write_bytes(png_bytes)
        print(f"Icona generata con successo: {icon_path.resolve()} ({len(png_bytes)} bytes)")
        return 0

    if not args.output:
        parser.print_help()
        return 1

    try:
        parts = [int(p.strip()) for p in args.color.split(",")]
        if len(parts) == 3:
            fill = (parts[0], parts[1], parts[2], 255)
        elif len(parts) == 4:
            fill = (parts[0], parts[1], parts[2], parts[3])
        else:
            raise ValueError
    except Exception:
        print("Errore: il colore deve essere nel formato R,G,B o R,G,B,A (0-255)", file=sys.stderr)
        return 1

    border = (max(0, fill[0] - 50), max(0, fill[1] - 50), max(0, fill[2] - 50), fill[3])
    pixels = generate_flat_box_pixels(args.width, args.height, fill, border)
    png_bytes = create_png_rgba(args.width, args.height, pixels)

    out = Path(args.output)
    out.parent.mkdir(parents=True, exist_ok=True)
    out.write_bytes(png_bytes)
    print(f"Sprite salvato in {out.resolve()} ({len(png_bytes)} bytes)")
    return 0


if __name__ == "__main__":
    sys.exit(main())
