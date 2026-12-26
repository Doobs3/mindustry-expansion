# Piano M2-2: Metallurgia Tier 2 e Logistica Corazzata

> Stato: completato (archivio storico)

Implementa la seconda fase del Tier 2 secondo le specifiche di [ATHANOR_MECHANICS.md](../ATHANOR_MECHANICS.md#42-metalli-e-leghe-di-trasformazione) (§4.2) e la [Decisione 0005](../DECISIONS.md#0005--standard-logistico-base-da-serpulo-e-rete-elettrica-ibrida-radialeortogonale).

## 1. Obiettivo
Introdurre la metallurgia solida intermedia e i vettori logistici rinforzati del Tier 2 su Athanor:
- Nuovo solido lavorato: **Acciaio** (`steel`).
- Riuso canonico per Athanor: **Grafite** (`Items.graphite`) e **Metavetro Tecnico** (`Items.metaglass`).
- Fabbriche T2 (2x2):
  - **Fonderia d'Acciaio** (`steel-smelter`): Ferro + Carbone + Energia -> Acciaio (a secco per T2).
  - **Pressa per Grafite** (`graphite-press`): Carbone + Energia -> Grafite.
  - **Fornace da Vetro Tecnico** (`glass-kiln`): Sabbia + Sale Minerale + Energia -> Metavetro (chiude la backpressure del Sale di M2-1 senza Piombo, riservato a T3).
- Logistica T2 (1x1):
  - **Nastro Corazzato in Acciaio** (`steel-conveyor`, `ArmoredConveyor`): velocità 2x rispetto al nastro in ferro.
  - **Condotta Resistente in Acciaio** (`steel-conduit`, `ArmoredConduit`): capacità 2x, tenuta anti-perdita (`leaks = false`), pressione maggiorata.
- Aggiornamento Tech Tree, bundle IT/EN e sprite placeholder.

## 2. Prerequisiti
- Sotto-milestone M2-1 completata e validata.
- Eseguire prima di iniziare:
  ```powershell
  .\gradlew.bat test
  python -m pytest tests/test_mod_smoke.py -m mod_smoke
  ```

## 3. Fuori perimetro
- Acciaio Temprato (Tier 3) e raffinazione idrata con cogenerazione a vapore (demandati a M2-4 / M3).
- Rete elettrica dinamica, Sezionatori di frequenza, Volani e Accumulatori a Sodio (demandati a M2-3).
- Centrale ad Alta Pressione e Condensatori (demandati a M2-4).

## 4. Valori provvisori
Tutti i parametri numerici risiedono in `quintessence.Balance`.

| Costante in `Balance.java` | Valore | Fonte / Motivazione |
|---|---|---|
| `STEEL_COST` | `1.2f` | Costo/tempo costruzione lega T2 (> Ferro `1.0f`). |
| `STEEL_SMELTER_POWER_KW` | `100.0f` | Consumo elettrico fonderia acciaio 2x2. |
| `STEEL_SMELTER_CRAFT_TIME` | `60.0f` | Ciclo 1.0 s @ 60 FPS (2 Ferro + 1 Carbone -> 1 Acciaio). |
| `GRAPHITE_PRESS_POWER_KW` | `45.0f` | Consumo elettrico pressa meccanica 2x2. |
| `GRAPHITE_PRESS_CRAFT_TIME` | `90.0f` | Ciclo 1.5 s @ 60 FPS (2 Carbone -> 1 Grafite). |
| `GLASS_KILN_POWER_KW` | `60.0f` | Consumo elettrico forno fusorio vetro 2x2. |
| `GLASS_KILN_CRAFT_TIME` | `45.0f` | Ciclo 0.75 s @ 60 FPS (2 Sabbia + 1 Sale -> 1 Metavetro). |
| `STEEL_CONVEYOR_SPEED` | `0.06f` | Velocità doppia rispetto a `ironConveyor` (`0.03f`). |
| `STEEL_CONVEYOR_DISPLAYED_SPEED` | `8.4f` | Portata visualizzata 8.4 item/s (2x rispetto a `4.2f`). |
| `STEEL_CONVEYOR_HEALTH` | `180` | Corazzatura T2 (4x rispetto a `45`). |
| `STEEL_CONDUIT_CAPACITY` | `20.0f` | Capacità fluido doppia rispetto a `ironConduit` (`10.0f`). |
| `STEEL_CONDUIT_PRESSURE` | `1.05f` | Pressione di trasporto superiore per condotte T2. |
| `STEEL_CONDUIT_HEALTH` | `200` | Robustezza strutturale T2. |
| `TECH_COST_STEEL_SMELTER_IRON` | `100` | Sblocco fonderia acciaio (ferro). |
| `TECH_COST_STEEL_SMELTER_SILICON` | `40` | Sblocco fonderia acciaio (silicio T2). |
| `TECH_COST_GRAPHITE_PRESS_IRON` | `80` | Sblocco pressa grafite (ferro). |
| `TECH_COST_GRAPHITE_PRESS_COPPER` | `50` | Sblocco pressa grafite (rame). |
| `TECH_COST_GLASS_KILN_IRON` | `90` | Sblocco fornace vetro (ferro). |
| `TECH_COST_GLASS_KILN_SALT` | `40` | Sblocco fornace vetro (sale minerale). |
| `TECH_COST_STEEL_CONVEYOR_STEEL` | `30` | Sblocco nastro corazzato (acciaio). |
| `TECH_COST_STEEL_CONVEYOR_METAGLASS` | `20` | Sblocco nastro corazzato (metavetro). |
| `TECH_COST_STEEL_CONDUIT_STEEL` | `30` | Sblocco condotta resistente (acciaio). |
| `TECH_COST_STEEL_CONDUIT_METAGLASS` | `30` | Sblocco condotta resistente (metavetro). |

## 5. Passi

### Passo 1: Costanti di bilanciamento in Balance.java
Aggiungere in `src/main/java/quintessence/Balance.java` le costanti per acciaio, fabbriche, logistica e costi ricerca T2 sopra elencate.
- Verifica: `.\gradlew.bat compileJava` ha successo.

### Passo 2: Registrazione Item `steel`
In `src/main/java/quintessence/QuintessenceItems.java`:
- Aggiungere `steel = new Item("steel", Color.valueOf("6f7886"))` con `cost = Balance.STEEL_COST`.
- Verifica: `.\gradlew.bat compileJava` ha successo.

### Passo 3: Registrazione Blocchi T2 in QuintessenceBlocks
In `src/main/java/quintessence/world/QuintessenceBlocks.java`:
- `steelSmelter`, `graphitePress`, `glassKiln` (`GenericCrafter` 2x2).
- `steelConveyor` (`ArmoredConveyor` 1x1).
- `steelConduit` (`ArmoredConduit` 1x1, `leaks = false`).
- Verifica: `.\gradlew.bat compileJava` ha successo.

### Passo 4: Tech Tree e ShownPlanets
In `src/main/java/quintessence/content/QuintessenceTechTree.java`:
- Aggiungere i nuovi item e blocchi a `athanorContent` e aggiungere `Items.graphite` e `Items.metaglass` a `shownPlanets` per `athanor`.
- Collegare i nodi di fabbrica e logistica nell'albero di Athanor e i `nodeProduce` per `steel`, `Items.graphite`, `Items.metaglass`.
- Verifica: `.\gradlew.bat compileJava` ha successo.

### Passo 5: Bundle IT/EN e Sprite Placeholder
- Estendere `assets/bundles/bundle.properties` e `bundle_it.properties`.
- Generare sprite placeholder in `assets/sprites/` con `tools/gen_placeholder_sprites.py`.

### Passo 6: Test JUnit e Smoke Test Headless
- Estendere `ItemsTest.java`, `BlocksBalanceTest.java`, `TechTreeIntegrityTest.java`.
- Estendere `tests/test_mod_smoke.py` con `test_t2_phase2_content_present` e copertura nodi Tech Tree.
- Verifica: `.\gradlew.bat test`, `.\gradlew.bat deploy`, `python -m pytest tests/test_mod_smoke.py -m mod_smoke`.

## 6. Casi di Test

| Caso | Input | Risultato atteso | Fonte |
|---|---|---|---|
| Costo costruzione Acciaio | `Balance.STEEL_COST` | `1.2f` (> `IRON_COST` 1.0f) | Specifica §4.2 |
| Parametri Fonderia Acciaio | `STEEL_SMELTER_POWER_KW`, `STEEL_SMELTER_CRAFT_TIME` | `100.0f` kW, `60.0f` tick | Specifica §4.2 |
| Parametri Pressa Grafite | `GRAPHITE_PRESS_POWER_KW`, `GRAPHITE_PRESS_CRAFT_TIME` | `45.0f` kW, `90.0f` tick | Specifica §4.2 |
| Parametri Forno Vetro Tecnico | `GLASS_KILN_POWER_KW`, `GLASS_KILN_CRAFT_TIME` | `60.0f` kW, `45.0f` tick | Specifica §4.2 (Sabbia + Sale) |
| Velocità Nastro Corazzato Acciaio | `STEEL_CONVEYOR_SPEED`, `STEEL_CONVEYOR_DISPLAYED_SPEED` | `0.06f`, `8.4f` (2x nastro ferro) | Decisione 0005 / Specifica §4.2 |
| Portata Condotta Acciaio | `STEEL_CONDUIT_CAPACITY`, `STEEL_CONDUIT_PRESSURE` | `20.0f`, `1.05f` (2x tubo ferro) | Decisione 0005 / Specifica §4.2 |
| Costi Ricerca M2-2 | Costanti `TECH_COST_*` M2-2 | Valori coerenti e > 0 | Piano M2-2 §4 |
| Contenuti M2-2 su Server v160 | Dump JSON server headless | Presenza `quintessence-steel` e 5 nuovi blocchi | Smoke test headless |
| Copertura Tech Tree M2-2 | Dump JSON techNodes Athanor | Presenza nodi blocchi M2-2, `steel`, `graphite`, `metaglass` | Smoke test headless |

## 7. Verifica Finale
```powershell
.\gradlew.bat test
.\gradlew.bat deploy
python -m pytest tests/test_mod_smoke.py -m mod_smoke
python scripts/framework_check.py
python scripts/docs_lint.py .
```

