#!/usr/bin/env python3
"""git_gate.py — hook PreToolUse: conferma operazioni git/gh, verifica timbro verify e blocca lettura segreti.

Parte di ai-dev-framework: non modificarlo nel progetto, si aggiorna con il kit.

Lo eseguono gli agenti prima dei tool sensibili (hook PreToolUse):
- Antigravity: `.agents/hooks.json` (`run_command|read_file|view_file|grep_search`);
- Claude Code: `.claude/settings.json` (`Bash|PowerShell|Read|Grep`).

Prova manuale:
    python scripts/git_gate.py --prova "git -C . commit -m messaggio"
"""

from __future__ import annotations

import argparse
import hashlib
import json
import os
import re
import shlex
import subprocess
import sys
from pathlib import Path

TIMBRO_VERIFY = "ai_dev_verify.json"
_SEMPRE = {"commit", "push", "merge", "rebase", "revert", "cherry-pick", "am", "pull",
           "filter-branch", "filter-repo", "update-ref"}
_OPZIONI_GLOBALI_CON_VALORE = {"-C", "-c", "--git-dir", "--work-tree", "--namespace",
                               "--super-prefix", "--config-env", "--exec-path"}
_CARATTERI_SEPARATORI = set(";&|(){}")
_ASSEGNAZIONE = re.compile(r"^[A-Za-z_][A-Za-z0-9_]*=")
_PAROLE_DA_SALTARE = {"if", "then", "else", "elif", "do", "while", "until", "!", "sudo", "env",
                      "time", "nohup", "command", "exec", "call", "xargs"}
_SHELL = {"bash", "sh", "zsh", "dash", "bash.exe", "sh.exe", "pwsh", "pwsh.exe", "powershell",
          "powershell.exe", "cmd", "cmd.exe"}
_OPZIONI_COMANDO_SHELL = {"-c", "-lc", "-command", "/c", "/k"}
_REGEX_PRUDENTE = re.compile(
    r"(^|[;&|({]\s*)git(\.exe)?\s+(?:-\S+\s+)*(" + "|".join(sorted(_SEMPRE)) + r")\b", re.I
)
_REGEX_GH_PUBBLICO = re.compile(
    r"(^|[;&|({]\s*)gh(\.exe)?\s+repo\s+(?:create\b[^\n;&|]*--public\b|edit\b[^\n;&|]*--visibility(?:=|\s+)public\b)",
    re.I,
)

_ENV_TEMPLATE_SICURI = {".env.example", ".env.sample", ".env.template", ".env.dist"}
_ESTENSIONI_SENSIBILI = (".pem", ".key", ".p12", ".pfx", ".jks", ".keystore")
_NOMI_SENSIBILI = {"id_rsa", "id_ed25519", "id_dsa", "credentials.json", ".netrc", ".npmrc", ".pypirc"}
_ESTENSIONI_CODICE_FILE = {
    ".py", ".md", ".json", ".toml", ".yml", ".yaml", ".txt", ".csv", ".ini", ".cfg",
    ".sh", ".ps1", ".js", ".jsx", ".ts", ".tsx", ".html", ".css", ".sql", ".r", ".rmd", ".qmd",
}
_TOOL_LETTURA_AGY = {"read_file", "view_file", "view_file_outline", "view_code_item", "grep_search", "ripgrep_search", "search_directory"}
_TOOL_LETTURA_CLAUDE = {"read", "grep"}
_VAR_SEGRETA_RE = re.compile(
    r"(?i)(?:\$env:|\$\{?|[%])[A-Za-z0-9_]*(?:API_KEY|SECRET|TOKEN|PASSWORD|PASSWD|PRIVATE_KEY|CREDENTIALS)[A-Za-z0-9_]*",
)
_GIT_SOLO_METADATI = {"check-ignore", "status", "ls-files", "rm"}


def _percorso_sensibile(valore: str) -> str | None:
    pulito = valore.strip().strip("\"'`").replace("\\", "/")
    if not pulito:
        return None
    if pulito.startswith("-") and "=" in pulito:
        pulito = pulito.split("=", 1)[1].strip("\"'`")
    elif pulito.startswith("-"):
        return None
    nome = pulito.rstrip("/").rsplit("/", 1)[-1].lower()
    if not nome or nome in _ENV_TEMPLATE_SICURI:
        return None
    if nome == ".env" or nome.startswith(".env.") or nome in _NOMI_SENSIBILI or nome.endswith(_ESTENSIONI_SENSIBILI):
        return pulito
    return None


