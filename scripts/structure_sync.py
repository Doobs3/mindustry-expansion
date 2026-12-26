#!/usr/bin/env python3
"""
structure_sync.py — Sincronizzatore deterministico e conservativo per la struttura del repository.

Parte di ai-dev-framework (script opzionale): non modificarlo nel progetto, si aggiorna con il kit.
Nota: nei documenti l'albero delle cartelle vale solo se è generato. Scritto a mano invecchia subito,
quindi il framework lo ammette unicamente tra i marker gestiti da questo script.

Scansiona l'albero del repository rispettando rigorosamente le esclusioni di .gitignore
e aggiorna in modo sicuro docs/PROJECT_STRUCTURE.md o file target (es. README.md).

🛡️ Garanzia di Protezione dei Contenuti Manuali (Merge Conservativo):
- L'albero viene racchiuso tra marker deterministici:
    <!-- STRUCTURE_TREE_START -->
    ```text
    ...
    ```
    <!-- STRUCTURE_TREE_END -->
- Se il file target esiste già, lo script aggiorna SOLTANTO il blocco racchiuso tra i marker.
- Tutte le spiegazioni architetturali, la descrizione dei moduli, i contratti di dominio
  e le note scritte manualmente dall'utente vengono PRESERVATE AL 100% senza alcun rischio di sovrascrittura.
- Le note aggiunte dentro l'albero (`  # testo` in fondo a una riga) vengono riapplicate ai
  percorsi che esistono ancora; quelle rimaste senza percorso sono elencate nel resoconto.
- Se il file non ha ancora i marker ma possiede una sezione '## Tree', il blocco di codice
  viene aggiornato sul posto inserendo i marker per le future esecuzioni.

Supporta la modalità di verifica non distruttiva (--check) per pipeline CI e pre-commit hook.

Uso:
    python scripts/structure_sync.py [--target docs/PROJECT_STRUCTURE.md] [--max-depth 4] [--check]
"""

from __future__ import annotations

import argparse
import difflib
import os
import re
import sys
from pathlib import Path
from typing import List, Optional, Set, Tuple

# Disabilita generazione bytecode .pyc
sys.dont_write_bytecode = True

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

# Garantisce che scripts/ e la radice siano in sys.path
SCRIPT_DIR = Path(__file__).resolve().parent
REPO_ROOT = SCRIPT_DIR.parent
for p in [str(SCRIPT_DIR), str(REPO_ROOT)]:
    if p not in sys.path:
        sys.path.insert(0, p)

# Importa motore di snapshot
try:
    from project_structure_snapshot import (
        DEFAULT_EXCLUDED_PATHS,
        TreeNode,
        _normalize_rel_path,
        build_snapshot,
        render_tree_lines,
    )
except ImportError:
    from scripts.project_structure_snapshot import (
        DEFAULT_EXCLUDED_PATHS,
        TreeNode,
        _normalize_rel_path,
        build_snapshot,
        render_tree_lines,
    )

PRIMARY_MARKER_START = "<!-- STRUCTURE_TREE_START -->"
PRIMARY_MARKER_END = "<!-- STRUCTURE_TREE_END -->"
LEGACY_MARKER_START = "<!-- STRUCTURE_START -->"
LEGACY_MARKER_END = "<!-- STRUCTURE_END -->"
DEFAULT_SYNC_EXCLUDES = {"__pycache__", ".pytest_cache", ".ruff_cache", ".mypy_cache"}
CODE_ROOT_DIRS = {"src", "app", "lib"}

# Note manuali nell'albero: almeno due spazi, poi '#'. Si conservano tra una rigenerazione e l'altra.
ANNOTATION_RE = re.compile(r"^(?P<tree>.*?)[ \t]{2,}#[ \t]?(?P<note>.*)$")
CONNECTORS = ("├── ", "└── ")
TREE_SECTION_RE = re.compile(
    r"(##\s+(?:Albero(?:\s+delle\s+Cartelle)?|Tree)[^\n]*\n+)(```[a-zA-Z0-9_-]*\n.*?\n```)",
    re.DOTALL | re.IGNORECASE,
)
WHERE_SECTION_RE = re.compile(
    r"(##\s+Dove\s+va\s+un\s+file[^\n]*\n)(.*?)(?=\n##\s+|\Z)",
    re.DOTALL | re.IGNORECASE,
)


