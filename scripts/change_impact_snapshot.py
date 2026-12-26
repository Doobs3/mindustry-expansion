"""Deterministic change impact snapshot and impacted test selector/runner.

Part of ai-dev-framework: do not edit it in the project, it is updated with the kit.

Inspects the Git working tree, the staged changes or a commit range and reports:
- changed files by area (documentation, code, tests, configuration) and correlated tests;
- signals that tests were weakened: new skip/xfail markers, removed assertions,
  removed test functions or files, code changed without any test change;
- changes under the protected paths listed in .ai-dev-framework.json;
- one commit proposal for the whole logical change, with commands for
  PowerShell 5.1 and for bash / PowerShell 7. Untracked files are listed apart:
  the user decides whether they belong to the change.

Can also execute directly the impacted tests or enforce the test quality gate:
    python scripts/change_impact_snapshot.py --check
    python scripts/change_impact_snapshot.py --run-tests
    python scripts/change_impact_snapshot.py --run-tests --staged
    python scripts/change_impact_snapshot.py --run-tests --dry-run
    python scripts/change_impact_snapshot.py --run-tests -- -v -k "test_api"
"""

from __future__ import annotations

import argparse
import ast
import datetime as dt
import json
import os
import re
import shlex
import subprocess
import sys
from dataclasses import dataclass, field
from pathlib import Path
from typing import Any

# Configura stdout/stderr per gestire UTF-8 in modo trasparente su Windows/PowerShell
for _stream in (sys.stdout, sys.stderr):
    if hasattr(_stream, "reconfigure"):
        try:
            _stream.reconfigure(encoding="utf-8", errors="replace")
        except Exception:
            pass

SCHEMA_VERSION = "1"
TOOL_NAME = "change_impact_snapshot"

# Aree dei file modificati: servono a leggere il diff, non a dividere i commit
AREA_DOCS = "Documentation"
AREA_CORE = "Core"
AREA_TESTS = "Tests"
AREA_CONFIG = "Config/Tooling"


@dataclass(frozen=True)
class StructuredMessage:
    """Machine-readable collector warning or error."""

    code: str
    message: str
    path: str | None = None

    def to_payload(self) -> dict[str, str]:
        payload = {"code": self.code, "message": self.message}
        if self.path is not None:
            payload["path"] = self.path
        return payload


@dataclass
class ChangedFile:
    rel_path: str
    change_type: str  # Added (A), Modified (M), Deleted (D), Untracked (?), Renamed (R)
    area: str
    lines_added: int = 0
    lines_deleted: int = 0
    old_path: str | None = None


@dataclass
class CommitProposal:
    files: list[str]
    suggested_type: str
    suggested_message: str
    command_powershell: str
    command_bash: str


@dataclass
class ImpactReport:
    root_label: str
    target: str  # "working-tree", "staged", or commit rev
    files: list[ChangedFile] = field(default_factory=list)
    areas_detected: list[str] = field(default_factory=list)
    correlated_tests: list[str] = field(default_factory=list)
    impacted_tests: list[str] = field(default_factory=list)
    untracked: list[str] = field(default_factory=list)
    commit_proposals: list[CommitProposal] = field(default_factory=list)
    warnings: list[StructuredMessage] = field(default_factory=list)
    errors: list[StructuredMessage] = field(default_factory=list)


def _normalize_rel_path(path_value: str) -> str:
    return path_value.replace("\\", "/").strip("/")


_TEST_DIRS = frozenset({"tests", "test", "__tests__"})
_TEST_NAME_MARKERS = (".test.", ".spec.", "_spec.")
_TEST_NAME_SUFFIXES = ("_test.py", "_test.js", "_test.jsx", "_test.ts", "_test.tsx")
_JS_TS_EXTENSIONS = frozenset({".js", ".jsx", ".ts", ".tsx"})
_CONFIG_SCRIPT_RE = re.compile(r"\.config\.[cm]?[jt]s$", re.IGNORECASE)


def _is_test_path(rel_path: str) -> bool:
    """True when rel_path matches Python or JS/TS test conventions."""
    parts = _normalize_rel_path(rel_path).lower().split("/")
    if any(part in _TEST_DIRS for part in parts[:-1]):
        return True
    name = parts[-1]
    return (
        name.startswith("test_")
        or name.endswith(_TEST_NAME_SUFFIXES)
        or any(marker in name for marker in _TEST_NAME_MARKERS)
    )


def classify_file_area(rel_path: str) -> str:
    """Classify a relative path into one of the 4 atomic commit areas."""
    norm = _normalize_rel_path(rel_path)
    lower = norm.lower()

    # 1. Tests
    if _is_test_path(norm):
        return AREA_TESTS

    # 2. Documentation
    if (
        lower.startswith("docs/")
        or lower.endswith((".md", ".rst", ".txt"))
        or lower in ("readme", "changelog", "license")
    ):
        return AREA_DOCS

    # 3. Config / Tooling / Infrastructure / Adapter
    if (
        norm.startswith(".")
        or "/." in norm
        or lower.startswith("scripts/")
        or lower.endswith((".json", ".yml", ".yaml", ".toml", ".ini", ".cfg"))
        or bool(_CONFIG_SCRIPT_RE.search(lower))
        or lower in ("dockerfile", "makefile")
    ):
        return AREA_CONFIG

    # 4. Core application code
    return AREA_CORE


