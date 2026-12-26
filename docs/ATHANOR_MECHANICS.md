# Meccaniche e Filiere Industriali: Athanor (Quintessence)

Da leggere per consultare le specifiche su risorse grezze, filiere di trasformazione a 5 tier e meccaniche industriali del pianeta Athanor.

Catalogo verificabile automaticamente: [data/athanor_recipes.json](data/athanor_recipes.json) (controllato da `python tools/validate_recipes.py`).

## Sommario
- [1. Principi Architetturali e Filosofia di Design](#1-principi-architetturali-e-filosofia-di-design)
  - [1.1 Convenzione Grafica dei Diagrammi di Filiera (Legenda)](#11-convenzione-grafica-dei-diagrammi-di-filiera-legenda)
- [2. Minerali Grezzi (Estratti dal Terreno)](#2-minerali-grezzi-estratti-dal-terreno)
  - [2.1 Purezza e Resa dei Giacimenti](#21-purezza-e-resa-dei-giacimenti)
- [3. Fluidi e Gas (Naturali e di Raffinazione)](#3-fluidi-e-gas-naturali-e-di-raffinazione)
- [4. Prodotti Intermedi e Finali (Solidi Lavorati)](#4-prodotti-intermedi-e-finali-solidi-lavorati)
  - [4.1 Silicio Industriale e Rame (Tier 1 / Tier 2)](#41-silicio-industriale-e-rame-tier-1--tier-2)
  - [4.2 Metalli e Leghe di Trasformazione](#42-metalli-e-leghe-di-trasformazione)
  - [4.3 Macromoduli e Semilavorati Pesanti 2x2 (Tier 4 – Tier 5)](#43-macromoduli-e-semilavorati-pesanti-2x2-tier-4--tier-5)
  - [4.4 Rete Logistica Droni da Carico (Tier 4)](#44-rete-logistica-droni-da-carico-tier-4)
- [5. Meccaniche Energetiche e Generazione Elettrica](#5-meccaniche-energetiche-e-generazione-elettrica)
  - [5.1 Tabella di Sintesi delle Strutture Energetiche](#51-tabella-di-sintesi-delle-strutture-energetiche)
  - [5.2 Dettaglio Operativo dei Cicli di Generazione](#52-dettaglio-operativo-dei-cicli-di-generazione)
  - [5.3 Meccanica Termica, Cogenerazione e Fluidi Termovettori](#53-meccanica-termica-cogenerazione-e-fluidi-termovettori)
  - [5.4 Rete Elettrica Dinamica, Stabilità e Sezionamento di Settore](#54-rete-elettrica-dinamica-stabilit%C3%A0-e-sezionamento-di-settore)
- [6. Biomeccanica, Bio-Reattore e Nuove Filiere Biologiche](#6-biomeccanica-bio-reattore-e-nuove-filiere-biologiche)
- [7. Materiali Avanzati ed Endgame (Tier 5)](#7-materiali-avanzati-ed-endgame-tier-5)
- [8. Meccaniche di Rete, Sottoprodotti e Gestione Scarti](#8-meccaniche-di-rete-sottoprodotti-e-gestione-scarti)
- [9. Registro delle Idee e Punti Aperti (Open Points)](#9-registro-delle-idee-e-punti-aperti-open-points)
  - [9.1 Punti Aperti di Design e Meccaniche](#91-punti-aperti-di-design-e-meccaniche)
  - [9.2 Selezione e Filtraggio Strutture dal Censimento](#92-selezione-e-filtraggio-strutture-dal-censimento)

---

## 1. Principi Architetturali e Filosofia di Design

In conformità con la [Decisione 0002](DECISIONS.md#0002--terzo-pianeta-autonomo-su-mappa-sferica-3d-con-focus-automazione-industriale), il pianeta Athanor (mod Quintessence) adotta il focus sul "pure factory building" e sull'automazione avanzata, preservando e integrando le risorse storiche di [Serpulo](reference/SERPULO_MECHANICS.md) ed [Erekir](reference/EREKIR_MECHANICS.md):
1. **Accoppiamento Continuo Solidi + Fluidi/Gas**: Nessuna industria pesante opera a compartimenti stagni. I minerali grezzi richiedono solventi o calovettori; i processi termici rilasciano gas e vapori.
2. **Conservazione di Massa e Gestione dei Sottoprodotti**: Ogni processo di trasformazione genera una resa principale e una frazione di scarto (ganga sterile, fanghi, gas di coda o calore residuo) da riciclare o smaltire.
3. **Dualità nei Percorsi di Raffinazione (Dry vs Wet)**:
   - *Percorso Meccanico/Termico a Secco*: Avvio rapido, ingombro ridotto, resa base (1:1).
   - *Percorso Idrometallurgico / Lisciviazione a Umido*: Richiede reagenti chimici e gestione fanghi, ma raddoppia l'efficienza estrattiva (2x-3x).
4. **Progressione Rigorosa a 5 Tier (T1–T5)**: Risorse, fluidi e intermedi sono distribuiti su 5 livelli di progressione. I materiali di ciascun Tier costituiscono direttamente i requisiti di costo e rifornimento per le fabbriche di unità del rispettivo livello (Unità T1 da materiali T1, fino alle Unità T5 da materiali T5).

### 1.1 Convenzione Grafica dei Diagrammi di Filiera (Legenda)

Tutti i diagrammi Mermaid adottano una notazione semantica standardizzata per forme e indici di Tier `(T#)`:

| Componente | Forma Grafica | Sintassi Mermaid | Esempio |
|---|---|---|---|
| **Risorsa Grezza** | Parallelogramma | `[/... (T#)/]` | `[/Minerale di Rame (T1)/]` |
| **Fluido o Gas** | Cilindro | `[(... (T#))]` | `[(Acqua Purificata (T2))]` |
| **Solido Lavorato 1x1** | Rettangolo | `[... (T#)]` | `[Ferro (T1)]` |
| **Macchina / Impianto** | Doppio Bordo (Subroutine) | `[[... (T#)]]` | `[[Fornace ad Arco (T2)]]` |
| **Scarto / Sfiato Critico** | Stadio Arrotondato | `([ ... (T#) ])` | `([Scorie Chimiche (T4)])` |
| **Macromodulo 2x2 (Non-Core)** | Esagono | `{{... (T#)}}` | `{{Modulo Avionica (T4)}}` |

---

## 2. Minerali Grezzi (Estratti dal Terreno)

| Risorsa Grezza | Tier | Provenienza | Ruolo Primario nel Gameplay |
|---|---|---|---|
| **Rottami (Scrap)** | T1 | *Serpulo/Erekir* | Recupero metalli e riciclo iniziale; fusi/separati producono frazioni di ferro, rame e sabbia. |
| **Minerale di Ferro (Iron Ore)** | T1 | *Nuovo* | Vena pura; fuso produce unicamente Ferro (resa 100%). |
| **Minerale di Rame (Copper Ore)** | T1 | *Serpulo* | Vena pura; fuso produce unicamente Rame (resa 100%). |
| **Sabbia (Sand)** | T1 | *Serpulo/Erekir* | Silicati granulari; base per Vetro T2 e Silicio Industriale T2. |
| **Carbone (Coal)** | T1 | *Serpulo* | Combustibile per fornaci base T1 e caldaie; reagente carbonioso per leghe. |
| **Bauxite** | T3 | *Nuovo* | Minerale di alluminio; lavorabile a elettrolisi diretta T3 o con acido T4. |
| **Piombo (Lead)** | T3 | *Serpulo* | Posticipato a T3: batterie/accumulatori avanzati, schermature, vetri tecnici. |
| **Minerale di Titanio (Titanium Ore)** | T4 | *Serpulo* | Vena pura (richiede trivelle pesanti T4); raffinazione chimico-termica obbligatoria. |
| **Minerale di Uranio** | T4 | *Nuovo* | Minerale radioattivo; emette radiazioni, richiede trivelle corazzate con Piombo T3. |

### 2.1 Purezza e Resa dei Giacimenti

Ogni piastrella (tile) di terreno minerario possiede una percentuale variabile di purezza/resa (es. 50%, 100%, 150%).
Questo valore agisce direttamente come moltiplicatore della velocità di estrazione (item/s) delle trivelle collocate sopra il giacimento: a parità di struttura, i tile a resa maggiore estraggono più minerale grezzo nell'unità di tempo.

---

## 3. Fluidi e Gas (Naturali e di Raffinazione)

| Fluido / Gas | Tier | Tipo | Ruolo Primario nel Gameplay |
|---|---|---|---|
| **Acqua Salata / Salamoia (Brine)** | T1 | Liquido naturale | Risorsa idrica grezza; usata direttamente in caldaie base (bassa resa) e raffreddamento. |
| **Acqua Purificata** | T2 | Liquido raffinato | Da Dissalatore T2; caldaie ad alta efficienza (vapore puro), chimica e wafer silicio. |
| **Vapore di Processo (`steam`)** | T2 | Gas di cogenerazione | Generato dai forni T2 raffreddati ad Acqua Purificata; alimenta le Turbine Cogenerative. |
| **Vapore Esausto (`exhaust-steam`)** | T2 | Gas esausto | Emesso dalla Turbina Cogenerativa verso la Torre di Raffreddamento (ricircolo 70% Acqua Purificata). |
| **Petrolio Grezzo (Crude Oil)** | T3 | Liquido naturale | Idrocarburo base; la resa delle frazioni dipende dall'indice di pesantezza del giacimento. |
| **Gas di Petrolio / GPL** | T3 | Gas raffinato | Frazione leggera; turbine a gas per picchi di potenza, solventi chimici. Alto rischio deflagrazione. |
| **Combustibile Liquido / Nafta** | T3 | Liquido raffinato | Frazione media; generatori termici e base per sintesi di plastiche/resine. |
| **Bitume / Catrame** | T3 | Fluido viscoso | Frazione pesante; combustibile denso anti-blocco o asfalti ad alta velocità per unità. |
| **Idrogeno (Hydrogen)** | T3/T4 | Gas puro | Elettrolisi Acqua Purificata; carburante pulito ad alta resa o riducente per metalli ultrapuri. |
| **Ozono (Ozone)** | T3/T4 | Gas comburente | Elettrolisi Acqua Purificata; comburente/ossidante reattivo; sfiato con valvola di sicurezza. |
| **Acido** | T4 | Liquido chimico | Da Cloro + Idrogeno; reagente per estrazione alluminio ad alta resa e purificazione titanio. |
| **Criofluid (Cryofluid)** | T4 | Liquido refrigerante | Da Acqua Purificata T2 + Titanio T4; termovettore per calore estremo (fissione/carburo) e armamenti. |

### 3.1 Ciclo dell'Acqua e Utilizzo del Sale
- **Acqua Salata / Salamoia (Brine) (T1)**: Estratta da falde o bacini superficiali; alimenta direttamente le caldaie primitive a vapore (con efficienza ridotta per incrostazioni saline) e i circuiti di raffreddamento base.
- **Dissalatore (T2)**: Impianto industriale di transizione che separa la Salamoia in Acqua Purificata e Sale Minerale solido.
- **Acqua Purificata (T2)**: Fluido ad alta purezza per caldaie ad alta efficienza (vapore a resa superiore), processi chimici e wafer di silicio.
- **Sale Minerale (T2)**:
  - Elettrolita per accumulatori a ioni di sodio (stoccaggio energetico T2).
  - Fondente metallurgico per abbassare la temperatura delle fornaci.
  - Elettrolisi cloro-soda $\rightarrow$ Cloro per polimeri sintetici T3.

```mermaid
flowchart LR
    Brine[("Salamoia (T1)")] --> Desal[["Dissalatore (T2)"]]
    Desal --> PurWater[("Acqua Purificata (T2)")]
    Desal --> Salt["Sale Minerale (T2)"]
```

### 3.2 Raffinazione Frazionata del Petrolio (T3)
Torre di distillazione frazionata a stadi con 3 frazioni in uscita per densità:
1. **Frazione Leggera — Gas di Petrolio / GPL (`gas = true`)**:
   - Altamente infiammabile e pressurizzato; carburante per turbine a gas di picco e precursore chimico. Alto rischio di deflagrazione se i serbatoi subiscono danni da impatto o fuoco.
2. **Frazione Media — Combustibile Liquido / Nafta**:
   - Liquido infiammabile standard; alimenta generatori a combustione interna ed è la base per la sintesi di polimeri e plastiche.
3. **Frazione Pesante — Bitume / Catrame (Viscoso)**:
   - Liquido ad alta densità; impiegabile come combustibile denso a bassa resa (bruciatore/scarico di sicurezza anti-blocco) o per pavimentazioni industriali ad alta velocità per unità terrestri.
   - *Raffinazione avanzata (Cracking)*: Sbloccabile a T4 per spezzare termicamente la frazione pesante in nafta e gas leggeri.
- **Meccanica del Giacimento — Indice di Pesantezza**: Il rapporto percentuale di resa tra GPL, Nafta e Bitume non è fisso: dipende dalla profondità e dal bioma del giacimento di estrazione (petrolio leggero vs petrolio bituminoso).

```mermaid
flowchart LR
    Crude[("Petrolio Grezzo (T3)")] --> Tower[["Torre Distillazione Frazionata (T3)"]]
    Tower -->|Gas Leggero| LPG[("GPL / Gas di Petrolio (T3)")] --> Turbines[["Turbine a Gas di Picco (T3)"]]
    Tower -->|Liquido Medio| Naphtha[("Combustibile / Nafta (T3)")] --> Generators[["Generatori Termici Continui (T3)"]]
    Tower -->|Fluido Denso| Bitumen[("Bitume Pesante (T3)")] --> Safety[["Bruciatore Anti-Blocco / Asfalti (T3)"]]
```

### 3.3 Elettrolisi dell'Acqua Purificata e Gestione Asimmetrica (T3/T4)
Separazione elettrochimica ad alta potenza: `Acqua Purificata + Alta Potenza Elettrica -> Idrogeno (H2) + Ozono (O3)`.
- **Idrogeno ($H_2$)**: Gas leggero ad altissima resa energetica. Il giocatore sceglie liberamente la destinazione d'uso: carburante per turbine/generatori puliti ad alta efficienza oppure reagente di riduzione metallurgica per ottenere metalli ultrapuri (Titanio raffinato senza residui di carbonio, reattori endgame T5).
- **Ozono ($O_3$)**: Gas ossidante/comburente ad alta aggressività, impiegato per intensificare la combustione nei forni ad alta temperatura o nella neutralizzazione di scarti industriali.
- **Uscite Bifase Obbligatorie & Valvola di Sfogo**: L'elettrolizzatore ha due uscite fisse non commutabili. Per evitare il blocco simmetrico quando il consumo di un gas supera l'altro, il giocatore dispone della **Valvola di Sfiato / Torcia di Sfogo (Vent)** come blocco strutturale base per evacuare l'eccesso non accumulabile.

```mermaid
flowchart TD
    subgraph Elettrolisi["Elettrolisi Acqua Purificata (T3)"]
        PurWater[("Acqua Purificata (T2)")] --> Electrolyzer[["Cella Elettrolitica (T3)"]]
        Electrolyzer --> H2[("Idrogeno H2 (T3)")]
        Electrolyzer --> O3[("Ozono O3 (T3)")]
        O3 -.-> Vent(["Torcia di Sfiato (T3)"])
    end

    subgraph Chimica["Sintesi Acido (T4)"]
        Salt["Sale Minerale (T2)"] --> ClCell[["Cella Cloro-Soda (T3)"]]
        ClCell --> Chlorine[("Gas Cloro (T3)")] & Soda["Soda Caustica (T3)"]
        Chlorine & H2 --> AcidReactor[["Reattore di Sintesi (T4)"]]
        AcidReactor --> Acid[("Acido (T4)")]
    end
```

---

## 4. Prodotti Intermedi e Finali (Solidi Lavorati)

| Prodotto Solido | Tier | Categoria | Ruolo Primario nel Gameplay |
|---|---|---|---|
| **Ferro** | T1 | Metallo raffinato | Carpenteria base, nastri, piastre e armamenti T1. |
| **Rame** | T1 | Metallo raffinato | Cablaggi, bobine elettriche e nodi di trasmissione T1. |
| **Silicio Industriale** | T2 | Semiconduttore base | Sabbia + Carbone in fornace ad arco; elettronica T2, pannelli solari, droni base. |
| **Grafite** | T2 | Carbonio compresso | Carbone compresso; dissipatori termici, elettrodi e leghe T2. |
| **Vetro / Metavetro Tecnico** | T2 | Vetro speciale | Tubazioni trasparenti per fluidi, lenti, isolamento ottico. |
| **Acciaio** | T2 | Lega metallica | Ferro + Carbone; nastri corazzati, tubi resistenti, telai T2. |
| **Sale Minerale** | T2 | Sottoprodotto chimico | Da Dissalatore; elettrolita per batterie al sodio, fondente forni. |
| **Acciaio Temprato** | T3 | Superlega strutturale | Filiera a cascata (Acciaio + Grafite); macchinari T3 e armature pesanti. |
| **Alluminio** | T3 | Metallo leggero | Elettrolisi da Bauxite T3 o attacco con Acido T4; strutture aeree veloci, dissipatori avanzati. |
| **Bioplastica** | T3 | Polimero sintetico | Da Cella a Bioplastiche (Nutrienti + Nafta); isolante dielettrico, cablaggi avanzati e chassis leggeri. |
| **Titanio** | T4 | Metallo chimico-termico | Minerale + Acido/Cloro + Idrogeno; condotte anticorrosione, criogenia e scafi T4. |
| **Carburo (Carbide)** | T4 | Superlega indurente | Titanio + Grafite ad alto calore; teste trivelle pesanti ad alta penetrazione, corazze balistiche e munizioni cinetiche. |
| **Wafer di Silicio** | T4 | Microelettronica | Silicio Industriale T2 + Acido T4 in Camera Bianca; componente per radar, ottiche di puntamento e Avionica T4. |
| **Barre di Combustibile Fissile** | T4 | Combustibile nucleare | Minerale di Uranio arricchito con Acido T4 in centrifuga; alimenta centrali nucleari e armamenti pesanti. |
| **Scorie Radioattive Esauste** | T4 | Sottoprodotto critico | Rilasciate da reattori a fissione; non stoccabili nel Core; richiedono vasche a flusso costante o riciclo. |
| **Uranio Impoverito** | T4 | Metallo balistico | Da ritrattamento chimico scorie con Acido; proiettili penetranti e corazze cinetiche pesanti. |
| **Lega di Sopratensione (Surge Alloy)** | T5 | Superlega elettromagnetica | Rame T1 + Silicio T2 + Piombo T3 + Titanio T4; superconduzione e reti ultra-energetiche T5. |

### 4.1 Silicio Industriale e Rame (Tier 1 / Tier 2)
- **Rame (Tier 1)**: Fusione di Minerale di Rame o recupero da Rottami (Scrap).
- **Silicio Industriale (Tier 2)**:
  - *Ricetta*: Sabbia + Carbone in fornace ad arco (richiede fornitura elettrica stabile T2).
  - *Uso*: Elettronica T2, assemblaggio droni base, sensoristica e componenti intermedi.
- **Wafer di Silicio (Tier 4)**: Purificazione chimica avanzata di Silicio Industriale (T2) con Acido (T4) in Camera Bianca. Ingrediente microelettronico indispensabile per l'assemblaggio del *Modulo Avionica (T4)*.

```mermaid
flowchart LR
    CopperOre[/"Minerale di Rame (T1)"/] --> CuFurnace[["Fornace Fusione (T1)"]] --> Cu["Rame (T1)"]
    Scrap[/"Rottami / Scrap (T1)"/] --> CuFurnace
    Sand[/"Sabbia (T1)"/] & Coal[/"Carbone (T1)"/] --> ArcFurnace[["Fornace ad Arco (T2)"]] --> Silicon["Silicio Industriale (T2)"]
```

### 4.2 Metalli e Leghe di Trasformazione

#### Filiera Ferro e Cascata dell'Acciaio (Tier 1 – Tier 3)
- **Ferro**: 
  - *Fornace a Combustione (Tier 1)*: Minerale di Ferro + Carbone come combustibile termico.
  - *Fornace ad Arco (Tier 2)*: Minerale di Ferro + Energia Elettrica (nessun consumo di combustibile solido).
- **Acciaio a Due Livelli**:
  - *Acciaio (Tier 2)*: Ferro + Carbone in fonderia (solido + solido); richiesto per nastri corazzati, tubazioni resistenti e macchinari T2.
  - *Acciaio Temprato (Tier 3)*: Filiera a cascata (**Acciaio + Grafite**) in fornace avanzata; mantiene attiva l'infrastruttura T2 senza renderla obsoleta.
  - *Evoluzione Macchinari*: Gli impianti prevedono tier successivi che complicano le meccaniche (input/output di fluidi e gas) per incrementare efficienza e resa.
- **Grafite (Tier 2)**: Compressione di Carbone per dissipatori ed elettrodi.

```mermaid
flowchart TD
    Scrap[/"Rottami / Scrap (T1)"/] -->|Separazione| Separator[["Separatore (T1)"]]
    Separator --> Fe["Ferro (T1)"] & Cu["Rame (T1)"]
    IronOre[/"Minerale di Ferro (T1)"/] --> FeFurnace[["Fornace Fusione (T1)"]] --> Fe
    Fe & Coal[/"Carbone (T1)"/] --> SteelMill[["Fonderia Acciaio (T2)"]] --> Steel["Acciaio (T2)"]
    Coal --> Press[["Pressa Grafite (T2)"]] --> Graphite["Grafite (T2)"]
    Steel & Graphite --> AdvSteelMill[["Fornace Avanzata (T3)"]] --> AdvSteel["Acciaio Temprato (T3)"]
```

#### Doppia Via della Bauxite e Alluminio (Tier 3 – Tier 4)
- **Alluminio (Progressione a Due Stadi da Bauxite)**:
  - *Stadio Tier 3 (Elettrolisi Diretta a Secco)*: `Bauxite + Alta Potenza Elettrica` $\rightarrow$ Alluminio (resa base 1:1, pulito ma energivoro).
  - *Stadio Tier 4 (Idrometallurgia con Acido)*: `Bauxite + Acido` $\rightarrow$ Alluminio (resa 2.5x-3x, basso consumo energetico) + **Scorie Chimiche**.
- **Doppia Via di Trattamento Scorie Chimiche**:
  1. *Via Elettrochimica (Soda Caustica)*: `Scorie Chimiche + Soda` (da cella cloro-soda) $\rightarrow$ fanghi neutralizzati e fumi inerti.
  2. *Via Biologica (Bio-Reattore)*: Vasche di bio-filtrazione batterica per digestione dello scarto senza consumo di reagenti sintetici.

```mermaid
flowchart LR
    Bauxite[/"Bauxite (T3)"/] -->|Elettrolisi Diretta 1:1| DryAlCell[["Cella Elettrolitica (T3)"]] --> AlT3["Alluminio (T3)"]
    Bauxite & Acid[("Acido (T4)")] --> Leaching[["Vasca Lisciviazione (T4)"]] --> AlT4["Alluminio (T4)"]
    Leaching -.-> ChemSlag(["Scorie Chimiche (T4)"])
    ChemSlag & Soda["Soda Caustica (T3)"] --> NeutTank[["Neutralizzazione (T4)"]] --> Inerts(["Fanghi Neutralizzati (T4)"])
    ChemSlag --> BioFilter[["Bio-Reattore Filtro (T4)"]] --> BioSludge(["Fanghi Digestati (T4)"])
```

#### Filiera Titanio e Superlega Carburo (Tier 4)
- **Titanio (Tier 4)**: Minerale di Titanio purificato mediante attacco con Acido/Cloro e riduzione a idrogeno in atmosfera protetta. Metallo chimicamente inattaccabile: unico materiale idoneo a condotte per acidi concentrati, circuiti criogenici ad altissima pressione e scocche avanzate T4.
- **Carburo (Titanio + Grafite) (Tier 4)**: Superlega sinterizzata ad altissima temperatura. Materiale ultra-duro non impiegabile per condotte ma riservato a componenti soggetti ad abrasione o impatto estremo: teste di perforazione per trivelle T4 (perforazione di rocce dense), corazze balistiche rinforzate e penetratori cinetici.
- **Vetro / Metavetro Tecnico (Tier 2)**: Fusione di `2x Sabbia + 1x Sale Minerale` in Fornace da Vetro Tecnico (`glass-kiln`) per produrre `1x Metavetro` (ricetta implementata in M2-2, senza Piombo riservato a T3).

```mermaid
flowchart LR
    TiOre[/"Minerale di Titanio (T4)"/] & Acid[("Acido (T4)")] & H2[("Idrogeno H2 (T3)")] --> TiSmelter[["Purificazione & Riduzione (T4)"]]
    TiSmelter --> Ti["Titanio (T4)"]
    Ti & Graphite["Grafite (T2)"] --> Sintering[["Fornace Sinterizzazione (T4)"]]
    Sintering --> Carbide["Carburo (T4)"]
```

### 4.3 Macromoduli e Semilavorati Pesanti 2x2 (Tier 4 – Tier 5)

A partire dal Tier 4, l'industria adotta un terzo standard logistico indipendente: **macromoduli su nastri pesanti 2x2**.
- **Regola Non-Core**: Questi semilavorati non possono essere immagazzinati nel Nucleo (Core) né viaggiare su nastri standard 1x1. Esigono catene di trasporto e montaggio dedicate.
- **Stoccaggio Locale a Buffer Ridotto**: L'accumulo è limitato a *Sili Modulari 4x4* a capienza ridotta (8–16 moduli max).
- **Backpressure & Congelamento On-Demand**: Se le linee a valle o i buffer sono saturi, la produzione si arresta naturalmente; gli impianti a monte devono gestire calore residuo e scarti chimici senza collassare.
- **Vincolo Topologico "Massimo 2 Ingressi 2x2"**: Poiché sulle linee 2x2 vige il divieto assoluto di ponti e incroci sovrapposti, un impianto finale (assemblatore unità, bastione o centrale) può accogliere fisicamente al massimo 2 (eccezionalmente 3) nastri 2x2 distinti. La produzione di unità modulari opera quindi sulla regola a due fattori: `1x Scheletro Base + 1x Sottosistema = Unità Finita`.
- **Tre Baie Produttive Specializzate (Footprint 4x4)**:
  1. *Officina Meccanica Pesante*: lavora leghe strutturali e telai (Acciaio Temprato, Titanio, Carburo, Alluminio).
  2. *Camera Bianca Elettro-Ottica*: lavora semiconduttori, matrici fluide e superconduttori (Wafer di Silicio, Bioplastica, Rame, Criofluid, Surge Alloy).
  3. *Fonderia d'Armamenti (Ordnance Yard)*: integra chimica, metallurgia pesante e carichi balistici/energetici.

| Macromodulo (2x2) | Tier | Impianto Produttore (4x4) | Input Richiesti | Impiego Industriale / Strutturale | Impiego Bellico / Unità (Componibilità) |
|---|---|---|---|---|---|
| **Telaio Meccanico Pesante** | **T4** | Officina Meccanica | Acciaio Temprato + Carburo + Titanio | Sili stoccaggio 4x4, presse idrauliche | Scheletro portante per veicoli terrestri pesanti ed esoscheletri T4 |
| **Modulo Propulsione Vettorizzata** | **T4** | Officina Meccanica | Titanio + Alluminio + Idrogeno (fluido) | Hangar droni cargo, piattaforme logistiche | Propulsione droni cargo (T4) e scafi aerei/navali rapidi |
| **Modulo Avionica e Guida** | **T4** | Camera Bianca | Wafer di Silicio + Bioplastica + Rame | Radar a lungo raggio, controllo droni, antenne | Testate a guida autonoma e sistemi di puntamento unità |
| **Modulo Torretta Cinetica / Balistica** | **T4** | Fonderia Armamenti | Acciaio Temprato + Alluminio + Munizioni Uranio/Grafite | Torrette balistiche a terra | Sottosistema arma: Cannone automatico pesante / Autocannon T4 |
| **Modulo Lanciatore a Saturazione** | **T4** | Fonderia Armamenti | Alluminio + Bioplastica + Combustibile/GPL | Batterie lanciamissili fisse di settore | Sottosistema arma: Pod missilistico guidato (sciami T4) |
| **Bobina Superconduttrice** | **T5** | Camera Bianca | **1x Modulo Avionica (T4)** + Surge Alloy + Piombo + Criofluid | **Innesco (Priming) Reattore a Fusione T5**; accumulatori | Generatore Scudi di Forza T5 / Acceleratore Railgun |
| **Chassis Colossale a Sospensione** | **T5** | Officina Meccanica | **1x Telaio Pesante (T4)** + Surge Alloy + Carburo | Strutture e piattaforme pesanti | Scheletro base per unità colossali T5 (Titan-class) |
| **Proiettore a Energia Diretta / Fascio** | **T5** | Fonderia Armamenti | **1x Bobina Superconduttrice (T5)** + Carburo + Idrogeno compresso | Difesa planetaria / Railgun a terra | Sottosistema arma: Raggio a particelle / Fascio plasma T5 |

```mermaid
flowchart LR
    subgraph BaieT4["Baie di Fabbricazione 4x4 (Input 1x1 -> Output 2x2)"]
        MechShop[["Officina Meccanica (4x4)"]] --> Frame4{{"Telaio Pesante (T4)"}}
        MechShop --> Prop4{{"Modulo Propulsione (T4)"}}
        CleanRoom[["Camera Bianca (4x4)"]] --> Av4{{"Modulo Avionica (T4)"}}
        Armory[["Fonderia Armamenti (4x4)"]] --> Gun4{{"Torretta Cinetica (T4)"}}
        Armory --> Miss4{{"Lanciatore Saturazione (T4)"}}
    end
```

```mermaid
flowchart LR
    Av4{{"Modulo Avionica (T4)"}} & Surge["Surge Alloy (T5)"] & Pb["Piombo (T3)"] & Cryo[("Criofluid (T4)")] --> CleanRoom5[["Camera Bianca (T4/T5)"]] --> Coil5{{"Bobina Superconduttrice (T5)"}}
    Frame4{{"Telaio Pesante (T4)"}} & Surge & Carb["Carburo (T4)"] --> MechShop5[["Officina Meccanica (T4/T5)"]] --> Colossus5{{"Chassis Colossale (T5)"}}
    Coil5 & Carb & H2[("Idrogeno (T3)")] --> Armory5[["Fonderia Armamenti (T4/T5)"]] --> Beam5{{"Proiettore Fascio (T5)"}}
```

```mermaid
flowchart LR
    Frame4{{"Telaio Pesante (T4)"}} & Gun4{{"Torretta Cinetica (T4)"}} ==> UnitAssT4[["Assemblatore Unità T4 (Blindato Balistico)"]]
    Prop4{{"Modulo Propulsione (T4)"}} & Av4{{"Modulo Avionica (T4)"}} ==> DroneAssT4[["Assemblatore Droni Cargo T4"]]
    Colossus5{{"Chassis Colossale (T5)"}} & Beam5{{"Proiettore Fascio (T5)"}} ==> UnitAssT5[["Assemblatore Unità T5 (Colosso Plasma)"]]
    Coil5{{"Bobina Superconduttrice (T5)"}} ==> FusionPriming[["Innesco Reattore a Fusione (T5)"]]
```


### 4.4 Rete Logistica Droni da Carico (Tier 4)

La logistica aerea punto-punto si sblocca al Tier 4 come alternativa per il trasporto bulk su lunghe distanze o attraverso ostacoli naturali, senza sostituire i nastri pesanti terrestri:
- **Vincolo di Carico**: Trasporta **esclusivamente risorse standard 1x1** a lotti (capacità: 40–60 item per volo). È vietato il trasporto aereo di macromoduli 2x2, preservando l'integrità del puzzle planare a terra ("senza ponti").
- **Flusso Architetturale a 4 Stadi**:
  1. *Fabbrica Assemblatore Droni (4x4)*: riceve su nastro 2x2 `1x Modulo Avionica + 1x Modulo Propulsore Pesante` e assembla fisicamente il Drone Cargo.
  2. *Base di Lancio Centrale (Hangar 4x4)*: riceve e ospita i droni appena costruiti. Un drone può decollare solo se sul terreno esiste una Base di Ricarica già costruita e associata.
  3. *Base di Ricarica / Stallo (Dock 2x2)*: vincolo 1:1 (ogni base ospita e gestisce un solo drone). Fornisce l'alimentazione operativa e coordina la rotta del drone.
  4. *Punti di Carico e Scarico (2x2)*: stazioni a terra con filtro risorsa impostabile dal giocatore (il Punto di Carico riceve risorse dai nastri della miniera/fabbrica; il Punto di Scarico le immette sulla linea ricevente).
- **Doppia Alimentazione Operativa della Base di Ricarica**:
  - *Modalità Elettrica*: solo energia continua ($\sim$400 kW); ricarica a induzione prima del decollo (turnaround 6–8 s, velocità di volo standard).
  - *Modalità Chimica*: bassa potenza ($\sim$80 kW) + Idrogeno H2 o Biogas/GPL; rifornimento chimico rapido (turnaround 2–3 s, velocità di volo +40%).

```mermaid
flowchart LR
    Factory[["Fabbrica Droni (4x4)"]] -->|Drone Costruito| Hangar[["Base di Lancio Centrale (4x4)"]]
    Hangar -.->|Decollo solo con Dock attivo| Dock[["Base di Ricarica (Dock 1:1)"]]
    Dock --> Drone(("Drone Cargo (T4)"))
    Drone <-->|Prelievo Lotti 1x1| LoadPt[["Punto di Carico (2x2)"]]
    Drone <-->|Consegna Lotti 1x1| UnloadPt[["Punto di Scarico (2x2)"]]
```

---

## 5. Meccaniche Energetiche e Generazione Elettrica

L'energia sul terzo pianeta non è un pool passivo: esige bilanciamento in tempo reale, gestione della frequenza e tolleranze termiche rigorose. Le strutture di generazione supportano combustibili ed elementi termovettori differenziati anche tra Tier diversi.

### 5.1 Tabella di Sintesi delle Strutture Energetiche

| Struttura Energetica | Tier | Impronta | Input Ammessi (Combustibili / Termovettori) | Output / Resa | Meccanica Operativa e Tolleranza |
|---|---|---|---|---|---|
| **Generatore Termico a Carbone** | T1 | 2x2 | Carbone (T1) / Bitume (T3) + **Salamoia (T1)** o **Acqua Purificata (T2)** | Potenza elettrica continua ($\sim$150 kW) | Erogazione diretta in rete. Vapore disperso all'atmosfera. Flessibile: con Salamoia resa al 55% per depositi; con Acqua Purificata resa 100%. |
| **Pannello Solare Base** | T1 | 1x1 | Luce solare (passivo) | $\sim$20 kW | Output ridotto privo di consumi; ideale per trivelle e pompe isolate. |
| **Centrale ad Alta Pressione** | T2 | 3x3 | Carbone (T1) / Nafta (T3) / Idrogeno (T3) + **Esclusivamente Acqua Purificata (T2)** | Potenza elettrica elevata ($\sim$800 kW) | Erogazione diretta in rete; vapore disperso. Rigida: tollera solo Acqua Purificata. Con Salamoia va in stallo per corrosione. |
| **Turbina Cogenerativa a Vapore** | T2 | 2x2 | **Vapore da Forni/Fonderie industriali** | Potenza di recupero ($\sim$200–350 kW) | Recupero energetico su calore di processo: consuma il vapore prodotto dal raffreddamento dei forni metallurgici. |
| **Torre di Raffreddamento (Condensatore)** | T2 | 2x2 | **Vapore esausto** | Recupero Acqua Purificata (70% ricircolo) | Condensa il vapore per riciclare acqua liquida; essenziale in settori aridi a basso apporto idrico. |
| **Turbina a Gas di Picco** | T3 | 2x2 | **GPL (T3)** (+ Ozono T3 comburente booster) | Alta potenza impulsiva ($\sim$1200 kW) | Avvio rapidissimo (1–2s) per picchi di consumo; alto rischio incendio se danneggiata. |
| **Generatore Termico a Nafta** | T3 | 3x3 | **Nafta (T3)** / Combustibile liquido | Potenza base continua ($\sim$900 kW) | Generazione continua a basso ingombro logistico integrata nelle raffinerie. |
| **Centrale Nucleare a Fissione** | T4 | 4x4 | **Barre Combustibile Fissile (T4)** + **Criofluid Freddo (T4)** (circuito chiuso) | Potenza massiva ($\sim$4–6 MW) | Genera Scorie Radioattive (Non-Core); esige Criofluid a circuito chiuso. Rischio meltdown senza flusso. |
| **Reattore a Fusione Magnetica** | T5 | 5x5 | Innesco: **2x Bobine Superconduttrici (T5)** (nastro 2x2); Esercizio: **Idrogeno puro (T3)** + **Criofluid Freddo (T4)** | Potenza estrema ($\sim$15–25 MW) | Confinamento magnetico; richiede innesco con bobine 2x2. Rischio Quench termomagnetico con rottura bobine se cessa il Criofluid. |
| **Accumulatore a Ioni di Sodio** | T2 | 1x1 | Energia elettrica di rete | Buffer chimico 1.5 MJ | Accumulo modulare T2 realizzato con Sale Minerale T2 + Ferro T1. |
| **Volano d'Inerzia (Flywheel)** | T2 | 2x2 | Energia cinetica rotante | Stabilizzazione dinamica (5–10s) | Assorbe transitori e gradini di carico proteggendo la frequenza di rete. |
| **Dissipatore di Carico (Dump Load)** | T2 | 2x2 | Eccesso di potenza elettrica non richiesta | Calore termico disperso | Evacua sovratensioni evitando surriscaldamento o scatto dei nodi. |
| **Sezionatore di Rete (Breaker)** | T2 | 1x1 | Soglie di frequenza/tensione impostabili | Sgancio selettivo di linea | Separa le utenze secondarie in sotto-generazione per salvare il ciclo termico vitale (black-start). |

### 5.2 Dettaglio Operativo dei Cicli di Generazione

#### Generazione Termica Diretta e Flessibilità Idrica (Tier 1 vs Tier 2)
- **Generatore Termico a Carbone (T1)**: Progettato per l'avvio rapido e flessibile. Brucia combustibile solido (Carbone o Bitume) e consuma acqua erogando direttamente energia elettrica alla rete. Il vapore viene disperso automaticamente all'atmosfera. Accetta sia Salamoia grezza T1 (resa dimezzata al 55% per depositi salini) sia Acqua Purificata T2 (resa 100%).
- **Centrale ad Alta Pressione (T2)**: Brucia combustibili a più alta densità (Carbone, Nafta o Idrogeno) con immissione di sola Acqua Purificata (T2) per erogare potenze elevate continue ($\sim$800 kW). La Salamoia è categoricamente esclusa per evitare la corrosione rapida delle caldaie.
- **Cogenerazione da Forni e Fonderie**: I forni metallurgici pesanti (fonderie ad arco, forni d'acciaio, sinterizzazione) raffreddati con Acqua Purificata generano **Vapore** in condotta; convogliato a Turbine Cogenerative dedicate, restituisce alla rete il 15–25% dell'energia assorbita per la fusione.

#### Ciclo a Idrocarburi (Tier 3)
- **Turbine a Gas**: Consumano la frazione leggera (**GPL T3**). Funzionano come impianti di picco ad accensione istantanea.
- **Generatori a Nafta**: Consumano la frazione media liquida per garantire potenza di base continua senza richiedere circuiti a vapore.

#### Ciclo Nucleare e Fusione (Tier 4 / Tier 5)
- **Centrale a Fissione (T4)**: Consuma Barre di Combustibile Fissile T4 generando direttamente potenza massiva ($\sim$4–6 MW). Rilascia Scorie Radioattive che devono essere estratte per scongiurare il surriscaldamento. Richiede Criofluid continuo a circuito chiuso.
- **Reattore a Fusione (T5)**: Generazione ad altissima densità alimentata da Idrogeno puro compresso.
  - *Innesco a Bobine 2x2 (Priming)*: Una volta piazzata la struttura sul terreno, il reattore rimane inerte finché non riceve fisicamente su nastro pesante 2x2 le **Bobine Superconduttrici (T5)** necessarie al confinamento toroidale (2x o 4x bobine).
  - *Quench Termomagnetico*: I magneti toroidali richiedono Criofluid Freddo continuo a circuito chiuso. Se il flusso criogenico si interrompe (per blackout o rottura tubazioni), l'innalzamento termico causa l'istantanea perdita di superconduttività (**quench**): il campo magnetico decade, la resistenza ohmica impenna provocando lo scatto immediato dei sezionatori di rete e la sovratemperatura distrugge le bobine interne, imponendo un nuovo ciclo di trasporto macromoduli 2x2 per ripristinare l'impianto.

```mermaid
flowchart TD
    subgraph Fissile["Estrazione & Arricchimento T4"]
        Shield["Piombo Schermante (T3)"] -.-> UraniumOre[/"Minerale di Uranio (T4)"/]
        UraniumOre & Acid[("Acido (T4)")] --> Centrifuge[["Centrifuga (T4)"]]
        Centrifuge --> FuelRods["Barre Combustibile Fissile (T4)"]
    end

    subgraph Centrale["Fissione & Potenza"]
        FuelRods --> Reactor[["Centrale a Fissione (T4)"]]
        Reactor --> Waste(["Scorie Radioattive (T4)"])
    end

    subgraph Scorie["Doppia Via di Gestione Scorie"]
        Waste -->|Raffreddamento Idrico| Pool[["Vasca Flusso Continuo (T4)"]]
        Pool -.->|Se Flusso = 0| Meltdown(["Ebollizione / Radiazioni (T4)"])
        Waste -->|Ritrattamento Chimico| Reprocessor[["Impianto Riciclo (T4)"]]
        Acid -.-> Reprocessor
        Reprocessor --> RecycledFuel["Fissile Secondario (T4)"] --> FuelRods
        Reprocessor --> Depleted["Uranio Impoverito (T4)"] --> Munitions["Proiettili Balistici (T4)"]
    end
```

### 5.3 Meccanica Termica, Cogenerazione e Fluidi Termovettori
Al posto del puzzle rigido a blocchi adiacenti (stile Erekir), la termica è concepita come grandezza industriale fluida:
- **Calore e Vapore di Processo**: Le centrali termiche convertono l'energia ed evacuano il vapore all'esterno senza vincoli di tubature obbligatorie. Al contrario, i forni industriali pesanti possono essere raffreddati con Acqua Purificata: l'acqua asporta il calore di scarto ed esce come **Vapore** in condotta.
- **Recupero Cogenerativo & Riciclo Idrico**:
  - *Turbine Cogenerative*: consumano il vapore dei forni per restituire alla rete una frazione consistente dell'energia spesa per la lavorazione termica dei metalli.
  - *Torri di Raffreddamento / Condensatori*: consumano vapore esausto e ricondensano il 70% di Acqua Purificata, utili in settori aridi a basso approvvigionamento idrico.
- **Vettori Termici in Condotta**: Il calore viaggia nei tubi standard tramite fluidi vettori (Vapore da forni T2-T3, Criofluid T4 per raffreddamento estremo), mantenendo il layout di fabbrica flessibile e orientato alla logistica di rete.
- **Ciclo Criogenico (Chiuso vs A Perdere)**:
  - *Circuito Chiuso Industriale*: Nei reattori nucleari e forni pesanti per Carburo, il Criofluid entra freddo, asporta calore estremo ed esce come *Criofluid Caldo/Esausto*; va riconvogliato a radiatori/chiller ventilati (per essere riabbassato di temperatura) o a scambiatori termici per cogenerazione.
  - *A Perdere Difensivo*: Sulle torrette difensive e scudi opera a perdere evaporando allo sparo, senza imporre complesse tubazioni di ritorno sulla linea del fronte.

```mermaid
flowchart LR
    pur_water[("Acqua Purificata (T2)")] -->|Raffreddamento| furnaces[["Forni T2 (Silicio / Acciaio)"]]
    furnaces --> steam[("Vapore di Processo (T2)")]
    steam --> turbine[["Turbina Cogenerativa (~240 kW)"]]
    turbine --> exhaust[("Vapore Esausto (T2)")]
    exhaust --> cooling[["Torre di Raffreddamento (70%)"]]
    cooling --> pur_water
```

*Produzione*: `Acqua Purificata (T2) + Titanio (T4)` → `Mixer Criogenico (T4)` → `Criofluid Freddo (T4)`.

```mermaid
flowchart LR
    cryo_cold[("Criofluid Freddo (T4)")] -->|Circuito Chiuso| thermal_load[["Reattori / Forni Pesanti (T4)"]]
    thermal_load --> cryo_hot[("Criofluid Esausto (T4)")]
    cryo_hot --> chiller[["Radiatore / Chiller (T4)"]]
    chiller --> cryo_cold
    cryo_cold -->|A Perdere| turrets[["Torrette Difesa (T4)"]]
```

### 5.4 Rete Elettrica Dinamica, Stabilità e Sezionamento di Settore
- **Indice di Frequenza e Bilanciamento (100% nominale)**: La rete misura in tempo reale il rapporto tra potenza generata e carico assorbito.
- **Sotto-generazione & Rischio Blackout Loop**: Se il consumo supera la generazione (`Produzione < Carico`), la frequenza cala (sotto 80%). A differenza di Mindustry vanilla in cui le macchine rallentano passivamente senza conseguenze terminali, il rallentamento delle pompe idriche e dell'alimentazione combustibile deprime ulteriormente le centrali, innescando il **collasso a catena totale della rete (blackout loop)**.
- **Sovra-generazione & Dump Loads**: Su impianti rigidi a spegnimento lento (fissione nucleare), la potenza eccedente non richiesta viene dissipata in calore disperso nell'aria dai *Dissipatori di Carico (Dump Load)* per scongiurare scatti di tensione.
- **Sezionatori di Linea (Breakers)**: Blocchi elettrici automatici interposti tra la centrale e i complessi industriali. Quando la frequenza scende sotto una soglia di sicurezza prestabilita (es. 85%), il sezionatore **stacca i carichi pesanti non essenziali**, preservando l'alimentazione al 100% per pompe, trivelle combustibile e servizi vitali (black-start garantito).
- **Sistemi di Accumulo Dinamico**:
  - *Volano d'Inerzia (Flywheel 2x2)*: immagazzina energia cinetica pura con tempo di risposta istantaneo (5–10s); non sostituisce la batteria ma assorbe i gradini d'avvio e compra tempo per evitare lo scatto prematuro dei sezionatori.
  - *Accumulatore a Ioni di Sodio (1x1)*: buffer chimico modulare per compensare i deficit energetici di durata media.

```mermaid
stateDiagram-v2
    [*] --> Nominale
    Nominale --> Sovrafrequenza: "Produzione > Carico (>102%)"
    Sovrafrequenza --> Nominale: "Dump Load attivo (fino a 115%) / carico bilanciato"
    Nominale --> SupportoRiserva: "Produzione < Carico"
    SupportoRiserva --> Nominale: "Produzione >= Carico"
    SupportoRiserva --> SgancioSezionatore: "Riserva <=15% e freq < 85%"
    SgancioSezionatore --> Brownout: "Deficit persistente (freq < 80%)"
    Brownout --> SgancioSezionatore: "Recupero generazione"
    SgancioSezionatore --> Nominale: "freq >= 95% stabile per 3s (riarmo)"
```

---

## 6. Biomeccanica, Bio-Reattore e Nuove Filiere Biologiche

La biomeccanica sul terzo pianeta introduce la biochimica industriale tramite complessi modulari a celle biologiche aggregate ed espandibili:

### 6.1 Struttura e Meccanica Operativa (Celle Modulari Aggregate)
- **Moduli Base di Coltura (2x2)**: Al posto di un unico edificio massiccio rigido, le vasche si espandono affiancando moduli biologici 2x2. I blocchi a contatto si fondono logicamente formando una singola macro-cella che condivide buffer interno, nutrienti e inerzia termico-biologica.
- **Regola di Specializzazione Esclusiva**: Ogni macro-complesso di vasche viene dedicato a **una singola filiera specializzata**. È vietato mescolare processi o ricette diverse all'interno dello stesso bacino biologico.
- **Comportamento a Coltura Viva**:
  - *Regime nominale*: consuma nutrienti biologici base (**Acqua Purificata T2 + Carbone T1 + Sale Minerale T2**) operando al 100% di resa.
  - *Stasi a buffer saturo*: se l'output a valle è pieno, la coltura entra in stasi (consumo vitale ridotto al 10%) per non deperire.
  - *Deperimento a secco*: la mancanza prolungata di nutrienti fa collassare la colonia batterica, imponendo un ciclo di riavvio a shock energetico.

### 6.2 Le Tre Specializzazioni Industriali

| Specializzazione | Tier | Input Primari | Output Primario | Sottoprodotto / Scarto | Ruolo nel Gameplay |
|---|---|---|---|---|---|
| **Cella a Bioplastiche** | T3 | Nutrienti T2 + **Nafta (T3)** | **Bioplastica (T3)** (solido) | Nessuno | Isolante e dielettrico per circuiti stampati avanzati T3/T4, cavi di potenza e gusci leggeri per droni. |
| **Cella a Bio-Filtrazione & Bonifica** | T2/T3 | Acidi esausti + Acque reflue di processo | **Acqua Purificata (T2)** (riciclo 80%) | Nessuno | Bonifica chimica a circuito chiuso: neutralizza gli scarti acidi e rigenera l'acqua purificata, evitando sversamenti d'emergenza. |
| **Cella a Bio-Gassificazione (Biometano)** | T3 | Nutrienti T2 + **Bitume / Catrame (T3)** | **Gas / Biogas (GPL T3)** (gas in condotta) | **Acqua (T1)** | Valorizzazione biologica della frazione pesante del petrolio: converte il bitume viscoso in gas combustibile per turbine e forni, con rilascio di acqua secondaria. |

```mermaid
flowchart TD
    subgraph Nutrienti["Alimentazione Vitale Base"]
        PurWater[("Acqua Purificata (T2)")] & Coal["Carbone (T1)"] & Salt["Sale Minerale (T2)"] --> BioFeed["Nutrienti Biologici (T2)"]
    end

    subgraph Spec1["1. Cella Bioplastiche (T3)"]
        BioFeed & Naphtha[("Nafta (T3)")] --> BioPlasticsCell[["Macro-Cella Bioplastica (T3)"]]
        BioPlasticsCell --> Bioplastic["Bioplastica (T3)"]
    end

    subgraph Spec2["2. Cella Bio-Filtrazione (T2/T3)"]
        AcidWaste[("Acidi Esausti (T4)")] --> BioFilterCell[["Macro-Cella Bio-Filtro (T2/T3)"]]
        BioFilterCell --> RecycledWater[("Acqua Purificata (T2)")]
    end

    subgraph Spec3["3. Cella Bio-Gassificazione (T3)"]
        BioFeed & Bitumen[("Bitume Pesante (T3)")] --> BioGasCell[["Macro-Cella Gassificazione (T3)"]]
        BioGasCell --> Biogas[("Biogas / GPL (T3)")]
        BioGasCell --> WasteWater[("Acqua (T1)")]
    end
```

### 6.3 Piattaforma di Bio-Coltura Marina Galleggiante (Offshore Bio-Farm)

A differenza dei complessi biochimici terrestri a terraferma (che operano su cicli a idrocarburi per Bioplastiche e Gassificazione da Bitume), la **Piattaforma Galleggiante (moduli 2x2)** è specializzata nell'ecosistema acquatico:
- **Efficienza da Risorse Naturali**: Essendo immersa nell'oceano, **non consuma Acqua Purificata né Sale Minerale** (assorbiti direttamente e passivamente dall'acqua marina circostante). Richiede esclusivamente luce solare e una modesta alimentazione elettrica ($\sim$20 kW) per le pompe di aerazione.
- **Esclusioni di Processo in Acqua**: Le lavorazioni pesanti a base di idrocarburi (Bioplastiche da Nafta e Bio-Gassificazione da Bitume) sono categoricamente **escluse in mare** e confinate agli impianti terrestri.
- **Le Tre Specializzazioni Marine**:
  1. *Bio-Filtrazione & Bonifica Marina*: tratta reflui e acidi industriali sversati in mare, rigenerando l'acqua e bonificando il bacino oceanico circostante.
  2. *Fotolisi Algale (Bio-Idrogeno Marino)*: scissione fotolitica naturale dell'acqua marina sotto irraggiamento solare; eroga **Idrogeno puro H2 (T3)** in condotta/bombola per alimentare turbine a gas e forni di riduzione metallurgica senza passare per la raffinazione fossile.
  3. *Coltura di Biomassa Algale Concentrata (Item 1x1)*: panetti solidi di alghe marine essiccate al sole; caricabili su chiatte o droni cargo, fungono da **sostituto ecologico del Carbone** per bio-reattori terrestri e forni industriali.

```mermaid
flowchart TD
    subgraph Mare["Ambiente Oceanico Passivo (Input Gratuiti)"]
        SeaWater[("Acqua Marina Illimitata")] & Sun["Irraggiamento Solare"] --> MarineBio[["Piattaforma Bio-Coltura Marina (2x2)"]]
    end

    subgraph OutputMarini["Output Specializzati"]
        MarineBio -->|Fotolisi Algale| BioH2[("Bio-Idrogeno H2 (T3)")]
        MarineBio -->|Raccolta ed Essiccazione| BioPellet["Biomassa Algale (Item 1x1 - Sostituto Carbone)"]
        MarineBio -->|Bio-Filtrazione| CleanSea[("Bonifica Reflui Oceanici")]
    end
```

---

## 7. Materiali Avanzati ed Endgame (Tier 5)

L'endgame industriale si struttura su un metallo superconduttore 1x1 e sui relativi macromoduli 2x2 per grandi opere energetiche e belliche:
- **Lega di Sopratensione (Surge Alloy) (T5)**: Superlega elettromagnetica avanzata in continuità con Serpulo. Vertice delle reti energetiche, del confinamento magnetico e dei conduttori ad altissima tensione.
  - *Ricetta industriale (Item 1x1)*: `Rame (T1) + Silicio Industriale (T2) + Piombo Schermante (T3) + Titanio (T4)` in **Fonderia di Sopratensione (T5)** ad altissimo assorbimento elettrico.
- **Macromoduli Endgame (2x2)**: La Lega di Sopratensione alimenta la cascata di produzione dei 3 macromoduli apicali (dettagliati in [Sezione 4.3](#43-macromoduli-e-semilavorati-pesanti-2x2-tier-4--tier-5)):
  1. *Bobina Superconduttrice (2x2)*: Camera Bianca, essenziale per il priming del Reattore a Fusione e scudi gravitazionali.
  2. *Chassis Colossale a Sospensione (2x2)*: Officina Meccanica, scheletro portante per unità d'assalto Titan-class.
  3. *Proiettore a Energia Diretta (2x2)*: Fonderia Armamenti, sottosistema per raggi a particelle e railgun planetari.

```mermaid
flowchart LR
    subgraph Sintesi["Fabbricazione Lega di Sopratensione (T5)"]
        Cu["Rame (T1)"] & Si["Silicio Industriale (T2)"] & Pb["Piombo Schermante (T3)"] & Ti["Titanio (T4)"] --> SurgeSmelter[["Fonderia di Sopratensione (T5)"]]
        SurgeSmelter --> SurgeAlloy["Lega di Sopratensione (T5)"]
    end
```

---

## 8. Meccaniche di Rete, Sottoprodotti e Gestione Scarti

- **Logistica Pesante 2x2 (Terzo Standard)**: Nastri direzionali 2x2 per macromoduli industriali. **Divieto assoluto di ponti/incroci sovrapposti**: l'assenza di ponti impone una progettazione planare rigorosa delle baie di fabbricazione ("assembly yard"), eliminando il layout caotico a spaghetti e premiando la pianificazione spaziale.
- **Pressione Idraulica e Pompaggio a Stadi (Confermata)**: I fluidi e i gas non viaggiano all'infinito a costo zero. Modello a stadi di gittata computazionalmente leggero (safe per le performance):
  - *Tubi Standard (1x1)*: raggio utile di spinta limitato (es. 20–25 blocchi); oltre tale distanza la portata decade rapidamente verso lo zero.
  - *Pompe di Rilancio Idrauliche (1x1 o 2x1)*: consumano energia per ristabilire la pressione del fluido per il segmento successivo.
  - *Compressori Gas*: dedicati alla pressurizzazione dei gas; assorbono più energia ed espongono a rischio deflagrazione/sfiato tossico se sovraccaricati o danneggiati.
  - *Condotti Pesanti Pressurizzati (T3/T4)*: realizzati in metalli avanzati (Titanio/Acciaio); aumentano portata e distanza di spinta per lunghe dorsali di distribuzione.
- **Rete Elettrica a Frequenza e Sezionamento di Settore**: La potenza generata deve bilanciare istantaneamente il carico. Presenza di interruttori/sezionatori per prevenire blackout a cascata e salvaguardare il ciclo termico primario (black-start).
- **Ciclo delle Scorie Nucleari (Vasca a Flusso Costante vs Riciclo Chimico)**: Le Scorie Radioattive non entrano nel Core (contaminazione). Lo smaltimento prevede due opzioni:
  - *Vasca di Raffreddamento ad Acqua Costante*: richiede flusso ininterrotto di Acqua Purificata (T2) per asportare calore residuo. Se il flusso cessa per blackout o tubi vuoti, l'acqua evapora e la vasca vaporizza nubi radioattive.
  - *Ritrattamento Chimico con Acido*: estrazione di isotopi residui per riciclare combustibile fissile e produzione di Uranio Impoverito per proiettili cinetici pesanti.
- **Clogging & Valvole di Sfogo Serbatoi**: Se i prodotti secondari o i gas saturano le linee, le fabbriche si arrestano (clogging). Per i fluidi e i gas, i serbatoi e i condotti integrano **Valvole di Sfogo** (sfogo automatico al 100% di riempimento) per disperdere l'eccedenza ed evitare il blocco a monte, sacrificando la risorsa dispersa.
- **Logistica Ibrida**: Condotti a flusso ordinato con smistatori a filtro integrato (Smart Routers) per evitare la congestione caotica di nastri.
- **Logistica Aerea Droni (Trasporto Bulk Solidi 1x1)**: Alternativa aerea di Tier 4 con droni assemblati da macromoduli. Vincolo a soli solidi 1x1, base di ricarica 1:1 e doppia modalità operativa (ricarica elettrica lenta vs propellente chimico rapido).
- **Cogenerazione Energetica**: Recupero del calore residuo dei forni industriali per generare vapore a ciclo secondario.
- **Logistica Petrolifera Offshore (Piattaforma -> Chiatta Cisterna -> Terminale Costiero)**:
  - *Piattaforma di Trivellazione Offshore (3x3 o 4x4)*: ancorata in Acqua Profonda su giacimenti sottomarini ad altissima resa (2.5x–3x rispetto ai pozzi terrestri). Buffer interno da 1.500 L con pontile di carico.
  - *Chiatta Cisterna (Tanker Barge)*: unità navale logistica dedicata (Tier 2/Tier 3, capacità 800 L) che naviga in spola automatica tra piattaforma e costa.
  - *Terminale Portuale Costiero (3x3)*: struttura sulla linea di battigia che riceve il greggio dalle chiatte e lo immette nelle condotte terrestri verso le raffinerie.
- **Contaminazione Persistente da Fallout e Bonifica Chimica a Unità**:
  - *Innesco da Incidente Industriale*: Meltdown di Centrale a Fissione T4 o ebollizione a secco della Vasca Scorie T4 per interruzione del flusso d'acqua purificata.
  - *Cratere Statico & Blocco Edificatorio*: I tile nel raggio dell'evento (es. 12–16 blocchi) si convertono istantaneamente in `Terreno Irradiato` permanente. Su queste celle vige il **divieto edificatorio assoluto** (`unbuildable`) e le unità/droni standard subiscono danno continuo da radiazioni (DoT) e rallentamento. La contaminazione non si propaga spontaneamente, proteggendo le performance computazionali del motore.
  - *Bonifica Mobile tramite Unità Schermate (Hazmat Units)*: La decontaminazione non avviene tramite edifici fissi, ma è demandata a **unità mobili/droni schermati** dotati di serbatoio per fluidi di lavaggio. Le unità si riforniscono presso punti di carico liquidi e spruzzano il reagente sui tile contaminati, ripristinandoli a suolo edificabile:
    - **Acqua Purificata (T2)**: Bonifica basica; richiede grandi volumi e tempi di lavaggio lunghi, ma sfrutta una risorsa industriale comune.
    - **Soda Caustica (T3)**: Neutralizzazione chimica avanzata (filiera cloro-soda); scioglie i composti radioattivi con efficienza quadrupla (3–4x più rapida), consentendo il recupero tempestivo del distretto industriale.

---

## 9. Registro delle Idee e Punti Aperti (Open Points)

### 9.1 Punti Aperti di Design e Meccaniche

I seguenti nodi strutturali sono emersi dalla revisione documentale e restano aperti prima dell'avvio di M3 (non ancora deliberati):
- **Censimento risorse e stato fisico scarti**: stato fisico della `Soda Caustica` (solido nei diagrammi §3.3/§4.2 vs liquido nei serbatoi Hazmat in §8 e [Decisione 0004](DECISIONS.md#0004--contaminazione-persistente-a-cratere-statico-e-bonifica-chimica-a-unit%C3%A0)); censimento in tabella di `Cloro`, `Soda Caustica`, `Scorie Chimiche`, `Criofluid Esausto`, `Biomassa Algale`, `Munizioni Uranio/Grafite`; definizione di `Acqua (T1)` (scarto Bio-Gassificazione); assenza di un produttore di `Acidi Esausti` prima di T4; destino finale di `Fanghi Neutralizzati / Digestati`.
- **Pressione idraulica e pesantezza petrolio (M3)**: modello computazionale discreto per il decadimento di portata sui condotti 1x1 e gestione dell'indice di pesantezza del grezzo rispetto ai `Liquid` singleton di Mindustry.
- **Bio-Celle 2x2 aggregate (M3)**: regole di confine tra specializzazioni diverse, eventuale bonus di aggregazione, durata prima del deperimento a secco e meccanica di riavvio a shock energetico.
- **Macromoduli 2x2, Droni Cargo e Offshore (M3–M5)**: architettura Payload 2x2 (rispetto ai `PayloadConveyor` 3x3 vanilla), selezione ricette nelle Baie 4x4, protocollo di pairing/rotte dei Droni Cargo e Tier/cantiere delle Chiatte Cisterna.
- **Progressione, unità e scala energetica**: definizione delle unità T1–T3 e del fabbricante delle unità Hazmat; condizione di conquista dei settori (Pure Factory vs ondate T3–T5); bilanciamento dei carichi elettrici T3–T5 (MW) rispetto a Fissione/Fusione.
- **Allineamenti codice M1/M2 da valutare**: `coalGenerator` che oggi rende il 100% a secco e il 55% con salamoia; `QuintessencePlanets.defaultCore` impostato a `Blocks.coreShard`; assenza di filoni a parete e `Scrap` in `AthanorPlanetGenerator`; effetto effettivo in gioco di brownout e sovra-frequenza sui blocchi connessi al `PowerGraph`.

### 9.2 Selezione e Filtraggio Strutture dal Censimento

Dalla revisione critica del censimento canonico di Serpulo ed Erekir, le strutture adottate e integrate nel framework del pianeta Athanor sono così ripartite:

#### A. Logistica Solidi (1x1) — Standard Serpulo Integrale
La movimentazione base per gli item 1x1 adotta l'infrastruttura collaudata di Serpulo, riadattando le ricette di costruzione ai materiali industriali di Athanor (Ferro T1, Acciaio T2, Titanio T4):
- *Già implementati (M1–M2)*: `iron-conveyor`, `iron-router`, `iron-junction`, `iron-distributor`, `iron-sorter` (T1); `steel-conveyor` corazzato (T2).
- *Candidati M3–M4 da riadattare*: `Armored Conveyor`, `Overflow Gate`, `Underflow Gate`, `Item Bridge`, `Unloader`, `Container (2x2)`, `Vault (3x3)`, `Mass Driver (T4)`. Le varianti vanilla `Titanium Conveyor`, `Plastanium Conveyor` e `Phase Conveyor` richiedono rimappatura sui materiali di Athanor (`Plastanio` e `Tessuto di Fase` non esistono sul pianeta).

#### B. Logistica Liquidi e Gas — Standard Serpulo + Pressione a Stadi
L'impiantistica fluidica riutilizza il set funzionale di Serpulo con l'aggiunta delle grandezze fisiche native di pressione:
- *Già implementati (M1–M2)*: `iron-conduit`, `iron-liquid-router`, `iron-liquid-junction` (T1); `steel-conduit` resistente senza perdite (T2).
- *Candidati M3–M4 da riadattare*: `Pulse Conduit`, `Plated Conduit`, `Liquid Bridge`, `Liquid Container (2x2)` e `Liquid Tank (3x3)` con **Valvola di Sfogo** automatica al 100% anti-clogging. `Phase Conduit` richiede rimappatura senza `Tessuto di Fase`.
- *Apparati di Pressurizzazione Nativi*: **Pompa di Rilancio Idraulica (1x1 o 2x1)** per azzerare il decadimento di pressione ogni 20–25 blocchi; **Compressore Gas (2x2)** per spinta pneumatica in condotta.

#### C. Rete Elettrica e Distribuzione Energetica — Modello Ibrido (Serpulo + Erekir)
Infrastruttura di rete duale progettata per ottimizzare ordine visivo e capillarità:
- *Distribuzione Locale Capillare (già implementata T1)*: `copper-power-node` (1x1) a raggio radiale.
- *Dorsali a Lungo Raggio (già implementate T2)*: `steel-beam-node` (1x1, range 12) e `steel-beam-tower` (3x3, range 24) con raggio ortogonale/cardinale.
- *Accumulo e Controllo (già implementati T2)*: `sodium-battery` (1x1, 1.5 MJ), `flywheel` (2x2), `grid-breaker` (1x1), `dump-load` (2x2).
- *Candidati da valutare*: `Diode (1x1)` e compatibilità/ridondanza tra `Battery` / `Large Battery` di Serpulo e `sodium-battery` di Athanor.
- *Generatori*: Esclusione dei generatori vanilla incompatibili; adozione rigorosa del parco centrali modulari e termiche definito in [Sezione 5.1](#51-tabella-di-sintesi-delle-strutture-energetiche).

#### D. Fabbriche e Trasformazione Industriale
Confermata l'esclusione di puzzle termici adiacenti a favore delle linee di processo, complessi a celle biologiche modulari (Sezione 6) e delle 3 Baie 4x4 per i macromoduli 2x2 (Sezione 4.3).

#### E. Estrazione Mineraria e Pompe — Standard Ibrido Riconfermato
L'estrazione adotta un set rigoroso di strutture canoniche con input operativi obbligatori per ancorare la produzione alla morfologia di mappa (pareti rocciose vs pavimento sedimentario):
- *Perforatori da Parete (da Erekir)*:
  - **Plasma Bore (1x1)** (*implementato T1*): per filoni incassati di Ferro e Rame a parete; richiede alimentazione elettrica continua ($\sim$35 kW).
  - **Large Plasma Bore (2x2)**: per filoni profondi di Bauxite e Titanio a parete; richiede energia ($\sim$120 kW) + **Acqua Purificata (T2)** o **Idrogeno H2 (T3)** come fluido di taglio/lavaggio.
  - **Cliff Crusher (2x2)**: frantumazione di falesie per estrazione di Sabbia e Rottami; richiede energia ($\sim$80 kW) e acqua di abbattimento polveri.
- *Trivelle di Superficie (da Serpulo ed Erekir)*:
  - **Mechanical Drill (2x2, Serpulo)** (*implementata T1 come `PurityDrill`*): per giacimenti sedimentari aperti (Carbone, Sabbia, Rottami); richiede energia base ($\sim$15 kW) e accetta boost opzionale a Salamoia.
  - **Pneumatic Drill (2x2, Serpulo)**: per Bauxite e Carbone denso (da verificare il riferimento precedente a *Sale Minerale*, oggi prodotto solo dal Dissalatore); richiede energia ($\sim$60 kW) + **Salamoia (T1)** (resa 65%) o **Acqua Purificata (T2)** (resa 100%).
  - **Impact Drill (3x3, Erekir)**: per giacimenti profondi ad alta intensità (Titanio, Carbone compatto); richiede energia elevata ($\sim$240 kW) + **Acqua Purificata (T2)** a flusso continuo.
  - **Blast Drill (4x4, Serpulo)**: per minerale di Titanio massivo e **Uranio (T4)**; richiede potenza industriale ($\sim$600 kW) + **Criofluid Freddo (T4)** continuo contro il surriscaldamento.
- *Pompe e Idrocarburi (da Serpulo)*:
  - **Mechanical Pump (1x1)** (*implementata T1*): pompaggio base di Salamoia e Acqua grezza.
  - **Rotary Pump (2x2)**: portata elevata per bacini idrici e pozzi petroliferi terrestri.
  - **Oil Extractor (3x3)**: estrazione da falda profonda con iniezione di vapore di processo.
