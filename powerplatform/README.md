# ARCADE Milano – Back-office commerciale (Power Platform)

Back-office per l'ufficio commerciale, il direttore commerciale e l'amministrazione di **ARCADE Milano**. Gestisce:
- la vendita degli stand e delle sponsorizzazioni, dal preventivo al contratto;
- i pagamenti e i solleciti.

È una **canvas app Power Apps** con **quattro flussi Power Automate**, collegata al database PostgreSQL su Supabase (schema `arcade`) realizzato dal team BID.

> **Stato:** consegna dell'11 dicembre 2026.
> **Responsabile:** Vittorio (team BAD). **Flussi:** Matteo (team BAD).
> **Decisioni:** `docs/decision-log.md`.

---

## 1. Cosa contiene questa cartella

```
powerplatform/
└─ ARCADE_BackOffice/                 soluzione spacchettata (pac solution unpack)
   ├─ CanvasApps/
   │  └─ arc_arcadebackoffice_12095_src/   sorgenti dell'app (pac canvas unpack)
   ├─ Workflows/                       i quattro flussi
   ├─ Connectors/                      connettore personalizzato «ARCADE Supabase REST»
   └─ Other/                           metadati della soluzione (riferimenti di connessione)
```

La soluzione **`ARCADE_BackOffice`** contiene:

