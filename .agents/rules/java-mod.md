---
trigger: glob
globs: "src/**, *.gradle.kts, mod.hjson"
---
# Regole di sviluppo mod Java (Quintessence)

Vale per qualsiasi file sorgente Java o configurazione del mod.

## Compatibilità Android dexing (D8)
- Target e sorgente: Java 17.
- Evitare Stream API complesse nel runtime di gioco per ridurre overhead e rischi desugaring.
- Usare sempre le collezioni Arc (`Seq`, `ObjectMap`, `ObjectSet`, `IntSeq`) al posto di quelle `java.util.*` per coerenza con il motore e zero garbage collection.
- Mindustry e Arc sono dipendenze `compileOnly`: mai dichiararle come `implementation`.

## Architettura e convenzioni
- Tutti i parametri numerici di bilanciamento (consumi, rese, tempi, capacità) risiedono esclusivamente in `quintessence.Balance` con visibilità pubblica statica.
- ID interni: prefissati dal gioco con il nome mod (`quintessence-`). Convenzione `kebab-case` minuscolo (es. `iron-ore`, `brine`).
- Registrazione contenuti: istanziare blocchi e item dentro il metodo `loadContent()` del Mod principale.
- Nessuna chiamata a texture, grafica o UI durante l'esecuzione headless (`Vars.headless == true`).
