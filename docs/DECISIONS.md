# Decisioni

Da leggere prima di proporre un'alternativa a una scelta già fatta, o per sapere cosa è ancora da decidere. Dalla più recente.

Stati: `aperta`, `accettata`, `sostituita da NNNN`. Una decisione superata cambia stato e resta: il motivo per cui è stata presa spiega il codice che l'ha seguita.

## Indice
- [0008 — Toolchain, Naming e Strategia di Test per Quintessence (Athanor)](#0008--toolchain-naming-e-strategia-di-test-per-quintessence-athanor)
- [0007 — Infrastruttura Navale Offshore e Bio-Coltura Marina Galleggiante](#0007--infrastruttura-navale-offshore-e-bio-coltura-marina-galleggiante)
- [0006 — Sistema Estrattivo Ibrido Parete/Pavimento con Input Operativi Obbligatori](#0006--sistema-estrattivo-ibrido-paretepavimento-con-input-operativi-obbligatori)
- [0005 — Standard Logistico Base da Serpulo e Rete Elettrica Ibrida Radiale/Ortogonale](#0005--standard-logistico-base-da-serpulo-e-rete-elettrica-ibrida-radialeortogonale)
- [0004 — Contaminazione Persistente a Cratere Statico e Bonifica Chimica a Unità](#0004--contaminazione-persistente-a-cratere-statico-e-bonifica-chimica-a-unit%C3%A0)
- [0003 — Tassonomia Macromoduli 2x2 a cascata (T4-T5) e Componibilità Unità a due fattori](#0003--tassonomia-macromoduli-2x2-a-cascata-t4-t5-e-componibilit%C3%A0-unit%C3%A0-a-due-fattori)
- [0002 — Terzo Pianeta autonomo su mappa sferica 3D con focus automazione industriale](#0002--terzo-pianeta-autonomo-su-mappa-sferica-3d-con-focus-automazione-industriale)
- [0001 — Architettura Mod Java per Mindustry v7+ con compatibilità Android dexing](#0001--architettura-mod-java-per-mindustry-v7-con-compatibilit%C3%A0-android-dexing)

## 0008 — Toolchain, Naming e Strategia di Test per Quintessence (Athanor)
Stato: accettata · Data: 2026-10-21

- **Contesto**: Con l'approvazione delle filiere e delle meccaniche, occorre fissare l'identità del progetto (naming), la collocazione del toolchain Gradle, il supporto D8/dex e la strategia di verifica per consentire lo sviluppo modulare anche tramite modelli AI leggeri.
- **Opzioni**:
  1. *Sottocartella mod/ con build separata e test solo manuali*: isola il framework Python, ma rompe la compatibilità con il Mod Browser e impedisce verifiche automatizzate dei contenuti.
  2. *Progetto Gradle alla radice con test a tre livelli e naming unificato*:
     - Mod name: `quintessence` (display: *Quintessence*), Pianeta: `athanor` (display: *Athanor*), Package Java: `quintessence`.
     - Toolchain: Gradle alla radice con Java 17, dipendenza `compileOnly` su Mindustry v160, task `deploy` con Android SDK locale (D8 / API 34).
     - Parametri di bilanciamento centralizzati in `Balance.java`.
     - Verifica a 3 livelli: (a) test unitari JUnit 6 su logica pura, (b) smoke test headless del server Mindustry con dump `ContentReport` in JSON verificato via pytest, (c) checklist manuale su client desktop per grafica e interazione.
- **Decisione**: Opzione 2. Adottato naming Quintessence / Athanor, Gradle alla radice con test a tre livelli e classe `Balance` per i parametri di gioco.
- **Conseguenze**: Richiede JDK 17 e Android SDK installati in ambiente locale; ogni piano di milestone include la tabella dei parametri provvisori e i casi di test per la pipeline automatizzata. Mappa dei moduli in [PROJECT_STRUCTURE.md](PROJECT_STRUCTURE.md) e avanzamento in [ROADMAP.md](ROADMAP.md).

## 0007 — Infrastruttura Navale Offshore e Bio-Coltura Marina Galleggiante
Stato: accettata · Data: 2026-10-17

- **Contesto**: Valorizzare le masse d'acqua oceaniche con un ruolo industriale attivo, superando la passività marina dei pianeti ufficiali.
- **Opzioni**:
  1. *Condotte sottomarine a lungo raggio*: onerose, soggette a continue pompe di rilancio e caotiche visivamente.
  2. *Ciclo Navale a Chiatte e Piattaforme Bio-Marine*: estrazione di petrolio profondo tramite piattaforme offshore ancorate, spola automatica di chiatte cisterna verso terminali costieri a terra; piattaforme galleggianti a bio-coltura per fotolisi algale (Idrogeno puro), biomassa solida (sostituto carbone) e bonifica reflui, escludendo lavorazioni pesanti a idrocarburi confinate a terra.
- **Decisione**: Opzione 2. Adottato il ciclo petrolifero a chiatta cisterna e la piattaforma di bio-coltura marina specializzata.
- **Conseguenze**: Richiede l'implementazione di logiche AI navali per attracco/scarico fluidi e la definizione dei blocchi galleggianti su acqua profonda (specifica in [ATHANOR_MECHANICS.md](ATHANOR_MECHANICS.md#63-piattaforma-di-bio-coltura-marina-galleggiante-offshore-bio-farm)).

## 0006 — Sistema Estrattivo Ibrido Parete/Pavimento con Input Operativi Obbligatori
Stato: accettata · Data: 2026-10-17

- **Contesto**: Definire il modello di raccolta mineraria per il terzo pianeta, bilanciando la fruibilità delle strutture canoniche con la profondità industriale richiesta.
- **Opzioni**:
  1. *Trivelle tradizionali a costo zero di Serpulo*: estrazione passiva che deprime la complessità industriale.
  2. *Solo perforatori direzionali di Erekir*: vincola tutti i giacimenti alle pareti rocciose, limitando la varietà delle mappe.
  3. *Modello Ibrido geologico con strutture canoniche e input operativi*: giacimenti sedimentari a terra (Mechanical, Pneumatic, Impact Drill, Blast Drill) e filoni metallici incassati a parete (Plasma Bore, Large Plasma Bore, Cliff Crusher). Tutte le trivelle richiedono input attivi di funzionamento (energia, acqua purificata, idrogeno o criofluid).
- **Decisione**: Opzione 3. Adottato il modello ibrido a strutture canoniche con input operativi obbligatori.
- **Conseguenze**: Le mappe presenteranno dualità geomorfologica tra costoni montuosi e pianure; le ricette operative dei blocchi minerari esigeranno connessioni a reti fluidi ed energia (catalogo strutture in [ATHANOR_MECHANICS.md](ATHANOR_MECHANICS.md#92-selezione-e-filtraggio-strutture-dal-censimento)).

## 0005 — Standard Logistico Base da Serpulo e Rete Elettrica Ibrida Radiale/Ortogonale
Stato: accettata · Data: 2026-10-17

- **Contesto**: Filtrare il censimento strutture per definire la logistica standard 1x1 e l'infrastruttura di rete elettrica.
- **Opzioni**:
  1. *Ducts e Beam Nodes esclusivi (stile Erekir)*: impone condotti sigillati su tutta la logistica 1x1.
  2. *Standard Serpulo per 1x1 e rete elettrica ibrida*: riciclo integrale dei nastri/condotte e filtri di Serpulo per solidi e fluidi (con ricette riadattate ai nuovi metalli), affiancato da nodi piccoli radiali (Serpulo) per complessi locali e Beam Nodes ortogonali (Erekir) per dorsali di lungo raggio.
- **Decisione**: Opzione 2. Logistica 1x1 solida e fluidi ereditata da Serpulo (integrata con pompe di rilancio/pressione per i fluidi); rete elettrica duale con nodi piccoli radiali e nodi grandi ortogonali.
- **Conseguenze**: L'estrazione mineraria è stata successivamente definita nella [Decisione 0006](#0006--sistema-estrattivo-ibrido-paretepavimento-con-input-operativi-obbligatori); le ricette costruttive dei blocchi di Serpulo verranno mappate sui metalli di Athanor ([ATHANOR_MECHANICS.md](ATHANOR_MECHANICS.md#92-selezione-e-filtraggio-strutture-dal-censimento)).

## 0004 — Contaminazione Persistente a Cratere Statico e Bonifica Chimica a Unità
Stato: accettata · Data: 2026-10-17

- **Contesto**: Il fallimento della gestione termica nucleare (meltdown reattore o ebollizione vasca scorie) richiede una penalità significativa senza causare il collasso computazionale delle prestazioni del gioco.
- **Opzioni**:
  1. *Contaminazione dinamica espansiva (stile Neoplasma di Erekir)*: calcolo continuo di propagazione su griglia; elevato carico computazionale e snaturamento verso un gameplay da infezione biologica.
  2. *Cratere statico a raggio fisso (12-16 tile) con blocco edificatorio e bonifica tramite unità schermate (Hazmat)*: sostituzione immediata dei floor tile in `irradiated-ground` non edificabile con DoT radiazioni; bonifica chimica attiva affidata a unità mobili rifornite con Acqua Purificata (T2) o Soda Caustica (T3).
- **Decisione**: Opzione 2. Cratere statico a raggio fisso; decontaminazione operata da unità schermate mobili dotate di serbatoio fluidi.
- **Conseguenze**: Richiede l'implementazione del tile `irradiated-ground` con attributo non edificabile e dell'AI/modulo spray per unità Hazmat con supporto a doppio reagente (Acqua vs Soda; dettagli e punto aperto stato fisico Soda in [ATHANOR_MECHANICS.md](ATHANOR_MECHANICS.md#8-meccaniche-di-rete-sottoprodotti-e-gestione-scarti)).

## 0003 — Tassonomia Macromoduli 2x2 a cascata (T4-T5) e Componibilità Unità a due fattori
Stato: accettata · Data: 2026-10-17

- **Contesto**: L'introduzione dei macromoduli 2x2 Non-Core richiede un ecosistema bilanciato per evitare la frammentazione logistica e rispettare il divieto di ponti/incroci su linee 2x2.
- **Opzioni**:
  1. *Macromoduli generici o solo T4*: abbandono della logica 2x2 nell'endgame T5 tornando a nastri 1x1.
  2. *Set a 8 macromoduli con 3 baie produttive e cascata T4->T5* (ripartizione canonica e ricette in [ATHANOR_MECHANICS.md](ATHANOR_MECHANICS.md#43-macromoduli-e-semilavorati-pesanti-2x2-tier-4--tier-5)): ogni macromodulo ha doppio uso (industria + unità). Componibilità unità vincolata a 2 fattori (`1x Scheletro + 1x Sottosistema`) per rispettare il limite geometrico di max 2 ingressi 2x2 per edificio senza ponti.
- **Decisione**: Opzione 2. Definite 3 baie produttive 4x4 (Officina Meccanica, Camera Bianca, Fonderia Armamenti) e 8 macromoduli. Il Reattore a Fusione T5 richiede innesco (priming) con Bobine Superconduttrici ed espone a rischio Quench termomagnetico.
- **Conseguenze**: I blocchi assemblatori richiederanno logiche Java per la ricezione a due fattori su nastri 2x2 e per il controllo dello stato di carica/quench delle centrali a fusione.

## 0002 — Terzo Pianeta autonomo su mappa sferica 3D con focus automazione industriale
Stato: accettata · Data: 2026-10-11

- **Contesto**: Mindustry v7 offre due pianeti ufficiali (Serpulo ed Erekir) con filosofie diverse. L'espansione mira a introdurre una nuova campagna autonoma.
- **Opzioni**:
  1. *Nuova campagna su Serpulo/Erekir con blocchi aggiuntivi*: limita la coerenza e l'identità visiva del pianeta.
  2. *Terzo Pianeta autonomo con mappa sferica 3D a settori*: integra la progressione standard del gioco offrendo un bioma indipendente e nuove regole di filiera.
- **Decisione**: Opzione 2. Il terzo pianeta avrà mappa sferica 3D a settori, progressione autonoma e focus dedicato su catene industriali, logistica avanzata e automazione profonda (ispirato a factorio/satisfactory), riducendo la centralità del combat/tower defense convenzionale.
- **Conseguenze**: Richiede la definizione di un tech tree separato, nuovi blocchi industriali e shader/mesh per il pianeta 3D (principi e filiere in [ATHANOR_MECHANICS.md](ATHANOR_MECHANICS.md#1-principi-architetturali-e-filosofia-di-design)).

## 0001 — Architettura Mod Java per Mindustry v7+ con compatibilità Android dexing
Stato: accettata · Data: 2026-10-11

- **Contesto**: Mindustry supporta sia mod in formato JSON/JavaScript sia mod compilate in Java tramite Gradle (`ExampleJavaMod`). Il target di rilascio include sia Desktop (PC/Mac/Linux) sia Android.
- **Opzioni**:
  1. *Mod solo JSON/JS*: limitata nell'estendibilità di nuove logiche di gioco personalizzate e pianeti 3D complessi.
  2. *Mod Java con Gradle*: accesso completo alle API e classi interne di Mindustry e Arc, massima flessibilità, ma richiede compatibilità con il toolchain D8/dex per Android.
- **Decisione**: Opzione 2. Architettura mod Java standard basata su Gradle con toolchain compatibile Android dexing.
- **Conseguenze**: È tassativo non impiegare costrutti bytecode Java non supportati da D8/dex di Android. Le dipendenze esterne devono essere ridotte o verificate per il dexing mobile.
