# Piano M2-1: Dissalatore, Acqua Purificata, Sale Minerale e Silicio Industriale

> Stato: completato (archivio storico)

Implementa la prima fase del Tier 2 secondo le specifiche di [ATHANOR_MECHANICS.md](../ATHANOR_MECHANICS.md#31-ciclo-dellacqua-e-utilizzo-del-sale) (§3.1) e [Sezione 4.1](../ATHANOR_MECHANICS.md#41-silicio-industriale-e-rame-tier-1--tier-2).

## Sommario
- [1. Obiettivo](#1-obiettivo)
- [2. Prerequisiti](#2-prerequisiti)
- [3. Fuori perimetro](#3-fuori-perimetro)
- [4. Valori provvisori](#4-valori-provvisori)
- [5. Passi](#5-passi)
- [6. Casi di Test](#6-casi-di-test)
- [7. Verifica Finale](#7-verifica-finale)

## 1. Obiettivo
Registrare le prime risorse e strutture di trasformazione del Tier 2 sul pianeta Athanor:
- Liquido raffinato: **Acqua Purificata** (`purified-water`).
- Solido raffinato: **Sale Minerale** (`mineral-salt`).
- Struttura chimica bifase: **Dissalatore** (`desalinator`, 2x2, Salamoia + Energia -> Acqua Purificata + Sale Minerale, con hard-lock a buffer saturo).
- Struttura termoelettrica: **Fornace ad Arco per Silicio** (`silicon-arc-furnace`, 2x2, Sabbia + Carbone + Energia -> Silicio Industriale vanilla `Items.silicon`).
- Estensione dell'Albero Tecnologico di Athanor con i nuovi nodi e ricette di ricerca.

## 2. Prerequisiti
- Milestone M1 completata e validata.
- Eseguire prima di iniziare:
  ```powershell
  .\gradlew.bat test
  python -m pytest tests/test_mod_smoke.py -m mod_smoke
  ```

## 3. Fuori perimetro
- Metallurgia avanzata dell'Acciaio e della Grafite (demandati a M2-2).
- Vetro tecnico e tubazioni/nastri corazzati T2 (demandati a M2-2).
- Rete elettrica dinamica, Sezionatori di frequenza e Volani (demandati a M2-3).
- Centrale ad Alta Pressione e Cogenerazione a Vapore (demandati a M2-4).

## 4. Valori provvisori
Tutti i parametri numerici risiedono in `quintessence.Balance`.

| Costante in `Balance.java` | Valore | Fonte / Motivazione |
|---|---|---|
| `MINERAL_SALT_COST` | `0.8f` | Costo/tempo di costruzione base per intermedi solidi T2. |
| `MINERAL_SALT_HARDNESS` | `1` | Durezza cristallina salgemma base. |
| `PURIFIED_WATER_VISCOSITY` | `0.5f` | Viscosità acqua pura standard (inferiore a salamoia 0.55f, §3.1). |
| `PURIFIED_WATER_TEMPERATURE` | `0.5f` | Temperatura ambiente neutra. |
| `PURIFIED_WATER_HEAT_CAPACITY` | `0.5f` | Capacità termica refrigerante (coolant = true). |
| `DESALINATOR_POWER_KW` | `90.0f` | Consumo elettrico impianto chimico 2x2 (1.5 power units). |
| `DESALINATOR_CRAFT_TIME` | `80.0f` | Tempo ciclo 1.33 s @ 60 FPS per frazionamento salino. |
| `DESALINATOR_BRINE_USAGE` | `0.2f` | Consumo salamoia per tick (12 unità/s, 16 unità per ciclo). |
| `DESALINATOR_PURIFIED_WATER_OUTPUT` | `0.15f` | Erogazione acqua purificata per tick (9 unità/s, resa 75%). |
| `SILICON_ARC_FURNACE_POWER_KW` | `120.0f` | Consumo elettrico elevato 2x2 per arco voltaico (2.0 power units, §4.1). |
| `SILICON_ARC_FURNACE_CRAFT_TIME` | `40.0f` | Tempo ciclo 0.67 s @ 60 FPS (output 1.5 item/s). |
| `TECH_COST_DESALINATOR_IRON` | `80` | Requisito sblocco tech tree dissalatore (ferro). |
| `TECH_COST_DESALINATOR_COPPER` | `60` | Requisito sblocco tech tree dissalatore (rame). |
| `TECH_COST_SILICON_FURNACE_IRON` | `90` | Requisito sblocco tech tree fornace silicio (ferro). |
| `TECH_COST_SILICON_FURNACE_COPPER` | `70` | Requisito sblocco tech tree fornace silicio (rame). |

## 5. Passi

### Passo 1: Costanti di bilanciamento in Balance.java
Aggiungere a `src/main/java/quintessence/Balance.java` i parametri di viscosità, consumi, rese e costi di ricerca sopra definiti.
- Verifica: `.\gradlew.bat compileJava` ha successo.

### Passo 2: Definizione Item e Liquido T2
- In `src/main/java/quintessence/QuintessenceItems.java`:
  - `mineralSalt = new Item("mineral-salt", Color.valueOf("f2e9e4"))`: `cost = Balance.MINERAL_SALT_COST`, `hardness = Balance.MINERAL_SALT_HARDNESS`.
- In `src/main/java/quintessence/QuintessenceLiquids.java`:
  - `purifiedWater = new Liquid("purified-water", Color.valueOf("4da6ff"))`: `viscosity = Balance.PURIFIED_WATER_VISCOSITY`, `temperature = Balance.PURIFIED_WATER_TEMPERATURE`, `heatCapacity = Balance.PURIFIED_WATER_HEAT_CAPACITY`, `coolant = true`.
- Verifica: `.\gradlew.bat compileJava` ha successo.

### Passo 3: Definizione Blocchi T2 in QuintessenceBlocks
In `src/main/java/quintessence/world/QuintessenceBlocks.java`:
- `desalinator`: `GenericCrafter` 2x2:
  - `requirements(Category.crafting, ItemStack.with(QuintessenceItems.iron, 40, Items.copper, 30))`
  - `craftTime = Balance.DESALINATOR_CRAFT_TIME`
  - `consumePower(Balance.kWToPower(Balance.DESALINATOR_POWER_KW))`
  - `consumeLiquid(QuintessenceLiquids.brine, Balance.DESALINATOR_BRINE_USAGE)`
  - `outputLiquid = new LiquidStack(QuintessenceLiquids.purifiedWater, Balance.DESALINATOR_PURIFIED_WATER_OUTPUT)`
  - `outputItem = new ItemStack(QuintessenceItems.mineralSalt, 1)`
  - `hasLiquids = true`, `hasItems = true`
- `siliconArcFurnace`: `GenericCrafter` 2x2:
  - `requirements(Category.crafting, ItemStack.with(QuintessenceItems.iron, 45, Items.copper, 35))`
  - `craftTime = Balance.SILICON_ARC_FURNACE_CRAFT_TIME`
  - `consumePower(Balance.kWToPower(Balance.SILICON_ARC_FURNACE_POWER_KW))`
  - `consumeItems(new ItemStack(Items.sand, 2), new ItemStack(Items.coal, 1))`
  - `outputItem = new ItemStack(Items.silicon, 1)`
  - `hasItems = true`
- Verifica: `.\gradlew.bat compileJava` compila senza errori.

### Passo 4: Tech Tree e ShownPlanets
In `src/main/java/quintessence/content/QuintessenceTechTree.java`:
- Aggiungere `QuintessenceItems.mineralSalt`, `QuintessenceLiquids.purifiedWater`, `QuintessenceBlocks.desalinator`, `QuintessenceBlocks.siliconArcFurnace` all'array `athanorContent`.
- Inserire nel tech tree di Athanor:
  - Sotto `ironConduit`: nodo `desalinator` (costo: `Balance.TECH_COST_DESALINATOR_IRON` ferro, `Balance.TECH_COST_DESALINATOR_COPPER` rame).
  - Sotto `copperSmelter`: nodo `siliconArcFurnace` (costo: `Balance.TECH_COST_SILICON_FURNACE_IRON` ferro, `Balance.TECH_COST_SILICON_FURNACE_COPPER` rame).
  - Nodi di produzione: `nodeProduce(QuintessenceLiquids.purifiedWater)`, `nodeProduce(QuintessenceItems.mineralSalt)`, `nodeProduce(Items.silicon)`.
- Verifica: `.\gradlew.bat compileJava` ha successo.

### Passo 5: Bundle di localizzazione
Aggiungere etichette in `assets/bundles/bundle.properties` e `bundle_it.properties`:
- `item.quintessence-mineral-salt.name`
- `liquid.quintessence-purified-water.name`
- `block.quintessence-desalinator.name` e `.description`
- `block.quintessence-silicon-arc-furnace.name` e `.description`
- Verifica: file UTF-8 validi.

### Passo 6: Generazione Sprite Placeholder
Eseguire `tools/gen_placeholder_sprites.py` per creare in `assets/sprites/`:
- `item-mineral-salt.png` e `mineral-salt.png` (32x32, bianco sale cristallino).
- `liquid-purified-water.png` e `purified-water.png` (32x32, ciano limpido brillante).
- `block-desalinator.png` e `desalinator.png` (64x64, struttura chimica con serbatoio).
- `block-silicon-arc-furnace.png` e `silicon-arc-furnace.png` (64x64, fornace scura con finestra ad arco elettrico).
- Verifica: tutti i file PNG esistono con dimensione > 0 byte.

### Passo 7: Test Unitario JUnit
Estendere `src/test/java/quintessence/ItemsTest.java` e `BlocksBalanceTest.java`:
- Verifica proprietà fisiche di `purifiedWater` e `mineralSalt`.
- Verifica rapporto di resa del dissalatore (75% recupero idrico).
- Verifica consumi energetici e presenza componenti.
- Verifica: `.\gradlew.bat test` passa.

### Passo 8: Smoke Test Headless
Estendere `tests/test_mod_smoke.py`:
- `test_t2_phase1_content_present`: verifica presenza nel dump JSON di `quintessence-mineral-salt`, `quintessence-purified-water`, `quintessence-desalinator`, `quintessence-silicon-arc-furnace`.
- Verifica: `python -m pytest tests/test_mod_smoke.py -m mod_smoke` passa.

## 6. Casi di Test

| Caso | Input | Risultato atteso | Fonte |
|---|---|---|---|
| Viscosità Acqua Purificata | `Balance.PURIFIED_WATER_VISCOSITY` | `0.5f` | Specifica §3.1 (inferiore a salamoia 0.55f) |
| Capacità Refrigerante Acqua Purificata | `Balance.PURIFIED_WATER_HEAT_CAPACITY` | `0.5f` | Specifica §3.1 (coolant attivo) |
| Resa Frazione Idrica Dissalatore | `Balance.DESALINATOR_PURIFIED_WATER_OUTPUT / Balance.DESALINATOR_BRINE_USAGE` | `0.75f` (75%) | Specifica §3.1 / Bilancio di massa |
| Consumo Energetico Fornace Arco Silicio | `Balance.SILICON_ARC_FURNACE_POWER_KW` | `120.0f` (> coal gen 150 kW * 0.55) | Specifica §4.1 (alto carico elettrico T2) |
| Output Misto Dissalatore | Istanza `desalinator` | `outputItem != null && outputLiquid != null` | Requisito architetturale bifase |
| Registrazione Risorse T2 Server v160 | Dump report JSON server headless | Presenza `quintessence-mineral-salt` e `quintessence-purified-water` | Smoke test server v160 |
| Registrazione Blocchi T2 Server v160 | Dump report JSON server headless | Presenza `quintessence-desalinator` e `quintessence-silicon-arc-furnace` | Smoke test server v160 |
| Copertura Tech Tree T2 | Ispezione tech tree Athanor | Nodi `desalinator`, `siliconArcFurnace`, `mineralSalt`, `purifiedWater` collegati | Decisione 0008 |

## 7. Verifica Finale
```powershell
.\gradlew.bat test
.\gradlew.bat deploy
python -m pytest tests/test_mod_smoke.py -m mod_smoke
python scripts/framework_check.py
python scripts/docs_lint.py .
```

