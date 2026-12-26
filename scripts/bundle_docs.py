#!/usr/bin/env python3
"""
bundle_docs.py — Compattatore deterministico della documentazione per sessioni LLM Web.

Parte di ai-dev-framework (script opzionale): non modificarlo nel progetto, si aggiorna con il kit.

Scansiona i documenti Markdown (cartella docs/ e file di riferimento nella root)
e genera un singolo file Markdown compatto, auto-contenuto e navigabile,
completo di indice (Table of Contents), stima dei token e banner di metadati per ciascun documento.

Ideale per sessioni di brainstorming, analisi architetturale e review su interfacce web
(ChatGPT, Claude Web, Gemini Web) prive di accesso diretto al filesystem locale.

Uso:
    python scripts/bundle_docs.py [--output docs/_bundle/docs_bundle.md] [--docs-dir docs] [--include-root]

La destinazione predefinita è docs/_bundle/, che l'installer aggiunge a .gitignore: il bundle si
rigenera a ogni esecuzione e non va versionato.
"""

from __future__ import annotations

import argparse
import datetime as dt
import os
import re
import sys
from dataclasses import dataclass
from pathlib import Path
from typing import List, Optional, Set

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

# File e cartelle da ignorare di default
DEFAULT_IGNORED_DIRS = {
    ".git",
    "_bundle",
    "node_modules",
    ".venv",
    "venv",
    "__pycache__",
    ".pytest_cache",
    ".ruff_cache",
    "dist",
    "build",
    ".gemini",
    ".vscode",
}

DEFAULT_IGNORED_FILES = {
    "docs_bundle.md",
    "DOCS_BUNDLE.md",
    "kit_bundle.md",
    "KIT_BUNDLE.md",
}


@dataclass
class DocFile:
    rel_path: str
    abs_path: Path
    title: str
    content: str
    line_count: int
    word_count: int
    estimated_tokens: int
    anchor_id: str


def estimate_tokens(text: str) -> int:
    """
    Stima euristica dei token per modelli LLM moderni.
    Combina conteggio parole (1 parola ~ 1.3 token) e lunghezza caratteri (4 caratteri ~ 1 token).
    """
    words = len(text.split())
    chars = len(text)
    token_est_words = int(words * 1.33)
    token_est_chars = int(chars / 3.8)
    return max(token_est_words, token_est_chars)


def extract_title(content: str, fallback: str) -> str:
    """Estrae il primo titolo H1 (# Titolo) dal documento Markdown."""
    for line in content.splitlines():
        stripped = line.strip()
        if stripped.startswith("# ") and not stripped.startswith("##"):
            return stripped[2:].strip()
    return fallback


def slugify(text: str) -> str:
    """Genera un identificatore compatibile con ancore Markdown."""
    cleaned = re.sub(r"[^\w\s-]", "", text.lower())
    return re.sub(r"[-\s]+", "-", cleaned).strip("-")


def collect_docs(
    root: Path,
    docs_dir_name: str = "docs",
    include_root: bool = True,
    exclude_patterns: Optional[List[str]] = None,
    include_extensions: Optional[List[str]] = None,
) -> List[DocFile]:
    """Raccoglie e indicizza tutti i file Markdown pertinenti."""
    docs_dir = root / docs_dir_name
    collected_paths: List[Path] = []
    excludes: Set[str] = set(exclude_patterns or [])
    allowed_exts = [".md"]
    for raw_ext in include_extensions or []:
        ext = raw_ext.strip().lower()
        if ext and not ext.startswith("."):
            ext = f".{ext}"
        if ext and ext not in allowed_exts:
            allowed_exts.append(ext)
    allowed_exts_t = tuple(allowed_exts)

    # 1. File nella root (se abilitati)
    if include_root:
        for name in ("README.md", "AGENTS.md", "CLAUDE.md", "GEMINI.md"):
            p = root / name
            if p.is_file() and p.name not in DEFAULT_IGNORED_FILES and p.name not in excludes:
                collected_paths.append(p)
        for p in sorted(root.glob("*.md")):
            if p not in collected_paths and p.name not in DEFAULT_IGNORED_FILES and p.name not in excludes:
                collected_paths.append(p)

    # 2. File all'interno di docs_dir
    if docs_dir.is_dir():
        for dirpath, dirnames, filenames in os.walk(docs_dir):
            dirnames[:] = [d for d in dirnames if d not in DEFAULT_IGNORED_DIRS]
            for f in sorted(filenames):
                if f.lower().endswith(allowed_exts_t) and f not in DEFAULT_IGNORED_FILES and f not in excludes:
                    full_p = Path(dirpath) / f
                    if full_p not in collected_paths:
                        collected_paths.append(full_p)

    # Elabora i file raccolti
    results: List[DocFile] = []
    used_anchors: Set[str] = set()

    for p in collected_paths:
        try:
            content = p.read_text(encoding="utf-8", errors="replace")
        except Exception as e:
            print(f"⚠️ Impossibile leggere '{p}': {e}", file=sys.stderr)
            continue

        rel = p.relative_to(root).as_posix()
        title = extract_title(content, fallback=p.stem)
        base_anchor = f"doc-{slugify(rel)}"
        anchor = base_anchor
        counter = 1
        while anchor in used_anchors:
            anchor = f"{base_anchor}-{counter}"
            counter += 1
        used_anchors.add(anchor)

        results.append(
            DocFile(
                rel_path=rel,
                abs_path=p,
                title=title,
                content=content,
                line_count=len(content.splitlines()),
                word_count=len(content.split()),
                estimated_tokens=estimate_tokens(content),
                anchor_id=anchor,
            )
        )

    return results


