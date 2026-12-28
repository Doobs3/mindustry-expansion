# Changelog

Cosa è cambiato per chi usa il progetto, versione per versione. Formato [Keep a Changelog](https://keepachangelog.com/it/1.1.0/), numerazione [SemVer](https://semver.org/lang/it/).

Una voce dice cosa cambia per chi usa, non quali file sono stati toccati: quelli sono nei commit. Se un cambiamento si vede solo da dentro il codice, non va qui. Nessun rilascio pubblico finché l'MVP non è completato (vedi [ROADMAP.md](ROADMAP.md)).

## [Non rilasciato]

### Aggiunto
- **Milestone M5 (Tier 5 — Lega di Sopratensione, Reattore a Fusione e Macromoduli Endgame):**
  - Item `surge-alloy` (`copper + silicon + lead + titanium`) e impianto `surge-smelter` (3x3, ~3.5 MW).
  - Cascata macromoduli 2x2 T4→T5 nelle baie produttive 4x4 esistenti (`superconducting-coil` in `clean-room`, `colossal-chassis` in `mechanical-workshop`, `directed-beam-projector` in `ordnance-yard`) con ingresso payload 2x2 dedicato e consumo elettrico dinamico T4/T5 (~3.2–4.0 MW).
  - Reattore a Fusione Magnetica `fusion-reactor` (5x5, ~20 MW): innesco fisico (priming) con 2x `superconducting-coil` su nastro 2x2, esercizio a idrogeno + criofluid a circuito chiuso (`hot-cryofluid`), spegnimento pulito senza danni se manca idrogeno e quench termomagnetico con scatto immediato dei sezionatori collegati (`GridBreakerBlock`) e distruzione bobine se cessa il criofluid a plasma attivo.
  - Assemblatore `unit-assembler-t5` (5x5, ~5 MW) a due fattori (`colossal-chassis + directed-beam-projector`) per l'unità endgame `plasma-colossus-t5`, albero tecnologico T5 completo, sprite placeholder e localizzazioni IT/EN.
- **Milestone M4 (Tier 4 — Macromoduli 2x2, baie 4x4, droni cargo, nucleare, criogenia e offshore):**
  - Infrastruttura offshore T3 (`offshore-bio-farm` con fotolisi/biomassa algale/bio-filtrazione, `offshore-oil-rig` 4x4 a resa 2.5x, `coastal-oil-terminal` 3x3 e unità `tanker-barge` 800 L).
  - Chimica, metallurgia e criogenia T4: sintesi acido, cracking bitume, lisciviazione bauxite 2.5x con trattamento scorie (`slag-neutralizer`, `slag-bio-filter`), `bio-filter-cell` (riciclo 80%), purificazione titanio, sinterizzazione carburo, mixer/chiller criogenico a circuito chiuso e trivelle `impact-drill` / `blast-drill`.
  - Sicurezza nucleare e fallout: centrifuga uranio, centrale a fissione ~5 MW raffreddata a criofluid, vasca raffreddamento scorie con ebollizione a secco (30s), impianto riciclo scorie, terreno irradiato non edificabile (`athanor-irradiated-ground`), unità/baia `hazmat-unit-bay` (acqua 1x / soda caustica 3.5x) e vincolo Non-Core su `core-hearth`.
  - Macromoduli 2x2 (`BuildPayload` non piazzabili), nastri/smistatori pesanti 2x2 senza ponti, `module-silo` 4x4, tre baie produttive configurabili 4x4 (`mechanical-workshop`, `clean-room`, `ordnance-yard`), assemblatori a due fattori (`unit-assembler-t4` -> `ballistic-tank-t4`, `cargo-drone-factory`) e rete logistica droni cargo T4 (`cargo-drone-hangar`, `cargo-drone-dock` elettrico/chimico, stazioni carico/scarico 40–60 item).
- **Milestone M3 (Tier 3 — Petrolio, bauxite, cloro-soda e bio-reattore):**
  - Giacimenti T3 (bauxite pavimento/parete, piombo, sale su saline, petrolio/scisti oleosi), trivelle con fluido obbligatorio, perforatore plasma pesante, pompa rotativa, estrattore petrolio, acciaio temprato, elettrolisi diretta bauxite e batteria grande al piombo ([M3-1](plans/M3-1_giacimenti_estrazione_metallurgia_t3.md)).
  - Torre di distillazione frazionata (split per pesantezza del settore), turbina a gas GPL con booster ozono, generatore a nafta, condotte pressurizzate a hop, pompa di rilancio liquidi, compressore gas, torcia di sfiato e serbatoio con valvola di sfogo ([M3-2](plans/M3-2_petrolio_generazione_pressione_t3.md)).
  - Cella elettrolitica acqua (`H2` + `O3`) e cella cloro-soda (`chlorine` + `caustic-soda`) ad uscite fisse separate ([M3-3](plans/M3-3_elettrolisi_cloro_soda_t3.md)).
  - Miscelatore nutrienti biologici (T2), bioplastica e bio-celle modulari aggregate 2x2 (`bioplastic-cell`, `biogas-cell`) con bonus cluster fino a +25% e ciclo di coltura viva ([M3-4](plans/M3-4_biomeccanica_celle_bioreattore_t3.md)).
- **Milestone M2 (Tier 2 — Rete dinamica, metallurgia e vapore):**
  - Dissalatore, Acqua Purificata, Sale Minerale e Silicio Industriale ([M2-1](plans/M2-1_dissalatore_silicio.md)).
  - Metallurgia T2 (Acciaio, Grafite, Vetro Tecnico) e logistica corazzata ([M2-2](plans/M2-2_metallurgia_e_logistica_t2.md)).
  - Rete elettrica dinamica con Sezionatori, Volani, Dissipatori di Carico e Accumulatori a Ioni di Sodio ([M2-3](plans/M2-3_rete_dinamica_e_stabilita.md)).
  - Centrale ad alta pressione, cogenerazione a vapore dai forni, torre di raffreddamento (ricircolo 70%) e dorsali Beam Node ([M2-4](plans/M2-4_alta_pressione_cogenerazione_beam.md)).
- **Milestone M1 (Tier 1 e pianeta Athanor giocabile):**
  - Contenuti base T1: minerali grezzi (Ferro, Rame), Ferro raffinato e Salamoia con localizzazione IT/EN e sprite placeholder ([M1-1](plans/M1-1_contenuti_base_t1.md)).
  - Terreni Athanor, bacini di salamoia, giacimenti a purezza variabile e classe `PurityDrill` ([M1-2](plans/M1-2_ambiente_e_giacimenti.md)).
  - Pianeta Athanor 3D indipendente con mesh esagonale, atmosfera, classificazione biomi e generatore procedurale settori a purezza pesata ([M1-3](plans/M1-3_pianeta_e_generatore.md)).
  - Set blocchi operativi T1: logistica ferro, condotte, nodi, fotovoltaico, generatore termico flessibile a salamoia (55%), trivelle a purezza, plasma bore elettrico, fonderie e core `Hearth` ([M1-4](plans/M1-4_blocchi_t1.md)).
  - Tech Tree T1 radicato in `coreHearth`, isolamento pianeta e validazione end-to-end su server headless Mindustry v160 ([M1-5](plans/M1-5_tech_tree_e_playtest.md)).
- **Milestone M0 (Toolchain e scaffolding):**
  - Configurazione Gradle (JDK 17, Android SDK/D8, compatibilità Desktop e Android dexing) e harness di test multi-livello ([M0](plans/M0_toolchain_e_scaffolding.md)).
