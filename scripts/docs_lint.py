#!/usr/bin/env python3
"""
docs_lint.py — Linter deterministico per la documentazione Markdown.

Verifica:
1. Portabilità dei link Markdown:
   - Rileva e blocca schemi 'file:///' e percorsi assoluti (Windows C:/..., Unix /Users/..., /home/...).
   - Risolve i link relativi verificando l'effettiva esistenza del file target.
2. Integrità dei diagrammi Mermaid:
   - Verifica strutturale nativa (zero dipendenze): diagramma riconosciuto, bilanciamento bracket/quotes.
   - Render opzionale con 'mmdc' (mermaid-cli) se disponibile nell'ambiente,
     distinguendo errori di sintassi da problemi di ambiente/Puppeteer.
3. Unicità dell'albero delle cartelle: in un documento che usa i marker di structure_sync.py
   un secondo albero scritto a mano è un errore, perché i due divergono in silenzio.

Parte di ai-dev-framework: non modificarlo nel progetto, si aggiorna con il kit.

Uso:
    python scripts/docs_lint.py [ROOT_DIR] [--exclude NOME] [--no-links] [--no-mermaid] [--no-mmdc] [--verbose]
"""

import argparse
import json
import os
import re
import shutil
import subprocess
import sys
import tempfile
from collections import defaultdict, deque
from pathlib import Path
from typing import Dict, List, Optional, Set, Tuple
from urllib.parse import unquote

for _stream in (sys.stdout, sys.stderr):
    if hasattr(_stream, "reconfigure"):
        try:
            _stream.reconfigure(encoding="utf-8", errors="replace")
        except Exception:
            pass

IGNORED_DIRS = {
    ".git", "_bundle", "ai-dev-kit", "exports", "node_modules", ".venv", "venv",
    "__pycache__", ".gemini", ".idea", ".vscode", "dist", "build",
}
MERMAID_DIAGRAM_TYPES = (
    "flowchart", "graph", "sequencediagram", "erdiagram", "classdiagram",
    "statediagram", "statediagram-v2", "gitgraph", "pie", "gantt", "mindmap",
    "journey", "timeline", "quadrantchart", "requirementdiagram", "c4context",
    "c4container", "c4component", "c4dynamic", "c4deployment", "block-beta",
    "packet-beta", "architecture-beta", "zenuml",
)
ABSOLUTE_PATH_PATTERN = re.compile(r"(?:file:///|(?<![a-zA-Z])[a-zA-Z]:[/\\]|/Users/|/home/)", re.IGNORECASE)
MARKDOWN_LINK_PATTERN = re.compile(r"\[([^\]]*)\]\(([^)]+)\)")
MERMAID_BLOCK_PATTERN = re.compile(r"```mermaid\s*\n(.*?)\n```", re.DOTALL)
STRUCTURE_MARKER_START = "<!-- STRUCTURE_TREE_START -->"
STRUCTURE_MARKER_END = "<!-- STRUCTURE_TREE_END -->"
TREE_CONNECTOR_PATTERN = re.compile(r"[├└]── ")
PLACEHOLDER_PATTERN = re.compile(r"<<(?=[^>]*\w)[^<>\n]+>>")
UML_STEREOTYPE_LINE_PATTERN = re.compile(r"^(?:class\s+\S+\s*\{\s*)?<<[a-z]+>>(?:\s|$|\})")
INLINE_TICK_PATTERN = re.compile(r"(?<!`)`([^`\n]+)`(?!`)")
MERMAID_PATH_TOKEN_PATTERN = re.compile(r"(?<![<A-Za-z0-9_./:-])([A-Za-z0-9_.-]+(?:/[A-Za-z0-9_.-]+)+)(?![>A-Za-z0-9_./-])")
HARDCODED_MERMAID_STYLE_PATTERN = re.compile(r"^(?:style|classdef)\s+\S+\s+.*\b(?:fill|color|stroke)\s*:", re.IGNORECASE)
MERMAID_ID_RE = r"[A-Za-z0-9_]+(?:-[A-Za-z0-9_]+)*"
HEADING_RE = re.compile(r"^#{1,6}\s+(.+?)\s*#*\s*$")
HTML_ANCHOR_RE = re.compile(r"""<a\b[^>]*\b(?:id|name)=["']([^"']+)["']""", re.IGNORECASE)
LINE_FRAG_RE = re.compile(r"^l\d+(?:-l?\d+)?$", re.IGNORECASE)
FLOWCHART_SHAPES: Tuple[Tuple[str, str], ...] = (
    ("(((", ")))"), ("[[", "]]"), ("[(", ")]"), ("([", "])"), (("((", "))")), ("{{", "}}"),
    ("[/", "/]"), ("[/", "\\]"), ("[\\", "\\]"), ("[\\", "/]"), ("[", "]"), ("(", ")"), ("{", "}"), (">", "]"),
)
SKIP_CONTENT_PARTS = {"kit", "ai-dev-kit", "templates", "setup", "reference", "evals", ".agents", ".claude"}


class LintIssue:
    def __init__(self, file_path: Path, line_number: int, message: str, is_error: bool = True):
        self.file_path = file_path
        self.line_number = line_number
        self.message = message
        self.is_error = is_error

    def __str__(self):
        level = "ERRORE" if self.is_error else "AVVISO"
        return f"[{level}] {self.file_path}:{self.line_number} — {self.message}"


