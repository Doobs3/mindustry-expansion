"""Generate a deterministic project-structure snapshot.

The collector is intentionally standalone and cross-project. It prefers one
batch ``git ls-files`` scan, falls back to the filesystem when needed, and can
emit Markdown, JSON, or both from the same collected data.

Part of ai-dev-framework (optional script): do not edit it in the project, it is updated with the kit.

Usage:
    python scripts/project_structure_snapshot.py --format both --output exports/dev/structure
"""

from __future__ import annotations

import argparse
import datetime as dt
import json
import os
import subprocess
import sys
from dataclasses import dataclass, field
from pathlib import Path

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
TOOL_NAME = "project_structure_snapshot"
# ai-dev-kit è la cartella temporanea del kit durante setup e aggiornamenti
DEFAULT_EXCLUDED_PATHS = {".git", "ai-dev-kit"}


@dataclass(frozen=True)
class StructuredMessage:
    """Machine-readable collector warning or error."""

    code: str
    message: str
    path: str | None = None

    def to_payload(self) -> dict[str, str]:
        """Return a JSON-ready representation without empty fields."""

        payload = {"code": self.code, "message": self.message}
        if self.path is not None:
            payload["path"] = self.path
        return payload


@dataclass
class SnapshotStats:
    included_dirs: int = 0
    included_files: int = 0
    included_symlinks: int = 0
    ignored_by_git: int = 0
    ignored_by_exclude: int = 0
    max_depth_reached: bool = False
    scan_method: str = "filesystem"
    git_fallback_reason: str | None = None
    truncated_paths: list[str] = field(default_factory=list)
    permission_errors: list[str] = field(default_factory=list)
    symlinks_not_followed: list[str] = field(default_factory=list)
    missing_git_paths: list[str] = field(default_factory=list)


@dataclass
class TreeNode:
    name: str
    rel_path: str
    is_dir: bool
    kind: str = "file"
    children: list["TreeNode"] = field(default_factory=list)


@dataclass(frozen=True)
class GitScanResult:
    """Result of attempting to obtain the repository paths from Git."""

    paths: tuple[str, ...] | None
    fallback_reason: str | None = None

    @property
    def enabled(self) -> bool:
        return self.paths is not None


@dataclass
class _TreeBuilderNode:
    name: str
    rel_path: str
    is_dir: bool
    kind: str
    children: dict[str, "_TreeBuilderNode"] = field(default_factory=dict)


class GitPathScanner:
    """Read tracked and untracked non-ignored paths with one Git scan."""

    def __init__(self, root: Path) -> None:
        self._root = root

    def scan(self) -> GitScanResult:
        """Return repository paths or a reason for filesystem fallback."""

        try:
            repository_check = subprocess.run(
                ["git", "-C", str(self._root), "rev-parse", "--is-inside-work-tree"],
                capture_output=True,
                text=True,
                check=False,
            )
        except OSError as exc:
            return GitScanResult(
                paths=None,
                fallback_reason=f"Git is unavailable: {_os_error_detail(exc)}",
            )

        if repository_check.returncode != 0 or repository_check.stdout.strip() != "true":
            return GitScanResult(paths=None, fallback_reason="Root is not inside a Git work tree")

        try:
            result = subprocess.run(
                [
                    "git",
                    "-C",
                    str(self._root),
                    "ls-files",
                    "--cached",
                    "--others",
                    "--exclude-standard",
                    "-z",
                    "--",
                ],
                capture_output=True,
                check=False,
            )
        except OSError as exc:
            return GitScanResult(
                paths=None,
                fallback_reason=f"Git path scan failed: {_os_error_detail(exc)}",
            )

        if result.returncode != 0:
            return GitScanResult(
                paths=None,
                fallback_reason=f"Git path scan failed with exit code {result.returncode}",
            )

        paths = {
            _normalize_rel_path(os.fsdecode(raw_path))
            for raw_path in result.stdout.split(b"\0")
            if raw_path
        }
        return GitScanResult(paths=tuple(sorted(paths, key=_path_sort_key)))


