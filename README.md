# ARCADE Milano

Piattaforma per **Factory Studios**, organizzatore del festival del videogioco e della cultura pop ARCADE Milano (tre padiglioni, oltre cento espositori, edizione 2026 dal 18 al 20 dicembre). Fa due cose:

1. **Vendere meglio** spazi e sponsorizzazioni: dal preventivo al contratto, fino all'incasso e al rinnovo.
2. **Capire i numeri**: mettere insieme biglietti, ingressi e visite agli stand per decidere prima, durante e dopo la fiera.

Progetto del Laboratorio Integrato BAD-BID, Gruppo 1 – Ars Digital. La parte BAD (Power Platform) e la parte BID (dati, API, web) condividono un unico modello dati su PostgreSQL.

## Cosa c'è nel repository

| Cartella | Contenuto | Documentazione |
|---|---|---|
| `api/` | REST API in Java / Spring Boot: accesso, letture per espositore, andamento ingressi, scansioni e contatti | [api/README.md](api/README.md), specifica in [api/openapi.yaml](api/openapi.yaml) |
| `database/` | Schema PostgreSQL (Supabase) come migrazioni | `database/supabase/migrations/` |
| `etl/` | Caricamento delle visite agli stand e simulatore dei varchi | [etl/README.md](etl/README.md) |
| `web/cruscotto-staff/` | Interfacce Web (React + Vite): home con accesso, cruscotto staff, portale espositori | sezione «Interfacce Web» qui sotto |
| `powerplatform/` | Back-office commerciale in Power Apps, flussi Power Automate, app di scansione | [powerplatform/README.md](powerplatform/README.md) |
| `bi/` | Modello e report Power BI per la direzione, glossario degli indicatori | `bi/README.pdf`, `bi/GLOSSARIO ARCADE MILANO.pdf` |
| `docs/` | Registro delle decisioni, regole di caricamento dei dati, registro delle anomalie | [decision-log](docs/decision-log.md), [regole ETL](docs/etl-regole-caricamento.md), [anomalie](docs/registro-anomalie.md) |

## Chi usa cosa

L'accesso avviene dalla home con e-mail e password. L'API verifica le credenziali e restituisce un token con il ruolo; la home mostra solo le aree di quel ruolo.

| Ruolo | Area |
|---|---|
| Staff in fiera | Cruscotto affluenza in diretta |
| Espositore | Portale «Il tuo stand»: visite, confronto tra edizioni, contatti con consenso |
| Direzione | Cruscotto affluenza e report Power BI |
| Ufficio commerciale, amministrazione | Back-office Power Apps (e Power BI per amministrazione) |

Regole che il sistema applica sul server, non solo nell'interfaccia:

- un espositore legge **solo i dati del proprio stand**; per qualsiasi altro espositore l'API risponde 403;
- i dati dei **minorenni** non sono mai esposti, solo aggregati;
- i contatti sono mostrati solo con consenso, e le e-mail restano nascoste finché non vengono mostrate esplicitamente.

## Come avviare

### API

Prerequisiti, configurazione e comandi sono in [api/README.md](api/README.md). Le variabili necessarie sono `DB_URL`, `DB_USER`, `DB_PASSWORD` e `JWT_SECRET` (almeno 32 caratteri). **Non vanno mai scritte nel repository**, che è pubblico.

### Interfacce Web

```
cd web/cruscotto-staff/frontend
copy .env.example .env.local # poi compila i valori
npm install
npm run dev
```


- `/` home con accesso
- `/#/staff` cruscotto staff
- `/#/portale` portale espositori

Le variabili `VITE_*` sono nel file di esempio `.env.example` (indirizzo dell'API, edizione, aggiornamento, indirizzi Power BI e Power Apps). I video di sfondo sono opzionali e non sono nel repository: senza, resta uno sfondo scuro.

### Con Docker

Sito, API e simulatore dei varchi si avviano con Docker, con lo stesso comando su ogni computer (il database resta su Supabase; il caricamento delle visite agli stand usa psql e resta fuori): vedi [docs/avvio-con-docker.md](docs/avvio-con-docker.md).

## Cosa si vede nella demo

- **Prima**: vendita di uno stand dal preventivo al contratto nel back-office Power Apps.
- **Durante**: affluenza nei padiglioni sul cruscotto staff; visite agli stand registrate dalla scansione.
- **Dopo**: riepilogo per l'espositore con confronto tra edizioni (la percentuale compare a edizione conclusa); report di confronto tra edizioni per la direzione in Power BI.

## Test

```
cd api && mvnw test # API (alcuni test usano un PostgreSQL vero: vedi api/README.md)
cd web/cruscotto-staff/frontend && npm test # calcoli del cruscotto e del portale
```


## Dati e qualità

I dati 2024 e 2025 sono sintetici ma costruiti come quelli reali, con i loro errori. Le regole con cui vengono caricati sono in [docs/etl-regole-caricamento.md](docs/etl-regole-caricamento.md) e le anomalie trovate e gestite in [docs/registro-anomalie.md](docs/registro-anomalie.md). I nomi sono inventati ma trattati come dati personali: nel repository non ci sono dati reali, credenziali o file di dati grezzi.

## Limiti noti

- L'API gira su un servizio gratuito che va in pausa dopo un po' di inattività: la prima richiesta può richiedere circa un minuto.
- La migrazione `20261210160000_scansioni_contatti_api.sql` (nuove colonne per scansioni e contatti) va applicata al database insieme alla nuova app di scansione; finché non lo è, le letture del portale non usano quelle colonne.
- Le password degli espositori vanno impostate prima dell'uso reale; gli utenti creati per la demo vanno rimossi dopo.

## Scelte e decisioni

Le scelte di progetto e il loro motivo sono nel [registro delle decisioni](docs/decision-log.md).
