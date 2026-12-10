# App di scansione allo stand – guida per l'explain-back

> Per Davide, che domani (10/12) deve saper spiegare l'app riga per riga.
> Base: la tua app dell'8/12. Il 9/12 Vittorio l'ha corretta e completata con Claude Code. La logica di invio (`btnInvia`) è ancora la tua.
> Le regole per chi modifica l'app sono in `CLAUDE.md`, nella stessa cartella.

## 1. In una frase

Il personale dell'espositore legge il QR del biglietto, oppure scrive il codice a mano. L'app registra la visita **subito sul telefono** e la invia al database appena c'è rete, senza perderla e senza duplicarla. Se il biglietto è di un adulto, il visitatore può lasciare il proprio contatto.

## 2. Cosa è cambiato rispetto alla tua versione

| Prima | Adesso | Perché |
|---|---|---|
| Si poteva scegliere uno qualsiasi dei 130 stand | Si vedono solo gli stand dei **contratti attivi 2026** dell'espositore | Un espositore scansiona solo per sé (regola del cliente) |
| Entrava chiunque fosse nella tabella `utente` | Entra solo il ruolo **`espositore`** | Stessa regola |
| `LoadData` a ogni visita di `scrAvvio` | Una sola volta per sessione (`varDatiCaricati`) | `LoadData` **aggiunge** alla collezione: con «Cambia stand» i dati si duplicavano o, peggio, si potevano perdere |
| Le letture dal database sostituivano subito i dati salvati | Si legge in una **collezione temporanea**; quella vera si sostituisce solo se la lettura riesce | Con la rete instabile, una lettura fallita cancellava i dati offline |
| `SaveData` fallito ignorato | Messaggio «scansione NON salvata sul telefono» | Perdere visite è l'unica cosa che il cliente non accetta |
| Doppia visita: stesso biglietto entro 30 minuti | Stesso biglietto **sullo stesso stand** entro 30 minuti | La regola è per stand |
| Informativa filtrata per data sul database (errore «< tra DateTimeZone e Date») | Letta senza filtro, filtrata sul telefono | Limite del connettore PostgreSQL (lo stesso del back-office, D-27) |
| Escludeva dal contatto solo ridotti e under 8 | Contatto **solo per biglietti noti di adulti** | Un minorenne può avere un biglietto intero |
| Solo scanner | Scanner **e** inserimento manuale, con la stessa logica | Serve se la fotocamera non legge |
| Layout tablet, testi tagliati sul telefono | Contenitori verticali, colori come costanti, primaria magenta come il back-office | Leggibilità e coerenza con il back-office |

## 3. Le schermate

| Schermata | Cosa fa |
|---|---|
| `scrAvvio` | Carica i dati (dal telefono e, con la rete, dal database), riconosce l'utente, fa scegliere lo stand. Riga di stato: rete, numero di stand, biglietti con contatto, versione dell'informativa |
| `scrScansione` | Scanner (`bcrBiglietto`), inserimento manuale, esito dell'ultima lettura, pulsante del contatto, coda, «Invia ora», «Vedi coda», «Cambia stand» |
| `scrContatto` | Informativa, dichiarazione di maggiore età, e-mail, fascia d'età, consenso |
| `scrCoda` | Elenco delle letture sul telefono, inviate e da inviare |

## 4. Il percorso di una visita

### 4.1 Avvio (`scrAvvio.OnVisible`)
1. **Solo alla prima visita** (`varDatiCaricati`): svuota le collezioni e le ricarica dal telefono con `LoadData`.
2. **Se c'è rete e i dati non sono ancora stati letti** (`!varDbLetto && Connection.Connected`), legge dal database, ripetendo una volta in caso di errore:
   - l'utente, dall'e-mail con cui si entra in Power Apps (`User().Email`), con il ruolo;
   - gli stand dei suoi contratti: filtro sul database `id_edizione` e `id_espositore`, poi in locale solo quelli `attivo`;
   - i biglietti dell'edizione → `colNoti` (tutti) e `colAmmessi` (solo adulti, non ridotti né gratuiti);
   - l'informativa più recente già in vigore.
