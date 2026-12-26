<!-- ai-dev-framework: vista generata da kit/templates/librerie.json, non modificare a mano. -->
# Registro delle librerie approvate

Catalogo condiviso per i progetti Python (aggiornato il 2026-12-10). Prima di proporre una dipendenza segui l'ordine in `AGENTS.md`: libreria standard, libreria già presente nel progetto, prima scelta qui sotto, alternativa approvata.
Se il `pyproject.toml` del progetto fissa una major diversa da quella indicata, segui il progetto.

## Sommario
- [Catalogo per compito](#catalogo-per-compito)
- [Sostituite](#sostituite)
- [Servizi esterni e identificatori volatili](#servizi-esterni-e-identificatori-volatili)
- [Eccezioni del progetto](#eccezioni-del-progetto)

## Catalogo per compito
**P** = prima scelta, **A** = alternativa approvata.

| Compito | Libreria | Stato | Ambito | Major e idioma | Licenza | Quando preferirla |
|---|---|---|---|---|---|---|
| Test | `pytest` | P | sviluppo | 9.x — fixture funzionali, parametrize, tmp_path e assert nativi | MIT | Sempre per la suite di test; usa la stdlib unittest solo per test degli script del kit |
| Test | `pytest-cov` | A | sviluppo | 7.x — esegui via --cov=src senza soglie arbitrarie al posto delle asserzioni | MIT | Quando serve verificare aree scoperte nei moduli critici |
| Test | `pytest-asyncio` | A | sviluppo | 1.x — imposta asyncio_mode = auto in pyproject.toml o usa @pytest.mark.asyncio | Apache-2.0 | Quando il progetto espone o testa codice asincrono |
| Test | `pytest-xdist` | A | sviluppo | 3.x — esegui con -n auto assicurando test isolati su tmp_path | MIT | Quando la suite completa supera qualche decina di secondi |
| Test | `pytest-timeout` | A | sviluppo | 2.x — configura timeout globale in pyproject.toml o @pytest.mark.timeout(N) | MIT | Su suite con socket, sottoprocessi o server locali |
| Lint e formattazione | `ruff` | P | sviluppo | 0.x — ruff check . e ruff format --check . configurati in pyproject.toml | MIT | Sempre per controllo stile, import e regole statiche |
| Type checking | `mypy` | A | sviluppo | 2.x — configura python_version e check_untyped_defs in pyproject.toml | MIT | Su pacchetti o servizi con molti contratti e tipi pubblici |
| Validazione dati | `pydantic` | P | runtime | 2.x — sintassi v2: model_validate, model_dump e model_config = ConfigDict(...) | MIT | Ai confini esterni (API, JSON, LLM); usa dataclasses stdlib per strutture interne già fidate |
| Configurazione | `pydantic-settings` | P | runtime | 2.x — BaseSettings con SettingsConfigDict(env_file='.env') | MIT | In app e servizi con più impostazioni; legge già i file .env |
| Configurazione | `python-dotenv` | A | runtime | 1.x — chiama load_dotenv() solo nell'entrypoint | BSD-3-Clause | Solo in script semplici senza pydantic-settings; per TOML usa tomllib stdlib |
| Configurazione | `pyyaml` | A | runtime | 6.x — usa sempre yaml.safe_load() e yaml.safe_dump() | MIT | Solo quando il formato YAML è imposto dall'esterno; preferisci TOML (tomllib stdlib) o JSON |
| API web | `fastapi` | P | runtime | 0.x — router modulari, Annotated per Depends e lifespan al posto di on_event | MIT | Per servizi HTTP e API backend |
| API web | `uvicorn` | P | runtime | 0.x — avvio esplicito da CLI o modulo con host e port configurabili | BSD-3-Clause | In coppia con fastapi (usa l'extra uvicorn[standard] se servono reload o websockets) |
| Template | `jinja2` | A | runtime | 3.x — abilita sempre autoescape=select_autoescape() sui template HTML | BSD-3-Clause | Quando string.Template o f-string non bastano |
| Client HTTP | `requests` | P | runtime | 2.x — passa sempre timeout=(connect, read) o timeout=N e usa requests.Session per chiamate ripetute | Apache-2.0 | Per chiamate HTTP sincrone ricorrenti; usa urllib.request stdlib per una sola richiesta semplice |
| Client HTTP | `httpx` | A | runtime | 0.x — usa Client o AsyncClient in context manager con timeout esplicito | BSD-3-Clause | Solo quando serve AsyncClient con asyncio oppure HTTP/2 |
| CLI | `typer` | P | runtime | 0.x — Annotated[tipo, typer.Option(...)] e funzioni pure separate dai comandi CLI | MIT | Per CLI con sottocomandi o opzioni articolate; usa argparse stdlib per script con pochi flag |
| Output terminale | `rich` | P | runtime | 15.x — usa Console() istanziata e passata invece di rich.print globale nei moduli | MIT | Per CLI interattive o report a terminale; evita dipendenze se basta print/logging |
| LLM | `google-genai` | P | runtime | 3.x — genai.Client() con chiave da variabile d'ambiente e response_schema Pydantic | Apache-2.0 | Sempre per integrare API Gemini nei progetti Python (Non cablare nomi di modelli dalla memoria: verificali con client.models.list() o documentazione ufficiale corrente e leggili da variabile d'ambiente (es. GEMINI_MODEL).) |
| Dati tabellari | `pandas` | P | runtime | 3.x — operazioni vettoriali e assegnazioni esplicite con .loc senza chained indexing | BSD-3-Clause | Per analisi tabellari; usa csv/sqlite3 stdlib se devi solo leggere o filtrare un CSV piccolo |
| Dati tabellari | `duckdb` | A | runtime | 2.x — connessioni chiuse via context manager e query parametrizzate | MIT | Su dataset grandi o join/aggregazioni SQL locali senza server |
| Dati tabellari | `pyarrow` | A | runtime | 26.x — pyarrow.parquet.read_table e schemi espliciti | Apache-2.0 | Quando servono file Parquet o interscambio veloce con pandas/duckdb |
| Calcolo | `numpy` | P | runtime | 2.x — usa np.random.default_rng(seed) per la riproducibilità | BSD-3-Clause | Per calcoli numerici su vettori e matrici (Su PyPI la 2.5+ richiede Python >= 3.12; su Python 3.11 pip installa automaticamente l'ultima release compatibile.) |
| Calcolo | `scipy` | A | runtime | 1.x — importa i soli sottomoduli necessari (es. from scipy import stats) | BSD-3-Clause | Quando servono funzioni statistiche, ottimizzazione o interpolazione oltre numpy (Su PyPI la 1.18+ richiede Python >= 3.12; su Python 3.11 pip installa automaticamente l'ultima release compatibile.) |
| Grafici | `matplotlib` | P | runtime | 3.x — interfaccia object-oriented (fig, ax = plt.subplots()) e plt.close(fig) | PSF-like | Per esportare grafici in PNG/SVG/PDF con controllo completo |
| Grafici | `seaborn` | A | runtime | 0.x — passa esplicitamente ax=ax alle funzioni per integrarle in figure matplotlib | BSD-3-Clause | Per distribuzioni, heatmap e grafici esplorativi su DataFrame |
| Grafici | `altair` | A | runtime | 6.x — alt.Chart(df).mark_*().encode(...) | BSD-3-Clause | In dashboard Streamlit o web che richiedono interattività (tooltip, zoom) |
| Dashboard | `streamlit` | P | runtime | 1.x — separa la logica pura dal file UI e usa @st.cache_data sui caricamenti | Apache-2.0 | Per dashboard locali e prototipi dati senza frontend separato |
| Excel | `openpyxl` | P | runtime | 3.x — usa read_only=True su file grandi e chiudi sempre il workbook | MIT | Per file .xlsx (anche come engine di pandas) |
| Excel | `xlrd` | A | runtime | 2.x — sola lettura di file .xls | BSD-3-Clause | Esclusivamente per file .xls legacy non convertibili in .xlsx |
| PDF | `pymupdf` | P | runtime | 2.x — import pymupdf e usa with pymupdf.open(...) as doc: | AGPL-3.0 / commerciale | Nei progetti personali per lettura, ricerca e rendering PDF; nei progetti pubblici o distribuiti preferisci pypdf o pdfplumber per la licenza (AGPL-3.0: in progetti con progetto_pubblico=true o distribuiti usa pypdf/pdfplumber o valuta licenza commerciale.) |
| PDF | `pikepdf` | A | runtime | 10.x — with pikepdf.open(...) as pdf: | MPL-2.0 | Per unire, dividere, cifrare o modificare metadati PDF (licenza MPL-2.0) |
| PDF | `pdfplumber` | A | runtime | 0.x — with pdfplumber.open(...) as pdf: e extract_tables() | MIT | Quando il documento contiene tabelle complesse o serve licenza MIT |
| PDF | `pypdf` | A | runtime | 7.x — PdfReader e PdfWriter (API moderna, non le vecchie classi PyPDF2) | BSD-3-Clause | Quando serve pure-Python o una licenza permissiva BSD al posto di pymupdf |
| Immagini | `pillow` | P | runtime | 13.x — from PIL import Image e context manager with Image.open(...) as img: | MIT-CMU | Sempre per elaborazione immagini raster |
| HTML e web | `beautifulsoup4` | P | runtime | 4.x — BeautifulSoup(html, 'html.parser') con selettori CSS (.select / .select_one) | MIT | Per estrarre nodi specifici da pagine HTML |
| HTML e web | `trafilatura` | A | runtime | 2.x — trafilatura.extract(html, output_format='markdown'\|'txt') | Apache-2.0 | Quando serve il testo pulito di pagine web o articoli senza boilerplate |
| HTML e web | `feedparser` | A | runtime | 6.x — scarica il feed con requests (timeout esplicito), poi feedparser.parse(resp.content) | BSD-2-Clause | Quando si leggono feed RSS o Atom; passa il contenuto già scaricato con requests se serve timeout controllato |
| Logging | `logging` | P | stdlib | stdlib — logger = logging.getLogger(__name__) nei moduli; configurazione solo nell'entrypoint | PSF | Sempre per diagnostica applicativa (copia il template logging_setup.py.tmpl dal kit se il progetto ha più moduli) (Libreria standard Python: non va aggiunta a pyproject.toml.) |

## Sostituite
Librerie rimpiazzate nel catalogo: usa sempre la colonna di destra.

| Libreria | Usa al suo posto | Motivo |
|---|---|---|
| `loguru` | `logging (stdlib)` | Coerenza con l'estensione di logging del kit e zero dipendenze esterne |

## Servizi esterni e identificatori volatili
Modelli AI, versioni API, endpoint e nomi di risorse cloud cambiano senza preavviso e dipendono dall'account in uso. Quando li proponi o li configuri:
- **Verifica prima di fissarli:** controlla la documentazione ufficiale corrente o l'API di listing/chiamata reale del provider; se mancano rete o credenziali, dichiarali esplicitamente `non verificati` invece di sceglierli a memoria o copiarli dal solo messaggio di errore.
- **Configurazione, non costante unica:** esponi l'identificatore tramite variabile d'ambiente o settings (con fallback esplicito in `.env.example` e nella documentazione di configurazione del progetto) invece di cablarlo come unica costante nel codice.
- **Test distinti dalla verifica reale:** un test che controlla il valore di una costante di configurazione non dimostra che il servizio esterno accetti quel valore; segnala sempre se manca uno smoke test reale con le credenziali dell'ambiente.

## Eccezioni del progetto
Le librerie specifiche di dominio o preesistenti vanno registrate con un motivo in `.ai-dev-framework.json` sotto `eccezioni_librerie` (non modificando questo file).

<!-- librerie-indice: {"altair":"runtime","beautifulsoup4":"runtime","duckdb":"runtime","fastapi":"runtime","feedparser":"runtime","google-genai":"runtime","httpx":"runtime","jinja2":"runtime","matplotlib":"runtime","mypy":"sviluppo","numpy":"runtime","openpyxl":"runtime","pandas":"runtime","pdfplumber":"runtime","pikepdf":"runtime","pillow":"runtime","pyarrow":"runtime","pydantic":"runtime","pydantic-settings":"runtime","pymupdf":"runtime","pypdf":"runtime","pytest":"sviluppo","pytest-asyncio":"sviluppo","pytest-cov":"sviluppo","pytest-timeout":"sviluppo","pytest-xdist":"sviluppo","python-dotenv":"runtime","pyyaml":"runtime","requests":"runtime","rich":"runtime","ruff":"sviluppo","scipy":"runtime","seaborn":"runtime","streamlit":"runtime","trafilatura":"runtime","typer":"runtime","uvicorn":"runtime","xlrd":"runtime"} -->