def build_bundle_markdown(
    docs: List[DocFile],
    project_name: str,
    root: Path,
) -> str:
    """Assembla l'intero corpus di documenti in un unico Markdown strutturato."""
    now_utc = dt.datetime.now(dt.timezone.utc).strftime("%Y-%m-%d %H:%M:%S UTC")
    total_lines = sum(d.line_count for d in docs)
    total_words = sum(d.word_count for d in docs)
    total_tokens = sum(d.estimated_tokens for d in docs)

    output: List[str] = []

    # Intestazione del Bundle
    output.append(f"# 📦 Documentation Bundle — {project_name}")
    output.append("")
    output.append("> **Artefatto aggregato ad uso consultazione LLM / Brainstorming Web**.")
    output.append(f"> Generato il: `{now_utc}` | Documenti inclusi: `{len(docs)}` | Righe totali: `{total_lines:,}` | Parole: `{total_words:,}` | Token stimati: `~{total_tokens:,}`")
    output.append("")
    output.append("---")
    output.append("")

    # Indice dei contenuti (Table of Contents)
    output.append("## 📑 Indice dei Documenti Inclusi")
    output.append("")
    output.append("| # | Documento / Titolo | Percorso Sorgente | Righe | Parole | Token Stimati |")
    output.append("|---|---|---|:---:|:---:|:---:|")

    for idx, d in enumerate(docs, start=1):
        clean_title = d.title.replace("|", "\\|")
        output.append(
            f"| {idx} | [{clean_title}](#{d.anchor_id}) | `{d.rel_path}` | {d.line_count:,} | {d.word_count:,} | ~{d.estimated_tokens:,} |"
        )

    output.append("")
    output.append("---")
    output.append("")

    # Sezioni dei singoli documenti
    for idx, d in enumerate(docs, start=1):
        rel_lower = d.rel_path.lower()
        body = d.content.strip()
        if rel_lower.endswith(".tmpl") and not rel_lower.endswith(".md.tmpl"):
            lang = "python" if rel_lower.endswith(".py.tmpl") else "text"
            body = f"```{lang}\n{body}\n```"
        output.extend([
            f"<a id=\"{d.anchor_id}\"></a>",
            f"## 📄 [{idx}/{len(docs)}] {d.rel_path}",
            "",
            f"> **Percorso**: `{d.rel_path}` | **Titolo**: {d.title} | **Dimensioni**: {d.line_count} righe, {d.word_count:,} parole, ~{d.estimated_tokens:,} token",
            "",
            "```markdown",
            f"<!-- Inizio contenuto originale: {d.rel_path} -->",
            "```",
            "",
            body,
            "",
            "```markdown",
            f"<!-- Fine contenuto originale: {d.rel_path} -->",
            "```",
            "",
            "[Torna all'indice ↑](#-indice-dei-documenti-inclusi)",
            "",
            "---",
            "",
        ])

    return "\n".join(output)


def main() -> int:
    parser = argparse.ArgumentParser(
        description="Compattatore deterministico di documentazione in un unico file Markdown per sessioni LLM Web.",
    )
    parser.add_argument("--root", type=Path, default=Path("."), help="Directory radice del repository (default: .)")
    parser.add_argument("--docs-dir", default="docs", help="Nome della sottocartella documentazione (default: docs)")
    parser.add_argument("--output", "-o", type=Path, default=Path("docs/_bundle/docs_bundle.md"),
                        help="Percorso del file Markdown di output (default: docs/_bundle/docs_bundle.md)")
    parser.add_argument("--no-root", dest="include_root", action="store_false",
                        help="Escludi i file Markdown della root (README, GUIDE, AGENTS)")
    parser.add_argument("--exclude", action="append", default=[],
                        help="Nome o pattern di file da escludere (ripetibile)")
    parser.add_argument("--include-templates", action="store_true",
                        help="Includi i file .tmpl (es. template AGENTS.md.tmpl e logging_setup.py.tmpl)")
    parser.add_argument("--include-ext", action="append", default=[],
                        help="Estensione extra da includere nella cartella scansionata (ripetibile)")
    parser.add_argument("--stdout", action="store_true", help="Stampa il bundle generato su stdout anziché salvare su file")

    args = parser.parse_args()
    root = args.root.resolve()
    project_name = root.name
    exts = list(args.include_ext)
    if args.include_templates:
        exts.append(".tmpl")

    docs = collect_docs(
        root=root,
        docs_dir_name=args.docs_dir,
        include_root=args.include_root,
        exclude_patterns=args.exclude,
        include_extensions=exts or None,
    )

    if not docs:
        print("❌ Nessun documento Markdown trovato per il bundling.", file=sys.stderr)
        return 1

    bundle_text = build_bundle_markdown(docs=docs, project_name=project_name, root=root)

    if args.stdout:
        print(bundle_text)
        return 0

    out_path = args.output if args.output.is_absolute() else (root / args.output)
    out_path.parent.mkdir(parents=True, exist_ok=True)
    out_path.write_text(bundle_text, encoding="utf-8")

    total_words = sum(d.word_count for d in docs)
    total_tokens = sum(d.estimated_tokens for d in docs)

    print(f"📦 Bundle documentazione creato con successo:")
    print(f"   • File di destinazione : {out_path}")
    print(f"   • Documenti uniti      : {len(docs)}")
    print(f"   • Parole totali        : {total_words:,}")
    print(f"   • Token stimati        : ~{total_tokens:,}")
    print(f"💡 Pronto per essere caricato o incollato in chat web (Claude, ChatGPT, Gemini).")
    return 0


if __name__ == "__main__":
    sys.exit(main())
