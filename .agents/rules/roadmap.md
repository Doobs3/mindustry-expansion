---
trigger: glob
globs: "docs/ROADMAP.md"
---
<!-- ai-dev-framework v3.5.0: generato dal kit, non modificarlo. Regole del progetto in file separati. -->
# Come scrivere e aggiornare docs/ROADMAP.md

La roadmap coordina il lavoro tra sessioni e agenti: ogni voce deve essere breve, identificabile e verificabile.

## Formato delle voci
- **ID progressivo (`T1`, `T2`, ...):** assegna un ID univoco a ogni voce in `In corso` e `Prossimi passi` (`- [ ] **T12** — <obiettivo breve>.`). Gli ID non si riusano dopo la chiusura e si possono citare nei prompt e nei commit (`feat: ... (T12)`).
- **Voci brevi e scomponibili:** scrivi frasi sintetiche orientate all'obiettivo; se un'attività ha più parti che potrebbero essere svolte separatamente, usa sotto-punti brevi invece di un'unica riga lunga da riscrivere.
- **Stato dalla sezione:** lo stato è indicato dalla sezione (`In corso`, `Prossimi passi`), non da etichette duplicate; aggiungi `Bloccato da: <motivo>` solo quando una voce è ferma.
- **Criterio di uscita (`Fatto quando:`):** obbligatorio per ogni voce in `In corso`, espresso con una verifica osservabile (test, controllo o comportamento atteso).
- **Dipendenze (`Dipende da:`):** cita gli ID da cui dipende la voce (`Dipende da: T4`). Quando chiudi una voce, rimuovi la dipendenza risolta dalle voci rimaste.
- **Senza dettagli volatili:** evita elenchi di file o esempi tra parentesi che cambiano durante lo sviluppo; rimanda ai documenti di specifica esistenti.

## Struttura e limiti
- **Fase attiva:** tieni in testa `Obiettivo` e `Fuori perimetro` per prevenire aggiunte non richieste.
- **Limite `In corso`:** mantieni al massimo 3 voci in `In corso` (limite indicativo) per tenere chiaro il focus operativo.
- **Milestone (facoltative):** consigliate per la pianificazione di alto livello; il dettaglio della milestone attiva resta sopra, per voci con ID progressivo. Alla chiusura di un'eventuale milestone MVP, proponi all'utente il tag `v0.1.0` e l'apertura di `docs/CHANGELOG.md`.
- **Chiusura e `Completato`:** se esiste `docs/CHANGELOG.md`, rimuovi `Completato` (le voci chiuse visibili a chi usa aprono una nuova versione SemVer nel changelog, o confluiscono in `[Non rilasciato]` solo durante una milestone attiva fino alla sua chiusura; gli interventi interni restano nei commit). Senza changelog, tieni al massimo ~10 voci recenti in `Completato`. Alla chiusura di una voce nata da `docs/IDEAS.md` o legata a una decisione `aperta` in `docs/DECISIONS.md`, aggiorna o ripulisci quel riferimento nello stesso commit. Evita file `ROADMAP_ARCHIVE.md`: la storia completa è in git.

## Revisione di una roadmap esistente
Esegui `python scripts/framework_check.py`: blocca con errore su voci senza ID, ID duplicati, `In corso` senza `Fatto quando:`, dipendenze rotte e `Completato` presente insieme al changelog, mentre avvisa sulle soglie indicative di quantità (`In corso` > 3, `Completato` > 10). Chiedi conferma all'utente solo su priorità, criteri di completamento non deducibili e voci da scartare.
