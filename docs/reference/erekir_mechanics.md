# Mappatura Meccaniche: Erekir (Mindustry)

Da leggere per consultare la rete del calore, i gas e le logiche di riferimento di Erekir.

## Sommario
- [1. Risorse e Materiali](#1-risorse-e-materiali)
- [2. Fluidi e Gas](#2-fluidi-e-gas)
- [3. Meccanica Chiave: Il Calore (Heat)](#3-meccanica-chiave-il-calore-heat)
- [4. Logistica e Trasporto](#4-logistica-e-trasporto)
- [5. Rete Energetica Direzionale (Beam Nodes)](#5-rete-energetica-direzionale-beam-nodes)
- [6. Estrazione Mineraria ad Aderenza e Impatto](#6-estrazione-mineraria-ad-aderenza-e-impatto)
- [7. Fabbriche e Macchinari di Trasformazione](#7-fabbriche-e-macchinari-di-trasformazione)
- [8. Assemblaggio Unità, Droni e Automazione Edile](#8-assemblaggio-unit%C3%A0-droni-e-automazione-edile)
- [9. Diagrammi di Flusso e Filiere Industriali di Erekir](#9-diagrammi-di-flusso-e-filiere-industriali-di-erekir)
- [10. Punti di Forza e Limiti di Erekir](#10-punti-di-forza-e-limiti-di-erekir)

---

Erekir è il secondo pianeta ufficiale di Mindustry. È caratterizzato da un'atmosfera aliena ostile e vulcanica, un'estetica industriale pesante e high-tech, e una filosofia di gameplay opposta a Serpulo: logistica rigorosamente lineare e vincolata, assenza di congestioni da "spaghetti conveyor", introduzione di gas complessi e della meccanica del **Calore (Heat)** direzionale.

---

## 1. Risorse e Materiali

### Minerali Base
- **Berillio (Beryllium)**: Il metallo strutturale primario di Erekir (equivalente al rame di Serpulo), usato per le condutture base, muri e macchinari iniziali.
- **Grafite (Graphite)**: Disponibile direttamente in blocchi o raffinabile; usata massicciamente per la logistica e la componentistica avanzata.
- **Silicio (Silicon)**: Prodotto fondendo sabbia e grafite nell'Arc Furnace. Fondamentale per unità e macchinari elettronici.
- **Tungsteno (Tungsten)**: Metallo ultra-denso e pesante per macchinari a impatto, armature e crogioli ad alta temperatura.
- **Sabbia (Sand)**: Reagente minerale di frantumazione.

### Materiali Avanzati e Compositi
- **Ossido (Oxide)**: Composto sinterizzato (berillio + ozono) utilizzato per isolamento chimico, aerazione e strutture di livello 2. Produce anche calore secondario.
- **Carburo (Carbide)**: Metallo sintetico ultra-resistente ottenuto fondendo tungsteno e grafite all'interno di un crogiolo alimentato ad alto calore.
- **Lega Surge (Surge Alloy - Variante Erekir)**: Sintetizzata unendo silicio e scoria fusa (slag) sotto enorme calore.

---

## 2. Fluidi e Gas

Erekir introduce un ecosistema avanzato di gas compressi e composti chimici reattivi:

- **Acqua (Water)**: Rara, estratta con pompe rinforzate o condensata da vapore geotermico; usata prevalentemente per l'elettrolisi.
- **Idrogeno (Hydrogen)**: Gas leggero ottenuto per scissione dell'acqua. Utilizzato come carburante per generatori, armi a getto e booster di produzione.
- **Ozono (Ozone)**: Gas ossidante altamente reattivo, sottoprodotto dell'elettrolisi. Usato per la sintesi dell'ossido e del tessuto di fase; se i tubi esplodono rilascia nubi tossiche/infiammabili.
- **Azoto (Nitrogen)**: Gas inerte estratto dall'atmosfera tramite concentratori. Usato per processi criogenici e sintesi chimiche.
- **Archicite (Arkycite)**: Fluido viscoso minerale estratto da geyser e bacini rocciosi. Reagente chiave per idrocarburi e cianogeno.
- **Cianogeno (Cyanogen)**: Gas sintetico velenoso ad altissima densità energetica (archicite + azoto).
- **Scoria (Slag)**: Magma fuso presente in laghi e camini vulcanici.
- **Neoplasma (Neoplasm)**: Biomasse/tessuto sintetico vivo e instabile (introdotto nella campagna avanzata di Erekir), richiede spurgo continuo per evitare che consumi la fabbrica.

---

## 3. Meccanica Chiave: Il Calore (Heat)

La più grande innovazione di Erekir rispetto a Serpulo è la gestione del **Calore spaziale**:

### Come funziona il Calore
1. **Non è un fluido né un item**: Il calore non viaggia in normali tubi o nastri e non converge in un pool generico.
2. **Propagazione Direzionale (Pin)**: I produttori di calore hanno una o più "porte/pin" orientabili sui propri lati da cui irradiano calore in linea retta verso il blocco adiacente.
3. **Instradatori di Calore**:
   - **Reindirizzatore di Calore (Heat Redirector)**: Trasmette calore in linea retta fino a una certa distanza o curva il flusso ad angolo retto.
   - **Router di Calore (Heat Router)**: Divide il flusso di calore su più lati.
4. **Soglie di Funzionamento (Threshold)**: Le fabbriche avanzate non consumano calore come se fosse carburante, ma richiedono un **livello minimo di calore per operare** (es. 10 unità di calore per il crogiolo di Carburo). Più calore fornisci oltre la soglia, maggiore è l'efficienza/velocità della fabbrica (fino a un moltiplicatore massimo).

### Fonti di Calore (Heat Producers)
- **Riscaldatore Elettrico (Electric Heater)**: 2x2, consuma solo energia elettrica per generare un flusso base di calore.
- **Riscaldatore a Scoria (Slag Heater)**: Brucia scoria fusa per generare calore termico elevato.
- **Camera di Ossidazione (Oxidation Chamber)**: Produce ossido ed emette calore come sottoprodotto industriale.

---

## 4. Logistica e Trasporto

Erekir adotta una logistica a prova di errore, pensata per eliminare i colli di bottiglia e i blocchi accidentali:

### Trasporto Oggetti (Ducts)
- **Condotto (Duct)**: Molto veloce (circa 20 item/s). È **unidirezionale e blindato**: accetta oggetti solo dalla direzione posteriore, impedendo qualsiasi flusso all'indietro o collisione casuale.
- **Condotto Corazzato (Armored Duct)**: Trasporta gli oggetti in totale isolamento; le pareti laterali bloccano qualsiasi interazione non voluta.
- **Duct Router**: A differenza del router di Serpulo, ha una freccia direzionale: riceve da 1 lato e alterna l'uscita esclusivamente in avanti e sui lati frontali.
- **Overflow / Underflow Duct**: Controllori di flusso rigidamente direzionali.
- **Ponte per Duct (Duct Bridge)**: Permette di scavalcare altri duct con porte di ingresso e uscita fisse.
- **Duct Unloader**: Estrae rapidamente oggetti specifici da blocchi industriali o dal nucleo.

### Trasporto Fluidi e Gas Rinforzato
- **Conduttura Rinforzata (Reinforced Conduit)**: Tubi per liquidi e gas ad alta pressione capaci di gestire sostanze esplosive come l'ozono.
- **Router e Serbatoi Rinforzati**: Buffer verticali compatti ad alta capienza.

---

## 5. Rete Energetica Direzionale (Beam Nodes)

In Erekir la rete elettrica non usa raccordi aerei omnidirezionali come Serpulo:

- **Nodo a Fascio (Beam Node)**: Si aggancia a una parete e proietta un fascio laser rettilineo ortogonale fino al blocco/nodo successivo. Richiede allineamento geometrico preciso.
- **Torre a Fascio (Beam Tower)**: Proietta fasci ad altissima tensione a lungo raggio per coprire grandi distanze tra settori della base.

### Generazione Energetica
| Generatore | Input | Output | Meccanica |
|---|---|---|---|
| **Condensatore a Turbina (Turbine Condenser)** | Posizionato su **Sfiato Geotermico (Steam Vent)** | ~90 W (espandibile con acqua) | Estrae energia e acqua dal vapore naturale del pianeta |
| **Camera a Combustione Chimica** | Idrogeno + Ozono | Medio-alto (~650 W) | Reazione esotermica a doppio gas |
| **Generatore a Pirolisi (Pyrolysis)** | Scoria + Archicite | Alto (~1300 W) | Brucia fluidi viscosi complessi |
| **Reattore a Flusso (Flux Reactor)** | Carburo + Energia continua + Calore | Altissimo (~8000 W) | Reattore termonucleare compatto |
| **Reattore a Neoplasia** | Neoplasma + Acqua/Criogenico | Enorme | Richiede drenaggio costante di scarti viventi per non esplodere |

---

## 6. Estrazione Mineraria ad Aderenza e Impatto

Erekir abbandona le trivelle libere su terreno piatto in favore di estrazione su pareti verticali e geyser:

- **Perforatore al Plasma (Plasma Bore)**: 2x2, si ancora a terra e punta una trivella laser rotante **contro la parete rocciosa adiacente** (minerali incastonati nella scogliera).
- **Grande Perforatore al Plasma**: Versione potenziata 3x3 che scava pareti più ampie e può essere accelerata con idrogeno.
- **Trivella a Impatto (Impact Drill)**: 3x3, posizionata su depositi di berillio/tungsteno piani; martella il suolo consumando energia e acqua.
- **Trivella a Eruzione (Eruption Drill)**: 5x5, trivella ciclopica che estrae depositi titanici consumando idrogeno e calore.

---

## 7. Fabbriche e Macchinari di Trasformazione

| Fabbrica | Dimensioni | Input | Output | Meccanica Chiave |
|---|---|---|---|---|
| **Fornace ad Arco per Silicio** | 3x3 | Sabbia (x4) + Grafite (x1) | Silicio (x4) | Fusione ad arco elettrico compatto |
| **Elettrolizzatore (Electrolyzer)** | 3x3 | Acqua + Energia | **Idrogeno + Ozono** | Scissione molecolare: sdoppia il flusso in due gas diversi |
| **Camera di Ossidazione** | 3x3 | Berillio (x1) + Ozono | **Ossido (x1) + Calore termico** | Fabbrica ibrida (materiale + produttore di calore) |
| **Concentratore Atmosferico** | 3x3 | Energia | Azoto (gas) | Filtra azoto direttamente dall'atmosfera |
| **Sintetizzatore di Cianogeno** | 3x3 | Archicite + Azoto | Cianogeno (gas) | Sintesi di gas ad alta tossicità ed energia |
| **Crogiolo per Carburo** | 3x3 | Tungsteno (x2) + Grafite (x3) + **Calore (min. 10)** | Carburo (x1) | Esige fascio di calore continuo da un heater |
| **Crogiolo Surge (Erekir)** | 3x3 | Silicio (x3) + Scoria + **Calore (min. 15)** | Lega Surge (x1) | Sintesi con metallo liquido e calore |
| **Sintetizzatore di Fase (Erekir)** | 3x3 | Sabbia (x6) + Ozono + **Calore (min. 8)** | Tessuto di Fase (x1) | Filatura esotermica a base di ozono |

---

## 8. Assemblaggio Unità, Droni e Automazione Edile

A differenza di Serpulo (dove esistono droni volanti autonomi come Mono e Poly), Erekir affronta l'automazione delle unità e delle costruzioni con una filosofia industriale a terra:

### Unit Assemblers e Droni di Assemblaggio (Assembly Drones)
- **Assemblatori di Unità (Tank Assembler, Ship Assembler, Mech Assembler)**:
  - Non sono fabbriche tradizionali che rilasciano l'unità da un'uscita: proiettano una **zona di costruzione quadrata delimitata in giallo (Construction Boundary)**.
  - Quando alimentati con energia, generano automaticamente **4 droni di assemblaggio (Assembly Drones)** dedicati. Questi droni non combattono e non sono controllabili: volano continuamente all'interno della cornice saldando e assemblando i pezzi fisicamente. Se distrutti, vengono rigenerati.
  - **Alimentazione tramite Payload**: L'assemblatore richiede che gli vengano forniti interi blocchi fisici (es. muri di berillio o tungsteno, serbatoi) e unità di tier inferiore trasportati tramite **Payload Conveyor** e smistati con **Payload Router**.
  - **Moduli di Espansione (Basic Assembler Module)**:
    - Per salire di Tier (fino a T4 e T5), si posizionano moduli esterni **subito fuori dalla linea gialla, rivolti verso l'interno**.
    - I moduli aumentano l'efficienza e sbloccano unità colossali, richiedendo a loro volta spazio perimetrale libero e attento allineamento.

### Automazione di Costruzione e Riparazione (Build Towers)
- **Nessun drone edile libero nel cielo**: Non ci sono droni volanti che riparano la base da soli come i Poly.
- **Torre di Costruzione (Build Tower)**: Struttura fissa che proietta una grande aura circolare. Costruisce e ripara automaticamente i blueprint pianificati dal giocatore a velocità elevata.
- **Torre di Riparazione Unità (Unit Repair Tower)**: Edificio fisso che consuma energia e ozono per irradiare un campo di riparazione che cura le unità alleate danneggiate.
- **Unità del Nucleo (Evoke / Incite / Emanate)**: L'unità controllata dal giocatore possiede raggi laser costruttori potenti e micro-droni protettivi di scorta.

---

## 9. Diagrammi di Flusso e Filiere Industriali di Erekir

Su Erekir le catene industriali sono strettamente accoppiate ai requisiti di **Calore direzionale** e alla **gestione pneumatica dei gas**. Per garantire massima chiarezza visiva ed evitare diagrammi compressi o illeggibili, le filiere sono suddivise in moduli tematici verticali.

### 9.1 Macro-Progressione delle Risorse (Tier Tecnologici)

```mermaid
flowchart LR
    classDef t1 fill:#363062,stroke:#4d4c7d,stroke-width:2px,color:#fff;
    classDef t2 fill:#432C7A,stroke:#7858A6,stroke-width:2px,color:#fff;
    classDef t3 fill:#890596,stroke:#e94560,stroke-width:2px,color:#fff;
    classDef t4 fill:#e63946,stroke:#f1faee,stroke-width:2px,color:#fff;

    subgraph T1["Tier 1: Grezzi & Geotermia"]
        direction TB
        E1[Berillio & Sabbia]:::t1
        E2[Grafite & Tungsteno]:::t1
        E3[Sfiati & Acqua]:::t1
    end

    subgraph T2["Tier 2: Gas & Calore"]
        direction TB
        G1[Idrogeno & Ozono]:::t2
        G2[Silicio ad Arco]:::t2
        G3[Ossido & Calore]:::t2
    end

    subgraph T3["Tier 3: Sinterizzazione"]
        direction TB
        C1[Carburo Calore 40]:::t3
        C2[Azoto Calore 24]:::t3
        C3[Cianogeno da Archicite]:::t3
    end

    subgraph T4["Tier 4: Compositi Endgame"]
        direction TB
        S1[Lega Surge Erekir]:::t4
        S2[Tessuto di Fase]:::t4
    end

    T1 --> T2 --> T3 --> T4
```

---

### 9.2 Filiera Chimica dei Gas ed Elettrolisi

La scissione dell'acqua e la distillazione atmosferica. Si noti il principio del "doppio flusso": l'elettrolizzatore si blocca se uno dei due gas in uscita non viene consumato o sfogato.

```mermaid
flowchart LR
    Water[Acqua x10/s] --> Electr[Elettrolizzatore\nTempo: 0.17s]
    Electr --> Ozone[Ozono Gas 4/s]
    Electr --> Hydro[Idrogeno Gas 6/s]

    HeatN2[Calore >= 24] --> Atmos[Concentratore Atmosferico] --> Nitro[Azoto Gas x16/s]

    Arky[Archicite x160/s] --> CyanSynth[Sintetizzatore Cianogeno] --> Cyan[Cianogeno Gas x12/s]
    Graph[Grafite x1] --> CyanSynth
    HeatCyan[Calore >= 20] --> CyanSynth
```

---

### 9.3 Rete di Generazione e Trasmissione del Calore (Heat System)

Il calore non viaggia in condutture ma tramite perni direzionali. Gli edifici esigono una soglia termica continua per funzionare.

```mermaid
flowchart LR
    PowerElec[Energia 100W] --> EHeater[Riscaldatore Elettrico] --> H1[Calore: +3]
    SlagIn[Scoria x40/s] --> SHeater[Riscaldatore a Scoria] --> H2[Calore: +8]
    PhaseIn[Tessuto Fase x1] --> PHeater[Riscaldatore di Fase] --> H3[Calore: +15]
    BerylOx[Berillio x1] --> OxChamb[Camera Ossidazione] --> OxOut[Ossido x1]
    OzoneOx[Ozono x2/s] --> OxChamb --> H4[Calore: +5]

    H1 & H2 & H3 & H4 --> HPool((Soglie Fabbriche:\nCarburo: 40\nSurge: 40\nFase: 32\nAzoto: 24))
```

---

### 9.4 Filiera Metallurgia Avanzata: Sinterizzazione ad Alto Calore

Le super-leghe di Erekir richiedono la combinazione di metalli duri, fluidi reattivi e fasci di calore concentrati.

```mermaid
flowchart LR
    SandSil[Sabbia x4] --> ArcFurn[Fornace ad Arco\nTempo: 0.67s] --> Silicon[Silicio x4]
    GraphSil[Grafite x1] --> ArcFurn

    TungCarb[Tungsteno x2] --> CarbCruc[Crogiolo Carburo\nTempo: 2.25s] --> Carbide[Carburo x1]
    GraphCarb[Grafite x3] --> CarbCruc
    HeatReq1[Calore >= 40] --> CarbCruc

    SilSurge[Silicio x3] --> SurgeCruc[Crogiolo Surge Erekir\nTempo: 2.25s] --> Surge[Lega Surge x1]
    SlagSurge[Scoria x160/s] --> SurgeCruc
    HeatReq2[Calore >= 40] --> SurgeCruc

    SandPhase[Sabbia x6] --> PhaseSynth[Sintetizzatore Fase\nTempo: 1.0s] --> Phase[Tessuto Fase x1]
    ThorPhase[Torio x2] --> PhaseSynth
    OzonePhase[Ozono x8/s] --> PhaseSynth
    HeatReq3[Calore >= 32] --> PhaseSynth
```

---

### 9.5 Catena di Assemblaggio Unità, Droni e Payload

Mostra come su Erekir la fabbrica di unità sia un cantiere integrato a livello fisico.

```mermaid
flowchart TD
    DuctItem[Duct Trasporto Solidi] --> PayFact[Costruttore di Payload / Blocchi]
    PayFact --> PayWall[Payload: Muri Berillio / Tungsteno]
    
    T1Fact[Fabbrica Mecha/Tank T1/T2] --> PayUnit[Payload: Unità Base]

    PayWall --> PayConv[Payload Conveyor & Router]
    PayUnit --> PayConv

    PayConv --> Assembler[Unit Assembler\nTank / Mech / Ship Assembler]
    
    subgraph InsideBoundary["All'interno del Construction Boundary"]
        Drones[4x Assembly Drones Autonomi\nSaldano e montano fisicamente]
    end

    subgraph OutsideBoundary["All'esterno del perimetro"]
        Modules[Assembler Modules\nRivolti verso la linea gialla]
    end

    Modules -->|Incrementa Tier a T4/T5| Assembler
    Assembler <--> Drones
    Assembler --> CompletedUnit[Unità Avanzata Assemblata sul Campo]
```


---

## 10. Punti di Forza e Limiti di Erekir

### Cosa funziona straordinariamente bene (Da preservare o ispirarsi):
- **Logistica a prova di intasamento (Duct)**: I duct unidirezionali eliminano completamente il mal di testa del backtracking o dei loop accidentali.
- **La meccanica del Calore (Heat)**: Il calore costringe il giocatore a ragionare sulla **prossimità geometrica** e sul layout degli edifici, aggiungendo uno strato di puzzle architettonico formidabile.
- **Assemblatori a Payload e Droni Integrati**: La produzione delle unità con moduli esterni e droni dedicati è visivamente spettacolare e richiede una progettazione della fabbrica a livello macro (blocchi e pareti trasformati in unità).
- **Dualità dei Gas**: L'elettrolisi che produce due gas obbliga a gestire entrambi i flussi: se l'ozono si riempie, la produzione di idrogeno si arresta.

### Limiti e Difetti intrinseci:
- **Spazio e layout molto rigidi**: I beam nodes e i duct rigidi riducono la creatività di instradamento rispetto a Serpulo, dando l'impressione che ci sia "un solo modo giusto" per costruire una linea.
- **Meno varietà di reazioni a catena**: Erekir ha meno materie prime e meno ricette alternative rispetto a Serpulo.
- **Il calore va solo a senso unico**: C'è solo "caldo", non c'è mai bisogno di raffreddare selettivamente o gestire zone fredde/criogeniche se non come mero consumo numerico.

