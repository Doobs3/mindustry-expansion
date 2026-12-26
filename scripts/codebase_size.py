"""Deterministic codebase metrics collector and SLOC budget linter.

Calculates repository volume metrics (file count, bytes, lines of code,
breakdown by extension, top largest files) and enforces source line of code
(SLOC) thresholds on files and functions with ratchet mechanism via --check.

Part of ai-dev-framework (optional script): do not edit it in the project, it is updated with the kit.

Usage:
    python scripts/codebase_size.py --check
    python scripts/codebase_size.py --format both --output exports/dev/codebase_metrics
"""

from __future__ import annotations

import argparse
import ast
import datetime as dt
import json
import os
import subprocess
import sys
from dataclasses import asdict, dataclass, field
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
TOOL_NAME = "codebase_size"
DEFAULT_EXCLUDED_PATHS = {".git"}

_COMMENT_GROUPS: tuple[tuple[tuple[str, ...], tuple[str, ...]], ...] = (
    (("#",), (".py", ".sh", ".bash", ".zsh", ".ps1", ".psm1", ".r", ".rb", ".yaml", ".yml", ".toml", ".dockerfile", "dockerfile")),
    ((";", "#"), (".ini", ".cfg")),
    (("//", "/*", "*"), (".js", ".jsx", ".ts", ".tsx", ".c", ".h", ".cpp", ".hpp", ".cs", ".go", ".rs", ".java", ".swift", ".kt", ".scala", ".scss")),
    (("//", "#", "/*", "*"), (".php",)),
    (("--", "/*", "*"), (".sql",)),
    (("--",), (".lua",)),
    (("<!--",), (".html", ".xml")),
    (("/*", "*"), (".css",)),
)
COMMENT_PREFIXES: dict[str, tuple[str, ...]] = {
    ext: prefixes for prefixes, exts in _COMMENT_GROUPS for ext in exts
}

DEFAULT_FILE_WARN_SLOC = 400
DEFAULT_FILE_MAX_SLOC = 800
DEFAULT_FUNC_WARN_SLOC = 50
DEFAULT_FUNC_MAX_SLOC = 100
DEFAULT_TEST_FILE_WARN_SLOC = 800
DEFAULT_TEST_FILE_MAX_SLOC = 1500
DEFAULT_TEST_FUNC_WARN_SLOC = 75
DEFAULT_TEST_FUNC_MAX_SLOC = 150
DEFAULT_LEGACY_MOTIVO = "Baseline legacy all'adozione del controllo SLOC"

CODE_EXTENSIONS = {
    ".py", ".r", ".js", ".jsx", ".ts", ".tsx",
    ".c", ".h", ".cpp", ".hpp", ".cs", ".go",
    ".rs", ".java", ".kt", ".scala", ".swift",
    ".rb", ".php", ".lua", ".sh", ".bash", ".ps1",
}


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
class FunctionMetric:
    rel_path: str
    name: str
    line_start: int
    line_end: int
    sloc: int


@dataclass
class FileMetric:
    rel_path: str
    extension: str
    size_bytes: int
    total_lines: int = 0
    code_lines: int = 0
    comment_lines: int = 0
    blank_lines: int = 0
    is_binary: bool = False
    functions: list[FunctionMetric] = field(default_factory=list)


@dataclass
class ExtensionStats:
    extension: str
    file_count: int = 0
    total_bytes: int = 0
    total_lines: int = 0
    code_lines: int = 0
    comment_lines: int = 0
    blank_lines: int = 0


@dataclass
class CodebaseStats:
    total_files: int = 0
    total_bytes: int = 0
    total_lines: int = 0
    total_code_lines: int = 0
    total_comment_lines: int = 0
    total_blank_lines: int = 0
    binary_files_count: int = 0
    scan_method: str = "filesystem"
    git_fallback_reason: str | None = None
    warnings: list[StructuredMessage] = field(default_factory=list)
    errors: list[StructuredMessage] = field(default_factory=list)


def _normalize_rel_path(path_value: str) -> str:
    return path_value.replace("\\", "/").strip("/")


def _is_binary_file(sample: bytes) -> bool:
    return b"\x00" in sample


def _analyze_text_lines(lines: list[str], ext_key: str) -> tuple[int, int, int, int]:
    prefixes = COMMENT_PREFIXES.get(ext_key, ())
    blank = comment = code = 0
    for line in lines:
        stripped = line.strip()
        if not stripped:
            blank += 1
        elif prefixes and any(stripped.startswith(p) for p in prefixes):
            comment += 1
        else:
            code += 1
    return len(lines), code, comment, blank


def _analyze_notebook(content: str, rel_path: str, warnings: list[StructuredMessage]) -> tuple[int, int, int, int]:
    try:
        nb_data = json.loads(content)
        all_lines: list[str] = []
        for cell in nb_data.get("cells", []):
            source = cell.get("source", [])
            if isinstance(source, str):
                cell_lines = source.splitlines()
            elif isinstance(source, list):
                cell_lines = [line.rstrip("\r\n") for line in source]
            else:
                cell_lines = []

            if cell.get("cell_type", "") == "markdown":
                all_lines.extend("# " + l if l.strip() else "" for l in cell_lines)
            else:
                all_lines.extend(cell_lines)

        return _analyze_text_lines(all_lines, ".py")
    except Exception as exc:
        warnings.append(StructuredMessage("MALFORMED_NOTEBOOK", f"Failed to parse Jupyter notebook: {exc}", rel_path))
        return _analyze_text_lines(content.splitlines(), "")