def _run_git(root: Path, args: list[str]) -> subprocess.CompletedProcess[str]:
    return subprocess.run(
        ["git", "-C", str(root)] + args,
        capture_output=True,
        text=True,
        check=False,
    )


def _get_diff_numstat(root: Path, target_args: list[str]) -> dict[str, tuple[int, int]]:
    """Return {rel_path: (lines_added, lines_deleted)} from git diff --numstat."""
    res = _run_git(root, ["diff", "--numstat"] + target_args)
    numstats: dict[str, tuple[int, int]] = {}
    if res.returncode != 0 or not res.stdout:
        return numstats

    for line in res.stdout.splitlines():
        parts = line.strip().split("\t")
        if len(parts) >= 3:
            add_s, del_s, path_s = parts[0], parts[1], parts[2]
            added = int(add_s) if add_s.isdigit() else 0
            deleted = int(del_s) if del_s.isdigit() else 0
            norm_p = _normalize_rel_path(path_s)
            numstats[norm_p] = (added, deleted)
    return numstats


SENTINEL_EXACT_NAMES = {
    "conftest.py", "pyproject.toml", "setup.cfg", "setup.py", "pytest.ini",
    "tox.ini", ".ai-dev-framework.json", "Pipfile", "poetry.lock", "uv.lock",
}
SENTINEL_PATTERNS = re.compile(r"^(?:requirements.*\.txt|\.env.*)$", re.IGNORECASE)


def is_sentinel_file(rel_path: str) -> bool:
    name = Path(rel_path).name
    return name in SENTINEL_EXACT_NAMES or bool(SENTINEL_PATTERNS.match(name))


def load_manifest(root: Path) -> dict[str, Any]:
    manifest_file = root / ".ai-dev-framework.json"
    if not manifest_file.is_file():
        return {}
    try:
        data = json.loads(manifest_file.read_text(encoding="utf-8"))
        return data if isinstance(data, dict) else {}
    except Exception:
        return {}


def _test_imports_module(test_path: Path, stem: str, module_rel_path: str) -> bool:
    try:
        content = test_path.read_text(encoding="utf-8", errors="replace")
    except Exception:
        return False

    if stem not in content:
        return False

    parts = Path(module_rel_path).with_suffix("").parts
    if parts and parts[0] in ("src", "lib", "app"):
        pkg_dotted = ".".join(parts[1:])
    else:
        pkg_dotted = ".".join(parts)

    try:
        tree = ast.parse(content, filename=str(test_path))
        for node in ast.walk(tree):
            if isinstance(node, ast.Import):
                for alias in node.names:
                    name = alias.name
                    if name == stem or name.endswith(f".{stem}") or name == pkg_dotted:
                        return True
            elif isinstance(node, ast.ImportFrom):
                mod = node.module or ""
                if mod == stem or mod.endswith(f".{stem}") or f".{stem}." in mod or mod == pkg_dotted:
                    return True
                for alias in node.names:
                    if alias.name == stem:
                        return True
    except Exception:
        pattern = rf"\b(import\s+[^;\n]*\b{re.escape(stem)}\b|from\s+[^;\n]*\b{re.escape(stem)}\b\s+import)"
        if re.search(pattern, content):
            return True

    return False


def _js_test_imports_module(test_path: Path, stem: str) -> bool:
    try:
        content = test_path.read_text(encoding="utf-8", errors="replace")
    except Exception:
        return False
    if stem not in content:
        return False
    pattern = rf"""(?:from\s+|(?:require|import)\s*\(\s*)['"][^'"]*(?:^|/){re.escape(stem)}(?:\.[cm]?[jt]sx?)?['"]"""
    return bool(re.search(pattern, content))


def _matches_test_stem(test_name_lower: str, stem_lower: str) -> bool:
    if test_name_lower in (f"test_{stem_lower}.py", f"{stem_lower}_test.py"):
        return True
    if test_name_lower.endswith(".py") and (
        (test_name_lower.startswith("test_") and test_name_lower.endswith(f"_{stem_lower}.py"))
        or test_name_lower.startswith(f"test_{stem_lower}_")
    ):
        return True
    return any(
        test_name_lower in (f"{stem_lower}.test{ext}", f"{stem_lower}.spec{ext}", f"{stem_lower}_test{ext}", f"test_{stem_lower}{ext}")
        for ext in (".js", ".jsx", ".ts", ".tsx")
    )


def _list_repo_test_files(root: Path, test_dir: str) -> list[tuple[str, Path]]:
    test_prefix = f"{_normalize_rel_path(test_dir)}/" if test_dir else ""
    res = subprocess.run(
        ["git", "-C", str(root), "ls-files", "--cached", "--others", "--exclude-standard", "-z"],
        capture_output=True,
        check=False,
    )
    candidates: list[str] = []
    if res.returncode == 0:
        candidates = [_normalize_rel_path(p.decode("utf-8", errors="replace")) for p in res.stdout.split(b"\x00") if p]
    else:
        tests_root = root / test_dir
        if tests_root.is_dir():
            candidates = [_normalize_rel_path(str(p.relative_to(root))) for p in tests_root.rglob("*") if p.is_file()]

    found: list[tuple[str, Path]] = []
    for rel in candidates:
        if not (_is_test_path(rel) or (test_prefix and rel.startswith(test_prefix))):
            continue
        full_p = root / rel
        if full_p.is_file():
            found.append((rel, full_p))
    return found


