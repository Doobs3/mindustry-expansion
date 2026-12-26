#!/usr/bin/env python3
"""Validatore automatico del catalogo JSON risorse, blocchi e ricette di Athanor."""

from __future__ import annotations

import argparse
import json
import logging
import sys
from dataclasses import dataclass
from pathlib import Path
from typing import Any

logger = logging.getLogger(__name__)

DEFAULT_CATALOG_PATH = Path("docs/data/athanor_recipes.json")
VALID_KINDS = frozenset({"item", "liquid", "gas", "macromodule_2x2"})
VALID_ORIGINS = frozenset({"natural", "processed", "byproduct"})
VALID_STATUSES = frozenset({"implemented", "planned"})
VALID_CATEGORIES = frozenset(
    {"crafting", "power", "production", "distribution", "liquid", "storage", "units", "effect"}
)
VALID_UNITS = frozenset({"per_cycle", "per_tick", "per_second", "priming"})
VALID_ROLES = frozenset({"primary", "byproduct"})
MOD_PREFIX = "quintessence-"
ENVIRONMENT_BLOCK_PREFIXES = ("athanor-", "ore-")
ENVIRONMENT_BLOCK_NAMES = frozenset({"salt-flat", "shallow-brine", "deep-brine"})


@dataclass(frozen=True)
class ValidationIssue:
    """Singola anomalia rilevata dal validatore delle filiere."""

    code: str
    scope: str  # "schema", "implemented", "planned"
    entity_id: str
    message: str


def load_catalog(path: Path) -> dict[str, Any]:
    """Carica il catalogo JSON delle ricette dal percorso indicato."""
    text = path.read_text(encoding="utf-8")
    data = json.loads(text)
    if not isinstance(data, dict):
        raise ValueError(f"Il catalogo {path} deve essere un oggetto JSON.")
    logger.debug("Catalogo caricato da %s", path)
    return data


def _is_valid_tier(value: Any) -> bool:
    return isinstance(value, int) and not isinstance(value, bool) and 1 <= value <= 5


def _index_entries(
    entries: Any,
    section_name: str,
    issues: list[ValidationIssue],
) -> dict[str, dict[str, Any]]:
    indexed: dict[str, dict[str, Any]] = {}
    if not isinstance(entries, list):
        issues.append(
            ValidationIssue("INVALID_FIELD", "schema", section_name, f"Sezione '{section_name}' mancante o non è una lista.")
        )
        return indexed
    for idx, entry in enumerate(entries):
        if not isinstance(entry, dict) or not isinstance(entry.get("id"), str) or not entry["id"].strip():
            issues.append(
                ValidationIssue("INVALID_FIELD", "schema", f"{section_name}[{idx}]", "Voce priva di campo 'id' stringa valida.")
            )
            continue
        entry_id = entry["id"]
        if entry_id in indexed:
            issues.append(
                ValidationIssue("DUPLICATE_ID", "schema", entry_id, f"ID duplicato nella sezione '{section_name}'.")
            )
            continue
        indexed[entry_id] = entry
    return indexed


def _validate_resource_fields(resources: dict[str, dict[str, Any]], issues: list[ValidationIssue]) -> None:
    for res_id, res in resources.items():
        if not _is_valid_tier(res.get("tier")):
            issues.append(ValidationIssue("INVALID_FIELD", "schema", res_id, f"Tier non valido: {res.get('tier')!r}."))
        if res.get("kind") not in VALID_KINDS:
            issues.append(ValidationIssue("INVALID_FIELD", "schema", res_id, f"Kind non valido: {res.get('kind')!r}."))
        if res.get("origin") not in VALID_ORIGINS:
            issues.append(ValidationIssue("INVALID_FIELD", "schema", res_id, f"Origin non valido: {res.get('origin')!r}."))
        if res.get("status") not in VALID_STATUSES:
            issues.append(ValidationIssue("INVALID_FIELD", "schema", res_id, f"Status non valido: {res.get('status')!r}."))


def _validate_block_fields(blocks: dict[str, dict[str, Any]], issues: list[ValidationIssue]) -> None:
    for blk_id, blk in blocks.items():
        if not _is_valid_tier(blk.get("tier")):
            issues.append(ValidationIssue("INVALID_FIELD", "schema", blk_id, f"Tier non valido: {blk.get('tier')!r}."))
        if blk.get("category") not in VALID_CATEGORIES:
            issues.append(
                ValidationIssue("INVALID_FIELD", "schema", blk_id, f"Category non valida: {blk.get('category')!r}.")
            )
        if blk.get("status") not in VALID_STATUSES:
            issues.append(ValidationIssue("INVALID_FIELD", "schema", blk_id, f"Status non valido: {blk.get('status')!r}."))


