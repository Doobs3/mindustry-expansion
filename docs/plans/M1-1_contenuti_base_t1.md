# Piano M1-1: Contenuti Base Tier 1 (Minerali, Metalli e Fluidi)

Implementa le risorse base di Tier 1 descritte in [filiere_e_meccaniche_terzo_pianeta.md](../filiere_e_meccaniche_terzo_pianeta.md#2-minerali-grezzi-estratti-dal-terreno) e [Sezione 3](../filiere_e_meccaniche_terzo_pianeta.md#3-fluidi-e-gas-naturali-e-di-raffinazione).

## 1. Obiettivo
Registrare gli elementi e fluidi fondanti di Tier 1 del pianeta Athanor: Minerale di Ferro, Minerale di Rame (vena pura), Ferro raffinato e il fluido Salamoia, associando loro localizzazione (bundle IT ed EN) e sprite placeholder.

## 2. Prerequisiti
- Piano `M0_toolchain_e_scaffolding.md` completato.
- Eseguire prima di iniziare:
  ```powershell
  .\gradlew.bat test
  python -m pytest tests/test_mod_smoke.py -m mod_smoke
  ```

## 3. Fuori perimetro
- Fabbriche o blocchi di estrazione/lavorazione (demandati a M1-4).
- Terreni e generazione mappa (demandati a M1-2 e M1-3).
- Materiali di Tier 2 o superiore (Silicio, Acciaio, ecc.).

## 4. Valori provvisori
Tutti i parametri numerici risiedono in `quintessence.Balance`.

| Costante in `Balance.java` | Valore | Fonte / Motivazione |
|---|---|---|
| `IRON_ORE_HARDNESS` | `1` | Durezza scavo base T1, estraibile con trivella base (§2). |
| `COPPER_ORE_HARDNESS` | `1` | Durezza scavo base T1 (§2). |
| `IRON_COST` | `1.0f` | Costo/tempo di costruzione standard T1. |
| `BRINE_VISCOSITY` | `0.55f` | Viscosità salina superiore all'acqua standard (0.5f). |
| `BRINE_TEMPERATURE` | `0.5f` | Liquido a temperatura ambiente. |

## 5. Passi

### Passo 1: Costanti di bilanciamento in Balance.java
Aggiungere a `src/main/java/quintessence/Balance.java` le costanti per hardness, cost, viscosity e temperature sopra definite.
- Verifica: `.\gradlew.bat compileJava` ha successo.

### Passo 2: Definizione Item e Liquidi in QuintessenceContent
Creare `src/main/java/quintessence/QuintessenceItems.java`:
- `ironOre`: `Item("iron-ore", Color.valueOf("989aa4"))` con `hardness = Balance.IRON_ORE_HARDNESS`.
- `copperOre`: `Item("copper-ore", Color.valueOf("d37f5a"))` con `hardness = Balance.COPPER_ORE_HARDNESS`.
- `iron`: `Item("iron", Color.valueOf("c8cdd5"))` con `cost = Balance.IRON_COST`.
Creare `src/main/java/quintessence/QuintessenceLiquids.java`:
- `brine`: `Liquid("brine", Color.valueOf("597194"))` con `viscosity = Balance.BRINE_VISCOSITY`, `temperature = Balance.BRINE_TEMPERATURE`, `coolant = false`.
Collegare i metodi di caricamento in `QuintessenceMod.loadContent()`.
- Verifica: `.\gradlew.bat compileJava` ha successo.

### Passo 3: Bundle di localizzazione
Creare i file di traduzione in `assets/bundles/`:
- `bundle.properties` (Inglese predefinito):
  - `item.quintessence-iron-ore.name = Iron Ore`
  - `item.quintessence-copper-ore.name = Copper Ore`
  - `item.quintessence-iron.name = Iron`
  - `liquid.quintessence-brine.name = Brine`
- `bundle_it.properties` (Italiano):
  - `item.quintessence-iron-ore.name = Minerale di Ferro`
  - `item.quintessence-copper-ore.name = Minerale di Rame`
  - `item.quintessence-iron.name = Ferro`
  - `liquid.quintessence-brine.name = Salamoia`
- Verifica: i file esistono e sono codificati in UTF-8 senza BOM.

### Passo 4: Generazione Sprite Placeholder
Eseguire lo script `tools/gen_placeholder_sprites.py` per creare in `assets/sprites/`:
- `item-iron-ore.png` (32x32, grigio metallico con bordi)
- `item-copper-ore.png` (32x32, color rame grezzo)
- `item-iron.png` (32x32, lingotto/piastra grigio chiaro)
- `liquid-brine.png` (32x32, fluido bluastro opaco)
- Verifica: i file PNG esistono e hanno dimensione > 0 byte.

### Passo 5: Test Unitario JUnit
Aggiungere a `src/test/java/quintessence/ItemsTest.java`:
- Verifica che `Balance.IRON_ORE_HARDNESS` sia >= 1 e `Balance.IRON_COST` > 0.
- Verifica che le costanti di viscosità della salamoia rispettino il range fisico (0.0 - 1.0).
- Verifica: `.\gradlew.bat test` passa.

### Passo 6: Estensione ContentReport e Test Smoke
Estendere `ContentReport.java` per includere i liquidi nel JSON:
- Aggiungere campo `"liquids"` al report JSON.
Aggiungere test in `tests/test_mod_smoke.py`:
- `test_t1_content_present`: verifica che il JSON contenga `quintessence-iron-ore`, `quintessence-copper-ore`, `quintessence-iron` e `quintessence-brine`.
- Verifica: `python -m pytest tests/test_mod_smoke.py -m mod_smoke` passa.

## 6. Casi di Test

| Caso | Input | Risultato atteso | Fonte |
|---|---|---|---|
| Durezza Minerale di Ferro | `Balance.IRON_ORE_HARDNESS` | 1 | Specifica §2 |
| Durezza Minerale di Rame | `Balance.COPPER_ORE_HARDNESS` | 1 | Specifica §2 |
| Viscosità Salamoia | `Balance.BRINE_VISCOSITY` | 0.55f | Specifica §3.1 |
| Presenza Item in Server | Avvio headless server v160 | JSON include `quintessence-iron-ore` e `quintessence-iron` | Smoke test |
| Presenza Liquido in Server | Avvio headless server v160 | JSON include `quintessence-brine` | Smoke test |

## 7. Verifica Finale
```powershell
.\gradlew.bat test
.\gradlew.bat deploy
python -m pytest tests/test_mod_smoke.py -m mod_smoke
python scripts/framework_check.py
python scripts/docs_lint.py .
```

## 8. Fatto Quando
1. `QuintessenceItems` e `QuintessenceLiquids` registrano le risorse T1.
2. I bundle IT ed EN contengono le descrizioni e nomi delle risorse.
3. Lo smoke test verifica la presenza di tutti gli item e liquidi T1 nel report del server headless.
4. I controlli del framework sono verdi.

## 9. Commit Proposto
File: `src/main/java/quintessence/`, `src/test/java/quintessence/`, `assets/bundles/`, `assets/sprites/`, `tests/test_mod_smoke.py`.
Messaggio: `feat(content): aggiunti minerali, metallo ferro e salamoia di Tier 1`
