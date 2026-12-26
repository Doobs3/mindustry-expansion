"""Thin development orchestrator for deterministic repository tooling.

Part of ai-dev-framework: do not edit it in the project, it is updated with the kit.

Coordinates deterministic collector scripts and quality gates with unified profiles:
  --profile snapshot : captures repository structure, codebase metrics, git status, and
                       regenerates the documentation bundle in docs/_bundle/
  --profile review   : captures snapshot + change impact analysis and commit proposal
  --profile verify   : executes quality gates (framework check, docs linter, context budget
                       audit, project structure alignment, codebase size SLOC check,
                       pytest when a tests/ folder exists)

Emits a run manifest (JSON Schema v1) and a consolidated development brief (Markdown).

Usage:
    python scripts/dev_orchestrator.py --profile snapshot
    python scripts/dev_orchestrator.py --profile review
    python scripts/dev_orchestrator.py --profile verify
"""

from __future__ import annotations

import argparse
import datetime as dt
import importlib.util
import json
import os
import re
import shutil
import stat
import subprocess
import sys
import time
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
TOOL_NAME = "dev_orchestrator"
DEFAULT_KEEP_RUNS = 5
_TIMESTAMP_RUN_DIR_RE = re.compile(r"^\d{8}_\d{6}$")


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
class StepResult:
    step_id: str
    command: list[str]
    exit_code: int
    duration_sec: float
    status: str  # "ok", "warning", "error"
    artifacts: list[str] = field(default_factory=list)
    stdout_snippet: str = ""
    stderr_snippet: str = ""


@dataclass
class OrchestratorRun:
    run_id: str
    profile: str
    root_label: str
    root: Path
    output_dir: Path
    generated_at_utc: str | None
    steps: list[StepResult] = field(default_factory=list)
    warnings: list[StructuredMessage] = field(default_factory=list)
    errors: list[StructuredMessage] = field(default_factory=list)


def _normalize_rel_path(path_value: str) -> str:
    return path_value.replace("\\", "/").strip("/")


def _format_dir_display(path: Path, root: Path) -> str:
    try:
        return path.resolve().relative_to(root.resolve()).as_posix()
    except Exception:
        return _normalize_rel_path(str(path))


def _is_timestamp_run_dir(entry: Path) -> bool:
    """Return True only for real subdirectories named YYYYMMDD_HHMMSS with a valid timestamp."""
    if entry.is_symlink() or not entry.is_dir():
        return False
    if not _TIMESTAMP_RUN_DIR_RE.fullmatch(entry.name):
        return False
    try:
        dt.datetime.strptime(entry.name, "%Y%m%d_%H%M%S")
        return True
    except ValueError:
        return False


def _handle_remove_readonly(func: Any, path: str, _exc: Any) -> None:
    """Clear read-only attribute before retrying rmtree removal (needed on Windows)."""
    os.chmod(path, stat.S_IWRITE | stat.S_IREAD)
    func(path)


def _prune_old_runs(dev_root: Path, keep_runs: int, *, current_dir: Path | None = None) -> list[Path]:
    """Remove oldest YYYYMMDD_HHMMSS run directories exceeding keep_runs."""
    if keep_runs <= 0 or not dev_root.is_dir():
        return []
    candidates = sorted((e for e in dev_root.iterdir() if _is_timestamp_run_dir(e)), key=lambda p: p.name)
    excess = len(candidates) - keep_runs
    if excess <= 0:
        return []

    current_resolved = current_dir.resolve() if current_dir is not None else None
    rmtree_kw: dict[str, Any] = (
        {"onexc": _handle_remove_readonly} if sys.version_info >= (3, 12) else {"onerror": _handle_remove_readonly}
    )
    removed: list[Path] = []
    for old_dir in candidates[:excess]:
        if current_resolved is not None and old_dir.resolve() == current_resolved:
            continue
        try:
            shutil.rmtree(old_dir, **rmtree_kw)
            removed.append(old_dir)
        except OSError as exc:
            sys.stderr.write(f"Warning: failed to prune {old_dir}: {exc}\n")
    return removed