def parse_args() -> argparse.Namespace:
    parser = argparse.ArgumentParser(
        description="Generate a deterministic repository-structure snapshot",
    )
    parser.add_argument(
        "--root",
        type=Path,
        default=Path("."),
        help="Root folder to scan (default: current directory)",
    )
    parser.add_argument(
        "--max-depth",
        type=int,
        default=4,
        help="Maximum depth for tree expansion (default: 4; -1 is unlimited)",
    )
    parser.add_argument(
        "--exclude",
        action="append",
        default=[],
        help=(
            "Relative path to exclude; can be repeated "
            "(example: --exclude docs/excluded --exclude .venv)"
        ),
    )
    parser.add_argument(
        "--respect-gitignore",
        dest="respect_gitignore",
        action="store_true",
        default=True,
        help="Use a batch Git path scan to exclude ignored paths (default: enabled)",
    )
    parser.add_argument(
        "--no-respect-gitignore",
        dest="respect_gitignore",
        action="store_false",
        help="Disable Git filtering and scan the filesystem",
    )
    parser.add_argument(
        "--include-hidden",
        action="store_true",
        default=True,
        help="Include hidden files/directories (default: enabled)",
    )
    parser.add_argument(
        "--no-include-hidden",
        dest="include_hidden",
        action="store_false",
        help="Exclude hidden files/directories",
    )
    parser.add_argument(
        "--format",
        dest="output_format",
        choices=("markdown", "json", "both"),
        default="markdown",
        help="Artifact format (default: markdown)",
    )
    parser.add_argument(
        "--output",
        type=Path,
        default=None,
        help=(
            "Output file for one format, or a base path for --format both "
            "(which writes .md and .json siblings)"
        ),
    )
    parser.add_argument(
        "--no-timestamp",
        action="store_true",
        help="Set generated_at_utc to null for reproducible artifacts",
    )
    parser.add_argument(
        "--absolute-root",
        action="store_true",
        help="Include the absolute root path in artifacts (default: '.')",
    )
    parser.add_argument(
        "--title",
        default="Project Structure Snapshot",
        help="Title for generated Markdown",
    )
    parser.add_argument(
        "--project-label",
        default=None,
        help="Optional label used as tree root line (default: root folder name)",
    )
    return parser.parse_args()


def _normalize_rel_path(path_value: str) -> str:
    return path_value.replace("\\", "/").strip("/")


def _path_sort_key(path_value: str) -> tuple[str, str]:
    return path_value.casefold(), path_value


def _os_error_detail(error: OSError) -> str:
    return error.strerror or type(error).__name__


def _is_hidden_path(rel_path: str) -> bool:
    return any(part.startswith(".") for part in Path(rel_path).parts)


def _is_excluded(rel_path: str, excluded: set[str]) -> bool:
    normalized = _normalize_rel_path(rel_path).casefold()
    if not normalized:
        return False
    return any(
        normalized == value.casefold() or normalized.startswith(f"{value.casefold()}/")
        for value in excluded
    )


def _load_gitignore_patterns(root: Path) -> list[str]:
    """Read basic ignore patterns from root/.gitignore for fallback and extra filtering."""
    gitignore = root / ".gitignore"
    if not gitignore.is_file():
        return []
    patterns: list[str] = []
    try:
        for raw in gitignore.read_text(encoding="utf-8", errors="replace").splitlines():
            line = raw.strip()
            if not line or line.startswith("#") or line.startswith("!"):
                continue
            patterns.append(line.replace("\\", "/"))
    except OSError:
        return []
    return patterns


def _matches_gitignore(rel_path: str, is_dir: bool, patterns: list[str]) -> bool:
    """Match a relative POSIX path against .gitignore patterns using fnmatch."""
    import fnmatch

    norm = _normalize_rel_path(rel_path)
    if not norm or not patterns:
        return False
    parts = norm.split("/")
    for pat in patterns:
        dir_only = pat.endswith("/")
        clean = pat.strip("/")
        if not clean:
            continue
        if "/" in clean:
            if fnmatch.fnmatchcase(norm, clean) or norm.startswith(clean + "/"):
                if not dir_only or is_dir or norm.startswith(clean + "/"):
                    return True
        else:
            for idx, part in enumerate(parts):
                if fnmatch.fnmatchcase(part, clean):
                    if not dir_only or is_dir or idx < len(parts) - 1:
                        return True
    return False


def _append_unique(values: list[str], value: str) -> None:
    if value not in values:
        values.append(value)


