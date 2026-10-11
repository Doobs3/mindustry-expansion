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
import os
import re
import shutil
import subprocess
import sys
import tempfile
from collections import defaultdict, deque
from pathlib import Path
from typing import Dict, List, Optional, Set, Tuple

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

# Directory da ignorare durante la scansione
IGNORED_DIRS = {
    ".git",
    "_bundle",
    "exports",
    "node_modules",
    ".venv",
    "venv",
    "__pycache__",
    ".gemini",
    ".idea",
    ".vscode",
    "dist",
    "build",
}

# Tipi di diagramma Mermaid supportati
MERMAID_DIAGRAM_TYPES = (
    "flowchart",
    "graph",
    "sequencediagram",
    "erdiagram",
    "classdiagram",
    "statediagram",
    "statediagram-v2",
    "gitgraph",
    "pie",
    "gantt",
    "mindmap",
    "journey",
    "timeline",
    "quadrantchart",
    "requirementdiagram",
    "c4context",
    "c4container",
    "c4component",
    "c4dynamic",
    "c4deployment",
    "block-beta",
    "packet-beta",
    "architecture-beta",
    "zenuml",
)

# Pattern per link assoluti vietati (Windows drive letter es. C:\ o C:/, schemi file:///, percorsi utente)
# Usa negative lookbehind (?<![a-zA-Z]) per evitare falsi positivi su http:// e https://
ABSOLUTE_PATH_PATTERN = re.compile(
    r"(?:file:///|(?<![a-zA-Z])[a-zA-Z]:[/\\]|/Users/|/home/)",
    re.IGNORECASE
)

# Pattern per catturare link Markdown: [testo](url)
MARKDOWN_LINK_PATTERN = re.compile(
    r'\[([^\]]*)\]\(([^)]+)\)'
)

# Pattern per catturare blocchi di codice Mermaid
MERMAID_BLOCK_PATTERN = re.compile(
    r'```mermaid\s*\n(.*?)\n```',
    re.DOTALL
)

# Marker dell'albero gestito da structure_sync.py e connettori delle righe dell'albero
STRUCTURE_MARKER_START = "<!-- STRUCTURE_TREE_START -->"
STRUCTURE_MARKER_END = "<!-- STRUCTURE_TREE_END -->"
TREE_CONNECTOR_PATTERN = re.compile(r"[├└]── ")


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


def check_links_in_file(file_path: Path, content: str, root: Path) -> List[LintIssue]:
    issues = []
    lines = content.splitlines()

    in_code_fence = False
    fence_char = None
    fence_len = 0

    for idx, line in enumerate(lines, start=1):
        stripped = line.strip()

        # Rilevamento inizio/fine blocchi di codice (``` o ```` o ~~~)
        match_fence = re.match(r'^(`{3,}|~{3,})', stripped)
        if match_fence:
            marker = match_fence.group(1)
            if not in_code_fence:
                in_code_fence = True
                fence_char = marker[0]
                fence_len = len(marker)
                continue
            elif marker[0] == fence_char and len(marker) >= fence_len:
                in_code_fence = False
                continue

        # Non controllare i link interni ai blocchi di codice (es. template o snippet dimostrativi)
        if in_code_fence:
            continue

        # Cerca link escludendo costrutti racchiusi interamente tra backticks es. `[Link](path)`
        for match in re.finditer(r'(`+)?\[([^\]]*)\]\(([^)]+)\)(`+)?', line):
            pre_tick = match.group(1)
            text = match.group(2)
            url = match.group(3)
            post_tick = match.group(4)

            # Se è interamente racchiuso da backticks tipo `[testo](url)`, è un esempio di codice letterale, non un link
            if pre_tick and post_tick and len(pre_tick) == len(post_tick):
                continue

            clean_url = url.strip().split()[0]  # rimuove eventuali title tipo "title"

            # 1. Ignora protocolli web standard ed ancore
            if clean_url.startswith(("http://", "https://", "mailto:", "#", "ftp://")):
                continue

            # 2. Scansione pattern assoluti vietati
            if ABSOLUTE_PATH_PATTERN.search(clean_url):
                issues.append(
                    LintIssue(
                        file_path,
                        idx,
                        f"Rilevato link con schema non consentito o percorso assoluto: '{clean_url}'",
                        is_error=True
                    )
                )
                continue

            # 3. Verifica risoluzione link relativi
            # Rimuovi eventuale ancora interna al file es. FILE.md#sezione
            target_path_str = clean_url.split("#")[0]
            if not target_path_str:
                continue

            # Risolvi rispetto alla directory del file corrente
            target_path = (file_path.parent / target_path_str).resolve()

            if not target_path.exists():
                issues.append(
                    LintIssue(
                        file_path,
                        idx,
                        f"Link relativo rotto: '{clean_url}' punta a file inesistente '{target_path}'",
                        is_error=True
                    )
                )

    return issues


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

    return True, "Sintassi strutturale valida."