def find_correlated_tests(root: Path, changed_files: list[ChangedFile], test_dir: str = "tests") -> list[str]:
    """Find existing test files correlated with modified core/config files."""
    repo_tests = _list_repo_test_files(root, test_dir)
    if not repo_tests:
        return []

    modified_rel_paths = {f.rel_path for f in changed_files}
    correlated: set[str] = set()

    for f in changed_files:
        if f.area not in (AREA_CORE, AREA_CONFIG) or f.change_type == "D":
            continue

        stem = Path(f.rel_path).stem
        stem_lower = stem.lower()
        src_ext = Path(f.rel_path).suffix.lower()

        for rel_cand, test_file in repo_tests:
            if rel_cand in modified_rel_paths or rel_cand in correlated:
                continue
            if _matches_test_stem(test_file.name.lower(), stem_lower):
                correlated.add(rel_cand)
                continue
            test_ext = test_file.suffix.lower()
            if test_ext == ".py" and _test_imports_module(test_file, stem, f.rel_path):
                correlated.add(rel_cand)
            elif test_ext in _JS_TS_EXTENSIONS and src_ext in _JS_TS_EXTENSIONS and _js_test_imports_module(test_file, stem):
                correlated.add(rel_cand)

    return sorted(correlated)


def resolve_impacted_tests(root: Path, report: ImpactReport) -> tuple[list[str], str | None]:
    """Resolve the list of tests to run based on Git changes, or fallback reason."""
    manifest = load_manifest(root)
    test_dir = manifest.get("cartella_test", "tests")

    for f in report.files:
        if f.change_type != "D" and is_sentinel_file(f.rel_path):
            return [test_dir], f"Modificata sentinella globale ({f.rel_path}): esecuzione della suite completa."

    direct_tests: list[str] = []
    for f in report.files:
        if f.change_type != "D":
            is_test_file = f.area == AREA_TESTS or f.rel_path.startswith(f"{test_dir}/")
            if is_test_file and (root / f.rel_path).is_file():
                direct_tests.append(f.rel_path)

    correlated = [t for t in report.correlated_tests if (root / t).is_file()]
    all_targets = sorted(set(direct_tests + correlated))

    core_modified = any(f.area == AREA_CORE and f.change_type != "D" for f in report.files)
    if core_modified and not all_targets:
        return [test_dir], "Modifiche a codice applicativo senza test mirati mappati: fallback alla suite completa."

    if not all_targets:
        return [], "Nessun file di codice o di test modificato da verificare."

    return all_targets, None


def _split_cmd(cmd: str) -> list[str]:
    tokens = shlex.split(cmd, posix=(os.name != "nt"))
    return [t[1:-1] if len(t) >= 2 and t[0] == t[-1] and t[0] in ('"', "'") else t for t in tokens]


def resolve_test_runner(root: Path, override: str | None = None) -> list[str]:
    """Resolve test runner command from CLI override, .ai-dev-framework.json or default."""
    if override:
        return _split_cmd(override)
    cmd = load_manifest(root).get("comando_test")
    if isinstance(cmd, list):
        return [str(x) for x in cmd]
    if isinstance(cmd, str) and cmd.strip():
        return _split_cmd(cmd)
    return [sys.executable, "-m", "pytest"]


def run_impacted_tests(
    root: Path,
    report: ImpactReport,
    *,
    runner_override: str | None = None,
    dry_run: bool = False,
    extra_args: list[str] | None = None,
) -> int:
    """Run impacted tests identified in report using configured runner."""
    targets, reason = resolve_impacted_tests(root, report)
    if not targets:
        if reason:
            sys.stdout.write(f"ai-dev-framework: {reason}\n")
        else:
            sys.stdout.write("ai-dev-framework: nessun test correlato o modificato da eseguire.\n")
        return 0

    if reason:
        sys.stdout.write(f"ℹ️  ai-dev-framework: {reason}\n")

    runner = resolve_test_runner(root, override=runner_override)
    full_cmd = runner + targets + (extra_args or [])

    if dry_run:
        sys.stdout.write(f"🔍 Test impattati individuati ({len(targets)} target):\n")
        for t in targets:
            sys.stdout.write(f"   • {t}\n")
        sys.stdout.write(f"🚀 Comando risolto:\n   {' '.join(full_cmd)}\n")
        return 0

    sys.stdout.write(f"🎯 Esecuzione test impattati ({len(targets)} target):\n")
    for t in targets:
        sys.stdout.write(f"   • {t}\n")
    sys.stdout.write(f"🚀 Comando:\n   {' '.join(full_cmd)}\n\n")
    sys.stdout.flush()
    sys.stderr.flush()

    res = subprocess.run(full_cmd, cwd=root)
    return res.returncode


def _parse_name_status_changes(stdout: str, numstats: dict[str, tuple[int, int]]) -> dict[str, ChangedFile]:
    changed: dict[str, ChangedFile] = {}
    for line in stdout.splitlines():
        line = line.strip()
        if not line:
            continue
        parts = line.split(maxsplit=2)
        c_type = parts[0][0]
        p = _normalize_rel_path(parts[-1])
        area = classify_file_area(p)
        add_l, del_l = numstats.get(p, (0, 0))
        changed[p] = ChangedFile(rel_path=p, change_type=c_type, area=area, lines_added=add_l, lines_deleted=del_l)
    return changed