def _build_tree_from_git_paths(
    root: Path,
    paths: tuple[str, ...],
    *,
    max_depth: int,
    include_hidden: bool,
    excluded_paths: set[str],
    stats: SnapshotStats,
    gitignore_patterns: list[str] | None = None,
) -> list[TreeNode]:
    builders: dict[str, _TreeBuilderNode] = {}
    patterns = gitignore_patterns or []

    for rel_path in paths:
        if not rel_path:
            continue
        if not include_hidden and _is_hidden_path(rel_path):
            stats.ignored_by_exclude += 1
            continue
        if _is_excluded(rel_path, excluded_paths):
            stats.ignored_by_exclude += 1
            continue
        if patterns and _matches_gitignore(rel_path, False, patterns):
            stats.ignored_by_git += 1
            continue

        candidate = root / rel_path
        try:
            is_symlink = candidate.is_symlink()
            exists = candidate.exists()
            is_directory = candidate.is_dir() if exists and not is_symlink else False
        except OSError:
            _append_unique(stats.permission_errors, rel_path)
            continue

        if not exists and not is_symlink:
            _append_unique(stats.missing_git_paths, rel_path)
            continue

        final_kind = "symlink" if is_symlink else "directory" if is_directory else "file"
        if is_symlink:
            _append_unique(stats.symlinks_not_followed, rel_path)

        parts = Path(rel_path).parts
        if max_depth == 0:
            stats.max_depth_reached = True
            _append_unique(stats.truncated_paths, ".")
            continue

        visible_parts = parts if max_depth < 0 else parts[:max_depth]
        if len(visible_parts) < len(parts):
            stats.max_depth_reached = True
            _append_unique(stats.truncated_paths, Path(*visible_parts).as_posix())

        current_children = builders
        current_parts: list[str] = []
        for index, name in enumerate(visible_parts):
            current_parts.append(name)
            current_rel_path = Path(*current_parts).as_posix()
            is_original_leaf = index == len(parts) - 1
            kind = final_kind if is_original_leaf else "directory"
            is_dir = kind == "directory"

            node = current_children.get(name)
            if node is None:
                node = _TreeBuilderNode(
                    name=name,
                    rel_path=current_rel_path,
                    is_dir=is_dir,
                    kind=kind,
                )
                current_children[name] = node
            current_children = node.children

    def freeze(children: dict[str, _TreeBuilderNode]) -> list[TreeNode]:
        frozen: list[TreeNode] = []
        for builder in sorted(children.values(), key=lambda item: _path_sort_key(item.name)):
            frozen.append(
                TreeNode(
                    name=builder.name,
                    rel_path=builder.rel_path,
                    is_dir=builder.is_dir,
                    kind=builder.kind,
                    children=freeze(builder.children),
                )
            )
        return frozen

    nodes = freeze(builders)
    _update_included_counts(nodes, stats)
    return nodes


def _build_tree_from_filesystem(
    root: Path,
    rel_path: str,
    *,
    depth: int,
    max_depth: int,
    include_hidden: bool,
    excluded_paths: set[str],
    stats: SnapshotStats,
    gitignore_patterns: list[str] | None = None,
) -> list[TreeNode]:
    if max_depth >= 0 and depth > max_depth:
        stats.max_depth_reached = True
        _append_unique(stats.truncated_paths, rel_path or ".")
        return []

    patterns = gitignore_patterns or []
    current = root / rel_path if rel_path else root
    try:
        entries = sorted(
            current.iterdir(),
            key=lambda item: _path_sort_key(item.name),
        )
    except OSError:
        _append_unique(stats.permission_errors, rel_path or ".")
        return []

    children: list[TreeNode] = []
    for item in entries:
        child_rel = _normalize_rel_path(f"{rel_path}/{item.name}" if rel_path else item.name)

        if not include_hidden and item.name.startswith("."):
            stats.ignored_by_exclude += 1
            continue
        if _is_excluded(child_rel, excluded_paths):
            stats.ignored_by_exclude += 1
            continue

        try:
            is_symlink = item.is_symlink()
            is_directory = item.is_dir() if not is_symlink else False
        except OSError:
            _append_unique(stats.permission_errors, child_rel)
            continue

        if patterns and _matches_gitignore(child_rel, is_directory, patterns):
            stats.ignored_by_git += 1
            continue

        if is_symlink:
            _append_unique(stats.symlinks_not_followed, child_rel)
            children.append(
                TreeNode(
                    name=item.name,
                    rel_path=child_rel,
                    is_dir=False,
                    kind="symlink",
                )
            )
            continue

        node = TreeNode(
            name=item.name,
            rel_path=child_rel,
            is_dir=is_directory,
            kind="directory" if is_directory else "file",
        )
        if is_directory:
            if max_depth < 0 or depth < max_depth:
                node.children = _build_tree_from_filesystem(
                    root,
                    child_rel,
                    depth=depth + 1,
                    max_depth=max_depth,
                    include_hidden=include_hidden,
                    excluded_paths=excluded_paths,
                    stats=stats,
                    gitignore_patterns=patterns,
                )
            else:
                stats.max_depth_reached = True
                _append_unique(stats.truncated_paths, child_rel)
        children.append(node)

    return children


