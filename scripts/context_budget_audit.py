#!/usr/bin/env python3
"""
context_budget_audit.py — misura quanto contesto occupano le istruzioni per gli agenti.

Parte di ai-dev-framework: non modificarlo nel progetto, si aggiorna con il kit.

Il costo di un file dipende da quando entra nel contesto, quindi le soglie cambiano per categoria:
- sempre caricati (AGENTS.md, CLAUDE.md, GEMINI.md, regole senza percorso o always_on):
  fino a 150 righe ok, oltre 200 critico;
- regole per percorso (.agents/rules con trigger glob/model_decision/manual, .claude/rules con
  paths): fino a 80 righe ok, oltre 150 critico; per Antigravity oltre 24.000 byte la regola
  non viene caricata;
- skill (SKILL.md): oltre 500 righe critico;
- documenti in docs/ (con --scan-docs): oltre 100 righe serve un sommario in testa;
  docs/DECISIONS.md oltre 200 righe si divide per gruppo in docs/decisions/<gruppo>.md.

Segnala anche le regole ripetute tra file che lo stesso tool carica insieme. Le copie della
stessa regola per tool diversi (.agents/rules e .claude/rules) non sono duplicazioni.

Uso:
    python scripts/context_budget_audit.py [--root .] [--scan-docs] [--strict] [--json]
"""

from __future__ import annotations

import argparse
import difflib
import json
import re
import sys
from dataclasses import asdict, dataclass, field
from pathlib import Path

sys.dont_write_bytecode = True
if hasattr(sys.stdout, "reconfigure"):
    sys.stdout.reconfigure(encoding="utf-8", errors="replace")

SEMPRE = "sempre caricato"
PERCORSO = "regola per percorso"
SKILL = "skill"
DOCUMENTO = "documento"
SOGLIE = {SEMPRE: (150, 200), PERCORSO: (80, 150), SKILL: (300, 500), DOCUMENTO: (100, 300)}
LIMITE_BYTE_ANTIGRAVITY = 24_000
LIMITE_DECISIONI = 200
FILE_SEMPRE = {
    "AGENTS.md": {"antigravity", "claude-code"},
    ".agents/AGENTS.md": {"antigravity"},
    "GEMINI.md": {"antigravity"},
    ".agents/GEMINI.md": {"antigravity"},
    "CLAUDE.md": {"claude-code"},
    ".claude/CLAUDE.md": {"claude-code"},
    "CLAUDE.local.md": {"claude-code"},
    ".github/copilot-instructions.md": {"copilot"},
}
_COMMENTO_HTML = re.compile(r"<!--.*?-->", re.S)
_SOMMARIO = re.compile(r"^#{1,3}\s*(sommario|indice|contenuti|contents|table of contents)\b", re.I | re.M)
_LINK_ANCORA = re.compile(r"^\s*[-*]\s*\[[^\]]+\]\(#")


@dataclass
class Misura:
    file: str
    categoria: str
    tool: list[str]
    righe: int
    token_stimati: int
    stato: str  # OK, ATTENZIONE, CRITICO
    note: list[str] = field(default_factory=list)
    regole: list[str] = field(default_factory=list, repr=False)


def stima_token(testo: str) -> int:
    """Stima grezza: circa 3,8 caratteri per token sul testo italiano/inglese."""
    return max(int(len(testo.split()) * 1.33), int(len(testo) / 3.8))


def frontmatter(testo: str) -> tuple[dict[str, str], str]:
    if not testo.startswith("---\n"):
        return {}, testo
    fine = testo.find("\n---\n", 4)
    if fine < 0:
        return {}, testo
    dati: dict[str, str] = {}
    for riga in testo[4:fine].splitlines():
        if ":" in riga and not riga.startswith((" ", "-", "#")):
            chiave, _, valore = riga.partition(":")
            dati[chiave.strip()] = valore.strip().strip("\"'") or "(lista)"
    return dati, testo[fine + 5:]


