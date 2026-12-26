---
trigger: glob
globs: "src/**/*.py, app/**/*.py, backend/**/*.py, tools/**/*.py"
---
<!-- ai-dev-framework v3.5.0: generato dal kit, non modificarlo. Regole del progetto in file separati. -->
# Logging strutturato e triage dei log

I log strutturati sono fonte primaria di verità al pari del codice quando diagnostichi un bug, un test fallito o un comportamento anomalo in UI.

## Emissione dei log nel codice
- Usa il logger del progetto (`logging.getLogger(__name__)` o l'helper centrale configurato nell'entrypoint). Non chiamare `basicConfig()` né aggiungere handler nei moduli interni.
- Registra operazioni chiave (con parametri essenziali e `duration_ms` quando utile), degradazioni controllate e fallimenti con contesto sufficiente a ricostruire l'evento.
- Includi il traceback sui guasti inattesi (`logger.exception(...)` o `exc_info=True`). Evita blocchi `except` che silenziano errori senza scrivere nel log (e, in UI, senza feedback visivo per l'utente).
- Riserva `print()` al solo contratto esplicito della CLI; per diagnostica, stato operativo e warning usa il logger.
- Redigi segreti, token, password, cookie e dati personali non necessari prima di scrivere un record.

## Triage obbligatorio
1. **Prima e dopo debug, test falliti o verifiche UI:** leggi i log tramite il comando registrato in `Comandi verificati` di `AGENTS.md` (es. `tail --errors`) o ispezionando il file JSONL del progetto.
2. **Correla UI e core:** collega errori o rallentamenti visibili in interfaccia agli eventi del backend/core sullo stesso timestamp o identificativo di richiesta.
3. **Traccia i warning ripetuti fino alla sorgente:** `FutureWarning`, `DeprecationWarning`, retry HTTP ripetuti o fallback silenziosi segnalano regressioni o serie rotte da correggere, non rumore da ignorare.
