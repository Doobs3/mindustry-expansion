# Piano M0: Toolchain, Scaffolding e Harness di Test

> Stato: completato (archivio storico)

Implementa la base architetturale stabilita nella [Decisione 0008](../DECISIONS.md#0008--toolchain-naming-e-strategia-di-test-per-quintessence-athanor).

## Sommario
- [1. Obiettivo](#1-obiettivo)
- [2. Prerequisiti](#2-prerequisiti)
- [3. Fuori perimetro](#3-fuori-perimetro)
- [4. Valori provvisori](#4-valori-provvisori)
- [5. Passi](#5-passi)
- [6. Casi di Test](#6-casi-di-test)
- [7. Verifica Finale](#7-verifica-finale)
- [8. Fatto Quando](#8-fatto-quando)
- [9. Commit Proposto](#9-commit-proposto)

## 1. Obiettivo
Configurare l'infrastruttura Gradle del mod Java Quintessence alla radice del repository, abilitando la compilazione per Desktop e Android dexing (D8), il test runner unitario JUnit 6 e lo smoke test di integrazione headless tramite il server di Mindustry.

## 2. Prerequisiti
- JDK 17 Temurin configurato (`$env:JAVA_HOME` punta al JDK 17).
- Android SDK installato con build-tools 34.0.0 e platform 34 (`$env:ANDROID_HOME` valorizzato).
- Server Mindustry scaricato in `exports/mindustry/v160/server-release.jar`.
- Controlli preliminari:
  ```powershell
  & "$env:JAVA_HOME\bin\java.exe" -version
  Test-Path "$env:ANDROID_HOME\build-tools\34.0.0\d8.bat"
  Test-Path "exports/mindustry/v160/server-release.jar"
  ```

## 3. Fuori perimetro
- Nuovi contenuti di gioco o blocchi (demandati alle milestone M1-x).
- Asset grafici in pixel art rifiniti (viene fornito un generatore di placeholder).
- Configurazione di remoti git o pipeline esterne (tutto è locale e riproducibile).

## 4. Valori provvisori
Tutte le costanti di bilanciamento del mod risiedono nella classe `quintessence.Balance`.

| Costante in `Balance.java` | Valore | Fonte / Motivazione |
|---|---|---|
| `POWER_UNIT_KW_RATIO` | `60.0f` | Convenzione: 1 kW = 1 unità di potenza/secondo = 1/60 per tick di simulazione (§5.1 e §5.4). |
| `MIN_GAME_VERSION` | `160` | Compatibile con Mindustry build 160 ufficiale (Decisione 0008). |

## 5. Passi

### Passo 1: Wrapper Gradle
Copiare la cartella wrapper e gli script da `exports/reference_repos/ExampleJavaMod/` alla radice:
- File: `gradle/wrapper/gradle-wrapper.jar`, `gradle/wrapper/gradle-wrapper.properties`, `gradlew`, `gradlew.bat`.
- Verifica: `Test-Path gradlew.bat` restituisce `True`.

### Passo 2: Configurazione di progetto Gradle
Creare i file di configurazione alla radice:
- `settings.gradle.kts`: impostare `rootProject.name = "Quintessence"`.
- `build.gradle.kts`:
  - Java plugin, target/source compatibility Java 17.
  - Repository `mavenCentral()` e `ivy` per scaricare `dependencies.jar` di Mindustry v160.
  - `dependencies`: `compileOnly("Anuken:Mindustry:v160")`, `testImplementation(platform("org.junit:junit-bom:6.1.3"))`, `testImplementation("org.junit.jupiter:junit-jupiter")`.
  - Task `test`: `useJUnitPlatform()`.
  - Task `jar`: include `mod.hjson`, `icon.png`, `assets/`.
  - Task `jarAndroid`: esegue `d8` rintracciato dinamicamente in `ANDROID_HOME/build-tools/*/d8.bat` con `--min-api 21` e `--classpath android.jar`.
  - Task `deploy`: combina jar Desktop e jar Android (con `classes.dex`).
- Verifica: `.\gradlew.bat tasks --console=plain` termina con esito positivo mostrando `deploy` e `test`.

### Passo 3: Metadati del Mod
Creare `mod.hjson` alla radice:
```hjson
displayName: "Quintessence"
name: "quintessence"
author: "Albi"
main: "quintessence.QuintessenceMod"
description: "Industrial expansion mod focusing on pure automation and logistics."
version: 0.1.0
minGameVersion: 160
java: true
```
- Verifica: file valido e conforme allo schema del template.

### Passo 4: Sorgenti Base e ContentReport
Creare la struttura sorgenti `src/main/java/quintessence/`:
- `Balance.java`: classe finale non istanziabile contenente `POWER_UNIT_KW_RATIO`.
- `ContentReport.java`: esportatore in formato JSON dei contenuti del mod (`Items`, `Blocks`, `Liquids`) attivabile tramite la system property `quintessence.report`.
- `QuintessenceMod.java`: estende `mindustry.mod.Mod`. Registra l'handler dell'evento `ServerLoadEvent`: se `System.getProperty("quintessence.report")` è definita, scrive il report su disco e invoca `Core.app.exit()`.
- Verifica: `.\gradlew.bat compileJava` compila senza errori.

### Passo 5: Test Unitario JUnit
Creare `src/test/java/quintessence/BalanceTest.java`:
- Test unitario che verifica la formula di conversione `Balance.kWToPowerUnits(float kW)` e il valore `POWER_UNIT_KW_RATIO`.
- Verifica: `.\gradlew.bat test` passa con 1 o più test eseguiti.

### Passo 6: Generatore Sprite Placeholder
Creare `tools/gen_placeholder_sprites.py`:
- Script Python (usa solo la libreria standard `struct` e `zlib`) per generare file PNG placeholder 32x32 e 64x64 con palette per categoria.
- Generare `icon.png` (64x64) alla radice del mod.
- Verifica: `python tools/gen_placeholder_sprites.py --test` genera l'icona e termina con 0.

### Passo 7: Harness di Smoke Test con Server Headless
Creare `tests/test_mod_smoke.py`:
- Funzione pytest con decoratore `@pytest.mark.mod_smoke`.
- Copia il jar `build/libs/QuintessenceDesktop.jar` in una cartella temporanea `config/mods/`.
- Esegue `java -Dquintessence.report=<tmp>/report.json -jar exports/mindustry/v160/server-release.jar`.
- Asserisce che il file `report.json` sia generato, sia un JSON valido e contenga la struttura attesa.
- Aggiornare `pyproject.toml` registrando il marker `mod_smoke`.
- Verifica: `python -m pytest tests/test_mod_smoke.py -m mod_smoke` passa.

### Passo 8: Regole Git e Framework
Aggiornare `.gitignore`:
- Escludere `build/`, `.gradle/`, `.project`, `.classpath`, `.settings/`.
- Permettere esplicitamente `!gradle/wrapper/gradle-wrapper.jar`.
- Verifica: `git status --short` non mostra file di build temporanei.

## 6. Casi di Test

| Caso | Input | Risultato atteso | Fonte |
|---|---|---|---|
| Conversione potenza 60 kW | `Balance.kWToPower(60.0f)` | `1.0f` | Specifica §5.1 / §5.4 |
| Conversione potenza 0 kW | `Balance.kWToPower(0.0f)` | `0.0f` | Regola matematica zero |
| Compilazione Desktop Jar | `.\gradlew.bat jar` | Produce `QuintessenceDesktop.jar` valido | Decisione 0008 |
| Compilazione Dex Android | `.\gradlew.bat deploy` | Produce `Quintessence.jar` con `classes.dex` | Decisione 0008 / D8 |
| Caricamento Headless Server | Server v160 con mod jar | Log "1 mods loaded", scrive `report.json` ed esce | Test spike validato |

## 7. Verifica Finale
Eseguire la sequenza completa:
```powershell
.\gradlew.bat test
.\gradlew.bat deploy
python -m pytest tests/test_fumo.py
python -m pytest tests/test_mod_smoke.py -m mod_smoke
python scripts/framework_check.py
python scripts/docs_lint.py .
```

## 8. Fatto Quando
1. `.\gradlew.bat deploy` produce `Quintessence.jar` contenente sia i file `.class` che `classes.dex`.
2. I test JUnit vengono eseguiti e passano.
3. Lo smoke test pytest carica il mod nel server Mindustry headless e legge il report JSON.
4. I controlli del framework sono verdi.

## 9. Commit Proposto
File: `gradlew`, `gradlew.bat`, `gradle/`, `settings.gradle.kts`, `build.gradle.kts`, `mod.hjson`, `icon.png`, `src/`, `tools/`, `tests/test_mod_smoke.py`, `pyproject.toml`, `.gitignore`.
Messaggio: `feat(mod): setup toolchain Gradle, harness di test e scaffolding iniziale`