def analyze_python_functions(content: str, rel_path: str) -> list[FunctionMetric]:
    """Estrae funzioni e metodi Python con relativo conteggio SLOC via AST."""
    try:
        tree = ast.parse(content, filename=rel_path)
    except SyntaxError:
        return []

    lines = content.splitlines()
    results: list[FunctionMetric] = []

    def visit_node(node: ast.AST, prefix: str = "") -> None:
        if isinstance(node, (ast.FunctionDef, ast.AsyncFunctionDef)):
            full_name = f"{prefix}{node.name}"
            start = node.lineno
            end = getattr(node, "end_lineno", start)
            _, code_lines, _, _ = _analyze_text_lines(lines[start - 1 : end], ".py")
            results.append(FunctionMetric(rel_path, full_name, start, end, code_lines))
            new_prefix = f"{full_name}."
            for child in ast.iter_child_nodes(node):
                visit_node(child, new_prefix)
        elif isinstance(node, ast.ClassDef):
            new_prefix = f"{prefix}{node.name}."
            for child in ast.iter_child_nodes(node):
                visit_node(child, new_prefix)
        else:
            for child in ast.iter_child_nodes(node):
                visit_node(child, prefix)

    for top_node in ast.iter_child_nodes(tree):
        visit_node(top_node)
    return results


def _analyze_file(file_path: Path, rel_path: str, stats: CodebaseStats) -> FileMetric | None:
    try:
        size_bytes = file_path.stat().st_size
    except OSError as exc:
        stats.warnings.append(StructuredMessage("FILE_STAT_ERROR", f"Cannot stat file: {exc}", rel_path))
        return None

    ext = file_path.suffix.lower()
    ext_key = ext if ext else file_path.name.lower()
    ext_label = ext or "[no_ext]"

    if size_bytes == 0:
        return FileMetric(rel_path, ext_label, 0)

    try:
        with open(file_path, "rb") as f:
            sample = f.read(8192)
            if _is_binary_file(sample):
                stats.binary_files_count += 1
                return FileMetric(rel_path, ext_label, size_bytes, is_binary=True)
            f.seek(0)
            raw = f.read()

        try:
            content = raw.decode("utf-8")
        except UnicodeDecodeError:
            try:
                content = raw.decode("latin-1")
            except Exception:
                stats.binary_files_count += 1
                return FileMetric(rel_path, ext_label, size_bytes, is_binary=True)

        functions: list[FunctionMetric] = []
        if ext == ".ipynb":
            tot, cod, com, blk = _analyze_notebook(content, rel_path, stats.warnings)
        else:
            if ext == ".py":
                functions = analyze_python_functions(content, rel_path)
            tot, cod, com, blk = _analyze_text_lines(content.splitlines(), ext_key)

        return FileMetric(rel_path, ext_label, size_bytes, tot, cod, com, blk, functions=functions)
    except OSError as exc:
        stats.warnings.append(StructuredMessage("FILE_READ_ERROR", f"Cannot read file: {exc}", rel_path))
        return None


def _scan_paths_git(root: Path) -> tuple[list[str] | None, str | None]:
    try:
        check = subprocess.run(["git", "-C", str(root), "rev-parse", "--is-inside-work-tree"],
                               capture_output=True, text=True, check=False)
        if check.returncode != 0 or check.stdout.strip() != "true":
            return None, "Root is not inside a Git work tree"

        res = subprocess.run(["git", "-C", str(root), "ls-files", "--cached", "--others", "--exclude-standard", "-z"],
                             capture_output=True, check=False)
        if res.returncode != 0:
            return None, f"git ls-files failed with code {res.returncode}"

        return [_normalize_rel_path(p.decode("utf-8", errors="replace")) for p in res.stdout.split(b"\x00") if p], None
    except Exception as exc:
        return None, f"Git scan failed: {exc}"


def _scan_paths_fs(root: Path) -> list[str]:
    paths: list[str] = []
    for dirpath, dirnames, filenames in os.walk(root):
        rel_dir = os.path.relpath(dirpath, root)
        parts = Path(rel_dir).parts if rel_dir != "." else ()
        if any(p in DEFAULT_EXCLUDED_PATHS for p in parts):
            dirnames[:] = []
            continue
        dirnames[:] = [d for d in dirnames if d not in DEFAULT_EXCLUDED_PATHS and not d.startswith(".")]
        for fn in filenames:
            if not fn.startswith("."):
                paths.append(_normalize_rel_path((Path(dirpath) / fn).relative_to(root).as_posix()))
    return paths


