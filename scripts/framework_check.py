#!/usr/bin/env python3
"""framework_check.py — verifica che l'installazione di ai-dev-framework nel progetto sia coerente.

Parte di ai-dev-framework: non modificarlo nel progetto, si aggiorna con il kit.

Controlla manifesto, blocco framework di AGENTS.md, regole per percorso, hook di conferma per
git, guardia dei test (o struttura e manifest dati per il profilo research), configurazione di
pytest e integrità degli script del framework.

Uso:
    python scripts/framework_check.py [--root .] [--json] [--solo-roadmap]

Codice di uscita: 0 senza errori (gli avvisi non bloccano), 1 con almeno un errore.
"""

from __future__ import annotations

import argparse
import configparser
import datetime as dt
import hashlib
import importlib.util
import json
import re
import subprocess
import sys
import tomllib
from dataclasses import asdict, dataclass
from pathlib import Path

if hasattr(sys.stdout, "reconfigure"):
    sys.stdout.reconfigure(encoding="utf-8", errors="replace")

MANIFESTO = ".ai-dev-framework.json"
TOOL_SUPPORTATI = ("antigravity", "claude-code")
FLAVOR_SUPPORTATI = ("software", "research")
OPERATIVITA_SUPPORTATE = ("guidata-didattica", "standard", "autonoma")
VERBOSITA_SUPPORTATE = ("compatta", "standard")
SPIEGAZIONI_SUPPORTATE = ("standard", "approfondite")
PROFILO_DEFAULT_PER_FLAVOR = {
    "software": {"operativita": "standard", "verbosita": "standard", "spiegazioni": "standard"},
    "research": {"operativita": "guidata-didattica", "verbosita": "standard", "spiegazioni": "approfondite"},
}
CARTELLE_RESEARCH = (
    "paper", "notes", "inbox", "report", "src",
    "data/raw", "data/processed", "output/figures", "output/tables", "docs",
)
MANIFESTO_RAW = "data/raw_manifest.json"
CARTELLE_REGOLE = {"antigravity": ".agents/rules", "claude-code": ".claude/rules"}
CARTELLE_SKILL = {"antigravity": ".agents/skills", "claude-code": ".claude/skills"}
TRIGGER_ANTIGRAVITY = {"always_on", "model_decision", "glob", "manual"}
LIMITE_AGENTS_RIGHE = 150
LIMITE_REGOLA_ANTIGRAVITY_BYTE = 24_000
LIMITE_ROADMAP_IN_CORSO = 3
LIMITE_ROADMAP_COMPLETATO = 10
REGISTRO_LIBRERIE = "docs/LIBRERIE.md"
_PEP503_RE = re.compile(r"[-_.]+")
_INDICE_LIBRERIE_RE = re.compile(r"<!--\s*librerie-indice:\s*(\{.*?\})\s*-->")
_REQ_NOME_RE = re.compile(r"^\s*([A-Za-z0-9][A-Za-z0-9._-]*)")
FINE_MARKDOWN = "<!-- framework:fine -->"
FINE_PYTHON = "# framework:fine"
_INIZIO = re.compile(r"^(?:<!--|#) framework:inizio(?: v(?P<versione>[0-9][\w.\-]*))?(?: -->)?[ \t]*$", re.M)
_SEGNAPOSTO = re.compile(r"<<[^<>\n]+>>|\{\{[A-Z_]+\}\}")
_H2_SEZIONE = re.compile(r"^##\s+(.+?)\s*$")
_TASK_TOP = re.compile(r"^- \[([ xX])\]\s+(.*)$")
_TASK_ID = re.compile(r"^(?:\*\*|`|\[)?(T\d+)(?:\*\*|`|\])?(?:\s*(?:—|–|-|:)\s*|\s+)")
_DIPENDE_DA = re.compile(r"(?i)\bdipende da\s*:\s*([^\n.]*)")
_TOKEN_ID = re.compile(r"\bT\d+\b")
_BULLET_TOP = re.compile(r"^- (?:\[[ xX]\]\s+)?\S")
_CL_NON_RIL = re.compile(r"^##\s+\[?(?:non rilasciato|unreleased)\]?(?:\s|$)", re.I)
_CL_VER = re.compile(r"^##\s+\[?v?(\d+\.\d+\.\d+(?:[-+][\w.]+)?)\]?(?:\s|$)")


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


