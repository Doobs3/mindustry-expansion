#!/usr/bin/env python3
"""
scripts/repo_clean.py — Strumento Deterministico per l'Igiene e Pulizia del Repository.

Parte di ai-dev-framework: non modificarlo nel progetto, si aggiorna con il kit.

Caratteristiche:
- DRY-RUN ATTIVO DI DEFAULT (nessuna cancellazione senza flag esplicito --force / -f).
- PROTEZIONE GIT ASSOLUTA: verifica con 'git ls-files' e non tocca mai file tracciati.
- BLOCKLIST INVIOLABILE: .git, .env*, chiavi, certificati, credenziali, cartelle core.
- CATEGORIE GRANULARI: --caches (default), --build, --scratch, --test-dbs, --all.
- Supporto opzionale al file di esclusione '.cleanignore'.
"""

import argparse
import fnmatch
import os
import shutil
import subprocess
import sys
from pathlib import Path
from typing import Dict, List, Set, Tuple

# Configura stdout/stderr per gestire UTF-8 su Windows/PowerShell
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

# ---------------------------------------------------------------------------
# Costanti e Regole di Sicurezza
# ---------------------------------------------------------------------------

INVIOLABLE_NAMES: Set[str] = {
    ".git",
    ".gitignore",
    ".gitattributes",
    "AGENTS.md",
    "CLAUDE.md",
    "GEMINI.md",
    "README.md",
    "LICENSE",
    "docs",
    "scripts",
    "data",
    ".agents",
    ".claude",
    ".ai-dev-framework.json",
}

INVIOLABLE_PREFIXES: Tuple[str, ...] = (
    ".env",
    "id_rsa",
    "credentials",
)

INVIOLABLE_EXTENSIONS: Set[str] = {
    ".pem",
    ".key",
    ".crt",
    ".pfx",
    ".p12",
}

# ---------------------------------------------------------------------------
# Definizioni delle Categorie
# ---------------------------------------------------------------------------

CATEGORY_PATTERNS: Dict[str, Dict[str, List[str]]] = {
    "caches": {
        "dirs": [
            "__pycache__",
            ".pytest_cache",
            ".mypy_cache",
            ".ruff_cache",
            ".coverage",
            "htmlcov",
            ".cache",
            ".eslintcache",
            "node_modules/.cache",
            ".turbo",
            ".nox",
            ".tox",
        ],
        "files": [
            "*.pyc",
            "*.pyo",
            "*.pyd",
            ".coverage",
            ".coverage.*",
            "*.eslintcache",
        ],
    },
    "build": {
        "dirs": [
            "build",
            "dist",
            "*.egg-info",
            ".next",
            "out",
            "target",
            "storybook-static",
        ],
        "files": [
            "*.egg",
        ],
    },
    "scratch": {
        "dirs": [
            ".agent/scratch",
            "scratch",
            "tmp",
            "temp",
        ],
        "files": [
            "*_temp_dump.json",
            "*.tmp",
        ],
    },
    "test-dbs": {
        "dirs": [],
        "files": [
            "*test*.db",
            "*test*.sqlite",
            "*test*.sqlite3",
            "*temp*.sqlite",
            "*temp*.sqlite3",
            "*scratch*.db",
        ],
    },
}

# ---------------------------------------------------------------------------
# Utility di Formattazione e Colori CLI
# ---------------------------------------------------------------------------

USE_COLOR = sys.stdout.isatty() and os.environ.get("NO_COLOR") is None
if sys.platform == "win32" and USE_COLOR:
    # Abilita sequenze di escape ANSI su terminali Windows moderni
    try:
        import ctypes
        kernel32 = ctypes.windll.kernel32
        kernel32.SetConsoleMode(kernel32.GetStdHandle(-11), 7)
    except Exception:
        USE_COLOR = False

def color(text: str, code: str) -> str:
    return f"\033[{code}m{text}\033[0m" if USE_COLOR else text

def c_green(text: str) -> str: return color(text, "32;1")
def c_yellow(text: str) -> str: return color(text, "33;1")
def c_red(text: str) -> str: return color(text, "31;1")
def c_blue(text: str) -> str: return color(text, "34;1")
def c_cyan(text: str) -> str: return color(text, "36;1")
def c_bold(text: str) -> str: return color(text, "1")
def c_dim(text: str) -> str: return color(text, "2")

def format_bytes(num_bytes: int) -> str:
    """Formatta i byte in unità umane leggibili (B, KB, MB, GB)."""
    val = float(num_bytes)
    for unit in ["B", "KB", "MB", "GB", "TB"]:
        if val < 1024.0 or unit == "TB":
            return f"{val:.2f} {unit}" if unit != "B" else f"{int(val)} B"
        val /= 1024.0
    return f"{num_bytes} B"