def _validate_block_costs(
    blocks: dict[str, dict[str, Any]],
    resources: dict[str, dict[str, Any]],
    producers_by_scope: dict[str, set[str]],
    consumers_by_scope: dict[str, set[str]],
    *,
    include_planned: bool,
    issues: list[ValidationIssue],
) -> None:
    for blk_id, blk in blocks.items():
        status = blk.get("status")
        if status == "planned" and not include_planned:
            continue
        scope = "implemented" if status == "implemented" else "planned"
        producers = producers_by_scope[scope]
        consumers = consumers_by_scope[scope]
        blk_tier = blk.get("tier")
        for item in blk.get("build_cost") or []:
            res_id = item.get("resource") if isinstance(item, dict) else None
            if not isinstance(res_id, str) or res_id not in resources:
                issues.append(
                    ValidationIssue("UNKNOWN_RESOURCE", scope, blk_id, f"Risorsa sconosciuta in build_cost: {res_id!r}.")
                )
                continue
            consumers.add(res_id)
            res = resources[res_id]
            res_tier = res.get("tier")
            if _is_valid_tier(blk_tier) and _is_valid_tier(res_tier) and res_tier > blk_tier:
                issues.append(
                    ValidationIssue(
                        "TIER_VIOLATION",
                        scope,
                        blk_id,
                        f"build_cost richiede '{res_id}' (T{res_tier}) su blocco T{blk_tier}.",
                    )
                )
            if res_id not in producers:
                issues.append(
                    ValidationIssue(
                        "MISSING_PRODUCER",
                        scope,
                        blk_id,
                        f"build_cost usa '{res_id}' che non è naturale né prodotta da ricette ({scope}).",
                    )
                )


def _validate_recipes(
    recipes: dict[str, dict[str, Any]],
    blocks: dict[str, dict[str, Any]],
    resources: dict[str, dict[str, Any]],
    producers_by_scope: dict[str, set[str]],
    consumers_by_scope: dict[str, set[str]],
    byproducts_by_scope: dict[str, set[str]],
    *,
    include_planned: bool,
    issues: list[ValidationIssue],
) -> None:
    for rec_id, rec in recipes.items():
        status = rec.get("status")
        if status not in VALID_STATUSES:
            issues.append(ValidationIssue("INVALID_FIELD", "schema", rec_id, f"Status non valido: {status!r}."))
            continue
        if status == "planned" and not include_planned:
            continue
        scope = "implemented" if status == "implemented" else "planned"
        rec_tier = rec.get("tier")
        if not _is_valid_tier(rec_tier):
            issues.append(ValidationIssue("INVALID_FIELD", "schema", rec_id, f"Tier non valido: {rec_tier!r}."))

        block_id = rec.get("block")
        if not isinstance(block_id, str) or block_id not in blocks:
            issues.append(ValidationIssue("UNKNOWN_BLOCK", scope, rec_id, f"Blocco sconosciuto: {block_id!r}."))
        else:
            blk_tier = blocks[block_id].get("tier")
            if _is_valid_tier(rec_tier) and _is_valid_tier(blk_tier) and blk_tier > rec_tier:
                issues.append(
                    ValidationIssue(
                        "TIER_VIOLATION",
                        scope,
                        rec_id,
                        f"Ricetta T{rec_tier} assegnata a blocco '{block_id}' di T{blk_tier}.",
                    )
                )

        for entry in rec.get("inputs") or []:
            _validate_io_entry(
                entry, rec_id, rec_tier, scope, resources, producers_by_scope[scope], consumers_by_scope[scope], issues
            )
        for entry in rec.get("outputs") or []:
            _validate_output_entry(entry, rec_id, scope, resources, byproducts_by_scope[scope], issues)


def _validate_io_entry(
    entry: Any,
    rec_id: str,
    rec_tier: Any,
    scope: str,
    resources: dict[str, dict[str, Any]],
    producers: set[str],
    consumers: set[str],
    issues: list[ValidationIssue],
) -> None:
    if not isinstance(entry, dict) or not isinstance(entry.get("resource"), str):
        issues.append(ValidationIssue("INVALID_FIELD", "schema", rec_id, f"Input non valido: {entry!r}."))
        return
    res_id = entry["resource"]
    if res_id not in resources:
        issues.append(ValidationIssue("UNKNOWN_RESOURCE", scope, rec_id, f"Input sconosciuto: '{res_id}'."))
        return
    unit = entry.get("unit")
    if unit not in VALID_UNITS:
        issues.append(ValidationIssue("INVALID_FIELD", "schema", rec_id, f"Unità input non valida: {unit!r}."))
    consumers.add(res_id)
    res = resources[res_id]
    expected_kind = entry.get("expected_kind")
    if expected_kind is not None and expected_kind != res.get("kind"):
        issues.append(
            ValidationIssue(
                "KIND_CONFLICT",
                scope,
                rec_id,
                f"Input '{res_id}' atteso come '{expected_kind}', definito come '{res.get('kind')}'.",
            )
        )
    res_tier = res.get("tier")
    if (
        not entry.get("upgrade_optional")
        and _is_valid_tier(rec_tier)
        and _is_valid_tier(res_tier)
        and res_tier > rec_tier
    ):
        issues.append(
            ValidationIssue(
                "TIER_VIOLATION",
                scope,
                rec_id,
                f"Ricetta T{rec_tier} consuma '{res_id}' (T{res_tier}) senza 'upgrade_optional'.",
            )
        )
    if res_id not in producers:
        issues.append(
            ValidationIssue(
                "MISSING_PRODUCER",
                scope,
                rec_id,
                f"Input '{res_id}' non è naturale né prodotto da alcuna ricetta ({scope}).",
            )
        )


