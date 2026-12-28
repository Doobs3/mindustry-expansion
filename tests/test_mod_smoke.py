from __future__ import annotations

import json
import os
import shutil
import subprocess
import sys
from pathlib import Path

import pytest


def _run_headless_server(tmp_path: Path) -> tuple[dict, str]:
    repo_root = Path(__file__).resolve().parent.parent
    server_jar = repo_root / "exports" / "mindustry" / "v160" / "server-release.jar"
    assert server_jar.is_file(), f"Server release jar mancante: {server_jar}"

    # Assicura che QuintessenceDesktop.jar esista
    mod_jar = repo_root / "build" / "libs" / "QuintessenceDesktop.jar"
    assert mod_jar.is_file(), f"Mod jar Desktop non compilato: {mod_jar}"

    # Prepara la cartella mods isolata in tmp_path
    mods_dir = tmp_path / "config" / "mods"
    mods_dir.mkdir(parents=True, exist_ok=True)
    target_mod_jar = mods_dir / "QuintessenceDesktop.jar"
    shutil.copy2(mod_jar, target_mod_jar)

    report_file = tmp_path / "report.json"

    # Determina l'eseguibile Java (preferenza per JAVA_HOME se valorizzato)
    java_home = os.environ.get("JAVA_HOME")
    if java_home:
        java_exe = Path(java_home) / "bin" / ("java.exe" if sys.platform == "win32" else "java")
    else:
        java_exe = Path(shutil.which("java") or "java")

    cmd = [
        str(java_exe),
        f"-Dquintessence.report={report_file.resolve()}",
        "-jar",
        str(server_jar.resolve()),
    ]

    result = subprocess.run(
        cmd,
        cwd=tmp_path,
        capture_output=True,
        text=True,
        timeout=30,
        check=False,
    )

    combined_output = f"{result.stdout}\n{result.stderr}"

    assert result.returncode == 0, f"Server terminato con codice {result.returncode}:\n{combined_output}"
    assert report_file.is_file(), f"Report non generato su disco. Output:\n{combined_output}"

    data = json.loads(report_file.read_text(encoding="utf-8"))
    return data, combined_output


@pytest.mark.mod_smoke
def test_mod_loads_in_headless_mindustry_server(tmp_path: Path):
    data, combined_output = _run_headless_server(tmp_path)
    assert data["mod"] == "quintessence"
    assert data["version"] == "0.1.0"
    assert isinstance(data["items"], list)
    assert isinstance(data["blocks"], list)
    assert isinstance(data["liquids"], list)
    assert "Quintessence: generating report" in combined_output or "Quintessence" in combined_output


@pytest.mark.mod_smoke
def test_t1_content_present(tmp_path: Path):
    data, _ = _run_headless_server(tmp_path)

    item_names = {item["name"] for item in data.get("items", [])}
    liquid_names = {liquid["name"] for liquid in data.get("liquids", [])}

    assert "quintessence-iron-ore" in item_names, "Minerale di ferro mancante nei contenuti caricati"
    assert "quintessence-copper-ore" in item_names, "Minerale di rame mancante nei contenuti caricati"
    assert "quintessence-iron" in item_names, "Ferro raffinato mancante nei contenuti caricati"
    assert "quintessence-brine" in liquid_names, "Salamoia mancante nei liquidi caricati"


@pytest.mark.mod_smoke
def test_environment_blocks_present(tmp_path: Path):
    data, _ = _run_headless_server(tmp_path)

    block_names = {block["name"] for block in data.get("blocks", [])}

    expected_blocks = {
        "quintessence-athanor-rock",
        "quintessence-salt-flat",
        "quintessence-shallow-brine",
        "quintessence-deep-brine",
        "quintessence-athanor-cliff",
        "quintessence-ore-iron-poor",
        "quintessence-ore-iron",
        "quintessence-ore-iron-rich",
        "quintessence-ore-copper-poor",
        "quintessence-ore-copper",
        "quintessence-ore-copper-rich",
        "quintessence-ore-coal-poor",
        "quintessence-ore-coal",
        "quintessence-ore-coal-rich",
        "quintessence-ore-wall-iron",
        "quintessence-ore-wall-copper",
    }

    for expected in expected_blocks:
        assert expected in block_names, f"Blocco ambientale/minerario mancante: {expected}"


