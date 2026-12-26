"""Test unitari, CLI e di integrazione per il catalogo JSON ricette di Athanor."""

from __future__ import annotations

import json
import subprocess
import sys
from pathlib import Path

import pytest

REPO_ROOT = Path(__file__).resolve().parent.parent
if str(REPO_ROOT) not in sys.path:
    sys.path.insert(0, str(REPO_ROOT))

from tools import validate_recipes as vr  # noqa: E402

CATALOG_PATH = REPO_ROOT / "docs" / "data" / "athanor_recipes.json"
VALIDATOR_SCRIPT = REPO_ROOT / "tools" / "validate_recipes.py"


def _minimal_valid_catalog() -> dict:
    return {
        "schema_version": 1,
        "planet": "athanor",
        "resources": [
            {
                "id": "iron-ore",
                "name": "Iron Ore",
                "tier": 1,
                "kind": "item",
                "origin": "natural",
                "status": "implemented",
                "vanilla": False,
            },
            {
                "id": "coal",
                "name": "Coal",
                "tier": 1,
                "kind": "item",
                "origin": "natural",
                "status": "implemented",
                "vanilla": True,
            },
            {
                "id": "iron",
                "name": "Iron",
                "tier": 1,
                "kind": "item",
                "origin": "processed",
                "status": "implemented",
                "vanilla": False,
            },
        ],
        "blocks": [
            {
                "id": "iron-smelter",
                "name": "Iron Smelter",
                "tier": 1,
                "size": 2,
                "category": "crafting",
                "power_kw": 0,
                "status": "implemented",
                "build_cost": [{"resource": "iron", "amount": 30}],
            }
        ],
        "recipes": [
            {
                "id": "smelt-iron",
                "block": "iron-smelter",
                "tier": 1,
                "status": "implemented",
                "inputs": [
                    {"resource": "iron-ore", "amount": 1, "unit": "per_cycle"},
                    {"resource": "coal", "amount": 1, "unit": "per_cycle"},
                ],
                "outputs": [
                    {"resource": "iron", "amount": 1, "unit": "per_cycle", "role": "primary"}
                ],
                "cycle_ticks": 60,
            }
        ],
    }


def _issue_codes(issues: list[vr.ValidationIssue]) -> list[str]:
    return [issue.code for issue in issues]


def test_load_catalog_missing_file_raises(tmp_path: Path):
    missing = tmp_path / "non_esiste.json"
    with pytest.raises(FileNotFoundError):
        vr.load_catalog(missing)


def test_load_catalog_corrupted_json_raises(tmp_path: Path):
    broken = tmp_path / "broken.json"
    broken.write_text("{json non valido", encoding="utf-8")
    with pytest.raises(json.JSONDecodeError):
        vr.load_catalog(broken)


def test_validate_catalog_minimal_valid_returns_empty():
    catalog = _minimal_valid_catalog()
    issues = vr.validate_catalog(catalog)
    assert issues == []


def test_validate_catalog_empty_dict_reports_invalid_field():
    issues = vr.validate_catalog({})
    assert "INVALID_FIELD" in _issue_codes(issues)


