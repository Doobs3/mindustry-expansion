# Piano M3-2: Frazionamento Petrolio, Generazione T3 e Pressione Idraulica

> Stato: completato (archivio storico)

Specifica di implementazione per la seconda fase del Tier 3 su Athanor secondo [ATHANOR_MECHANICS.md](../ATHANOR_MECHANICS.md#32-raffinazione-frazionata-del-petrolio-t3) (§3.2, §5.1, §5.2, §8, §9.2.B).

## 1. Obiettivo
Implementare la filiera degli idrocarburi (`crude-oil`, `lpg`, `naphtha`, `bitumen`), la `FractionalDistillationTower` dipendente dalla pesantezza del settore, la generazione T3 (`gas-turbine` con booster ozono opzionale, `naphtha-generator`) e la logistica fluidi pressurizzata a hop (`pressurized-conduit`, `hydraulic-booster-pump`, `gas-compressor`, `flare-vent`, `vented-liquid-tank`).

## 2. Prerequisiti
- Sotto-milestone M3-1 completata (giacimenti e `oil-extractor`).

## 3. Fuori perimetro
- Cracking termico del bitume T4 (`cracking-unit`).
- Piattaforme petrolifere offshore e chiatte cisterna (Milestone M4).

## 4. Valori provvisori
Tutti i parametri numerici risiedono in `quintessence.Balance`.

| Costante in `Balance.java` | Valore | Fonte / Motivazione |
|---|---|---|
| `DISTILLATION_TOWER_POWER_KW` / `CRUDE_USAGE` / `TOTAL_OUTPUT` | `180.0f` / `0.30f` / `0.30f` | Bilancio massa torre di distillazione (§3.2). |
| `OIL_LIGHT_LPG_SHARE` / `OIL_HEAVY_LPG_SHARE` / `OIL_NAPHTHA_SHARE` | `0.45f` / `0.15f` / `0.40f` | Split lineare in base a `heaviness` (§3.2). |
| `GAS_TURBINE_KW` / `OZONE_BOOST` / `WARMUP_SPEED` | `1200.0f` / `1.25f` / `0.08f` | Turbina a gas di picco con ozono (§5.1). |
| `NAPHTHA_GENERATOR_KW` / `USAGE` | `900.0f` / `0.25f` | Generatore termico continuo a nafta (§5.1). |
| `PRESSURIZED_CONDUIT_CAPACITY` / `PRESSURE` / `MAX_HOPS` | `32.0f` / `1.25f` / `48` | Modello locale discreto hop (§8). |
| `HYDRAULIC_BOOSTER_POWER_KW` / `GAS_COMPRESSOR_POWER_KW` | `40.0f` / `110.0f` | Rilancio separato liquidi vs gas (§8, §9.2.B). |
| `FLARE_VENT_RATE` / `VENTED_TANK_CAPACITY` / `OVERFLOW_RATIO` | `0.60f` / `1500.0f` / `0.995f` | Prevenzione clogging uscite e serbatoi (§8). |

## 5. Passi
1. Creare `OilFractionModel.java`, `HydraulicPressureModel.java` e relative suite JUnit (`OilFractionModelTest`, `HydraulicPressureModelTest`).
2. Registrare `crude-oil`, `lpg`, `naphtha`, `bitumen` in `QuintessenceLiquids.java`.
3. Implementare `FractionalDistillationTower.java`, `GasTurbineGenerator.java`, `HydrocarbonGenerator.java`, `PressurizedConduit.java`, `PressureBoosterBlock.java`, `FlareVentBlock.java`, `VentedLiquidTank.java`.
4. Registrare i blocchi in `QuintessenceTier3Blocks.java`, collegare il tech tree in `QuintessenceTier3TechTree.java`, aggiungere sprite, bundle IT/EN e ricette in `docs/data/athanor_recipes.json`.

## 6. Casi di test
| Caso | Input | Atteso | Fonte |
|---|---|---|---|
| Conservazione massa distillazione | `total=0.30`, `heaviness=0..1` (inclusi clamp) | Somma frazioni = `0.30`, split lineare | Specifica §3.2 |
| Booster ozono turbina gas | `(hasLpg, hasOzone)` | `0.00` senza GPL, `1.00` base, `1.25` con ozono | Specifica §5.1 |
| Propagazione hop e separazione liquidi/gas | `neighborHops`, `isSource`, `gasOnly` | Decremento `-1`, stop a `0`, reset sorgente, filtro gas/liquidi | Specifica §8 |
| Sfiato serbatoio | Soglia `99.5%` | `0.0` sotto soglia, cap `maxVentPerTick * delta` sopra soglia | Specifica §8 |

## 7. Verifica finale
```powershell
.\gradlew.bat test
.\gradlew.bat deploy
python -m pytest
python tools/validate_recipes.py --strict-planned
```

## 8. Fatto quando
1. `OilFractionModelTest`, `HydraulicPressureModelTest` e `Tier3ProcessModelTest` sono verdi.
2. Build/dex Android D8 e smoke test server Mindustry v160 verdi.

## 9. Commit proposto
Integrato nel commit unico di chiusura Milestone M3 (`feat(t3): petrolio, bauxite, cloro-soda, pressione e bio-celle (T1)`).