@pytest.mark.mod_smoke
def test_environment_sprites_match_variants(tmp_path: Path):
    data, _ = _run_headless_server(tmp_path)
    # Mods.getPage in Mindustry v160 assegna a PageType.environment solo i file in sprites/blocks/environment/.
    env_sprites_dir = Path(__file__).resolve().parent.parent / "assets" / "sprites" / "blocks" / "environment"

    ore_without_variants = [
        block["name"]
        for block in data.get("blocks", [])
        if block["name"].startswith("quintessence-ore-") and "variants" not in block
    ]
    assert not ore_without_variants, (
        f"ContentReport non espone 'variants' per questi OreBlock (test cieco): {ore_without_variants}"
    )

    from PIL import Image

    missing: list[str] = []
    opaque_ores: list[str] = []
    for block in data.get("blocks", []):
        if "variants" not in block:
            continue
        short_name = block["name"].removeprefix("quintessence-")
        variants = block["variants"]
        is_ore = block["name"].startswith("quintessence-ore-")
        candidates: list[Path] = []
        if variants == 0:
            candidate = env_sprites_dir / f"{short_name}.png"
            if not candidate.is_file():
                missing.append(f"blocks/environment/{short_name}.png (variants=0)")
            else:
                candidates.append(candidate)
        else:
            for idx in range(1, variants + 1):
                candidate = env_sprites_dir / f"{short_name}{idx}.png"
                if not candidate.is_file():
                    missing.append(f"blocks/environment/{short_name}{idx}.png (variants={variants})")
                else:
                    candidates.append(candidate)

        if is_ore:
            for candidate in candidates:
                with Image.open(candidate).convert("RGBA") as img:
                    alpha = list(img.getdata(3))
                transparent_ratio = sum(1 for a in alpha if a == 0) / len(alpha)
                if transparent_ratio < 0.25:
                    opaque_ores.append(f"{candidate.name} ({transparent_ratio:.0%} trasparente)")

    assert not missing, (
        f"Sprite ambiente mancanti o nella cartella sbagliata (causa 'oh no' / 'Wrong texture folder'): {missing}"
    )
    assert not opaque_ores, (
        f"Sprite ore-* con sfondo opaco (devono avere >= 25% pixel trasparenti): {opaque_ores}"
    )


@pytest.mark.mod_smoke
def test_athanor_planet_registered(tmp_path: Path):
    data, _ = _run_headless_server(tmp_path)

    planets = data.get("planets", [])
    planet_map = {p["name"]: p for p in planets}

    assert "quintessence-athanor" in planet_map, (
        f"Pianeta quintessence-athanor mancante. Pianeti caricati: {list(planet_map.keys())}"
    )

    athanor = planet_map["quintessence-athanor"]
    assert athanor["startSector"] == 10, f"startSector errato: {athanor['startSector']} != 10"
    assert athanor.get("accessible") is True, "Athanor deve essere accessibile"
    assert athanor.get("sectorCount", 0) > athanor["startSector"], (
        f"Settore iniziale {athanor['startSector']} fuori range (sectorCount={athanor.get('sectorCount')})"
    )
    # Planets.sun in Mindustry v160 ha raggio 4.0f: Athanor deve orbitare ben oltre Sole + raggio + atmosfera.
    min_safe_orbit = 4.0 + athanor["radius"] + athanor["atmosphereRadOut"]
    assert athanor["orbitRadius"] > min_safe_orbit, (
        f"orbitRadius troppo vicino al Sole: {athanor['orbitRadius']} <= {min_safe_orbit}"
    )
    assert athanor.get("overlapsSibling") is False, (
        "L'orbita di Athanor interseca un altro corpo del sistema solare"
    )
    assert abs(athanor["orbitTime"] - 180.0) < 1e-4, f"orbitTime errato: {athanor['orbitTime']} != 180.0"
    assert athanor["generator"] == "AthanorPlanetGenerator", (
        f"Generatore errato: {athanor['generator']} != AthanorPlanetGenerator"
    )
    assert athanor.get("defaultCore") == "quintessence-core-hearth", (
        f"defaultCore errato: {athanor.get('defaultCore')} != quintessence-core-hearth"
    )