def get_path_size(p: Path) -> int:
    """Calcola la dimensione totale in byte di un file o di una directory."""
    if not p.exists():
        return 0
    if p.is_file() or p.is_symlink():
        try:
            return p.stat().st_size
        except OSError:
            return 0
    total = 0
    try:
        for root, _, files in os.walk(p):
            for f in files:
                fp = os.path.join(root, f)
                try:
                    total += os.path.getsize(fp)
                except OSError:
                    pass
    except OSError:
        pass
    return total

# ---------------------------------------------------------------------------
# Git & Safety Helpers
# ---------------------------------------------------------------------------

def get_git_tracked_files(repo_root: Path) -> Set[str]:
    """Interroga Git per ottenere l'elenco di tutti i file tracciati dal repository."""
    tracked = set()
    try:
        proc = subprocess.run(
            ["git", "ls-files"],
            cwd=str(repo_root),
            stdout=subprocess.PIPE,
            stderr=subprocess.PIPE,
            text=True,
            check=False,
        )
        if proc.returncode == 0:
            for line in proc.stdout.splitlines():
                line = line.strip()
                if line:
                    tracked.add(os.path.normpath(line).replace("\\", "/"))
    except Exception:
        # Se git non è disponibile o non siamo in un repo git, ritorniamo set vuoto
        pass
    return tracked

def load_cleanignore_patterns(repo_root: Path) -> List[str]:
    """Carica eventuali pattern di esclusione definiti in .cleanignore."""
    cleanignore_file = repo_root / ".cleanignore"
    patterns: List[str] = []
    if cleanignore_file.is_file():
        try:
            with open(cleanignore_file, "r", encoding="utf-8") as f:
                for line in f:
                    line = line.strip()
                    if line and not line.startswith("#"):
                        patterns.append(line)
        except OSError:
            pass
    return patterns

def is_inviolable(path: Path, repo_root: Path, tracked_files: Set[str], cleanignore_patterns: List[str]) -> Tuple[bool, str]:
    """
    Verifica se un percorso è protetto dalla blocklist o tracciato da Git.
    Ritorna (è_protetto, motivo).
    """
    try:
        rel_path = path.relative_to(repo_root).as_posix()
    except ValueError:
        return True, "Fuori dalla root del repository"

    # 1. Cartella .git e percorsi correlati
    parts = Path(rel_path).parts
    if ".git" in parts:
        return True, "Interno a cartella Git (.git)"

    # 2. Inviolable exact names nella root
    if len(parts) == 1 and parts[0] in INVIOLABLE_NAMES:
        return True, f"File/cartella core del framework ({parts[0]})"

    # 3. Segreti / chiavi / certificati
    file_name = path.name.lower()
    for prefix in INVIOLABLE_PREFIXES:
        if file_name.startswith(prefix):
            return True, f"File sensibile/credenziale ({file_name})"

    if path.suffix.lower() in INVIOLABLE_EXTENSIONS:
        return True, f"Certificato o chiave privata ({path.suffix})"

    # 4. Controllo file tracciati da Git
    # Se il path è un file tracciato, o una directory contenente file tracciati
    if rel_path in tracked_files:
        return True, "Tracciato da Git"
    
    if path.is_dir():
        rel_prefix = rel_path + "/"
        for t in tracked_files:
            if t.startswith(rel_prefix):
                return True, f"Contiene file tracciati da Git ({t})"

    # 5. Pattern definiti in .cleanignore
    for pat in cleanignore_patterns:
        if fnmatch.fnmatch(rel_path, pat) or fnmatch.fnmatch(path.name, pat):
            return True, f"Escluso da .cleanignore ({pat})"

    return False, ""

# ---------------------------------------------------------------------------
# Scansione dei Bersagli
# ---------------------------------------------------------------------------

class CleanupCandidate:
    def __init__(self, path: Path, is_dir: bool, category: str, size: int):
        self.path = path
        self.is_dir = is_dir
        self.category = category
        self.size = size