3. Ogni lettura va in una collezione **temporanea** (`colTmp…`). Solo se è riuscita si copia nella collezione vera e si salva con `SaveData`. Se fallisce, `varErroreLettura` = true e i dati di prima restano.
4. `varDbLetto` diventa true solo se tutte le letture sono riuscite: se il primo avvio è offline, si riprova alla visita successiva con la rete.

### 4.2 Lettura (`btnRegistraCodice`, pulsante nascosto)
Lo scanner (`bcrBiglietto.OnScan`) e il pulsante «Registra» fanno solo due cose: mettono il codice in `varCodiceDaRegistrare` e chiamano `Select(btnRegistraCodice)`. La logica è **in un solo posto**, come i pulsanti nascosti del back-office (`btnCalcolaStati`, `btnRicalcola`). Il codice scritto a mano passa da `Upper(Trim(…))`.

In `btnRegistraCodice`:
1. **Doppia?** Cerca in `colScansioni` lo stesso codice, sullo stesso stand, già contato negli ultimi `varFinestraMin` (30) minuti.
2. **Salva sempre** la lettura in `colScansioni`, anche se è doppia: `id_client: GUID()`, `momento: Now()`, `conteggiata: !doppia`, `inviata: false`. Poi `SaveData`.
3. **Contatto possibile?** Solo se la visita non è doppia, il codice è in `colAmmessi`, e ci sono espositore e informativa.
4. **Motivo** in `varMotivoContatto`, se il contatto non è proposto: «minorenne, ridotto o gratuito» (codice in `colNoti` ma non in `colAmmessi`) oppure «biglietto non ancora verificato» (codice sconosciuto).

### 4.3 Invio (`btnInvia`, logica tua, invariata)
- Parte da «Invia ora» e dal timer `tmrInvioAutomatico` (ogni 60 secondi, solo con rete e con qualcosa in coda).
- Per ogni lettura non inviata fa `Patch` su `arcade.scansione_stand`.
- **Errore 23505 (duplicato):** la riga c'era già, quindi conta come inviata. È questo che rende l'invio ripetibile senza doppioni, grazie al vincolo `UNIQUE` su `id_client`.
- **Errore 23503 (chiave esterna):** il codice non esiste in biglietteria, quindi la riga si salva con `id_biglietto` vuoto.
- Poi invia i contatti, ma solo quelli la cui scansione è già nel database (`contatto_stand.id_scansione` deve esistere).
- Le letture inviate restano sul telefono per 30 minuti, perché servono al controllo della doppia visita, poi si tolgono.

**Unica modifica in `btnInvia`:** se `SaveData` fallisce compare un avviso, e cambia l'aspetto del pulsante (a contorno).

### 4.4 Contatto (`scrContatto`)
- «Salva contatto» è attivo solo con maggiorenne spuntato, e-mail valida, consenso e informativa presenti. Sotto c'è sempre il motivo, se è spento.
- Il contatto va in `colContatti` e su `SaveData`. Parte con l'invio successivo.
- `scadenza_conservazione` = 31 dicembre del secondo anno dopo la fiera (`Date(varEdizione + 2, 12, 31)`, per il 2026 il 31/12/2028).
- `momento` = quando è stata mostrata l'informativa; `id_informativa` = la versione mostrata. Servono a provare il consenso.

## 5. Collezioni, variabili e dati sul telefono

| Nome | Contiene | Chiave `SaveData` |
|---|---|---|
| `colScansioni` | Le letture (inviate e non) | `arcade_scansioni` |
| `colContatti` | I contatti da inviare | `arcade_contatti` |
| `colStand` | Gli stand dei contratti dell'espositore | `arcade_stand_contratti` |
| `colAmmessi` | Biglietti per cui si propone il contatto | `arcade_biglietti_ammessi` |
| `colNoti` | Tutti i biglietti dell'edizione | `arcade_biglietti_noti` |
| `colInformativa` | L'informativa in vigore | `arcade_informativa` |
| `colStandSalvato` | Lo stand scelto | `arcade_stand` |
| `colUtenteSalvato` | Utente, espositore, ruolo | `arcade_utente` |