def _paths_of_tree_lines(lines: List[str]) -> List[Tuple[str, str]]:
    """Associa a ogni riga dell'albero il percorso relativo che rappresenta ('' per la radice)."""
    result: List[Tuple[str, str]] = []
    stack: List[str] = []
    for line in lines:
        position = min((line.find(c) for c in CONNECTORS if line.find(c) >= 0), default=-1)
        if position < 0:
            result.append((line, ""))
            continue
        depth = position // 4
        name = line[position + len(CONNECTORS[0]):]
        name = ANNOTATION_RE.sub(r"\g<tree>", name).rstrip()
        name = name.removesuffix(" [symlink]").removesuffix("/")
        stack[depth:] = [name]
        result.append((line, "/".join(stack)))
    return result


def extract_tree_notes(existing_text: str) -> dict:
    """Legge le note manuali dell'albero già presente nel file: percorso -> testo della nota."""
    block = ""
    if PRIMARY_MARKER_START in existing_text and PRIMARY_MARKER_END in existing_text:
        start = existing_text.index(PRIMARY_MARKER_START) + len(PRIMARY_MARKER_START)
        block = existing_text[start:existing_text.index(PRIMARY_MARKER_END, start)]
    elif LEGACY_MARKER_START in existing_text and LEGACY_MARKER_END in existing_text:
        start = existing_text.index(LEGACY_MARKER_START) + len(LEGACY_MARKER_START)
        block = existing_text[start:existing_text.index(LEGACY_MARKER_END, start)]
    else:
        match = TREE_SECTION_RE.search(existing_text)
        block = match.group(2) if match else ""
    notes = {}
    for line, path in _paths_of_tree_lines(block.replace("\r\n", "\n").splitlines()):
        found = ANNOTATION_RE.match(line)
        if path and found and found.group("note").strip():
            notes[path] = found.group("note").strip()
    return notes


def apply_tree_notes(lines: List[str], notes: dict) -> Tuple[List[str], List[str]]:
    """Riapplica le note ai percorsi che esistono ancora. Ritorna (righe, note orfane)."""
    if not notes:
        return lines, []
    column = max(len(line) for line in lines) + 2
    annotated: List[str] = []
    used = set()
    for line, path in _paths_of_tree_lines(lines):
        note = notes.get(path)
        if note:
            used.add(path)
            annotated.append(f"{line.ljust(column)}# {note}")
        else:
            annotated.append(line)
    return annotated, sorted(p for p in notes if p not in used)


def _is_module_dir(node: TreeNode) -> bool:
    return (
        node.is_dir
        and not node.name.startswith((".", "_"))
        and not node.name.endswith(".egg-info")
    )


def discover_code_submodules(nodes: List[TreeNode]) -> List[str]:
    """Individua i sottomoduli applicativi dentro src/, app/ o lib/."""
    submodules: List[str] = []
    for top in nodes:
        if not top.is_dir or top.name not in CODE_ROOT_DIRS:
            continue
        direct_dirs = [c for c in top.children if _is_module_dir(c)]
        if len(direct_dirs) == 1:
            pkg = direct_dirs[0]
            nested_dirs = [c for c in pkg.children if _is_module_dir(c)]
            if nested_dirs:
                submodules.extend(c.rel_path for c in nested_dirs)
                continue
        submodules.extend(c.rel_path for c in direct_dirs)
    return submodules


def _prune_tree_nodes(
    nodes: List[TreeNode],
    notes: dict,
    *,
    include_files: bool = False,
) -> List[TreeNode]:
    """Filtra il rumore dall'albero: nasconde __init__.py e i singoli file interni ai sottomoduli (depth >= 3)."""
    if include_files:
        return nodes

    def walk(children: List[TreeNode], depth: int) -> List[TreeNode]:
        kept: List[TreeNode] = []
        for child in children:
            if child.is_dir:
                kept.append(
                    TreeNode(
                        name=child.name,
                        rel_path=child.rel_path,
                        is_dir=True,
                        kind=child.kind,
                        children=walk(child.children, depth + 1),
                    )
                )
            else:
                if child.rel_path in notes:
                    kept.append(child)
                elif child.name == "__init__.py":
                    continue
                elif depth < 3:
                    kept.append(child)
        return kept

    return walk(nodes, 1)


