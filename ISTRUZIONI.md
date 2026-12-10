# Patch Spring Boot + Cruscotto Staff

Questa patch aggiunge l'endpoint reale del cruscotto, la query PostgreSQL sui varchi, test controller, indici DB e un input JWT lato UI. Non contiene credenziali.

## Applicazione

1. Estrai questo archivio nella root del repository `Arcade-Milano`, mantenendo le cartelle, e sovrascrivi i file esistenti quando richiesto.
2. Controlla il diff prima di fare commit: `git diff`.
3. Applica la migrazione SQL `database/supabase/migrations/20261208090000_cruscotto_ingressi_indexes.sql` al progetto Supabase. È additiva e non cancella dati.
4. API: con JDK 25 esegui da `api/` `./mvnw clean verify` (Windows: `mvnw.cmd clean verify`).
5. Frontend: da `web/cruscotto-staff/frontend/` esegui `npm ci`, `npm test`, `npm run build`.
6. In sviluppo Vite inoltra `/api/...` a Spring Boot su `localhost:8080`. Per usare il mock avvia Vite con `API_PROXY_TARGET=http://localhost:8001`.
7. In produzione configura `VITE_API_BASE_URL` con l'origine dell'API e il prefisso `/v1`, per esempio `https://TUO-SERVIZIO.onrender.com/v1`. Non configurare `VITE_API_TOKEN`.

## Token staff

Il cruscotto ora chiede un JWT e lo conserva solo nella `sessionStorage` della scheda. Generalo in un terminale PowerShell fidato dalla root del repository:

`$env:JWT_SECRET` deve corrispondere al `JWT_SECRET` configurato sul servizio API; in alternativa lo script lo chiede in modo interattivo.

`./api/tools/genera-token.ps1 -Ruolo staff`

Incolla il token nel campo del cruscotto. Non committare il token e non inserire `JWT_SECRET` in variabili `VITE_*`.

## Render / PostgreSQL

Per una verifica temporanea della connessione, imposta `DIAGNOSTICA_DB=true` nel servizio API e controlla i log: deve comparire `DB connessione riuscita (SELECT 1 = 1)`. La diagnostica non stampa URL o password. Dopo la verifica puoi rimuovere `DIAGNOSTICA_DB` o impostarla a `false`.

Le variabili richieste dall'app sono `DB_URL` (JDBC URL, non la URL `postgres://` copiata senza conversione), `DB_USER`, `DB_PASSWORD` e `JWT_SECRET`. Non incollare i valori in chat o nel repository.

## Importante

Ogni lettura valida di un biglietto Family conta come una persona, fino a un massimo di quattro letture per biglietto nel giorno di calendario italiano. La stessa regola si applica agli ingressi validi e ai presenti stimati; per i biglietti non-Family la stima dei presenti deduplica i biglietti nella finestra di permanenza. Le presenze restano una stima perché il sistema registra ingressi, non uscite. Prima della consegna verificate la regola di permanenza di 120 minuti con il referente cliente.

Questa patch non implementa ancora la ricezione POST dei dati dai varchi: l'endpoint di andamento legge i record già presenti in `arcade.ingresso`. Se la tabella è vuota, il cruscotto mostrerà correttamente zero ingressi.