def _validate_output_entry(
    entry: Any,
    rec_id: str,
    scope: str,
    resources: dict[str, dict[str, Any]],
    byproducts: set[str],
    issues: list[ValidationIssue],
) -> None:
    if not isinstance(entry, dict) or not isinstance(entry.get("resource"), str):
        issues.append(ValidationIssue("INVALID_FIELD", "schema", rec_id, f"Output non valido: {entry!r}."))
        return
    res_id = entry["resource"]
    if res_id not in resources:
        issues.append(ValidationIssue("UNKNOWN_RESOURCE", scope, rec_id, f"Output sconosciuto: '{res_id}'."))
        return
    if entry.get("role") not in VALID_ROLES:
        issues.append(ValidationIssue("INVALID_FIELD", "schema", rec_id, f"Role output non valido: {entry.get('role')!r}."))
    expected_kind = entry.get("expected_kind")
    if expected_kind is not None and expected_kind != resources[res_id].get("kind"):
        issues.append(
            ValidationIssue(
                "KIND_CONFLICT",
                scope,
                rec_id,
                f"Output '{res_id}' atteso come '{expected_kind}', definito come '{resources[res_id].get('kind')}'.",
            )
        )
    if entry.get("role") == "byproduct":
        byproducts.add(res_id)


def _collect_producers(
    resources: dict[str, dict[str, Any]],
    recipes: dict[str, dict[str, Any]],
    *,
    include_planned: bool,
) -> dict[str, set[str]]:
    impl_producers = {
        res_id
        for res_id, res in resources.items()
        if res.get("origin") == "natural" and res.get("status") == "implemented"
    }
    all_producers = {res_id for res_id, res in resources.items() if res.get("origin") == "natural"}
    for rec in recipes.values():
        status = rec.get("status")
        if status not in VALID_STATUSES or (status == "planned" and not include_planned):
            continue
        for out in rec.get("outputs") or []:
            if isinstance(out, dict) and isinstance(out.get("resource"), str):
                all_producers.add(out["resource"])
                if status == "implemented":
                    impl_producers.add(out["resource"])
    return {"implemented": impl_producers, "planned": all_producers}


def validate_catalog(catalog: dict[str, Any], *, include_planned: bool = True) -> list[ValidationIssue]:
    """Valida schema, produttori, stato fisico, ordine tier e gestione scarti."""
    issues: list[ValidationIssue] = []
    if not isinstance(catalog, dict) or not catalog:
        return [ValidationIssue("INVALID_FIELD", "schema", "catalog", "Catalogo vuoto o non valido.")]

    resources = _index_entries(catalog.get("resources"), "resources", issues)
    blocks = _index_entries(catalog.get("blocks"), "blocks", issues)
    recipes = _index_entries(catalog.get("recipes"), "recipes", issues)

    _validate_resource_fields(resources, issues)
    _validate_block_fields(blocks, issues)

    producers_by_scope = _collect_producers(resources, recipes, include_planned=include_planned)
    consumers_by_scope: dict[str, set[str]] = {"implemented": set(), "planned": set()}
    byproducts_by_scope: dict[str, set[str]] = {"implemented": set(), "planned": set()}
    for res_id, res in resources.items():
        if res.get("origin") == "byproduct":
            if res.get("status") == "implemented":
                byproducts_by_scope["implemented"].add(res_id)
            elif include_planned:
                byproducts_by_scope["planned"].add(res_id)

    _validate_block_costs(
        blocks, resources, producers_by_scope, consumers_by_scope, include_planned=include_planned, issues=issues
    )
    _validate_recipes(
        recipes,
        blocks,
        resources,
        producers_by_scope,
        consumers_by_scope,
        byproducts_by_scope,
        include_planned=include_planned,
        issues=issues,
    )

    all_consumers = consumers_by_scope["implemented"] | consumers_by_scope["planned"]
    scopes = ("implemented", "planned") if include_planned else ("implemented",)
    for scope in scopes:
        consumers = consumers_by_scope["implemented"] if scope == "implemented" else all_consumers
        for res_id in sorted(byproducts_by_scope[scope]):
            res = resources.get(res_id, {})
            if res.get("sink") is True or res_id in consumers:
                continue
            issues.append(
                ValidationIssue(
                    "UNHANDLED_BYPRODUCT",
                    scope,
                    res_id,
                    f"Sottoprodotto '{res_id}' privo di consumatori e senza sink dichiarato ({scope}).",
                )
            )
    return issues


