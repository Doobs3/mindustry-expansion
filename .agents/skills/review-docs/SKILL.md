---
name: review-docs
description: Confronto approfondito tra documentazione del progetto e codice reale, inclusi review e arricchimento selettivo dei diagrammi Mermaid, con riallineamento guidato da verdetti approvati. Usa questa skill quando l'utente chiede di rivedere, controllare o riallineare la documentazione al progetto; non usarla per il normale aggiornamento puntuale di un documento dentro un commit di codice.
---
<!-- ai-dev-framework v3.5.0 · Skill gestita dal kit: si aggiorna con install.py. -->
# Revisione e riallineamento della documentazione al codice

Lo scopo è mantenere nel repository solo documenti veri rispetto al codice, privi di duplicazioni e arricchiti con diagrammi Mermaid solo dove aggiungono chiarezza reale.

## Prima di iniziare
- **Precondizioni:** leggi la regola `docs.md` (e `roadmap.md` se `docs/ROADMAP.md` è presente) in `.agents/rules/` o `.claude/rules/`. Controlla `git status` per segnalare eventuali modifiche locali non committate.
- **Perimetro:** di default copre ogni file Markdown del repository (`README.md`, sezioni progetto di `AGENTS.md` e tutti i file in `docs/`). Se l'utente indica solo alcuni documenti, resta su quel sottoinsieme.
- **Nessun file temporaneo di report:** presenta inventario e verdetti direttamente in chat; non creare file `REVIEW.md` o equivalenti nel repository.

## Passi

1. **Esegui i collettori meccanici in sola lettura:**
   ```powershell
   python scripts/context_budget_audit.py --scan-docs
   python scripts/docs_lint.py . --no-mmdc
   python scripts/framework_check.py
   ```
   Annota errori e avvisi (link rotti, percorsi morti, segnaposto, problemi di budget, errori/avvisi `ROADMAP_*`, `CHANGELOG_SUGGERITO`).

2. **Applica la soglia di perimetro prima di leggere tutti i documenti:**
   - Se il perimetro supera **~15 file `.md`** oppure include cartelle seriali di schede, specifiche o decisioni (es. `docs/decisions/`, `docs/specs/`), fermati prima di saturare il contesto e proponi all'utente come procedere:
     - restringere la passata ai soli documenti core (`README.md`, `AGENTS.md`, `docs/*.md` di primo livello);
     - dividere la lettura in sola lettura per aree tramite **subagent** isolati (se il tool li supporta) e unificare i verdetti in un'unica tabella;
     - fare una scansione programmatica mirata sui file seriali e leggere per intero solo i documenti core e i file con anomalie (dichiarando in modo esplicito cosa non è stato letto parola per parola).

3. **Leggi i documenti e verificali contro il codice (sola lettura):**
   - Leggi per intero ogni documento nel perimetro concordato (escludendo `docs/LIBRERIE.md`, generato dal kit, e i file in `docs/_bundle/`).
   - Verifica nel codice reale ogni elemento citato: moduli, percorsi, parametri di configurazione, comandi verificati in `AGENTS.md` e `README.md`, completezza di `docs/INDEX.md` (se presente), flussi in `docs/ARCHITECTURE.md`, scelte in `docs/DECISIONS.md`, attività in `docs/ROADMAP.md` (eventuali voci già concluse nel codice) e spunti già implementati o superati in `docs/IDEAS.md`.
   - Applica la prova del lettore di `docs.md`: individua contenuti duplicati, cronache superate, parafrasi del codice, **conteggi manuali ed elenchi volatili** (es. numero di provider/valori di un enum, liste complete di export o moduli) — su questi preferisci il verdetto `riduci` rimandando alla fonte nel codice invece di aggiornare numeri o liste che torneranno falsi al commit successivo.