def _tail_snippet(text: str, limit: int = 1500) -> str:
    s = text.strip()
    return ("...\n" + s[-limit:]) if len(s) > limit else s


def _run_step(
    step_id: str,
    command: list[str],
    cwd: Path,
    expected_artifacts: list[Path] | None = None,
    timeout_sec: float = 300.0,
) -> StepResult:
    start_t = time.perf_counter()
    try:
        res = subprocess.run(
            command,
            cwd=str(cwd),
            capture_output=True,
            text=True,
            check=False,
            encoding="utf-8",
            errors="replace",
            timeout=timeout_sec,
        )
        duration = time.perf_counter() - start_t
        exit_code = res.returncode
        status = "ok" if exit_code == 0 else "error"
        out_snippet = _tail_snippet(res.stdout) if status == "error" else res.stdout.strip()[:1000]
        err_snippet = _tail_snippet(res.stderr) if status == "error" else res.stderr.strip()[:1000]

        created_artifacts: list[str] = []
        if expected_artifacts:
            for art in expected_artifacts:
                if art.exists():
                    created_artifacts.append(_normalize_rel_path(str(art.relative_to(cwd))))

        return StepResult(
            step_id=step_id,
            command=command,
            exit_code=exit_code,
            duration_sec=round(duration, 3),
            status=status,
            artifacts=created_artifacts,
            stdout_snippet=out_snippet,
            stderr_snippet=err_snippet,
        )
    except subprocess.TimeoutExpired as exc:
        duration = time.perf_counter() - start_t
        return StepResult(
            step_id=step_id, command=command, exit_code=124, duration_sec=round(duration, 3),
            status="error", artifacts=[], stdout_snippet="", stderr_snippet=f"Step timed out after {timeout_sec}s: {exc}",
        )
    except Exception as exc:
        duration = time.perf_counter() - start_t
        return StepResult(
            step_id=step_id,
            command=command,
            exit_code=2,
            duration_sec=round(duration, 3),
            status="error",
            artifacts=[],
            stdout_snippet="",
            stderr_snippet=str(exc),
        )


def _get_git_info(root: Path) -> dict[str, str]:
    info = {"branch": "unknown", "head_commit": "unknown", "is_dirty": "false"}
    try:
        branch_res = subprocess.run(
            ["git", "-C", str(root), "branch", "--show-current"],
            capture_output=True,
            text=True,
            check=False,
        )
        if branch_res.returncode == 0:
            info["branch"] = branch_res.stdout.strip() or "HEAD detached"

        head_res = subprocess.run(
            ["git", "-C", str(root), "rev-parse", "--short", "HEAD"],
            capture_output=True,
            text=True,
            check=False,
        )
        if head_res.returncode == 0:
            info["head_commit"] = head_res.stdout.strip()

        diff_res = subprocess.run(
            ["git", "-C", str(root), "status", "--porcelain"],
            capture_output=True,
            text=True,
            check=False,
        )
        if diff_res.returncode == 0:
            info["is_dirty"] = "true" if diff_res.stdout.strip() else "false"
    except Exception:
        pass
    return info


