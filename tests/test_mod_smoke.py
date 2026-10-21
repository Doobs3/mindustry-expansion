from __future__ import annotations

import json
import os
import shutil
import subprocess
import sys
from pathlib import Path

import pytest


@pytest.mark.mod_smoke
def test_mod_loads_in_headless_mindustry_server(tmp_path: Path):
    repo_root = Path(__file__).resolve().parent.parent
    server_jar = repo_root / "exports" / "mindustry" / "v160" / "server-release.jar"
    assert server_jar.is_file(), f"Server release jar mancante: {server_jar}"

    # Assicura che QuintessenceDesktop.jar esista
    mod_jar = repo_root / "build" / "libs" / "QuintessenceDesktop.jar"
    assert mod_jar.is_file(), f"Mod jar Desktop non compilato: {mod_jar}"

    # Prepara la cartella mods isolata in tmp_path
    mods_dir = tmp_path / "config" / "mods"
    mods_dir.mkdir(parents=True, exist_ok=True)
    target_mod_jar = mods_dir / "QuintessenceDesktop.jar"
    shutil.copy2(mod_jar, target_mod_jar)

    report_file = tmp_path / "report.json"

    # Determina l'eseguibile Java (preferenza per JAVA_HOME se valorizzato)
    java_home = os.environ.get("JAVA_HOME")
    if java_home:
        java_exe = Path(java_home) / "bin" / ("java.exe" if sys.platform == "win32" else "java")
    else:
        java_exe = Path(shutil.which("java") or "java")

    cmd = [
        str(java_exe),
        f"-Dquintessence.report={report_file.resolve()}",
        "-jar",
        str(server_jar.resolve()),
    ]

    result = subprocess.run(
        cmd,
        cwd=tmp_path,
        capture_output=True,
        text=True,
        timeout=30,
        check=False,
    )

    combined_output = f"{result.stdout}\n{result.stderr}"

    assert result.returncode == 0, f"Server terminato con codice {result.returncode}:\n{combined_output}"
    assert report_file.is_file(), f"Report non generato su disco. Output:\n{combined_output}"

    data = json.loads(report_file.read_text(encoding="utf-8"))
    assert data["mod"] == "quintessence"
    assert data["version"] == "0.1.0"
    assert isinstance(data["items"], list)
    assert isinstance(data["blocks"], list)
    assert isinstance(data["liquids"], list)
    assert "Quintessence: generating report" in combined_output or "Quintessence" in combined_output
