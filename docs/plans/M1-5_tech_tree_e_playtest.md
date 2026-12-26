# Piano M1-5: Tech Tree Tier 1, Integrazione e Playtest

> Stato: completato (archivio storico)

Implementa l'albero di ricerca tecnologica per il pianeta Athanor e la procedura di validazione end-to-end del Tier 1.

## 1. Obiettivo
Configurare il Tech Tree del pianeta Athanor radicato nel `coreHearth`, collegando tutti gli item, liquidi e blocchi di Tier 1; verificare l'assenza di contaminazioni da risorse vanilla e validare la catena di gioco completa tramite playtest manuale.

## 2. Prerequisiti
- Piano `M1-4_blocchi_t1.md` completato.
- Eseguire prima di iniziare:
  ```powershell
  .\gradlew.bat test
  python -m pytest tests/test_mod_smoke.py -m mod_smoke
  ```

## 3. Fuori perimetro
- Tecnologie, blocchi o risorse di Tier 2 (Acciaio, Silicio, Dissalatore).
- Sistemi di armamento e torrette complesse.

## 4. Valori provvisori
Tutti i costi di ricerca risiedono in `quintessence.Balance`.

| Costante in `Balance.java` | Valore | Fonte / Motivazione |
|---|---|---|
| `TECH_COST_CONVEYOR_IRON` | `20` | Costo ricerca nastro in ferro nel core. |
| `TECH_COST_DRILL_IRON` | `50` | Costo ricerca trivella meccanica. |
| `TECH_COST_SMELTER_IRON` | `80` | Costo ricerca fornace di fusione. |
| `TECH_COST_POWER_NODE_COPPER` | `30` | Costo ricerca nodo elettrico. |
| `TECH_COST_COAL_GEN_IRON` | `100` | Costo ricerca generatore a carbone. |

## 5. Passi

### Passo 1: Costanti Tech Tree in Balance.java
Aggiungere a `src/main/java/quintessence/Balance.java` i costi di ricerca sopra indicati.
- Verifica: `.\gradlew.bat compileJava` ha successo.

### Passo 2: Struttura Tech Tree in QuintessenceTechTree
Creare `src/main/java/quintessence/content/QuintessenceTechTree.java`:
- Definire il metodo statico `void load()`:
  - Radice dell'albero su `QuintessencePlanets.athanor.techTree = TechTree.node(QuintessenceBlocks.coreHearth, () -> { ... })`.
  - Ramo Logistica: `ironConveyor` -> `ironRouter`, `ironJunction`, `ironDistributor`, `ironSorter`.
  - Ramo Fluidi: `ironConduit` -> `ironLiquidRouter`, `mechanicalPump`.
  - Ramo Energia: `solarPanelBase` -> `copperPowerNode` -> `coalGenerator`.
  - Ramo Estrazione: `mechanicalDrill` -> `plasmaBore`.
  - Ramo Fusione: `ironSmelter` -> `copperSmelter`, `scrapSeparator`.
  - Nodi Item: nodi foglia di sblocco per `ironOre`, `copperOre`, `coal`, `iron`, `brine`.
- Impostare `shownPlanets.add(QuintessencePlanets.athanor)` su ciascun blocco e item per evitare che compaiano nei cataloghi di Serpulo ed Erekir.
Invocare in `QuintessenceMod.loadContent()`.
- Verifica: `.\gradlew.bat compileJava` compila senza errori.

### Passo 3: Test Unitario JUnit su Consistenza Tech Tree
Creare `src/test/java/quintessence/TechTreeIntegrityTest.java`:
- Verifica che ogni costo di ricerca di Athanor utilizzi unicamente risorse di Tier 1 (`iron`, `copper`, `coal`).
- Verifica che nessun blocco di Athanor richieda risorse esterne (es. `lead`, `titanium`, `silicon` vanilla).
- Verifica: `.\gradlew.bat test` passa.

### Passo 4: Estensione ContentReport e Smoke Test
Estendere `ContentReport.java`:
- Aggiungere il controllo dell'albero tecnologico del pianeta (verifica che `athanor.techTree != null` e conteggio nodi).
Aggiungere test in `tests/test_mod_smoke.py`:
- `test_tech_tree_coverage`: asserisce che tutti i blocchi T1 del mod siano presenti nell'albero tecnologico di Athanor.
- Verifica: `python -m pytest tests/test_mod_smoke.py -m mod_smoke` passa.

### Passo 5: Generazione Bundle e Pacchetto Finale
- Eseguire `.\gradlew.bat deploy` per rigenerare `Quintessence.jar` completo di `classes.dex`.
- Verifica: presenza di `build/libs/Quintessence.jar`.

### Passo 6: Protocollo di Playtest Manuale (Client Desktop)
Eseguire il playtest sul client desktop registrando i risultati:
1. Selezionare il pianeta Athanor dal menu Campagna.
2. Atterrare sul settore 10 con il `Core Hearth`.
3. Costruire trivelle meccaniche su filoni di carbone e ferro.
4. Alimentare le trivelle tramite una linea di pannelli solari e nodi in rame.
5. Convogliare minerale di ferro e carbone alla fornace `ironSmelter`.
6. Raccogliere i primi lingotti di ferro e verificare che vengano accettati dal Nucleo.
7. Aprire l'albero tecnologico e verificare che i nodi T1 si sblocchino correttamente.

## 6. Casi di Test

| Caso | Input | Risultato atteso | Fonte |
|---|---|---|---|
| Radice Tech Tree | `athanor.techTree.content` | `QuintessenceBlocks.coreHearth` | Decisione 0008 |
| Copertura Blocchi | Blocchi registrati in M1-4 | 100% presenti nell'albero tecnologico | Regola di consistenza |
| Isolamento Risorse | Requisiti di ricerca T1 | Zero risorse T2+ o Serpulo/Erekir | Specifica §1 / §2 |
| Assenza di Cicli | Attraversamento albero | Grafo aciclico orientato (albero puro) | Integrità Mindustry |

## 7. Verifica Finale
```powershell
.\gradlew.bat test
.\gradlew.bat deploy
python -m pytest tests/test_mod_smoke.py -m mod_smoke
python scripts/framework_check.py
python scripts/docs_lint.py .
```

## 8. Fatto Quando
1. Il tech tree di Athanor è attivo e radicato nel `coreHearth`.
2. Tutti i blocchi e materiali T1 sono sbloccabili senza dipendenze spurie.
3. Lo smoke test automatizzato e la checklist di playtest manuale sono completati.
4. I controlli del framework sono verdi.

## 9. Commit Proposto
File: `src/main/java/quintessence/content/QuintessenceTechTree.java`, `src/test/java/quintessence/TechTreeIntegrityTest.java`, `tests/test_mod_smoke.py`.
Messaggio: `feat(tech): configurato tech tree T1 e completata integrazione di Athanor`
