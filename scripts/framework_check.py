#!/usr/bin/env python3
"""framework_check.py — verifica che l'installazione di ai-dev-framework nel progetto sia coerente.

Parte di ai-dev-framework: non modificarlo nel progetto, si aggiorna con il kit.

Controlla manifesto, blocco framework di AGENTS.md, regole per percorso, hook di conferma per
git, guardia dei test, configurazione di pytest e integrità degli script del framework.

Uso:
    python scripts/framework_check.py [--root .] [--json]

Codice di uscita: 0 senza errori (gli avvisi non bloccano), 1 con almeno un errore.
"""

from __future__ import annotations

import argparse
import configparser
import hashlib
import importlib.util
import json
import re
import subprocess
import sys
from dataclasses import asdict, dataclass
from pathlib import Path

if hasattr(sys.stdout, "reconfigure"):
    sys.stdout.reconfigure(encoding="utf-8", errors="replace")

MANIFESTO = ".ai-dev-framework.json"
TOOL_SUPPORTATI = ("antigravity", "claude-code")
CARTELLE_REGOLE = {"antigravity": ".agents/rules", "claude-code": ".claude/rules"}
TRIGGER_ANTIGRAVITY = {"always_on", "model_decision", "glob", "manual"}
LIMITE_AGENTS_RIGHE = 150
LIMITE_REGOLA_ANTIGRAVITY_BYTE = 24_000
FINE_MARKDOWN = "<!-- framework:fine -->"
FINE_PYTHON = "# framework:fine"
_INIZIO = re.compile(r"^(?:<!--|#) framework:inizio(?: v(?P<versione>[0-9][\w.\-]*))?(?: -->)?[ \t]*$", re.M)
_SEGNAPOSTO = re.compile(r"<<[^<>\n]+>>|\{\{[A-Z_]+\}\}")


# --- funzioni condivise con install.py ------------------------------------------------------

def normalizza(testo: str) -> str:
    """Testo con fine riga LF: le impronte non cambiano con core.autocrlf."""
    return testo.replace("\r\n", "\n")


def impronta(testo: str) -> str:
    return hashlib.sha256(normalizza(testo).encode("utf-8")).hexdigest()


def trova_blocco(testo: str) -> tuple[int, int, str | None] | None:
    """Posizione (inizio, fine) e versione del blocco framework, o None se manca."""
    inizio = _INIZIO.search(testo)
    if not inizio:
        return None
    fine_marker = FINE_MARKDOWN if inizio.group(0).startswith("<!--") else FINE_PYTHON
    fine = testo.find(fine_marker, inizio.end())
    if fine < 0:
        return None
    return inizio.start(), fine + len(fine_marker), inizio.group("versione")


def leggi_frontmatter(testo: str) -> tuple[dict[str, object], str] | None:
    """Frontmatter YAML semplice (chiave: valore, liste con '- ') e corpo; None se manca."""
    testo = normalizza(testo)
    if not testo.startswith("---\n"):
        return None
    fine = testo.find("\n---\n", 4)
    if fine < 0:
        return None
    dati: dict[str, object] = {}
    chiave_lista = None
    for riga in testo[4:fine].splitlines():
        if not riga.strip() or riga.lstrip().startswith("#"):
            continue
        if riga.lstrip().startswith("- ") and chiave_lista:
            dati.setdefault(chiave_lista, [])
            dati[chiave_lista].append(riga.strip()[2:].strip().strip("\"'"))  # type: ignore[union-attr]
            continue
        chiave, _, valore = riga.partition(":")
        valore = valore.strip().strip("\"'")
        chiave_lista = chiave.strip() if not valore else None
        dati[chiave.strip()] = valore if valore else []
    return dati, testo[fine + 5:]


def converti_regola(testo: str, tool: str, versione: str) -> str:
    """Dalla regola del kit (frontmatter neutro `applica_a`) al formato del tool."""
    letto = leggi_frontmatter(testo)
    if letto is None:
        raise ValueError("regola del kit senza frontmatter")
    dati, corpo = letto
    percorsi = list(dati.get("applica_a") or [])
    if not percorsi:
        raise ValueError("regola del kit senza applica_a")
    nota = f"<!-- ai-dev-framework v{versione}: generato dal kit, non modificarlo. Regole del progetto in file separati. -->\n"
    if tool == "antigravity":
        intestazione = f'---\ntrigger: glob\nglobs: "{", ".join(percorsi)}"\n---\n'
    elif tool == "claude-code":
        intestazione = "---\npaths:\n" + "".join(f'  - "{p}"\n' for p in percorsi) + "---\n"
    else:
        raise ValueError(f"tool non supportato: {tool}")
    return intestazione + nota + corpo


