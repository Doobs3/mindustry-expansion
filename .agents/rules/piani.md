---
trigger: glob
globs: "docs/plans/**"
---
# Come scrivere ed eseguire un piano

Vale per chi scrive un piano in `docs/plans/` e per chi lo esegue, spesso un modello leggero. Il ciclo di lavoro e le regole sui test restano quelli di `AGENTS.md`: questo file aggiunge solo il come.

## Formato di un piano
Ogni piano ha queste sezioni, in quest'ordine:
1. **Obiettivo**: una o due frasi, con il link alla sezione della specifica che implementa.
2. **Prerequisiti**: piani già chiusi e controlli da rieseguire prima di iniziare (con comando).
3. **Fuori perimetro**: cosa non fare, anche se sembra utile.
4. **Valori provvisori**: tabella `costante | valore | fonte`. Ogni numero di gioco sta qui e finisce in `Balance.java`. I valori si fanno approvare all'utente prima del primo passo.
5. **Passi**: numerati e atomici. Ciascuno indica i file, l'azione e la verifica (comando ed esito atteso).
6. **Casi di test**: tabella `caso | input | atteso | fonte`, con fonte esterna al codice.
7. **Verifica finale**: comandi completi in ordine.
8. **Fatto quando**: criteri controllabili.
9. **Commit proposto**: file e messaggio.

Perché: chi esegue non deve decidere nulla che il piano non dica, perché è lì che un modello leggero sbaglia.

## Come si esegue
- Leggi il piano per intero prima di iniziare e controlla i prerequisiti.
- Esegui un passo alla volta, nell'ordine dato. Esegui la sua verifica prima di passare al successivo.
- Non inventare numeri, nomi interni, ricette o meccaniche. Se manca un valore, fermati e chiedi.
- Se una verifica fallisce, fai al massimo due tentativi di correzione nel perimetro del passo. Poi fermati e riporta: passo, comando, output, ipotesi.
- Non modificare test o valori approvati per far passare una verifica.
- Per un'API di Mindustry non citata nel piano, cercala prima nel sorgente in `exports/reference_repos/Mindustry` con `Select-String`: ripgrep ignora `exports/` perché è in `.gitignore`.
- A fine piano aggiorna la casella in `docs/ROADMAP.md` e proponi il commit indicato.

## Come si scrive un piano nuovo
- Prima di scriverlo, verifica le API e i comandi che citi sul sorgente o eseguendoli. Scrivi solo comandi già eseguiti.
- Un piano deve stare in un commit: se richiede più di circa dieci passi o tocca più sistemi, dividilo.
- Non ripetere la specifica: linka la sezione.
