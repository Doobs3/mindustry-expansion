---
trigger: glob
globs: "tests/**, **/test_*.py, **/*_test.py, **/conftest.py"
---
<!-- ai-dev-framework v3.5.0: generato dal kit, non modificarlo. Regole del progetto in file separati. -->
# Come scrivere i test

Il cosa e il perché sono nella sezione Test di `AGENTS.md`. Qui c'è il come, per pytest.

## Struttura
- Un test verifica un comportamento. Nome: `test_<cosa>_<condizione>_<risultato>`, per esempio `test_sconto_oltre_100_solleva_valueerror`.
- Corpo in tre parti: prepara, esegui, verifica.
- Casi simili in un solo test con `@pytest.mark.parametrize`. Dai un `id` leggibile a ogni caso: la tabella dei casi diventa la lista dei parametri.

```python
@pytest.mark.parametrize(
    ("prezzo", "sconto", "atteso"),
    [
        pytest.param(Decimal("10.00"), Decimal("0"), Decimal("10.00"), id="senza-sconto"),
        pytest.param(Decimal("10.00"), Decimal("100"), Decimal("0.00"), id="sconto-totale"),
        pytest.param(Decimal("5.33"), Decimal("50"), Decimal("2.67"), id="arrotondamento-per-eccesso"),  # calcolo a mano: 2.665 -> 2.67
    ],
)
def test_applica_sconto(prezzo, sconto, atteso):
    assert applica_sconto(prezzo, sconto) == atteso
```

## Asserzioni
- Verifica il valore esatto. Non bastano da sole `is not None`, `isinstance(...)`, `len(x) > 0`.
- Eccezioni: tipo preciso e messaggio, `pytest.raises(ValueError, match="sconto")`. Evita `pytest.raises(Exception)` generico.
- Numeri decimali: `pytest.approx` con la tolleranza dichiarata. Importi: `Decimal`, confronto esatto.
- Strutture (dict, liste, dataframe): confronta con l'intero oggetto atteso, non un campo alla volta.

## Mock e dipendenze
- Sostituisci solo ciò che sta ai confini: rete, orologio, casualità, servizi esterni, filesystem fuori da `tmp_path`.
- Non sostituire la funzione che stai testando, né le sue collaboratrici interne: il test verificherebbe il mock.
- Orologio: passa la data come parametro o usa una fixture. Casualità: seed fisso o generatore iniettato.

## Dati e isolamento
- File: solo dentro `tmp_path`. Database: `sqlite3.connect(":memory:")` o un file in `tmp_path`.
- Dati di esempio in `tests/fixtures/`, in sola lettura. Per modificarli, prima copiali in `tmp_path`.
- Il codice da testare deve accettare il percorso dei dati come parametro. Se ha un percorso fisso, proponi di renderlo un parametro invece di aggirarlo nel test.
- `tests/conftest.py` contiene una guardia che fa fallire la suite se un test scrive nei percorsi protetti: non toglierla.

## Test che non devono passare in silenzio
- `xfail` solo per comportamenti in backlog, sempre con motivo: `@pytest.mark.xfail(reason="ROADMAP: export CSV", strict=True)`. Con `xfail_strict = true` nella configurazione, un `xfail` che inizia a passare fa fallire la suite e ti obbliga a togliere il marcatore.
- Il lavoro in corso resta rosso, senza marcatori.
- `skip` solo per motivi di ambiente (sistema operativo, dipendenza opzionale assente), sempre con motivo.

## Per la logica più delicata
Calcoli, parsing, regole di business: valuta con l'utente
- test basati su proprietà con `hypothesis`, per trovare casi che nessuno ha elencato;
- mutation testing con `mutmut` (su Windows richiede WSL), per misurare quanti errori introdotti i test non notano.

## Cosa evitare
- Non copiare la logica del codice nel test per calcolare il risultato atteso.
- Non scrivere test che passano qualunque cosa faccia il codice: senza `assert`, o con un `assert` sempre vero.
- Non modificare un test esistente perché il codice nuovo lo fa fallire, senza spiegarlo e chiedere.
- Non usare `time.sleep` per aspettare: rendi controllabile il tempo.