def build_development_brief(
    run: OrchestratorRun,
    git_info: dict[str, str],
    *,
    structure_json_path: Path | None = None,
    metrics_json_path: Path | None = None,
    impact_json_path: Path | None = None,
) -> str:
    lines: list[str] = [
        f"# Development Brief — {run.root_label}",
        "",
        f"> **Profile:** `{run.profile}` | **Run ID:** `{run.run_id}`"
        + (f" | **Generated:** {run.generated_at_utc}" if run.generated_at_utc else ""),
        f"> **Git:** branch `{git_info.get('branch')}` @ `{git_info.get('head_commit')}` (dirty: `{git_info.get('is_dirty')}`)",
        "",
        "## Executive Summary",
        "",
    ]

    # Sintesi metriche codebase
    if metrics_json_path and metrics_json_path.exists():
        try:
            m_data = json.loads(metrics_json_path.read_text(encoding="utf-8"))
            m_sum = m_data.get("summary", {})
            lines.extend([
                "### Codebase Volume & Metriche",
                "",
                f"- **Totale File:** {m_sum.get('total_files', 0):,}",
                f"- **Righe di Codice Totali (LOC):** {m_sum.get('total_lines', 0):,} ({m_sum.get('total_code_lines', 0):,} codice effettivo, {m_sum.get('total_comment_lines', 0):,} commenti)",
                f"- **Dimensione Complessiva:** {m_sum.get('total_bytes', 0):,} byte",
                "",
                "**Principali Estensioni:**",
            ])
            for it in m_data.get("items", [])[:5]:
                lines.append(f"- `{it.get('extension')}`: {it.get('file_count')} file, {it.get('total_lines'):,} righe ({it.get('total_bytes'):,} B)")
            lines.append("")
        except Exception:
            pass

    # Sintesi struttura
    if structure_json_path and structure_json_path.exists():
        try:
            s_data = json.loads(structure_json_path.read_text(encoding="utf-8"))
            s_sum = s_data.get("summary", {})
            lines.extend([
                "### Struttura Repository",
                "",
                f"- **Cartelle Incluse:** {s_sum.get('included_directories', 0)}",
                f"- **File Inclusi:** {s_sum.get('included_files', 0)}",
                f"- **Metodo di scansione:** `{s_sum.get('scan_method', 'unknown')}`",
                "",
            ])
        except Exception:
            pass

    # Sintesi impact (se presente in review)
    if impact_json_path and impact_json_path.exists():
        try:
            i_data = json.loads(impact_json_path.read_text(encoding="utf-8"))
            i_sum = i_data.get("summary", {})
            areas = ", ".join(i_sum.get("areas_detected", [])) or "Nessuna"
            lines.extend([
                "### Change Impact",
                "",
                f"- **Target Analizzato:** `{i_sum.get('target')}`",
                f"- **File Modificati:** {i_sum.get('total_changed_files', 0)}",
                f"- **Aree Logiche Rilevate:** {areas}",
                f"- **Segnalazioni da verificare:** {i_sum.get('warnings_count', 0)}",
                "",
            ])
            for w in i_data.get("warnings", []):
                where = f" (`{w['path']}`)" if w.get("path") else ""
                lines.append(f"- **{w.get('code')}**{where}: {w.get('message')}")
            for cp in i_data.get("commit_proposals", []):
                lines.extend([
                    "",
                    f"**Proposta di commit** ({len(cp.get('files', []))} file), PowerShell 5.1:",
                    "```powershell",
                    cp.get("command_powershell", ""),
                    "```",
                ])
            lines.append("")
        except Exception:
            pass

    # Tabella esecuzione step
    lines.extend([
        "## Esecuzione Toolchain",
        "",
        "| Step | Stato | Exit Code | Durata | Artefatti Generati |",
        "| :--- | :---: | :---: | ---: | :--- |",
    ])
    for s in run.steps:
        st_icon = "✅" if s.status == "ok" else ("⚠️" if s.status == "warning" else "❌")
        arts = ", ".join(f"`{a}`" for a in s.artifacts) if s.artifacts else "-"
        lines.append(f"| `{s.step_id}` | {st_icon} {s.status} | {s.exit_code} | {s.duration_sec}s | {arts} |")

    lines.extend([
        "",
        "## Artefatti Disponibili",
        "",
        f"Tutti gli artefatti completi del run sono archiviati in: `{_format_dir_display(run.output_dir, run.root)}`",
        "",
    ])

    return "\n".join(lines) + "\n"