def find_candidates(
    repo_root: Path,
    active_categories: Set[str],
    tracked_files: Set[str],
    cleanignore_patterns: List[str],
) -> List[CleanupCandidate]:
    """Esegue la scansione dell'albero identificando i candidati alla rimozione."""
    candidates: List[CleanupCandidate] = []
    seen_paths: Set[str] = set()

    for root, dirs, files in os.walk(repo_root, topdown=True):
        current_dir = Path(root)

        # Non scendere mai dentro a .git
        if ".git" in dirs:
            dirs.remove(".git")

        # Verifica se l'intera cartella corrente è protetta
        prot, _ = is_inviolable(current_dir, repo_root, tracked_files, cleanignore_patterns)
        if prot and current_dir != repo_root:
            # Continua comunque a scansionare i figli se è una cartella generica,
            # ma se è .git o una cartella core come docs/scripts, non rimuovere la cartella
            pass

        # 1. Scansione Directory
        dirs_to_prune = []
        for d in dirs:
            dir_path = current_dir / d
            prot, reason = is_inviolable(dir_path, repo_root, tracked_files, cleanignore_patterns)
            if prot:
                continue

            matched_cat = None
            for cat in active_categories:
                patterns = CATEGORY_PATTERNS.get(cat, {}).get("dirs", [])
                for pat in patterns:
                    if fnmatch.fnmatch(d, pat):
                        matched_cat = cat
                        break
                if matched_cat:
                    break

            if matched_cat:
                size = get_path_size(dir_path)
                p_key = str(dir_path.resolve())
                if p_key not in seen_paths:
                    seen_paths.add(p_key)
                    candidates.append(CleanupCandidate(dir_path, True, matched_cat, size))
                    dirs_to_prune.append(d)

        # Evita di scendere ricorsivamente dentro directory candidate alla cancellazione totale
        for d in dirs_to_prune:
            dirs.remove(d)

        # 2. Scansione File
        for f in files:
            file_path = current_dir / f
            prot, _ = is_inviolable(file_path, repo_root, tracked_files, cleanignore_patterns)
            if prot:
                continue

            matched_cat = None
            for cat in active_categories:
                patterns = CATEGORY_PATTERNS.get(cat, {}).get("files", [])
                for pat in patterns:
                    if fnmatch.fnmatch(f, pat):
                        matched_cat = cat
                        break
                if matched_cat:
                    break

            if matched_cat:
                size = get_path_size(file_path)
                p_key = str(file_path.resolve())
                if p_key not in seen_paths:
                    seen_paths.add(p_key)
                    candidates.append(CleanupCandidate(file_path, False, matched_cat, size))

    return candidates

# ---------------------------------------------------------------------------
# Esecuzione / Cancellazione
# ---------------------------------------------------------------------------

def perform_cleanup(
    candidates: List[CleanupCandidate],
    repo_root: Path,
    dry_run: bool,
) -> Tuple[int, int, int]:
    """
    Rimuove i candidati o simula la rimozione.
    Ritorna: (elementi_elaborati, byte_liberati, errori).
    """
    items_count = 0
    bytes_freed = 0
    errors_count = 0

    mode_label = c_yellow("[DRY-RUN ANTEPRIMA]") if dry_run else c_red("[CANCELLAZIONE]")
    print(f"\n{c_bold('Dettaglio elementi individuati:')} {mode_label}\n")

    for c in sorted(candidates, key=lambda x: str(x.path)):
        rel = c.path.relative_to(repo_root).as_posix()
        type_str = "DIR " if c.is_dir else "FILE"
        size_str = format_bytes(c.size)
        cat_str = f"[{c.category}]"

        if dry_run:
            print(f"  {c_cyan(type_str)}  {c_dim(cat_str):<12} {rel:<55} {c_yellow(size_str):>10}")
            items_count += 1
            bytes_freed += c.size
        else:
            try:
                if c.is_dir:
                    shutil.rmtree(c.path)
                else:
                    c.path.unlink()
                print(f"  {c_green('RIMOSSO')} {c_dim(cat_str):<12} {rel:<55} {c_green(size_str):>10}")
                items_count += 1
                bytes_freed += c.size
            except Exception as ex:
                print(f"  {c_red('ERRORE ')} {c_dim(cat_str):<12} {rel:<55} {c_red(str(ex))}")
                errors_count += 1

    return items_count, bytes_freed, errors_count

# ---------------------------------------------------------------------------
# Entry Point e CLI
# ---------------------------------------------------------------------------

