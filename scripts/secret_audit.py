#!/usr/bin/env python3
"""secret_audit.py — controllo meccanico di file sensibili, segreti e prerequisiti di pubblicazione.

Parte di ai-dev-framework: non modificarlo nel progetto, si aggiorna con il kit.

Modalità:
- Ordinaria (default, eseguita anche in dev_orchestrator.py --profile verify):
  controlla file tracciati/staged per nomi sensibili (.env, *.pem, *.key, credenziali),
  pattern ad alta specificità di chiavi/token e invoca gitleaks se presente nel PATH.
- Pre-pubblicazione (--pubblicazione):
  esegue i controlli ordinari, scansiona l'intera cronologia Git (git log --all),
  verifica .gitignore (.env), presenza di LICENSE, licenze copyleft sulle dipendenze
  e flag progetto_pubblico nel manifesto.

Uso:
    python scripts/secret_audit.py [--root .] [--pubblicazione] [--json] [--no-timestamp] [--no-gitleaks]

Codice di uscita: 0 senza errori (gli avvisi non bloccano), 1 con almeno un errore, 2 errore d'uso.
"""

from __future__ import annotations

import argparse
import datetime as dt
import json
import re
import shutil
import subprocess
import sys
import tempfile
import tomllib
from dataclasses import dataclass
from pathlib import Path
from typing import Any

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

SCHEMA_VERSION = "1"
TOOL_NAME = "secret_audit"
IGNORE_MARKER = "secret-audit: ignore"
MAX_TEXT_BYTES = 2 * 1024 * 1024

_ENV_TEMPLATE_SICURI = {".env.example", ".env.sample", ".env.template", ".env.dist"}
_ESTENSIONI_SENSIBILI = {".pem", ".key", ".p12", ".pfx", ".jks", ".keystore"}
_NOMI_SENSIBILI = {"id_rsa", "id_ed25519", "id_dsa", "credentials.json", ".netrc", ".npmrc", ".pypirc"}
_FILE_LICENZA = ("LICENSE", "LICENSE.md", "LICENSE.txt", "COPYING")
_PLACEHOLDER_HINTS = ("your_", "example", "changeme", "placeholder", "dummy", "xxxx", "test_", "<", "${", "{{")
_PEP503_RE = re.compile(r"[-_.]+")
_REQ_NOME_RE = re.compile(r"^\s*([A-Za-z0-9][A-Za-z0-9._-]*)")
_ANSI_RE = re.compile(r"\x1b\[[0-9;]*m")

_PATTERN_SEGRETI: tuple[tuple[str, re.Pattern[str]], ...] = (
    ("PRIVATE_KEY_HEADER", re.compile(r"-----BEGIN (?:RSA |EC |DSA |OPENSSH |PGP )?PRIVATE KEY-----")),
    ("AWS_ACCESS_KEY", re.compile(r"\b(?:AKIA|ASIA)[0-9A-Z]{16}\b")),
    ("GITHUB_TOKEN", re.compile(r"\b(?:gh[pousr]_[A-Za-z0-9]{36,}|github_pat_[A-Za-z0-9_]{22,})\b")),
    ("GOOGLE_API_KEY", re.compile(r"\bAIza[0-9A-Za-z\-_]{35}\b")),
    ("OPENAI_ANTHROPIC_KEY", re.compile(r"\bsk-(?:proj-|ant-api\d{2}-)?[A-Za-z0-9\-_]{24,}\b")),
    ("STRIPE_LIVE_KEY", re.compile(r"\b(?:sk|rk)_live_[0-9A-Za-z]{20,}\b")),
    ("SLACK_TOKEN", re.compile(r"\bxox[baprs]-[0-9A-Za-z-]{10,}\b")),
    ("ASSIGNED_SECRET", re.compile(
        r"""(?i)\b(?:api_key|secret_key|private_key|access_token|auth_token|client_secret)\b\s*[:=]\s*["']([^"'\s]{20,})["']"""
    )),
)


@dataclass(frozen=True)
class Messaggio:
    code: str
    message: str
    path: str | None = None

    def to_dict(self) -> dict[str, str]:
        out = {"code": self.code, "message": self.message}
        if self.path is not None:
            out["path"] = _norm(self.path)
        return out


def _norm(percorso: str) -> str:
    p = percorso.replace("\\", "/")
    while p.startswith("./"):
        p = p[2:]
    return p.lstrip("/")


