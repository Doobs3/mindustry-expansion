# Struttura del progetto

Per chi deve decidere dove mettere un file nuovo, o cercarne uno senza esplorare il repository. Consultalo prima di creare file o moduli nuovi e aggiornalo nello stesso commit.

## Dove va un file
Elenca sia le cartelle principali sia i sottomoduli applicativi, così è chiaro il confine di ciascuno.

| Cartella | Cosa ci va |
|---|---|
| `src/main/java/quintessence/` | Entrypoint del mod (`QuintessenceMod`) e coordinamento caricamento contenuti |
| `src/main/java/quintessence/content/` | Definizioni e registrazioni di item, liquidi, blocchi, terreni e tech tree |
| `src/main/java/quintessence/maps/planet/` | Pianeta Athanor, biomi e generatore procedurale settori |
| `src/main/java/quintessence/world/` | Logiche di dominio condivise del mondo di gioco |
| `src/main/java/quintessence/world/blocks/` | Classi custom per blocchi industriali ed estrattivi |
| `src/main/java/quintessence/world/power/` | Logiche di rete elettrica dinamica, stabilità e accumulo |
| `src/test/java/quintessence/` | Test unitari Java (JUnit) |
| `assets/bundles/` | Localizzazioni IT/EN della mod |
| `assets/sprites/` | Sprite della mod (blocchi, item, icone) |
| `tools/` | Script Python di supporto al progetto (es. generazione sprite placeholder) |
| `tests/` | Test Python di fumo e smoke test di integrazione server Mindustry |
| `docs/` | Roadmap, changelog, decisioni, specifiche di design, riferimenti e piani milestone |
| `scripts/` | Script del framework `ai-dev-framework`: non si modificano qui |
| `gradle/` | Gradle Wrapper per build e test ripetibili |

## Da non toccare
- `scripts/`: script gestiti da `ai-dev-framework`; per aggiornarli si usa il kit dall'hub.
- `docs/LIBRERIE.md`: vista generata automaticamente dal kit.

## Albero
Generato da `python scripts/structure_sync.py` (profondità predefinita 3, senza `__init__.py` e senza i singoli file dentro i sottomoduli). Con `--check` segnala se l'albero o la tabella dei moduli sono disallineati.

Puoi annotare una riga aggiungendo `  # nota` in fondo: la nota resta al suo posto a ogni rigenerazione, finché il percorso esiste. Annota le cartelle, non i singoli file. Fuori dai marker non mettere un secondo albero: `docs_lint.py` lo segnala come errore.

<!-- STRUCTURE_TREE_START -->
```text
./
├── .agents/
│   ├── hooks.json
│   ├── rules/
│   ├── scripts/
│   └── skills/
│       ├── pubblica-repo/
│       ├── review-codice/
│       ├── review-docs/
│       └── review-test/
├── .ai-dev-framework.json
├── .github/
│   └── workflows/
├── .gitignore
├── AGENTS.md
├── assets/
│   ├── bundles/
│   └── sprites/
├── build.gradle.kts
├── docs/
│   ├── brainstorming_expansion.md
│   ├── CHANGELOG.md
│   ├── DECISIONS.md
│   ├── filiere_e_meccaniche_terzo_pianeta.md
│   ├── LIBRERIE.md
│   ├── plans/
│   ├── PROJECT_STRUCTURE.md
│   ├── reference/
│   └── ROADMAP.md
├── gradle/
│   └── wrapper/
├── gradlew
├── gradlew.bat
├── icon.png
├── mod.hjson
├── pyproject.toml
├── README.md
├── scripts/
│   ├── bundle_docs.py
│   ├── change_impact_snapshot.py
│   ├── codebase_size.py
│   ├── context_budget_audit.py
│   ├── dev_orchestrator.py
│   ├── docs_lint.py
│   ├── framework_check.py
│   ├── git_gate.py
│   ├── project_structure_snapshot.py
│   ├── repo_clean.py
│   ├── secret_audit.py
│   └── structure_sync.py
├── settings.gradle.kts
├── src/
│   ├── main/
│   │   └── java/
│   └── test/
│       └── java/
├── tests/
│   ├── conftest.py
│   ├── test_fumo.py
│   └── test_mod_smoke.py
└── tools/
    └── gen_placeholder_sprites.py
```
<!-- STRUCTURE_TREE_END -->