def _checkout_distruttivo(argomenti: list[str], cwd: Path | None) -> bool:
    if "--" in argomenti or any(a in ("-f", "--force", ".") for a in argomenti):
        return True
    posizionali: list[str] = []
    i = 0
    while i < len(argomenti):
        a = argomenti[i]
        if a in ("-b", "-B", "--orphan"):
            return False
        if a in ("--track", "-t") and i + 1 < len(argomenti) and not argomenti[i + 1].startswith("-"):
            i += 1
        elif not a.startswith("-"):
            posizionali.append(a)
        i += 1
    if len(posizionali) >= 2:
        return True
    if len(posizionali) == 1:
        p = posizionali[0]
        if p.startswith(("./", "../", ".\\", "..\\")) or Path(p).suffix.lower() in _ESTENSIONI_CODICE_FILE:
            return True
        if cwd is not None and (cwd / p).exists():
            return True
    return False


def _serve_conferma(sottocomando: str, argomenti: list[str], cwd: Path | None = None) -> bool:
    if sottocomando in _SEMPRE:
        return True
    if sottocomando == "tag":
        return bool(argomenti) and not any(a in ("-l", "--list", "-v", "--verify") for a in argomenti)
    if sottocomando == "reset":
        return any(a in ("--hard", "--merge", "--keep") for a in argomenti)
    if sottocomando == "clean":
        return not any(a in ("-n", "--dry-run") for a in argomenti)
    if sottocomando == "branch":
        return any(a in ("-d", "-D", "--delete", "-m", "-M", "--move", "-f", "--force") for a in argomenti)
    if sottocomando == "stash":
        return bool(argomenti) and argomenti[0] in ("drop", "clear")
    if sottocomando == "switch":
        return any(a in ("-f", "--force", "--discard-changes") for a in argomenti)
    if sottocomando == "checkout":
        return _checkout_distruttivo(argomenti, cwd)
    if sottocomando == "restore":
        solo_indice = ("--staged" in argomenti or "-S" in argomenti) and "--worktree" not in argomenti
        return not solo_indice
    return False


def _nome_programma(token: str) -> str:
    return token.replace("\\", "/").rsplit("/", 1)[-1].lower()


def _analizza_git(argomenti: list[str], cwd: Path | None = None, profondita: int = 0) -> str | None:
    """Restituisce il sottocomando se richiede conferma, altrimenti None."""
    if profondita > 3:
        return None
    aliases: dict[str, str] = {}
    i = 0
    while i < len(argomenti):
        token = argomenti[i]
        if token == "-c" and i + 1 < len(argomenti):
            coppia = argomenti[i + 1]
            if "=" in coppia and coppia.lower().startswith("alias."):
                k, v = coppia.split("=", 1)
                aliases[k[6:].strip().lower()] = v.strip()
            i += 2
            continue
        if token.startswith("-c") and len(token) > 2 and "=" in token[2:]:
            coppia = token[2:]
            if coppia.lower().startswith("alias."):
                k, v = coppia.split("=", 1)
                aliases[k[6:].strip().lower()] = v.strip()
            i += 1
            continue
        if token in _OPZIONI_GLOBALI_CON_VALORE:
            i += 2
            continue
        if token.startswith("-"):
            i += 1
            continue
        sottocomando = token.lower()
        resto = argomenti[i + 1:]
        if sottocomando in aliases:
            espanso = aliases[sottocomando]
            if espanso.startswith("!"):
                return operazione_da_confermare(f"{espanso[1:]} {' '.join(resto)}", profondita + 1, cwd=cwd)
            tok_alias = _tokenizza(espanso) or espanso.split()
            return _analizza_git(tok_alias + resto, cwd=cwd, profondita=profondita + 1)
        return sottocomando if _serve_conferma(sottocomando, resto, cwd=cwd) else None
    return None


def _tokenizza(riga: str) -> list[str] | None:
    lexer = shlex.shlex(riga, posix=True, punctuation_chars=";&|(){}")
    lexer.whitespace = " \t"
    lexer.whitespace_split = True
    lexer.escape = ""
    try:
        return list(lexer)
    except ValueError:
        return None