def _update_included_counts(nodes: list[TreeNode], stats: SnapshotStats) -> None:
    stats.included_dirs = 0
    stats.included_files = 0
    stats.included_symlinks = 0

    def walk(children: list[TreeNode]) -> None:
        for child in children:
            if child.kind == "directory":
                stats.included_dirs += 1
            elif child.kind == "symlink":
                stats.included_symlinks += 1
            else:
                stats.included_files += 1
            walk(child.children)

    walk(nodes)


def render_tree_lines(root_label: str, nodes: list[TreeNode]) -> list[str]:
    lines = [f"{root_label}/"]

    def walk(children: list[TreeNode], prefix: str) -> None:
        for index, child in enumerate(children):
            is_last = index == len(children) - 1
            connector = "└── " if is_last else "├── "
            suffix = "/" if child.is_dir else " [symlink]" if child.kind == "symlink" else ""
            lines.append(f"{prefix}{connector}{child.name}{suffix}")
            if child.children:
                extension = "    " if is_last else "│   "
                walk(child.children, prefix + extension)

    walk(nodes, "")
    return lines


def _top_level_narrative(nodes: list[TreeNode]) -> list[str]:
    generic_hints = {
        "src": "Core source code or package logic.",
        "app": "Application/UI layer consuming the core package.",
        "tests": "Automated test suites (unit/integration/e2e).",
        "docs": "Project documentation and reference notes.",
        "scripts": "Operational and maintenance utilities.",
        "notebooks": "Exploration/prototyping notebooks.",
        "data": "Local data artifacts (usually gitignored).",
        ".github": "Repository automation and assistant instructions.",
    }

    lines: list[str] = []
    for node in nodes:
        if not node.is_dir:
            continue
        hint = generic_hints.get(
            node.name, "Project-specific area. Add custom narrative if needed."
        )
        lines.append(f"- `{node.name}/`: {hint}")

    if not lines:
        lines.append("- Top-level directories were not detected in this snapshot.")
    return lines


def _structured_warnings(stats: SnapshotStats) -> list[StructuredMessage]:
    warnings: list[StructuredMessage] = []
    if stats.git_fallback_reason is not None:
        warnings.append(
            StructuredMessage(
                code="git_scan_fallback",
                message=stats.git_fallback_reason,
                path=".",
            )
        )
    if stats.max_depth_reached:
        warnings.append(
            StructuredMessage(
                code="depth_limit_reached",
                message=f"Tree expansion was truncated at {len(stats.truncated_paths)} path(s)",
            )
        )
    warnings.extend(
        StructuredMessage(
            code="permission_denied",
            message="Path could not be inspected",
            path=path,
        )
        for path in sorted(stats.permission_errors, key=_path_sort_key)
    )
    warnings.extend(
        StructuredMessage(
            code="symlink_not_followed",
            message="Symlink was listed but not traversed",
            path=path,
        )
        for path in sorted(stats.symlinks_not_followed, key=_path_sort_key)
    )
    warnings.extend(
        StructuredMessage(
            code="git_path_missing",
            message="Path listed by Git is absent from the working tree",
            path=path,
        )
        for path in sorted(stats.missing_git_paths, key=_path_sort_key)
    )
    return warnings


def _serialize_node(node: TreeNode) -> dict[str, object]:
    return {
        "children": [_serialize_node(child) for child in node.children],
        "name": node.name,
        "path": node.rel_path,
        "type": node.kind,
    }


def _snapshot_status(stats: SnapshotStats) -> str:
    if _structured_warnings(stats):
        return "partial"
    return "ok"


