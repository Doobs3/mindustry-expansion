# Piano M1-2: Ambiente, Pavimenti e Meccanica Purezza Giacimenti

> Stato: completato (archivio storico)

Implementa i terreni base, i bacini di salamoia e il sistema di resa dei giacimenti secondo le specifiche in [ATHANOR_MECHANICS.md](../ATHANOR_MECHANICS.md#21-purezza-e-resa-dei-giacimenti).

## 1. Obiettivo
Introdurre i blocchi d'ambiente del pianeta Athanor (terreni rocciosi, saline, salamoia costiera e profonda) e implementare il sistema di purezza dei giacimenti (50%, 100%, 150%) con la classe mineraria `PurityDrill`.

## 2. Prerequisiti
- Piano `M1-1_contenuti_base_t1.md` completato.
- Eseguire prima di iniziare:
  ```powershell
  .\gradlew.bat test
  python -m pytest tests/test_mod_smoke.py -m mod_smoke
  ```

## 3. Fuori perimetro
- Mappa sferica del pianeta e generatore settori (demandati a M1-3).
- Trivelle a parete o trivelle avanzate T2+ (demandate a M1-4 e M2).

## 4. Valori provvisori
Tutti i valori risiedono in `quintessence.Balance`.

| Costante in `Balance.java` | Valore | Fonte / Motivazione |
|---|---|---|
| `PURITY_POOR_MULTIPLIER` | `0.5f` | Resa 50% per filoni poveri/dispersi (§2.1). |
| `PURITY_NORMAL_MULTIPLIER` | `1.0f` | Resa 100% per filoni standard (§2.1). |
| `PURITY_RICH_MULTIPLIER` | `1.5f` | Resa 150% per filoni densi/puri (§2.1). |
| `BRINE_SHALLOW_SPEED_MULT` | `0.8f` | Rallentamento movimento in acqua bassa salina. |
| `BRINE_DEEP_DROWN_TIME` | `120.0f` | Tempo di affondamento unità terrestri in salamoia profonda. |

## 5. Passi

### Passo 1: Costanti e logica pura Purity.java
Creare `src/main/java/quintessence/world/Purity.java` (logica pura senza dipendenze Arc):
- Costanti `POOR = 0`, `NORMAL = 1`, `RICH = 2`.
- Metodo `float multiplier(int level)` che restituisce 0.5f, 1.0f, 1.5f o solleva `IllegalArgumentException`.
- Metodo `float effectiveYield(int poorCount, int normalCount, int richCount)`.
- Verifica: `.\gradlew.bat compileJava` ha successo.

### Passo 2: Test Unitario JUnit su Purity
Creare `src/test/java/quintessence/PurityTest.java`:
- Verifica moltiplicatori esatti su tutti e 3 i livelli.
- Verifica eccezione su indici non validi.
- Verifica calcolo resa combinata (es. 2 normali + 1 ricco = 2.0 + 1.5 = 3.5).
- Verifica: `.\gradlew.bat test` passa.

### Passo 3: Definizione Pavimenti e Pareti (Floors e Walls)
Creare `src/main/java/quintessence/world/QuintessenceEnvironment.java`:
- `athanorRock`: `Floor` solido calpestabile.
- `saltFlat`: `Floor` compatto bianco/cristallino.
- `shallowBrine`: `Floor` liquido poco profondo con `isLiquid = true`, `liquidDrop = QuintessenceLiquids.brine`, `speedMultiplier = Balance.BRINE_SHALLOW_SPEED_MULT`.
- `deepBrine`: `Floor` liquido profondo con `isLiquid = true`, `isDeep = true`, `drownTime = Balance.BRINE_DEEP_DROWN_TIME`, `liquidDrop = QuintessenceLiquids.brine`.
- `athanorCliff`: `StaticWall` roccioso per falesie e delimitazione settori.
- Verifica: `.\gradlew.bat compileJava` compila senza errori.

### Passo 4: Definizione Blocchi Minerari a Purezza (OreBlocks)
In `QuintessenceEnvironment.java`:
- Registrare per ciascun minerale T1 (`ironOre`, `copperOre`, `coal`) le 3 varianti di `OreBlock`:
  - `ore-iron-poor`, `ore-iron`, `ore-iron-rich` (con attributo purezza associato).
  - `ore-copper-poor`, `ore-copper`, `ore-copper-rich`.
  - `ore-coal-poor`, `ore-coal`, `ore-coal-rich`.
- Verifica: `.\gradlew.bat compileJava` ha successo.

### Passo 5: Classe Mineraria PurityDrill
Creare `src/main/java/quintessence/world/blocks/production/PurityDrill.java`:
- Estende `mindustry.world.blocks.production.Drill`.
- Sovrascrive il conteggio resa mineraria (`countOre` / `getDrillTime`): invece di pesare ogni tile grezzo come 1.0, interpola il moltiplicatore effettivo dal livello di purezza del blocco minerario sottostante.
- Verifica: `.\gradlew.bat compileJava` compila senza errori.

### Passo 6: Bundle, Sprite e Test Smoke
- Aggiungere le stringhe descrittive in `assets/bundles/bundle.properties` e `bundle_it.properties` per terreni e varianti di ore.
- Generare tramite `tools/gen_placeholder_sprites.py` le texture per `shallow-brine`, `deep-brine`, `salt-flat`, `athanor-rock`, `athanor-cliff`.
- Aggiungere test in `tests/test_mod_smoke.py`:
  - `test_environment_blocks_present`: verifica che il JSON contenga i pavimenti e i blocchi minerari registrati.
- Verifica: `python -m pytest tests/test_mod_smoke.py -m mod_smoke` passa.

## 6. Casi di Test

| Caso | Input | Risultato atteso | Fonte |
|---|---|---|---|
| Moltiplicatore filone povero | `Purity.multiplier(Purity.POOR)` | `0.5f` | Specifica §2.1 |
| Moltiplicatore filone standard | `Purity.multiplier(Purity.NORMAL)` | `1.0f` | Specifica §2.1 |
| Moltiplicatore filone ricco | `Purity.multiplier(Purity.RICH)` | `1.5f` | Specifica §2.1 |
| Resa cluster misto | 2 Normali + 2 Ricchi | `5.0f` | Specifica §2.1 |
| Pavimento salamoia profonda | Blocco `deep-brine` | `isLiquid=true`, `isDeep=true` | Meccanica Mindustry Floor |

## 7. Verifica Finale
```powershell
.\gradlew.bat test
.\gradlew.bat deploy
python -m pytest tests/test_mod_smoke.py -m mod_smoke
python scripts/framework_check.py
python scripts/docs_lint.py .
```

## 8. Fatto Quando
1. I pavimenti di Athanor e i bacini di salamoia sono registrati.
2. I blocchi ore a 3 purezze sono definiti e supportati da `PurityDrill`.
3. Tutti i test JUnit e smoke pytest sono verdi.
4. I controlli del framework sono verdi.

## 9. Commit Proposto
File: `src/main/java/quintessence/world/`, `src/test/java/quintessence/`, `assets/bundles/`, `assets/sprites/`, `tests/test_mod_smoke.py`.
Messaggio: `feat(world): aggiunti pavimenti ambientali, salamoia e purezza giacimenti`