@pytest.mark.parametrize(
    ("mutator_name", "expected_code"),
    [
        pytest.param("duplicate-resource-id", "DUPLICATE_ID", id="id-risorsa-duplicato"),
        pytest.param("duplicate-block-id", "DUPLICATE_ID", id="id-blocco-duplicato"),
        pytest.param("duplicate-recipe-id", "DUPLICATE_ID", id="id-ricetta-duplicato"),
        pytest.param("invalid-tier", "INVALID_FIELD", id="tier-fuori-range"),
        pytest.param("invalid-kind", "INVALID_FIELD", id="kind-sconosciuto"),
        pytest.param("unknown-block", "UNKNOWN_BLOCK", id="blocco-inesistente"),
        pytest.param("unknown-input-resource", "UNKNOWN_RESOURCE", id="risorsa-input-inesistente"),
        pytest.param("unknown-output-resource", "UNKNOWN_RESOURCE", id="risorsa-output-inesistente"),
        pytest.param("missing-producer", "MISSING_PRODUCER", id="input-senza-produttore"),
        pytest.param("kind-conflict", "KIND_CONFLICT", id="stato-fisico-conflittuale"),
        pytest.param("tier-violation", "TIER_VIOLATION", id="input-tier-superiore"),
        pytest.param("build-cost-tier-violation", "TIER_VIOLATION", id="costo-blocco-tier-superiore"),
        pytest.param("unhandled-byproduct", "UNHANDLED_BYPRODUCT", id="scarto-senza-consumatore-ne-sink"),
    ],
)
def test_validate_catalog_detects_contract_violations(mutator_name: str, expected_code: str):
    catalog = _minimal_valid_catalog()

    if mutator_name == "duplicate-resource-id":
        catalog["resources"].append(dict(catalog["resources"][0]))
    elif mutator_name == "duplicate-block-id":
        catalog["blocks"].append(dict(catalog["blocks"][0]))
    elif mutator_name == "duplicate-recipe-id":
        catalog["recipes"].append(dict(catalog["recipes"][0]))
    elif mutator_name == "invalid-tier":
        catalog["resources"][0]["tier"] = 6
    elif mutator_name == "invalid-kind":
        catalog["resources"][0]["kind"] = "plasma"
    elif mutator_name == "unknown-block":
        catalog["recipes"][0]["block"] = "nonexistent-machine"
    elif mutator_name == "unknown-input-resource":
        catalog["recipes"][0]["inputs"].append({"resource": "ghost-ore", "amount": 1, "unit": "per_cycle"})
    elif mutator_name == "unknown-output-resource":
        catalog["recipes"][0]["outputs"].append({"resource": "ghost-bar", "amount": 1, "unit": "per_cycle", "role": "primary"})
    elif mutator_name == "missing-producer":
        catalog["resources"].append(
            {"id": "acid-waste", "name": "Acid Waste", "tier": 1, "kind": "liquid", "origin": "processed", "status": "implemented", "vanilla": False}
        )
        catalog["recipes"][0]["inputs"].append({"resource": "acid-waste", "amount": 1, "unit": "per_cycle"})
    elif mutator_name == "kind-conflict":
        catalog["recipes"][0]["inputs"][0]["expected_kind"] = "liquid"
    elif mutator_name == "tier-violation":
        catalog["resources"].append(
            {"id": "bauxite", "name": "Bauxite", "tier": 3, "kind": "item", "origin": "natural", "status": "implemented", "vanilla": False}
        )
        catalog["recipes"][0]["inputs"].append({"resource": "bauxite", "amount": 1, "unit": "per_cycle"})
    elif mutator_name == "build-cost-tier-violation":
        catalog["resources"].append(
            {"id": "lead", "name": "Lead", "tier": 3, "kind": "item", "origin": "natural", "status": "implemented", "vanilla": True}
        )
        catalog["blocks"][0]["build_cost"].append({"resource": "lead", "amount": 10})
    elif mutator_name == "unhandled-byproduct":
        catalog["resources"].append(
            {"id": "slag", "name": "Slag", "tier": 1, "kind": "item", "origin": "byproduct", "status": "implemented", "vanilla": False}
        )
        catalog["recipes"][0]["outputs"].append({"resource": "slag", "amount": 1, "unit": "per_cycle", "role": "byproduct"})

    issues = vr.validate_catalog(catalog)
    assert expected_code in _issue_codes(issues), f"Atteso {expected_code}, trovati: {issues}"


def test_validate_catalog_allows_upgrade_optional_higher_tier():
    catalog = _minimal_valid_catalog()
    catalog["resources"].append(
        {"id": "purified-water", "name": "Purified Water", "tier": 2, "kind": "liquid", "origin": "natural", "status": "implemented", "vanilla": False}
    )
    catalog["recipes"][0]["inputs"].append(
        {"resource": "purified-water", "amount": 0.1, "unit": "per_tick", "optional": True, "upgrade_optional": True}
    )
    assert vr.validate_catalog(catalog) == []


def test_validate_catalog_allows_byproduct_with_sink():
    catalog = _minimal_valid_catalog()
    catalog["resources"].append(
        {"id": "ozone", "name": "Ozone", "tier": 1, "kind": "gas", "origin": "byproduct", "status": "implemented", "vanilla": False, "sink": True}
    )
    catalog["recipes"][0]["outputs"].append(
        {"resource": "ozone", "amount": 0.1, "unit": "per_tick", "role": "byproduct"}
    )
    assert vr.validate_catalog(catalog) == []