def _analizza_gh(argomenti: list[str]) -> str | None:
    if len(argomenti) < 2 or argomenti[0].lower() != "repo":
        return None
    azione = argomenti[1].lower()
    resto = [a.lower() for a in argomenti[2:]]
    if azione == "create" and "--public" in resto:
        return "gh repo create --public"
    if azione == "edit":
        for idx, tok in enumerate(resto):
            if tok == "--visibility=public":
                return "gh repo edit --visibility public"
            if tok == "--visibility" and idx + 1 < len(resto) and resto[idx + 1] == "public":
                return "gh repo edit --visibility public"
    return None


def segreto_letto_da_comando(comando: str, profondita: int = 0) -> str | None:
    """Restituisce una descrizione se il comando shell legge file sensibili o stampa segreti d'ambiente."""
    if profondita > 3 or not comando.strip():
        return None
    if _VAR_SEGRETA_RE.search(comando):
        return "variabile d'ambiente sensibile"
    for riga in comando.replace("\r", "").split("\n"):
        token = _tokenizza(riga)
        if token is None:
            for parola in riga.split():
                trovato = _percorso_sensibile(parola)
                if trovato:
                    return trovato
            continue
        segmento: list[str] = []
        for t in token + [";"]:
            if set(t) <= _CARATTERI_SEPARATORI:
                esito = _segreto_in_segmento(segmento, profondita)
                if esito:
                    return esito
                segmento = []
            else:
                segmento.append(t)
    return None


def _segreto_in_segmento(segmento: list[str], profondita: int) -> str | None:
    i = 0
    while i < len(segmento):
        t = segmento[i]
        if _ASSEGNAZIONE.match(t) or t.lower() in _PAROLE_DA_SALTARE or (t.startswith("-") and i > 0):
            i += 1
        else:
            break
    if i >= len(segmento):
        return None
    prog = _nome_programma(segmento[i])
    resto = segmento[i + 1:]
    if prog in ("printenv", "printenv.exe"):
        return "printenv"
    if prog in ("get-childitem", "gci", "dir", "ls") and any(a.lower().startswith("env:") for a in resto):
        return "Env:"
    if prog in _SHELL:
        for idx, tok in enumerate(resto):
            if tok.lower() in _OPZIONI_COMANDO_SHELL and idx + 1 < len(resto):
                return segreto_letto_da_comando(" ".join(resto[idx + 1:]), profondita + 1)
    if prog in ("test-path",):
        return None
    if prog in ("git", "git.exe"):
        sub = next((a.lower() for a in resto if not a.startswith("-")), "")
        if sub in _GIT_SOLO_METADATI:
            return None
    for tok in resto:
        trovato = _percorso_sensibile(tok)
        if trovato:
            return trovato
    return None


def operazione_da_confermare(comando: str, profondita: int = 0, cwd: Path | None = None) -> str | None:
    """Prima operazione git (o gh di pubblicazione) del comando che richiede conferma, o None."""
    lower = comando.lower()
    if profondita > 3 or ("git" not in lower and "gh" not in lower):
        return None
    for riga in comando.replace("\r", "").split("\n"):
        token = _tokenizza(riga)
        if token is None:
            sospetto = _REGEX_PRUDENTE.search(riga)
            if sospetto:
                return sospetto.group(3).lower()
            sospetto_gh = _REGEX_GH_PUBBLICO.search(riga)
            if sospetto_gh:
                return "gh repo create --public" if "create" in sospetto_gh.group(0).lower() else "gh repo edit --visibility public"
            continue
        segmento: list[str] = []
        for t in token + [";"]:
            if set(t) <= _CARATTERI_SEPARATORI:
                trovato = _analizza_segmento(segmento, profondita, cwd=cwd)
                if trovato:
                    return trovato
                segmento = []
            else:
                segmento.append(t)
    return None