def build_manifest_payload(
    run: OrchestratorRun,
    git_info: dict[str, str],
) -> dict[str, Any]:
    total_duration = round(sum(s.duration_sec for s in run.steps), 3)
    any_error = any(s.status == "error" for s in run.steps) or bool(run.errors)
    any_warning = any(s.status == "warning" for s in run.steps) or bool(run.warnings)

    overall_status = "ok"
    if any_error:
        overall_status = "error"
    elif any_warning:
        overall_status = "partial"

    return {
        "schema_version": SCHEMA_VERSION,
        "tool": TOOL_NAME,
        "generated_at_utc": run.generated_at_utc,
        "root_label": run.root_label,
        "status": overall_status,
        "summary": {
            "run_id": run.run_id,
            "profile": run.profile,
            "total_steps": len(run.steps),
            "total_duration_sec": total_duration,
            "output_dir": _format_dir_display(run.output_dir, run.root),
            "git": git_info,
        },
        "items": [
            {
                "step_id": s.step_id,
                "command": s.command,
                "exit_code": s.exit_code,
                "duration_sec": s.duration_sec,
                "status": s.status,
                "artifacts": s.artifacts,
                "stdout_snippet": s.stdout_snippet,
                "stderr_snippet": s.stderr_snippet,
            }
            for s in run.steps
        ],
        "warnings": [w.to_payload() for w in run.warnings],
        "errors": [e.to_payload() for e in run.errors],
    }


def parse_args(argv: list[str] | None = None) -> argparse.Namespace:
    parser = argparse.ArgumentParser(description="Thin development orchestrator for deterministic repository tooling")
    parser.add_argument(
        "--profile",
        choices=("snapshot", "review", "verify"),
        default="snapshot",
        help="Execution profile (default: snapshot)",
    )
    parser.add_argument("--root", type=Path, default=Path("."), help="Path to repository root (default: '.')")
    parser.add_argument(
        "--output-dir",
        type=Path,
        default=None,
        help="Custom destination directory for run artifacts (default: exports/dev/<run-id>)",
    )
    parser.add_argument("--no-timestamp", action="store_true", help="Omit timestamp for deterministic artifacts")
    parser.add_argument("--project-label", default=None, help="Custom label for the project root")
    parser.add_argument("--brief-only", action="store_true", help="Print development brief directly to stdout")
    parser.add_argument(
        "--keep-runs",
        type=int,
        default=DEFAULT_KEEP_RUNS,
        help=f"Recent timestamped run folders to keep in exports/dev (default: {DEFAULT_KEEP_RUNS}, 0 disables pruning)",
    )
    return parser.parse_args(argv)


def _resolve_scripts_dir(root: Path) -> Path:
    """Resolve the framework scripts directory (manifest cartella_script, scripts/, or own dir if inside root)."""
    cartella_script = "scripts"
    manifest_path = root / ".ai-dev-framework.json"
    if manifest_path.is_file():
        try:
            data = json.loads(manifest_path.read_text(encoding="utf-8"))
            if isinstance(data, dict):
                raw = data.get("cartella_script")
                if isinstance(raw, str):
                    norm = _normalize_rel_path(raw)
                    if norm:
                        cartella_script = norm
        except Exception:
            pass

    candidate = root / cartella_script
    if candidate.is_dir():
        return candidate.resolve()

    own_dir = Path(__file__).resolve().parent
    if own_dir.is_relative_to(root.resolve()):
        return own_dir

    return candidate


def _run_optional_script(
    run: OrchestratorRun,
    scripts_dir: Path,
    step_id: str,
    script_name: str,
    cmd_args: list[str],
    py_exec: str,
    expected_artifacts: list[Path] | None = None,
    *,
    required: bool = False,
) -> None:
    script_path = scripts_dir / script_name
    if script_path.exists():
        run.steps.append(
            _run_step(step_id, [py_exec, str(script_path), *cmd_args], run.root, expected_artifacts)
        )
        return
    rel_dir = _format_dir_display(scripts_dir, run.root)
    msg = StructuredMessage(code="MISSING_SCRIPT", message=f"{rel_dir}/{script_name} not found", path=f"{rel_dir}/{script_name}")
    if required:
        run.errors.append(msg)
        run.steps.append(StepResult(
            step_id=step_id, command=[py_exec, str(script_path), *cmd_args],
            exit_code=2, duration_sec=0.0, status="error", stderr_snippet=msg.message,
        ))
    else:
        run.warnings.append(msg)