def collect_codebase_metrics(
    root: Path, *, use_git: bool = True, excluded_paths: set[str] | None = None
) -> tuple[CodebaseStats, list[FileMetric], dict[str, ExtensionStats]]:
    excluded = DEFAULT_EXCLUDED_PATHS if excluded_paths is None else excluded_paths
    stats = CodebaseStats()
    paths, reason = _scan_paths_git(root) if use_git else (None, None)
    if paths is not None:
        stats.scan_method = "git"
    else:
        stats.scan_method = "filesystem"
        stats.git_fallback_reason = reason if use_git else None
        paths = _scan_paths_fs(root)

    file_metrics: list[FileMetric] = []
    ext_map: dict[str, ExtensionStats] = {}
    for rel in paths:
        if any(rel == exc or rel.startswith(f"{exc}/") for exc in excluded):
            continue
        full_p = root / rel
        if not full_p.is_file():
            continue
        metric = _analyze_file(full_p, rel, stats)
        if metric is None:
            continue
        file_metrics.append(metric)
        stats.total_files += 1
        stats.total_bytes += metric.size_bytes
        stats.total_lines += metric.total_lines
        stats.total_code_lines += metric.code_lines
        stats.total_comment_lines += metric.comment_lines
        stats.total_blank_lines += metric.blank_lines

        es = ext_map.setdefault(metric.extension, ExtensionStats(extension=metric.extension))
        es.file_count += 1
        es.total_bytes += metric.size_bytes
        es.total_lines += metric.total_lines
        es.code_lines += metric.code_lines
        es.comment_lines += metric.comment_lines
        es.blank_lines += metric.blank_lines

    return stats, file_metrics, ext_map


def _format_bytes(num_bytes: int) -> str:
    for unit in ("B", "KB", "MB", "GB"):
        if abs(num_bytes) < 1024.0:
            return f"{num_bytes:3.1f} {unit}" if unit != "B" else f"{num_bytes} B"
        num_bytes /= 1024.0
    return f"{num_bytes:.1f} TB"


def render_markdown(
    stats: CodebaseStats, file_metrics: list[FileMetric], ext_map: dict[str, ExtensionStats],
    *, root_label: str, top_n: int = 10, generated_at_utc: str | None = None,
) -> str:
    header_meta = (
        f"> **Generated at (UTC):** {generated_at_utc} | **Scan Method:** {stats.scan_method}"
        if generated_at_utc else f"> **Scan Method:** {stats.scan_method} (Deterministic run)"
    )
    lines = [
        f"# Codebase Metrics — {root_label}", "", header_meta, "", "## Summary", "",
        "| Metrica | Valore |", "| :--- | :--- |",
        f"| **Totale File** | {stats.total_files:,} |",
        f"| **Dimensione Totale** | {_format_bytes(stats.total_bytes)} ({stats.total_bytes:,} byte) |",
        f"| **Righe Totali (LOC)** | {stats.total_lines:,} |",
        f"| **Righe di Codice Effettivo** | {stats.total_code_lines:,} |",
        f"| **Righe di Commento / Docs** | {stats.total_comment_lines:,} |",
        f"| **Righe Vuote** | {stats.total_blank_lines:,} |",
        f"| **File Binari Rilevati** | {stats.binary_files_count} |",
        "", "## Breakdown per Estensione", "",
        "| Estensione | File | Dimensione | Totale Righe | Codice | Commenti | Righe Vuote |",
        "| :--- | ---: | ---: | ---: | ---: | ---: | ---: |",
    ]
    for es in sorted(ext_map.values(), key=lambda e: e.total_bytes, reverse=True):
        lines.append(
            f"| `{es.extension}` | {es.file_count:,} | {_format_bytes(es.total_bytes)} | "
            f"{es.total_lines:,} | {es.code_lines:,} | {es.comment_lines:,} | {es.blank_lines:,} |"
        )

    top_by_size = sorted(file_metrics, key=lambda f: f.size_bytes, reverse=True)[:top_n]
    lines.extend(["", f"## Top {min(top_n, len(top_by_size))} File per Dimensione (Byte)", "",
                  "| Percorso | Dimensione | Righe Totali | Tipo |", "| :--- | ---: | ---: | :--- |"])
    for f in top_by_size:
        lines.append(f"| `{f.rel_path}` | {_format_bytes(f.size_bytes)} | {f.total_lines:,} | {'Binario' if f.is_binary else 'Testo'} |")

    top_by_loc = sorted([f for f in file_metrics if not f.is_binary], key=lambda f: f.total_lines, reverse=True)[:top_n]
    lines.extend(["", f"## Top {min(top_n, len(top_by_loc))} File per Righe di Codice (LOC)", "",
                  "| Percorso | Totale Righe | Codice | Commenti | Righe Vuote |", "| :--- | ---: | ---: | ---: | ---: |"])
    for f in top_by_loc:
        lines.append(f"| `{f.rel_path}` | {f.total_lines:,} | {f.code_lines:,} | {f.comment_lines:,} | {f.blank_lines:,} |")

    if stats.warnings:
        lines.extend(["", "## Warnings", ""])
        for w in stats.warnings:
            p_str = f" (`{w.path}`)" if w.path else ""
            lines.append(f"- **{w.code}**: {w.message}{p_str}")
    return "\n".join(lines) + "\n"