def _strip_prefix(name: str) -> str:
    return name[len(MOD_PREFIX) :] if name.startswith(MOD_PREFIX) else name


def _is_environment_block(short_name: str) -> bool:
    return short_name in ENVIRONMENT_BLOCK_NAMES or short_name.startswith(ENVIRONMENT_BLOCK_PREFIXES)


def validate_against_content_report(catalog: dict[str, Any], report: dict[str, Any]) -> list[ValidationIssue]:
    """Confronta gli elementi implemented del catalogo con il ContentReport del server."""
    issues: list[ValidationIssue] = []
    report_items = {_strip_prefix(entry["name"]) for entry in report.get("items", []) if "name" in entry}
    report_liquids = {_strip_prefix(entry["name"]) for entry in report.get("liquids", []) if "name" in entry}
    report_blocks = {
        _strip_prefix(entry["name"])
        for entry in report.get("blocks", [])
        if "name" in entry and not _is_environment_block(_strip_prefix(entry["name"]))
    }

    catalog_items: set[str] = set()
    catalog_liquids: set[str] = set()
    for res in catalog.get("resources", []):
        if res.get("status") != "implemented" or res.get("vanilla") is True:
            continue
        res_id = res["id"]
        if res.get("kind") == "item":
            catalog_items.add(res_id)
            if res_id not in report_items:
                issues.append(ValidationIssue("CODE_MISMATCH", "implemented", res_id, "Item mancante nel ContentReport."))
        elif res.get("kind") in ("liquid", "gas"):
            catalog_liquids.add(res_id)
            if res_id not in report_liquids:
                issues.append(ValidationIssue("CODE_MISMATCH", "implemented", res_id, "Liquido/gas mancante nel ContentReport."))

    for extra in sorted(report_items - catalog_items):
        issues.append(ValidationIssue("CODE_MISMATCH", "implemented", extra, "Item mod nel ContentReport assente dal catalogo."))
    for extra in sorted(report_liquids - catalog_liquids):
        issues.append(ValidationIssue("CODE_MISMATCH", "implemented", extra, "Liquido mod nel ContentReport assente dal catalogo."))

    catalog_blocks = {blk["id"] for blk in catalog.get("blocks", []) if blk.get("status") == "implemented"}
    for missing in sorted(catalog_blocks - report_blocks):
        issues.append(ValidationIssue("CODE_MISMATCH", "implemented", missing, "Blocco mancante nel ContentReport."))
    for extra in sorted(report_blocks - catalog_blocks):
        issues.append(ValidationIssue("CODE_MISMATCH", "implemented", extra, "Blocco mod nel ContentReport assente dal catalogo."))
    return issues


def main(argv: list[str] | None = None) -> int:
    """Entrypoint CLI per validare il catalogo delle ricette di Athanor."""
    logging.basicConfig(level=logging.INFO, format="%(levelname)s %(message)s")
    parser = argparse.ArgumentParser(description="Valida il catalogo JSON risorse, blocchi e ricette di Athanor.")
    parser.add_argument("--catalog", type=Path, default=DEFAULT_CATALOG_PATH, help="Percorso del file JSON catalogo.")
    parser.add_argument("--only-implemented", action="store_true", help="Valida solo schema ed elementi implemented.")
    parser.add_argument("--strict-planned", action="store_true", help="Ritorna exit code 1 anche su issue planned.")
    args = parser.parse_args(argv)

    catalog = load_catalog(args.catalog)
    issues = validate_catalog(catalog, include_planned=not args.only_implemented)
    blocking = [i for i in issues if i.scope in ("schema", "implemented") or (args.strict_planned and i.scope == "planned")]
    planned = [i for i in issues if i.scope == "planned"]

    if not issues:
        print(f"OK: catalogo '{args.catalog}' valido (0 anomalie).")
        return 0

    for issue in issues:
        print(f"[{issue.scope.upper()}] {issue.code} ({issue.entity_id}): {issue.message}")
    print(f"Riepilogo: {len(blocking)} bloccanti, {len(planned)} diagnostiche planned.")
    return 1 if blocking else 0


if __name__ == "__main__":
    raise SystemExit(main())