def find_markdown_files(root: Path, excluded: Optional[Set[str]] = None) -> List[Path]:
    """Elenca i Markdown da analizzare; 'excluded' contiene nomi di cartelle o di file da saltare."""
    excluded = excluded or set()
    ignored_dirs = IGNORED_DIRS | excluded
    md_files = []
    for dirpath, dirnames, filenames in os.walk(root):
        dirnames[:] = [d for d in dirnames if d not in ignored_dirs]
        for f in filenames:
            if f.endswith(".md") and f not in excluded:
                md_files.append(Path(dirpath) / f)
    return sorted(md_files)


def check_structure_tree_in_file(file_path: Path, content: str) -> List[LintIssue]:
    """In un documento con i marker di structure_sync.py, l'albero deve essere uno solo."""
    if STRUCTURE_MARKER_START not in content or STRUCTURE_MARKER_END not in content:
        return []

    inside_markers = False
    in_fence = False
    for idx, line in enumerate(content.splitlines(), start=1):
        stripped = line.strip()
        if stripped.startswith(STRUCTURE_MARKER_START):
            inside_markers = True
            continue
        if stripped.startswith(STRUCTURE_MARKER_END):
            inside_markers = False
            continue
        if stripped.startswith("```"):
            in_fence = not in_fence
            continue
        if in_fence and not inside_markers and TREE_CONNECTOR_PATTERN.search(line):
            return [LintIssue(
                file_path,
                idx,
                "Albero delle cartelle fuori dai marker STRUCTURE_TREE: tienine uno solo, "
                "generato da 'python scripts/structure_sync.py'.",
                is_error=True,
            )]
    return []


def _is_template_filename(name: str) -> bool:
    low = name.lower()
    return low == "template.md" or low.endswith("_template.md") or low.startswith("template_")


def _load_protected_prefixes(root: Path) -> Set[str]:
    mf = root / ".ai-dev-framework.json"
    if not mf.is_file():
        return set()
    try:
        raw = json.loads(mf.read_text(encoding="utf-8")).get("percorsi_protetti", [])
    except Exception:
        return set()
    return {str(p).replace("\\", "/").strip("/") for p in raw if isinstance(p, str) and p.strip()}


def _is_dead_repo_path(
    clean_path: str, root: Path, existing_top_dirs: Set[str], is_hub: bool,
    protected_prefixes: Optional[Set[str]] = None,
) -> bool:
    if not clean_path or clean_path.startswith(("http:", "https:", "/")):
        return False
    if any(part in IGNORED_DIRS for part in Path(clean_path).parts):
        return False
    if protected_prefixes and any(clean_path == p or clean_path.startswith(p + "/") for p in protected_prefixes):
        return False
    first_seg = clean_path.split("/", 1)[0]
    if first_seg not in existing_top_dirs or (root / clean_path).exists():
        return False
    return not (is_hub and (root / "kit" / "templates" / clean_path).exists())


def _strip_html_comments(line: str, in_comment: bool) -> Tuple[str, bool]:
    """Rimuove i commenti HTML (singola o più righe) preservando il testo visibile."""
    out: List[str] = []
    pos = 0
    while pos < len(line):
        if in_comment:
            end = line.find("-->", pos)
            if end == -1:
                return "".join(out), True
            pos, in_comment = end + 3, False
        else:
            start = line.find("<!--", pos)
            if start == -1:
                out.append(line[pos:])
                break
            out.append(line[pos:start])
            pos, in_comment = start + 4, True
    return "".join(out), in_comment


def _check_mermaid_line_refs(
    file_path: Path, idx: int, stripped: str, root: Path,
    existing_top_dirs: Set[str], is_hub: bool, is_changelog: bool, issues: List[LintIssue],
    is_class_diagram: bool = False, protected_prefixes: Optional[Set[str]] = None,
) -> None:
    """Controlla segnaposto <<...>> e percorsi del repository inesistenti dentro un blocco Mermaid."""
    if not stripped or stripped.startswith("%%"):
        return
    line_for_ph = re.sub(r"<<[a-z]+>>", "", stripped, count=1) if (is_class_diagram and UML_STEREOTYPE_LINE_PATTERN.match(stripped)) else stripped
    ph_match = PLACEHOLDER_PATTERN.search(line_for_ph)
    if ph_match:
        issues.append(LintIssue(file_path, idx, f"Segnaposto non compilato nel blocco Mermaid: '{ph_match.group(0)}'.", True))
    if is_changelog or not existing_top_dirs:
        return
    for m in MERMAID_PATH_TOKEN_PATTERN.finditer(stripped):
        clean_path = m.group(1).rstrip("/.")
        if _is_dead_repo_path(clean_path, root, existing_top_dirs, is_hub, protected_prefixes):
            msg = (f"Percorso citato nel diagramma Mermaid non trovato nel repository: '{clean_path}' "
                   "(aggiorna o rimuovi il nodo se il modulo è stato rinominato o rimosso).")
            issues.append(LintIssue(file_path, idx, msg, is_error=False))