def _classifica_file_sensibile(rel_path: str) -> str | None:
    nome = _norm(rel_path).rsplit("/", 1)[-1].lower()
    if nome in _ENV_TEMPLATE_SICURI:
        return None
    if nome == ".env" or nome.startswith(".env."):
        return "ENV_FILE"
    if any(nome.endswith(ext) for ext in _ESTENSIONI_SENSIBILI):
        return "PRIVATE_KEY_FILE"
    if nome in _NOMI_SENSIBILI or (nome.startswith("service-account") and nome.endswith(".json")):
        return "CREDENTIAL_FILE"
    return None


def _trova_segreti_in_riga(riga: str) -> list[str]:
    if IGNORE_MARKER in riga:
        return []
    trovati: list[str] = []
    for regola, pattern in _PATTERN_SEGRETI:
        match = pattern.search(riga)
        if not match:
            continue
        if regola == "ASSIGNED_SECRET":
            valore = match.group(1).lower()
            if any(hint in valore for hint in _PLACEHOLDER_HINTS):
                continue
        trovati.append(regola)
    return trovati


def _git_cmd(root: Path, *args: str) -> subprocess.CompletedProcess[str]:
    return subprocess.run(
        ["git", *args], cwd=root, capture_output=True, text=True,
        encoding="utf-8", errors="replace", check=False,
    )


def _file_tracciati_e_staged(root: Path) -> list[str]:
    percorsi: set[str] = set()
    for args in (("ls-files", "-z"), ("diff", "--cached", "--name-only", "-z")):
        res = _git_cmd(root, *args)
        if res.returncode == 0:
            percorsi.update(_norm(p) for p in res.stdout.split("\x00") if p)
    return sorted(percorsi)


def _scansiona_file_correnti(root: Path, percorsi: list[str], errors: list[Messaggio], items: list[dict[str, Any]]) -> None:
    for rel in percorsi:
        tipo = _classifica_file_sensibile(rel)
        if tipo is not None:
            errors.append(Messaggio("FILE_SENSIBILE_TRACCIATO", f"file sensibile ({tipo}) tracciato o in staging: rimuovilo da Git", rel))
            items.append({"kind": "sensitive_file", "path": rel, "rule": tipo})
            continue
        file_path = root / rel
        if not file_path.is_file() or file_path.stat().st_size > MAX_TEXT_BYTES:
            continue
        try:
            raw = file_path.read_bytes()
        except OSError:
            continue
        if b"\x00" in raw[:4096]:
            continue
        for num, riga in enumerate(raw.decode("utf-8", errors="replace").splitlines(), start=1):
            for regola in _trova_segreti_in_riga(riga):
                errors.append(Messaggio("SEGRETO_RILEVATO", f"riga {num}: potenziale segreto ({regola}); valore omesso", rel))
                items.append({"kind": "secret_pattern", "path": rel, "line": num, "rule": regola})


def _scansiona_cronologia(root: Path, errors: list[Messaggio], items: list[dict[str, Any]]) -> None:
    res_nomi = _git_cmd(root, "log", "--all", "--pretty=format:", "--name-only")
    visti_file: set[str] = set()
    if res_nomi.returncode == 0:
        for riga in res_nomi.stdout.splitlines():
            rel = _norm(riga.strip())
            if not rel or rel in visti_file:
                continue
            visti_file.add(rel)
            tipo = _classifica_file_sensibile(rel)
            if tipo is not None:
                errors.append(Messaggio("FILE_SENSIBILE_IN_CRONOLOGIA", f"file sensibile ({tipo}) presente nella cronologia Git: bonifica la storia", rel))
                items.append({"kind": "history_sensitive_file", "path": rel, "rule": tipo})

    res_diff = _git_cmd(root, "log", "--all", "-p", "--no-color", "--unified=0", "--format=COMMIT:%h")
    if res_diff.returncode != 0:
        return
    commit_corrente, file_corrente = "", ""
    segnalati: set[tuple[str, str, str]] = set()
    for riga in res_diff.stdout.splitlines():
        if riga.startswith("COMMIT:"):
            commit_corrente = riga[7:].strip()
        elif riga.startswith("+++ b/"):
            file_corrente = _norm(riga[6:].strip())
        elif riga.startswith("+") and not riga.startswith("+++"):
            if _classifica_file_sensibile(file_corrente) is not None:
                continue
            for regola in _trova_segreti_in_riga(riga[1:]):
                chiave = (commit_corrente, file_corrente, regola)
                if chiave in segnalati:
                    continue
                segnalati.add(chiave)
                errors.append(Messaggio("SEGRETO_IN_CRONOLOGIA", f"commit {commit_corrente}: potenziale segreto ({regola}); valore omesso", file_corrente or None))
                items.append({"kind": "history_secret", "commit": commit_corrente, "path": file_corrente, "rule": regola})


