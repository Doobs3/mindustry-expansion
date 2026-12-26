# Piano M3-1: Giacimenti, Estrazione e Metallurgia Tier 3

> Stato: completato (archivio storico)

Specifica di implementazione per la prima fase del Tier 3 su Athanor secondo [ATHANOR_MECHANICS.md](../ATHANOR_MECHANICS.md#2-minerali-grezzi-estratti-dal-terreno) (§2, §4.2, §9.2.E).

## 1. Obiettivo
Introdurre giacimenti T3 (bauxite a pavimento/parete, piombo a pavimento, sale minerale raro su saline), estrazione pesante con input fluidi obbligatori (`pneumatic-drill`, `large-plasma-bore`, `rotary-pump`, `oil-extractor`), metallurgia T3 (`hardened-steel-furnace`, `bauxite-electrolyzer`) e accumulo ad alta capacità (`lead-battery`).

## 2. Prerequisiti
- Milestone M2 completata (`M2-1`..`M2-4`).
- Controlli verdi: `.\gradlew.bat test`, `python -m pytest`, `python tools/validate_recipes.py`.

## 3. Fuori perimetro
- Lisciviazione acida della bauxite e gestione scorie chimiche (Milestone M4).
- Estrazione offshore petrolio con chiatta cisterna (Milestone M4).

## 4. Valori provvisori
Tutti i parametri numerici risiedono in `quintessence.Balance`.

| Costante in `Balance.java` | Valore | Fonte / Motivazione |
|---|---|---|
| `BAUXITE_HARDNESS` | `3` | Durezza giacimento bauxite T3 (§2). |
| `HARDENED_STEEL_COST` / `ALUMINIUM_COST` | `1.6f` / `1.4f` | Costo costruttivo leghe T3 (§4.2). |
| `PNEUMATIC_DRILL_POWER_KW` / `TIME` | `60.0f` / `240.0f` | Trivella pneumatica 2x2 (§9.2.E). |
| `PNEUMATIC_DRILL_BRINE_EFFICIENCY` / `PURIFIED_EFFICIENCY` | `0.65f` / `1.0f` | Resa condizionata dal fluido (§9.2.E). |
| `LARGE_PLASMA_BORE_POWER_KW` / `RANGE` | `120.0f` / `6` | Perforatore da parete 2x2 (§9.2.E). |
| `ROTARY_PUMP_POWER_KW` / `AMOUNT` | `30.0f` / `0.25f` | Pompa rotativa 2x2 (§9.2.E). |
| `OIL_EXTRACTOR_POWER_KW` / `STEAM_USAGE` / `AMOUNT` | `180.0f` / `0.15f` / `0.25f` | Estrattore petrolio con iniezione vapore (§9.2.E). |
| `HARDENED_STEEL_FURNACE_POWER_KW` / `CRAFT_TIME` | `250.0f` / `75.0f` | Fornace acciaio temprato 3x3 (§4.2). |
| `BAUXITE_ELECTROLYZER_POWER_KW` / `CRAFT_TIME` | `600.0f` / `60.0f` | Elettrolisi diretta bauxite 1:1 (§4.2, §5.1). |
| `LEAD_BATTERY_CAPACITY` / `HEALTH` | `6000.0f` / `320` | Batteria grande 2x2 al piombo (§9.2.C). |

## 5. Passi
1. Aggiungere costanti T3 e `Tier3ProcessModel` con test JUnit (`Tier3ProcessModelTest`, `BlocksBalanceTest`).
2. Registrare `bauxite`, `hardened-steel`, `aluminium` in `QuintessenceItems.java` e giacimenti `ore-bauxite-*`, `ore-lead-*`, `ore-mineral-salt`, `ore-wall-bauxite`, `athanor-crude-oil`, `athanor-oil-shale` in `QuintessenceEnvironment.java`.
3. Estendere `AthanorBiome.java` e `AthanorPlanetGenerator.java` per generare i nuovi giacimenti.
4. Implementare `FluidScaledPurityDrill.java` e registrare i blocchi in `QuintessenceTier3Blocks.java` e `QuintessenceTier3TechTree.java`.
5. Aggiornare sprite, bundle IT/EN, `docs/data/athanor_recipes.json` e smoke test `tests/test_mod_smoke.py`.

## 6. Casi di test
| Caso | Input | Atteso | Fonte |
|---|---|---|---|
| Efficienza Pneumatic Drill | `(purified, brine)`: `(F,F)`, `(F,T)`, `(T,F)`, `(T,T)` | `0.00`, `0.65`, `1.00`, `0.65` | Specifica §9.2.E |
| Soglie generazione Bauxite/Piombo/Sale/Petrolio | Valori appena sotto/sopra soglia | `false` / `true` coerenti | `Balance.java` |
| Copertura contenuti server headless | Dump `ContentReport` | Tutti gli item, giacimenti e blocchi M3-1 presenti | `test_t3_content_present` |

## 7. Verifica finale
```powershell
.\gradlew.bat test
.\gradlew.bat deploy
python -m pytest
python tools/validate_recipes.py --strict-planned
```

## 8. Fatto quando
1. Tutti i test JUnit (`Tier3ProcessModelTest`, `PlanetTest`, `ItemsTest`, `BlocksBalanceTest`, `TechTreeIntegrityTest`) sono verdi.
2. `.\gradlew.bat deploy` compila Desktop + Android D8 senza errori.
3. Smoke test server Mindustry v160 e validatore catalogo verdi.

## 9. Commit proposto
Integrato nel commit unico di chiusura Milestone M3 (`feat(t3): petrolio, bauxite, cloro-soda, pressione e bio-celle (T1)`).