def converti_regola(testo: str, tool: str, versione: str, percorsi_extra: list[str] | None = None) -> str:
    """Dalla regola del kit (frontmatter neutro `applica_a`) al formato del tool."""
    letto = leggi_frontmatter(testo)
    if letto is None:
        raise ValueError("regola del kit senza frontmatter")
    dati, corpo = letto
    percorsi = list(dati.get("applica_a") or [])
    for extra in percorsi_extra or []:
        if extra and extra not in percorsi:
            percorsi.append(extra)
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
        flavor = manifesto.get("flavor", "software")
        impronte = manifesto.get("installazione", {}).get("impronte", {})
        self._controlla_agents(manifesto, impronte)
        self._controlla_istruzioni_tool(manifesto)
        self._controlla_regole(manifesto, impronte)
        self._controlla_skill(manifesto, impronte)
        self._controlla_hook(manifesto)
        if flavor == "research":
            self._controlla_research(manifesto)
        else:
            self._controlla_librerie(manifesto, impronte)
            self._controlla_guardia(manifesto, impronte)
            self._controlla_pytest(manifesto)
            self._controlla_changelog(manifesto)
            self._controlla_roadmap()
        self._controlla_script(manifesto, impronte)
        self._controlla_deroghe_dimensione(manifesto)
        self._controlla_segreti()
        self._controlla_residui()
        return self.esiti

    def esegui_solo_roadmap(self) -> list[Esito]:
        """Controlla solo la struttura di docs/ROADMAP.md senza richiedere il manifesto."""
        rel = "docs/ROADMAP.md"
        if not (self.root / rel).is_file():
            self.avviso("ROADMAP_ASSENTE", f"manca {rel}", rel)
            return self.esiti
        self._controlla_roadmap()
        if not self.esiti:
            self.ok("ROADMAP", "struttura valida", rel)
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
        flavor = manifesto.get("flavor", "software")
        if flavor not in FLAVOR_SUPPORTATI:
            self.errore("FLAVOR_NON_VALIDO", f"flavor ammessi: {', '.join(FLAVOR_SUPPORTATI)}", MANIFESTO)
            return False
        if not self._controlla_profilo_manifesto(manifesto):
            return False
        if not self._controlla_ui_manifesto(manifesto):
            return False
        pubblico = manifesto.get("progetto_pubblico")
        if pubblico is not None and not isinstance(pubblico, bool):
            self.errore("PROGETTO_PUBBLICO_NON_VALIDO", "'progetto_pubblico' nel manifesto deve essere un booleano", MANIFESTO)
            return False
        ds = manifesto.get("design_system")
        if ds is not None and not isinstance(ds, bool):
            self.errore("DESIGN_SYSTEM_CONFIG_NON_VALIDA", "'design_system' nel manifesto deve essere un booleano", MANIFESTO)
            return False
        self.ok("MANIFESTO", f"versione {manifesto['versione_framework']}, profilo: {flavor}, tool: {', '.join(manifesto['tool'])}", MANIFESTO)
        return True

    def _controlla_ui_manifesto(self, manifesto: dict) -> bool:
        """Valida i campi opzionali verifica_ui/percorsi_ui e logging/percorsi_logging nel manifesto."""
        for flag, percorsi_k, codice in (
            ("verifica_ui", "percorsi_ui", "UI_CONFIG_NON_VALIDA"),
            ("logging", "percorsi_logging", "LOGGING_CONFIG_NON_VALIDA"),
        ):
            valore = manifesto.get(flag)
            if valore is not None and not isinstance(valore, bool):
                self.errore(codice, f"'{flag}' nel manifesto deve essere un booleano", MANIFESTO)
                return False
            percorsi = manifesto.get(percorsi_k)
            if percorsi is not None and (
                not isinstance(percorsi, list) or not all(isinstance(p, str) and p.strip() for p in percorsi)
            ):
                self.errore(codice, f"'{percorsi_k}' nel manifesto deve essere una lista di percorsi non vuoti", MANIFESTO)
                return False
        return True

    def _controlla_profilo_manifesto(self, manifesto: dict) -> bool:
        """Valida gli assi del profilo di interazione se presenti nel manifesto."""
        profilo = manifesto.get("profilo")
        if profilo is None:
            return True
        if not isinstance(profilo, dict):
            self.errore("PROFILO_NON_VALIDO", "'profilo' nel manifesto deve essere un oggetto JSON", MANIFESTO)
            return False
        regole = (
            ("operativita", OPERATIVITA_SUPPORTATE),
            ("verbosita", VERBOSITA_SUPPORTATE),
            ("spiegazioni", SPIEGAZIONI_SUPPORTATE),
        )
        errori = [
            f"{chiave}='{profilo.get(chiave)}' (ammessi: {', '.join(ammessi)})"
            for chiave, ammessi in regole
            if profilo.get(chiave) not in ammessi
        ]
        if errori:
            self.errore("PROFILO_NON_VALIDO", f"valori non validi in 'profilo': {'; '.join(errori)}", MANIFESTO)
            return False
        return True

    def _controlla_research(self, manifesto: dict) -> None:
        mancanti = [d for d in CARTELLE_RESEARCH if not (self.root / d).is_dir()]
        if mancanti:
            self.errore("CARTELLA_RESEARCH_MANCANTE", f"cartelle del profilo research mancanti: {', '.join(mancanti)}")
        else:
            self.ok("STRUTTURA_RESEARCH", f"{len(CARTELLE_RESEARCH)} cartelle del profilo research presenti")
        cartella_script = manifesto.get("cartella_script", "scripts")
        script_dati = self.root / cartella_script / "data_check.py"
        if not script_dati.is_file():
            return
        try:
            spec = importlib.util.spec_from_file_location("_fw_data_check", script_dati)
            modulo = importlib.util.module_from_spec(spec)  # type: ignore[arg-type]
            sys.modules["_fw_data_check"] = modulo
            spec.loader.exec_module(modulo)  # type: ignore[union-attr]
            esiti_dati = modulo.verifica_manifesto(self.root)
            for e in esiti_dati:
                if e.livello == "ERRORE":
                    self.errore(e.codice, e.messaggio, e.file)
                elif e.livello == "AVVISO":
                    self.avviso(e.codice, e.messaggio, e.file)
                else:
                    self.ok(e.codice, e.messaggio, e.file)
        except Exception as err:  # noqa: BLE001
            self.errore("DATA_CHECK", f"errore durante verifica data_check.py: {err}", MANIFESTO_RAW)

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

    def _controlla_skill(self, manifesto: dict, impronte: dict) -> None:
        for tool in manifesto["tool"]:
            cartella = CARTELLE_SKILL[tool]
            gestite = sorted(k for k in impronte if k.startswith(cartella + "/"))
            for chiave in gestite:
                file = self.root / chiave
                if not file.is_file():
                    self.errore("SKILL_MANCANTE", "skill del framework mancante: ripristinala con install.py --applica", chiave)
                elif impronta(file.read_text(encoding="utf-8")) != impronte[chiave]:
                    self.avviso("SKILL_MODIFICATA", "skill del framework modificata a mano: si perde all'aggiornamento", chiave)
            if gestite:
                self.ok("SKILL", f"{len(gestite)} skill del framework in {cartella}")

    def _controlla_hook(self, manifesto: dict) -> None:
        if "antigravity" in manifesto["tool"]:
            file = self.root / ".agents" / "hooks.json"
            try:
                hook = json.loads(file.read_text(encoding="utf-8"))
            except (FileNotFoundError, json.JSONDecodeError):
                hook = None
            if not hook or not all(_contiene_git_gate(hook, t, percorso="../scripts/git_gate.py") for t in ("run_command", "read_file")):
                self.errore("HOOK_ANTIGRAVITY", "manca l'hook PreToolUse con ../scripts/git_gate.py su run_command e read_file", ".agents/hooks.json")
            else:
                self.ok("HOOK_ANTIGRAVITY", "hook git e blocco file sensibili attivi", ".agents/hooks.json")
        if "claude-code" in manifesto["tool"]:
            file = self.root / ".claude" / "settings.json"
            try:
                impostazioni = json.loads(file.read_text(encoding="utf-8"))
            except (FileNotFoundError, json.JSONDecodeError):
                impostazioni = {}
            if not all(_contiene_git_gate(impostazioni.get("hooks", {}), t) for t in ("Bash", "Read")):
                self.errore("HOOK_CLAUDE", "manca l'hook PreToolUse con git_gate.py su Bash e Read", ".claude/settings.json")
            chiedi = " ".join(impostazioni.get("permissions", {}).get("ask", []))
            if "git commit" not in chiedi or "git push" not in chiedi:
                self.errore("ASK_CLAUDE", "mancano le regole ask per git commit e git push", ".claude/settings.json")
            if manifesto.get("flavor") == "research":
                nega = " ".join(impostazioni.get("permissions", {}).get("deny", []))
                if "data/raw" not in nega:
                    self.errore("DENY_CLAUDE_RAW", "mancano le regole deny per data/raw/**", ".claude/settings.json")
            for nome in (".claude/settings.json", ".claude/settings.local.json"):
                try:
                    consentiti = json.loads((self.root / nome).read_text(encoding="utf-8")).get("permissions", {}).get("allow", [])
                except (FileNotFoundError, json.JSONDecodeError):
                    continue
                for regola in consentiti:
                    if re.search(r"git (commit|push)|^Bash\(\*?\)$|^Bash$", regola):
                        self.avviso("ALLOW_GIT", f"la regola allow '{regola}' fa saltare la richiesta di conferma", nome)
            if not any(e.codice in ("HOOK_CLAUDE", "ASK_CLAUDE", "DENY_CLAUDE_RAW") for e in self.esiti):
                self.ok("HOOK_CLAUDE", "conferma prima dei comandi git attiva", ".claude/settings.json")

    def _controlla_librerie(self, manifesto: dict, impronte: dict) -> None:
        lib_file = self.root / REGISTRO_LIBRERIE
        attesa = impronte.get(REGISTRO_LIBRERIE)
        if attesa and not lib_file.is_file():
            self.errore("LIBRERIE_ASSENTI", f"manca {REGISTRO_LIBRERIE}: ripristinalo con install.py --applica", REGISTRO_LIBRERIE)
        elif attesa and impronta(lib_file.read_text(encoding="utf-8")) != attesa:
            self.avviso("LIBRERIE_MODIFICATE", f"{REGISTRO_LIBRERIE} è generato dal kit: registra le eccezioni nel manifesto", REGISTRO_LIBRERIE)
        indice = _leggi_indice_librerie(self.root)
        eccezioni = self._valida_eccezioni_librerie(manifesto, indice or {})
        if indice is None:
            return
        visti: set[tuple[str, str]] = set()
        for nome, ambito, sorgente in _raccogli_dipendenze_progetto(self.root):
            if (nome, ambito) in visti:
                continue
            visti.add((nome, ambito))
            if nome in indice:
                if indice[nome] == "sviluppo" and ambito == "runtime":
                    self.avviso("DIPENDENZA_AMBITO_ERRATO", f"'{nome}' in {sorgente} è di sviluppo ma è dichiarata come runtime", sorgente)
            elif nome not in eccezioni:
                self.avviso("DIPENDENZA_FUORI_REGISTRO", f"'{nome}' in {sorgente} non è in {REGISTRO_LIBRERIE} né in eccezioni_librerie", sorgente)

    def _valida_eccezioni_librerie(self, manifesto: dict, indice: dict[str, str]) -> set[str]:
        valide: set[str] = set()
        ecc = manifesto.get("eccezioni_librerie")
        if ecc is None:
            return valide
        if not isinstance(ecc, dict):
            self.errore("ECCEZIONE_LIBRERIA_NON_VALIDA", "eccezioni_librerie deve essere un oggetto JSON", MANIFESTO)
            return valide
        for pkg, info in ecc.items():
            motivo = info.get("motivo") if isinstance(info, dict) else None
            if not isinstance(motivo, str) or len(motivo.strip()) < 5:
                self.errore("ECCEZIONE_LIBRERIA_NON_VALIDA", f"eccezione '{pkg}' priva di 'motivo' valido (min 5 caratteri)", MANIFESTO)
                continue
            norm = _normalizza_pkg(str(pkg)) or str(pkg).lower()
            valide.add(norm)
            if norm in indice:
                self.avviso("ECCEZIONE_LIBRERIA_RIDONDANTE", f"'{norm}' è già in {REGISTRO_LIBRERIE}: rimuovila da eccezioni_librerie", MANIFESTO)
        return valide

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

    def _controlla_changelog(self, manifesto: dict) -> None:
        cl = self.root / "docs" / "CHANGELOG.md"
        if cl.is_file():
            voci_nr, ultima_ver = _analizza_changelog(normalizza(cl.read_text(encoding="utf-8")))
            if voci_nr:
                rm_file = self.root / "docs" / "ROADMAP.md"
                rm = _analizza_roadmap(normalizza(rm_file.read_text(encoding="utf-8"))) if rm_file.is_file() else {}
                in_corso = any(t["sezione"] == "in corso" for t in rm.get("tasks", []))
                if not (rm.get("ha_milestone") and in_corso):
                    self.avviso("CHANGELOG_NON_RILASCIATO_APERTO",
                                f"{voci_nr} voci in [Non rilasciato] senza milestone attiva in docs/ROADMAP.md: "
                                "chiudi una versione SemVer [X.Y.Z] - AAAA-MM-GG", "docs/CHANGELOG.md")
            if ultima_ver and (ver_py := _versione_pyproject(self.root)) and ver_py.lstrip("v") != ultima_ver:
                self.avviso("CHANGELOG_VERSIONE_DISALLINEATA",
                            f"ultima versione in docs/CHANGELOG.md ({ultima_ver}) diversa da pyproject.toml ({ver_py}): "
                            "allinea le versioni nello stesso commit", "docs/CHANGELOG.md")
            return
        if not (segnale := _rileva_versione_usabile(self.root)):
            return
        msg = (f"progetto pubblico con versione usabile ({segnale}): crea docs/CHANGELOG.md e rimuovi Completato da docs/ROADMAP.md"
               if manifesto.get("progetto_pubblico") is True else
               f"versione usabile rilevata ({segnale}) ma manca docs/CHANGELOG.md: valuta se crearlo per tracciare cosa cambia per chi usa il progetto")
        self.avviso("CHANGELOG_SUGGERITO", msg, "docs/CHANGELOG.md")

    def _controlla_roadmap(self) -> None:
        rel = "docs/ROADMAP.md"
        file = self.root / rel
        if not file.is_file():
            return
        dati = _analizza_roadmap(normalizza(file.read_text(encoding="utf-8")))
        id_righe: dict[str, list[int]] = {}
        for task in dati["tasks"]:
            if task["id"]:
                id_righe.setdefault(task["id"], []).append(task["riga"])
            elif task["sezione"] in ("in corso", "prossimi passi"):
                self.errore("ROADMAP_ID_MANCANTE", f"riga {task['riga']} in '{task['sezione']}' senza ID progressivo (es. **T1** — ...)", rel)
        for tid, righe in id_righe.items():
            if len(righe) > 1:
                self.errore("ROADMAP_ID_DUPLICATO", f"ID '{tid}' duplicato (righe {', '.join(map(str, righe))})", rel)
        id_noti = set(id_righe)
        for task in dati["tasks"]:
            if task["sezione"] not in ("in corso", "prossimi passi"):
                continue
            etichetta = task["id"] or f"riga {task['riga']}"
            if task["sezione"] == "in corso" and "fatto quando:" not in task["testo"].lower():
                self.errore("ROADMAP_SENZA_FATTO_QUANDO", f"voce {etichetta} in 'In corso' priva di criterio 'Fatto quando:'", rel)
            for match in _DIPENDE_DA.finditer(task["testo"]):
                for dep in _TOKEN_ID.findall(match.group(1)):
                    if dep not in id_noti or dep == task["id"]:
                        self.errore("ROADMAP_DIPENDENZA_ASSENTE", f"voce {etichetta} dipende da '{dep}' non presente in {rel}", rel)
        n_in_corso = sum(1 for t in dati["tasks"] if t["sezione"] == "in corso")
        if n_in_corso > LIMITE_ROADMAP_IN_CORSO:
            self.avviso("ROADMAP_TROPPI_IN_CORSO", f"{n_in_corso} voci in 'In corso' (limite indicativo: {LIMITE_ROADMAP_IN_CORSO}): sposta le altre in 'Prossimi passi'", rel)
        ha_changelog = (self.root / "docs" / "CHANGELOG.md").is_file()
        if ha_changelog and dati["ha_completato"]:
            self.errore("ROADMAP_COMPLETATO_CON_CHANGELOG", "sezione 'Completato' presente insieme a docs/CHANGELOG.md: sposta le voci visibili nel changelog e rimuovi 'Completato'", rel)
        elif not ha_changelog and dati["voci_completato"] > LIMITE_ROADMAP_COMPLETATO:
            self.avviso("ROADMAP_COMPLETATO_LUNGO", f"{dati['voci_completato']} voci in 'Completato' (limite consigliato: {LIMITE_ROADMAP_COMPLETATO}): tieni solo le più recenti", rel)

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
                casi = {"git -C . commit -m x": "commit", "cd a && git push": "push", "git status": None,
                        "gh repo edit --visibility public": "gh repo edit --visibility public"}
                sbagliati = [c for c, atteso in casi.items() if modulo.operazione_da_confermare(c) != atteso]
            except Exception as errore:  # noqa: BLE001 - qualunque errore rende il controllo inaffidabile
                sbagliati = [f"errore: {errore}"]
            if sbagliati:
                self.errore("GIT_GATE", f"git_gate.py non riconosce: {', '.join(sbagliati)}", gate.relative_to(self.root).as_posix())

    def _controlla_deroghe_dimensione(self, manifesto: dict) -> None:
        for chiave, etichetta, richiede_sep in (
            ("deroghe_dimensione_file", "file", False),
            ("deroghe_dimensione_funzioni", "funzione", True),
        ):
            deroghe = manifesto.get(chiave)
            if deroghe is None:
                continue
            if not isinstance(deroghe, dict):
                self.errore("DEROGA_FORMATO_NON_VALIDO", f"{chiave} deve essere un dizionario", MANIFESTO)
                continue
            for ident, info in deroghe.items():
                if richiede_sep and "::" not in ident:
                    self.errore("DEROGA_FORMATO_NON_VALIDO", f"identificatore funzione '{ident}' non valido: atteso 'percorso::nome_funzione'", MANIFESTO)
                if not isinstance(info, dict):
                    self.errore("DEROGA_FORMATO_NON_VALIDO", f"deroga per {etichetta} '{ident}' deve essere un oggetto", MANIFESTO)
                    continue
                if not isinstance(info.get("max_sloc"), int) or info["max_sloc"] <= 0:
                    self.errore("DEROGA_VALORE_NON_VALIDO", f"deroga per {etichetta} '{ident}' deve avere 'max_sloc' intero positivo", MANIFESTO)
                motivo = info.get("motivo")
                if not isinstance(motivo, str) or len(motivo.strip()) < 5:
                    self.errore("DEROGA_MOTIVO_NON_VALIDO", f"deroga per {etichetta} '{ident}' deve avere un 'motivo' esplicativo (almeno 5 caratteri)", MANIFESTO)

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