4. **Rivedi i diagrammi Mermaid esistenti e valuta arricchimenti mirati (sola lettura):**
   - **Diagrammi esistenti:** verifica nel codice nodi, archi, stati e attori di ogni blocco Mermaid. Controlla la conformità a `docs.md` (un solo livello di astrazione, sotto ~15–18 nodi, ID semantici leggibili, etichette con caratteri speciali tra virgolette, niente `style`/`classDef` con colori hardcoded, niente parafrasi ridondante nel testo adiacente). Proponi di sostituire con una tabella o rimuovere i diagrammi divenuti lineari o ridondanti.
   - **Nuovi diagrammi (solo ad alto valore aggiunto):** segnala solo i punti in cui la documentazione descrive topologie non lineari o multi-attore (diramazioni decisionali, cicli di stati, interazioni/fallback tra componenti, confini tra moduli o modello concettuale di entità) in cui uno dei 4 formati core del kit (`flowchart`, `sequenceDiagram`, `stateDiagram-v2`, `erDiagram`) rende la struttura molto più chiara di prosa o liste. Non proporre diagrammi per sequenze lineari né per completezza.

5. **Presenta inventario e verdetti e FERMATI:**
   Compila in chat la tabella completa:

   | Documento | Righe / Esito | Discrepanze provate nel codice e sui Mermaid | Verdetto |
   |---|---|---|---|

   Verdetti ammessi:
   - `tieni`: regge la prova del lettore ed è allineato al codice;
   - `correggi`: serve, ma contiene parti false, diagrammi disallineati o sezioni da riscrivere;
   - `unisci in <documento>`: duplica fatti che hanno già una fonte canonica altrove;
   - `riduci`: la parte utile è una frazione del testo (o contiene elenchi/conteggi volatili da sostituire con rimandi al codice);
   - `togli`: nessuno lo apre per fare qualcosa, oppure descrive ciò che il codice mostra già.

   Aggiungi sotto la tabella l'elenco separato delle eventuali proposte di nuovi diagrammi Mermaid (documento, formato core scelto, perché aggiunge valore rispetto a una tabella). Se i file da modificare superano **~10** o la sessione è già estesa dopo la ricognizione, proponi di applicare i verdetti in blocchi oppure in una nuova sessione pulita portando solo la tabella approvata. Attendi l'approvazione esplicita dell'utente prima di modificare qualsiasi file.

6. **Applica solo i verdetti approvati:**
   - Prima di eliminare un documento, sposta eventuali fatti utili nella loro sede canonica (`AGENTS.md`, `docs/DECISIONS.md`, `docs/ARCHITECTURE.md`, `docs/IDEAS.md`). Non eliminare `docs/IDEAS.md` e non modificare a mano `docs/LIBRERIE.md` né il blocco `framework` di `AGENTS.md`.
   - Aggiorna i testi sostituendo il vecchio senza aggiungere note di diario in coda; inserisci o aggiorna i diagrammi Mermaid approvati rispettando `docs.md`.
   - Se `docs/PROJECT_STRUCTURE.md` è presente e `scripts/structure_sync.py` è installato, eseguilo e compila eventuali nuovi sottomoduli nella tabella `Dove va un file`.
   - Allinea le sezioni `Leggi quando serve` e `Comandi verificati` di `AGENTS.md` ai soli documenti e comandi realmente esistenti.

7. **Verifica finale e proposta di commit:**
   ```powershell
   python scripts/framework_check.py
   python scripts/docs_lint.py . --no-mmdc
   python scripts/context_budget_audit.py --scan-docs
   python scripts/dev_orchestrator.py --profile snapshot
   ```
   Risolvi eventuali errori o avvisi introdotti, poi proponi un commit `docs: ...` solo dopo conferma esplicita dell'utente.

## Errori comuni
- Limitarsi ad aggiungere un sommario per far passare `context_budget_audit.py` senza verificare il contenuto nel codice.
- Leggere decine di file `.md` in un unico turno saturando il contesto prima della fase di modifica, oppure aggiornare a mano conteggi ed elenchi volatili invece di sostituirli con rimandi al codice.
- Inserire diagrammi Mermaid decorativi per sequenze lineari che una tabella di 4 righe descrive meglio.
- Modificare file senza attendere l'approvazione sui verdetti, oppure riscrivere documenti che funzionano bene solo per cambiare stile.

## Fatto quando
- Ogni documento nel perimetro è stato verificato nel codice (testo e blocchi Mermaid) e ha un verdetto approvato dall'utente.
- I soli verdetti e i soli nuovi diagrammi Mermaid approvati sono stati applicati, senza lasciare file temporanei di report.
- `framework_check.py`, `docs_lint.py . --no-mmdc`, `context_budget_audit.py --scan-docs` e `dev_orchestrator.py --profile snapshot` sono verdi e il commit è stato proposto.