def generate_tree_block(
    root: Path,
    max_depth: int = 3,
    excludes: Optional[List[str]] = None,
    label: str = ".",
    notes: Optional[dict] = None,
    include_files: bool = False,
) -> Tuple[str, List[str], List[str], List[str]]:
    """
    Genera il blocco di testo contenente l'albero visivo delle cartelle, riapplicando le note
    manuali, e restituisce (tree_block, top_dirs, orphan_notes, submodules).
    """
    excluded_paths: Set[str] = {_normalize_rel_path(item) for item in (excludes or []) if item.strip()}
    excluded_paths.update(DEFAULT_EXCLUDED_PATHS)
    excluded_paths.update(DEFAULT_SYNC_EXCLUDES)

    nodes, stats, git_enabled = build_snapshot(
        root=root,
        max_depth=max_depth,
        include_hidden=True,
        excluded_paths=excluded_paths,
        use_gitignore=True,
    )

    submodules = discover_code_submodules(nodes)
    pruned_nodes = _prune_tree_nodes(nodes, notes or {}, include_files=include_files)

    # Etichetta fissa: con il nome della cartella il controllo darebbe esiti diversi su ogni PC
    tree_lines = render_tree_lines(root_label=label, nodes=pruned_nodes)
    tree_lines, orphan_notes = apply_tree_notes(tree_lines, notes or {})
    raw_tree = "\n".join(tree_lines)
    tree_block = f"```text\n{raw_tree}\n```"

    top_dirs = [node.name for node in nodes if node.is_dir and not node.name.startswith(".")]
    if not top_dirs:
        top_dirs = [node.name for node in nodes if node.is_dir]
    return tree_block, top_dirs, orphan_notes, submodules


def _default_dir_description(dir_path: str) -> str:
    if dir_path.strip("/") == "scripts":
        return "script del framework: non si modificano qui"
    return "<<cosa ci va>>"


def build_initial_document(
    title: str,
    tree_block: str,
    top_dirs: List[str],
    submodules: Optional[List[str]] = None,
) -> str:
    """Genera il documento iniziale con la stessa struttura del modello del kit."""
    entries: List[str] = []
    for d in top_dirs:
        entries.append(d)
        for sub in (submodules or []):
            if sub.startswith(f"{d}/") and sub not in entries:
                entries.append(sub)
    for sub in (submodules or []):
        if sub not in entries:
            entries.append(sub)

    rows = "\n".join(f"| `{e}/` | {_default_dir_description(e)} |" for e in entries)
    if not rows:
        rows = "| `<<cartella>>/` | <<cosa ci va>> |"

    return f"""# {title}

Per chi deve decidere dove mettere un file nuovo, o cercarne uno senza esplorare il repository.

## Dove va un file
| Cartella | Cosa ci va |
|---|---|
{rows}

## Albero
Generato da `python scripts/structure_sync.py`. Con `--check` segnala se è disallineato, senza scrivere.

Puoi annotare una riga aggiungendo `  # nota` in fondo: la nota resta al suo posto a ogni rigenerazione, finché il percorso esiste. Annota le cartelle, non i singoli file. Fuori dai marker non mettere un secondo albero.

{PRIMARY_MARKER_START}
{tree_block}
{PRIMARY_MARKER_END}
"""


def _sync_where_file_table(
    text: str,
    submodules: List[str],
    notes: Optional[dict] = None,
) -> Tuple[str, List[str]]:
    """Accoda alla tabella 'Dove va un file' eventuali sottomoduli applicativi non ancora documentati."""
    if not submodules:
        return text, []
    match = WHERE_SECTION_RE.search(text)
    if not match:
        return text, []

    section_body = match.group(2)
    notes_dict = notes or {}
    missing: List[str] = []
    for sub in submodules:
        norm_sub = sub.strip("/")
        if norm_sub in notes_dict:
            continue
        # Controlla se il sottomodulo è già citato nella sezione (es. `src/models/` o `models/`)
        pattern = re.compile(rf"(?:`|\b){re.escape(norm_sub)}/?(?:`|\b)", re.IGNORECASE)
        if not pattern.search(section_body):
            missing.append(norm_sub)

    if not missing:
        return text, []

    lines = section_body.splitlines()
    last_table_idx = -1
    for idx, line in enumerate(lines):
        if line.strip().startswith("|") and line.strip().endswith("|"):
            last_table_idx = idx

    if last_table_idx < 0:
        return text, []

    new_rows = [f"| `{m}/` | <<cosa ci va>> |" for m in missing]
    updated_lines = lines[: last_table_idx + 1] + new_rows + lines[last_table_idx + 1 :]
    updated_section = match.group(1) + "\n".join(updated_lines)
    if section_body.endswith("\n") and not updated_section.endswith("\n"):
        updated_section += "\n"
    return text[: match.start()] + updated_section + text[match.end() :], missing