def parse_mermaid_flowchart_clusters(code: str) -> Dict:
    """
    Analizza la struttura topologica di un flowchart/graph Mermaid,
    distinguendo nodi liberi a livello root da nodi raggruppati in subgraph.
    """
    lines = [l.strip() for l in code.strip().splitlines() if l.strip() and not l.strip().startswith("%%")]
    if not lines:
        return {}

    first_line = lines[0].strip()
    flow_match = re.match(r'^(?:graph|flowchart)\s+([A-Za-z]+)', first_line, re.IGNORECASE)
    global_direction = flow_match.group(1).upper() if flow_match else "TD"

    subgraph_stack: List[str] = []
    node_to_cluster: Dict[str, str | None] = {}
    cluster_directions: Dict[str, str] = {}
    cluster_nodes: Dict[str, Set[str]] = defaultdict(set)

    all_nodes: Set[str] = set()
    node_labels: Dict[str, str] = {}
    adj: Dict[str, Set[str]] = defaultdict(set)
    in_degree: Dict[str, int] = defaultdict(int)

    arrow_pattern = re.compile(
        r'(?:-->|---|==>|-\.->|-\.->|--\s*[^-\n]+\s*-->|==\s*[^=\n]+\s*==>|-->\|[^|]*\|)'
    )

    node_def_pattern = re.compile(
        r'([a-zA-Z0-9_]+)\s*(\[\[?.*?\]\]?|\(\(?.*?\)\)?|>.*?\]|\{.*?\}|\[/.*?/\]|\[\\.*?\\\])',
        re.DOTALL
    )

    for line in lines[1:]:
        line_clean = line.strip()
        if not line_clean:
            continue

        # Gestione subgraph
        sub_start = re.match(r'^subgraph\s+([a-zA-Z0-9_]+)', line_clean, re.IGNORECASE)
        if sub_start:
            sg_id = sub_start.group(1)
            subgraph_stack.append(sg_id)
            continue

        if line_clean.lower() == "end":
            if subgraph_stack:
                subgraph_stack.pop()
            continue

        dir_match = re.match(r'^direction\s+([A-Za-z]+)', line_clean, re.IGNORECASE)
        if dir_match:
            if subgraph_stack:
                cluster_directions[subgraph_stack[-1]] = dir_match.group(1).upper()
            continue

        # Direttive di stile e annotazioni
        if line_clean.lower().startswith(("classdef", "class ", "style", "click")):
            continue

        current_top_cluster = subgraph_stack[0] if subgraph_stack else None

        # Estrai nodi definiti in questa riga
        for m in node_def_pattern.finditer(line_clean):
            nid, label = m.group(1), m.group(2)
            all_nodes.add(nid)
            node_labels[nid] = label
            if nid not in node_to_cluster:
                node_to_cluster[nid] = current_top_cluster
                if current_top_cluster:
                    cluster_nodes[current_top_cluster].add(nid)

        # Estrai archi
        if arrow_pattern.search(line_clean):
            parts = arrow_pattern.split(line_clean)
            step_nodes = []
            for part in parts:
                p_clean = part.strip()
                found = []
                for subpart in re.split(r'\s*&\s*', p_clean):
                    sub_match = re.match(r'^([a-zA-Z0-9_]+)', subpart.strip())
                    if sub_match:
                        nid = sub_match.group(1)
                        if nid.lower() not in ("subgraph", "end", "direction"):
                            found.append(nid)
                            all_nodes.add(nid)
                            if nid not in node_to_cluster:
                                node_to_cluster[nid] = current_top_cluster
                                if current_top_cluster:
                                    cluster_nodes[current_top_cluster].add(nid)
                step_nodes.append(found)

            for i in range(len(step_nodes) - 1):
                for s in step_nodes[i]:
                    for t in step_nodes[i + 1]:
                        adj[s].add(t)
                        in_degree[t] += 1

    # Calcolo livelli topologici (con salvaguardia anti-loop)
    sources = [n for n in all_nodes if in_degree[n] == 0]
    ranks: Dict[str, int] = {}
    for s in sources:
        ranks[s] = 0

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

    rank_visual_units = defaultdict(set)
    standalone_nodes_per_rank = defaultdict(int)

    for n, r in ranks.items():
        cluster = node_to_cluster.get(n)
        if cluster:
            rank_visual_units[r].add(f"cluster_{cluster}")
        else:
            rank_visual_units[r].add(f"node_{n}")
            standalone_nodes_per_rank[r] += 1

    max_visual_breadth = max(len(units) for units in rank_visual_units.values()) if rank_visual_units else len(all_nodes)
    max_depth = max(ranks.values()) + 1 if ranks else 1
    max_standalone = max(standalone_nodes_per_rank.values()) if standalone_nodes_per_rank else 0

    return {
        "direction": global_direction,
        "total_nodes": len(all_nodes),
        "total_clusters": len(cluster_nodes),
        "max_visual_breadth": max_visual_breadth,
        "max_standalone": max_standalone,
        "max_depth": max_depth,
        "avg_label_len": sum(len(l) for l in node_labels.values()) / max(1, len(node_labels)),
    }


