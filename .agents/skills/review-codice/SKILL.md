---
name: review-codice
description: Revisione critica in sola lettura del codice del progetto o di una sua area per individuare semplificazioni, razionalizzazioni, duplicazioni, codice morto e debito strutturale, seguita da interventi atomici solo sulle voci approvate. Usa questa skill quando l'utente chiede una review complessiva o per modulo del codice; non usarla per bugfix puntuali o nuove funzionalità ordinarie.
---
<!-- ai-dev-framework v3.5.0 · Skill gestita dal kit: si aggiorna con install.py. -->
# Review e razionalizzazione del codice

Lo scopo è individuare semplificazioni concrete e ad alto valore reale basate su evidenze del repository, evitando refactoring estetici, astrazioni premature e modifiche trasversali non richieste.

## Prima di iniziare
- **Precondizioni:** controlla `git status` e segnala eventuali modifiche già presenti. Identifica il perimetro richiesto dall'utente (intero progetto oppure una cartella/modulo specifico).
- **Fase 1 strettamente in sola lettura:** non modificare alcun file prima che l'utente abbia scelto quali proposte eseguire.
- **Nessun file temporaneo di report:** presenta la diagnosi in chat; le voci approvate ma rinviate vanno in `docs/ROADMAP.md` (o in `docs/IDEAS.md` se ancora esplorative).

## Passi

1. **Raccogli i segnali meccanici del repository (sola lettura):**
   ```powershell
   python scripts/codebase_size.py --check
   python scripts/framework_check.py
   ```
   Se configurati nei `Comandi verificati` di `AGENTS.md`, esegui anche `ruff check .` e `mypy`. Leggi le eventuali deroghe SLOC nel cricchetto di `.ai-dev-framework.json` per individuare file o funzioni grandi già noti.

2. **Applica la soglia di perimetro prima di leggere tutto il codice:**
   - Se il perimetro richiesto supera **~5 moduli applicativi o ~1500 SLOC** (misurati da `codebase_size.py`), fermati prima di saturare il contesto e proponi all'utente due opzioni:
     - restringere la review a un'area o sottosistema prioritario (partendo dai moduli con più SLOC, deroghe o accoppiamento);
     - eseguire una ricognizione per aree tramite **subagent in sola lettura** (se il tool li supporta), sintetizzando poi un'unica diagnosi ordinata.

3. **Esegui l'analisi critica in sola lettura su 5 assi concreti:**
   Ogni segnalazione deve citare file, simbolo ed evidenza verificata nel codice:
   - **Dimensioni e complessità:** file/funzioni monolitici o deroghe del cricchetto ormai scomponibili in responsabilità chiare.
   - **Duplicazioni e astrazioni sbagliate:** logica duplicata in più punti **oppure** wrapper, gerarchie e astrazioni premature da appiattire.
   - **Codice morto e scorie:** funzioni, branch irraggiungibili, flag di configurazione o dipendenze non più utilizzati.
   - **Confini, accoppiamento ed errori:** responsabilità mescolate tra moduli, dipendenze circolari, side-effect nascosti, eccezioni silenziate o gestione errori fuori dal logging strutturato.
   - **Robustezza ai confini:** validazioni mancanti su input/I/O, percorsi locali o parametri operativi cablati nel codice.

   Escludi proposte puramente estetiche, rinomine di gusto o riscritture speculative senza beneficio misurabile.

4. **Presenta la diagnosi prioritizzata e FERMATI:**
   Compila in chat la tabella ordinata per priorità:

   | ID | File / Simbolo | Problema dimostrato | Proposta | Impatto | Rischio | Livello |
   |---|---|---|---|---|---|---|

   Indica per ogni voce il livello (`Normale` o `Strutturale`). Chiedi all'utente per ciascun ID se vuole:
   - eseguirlo subito in questa sessione;
   - promuoverlo a voce `T<n>` in `docs/ROADMAP.md` (o spunto in `docs/IDEAS.md`);
   - scartarlo.

5. **Applica le sole voci approvate, un intervento atomico per volta:**
   - Per le voci `Strutturale`, apri prima il brainstorming a piccoli passi previsto da `AGENTS.md` prima di scrivere codice.
   - Per ogni intervento approvato: verifica che esistano test sul comportamento attuale prima del refactor (aggiungili se mancano), applica la semplificazione, aggiorna eventuali documenti impattati e, se hai ridotto un file/funzione nel cricchetto, proponi `python scripts/codebase_size.py --aggiorna-cricchetto --applica`.
   - Esegui la verifica completa:
     ```powershell
     python scripts/dev_orchestrator.py --profile verify
     ```
   - Proponi un commit `refactor: ...` separato per ogni intervento logico completo (solo su ok esplicito). Aggiorna `docs/ROADMAP.md` o `docs/IDEAS.md` per le voci approvate ma rinviate.

## Errori comuni
- Modificare file durante la diagnosi o mescolare più refactoring indipendenti nello stesso diff/commit.
- Proporre astrazioni generiche per due soli usi o riscrivere codice leggibile e testato solo per preferenza stilistica.
- Leggere un intero repository grande in un unico turno saturando il contesto invece di applicare la soglia di perimetro.

## Fatto quando
- La diagnosi read-only è basata su evidenze verificate e presentata con Impatto, Rischio e Livello prima di toccare codice.
- Le sole voci scelte per l'esecuzione immediata sono state applicate in modo atomico con `dev_orchestrator.py --profile verify` verde e commit proposto.
- Le voci rinviate sono state registrate in `docs/ROADMAP.md` (o `docs/IDEAS.md`) se approvato dall'utente, senza file di report residui.