def apply_conservative_merge(
    existing_text: str,
    tree_block: str,
    title: str,
    top_dirs: List[str],
    submodules: Optional[List[str]] = None,
    notes: Optional[dict] = None,
) -> Tuple[str, str]:
    """
    Applica il merge conservativo.
    Ritorna: (testo_aggiornato, descrizione_azione)
    """
    subs = submodules or []
    # 1. Se il file non esiste o è vuoto: genera il documento iniziale completo
    if not existing_text.strip():
        return build_initial_document(title, tree_block, top_dirs, subs), "creazione nuovo documento con marker protetti"

    updated_base, added_subs = _sync_where_file_table(existing_text, subs, notes)
    sub_note = f"; aggiunti in 'Dove va un file': {', '.join(added_subs)}" if added_subs else ""

    # 2. Caso A: Marker primari presenti
    if PRIMARY_MARKER_START in updated_base and PRIMARY_MARKER_END in updated_base:
        pattern = re.compile(
            rf"{re.escape(PRIMARY_MARKER_START)}.*?{re.escape(PRIMARY_MARKER_END)}",
            re.DOTALL,
        )
        replacement = f"{PRIMARY_MARKER_START}\n{tree_block}\n{PRIMARY_MARKER_END}"
        updated = pattern.sub(replacement, updated_base, count=1)
        return updated, f"aggiornamento isolato dell'albero tra marker protetti (note manuali conservate{sub_note})"

    # 3. Caso B: Marker legacy presenti
    if LEGACY_MARKER_START in updated_base and LEGACY_MARKER_END in updated_base:
        pattern = re.compile(
            rf"{re.escape(LEGACY_MARKER_START)}.*?{re.escape(LEGACY_MARKER_END)}",
            re.DOTALL,
        )
        replacement = f"{PRIMARY_MARKER_START}\n{tree_block}\n{PRIMARY_MARKER_END}"
        updated = pattern.sub(replacement, updated_base, count=1)
        return updated, f"aggiornamento isolato dell'albero tra marker legacy (note manuali conservate{sub_note})"

    # 4. Caso C: Nessun marker esplicito, ma è presente una sezione intestata per l'albero
    match = TREE_SECTION_RE.search(updated_base)
    if match:
        heading = match.group(1)
        replacement = f"{heading}\n{PRIMARY_MARKER_START}\n{tree_block}\n{PRIMARY_MARKER_END}"
        updated = updated_base[: match.start()] + replacement + updated_base[match.end() :]
        return updated, f"aggiornamento blocco albero e inserimento automatico marker protetti (note manuali conservate{sub_note})"

    # 5. Caso D: File personalizzato senza sezione albero riconoscibile
    appended = (
        updated_base.rstrip()
        + "\n\n## Albero delle Cartelle (Tree)\n\n"
        + PRIMARY_MARKER_START
        + "\n"
        + tree_block
        + "\n"
        + PRIMARY_MARKER_END
        + "\n"
    )
    return appended, f"aggiunta sezione albero in coda al file esistente (contenuto preesistente intatto{sub_note})"