def _config_gitleaks_default(root: Path) -> str:
    """Config gitleaks predefinita che esclude solo l'impronta SHA-256 di secret_audit.py nel manifesto."""
    cartella = "scripts"
    manifesto = root / ".ai-dev-framework.json"
    if manifesto.is_file():
        try:
            dati = json.loads(manifesto.read_text(encoding="utf-8"))
            val = dati.get("cartella_script") if isinstance(dati, dict) else None
            if isinstance(val, str) and val.strip():
                cartella = _norm(val.strip()).rstrip("/")
        except (OSError, json.JSONDecodeError):
            pass
    chiave_re = re.escape(f"{cartella}/secret_audit.py")
    return (
        "[extend]\n"
        "useDefault = true\n\n"
        "[[allowlists]]\n"
        'description = "Impronta SHA-256 di secret_audit.py in .ai-dev-framework.json"\n'
        'condition = "AND"\n'
        r"""paths = ['^\.ai-dev-framework\.json$']""" "\n"
        'regexTarget = "line"\n'
        f"""regexes = ['"{chiave_re}"\\s*:\\s*"[0-9a-f]{{64}}"']\n"""
    )


def _copia_file_per_gitleaks(root: Path, percorsi: list[str], dest: Path) -> int:
    root_risolto = root.resolve()
    copiati = 0
    for rel in percorsi:
        rel_norm = _norm(rel)
        if not rel_norm or ".." in Path(rel_norm).parts:
            continue
        src = root / rel_norm
        try:
            if not src.is_file() or not src.resolve().is_relative_to(root_risolto) or src.stat().st_size > MAX_TEXT_BYTES:
                continue
            raw = src.read_bytes()
        except OSError:
            continue
        if b"\x00" in raw[:4096]:
            continue
        target = dest / rel_norm
        target.parent.mkdir(parents=True, exist_ok=True)
        target.write_bytes(raw)
        copiati += 1
    return copiati


def _config_gitleaks_path(root: Path, tmp_root: Path) -> Path:
    for nome in (".gitleaks.toml", "gitleaks.toml"):
        candidato = root / nome
        if candidato.is_file():
            return candidato
    cfg_path = tmp_root / "gitleaks.toml"
    cfg_path.write_text(_config_gitleaks_default(root), encoding="utf-8")
    return cfg_path


def _leggi_findings_gitleaks(report_path: Path) -> list[dict[str, Any]]:
    if not report_path.is_file():
        return []
    try:
        dati = json.loads(report_path.read_text(encoding="utf-8"))
    except (OSError, json.JSONDecodeError):
        return []
    if not isinstance(dati, list):
        return []
    findings: list[dict[str, Any]] = []
    for entry in dati:
        if not isinstance(entry, dict):
            continue
        item: dict[str, Any] = {"rule": str(entry.get("RuleID") or "unknown")}
        if entry.get("File"):
            item["path"] = _norm(str(entry["File"]))
        if isinstance(entry.get("StartLine"), int) and entry["StartLine"] > 0:
            item["line"] = entry["StartLine"]
        if isinstance(entry.get("Commit"), str) and entry["Commit"].strip():
            item["commit"] = entry["Commit"].strip()[:12]
        findings.append(item)
    return findings


def _pulisci_output_gitleaks(output: str, rc: int) -> str:
    pulite = [r.strip() for r in _ANSI_RE.sub("", output).splitlines() if r.strip()]
    non_info = next((r for r in pulite if " INF " not in f" {r} "), None)
    return non_info or (pulite[0] if pulite else f"exit code {rc}")


def _esegui_gitleaks(
    exe: str, root: Path, pubblicazione: bool, percorsi: list[str] | None = None,
) -> tuple[int, str, list[dict[str, Any]]]:
    if not pubblicazione and percorsi is None:
        percorsi = _file_tracciati_e_staged(root)
    with tempfile.TemporaryDirectory() as tmp_name:
        tmp_root = Path(tmp_name)
        if not pubblicazione:
            scan_dir = tmp_root / "scan"
            if _copia_file_per_gitleaks(root, percorsi or [], scan_dir) == 0:
                return 0, "", []
            cwd = scan_dir
        else:
            cwd = root
        report_path = tmp_root / "report.json"
        cfg_path = _config_gitleaks_path(root, tmp_root)
        cmd = [
            exe, "detect", "--source", ".", "--redact", "--no-banner", "--no-color",
            "--config", str(cfg_path), "--report-format", "json", "--report-path", str(report_path),
        ]
        if (root / ".gitleaksignore").is_file():
            cmd.extend(["--gitleaks-ignore-path", str(root)])
        if not pubblicazione:
            cmd.append("--no-git")
        res = subprocess.run(cmd, cwd=cwd, capture_output=True, text=True, encoding="utf-8", errors="replace", check=False)
        findings = _leggi_findings_gitleaks(report_path)
        output = (res.stderr or res.stdout or "").strip()
        return res.returncode, output, findings


