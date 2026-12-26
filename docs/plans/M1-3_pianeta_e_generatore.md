# Piano M1-3: Pianeta Athanor e Generatore Procedurale

> Stato: completato (archivio storico)

Implementa la mappa sferica 3D e il generatore procedurale per il terzo pianeta Athanor, in conformità con la [Decisione 0002](../DECISIONS.md#0002--terzo-pianeta-autonomo-su-mappa-sferica-3d-con-focus-automazione-industriale).

## 1. Obiettivo
Registrare il pianeta 3D Athanor nel sistema planetario di Mindustry, dotarlo di mesh esagonale, atmosfera personalizzata, settore di atterraggio iniziale e generatore procedurale a biomi (oceani di salamoia, distese saline, rilievi rocciosi e falesie minerali).

## 2. Prerequisiti
- Piano `M1-2_ambiente_e_giacimenti.md` completato.
- Eseguire prima di iniziare:
  ```powershell
  .\gradlew.bat test
  python -m pytest tests/test_mod_smoke.py -m mod_smoke
  ```

## 3. Fuori perimetro
- Campagna completa a decine di settori con ondate e basi nemiche (M1 abilita unicamente il settore iniziale di avvio per factory building puro).
- Albero di ricerca tecnologica (demandato a M1-5).

## 4. Valori provvisori
Tutte le costanti risiedono in `quintessence.Balance`.

| Costante in `Balance.java` | Valore | Fonte / Motivazione |
|---|---|---|
| `ATHANOR_ORBIT_RADIUS` | `4.2f` | Orbita autonoma oltre Serpulo ed Erekir (§1). |
| `ATHANOR_ORBIT_TIME` | `180.0f` | Periodo di rivoluzione orbitale. |
| `ATHANOR_START_SECTOR` | `10` | Indice settore iniziale di atterraggio. |
| `ATHANOR_ATMOSPHERE_RAD` | `0.22f` | Spessore visivo atmosfera sul globo 3D. |

## 5. Passi

### Passo 1: Costanti Pianeta in Balance.java
Aggiungere a `src/main/java/quintessence/Balance.java` i parametri orbitali e visivi del pianeta Athanor.
- Verifica: `.\gradlew.bat compileJava` ha successo.

### Passo 2: Generatore Procedurale AthanorPlanetGenerator
Creare `src/main/java/quintessence/maps/planet/AthanorPlanetGenerator.java`:
- Estende `mindustry.maps.planet.SerpuloPlanetGenerator`.
- Utilizza rumore Simplex (Simplex noise) per assegnare i tile del settore:
  - Quota < -0.2: `deepBrine`
  - Quota tra -0.2 e 0.0: `shallowBrine`
  - Quota tra 0.0 e 0.15: `saltFlat` con macchie di sabbia
  - Quota tra 0.15 e 0.7: `athanorRock` con venature di `ore-iron`, `ore-copper`, `ore-coal`
  - Quota > 0.7: pareti `athanorCliff`
- Assegnazione purezza: cluster casuali pesati (60% normale, 25% povero, 15% ricco).
- Verifica: `.\gradlew.bat compileJava` compila senza errori.

### Passo 3: Definizione del Pianeta Athanor in QuintessencePlanets
Creare `src/main/java/quintessence/content/QuintessencePlanets.java`:
- Istanziare `athanor = new Planet("athanor", Planets.sun, 1.2f, 2)`:
  - `generator = new AthanorPlanetGenerator()`
  - `meshLoader = () -> new HexMesh(athanor, 5)`
  - `atmosphereColor = Color.valueOf("4a6b82")`
  - `landCloudColor = Color.valueOf("8fa4b8")`
  - `startSector = Balance.ATHANOR_START_SECTOR`
  - `alwaysUnlocked = true`
  - `ruleSetter = r -> { r.waves = false; r.showSpawns = false; }` (puro factory building senza ondate in M1).
Inizializzare in `QuintessenceMod.loadContent()`.
- Verifica: `.\gradlew.bat compileJava` compila senza errori.

### Passo 4: Test Unitario JUnit sul Pianeta
Creare `src/test/java/quintessence/PlanetTest.java`:
- Verifica che `Balance.ATHANOR_START_SECTOR` sia valido (>= 0).
- Verifica che il raggio orbitale sia maggiore di 0.
- Verifica: `.\gradlew.bat test` passa.

### Passo 5: Test Smoke Server ed Esportazione
Estendere `ContentReport.java`:
- Includere la lista dei pianeti registrati nel report JSON.
Aggiungere test in `tests/test_mod_smoke.py`:
- `test_athanor_planet_registered`: verifica che il JSON contenga il pianeta `quintessence-athanor` con `startSector = 10`.
- Verifica: `python -m pytest tests/test_mod_smoke.py -m mod_smoke` passa.

### Passo 6: Checklist di Verifica Manuale (Client Desktop)
Eseguire `.\gradlew.bat deploy` e installare il jar nel client desktop Mindustry per validare:
- Il pianeta Athanor è visibile nella mappa stellare 3D in orbita attorno al Sole.
- Il settore iniziale (10) è selezionabile e navigabile.
- All'atterraggio sono generati oceani di salamoia, saline e giacimenti di ferro e rame.

## 6. Casi di Test

| Caso | Input | Risultato atteso | Fonte |
|---|---|---|---|
| Registrazione Pianeta | `Vars.content.planets()` | Contiene `quintessence-athanor` | Decisione 0002 / 0008 |
| Settore Iniziale | `athanor.startSector` | `10` | Balance provvisorio |
| Regole Settore M1 | `athanor.ruleSetter` | `r.waves == false` (no attacchi nemici) | Filosofia Pure Factory |
| Generazione Biomi | Noise quota < -0.2 | Tile generato come `deepBrine` | Specifiche bioma Athanor |

## 7. Verifica Finale
```powershell
.\gradlew.bat test
.\gradlew.bat deploy
python -m pytest tests/test_mod_smoke.py -m mod_smoke
python scripts/framework_check.py
python scripts/docs_lint.py .
```

## 8. Fatto Quando
1. Il pianeta Athanor è registrato con mesh sferica e atmosfera personalizzata.
2. Il generatore procedurale crea mappe coerenti con i blocchi ambientali di M1-2.
3. Lo smoke test verifica la presenza del pianeta nel server.
4. I controlli del framework sono verdi.

## 9. Commit Proposto
File: `src/main/java/quintessence/content/QuintessencePlanets.java`, `src/main/java/quintessence/maps/planet/AthanorPlanetGenerator.java`, `src/test/java/quintessence/PlanetTest.java`, `tests/test_mod_smoke.py`.
Messaggio: `feat(planet): aggiunto terzo pianeta Athanor con generatore procedurale`
