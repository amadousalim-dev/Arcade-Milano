# Avvio del frontend con Docker

Serve a far partire home, cruscotto staff e portale espositori con un solo comando, uguale su ogni computer, senza installare Node.

## Prima volta

1. Installa Docker Desktop e avvialo (deve dire "Engine running").
2. Nella radice del repository copia `docker.env.example` in `.env` e compila `VITE_API_BASE_URL` (e, se li hai, i due indirizzi Power BI / Power Apps). `.env` è ignorato da git.
3. (Facoltativo) Metti i video di sfondo in `web/cruscotto-staff/frontend/public/video/`: `fiera.mp4`, `ingressi.mp4` e i fotogrammi `.jpg`. Non sono nel repository; senza, resta uno sfondo scuro.

## Avvio e arresto

```
docker compose up --build -d
```

Apri http://localhost:5173 (o la porta scelta in `FRONTEND_PORT`).

```
docker compose down
```

## Note

- Le variabili `VITE_*` entrano nel codice al momento della compilazione: se le cambi, rilancia `docker compose up --build -d`.
- Il frontend non contiene segreti. Le password e il `JWT_SECRET` restano solo sull'API (Render).
- L'API non è nel compose: usa quella già pubblicata. L'immagine dell'API ha un suo `api/Dockerfile`.
- Se la porta 5173 è occupata (per esempio da `npm run dev`), fermalo o cambia `FRONTEND_PORT`.
## Avvio completo (sito + API)

Oltre al sito, un solo comando avvia anche l'API in locale. Il database resta su Supabase: le migrazioni usano ruoli ed estensioni specifici di Supabase, quindi un PostgreSQL generico non le accetterebbe.

Prerequisiti: Docker Desktop avviato, `DB_URL` e `DB_USER` nel file `.env` (o nell'ambiente), `JWT_SECRET` (almeno 32 caratteri) nell'ambiente.

La password del database non si scrive in nessun file: si imposta nella sessione del terminale con una richiesta nascosta.

```powershell
$p = Read-Host 'Password database' -AsSecureString
$env:DB_PASSWORD = [Runtime.InteropServices.Marshal]::PtrToStringAuto([Runtime.InteropServices.Marshal]::SecureStringToBSTR($p))
$env:VITE_API_BASE_URL = 'http://localhost:8081/v1'
docker compose --profile completo up --build -d
```

- Sito: http://localhost:5173
- API: http://localhost:8081/v1 (porta modificabile con `API_PORT`)
- Per fermare tutto: `docker compose --profile completo down`

Senza `--profile completo` parte solo il sito, che usa l'API indicata in `VITE_API_BASE_URL`.

Limiti: il caricamento delle visite agli stand usa psql sui file del cliente (non pubblici) e resta fuori dai contenitori; il database non è containerizzato, per il motivo indicato sopra.

## Simulatore dei varchi (servizio a parte)

Il simulatore scrive letture inventate (`SIM-`) nel database, per mostrare l'affluenza in tempo reale prima della fiera. Per questo non parte con gli altri servizi: si lancia solo quando serve, sul database di prova, e si pulisce prima della fiera.

La stringa di connessione in scrittura contiene la password: come per le altre, si imposta solo nella sessione del terminale.

```powershell
$p = Read-Host 'DATABASE_URL (scrittura)' -AsSecureString
$env:DATABASE_URL = [Runtime.InteropServices.Marshal]::PtrToStringAuto([Runtime.InteropServices.Marshal]::SecureStringToBSTR($p))
docker compose --profile simulatore run --rm simulatore --passato 120 --continuo
docker compose --profile simulatore run --rm simulatore --pulisci
```

Il primo comando riempie gli ultimi 120 minuti e continua ogni minuto (si ferma con Ctrl+C); il secondo cancella solo le letture `SIM-`. Aiuto: `docker compose --profile simulatore run --rm simulatore --help`.
