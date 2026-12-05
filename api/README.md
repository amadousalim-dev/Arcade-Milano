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
- Limiti noti fino al SAL: nessun accesso con email e password, CORS aperto a ogni origine, il token usato da un frontend e visibile a chi apre la pagina.