@pytest.mark.mod_smoke
def test_t1_blocks_present(tmp_path: Path):
    data, _ = _run_headless_server(tmp_path)

    block_names = {block["name"] for block in data.get("blocks", [])}

    expected_t1_blocks = {
        # Logistica Solidi
        "quintessence-iron-conveyor",
        "quintessence-iron-router",
        "quintessence-iron-junction",
        "quintessence-iron-distributor",
        "quintessence-iron-sorter",
        # Logistica Fluidi
        "quintessence-iron-conduit",
        "quintessence-iron-liquid-router",
        "quintessence-iron-liquid-junction",
        # Energia
        "quintessence-copper-power-node",
        "quintessence-solar-panel-base",
        "quintessence-coal-generator",
        # Estrazione Mineraria e Pompe
        "quintessence-mechanical-drill",
        "quintessence-plasma-bore",
        "quintessence-mechanical-pump",
        # Fabbriche e Trasformazione
        "quintessence-iron-smelter",
        "quintessence-copper-smelter",
        "quintessence-scrap-separator",
        # Core Iniziale
        "quintessence-core-hearth",
    }

    for expected in expected_t1_blocks:
        assert expected in block_names, f"Blocco T1 operativo mancante nei contenuti caricati: {expected}"

    block_map = {block["name"]: block for block in data.get("blocks", [])}
    assert block_map["quintessence-coal-generator"].get("hasRequiredLiquidConsumer") is True, (
        "coal-generator deve avere un consumer liquido obbligatorio (brine o purified-water)"
    )
    assert block_map["quintessence-ore-wall-iron"].get("wallOre") is True, (
        "ore-wall-iron deve essere marcato come wallOre=true per Plasma Bore"
    )
    assert block_map["quintessence-ore-wall-copper"].get("wallOre") is True, (
        "ore-wall-copper deve essere marcato come wallOre=true per Plasma Bore"
    )