def carica_manifesto(root: Path) -> dict:
    return json.loads((root / MANIFESTO).read_text(encoding="utf-8"))


def cerca_xfail_strict(root: Path) -> tuple[str | None, bool | None]:
    """File di configurazione di pytest in uso (precedenza di pytest) e valore di xfail_strict."""
    import tomllib

    for nome, sezione in (("pytest.ini", "pytest"), ("pyproject.toml", None),
                          ("tox.ini", "pytest"), ("setup.cfg", "tool:pytest")):
        file = root / nome
        if not file.is_file():
            continue
        if nome == "pyproject.toml":
            try:
                dati = tomllib.loads(file.read_text(encoding="utf-8"))
            except tomllib.TOMLDecodeError:
                return nome, None
            opzioni = dati.get("tool", {}).get("pytest", {}).get("ini_options")
            if opzioni is None:
                continue
            return nome, str(opzioni.get("xfail_strict", "")).lower() == "true"
        parser = configparser.ConfigParser()
        try:
            parser.read(file, encoding="utf-8")
        except configparser.Error:
            return nome, None
        if parser.has_section(sezione) or nome == "pytest.ini":
            valore = parser.get(sezione, "xfail_strict", fallback="") if parser.has_section(sezione) else ""
            return nome, valore.strip().lower() == "true"
    return None, None


# --- controlli -------------------------------------------------------------------------------

@dataclass
class Esito:
    livello: str  # ERRORE, AVVISO, OK
    codice: str
    messaggio: str
    file: str = ""


