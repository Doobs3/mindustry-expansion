#!/usr/bin/env python3
"""git_gate.py — chiede conferma all'utente prima dei comandi git che pubblicano o cancellano lavoro.

Parte di ai-dev-framework: non modificarlo nel progetto, si aggiorna con il kit.

Lo eseguono gli agenti prima di ogni comando nel terminale (hook PreToolUse):
- Antigravity: `.agents/hooks.json`, tool `run_command`;
- Claude Code: `.claude/settings.json`, tool `Bash` e `PowerShell`.

Legge dallo standard input il JSON dell'evento. Se il comando contiene un'operazione git da
confermare risponde "chiedi" nel formato del tool; altrimenti non stampa nulla e il tool applica
le sue regole normali. Riconosce anche le varianti che sfuggono alle regole testuali, come
`git -C . commit`, `cd x && git push` o `bash -c "git push"`.

Prova manuale:
    python scripts/git_gate.py --prova "git -C . commit -m messaggio"
"""

from __future__ import annotations

import argparse
import json
import re
import shlex
import sys

# sottocomandi che chiedono sempre conferma; gli altri casi sono in _serve_conferma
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


def _serve_conferma(sottocomando: str, argomenti: list[str]) -> bool:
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
    if sottocomando == "checkout":
        return "--" in argomenti or any(a in ("-f", "--force", ".") for a in argomenti)
    if sottocomando == "restore":
        solo_indice = ("--staged" in argomenti or "-S" in argomenti) and "--worktree" not in argomenti
        return not solo_indice
    return False


def _nome_programma(token: str) -> str:
    return token.replace("\\", "/").rsplit("/", 1)[-1].lower()


def _analizza_git(argomenti: list[str]) -> str | None:
    """Restituisce il sottocomando se richiede conferma, altrimenti None."""
    i = 0
    while i < len(argomenti):
        token = argomenti[i]
        if token in _OPZIONI_GLOBALI_CON_VALORE:
            i += 2
            continue
        if token.startswith("-"):
            i += 1
            continue
        sottocomando = token.lower()
        return sottocomando if _serve_conferma(sottocomando, argomenti[i + 1:]) else None
    return None


def _tokenizza(riga: str) -> list[str] | None:
    lexer = shlex.shlex(riga, posix=True, punctuation_chars=";&|(){}")
    lexer.whitespace = " \t"
    lexer.whitespace_split = True
    lexer.escape = ""  # nei percorsi Windows la barra rovesciata non è un escape
    try:
        return list(lexer)
    except ValueError:
        return None


def operazione_da_confermare(comando: str, profondita: int = 0) -> str | None:
    """Prima operazione git del comando che richiede conferma, o None.

    Divide il comando nei sotto-comandi separati da &&, ||, ;, | e a capo, e considera `git` solo
    in posizione di comando, anche dopo `if`, `sudo` o assegnazioni di variabili. Analizza a loro
    volta i comandi passati a una shell (`bash -c "..."`, `powershell -Command "..."`).
    Se una riga non si riesce a leggere, decide in modo prudente.
    """
    if profondita > 3 or "git" not in comando.lower():
        return None
    for riga in comando.replace("\r", "").split("\n"):
        token = _tokenizza(riga)
        if token is None:
            sospetto = _REGEX_PRUDENTE.search(riga)
            if sospetto:
                return sospetto.group(3).lower()
            continue
        segmento: list[str] = []
        for t in token + [";"]:
            if set(t) <= _CARATTERI_SEPARATORI:
                trovato = _analizza_segmento(segmento, profondita)
                if trovato:
                    return trovato
                segmento = []
            else:
                segmento.append(t)
    return None


def _analizza_segmento(segmento: list[str], profondita: int) -> str | None:
    i = 0
    while i < len(segmento):
        token = segmento[i]
        if _ASSEGNAZIONE.match(token) or token.lower() in _PAROLE_DA_SALTARE:
            i += 1
        elif token.startswith("-") and i > 0:  # opzioni di un prefisso come sudo -u x
            i += 1
        else:
            break
    if i >= len(segmento):
        return None
    programma = _nome_programma(segmento[i])
    if programma in ("git", "git.exe"):
        return _analizza_git(segmento[i + 1:])
    if programma in _SHELL:
        resto = segmento[i + 1:]
        for indice, token in enumerate(resto):
            if token.lower() in _OPZIONI_COMANDO_SHELL and indice + 1 < len(resto):
                return operazione_da_confermare(" ".join(resto[indice + 1:]), profondita + 1)
    return None


def _motivo(operazione: str) -> str:
    return (f"ai-dev-framework: 'git {operazione}' richiede l'ok esplicito dell'utente "
            "(AGENTS.md, sezione Commit).")


def risposta_per_evento(evento: dict) -> dict | None:
    """Costruisce la risposta per il tool che ha generato l'evento, o None se non serve."""
    if isinstance(evento.get("toolCall"), dict):  # Antigravity
        argomenti = evento["toolCall"].get("args") or {}
        comando = argomenti.get("CommandLine") or argomenti.get("commandLine") or argomenti.get("command") or ""
        operazione = operazione_da_confermare(str(comando))
        if operazione:
            return {"decision": "force_ask", "reason": _motivo(operazione)}
        return None
    if "tool_name" in evento:  # Claude Code
        comando = (evento.get("tool_input") or {}).get("command") or ""
        operazione = operazione_da_confermare(str(comando))
        if operazione:
            return {"hookSpecificOutput": {"hookEventName": "PreToolUse",
                                           "permissionDecision": "ask",
                                           "permissionDecisionReason": _motivo(operazione)}}
        return None
    return None


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description="Hook di conferma per i comandi git degli agenti.")
    parser.add_argument("--prova", metavar="COMANDO", help="analizza un comando e stampa l'esito")
    args = parser.parse_args(argv)

    if args.prova is not None:
        operazione = operazione_da_confermare(args.prova)
        print(f"chiedi conferma: git {operazione}" if operazione else "nessuna conferma richiesta")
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
