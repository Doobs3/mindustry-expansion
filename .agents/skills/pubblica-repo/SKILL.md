---
name: pubblica-repo
description: Procedura guidata per rendere pubblico un repository GitHub (o crearne uno pubblico) evitando di esporre chiavi API, segreti nella cronologia Git o dipendenze con licenza incompatibile. Usa questa skill quando l'utente chiede di pubblicare un repository o passare da privato a pubblico; non usarla per commit o push ordinari su repository privati.
---
<!-- ai-dev-framework v3.5.0 · Skill gestita dal kit: si aggiorna con install.py. -->
# Pubblicazione sicura di un repository su GitHub

Lo scopo è rendere pubblico un repository verificando prima che non contenga segreti nella cronologia Git, file locali o dipendenze con licenza incompatibile.

## Prima di iniziare
- **Precondizioni:** repository Git inizializzato, working tree pulito (`git status`), nessuna credenziale stampata o copiata in chat.
- **Chiedi all'utente prima di iniziare:**
  1. Si tratta di un nuovo repository pubblico oppure del passaggio da privato a pubblico di un repository esistente?
  2. Quale licenza vuole adottare (`MIT`, `Apache-2.0`, `GPLv3`, `AGPLv3` o nessuna licenza)?
  3. Se emergono segreti nella cronologia passata, preferisce conservare la storia (`git-filter-repo`) oppure ripartire da un unico commit pulito (branch orfano)?

## Passi

1. **Esegui l'audit meccanico completo della cronologia e dei prerequisiti:**
   ```powershell
   python scripts/secret_audit.py --pubblicazione
   ```
   - Se compare l'avviso `GITLEAKS_NON_INSTALLATO`, segnalalo all'utente: proponi di installare `gitleaks` (`winget install Gitleaks.Gitleaks`) per la scansione ad entropia, oppure chiedi conferma esplicita per proseguire con i soli controlli in libreria standard.
   - Se compare `ENV_NON_IGNORATO`, aggiorna `.gitignore` includendo `.env` e `.env.*` (con `!.env.example`) e verifica con `git check-ignore -v .env`.

2. **Fermati subito se ci sono errori di segreti (`FILE_SENSIBILE_*`, `SEGRETO_*`, `GITLEAKS_LEAK`):**
   - Non rendere pubblico il repository finché gli errori non sono zero. Non stampare mai in chat il valore dei segreti rilevati.
   - **Rotazione chiavi:** avvisa l'utente che se il repository è già stato spinto su un remoto condiviso o esposto, rimuovere il segreto da Git non basta — la chiave va revocata e rigenerata presso il provider.
   - **Bonifica cronologia (solo dopo copia di backup della cartella `.git` e conferma esplicita dell'utente):**
     - *Metodo A (conserva la cronologia):* usa `git filter-repo --path <file> --invert-paths` oppure `git filter-repo --replace-text ../segreti.txt` (file fuori dal repository), poi ricollega `origin` e forza il push dopo conferma.
     - *Metodo B (azzera la cronologia):* crea un branch orfano (`git checkout --orphan versione-pubblica`), aggiungi i file puliti, sostituisci `main` e rimuovi eventuali vecchi branch o tag remoti che puntano ai commit precedenti.
   - Ripeti `python scripts/secret_audit.py --pubblicazione` finché gli errori sono `0`.

3. **Verifica licenza e compatibilità delle dipendenze:**
   - Se compare `LICENZA_ASSENTE`, crea il file `LICENSE` scelto con l'utente (oppure conferma esplicitamente la scelta di lasciare il copyright standard senza licenza).
   - Se compare `LICENZA_COPYLEFT_DIPENDENZA` (es. `pymupdf` AGPL-3.0), fermati e concorda con l'utente se sostituire la dipendenza (es. con `pypdf`/`pdfplumber`) o allineare la licenza del progetto.

4. **Rivedi documentazione, controlli e manifesto:**
   - Controlla che `README.md` spieghi scopo e avvio rapido senza percorsi locali privati, nomi di server interni o dati personali.
   - Esegui `python scripts/dev_orchestrator.py --profile verify` e verifica che i controlli siano verdi.
   - Se compare `MANIFESTO_NON_PUBBLICO`, aggiorna `progetto_pubblico: true` in `.ai-dev-framework.json` (o tramite `install.py --pubblico --applica`) e valuta se creare `docs/CHANGELOG.md`.

5. **Protezione su GitHub e cambio visibilità (solo dopo ok esplicito):**
   - Ricorda all'utente di verificare nelle impostazioni del repository su GitHub: **Secret scanning & Push protection** attive e protezione del branch `main`.
   - Proponi il comando esplicito (`gh repo edit --visibility public --accept-visibility-change-consequences` oppure `gh repo create <nome> --public --source . --remote origin --push`) ed eseguilo solo dopo conferma esplicita dell'utente (`git_gate.py` chiederà comunque conferma).
   - Verifica lo stato finale con `gh repo view --json visibility,isPrivate`.

## Errori comuni
- Cancellare `.env` o una chiave in un nuovo commit senza riscrivere la cronologia: il segreto resta leggibile nei commit precedenti.
- Riportare il valore del segreto nell'output o nei messaggi di commit: indica sempre solo file, riga o commit SHA e tipo di regola.
- Dimenticare vecchi branch o tag remoti dopo un reset su branch orfano: i commit vecchi restano raggiungibili finché un branch o tag vi punta.

## Fatto quando
- `python scripts/secret_audit.py --pubblicazione` termina con `0` errori.
- Scelta su `LICENSE` e su eventuali dipendenze copyleft confermata dall'utente.
- `README.md` rivisto, controlli verdi e `progetto_pubblico: true` nel manifesto (se flavor `software`).
- Visibilità pubblica confermata dall'utente e verificata su GitHub, con promemoria su Push Protection e branch protection consegnato.