def check_placeholders_and_paths_in_file(file_path: Path, content: str, root: Path) -> List[LintIssue]:
    """Segnala segnaposto <<...>> rimasti nei documenti del progetto e percorsi citati inesistenti."""
    try:
        rel_parts = set(file_path.resolve().relative_to(root.resolve()).parts)
    except ValueError:
        rel_parts = set(file_path.parts)
    if rel_parts & SKIP_CONTENT_PARTS or _is_template_filename(file_path.name):
        return []

    issues: List[LintIssue] = []
    is_changelog = file_path.name.upper() == "CHANGELOG.MD"
    is_hub = (root / "kit" / "kit.json").is_file()
    protected_prefixes = _load_protected_prefixes(root)
    existing_top_dirs = {p.name for p in root.iterdir() if p.is_dir() and not p.name.startswith(".") and p.name not in IGNORED_DIRS}
    in_code_fence, is_mermaid_fence, in_fw_block, in_html_comment = False, False, False, False
    fence_char, fence_len, mermaid_type = None, 0, ""

    for idx, line in enumerate(content.splitlines(), start=1):
        stripped = line.strip()
        if stripped.startswith("<!-- framework:inizio"):
            in_fw_block = True
            continue
        if stripped.startswith("<!-- framework:fine"):
            in_fw_block = False
            continue
        if in_fw_block:
            continue
        match_fence = re.match(r"^(`{3,}|~{3,})", stripped)
        if match_fence:
            marker = match_fence.group(1)
            if not in_code_fence:
                in_code_fence, fence_char, fence_len, mermaid_type = True, marker[0], len(marker), ""
                rest = stripped[len(marker):].strip()
                is_mermaid_fence = rest.split()[0].lower() == "mermaid" if rest else False
                continue
            elif marker[0] == fence_char and len(marker) >= fence_len:
                in_code_fence, is_mermaid_fence, mermaid_type = False, False, ""
                continue
        if in_code_fence:
            if is_mermaid_fence:
                if not mermaid_type and stripped and not stripped.startswith("%%"):
                    mermaid_type = stripped.lower().split()[0]
                _check_mermaid_line_refs(
                    file_path, idx, stripped, root, existing_top_dirs, is_hub, is_changelog, issues,
                    is_class_diagram=mermaid_type.startswith("classdiagram"), protected_prefixes=protected_prefixes,
                )
            continue

        line, in_html_comment = _strip_html_comments(line, in_html_comment)
        if not line.strip():
            continue
        line_for_ph = line if line.strip().startswith("|") else INLINE_TICK_PATTERN.sub("", line)
        ph_match = PLACEHOLDER_PATTERN.search(line_for_ph)
        if ph_match:
            issues.append(LintIssue(file_path, idx, f"Segnaposto non compilato nel documento: '{ph_match.group(0)}'.", True))
        if is_changelog or not existing_top_dirs:
            continue
        for m in INLINE_TICK_PATTERN.finditer(line):
            token = m.group(1).strip()
            if not token or "/" not in token or " " in token or any(ch in token for ch in ("*", "<", ">", "{", "}", "$", "|", ";")):
                continue
            clean_path = token.split("::")[0].split("#")[0].rstrip("/")
            if _is_dead_repo_path(clean_path, root, existing_top_dirs, is_hub, protected_prefixes):
                msg = (f"Percorso citato tra backtick non trovato nel repository: '{clean_path}' "
                       "(verifica se il documento cita moduli o file rinominati/rimossi).")
                issues.append(LintIssue(file_path, idx, msg, is_error=False))

    return issues


def _iter_non_fence_lines(content: str):
    in_fence, f_char, f_len = False, None, 0
    for idx, line in enumerate(content.splitlines(), start=1):
        mf = re.match(r"^(`{3,}|~{3,})", line.strip())
        if mf:
            marker = mf.group(1)
            if not in_fence:
                in_fence, f_char, f_len = True, marker[0], len(marker)
            elif marker[0] == f_char and len(marker) >= f_len:
                in_fence = False
            continue
        if not in_fence:
            yield idx, line


def _slugify_heading(text: str) -> Tuple[str, str]:
    cleaned = re.sub(r"\[([^\]]+)\]\([^)]+\)", r"\1", text)
    cleaned = re.sub(r"(?<!<)</?[a-zA-Z][^>]*>", "", cleaned).replace("`", "").replace("**", "").replace("~~", "")
    kept = "".join(ch for ch in cleaned.strip().lower() if ch.isalnum() or ch in (" ", "-", "_"))
    gfm = re.sub(r"\s", "-", kept).strip("-")
    return gfm, re.sub(r"-+", "-", gfm).strip("-")


def _extract_markdown_anchors(content: str) -> Set[str]:
    anchors: Set[str] = set()
    counts: Dict[str, int] = defaultdict(int)
    for _, line in _iter_non_fence_lines(content):
        for am in HTML_ANCHOR_RE.finditer(line):
            anchors.add(am.group(1).strip().lower())
        hm = HEADING_RE.match(line.strip())
        if hm:
            gfm, collapsed = _slugify_heading(hm.group(1))
            if gfm:
                n = counts[gfm]
                counts[gfm] += 1
                sfx = f"-{n}" if n else ""
                anchors.add(gfm + sfx)
                if collapsed:
                    anchors.add(collapsed + sfx)
    return anchors


def _check_anchor_ref(
    target_path: Path, raw_anchor: str, clean_url: str, file_path: Path, idx: int,
    anchor_cache: Dict[Path, Set[str]],
) -> Optional[LintIssue]:
    anchor = unquote(raw_anchor).strip().lower()
    if not anchor or "<<" in anchor or LINE_FRAG_RE.fullmatch(anchor) or target_path.suffix.lower() != ".md":
        return None
    resolved = target_path.resolve()
    if resolved not in anchor_cache:
        anchor_cache[resolved] = _extract_markdown_anchors(resolved.read_text(encoding="utf-8", errors="replace"))
    if anchor not in anchor_cache[resolved]:
        return LintIssue(file_path, idx, f"Ancora Markdown non trovata: '{clean_url}' ('#{raw_anchor}' assente in '{target_path.name}').", False)
    return None


