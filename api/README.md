# API ARCADE Milano

API REST in Spring Boot. Il contratto si trova in `openapi.yaml`.

## Prerequisiti
- JDK 25
- Maven non serve: si usa il wrapper incluso (`mvnw`)

## Configurazione
La connessione al database si legge da variabili d'ambiente. Nel repository non ci sono credenziali.

| Variabile | Significato | Valore predefinito |
|---|---|---|
| `DB_URL` | indirizzo JDBC del database | `jdbc:postgresql://localhost:5432/arcade` |
| `DB_USER` | utente del database | `arcade` |
| `DB_PASSWORD` | password | vuota |

Per usare il database vero, impostate le tre variabili nel vostro terminale prima di avviare.

## Comandi (da questa cartella)

Windows:
```
.\mvnw.cmd test
.\mvnw.cmd spring-boot:run
```

Linux e macOS:
```
./mvnw test
./mvnw spring-boot:run
```

L'applicazione parte sulla porta 8080.
## Autenticazione
Le chiamate richiedono un token firmato (JWT, HS256) nell'intestazione Authorization: Bearer <token>.
- JWT_SECRET e la chiave di firma, di almeno 32 caratteri. Si imposta nell'ambiente e non e nel repository: senza, l'API non parte.
- Il token ha il campo "ruolo" e, per gli espositori, "id_espositore", obbligatorio: senza, il token viene rifiutato.
- Per la demo i token si generano con api/tools/genera-token.ps1:
  .\api\tools\genera-token.ps1 -Ruolo staff
  .\api\tools\genera-token.ps1 -Ruolo espositore -IdEspositore <id>
- Senza token la risposta e 401, con un ruolo non ammesso e 403.
- Accesso con e-mail e password: POST /v1/accesso restituisce il token (con ruolo, id_utente e, per gli espositori, id_espositore e gli stand). La password e in utente.password_hash (bcrypt).
- Il token si accetta anche nell'intestazione X-Arcade-Token, per il connettore personalizzato dell'app di scansione.
- Limiti noti: nessun limite ai tentativi di accesso, CORS aperto a ogni origine, il token usato da un frontend e visibile a chi apre la pagina.

## Scansioni e contatti (app di scansione)
- POST /v1/scansioni e POST /v1/contatti: tutte le regole sono sul server (stand dell'espositore, utente dal token, doppia visita entro SCANSIONI_FINESTRA, invio ripetibile con id_client, contatti di minori scartati). Dettagli: D-63, D-64, D-65 in docs/decision-log.md e powerplatform/AppScansione/passaggio-api.md.
- Variabili in piu: JWT_DURATA (PT24H), SCANSIONI_FINESTRA (PT30M), CONTATTI_VERIFICA_ATTIVA (true), CONTATTI_VERIFICA_INTERVALLO (PT10M), DB_POOL_MAX (8).
- Serve la migrazione database/supabase/migrations/20261210160000_scansioni_contatti_api.sql.

## Test di integrazione (PostgreSQL vero)
I test in src/test/java/.../scansioni creano un database nuovo con le migrazioni del repository, avviano l'API e la chiamano via HTTP, anche con piu telefoni in parallelo. Servono un PostgreSQL locale (16 o 17) e tre variabili; senza, quei test si saltano:
```
$env:ARCADE_TEST_PG_URL="jdbc:postgresql://localhost:5432/postgres"
$env:ARCADE_TEST_PG_UTENTE="postgres"
$env:ARCADE_TEST_PG_PASSWORD="<password locale>"
.\mvnw.cmd test
```
Linux e macOS:
```
export ARCADE_TEST_PG_URL=jdbc:postgresql://localhost:5432/postgres
export ARCADE_TEST_PG_UTENTE=postgres
export ARCADE_TEST_PG_PASSWORD='<password locale>'
./mvnw test
```
Su PostgreSQL 16 i GRANT con il privilegio MAINTAIN (esiste da 17, come su Supabase) si saltano; ogni altro errore delle migrazioni fa fallire i test.
Mai il database condiviso di Supabase: i test creano e cancellano database e ruoli.