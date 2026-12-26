---
trigger: glob
globs: "docs/CHANGELOG.md"
---
<!-- ai-dev-framework v3.5.0: generato dal kit, non modificarlo. Regole del progetto in file separati. -->
# Come aggiornare docs/CHANGELOG.md

Il changelog dice cosa cambia per chi usa il progetto, versione per versione (formato Keep a Changelog, numerazione SemVer). Le modifiche solo interne (refactoring senza effetti esterni, test, commenti) restano nei commit e non entrano qui.

## Quando rilasciare una versione (regola ibrida)
- **Default — versione diretta (`## [X.Y.Z] - AAAA-MM-GG`):** ogni modifica visibile che chiude un lavoro apre subito una nuova sezione di versione con la data del giorno.
- **Eccezione — `[Non rilasciato]`:** usalo solo per tappe intermedie di una milestone multi-voce attiva in `docs/ROADMAP.md` (sezione `## Milestone` con voci in `In corso`) oppure su richiesta esplicita dell'utente. Alla chiusura dell'ultima voce della milestone, promuovi `[Non rilasciato]` a `## [X.Y.Z] - AAAA-MM-GG`.

## Criteri SemVer (`MAJOR.MINOR.PATCH`)
Scegli il livello in base all'impatto per chi usa il progetto, non alla quantità di codice cambiato:
- **MAJOR (`X.0.0`):** rottura di compatibilità visibile a chi usa (cambio di CLI, API, formato file/dati, configurazione incompatibile); indica sempre cosa cambia e come adeguarsi.
- **MINOR (`0.Y.0`):** nuova funzionalità, opzione o comportamento visibile retrocompatibile.
- **PATCH (`0.0.Z`):** correzione di bug, fissaggio di falsi positivi o rifinitura minore retrocompatibile.
- **Fase pre-1.0 (`0.y.z`):** finché il progetto non fissa la `1.0.0`, le rotture di compatibilità incrementano `MINOR` (`0.Y.0`) e fix o piccole aggiunte incrementano `PATCH` (`0.0.Z`).

## Allineamento con il progetto
- Quando apri una versione `[X.Y.Z]` in `docs/CHANGELOG.md`, aggiorna nello stesso commit anche `version` in `pyproject.toml` se presente in forma statica, così codice e changelog restano allineati.
- I tag Git (`git tag vX.Y.Z`) si creano solo su richiesta esplicita dell'utente.

## Sezioni ammesse
Usa solo le sezioni che contengono voci: `Aggiunto`, `Modificato`, `Corretto`, `Rimosso` (e `Deprecato` / `Sicurezza` quando servono). Descrivi il comportamento osservabile, non l'elenco dei file modificati.