def _leggi_pyproject(root: Path) -> dict:
    pyproj = root / "pyproject.toml"
    try:
        return tomllib.loads(pyproj.read_text(encoding="utf-8")) if pyproj.is_file() else {}
    except tomllib.TOMLDecodeError:
        return {}


def _versione_pyproject(root: Path) -> str | None:
    dati = _leggi_pyproject(root)
    ver = dati.get("project", {}).get("version") or dati.get("tool", {}).get("poetry", {}).get("version")
    return ver.strip() if isinstance(ver, str) and ver.strip() else None


def _rileva_versione_usabile(root: Path) -> str | None:
    """Rileva una versione usabile: tag git v* oppure versione >= 0.1.0 in pyproject.toml."""
    try:
        esito = subprocess.run(["git", "tag", "-l", "v[0-9]*"], cwd=root, capture_output=True, text=True)
        if esito.returncode == 0 and (tags := [t.strip() for t in esito.stdout.splitlines() if t.strip()]):
            return f"tag git {tags[-1]}"
    except FileNotFoundError:
        pass
    if ver := _versione_pyproject(root):
        numeri = ([int(n) for n in re.findall(r"\d+", ver)[:3]] + [0, 0, 0])[:3]
        if tuple(numeri) >= (0, 1, 0):
            return f"pyproject.toml v{ver}"
    return None