EXPECTED_TECH_TREE_NODES = {
    # Core radice
    "quintessence-core-hearth",
    # Logistica
    "quintessence-iron-conveyor",
    "quintessence-iron-router",
    "quintessence-iron-junction",
    "quintessence-iron-distributor",
    "quintessence-iron-sorter",
    # Fluidi
    "quintessence-iron-conduit",
    "quintessence-iron-liquid-router",
    "quintessence-iron-liquid-junction",
    "quintessence-mechanical-pump",
    # Energia
    "quintessence-solar-panel-base",
    "quintessence-copper-power-node",
    "quintessence-coal-generator",
    # Estrazione
    "quintessence-mechanical-drill",
    "quintessence-plasma-bore",
    # Fabbriche
    "quintessence-iron-smelter",
    "quintessence-copper-smelter",
    "quintessence-scrap-separator",
    # Risorse di ricerca
    "quintessence-iron-ore",
    "quintessence-iron",
    "quintessence-copper-ore",
    "copper",
    "coal",
    "quintessence-brine",
    # Tier 2 Fase 1
    "quintessence-desalinator",
    "quintessence-silicon-arc-furnace",
    "quintessence-mineral-salt",
    "quintessence-purified-water",
    "silicon",
    # Tier 2 Fase 2
    "quintessence-steel",
    "graphite",
    "metaglass",
    "quintessence-steel-smelter",
    "quintessence-graphite-press",
    "quintessence-glass-kiln",
    "quintessence-steel-conveyor",
    "quintessence-steel-conduit",
    # Tier 2 Fase 3
    "quintessence-sodium-battery",
    "quintessence-flywheel",
    "quintessence-grid-breaker",
    "quintessence-dump-load",
    # Tier 2 Fase 4
    "quintessence-steam",
    "quintessence-exhaust-steam",
    "quintessence-high-pressure-plant",
    "quintessence-steam-cogeneration-turbine",
    "quintessence-cooling-tower",
    "quintessence-steel-beam-node",
    "quintessence-steel-beam-tower",
    # Tier 3 (M3)
    "quintessence-bauxite",
    "lead",
    "quintessence-hardened-steel",
    "quintessence-aluminium",
    "quintessence-bioplastic",
    "quintessence-bio-nutrients",
    "quintessence-crude-oil",
    "quintessence-lpg",
    "quintessence-naphtha",
    "quintessence-bitumen",
    "quintessence-hydrogen",
    "quintessence-ozone",
    "quintessence-chlorine",
    "quintessence-caustic-soda",
    "quintessence-nutrient-mixer",
    "quintessence-pneumatic-drill",
    "quintessence-large-plasma-bore",
    "quintessence-rotary-pump",
    "quintessence-oil-extractor",
    "quintessence-hardened-steel-furnace",
    "quintessence-bauxite-electrolyzer",
    "quintessence-lead-battery",
    "quintessence-distillation-tower",
    "quintessence-gas-turbine",
    "quintessence-naphtha-generator",
    "quintessence-pressurized-conduit",
    "quintessence-hydraulic-booster-pump",
    "quintessence-gas-compressor",
    "quintessence-flare-vent",
    "quintessence-vented-liquid-tank",
    "quintessence-electrolyzer-cell",
    "quintessence-chlor-alkali-cell",
    "quintessence-bioplastic-cell",
    "quintessence-biogas-cell",
    # Tier 3 Offshore & Tier 4 (M4)
    "quintessence-algal-biomass",
    "quintessence-titanium-ore",
    "quintessence-uranium-ore",
    "quintessence-titanium",
    "quintessence-carbide",
    "quintessence-silicon-wafer",
    "quintessence-fissile-fuel-rods",
    "quintessence-radioactive-waste",
    "quintessence-depleted-uranium",
    "quintessence-chemical-slag",
    "quintessence-acid",
    "quintessence-acid-waste",
    "quintessence-cryofluid",
    "quintessence-hot-cryofluid",
    "quintessence-offshore-bio-farm",
    "quintessence-offshore-oil-rig",
    "quintessence-coastal-oil-terminal",
    "quintessence-acid-synthesis-reactor",
    "quintessence-cracking-unit",
    "quintessence-bauxite-leaching-vat",
    "quintessence-slag-neutralizer",
    "quintessence-slag-bio-filter",
    "quintessence-bio-filter-cell",
    "quintessence-titanium-purifier",
    "quintessence-carbide-sintering-furnace",
    "quintessence-cryo-mixer",
    "quintessence-cryo-chiller",
    "quintessence-impact-drill",
    "quintessence-blast-drill",
    "quintessence-uranium-centrifuge",
    "quintessence-fission-plant",
    "quintessence-waste-cooling-pool",
    "quintessence-waste-reprocessor",
    "quintessence-hazmat-unit-bay",
    "quintessence-heavy-payload-conveyor",
    "quintessence-heavy-payload-router",
    "quintessence-module-silo",
    "quintessence-mechanical-workshop",
    "quintessence-clean-room",
    "quintessence-ordnance-yard",
    "quintessence-unit-assembler-t4",
    "quintessence-cargo-drone-factory",
    "quintessence-cargo-drone-hangar",
    "quintessence-cargo-drone-dock",
    "quintessence-cargo-load-station",
    "quintessence-cargo-unload-station",
    # Tier 5 Endgame (M5)
    "quintessence-surge-alloy",
    "quintessence-surge-smelter",
    "quintessence-fusion-reactor",
    "quintessence-unit-assembler-t5",
}