def build_json_payload(
    stats: CodebaseStats, file_metrics: list[FileMetric], ext_map: dict[str, ExtensionStats],
    *, root_label: str, top_n: int = 10, generated_at_utc: str | None = None,
) -> dict[str, Any]:
    top_by_size = sorted(file_metrics, key=lambda f: f.size_bytes, reverse=True)[:top_n]
    top_by_loc = sorted([f for f in file_metrics if not f.is_binary], key=lambda f: f.total_lines, reverse=True)[:top_n]
    status = "error" if stats.errors else ("partial" if stats.warnings else "ok")
    sorted_exts = sorted(ext_map.values(), key=lambda e: e.total_bytes, reverse=True)
    return {
        "schema_version": SCHEMA_VERSION, "tool": TOOL_NAME,
        "generated_at_utc": generated_at_utc, "root_label": root_label, "status": status,
        "summary": {
            "total_files": stats.total_files, "total_bytes": stats.total_bytes,
            "total_lines": stats.total_lines, "total_code_lines": stats.total_code_lines,
            "total_comment_lines": stats.total_comment_lines, "total_blank_lines": stats.total_blank_lines,
            "binary_files_count": stats.binary_files_count, "scan_method": stats.scan_method,
            "git_fallback_reason": stats.git_fallback_reason,
        },
        "items": [asdict(es) for es in sorted_exts],
        "top_files_by_size": [{"path": f.rel_path, "size_bytes": f.size_bytes, "total_lines": f.total_lines, "is_binary": f.is_binary} for f in top_by_size],
        "top_files_by_loc": [{"path": f.rel_path, "total_lines": f.total_lines, "code_lines": f.code_lines, "comment_lines": f.comment_lines, "blank_lines": f.blank_lines} for f in top_by_loc],
        "warnings": [w.to_payload() for w in stats.warnings],
        "errors": [e.to_payload() for e in stats.errors],
    }


DEFAULT_FRAMEWORK_SCRIPTS: tuple[str, ...] = (
    "framework_check.py", "git_gate.py", "docs_lint.py", "context_budget_audit.py",
    "change_impact_snapshot.py", "repo_clean.py", "codebase_size.py",
    "dev_orchestrator.py", "project_structure_snapshot.py", "structure_sync.py", "bundle_docs.py",
)


def _is_test_path(rel_path: str) -> bool:
    """True when rel_path points to a test module or file under tests/."""
    parts = _normalize_rel_path(rel_path).lower().split("/")
    if any(part in ("tests", "test", "__tests__") for part in parts[:-1]):
        return True
    name = parts[-1]
    return (
        name.startswith("test_")
        or name.endswith(("_test.py", "_test.js", "_test.jsx", "_test.ts", "_test.tsx"))
        or any(t in name for t in (".test.", ".spec.", "_spec."))
    )


def _matches_prefix(rel_path: str, prefixes: tuple[str, ...]) -> bool:
    return any(rel_path == p or rel_path.startswith(f"{p}/") for p in prefixes)


@dataclass
class SlocCheckConfig:
    file_warn_sloc: int = DEFAULT_FILE_WARN_SLOC
    file_max_sloc: int = DEFAULT_FILE_MAX_SLOC
    func_warn_sloc: int = DEFAULT_FUNC_WARN_SLOC
    func_max_sloc: int = DEFAULT_FUNC_MAX_SLOC
    test_file_warn_sloc: int = DEFAULT_TEST_FILE_WARN_SLOC
    test_file_max_sloc: int = DEFAULT_TEST_FILE_MAX_SLOC
    test_func_warn_sloc: int = DEFAULT_TEST_FUNC_WARN_SLOC
    test_func_max_sloc: int = DEFAULT_TEST_FUNC_MAX_SLOC
    protected_paths: tuple[str, ...] = ()
    framework_paths: tuple[str, ...] = ()
    file_derogations: dict[str, dict[str, Any]] = field(default_factory=dict)
    func_derogations: dict[str, dict[str, Any]] = field(default_factory=dict)

    def file_thresholds(self, rel_path: str) -> tuple[int, int]:
        return (self.test_file_warn_sloc, self.test_file_max_sloc) if _is_test_path(rel_path) else (self.file_warn_sloc, self.file_max_sloc)

    def func_thresholds(self, rel_path: str) -> tuple[int, int]:
        return (self.test_func_warn_sloc, self.test_func_max_sloc) if _is_test_path(rel_path) else (self.func_warn_sloc, self.func_max_sloc)


