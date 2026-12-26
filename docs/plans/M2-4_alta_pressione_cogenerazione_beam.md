# Piano M2-4: Centrale ad Alta Pressione, Cogenerazione a Vapore, Condensatore e Dorsali Beam Node

> Stato: completato (archivio storico)

Specifica di implementazione per la quarta e ultima fase del Tier 2 su Athanor, secondo [ATHANOR_MECHANICS.md](../ATHANOR_MECHANICS.md#51-tabella-di-sintesi-delle-strutture-energetiche) (§5.1–§5.3) e le decisioni [0005](../DECISIONS.md#0005--standard-logistico-base-da-serpulo-e-rete-elettrica-ibrida-radialeortogonale) e [0008](../DECISIONS.md#0008--toolchain-naming-e-strategia-di-test-per-quintessence-athanor).

## 1. Obiettivo
Completare l'infrastruttura termica, di recupero cogenerativo e di trasmissione dorsale di Tier 2 su Athanor:
- **Fluidi gassosi vapore**: `steam` (vapore di processo ad alta energia) ed `exhaust-steam` (vapore esausto condensabile).
- **Centrale ad Alta Pressione** (`high-pressure-plant`, `HighPressureGenerator` 3x3): eroga `800 kW` continui accettando esclusivamente `purified-water` (stallo immediato a `0` in presenza di salamoia grezza).
- **Cogenerazione su forni pesanti T2** (`CogenerationCrafter`): `silicon-arc-furnace` e `steel-smelter` mantengono la ricetta base invariata e, se raffreddati con `purified-water`, generano `steam` in condotta con recupero energetico compreso tra il `15%` e il `25%` (`20.0%` e `19.2%`).
- **Turbina Cogenerativa a Vapore** (`steam-cogeneration-turbine`, `SteamCogenerationTurbine` 2x2): converte `steam` in `240 kW` elettrici ed espelle `exhaust-steam` senza esplodere in caso di mancato allaccio a valle.
- **Torre di Raffreddamento / Condensatore** (`cooling-tower`, `GenericCrafter` 2x2): ricondensa `exhaust-steam` nel `70%` di `purified-water` (`0.25 -> 0.175`).
- **Dorsali Beam Node** (`steel-beam-node` 1x1 range `12`, `steel-beam-tower` 3x3 range `24`, `AthanorBeamNode`): nodi ortogonali che completano la rete elettrica ibrida radiale/ortogonale della Decisione 0005.

## 2. Prerequisiti
- Sotto-milestone M2-3 completata e validata.
- Controlli preliminari verdi (`.\gradlew.bat test`, `python scripts/framework_check.py`, `python scripts/docs_lint.py .`).

## 3. Fuori perimetro
- Frazionamento del petrolio, elettrolisi e bauxite/alluminio (Milestone M3).
- Ciclo criogenico chiuso T4 e reattori nucleari/fusione (Milestone M4–M5).

## 4. Valori provvisori
Tutti i parametri numerici risiedono in `quintessence.Balance`.

| Costante in `Balance.java` | Valore | Fonte / Motivazione |
|---|---|---|
| `STEAM_TEMPERATURE` / `STEAM_HEAT_CAPACITY` | `0.85f` / `0.60f` | Proprietà termodinamiche vapore di processo T2. |
| `EXHAUST_STEAM_TEMPERATURE` / `EXHAUST_STEAM_HEAT_CAPACITY` | `0.65f` / `0.40f` | Proprietà vapore esausto post-turbina. |
| `HIGH_PRESSURE_PLANT_KW` | `800.0f` | Potenza continua Centrale ad Alta Pressione 3x3 (§5.1, §5.2). |
| `HIGH_PRESSURE_PLANT_ITEM_DURATION` | `45.0f` | Durata ciclo combustibile solido (tick). |
| `HIGH_PRESSURE_PLANT_WATER_USAGE` | `0.25f` | Consumo `purified-water` per tick. |
| `HIGH_PRESSURE_PLANT_HEALTH` | `480` | Robustezza strutturale 3x3 T2. |
| `SILICON_FURNACE_COOLING_WATER` / `SILICON_FURNACE_STEAM_OUTPUT` | `0.025f` / `0.025f` | Cogenerazione 20.0% su `silicon-arc-furnace` (§5.2, range 15–25%). |
| `STEEL_SMELTER_COOLING_WATER` / `STEEL_SMELTER_STEAM_OUTPUT` | `0.020f` / `0.020f` | Cogenerazione 19.2% su `steel-smelter` (§5.2, range 15–25%). |
| `STEAM_TURBINE_KW` | `240.0f` | Potenza recupero Turbina Cogenerativa 2x2 (§5.1: 200–350 kW). |
| `STEAM_TURBINE_STEAM_USAGE` / `STEAM_TURBINE_EXHAUST_OUTPUT` | `0.25f` / `0.25f` | Portata nominale vapore in ingresso e vapore esausto in uscita. |
| `STEAM_TURBINE_HEALTH` | `300` | Robustezza strutturale 2x2 T2. |
| `COOLING_TOWER_POWER_KW` | `30.0f` | Assorbimento ventilazione condensatore 2x2. |
| `COOLING_TOWER_CRAFT_TIME` | `60.0f` | Ciclo di riferimento condensatore (tick). |
| `COOLING_TOWER_EXHAUST_USAGE` | `0.25f` | Portata vapore esausto in ingresso per tick. |
| `COOLING_TOWER_WATER_OUTPUT` | `0.175f` | Recupero acqua purificata per tick (`0.25 * 0.70`). |
| `COOLING_TOWER_RECOVERY_RATIO` | `0.70f` | Fattore di ricircolo idrico 70% (§5.1, §5.3). |
| `COOLING_TOWER_HEALTH` | `280` | Robustezza strutturale 2x2 T2. |
| `STEEL_BEAM_NODE_RANGE` / `STEEL_BEAM_NODE_HEALTH` | `12` / `110` | Nodo ortogonale 1x1 (Decisione 0005, entro `maxRange = 30`). |
| `STEEL_BEAM_TOWER_RANGE` / `STEEL_BEAM_TOWER_HEALTH` | `24` / `360` | Torre dorsale ortogonale 3x3 (Decisione 0005, entro `maxRange = 30`). |
| `TECH_COST_HIGH_PRESSURE_PLANT_*` | `90 / 60 / 50` | Sblocco centrale alta pressione (acciaio / metavetro / silicio). |
| `TECH_COST_STEAM_TURBINE_*` | `60 / 70` | Sblocco turbina cogenerativa (acciaio / rame). |
| `TECH_COST_COOLING_TOWER_*` | `50 / 50` | Sblocco torre di raffreddamento (acciaio / metavetro). |
| `TECH_COST_STEEL_BEAM_NODE_*` | `35 / 25` | Sblocco nodo dorsale ortogonale (acciaio / silicio). |
| `TECH_COST_STEEL_BEAM_TOWER_*` | `80 / 50` | Sblocco torre dorsale ortogonale (acciaio / grafite). |

## 5. Passi

### Passo 1: Costanti in `Balance.java` e modello puro `SteamThermalModel`
- Aggiungere le costanti M2-4 in `src/main/java/quintessence/Balance.java`.
- Implementare `src/main/java/quintessence/world/power/SteamThermalModel.java` (logica pura senza dipendenze Arc/Mindustry).
- Verifica: `SteamThermalModelTest`, `BlocksBalanceTest`, `TechTreeIntegrityTest`, `ItemsTest`.

### Passo 2: Gas vapore e blocchi M2-4
- Registrare `steam` e `exhaustSteam` (`gas = true`) in `src/main/java/quintessence/QuintessenceLiquids.java`.
- Implementare `HighPressureGenerator.java`, `SteamCogenerationTurbine.java`, `AthanorBeamNode.java` e `CogenerationCrafter.java`.
- Registrare i 5 nuovi blocchi e convertire `siliconArcFurnace` e `steelSmelter` a `CogenerationCrafter` in `src/main/java/quintessence/world/QuintessenceBlocks.java`.

### Passo 3: Tech Tree, localizzazione IT/EN e sprite placeholder
- Estendere `src/main/java/quintessence/content/QuintessenceTechTree.java` (`athanorContent` e nodi ramo Energia / Risorse).
- Aggiornare `assets/bundles/bundle.properties` e `assets/bundles/bundle_it.properties`.
- Generare i 14 sprite placeholder in `assets/sprites/` tramite `tools/gen_placeholder_sprites.py`.

### Passo 4: Verifica integrata
- Estendere `tests/test_mod_smoke.py` con `test_t2_phase4_content_present` e nodi tech tree M2-4.
- Eseguire `.\gradlew.bat test`, `.\gradlew.bat deploy`, `python -m pytest`, `python scripts/framework_check.py`, `python scripts/docs_lint.py .`.

## 6. Casi di Test

| Caso | Input | Risultato atteso | Fonte |
|---|---|---|---|
| Tolleranza fluidi Alta Pressione | `purified=true/false`, `brine=true/false` | `1.0f` solo con `(true, false)`; `0.0f` in presenza di salamoia o assenza acqua | Specifica §5.1, §5.2 |
| Cogenerazione nominale forni | `eff=1.0`, `dt=2.0`, buffer capienti | `waterConsumed = 0.05f`, `steamProduced = 0.05f` | Specifica §5.2, §5.3 |
| Backpressure vapore e acqua parziale | `freeSteam = 0.01f` oppure `0.0f` | Scala proporzionalmente entrambi; a `0.0f` consuma `0.0f` senza bloccare il crafter | Specifica §5.3 |
| Input invalidi/nulli cogenerazione | `eff=0`, `dt=0`, `NaN`, `Infinity` | `(0.0f, 0.0f)`, nessun `NaN` | Invariante numerico |
| Percentuale recupero cogenerativo | Forno silicio `120 kW`, fonderia acciaio `100 kW` | `20.0%` e `19.2%`, entrambi nel range `[15%, 25%]` | Specifica §5.2 |
| Curva potenza Turbina a Vapore | `steam = 0`, `0.125`, `0.25`, `0.50` | `0 kW`, `120 kW`, `240 kW`, `240 kW` | Specifica §5.1 |
| Ricircolo Condensatore | `exhaust = 0.25`, `ratio = 0.70` | `0.175` (esatto 70%), clamp `ratio <= 1`, input `<= 0` o `NaN` -> `0.0f` | Specifica §5.1, §5.3 |
| Contenuti & Tech Tree M2-4 su Server v160 | Dump JSON server headless | Presenza `steam`, `exhaust-steam`, 5 blocchi M2-4 e relativi nodi tech tree | Smoke test headless |

## 7. Verifica Finale
```powershell
.\gradlew.bat test
.\gradlew.bat deploy
python -m pytest
python scripts/framework_check.py
python scripts/docs_lint.py .
```

## 8. Fatto Quando
1. Tutti i test JUnit (`SteamThermalModelTest`, `BlocksBalanceTest`, `TechTreeIntegrityTest`, `ItemsTest`, ecc.) sono verdi.
2. Il build Desktop + dexing Android D8 (`.\gradlew.bat deploy`) riesce senza errori.
3. Tutti gli smoke test su server headless Mindustry v160 e i controlli del framework passano.

## 9. Commit Proposto
File: `src/main/java/quintessence/Balance.java`, `src/main/java/quintessence/QuintessenceLiquids.java`, `src/main/java/quintessence/world/power/SteamThermalModel.java`, `src/main/java/quintessence/world/blocks/power/HighPressureGenerator.java`, `src/main/java/quintessence/world/blocks/power/SteamCogenerationTurbine.java`, `src/main/java/quintessence/world/blocks/power/AthanorBeamNode.java`, `src/main/java/quintessence/world/blocks/production/CogenerationCrafter.java`, `src/main/java/quintessence/world/QuintessenceBlocks.java`, `src/main/java/quintessence/content/QuintessenceTechTree.java`, `assets/bundles/bundle.properties`, `assets/bundles/bundle_it.properties`, `assets/sprites/*.png`, `src/test/java/quintessence/*Test.java`, `tests/test_mod_smoke.py`, `docs/plans/M2-4_alta_pressione_cogenerazione_beam.md`, `docs/ROADMAP.md`.
Messaggio: `feat(t2): centrale alta pressione, cogenerazione a vapore, condensatore e dorsali beam node (M2-4)`