def validate_mermaid_dimensions_native(code: str) -> List[Tuple[bool, str]]:
    """
    Verifica statica deterministica a zero dipendenze per proporzioni,
    estensione e leggibilità dei diagrammi Mermaid (anti-pattern 'effetto francobollo').
    Ritorna una lista di tuple: (is_error, messaggio).
    """
    issues = []
    lines = [l.strip() for l in code.strip().splitlines() if l.strip() and not l.strip().startswith("%%")]
    if not lines:
        return issues

    header = lines[0].lower().strip()

    if header.startswith(("graph", "flowchart")):
        stats = parse_mermaid_flowchart_clusters(code)
        direction = stats.get("direction", "TD")
        breadth = stats.get("max_visual_breadth", 0)
        standalone = stats.get("max_standalone", 0)
        depth = stats.get("max_depth", 1)
        avg_label_len = stats.get("avg_label_len", 15)

        is_vertical = direction in ("TD", "TB", "BT")

        if is_vertical:
            node_width_est = max(130, min(280, int(avg_label_len * 6.5)))
            est_width_px = breadth * (node_width_est + 25)
            aspect_ratio = est_width_px / max(1, depth * 110)

            # ERRORE: 8 o più unità orizzontali, 7+ nodi standalone o larghezza > 1800px con ratio critico
            if breadth >= 8 or standalone >= 7 or (est_width_px >= 1800 and aspect_ratio >= 4.0):
                issues.append((
                    True,
                    f"Dimensioni e proporzioni critiche in diagramma '{direction}': "
                    f"{breadth} unità/colonne orizzontali (di cui {standalone} nodi liberi, larghezza stimata ~{est_width_px}px, aspect ratio {aspect_ratio:.1f}:1). "
                    f"Rischio grave di illeggibilità ('effetto francobollo' su display standard). "
                    f"Soluzione richiesta: convertire l'orientamento in 'graph LR', suddividere in sottografi o spezzare in schemi dedicati."
                ))
            # AVVISO: ventaglio orizzontale intermedio (5-7 unità)
            elif breadth >= 5 or standalone >= 5:
                issues.append((
                    False,
                    f"Diagramma '{direction}' potenzialmente troppo largo: "
                    f"{breadth} unità orizzontali (larghezza stimata ~{est_width_px}px, aspect ratio {aspect_ratio:.1f}:1). "
                    f"Verificare la leggibilità nei visualizzatori Markdown o valutare l'orientamento 'graph LR'."
                ))
        else:
            # Layout orizzontale (LR, RL): la profondità di rank determina la larghezza orizzontale
            node_width_est = max(140, min(300, int(avg_label_len * 7.0)))
            est_width_px = depth * (node_width_est + 40)
            aspect_ratio = est_width_px / max(1, breadth * 60)

            if depth >= 10 or (est_width_px >= 2200 and depth / max(1, breadth) >= 3.0):
                issues.append((
                    True,
                    f"Diagramma '{direction}' eccessivamente esteso in orizzontale: "
                    f"{depth} livelli in sequenza orizzontale (larghezza stimata ~{est_width_px}px). "
                    f"Causa scroll orizzontale forzato o compressione. "
                    f"Soluzione richiesta: convertire in 'graph TD' o disporre le fasi su più righe/sottografi."
                ))
            elif depth >= 7 or est_width_px >= 1400:
                issues.append((
                    False,
                    f"Diagramma '{direction}' con estensione orizzontale rilevante: "
                    f"{depth} livelli in sequenza (larghezza stimata ~{est_width_px}px). "
                    f"Verificare che non richieda scroll orizzontale eccessivo."
                ))

    elif header.startswith("sequencediagram"):
        participants = set()
        for line in lines[1:]:
            m_part = re.match(r'^(?:participant|actor)\s+([a-zA-Z0-9_]+)', line, re.IGNORECASE)
            if m_part:
                participants.add(m_part.group(1))
            else:
                m_msg = re.match(r'^([a-zA-Z0-9_]+)\s*(?:->>|-->>|->|-->)\s*([a-zA-Z0-9_]+)', line)
                if m_msg:
                    participants.add(m_msg.group(1))
                    participants.add(m_msg.group(2))

        if len(participants) >= 9:
            issues.append((
                True,
                f"SequenceDiagram con {len(participants)} partecipanti paralleli (larghezza stimata > {len(participants)*170}px). "
                f"Numero eccessivo di colonne orizzontali. Soluzione: raggruppare i partecipanti o spezzare la sequenza."
            ))
        elif len(participants) >= 6:
            issues.append((
                False,
                f"SequenceDiagram con {len(participants)} partecipanti paralleli (larghezza stimata > {len(participants)*150}px). "
                f"Verificare la leggibilità su schermi con larghezza ridotta."
            ))

    return issues