def regole_del_testo(testo: str) -> list[str]:
    regole = []
    for riga in testo.splitlines():
        pulita = re.sub(r"^\s*(?:[-*+]|\d+\.)\s+", "", riga, count=1)
        if pulita != riga and len(pulita.split()) >= 6:
            regole.append(pulita.strip().lower())
    return regole


def classifica(root: Path, file: Path) -> tuple[str, set[str]] | None:
    relativo = file.relative_to(root).as_posix()
    if relativo in FILE_SEMPRE:
        return SEMPRE, set(FILE_SEMPRE[relativo])
    testo = file.read_text(encoding="utf-8", errors="replace").replace("\r\n", "\n")
    dati, _ = frontmatter(testo)
    if relativo.startswith(".agents/rules/"):
        return (SEMPRE if dati.get("trigger") == "always_on" else PERCORSO), {"antigravity"}
    if relativo.startswith(".claude/rules/"):
        return (PERCORSO if "paths" in dati else SEMPRE), {"claude-code"}
    if relativo.startswith(".github/instructions/"):
        return PERCORSO, {"copilot"}
    if file.name == "SKILL.md":
        return SKILL, {"antigravity"} if relativo.startswith(".agents/") else {"claude-code"}
    if relativo.startswith("docs/"):
        return DOCUMENTO, set()
    return None


def trova_file(root: Path, scan_docs: bool) -> list[Path]:
    trovati = [root / r for r in FILE_SEMPRE if (root / r).is_file()]
    for modello in (".agents/rules/**/*.md", ".claude/rules/**/*.md", ".github/instructions/*.md",
                    ".agents/skills/*/SKILL.md", ".claude/skills/*/SKILL.md"):
        trovati.extend(p for p in sorted(root.glob(modello)) if p.is_file())
    if scan_docs and (root / "docs").is_dir():
        trovati.extend(p for p in sorted((root / "docs").rglob("*.md"))
                       if p.is_file() and "_bundle" not in p.parts)
    visti: list[Path] = []
    for p in trovati:
        if p not in visti:
            visti.append(p)
    return visti


def misura(root: Path, file: Path) -> Misura | None:
    classe = classifica(root, file)
    if classe is None:
        return None
    categoria, tool = classe
    grezzo = file.read_text(encoding="utf-8", errors="replace").replace("\r\n", "\n")
    _, corpo = frontmatter(grezzo)
    # Claude Code toglie i commenti HTML da CLAUDE.md prima di caricarlo: non costano contesto
    caricato = _COMMENTO_HTML.sub("", corpo) if categoria != DOCUMENTO else corpo
    righe = len([r for r in caricato.splitlines() if r.strip()])
    ok, critico = SOGLIE[categoria]
    stato = "OK" if righe <= ok else ("ATTENZIONE" if righe <= critico else "CRITICO")
    note = []
    relativo = file.relative_to(root).as_posix()
    if relativo.startswith(".agents/rules/") and len(grezzo.encode("utf-8")) > LIMITE_BYTE_ANTIGRAVITY:
        stato = "CRITICO"
        note.append("oltre 24.000 byte: Antigravity non carica la regola")
    if categoria == DOCUMENTO:
        testa = "\n".join(corpo.splitlines()[:25])
        ha_sommario = bool(_SOMMARIO.search(testa)) or sum(1 for r in testa.splitlines() if _LINK_ANCORA.match(r)) >= 3
        if righe > ok and not ha_sommario:
            note.append("oltre 100 righe senza sommario in testa")
        elif righe > ok:
            stato = "OK"
        if righe > critico:
            note.append("se serve a compiti diversi, dividilo per compito")
        if relativo == "docs/DECISIONS.md" and righe > LIMITE_DECISIONI:
            stato = "ATTENZIONE" if stato == "OK" else stato
            note.append(f"oltre {LIMITE_DECISIONI} righe: dividi per gruppo in docs/decisions/<gruppo>.md, "
                        "lasciando qui l'indice")
    if stato == "CRITICO" and categoria == SEMPRE:
        note.append("sposta i dettagli in regole per percorso, skill o docs/")
    return Misura(relativo, categoria, sorted(tool), righe, stima_token(caricato), stato, note,
                  regole_del_testo(caricato))