class Verifica:
    def __init__(self, root: Path):
        self.root = root
        self.esiti: list[Esito] = []

    def errore(self, codice: str, messaggio: str, file: str = "") -> None:
        self.esiti.append(Esito("ERRORE", codice, messaggio, file))

    def avviso(self, codice: str, messaggio: str, file: str = "") -> None:
        self.esiti.append(Esito("AVVISO", codice, messaggio, file))

    def ok(self, codice: str, messaggio: str, file: str = "") -> None:
        self.esiti.append(Esito("OK", codice, messaggio, file))

    def esegui(self) -> list[Esito]:
        try:
            manifesto = carica_manifesto(self.root)
        except FileNotFoundError:
            self.errore("MANIFESTO_ASSENTE", f"manca {MANIFESTO}: il framework non risulta installato", MANIFESTO)
            return self.esiti
        except json.JSONDecodeError as errore:
            self.errore("MANIFESTO_NON_VALIDO", f"JSON non valido: {errore}", MANIFESTO)
            return self.esiti
        if not self._controlla_manifesto(manifesto):
            return self.esiti
        impronte = manifesto.get("installazione", {}).get("impronte", {})
        self._controlla_agents(manifesto, impronte)
        self._controlla_istruzioni_tool(manifesto)
        self._controlla_regole(manifesto, impronte)
        self._controlla_hook(manifesto)
        self._controlla_guardia(manifesto, impronte)
        self._controlla_pytest(manifesto)
        self._controlla_script(manifesto, impronte)
        self._controlla_segreti()
        self._controlla_residui()
        return self.esiti

    def _controlla_manifesto(self, manifesto: dict) -> bool:
        mancanti = [k for k in ("versione_framework", "tool", "percorsi_protetti") if k not in manifesto]
        if mancanti:
            self.errore("MANIFESTO_INCOMPLETO", f"chiavi mancanti: {', '.join(mancanti)}", MANIFESTO)
            return False
        sconosciuti = [t for t in manifesto["tool"] if t not in TOOL_SUPPORTATI]
        if not manifesto["tool"] or sconosciuti:
            self.errore("TOOL_NON_VALIDI", f"tool ammessi: {', '.join(TOOL_SUPPORTATI)}", MANIFESTO)
            return False
        self.ok("MANIFESTO", f"versione {manifesto['versione_framework']}, tool: {', '.join(manifesto['tool'])}", MANIFESTO)
        return True

    def _controlla_agents(self, manifesto: dict, impronte: dict) -> None:
        file = self.root / "AGENTS.md"
        if not file.is_file():
            self.errore("AGENTS_ASSENTE", "manca AGENTS.md", "AGENTS.md")
            return
        testo = normalizza(file.read_text(encoding="utf-8"))
        blocco = trova_blocco(testo)
        if blocco is None:
            self.errore("BLOCCO_ASSENTE", "AGENTS.md non contiene il blocco framework (marcatori framework:inizio/fine)", "AGENTS.md")
        else:
            inizio, fine, versione = blocco
            if versione != manifesto["versione_framework"]:
                self.errore("VERSIONE_BLOCCO", f"blocco framework v{versione}, manifesto v{manifesto['versione_framework']}", "AGENTS.md")
            atteso = impronte.get("AGENTS.md#framework")
            if atteso and impronta(testo[inizio:fine]) != atteso:
                self.avviso("BLOCCO_MODIFICATO", "il blocco framework è stato modificato a mano: all'aggiornamento le modifiche si perdono; "
                            "sposta le regole del progetto nelle sezioni sopra il blocco", "AGENTS.md")
        for numero, riga in enumerate(testo.splitlines(), start=1):
            if _SEGNAPOSTO.search(riga):
                self.errore("SEGNAPOSTO", f"riga {numero}: segnaposto da compilare: {riga.strip()[:80]}", "AGENTS.md")
        righe = len(testo.splitlines())
        if righe > LIMITE_AGENTS_RIGHE:
            self.avviso("AGENTS_LUNGO", f"{righe} righe (limite consigliato {LIMITE_AGENTS_RIGHE}): sposta i dettagli in docs/ o in regole per percorso", "AGENTS.md")
        elif blocco is not None:
            self.ok("AGENTS", f"{righe} righe, blocco framework presente")

    def _controlla_istruzioni_tool(self, manifesto: dict) -> None:
        if "claude-code" in manifesto["tool"]:
            presenti = [n for n in ("CLAUDE.md", ".claude/CLAUDE.md", "CLAUDE.local.md") if (self.root / n).is_file()]
            importa = any(re.search(r"(?m)^\s*@AGENTS\.md\b|(?<![`\w])@AGENTS\.md\b",
                                    (self.root / n).read_text(encoding="utf-8")) for n in presenti)
            if presenti and not importa:
                self.errore("CLAUDE_SENZA_AGENTS", f"con {', '.join(presenti)} Claude Code non legge AGENTS.md: "
                            "aggiungi la riga @AGENTS.md in testa a CLAUDE.md", presenti[0])
        if "antigravity" in manifesto["tool"] and (self.root / "GEMINI.md").is_file():
            self.avviso("GEMINI_PRESENTE", "Antigravity carica sia GEMINI.md sia AGENTS.md: togli da GEMINI.md ciò che "
                        "ripete AGENTS.md, o cancellalo se rimanda soltanto ad AGENTS.md", "GEMINI.md")

    def _controlla_regole(self, manifesto: dict, impronte: dict) -> None:
        for tool in manifesto["tool"]:
            cartella = CARTELLE_REGOLE[tool]
            gestite = [k for k in impronte if k.startswith(cartella + "/")]
            for chiave in gestite:
                file = self.root / chiave
                if not file.is_file():
                    self.errore("REGOLA_MANCANTE", "regola del framework mancante", chiave)
                elif impronta(file.read_text(encoding="utf-8")) != impronte[chiave]:
                    self.avviso("REGOLA_MODIFICATA", "regola del framework modificata a mano: si perde all'aggiornamento", chiave)
            if gestite:
                self.ok("REGOLE", f"{len(gestite)} regole del framework in {cartella}")
        cartella = self.root / CARTELLE_REGOLE["antigravity"]
        for file in sorted(cartella.glob("*.md")) if cartella.is_dir() else []:
            relativo = file.relative_to(self.root).as_posix()
            if file.stat().st_size > LIMITE_REGOLA_ANTIGRAVITY_BYTE:
                self.errore("REGOLA_TROPPO_GRANDE", "oltre 24.000 byte: Antigravity non la carica", relativo)
            letto = leggi_frontmatter(file.read_text(encoding="utf-8"))
            trigger = letto[0].get("trigger") if letto else None
            if trigger not in TRIGGER_ANTIGRAVITY:
                self.errore("TRIGGER_NON_VALIDO", f"trigger '{trigger}' non valido: Antigravity scarta la regola senza avvisare "
                            f"(ammessi: {', '.join(sorted(TRIGGER_ANTIGRAVITY))})", relativo)
            elif trigger == "glob" and not letto[0].get("globs"):
                self.errore("GLOBS_MANCANTI", "trigger glob senza globs", relativo)
            elif trigger == "model_decision" and not letto[0].get("description"):
                self.errore("DESCRIZIONE_MANCANTE", "trigger model_decision senza description", relativo)

    def _controlla_hook(self, manifesto: dict) -> None:
        if "antigravity" in manifesto["tool"]:
            file = self.root / ".agents" / "hooks.json"
            try:
                hook = json.loads(file.read_text(encoding="utf-8"))
            except (FileNotFoundError, json.JSONDecodeError):
                hook = None
            if not hook or not _contiene_git_gate(hook, "run_command"):
                self.errore("HOOK_ANTIGRAVITY", "manca l'hook PreToolUse con git_gate.py su run_command", ".agents/hooks.json")
            else:
                self.ok("HOOK_ANTIGRAVITY", "conferma prima dei comandi git attiva", ".agents/hooks.json")
        if "claude-code" in manifesto["tool"]:
            file = self.root / ".claude" / "settings.json"
            try:
                impostazioni = json.loads(file.read_text(encoding="utf-8"))
            except (FileNotFoundError, json.JSONDecodeError):
                impostazioni = {}
            if not _contiene_git_gate(impostazioni.get("hooks", {}), "Bash"):
                self.errore("HOOK_CLAUDE", "manca l'hook PreToolUse con git_gate.py su Bash", ".claude/settings.json")
            chiedi = " ".join(impostazioni.get("permissions", {}).get("ask", []))
            if "git commit" not in chiedi or "git push" not in chiedi:
                self.errore("ASK_CLAUDE", "mancano le regole ask per git commit e git push", ".claude/settings.json")
            for nome in (".claude/settings.json", ".claude/settings.local.json"):
                try:
                    consentiti = json.loads((self.root / nome).read_text(encoding="utf-8")).get("permissions", {}).get("allow", [])
                except (FileNotFoundError, json.JSONDecodeError):
                    continue
                for regola in consentiti:
                    if re.search(r"git (commit|push)|^Bash\(\*?\)$|^Bash$", regola):
                        self.avviso("ALLOW_GIT", f"la regola allow '{regola}' fa saltare la richiesta di conferma", nome)
            if not any(e.codice in ("HOOK_CLAUDE", "ASK_CLAUDE") for e in self.esiti):
                self.ok("HOOK_CLAUDE", "conferma prima dei comandi git attiva", ".claude/settings.json")

    def _controlla_guardia(self, manifesto: dict, impronte: dict) -> None:
        cartella_test = manifesto.get("cartella_test", "tests")
        conftest = self.root / cartella_test / "conftest.py"
        chiave = f"{cartella_test}/conftest.py#framework"
        if not conftest.is_file() or trova_blocco(normalizza(conftest.read_text(encoding="utf-8"))) is None:
            self.errore("GUARDIA_ASSENTE", "manca il blocco framework in conftest.py: i test possono scrivere sui dati reali",
                        f"{cartella_test}/conftest.py")
        else:
            testo = normalizza(conftest.read_text(encoding="utf-8"))
            inizio, fine, _ = trova_blocco(testo)  # type: ignore[misc]
            if impronte.get(chiave) and impronta(testo[inizio:fine]) != impronte[chiave]:
                self.avviso("GUARDIA_MODIFICATA", "blocco della guardia modificato a mano", f"{cartella_test}/conftest.py")
            else:
                self.ok("GUARDIA", "guardia dei dati presente", f"{cartella_test}/conftest.py")
        protetti = manifesto.get("percorsi_protetti", [])
        if not protetti:
            self.avviso("NESSUN_PERCORSO_PROTETTO", "percorsi_protetti è vuoto: la guardia non protegge nulla", MANIFESTO)
        for percorso in protetti:
            if not (self.root / percorso).exists():
                self.avviso("PERCORSO_PROTETTO_ASSENTE", f"'{percorso}' non esiste (va bene se verrà creato)", MANIFESTO)

    def _controlla_pytest(self, manifesto: dict) -> None:
        file, valore = cerca_xfail_strict(self.root)
        if file is None:
            if (self.root / manifesto.get("cartella_test", "tests")).is_dir():
                self.avviso("XFAIL_STRICT", "nessuna configurazione di pytest: aggiungi xfail_strict = true")
        elif valore is None:
            self.errore("CONFIG_PYTEST", "configurazione di pytest non leggibile", file)
        elif not valore:
            self.errore("XFAIL_STRICT", "xfail_strict non è true: un test xfail che passa non verrebbe segnalato", file)
        else:
            self.ok("XFAIL_STRICT", "xfail_strict = true", file)

    def _controlla_script(self, manifesto: dict, impronte: dict) -> None:
        cartella = manifesto.get("cartella_script", "scripts")
        gestiti = sorted(k for k in impronte if k.startswith(cartella + "/") and k.endswith(".py"))
        hub = manifesto.get("hub") or "l'hub del framework"
        problemi = 0
        for chiave in gestiti:
            file = self.root / chiave
            if not file.is_file():
                problemi += 1
                self.errore("SCRIPT_MANCANTE", f"chiedi all'utente di copiarlo da {hub}; non ricrearlo", chiave)
            elif impronta(file.read_text(encoding="utf-8")) != impronte[chiave]:
                problemi += 1
                self.errore("SCRIPT_MODIFICATO", "gli script del framework non si modificano nel progetto: ripristina la versione "
                            "installata e segnala il problema nell'hub", chiave)
        if gestiti and not problemi:
            self.ok("SCRIPT", f"{len(gestiti)} script del framework integri")
        gate = self.root / cartella / "git_gate.py"
        if gate.is_file():
            try:
                specifica = importlib.util.spec_from_file_location("_fw_git_gate", gate)
                modulo = importlib.util.module_from_spec(specifica)  # type: ignore[arg-type]
                specifica.loader.exec_module(modulo)  # type: ignore[union-attr]
                casi = {"git -C . commit -m x": "commit", "cd a && git push": "push", "git status": None}
                sbagliati = [c for c, atteso in casi.items() if modulo.operazione_da_confermare(c) != atteso]
            except Exception as errore:  # noqa: BLE001 - qualunque errore rende il controllo inaffidabile
                sbagliati = [f"errore: {errore}"]
            if sbagliati:
                self.errore("GIT_GATE", f"git_gate.py non riconosce: {', '.join(sbagliati)}", gate.relative_to(self.root).as_posix())

    def _controlla_segreti(self) -> None:
        for nome in (".env", ".env.local"):
            if not (self.root / nome).is_file():
                continue
            try:
                ignorato = subprocess.run(["git", "check-ignore", "-q", nome], cwd=self.root,
                                          capture_output=True).returncode == 0
            except FileNotFoundError:
                continue
            if not ignorato:
                self.errore("SEGRETO_NON_IGNORATO", f"{nome} non è in .gitignore: rischia di finire in un commit", nome)

    def _controlla_residui(self) -> None:
        if (self.root / "ai-dev-kit").is_dir():
            self.avviso("KIT_PRESENTE", "ai-dev-kit/ è ancora nel progetto: a installazione finita va cancellato", "ai-dev-kit/")
        if (self.root / "AI-DEV-FRAMEWORK-GUIDE.md").is_file():
            self.avviso("RESIDUO_V1", "guida del framework v1 ancora presente: con la v2 non serve più", "AI-DEV-FRAMEWORK-GUIDE.md")
        if (self.root / "docs" / "CONTEXT.md").is_file():
            self.avviso("RESIDUO_V1", "in v2 stato e attività stanno in docs/ROADMAP.md e i vincoli in AGENTS.md", "docs/CONTEXT.md")


