"""Deterministic change impact snapshot, for review before a commit.

Part of ai-dev-framework: do not edit it in the project, it is updated with the kit.

Inspects the Git working tree, the staged changes or a commit range and reports:
- changed files by area (documentation, code, tests, configuration) and correlated tests;
- signals that tests were weakened: new skip/xfail markers, removed assertions,
  removed test functions or files, code changed without any test change;
- changes under the protected paths listed in .ai-dev-framework.json;
- one commit proposal for the whole logical change, with commands for
  PowerShell 5.1 and for bash / PowerShell 7. Untracked files are listed apart:
  the user decides whether they belong to the change.

Usage:
    python scripts/change_impact_snapshot.py
    python scripts/change_impact_snapshot.py --staged
    python scripts/change_impact_snapshot.py --format both --output exports/dev/impact
"""

from __future__ import annotations

import argparse
import datetime as dt
import json
import re
import subprocess
import sys
from dataclasses import dataclass, field
from pathlib import Path
from typing import Any

# Configura stdout/stderr per gestire UTF-8 in modo trasparente su Windows/PowerShell
if hasattr(sys.stdout, "reconfigure"):
    try:
        sys.stdout.reconfigure(encoding="utf-8", errors="replace")
    except Exception:
        pass
if hasattr(sys.stderr, "reconfigure"):
    try:
        sys.stderr.reconfigure(encoding="utf-8", errors="replace")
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
    untracked: list[str] = field(default_factory=list)
    commit_proposals: list[CommitProposal] = field(default_factory=list)
    warnings: list[StructuredMessage] = field(default_factory=list)
    errors: list[StructuredMessage] = field(default_factory=list)


def _normalize_rel_path(path_value: str) -> str:
    return path_value.replace("\\", "/").strip("/")