def _collect_working_tree_changes(root: Path) -> dict[str, ChangedFile]:
    changed: dict[str, ChangedFile] = {}
    res = subprocess.run(["git", "-C", str(root), "status", "--porcelain=v1", "-z", "-uall"], capture_output=True)
    numstats_staged = _get_diff_numstat(root, ["--staged", "--"])
    numstats_unstaged = _get_diff_numstat(root, ["--"])
    entries = res.stdout.split(b"\x00")
    idx = 0
    while idx < len(entries):
        raw_entry = entries[idx]
        idx += 1
        if len(raw_entry) < 4:
            continue
        x, y = chr(raw_entry[0]), chr(raw_entry[1])
        p = _normalize_rel_path(raw_entry[3:].decode("utf-8", errors="replace"))
        old_p_norm: str | None = None
        if (x in ("R", "C") or y in ("R", "C")) and idx < len(entries):
            old_p_norm = _normalize_rel_path(entries[idx].decode("utf-8", errors="replace"))
            idx += 1
        c_type = "?" if ("?" in (x, y)) else ("A" if "A" in (x, y) else ("D" if "D" in (x, y) else ("R" if "R" in (x, y) else "M")))
        add_s, del_s = numstats_staged.get(p, (0, 0))
        add_u, del_u = numstats_unstaged.get(p, (0, 0))
        changed[p] = ChangedFile(
            rel_path=p, change_type=c_type, area=classify_file_area(p),
            lines_added=add_s + add_u, lines_deleted=del_s + del_u, old_path=old_p_norm,
        )
    return changed


def collect_impact(
    root: Path,
    *,
    target_mode: str = "working-tree",
    commit_ref: str | None = None,
    check: bool = False,
) -> ImpactReport:
    label = root.name
    report = ImpactReport(root_label=label, target=commit_ref or target_mode)

    # Verifica presenza Git worktree
    git_check = _run_git(root, ["rev-parse", "--is-inside-work-tree"])
    if git_check.returncode != 0 or git_check.stdout.strip() != "true":
        report.errors.append(
            StructuredMessage(code="NOT_A_GIT_REPO", message=f"Path is not a Git repository: {root}")
        )
        return report

    if commit_ref:
        diff_args = [commit_ref] if ".." in commit_ref else [f"{commit_ref}^!"]
        res = _run_git(root, ["diff", "--name-status", *diff_args])
        if res.returncode != 0:
            report.errors.append(
                StructuredMessage(code="GIT_DIFF_FAILED", message=f"Failed to inspect commit '{commit_ref}': {res.stderr.strip()}")
            )
            return report
        numstats = _get_diff_numstat(root, [*diff_args, "--"])
        changed_dict = _parse_name_status_changes(res.stdout, numstats)
    elif target_mode == "staged":
        res = _run_git(root, ["diff", "--name-status", "--staged"])
        numstats = _get_diff_numstat(root, ["--staged", "--"])
        changed_dict = _parse_name_status_changes(res.stdout, numstats)
    else:
        changed_dict = _collect_working_tree_changes(root)

    report.files = sorted(changed_dict.values(), key=lambda f: (f.area, f.rel_path))
    report.areas_detected = sorted({f.area for f in report.files})

    # Identificazione correlazioni con file di test e test impattati
    manifest = load_manifest(root)
    test_dir = manifest.get("cartella_test", "tests")
    report.correlated_tests = find_correlated_tests(root, report.files, test_dir=test_dir)
    targets, _ = resolve_impacted_tests(root, report)
    report.impacted_tests = targets

    report.untracked = [f.rel_path for f in report.files if f.change_type == "?"]
    _check_test_weakening(root, report, target_mode=target_mode, commit_ref=commit_ref, check=check)
    _check_structure_and_entrypoints(root, report)
    _check_diagram_sync(root, report)
    protected = _check_protected_paths(root, report)
    if not commit_ref:
        proposal = build_commit_proposal(report, exclude=protected)
        if proposal.files:
            report.commit_proposals.append(proposal)

    return report


_SKIP_MARKER = re.compile(
    r"pytest\.mark\.(skip|skipif|xfail)\b|pytest\.(skip|xfail)\(|unittest\.skip|\.skipTest\("
    r"|\b(?:it|test|describe)\.(?:skip|todo)\s*\(|\bx(?:it|test|describe)\s*\("
)
_ASSERTION = re.compile(
    r"^\s*assert\b|pytest\.raises\(|pytest\.approx\(|self\.assert\w*\("
    r"|\bexpect\s*\(|\bassert\.\w+\s*\("
)
_TEST_FUNCTION = re.compile(r"^\s*(?:async\s+)?def\s+(test_\w+)")
_ENTRYPOINT_NAMES = {"main.py", "app.py", "cli.py", "__main__.py", "server.py", "wsgi.py", "asgi.py"}


def _diff_target_args(root: Path, target_mode: str, commit_ref: str | None) -> list[str]:
    if commit_ref:
        return [commit_ref] if ".." in commit_ref else [f"{commit_ref}^!"]
    has_head = _run_git(root, ["rev-parse", "--verify", "-q", "HEAD"]).returncode == 0
    return ["HEAD"] if target_mode != "staged" and has_head else ["--staged"]