def check_links_in_file(file_path: Path, content: str, root: Path) -> List[LintIssue]:
    issues: List[LintIssue] = []
    anchor_cache: Dict[Path, Set[str]] = {file_path.resolve(): _extract_markdown_anchors(content)}
    for idx, line in _iter_non_fence_lines(content):
        for match in re.finditer(r'(`+)?\[([^\]]*)\]\(([^)]+)\)(`+)?', line):
            pre_tick, url, post_tick = match.group(1), match.group(3), match.group(4)
            if pre_tick and post_tick and len(pre_tick) == len(post_tick):
                continue
            clean_url = url.strip().split()[0]
            if clean_url.startswith(("http://", "https://", "mailto:", "ftp://")):
                continue
            if clean_url.startswith("#"):
                issue = _check_anchor_ref(file_path, clean_url[1:], clean_url, file_path, idx, anchor_cache)
                if issue:
                    issues.append(issue)
                continue
            if ABSOLUTE_PATH_PATTERN.search(clean_url):
                issues.append(LintIssue(file_path, idx, f"Rilevato link con schema non consentito o percorso assoluto: '{clean_url}'", True))
                continue
            target_path_str, _, frag = clean_url.partition("#")
            if not target_path_str:
                continue
            target_path = (file_path.parent / target_path_str).resolve()
            if not target_path.exists():
                issues.append(LintIssue(file_path, idx, f"Link relativo rotto: '{clean_url}' punta a file inesistente '{target_path}'", True))
            elif frag:
                issue = _check_anchor_ref(target_path, frag, clean_url, file_path, idx, anchor_cache)
                if issue:
                    issues.append(issue)
    return issues


def check_docs_index_completeness(root: Path) -> List[LintIssue]:
    """Se esiste docs/INDEX.md, avvisa su eventuali docs/*.md di primo livello non collegati."""
    docs_dir = root / "docs"
    index_path = docs_dir / "INDEX.md"
    if not index_path.is_file():
        return []
    linked: Set[Path] = set()
    for _, line in _iter_non_fence_lines(index_path.read_text(encoding="utf-8", errors="replace")):
        for _, url in MARKDOWN_LINK_PATTERN.findall(line):
            target = url.strip().split()[0].split("#")[0]
            if target and not target.startswith(("http://", "https://", "mailto:", "ftp://")):
                linked.add((docs_dir / target).resolve())
    return [
        LintIssue(index_path, 1, f"Documento 'docs/{md.name}' non collegato in docs/INDEX.md: aggiungilo all'indice se fa parte della documentazione attiva.", False)
        for md in sorted(docs_dir.iterdir())
        if md.is_file() and md.suffix.lower() == ".md" and md.name != "INDEX.md" and not _is_template_filename(md.name) and md.resolve() not in linked
    ]


def _extract_shape_inner(line: str, pos: int, opener: str, closer: str) -> Tuple[Optional[str], int]:
    """Estrae il contenuto interno di una forma di nodo Mermaid partendo da 'pos'."""
    close_map = {"[": "]", "(": ")", "{": "}"}
    stack = [close_map[ch] for ch in opener if ch in close_map]
    start = pos + len(opener)
    in_q = False
    for j in range(start, len(line)):
        ch = line[j]
        if ch == '"' and (j == start or line[j - 1] != "\\"):
            in_q = not in_q
            continue
        if in_q:
            continue
        if not stack:
            if ch == "]":
                return line[start:j].strip(), j + 1
            continue
        if ch in close_map:
            stack.append(close_map[ch])
        elif ch == stack[-1]:
            stack.pop()
            if not stack:
                end_inner = j - (len(closer) - 1) if line[j - len(closer) + 1 : j + 1] == closer else j
                return line[start:end_inner].strip(), j + 1
    return None, len(line)


def _has_unquoted_brackets(inner: str) -> bool:
    in_q = False
    for idx, ch in enumerate(inner):
        if ch == '"' and (idx == 0 or inner[idx - 1] != "\\"):
            in_q = not in_q
            continue
        if not in_q and ch in "()[]{}":
            return True
    return False


def _check_unquoted_flowchart_labels(lines: List[str]) -> Optional[str]:
    """Rileva parentesi non quotate nelle etichette dei nodi in flowchart/graph."""
    skip_prefixes = ("classdef ", "class ", "style ", "linkstyle ", "click ", "direction ")
    for line in lines[1:]:
        low = line.lower()
        if low == "end" or low.startswith(skip_prefixes):
            continue
        sub_m = re.match(r"^subgraph\s+[A-Za-z0-9_-]+\s*(?=\[)", line, re.IGNORECASE)
        i = sub_m.end() if sub_m else 0
        while i < len(line):
            ch = line[i]
            if ch in ('"', "|"):
                end_d = line.find(ch, i + 1)
                i = end_d + 1 if end_d != -1 else len(line)
                continue
            if line[i : i + 2] == "@{":
                end_b = line.find("}", i + 2)
                i = end_b + 1 if end_b != -1 else len(line)
                continue
            pos = i
            if not (sub_m and i == sub_m.end()):
                id_m = re.match(r"[A-Za-z0-9_]+(?:-[A-Za-z0-9_]+)*", line[i:])
                if not id_m:
                    i += 1
                    continue
                pos = i + id_m.end()
            if pos < len(line) and line[pos] in "([{>":
                matched = None
                for op, cl in FLOWCHART_SHAPES:
                    if not line.startswith(op, pos):
                        continue
                    if (op in ("[/", "[\\") or op == ">") and cl not in line[pos + len(op) :]:
                        continue
                    matched = (op, cl)
                    break
                if matched:
                    inner, next_i = _extract_shape_inner(line, pos, matched[0], matched[1])
                    if inner is not None and _has_unquoted_brackets(inner):
                        return (
                            f"Etichetta di nodo con parentesi non racchiusa tra virgolette doppie ('{inner}'): "
                            'usa ["..."] per evitare errori di parsing Mermaid.'
                        )
                    i = next_i
                    continue
            i = max(i + 1, pos)
    return None