def load_check_config(root: Path) -> SlocCheckConfig:
    manifest_path = root / ".ai-dev-framework.json"
    if not manifest_path.is_file():
        return SlocCheckConfig()
    try:
        data = json.loads(manifest_path.read_text(encoding="utf-8"))
    except Exception:
        return SlocCheckConfig()

    cfg = data.get("soglie_dimensione_codice", {})
    prot = tuple(_normalize_rel_path(p) for p in data.get("percorsi_protetti", []))
    fw_paths_set: set[str] = set()
    impronte = data.get("installazione", {}).get("impronte", {})
    if isinstance(impronte, dict):
        for k in impronte:
            if isinstance(k, str) and k and not k.startswith("#"):
                clean = _normalize_rel_path(k.split("#")[0].strip())
                if clean:
                    fw_paths_set.add(clean)

    cartella_script = _normalize_rel_path(data.get("cartella_script", "scripts"))
    for s_name in DEFAULT_FRAMEWORK_SCRIPTS:
        fw_paths_set.add(f"{cartella_script}/{s_name}")

    return SlocCheckConfig(
        file_warn_sloc=cfg.get("file_warn_sloc", DEFAULT_FILE_WARN_SLOC),
        file_max_sloc=cfg.get("file_max_sloc", DEFAULT_FILE_MAX_SLOC),
        func_warn_sloc=cfg.get("func_warn_sloc", DEFAULT_FUNC_WARN_SLOC),
        func_max_sloc=cfg.get("func_max_sloc", DEFAULT_FUNC_MAX_SLOC),
        test_file_warn_sloc=cfg.get("test_file_warn_sloc", DEFAULT_TEST_FILE_WARN_SLOC),
        test_file_max_sloc=cfg.get("test_file_max_sloc", DEFAULT_TEST_FILE_MAX_SLOC),
        test_func_warn_sloc=cfg.get("test_func_warn_sloc", DEFAULT_TEST_FUNC_WARN_SLOC),
        test_func_max_sloc=cfg.get("test_func_max_sloc", DEFAULT_TEST_FUNC_MAX_SLOC),
        protected_paths=prot,
        framework_paths=tuple(sorted(fw_paths_set)),
        file_derogations=data.get("deroghe_dimensione_file", {}),
        func_derogations=data.get("deroghe_dimensione_funzioni", {}),
    )


@dataclass(frozen=True)
class CheckFinding:
    level: str  # "ERRORE" | "AVVISO"
    code: str
    target: str
    sloc: int
    threshold: int
    message: str


def _maybe_add_ratchet_notice(
    findings: list[CheckFinding], is_file: bool, noun: str, target: str, sloc: int, max_allowed: int
) -> None:
    if sloc < max_allowed:
        tail = " per bloccare la ricrescita." if is_file else "."
        msg = (f"Cricchetto: {noun} ha ridotto le righe a {sloc} SLOC (tetto approvato: {max_allowed}). "
               f"Aggiornare 'max_sloc' a {sloc} nel manifesto{tail}")
        findings.append(CheckFinding("AVVISO", "RATCHET_NOTICE", target, sloc, max_allowed, msg))


def _check_sloc_budget(
    *, kind: str, target: str, sloc: int, warn_limit: int, max_limit: int,
    derogations: dict[str, dict[str, Any]], findings: list[CheckFinding], line_start: int | None = None,
) -> None:
    is_file = kind == "file"
    exceed_code = "FILE_SLOC_EXCEEDED" if is_file else "FUNC_SLOC_EXCEEDED"
    warn_code = "FILE_SLOC_WARNING" if is_file else "FUNC_SLOC_WARNING"
    label = f"Il file '{target}'" if is_file else f"La funzione '{target}' (riga {line_start})"
    noun = f"'{target}'" if is_file else f"la funzione '{target}'"

    if sloc > max_limit:
        if target in derogations:
            max_allowed = int(derogations[target].get("max_sloc", max_limit))
            if sloc > max_allowed:
                tail = " Scomporre il file o aggiornare la deroga approvata." if is_file else ""
                findings.append(CheckFinding("ERRORE", exceed_code, target, sloc, max_allowed,
                                             f"{label} ({sloc} SLOC) supera il tetto derogato di {max_allowed} SLOC.{tail}"))
            else:
                _maybe_add_ratchet_notice(findings, is_file, noun, target, sloc, max_allowed)
            return
        hint = ("Scomporre il file o registrare una deroga motivata in .ai-dev-framework.json."
                if is_file else "Scomporre in helper privati o registrare una deroga in .ai-dev-framework.json.")
        findings.append(CheckFinding("ERRORE", exceed_code, target, sloc, max_limit,
                                     f"{label} ha {sloc} SLOC (limite consentito: {max_limit}). {hint}"))
        return

    if sloc > warn_limit:
        if target in derogations:
            max_allowed = int(derogations[target].get("max_sloc", max_limit))
            _maybe_add_ratchet_notice(findings, is_file, noun, target, sloc, max_allowed)
            return
        extra = " Valutare la scomposizione modulare." if is_file else ""
        findings.append(CheckFinding("AVVISO", warn_code, target, sloc, warn_limit,
                                     f"{label} ha {sloc} SLOC (soglia avviso: {warn_limit}).{extra}"))


def _split_derogation_target(key: str, is_file: bool) -> tuple[str, str]:
    if is_file:
        norm = _normalize_rel_path(key)
        return norm, norm
    parts = key.split("::", 1)
    f_file = _normalize_rel_path(parts[0].strip()) if parts else ""
    norm_key = f"{f_file}::{parts[1].strip()}" if len(parts) > 1 else key
    return f_file, norm_key