def _check_structure_and_entrypoints(root: Path, report: ImpactReport) -> None:
    """Segnala se la struttura del progetto o i comandi di avvio non sono stati aggiornati."""
    structure_doc = root / "docs" / "PROJECT_STRUCTURE.md"
    if structure_doc.is_file():
        structural_changes = [f for f in report.files if f.change_type in ("A", "D", "R", "?")]
        if structural_changes and "docs/PROJECT_STRUCTURE.md" not in {f.rel_path for f in report.files}:
            report.warnings.append(StructuredMessage(
                code="STRUCTURE_OUT_OF_SYNC",
                message="File aggiunti, spostati o rimossi senza aggiornare docs/PROJECT_STRUCTURE.md "
                        "(esegui python scripts/structure_sync.py e verifica la tabella 'Dove va un file').",
                path="docs/PROJECT_STRUCTURE.md",
            ))

    changed_paths = {f.rel_path for f in report.files}
    new_entrypoints = [
        f.rel_path for f in report.files
        if f.change_type in ("A", "?") and Path(f.rel_path).name.lower() in _ENTRYPOINT_NAMES
    ]
    if new_entrypoints and not ({"AGENTS.md", "README.md"} & changed_paths):
        report.warnings.append(StructuredMessage(
            code="ENTRYPOINT_WITHOUT_DOCS",
            message=f"Nuovo punto di ingresso ({', '.join(new_entrypoints)}) senza aggiornamento "
                    "dei comandi verificati in AGENTS.md o delle istruzioni in README.md.",
            path=new_entrypoints[0],
        ))

    roadmap_doc = root / "docs" / "ROADMAP.md"
    if roadmap_doc.is_file():
        core_changes = [f for f in report.files if f.area == AREA_CORE]
        if core_changes and "docs/ROADMAP.md" not in changed_paths:
            rm_txt = roadmap_doc.read_text(encoding="utf-8", errors="replace")
            sec_m = re.search(r"(?im)^##\s+in corso\s*$([\s\S]*?)(?:^##\s+|\Z)", rm_txt)
            in_corso_vuoto = sec_m is not None and not re.search(r"(?m)^\s*-\s*\[[ xX]\]", sec_m.group(1))
            has_new_core = any(f.change_type in ("A", "?") for f in core_changes)
            if not in_corso_vuoto or has_new_core:
                report.warnings.append(StructuredMessage(
                    code="ROADMAP_NOT_UPDATED",
                    message="Codice applicativo modificato senza aggiornare docs/ROADMAP.md: "
                            "verifica se lo stato delle attività è cambiato.",
                    path="docs/ROADMAP.md",
                ))


def _check_diagram_sync(root: Path, report: ImpactReport) -> None:
    """Avvisa se moduli applicativi vengono aggiunti/rimossi/rinominati senza aggiornare i doc con Mermaid."""
    docs_dir = root / "docs"
    if not docs_dir.is_dir():
        return
    if not any(f.area == AREA_CORE and f.change_type in ("A", "D", "R", "?") for f in report.files):
        return
    changed_paths = {f.rel_path for f in report.files}
    top_level: list[str] = []
    nested: list[str] = []
    for md_file in sorted(docs_dir.rglob("*.md")):
        if "_bundle" in md_file.parts:
            continue
        rel_md = _normalize_rel_path(str(md_file.relative_to(root)))
        if rel_md in changed_paths or "```mermaid" not in md_file.read_text(encoding="utf-8", errors="replace"):
            continue
        (top_level if md_file.parent == docs_dir else nested).append(rel_md)
    if not top_level and not nested:
        return
    if len(top_level) == 1 and not nested:
        report.warnings.append(StructuredMessage(
            code="DIAGRAM_SYNC_CHECK",
            message=f"Moduli applicativi aggiunti, rinominati o rimossi senza aggiornare {top_level[0]}: "
                    "verifica che i diagrammi Mermaid riflettano ancora il codice o rimuovili se superati.",
            path=top_level[0],
        ))
        return
    parti = [", ".join(top_level)] if top_level else []
    if nested:
        parti.append(f"+{len(nested)} in sottocartelle di docs/" if top_level else f"{len(nested)} file in sottocartelle di docs/")
    solo_path = top_level[0] if len(top_level) == 1 else (nested[0] if not top_level and len(nested) == 1 else None)
    report.warnings.append(StructuredMessage(
        code="DIAGRAM_SYNC_CHECK",
        message=f"Moduli applicativi aggiunti, rinominati o rimossi senza aggiornare i diagrammi Mermaid ({'; '.join(parti)}): "
                "verifica che riflettano ancora il codice o rimuovili se superati.",
        path=solo_path,
    ))


_WEAKENING_ERROR_CODES = {
    "TEST_FILE_DELETED",
    "TEST_SKIP_ADDED",
    "ASSERTIONS_REMOVED",
    "TEST_FUNCTION_REMOVED",
}