def build_json_payload(
    *,
    root_display: str,
    root_label: str,
    nodes: list[TreeNode],
    stats: SnapshotStats,
    excluded_paths: set[str],
    git_filter_enabled: bool,
    max_depth: int,
    include_hidden: bool,
    generated_at_utc: str | None,
) -> dict[str, object]:
    """Build the versioned JSON artifact from collected snapshot data."""

    ignored_by_git: int | None = stats.ignored_by_git
    if stats.scan_method == "git":
        ignored_by_git = None

    return {
        "errors": [],
        "generated_at_utc": generated_at_utc,
        "items": [_serialize_node(node) for node in nodes],
        "root_label": root_label,
        "schema_version": SCHEMA_VERSION,
        "status": _snapshot_status(stats),
        "summary": {
            "excluded_paths": sorted(excluded_paths, key=_path_sort_key),
            "git_filter_enabled": git_filter_enabled,
            "ignored_by_explicit_filters": stats.ignored_by_exclude,
            "ignored_by_git": ignored_by_git,
            "include_hidden": include_hidden,
            "included_directories": stats.included_dirs,
            "included_files": stats.included_files,
            "included_symlinks": stats.included_symlinks,
            "max_depth": max_depth,
            "root": root_display,
            "scan_method": stats.scan_method,
            "truncated_paths": sorted(stats.truncated_paths, key=_path_sort_key),
        },
        "tool": TOOL_NAME,
        "warnings": [warning.to_payload() for warning in _structured_warnings(stats)],
    }


def generate_markdown(
    *,
    title: str,
    root: Path,
    root_label: str,
    nodes: list[TreeNode],
    stats: SnapshotStats,
    excluded_paths: set[str],
    git_filter_enabled: bool,
    max_depth: int,
    include_hidden: bool = True,
    generated_at_utc: str | None = None,
    include_timestamp: bool = True,
    absolute_root: bool = False,
) -> str:
    """Render Markdown from the same facts used by the JSON artifact."""

    if include_timestamp and generated_at_utc is None:
        generated_at_utc = _utc_now()

    tree_lines = "\n".join(render_tree_lines(root_label=root_label, nodes=nodes))
    narrative_lines = "\n".join(_top_level_narrative(nodes))
    max_depth_label = "unlimited" if max_depth < 0 else str(max_depth)
    excluded_label = ", ".join(sorted(excluded_paths, key=_path_sort_key)) or "(none)"
    root_display = root.resolve().as_posix() if absolute_root else "."
    timestamp_label = generated_at_utc if generated_at_utc is not None else "(disabled)"
    ignored_by_git_label = (
        "not measured (Git path source)"
        if stats.scan_method == "git"
        else str(stats.ignored_by_git)
    )

    lines = [
        f"# {title}",
        "",
        "> Auto-generated snapshot. This draft is intentionally minimal: enrich architectural notes manually.",
        "> Script scope is cross-project and reusable, not tied only to this repository.",
        "",
        "## Tree",
        "",
        "```text",
        tree_lines,
        "```",
        "",
        "## Essential Architecture Narrative (Draft)",
        "",
        narrative_lines,
        "",
        "## Generation Metadata",
        "",
        f"- Generated at (UTC): `{timestamp_label}`",
        f"- Root: `{root_display}`",
        f"- Max depth: `{max_depth_label}`",
        f"- Scan method: `{stats.scan_method}`",
        f"- Respect gitignore: `{git_filter_enabled}`",
        f"- Include hidden paths: `{include_hidden}`",
        f"- Explicit excludes: `{excluded_label}`",
        f"- Included directories: `{stats.included_dirs}`",
        f"- Included files: `{stats.included_files}`",
        f"- Included symlinks: `{stats.included_symlinks}`",
        f"- Ignored by git: `{ignored_by_git_label}`",
        f"- Ignored by explicit filters: `{stats.ignored_by_exclude}`",
        f"- Depth limit reached: `{stats.max_depth_reached}`",
    ]

    warnings = _structured_warnings(stats)
    if warnings:
        lines.extend(["", "## Warnings", ""])
        for warning in warnings:
            path_label = f" (`{warning.path}`)" if warning.path is not None else ""
            lines.append(f"- **{warning.code}**{path_label}: {warning.message}")

    lines.append("")
    return "\n".join(lines)