def _check_stale_entries(
    derogations: dict[str, dict[str, Any]], sloc_map: dict[str, int], config: SlocCheckConfig,
    findings: list[CheckFinding], *, is_file: bool,
) -> None:
    subject, missing_phrase = ("il file", "un file inesistente") if is_file else ("la funzione", "una funzione non trovata")
    for raw_key in derogations:
        f_file, norm_key = _split_derogation_target(raw_key, is_file)
        _, max_limit = config.file_thresholds(f_file) if is_file else config.func_thresholds(f_file)
        if _matches_prefix(f_file, config.framework_paths):
            sloc = sloc_map.get(norm_key, sloc_map.get(raw_key, 0))
            findings.append(CheckFinding("AVVISO", "STALE_DEROGATION", raw_key, sloc, max_limit,
                f"La deroga per {subject} '{raw_key}' non è necessaria: gli script del framework sono esclusi automaticamente dal controllo SLOC. Rimuoverla dal manifesto."))
            continue
        current = sloc_map.get(norm_key)
        if current is None and not is_file:
            current = sloc_map.get(raw_key)
        if current is None:
            findings.append(CheckFinding("AVVISO", "STALE_DEROGATION", raw_key, 0, max_limit,
                f"La deroga per {subject} '{raw_key}' punta a {missing_phrase}. Rimuoverla dal manifesto."))
        elif current <= max_limit:
            findings.append(CheckFinding("AVVISO", "STALE_DEROGATION", raw_key, current, max_limit,
                f"La deroga per {subject} '{raw_key}' non è più necessaria ({current} SLOC <= limite {max_limit}). Rimuoverla dal manifesto."))


def _check_stale_derogations(
    config: SlocCheckConfig, file_metrics: list[FileMetric], findings: list[CheckFinding]
) -> None:
    file_sloc_map = {m.rel_path: m.code_lines for m in file_metrics}
    func_sloc_map = {f"{m.rel_path}::{f.name}": f.sloc for m in file_metrics for f in m.functions}
    _check_stale_entries(config.file_derogations, file_sloc_map, config, findings, is_file=True)
    _check_stale_entries(config.func_derogations, func_sloc_map, config, findings, is_file=False)


def _eligible_code_metrics(file_metrics: list[FileMetric], config: SlocCheckConfig) -> list[FileMetric]:
    return [
        m for m in file_metrics
        if not m.is_binary and m.extension in CODE_EXTENSIONS
        and not _matches_prefix(m.rel_path, config.protected_paths)
        and not _matches_prefix(m.rel_path, config.framework_paths)
    ]


def run_codebase_check(root: Path, file_metrics: list[FileMetric]) -> tuple[list[CheckFinding], int, int]:
    config = load_check_config(root)
    findings: list[CheckFinding] = []
    eligible = _eligible_code_metrics(file_metrics, config)

    total_funcs = 0
    for metric in eligible:
        f_warn, f_max = config.file_thresholds(metric.rel_path)
        _check_sloc_budget(kind="file", target=metric.rel_path, sloc=metric.code_lines, warn_limit=f_warn,
                           max_limit=f_max, derogations=config.file_derogations, findings=findings)
        fn_warn, fn_max = config.func_thresholds(metric.rel_path)
        for func in metric.functions:
            total_funcs += 1
            _check_sloc_budget(kind="func", target=f"{metric.rel_path}::{func.name}", sloc=func.sloc,
                               warn_limit=fn_warn, max_limit=fn_max, derogations=config.func_derogations,
                               findings=findings, line_start=func.line_start)

    _check_stale_derogations(config, file_metrics, findings)
    return findings, len(eligible), total_funcs


def _tighten_derogation_group(
    raw_derogs: dict[str, dict[str, Any]], sloc_map: dict[str, int], config: SlocCheckConfig,
    ops: list[str], *, is_file: bool,
) -> dict[str, dict[str, Any]]:
    kind_noun = "file" if is_file else "funzione"
    derogs = {k: dict(v) for k, v in raw_derogs.items() if isinstance(v, dict)}
    for key in list(derogs):
        f_file, norm_key = _split_derogation_target(key, is_file)
        _, max_limit = config.file_thresholds(f_file) if is_file else config.func_thresholds(f_file)
        current = sloc_map.get(norm_key)
        if current is None and not is_file:
            current = sloc_map.get(key)
        if _matches_prefix(f_file, config.framework_paths) or current is None or current <= max_limit:
            ops.append(f"- Rimuovi deroga obsoleta {kind_noun}: {key}")
            del derogs[key]
            continue
        old_max = int(derogs[key].get("max_sloc", max_limit))
        if current < old_max:
            derogs[key]["max_sloc"] = current
            ops.append(f"- Abbassa tetto {kind_noun} {key}: {old_max} -> {current} SLOC")
    return derogs


def _collect_ratchet_tighten_ops(
    config: SlocCheckConfig, file_metrics: list[FileMetric]
) -> tuple[list[str], dict[str, dict[str, Any]], dict[str, dict[str, Any]]]:
    """Compute safe ratchet tightening and stale-derogation removals."""
    ops: list[str] = []
    file_sloc = {m.rel_path: m.code_lines for m in file_metrics}
    func_sloc = {f"{m.rel_path}::{f.name}": f.sloc for m in file_metrics for f in m.functions}
    file_derogs = _tighten_derogation_group(config.file_derogations, file_sloc, config, ops, is_file=True)
    func_derogs = _tighten_derogation_group(config.func_derogations, func_sloc, config, ops, is_file=False)
    return ops, file_derogs, func_derogs