def _read_manifest_flavor(root: Path) -> str:
    manifest_path = root / ".ai-dev-framework.json"
    if manifest_path.is_file():
        try:
            data = json.loads(manifest_path.read_text(encoding="utf-8"))
            if isinstance(data, dict) and isinstance(data.get("flavor"), str) and data["flavor"]:
                return data["flavor"]
        except Exception:
            pass
    return "software"


def _run_snapshot_and_review(
    run: OrchestratorRun,
    scripts_dir: Path,
    py_exec: str,
    *,
    no_timestamp: bool,
    flavor: str = "software",
) -> None:
    ts_flag = ["--no-timestamp"] if no_timestamp else []
    _run_optional_script(
        run, scripts_dir, "structure_snapshot", "project_structure_snapshot.py",
        ["--root", str(run.root), "--format", "both", "--output", str(run.output_dir / "structure"), *ts_flag],
        py_exec, [run.output_dir / "structure.md", run.output_dir / "structure.json"],
    )
    if flavor != "research" or (scripts_dir / "codebase_size.py").exists():
        _run_optional_script(
            run, scripts_dir, "codebase_metrics", "codebase_size.py",
            ["--root", str(run.root), "--format", "both", "--output", str(run.output_dir / "codebase_metrics"), *ts_flag],
            py_exec, [run.output_dir / "codebase_metrics.md", run.output_dir / "codebase_metrics.json"],
        )
    bundle_file = run.root / "docs" / "_bundle" / "docs_bundle.md"
    if (run.root / "docs").is_dir() or not (scripts_dir / "bundle_docs.py").exists():
        _run_optional_script(
            run, scripts_dir, "docs_bundle", "bundle_docs.py",
            ["--root", str(run.root), "--output", str(bundle_file)],
            py_exec, [bundle_file],
        )
    if (run.root / "kit" / "kit.json").is_file() and not (run.root / ".ai-dev-framework.json").is_file():
        kit_bundle_file = run.root / "docs" / "_bundle" / "kit_bundle.md"
        _run_optional_script(
            run, scripts_dir, "kit_bundle", "bundle_docs.py",
            ["--root", str(run.root), "--docs-dir", "kit", "--no-root", "--include-templates", "--output", str(kit_bundle_file)],
            py_exec, [kit_bundle_file],
        )
    if run.profile == "review" and (flavor != "research" or (scripts_dir / "change_impact_snapshot.py").exists()):
        _run_optional_script(
            run, scripts_dir, "change_impact", "change_impact_snapshot.py",
            ["--root", str(run.root), "--format", "both", "--output", str(run.output_dir / "change_impact"), *ts_flag],
            py_exec, [run.output_dir / "change_impact.md", run.output_dir / "change_impact.json"],
        )


def _esegui_linter_opzionali(run: OrchestratorRun, py_exec: str) -> None:
    pyproj = run.root / "pyproject.toml"
    pyproj_txt = pyproj.read_text(encoding="utf-8", errors="replace") if pyproj.is_file() else ""
    usa_ruff = (run.root / "ruff.toml").is_file() or (run.root / ".ruff.toml").is_file() or bool(re.search(r"(?i)\bruff\b", pyproj_txt))
    if usa_ruff:
        if importlib.util.find_spec("ruff") is not None:
            run.steps.append(_run_step("ruff", [py_exec, "-m", "ruff", "check", "."], run.root))
        elif ruff_bin := shutil.which("ruff"):
            run.steps.append(_run_step("ruff", [ruff_bin, "check", "."], run.root))
        else:
            run.warnings.append(StructuredMessage(code="RUFF_NOT_INSTALLED", message="ruff configurato ma non installato nell'ambiente"))
    usa_mypy = (run.root / "mypy.ini").is_file() or (run.root / ".mypy.ini").is_file() or "[tool.mypy]" in pyproj_txt
    if usa_mypy:
        if importlib.util.find_spec("mypy") is not None:
            run.steps.append(_run_step("mypy", [py_exec, "-m", "mypy", "."], run.root))
        elif mypy_bin := shutil.which("mypy"):
            run.steps.append(_run_step("mypy", [mypy_bin, "."], run.root))
        else:
            run.warnings.append(StructuredMessage(code="MYPY_NOT_INSTALLED", message="[tool.mypy] configurato ma mypy non installato"))