def classify_file_area(rel_path: str) -> str:
    """Classify a relative path into one of the 4 atomic commit areas."""
    norm = _normalize_rel_path(rel_path)
    lower = norm.lower()

    # 1. Tests
    if (
        lower.startswith("tests/")
        or lower.startswith("test/")
        or "/tests/" in lower
        or "/test/" in lower
        or lower.endswith("_test.py")
        or lower.endswith("_test.js")
        or lower.endswith("_test.ts")
        or lower.startswith("test_")
    ):
        return AREA_TESTS

    # 2. Documentation
    if (
        lower.startswith("docs/")
        or lower.endswith(".md")
        or lower.endswith(".rst")
        or lower.endswith(".txt")
        or lower in ("readme", "changelog", "license")
    ):
        return AREA_DOCS

    # 3. Config / Tooling / Infrastructure / Adapter
    if (
        norm.startswith(".")
        or "/." in norm
        or lower.startswith(".github/")
        or lower.startswith("scripts/")
        or lower.endswith(".json")
        or lower.endswith(".yml")
        or lower.endswith(".yaml")
        or lower.endswith(".toml")
        or lower.endswith(".ini")
        or lower.endswith(".cfg")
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


def collect_impact(root: Path, *, target_mode: str = "working-tree", commit_ref: str | None = None) -> ImpactReport:
    label = root.name
    report = ImpactReport(root_label=label, target=commit_ref or target_mode)

    # Verifica presenza Git worktree
    check = _run_git(root, ["rev-parse", "--is-inside-work-tree"])
    if check.returncode != 0 or check.stdout.strip() != "true":
        report.errors.append(
            StructuredMessage(code="NOT_A_GIT_REPO", message=f"Path is not a Git repository: {root}")
        )
        return report

    changed_dict: dict[str, ChangedFile] = {}

    if commit_ref:
        # Diff su commit o range
        res = _run_git(root, ["diff-tree", "--no-commit-id", "--name-status", "-r", commit_ref])
        if res.returncode != 0:
            report.errors.append(
                StructuredMessage(code="GIT_DIFF_FAILED", message=f"Failed to inspect commit '{commit_ref}': {res.stderr.strip()}")
            )
            return report
        numstats = _get_diff_numstat(root, [f"{commit_ref}^!", "--"] if ".." not in commit_ref else [commit_ref, "--"])
        for line in res.stdout.splitlines():
            line = line.strip()
            if not line:
                continue
            parts = line.split(maxsplit=2)
            c_type = parts[0][0]
            p = _normalize_rel_path(parts[-1])
            area = classify_file_area(p)
            add_l, del_l = numstats.get(p, (0, 0))
            changed_dict[p] = ChangedFile(rel_path=p, change_type=c_type, area=area, lines_added=add_l, lines_deleted=del_l)

    elif target_mode == "staged":
        # Solo staging area
        res = _run_git(root, ["diff", "--name-status", "--staged"])
        numstats = _get_diff_numstat(root, ["--staged", "--"])
        for line in res.stdout.splitlines():
            line = line.strip()
            if not line:
                continue
            parts = line.split(maxsplit=2)
            c_type = parts[0][0]
            p = _normalize_rel_path(parts[-1])
            area = classify_file_area(p)
            add_l, del_l = numstats.get(p, (0, 0))
            changed_dict[p] = ChangedFile(rel_path=p, change_type=c_type, area=area, lines_added=add_l, lines_deleted=del_l)

    else:
        # Working tree completo (staged + unstaged + untracked non ignorati)
        res = _run_git(root, ["status", "--porcelain=v1", "-uall"])
        numstats_staged = _get_diff_numstat(root, ["--staged", "--"])
        numstats_unstaged = _get_diff_numstat(root, ["--"])
        for line in res.stdout.splitlines():
            if len(line) < 4:
                continue
            x = line[0]
            y = line[1]
            raw_p = line[3:].strip()
            if " -> " in raw_p:
                old_p, new_p = raw_p.split(" -> ", 1)
                p = _normalize_rel_path(new_p)
                old_p_norm = _normalize_rel_path(old_p)
            else:
                p = _normalize_rel_path(raw_p)
                old_p_norm = None

            c_type = "M"
            if x == "?" or y == "?":
                c_type = "?"  # non tracciato: l'utente decide se fa parte della modifica
            elif x == "A" or y == "A":
                c_type = "A"
            elif x == "D" or y == "D":
                c_type = "D"
            elif x == "R" or y == "R":
                c_type = "R"

            area = classify_file_area(p)
            add_staged, del_staged = numstats_staged.get(p, (0, 0))
            add_unstaged, del_unstaged = numstats_unstaged.get(p, (0, 0))
            changed_dict[p] = ChangedFile(
                rel_path=p,
                change_type=c_type,
                area=area,
                lines_added=add_staged + add_unstaged,
                lines_deleted=del_staged + del_unstaged,
                old_path=old_p_norm,
            )

    report.files = sorted(changed_dict.values(), key=lambda f: (f.area, f.rel_path))
    areas_set = {f.area for f in report.files}
    report.areas_detected = sorted(areas_set)

    # Identificazione correlazioni con file di test
    for f in report.files:
        if f.area in (AREA_CORE, AREA_CONFIG):
            stem = Path(f.rel_path).stem
            # Cerca possibili file test correlati
            candidates = [
                f"tests/test_{stem}.py",
                f"tests/{stem}_test.py",
                f"tests/test_{stem}.js",
                f"tests/{stem}_test.js",
            ]
            for cand in candidates:
                if (root / cand).exists() and cand not in [cf.rel_path for cf in report.files]:
                    if cand not in report.correlated_tests:
                        report.correlated_tests.append(cand)

    report.untracked = [f.rel_path for f in report.files if f.change_type == "?"]
    _check_test_weakening(root, report, target_mode=target_mode, commit_ref=commit_ref)
    protected = _check_protected_paths(root, report)
    if not commit_ref:
        proposal = build_commit_proposal(report, exclude=protected)
        if proposal.files:
            report.commit_proposals.append(proposal)

    return report


_SKIP_MARKER = re.compile(
    r"pytest\.mark\.(skip|skipif|xfail)\b|pytest\.(skip|xfail)\(|unittest\.skip|\.skipTest\("
)
_ASSERTION = re.compile(r"^\s*assert\b|pytest\.raises\(|pytest\.approx\(|self\.assert\w*\(")
_TEST_FUNCTION = re.compile(r"^\s*(?:async\s+)?def\s+(test_\w+)")


def _diff_target_args(root: Path, target_mode: str, commit_ref: str | None) -> list[str]:
    if commit_ref:
        return [commit_ref] if ".." in commit_ref else [f"{commit_ref}^!"]
    has_head = _run_git(root, ["rev-parse", "--verify", "-q", "HEAD"]).returncode == 0
    return ["HEAD"] if target_mode != "staged" and has_head else ["--staged"]


def _check_test_weakening(root: Path, report: ImpactReport, *, target_mode: str, commit_ref: str | None) -> None:
    """Flag changes that make tests weaker: the usual way to turn a red suite green without fixing code."""
    tracked = [f for f in report.files if f.change_type != "?"]
    if any(f.area == AREA_CORE for f in tracked) and not any(f.area == AREA_TESTS for f in report.files):
        report.warnings.append(StructuredMessage(
            code="CODE_WITHOUT_TESTS",
            message="Codice modificato senza modifiche ai test: verifica che il comportamento nuovo sia coperto.",
        ))
    target_args = _diff_target_args(root, target_mode, commit_ref)
    for f in (x for x in tracked if x.area == AREA_TESTS):
        if f.change_type == "D":
            report.warnings.append(StructuredMessage(
                code="TEST_FILE_DELETED", message="File di test cancellato.", path=f.rel_path))
            continue
        diff = _run_git(root, ["diff", "-U0", *target_args, "--", f.rel_path]).stdout.splitlines()
        added = [line[1:] for line in diff if line.startswith("+") and not line.startswith("+++")]
        removed = [line[1:] for line in diff if line.startswith("-") and not line.startswith("---")]
        markers = [line.strip() for line in added if _SKIP_MARKER.search(line)]
        if markers:
            report.warnings.append(StructuredMessage(
                code="TEST_SKIP_ADDED",
                message=f"Aggiunto skip/xfail ({markers[0][:70]}): ammesso solo per backlog o ambiente, con motivo.",
                path=f.rel_path))
        removed_asserts = sum(1 for line in removed if _ASSERTION.search(line))
        added_asserts = sum(1 for line in added if _ASSERTION.search(line))
        if removed_asserts > added_asserts:
            report.warnings.append(StructuredMessage(
                code="ASSERTIONS_REMOVED",
                message=f"Asserzioni tolte {removed_asserts}, aggiunte {added_asserts}: verifica che il test non sia stato indebolito.",
                path=f.rel_path))
        gone = ({m.group(1) for line in removed if (m := _TEST_FUNCTION.match(line))}
                - {m.group(1) for line in added if (m := _TEST_FUNCTION.match(line))})
        if gone:
            report.warnings.append(StructuredMessage(
                code="TEST_FUNCTION_REMOVED", message=f"Test rimossi: {', '.join(sorted(gone))}.", path=f.rel_path))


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
        lines.extend([
            "",
            "## Test Correlati Identificati",
            "",
            "Questi test non risultano tra i file modificati ma potrebbero essere impattati:",
            "",
        ])
        for t in report.correlated_tests:
            lines.append(f"- `{t}`")

    if report.warnings:
        lines.extend([
            "",
            "## Da verificare prima del commit",
            "",
        ])
        for w in report.warnings:
            where = f" (`{w.path}`)" if w.path else ""
            lines.append(f"- **{w.code}**{where}: {w.message}")

    if report.untracked:
        lines.extend([
            "",
            "## File non tracciati",
            "",
            "Non sono nella proposta di commit: aggiungili solo se fanno parte della modifica.",
            "",
        ])
        lines.extend(f"- `{p}`" for p in report.untracked)

    if report.commit_proposals:
        cp = report.commit_proposals[0]
        lines.extend([
            "",
            "## Proposta di commit",
            "",
            "Un commit per la modifica logica intera: codice, test e documentazione insieme.",
            "Se i file contengono modifiche indipendenti, dividile; completa il messaggio prima di eseguire.",
            "",
            "PowerShell 5.1:",
            "```powershell",
            cp.command_powershell,
            "```",
            "",
            "Bash o PowerShell 7:",
            "```bash",
            cp.command_bash,
            "```",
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
            "untracked_count": len(report.untracked),
            "warnings_count": len(report.warnings),
        },
        "items": [
            {
                "path": f.rel_path,
                "status": f.change_type,
                "area": f.area,
                "lines_added": f.lines_added,
                "lines_deleted": f.lines_deleted,
                "old_path": f.old_path,
            }
            for f in report.files
        ],
        "correlated_tests": report.correlated_tests,
        "untracked": report.untracked,
        "commit_proposals": [
            {
                "files": cp.files,
                "suggested_type": cp.suggested_type,
                "suggested_message": cp.suggested_message,
                "command_powershell": cp.command_powershell,
                "command_bash": cp.command_bash,
            }
            for cp in report.commit_proposals
        ],
        "warnings": [w.to_payload() for w in report.warnings],
        "errors": [e.to_payload() for e in report.errors],
    }


def parse_args(argv: list[str] | None = None) -> argparse.Namespace:
    parser = argparse.ArgumentParser(description="Deterministic change impact snapshot for review before a commit")
    parser.add_argument("--root", type=Path, default=Path("."), help="Path to repository root (default: '.')")
    parser.add_argument("--staged", action="store_true", help="Inspect only files currently staged in Git index")
    parser.add_argument("--commit", default=None, help="Inspect a specific commit or commit range (e.g. HEAD~1, base..head)")
    parser.add_argument("--format", dest="output_format", choices=("markdown", "json", "both"), default="markdown")
    parser.add_argument("--output", type=Path, default=None, help="Output destination (file or base path for both)")
    parser.add_argument("--no-timestamp", action="store_true", help="Omit timestamp for deterministic artifacts")
    return parser.parse_args(argv)


def main(argv: list[str] | None = None) -> int:
    args = parse_args(argv)
    root = args.root.resolve()

    if not root.exists() or not root.is_dir():
        sys.stderr.write(f"Error: root directory does not exist: {root}\n")
        return 2

    target_mode = "staged" if args.staged else "working-tree"
    report = collect_impact(root, target_mode=target_mode, commit_ref=args.commit)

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
    else:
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