def _controlla_gitleaks(
    root: Path, pubblicazione: bool, disabilita: bool, percorsi: list[str],
    warnings: list[Messaggio], errors: list[Messaggio], items: list[dict[str, Any]],
) -> bool:
    if disabilita:
        return False
    exe = shutil.which("gitleaks")
    if not exe:
        warnings.append(Messaggio(
            "GITLEAKS_NON_INSTALLATO",
            "gitleaks non trovato nel PATH: eseguiti solo i controlli in libreria standard (installa es. con: winget install Gitleaks.Gitleaks)",
        ))
        return False
    rc, output, findings = _esegui_gitleaks(exe, root, pubblicazione, percorsi=percorsi)
    if rc != 0:
        if findings:
            for f in findings:
                prefisso = ""
                if f.get("commit"):
                    prefisso += f"commit {f['commit']}: "
                if f.get("line"):
                    prefisso += f"riga {f['line']}: "
                errors.append(Messaggio(
                    "GITLEAKS_LEAK",
                    f"{prefisso}gitleaks ha rilevato un potenziale segreto ({f['rule']}); valore omesso",
                    f.get("path"),
                ))
                items.append({"kind": "gitleaks", **f})
        else:
            sintesi = _pulisci_output_gitleaks(output, rc)
            errors.append(Messaggio("GITLEAKS_LEAK", f"gitleaks ha rilevato potenziali segreti ({sintesi[:140]})"))
    return True


def _normalizza_pkg(spec: str) -> str | None:
    s = spec.strip()
    if not s or s.startswith(("#", "-", "git+", "http")):
        return None
    m = _REQ_NOME_RE.match(s)
    return _PEP503_RE.sub("-", m.group(1)).lower() if m else None


def _raccogli_runtime_deps(root: Path) -> set[str]:
    deps: set[str] = set()
    pyproj = root / "pyproject.toml"
    if pyproj.is_file():
        try:
            dati = tomllib.loads(pyproj.read_text(encoding="utf-8"))
        except tomllib.TOMLDecodeError:
            dati = {}
        for r in (dati.get("project", {}).get("dependencies") or []):
            if isinstance(r, str) and (n := _normalizza_pkg(r)):
                deps.add(n)
        for k in (dati.get("tool", {}).get("poetry", {}).get("dependencies") or {}):
            if str(k).lower() != "python" and (n := _normalizza_pkg(str(k))):
                deps.add(n)
    for req in sorted(root.glob("requirements*.txt")):
        if any(t in req.name.lower() for t in ("dev", "test")):
            continue
        for riga in req.read_text(encoding="utf-8", errors="replace").splitlines():
            if n := _normalizza_pkg(riga):
                deps.add(n)
    return deps


def _mappa_licenze_copyleft(root: Path) -> dict[str, str]:
    copyleft: dict[str, str] = {"pymupdf": "AGPL-3.0 / commerciale"}
    lib_md = root / "docs" / "LIBRERIE.md"
    if not lib_md.is_file():
        return copyleft
    for riga in lib_md.read_text(encoding="utf-8", errors="replace").splitlines():
        if not riga.startswith("|") or "GPL" not in riga.upper():
            continue
        celle = [c.strip().strip("`") for c in riga.strip().strip("|").split("|")]
        if len(celle) < 2:
            continue
        nome = _normalizza_pkg(celle[0])
        licenza = next((c for c in celle[1:] if "GPL" in c.upper() and "LGPL" not in c.upper()), None)
        if nome and licenza:
            copyleft[nome] = licenza
    return copyleft