def build_snapshot(
    *,
    root: Path,
    max_depth: int,
    include_hidden: bool,
    excluded_paths: set[str],
    use_gitignore: bool,
) -> tuple[list[TreeNode], SnapshotStats, bool]:
    """Collect a tree with Git as the preferred source and filesystem fallback."""

    stats = SnapshotStats()
    gitignore_patterns = _load_gitignore_patterns(root) if use_gitignore else []
    if use_gitignore:
        git_result = GitPathScanner(root).scan()
        if git_result.enabled:
            stats.scan_method = "git"
            nodes = _build_tree_from_git_paths(
                root,
                git_result.paths or (),
                max_depth=max_depth,
                include_hidden=include_hidden,
                excluded_paths=excluded_paths,
                stats=stats,
                gitignore_patterns=gitignore_patterns,
            )
            return nodes, stats, True
        stats.git_fallback_reason = git_result.fallback_reason

    stats.scan_method = "filesystem"
    nodes = _build_tree_from_filesystem(
        root,
        "",
        depth=1,
        max_depth=max_depth,
        include_hidden=include_hidden,
        excluded_paths=excluded_paths,
        stats=stats,
        gitignore_patterns=gitignore_patterns,
    )
    _update_included_counts(nodes, stats)
    return nodes, stats, bool(gitignore_patterns)


def _utc_now() -> str:
    return dt.datetime.now(dt.timezone.utc).replace(microsecond=0).isoformat()


def _render_json(payload: dict[str, object]) -> str:
    return json.dumps(payload, ensure_ascii=False, indent=2, sort_keys=True) + "\n"


def _both_output_paths(output: Path) -> tuple[Path, Path]:
    if output.suffix.lower() in {".md", ".markdown", ".json"}:
        base = output.with_suffix("")
    else:
        base = output
    return Path(f"{base}.md"), Path(f"{base}.json")


def _write_artifact(path: Path, content: str) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(content, encoding="utf-8")


def main() -> int:
    args = parse_args()

    root = args.root.resolve()
    if not root.exists() or not root.is_dir():
        print(f"Invalid root directory: {root}")
        return 2
    if args.max_depth < -1:
        print("Invalid --max-depth. Use -1 for unlimited depth or a non-negative integer.")
        return 2
    if args.output_format == "both" and args.output is None:
        print("--output is required when --format both is selected")
        return 2

    excluded_paths = {_normalize_rel_path(item) for item in args.exclude if item.strip()}
    excluded_paths.update(DEFAULT_EXCLUDED_PATHS)

    nodes, stats, git_enabled = build_snapshot(
        root=root,
        max_depth=args.max_depth,
        include_hidden=args.include_hidden,
        excluded_paths=excluded_paths,
        use_gitignore=args.respect_gitignore,
    )

    root_label = (args.project_label or "").strip() or root.name
    generated_at_utc = None if args.no_timestamp else _utc_now()
    root_display = root.as_posix() if args.absolute_root else "."
    payload = build_json_payload(
        root_display=root_display,
        root_label=root_label,
        nodes=nodes,
        stats=stats,
        excluded_paths=excluded_paths,
        git_filter_enabled=git_enabled,
        max_depth=args.max_depth,
        include_hidden=args.include_hidden,
        generated_at_utc=generated_at_utc,
    )
    markdown = generate_markdown(
        title=args.title,
        root=root,
        root_label=root_label,
        nodes=nodes,
        stats=stats,
        excluded_paths=excluded_paths,
        git_filter_enabled=git_enabled,
        max_depth=args.max_depth,
        include_hidden=args.include_hidden,
        generated_at_utc=generated_at_utc,
        include_timestamp=not args.no_timestamp,
        absolute_root=args.absolute_root,
    )
    json_text = _render_json(payload)

    if args.output_format == "both":
        markdown_path, json_path = _both_output_paths(args.output.resolve())
        _write_artifact(markdown_path, markdown)
        _write_artifact(json_path, json_text)
        print(f"Markdown snapshot written to: {markdown_path}")
        print(f"JSON snapshot written to: {json_path}")
    elif args.output is not None:
        output_path = args.output.resolve()
        content = markdown if args.output_format == "markdown" else json_text
        _write_artifact(output_path, content)
        print(f"Snapshot written to: {output_path}")
    elif args.output_format == "markdown":
        print(markdown, end="")
    else:
        print(json_text, end="")

    return 0


if __name__ == "__main__":
    raise SystemExit(main())
