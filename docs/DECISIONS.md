# Decisioni

Da leggere prima di proporre un'alternativa a una scelta già fatta, o per sapere cosa è ancora da decidere. Dalla più recente.

Stati: `aperta`, `accettata`, `sostituita da NNNN`. Una decisione superata cambia stato e resta: il motivo per cui è stata presa spiega il codice che l'ha seguita.

## Indice
- [0002 — Terzo Pianeta autonomo su mappa sferica 3D con focus automazione industriale](#0002--terzo-pianeta-autonomo-su-mappa-sferica-3d-con-focus-automazione-industriale)
- [0001 — Architettura Mod Java per Mindustry v7+ con compatibilità Android dexing](#0001--architettura-mod-java-per-mindustry-v7-con-compatibilit%C3%A0-android-dexing)

## 0002 — Terzo Pianeta autonomo su mappa sferica 3D con focus automazione industriale
Stato: accettata · Data: 2026-10-11

- **Contesto**: Mindustry v7 offre due pianeti ufficiali (Serpulo ed Erekir) con filosofie diverse. L'espansione mira a introdurre una nuova campagna autonoma.
- **Opzioni**:
  1. *Nuova campagna su Serpulo/Erekir con blocchi aggiuntivi*: limita la coerenza e l'identità visiva del pianeta.
  2. *Terzo Pianeta autonomo con mappa sferica 3D a settori*: integra la progressione standard del gioco offrendo un bioma indipendente e nuove regole di filiera.
- **Decisione**: Opzione 2. Il terzo pianeta avrà mappa sferica 3D a settori, progressione autonoma e focus dedicato su catene industriali, logistica avanzata e automazione profonda (ispirato a factorio/satisfactory), riducendo la centralità del combat/tower defense convenzionale.
- **Conseguenze**: Richiede la definizione di un tech tree separato, nuovi blocchi industriali e shader/mesh per il pianeta 3D.

## 0001 — Architettura Mod Java per Mindustry v7+ con compatibilità Android dexing
Stato: accettata · Data: 2026-10-11

- **Contesto**: Mindustry supporta sia mod in formato JSON/JavaScript sia mod compilate in Java tramite Gradle (`ExampleJavaMod`). Il target di rilascio include sia Desktop (PC/Mac/Linux) sia Android.
- **Opzioni**:
  1. *Mod solo JSON/JS*: limitata nell'estendibilità di nuove logiche di gioco personalizzate e pianeti 3D complessi.
  2. *Mod Java con Gradle*: accesso completo alle API e classi interne di Mindustry e Arc, massima flessibilità, ma richiede compatibilità con il toolchain D8/dex per Android.
- **Decisione**: Opzione 2. Architettura mod Java standard basata su Gradle con toolchain compatibile Android dexing.
- **Conseguenze**: È tassativo non impiegare costrutti bytecode Java non supportati da D8/dex di Android. Le dipendenze esterne devono essere ridotte o verificate per il dexing mobile.