def _collect_test_area_totals(root: Path, report: ImpactReport, target_args: list[str]) -> tuple[set[str], int, int, int, int]:
    added_funcs: set[str] = set()
    tot_add_funcs = tot_rem_funcs = tot_add_asserts = tot_rem_asserts = 0
    for f in (x for x in report.files if x.area == AREA_TESTS):
        if f.change_type == "?":
            fp = root / f.rel_path
            add_ln = fp.read_text(encoding="utf-8", errors="replace").splitlines() if fp.is_file() else []
            rem_ln: list[str] = []
        elif f.change_type == "D":
            diff_ln = _run_git(root, ["diff", "-U0", *target_args, "--", f.rel_path]).stdout.splitlines()
            add_ln, rem_ln = [], [ln[1:] for ln in diff_ln if ln.startswith("-") and not ln.startswith("---")]
        else:
            diff_ln = _run_git(root, ["diff", "-U0", *target_args, "--", f.rel_path]).stdout.splitlines()
            add_ln = [ln[1:] for ln in diff_ln if ln.startswith("+") and not ln.startswith("+++")]
            rem_ln = [ln[1:] for ln in diff_ln if ln.startswith("-") and not ln.startswith("---")]
        f_add = [m.group(1) for ln in add_ln if (m := _TEST_FUNCTION.match(ln))]
        f_rem = [m.group(1) for ln in rem_ln if (m := _TEST_FUNCTION.match(ln))]
        added_funcs.update(f_add)
        tot_add_funcs += len(f_add)
        tot_rem_funcs += len(f_rem)
        tot_add_asserts += sum(1 for ln in add_ln if _ASSERTION.search(ln))
        tot_rem_asserts += sum(1 for ln in rem_ln if _ASSERTION.search(ln))
    return added_funcs, tot_add_funcs, tot_rem_funcs, tot_add_asserts, tot_rem_asserts


def _emit_gate_msg(report: ImpactReport, msg: StructuredMessage, check: bool) -> None:
    report.warnings.append(msg)
    if check:
        report.errors.append(msg)


def _check_test_weakening(
    root: Path, report: ImpactReport, *, target_mode: str, commit_ref: str | None, check: bool = False,
) -> None:
    """Flag changes that make tests weaker: the usual way to turn a red suite green without fixing code."""
    if any(f.area == AREA_CORE for f in report.files) and not any(f.area == AREA_TESTS for f in report.files):
        report.warnings.append(StructuredMessage(
            code="CODE_WITHOUT_TESTS",
            message="Codice modificato senza modifiche ai test: verifica che il comportamento nuovo sia coperto.",
        ))
        if check and not report.correlated_tests:
            report.errors.append(StructuredMessage(
                code="CODE_WITHOUT_TESTS",
                message="Gate fallito: codice applicativo modificato o aggiunto senza modifiche ai test né test correlati.",
            ))
    target_args = _diff_target_args(root, target_mode, commit_ref)
    all_added_funcs, tot_add_f, tot_rem_f, tot_add_a, tot_rem_a = _collect_test_area_totals(root, report, target_args)
    for f in (x for x in report.files if x.change_type != "?" and x.area == AREA_TESTS):
        if f.change_type == "D":
            _emit_gate_msg(report, StructuredMessage(code="TEST_FILE_DELETED", message="File di test cancellato.", path=f.rel_path), check)
            continue
        diff = _run_git(root, ["diff", "-U0", *target_args, "--", f.rel_path]).stdout.splitlines()
        added = [line[1:] for line in diff if line.startswith("+") and not line.startswith("+++")]
        removed = [line[1:] for line in diff if line.startswith("-") and not line.startswith("---")]
        if markers := [line.strip() for line in added if _SKIP_MARKER.search(line)]:
            _emit_gate_msg(report, StructuredMessage(
                code="TEST_SKIP_ADDED",
                message=f"Aggiunto skip/xfail ({markers[0][:70]}): ammesso solo per backlog o ambiente, con motivo.",
                path=f.rel_path,
            ), check)
        rem_funcs = {m.group(1) for line in removed if (m := _TEST_FUNCTION.match(line))}
        add_funcs_here = {m.group(1) for line in added if (m := _TEST_FUNCTION.match(line))}
        moved_elsewhere = (rem_funcs - add_funcs_here) & all_added_funcs
        removed_asserts = sum(1 for line in removed if _ASSERTION.search(line))
        added_asserts = sum(1 for line in added if _ASSERTION.search(line))
        if removed_asserts > added_asserts and (not moved_elsewhere or tot_rem_a > tot_add_a):
            _emit_gate_msg(report, StructuredMessage(
                code="ASSERTIONS_REMOVED",
                message=f"Asserzioni tolte {removed_asserts}, aggiunte {added_asserts}: verifica che il test non sia stato indebolito.",
                path=f.rel_path,
            ), check)
        if gone := (rem_funcs - all_added_funcs):
            is_net_loss = tot_rem_f > tot_add_f or tot_rem_a > tot_add_a
            _emit_gate_msg(report, StructuredMessage(
                code="TEST_FUNCTION_REMOVED",
                message=f"Test rimossi o rinominati: {', '.join(sorted(gone))}.",
                path=f.rel_path,
            ), check and is_net_loss)