@pytest.mark.mod_smoke
def test_tech_tree_coverage(tmp_path: Path):
    data, _ = _run_headless_server(tmp_path)

    planets = data.get("planets", [])
    planet_map = {p["name"]: p for p in planets}

    assert "quintessence-athanor" in planet_map, "Pianeta quintessence-athanor mancante"
    athanor = planet_map["quintessence-athanor"]

    assert athanor.get("hasTechTree") is True, "Tech tree non configurato su Athanor"
    tech_nodes = set(athanor.get("techNodes", []))

    for expected in EXPECTED_TECH_TREE_NODES:
        assert expected in tech_nodes, f"Nodo mancante nel tech tree di Athanor: {expected}"


@pytest.mark.mod_smoke
def test_t2_phase1_content_present(tmp_path: Path):
    data, _ = _run_headless_server(tmp_path)

    item_names = {item["name"] for item in data.get("items", [])}
    liquid_names = {liquid["name"] for liquid in data.get("liquids", [])}
    block_names = {block["name"] for block in data.get("blocks", [])}

    assert "quintessence-mineral-salt" in item_names, "Sale minerale mancante nei contenuti caricati"
    assert "quintessence-purified-water" in liquid_names, "Acqua purificata mancante nei liquidi caricati"
    assert "quintessence-desalinator" in block_names, "Dissalatore mancante nei blocchi caricati"
    assert "quintessence-silicon-arc-furnace" in block_names, "Fornace ad arco silicio mancante nei blocchi caricati"


@pytest.mark.mod_smoke
def test_t2_phase2_content_present(tmp_path: Path):
    data, _ = _run_headless_server(tmp_path)

    item_names = {item["name"] for item in data.get("items", [])}
    block_names = {block["name"] for block in data.get("blocks", [])}

    assert "quintessence-steel" in item_names, "Acciaio mancante nei contenuti caricati"
    expected_blocks = {
        "quintessence-steel-smelter",
        "quintessence-graphite-press",
        "quintessence-glass-kiln",
        "quintessence-steel-conveyor",
        "quintessence-steel-conduit",
    }
    for block_name in expected_blocks:
        assert block_name in block_names, f"Blocco M2-2 mancante nei contenuti caricati: {block_name}"


@pytest.mark.mod_smoke
def test_t2_phase3_content_present(tmp_path: Path):
    data, _ = _run_headless_server(tmp_path)

    block_names = {block["name"] for block in data.get("blocks", [])}

    expected_blocks = {
        "quintessence-sodium-battery",
        "quintessence-flywheel",
        "quintessence-grid-breaker",
        "quintessence-dump-load",
    }
    for block_name in expected_blocks:
        assert block_name in block_names, f"Blocco M2-3 mancante nei contenuti caricati: {block_name}"


@pytest.mark.mod_smoke
def test_t2_phase4_content_present(tmp_path: Path):
    data, _ = _run_headless_server(tmp_path)

    liquid_names = {liquid["name"] for liquid in data.get("liquids", [])}
    block_names = {block["name"] for block in data.get("blocks", [])}

    assert "quintessence-steam" in liquid_names, "Vapore di processo mancante nei liquidi caricati"
    assert "quintessence-exhaust-steam" in liquid_names, "Vapore esausto mancante nei liquidi caricati"

    expected_blocks = {
        "quintessence-high-pressure-plant",
        "quintessence-steam-cogeneration-turbine",
        "quintessence-cooling-tower",
        "quintessence-steel-beam-node",
        "quintessence-steel-beam-tower",
    }
    for block_name in expected_blocks:
        assert block_name in block_names, f"Blocco M2-4 mancante nei contenuti caricati: {block_name}"


