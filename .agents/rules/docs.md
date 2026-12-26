---
trigger: glob
globs: "**/*.md"
---
<!-- ai-dev-framework v3.5.0: generato dal kit, non modificarlo. Regole del progetto in file separati. -->
# Come scrivere la documentazione

I documenti esistono per aiutare chi sviluppa, persona o agente, a fare un lavoro preciso. Ogni riga in più costa attenzione e contesto e diventa una riga da tenere aggiornata.

## Prima di scrivere
- **Prova del lettore:** di' chi leggerà queste righe, per fare cosa, e cosa farà di diverso dopo averle lette. Se non regge la prova, non scriverle; se ti viene chiesto di formalizzarle comunque, segnala l'alternativa più economica e poi rispetta la decisione.
- Scegli il posto più economico che rende vera l'informazione: un test, un valore predefinito nel codice, una riga in un documento esistente. Un documento nuovo è l'ultima opzione e lo approva l'utente.
- Se una regola si può rendere eseguibile (test, schema, configurazione, controllo), rendila eseguibile e lascia nel documento una riga e il link. Ogni fatto ha una sola fonte: altrove metti un link.

## Quando aggiornare
Nello stesso commit della modifica che li rende falsi, sostituendo il testo vecchio e verificando contro il codice nodi, archi e stati di ogni blocco Mermaid nel documento (se una modifica ha reso il flusso lineare o il grafico ridondante, rimuovilo).