def _collect_ratchet_init_ops(
    config: SlocCheckConfig, file_metrics: list[FileMetric], motivo: str
) -> tuple[list[str], dict[str, dict[str, Any]], dict[str, dict[str, Any]]]:
    """Compute baseline derogations for existing un-derogated legacy violations."""
    ops: list[str] = []
    file_derogs = {k: dict(v) for k, v in config.file_derogations.items() if isinstance(v, dict)}
    func_derogs = {k: dict(v) for k, v in config.func_derogations.items() if isinstance(v, dict)}

    for metric in _eligible_code_metrics(file_metrics, config):
        _, f_max = config.file_thresholds(metric.rel_path)
        if metric.code_lines > f_max and metric.rel_path not in file_derogs:
            file_derogs[metric.rel_path] = {"max_sloc": metric.code_lines, "motivo": motivo}
            ops.append(f"- Registra deroga file {metric.rel_path}: max_sloc={metric.code_lines}")
        _, fn_max = config.func_thresholds(metric.rel_path)
        for func in metric.functions:
            func_id = f"{metric.rel_path}::{func.name}"
            if func.sloc > fn_max and func_id not in func_derogs:
                func_derogs[func_id] = {"max_sloc": func.sloc, "motivo": motivo}
                ops.append(f"- Registra deroga funzione {func_id}: max_sloc={func.sloc}")

    return ops, file_derogs, func_derogs