def _analizza_changelog(testo: str) -> tuple[int, str | None]:
    """Conta i bullet in [Non rilasciato]/[Unreleased] e trova la prima versione rilasciata."""
    voci_nr, ultima_ver, in_nr, in_fence = 0, None, False, False
    for riga in testo.splitlines():
        s = riga.strip()
        if s.startswith(("```", "~~~")):
            in_fence = not in_fence
            continue
        if in_fence:
            continue
        if _CL_NON_RIL.match(s):
            in_nr = True
        elif m := _CL_VER.match(s):
            in_nr, ultima_ver = False, ultima_ver or m.group(1)
        elif s.startswith("## "):
            in_nr = False
        elif in_nr and s.startswith(("- ", "* ")):
            voci_nr += 1
    return voci_nr, ultima_ver


def _analizza_roadmap(testo: str) -> dict:
    """Estrae sezioni e voci checkbox da docs/ROADMAP.md ignorando i blocchi di codice."""
    tasks: list[dict] = []
    sezione, ha_completato, ha_milestone, voci_completato, ultimo_task, in_fence = "", False, False, 0, None, False
    for numero, riga in enumerate(testo.splitlines(), start=1):
        stripped = riga.strip()
        if stripped.startswith(("```", "~~~")):
            in_fence = not in_fence
            continue
        if in_fence:
            continue
        if m_h2 := _H2_SEZIONE.match(stripped):
            sezione, ultimo_task = m_h2.group(1).strip().lower(), None
            ha_completato = ha_completato or (sezione == "completato")
            continue
        if not stripped or stripped.startswith("#"):
            ultimo_task = None
            continue
        if riga[0] in (" ", "\t") and ultimo_task is not None:
            ultimo_task["testo"] += "\n" + stripped
            continue
        ultimo_task = None
        if sezione == "completato" and _BULLET_TOP.match(riga):
            voci_completato += 1
        elif sezione.startswith("milestone") and _BULLET_TOP.match(riga):
            ha_milestone = True
        if (m_task := _TASK_TOP.match(riga)) and sezione in ("in corso", "prossimi passi", "completato"):
            corpo = m_task.group(2).strip()
            m_id = _TASK_ID.match(corpo)
            ultimo_task = {"sezione": sezione, "riga": numero, "id": m_id.group(1) if m_id else None, "testo": corpo}
            tasks.append(ultimo_task)
    return {"tasks": tasks, "ha_completato": ha_completato, "ha_milestone": ha_milestone, "voci_completato": voci_completato}