def validate_mermaid_syntax_native(code: str) -> Tuple[bool, str]:
    """Controllo strutturale nativo a zero dipendenze esterne."""
    lines = [line.strip() for line in code.strip().splitlines() if line.strip() and not line.strip().startswith("%%")]
    if not lines:
        return False, "Blocco Mermaid vuoto."

    # Verifica tipo di diagramma
    first_line = lines[0].lower().split()[0]
    is_valid_type = any(first_line.startswith(dtype) for dtype in MERMAID_DIAGRAM_TYPES)
    if not is_valid_type:
        return False, f"Tipo di diagramma Mermaid non riconosciuto: '{lines[0]}'."

    # Verifica bilanciamento parentesi e virgolette
    stack = []
    pairs = {')': '(', ']': '[', '}': '{'}
    in_quote = False
    
    for char in code:
        if char == '"' and (not stack or stack[-1] != '\\'):
            in_quote = not in_quote
            continue
        if in_quote:
            continue
        if char in pairs.values():
            stack.append(char)
        elif char in pairs.keys():
            if not stack or stack[-1] != pairs[char]:
                return False, f"Parentesi sbilanciate o malformate: trovato '{char}' inatteso."
            stack.pop()

    if stack:
        return False, f"Parentesi non chiuse nel blocco Mermaid (mancano chiusure per: {stack})."

    if first_line.startswith(("flowchart", "graph")):
        label_err = _check_unquoted_flowchart_labels(lines)
        if label_err:
            return False, label_err

    return True, "Sintassi strutturale valida."


def _register_flowchart_node(
    nid: str,
    cluster: Optional[str],
    all_nodes: Set[str],
    node_to_cluster: Dict[str, Optional[str]],
    cluster_nodes: Dict[str, Set[str]],
) -> None:
    all_nodes.add(nid)
    if nid not in node_to_cluster:
        node_to_cluster[nid] = cluster
        if cluster:
            cluster_nodes[cluster].add(nid)


def _extract_flowchart_edges(
    line_clean: str,
    arrow_pattern: re.Pattern,
    current_top_cluster: Optional[str],
    all_nodes: Set[str],
    node_to_cluster: Dict[str, Optional[str]],
    cluster_nodes: Dict[str, Set[str]],
    adj: Dict[str, Set[str]],
    in_degree: Dict[str, int],
) -> None:
    parts = arrow_pattern.split(line_clean)
    step_nodes: List[List[str]] = []
    for part in parts:
        found: List[str] = []
        for subpart in re.split(r'\s*&\s*', part.strip()):
            sub_match = re.match(rf'^({MERMAID_ID_RE})', subpart.strip())
            if sub_match:
                nid = sub_match.group(1)
                if nid.lower() not in ("subgraph", "end", "direction"):
                    found.append(nid)
                    _register_flowchart_node(nid, current_top_cluster, all_nodes, node_to_cluster, cluster_nodes)
        step_nodes.append(found)

    for i in range(len(step_nodes) - 1):
        for s in step_nodes[i]:
            for t in step_nodes[i + 1]:
                adj[s].add(t)
                in_degree[t] += 1


def _compute_flowchart_ranks(
    all_nodes: Set[str],
    adj: Dict[str, Set[str]],
    in_degree: Dict[str, int],
) -> Dict[str, int]:
    sources = [n for n in all_nodes if in_degree[n] == 0]
    ranks: Dict[str, int] = {s: 0 for s in sources}
    queue = deque(sources)
    visited_edges: Set[Tuple[str, str]] = set()
    step_count = 0
    max_steps = max(len(all_nodes) * 4, 100)

    while queue and step_count < max_steps:
        step_count += 1
        curr = queue.popleft()
        c_rank = ranks.get(curr, 0)
        for neighbor in adj[curr]:
            edge = (curr, neighbor)
            if edge in visited_edges:
                continue
            visited_edges.add(edge)
            if neighbor not in ranks or ranks[neighbor] < c_rank + 1:
                ranks[neighbor] = c_rank + 1
                queue.append(neighbor)
    return ranks


def _is_pure_linear_chain(
    all_nodes: Set[str], adj: Dict[str, Set[str]], in_degree: Dict[str, int],
    cluster_nodes: Dict[str, Set[str]], node_labels: Dict[str, str],
) -> bool:
    if len(all_nodes) < 3 or cluster_nodes:
        return False
    if any(lbl.startswith("{") and lbl.endswith("}") for lbl in node_labels.values()):
        return False
    if any(in_degree[n] > 1 or len(adj[n]) > 1 for n in all_nodes):
        return False
    sources = [n for n in all_nodes if in_degree[n] == 0]
    if len(sources) != 1:
        return False
    visited: Set[str] = set()
    curr: Optional[str] = sources[0]
    while curr is not None and curr not in visited:
        visited.add(curr)
        curr = next(iter(adj[curr]), None)
    return len(visited) == len(all_nodes)


