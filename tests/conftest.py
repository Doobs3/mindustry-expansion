# framework:inizio v3.5.0
# ai-dev-framework — Guardia sui dati reali dei test.
# Non modificare questo blocco: lo verifica scripts/framework_check.py e si aggiorna con il kit.
# I percorsi protetti sono in `percorsi_protetti` di .ai-dev-framework.json.
#
# Usa solo nomi con prefisso _fw e nessun hook pytest_*, così si può aggiungere in fondo a un
# conftest.py esistente senza sovrascrivere i suoi hook. Due livelli:
# 1. un audit hook blocca aperture in scrittura, cancellazioni, spostamenti e connessioni SQLite
#    nei percorsi protetti; il test che ci prova fallisce anche se intercetta l'eccezione;
# 2. a fine sessione confronta dimensione e data dei file protetti con quelle iniziali, per
#    intercettare scritture fatte da sottoprocessi o da librerie in C.
# fmt: off
import json as _fw_json
import os as _fw_os
import sys as _fw_sys
from pathlib import Path as _FwPath

import pytest as _fw_pytest

_FW_WRITE_FLAGS = (
    _fw_os.O_WRONLY | _fw_os.O_RDWR | _fw_os.O_APPEND | _fw_os.O_CREAT | _fw_os.O_TRUNC
)
# evento di audit -> posizioni degli argomenti che indicano un percorso modificato
_FW_EVENTS = {
    "os.remove": (0,), "os.rmdir": (0,), "os.mkdir": (0,), "os.rename": (0, 1),
    "os.truncate": (0,), "os.chmod": (0,), "os.utime": (0,), "os.link": (1,),
    "os.symlink": (1,), "shutil.rmtree": (0,), "shutil.move": (0, 1),
}
_FW_SNAPSHOT_MAX_FILES = 50_000
_fw = {"active": False, "roots": [], "violations": [], "snapshot": None}


def _fw_find_config():
    for folder in _FwPath(__file__).resolve().parents:
        candidate = folder / ".ai-dev-framework.json"
        if candidate.is_file():
            return candidate
    return None


def _fw_norm(path):
    # realpath risolve link e nomi brevi di Windows (ASOLIG~1): senza, lo stesso file avrebbe due nomi
    testo = _fw_os.fsdecode(path)
    try:
        assoluto = _fw_os.path.realpath(testo)
    except (OSError, ValueError):
        assoluto = _fw_os.path.abspath(testo)
    return _fw_os.path.normcase(assoluto)


def _fw_protected(path):
    if path is None or isinstance(path, int):
        return False
    try:
        target = _fw_norm(path)
    except (TypeError, ValueError):
        return False
    return any(target == root or target.startswith(root + _fw_os.sep) for root in _fw["roots"])


def _fw_block(event, path):
    message = f"ai-dev-framework: '{event}' su percorso protetto bloccato: {_fw_os.fsdecode(path)}"
    _fw["violations"].append(message)
    raise PermissionError(message)


def _fw_audit(event, args):
    if not _fw["active"]:
        return
    if event == "open":
        path, _mode, flags = args
        if isinstance(flags, int) and flags & _FW_WRITE_FLAGS and _fw_protected(path):
            _fw_block(event, path)
    elif event == "sqlite3.connect":
        database = args[0] if args else None
        text = _fw_os.fsdecode(database) if isinstance(database, (str, bytes, _fw_os.PathLike)) else ""
        if text.startswith("file:"):
            if "mode=ro" not in text and _fw_protected(text[5:].split("?", 1)[0]):
                _fw_block(event, text)
        elif text and text != ":memory:" and _fw_protected(text):
            _fw_block(event, text)
    elif event in _FW_EVENTS:
        for index in _FW_EVENTS[event]:
            if index < len(args) and _fw_protected(args[index]):
                _fw_block(event, args[index])


def _fw_take_snapshot():
    state = {}
    for root in _fw["roots"]:
        for folder, _dirs, files in _fw_os.walk(root):
            for name in files:
                full = _fw_os.path.join(folder, name)
                try:
                    info = _fw_os.stat(full)
                except OSError:
                    continue
                state[full] = (info.st_size, info.st_mtime_ns)
                if len(state) > _FW_SNAPSHOT_MAX_FILES:
                    return None
    return state


def _fw_start():
    config_file = _fw_find_config()
    if config_file is None:
        return
    settings = _fw_json.loads(config_file.read_text(encoding="utf-8"))
    _fw["roots"] = [_fw_norm(config_file.parent / p) for p in settings.get("percorsi_protetti", [])]
    if not _fw["roots"]:
        return
    _fw["snapshot"] = _fw_take_snapshot()
    if not _fw.get("hooked"):
        _fw_sys.addaudithook(_fw_audit)
        _fw["hooked"] = True
    _fw["active"] = True


_fw_start()


@_fw_pytest.fixture(autouse=True)
def _fw_guard_test():
    start = len(_fw["violations"])
    yield
    new = _fw["violations"][start:]
    if new:
        _fw_pytest.fail("\n".join(new), pytrace=False)


@_fw_pytest.fixture(autouse=True, scope="session")
def _fw_guard_session():
    yield
    if not _fw["active"]:
        return
    _fw["active"] = False
    if _fw["snapshot"] is None:
        return
    after = _fw_take_snapshot() or {}
    before = _fw["snapshot"]
    changed = sorted(p for p in set(before) | set(after) if before.get(p) != after.get(p))
    if changed:
        _fw_pytest.fail(
            "ai-dev-framework: file protetti modificati durante i test:\n" + "\n".join(changed[:20]),
            pytrace=False,
        )
# fmt: on
# framework:fine
