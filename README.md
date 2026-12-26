# Quintessence — Mindustry Expansion

Mod per [Mindustry](https://github.com/anuken/mindustry) (v7+/v160) che introduce il pianeta autonomo **Athanor** su mappa sferica 3D navigabile, focalizzato su costruzione, logistica avanzata e automazione industriale.

## Documentazione e Progettazione
- [Roadmap](docs/ROADMAP.md): milestone attiva, stato delle attività e prossimi passi.
- [Changelog](docs/CHANGELOG.md): registro delle modifiche visibili (`[Non rilasciato]` fino al completamento dell'MVP).
- [Struttura del progetto](docs/PROJECT_STRUCTURE.md): organizzazione dei package Java, test e script.
- [Decisioni Architetturali](docs/DECISIONS.md): scelte vincolanti su tecnologia, piattaforme e design.
- [Meccaniche Athanor](docs/ATHANOR_MECHANICS.md): specifica canonica di risorse, filiere T1–T5 e meccaniche industriali.
- [Mappatura Serpulo](docs/reference/SERPULO_MECHANICS.md): analisi tecnica delle filiere e logiche di Serpulo.
- [Mappatura Erekir](docs/reference/EREKIR_MECHANICS.md): analisi tecnica di calore, fluidi e logiche di Erekir.
- [Brainstorming Espansione](docs/brainstorming_expansion.md): registro idee iniziali (in valutazione).
- [Piani di Implementazione](docs/plans/): specifiche operative delle milestone di sviluppo.

## Build e Test
- Test Java (JUnit): `.\gradlew.bat test`
- Build Desktop e Android dexing: `.\gradlew.bat deploy`
- Suite Python (inclusi smoke test headless): `python -m pytest`

## Sviluppo
Il progetto adotta `ai-dev-framework` per il ciclo di sviluppo assistito da agenti AI. Le linee guida e i comandi di verifica sono definiti in [AGENTS.md](AGENTS.md).