def parse_mermaid_flowchart_clusters(code: str) -> Dict:
    """Analizza la struttura topologica di un flowchart/graph Mermaid."""
    lines = [l.strip() for l in code.strip().splitlines() if l.strip() and not l.strip().startswith("%%")]
    if not lines:
        return {}

    flow_match = re.match(r'^(?:graph|flowchart)\s+([A-Za-z]+)', lines[0].strip(), re.IGNORECASE)
    global_direction = flow_match.group(1).upper() if flow_match else "TD"
    subgraph_stack: List[str] = []
    node_to_cluster: Dict[str, Optional[str]] = {}
    cluster_nodes: Dict[str, Set[str]] = defaultdict(set)
    all_nodes: Set[str] = set()
    node_labels: Dict[str, str] = {}
    adj: Dict[str, Set[str]] = defaultdict(set)
    in_degree: Dict[str, int] = defaultdict(int)

    arrow_pattern = re.compile(
        r'(?:(?:-->|==>|-\.->)\|[^|]*\||--(?!>)\s*[^-\n]+\s*-->|==(?!>)\s*[^=\n]+\s*==>|-\.(?!->)\s*[^.\n]+\s*\.->|-->|---|==>|-\.->)'
    )
    node_def_pattern = re.compile(
        rf'(?<![A-Za-z0-9_-])({MERMAID_ID_RE})\s*(\[\[?.*?\]\]?|\(\(?.*?\)\)?|>.*?\]|\{{.*?\}}|\[/.*?/\]|\[\\.*?\\\])',
        re.DOTALL,
    )

    for line_clean in lines[1:]:
        sub_start = re.match(rf'^subgraph\s+({MERMAID_ID_RE})', line_clean, re.IGNORECASE)
        if sub_start:
            subgraph_stack.append(sub_start.group(1))
            continue
        if line_clean.lower() == "end":
            if subgraph_stack:
                subgraph_stack.pop()
            continue
        if line_clean.lower().startswith(("direction ", "classdef", "class ", "style", "click")):
            continue

        current_top_cluster = subgraph_stack[0] if subgraph_stack else None
        for m in node_def_pattern.finditer(line_clean):
            nid, label = m.group(1), m.group(2)
            node_labels[nid] = label
            _register_flowchart_node(nid, current_top_cluster, all_nodes, node_to_cluster, cluster_nodes)
        if arrow_pattern.search(line_clean):
            _extract_flowchart_edges(
                line_clean, arrow_pattern, current_top_cluster,
                all_nodes, node_to_cluster, cluster_nodes, adj, in_degree,
            )

    ranks = _compute_flowchart_ranks(all_nodes, adj, in_degree)
    rank_visual_units = defaultdict(set)
    standalone_nodes_per_rank = defaultdict(int)
    for n, r in ranks.items():
        cluster = node_to_cluster.get(n)
        rank_visual_units[r].add(f"cluster_{cluster}" if cluster else f"node_{n}")
        if not cluster:
            standalone_nodes_per_rank[r] += 1

    return {
        "direction": global_direction,
        "total_nodes": len(all_nodes),
        "total_clusters": len(cluster_nodes),
        "max_visual_breadth": max((len(u) for u in rank_visual_units.values()), default=len(all_nodes)),
        "max_standalone": max(standalone_nodes_per_rank.values(), default=0),
        "max_depth": max(ranks.values()) + 1 if ranks else 1,
        "avg_label_len": sum(len(l) for l in node_labels.values()) / max(1, len(node_labels)),
        "is_pure_linear_chain": _is_pure_linear_chain(all_nodes, adj, in_degree, cluster_nodes, node_labels),
    }


def _validate_mermaid_style_and_density(
    lines: List[str], total_nodes: Optional[int] = None, is_linear: bool = False,
) -> List[Tuple[bool, str]]:
    """Controlla densità dei nodi, catene puramente lineari e colori hardcoded incompatibili con Dark Mode."""
    extra: List[Tuple[bool, str]] = []
    if total_nodes is not None and total_nodes > 25:
        extra.append((True, f"Diagramma eccessivamente denso ({total_nodes} nodi, limite massimo 25): suddividilo in più diagrammi focalizzati su un solo livello di astrazione."))
    elif total_nodes is not None and total_nodes > 18:
        extra.append((False, f"Diagramma denso ({total_nodes} nodi, soglia consigliata 18): valuta di spezzarlo per mantenere chiarezza visiva e testuale."))
    if is_linear:
        extra.append((False, f"Diagramma flowchart puramente lineare ({total_nodes} nodi in catena senza diramazioni o cicli): valuta di sostituirlo con una tabella per maggiore compattezza."))
    if any(HARDCODED_MERMAID_STYLE_PATTERN.match(line) for line in lines[1:]):
        extra.append((False, "Colori hardcoded rilevati ('style'/'classDef' con fill/color/stroke): rischiano di compromettere la leggibilità in Dark Mode; lascia i colori al tema del visualizzatore."))
    return extra