def main() -> int:
    parser = argparse.ArgumentParser(
        description="Igiene deterministica del repository: pulizia sicura di cache, build e file effimeri.",
        formatter_class=argparse.RawDescriptionHelpFormatter,
        epilog="""
Esempi di utilizzo:
  python scripts/repo_clean.py             # Dry-run per categorie 'caches' (default sicuro)
  python scripts/repo_clean.py --all       # Dry-run per tutte le categorie
  python scripts/repo_clean.py --force     # Esegue davvero la rimozione delle caches
  python scripts/repo_clean.py --all -f    # Esegue la rimozione per tutte le categorie
        """,
    )

    parser.add_argument(
        "target_dir",
        nargs="?",
        default=".",
        help="Percorso root del repository da pulire (default: cartella corrente).",
    )
    parser.add_argument(
        "--force", "-f", "--yes",
        action="store_true",
        help="Esegue realmente la cancellazione (senza questo flag opera in DRY-RUN simulato).",
    )
    parser.add_argument(
        "--caches",
        action="store_true",
        help="Include cache interpreti/linter (__pycache__, .pytest_cache, .mypy_cache, node_modules/.cache, ecc.).",
    )
    parser.add_argument(
        "--build",
        action="store_true",
        help="Include build artifacts (dist/, build/, *.egg-info, .next/, out/, target/).",
    )
    parser.add_argument(
        "--scratch",
        action="store_true",
        help="Include file temporanei e cartelle scratch (.agent/scratch, tmp, ecc.).",
    )
    parser.add_argument(
        "--test-dbs",
        action="store_true",
        help="Include database SQLite di test o effimeri (*test*.db, *test*.sqlite, *temp*.sqlite3).",
    )
    parser.add_argument(
        "--all",
        action="store_true",
        help="Abilita contemporaneamente tutte le categorie: caches, build, scratch e test-dbs.",
    )

    args = parser.parse_args()

    repo_root = Path(args.target_dir).resolve()
    if not repo_root.is_dir():
        print(c_red(f"Errore: Percorso specificato non valido: {args.target_dir}"), file=sys.stderr)
        return 1

    # Determina categorie attive
    active_categories: Set[str] = set()
    if args.all:
        active_categories = {"caches", "build", "scratch", "test-dbs"}
    else:
        if args.caches: active_categories.add("caches")
        if args.build: active_categories.add("build")
        if args.scratch: active_categories.add("scratch")
        if args.test_dbs: active_categories.add("test-dbs")

    # Se nessuna categoria è selezionata esplicitamente, attiva 'caches' di default
    if not active_categories:
        active_categories.add("caches")

    dry_run = not args.force

    print(c_bold("🧹 Toolchain di Igiene Deterministica del Repository"))
    print(f"📁 Root di scansione : {c_cyan(str(repo_root))}")
    print(f"🎯 Categorie attive  : {c_green(', '.join(sorted(active_categories)))}")
    print(f"🔒 Modalità operativa : {c_yellow('DRY-RUN (Simulazione protetta)') if dry_run else c_red('ESECUZIONE REALE (--force)')}")

    # Carica file tracciati da Git e regole .cleanignore
    tracked_files = get_git_tracked_files(repo_root)
    cleanignore_patterns = load_cleanignore_patterns(repo_root)

    if tracked_files:
        print(f"🛡️  File tracciati Git: {c_dim(f'{len(tracked_files)} file protetti da cancellazione')}")
    else:
        print(f"ℹ️  Git status        : {c_dim('Nessun file tracciato o Git non attivo')}")

    if cleanignore_patterns:
        print(f"📄 Regole .cleanignore: {c_dim(f'{len(cleanignore_patterns)} pattern attivi')}")

    # Scansione
    candidates = find_candidates(repo_root, active_categories, tracked_files, cleanignore_patterns)

    if not candidates:
        print(f"\n{c_green('✅ Nessun file o cartella da rimuovere!')} Il repository è già perfettamente pulito.")
        return 0

    # Esecuzione / Stampa
    items_count, bytes_freed, errors_count = perform_cleanup(candidates, repo_root, dry_run)

    # Riepilogo finale
    print("\n" + "=" * 65)
    if dry_run:
        print(f"📊 {c_bold('Riepilogo Simulazione Dry-Run')}:")
        print(f"   • Elementi candidati : {c_cyan(str(items_count))}")
        print(f"   • Spazio recuperabile: {c_yellow(format_bytes(bytes_freed))}")
        print(f"\n💡 {c_bold('Per eseguire realmente la cancellazione, riesegui con')}:")
        cats_arg = "--all" if args.all else " ".join(f"--{c}" for c in sorted(active_categories))
        print(f"   {c_green(f'python scripts/repo_clean.py {cats_arg} --force')}")
    else:
        print(f"📊 {c_bold('Riepilogo Esecuzione')}:")
        print(f"   • Elementi rimossi   : {c_green(str(items_count))}")
        print(f"   • Spazio liberato    : {c_green(format_bytes(bytes_freed))}")
        if errors_count > 0:
            print(f"   • Errori riscontrati : {c_red(str(errors_count))}")
    print("=" * 65)

    return 1 if errors_count > 0 else 0

if __name__ == "__main__":
    sys.exit(main())