def _analizza_segmento(segmento: list[str], profondita: int, cwd: Path | None = None) -> str | None:
    i = 0
    while i < len(segmento):
        token = segmento[i]
        if _ASSEGNAZIONE.match(token) or token.lower() in _PAROLE_DA_SALTARE:
            i += 1
        elif token.startswith("-") and i > 0:
            i += 1
        else:
            break
    if i >= len(segmento):
        return None
    programma = _nome_programma(segmento[i])
    if programma in ("git", "git.exe"):
        return _analizza_git(segmento[i + 1:], cwd=cwd)
    if programma in ("gh", "gh.exe"):
        return _analizza_gh(segmento[i + 1:])
    if programma in _SHELL:
        resto = segmento[i + 1:]
        for indice, token in enumerate(resto):
            if token.lower() in _OPZIONI_COMANDO_SHELL and indice + 1 < len(resto):
                return operazione_da_confermare(" ".join(resto[indice + 1:]), profondita + 1, cwd=cwd)
    return None


def calcola_impronta_stato(root: Path) -> tuple[str, str] | None:
    """Restituisce (head, tree_fingerprint) dello stato Git corrente ignorando staged vs unstaged."""
    head_res = subprocess.run(["git", "-C", str(root), "rev-parse", "HEAD"], capture_output=True, text=True)
    head = head_res.stdout.strip() if head_res.returncode == 0 else "NO_HEAD"
    st_res = subprocess.run(["git", "-C", str(root), "status", "--porcelain=v1", "-z", "-uall"], capture_output=True)
    if st_res.returncode != 0:
        return None
    percorsi: set[str] = set()
    parti = st_res.stdout.split(b"\x00")
    idx = 0
    while idx < len(parti):
        voce = parti[idx]
        idx += 1
        if len(voce) < 4:
            continue
        xy = voce[:2].decode("ascii", errors="replace")
        rel = voce[3:].decode("utf-8", errors="replace").replace("\\", "/").strip("/")
        if not rel.startswith("exports/dev/"):
            percorsi.add(rel)
        if ("R" in xy or "C" in xy) and idx < len(parti):
            old_rel = parti[idx].decode("utf-8", errors="replace").replace("\\", "/").strip("/")
            idx += 1
            if old_rel and not old_rel.startswith("exports/dev/"):
                percorsi.add(old_rel)
    digest = hashlib.sha256(f"HEAD:{head}\n".encode("utf-8"))
    for rel in sorted(percorsi):
        fp = root / rel
        if fp.is_symlink():
            stato = f"L:{os.readlink(fp)}"
        elif fp.is_file():
            with fp.open("rb") as fh:
                stato = f"F:{hashlib.file_digest(fh, 'sha256').hexdigest()}"
        else:
            stato = "D"
        digest.update(f"{rel}\t{stato}\n".encode("utf-8"))
    return head, digest.hexdigest()


def _stato_timbro_verify(cwd: Path | None) -> str:
    if cwd is None:
        return ""
    git_dir_res = subprocess.run(["git", "-C", str(cwd), "rev-parse", "--git-dir"], capture_output=True, text=True)
    if git_dir_res.returncode != 0:
        return ""
    git_dir = Path(git_dir_res.stdout.strip())
    if not git_dir.is_absolute():
        git_dir = (cwd / git_dir).resolve()
    root_res = subprocess.run(["git", "-C", str(cwd), "rev-parse", "--show-toplevel"], capture_output=True, text=True)
    repo_root = Path(root_res.stdout.strip()).resolve() if root_res.returncode == 0 else cwd
    timbro_file = git_dir / TIMBRO_VERIFY
    if not timbro_file.is_file():
        return " [ATTENZIONE: verify non eseguito prima del commit]"
    try:
        dati = json.loads(timbro_file.read_text(encoding="utf-8"))
    except (OSError, json.JSONDecodeError):
        return " [ATTENZIONE: timbro verify illeggibile]"
    if dati.get("status") != "ok":
        return " [ATTENZIONE: ultimo verify FALLITO]"
    attuale = calcola_impronta_stato(repo_root)
    if attuale is None:
        return ""
    if dati.get("head") != attuale[0] or dati.get("tree_fingerprint") != attuale[1]:
        return " [ATTENZIONE: file modificati dopo l'ultimo verify]"
    return " [verify: OK su questo stato]"


def _motivo(operazione: str, cwd: Path | None = None) -> str:
    cmd = operazione if operazione.startswith("gh ") else f"git {operazione}"
    nota_verify = _stato_timbro_verify(cwd) if operazione == "commit" else ""
    return (f"ai-dev-framework: '{cmd}' richiede l'ok esplicito dell'utente "
            f"(AGENTS.md, sezione Commit).{nota_verify}")