def _contiene_git_gate(configurazione: object, tool: str, percorso: str = "git_gate.py") -> bool:
    """Cerca un hook PreToolUse che esegue git_gate.py su un matcher che include il tool."""
    if isinstance(configurazione, dict):
        for chiave, valore in configurazione.items():
            if chiave == "PreToolUse" and isinstance(valore, list):
                for gruppo in valore:
                    matcher = str(gruppo.get("matcher", "")) if isinstance(gruppo, dict) else ""
                    comandi = json.dumps(gruppo.get("hooks", [])) if isinstance(gruppo, dict) else ""
                    comandi_norm = comandi.replace("\\\\", "/")
                    if percorso in comandi_norm and (matcher in ("", "*") or re.search(matcher, tool)):
                        return True
            elif _contiene_git_gate(valore, tool, percorso):
                return True
    return False


def _normalizza_pkg(spec: str) -> str | None:
    s = spec.strip()
    if not s or s.startswith(("#", "-", "git+", "http")):
        return None
    m = _REQ_NOME_RE.match(s)
    return _PEP503_RE.sub("-", m.group(1)).lower() if m else None


def _leggi_indice_librerie(root: Path) -> dict[str, str] | None:
    lib_file = root / REGISTRO_LIBRERIE
    if not lib_file.is_file():
        return None
    m = _INDICE_LIBRERIE_RE.search(lib_file.read_text(encoding="utf-8", errors="replace"))
    if not m:
        return None
    try:
        dati = json.loads(m.group(1))
    except json.JSONDecodeError:
        return None
    return {str(k): str(v) for k, v in dati.items()} if isinstance(dati, dict) else None