def test_validate_catalog_only_implemented_ignores_planned_issues():
    catalog = _minimal_valid_catalog()
    catalog["resources"].append(
        {"id": "mystery", "name": "Mystery", "tier": 4, "kind": "item", "origin": "byproduct", "status": "planned", "vanilla": False}
    )
    catalog["recipes"].append(
        {
            "id": "planned-broken",
            "block": "iron-smelter",
            "tier": 2,
            "status": "planned",
            "inputs": [{"resource": "mystery", "amount": 1, "unit": "per_cycle"}],
            "outputs": [{"resource": "mystery", "amount": 1, "unit": "per_cycle", "role": "byproduct"}],
            "cycle_ticks": 60,
        }
    )
    assert vr.validate_catalog(catalog, include_planned=False) == []
    planned_issues = vr.validate_catalog(catalog, include_planned=True)
    assert any(issue.scope == "planned" for issue in planned_issues)


def test_validate_against_content_report_checks_both_directions():
    catalog = _minimal_valid_catalog()
    matching_report = {
        "items": [{"name": "quintessence-iron-ore"}, {"name": "quintessence-iron"}],
        "liquids": [],
        "blocks": [
            {"name": "quintessence-iron-smelter"},
            {"name": "quintessence-athanor-rock"},
            {"name": "quintessence-ore-iron-rich"},
            {"name": "quintessence-salt-flat"},
            {"name": "quintessence-shallow-brine"},
            {"name": "quintessence-deep-brine"},
        ],
    }
    assert vr.validate_against_content_report(catalog, matching_report) == []

    report_missing_block = {
        "items": [{"name": "quintessence-iron-ore"}, {"name": "quintessence-iron"}],
        "liquids": [],
        "blocks": [],
    }
    issues_missing = vr.validate_against_content_report(catalog, report_missing_block)
    assert _issue_codes(issues_missing) == ["CODE_MISMATCH"]

    report_extra_block = {
        "items": [{"name": "quintessence-iron-ore"}, {"name": "quintessence-iron"}],
        "liquids": [],
        "blocks": [
            {"name": "quintessence-iron-smelter"},
            {"name": "quintessence-undocumented-block"},
        ],
    }
    issues_extra = vr.validate_against_content_report(catalog, report_extra_block)
    assert _issue_codes(issues_extra) == ["CODE_MISMATCH"]
    assert "undocumented-block" in issues_extra[0].entity_id


def test_cli_exit_codes_and_strict_planned(tmp_path: Path):
    valid_path = tmp_path / "valid.json"
    valid_path.write_text(json.dumps(_minimal_valid_catalog()), encoding="utf-8")

    ok_run = subprocess.run(
        [sys.executable, str(VALIDATOR_SCRIPT), "--catalog", str(valid_path)],
        capture_output=True,
        text=True,
        check=False,
    )
    assert ok_run.returncode == 0, ok_run.stderr + ok_run.stdout

    planned_issue_cat = _minimal_valid_catalog()
    planned_issue_cat["resources"].append(
        {"id": "acid-waste", "name": "Acid Waste", "tier": 4, "kind": "liquid", "origin": "processed", "status": "planned", "vanilla": False}
    )
    planned_issue_cat["recipes"].append(
        {
            "id": "bio-filter",
            "block": "iron-smelter",
            "tier": 3,
            "status": "planned",
            "inputs": [{"resource": "acid-waste", "amount": 1, "unit": "per_cycle"}],
            "outputs": [],
            "cycle_ticks": 60,
        }
    )
    planned_path = tmp_path / "planned.json"
    planned_path.write_text(json.dumps(planned_issue_cat), encoding="utf-8")

    default_run = subprocess.run(
        [sys.executable, str(VALIDATOR_SCRIPT), "--catalog", str(planned_path)],
        capture_output=True,
        text=True,
        check=False,
    )
    assert default_run.returncode == 0, default_run.stderr + default_run.stdout
    assert "MISSING_PRODUCER" in default_run.stdout
    assert "TIER_VIOLATION" in default_run.stdout

    strict_run = subprocess.run(
        [sys.executable, str(VALIDATOR_SCRIPT), "--catalog", str(planned_path), "--strict-planned"],
        capture_output=True,
        text=True,
        check=False,
    )
    assert strict_run.returncode == 1


def test_real_catalog_implemented_chains_valid():
    catalog = vr.load_catalog(CATALOG_PATH)
    issues = vr.validate_catalog(catalog, include_planned=False)
    assert issues == [], f"Errori sulle filiere implementate M1-M2: {issues}"


@pytest.mark.mod_smoke
def test_real_catalog_matches_headless_server_report(tmp_path: Path):
    from tests.test_mod_smoke import _run_headless_server

    catalog = vr.load_catalog(CATALOG_PATH)
    report, _ = _run_headless_server(tmp_path)
    issues = vr.validate_against_content_report(catalog, report)
    assert issues == [], f"Disallineamento catalogo vs ContentReport: {issues}"