def _motivo_segreto(bersaglio: str) -> str:
    return (f"ai-dev-framework: accesso bloccato a '{bersaglio}' "
            "(AGENTS.md, sezione Sicurezza: l'agente non legge segreti o .env).")


def _estrai_segreto_da_argomenti(argomenti: dict) -> str | None:
    for val in argomenti.values():
        if isinstance(val, str) and (trovato := _percorso_sensibile(val)):
            return trovato
        if isinstance(val, list):
            for elem in val:
                if isinstance(elem, str) and (trovato := _percorso_sensibile(elem)):
                    return trovato
    return None


def _risolvi_cwd(evento: dict, argomenti: dict | None = None) -> Path | None:
    raw = (argomenti or {}).get("Cwd") or (argomenti or {}).get("cwd") or evento.get("cwd")
    if isinstance(raw, str) and raw.strip():
        p = Path(raw)
        if p.is_dir():
            return p.resolve()
    return None


def risposta_per_evento(evento: dict) -> dict | None:
    """Costruisce la risposta per il tool che ha generato l'evento, o None se non serve."""
    if isinstance(evento.get("toolCall"), dict):  # Antigravity
        nome_tool = str(evento["toolCall"].get("name") or "").lower()
        argomenti = evento["toolCall"].get("args") or {}
        if nome_tool in _TOOL_LETTURA_AGY:
            segreto = _estrai_segreto_da_argomenti(argomenti)
            return {"decision": "deny", "reason": _motivo_segreto(segreto)} if segreto else None
        comando = str(argomenti.get("CommandLine") or argomenti.get("commandLine") or argomenti.get("command") or "")
        if segreto := segreto_letto_da_comando(comando):
            return {"decision": "deny", "reason": _motivo_segreto(segreto)}
        cwd = _risolvi_cwd(evento, argomenti)
        if operazione := operazione_da_confermare(comando, cwd=cwd):
            return {"decision": "force_ask", "reason": _motivo(operazione, cwd=cwd)}
        return None
    if "tool_name" in evento:  # Claude Code
        nome_tool = str(evento.get("tool_name") or "").lower()
        inp = evento.get("tool_input") or {}
        if nome_tool in _TOOL_LETTURA_CLAUDE:
            segreto = _estrai_segreto_da_argomenti(inp)
            if segreto:
                return {"hookSpecificOutput": {"hookEventName": "PreToolUse",
                                               "permissionDecision": "deny",
                                               "permissionDecisionReason": _motivo_segreto(segreto)}}
            return None
        comando = str(inp.get("command") or "")
        if segreto := segreto_letto_da_comando(comando):
            return {"hookSpecificOutput": {"hookEventName": "PreToolUse",
                                           "permissionDecision": "deny",
                                           "permissionDecisionReason": _motivo_segreto(segreto)}}
        cwd = _risolvi_cwd(evento, inp)
        if operazione := operazione_da_confermare(comando, cwd=cwd):
            return {"hookSpecificOutput": {"hookEventName": "PreToolUse",
                                           "permissionDecision": "ask",
                                           "permissionDecisionReason": _motivo(operazione, cwd=cwd)}}
        return None
    return None


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description="Hook PreToolUse per comandi git e protezione file sensibili.")
    parser.add_argument("--prova", metavar="COMANDO", help="analizza un comando e stampa l'esito")
    args = parser.parse_args(argv)

    if args.prova is not None:
        if segreto := segreto_letto_da_comando(args.prova):
            print(f"bloccato (deny): {segreto}")
            return 0
        operazione = operazione_da_confermare(args.prova, cwd=Path.cwd())
        cmd = operazione if operazione and operazione.startswith("gh ") else f"git {operazione}"
        print(f"chiedi conferma: {cmd}" if operazione else "nessuna conferma richiesta")
        return 0

    try:
        evento = json.loads(sys.stdin.read() or "{}")
    except json.JSONDecodeError as errore:
        print(f"git_gate: input non valido ({errore}); nessuna decisione presa", file=sys.stderr)
        return 0
    risposta = risposta_per_evento(evento) if isinstance(evento, dict) else None
    if risposta:
        sys.stdout.write(json.dumps(risposta, ensure_ascii=False))
    return 0


if __name__ == "__main__":
    sys.exit(main())
