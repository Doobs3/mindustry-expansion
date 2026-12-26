# Piano M3-4: Biomeccanica e Celle Bio-Reattore Modulari

> Stato: completato (archivio storico)

Specifica di implementazione per la quarta fase del Tier 3 su Athanor secondo [ATHANOR_MECHANICS.md](../ATHANOR_MECHANICS.md#6-biomeccanica-bio-reattore-e-nuove-filiere-biologiche) (§6.1, §6.2).

## 1. Obiettivo
Introdurre i `bio-nutrients` (T2, da `nutrient-mixer`), la `bioplastic` (T3) e la classe `BioReactorCellBlock` per le celle aggregate 2x2 `bioplastic-cell` e `biogas-cell`, con buffer condiviso di nutrienti, bonus cluster `+5%` per cella aggiuntiva (cap `+25%` a 6 celle) e macchina a stati della coltura viva (nominale, stasi 10%, deperimento 30s, riavvio a shock 2x potenza per 5s).

## 2. Prerequisiti
- Sotto-milestone M3-2 completata (`naphtha` e `bitumen` disponibili).

## 3. Fuori perimetro
- `bio-filter-cell` T4 (acidi esausti -> acqua purificata).
- `offshore-bio-farm` e `algal-biomass` (Milestone M4 / T2).

## 4. Valori provvisori
Tutti i parametri numerici risiedono in `quintessence.Balance`.

| Costante in `Balance.java` | Valore | Fonte / Motivazione |
|---|---|---|
| `NUTRIENT_MIXER_POWER_KW` / `WATER_USAGE` / `OUTPUT` | `80.0f` / `0.15f` / `0.15f` | Miscelatore nutrienti 2x2 T2 (§6.2). |
| `BIOPLASTIC_CELL_POWER_KW` / `NAPHTHA_USAGE` | `160.0f` / `0.15f` | Macro-cella bioplastica 2x2 T3 (§6.2). |
| `BIOGAS_CELL_POWER_KW` / `BITUMEN_USAGE` / `LPG_OUTPUT` / `BRINE_OUTPUT` | `140.0f` / `0.20f` / `0.15f` / `0.10f` | Macro-cella bio-gassificazione 2x2 T3 (§6.2). |
| `BIO_CLUSTER_BONUS_PER_CELL` / `BIO_CLUSTER_MAX_BONUS` | `0.05f` / `0.25f` | Bonus cluster fino a 6 celle (§6.1). |
| `BIO_STASIS_NUTRIENT_FACTOR` | `0.10f` | Consumo vitale ridotto in stasi (§6.1). |
| `BIO_DRY_COLLAPSE_SECONDS` / `BIO_SHOCK_RESTART_SECONDS` / `BIO_SHOCK_POWER_MULTIPLIER` | `30.0f` / `5.0f` / `2.0f` | Collasso a secco e riavvio a shock (§6.1). |

## 5. Passi
1. Creare `BioReactorModel.java` e `BioReactorModelTest.java`.
2. Registrare `bio-nutrients` e `bioplastic`.
3. Implementare `BioReactorCellBlock.java` con equalizzazione nutrienti nel cluster connesso, ricalcolo su `onProximityUpdate`/`onRemoved` e `consumePowerDynamic` per il riavvio a shock.
4. Registrare `nutrient-mixer`, `bioplastic-cell` e `biogas-cell` in `QuintessenceTier3Blocks.java`, aggiornare tech tree, sprite, bundle IT/EN e `docs/data/athanor_recipes.json`.

## 6. Casi di test
| Caso | Input | Atteso | Fonte |
|---|---|---|---|
| Bonus efficienza cluster | `clusterSize`: `0,1,2,3,6,9` | `1.00, 1.00, 1.05, 1.10, 1.25, 1.25` | Specifica §6.1 |
| Fusione e specializzazione esclusiva | Coppie uguali/diverse/`NONE` | Fusione solo su stessa specializzazione non-`NONE` | Specifica §6.1 |
| Macchina a stati coltura viva | `NOMINAL` -> `STASIS` -> `DRYING` (30s) -> `DORMANT` -> `SHOCK_RESTART` (5s, 2x) -> `NOMINAL` | Tutte le transizioni e fattori conformi | Specifica §6.1 |

## 7. Verifica finale
```powershell
.\gradlew.bat test
.\gradlew.bat deploy
python -m pytest
python tools/validate_recipes.py --strict-planned
```

## 8. Fatto quando
1. `BioReactorModelTest` verde e prova di rottura verificata.
2. Build Desktop + Android D8 e smoke test server Mindustry v160 verdi.

## 9. Commit proposto
Integrato nel commit unico di chiusura Milestone M3 (`feat(t3): petrolio, bauxite, cloro-soda, pressione e bio-celle (T1)`).