def validate_mermaid_dimensions_native(code: str) -> List[Tuple[bool, str]]:
    """Verifica statica deterministica per proporzioni, estensione e leggibilità dei diagrammi Mermaid."""
    issues: List[Tuple[bool, str]] = []
    lines = [l.strip() for l in code.strip().splitlines() if l.strip() and not l.strip().startswith("%%")]
    if not lines:
        return issues

    header = lines[0].lower().strip()
    if header.startswith(("graph", "flowchart")):
        stats = parse_mermaid_flowchart_clusters(code)
        direction, breadth = stats.get("direction", "TD"), stats.get("max_visual_breadth", 0)
        standalone, depth, avg_len = stats.get("max_standalone", 0), stats.get("max_depth", 1), stats.get("avg_label_len", 15)
        if direction in ("TD", "TB", "BT"):
            est_w = breadth * (max(130, min(280, int(avg_len * 6.5))) + 25)
            ratio = est_w / max(1, depth * 110)
            if breadth >= 8 or standalone >= 7 or (est_w >= 1800 and ratio >= 4.0):
                issues.append((True, f"Dimensioni e proporzioni critiche in diagramma '{direction}': {breadth} unità/colonne orizzontali (di cui {standalone} nodi liberi, larghezza stimata ~{est_w}px, aspect ratio {ratio:.1f}:1). Rischio grave di illeggibilità ('effetto francobollo' su display standard). Soluzione richiesta: convertire l'orientamento in 'graph LR', suddividere in sottografi o spezzare in schemi dedicati."))
            elif breadth >= 5 or standalone >= 5:
                issues.append((False, f"Diagramma '{direction}' potenzialmente troppo largo: {breadth} unità orizzontali (larghezza stimata ~{est_w}px, aspect ratio {ratio:.1f}:1). Verificare la leggibilità nei visualizzatori Markdown o valutare l'orientamento 'graph LR'."))
        else:
            est_w = depth * (max(140, min(300, int(avg_len * 7.0))) + 40)
            if depth >= 10 or (est_w >= 2200 and depth / max(1, breadth) >= 3.0):
                issues.append((True, f"Diagramma '{direction}' eccessivamente esteso in orizzontale: {depth} livelli in sequenza orizzontale (larghezza stimata ~{est_w}px). Causa scroll orizzontale forzato o compressione. Soluzione richiesta: convertire in 'graph TD' o disporre le fasi su più righe/sottografi."))
            elif depth >= 7 or est_w >= 1400:
                issues.append((False, f"Diagramma '{direction}' con estensione orizzontale rilevante: {depth} livelli in sequenza (larghezza stimata ~{est_w}px). Verificare che non richieda scroll orizzontale eccessivo."))
        issues.extend(_validate_mermaid_style_and_density(lines, stats.get("total_nodes", 0), stats.get("is_pure_linear_chain", False)))
        return issues

    if header.startswith("sequencediagram"):
        participants = set()
        for line in lines[1:]:
            m_part = re.match(r'^(?:participant|actor)\s+([a-zA-Z0-9_]+)', line, re.IGNORECASE)
            if m_part:
                participants.add(m_part.group(1))
            else:
                m_msg = re.match(r'^([a-zA-Z0-9_]+)\s*(?:->>|-->>|->|-->)\s*([a-zA-Z0-9_]+)', line)
                if m_msg:
                    participants.update((m_msg.group(1), m_msg.group(2)))
        if len(participants) >= 9:
            issues.append((True, f"SequenceDiagram con {len(participants)} partecipanti paralleli (larghezza stimata > {len(participants)*170}px). Numero eccessivo di colonne orizzontali. Soluzione: raggruppare i partecipanti o spezzare la sequenza."))
        elif len(participants) >= 6:
            issues.append((False, f"SequenceDiagram con {len(participants)} partecipanti paralleli (larghezza stimata > {len(participants)*150}px). Verificare la leggibilità su schermi con larghezza ridotta."))

    issues.extend(_validate_mermaid_style_and_density(lines))
    return issues


def check_svg_dimensions(svg_content: str) -> List[Tuple[bool, str]]:
    """Analizza larghezza ed aspect ratio dall'output SVG generato da mmdc."""
    width, height = None, None
    vb_match = re.search(r'viewBox=["\']\s*([0-9.-]+)\s+([0-9.-]+)\s+([0-9.-]+)\s+([0-9.-]+)\s*["\']', svg_content)
    if vb_match:
        try:
            width, height = float(vb_match.group(3)), float(vb_match.group(4))
        except ValueError:
            pass
    if width is None or height is None:
        w_m, h_m = re.search(r'width=["\']([0-9.-]+)(?:px)?["\']', svg_content), re.search(r'height=["\']([0-9.-]+)(?:px)?["\']', svg_content)
        if w_m and h_m:
            try:
                width, height = float(w_m.group(1)), float(h_m.group(1))
            except ValueError:
                pass
    if width and height and height > 0:
        ratio = width / height
        if width >= 1600 and ratio >= 3.5:
            return [(True, f"Render SVG con dimensioni e proporzioni critiche: {width:.0f}x{height:.0f}px (ratio {ratio:.1f}:1). Il testo risulterà illeggibile quando scalato nella colonna Markdown standard (~800-900px).")]
        if width >= 1100 and ratio >= 2.2:
            return [(False, f"Render SVG con larghezza considerevole: {width:.0f}x{height:.0f}px (ratio {ratio:.1f}:1). Verificare la leggibilità nei visualizzatori Markdown.")]
    return []