def _run_verify(run: OrchestratorRun, scripts_dir: Path, py_exec: str, *, flavor: str = "software") -> None:
    if flavor == "research":
        checks = [
            ("framework_check", "framework_check.py", ["--root", str(run.root)]),
            ("data_check", "data_check.py", ["--root", str(run.root), "--verify"]),
            ("secret_audit", "secret_audit.py", ["--root", str(run.root)]),
            ("docs_lint", "docs_lint.py", [str(run.root), "--no-mmdc"]),
            ("context_budget_audit", "context_budget_audit.py", ["--root", str(run.root), "--scan-docs"]),
        ]
        for step_id, script_name, extra in checks:
            _run_optional_script(run, scripts_dir, step_id, script_name, extra, py_exec, required=True)
        return

    checks = [
        ("framework_check", "framework_check.py", ["--root", str(run.root)]),
        ("secret_audit", "secret_audit.py", ["--root", str(run.root)]),
        ("docs_lint", "docs_lint.py", [str(run.root), "--no-mmdc"]),
        ("context_budget_audit", "context_budget_audit.py", ["--root", str(run.root), "--scan-docs"]),
        ("codebase_size", "codebase_size.py", ["--root", str(run.root), "--check"]),
        ("change_impact", "change_impact_snapshot.py", ["--root", str(run.root), "--check"]),
    ]
    if (run.root / "docs" / "PROJECT_STRUCTURE.md").is_file():
        checks.append(("structure_sync", "structure_sync.py", ["--root", str(run.root), "--check"]))
    for step_id, script_name, extra in checks:
        _run_optional_script(run, scripts_dir, step_id, script_name, extra, py_exec, required=True)
    _esegui_linter_opzionali(run, py_exec)
    if (run.root / "tests").is_dir():
        pytest_step = _run_step("pytest", [py_exec, "-m", "pytest", "-q"], run.root)
        if pytest_step.exit_code == 5:
            pytest_step.status = "warning"
            run.warnings.append(
                StructuredMessage(
                    code="NO_TESTS_COLLECTED",
                    message="pytest collected 0 items (exit code 5): no test cases yet",
                )
            )
        run.steps.append(pytest_step)
    else:
        run.warnings.append(StructuredMessage(code="NO_TESTS", message="tests/ not found: pytest skipped"))


def _scrivi_timbro_verify(root: Path, scripts_dir: Path, has_fatal: bool, generated_at: str | None) -> None:
    gate_path = scripts_dir / "git_gate.py"
    if not gate_path.is_file():
        return
    git_dir_res = subprocess.run(["git", "-C", str(root), "rev-parse", "--git-dir"], capture_output=True, text=True)
    if git_dir_res.returncode != 0:
        return
    git_dir = Path(git_dir_res.stdout.strip())
    if not git_dir.is_absolute():
        git_dir = (root / git_dir).resolve()
    try:
        spec = importlib.util.spec_from_file_location("_orch_git_gate", gate_path)
        mod = importlib.util.module_from_spec(spec)  # type: ignore[arg-type]
        spec.loader.exec_module(mod)  # type: ignore[union-attr]
        impronta = mod.calcola_impronta_stato(root)
        if impronta is None:
            return
        timbro = {
            "status": "error" if has_fatal else "ok",
            "head": impronta[0],
            "tree_fingerprint": impronta[1],
            "generated_at_utc": generated_at,
        }
        (git_dir / mod.TIMBRO_VERIFY).write_text(json.dumps(timbro, indent=2) + "\n", encoding="utf-8")
    except Exception:
        pass


