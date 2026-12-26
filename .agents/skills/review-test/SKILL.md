---
name: review-test
description: Audit in sola lettura della qualità reale della suite di test per individuare asserzioni deboli, test tautologici, mock eccessivi, test orfani o flaky e buchi sui flussi reali e casi limite, seguito da rafforzamento mirato sulle voci approvate. Usa questa skill quando l'utente chiede di rivedere i test o valutare la solidità della suite; non usarla per la scrittura ordinaria dei test di una singola modifica.
---
<!-- ai-dev-framework v3.5.0 · Skill gestita dal kit: si aggiorna con install.py. -->
# Audit qualità della suite di test

Lo scopo è verificare che la suite dimostri davvero che il programma fa ciò che serve all'utente, eliminando falsi positivi e colmando i buchi reali senza gonfiare artificialmente i test.

## Prima di iniziare
- **Precondizioni:** leggi la regola `testing.md` in `.agents/rules/` o `.claude/rules/` e controlla `git status`. Verifica il comando della suite nei `Comandi verificati` di `AGENTS.md`.
- **Fase 1 strettamente in sola lettura:** non modificare né cancellare test prima dell'approvazione esplicita dell'utente.
- **Nessun file temporaneo di report:** presenta la diagnosi in chat; gli interventi approvati ma rinviati vanno in `docs/ROADMAP.md`.

## Passi

1. **Esegui la suite e misura il perimetro (sola lettura):**
   - Esegui il comando della suite completa da `AGENTS.md` e annota esito, durata, test saltati (`skip`/`xfail`) e warning.
   - Esegui `python scripts/codebase_size.py --check` per individuare sia i moduli applicativi più estesi sia eventuali file/funzioni di test monolitici.

2. **Applica la soglia di perimetro prima di leggere l'intera suite:**
   - Se la base di codice o la suite di test supera **~5 moduli applicativi o ~1500 SLOC**, fermati prima di esaminare ogni singolo file e concorda con l'utente come procedere:
     - focalizzare l'audit sui soli test dei flussi critici o di un modulo prioritario;
     - dividere l'ispezione della suite per aree affidando la lettura a **subagent** isolati (dove il tool lo consente) e raccogliendo i difetti in un unico riepilogo.

3. **Ispeziona i test in sola lettura su 6 difetti concreti:**
   Ogni segnalazione deve citare file di test (o modulo scoperto), funzione ed evidenza verificata:
   - **Asserzioni mancanti o deboli:** test senza `assert`, `pytest.raises(Exception)` generico, controlli che verificano solo `is not None`, il tipo o la lunghezza anziché il risultato reale.
   - **Test tautologici:** risultato atteso ricalcolato usando la stessa formula o funzione del codice testato invece di una specifica o di un calcolo indipendente.
   - **Mock eccessivi o interni:** mock di funzioni/classi interne del progetto invece dei soli confini esterni, o test che verificano solo le chiamate ai mock senza controllare l'effetto reale.
   - **Skip, xfail, test lenti/flaky o orfani:** `skip`/`xfail` privi di motivo valido, dipendenze da ordine/clock/rete non controllati, o test rimasti su codice rimosso.
   - **Assenza di flussi reali:** funzionalità principali coperte solo da micro-test isolati senza almeno un test end-to-end dal punto d'ingresso pubblico al risultato finale.
   - **Buchi su limiti ed errori:** percorsi critici scoperti su input vuoti, confini di dominio, input malformati, file mancanti o errori delle dipendenze.

4. **Presenta la diagnosi e FERMATI:**
   Compila in chat la tabella ordinata per rischio:

   | ID | Test o modulo scoperto | Difetto dimostrato | Rischio | Azione proposta |
   |---|---|---|---|---|

   Azioni ammesse: `rafforza`, `riscrivi`, `aggiungi`, `elimina` (motivando sempre l'eventuale eliminazione di un test obsoleto o duplicato, poiché i gate del framework proteggono dalle rimozioni non giustificate). Chiedi all'utente quali ID eseguire subito, quali registrare come `T<n>` in `docs/ROADMAP.md` e quali scartare.

5. **Applica le sole voci approvate con verifica di rottura:**
   - Per ogni gruppo coerente approvato: elenca i casi nuovi o rafforzati (input, risultato atteso, fonte esterna al codice), scrivi/rafforza i test senza indebolire asserzioni esistenti e verifica con la **prova di rottura** (rompi di proposito il codice coperto, verifica il rosso, ripristina).
   - Esegui la verifica completa:
     ```powershell
     python scripts/dev_orchestrator.py --profile verify
     ```
   - Proponi un commit `test: ...` (solo su ok esplicito) e registra in `docs/ROADMAP.md` le eventuali voci approvate ma rinviate.

## Errori comuni
- Indebolire o cancellare test esistenti senza approvazione dell'utente.
- Aggiungere test meccanici su getter o dettagli interni solo per aumentare il conteggio dei test.
- Saltare la prova di rottura dopo aver rafforzato un test debole.

## Fatto quando
- La suite è stata analizzata in sola lettura sui 6 difetti concreti con evidenze puntuali e approvazione dell'utente prima delle modifiche.
- I test aggiunti o rafforzati hanno superato la prova di rottura e `dev_orchestrator.py --profile verify` è verde.
- Il commit `test: ...` è stato proposto e le eventuali voci rinviate sono state tracciate in `docs/ROADMAP.md` senza file di report residui.