@pytest.mark.mod_smoke
def test_t3_content_present(tmp_path: Path):
    data, _ = _run_headless_server(tmp_path)

    item_names = {item["name"] for item in data.get("items", [])}
    liquid_names = {liquid["name"] for liquid in data.get("liquids", [])}
    block_names = {block["name"] for block in data.get("blocks", [])}

    expected_items = {
        "quintessence-bauxite",
        "quintessence-hardened-steel",
        "quintessence-aluminium",
        "quintessence-bioplastic",
    }
    for name in expected_items:
        assert name in item_names, f"Item M3 mancante nei contenuti caricati: {name}"

    expected_liquids = {
        "quintessence-bio-nutrients",
        "quintessence-crude-oil",
        "quintessence-lpg",
        "quintessence-naphtha",
        "quintessence-bitumen",
        "quintessence-hydrogen",
        "quintessence-ozone",
        "quintessence-chlorine",
        "quintessence-caustic-soda",
    }
    for name in expected_liquids:
        assert name in liquid_names, f"Liquido/gas M3 mancante nei contenuti caricati: {name}"

    expected_env = {
        "quintessence-athanor-crude-oil",
        "quintessence-athanor-oil-shale",
        "quintessence-ore-bauxite-poor",
        "quintessence-ore-bauxite",
        "quintessence-ore-bauxite-rich",
        "quintessence-ore-lead-poor",
        "quintessence-ore-lead",
        "quintessence-ore-lead-rich",
        "quintessence-ore-mineral-salt",
        "quintessence-ore-wall-bauxite",
    }
    for name in expected_env:
        assert name in block_names, f"Blocco ambientale M3 mancante nei contenuti caricati: {name}"

    expected_blocks = {
        "quintessence-nutrient-mixer",
        "quintessence-pneumatic-drill",
        "quintessence-large-plasma-bore",
        "quintessence-rotary-pump",
        "quintessence-oil-extractor",
        "quintessence-hardened-steel-furnace",
        "quintessence-bauxite-electrolyzer",
        "quintessence-lead-battery",
        "quintessence-distillation-tower",
        "quintessence-gas-turbine",
        "quintessence-naphtha-generator",
        "quintessence-pressurized-conduit",
        "quintessence-hydraulic-booster-pump",
        "quintessence-gas-compressor",
        "quintessence-flare-vent",
        "quintessence-vented-liquid-tank",
        "quintessence-electrolyzer-cell",
        "quintessence-chlor-alkali-cell",
        "quintessence-bioplastic-cell",
        "quintessence-biogas-cell",
    }
    for name in expected_blocks:
        assert name in block_names, f"Blocco M3 mancante nei contenuti caricati: {name}"