def check_svg_dimensions(svg_content: str) -> List[Tuple[bool, str]]:
    """Analizza larghezza ed aspect ratio dall'output SVG generato da mmdc."""
    issues = []
    vb_match = re.search(r'viewBox=["\']\s*([0-9.-]+)\s+([0-9.-]+)\s+([0-9.-]+)\s+([0-9.-]+)\s*["\']', svg_content)
    width, height = None, None
    if vb_match:
        try:
            width = float(vb_match.group(3))
            height = float(vb_match.group(4))
        except ValueError:
            pass
    if width is None or height is None:
        w_match = re.search(r'width=["\']([0-9.-]+)(?:px)?["\']', svg_content)
        h_match = re.search(r'height=["\']([0-9.-]+)(?:px)?["\']', svg_content)
        if w_match and h_match:
            try:
                width = float(w_match.group(1))
                height = float(h_match.group(1))
            except ValueError:
                pass

    if width and height and height > 0:
        ratio = width / height
        if width >= 1600 and ratio >= 3.5:
            issues.append((
                True,
                f"Render SVG con dimensioni e proporzioni critiche: {width:.0f}x{height:.0f}px (ratio {ratio:.1f}:1). "
                f"Il testo risulterà illeggibile quando scalato nella colonna Markdown standard (~800-900px)."
            ))
        elif width >= 1100 and ratio >= 2.2:
            issues.append((
                False,
                f"Render SVG con larghezza considerevole: {width:.0f}x{height:.0f}px (ratio {ratio:.1f}:1). "
                f"Verificare la leggibilità nei visualizzatori Markdown."
            ))
    return issues


def test_mmdc_render(code: str) -> Tuple[bool, str, bool, List[Tuple[bool, str]]]:
    """
    Tenta il rendering tramite mmdc (se presente in PATH).
    Ritorna: (success, message, is_env_error, dimension_issues)
    """
    mmdc_cmd = shutil.which("mmdc")
    if not mmdc_cmd:
        return True, "mmdc non installato in PATH, fallback su controllo strutturale nativo.", True, []

    with tempfile.NamedTemporaryFile("w", suffix=".mmd", delete=False, encoding="utf-8") as in_f:
        in_f.write(code)
        in_path = in_f.name

    out_path = in_path + ".svg"

    try:
        cmd = f"{mmdc_cmd} -i \"{in_path}\" -o \"{out_path}\""
        res = subprocess.run(
            cmd,
            shell=True,
            capture_output=True,
            text=True,
            timeout=15
        )
        if res.returncode == 0:
            svg_issues = []
            if os.path.exists(out_path):
                try:
                    svg_text = Path(out_path).read_text(encoding="utf-8", errors="replace")
                    svg_issues = check_svg_dimensions(svg_text)
                except Exception:
                    pass
            return True, "Render mmdc riuscito.", False, svg_issues

        err_msg = (res.stderr or res.stdout).strip()
        env_indicators = ["Could not find Chrome", "puppeteer", "browser", "spawn", "EACCES", "ENOENT"]
        if any(ind.lower() in err_msg.lower() for ind in env_indicators):
            return True, f"mmdc presente ma ambiente non configurato (es. Chrome mancante per Puppeteer): {err_msg[:120]}...", True, []

        return False, f"Errore sintassi mmdc: {err_msg[:200]}", False, []

    except subprocess.TimeoutExpired:
        return True, "Timeout esecuzione mmdc, fallback su controllo strutturale.", True, []
    except Exception as e:
        return True, f"Eccezione esecuzione mmdc ({e}), fallback su controllo strutturale.", True, []
    finally:
        if os.path.exists(in_path):
            try:
                os.remove(in_path)
            except OSError:
                pass
        if os.path.exists(out_path):
            try:
                os.remove(out_path)
            except OSError:
                pass


