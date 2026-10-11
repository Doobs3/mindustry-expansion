---
trigger: glob
globs: "**/*.md"
---
<!-- ai-dev-framework v2.1.0: generato dal kit, non modificarlo. Regole del progetto in file separati. -->
# Come scrivere la documentazione

I documenti esistono per aiutare chi sviluppa, persona o agente, a fare un lavoro preciso. Ogni riga in più costa attenzione e contesto e diventa una riga da tenere aggiornata.

## Prima di scrivere
- **Prova del lettore:** di' chi leggerà queste righe, per fare cosa, e cosa farà di diverso dopo averle lette. Se non regge la prova, non scriverle.
  Perché: è il filtro che distingue un documento utile da un riassunto che nessuno apre.
- Scegli il posto più economico che rende vera l'informazione: un test, un valore predefinito nel codice, una riga in un documento che esiste già. Un documento nuovo è l'ultima opzione e lo approva l'utente.
- Se ti viene chiesto di formalizzare qualcosa che non regge la prova del lettore, dillo e proponi l'alternativa più economica; poi rispetta la decisione.
- Se una regola si può rendere eseguibile, rendila eseguibile: un test, uno schema, una configurazione, un controllo. Nel documento lascia una riga e il link.
  Perché: una regola eseguibile non diventa vecchia senza che qualcuno se ne accorga.
- Ogni fatto ha una sola fonte: altrove metti un link.

## Quando aggiornare
Nello stesso commit della modifica che li rende falsi, sostituendo il testo vecchio.

| Cosa è cambiato | Cosa aggiorni |
|---|---|
| comportamento visibile a chi usa il progetto | `docs/CHANGELOG.md` se c'è, `README.md` |
| scelta vincolante, o punto aperto da decidere | `docs/DECISIONS.md` |
| responsabilità, confini o flussi tra moduli | `docs/ARCHITECTURE.md` |
| attività iniziata, chiusa o ripriorizzata | `docs/ROADMAP.md` |
| file aggiunti, spostati o eliminati | `python scripts/structure_sync.py`, se il progetto ha `docs/PROJECT_STRUCTURE.md` |
| parametro di configurazione o suo effetto | `docs/CONFIGURATION.md` |
| nient'altro di quanto sopra | niente: il lavoro è già descritto dal commit |

## Cosa scrivere
- Ciò che il codice non dice: scopo, motivazioni delle scelte, invarianti, contratti tra moduli, regole di dominio, insidie note.
- Esempi concreti al posto delle descrizioni astratte, tabelle al posto degli elenchi lunghi.
- Per flussi, architetture e sequenze usa un diagramma Mermaid (` ```mermaid `): si legge prima e si aggiorna come testo. Tienilo piccolo; se cresce, dividilo.

## Cosa non scrivere
- Alberi delle cartelle scritti a mano, elenchi di file o di dipendenze, conteggi di righe: si ricavano dal repository e invecchiano subito. L'albero sta solo tra i marker di `structure_sync.py`.
- Parafrasi del codice: classi incollate, elenchi di funzioni, riferimenti a numeri di riga.
- Esiti di comandi scritti a mano, come il numero di test o la copertura: si ottengono eseguendoli.
- Cronache di sessione e riepiloghi di cose già scritte altrove.
- Stato e attività fuori da `docs/ROADMAP.md`.
- Istruzioni rivolte agli agenti: stanno in `AGENTS.md` o in una regola per percorso.
- Numeri e affermazioni senza fonte.

## Struttura di un documento
1. `# Titolo`.
2. Una riga che dice a chi serve e quando si legge: la stessa con cui compare in `AGENTS.md`.
3. `Verificato il AAAA-MM-GG`, solo se afferma qualcosa che sta fuori dal repository: limiti di un servizio, formule, soluzioni valutate.
4. Sommario con ancore oltre le 100 righe.
5. Una sezione per ogni domanda a cui il documento risponde.

## Lunghezza
Conta quando un file entra nel contesto di un agente, non le righe in assoluto.
- `AGENTS.md`: sempre caricato. Resta sotto le 150 righe; ogni regola aggiunta toglie attenzione alle altre.
- Regole per percorso (`.agents/rules/`, `.claude/rules/`): caricate sui file corrispondenti. Una regola per argomento, sotto le 80 righe.
- Documenti in `docs/`: letti quando servono. Oltre le 100 righe metti un sommario in testa. Se servono a compiti diversi, dividili per compito, non per lunghezza.
- Quando un fatto cambia, sostituisci il testo vecchio. Non aggiungere "aggiornamento del…" in coda.

`python scripts/context_budget_audit.py --scan-docs` misura questi limiti.

## Collocazione
- Tutta la documentazione sta in `docs/`. Nella root restano `README.md`, `AGENTS.md`, `CLAUDE.md` se serve, `LICENSE`.
- Convenzioni e invarianti del progetto non sono un documento: stanno in `AGENTS.md`, o in una regola per percorso se valgono solo per certi file e superano una decina di righe.
- Decisioni: `docs/DECISIONS.md`, un file solo. Oltre le ~200 righe si divide per gruppo in `docs/decisions/<gruppo>.md`, lasciando l'indice nel file principale.

## Link
- Usa percorsi relativi al file in cui scrivi: da `docs/ARCHITECTURE.md` verso la root, `../README.md`.
  Perché: i percorsi assoluti (`C:\...`, `/home/...`, `file:///`) funzionano solo sul computer di chi li ha scritti.
- Prima di chiudere il lavoro esegui `python scripts/docs_lint.py .`: controlla che i link puntino a file esistenti e che i diagrammi Mermaid siano validi.