def _raccogli_dipendenze_progetto(root: Path) -> list[tuple[str, str, str]]:
    """Restituisce [(nome_pep503, 'runtime'|'sviluppo', file_rel)] da pyproject.toml e requirements*.txt."""
    risultato: list[tuple[str, str, str]] = []
    dev_gruppi = {"dev", "test", "tests", "lint", "docs", "typing"}

    def _agg(voci: object, amb: str, src: str) -> None:
        for r in voci if isinstance(voci, list) else []:
            if isinstance(r, str) and (n := _normalizza_pkg(r)):
                risultato.append((n, amb, src))

    if dati := _leggi_pyproject(root):
        prj = dati.get("project", {})
        _agg(prj.get("dependencies"), "runtime", "pyproject.toml")
        for grp, lst in (prj.get("optional-dependencies") or {}).items():
            _agg(lst, "sviluppo" if str(grp).lower() in dev_gruppi else "runtime", "pyproject.toml")
        for lst in (dati.get("dependency-groups") or {}).values():
            _agg(lst, "sviluppo", "pyproject.toml")
        poetry = dati.get("tool", {}).get("poetry", {})
        _agg([str(k) for k in (poetry.get("dependencies") or {}) if str(k).lower() != "python"], "runtime", "pyproject.toml")
        for grp in (poetry.get("group") or {}).values():
            _agg([str(k) for k in (grp.get("dependencies") or {})] if isinstance(grp, dict) else [], "sviluppo", "pyproject.toml")
        _agg(dati.get("tool", {}).get("uv", {}).get("dev-dependencies"), "sviluppo", "pyproject.toml")
    for req in sorted(root.glob("requirements*.txt")):
        amb = "sviluppo" if any(t in req.name.lower() for t in ("dev", "test")) else "runtime"
        _agg(req.read_text(encoding="utf-8", errors="replace").splitlines(), amb, req.name)
    return risultato