def _controlla_prerequisiti_pubblicazione(root: Path, warnings: list[Messaggio], errors: list[Messaggio]) -> None:
    if _git_cmd(root, "check-ignore", "-q", ".env").returncode != 0:
        errors.append(Messaggio("ENV_NON_IGNORATO", ".env non è ignorato da .gitignore: aggiungilo prima di pubblicare", ".gitignore"))
    if not any((root / nome).is_file() for nome in _FILE_LICENZA):
        warnings.append(Messaggio("LICENZA_ASSENTE", "manca un file LICENSE nella root: senza licenza il codice resta 'tutti i diritti riservati'"))
    copyleft = _mappa_licenze_copyleft(root)
    for dep in sorted(_raccogli_runtime_deps(root)):
        if dep in copyleft:
            warnings.append(Messaggio("LICENZA_COPYLEFT_DIPENDENZA", f"dipendenza runtime '{dep}' con licenza {copyleft[dep]}: verifica compatibilità prima di pubblicare"))
    manifesto = root / ".ai-dev-framework.json"
    if manifesto.is_file():
        try:
            dati = json.loads(manifesto.read_text(encoding="utf-8"))
        except json.JSONDecodeError:
            dati = {}
        if isinstance(dati, dict) and dati.get("progetto_pubblico") is not True:
            warnings.append(Messaggio("MANIFESTO_NON_PUBBLICO", "progetto_pubblico non è true in .ai-dev-framework.json: aggiorna con install.py --pubblico --applica", ".ai-dev-framework.json"))


def esegui_audit(root: Path, *, pubblicazione: bool = False, no_gitleaks: bool = False, no_timestamp: bool = False) -> dict[str, Any]:
    warnings: list[Messaggio] = []
    errors: list[Messaggio] = []
    items: list[dict[str, Any]] = []
    percorsi = _file_tracciati_e_staged(root)
    _scansiona_file_correnti(root, percorsi, errors, items)
    if pubblicazione:
        _scansiona_cronologia(root, errors, items)
        _controlla_prerequisiti_pubblicazione(root, warnings, errors)
    gitleaks_usato = _controlla_gitleaks(root, pubblicazione, no_gitleaks, percorsi, warnings, errors, items)
    status = "error" if errors else ("partial" if warnings else "ok")
    generated_at = None if no_timestamp else dt.datetime.now(dt.timezone.utc).isoformat()
    return {
        "schema_version": SCHEMA_VERSION,
        "tool": TOOL_NAME,
        "generated_at_utc": generated_at,
        "status": status,
        "summary": {
            "mode": "pubblicazione" if pubblicazione else "ordinario",
            "files_scanned": len(percorsi),
            "gitleaks_executed": gitleaks_usato,
            "warnings_count": len(warnings),
            "errors_count": len(errors),
        },
        "items": items,
        "warnings": [w.to_dict() for w in warnings],
        "errors": [e.to_dict() for e in errors],
    }


def _stampa_testo(payload: dict[str, Any]) -> None:
    s = payload["summary"]
    print(f"secret_audit ({s['mode']}): {s['files_scanned']} file analizzati, gitleaks={'sì' if s['gitleaks_executed'] else 'no'}")
    for err in payload["errors"]:
        dove = f" [{err['path']}]" if err.get("path") else ""
        print(f"ERRORE {err['code']}{dove}: {err['message']}")
    for warn in payload["warnings"]:
        dove = f" [{warn['path']}]" if warn.get("path") else ""
        print(f"AVVISO {warn['code']}{dove}: {warn['message']}")
    print(f"\nsecret_audit: {s['errors_count']} errori, {s['warnings_count']} avvisi (status: {payload['status']})")


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description="Audit di segreti e prerequisiti di pubblicazione.")
    parser.add_argument("--root", type=Path, default=Path("."), help="root del repository (default: .)")
    parser.add_argument("--pubblicazione", action="store_true", help="audit completo su tutta la cronologia Git e prerequisiti pubblici")
    parser.add_argument("--json", action="store_true", help="stampa output JSON (schema v1)")
    parser.add_argument("--no-timestamp", action="store_true", help="omette generated_at_utc per output deterministico")
    parser.add_argument("--no-gitleaks", action="store_true", help="salta l'invocazione di gitleaks anche se presente nel PATH")
    args = parser.parse_args(argv)
    root = args.root.resolve()
    if not root.is_dir():
        print(f"Errore: cartella inesistente: {root}", file=sys.stderr)
        return 2
    payload = esegui_audit(root, pubblicazione=args.pubblicazione, no_gitleaks=args.no_gitleaks, no_timestamp=args.no_timestamp)
    if args.json:
        print(json.dumps(payload, ensure_ascii=False, indent=2))
    else:
        _stampa_testo(payload)
    return 1 if payload["errors"] else 0


if __name__ == "__main__":
    sys.exit(main())