def _check_protected_paths(root: Path, report: ImpactReport) -> set[str]:
    """Warn about changes under the protected paths of .ai-dev-framework.json and return them."""
    manifest = root / ".ai-dev-framework.json"
    if not manifest.is_file():
        return set()
    try:
        protected = json.loads(manifest.read_text(encoding="utf-8")).get("percorsi_protetti", [])
    except json.JSONDecodeError:
        return set()
    prefixes = [_normalize_rel_path(p) for p in protected if p]
    touched = set()
    for f in report.files:
        if any(f.rel_path == p or f.rel_path.startswith(p + "/") for p in prefixes):
            touched.add(f.rel_path)
            report.warnings.append(StructuredMessage(
                code="PROTECTED_PATH_CHANGED",
                message="Modificato un percorso con dati reali protetti: escluso dalla proposta di commit, "
                        "serve la conferma dell'utente.",
                path=f.rel_path))
    return touched


def build_commit_proposal(report: ImpactReport, exclude: set[str] | None = None) -> CommitProposal:
    """One commit for the whole logical change, with code, tests and docs together.

    Untracked files and the paths in `exclude` (protected data) are left out: the user decides.
    """
    candidates = [f for f in report.files if f.change_type != "?" and f.rel_path not in (exclude or set())]
    files = [f.rel_path for f in candidates]
    areas = {f.area for f in candidates}
    if areas == {AREA_DOCS}:
        ctype = "docs"
    elif areas == {AREA_TESTS}:
        ctype = "test"
    elif areas <= {AREA_CONFIG, AREA_DOCS}:
        ctype = "chore"
    else:
        ctype = "feat"
    message = f"{ctype}: <descrizione della modifica>"
    stage = "add -A --" if any(f.change_type == "D" for f in candidates) else "add --"
    ps_files = " ".join("'" + p.replace("'", "''") + "'" for p in files)
    sh_files = " ".join("'" + p.replace("'", "'\"'\"'") + "'" for p in files)
    return CommitProposal(
        files=files,
        suggested_type=ctype,
        suggested_message=message,
        command_powershell=f'git {stage} {ps_files}; if ($?) {{ git commit -m "{message}" }}',
        command_bash=f'git {stage} {sh_files} && git commit -m "{message}"',
    )


def render_markdown(report: ImpactReport, *, generated_at_utc: str | None = None) -> str:
    lines: list[str] = [
        f"# Change Impact Snapshot — {report.root_label}",
        "",
    ]
    if generated_at_utc:
        lines.append(f"> **Target:** `{report.target}` | **Generated at (UTC):** {generated_at_utc}")
    else:
        lines.append(f"> **Target:** `{report.target}` (Deterministic run)")

    lines.extend([
        "",
        "## Summary",
        "",
        "| Metrica | Valore |",
        "| :--- | :--- |",
        f"| **File Coinvolti** | {len(report.files)} |",
        f"| **Aree Logiche Rilevate** | {', '.join(report.areas_detected) if report.areas_detected else 'Nessuna'} |",
        f"| **Segnalazioni da verificare** | {len(report.warnings)} |",
        f"| **Test Correlati da Verificare** | {len(report.correlated_tests)} |",
        f"| **Test Impattati (Inner Loop)** | {len(report.impacted_tests)} |",
        "",
        "## File Modificati per Area Logica",
        "",
        "| Area | Stato | File | +Righe | -Righe |",
        "| :--- | :---: | :--- | ---: | ---: |",
    ])

    if not report.files:
        lines.append("| - | - | *Nessun file modificato rilevato* | - | - |")
    else:
        for f in report.files:
            lines.append(
                f"| **{f.area}** | `{f.change_type}` | `{f.rel_path}` | +{f.lines_added} | -{f.lines_deleted} |"
            )

    if report.correlated_tests:
        lines.extend(["", "## Test Correlati Identificati", "", "Questi test non risultano tra i file modificati ma potrebbero essere impattati:", ""])
        lines.extend(f"- `{t}`" for t in report.correlated_tests)

    if report.errors:
        lines.extend(["", "## Errori bloccanti (Quality Gate)", ""])
        lines.extend(f"- **{e.code}**{f' (`{e.path}`)' if e.path else ''}: {e.message}" for e in report.errors)

    if report.warnings:
        lines.extend(["", "## Da verificare prima del commit", ""])
        lines.extend(f"- **{w.code}**{f' (`{w.path}`)' if w.path else ''}: {w.message}" for w in report.warnings)

    if report.untracked:
        lines.extend(["", "## File non tracciati", "", "Non sono nella proposta di commit: aggiungili solo se fanno parte della modifica.", ""])
        lines.extend(f"- `{p}`" for p in report.untracked)

    if report.commit_proposals:
        cp = report.commit_proposals[0]
        lines.extend([
            "", "## Proposta di commit", "",
            "Un commit per la modifica logica intera: codice, test e documentazione insieme.",
            "Se i file contengono modifiche indipendenti, dividile; completa il messaggio prima di eseguire.",
            "", "PowerShell 5.1:", "```powershell", cp.command_powershell, "```",
            "", "Bash o PowerShell 7:", "```bash", cp.command_bash, "```",
        ])

    return "\n".join(lines) + "\n"