| Componente | Tipo | A cosa serve |
|---|---|---|
| ARCADE Back-office | App canvas | L'applicazione |
| ARCADE Supabase REST | Connettore personalizzato | Accesso dei flussi al database tramite l'API REST di Supabase |
| `Crea_pagamenti_alla_firma` | Flusso (chiamato dall'app) | Alla firma crea acconto e saldo del contratto |
| `Invia_preventivo` | Flusso (chiamato dall'app) | Manda all'espositore l'e-mail con il preventivo |
| `Scadenza_preventivi` | Flusso programmato, ogni giorno alle 7:00 | Porta a «scaduto» i preventivi inviati e non firmati entro 30 giorni |
| `Promemoria_solleciti` | Flusso programmato, ogni giorno alle 7:30 | Promemoria prima della scadenza, sollecito, passaggio all'amministrazione |
| 3 riferimenti di connessione | — | PostgreSQL (app), ARCADE Supabase REST (flussi), Office 365 (e-mail) |

**Non sono nel repository**, di proposito:
- i file `.msapp` e gli zip delle soluzioni;
- le cartelle `Connections/`;
- chiavi, password e stringhe di connessione.

Vedi sezione 7.

---

## 2. Prerequisiti

1. **Database:** schema `arcade` su Supabase, creato con `arcade_supabase_struttura.sql` e con lo script dei ruoli (team BID).
2. **Ambiente Power Platform** con licenze per Power Apps e Power Automate, e con i connettori **PostgreSQL** e **personalizzati** consentiti dai criteri DLP.
3. **Credenziali**, da chiedere al team BID **in privato** e mai da scrivere in file, chat o commit:
   - utente e password PostgreSQL per l'app. Con il pooler di Supabase il nome utente si scrive `<utente>.<id progetto>`;
   - chiave segreta di Supabase dedicata ai flussi (D-31).
4. **Una casella Office 365** da cui partono le e-mail dei flussi.
5. **Power Platform CLI (`pac`)**, solo per ricostruire la soluzione dai sorgenti.

---

## 3. Ricostruire e importare la soluzione

### 3.1 Dai sorgenti allo zip

Dalla radice del repository, in PowerShell:

```powershell
$src = ".\powerplatform\ARCADE_BackOffice\CanvasApps\arc_arcadebackoffice_12095_src"
$msapp = ".\powerplatform\ARCADE_BackOffice\CanvasApps\arc_arcadebackoffice_12095_DocumentUri.msapp"

# 1. ricrea il file dell'app dai sorgenti
pac canvas pack --sources $src --msapp $msapp

# 2. ricrea lo zip della soluzione (fuori dal repository)
pac solution pack --zipfile "..\ARCADE_BackOffice_managed.zip" --folder .\powerplatform\ARCADE_BackOffice --packagetype Managed
```

> Il nome del file `.msapp` deve essere quello atteso dalla soluzione: verificalo in `CanvasApps/` e nei metadati prima di impacchettare.
> Lo zip generato **non** va aggiunto al repository.
> Verifica le opzioni con la versione di `pac` installata (`pac solution pack --help`).

### 3.2 Import nell'ambiente

1. make.powerapps.com → ambiente di destinazione → **Soluzioni → Importa soluzione** → lo zip.
2. Nella schermata delle connessioni, per ogni riferimento scegli o crea la connessione:

| Riferimento | Connessione da usare |
|---|---|
| PostgreSQL | Server `…pooler.supabase.com`, porta 5432, database `postgres`, utente `<utente>.<id progetto>`, password del BID |
| ARCADE Supabase REST | Connessione con la **chiave segreta dei flussi** (si incolla solo nella finestra della connessione) |
| Office 365 Outlook | La casella da cui devono partire le e-mail |

3. Completa l'import.

### 3.3 Dopo l'import

1. **Flussi chiamati dall'app** (`Crea_pagamenti_alla_firma`, `Invia_preventivo`):
   - apri il flusso → **Utenti solo esecuzione**;
   - per il connettore REST e per Office 365 scegli **«Usa questa connessione»**.

   Senza questo passaggio la chiamata dall'app fallisce, anche se il test manuale funziona (D-33).
2. **Variabili e-mail dei flussi.** Nei file c'è il segnaposto `test@example.com`. All'inizio di ogni flusso imposta:
   - `varEmailTest`: se è piena, **tutte** le e-mail vanno a questo indirizzo. Lasciala piena finché si lavora con i dati di prova, perché i contatti degli espositori sono sintetici e non vanno contattati;
   - `varEmailAmministrazione`: casella dell'amministrazione (passaggio dei solleciti);
   - `varEmailRiepilogo`: casella del commerciale (riepilogo dei preventivi scaduti).
3. **Accendi** `Scadenza_preventivi` e `Promemoria_solleciti`.
4. **App:** aprila in Studio, poi **Dati** → su ogni tabella `arcade.…` «…» → **Aggiorna**. Pubblica e condividi con gli utenti.
5. **Utenti e ruoli:** chi usa l'app deve avere una riga in `arcade.utente`, con la sua e-mail di accesso e il ruolo. Si inserisce dallo SQL Editor di Supabase, e non va nel repository:
   ```sql
   insert into arcade.utente (ruolo, email) values ('commerciale', '<e-mail aziendale>');
   ```
   Ruoli del back-office: `commerciale`, `direttore_commerciale`, `amministrazione`. Gli altri ruoli, o un'e-mail assente, vedono un riquadro «non autorizzato».

### 3.4 Verifica

- L'app si apre senza errori e i contatori di «Stand» mostrano i dati dell'edizione.
- I flussi si provano a mano dal designer (Test → Manualmente). `Invia_preventivo` vuole l'id di un preventivo `inviato` e risponde `{esito; messaggio}`.

---

## 4. Come si usa

### 4.1 Ruoli e permessi

| Funzione | Commerciale | Direttore commerciale | Amministrazione |
|---|:-:|:-:|:-:|
| Stand, preventivi, contratti (consultazione) | ✔ | ✔ | ✔ |
| Creare, inviare, firmare preventivi | ✔ | ✔ | — |
| Approvare sconti oltre il 10% | — | ✔ | — |
| Registrare incassi, concedere deroghe | — | — | ✔ |
| Disdetta e cambio stand | — | ✔ | ✔ |

I permessi si calcolano all'avvio dal ruolo in `arcade.utente` (matrice `gblPuo` in `App.OnStart`). I comandi non consentiti sono spenti o nascosti, con il motivo scritto sotto.

### 4.2 Percorso di vendita

1. **Stand:** si sceglie uno stand libero.
2. **Nuovo preventivo:**
   - le righe dello spazio e della maggiorazione sono automatiche;
   - si aggiungono extra e sponsorizzazioni, con i limiti di disponibilità;
   - sconto: fino al 10% decide il commerciale, dal 10% al 20% serve l'approvazione del direttore.
3. **Salva bozza** → **Invia:** il preventivo vale 30 giorni, lo stand risulta opzionato e il flusso `Invia_preventivo` manda l'e-mail.
4. **Firma:** si crea il contratto, e il flusso crea acconto (30%) e saldo.
5. **Contratti:** l'amministrazione registra gli incassi. I flussi programmati mandano promemoria e solleciti e segnalano i ritardi all'amministrazione.

### 4.3 PDF del preventivo

Nella scheda del preventivo, pulsante **PDF** → si apre la versione stampabile (A4, fondo bianco) → **Salva PDF / Stampa** → nella finestra del browser scegli **«Salva come PDF»**.

- Il PDF mostra il preventivo **salvato**: salva prima le modifiche.
- Bozze e preventivi in approvazione escono con l'avviso «non valido come offerta».
- Nella finestra di stampa conviene togliere «Intestazioni e piè di pagina» del browser.
- La stampa funziona dal browser. Nell'app per telefono può non essere disponibile.

### 4.4 Regole del cliente applicate

- **Chiusura delle vendite** 15 giorni prima dell'apertura (2026: 3 dicembre). Dopo non si creano, inviano o firmano preventivi.
- **Pagamenti:**
  - acconto del 30% entro 15 giorni dalla firma;
  - saldo entro 30 giorni prima dell'apertura;
  - se l'acconto scadrebbe dopo il saldo, scadono entrambi 15 giorni prima dell'apertura;
  - nessuna penale né interesse.
- **Disdetta:** fino a 90 giorni prima dell'apertura il saldo si annulla; dopo è dovuto.
- **Cambio stand:** fino a 60 giorni prima dell'apertura.
- **Consegna dello stand:** solo con saldo incassato o deroga dell'amministrazione.
- **Promemoria e solleciti:** solo per l'edizione in corso.

---

## 5. Scelte tecniche principali

Il dettaglio e il motivo di ogni scelta sono in `docs/decision-log.md`.

- **Stato di stand e pagamenti** calcolato nell'app con le stesse regole delle viste del database (D-01).
- **Letture robuste:**
  - ogni lettura del database è ripetuta una volta in caso di errore (D-47);
  - le proprietà dei controlli leggono solo variabili e collezioni (D-48).
- **Firma a blocchi con annullamento:** se il flusso dei pagamenti fallisce, il contratto non resta a metà (D-32).
- **Lo stato del preventivo lo cambia solo l'app.** I flussi leggono e mandano e-mail (D-49).
- **Flussi con le connessioni del proprietario** e un solo riferimento per connettore (D-52, D-55).
- **Restyling:**
  - colori e misure come formule con nome `nf…` in `App.Formulas`;
  - una sola azione primaria per schermata;
  - motivo sotto ogni comando spento;
  - transizioni a scorrimento tra le schermate (D-57, D-58).

---

## 6. Limiti noti

- **Utente del database:** l'app si collega con `postgres`. Il passaggio all'utente dedicato `u_powerapps` (D-46) è sospeso: provato a novembre, dava errori «contratto not found» alla firma, da indagare con Monitor. Conseguenza: se la password di `postgres` cambia, l'app si ferma finché non si aggiorna la connessione.
- **Preventivo in approvazione che non scade:** la regola proposta (avviso dopo 3 giorni, ritorno in bozza dopo 7) non è implementata. Richiede la colonna `preventivo.in_approvazione_dal` (D-04, D-05).
- **Chiamata dei flussi da «Invia» e «Approva»:** collaudata con il flusso lanciato a mano. Con le vendite 2026 chiuse i pulsanti sono spenti e non si possono provare dal vivo.
- **Cambio stand:** il pulsante c'è, ma la procedura completa non è sviluppata e il pulsante lo segnala.
- **`EdizioneSel`** (`App.Formulas`) legge il database con l'anno 2026 scritto nella formula, e il sottotitolo della home è scritto a mano. Correzione prevista: leggere da `colEdizioni`.
- **Codice dello stand vuoto** nel titolo del preventivo se lo si apre dall'elenco dei preventivi senza essere passati da «Stand» (`gblStand`).
- **Letture del database rimaste in due controlli:** `btnFirma.DisplayMode`, `galRigheContr.Items`.
- **Altri limiti:**
  - pannello di conferma della disdetta non a tutto schermo;
  - campi del preventivo modificabili fuori dalla bozza (c'è una nota, ma le modifiche non si possono salvare);
  - «Indietro» di Preventivi e Contratti torna sempre alla home;
  - voci tecniche nei menu (`in_prelazione`);
  - etichette per l'accessibilità da completare.
- **Avvisi di delega** in Studio: 47, tutti su controlli noti con collezioni piccole. Non hanno effetto con i volumi attuali.

## 7. Sviluppi previsti

- PDF del preventivo allegato in automatico all'e-mail di `Invia_preventivo` (conversione HTML → PDF con OneDrive), senza bloccare l'e-mail se la conversione fallisce (D-54).
- Ritorno all'utente `u_powerapps` dopo l'indagine con Monitor.
- Registrazione dei solleciti tramite l'API del backend (`POST /pagamenti/{id}/solleciti`, ruolo `sistema_flussi`).
- Colonne mancanti rispetto al dizionario dati v0.6: `edizione.chiusura_vendite`, `preventivo.in_approvazione_dal` e altre (D-04).

---

## 8. Sicurezza e privacy

- Il repository è **pubblico**:
  - niente chiavi, password, stringhe di connessione o e-mail reali;
  - la definizione del connettore contiene l'indirizzo del progetto Supabase ma **nessuna chiave**, perché la chiave sta solo nella connessione, che non viene esportata (D-31, D-56).
- Prima di ogni export della soluzione:
  - variabili e-mail dei flussi al segnaposto `test@example.com`;
  - controllo dei file con le ricerche di e-mail e chiavi descritte nella procedura di commit del team.
- I dati del progetto sono sintetici, ma vanno trattati come dati personali: niente screenshot o PDF di prova con dati di espositori nel repository.
- Il back-office non mostra né esporta contatti dei visitatori.