@pytest.mark.mod_smoke
def test_t4_content_present(tmp_path: Path):
    data, _ = _run_headless_server(tmp_path)

    item_names = {item["name"] for item in data.get("items", [])}
    liquid_names = {liquid["name"] for liquid in data.get("liquids", [])}
    block_names = {block["name"] for block in data.get("blocks", [])}
    macromodule_names = {m["name"] for m in data.get("macromodules", [])}
    unit_names = {u["name"] for u in data.get("units", [])}

    for name in {
        "quintessence-algal-biomass",
        "quintessence-titanium-ore",
        "quintessence-uranium-ore",
        "quintessence-titanium",
        "quintessence-carbide",
        "quintessence-silicon-wafer",
        "quintessence-fissile-fuel-rods",
        "quintessence-radioactive-waste",
        "quintessence-depleted-uranium",
        "quintessence-chemical-slag",
    }:
        assert name in item_names, f"Item M4 mancante nei contenuti caricati: {name}"

    for name in {
        "quintessence-acid",
        "quintessence-acid-waste",
        "quintessence-cryofluid",
        "quintessence-hot-cryofluid",
    }:
        assert name in liquid_names, f"Liquido M4 mancante nei contenuti caricati: {name}"

    for name in {
        "quintessence-cargo-drone-t4",
        "quintessence-tanker-barge",
        "quintessence-hazmat-unit",
        "quintessence-ballistic-tank-t4",
    }:
        assert name in unit_names, f"Unità M4 mancante nei contenuti caricati: {name}"

    for name in {
        "quintessence-heavy-mech-frame",
        "quintessence-vectored-propulsion-module",
        "quintessence-avionics-guidance-module",
        "quintessence-kinetic-turret-module",
        "quintessence-saturation-launcher-module",
    }:
        assert name in macromodule_names, f"Macromodulo 2x2 M4 mancante: {name}"
        assert name not in block_names, f"Macromodulo 2x2 non deve comparire come blocco piazzabile: {name}"

    expected_env = {
        "quintessence-athanor-irradiated-ground",
        "quintessence-ore-titanium-poor",
        "quintessence-ore-titanium",
        "quintessence-ore-titanium-rich",
        "quintessence-ore-wall-titanium",
        "quintessence-ore-uranium-poor",
        "quintessence-ore-uranium",
        "quintessence-ore-uranium-rich",
    }
    for name in expected_env:
        assert name in block_names, f"Blocco ambientale M4 mancante: {name}"

    block_map = {block["name"]: block for block in data.get("blocks", [])}
    assert block_map["quintessence-ore-wall-titanium"].get("wallOre") is True

    expected_blocks = {
        "quintessence-offshore-bio-farm",
        "quintessence-offshore-oil-rig",
        "quintessence-coastal-oil-terminal",
        "quintessence-acid-synthesis-reactor",
        "quintessence-cracking-unit",
        "quintessence-bauxite-leaching-vat",
        "quintessence-slag-neutralizer",
        "quintessence-slag-bio-filter",
        "quintessence-bio-filter-cell",
        "quintessence-titanium-purifier",
        "quintessence-carbide-sintering-furnace",
        "quintessence-cryo-mixer",
        "quintessence-cryo-chiller",
        "quintessence-impact-drill",
        "quintessence-blast-drill",
        "quintessence-uranium-centrifuge",
        "quintessence-fission-plant",
        "quintessence-waste-cooling-pool",
        "quintessence-waste-reprocessor",
        "quintessence-hazmat-unit-bay",
        "quintessence-heavy-payload-conveyor",
        "quintessence-heavy-payload-router",
        "quintessence-module-silo",
        "quintessence-mechanical-workshop",
        "quintessence-clean-room",
        "quintessence-ordnance-yard",
        "quintessence-unit-assembler-t4",
        "quintessence-cargo-drone-factory",
        "quintessence-cargo-drone-hangar",
        "quintessence-cargo-drone-dock",
        "quintessence-cargo-load-station",
        "quintessence-cargo-unload-station",
    }
    for name in expected_blocks:
        assert name in block_names, f"Blocco M4 mancante nei contenuti caricati: {name}"


@pytest.mark.mod_smoke
def test_t5_content_present(tmp_path: Path):
    data, _ = _run_headless_server(tmp_path)

    item_names = {item["name"] for item in data.get("items", [])}
    block_names = {block["name"] for block in data.get("blocks", [])}
    macromodule_names = {m["name"] for m in data.get("macromodules", [])}
    unit_names = {u["name"] for u in data.get("units", [])}

    assert "quintessence-surge-alloy" in item_names, "Item T5 surge-alloy mancante"
    assert "quintessence-plasma-colossus-t5" in unit_names, "Unità T5 plasma-colossus-t5 mancante"

    for name in {
        "quintessence-superconducting-coil",
        "quintessence-colossal-chassis",
        "quintessence-directed-beam-projector",
    }:
        assert name in macromodule_names, f"Macromodulo 2x2 T5 mancante: {name}"
        assert name not in block_names, f"Macromodulo 2x2 T5 non deve essere piazzabile: {name}"

    for name in {
        "quintessence-surge-smelter",
        "quintessence-fusion-reactor",
        "quintessence-unit-assembler-t5",
    }:
        assert name in block_names, f"Blocco T5 mancante nei contenuti caricati: {name}"