| Cosa è cambiato | Cosa aggiorni |
|---|---|
| comportamento visibile a chi usa il progetto | `docs/CHANGELOG.md` se c'è (nuova versione SemVer o `[Non rilasciato]` solo in milestone; regola `changelog.md`), `README.md` |
| comando nuovo o modificato (avvio app, interfaccia web, CLI, script) | "Comandi verificati" in `AGENTS.md` e istruzioni in `README.md` |
| scelta vincolante, o punto aperto da decidere | `docs/DECISIONS.md` |
| responsabilità, confini, stati o flussi tra moduli | `docs/ARCHITECTURE.md` (testo, tabelle e diagrammi Mermaid) |
| attività iniziata, chiusa o ripriorizzata | `docs/ROADMAP.md` (regola `roadmap.md`) |
| idea esplorata, promossa a sviluppo o scartata | `docs/IDEAS.md` (ripulisci l'idea promossa o scartata; il file non si elimina mai) |
| file o moduli aggiunti, spostati o eliminati | `python scripts/structure_sync.py` e tabella "Dove va un file" in `docs/PROJECT_STRUCTURE.md` (se c'è) |
| parametro di configurazione o suo effetto | `docs/CONFIGURATION.md` |
| nient'altro di quanto sopra | niente: il lavoro è già descritto dal commit |

## Cosa scrivere
- Ciò che il codice non dice: scopo, motivazioni delle scelte, invarianti, contratti tra moduli, regole di dominio, insidie note.
- Stile diretto, sobrio e ad alta densità informativa: niente tono entusiasta o fuffa. Prediligi tabelle semplici e chiare al posto della prosa o delle liste annidate.
- Usa esempi tra parentesi (`es. ...`) solo quando sono informativi e necessari per disambiguare un concetto astratto o un formato non ovvio; evitali quando elencano elementi del codice che cambiano durante lo sviluppo (moduli, file, campi) o dentro `docs/ROADMAP.md`.
- **Diagrammi Mermaid** (nei file `.md`, dove aiutano sia chi legge sia l'agente a cogliere la topologia):
  - *Quando usarli:* solo per logiche non lineari o multi-attore — diramazioni, cicli di stati, interazioni/fallback tra componenti, confini tra moduli o relazioni essenziali tra entità. Per una semplice sequenza lineare di passi usa una tabella (`Passo | Modulo | Ingresso | Uscita`).
  - *Formati raccomandati:* `flowchart LR` (pipeline) o `TD` (decisioni e gerarchie), `sequenceDiagram` (chiamate tra attori), `stateDiagram-v2` (cicli di vita), `erDiagram` (solo modello concettuale, senza replicare l'intero schema SQL o le classi del codice).
  - *Come scriverli:* un solo livello di astrazione per grafico (sotto ~15–18 nodi; se cresce, dividilo per compito); ID semantici nei nodi (`auth_svc["Auth Service"]` invece di `A --> B`) per diff Git leggibili; forme coerenti (`[modulo]`, `[(storage)]`, `{decisione}`, `([I/O])`); etichette con parentesi o caratteri speciali tra `"..."`; colori lasciati al tema del renderer (evita `style`/`classDef` con `fill` o `color`, illeggibili in Dark Mode).
  - *Testo adiacente:* evita di parafrasare il grafico a parole; annota sotto solo eventuali vincoli non visibili nello schema (timeout, retry, invarianti).

## Cosa non scrivere
- Alberi delle cartelle scritti a mano, elenchi di file, simboli o dipendenze, conteggi manuali volatili (es. numero di righe, provider o valori di un enum): si ricavano dal repository e invecchiano subito; rimanda alla fonte nel codice. L'albero sta solo tra i marker di `structure_sync.py`.
- Parafrasi del codice: classi incollate, elenchi di funzioni, riferimenti a numeri di riga.
- Esiti di comandi scritti a mano, come il numero di test o la copertura: si ottengono eseguendoli.
- Scelte di design non ancora confermate dall'utente: nei documenti entrano solo le decisioni approvate.
- Cronache di sessione e riepiloghi di cose già scritte altrove.
- Stato e attività fuori da `docs/ROADMAP.md`; idee non ancora decise fuori da `docs/IDEAS.md`.
- Istruzioni rivolte agli agenti: stanno in `AGENTS.md` o in una regola per percorso.
- Numeri e affermazioni senza fonte.

## Struttura di un documento
Per un documento di brainstorming o non standard (senza modello nel kit), proponi prima l'indice delle sezioni e attendi la validazione dell'utente prima di redigerlo.
1. `# Titolo` e una riga che dice a chi serve e quando si legge (la stessa con cui compare in `AGENTS.md`).
2. `Verificato il AAAA-MM-GG`, solo se afferma qualcosa fuori dal repository (limiti di un servizio, formule, soluzioni valutate).
3. Sommario iniziale con ancore (sempre nei documenti di analisi/brainstorming e oltre le 100 righe).
4. Una sezione per ogni domanda a cui il documento risponde (tabelle e schemi leggibili) e sezione `## Punti aperti` nei documenti di brainstorming, analisi o idee.

## Lunghezza
Conta quando un file entra nel contesto di un agente, non le righe in assoluto (`python scripts/context_budget_audit.py --scan-docs`):
- `AGENTS.md` (sempre caricato): sotto le 150 righe; ogni regola aggiunta toglie attenzione alle altre.
- Regole per percorso (`.agents/rules/`, `.claude/rules/`): una regola per argomento, sotto le 80 righe.
- Documenti in `docs/` (letti al bisogno): sommario oltre le 100 righe; dividili per compito, non per lunghezza. Quando un fatto cambia, sostituisci il testo vecchio senza aggiungere "aggiornamento del…" in coda.

## Collocazione e link
- Tutta la documentazione sta in `docs/` (`DECISIONS.md` unico fino a ~200 righe, poi `docs/decisions/<gruppo>.md`; `IDEAS.md` non si elimina mai ma si ripulisce). Nella root restano `README.md`, `AGENTS.md`, `CLAUDE.md` se serve, `LICENSE`. Convenzioni e invarianti stanno in `AGENTS.md` o in una regola per percorso.
- Usa percorsi relativi al file in cui scrivi (da `docs/ARCHITECTURE.md` verso la root: `../README.md`), evitando percorsi assoluti (`C:\...`, `/home/...`, `file:///`). Per rimandare a una sezione usa link `#ancora` verificabili (evitando numeri `§7`, `§13` scritti a mano che si rompono alla prima riorganizzazione).
- Prima di chiudere il lavoro esegui `python scripts/docs_lint.py . --no-mmdc`: controlla link, diagrammi Mermaid, segnaposto e percorsi morti.