def _run_ratchet_command(
    root: Path, file_metrics: list[FileMetric], *, init_mode: bool, apply: bool, motivo: str
) -> int:
    manifest_path = root / ".ai-dev-framework.json"
    if not manifest_path.is_file():
        sys.stderr.write("Errore: .ai-dev-framework.json non trovato.\n")
        return 1
    try:
        manifest_data = json.loads(manifest_path.read_text(encoding="utf-8"))
    except Exception as exc:
        sys.stderr.write(f"Errore lettura .ai-dev-framework.json: {exc}\n")
        return 1

    if init_mode and len(motivo.strip()) < 5:
        sys.stderr.write("Errore: --motivo deve contenere almeno 5 caratteri.\n")
        return 2

    config = load_check_config(root)
    ops, new_files, new_funcs = (
        _collect_ratchet_init_ops(config, file_metrics, motivo.strip())
        if init_mode else _collect_ratchet_tighten_ops(config, file_metrics)
    )

    if not ops:
        print("Nessun aggiornamento al cricchetto necessario in .ai-dev-framework.json.")
    else:
        print("Aggiornamenti cricchetto applicati:" if apply else "Anteprima aggiornamenti cricchetto (.ai-dev-framework.json):")
        for op in ops:
            print(op)
        if apply:
            for key, val in (("deroghe_dimensione_file", new_files), ("deroghe_dimensione_funzioni", new_funcs)):
                if val:
                    manifest_data[key] = val
                else:
                    manifest_data.pop(key, None)
            manifest_path.write_text(json.dumps(manifest_data, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
            print("Manifesto .ai-dev-framework.json aggiornato.")
        else:
            print("\nNessuna modifica scritta. Rilancia con --applica per aggiornare .ai-dev-framework.json.")

    if not init_mode:
        findings, _, _ = run_codebase_check(root, file_metrics)
        remaining_errors = [f for f in findings if f.level == "ERRORE"]
        if remaining_errors:
            sys.stderr.write(f"\nAttenzione: restano {len(remaining_errors)} violazioni SLOC senza deroga (esegui --check per i dettagli).\n")
            return 1
    return 0


def format_check_output(
    findings: list[CheckFinding], total_files: int, total_funcs: int, as_json: bool = False
) -> tuple[str, int]:
    errors = [f for f in findings if f.level == "ERRORE"]
    warnings = [f for f in findings if f.level == "AVVISO"]
    exit_code = 1 if errors else 0

    if as_json:
        payload = {
            "schema_version": SCHEMA_VERSION, "tool": f"{TOOL_NAME}_check",
            "status": "error" if errors else ("warning" if warnings else "ok"),
            "summary": {"total_code_files": total_files, "total_functions": total_funcs,
                        "errors_count": len(errors), "warnings_count": len(warnings)},
            "findings": [asdict(f) for f in findings],
        }
        return json.dumps(payload, indent=2, ensure_ascii=False) + "\n", exit_code

    lines = ["🔍 Controllo dimensione codice (codebase_size --check)",
             f"File di codice analizzati: {total_files} | Funzioni analizzate: {total_funcs}", ""]
    if not findings:
        lines.extend(["✅ Tutti i file e le funzioni rispettano le soglie SLOC.", "Quality Gate: PASSATO ✅"])
        return "\n".join(lines) + "\n", 0

    lines.extend(f"❌ [ERRORE] {err.code}: {err.message}" for err in errors)
    lines.extend(f"⚠️ [AVVISO] {warn.code}: {warn.message}" for warn in warnings)
    lines.append("")
    lines.append(
        f"Quality Gate: FALLITO ❌ ({len(errors)} errori, {len(warnings)} avvisi)"
        if errors else f"Quality Gate: PASSATO CON AVVISI ⚠️ ({len(warnings)} avvisi)"
    )
    return "\n".join(lines) + "\n", exit_code


def parse_args(argv: list[str] | None = None) -> argparse.Namespace:
    parser = argparse.ArgumentParser(description="Deterministic codebase metrics collector and SLOC budget linter")
    parser.add_argument("--root", type=Path, default=Path("."), help="Path to repository root (default: '.')")
    parser.add_argument("--check", action="store_true", help="Verifica le soglie SLOC su file e funzioni con cricchetto nel manifesto")
    parser.add_argument("--aggiorna-cricchetto", action="store_true", help="Restringe i tetti del cricchetto e rimuove deroghe obsolete nel manifesto")
    parser.add_argument("--inizializza-cricchetto", action="store_true", help="Registra le deroghe iniziali per codice legacy sopra soglia nel manifesto")
    parser.add_argument("--applica", action="store_true", help="Scrive le modifiche al cricchetto in .ai-dev-framework.json (senza: solo anteprima)")
    parser.add_argument("--motivo", default=DEFAULT_LEGACY_MOTIVO, help="Motivazione per --inizializza-cricchetto (minimo 5 caratteri)")
    parser.add_argument("--format", dest="output_format", choices=("markdown", "json", "both"), default="markdown")
    parser.add_argument("--output", type=Path, default=None, help="Output destination (file or base path for both)")
    parser.add_argument("--top", type=int, default=10, help="Number of top files to display (default: 10)")
    parser.add_argument("--no-timestamp", action="store_true", help="Omit timestamp for deterministic artifacts")
    parser.add_argument("--no-git", dest="use_git", action="store_false", default=True, help="Disable Git scan and use filesystem")
    parser.add_argument("--project-label", default=None, help="Custom label for the project root")
    return parser.parse_args(argv)


def _write_report_outputs(args: argparse.Namespace, md_content: str, json_payload: dict[str, Any]) -> int:
    json_text = json.dumps(json_payload, indent=2, ensure_ascii=False) + "\n"
    if args.output is None:
        if args.output_format == "both":
            sys.stderr.write("Error: --output is required when --format is 'both'\n")
            return 2
        sys.stdout.write(md_content if args.output_format == "markdown" else json_text)
        return 0

    out_base = args.output
    out_base.parent.mkdir(parents=True, exist_ok=True)
    if args.output_format == "markdown":
        md_path = out_base if out_base.suffix == ".md" else out_base.with_suffix(".md")
        md_path.write_text(md_content, encoding="utf-8")
        print(f"Wrote Markdown metrics to: {md_path}")
    elif args.output_format == "json":
        json_path = out_base if out_base.suffix == ".json" else out_base.with_suffix(".json")
        json_path.write_text(json_text, encoding="utf-8")
        print(f"Wrote JSON metrics to: {json_path}")
    else:
        md_path = out_base.with_suffix(".md") if out_base.suffix in (".md", ".json") else out_base.parent / f"{out_base.name}.md"
        json_path = out_base.with_suffix(".json") if out_base.suffix in (".md", ".json") else out_base.parent / f"{out_base.name}.json"
        md_path.write_text(md_content, encoding="utf-8")
        json_path.write_text(json_text, encoding="utf-8")
        print(f"Wrote dual metrics to: {md_path} and {json_path}")
    return 0


def main(argv: list[str] | None = None) -> int:
    args = parse_args(argv)
    if sum(bool(m) for m in (args.check, args.aggiorna_cricchetto, args.inizializza_cricchetto)) > 1:
        sys.stderr.write("Errore: usa una sola modalità tra --check, --aggiorna-cricchetto e --inizializza-cricchetto.\n")
        return 2

    root = args.root.resolve()
    if not root.exists() or not root.is_dir():
        sys.stderr.write(f"Error: root directory does not exist: {root}\n")
        return 2

    label = args.project_label or root.name
    generated_at = None if args.no_timestamp else dt.datetime.now(dt.timezone.utc).isoformat()
    stats, file_metrics, ext_map = collect_codebase_metrics(root, use_git=args.use_git)

    if args.aggiorna_cricchetto or args.inizializza_cricchetto:
        return _run_ratchet_command(
            root, file_metrics, init_mode=args.inizializza_cricchetto, apply=args.applica, motivo=args.motivo
        )

    if args.check:
        findings, total_code_files, total_funcs = run_codebase_check(root, file_metrics)
        output_str, exit_code = format_check_output(
            findings, total_code_files, total_funcs, as_json=(args.output_format == "json")
        )
        if args.output is not None:
            args.output.parent.mkdir(parents=True, exist_ok=True)
            args.output.write_text(output_str, encoding="utf-8")
        else:
            (sys.stderr if exit_code != 0 else sys.stdout).write(output_str)
        return exit_code

    md_content = render_markdown(stats, file_metrics, ext_map, root_label=label, top_n=args.top, generated_at_utc=generated_at)
    json_payload = build_json_payload(stats, file_metrics, ext_map, root_label=label, top_n=args.top, generated_at_utc=generated_at)
    rc = _write_report_outputs(args, md_content, json_payload)
    if rc != 0:
        return rc
    return 0 if not stats.errors else 1


if __name__ == "__main__":
    sys.exit(main())