def _stampa_esito_console(
    run: OrchestratorRun,
    manifest_file: Path,
    brief_file: Path,
    pruned_dirs: list[Path],
    has_fatal: bool,
) -> None:
    esito = "FAILED" if has_fatal else ("completed with warnings" if run.warnings else "completed (OK)")
    print(f"Orchestrator profile '{run.profile}' {esito}.")
    if run.steps:
        riepilogo = ", ".join(f"{s.step_id}={s.status.upper()}" for s in run.steps)
        print(f"Steps: {riepilogo}")
    for s in (x for x in run.steps if x.status == "error"):
        dettaglio = (s.stdout_snippet + ("\n" + s.stderr_snippet if s.stderr_snippet else "")).strip()
        print(f"\n--- FAILED STEP: {s.step_id} (exit {s.exit_code}) ---")
        if dettaglio:
            print(dettaglio)
    print(f"Manifest written to: {_format_dir_display(manifest_file, run.root)}")
    print(f"Development brief written to: {_format_dir_display(brief_file, run.root)}")
    for step in run.steps:
        if step.step_id in ("docs_bundle", "kit_bundle") and step.artifacts:
            for art in step.artifacts:
                print(f"Bundle written to: {art}")
    if pruned_dirs:
        print(f"Pruned {len(pruned_dirs)} old run(s) from {_format_dir_display(run.output_dir.parent, run.root)}")


def main(argv: list[str] | None = None) -> int:
    args = parse_args(argv)
    if args.keep_runs < 0:
        sys.stderr.write("Error: --keep-runs must be >= 0\n")
        return 2

    root = args.root.resolve()

    if not root.exists() or not root.is_dir():
        sys.stderr.write(f"Error: root directory does not exist: {root}\n")
        return 2

    label = args.project_label or root.name
    now_utc = dt.datetime.now(dt.timezone.utc)
    run_id = "reproducible" if args.no_timestamp else now_utc.strftime("%Y%m%d_%H%M%S")
    generated_at = None if args.no_timestamp else now_utc.isoformat()
    out_dir = args.output_dir.resolve() if args.output_dir is not None else (root / "exports" / "dev" / run_id).resolve()
    out_dir.mkdir(parents=True, exist_ok=True)

    run = OrchestratorRun(
        run_id=run_id, profile=args.profile, root_label=label,
        root=root, output_dir=out_dir, generated_at_utc=generated_at,
    )
    git_info = _get_git_info(root)
    py_exec = sys.executable
    scripts_dir = _resolve_scripts_dir(root)
    flavor = _read_manifest_flavor(root)

    if args.profile in ("snapshot", "review"):
        _run_snapshot_and_review(run, scripts_dir, py_exec, no_timestamp=args.no_timestamp, flavor=flavor)
    elif args.profile == "verify":
        _run_verify(run, scripts_dir, py_exec, flavor=flavor)

    structure_json = out_dir / "structure.json"
    metrics_json = out_dir / "codebase_metrics.json"
    impact_json = out_dir / "change_impact.json"
    brief_content = build_development_brief(
        run,
        git_info,
        structure_json_path=structure_json if structure_json.exists() else None,
        metrics_json_path=metrics_json if metrics_json.exists() else None,
        impact_json_path=impact_json if impact_json.exists() else None,
    )
    manifest_payload = build_manifest_payload(run, git_info)

    brief_file = out_dir / "development_brief.md"
    manifest_file = out_dir / "manifest.json"
    brief_file.write_text(brief_content, encoding="utf-8")
    manifest_file.write_text(json.dumps(manifest_payload, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")

    pruned_dirs: list[Path] = []
    if args.output_dir is None and not args.no_timestamp and args.keep_runs > 0:
        pruned_dirs = _prune_old_runs(out_dir.parent, args.keep_runs, current_dir=out_dir)

    has_fatal = any(s.status == "error" for s in run.steps) or bool(run.errors)
    if args.profile == "verify":
        _scrivi_timbro_verify(root, scripts_dir, has_fatal, generated_at)

    if args.brief_only:
        sys.stdout.write(brief_content)
    else:
        _stampa_esito_console(run, manifest_file, brief_file, pruned_dirs, has_fatal)

    return 1 if has_fatal else 0


if __name__ == "__main__":
    sys.exit(main())
