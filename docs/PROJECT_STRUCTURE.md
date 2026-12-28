# Struttura del progetto

Per chi deve decidere dove mettere un file nuovo, o cercarne uno senza esplorare il repository. Consultalo prima di creare file o moduli nuovi e aggiornalo nello stesso commit.

## Dove va un file
Elenca sia le cartelle principali sia i sottomoduli applicativi, così è chiaro il confine di ciascuno.

| Cartella | Cosa ci va |
|---|---|
| `src/main/java/quintessence/` | Entrypoint (`QuintessenceMod`), bilanciamento (`Balance`), item (`QuintessenceItems`), liquidi (`QuintessenceLiquids`), unità (`QuintessenceUnits`), report smoke (`ContentReport`) |
| `src/main/java/quintessence/content/` | Registrazione pianeta Athanor (`QuintessencePlanets`) e albero tecnologico (`QuintessenceTechTree`, `QuintessenceTier3TechTree`, `QuintessenceTier4TechTree`, `QuintessenceTier5TechTree`) |
| `src/main/java/quintessence/maps/planet/` | Biomi (`AthanorBiome`) e generatore procedurale settori (`AthanorPlanetGenerator`) |
| `src/main/java/quintessence/world/` | Blocchi (`QuintessenceBlocks`, `QuintessenceTier3Blocks`, `QuintessenceTier4Blocks`, `QuintessenceTier5Blocks`), ambiente/giacimenti (`QuintessenceEnvironment`) e logica purezza (`Purity`) |
| `src/main/java/quintessence/world/blocks/` | Blocchi custom (`environment/`, `liquid/`, `logistics/`, `nuclear/`, `payload/`, `power/`, `production/`, `storage/`) |
| `src/main/java/quintessence/world/liquid/` | Modelli puri di pressione idraulica discreta a hop e sfiato serbatoi |
| `src/main/java/quintessence/world/logistics/` | Modello puro rete logistica Droni Cargo T4 (`CargoDroneModel`) |
| `src/main/java/quintessence/world/power/` | Modelli puri e controller di rete elettrica dinamica, cogenerazione a vapore, sicurezza nucleare/fallout (`NuclearSafetyModel`) e reattore a fusione (`FusionReactorModel`) |
| `src/main/java/quintessence/world/production/` | Modelli puri di frazionamento petrolio, bio-reattori modulari, efficienza T3/T4/T5 (`Tier5ProcessModel`), offshore e baie 4x4 |
| `src/test/java/quintessence/` | Test unitari Java (JUnit) |
| `assets/bundles/` | Localizzazioni IT/EN della mod |
| `assets/sprites/` | Sprite della mod (blocchi, item, icone) |
| `tools/` | Script Python di supporto al progetto (sprite placeholder, sincronizzazione sprite ambiente `sync_athanor_env_sprites.py`, validatore catalogo ricette `validate_recipes.py`) |
| `tests/` | Test Python di fumo e smoke test di integrazione server Mindustry |
| `docs/` | Roadmap, changelog, decisioni, specifica canonica `ATHANOR_MECHANICS.md`, dati verificabili (`data/`), piani milestone (`plans/`) e riferimenti vanilla (`reference/`) |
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
│       └── blocks/
├── build.gradle.kts
├── docs/
│   ├── ATHANOR_MECHANICS.md
│   ├── CHANGELOG.md
│   ├── data/
│   ├── DECISIONS.md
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
├── LICENSE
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
│   ├── test_mod_smoke.py
│   └── test_recipes_catalog.py
└── tools/
    ├── gen_placeholder_sprites.py
    ├── sync_athanor_env_sprites.py
    └── validate_recipes.py
```
<!-- STRUCTURE_TREE_END -->