def _contiene_git_gate(configurazione: object, tool: str) -> bool:
    """Cerca un hook PreToolUse che esegue git_gate.py su un matcher che include il tool."""
    if isinstance(configurazione, dict):
        for chiave, valore in configurazione.items():
            if chiave == "PreToolUse" and isinstance(valore, list):
                for gruppo in valore:
                    matcher = str(gruppo.get("matcher", "")) if isinstance(gruppo, dict) else ""
                    comandi = json.dumps(gruppo.get("hooks", [])) if isinstance(gruppo, dict) else ""
                    if "git_gate.py" in comandi and (matcher in ("", "*") or re.search(matcher, tool)):
                        return True
            elif _contiene_git_gate(valore, tool):
                return True
    return False


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description="Verifica l'installazione di ai-dev-framework nel progetto.")
    parser.add_argument("--root", type=Path, default=Path("."), help="root del progetto (default: .)")
    parser.add_argument("--json", action="store_true", help="output in JSON")
    args = parser.parse_args(argv)

    esiti = Verifica(args.root.resolve()).esegui()
    errori = [e for e in esiti if e.livello == "ERRORE"]
    if args.json:
        print(json.dumps({"esito": "ok" if not errori else "errore", "esiti": [asdict(e) for e in esiti]},
                         ensure_ascii=False, indent=2))
    else:
        for livello in ("ERRORE", "AVVISO", "OK"):
            for e in (x for x in esiti if x.livello == livello):
                dove = f" [{e.file}]" if e.file else ""
                print(f"{livello:<6} {e.codice}{dove}: {e.messaggio}")
        avvisi = sum(1 for e in esiti if e.livello == "AVVISO")
        print(f"\nframework_check: {len(errori)} errori, {avvisi} avvisi")
    return 1 if errori else 0


if __name__ == "__main__":
    sys.exit(main())