def duplicazioni(misure: list[Misura]) -> list[dict[str, object]]:
    """Regole quasi identiche in file che lo stesso tool carica nella stessa sessione."""
    trovate = []
    for i, a in enumerate(misure):
        for b in misure[i + 1:]:
            if a.categoria == DOCUMENTO or b.categoria == DOCUMENTO:
                continue
            if a.categoria == SKILL and b.categoria == SKILL:
                continue
            if not set(a.tool) & set(b.tool):
                continue
            for regola_a in a.regole:
                for regola_b in b.regole:
                    simile = difflib.SequenceMatcher(None, regola_a, regola_b).ratio()
                    if simile >= 0.9:
                        trovate.append({"file_a": a.file, "file_b": b.file, "similarita": round(simile, 2),
                                        "testo": regola_a[:90]})
                        break
    return trovate


def main() -> int:
    parser = argparse.ArgumentParser(description="Misura il contesto occupato dalle istruzioni per gli agenti.")
    parser.add_argument("--root", type=Path, default=Path("."), help="root del progetto (default: .)")
    parser.add_argument("--files", nargs="*", type=Path, help="file da analizzare (default: rilevamento automatico)")
    parser.add_argument("--scan-docs", action="store_true", help="analizza anche i documenti in docs/")
    parser.add_argument("--strict", action="store_true", help="exit code 1 se un file è critico")
    parser.add_argument("--json", action="store_true", help="output in JSON")
    args = parser.parse_args()

    root = args.root.resolve()
    file = [f if f.is_absolute() else root / f for f in args.files] if args.files else trova_file(root, args.scan_docs)
    misure = [m for m in (misura(root, f) for f in file if f.is_file()) if m]
    doppie = duplicazioni(misure)
    sempre = [m for m in misure if m.categoria == SEMPRE]
    per_tool = {t: sum(m.token_stimati for m in sempre if t in m.tool) for t in ("antigravity", "claude-code")}

    if args.json:
        print(json.dumps({"file": [{k: v for k, v in asdict(m).items() if k != "regole"} for m in misure],
                          "token_sempre_caricati": per_tool, "duplicazioni": doppie}, ensure_ascii=False, indent=2))
    else:
        if not misure:
            print("Nessun file di istruzioni trovato.")
            return 0
        print(f"{'File':<42} {'Categoria':<20} {'Righe':>6} {'Token':>7}  Stato")
        print("-" * 90)
        for m in misure:
            print(f"{m.file:<42} {m.categoria:<20} {m.righe:>6} {m.token_stimati:>7}  {m.stato}")
            for nota in m.note:
                print(f"{'':<42}   - {nota}")
        print("-" * 90)
        for tool, token in per_tool.items():
            if token:
                print(f"Token sempre caricati per {tool}: ~{token}")
        print("\nSoglie (righe non vuote, esclusi i commenti HTML):")
        for categoria, (ok, critico) in SOGLIE.items():
            print(f"  {categoria:<20} ok fino a {ok}, critico oltre {critico}")
        if doppie:
            print(f"\nRegole ripetute in file caricati dallo stesso tool ({len(doppie)}):")
            for d in doppie[:8]:
                print(f"  {d['file_a']} ~ {d['file_b']}: \"{d['testo']}\"")
            print("  Tieni la regola in un solo file e, se serve, metti un rimando.")
        else:
            print("\nNessuna regola ripetuta tra file caricati dallo stesso tool.")

    critici = [m for m in misure if m.stato == "CRITICO"]
    return 1 if args.strict and critici else 0


if __name__ == "__main__":
    sys.exit(main())