Variabili principali: `varEdizione` (2026), `varFinestraMin` (30), `varStand`, `varIdUtente`, `varIdEspositore`, `varDatiCaricati`, `varDbLetto`, `varErroreLettura`, `varCodiceDaRegistrare`, `varEsito`, `varContattoPossibile`, `varMotivoContatto`, `varInvioInCorso`.

Colori e misure sono costanti in `App.Formulas` (`nfColorePrimario`, `nfColoreSfondo`, `nfMargine`…), come nel back-office.

## 6. Le regole del cliente e dove stanno

| Regola | Dove |
|---|---|
| Funziona senza rete, non perde visite | `SaveData` a ogni lettura, `LoadData` all'avvio, timer di invio |
| Nessun duplicato | `id_client` + vincolo `UNIQUE` + errore 23505 trattato come inviato |
| Doppia visita entro 30 minuti non contata | `btnRegistraCodice`, `conteggiata = false` |
| Codice sconosciuto: la visita si conta | Errore 23503 → `id_biglietto` vuoto |
| Solo espositori, solo i propri stand | `scrAvvio`: ruolo e contratti attivi |
| Nessun contatto di minorenni | Contatto solo se il codice è in `colAmmessi` |
| Consenso per quell'espositore, con prova | `scrContatto`: informativa, `id_informativa`, `momento` |

## 7. Domande probabili e risposte

- **«Se cade il wifi a metà invio?»** Le letture non confermate restano con `inviata = false` e ripartono al giro successivo del timer. Se una era arrivata ma la risposta si è persa, il secondo invio dà errore 23505 e viene segnata come inviata: nessun doppione.
- **«Perché non chiamate l'API?»** `POST /scansioni` non è ancora implementata (risponde 501). L'app usa gli stessi campi, quindi il passaggio sarà semplice (D-59).
- **«E un minorenne con biglietto intero?»** Il suo biglietto ha una fascia minorile, quindi non è in `colAmmessi` e il contatto non viene proposto. Si vede con T26900003.
- **«E un biglietto comprato alla cassa durante la fiera?»** È sconosciuto all'app: la visita si conta, il contatto no. La soluzione completa (contatto «in verifica» e controllo sul server) è progettata ma non sviluppata (D-60).
- **«Perché il controllo dei 30 minuti è sul telefono?»** Deve funzionare anche senza rete. Limite: due telefoni dello stesso stand non si vedono a vicenda.

## 8. Limiti noti

- Scrittura diretta sul database con l'utente `postgres`, non con l'API (D-59).
- I biglietti si leggono dalla tabella: il connettore ne restituisce al massimo 500 (2.000 cambiando l'impostazione). Con i biglietti veri va usato `GET …/esclusioni-contatto` dell'API, che è già pronto.
- Nessuna verifica dei contatti sul server; i codici sconosciuti non permettono il contatto.
- Controllo dei 30 minuti solo sul singolo telefono.
- Il primo avvio dopo un aggiornamento va fatto con la rete.
- Power Apps Mobile può tenere in memoria la versione vecchia: in quel caso, **solo con la coda vuota**, reinstallare Power Apps.

## 9. Come provarla

Usa il PDF `QR_demo_scansione.pdf` (o i codici scritti a mano):

| Codice | Atteso |
|---|---|
| T26900001 | Visita registrata e pulsante del contatto |
| T26900002 | Visita, contatto non proposto (ridotto) |
| T26900003 | Visita, contatto non proposto (minorenne con intero) |
| T26900004 | Visita, contatto non proposto (gratuito under 8) |
| T26000001 | Visita, contatto non proposto (biglietto non verificato) |
| Lo stesso codice entro 30 minuti | «Già contata» |

Per la prova senza rete: modalità aereo, una lettura, chiudi e riapri l'app, la coda c'è ancora; riattiva la rete e la coda si svuota da sola entro un paio di minuti.
