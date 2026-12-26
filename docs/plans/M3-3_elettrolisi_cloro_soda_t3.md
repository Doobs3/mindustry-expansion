# Piano M3-3: Elettrolisi dell'Acqua e Cella Cloro-Soda

> Stato: completato (archivio storico)

Specifica di implementazione per la terza fase del Tier 3 su Athanor secondo [ATHANOR_MECHANICS.md](../ATHANOR_MECHANICS.md#33-elettrolisi-dellacqua-purificata-e-gestione-asimmetrica-t3t4) (§3.1, §3.3).

## 1. Obiettivo
Introdurre i fluidi/gas elettrochimici `hydrogen`, `ozone`, `chlorine`, `caustic-soda` e gli impianti bifase ad uscite fisse separate `electrolyzer-cell` e `chlor-alkali-cell` (abbinati a `flare-vent` contro il blocco asimmetrico).

## 2. Prerequisiti
- Sotto-milestone M3-2 completata (`flare-vent` e `vented-liquid-tank` disponibili).

## 3. Fuori perimetro
- Reattore di sintesi `Acido (T4)` da Cloro + Idrogeno (Milestone M4).
- Neutralizzazione scorie chimiche T4 e bonifica unità Hazmat (Milestone M4).

## 4. Valori provvisori
Tutti i parametri numerici risiedono in `quintessence.Balance`.

| Costante in `Balance.java` | Valore | Fonte / Motivazione |
|---|---|---|
| `ELECTROLYZER_POWER_KW` / `WATER_USAGE` | `450.0f` / `0.25f` | Cella elettrolitica acqua 3x3 (§3.3, §5.1). |
| `ELECTROLYZER_H2_OUTPUT` / `O3_OUTPUT` | `0.20f` / `0.10f` | Uscite fisse separate (`liquidOutputDirections = {1, 3}`). |
| `CHLOR_ALKALI_POWER_KW` / `WATER_USAGE` | `350.0f` / `0.20f` | Cella cloro-soda 3x3 (§3.3, §5.1). |
| `CHLOR_ALKALI_CL2_OUTPUT` / `NAOH_OUTPUT` | `0.15f` / `0.15f` | Produzione `chlorine` + `caustic-soda` da `mineral-salt`. |

## 5. Passi
1. Registrare `hydrogen`, `ozone`, `chlorine`, `caustic-soda` in `QuintessenceLiquids.java`.
2. Registrare `electrolyzer-cell` e `chlor-alkali-cell` in `QuintessenceTier3Blocks.java` con `rotate = true` e `liquidOutputDirections = new int[]{1, 3}`.
3. Collegare nodi tech tree in `QuintessenceTier3TechTree.java`, aggiungere sprite, bundle IT/EN e ricette `water-electrolysis` e `chlor-alkali-electrolysis` in `docs/data/athanor_recipes.json` (con `"sink": true` su `ozone` e `caustic-soda`).
4. Estendere `tests/test_mod_smoke.py` per verificare i contenuti su server headless v160.

## 6. Casi di test
| Caso | Input | Atteso | Fonte |
|---|---|---|---|
| Validazione catalogo cloro-soda/elettrolisi | `athanor_recipes.json` | 0 anomalie in `--strict-planned` | `validate_recipes.py` |
| Presenza gas e blocchi su server v160 | Dump `ContentReport` | `hydrogen`, `ozone`, `chlorine`, `caustic-soda`, `electrolyzer-cell`, `chlor-alkali-cell` presenti | `test_t3_content_present` |

## 7. Verifica finale
```powershell
.\gradlew.bat test
.\gradlew.bat deploy
python -m pytest
python tools/validate_recipes.py --strict-planned
```

## 8. Fatto quando
1. Tutti i fluidi/gas e blocchi elettrochimici compaiono nel `ContentReport` e nel tech tree.
2. Build Desktop + Android D8 verde.

## 9. Commit proposto
Integrato nel commit unico di chiusura Milestone M3 (`feat(t3): petrolio, bauxite, cloro-soda, pressione e bio-celle (T1)`).
