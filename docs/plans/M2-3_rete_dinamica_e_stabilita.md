# Piano M2-3: Rete Elettrica Dinamica, Sezionatori, Volani e Accumulatori a Ioni di Sodio

> Stato: completato (archivio storico)

Specifica di implementazione per la terza fase del Tier 2 su Athanor, secondo [ATHANOR_MECHANICS.md](../ATHANOR_MECHANICS.md#54-rete-elettrica-dinamica-stabilit%C3%A0-e-sezionamento-di-settore) (§5.1, §5.4) e la [Decisione 0008](../DECISIONS.md#0008--toolchain-naming-e-strategia-di-test-per-quintessence-athanor).

## 1. Obiettivo
Introdurre la simulazione di stabilità dinamica della rete elettrica su Athanor e i quattro blocchi T2 dedicati:
- **Motore di Frequenza Dinamica (`GridFrequencyModel` + `GridDynamicController`)**: calcolo deterministico per `PowerGraph` della frequenza normalizzata ($f \in [0.0, 1.25]$, nominale $1.0$), con inerzia di rete, supporto chimico da accumulatori e soglia di brownout ($< 0.80$).
- **Accumulatore a Ioni di Sodio** (`sodium-battery`, `SodiumBattery` 1x1): buffer chimico modulare da `1.5 MJ` realizzato con Sale Minerale T2 + Ferro T1 + Rame T1.
- **Volano d'Inerzia** (`flywheel`, `FlywheelBlock` 2x2): stabilizzatore cinetico ad alta inerzia (5–10 s sui transitori) con micro-buffer cinetico (`0.3 MJ`), che protegge la frequenza sui gradini di carico senza sostituire gli accumulatori chimici.
- **Sezionatore di Rete** (`grid-breaker`, `GridBreakerBlock` 1x1 direzionale, `insulated = true`): isola elettricamente il sottografo a valle tramite `conductsTo` e `PowerGraph.reflow` quando la frequenza scende sotto la soglia impostata (default `85%`), proteggendo il black-start del lato sorgente con riarmo ad isteresi (`95%` + cooldown o manuale).
- **Dissipatore di Carico** (`dump-load`, `DumpLoadBlock` 2x2): carico proporzionale dinamico che evacua la sovra-generazione oltre il `102%` di frequenza fino a `500 kW`.

## 2. Prerequisiti
- Sotto-milestone M2-2 completata e validata.
- Controlli preliminari verdi (`.\gradlew.bat test`, `python scripts/framework_check.py`, `python scripts/docs_lint.py .`).

## 3. Fuori perimetro
- Dorsali ortogonali `BeamNode`, Centrale ad Alta Pressione, Turbina Cogenerativa e Torre di Raffreddamento (demandati a M2-4).
- Pressione idraulica a stadi per tubazioni e compressori gas (M3).
- Danno strutturale da sovratensione estrema su reti nucleari T4/T5.

## 4. Valori provvisori
Tutti i parametri numerici risiedono in `quintessence.Balance`.

| Costante in `Balance.java` | Valore | Fonte / Motivazione |
|---|---|---|
| `GRID_NOMINAL_FREQUENCY` | `1.0f` | Frequenza nominale normalizzata (100%, §5.4). |
| `GRID_MIN_FREQUENCY` | `0.0f` | Limite inferiore frequenza di rete. |
| `GRID_MAX_FREQUENCY` | `1.25f` | Limite superiore frequenza in sovra-generazione. |
| `GRID_BROWNOUT_FREQUENCY` | `0.80f` | Soglia di collasso / brownout (§5.4 "sotto 80%"). |
| `GRID_BASE_INERTIA_SECONDS` | `1.5f` | Costante di tempo inerziale base di una rete priva di volani. |
| `SODIUM_BATTERY_CAPACITY` | `1500.0f` | Buffer chimico 1.5 MJ (1500 kW·s, §5.1). |
| `SODIUM_BATTERY_HEALTH` | `120` | Robustezza strutturale 1x1 T2. |
| `SODIUM_BATTERY_RESERVE_THRESHOLD` | `0.15f` | Riserva minima (15%) prima della perdita di tenuta frequenza. |
| `FLYWHEEL_INERTIA_SECONDS` | `8.0f` | Inerzia aggiunta per volano (risposta 5–10 s sui transitori, §5.1/§5.4). |
| `FLYWHEEL_KINETIC_CAPACITY` | `300.0f` | Micro-buffer cinetico transitorio 0.3 MJ (1/5 dell'accumulatore al sodio). |
| `FLYWHEEL_HEALTH` | `260` | Robustezza strutturale blocco rotante 2x2 T2. |
| `BREAKER_DEFAULT_TRIP_PERCENT` | `85` | Soglia predefinita di sgancio automatico (85%, §5.4). |
| `BREAKER_RECLOSE_FREQUENCY` | `0.95f` | Soglia di isteresi per riarmo automatico (95%). |
| `BREAKER_RECLOSE_DELAY_SECONDS` | `3.0f` | Tempo di stabilizzazione richiesto prima del riarmo automatico. |
| `BREAKER_HEALTH` | `140` | Robustezza strutturale sezionatore 1x1 T2. |
| `DUMP_LOAD_MAX_KW` | `500.0f` | Potenza massima dissipabile in sovra-generazione (2x2 T2). |
| `DUMP_LOAD_START_FREQUENCY` | `1.02f` | Soglia di attivazione proporzionale del dissipatore (102%). |
| `DUMP_LOAD_FULL_FREQUENCY` | `1.15f` | Frequenza di saturazione al 100% di carico del dissipatore (115%). |
| `DUMP_LOAD_HEALTH` | `240` | Robustezza strutturale dissipatore termico 2x2 T2. |
| `TECH_COST_SODIUM_BATTERY_IRON` | `70` | Sblocco accumulatore a ioni di sodio (ferro). |
| `TECH_COST_SODIUM_BATTERY_SALT` | `50` | Sblocco accumulatore a ioni di sodio (sale minerale). |
| `TECH_COST_FLYWHEEL_STEEL` | `50` | Sblocco volano d'inerzia (acciaio). |
| `TECH_COST_FLYWHEEL_SILICON` | `30` | Sblocco volano d'inerzia (silicio). |
| `TECH_COST_BREAKER_STEEL` | `40` | Sblocco sezionatore di rete (acciaio). |
| `TECH_COST_BREAKER_SILICON` | `35` | Sblocco sezionatore di rete (silicio). |
| `TECH_COST_DUMP_LOAD_STEEL` | `45` | Sblocco dissipatore di carico (acciaio). |
| `TECH_COST_DUMP_LOAD_GRAPHITE` | `40` | Sblocco dissipatore di carico (grafite). |

## 5. Passi

### Passo 1: Costanti in `Balance.java` e modello puro `GridFrequencyModel`
- Aggiungere le costanti di rete dinamica, storage, volano, sezionatore, dissipatore e costi tech tree in `src/main/java/quintessence/Balance.java`.
- Implementare `src/main/java/quintessence/world/power/GridFrequencyModel.java` (logica pura priva di dipendenze `Vars`/`Core`).
- Verifica: test JUnit `GridFrequencyModelTest` e `BlocksBalanceTest`.

### Passo 2: Controller e Blocchi Mindustry T2
- Implementare `src/main/java/quintessence/world/power/GridDynamicController.java` (`IntMap` per `graphID`, aggiornamento singolo per tick per grafo, separazione tra capacità chimica e volani).
- Implementare in `src/main/java/quintessence/world/blocks/power/`:
  - `SodiumBattery.java` (estende `Battery`, 1x1, `1500.0f`).
  - `FlywheelBlock.java` (estende `Battery`, 2x2, inerzia + buffer cinetico `300.0f` + rotazione visiva).
  - `GridBreakerBlock.java` (estende `PowerBlock`, 1x1 direzionale, `insulated = true`, `connectedPower = false`, `conductsTo` + `reflow`, configurabile).
  - `DumpLoadBlock.java` (estende `PowerBlock`, 2x2, `consumePowerDynamic`).
- Registrare i 4 blocchi in `QuintessenceBlocks.java`.

### Passo 3: Tech Tree, Localizzazione e Sprite Placeholder
- Estendere `QuintessenceTechTree.java` (`athanorContent` e nodi figli nel ramo Energia).
- Aggiornare `assets/bundles/bundle.properties` e `bundle_it.properties`.
- Generare sprite placeholder in `assets/sprites/` tramite `tools/gen_placeholder_sprites.py`.

### Passo 4: Verifica Integrata (JUnit + D8 Dex + Smoke Test Headless + Lint)
- Estendere `tests/test_mod_smoke.py` con `test_t2_phase3_content_present` e copertura nodi Tech Tree.
- Eseguire `.\gradlew.bat test`, `.\gradlew.bat deploy`, `python -m pytest tests/test_mod_smoke.py -m mod_smoke`, `python scripts/framework_check.py`, `python scripts/docs_lint.py .`.

## 6. Casi di Test

| Caso | Input | Risultato atteso | Fonte |
|---|---|---|---|
| Equilibrio rete nominale | `produced = 150`, `needed = 150`, `freq = 1.0`, `dt = 1s` | `freq` resta `1.0f` | Specifica §5.4 |
| Sovraccarico senza volano né batteria | `produced = 75`, `needed = 100`, `flywheels = 0`, `batt = 0` | Scende sotto `0.85f` in ~1–2 s (`< 2.5s`) | Modello `BASE_INERTIA = 1.5s` |
| Smorzamento transitorio con Volano | `produced = 75`, `needed = 100`, `flywheels = 1`, `batt = 0` | Resta `>= 0.85f` dopo `3s`, scende sotto `0.85f` tra `5s` e `10s` | Specifica §5.1 / §5.4 (5–10 s) |
| Tenuta accumulatore a Ioni di Sodio | `produced = 100`, `needed = 150`, `stored = 900/1500` (60%) | Frequenza resta `>= 0.90f` (sopra soglia sgancio `0.85f`) | Specifica §5.1 / §5.4 |
| Esaurimento riserva accumulatore | `produced = 75`, `needed = 100`, `stored = 100/1500` (6.7% <= 15%) | Compensazione disattivata: frequenza scende sotto `0.85f` | Soglia riserva 15% |
| Soglia sgancio e isteresi Sezionatore | `freq = 0.84f` -> trip; `freq = 0.90f` -> resta aperto; `freq = 0.95f` -> chiude | `shouldBreakerTrip(0.84f, 0.85f) == true`; non richiude a `0.90f`; richiude a `>= 0.95f` | Specifica §5.4 |
| Dissipatore di Carico (Dump Load) | `freq = 1.00f`, `1.02f`, `1.085f`, `1.20f` | `0 kW` fino a `1.02f`; `250 kW` a metà rampa (`1.085f`); `500 kW` saturo a `>= 1.15f` | Piano M2-3 §4 |
| Rilevamento Brownout | `freq = 0.79f` vs `0.80f` | `isBrownout(0.79f) == true`, `isBrownout(0.80f) == false` | Specifica §5.4 (`< 80%`) |
| Limiti temporali e carico nullo | `dt = 0`, `produced = 0`, `needed = 0` | Nessun `NaN`/`Infinity`, frequenza sempre in `[0.0f, 1.25f]` | Invariante numerico |
| Capacità e inerzia in `Balance.java` | Costanti `Balance.*` M2-3 | `SODIUM_BATTERY_CAPACITY == 1500.0f`, `FLYWHEEL_INERTIA_SECONDS == 8.0f`, ecc. | Specifica §5.1 |
| Contenuti & Tech Tree M2-3 su Server v160 | Dump JSON server headless | Presenza `sodium-battery`, `flywheel`, `grid-breaker`, `dump-load` e relativi nodi tech tree | Smoke test headless |