def _inizializza_eccezioni(root: Path, applica: bool, motivo: str) -> int:
    if len(motivo.strip()) < 5:
        print("Errore: --motivo deve contenere almeno 5 caratteri.", file=sys.stderr)
        return 2
    try:
        manifesto = carica_manifesto(root)
    except (FileNotFoundError, json.JSONDecodeError) as err:
        print(f"Errore lettura {MANIFESTO}: {err}", file=sys.stderr)
        return 1
    indice = _leggi_indice_librerie(root)
    if indice is None:
        print(f"Errore: {REGISTRO_LIBRERIE} mancante o senza indice (aggiorna prima con install.py).", file=sys.stderr)
        return 1
    esistenti = dict(manifesto.get("eccezioni_librerie") or {})
    esistenti_norm = {_normalizza_pkg(str(k)) or str(k).lower() for k in esistenti}
    nuove = sorted({n for n, _, _ in _raccogli_dipendenze_progetto(root) if n not in indice and n not in esistenti_norm})
    if not nuove:
        print("Nessuna nuova eccezione fuori registro da registrare.")
        return 0
    print("Eccezioni applicate:" if applica else "Anteprima eccezioni da aggiungere a .ai-dev-framework.json:")
    for n in nuove:
        print(f"  + {n}: \"{motivo.strip()}\"")
        esistenti[n] = {"motivo": motivo.strip()}
    if applica:
        manifesto["eccezioni_librerie"] = dict(sorted(esistenti.items()))
        (root / MANIFESTO).write_text(json.dumps(manifesto, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
        print(f"Manifesto {MANIFESTO} aggiornato.")
    else:
        print("\nNessuna modifica scritta. Rilancia con --applica per scrivere il manifesto.")
    return 0


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description="Verifica l'installazione di ai-dev-framework nel progetto.")
    parser.add_argument("--root", type=Path, default=Path("."), help="root del progetto (default: .)")
    parser.add_argument("--json", action="store_true", help="output in JSON (contratto toolchain)")
    parser.add_argument("--no-timestamp", action="store_true", help="omette generated_at_utc nell'output JSON")
    parser.add_argument("--solo-roadmap", action="store_true",
                        help="controlla solo docs/ROADMAP.md senza richiedere il manifesto")
    parser.add_argument("--inizializza-eccezioni", action="store_true",
                        help="registra in eccezioni_librerie le dipendenze preesistenti fuori registro")
    parser.add_argument("--applica", action="store_true", help="scrive --inizializza-eccezioni nel manifesto")
    parser.add_argument("--motivo", default="preesistente", help="motivo per --inizializza-eccezioni (default: preesistente)")
    args = parser.parse_args(argv)

    root = args.root.resolve()
    if args.inizializza_eccezioni:
        return _inizializza_eccezioni(root, args.applica, args.motivo)
    verifica = Verifica(root)
    esiti = verifica.esegui_solo_roadmap() if args.solo_roadmap else verifica.esegui()
    errori = [e for e in esiti if e.livello == "ERRORE"]
    avvisi_list = [e for e in esiti if e.livello == "AVVISO"]
    if args.json:
        _msg = lambda e: {"code": e.codice, "message": e.messaggio, **({"path": e.file.replace("\\", "/")} if e.file else {})}  # noqa: E731
        payload = {
            "schema_version": "1", "tool": "framework_check",
            "generated_at_utc": None if args.no_timestamp else dt.datetime.now(dt.timezone.utc).isoformat(),
            "status": "error" if errori else ("partial" if avvisi_list else "ok"),
            "summary": {"errors_count": len(errori), "warnings_count": len(avvisi_list), "ok_count": sum(1 for e in esiti if e.livello == "OK")},
            "items": [asdict(e) for e in esiti],
            "warnings": [_msg(e) for e in avvisi_list], "errors": [_msg(e) for e in errori],
        }
        print(json.dumps(payload, ensure_ascii=False, indent=2))
    else:
        for livello in ("ERRORE", "AVVISO", "OK"):
            for e in (x for x in esiti if x.livello == livello):
                dove = f" [{e.file}]" if e.file else ""
                print(f"{livello:<6} {e.codice}{dove}: {e.messaggio}")
        print(f"\nframework_check: {len(errori)} errori, {len(avvisi_list)} avvisi")
    return 1 if errori else 0


if __name__ == "__main__":
    sys.exit(main())