def sync_or_check_file(
    target_path: Path,
    root: Path,
    max_depth: int = 3,
    excludes: Optional[List[str]] = None,
    check_mode: bool = False,
    title: str = "Struttura del progetto",
    label: str = ".",
    include_files: bool = False,
) -> bool:
    """Esegue la sincronizzazione conservativa o la verifica di allineamento."""
    existing_text = ""
    if target_path.exists():
        existing_text = target_path.read_text(encoding="utf-8", errors="replace")

    notes = extract_tree_notes(existing_text)
    tree_block, top_dirs, orphan_notes, submodules = generate_tree_block(
        root=root, max_depth=max_depth, excludes=excludes, label=label, notes=notes, include_files=include_files
    )

    new_text, action_desc = apply_conservative_merge(
        existing_text=existing_text,
        tree_block=tree_block,
        title=title,
        top_dirs=top_dirs,
        submodules=submodules,
        notes=notes,
    )

    # Normalizzazione newline per confronto deterministico
    existing_norm = existing_text.replace("\r\n", "\n").strip()
    new_norm = new_text.replace("\r\n", "\n").strip()

    is_synced = existing_norm == new_norm

    if check_mode:
        if is_synced:
            print(f"✅ La struttura in '{target_path}' è perfettamente sincronizzata e protetta.")
            return True
        else:
            print(f"❌ La struttura in '{target_path}' è DISALLINEATA:")
            diff = list(
                difflib.unified_diff(
                    existing_norm.splitlines(keepends=True),
                    new_norm.splitlines(keepends=True),
                    fromfile=f"a/{target_path.as_posix()}",
                    tofile=f"b/{target_path.as_posix()}",
                    n=3,
                )
            )
            print("".join(diff[:35]))
            if len(diff) > 35:
                print(f"... (ulteriori {len(diff) - 35} righe di diff)")
            print(f"\n💡 Esegui: python scripts/structure_sync.py --target \"{target_path}\" per sincronizzarla preservando le note manuali.")
            return False

    # Scrittura protetta
    target_path.parent.mkdir(parents=True, exist_ok=True)
    target_path.write_text(new_text.strip() + "\n", encoding="utf-8")

    # Il documento fa parte dell'albero: se è appena stato creato, una seconda passata lo include
    # e rende stabile anche --check.
    for _ in range(2):
        current_text = target_path.read_text(encoding="utf-8")
        curr_notes = extract_tree_notes(current_text)
        block, curr_top, _, curr_subs = generate_tree_block(
            root=root, max_depth=max_depth, excludes=excludes, label=label,
            notes=curr_notes, include_files=include_files,
        )
        updated, _ = apply_conservative_merge(current_text, block, title, curr_top, curr_subs, curr_notes)
        if updated.strip() == current_text.strip():
            break
        tree_block = block
        target_path.write_text(updated.strip() + "\n", encoding="utf-8")

    print(f"✅ Struttura sincronizzata in: {target_path}")
    print(f"🛡️  Modalità di merge: {action_desc}.")
    if notes:
        print(f"📝 Note conservate: {len(notes) - len(orphan_notes)} su {len(notes)}.")
    for path in orphan_notes:
        print(f"⚠️  Nota senza percorso corrispondente, rimossa: '{path}' -> {notes[path]}")
    return True


def main() -> int:
    parser = argparse.ArgumentParser(
        description="Sincronizzatore deterministico e conservativo della struttura del repository.",
    )
    parser.add_argument(
        "--root",
        type=Path,
        default=Path("."),
        help="Directory radice del repository (default: .)",
    )
    parser.add_argument(
        "--target",
        type=Path,
        default=Path("docs/PROJECT_STRUCTURE.md"),
        help="File target in cui sincronizzare l'albero (default: docs/PROJECT_STRUCTURE.md)",
    )
    parser.add_argument(
        "--max-depth",
        type=int,
        default=3,
        help="Profondità massima dell'albero (default: 3)",
    )
    parser.add_argument(
        "--include-files",
        action="store_true",
        help="Mostra anche tutti i singoli file interni ai sottomoduli e __init__.py",
    )
    parser.add_argument(
        "--exclude",
        action="append",
        default=[],
        help="Percorso relativo da escludere (ripetibile)",
    )
    parser.add_argument(
        "--title",
        default="Struttura del progetto",
        help="Titolo del documento se generato ex-novo",
    )
    parser.add_argument(
        "--label",
        default=".",
        help="Etichetta della radice dell'albero (default: '.'; evita il nome della cartella, che cambia tra PC)",
    )
    parser.add_argument(
        "--check",
        action="store_true",
        help="Verifica se la struttura è allineata senza modificare il file (exit code 1 se disallineata)",
    )

    args = parser.parse_args()
    root = args.root.resolve()
    target = args.target if args.target.is_absolute() else (root / args.target)

    ok = sync_or_check_file(
        target_path=target,
        root=root,
        max_depth=args.max_depth,
        excludes=args.exclude,
        check_mode=args.check,
        title=args.title,
        label=args.label,
        include_files=args.include_files,
    )
    return 0 if ok else 1


if __name__ == "__main__":
    sys.exit(main())