def build_json_payload(report: ImpactReport, *, generated_at_utc: str | None = None) -> dict[str, Any]:
    status = "ok"
    if report.errors:
        status = "error"
    elif report.warnings:
        status = "partial"

    return {
        "schema_version": SCHEMA_VERSION,
        "tool": TOOL_NAME,
        "generated_at_utc": generated_at_utc,
        "root_label": report.root_label,
        "status": status,
        "summary": {
            "target": report.target,
            "total_changed_files": len(report.files),
            "areas_detected": report.areas_detected,
            "correlated_tests_count": len(report.correlated_tests),
            "impacted_tests_count": len(report.impacted_tests),
            "untracked_count": len(report.untracked),
            "warnings_count": len(report.warnings),
        },
        "items": [
            {"path": f.rel_path, "status": f.change_type, "area": f.area,
             "lines_added": f.lines_added, "lines_deleted": f.lines_deleted, "old_path": f.old_path}
            for f in report.files
        ],
        "correlated_tests": report.correlated_tests,
        "impacted_tests": report.impacted_tests,
        "untracked": report.untracked,
        "commit_proposals": [
            {"files": cp.files, "suggested_type": cp.suggested_type, "suggested_message": cp.suggested_message,
             "command_powershell": cp.command_powershell, "command_bash": cp.command_bash}
            for cp in report.commit_proposals
        ],
        "warnings": [w.to_payload() for w in report.warnings],
        "errors": [e.to_payload() for e in report.errors],
    }


def parse_args(argv: list[str] | None = None) -> argparse.Namespace:
    parser = argparse.ArgumentParser(description="Deterministic change impact snapshot and impacted test runner")
    parser.add_argument("--root", type=Path, default=Path("."), help="Path to repository root (default: '.')")
    parser.add_argument("--staged", action="store_true", help="Inspect only files currently staged in Git index")
    parser.add_argument("--commit", default=None, help="Inspect a specific commit or commit range (e.g. HEAD~1, base..head)")
    parser.add_argument("--format", dest="output_format", choices=("markdown", "json", "both"), default="markdown")
    parser.add_argument("--output", type=Path, default=None, help="Output destination (file or base path for both)")
    parser.add_argument("--no-timestamp", action="store_true", help="Omit timestamp for deterministic artifacts")
    parser.add_argument("--check", action="store_true", help="Fail with exit code 1 on test weakening or untested code without correlated tests")
    parser.add_argument("--run-tests", action="store_true", help="Execute the impacted test files directly")
    parser.add_argument("--dry-run", action="store_true", help="Print identified tests and command without running them")
    parser.add_argument("--runner", default=None, help="Custom test runner command (overrides .ai-dev-framework.json)")
    return parser.parse_args(argv)


def main(argv: list[str] | None = None) -> int:
    if argv is None:
        raw_argv = sys.argv[1:]
    else:
        raw_argv = list(argv)

    if "--" in raw_argv:
        dash_idx = raw_argv.index("--")
        script_argv = raw_argv[:dash_idx]
        extra_args = raw_argv[dash_idx + 1:]
    else:
        script_argv = raw_argv
        extra_args = []

    args = parse_args(script_argv)
    root = args.root.resolve()

    if not root.exists() or not root.is_dir():
        sys.stderr.write(f"Error: root directory does not exist: {root}\n")
        return 2

    target_mode = "staged" if args.staged else "working-tree"
    report = collect_impact(root, target_mode=target_mode, commit_ref=args.commit, check=args.check)

    generated_at = None if args.no_timestamp else dt.datetime.now(dt.timezone.utc).isoformat()
    md_content = render_markdown(report, generated_at_utc=generated_at)
    json_payload = build_json_payload(report, generated_at_utc=generated_at)

    if args.output is not None:
        out_base = args.output
        out_base.parent.mkdir(parents=True, exist_ok=True)
        if args.output_format == "markdown":
            md_path = out_base if out_base.suffix == ".md" else out_base.with_suffix(".md")
            md_path.write_text(md_content, encoding="utf-8")
            print(f"Wrote Markdown impact report to: {md_path}")
        elif args.output_format == "json":
            json_path = out_base if out_base.suffix == ".json" else out_base.with_suffix(".json")
            json_path.write_text(json.dumps(json_payload, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
            print(f"Wrote JSON impact report to: {json_path}")
        elif args.output_format == "both":
            md_path = out_base.with_suffix(".md") if out_base.suffix in (".md", ".json") else out_base.parent / f"{out_base.name}.md"
            json_path = out_base.with_suffix(".json") if out_base.suffix in (".md", ".json") else out_base.parent / f"{out_base.name}.json"
            md_path.write_text(md_content, encoding="utf-8")
            json_path.write_text(json.dumps(json_payload, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
            print(f"Wrote dual impact report to: {md_path} and {json_path}")

    if args.run_tests or args.dry_run:
        rc_tests = run_impacted_tests(
            root, report, runner_override=args.runner, dry_run=args.dry_run, extra_args=extra_args,
        )
        if args.check and report.errors:
            for err in report.errors:
                where = f" ({err.path})" if err.path else ""
                sys.stderr.write(f"Gate error [{err.code}]{where}: {err.message}\n")
            return rc_tests if rc_tests != 0 else 1
        return rc_tests

    if args.output is None:
        if args.output_format == "markdown":
            sys.stdout.write(md_content)
        elif args.output_format == "json":
            sys.stdout.write(json.dumps(json_payload, indent=2, ensure_ascii=False) + "\n")
        elif args.output_format == "both":
            sys.stderr.write("Error: --output is required when --format is 'both'\n")
            return 2

    return 0 if not report.errors else 1


if __name__ == "__main__":
    sys.exit(main())
