# Roadmap

Unico posto per stato e attività del progetto. Aggiornalo quando un'attività inizia, si chiude o cambia priorità. Niente stime di tempo, salvo richiesta dell'utente.

Dettaglia solo ciò su cui si lavora adesso: quello che viene dopo resta a grandi linee finché non tocca a lui.

**Obiettivo:** completare l'MVP giocabile del pianeta Athanor come **mondo sandbox** (`waves = false`) per testare l'intera tecnologia e le filiere T1–T5 prima del primo rilascio pubblico.
**Fuori perimetro:** campagna a settori mista (T1–T2 industriali, T3–T5 con ondate/combattimento, rimandata alla fase finale); nessun rilascio ufficiale / tag Git / promozione di `[Non rilasciato]` in [CHANGELOG.md](CHANGELOG.md) fino al completamento dell'MVP.

## Milestone
- **MVP Quintessence / Athanor (M0–M5)** — attiva; nessuna versione SemVer viene chiusa in [CHANGELOG.md](CHANGELOG.md) prima del completamento dell'MVP (`[Non rilasciato]` fino alla chiusura di M5).
  - M0–M4 completate (toolchain, Tier 1, Tier 2/rete dinamica/cogenerazione, Tier 3/petrolio/bauxite/cloro-soda/bio-reattore, Tier 4/macromoduli 2x2/baie 4x4/droni cargo/nucleare/criogenia/offshore).
  - M5 tracciata sotto come `T3`.

## In corso
- Nessuna voce attiva (in attesa di conferma dell'utente per attivare `T3`).

## Prossimi passi
In ordine di priorità. Indica le dipendenze.
- [ ] **T3** — Milestone M5: Tier 5, Lega di Sopratensione, Reattore a Fusione con priming/quench e Macromoduli Endgame.
- [ ] **T4** — Testing interattivo e debug wireless su Android (dipende da **T3**): validazione end-to-end dell'intero albero tecnologico sul settore iniziale (`10`, campagna esclusa per ora), rifinitura distribuzione risorse/spawn core e riforma sprite edifici/item/unità in stile vanilla.

## Problemi noti
- **Spawn del core nel settore `10`:** quando il centro `(width/2, height/2)` cade nella salamoia, il generatore forza una piattaforma circolare artificiale di raggio `8` in mezzo al mare (visibile nello screenshot Android); da sostituire con ricerca di una posizione asciutta naturale in **T4**.
- **Sprite non ambientali ancora placeholder:** l'ambiente di Athanor è ora derivato dagli asset vanilla (`tools/sync_athanor_env_sprites.py`), ma `core-hearth` e gli altri edifici, item e unità usano ancora sprite placeholder piatti.
- **Warning statici VSCode (da verificare):** segnalati in `FissionPlantBlock.java` (import `arc.math.Mathf` inutilizzato) e `QuintessenceBlocks.java` (non ancora ispezionato).
