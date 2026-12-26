# Piano M1-4: Blocchi di Logistica, Energia, Estrazione e Trasformazione Tier 1

> Stato: completato (archivio storico)

Implementa i blocchi operativi del Tier 1 per il pianeta Athanor secondo [ATHANOR_MECHANICS.md](../ATHANOR_MECHANICS.md) e le [Decisioni 0005](../DECISIONS.md#0005--standard-logistico-base-da-serpulo-e-rete-elettrica-ibrida-radialeortogonale) e [0006](../DECISIONS.md#0006--sistema-estrattivo-ibrido-paretepavimento-con-input-operativi-obbligatori).

## 1. Obiettivo
Registrare il set completo di blocchi funzionali di Tier 1: logistica solidi (nastri, router, giunzioni), logistica fluidi (tubi e snodi), distribuzione elettrica (nodi e pannelli solari), generazione termica (generatore a carbone flessibile con salamoia), estrazione (trivella meccanica a purezza e plasma bore da parete), lavorazione (fornaci di fusione e separatore rottami) e il Nucleo (Core) iniziale.

## 2. Prerequisiti
- Piano `M1-3_pianeta_e_generatore.md` completato.
- Eseguire prima di iniziare:
  ```powershell
  .\gradlew.bat test
  python -m pytest tests/test_mod_smoke.py -m mod_smoke
  ```

## 3. Fuori perimetro
- Blocchi di Tier 2+ (Fonderia ad arco, Dissalatore, Acciaierie, Sezionatori di frequenza).
- Nastri per macromoduli 2x2 (demandati a Tier 4).
- Unità mobili o torrette difensive complesse.

## 4. Valori provvisori
Tutti i parametri risiedono in `quintessence.Balance`.

| Costante in `Balance.java` | Valore | Fonte / Motivazione |
|---|---|---|
| `SOLAR_PANEL_KW` | `20.0f` | Generazione fotovoltaica passiva 1x1 (§5.1). |
| `COAL_GENERATOR_KW` | `150.0f` | Generazione termica base 2x2 (§5.1). |
| `COAL_GEN_BRINE_EFFICIENCY` | `0.55f` | Resa 55% per incrostazioni saline da salamoia (§5.1 / §5.2). |
| `DRILL_POWER_KW` | `15.0f` | Consumo elettrico obbligatorio trivella 2x2 (§9.2.E). |
| `PLASMA_BORE_POWER_KW` | `35.0f` | Consumo elettrico trivella a parete 1x1 (§9.2.E). |
| `SMELTER_SMOKE_TIME` | `60.0f` | Tempo ciclo fusione ferro/rame (1 sec @ 60 FPS). |

## 5. Passi

### Passo 1: Costanti Blocchi in Balance.java
Aggiungere a `src/main/java/quintessence/Balance.java` tutti i consumi elettrici, potenze e tempi di ciclo sopra elencati.
- Verifica: `.\gradlew.bat compileJava` ha successo.

### Passo 2: Logica Generatore a Flessibilità Idrica
Creare `src/main/java/quintessence/world/blocks/power/FlexibleThermalGenerator.java`:
- Estende `mindustry.world.blocks.power.ConsumeGenerator`.
- Accetta combustibile solido (`coal`) e liquido di raffreddamento opzionale.
- Se alimentato con `brine`, moltiplica l'output energetico per `Balance.COAL_GEN_BRINE_EFFICIENCY` (55%).
- Se non riceve liquidi o riceve fluidi puri, applica resa standard 100%.
- Verifica: `.\gradlew.bat compileJava` compila senza errori.

### Passo 3: Registrazione Logica e Strutture in QuintessenceBlocks
Creare `src/main/java/quintessence/world/QuintessenceBlocks.java`:
- **Logistica Solidi 1x1** (in ferro e rame):
  - `ironConveyor`: nastro base 1x1 (`requirements: iron/1`).
  - `ironRouter`, `ironJunction`, `ironDistributor` (2x2), `ironSorter`.
- **Logistica Fluidi** (in ferro):
  - `ironConduit`: tubo base (`requirements: iron/1`).
  - `ironLiquidRouter`, `ironLiquidJunction`.
- **Energia**:
  - `copperPowerNode`: nodo radiale (`requirements: copper/1, iron/2`).
  - `solarPanelBase`: pannello 1x1 (`generationType = Balance.SOLAR_PANEL_KW`).
  - `coalGenerator`: generatore 2x2 (`FlexibleThermalGenerator`, 150 kW nominali).
- **Estrazione Mineraria**:
  - `mechanicalDrill`: blocco `PurityDrill` 2x2 con consumo 15 kW obbligatorio.
  - `plasmaBore`: blocco `BeamDrill` da parete con consumo 35 kW.
  - `mechanicalPump`: pompa idraulica 1x1.
- **Fabbriche**:
  - `ironSmelter`: fonde `ironOre` + `coal` -> `iron` (resa 100%).
  - `copperSmelter`: fonde `copperOre` -> `copper` (resa 100%).
  - `scrapSeparator`: separa `scrap` -> frazioni di ferro, rame e sabbia.
- **Core Iniziale**:
  - `coreHearth`: CoreBlock 3x3 di atterraggio per Athanor (`unitType = UnitTypes.alpha`, capacità 2000 item).
Inizializzare in `QuintessenceMod.loadContent()`.
- Verifica: `.\gradlew.bat compileJava` ha successo.

### Passo 4: Sprite Placeholder e Bundle
- Aggiungere etichette in `assets/bundles/bundle.properties` e `bundle_it.properties` per ciascun nuovo blocco.
- Eseguire `tools/gen_placeholder_sprites.py` per generare gli sprite dei blocchi (32x32 per 1x1, 64x64 per 2x2, 96x96 per 3x3).
- Verifica: tutti i file PNG sono presenti in `assets/sprites/`.

### Passo 5: Test Unitario JUnit
Creare `src/test/java/quintessence/BlocksBalanceTest.java`:
- Verifica che `Balance.COAL_GEN_BRINE_EFFICIENCY` sia pari a 0.55f.
- Verifica che la potenza del generatore termico superi quella del pannello solare.
- Verifica: `.\gradlew.bat test` passa.

### Passo 6: Test Smoke Server
Estendere `tests/test_mod_smoke.py`:
- `test_t1_blocks_present`: verifica che il JSON esportato contenga tutti i blocchi T1 (`quintessence-iron-conveyor`, `quintessence-coal-generator`, `quintessence-iron-smelter`, `quintessence-core-hearth`).
- Verifica: `python -m pytest tests/test_mod_smoke.py -m mod_smoke` passa.

## 6. Casi di Test

| Caso | Input | Risultato atteso | Fonte |
|---|---|---|---|
| Efficienza Salamoia Generatore | `Balance.COAL_GEN_BRINE_EFFICIENCY` | `0.55f` | Specifica §5.1 |
| Resa Fornace Ferro | Input 1 Minerale Ferro + 1 Carbone | Output 1 Ferro | Specifica §4.2 |
| Consumo Elettrico Trivella | Trivella Meccanica 2x2 | Richiede fornitura continua 15 kW | Decisione 0006 |
| Presenza Core nel Server | Report blocchi server v160 | `quintessence-core-hearth` (size 3) | Decisione 0008 |

## 7. Verifica Finale
```powershell
.\gradlew.bat test
.\gradlew.bat deploy
python -m pytest tests/test_mod_smoke.py -m mod_smoke
python scripts/framework_check.py
python scripts/docs_lint.py .
```

## 8. Fatto Quando
1. Tutti i blocchi operativi T1 (logistica, energia, miniere, fonderie, core) sono registrati.
2. `FlexibleThermalGenerator` applica la penalità termica del 55% con salamoia.
3. Test unitari e smoke test di conformità sono verdi.
4. I controlli del framework sono verdi.

## 9. Commit Proposto
File: `src/main/java/quintessence/world/blocks/`, `src/test/java/quintessence/`, `assets/bundles/`, `assets/sprites/`, `tests/test_mod_smoke.py`.
Messaggio: `feat(blocks): aggiunti blocchi operativi, logistica e fonderie di Tier 1`
