# Mappatura Meccaniche: Serpulo (Mindustry)

Da leggere per consultare le filiere industriali e le logiche di riferimento di Serpulo.

## Sommario
- [1. Risorse e Materiali](#1-risorse-e-materiali)
- [2. Liquidi e Fluidi](#2-liquidi-e-fluidi)
- [3. Logistica e Trasporto](#3-logistica-e-trasporto)
- [4. Rete Energetica (Power Grid)](#4-rete-energetica-power-grid)
- [5. Estrazione Mineraria e Raccolta](#5-estrazione-mineraria-e-raccolta)
- [6. Fabbriche e Macchinari di Trasformazione](#6-fabbriche-e-macchinari-di-trasformazione)
- [7. Automazione Unità, Droni di Supporto e Ricostruzione](#7-automazione-unit%C3%A0-droni-di-supporto-e-ricostruzione)
- [8. Diagrammi di Flusso e Filiere Industriali di Serpulo](#8-diagrammi-di-flusso-e-filiere-industriali-di-serpulo)
- [9. Punti di Forza e Limiti di Serpulo](#9-punti-di-forza-e-limiti-di-serpulo)

---

Serpulo è il pianeta originario e classico di Mindustry. È caratterizzato da una logica industriale flessibile, reti energetiche a maglie aperte, nastri trasportatori con smistamento multidirezionale e una forte modularità.

---

## 1. Risorse e Materiali

### Minerali Base (Grezzi dal terreno)
- **Rame (Copper)**: Materiale da costruzione primario, munizioni base, cavi e strutture essenziali.
- **Piombo (Lead)**: Materiale secondario per elettronica, batterie e munizioni pesanti.
- **Sabbia (Sand)**: Materiale di lavorazione grezzo (per silicio, vetro e leghe).
- **Carbone (Coal)**: Combustibile per generatori e reagente chimico (silicio, grafite, esplosivi).
- **Titanio (Titanium)**: Metallo di livello intermedio per logistica ad alta velocità, tubature criogeniche e strutture avanzate.
- **Torio (Thorium)**: Materiale radioattivo per energia nucleare ad alto rendimento e leghe avanzate.
- **Rottami (Scrap)**: Materiale di recupero processabile per ricavare sabbia, metalli fusi o risorse separate.

### Materiali Lavorati e Intermedi
- **Grafite (Graphite)**: Ricavata comprimendo carbone (pressurizzatore). Usata per strutture di precisione, torrette e logistica.
- **Metavetro (Metaglass)**: Lavorato fondendo sabbia e piombo. Usato per condutture di liquidi e serbatoi.
- **Silicio (Silicon)**: Prodotto combinando sabbia e carbone. Risorsa cardine per elettronica, circuiti e costruzione di qualsiasi unità/drone.
- **Plastanio (Plastanium)**: Polimero sintetico ricavato da titanio e petrolio. Usato per isolamento, logistica compatta a lotti e reattori avanzati.
- **Tessuto di Fase (Phase Fabric)**: Tessuto avanzato ricavato da torio e sabbia. Consente il teletrasporto a breve raggio di oggetti/energia e la sovralimentazione di edifici.
- **Lega Surge (Surge Alloy)**: Superconduttore fuso da rame, piombo, titanio e silicio. Richiesto per l'industria e l'energia endgame.
- **Baccello di Spore (Spore Pod)**: Coltivato idroponicamente con acqua. Combustibile sintetico o base per sintetizzare petrolio.
- **Piratite (Pyratite)**: Composto infiammabile (carbone, piombo, sabbia).
- **Composto Esplosivo (Blast Compound)**: Miscela esplosiva ad alto potenziale (piratite + baccelli di spore).

---

## 2. Liquidi e Fluidi

- **Acqua (Water)**: Fluido primario per raffreddamento di trivelle/reattori, coltivazione di spore e idroelettrico.
- **Liquido Criogenico (Cryofluid)**: Miscela di acqua e titanio. Refrigerante ad altissima efficienza indispensabile per i reattori al torio e al plasma.
- **Petrolio (Oil)**: Fluido viscoso grezzo o sintetizzato; raffinato per produrre plastanio, carbone sintetico o usato come combustibile ad alta resa.
- **Scoria / Metallo Fuso (Slag)**: Metallo liquido ottenuto fondendo rottami. Può essere raffinato in minerali puri o usato per difesa/armi.

---

## 3. Logistica e Trasporto

### Trasporto Oggetti (Item Logistics)
- **Nastro trasportatore standard (Conveyor)**: 4.16 item/s. Economico, solo rame.
- **Nastro al titanio (Titanium Conveyor)**: 11 item/s. Alta velocità.
- **Nastro in plastanio (Plastanium Conveyor)**: Trasporta gli oggetti raggruppati in lotti (bundle) fino a centinaia di item/s, ideale per arterie industriali pesanti.
- **Nastro corazzato (Armored Conveyor)**: Trasporta come il nastro al titanio, ma non accetta input laterali involontari (previene contaminazioni).
- **Router e Distributore**: Dividono i flussi di oggetti equamente su 3 o 7 direzioni adiacenti.
- **Giunzione (Junction)**: Permette a due linee ortogonali di incrociarsi sullo stesso tile senza mescolare i carichi.
- **Nastro a ponte (Bridge Conveyor)** e **Nastro di Fase (Phase Conveyor)**: Superano ostacoli fisici "scavalcando" fino a 3 o 11 tile di distanza.
- **Porta di Troppo Pieno / Sottoflusso (Overflow / Underflow Gate)**: Dirigono gli oggetti avanti a meno che la linea principale sia bloccata (o viceversa), permettendo logiche prioritarie.
- **Smistatore / Smistatore Invertito (Sorter / Inverted Sorter)**: Separa selettivamente un tipo di item facendolo proseguire dritto e deviando gli altri ai lati.
- **Mass Driver**: Cannone elettromagnetico per proiettare grossi pacchetti di item attraverso la mappa a lunghe distanze.
- **Logistica Payload**: Grandi nastri 2x2 e 3x3 che trasportano interi blocchi o unità assemblate.

### Trasporto Liquidi (Liquid Logistics)
- **Conduttura (Conduit)** e **Conduttura a Impulsi (Pulse Conduit)**: Tubazioni standard e pressurizzate.
- **Conduttura Corazzata (Plated Conduit)**: Tubo metallico resistente e non contaminabile dai lati.
- **Giunzione per Liquidi (Liquid Junction)**, **Ponte per Liquidi (Bridge Conduit)** e **Ponte di Fase**.
- **Router per Liquidi**: Distribuisce equamente i fluidi.
- **Serbatoio (Liquid Tank) e Contenitore (Liquid Container)**: Buffer di stoccaggio fluido ad alta capacità.

---

## 4. Rete Energetica (Power Grid)

### Filosofia della Griglia
In Serpulo l'energia è **condivisa globalmente all'interno della stessa rete collegata**. Non esistono perdite di tensione sulle distanze, né vincoli di flusso sui cavi: tutta la generazione converge in un unico pool di rete.

### Nodi e Accumulo
- **Nodo Energetico (Power Node)**: Connette fino a 4 edifici entro un raggio di 6 tile.
- **Nodo Energetico Grande (Large Power Node)**: Connette fino a 15 strutture a lunga gittata.
- **Torre Surge (Surge Tower)**: Connette nodi a distanze enormi (fino a 40 tile) con soli 2 collegamenti.
- **Diodo (Diode)**: Permette all'energia di fluire solo in un senso (utile per isolare sottoreti o proteggere le batterie di avviamento).
- **Batteria / Batteria Grande**: Immagazzina riserve per picchi o interruzioni di fornitura.

### Generatori e Reattori
| Generatore | Input richiesto | Output energetico | Note |
|---|---|---|---|
| **A combustione (Combustion)** | Carbone / Spore / Piratite | Basso (60-120 W) | Base per avvio |
| **A vapore (Steam)** | Carbone/Spore + Acqua | Medio (330 W) | Spina dorsale iniziale |
| **Termico (Thermal)** | Costruito su magma/lava | Costante (~300 W) | Zero consumo di carburante |
| **Differenziale (Differential)** | Piratite + Liquido criogenico | Alto (1000 W) | Richiede doppia filiera |
| **RTG** | Torio + Plastanio (consumo lento) | Costante (~270 W) | Affidabile, autonomo |
| **Pannello Solare / Grande** | Luce solare (passivo) | Molto basso / Basso | Ingombrante ma a costo zero |
| **Reattore al Torio (Thorium)** | Torio + **Liquido criogenico continuo** | Altissimo (~900 W) | **Critico**: se finisce il criogenico, **esplode nuclearmente** distruggendo la base |
| **Reattore a Impatto (Impact)** | Composto esplosivo + Criogenico + 1500 W di avvio | Enorme (~7800 W netti) | Richiede un impulso iniziale continuo per mantenere la fusione |

---

## 5. Estrazione Mineraria e Raccolta

- **Trivella Meccanica (Mechanical Drill)**: 2x2, lenta, estrae minerali base senza energia.
- **Trivella Pneumatica (Pneumatic Drill)**: 2x2, richiede energia o minerali duri (può estrarre Titanio).
- **Trivella Laser (Laser Drill)**: 3x3, veloce, consuma energia, estrae Torio. Accelerabile pompando acqua.
- **Trivella ad Impulso d'Aria (Blast Drill)**: 4x4, altissima resa per aree vaste, richiede energia e refrigerante.
- **Pompa Meccanica, Rotativa, Termica**: Estraggono liquidi da superfici acquose o laghi di lava/petrolio.
- **Estrattore d'Acqua sotterraneo (Water Extractor)**: Ricava acqua dal sottosuolo ovunque (più efficiente su sabbia/erba).
- **Estrattore di Petrolio (Oil Extractor)**: Inietta sabbia e acqua in profondità per pompare petrolio senza giacimenti superficiali.

---

## 6. Fabbriche e Macchinari di Trasformazione

| Fabbrica | Dimensioni | Input | Output | Meccanica Chiave |
|---|---|---|---|---|
| **Pressa per Grafite (Graphite Press)** | 2x2 | Carbone (x2) | Grafite (x1) | Reazione base a secco |
| **Multi-Pressa (Multi-Press)** | 3x3 | Carbone (x3) + Acqua | Grafite (x2) | Accelerata idraulicamente |
| **Fornace per Silicio (Silicon Smelter)** | 2x2 | Sabbia (x2) + Carbone (x1) | Silicio (x1) | Fabbrica più usata del gioco |
| **Crogiolo per Silicio (Silicon Crucible)** | 3x3 | Sabbia (x6) + Carbone (x4) + Piratite (x1) | Silicio (x8) | Altissima resa con reagente termico; bonus se su magma |
| **Fornace per Vetro (Kiln)** | 2x2 | Sabbia (x1) + Piombo (x1) | Metavetro (x1) | Fusione termica semplice |
| **Compressore di Plastanio** | 2x2 | Titanio (x2) + Petrolio | Plastanio (x1) | Richiede alimentazione liquida continua |
| **Tessitrice di Fase (Phase Weaver)** | 2x2 | Torio (x4) + Sabbia (x10) | Tessuto di Fase (x1) | Consumo elevato di sabbia; boostabile con criogenico |
| **Fonderia Surge (Surge Smelter)** | 3x3 | Rame (x3) + Piombo (x4) + Titanio (x2) + Silicio (x3) | Lega Surge (x1) | Sintesi a 4 componenti; alto assorbimento di energia |
| **Miscelatore di Criogenico** | 2x2 | Acqua + Titanio (x1) | Liquido Criogenico | Raffreddamento endotermico |
| **Miscelatore di Piratite** | 2x2 | Carbone (x1) + Piombo (x2) + Sabbia (x2) | Piratite (x1) | Prodotto infiammabile intermedio |
| **Miscelatore Esplosivo** | 2x2 | Piratite (x1) + Baccello di Spore (x1) | Composto Esplosivo | Polvere instabile |
| **Coltivatore (Cultivator)** | 2x2 | Acqua | Baccelli di Spore (x1) | Idroponica organica |
| **Centrifuga per Carbone** | 2x2 | Petrolio | Carbone (x1) | Riciclo/conversione da idrocarburi |
| **Fonditore (Melter)** | 1x1 | Rottami (x1) | Scoria fusa | Trasforma solidi inerti in metallo liquido |
| **Separatore (Separator)** | 2x2 | Scoria fusa | Rame, Piombo, Grafite o Titanio | Separazione probabilistica/ciclica |
| **Disassemblatore (Disassembler)** | 3x3 | Scoria + Rottami + Criogenico | Titanio, Torio, Silicio o Fase | Raffinazione avanzata di scarti |
| **Polverizzatore (Pulverizer)** | 1x1 | Rottami (x1) | Sabbia (x1) | Frantumazione meccanica |
| **Inceneritore (Incinerator)** | 1x1 | Qualsiasi item o liquido + Energia | *Nessuno* (distrugge) | Blocco di spurgo per evitare blocchi alle linee |

---

## 7. Automazione Unità, Droni di Supporto e Ricostruzione

In Serpulo l'automazione della base è fortemente affidata a una flotta aerea di droni di supporto autonomi:

### Droni di Supporto Chiave
- **Mono (Tier 1 Supporto Aereo)**:
  - **Estrazione autonoma**: I droni Mono decollano automaticamente, volano sui depositi naturali di Rame e Piombo più vicini, scavano i minerali con i propri laser e li trasportano in volo direttamente al Nucleo principale.
  - Costituiscono una risorsa passiva fondamentale per non rimanere a secco di risorse base.
- **Poly (Tier 2 Supporto Aereo)**:
  - **Ricostruzione automatica della base**: Quando una struttura viene distrutta, lascia a terra un "blueprint fantasma" (ghost). I Poly volano immediatamente sul posto e ricostruiscono l'edificio da zero attingendo risorse dal nucleo.
  - Assistono inoltre il giocatore velocizzando la costruzione di qualsiasi nuovo edificio pianificato.
- **Mega (Tier 3 Supporto Aereo)**:
  - Droni di supporto pesante: riparano rapidamente strutture danneggiate, trasportano blocchi/payload e scavano anche Titanio.

### Fabbriche e Ricostruttori a Catena (Tier 1 -> Tier 5)
- **Fabbrica di Unità (Ground, Air, Naval Factory)**: Costruisce le unità base di Tier 1 consumando silicio e metalli.
- **Ricostruttori Progressivi**:
  - **Additivo (Additive Reconstructor)**: Upgrade T1 $\rightarrow$ T2 (consuma silicio e grafite).
  - **Moltiplicativo (Multiplicative Reconstructor)**: Upgrade T2 $\rightarrow$ T3 (consuma silicio, titanio e metavetro).
  - **Esponenziale (Exponential Reconstructor)**: Upgrade T3 $\rightarrow$ T4 (consuma plastanio e criogenico).
  - **Tetrativo (Tetrative Reconstructor)**: Upgrade T4 $\rightarrow$ T5 (consuma lega surge, tessuto di fase e criogenico).

---

## 8. Diagrammi di Flusso e Filiere Industriali di Serpulo

Per garantire massima leggibilità tecnica ed evitare la sovrapposizione caotica di linee, la produzione di Serpulo è strutturata qui in **una panoramica gerarchica di Tier** seguita dai **diagrammi verticali dedicati a ciascuna filiera produttiva**.

### 8.1 Macro-Progressione delle Risorse (Tier Tecnologici)

```mermaid
flowchart LR
    classDef t1 fill:#2b3a42,stroke:#4f6d7a,stroke-width:2px,color:#fff;
    classDef t2 fill:#1f4068,stroke:#162447,stroke-width:2px,color:#fff;
    classDef t3 fill:#303960,stroke:#512b58,stroke-width:2px,color:#fff;
    classDef t4 fill:#43297a,stroke:#8658db,stroke-width:2px,color:#fff;

    subgraph T1["Tier 1: Materie Prime"]
        direction TB
        R1[Rame & Piombo]:::t1
        R2[Carbone & Sabbia]:::t1
        R3[Acqua & Rottami]:::t1
    end

    subgraph T2["Tier 2: Intermedi"]
        direction TB
        I1[Grafite & Metavetro]:::t2
        I2[Silicio]:::t2
        I3[Titanio minerario]:::t2
    end

    subgraph T3["Tier 3: Chimica & Polimeri"]
        direction TB
        A1[Spore & Petrolio]:::t3
        A2[Plastanio]:::t3
        A3[Criogenico]:::t3
        A4[Piratite & Esplosivi]:::t3
        A5[Torio minerario]:::t3
    end

    subgraph T4["Tier 4: Materiali Avanzati"]
        direction TB
        E1[Tessuto di Fase]:::t4
        E2[Lega Surge]:::t4
    end

    T1 --> T2 --> T3 --> T4
```

---

### 8.2 Filiera Carbonio ed Elettronica: Grafite e Silicio

La spina dorsale logistica di Serpulo. Il silicio è l'ingrediente più consumato in assoluto del gioco (usato per ogni singola unità e blocco logico).

```mermaid
flowchart LR
    Coal[Carbone] -->|2x| GP[Pressa per Grafite\nTempo: 1.5s] --> Graph1[Grafite x1]

    Coal -->|3x| MP[Multi-Pressa\nTempo: 0.5s] --> Graph2[Grafite x2]
    Water[Acqua] -->|0.1/s| MP

    Sand[Sabbia] -->|2x| SS[Fornace Silicio\nTempo: 0.67s] --> Sil1[Silicio x1]
    Coal -->|1x| SS

    Sand -->|6x| SC[Crogiolo Silicio\nTempo: 1.5s] --> Sil2[Silicio x8]
    Coal -->|4x| SC
    Pyra[Piratite] -->|1x| SC
```

---

### 8.3 Filiera Silicati e Fluidodinamica: Metavetro

Il metavetro è il materiale cardine per tutte le condutture di liquidi, serbatoi e torrette a frammentazione.

```mermaid
flowchart LR
    Lead[Piombo x1] --> Kiln[Fornace Kiln\nTempo: 0.5s\nPower: 0.6W]
    Sand[Sabbia x1] --> Kiln
    Kiln --> Metaglass[Metavetro x1]
```

---

### 8.4 Filiera Biomasse, Idrocarburi ed Esplosivi

Alimenta la chimica sintetica, la produzione di energia termica e le munizioni d'artiglieria.

```mermaid
flowchart LR
    Water[Acqua x18/s] --> Cult[Coltivatore\nTempo: 1.67s] --> Spore[Baccello Spore x1]

    Spore -->|9x| Extr[Estrattore Petrolio] --> Oil[Petrolio Fluido]
    Water -->|9/s| Extr

    Coal[Carbone x1] --> PMix[Miscelatore Piratite\nTempo: 1.33s] --> Pyratite[Piratite x1]
    Lead[Piombo x2] --> PMix
    Sand[Sabbia x2] --> PMix

    Pyratite -->|1x| BMix[Miscelatore Esplosivo\nTempo: 1.33s] --> Blast[Composto Esplosivo x1]
    Spore -->|1x| BMix
```

---

### 8.5 Filiera Polimeri e Refrigeranti: Plastanio e Criogenico

Indispensabile per nastri a lotti ad alta velocità, reattori nucleari e armature avanzate.

```mermaid
flowchart LR
    Ti[Titanio x2] --> PComp[Compressore Plastanio\nTempo: 1.0s] --> Plast[Plastanio x1]
    Oil[Petrolio x15/s] --> PComp

    Ti2[Titanio x1] --> CMix[Miscelatore Criogenico\nTempo: 2.0s] --> Cryo[Criogenico x12/s]
    Water[Acqua x12/s] --> CMix
```

---

### 8.6 Filiera Endgame: Tessuto di Fase e Lega Surge

I materiali compositi di massimo livello per teletrasporto, overdrive ed energia endgame.

```mermaid
flowchart LR
    Thorium[Torio x4] --> PW[Tessitrice di Fase\nTempo: 2.0s] --> Phase[Tessuto di Fase x1]
    Sand[Sabbia x10] --> PW

    Copper[Rame x3] --> SS[Fonderia Surge\nTempo: 1.25s] --> Surge[Lega Surge x1]
    Lead[Piombo x4] --> SS
    Titanium[Titanio x2] --> SS
    Silicon[Silicio x3] --> SS
```

---

### 8.7 Il Ciclo di Raffinazione dei Rottami (Scrap)

Un circuito industriale peculiare e semi-alchemico che permette di ottenere minerali avanzati ovunque ci siano rottami ferrosi.

```mermaid
flowchart LR
    Scrap[Rottami] --> Pulv[Polverizzatore] --> Sand[Sabbia x1]

    Scrap --> Melt[Fonditore Melter] --> Slag[Scoria Fusa]

    Slag -->|12/s| Sep[Separatore\nTempo: 0.4s]
    Sep -.-> Out1[Rame]
    Sep -.-> Out2[Piombo]
    Sep -.-> Out3[Titanio]
    Sep -.-> Out4[Grafite]

    Slag -->|14.4/s| Disass[Disassemblatore\nTempo: 0.33s]
    Scrap -->|4x| Disass
    Cryo[Criogenico x7.2/s] --> Disass
    Disass -.-> D1[Titanio]
    Disass -.-> D2[Torio]
    Disass -.-> D3[Silicio]
    Disass -.-> D4[Tessuto di Fase]
```


---

## 9. Punti di Forza e Limiti di Serpulo

### Cosa funziona straordinariamente bene (Da preservare o ispirarsi):
- **Profondità e interconnessione delle filiere**: Il silicio e la lega Surge richiedono pianificazione spaziale meticolosa per non intasare le linee.
- **Rischio sistemico tangibile**: Il reattore al Torio che esplode se manca il refrigerante crea un vero momento di tensione ingegneristica.
- **Raffinazione dei rottami**: Il ciclo rottame $\rightarrow$ scoria $\rightarrow$ separazione crea un gameplay "alchemico" molto gratificante.
- **Automazione via droni (Mono/Poly)**: Riduce la micro-gestione del giocatore lasciandolo concentrare sul design della fabbrica.

### Limiti e Difetti intrinseci:
- **"Spaghetti Conveyor" incontrollabile**: I router e distributori privi di priorità o filtri rigidi portano facilmente a intasamenti caotici e vicoli ciechi logistici.
- **Rete elettrica troppo permissiva**: L'assenza di sovraccarichi o vincoli di instradamento rende la distribuzione di corrente banale (basta tirare nodi ovunque).
- **Fabbriche isolate**: Ogni fabbrica è un'isola autosufficiente 2x2 o 3x3; manca la sensazione di un vero complesso industriale integrato.