def check_mermaid_in_file(
    file_path: Path,
    content: str,
    use_mmdc: bool = True,
    check_dimensions: bool = True,
    strict_mermaid: bool = False
) -> List[LintIssue]:
    issues = []
    lines = content.splitlines()
    block_start_line = None
    current_block = []

    for idx, line in enumerate(lines, start=1):
        if line.strip().startswith("```mermaid"):
            block_start_line = idx
            current_block = []
        elif line.strip() == "```" and block_start_line is not None:
            code = "\n".join(current_block)

            # 1. Controllo sintassi strutturale nativa
            valid_native, msg_native = validate_mermaid_syntax_native(code)
            if not valid_native:
                issues.append(
                    LintIssue(file_path, block_start_line, f"Mermaid strutturalmente malformato: {msg_native}", is_error=True)
                )
            else:
                # 2. Controllo nativo di dimensioni e proporzioni
                if check_dimensions:
                    dim_issues = validate_mermaid_dimensions_native(code)
                    for is_err, msg in dim_issues:
                        level_err = True if strict_mermaid else is_err
                        issues.append(LintIssue(file_path, block_start_line, msg, is_error=level_err))

                # 3. Controllo render mmdc opzionale e verifica SVG
                if use_mmdc:
                    valid_mmdc, msg_mmdc, is_env_err, svg_issues = test_mmdc_render(code)
                    if not valid_mmdc:
                        issues.append(
                            LintIssue(file_path, block_start_line, f"Mermaid non compilabile: {msg_mmdc}", is_error=True)
                        )
                    elif check_dimensions:
                        for is_err, msg in svg_issues:
                            level_err = True if strict_mermaid else is_err
                            issues.append(LintIssue(file_path, block_start_line, msg, is_error=level_err))

            block_start_line = None
            current_block = []
        elif block_start_line is not None:
            current_block.append(line)

    return issues


def main():
    parser = argparse.ArgumentParser(description="Linter deterministico per link e diagrammi Mermaid in Markdown.")
    parser.add_argument("root", nargs="?", default=".", help="Directory radice da cui avviare la scansione (default: .)")
    parser.add_argument("--exclude", action="append", default=[], metavar="NOME",
                        help="Nome di cartella o di file da escludere dalla scansione (ripetibile).")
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
    print(f"🔍 Scansione Markdown in: {root_path}")
    print(f"📁 Trovati {len(md_files)} file Markdown da analizzare.")

    all_issues: List[LintIssue] = []

    for file_path in md_files:
        try:
            content = file_path.read_text(encoding="utf-8", errors="replace")
        except Exception as e:
            all_issues.append(LintIssue(file_path, 1, f"Impossibile leggere il file: {e}", is_error=True))
            continue

        if not args.no_links:
            link_issues = check_links_in_file(file_path, content, root_path)
            all_issues.extend(link_issues)

        all_issues.extend(check_structure_tree_in_file(file_path, content))

        if not args.no_mermaid:
            mermaid_issues = check_mermaid_in_file(
                file_path,
                content,
                use_mmdc=not args.no_mmdc,
                check_dimensions=not args.no_mermaid_dimensions,
                strict_mermaid=args.strict_mermaid
            )
            all_issues.extend(mermaid_issues)

    # Report finale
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
    else:
        print("\n✅ Tutti i file Markdown hanno superato la validazione (link e Mermaid conformi)!")
        print("Quality Gate: PASSATO ✅")
        sys.exit(0)


if __name__ == "__main__":
    main()