def test_mmdc_render(code: str) -> Tuple[bool, str, bool, List[Tuple[bool, str]]]:
    """Tenta il rendering tramite mmdc (se presente in PATH): (success, message, is_env_error, dimension_issues)."""
    mmdc_cmd = shutil.which("mmdc")
    if not mmdc_cmd:
        return True, "mmdc non installato in PATH, fallback su controllo strutturale nativo.", True, []

    with tempfile.NamedTemporaryFile("w", suffix=".mmd", delete=False, encoding="utf-8") as in_f:
        in_f.write(code)
        in_path = in_f.name
    out_path = in_path + ".svg"

    try:
        res = subprocess.run(f'{mmdc_cmd} -i "{in_path}" -o "{out_path}"', shell=True, capture_output=True, text=True, timeout=15)
        if res.returncode == 0:
            svg_issues: List[Tuple[bool, str]] = []
            if os.path.exists(out_path):
                try:
                    svg_issues = check_svg_dimensions(Path(out_path).read_text(encoding="utf-8", errors="replace"))
                except Exception:
                    pass
            return True, "Render mmdc riuscito.", False, svg_issues
        err_msg = (res.stderr or res.stdout).strip()
        if any(ind in err_msg.lower() for ind in ("could not find chrome", "puppeteer", "browser", "spawn", "eacces", "enoent")):
            return True, f"mmdc presente ma ambiente non configurato (es. Chrome mancante per Puppeteer): {err_msg[:120]}...", True, []
        return False, f"Errore sintassi mmdc: {err_msg[:200]}", False, []
    except subprocess.TimeoutExpired:
        return True, "Timeout esecuzione mmdc, fallback su controllo strutturale.", True, []
    except Exception as e:
        return True, f"Eccezione esecuzione mmdc ({e}), fallback su controllo strutturale.", True, []
    finally:
        Path(in_path).unlink(missing_ok=True)
        Path(out_path).unlink(missing_ok=True)


def check_mermaid_in_file(
    file_path: Path, content: str, use_mmdc: bool = True, check_dimensions: bool = True, strict_mermaid: bool = False,
) -> List[LintIssue]:
    issues: List[LintIssue] = []
    block_start_line: Optional[int] = None
    current_block: List[str] = []
    for idx, line in enumerate(content.splitlines(), start=1):
        if line.strip().startswith("```mermaid"):
            block_start_line, current_block = idx, []
        elif line.strip() == "```" and block_start_line is not None:
            code = "\n".join(current_block)
            valid_native, msg_native = validate_mermaid_syntax_native(code)
            if not valid_native:
                issues.append(LintIssue(file_path, block_start_line, f"Mermaid strutturalmente malformato: {msg_native}", True))
            else:
                if check_dimensions:
                    issues.extend(LintIssue(file_path, block_start_line, m, strict_mermaid or e) for e, m in validate_mermaid_dimensions_native(code))
                if use_mmdc:
                    valid_mmdc, msg_mmdc, _, svg_issues = test_mmdc_render(code)
                    if not valid_mmdc:
                        issues.append(LintIssue(file_path, block_start_line, f"Mermaid non compilabile: {msg_mmdc}", True))
                    elif check_dimensions:
                        issues.extend(LintIssue(file_path, block_start_line, m, strict_mermaid or e) for e, m in svg_issues)
            block_start_line, current_block = None, []
        elif block_start_line is not None:
            current_block.append(line)
    return issues


def main():
    parser = argparse.ArgumentParser(description="Linter deterministico per link e diagrammi Mermaid in Markdown.")
    parser.add_argument("root", nargs="?", default=".", help="Directory radice da cui avviare la scansione (default: .)")
    parser.add_argument("--exclude", action="append", default=[], metavar="NOME", help="Nome di cartella o di file da escludere dalla scansione (ripetibile).")
    parser.add_argument("--no-links", action="store_true", help="Disabilita la verifica dei link.")
    parser.add_argument("--no-mermaid", action="store_true", help="Disabilita la validazione dei blocchi Mermaid.")
    parser.add_argument("--no-mmdc", action="store_true", help="Disabilita il render con mmdc (usa solo linter nativo).")
    parser.add_argument("--no-mermaid-dimensions", action="store_true", help="Disabilita la verifica di proporzioni e leggibilità dei diagrammi Mermaid.")
    parser.add_argument("--strict-mermaid", action="store_true", help="Promuove tutti gli avvisi Mermaid (proporzioni ed estensione) a errori bloccanti.")
    parser.add_argument("--verbose", "-v", action="store_true", help="Mostra log dettagliato.")
    args = parser.parse_args()
    root_path = Path(args.root).resolve()
    if not root_path.exists():
        print(f"Errore: Percorso '{root_path}' non esistente.", file=sys.stderr)
        sys.exit(1)

    md_files = find_markdown_files(root_path, set(args.exclude))
    print(f"🔍 Scansione Markdown in: {root_path}\n📁 Trovati {len(md_files)} file Markdown da analizzare.")
    all_issues: List[LintIssue] = []
    for file_path in md_files:
        try:
            content = file_path.read_text(encoding="utf-8", errors="replace")
        except Exception as e:
            all_issues.append(LintIssue(file_path, 1, f"Impossibile leggere il file: {e}", True))
            continue
        if not args.no_links:
            all_issues.extend(check_links_in_file(file_path, content, root_path))
        all_issues.extend(check_structure_tree_in_file(file_path, content))
        all_issues.extend(check_placeholders_and_paths_in_file(file_path, content, root_path))
        if not args.no_mermaid:
            all_issues.extend(check_mermaid_in_file(file_path, content, not args.no_mmdc, not args.no_mermaid_dimensions, args.strict_mermaid))
    if not args.no_links:
        all_issues.extend(check_docs_index_completeness(root_path))

    errors = [i for i in all_issues if i.is_error]
    warnings = [i for i in all_issues if not i.is_error]
    if warnings:
        print(f"\n⚠️  {len(warnings)} Avvisi:")
        for w in warnings:
            print(f"  {w}")
    if errors:
        print(f"\n❌ Trovati {len(errors)} errori di validazione:")
        for e in errors:
            print(f"  {e}")
        print("\nQuality Gate: FALLITO ❌")
        sys.exit(1)
    print("\n✅ Tutti i file Markdown hanno superato la validazione (link e Mermaid conformi)!\nQuality Gate: PASSATO ✅")
    sys.exit(0)


if __name__ == "__main__":
    main()
