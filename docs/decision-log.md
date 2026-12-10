# Decision log – ARCADE Milano (Gruppo 1)

Registro delle decisioni importanti del progetto, come previsto dalle regole del gruppo (sezione 5 e sezione 4, «Contratto dati»).

**Come si usa**

- Ogni decisione ha: **data, decisione, motivo, chi**. In più lo **stato**: Applicata, Proposta, Da concordare, Superata.
- Le decisioni sono raggruppate per area. Ogni area ha un prefisso per gli id (il back-office usa `D-`); chi apre una nuova area sceglie un prefisso e lo aggiunge qui sotto.
- Le *change request* sullo schema dati e sull'API (rinominare o eliminare dopo il congelamento del 30 ottobre) si registrano qui, con l'approvazione dei responsabili di entrambi i percorsi.
- Il file si modifica con una PR, come il resto del repository. Non contiene dati personali né credenziali.

| Area | Prefisso | Responsabile |
|---|---|---|
| Back-office Power Apps | `D-` | Vittorio |
| Database e API | `B-` | Salim |

---

## Back-office Power Apps

## Back-office Power Apps

Decisioni prese durante lo sviluppo del back-office commerciale (task 1.7, 1.8, 2.1, 2.2, 2.3), dell'integrazione con il database Supabase e con i flussi Power Automate (1.9, 2.4, 2.5) e dei lavori chiesti al SAL 2 (PDF del preventivo, restyling di usabilità), dall'11 novembre all'8 dicembre 2026.

### Riepilogo

| ID | Data | Decisione | Stato |
|---|---|---|---|
| D-01 | 11/11 | Stato di stand e pagamenti calcolato nell'app | Applicata |
| D-02 | 11/11 | Codici di stato uguali a quelli delle viste | Applicata |
| D-03 | 11/11 | Chiusura delle vendite calcolata (apertura − 15 giorni) | Applicata (temporanea fino a D-04) |
| D-04 | 11/11 | Change request: colonne mancanti rispetto al dizionario v0.6 | Da concordare |
| D-05 | 11/11 | Regola per il preventivo in approvazione che non scade | Proposta al cliente, non implementata |
| D-06 | 11/11 | Niente connettore personalizzato per leggere le viste | Applicata |
| D-07 | 11/11 | Demo del SAL 2: contratto 2026 firmato prima della chiusura vendite | Applicata (confermata dal cliente l'1/12) |
| D-08 | 12/11 | Id dei preventivi: «massimo + 1» (abbandonato il numero data-ora) | Applicata |
| D-09 | 12/11 | Id dei contratti: `C<anno>-NNNN` | Applicata |
| D-10 | 12/11 | Colonne `NOT NULL` sempre esplicite negli inserimenti | Applicata |
| D-11 | 12/11 | Annullamento manuale delle scritture in caso di errore | Applicata (per la firma: vedi D-32) |
| D-12 | 12/11 | Pagamenti alla firma creati dall'app (piano B) | Superata da D-19 |
| D-13 | 13/11 | Dati di riferimento in collezioni caricate all'avvio | Applicata |
| D-14 | 13/11 | App collegata al database come `postgres` | Di nuovo in uso dall'1/12 (D-46 sospesa) |
| D-15 | 13/11 | Script dei ruoli eseguito; `u_powerapps` richiede `DELETE` | Applicata in parte (manca `DELETE` su `variazione_contratto`) |
| D-16 | 13/11 | Flusso pagamenti v1 (API REST su `public`) non integrabile | Applicata |
| D-17 | 16/11 | Un solo metodo di generazione degli id per ogni tabella | Applicata |
| D-18 | 16/11 | Pagamenti con il contatore del database; `setval` al passaggio | Applicata |
| D-19 | 18/11 | Pagamenti creati dal flusso «Crea pagamenti alla firma» | Applicata (funzionante dal 20/11) |
| D-20 | 18/11 | Flussi generici `db_*` non integrati nel back-office | Applicata |
| D-21 | 18/11 | Tutto il BAD nello stesso ambiente Power Platform | Applicata (1.9 dal 20/11, 2.4 e 2.5 dal 4/12) |
| D-22 | 19/11 | Flussi portati nell'ambiente tramite soluzione, non pacchetto legacy | Applicata (con D-29) |
| D-23 | 19/11 | Approvare uno sconto = inviare il preventivo | Applicata |
| D-24 | 19/11 | Utente corrente letto dalla tabella `utente` (`gblUtente`) | Applicata |
| D-25 | 19/11 | Disponibilità sponsorizzazioni: venduti + impegnati nei preventivi aperti | Applicata |
| D-26 | 19/11 | Doppio controllo delle sponsorizzazioni all'invio | Applicata |
| D-27 | 19/11 | Filtri sul database solo semplici; il resto nell'app | Applicata |
| D-28 | 19/11 | Preventivo aperto letto una volta in `gblPreventivo` | Applicata |
| D-29 | 20/11 | Connettore REST ricreato («ARCADE Supabase REST») in una soluzione propria | Applicata |
| D-30 | 20/11 | Connettore: URL di base `/` e intestazioni dello schema con criteri | Applicata (da riportare nell'ambiente ITS) |
| D-31 | 20/11 | Chiave segreta Supabase dedicata ai flussi, solo nella connessione | Applicata |
| D-32 | 20/11 | `btnFirma` a tre blocchi con `locFirmaOk`; esito letto dalla risposta del flusso | Applicata |
| D-33 | 20/11 | Flusso con «Utenti solo esecuzione» → «Usa questa connessione» | Applicata |
| D-34 | 20/11 | Pool di connessioni Supabase: un utente del database per componente | Da concordare (l'app è tornata su `postgres`) |
| D-35 | 20/11 | Permessi provvisori `gblPuo` fino alla 2.3 | Superata da D-41 |
| D-36 | 20/11 | Commit separati per parti diverse dell'app | Applicata |
| D-37 | 22/11 | `colPagamenti` (tutti) distinta da `colPagContratto` (contratto aperto) | Applicata |
| D-38 | 22/11 | Incassi registrabili anche sui contratti disdetti | Applicata |
| D-39 | 22/11 | Azioni sul contratto solo sui contratti attivi; cambio stand solo con controllo del termine | Applicata |
| D-40 | 22/11 | Disdetta: variazione registrata, saldo annullato solo entro apertura − 90 | Applicata |
| D-41 | 24/11 | Permessi per ruolo: `gblRuolo` e matrice `gblPuo` calcolati in `App.OnStart` | Applicata (una riga da confermare) |
| D-42 | 24/11 | Il permesso avvolge le condizioni esistenti di `DisplayMode` e `Visible` | Applicata |
| D-43 | 24/11 | Blocco con contenitori a tutto schermo invece di `Navigate` in `OnVisible` | Applicata (riquadro su `scrHome`) |
| D-44 | 23/11 | Riscaldamento del connettore all'avvio | Applicata (aggiornata il 28/11) |
| D-45 | 25–26/11 | Restyling di novembre: colori come formule con nome, schermata iniziale `scrHome` | Applicata (ampliata da D-57 e D-58) |
| D-46 | 27/11 | App collegata al database con `u_powerapps` | Sospesa dall'1/12 |
| D-47 | 28/11 | Letture del database con ripetizione | Applicata |
| D-48 | 28/11–2/12 | Niente letture del database nelle proprietà dei controlli | Applicata |
| D-49 | 4/12 | Lo stato del preventivo lo cambia solo l'app; `Invia_preventivo` legge e invia | Applicata |
| D-50 | 4/12 | Indirizzi e-mail dei flussi in variabili all'inizio del flusso | Applicata |
| D-51 | 4/12 | Promemoria e solleciti: finestre di date e controllo sulla tabella `sollecito` | Applicata |
| D-52 | 4/12 | Flussi con le connessioni del proprietario (`embedded`), anche per Office 365 | Applicata |
| D-53 | 4/12 | Rami paralleli e risposta all'app per ogni esito | Applicata |
| D-54 | 4–7/12 | PDF del preventivo con `Print()` su `scrStampaPreventivo` | Applicata |
| D-55 | 4–5/12 | Tutti i flussi nella soluzione unica, un riferimento di connessione per connettore | Applicata |
| D-56 | 5/12 | Definizione del connettore REST versionata con la soluzione | Applicata (da confermare con il BID) |
| D-57 | 7/12 | Regole del restyling di usabilità | Applicata |
| D-58 | 8/12 | Effetti visivi, transizioni e regole dell'8/12 | Applicata |

---

### 11 novembre 2026

#### D-01 – Stato di stand e pagamenti calcolato nell'app
- **Decisione:** lo stato degli stand (`venduto` > `opzionato` > `in_prelazione` > `libero`) e dei pagamenti si calcola nell'app (`btnCalcolaStati`, `scrContratto`) con le stesse regole delle viste `v_stato_stand` e `v_pagamento_stato`.
- **Motivo:** il connettore PostgreSQL di Power Apps non mostra le viste (verificato). Le regole restano identiche a quelle del database, così i numeri tornano con il report Power BI (verificati: 2024 76,5% stand / 66,1% m²; 2025 84,6% / 70,8%).
- **Chi:** Vittorio. **Stato:** Applicata. Se in futuro le viste saranno leggibili (API del BID), si sostituisce solo il calcolo dello stato.

#### D-02 – Codici di stato uguali a quelli delle viste
- **Decisione:** l'app usa i codici con il trattino basso (`in_prelazione`, `in_approvazione`, `da_pagare`, `pagato_in_ritardo`…) e li mostra a video con `Substitute(stato; "_"; " ")`.
- **Motivo:** un solo vocabolario tra database, viste, app e report.
- **Chi:** Vittorio. **Stato:** Applicata.

#### D-03 – Chiusura delle vendite calcolata
- **Decisione:** in `App.Formulas`, `ChiusuraVendite = DateAdd(EdizioneSel.data_inizio; -15; TimeUnit.Days)` (2026: 03/12/2026). Dopo questa data l'app non permette di inviare, approvare o firmare.
- **Motivo:** regola confermata dal cliente (11/11); la colonna `edizione.chiusura_vendite` prevista dal dizionario v0.6 non esiste ancora nel database.
- **Chi:** Vittorio. **Stato:** Applicata, temporanea fino a D-04. L'1/12 il cliente ha confermato che per il 2026 non c'è proroga. Per una proroga si cambierebbe il `-15` nella costante e andrebbe decisa anche la scadenza dei pagamenti di chi firma dopo il 3/12, che il flusso 1.9 fissa a 15 giorni prima dell'apertura. Con la colonna di D-04 la costante diventerà `Coalesce(EdizioneSel.chiusura_vendite; DateAdd(…))`.

#### D-04 – Change request: colonne mancanti
- **Decisione:** chiedere l'aggiunta (solo colonne nuove, ammessa dopo il congelamento) di `edizione.chiusura_vendite`, `preventivo.in_approvazione_dal`, `variazione_contratto.conguaglio_fuori_piattaforma`, `sollecito.registrato_da`, `contatto_stand.verificato_il`.
- **Motivo:** lo script `arcade_supabase_struttura.sql` deriva dal dizionario v0.4; il v0.6 e le risposte del cliente prevedono queste colonne.
- **Chi:** Vittorio → Jean-Patrick. **Stato:** Da concordare. Ogni modifica di una tabella usata dall'app richiede di aggiornarla nel pannello Dati di Power Apps: chi modifica lo schema avvisa prima.

#### D-05 – Preventivo in approvazione che non scade
- **Decisione (proposta):** dopo 3 giorni in approvazione avviso al direttore commerciale; dopo 7 giorni ritorno in bozza e stand liberato. Giorni come parametri (`GiorniAvvisoApprovazione`, `GiorniMaxApprovazione`). Applicazione con il flusso giornaliero `Scadenza_preventivi` (2.4).
- **Motivo:** il cliente ha chiesto una regola, perché i 30 giorni di validità partono dall'invio e un preventivo in approvazione bloccherebbe lo stand senza limite.
- **Chi:** gruppo BAD. **Stato:** Proposta al cliente; **non implementata**, perché richiede `in_approvazione_dal` (D-04). Scritta tra i limiti noti del README.

#### D-06 – Niente connettore personalizzato per leggere le viste
- **Decisione:** l'app non usa un connettore personalizzato verso l'API REST di Supabase per leggere le viste.
- **Motivo:** con la RLS attiva servirebbe la chiave segreta, che salta ogni protezione e finirebbe in un connettore condiviso dagli utenti dell'app; due connessioni da mantenere; il calcolo nell'app (D-01) è già pronto. Il connettore REST lo usano solo i flussi, con la connessione del proprietario (D-31, D-33).
- **Chi:** Vittorio. **Stato:** Applicata.

#### D-07 – Demo del SAL 2 e chiusura delle vendite
- **Decisione:** il SAL 2 si svolge il 4/12 e le vendite 2026 chiudono il 3/12. Il contratto 2026 da mostrare si firma davvero prima della chiusura, dopo la pulizia dei dati di prova; al SAL si mostra già firmato, con un preventivo aperto e il pulsante di firma disattivato.
- **Motivo:** la regola della chiusura vendite è del cliente e non va aggirata; mostrarla bloccata è una dimostrazione che le regole funzionano.
- **Chi:** Vittorio. **Stato:** Applicata, confermata dal cliente l'1/12.

### 12 novembre 2026

#### D-08 – Id dei preventivi: «massimo + 1»
- **Decisione:** `id_preventivo = Coalesce(Max('arcade.preventivo'; id_preventivo); 0) + 1`, calcolato in `btnSalvaBozza`.
- **Motivo:** il connettore PostgreSQL vuole la chiave primaria esplicita negli inserimenti anche per le colonne `IDENTITY`. La prima soluzione (numero data-ora di 15 cifre) è stata abbandonata: con id così lunghi i filtri non ritrovavano i record e la firma duplicava le righe. In caso di salvataggio contemporaneo la chiave primaria rifiuta il doppione e l'utente riprova.
- **Chi:** Vittorio. **Stato:** Applicata.

#### D-09 – Id dei contratti
- **Decisione:** `id_contratto = "C" & anno & "-" & progressivo a 4 cifre`, con progressivo = massimo dell'edizione + 1, calcolato al momento della firma (non in un'etichetta).
- **Motivo:** coerenza con i 198 contratti storici; calcolato all'ultimo momento per leggere il valore più aggiornato; un contratto disdetto non fa riusare il numero.
- **Chi:** Vittorio. **Stato:** Applicata.

#### D-10 – Colonne `NOT NULL` sempre esplicite
- **Decisione:** ogni `Patch` di inserimento passa tutte le colonne `NOT NULL`, anche quelle con un valore predefinito nel database (es. `pagamento.data_dedotta: false; annullato: false`).
- **Motivo:** il connettore PostgreSQL non applica i valori predefiniti del database (errore «Il campo 'annullato' è obbligatorio»).
- **Chi:** Vittorio. **Stato:** Applicata.

#### D-11 – Annullamento manuale in caso di errore
- **Decisione:** salvataggio della bozza e firma scrivono in sequenza (testata, righe, pagamenti) dentro `IfError`; il ramo di errore cancella ciò che è stato scritto e rimette il preventivo allo stato precedente. Nel ramo «tutto bene» e nel ramo «errore» le azioni si separano con `;;`, tra i due rami un solo `;`.
- **Motivo:** il connettore non offre transazioni su più tabelle. Un `;` singolo di troppo aveva trasformato la cancellazione nel risultato predefinito di `IfError`, che girava **senza** errori e cancellava bozze e contratti appena salvati.
- **Chi:** Vittorio. **Stato:** Applicata. Per la firma la struttura è stata cambiata il 20/11 (D-32), perché un errore a metà catena non ferma le azioni successive.

#### D-12 – Pagamenti alla firma creati dall'app (piano B)
- **Decisione:** finché il flusso 1.9 non funziona, `btnFirma` crea acconto (30% arrotondato al centesimo) e saldo (imponibile − acconto) con le regole del cliente, compresa la firma tardiva.
- **Motivo:** permettere di provare la firma senza attendere il flusso.
- **Chi:** Vittorio. **Stato:** Superata da D-19 (piano B tolto da `btnFirma` il 20/11).

### 13 novembre 2026

#### D-13 – Dati di riferimento caricati all'avvio
- **Decisione:** `App.OnStart` carica `colEspositori` e `colEdizioni`; protezione dalla divisione per zero nei contatori; edizione di riserva `gblEdVista` se il menu non è ancora pronto.
- **Motivo:** all'avvio lo Studio calcola tutte le schermate e il connettore a volte risponde «record non trovato» su una tabella; 135 espositori e 3 edizioni cambiano raramente; meno richieste al database.
- **Chi:** Vittorio. **Stato:** Applicata. La schermata iniziale, prima `scrStand`, dal restyling è `scrHome` (D-45). Le letture sono ripetute (D-47).

#### D-14 – Connessione come `postgres`
- **Decisione:** l'app si collega al database con l'utente `postgres` fino al passaggio a un utente con permessi limitati.
- **Motivo:** la RLS è attiva su tutte le 22 tabelle (verificato); `postgres` è il proprietario e non è bloccato.
- **Chi:** Vittorio. **Stato:** sostituita il 27/11 da D-46, **di nuovo in uso dall'1/12** perché D-46 è sospesa. Limite noto: se la password di `postgres` cambia, l'app si ferma finché la connessione non viene aggiornata (successo l'8/12). Chi cambia una password condivisa lo dice prima nel canale.

#### D-15 – Script dei ruoli e permessi di `u_powerapps`
- **Decisione:** lo script `arcade_ruoli_accesso.sql` è stato eseguito (utenti `u_api_backend`, `u_powerapps`, `u_powerbi`, `u_caricamento`, `u_privacy`). All'app servono anche le cancellazioni usate dagli annullamenti (D-11, D-32, D-40).
- **Motivo:** senza `DELETE` una firma o una disdetta fallita lascerebbe dati a metà.
- **Chi:** gruppo BAD → BID. **Stato:** Applicata in parte. Verifica del 27/11: `DELETE` presente su `preventivo`, `riga_preventivo`, `contratto`, `riga_contratto`, `pagamento`; **manca su `variazione_contratto`** (richiesta: `grant delete on arcade.variazione_contratto to arcade_amministrazione;`). Serve quando si riprenderà D-46.

#### D-16 – Flusso pagamenti v1 non integrabile
- **Decisione:** la prima versione del flusso di Matteo non si integra; inviate le correzioni.
- **Motivo:** cercava tabelle `arcade_*` nello schema `public` (inesistenti); usava la chiave publishable, che con la RLS attiva non legge né scrive; mancavano firma tardiva, arrotondamento, formato delle date, risposta `esito`/`messaggio` e risposta in caso di errore.
- **Chi:** Vittorio, Matteo. **Stato:** Applicata.

### 15 novembre 2026

- PR delle task 1.7 e 1.8 unita su `main` (Salim). Nessuna decisione nuova.

### 16 novembre 2026

#### D-17 – Un solo metodo di generazione degli id per tabella
- **Decisione:** in ogni tabella gli id li genera un solo sistema, sempre con lo stesso metodo: `preventivo` e righe → app («massimo + 1»); `contratto` → app (`C<anno>-NNNN`); `pagamento` → flusso 1.9 (contatore del database); `variazione_contratto` → app («massimo + 1», dal 22/11); `sollecito` → flusso `Promemoria_solleciti` (contatore del database, dal 4/12).
- **Motivo:** gli id scritti esplicitamente non fanno avanzare il contatore `IDENTITY`; chi poi usa il contatore riceve numeri già occupati («chiave duplicata»).
- **Chi:** Vittorio. **Stato:** Applicata. Da concordare con il BID se il backend inserirà preventivi o variazioni (servirebbe «massimo + 1» o un `setval` prima).

#### D-18 – Pagamenti con il contatore; `setval` al passaggio
- **Decisione:** il flusso inserisce i pagamenti via API REST senza indicare l'id; al passaggio dal piano B si riallinea una volta il contatore con `setval(pg_get_serial_sequence('arcade.pagamento','id_pagamento'), (select max(id_pagamento) from arcade.pagamento))` (incluso nello script di pulizia dei dati di prova). Il piano B non si rimette come riserva.
- **Motivo:** il piano B aveva inserito pagamenti con id scelti dall'app oltre il contatore.
- **Chi:** Vittorio. **Stato:** Applicata.

### 18 novembre 2026

#### D-19 – Pagamenti creati dal flusso «Crea pagamenti alla firma»
- **Decisione:** la versione del 18/11 del flusso è approvata e sostituisce il piano B. `btnFirma` chiama `Crea_pagamenti_alla_firma.Run(idC; Text(Today(); "yyyy-mm-dd"))`; se l'esito non è «ok» si annullano contratto e righe (niente contratti senza pagamenti).
- **Motivo:** il flusso usa lo schema `arcade`, la regola della firma tardiva, l'arrotondamento al centesimo, le date `yyyy-MM-dd`, `data_dedotta` predefinito (`false`) e una risposta di errore che parte solo se l'inserimento fallisce. Le regole dei pagamenti stanno in un solo posto.
- **Chi:** Matteo (flusso), Vittorio (integrazione). **Stato:** Applicata; funzionante dal 20/11 nell'ambiente Ars Digital; task 1.9 confermato il 3/12. Integrazione: D-29…D-33.

#### D-20 – Flussi generici `db_leggi`, `db_scrivi`, `db_aggiorna`, `db_eliminare` non integrati
- **Decisione:** il back-office continua a usare il connettore PostgreSQL diretto.
- **Motivo:** restituiscono l'input invece del risultato; `db_leggi` e `db_eliminare` non puntano allo schema `arcade`; accettano qualsiasi tabella e filtro con la chiave del connettore (rischio per privacy e ruoli); un filtro vuoto potrebbe cancellare una tabella; romperebbero D-17.
- **Chi:** Vittorio. **Stato:** Applicata. Questi flussi usano ancora il vecchio connettore «SUPABASE REST» nell'ambiente ITS, che quindi non va eliminato.

#### D-21 – Tutto il BAD nello stesso ambiente
- **Decisione:** flussi e app nello stesso ambiente («Ars Digital – Laboratorio Integrato»).
- **Motivo:** un'app chiama solo flussi del suo ambiente; due copie dello stesso flusso divergono; le regole del gruppo vogliono un solo proprietario per file binario.
- **Chi:** gruppo BAD. **Stato:** Applicata per il flusso 1.9 il 20/11 (proprietario principale Vittorio, comproprietario Matteo) e per i flussi 2.4 e 2.5 il 4/12. Nell'ambiente di origine restano i vecchi flussi, spenti.

### 19 novembre 2026

#### D-22 – Flussi portati nell'ambiente tramite soluzione
- **Decisione:** i flussi di Matteo (ambiente predefinito ITS) si portano nell'ambiente del back-office con soluzioni esportate e importate; il connettore personalizzato deve viaggiare in una soluzione, importata per prima.
- **Motivo:** l'import dei pacchetti legacy è disabilitato dall'amministratore; il riferimento di connessione da solo non basta; aggiungere un connettore esistente a una soluzione è permesso solo al proprietario dell'API o all'amministratore dell'ambiente.
- **Chi:** Vittorio, Matteo. **Stato:** Applicata il 20/11, con la soluzione alternativa di D-29. Dal 5/12 tutto sta nella soluzione unica (D-55).

#### D-23 – Approvare uno sconto equivale a inviare il preventivo
- **Decisione:** in `scrApprovazioni`, «Approva» porta il preventivo da `in_approvazione` a `inviato`, con `approvato_da`, `approvato_il`, `inviato_il` e `valido_fino` = oggi + 30; «Rimanda in bozza» lo porta a `bozza` (confermato dal cliente) e libera lo stand.
- **Motivo:** il commerciale aveva già inviato il preventivo, che attendeva solo il via libera; il flusso di invio dell'e-mail parte dallo stesso passaggio (D-49).
- **Chi:** Vittorio. **Stato:** Applicata.

#### D-24 – Utente corrente dalla tabella `utente`
- **Decisione:** `App.OnStart` imposta `gblUtente = LookUp('arcade.utente'; Lower(email) = Lower(User().Email))`, con lettura ripetuta (D-47); serve per `approvato_da`, `deroga_allestimento_da` e per i permessi per ruolo (D-41). Le righe degli utenti si inseriscono dallo SQL Editor e non vanno nel repository.
- **Motivo:** l'app usa una sola connessione, quindi chi può fare cosa lo decide l'app in base al ruolo dell'utente collegato.
- **Chi:** Vittorio. **Stato:** Applicata. Con `u_powerapps` la lettura per colonna di `utente` (`id_utente`, `ruolo`, `email`) è sufficiente (verificato il 27/11).

#### D-25 – Disponibilità delle sponsorizzazioni
- **Decisione:** disponibili = `quantita_disponibile` − venduti nei contratti attivi − impegnati nei preventivi aperti (`in_approvazione` o `inviato` non scaduto), escluso il preventivo in modifica; le bozze non impegnano. Calcolo unico in `btnCaricaImpegni` (`colSponsorOccupati`).
- **Motivo:** due preventivi aperti non devono poter offrire la stessa sponsorizzazione unica (es. Main Stage).
- **Chi:** Vittorio. **Stato:** Applicata.

#### D-26 – Doppio controllo delle sponsorizzazioni all'invio
- **Decisione:** `btnInvia` ricalcola la disponibilità con dati freschi prima di inviare, scritto direttamente nel pulsante.
- **Motivo:** tra l'aggiunta della riga e l'invio un collega può aver inviato la stessa sponsorizzazione. Non si può riusare `btnCaricaImpegni` con `Select`, perché `Select` esegue l'azione solo dopo la fine della formula corrente.
- **Chi:** Vittorio. **Stato:** Applicata.

#### D-27 – Filtri sul database solo semplici
- **Decisione:** nelle richieste al database si usano solo confronti semplici (es. `id_edizione = …`); condizioni su date, `Coalesce` e combinazioni complesse si applicano dopo, sulla collezione, con `RemoveIf`.
- **Motivo:** il filtro `valido_fino >= Today()` mandato al database produceva «AppDataSourceError». Due `Filter` annidati non bastano: Power Apps li unisce e li manda insieme al database.
- **Chi:** Vittorio. **Stato:** Applicata.

#### D-28 – Preventivo aperto letto una volta in `gblPreventivo`
- **Decisione:** `scrPreventivo.OnVisible` carica il preventivo in `gblPreventivo`; le proprietà dei controlli leggono la variabile e non il database. Le collezioni si aggiornano con `RemoveIf` per id e non con `Remove` per record.
- **Motivo:** i `LookUp` sul database nelle proprietà dei controlli girano all'avvio e possono fallire («record non trovato»); `Remove` dava errore quando il record della galleria non coincideva esattamente con quello in collezione.
- **Chi:** Vittorio. **Stato:** Applicata. Generalizzata da D-48.

### 20 novembre 2026

#### D-29 – Connettore REST ricreato in una soluzione propria
- **Decisione:** il connettore del flusso è stato ricreato come «ARCADE Supabase REST» dalla definizione OpenAPI del vecchio «SUPABASE REST», dentro una soluzione dedicata `Arcade_Connettore`; nel flusso le azioni `LeggiContratto`, `LeggiEdizione` e `CreaPagamenti` sono state rifatte con il nuovo connettore e gli stessi nomi. Import in Ars Digital: prima `Arcade_Connettore`, poi `ARCADE_Supabase`.
- **Motivo:** il vecchio connettore non si poteva aggiungere a una soluzione e non risultava di proprietà né di Vittorio né di Matteo. «Cambia riferimento a una connessione» cambia solo la connessione, non il connettore.
- **Chi:** Matteo, Vittorio. **Stato:** Applicata. Gli zip delle soluzioni e il file OpenAPI scaricato non vanno nel repository (per la definizione spacchettata vedi D-56).

#### D-30 – Connettore: URL di base `/` e intestazioni dello schema con criteri
- **Decisione:** URL di base `/` (le operazioni contengono già `/rest/v1/{tabella}`); due criteri «Imposta intestazione HTTP» su tutte le operazioni: `Accept-Profile: arcade` e `Content-Profile: arcade`.
- **Motivo:** con URL di base `/rest/v1` a Supabase arrivava `/rest/v1/rest/v1/<tabella>` (404 «Invalid path specified in request URL»); senza le intestazioni PostgREST cercava le tabelle nello schema `public`. Il file OpenAPI scaricato non contiene i criteri.
- **Chi:** Vittorio. **Stato:** Applicata in Ars Digital; da riportare nel connettore della soluzione `Arcade_Connettore` nell'ambiente ITS.

#### D-31 – Chiave segreta dedicata ai flussi
- **Decisione:** la connessione del connettore usa una chiave segreta Supabase, incollata solo nella finestra della connessione; non va in file, chat, zip o repository. Proposta di tenerne una dedicata ai flussi Power Automate.
- **Motivo:** con la RLS attiva la chiave publishable non vede le righe; la chiave segreta scavalca la RLS e va custodita. Le chiavi segrete nuove sono rifiutate da Supabase quando la richiesta sembra arrivare da un browser (401): il test dell'editor del connettore non è affidabile e si prova dal flusso.
- **Chi:** Vittorio → Jean-Patrick. **Stato:** Applicata.

#### D-32 – `btnFirma` a tre blocchi; esito letto dalla risposta del flusso
- **Decisione:** `btnFirma` usa `locFirmaOk`: (1) contratto, righe e preventivo accettato dentro `IfError`; (2) chiamata al flusso, con l'esito copiato in `locEsitoTesto` e `locEsitoMsg`; (3) `If` finale: se tutto è andato bene notifica e passa a `scrContratto`, altrimenti cancella pagamenti e contratto e riporta il preventivo a «inviato».
- **Motivo:** con un unico `IfError` un errore a metà catena non fermava le azioni successive; in più Power Apps segnalava un errore senza testo sulla chiamata al flusso anche quando il flusso rispondeva «ok».
- **Chi:** Vittorio. **Stato:** Applicata e verificata (firma riuscita; firma con flusso spento annullata senza lasciare dati). Contiene due vecchie versioni commentate, da togliere dopo la consegna.

#### D-33 – «Utenti solo esecuzione» con la connessione fornita
- **Decisione:** nei flussi chiamati dall'app («Crea pagamenti alla firma», `Invia_preventivo`), «Utenti solo esecuzione» → connettore REST → «Usa questa connessione».
- **Motivo:** altrimenti ogni utente dell'app dovrebbe avere una propria connessione con la chiave segreta.
- **Chi:** Vittorio. **Stato:** Applicata.

#### D-34 – Pool di connessioni Supabase: un utente del database per componente
- **Decisione:** app, backend e Power BI si collegano ciascuno con il proprio utente dello script dei ruoli; in più valutare l'aumento della Pool Size, la riduzione del pool del backend o la modalità transaction (porta `6543`, `prepareThreshold=0`). Rimedio temporaneo in sviluppo: chiudere le sessioni `Supavisor` ferme da più di 10 minuti, avvisando il gruppo.
- **Motivo:** il 20/11 l'app ha ricevuto `EMAXCONNSESSION`: il limite di 15 vale per coppia utente + database, e tutti i componenti collegati come `postgres` si contendevano lo stesso pool.
- **Chi:** Vittorio → Jean-Patrick, Salim. **Stato:** Da concordare. L'app ha avuto un pool proprio dal 27/11 all'1/12 (D-46); con il ritorno a `postgres` lo condivide di nuovo.

#### D-35 – Permessi provvisori `gblPuo`
- **Decisione:** `App.OnStart` impostava `gblPuo` con `incassi`, `deroga`, `variazioni`, `approvare` tutti a `true`.
- **Motivo:** permetteva di sviluppare la 2.2 prima dei permessi per ruolo.
- **Chi:** Vittorio. **Stato:** Superata da D-41 (24/11).

#### D-36 – Commit separati
- **Decisione:** parti diverse dell'app (task diverse, integrazione dei flussi, restyling, PDF, documentazione) si committano separatamente, con la procedura di export e spacchettamento della soluzione.
- **Motivo:** toccano parti diverse e hanno dipendenze diverse; chi rivede la PR capisce meglio cosa cambia.
- **Chi:** Vittorio. **Stato:** Applicata (dal 5/12 anche dentro la stessa PR: un commit per parte).

### 22 novembre 2026

#### D-37 – Due collezioni dei pagamenti
- **Decisione:** `colPagamenti` contiene tutti i pagamenti e si usa solo in `scrContratti.OnVisible` e `btnCaricaContratti`; `colPagContratto` contiene i pagamenti del contratto aperto e si usa solo in `scrContratto`. `drpEdizioneContr.OnChange = Select(btnCaricaContratti)`.
- **Motivo:** con la stessa collezione le due schermate si sovrascrivevano a vicenda; senza l'`OnChange` la collezione dei contratti restava quella della prima edizione caricata.
- **Chi:** Vittorio. **Stato:** Applicata.

#### D-38 – Incassi registrabili anche sui contratti disdetti
- **Decisione:** `dpIncasso` e `btnRegistraIncasso` sono visibili con `gblPuo.incassi && !ThisItem.annullato`, senza condizione sullo stato del contratto. «Correggi» non compare sugli acconti storici con data dedotta.
- **Motivo:** dopo una disdetta tardiva il saldo resta dovuto e l'amministrazione deve poterlo registrare.
- **Chi:** Vittorio. **Stato:** Applicata. Miglioria proposta: accettare solo date di incasso tra la data di firma e oggi (oggi c'è solo il motivo scritto sotto il comando).

#### D-39 – Azioni sul contratto solo sui contratti attivi
- **Decisione:** «Concedi deroga», «Registra disdetta» e «Cambia stand» sono visibili solo se il contratto è `attivo`. «Cambia stand» è disattivato oltre apertura − 60 giorni, con il motivo a video; la procedura completa del cambio stand non è sviluppata (dal 7/12 il pulsante mostra l'avviso «non ancora disponibile»).
- **Motivo:** su un contratto disdetto queste azioni non hanno senso; nel 2026 la finestra del cambio stand è chiusa dal 19/10.
- **Chi:** Vittorio. **Stato:** Applicata.

#### D-40 – Disdetta
- **Decisione:** `btnConfermaDisdetta` (dopo un pannello di conferma) inserisce una riga `disdetta` in `variazione_contratto`, porta il contratto a `disdetto` con `disdetto_il`, e annulla il saldo solo se la disdetta arriva entro apertura − 90 giorni. In caso di errore cancella la variazione inserita e rimette il contratto `attivo`.
- **Motivo:** regola del cliente; la variazione resta come traccia.
- **Chi:** Vittorio. **Stato:** Applicata. Con `u_powerapps` l'annullamento della variazione richiede `DELETE` su `variazione_contratto` (D-15).

### 23–27 novembre 2026

#### D-41 – Permessi per ruolo: `gblRuolo` e matrice `gblPuo`
- **Decisione:** `App.OnStart` calcola `gblRuolo = IfError(Coalesce(gblUtente.ruolo; "nessuno"); "nessuno")` e `gblPuo` con: `entrare` (commerciale, direttore commerciale, amministrazione), `preventivi` e `firmare` (commerciale, direttore commerciale), `approvare` (direttore commerciale), `incassi` e `deroga` (amministrazione), `variazioni` (direttore commerciale e amministrazione). È l'unico punto da cambiare se cambiano le regole. I codici dei ruoli sono gli stessi dell'OpenAPI.
- **Motivo:** l'app usa una sola connessione al database (che non sa chi lavora); le regole vengono dal dizionario v0.6 e dalle risposte del cliente (incassi solo all'amministrazione, approvazioni solo al direttore commerciale). Chi non ha un ruolo del back-office (o non è nella tabella `utente`) ottiene `"nessuno"` e tutti i permessi a `false`.
- **Chi:** Vittorio. **Stato:** Applicata e collaudata per ruolo (24–25/11 e di nuovo l'8/12 sull'app pubblicata). **Da confermare dal gruppo:** la riga `variazioni` (disdetta e cambio stand a direttore commerciale e amministrazione) è una proposta.

#### D-42 – Il permesso avvolge le condizioni esistenti
- **Decisione:** le condizioni già presenti (stato, chiusura vendite, scadenze) non si riscrivono: `DisplayMode = If(!gblPuo.x; DisplayMode.Disabled; <formula esistente>)` oppure `Visible = gblPuo.x && <condizione esistente>`.
- **Motivo:** aggiungere i permessi senza rischiare di rompere la logica delle task precedenti; l'amministrazione vede i preventivi in sola lettura, il commerciale vede lo stato dei pagamenti senza i comandi.
- **Chi:** Vittorio. **Stato:** Applicata. L'8/12 lo stesso schema è stato usato per spegnere la scheda «Nuovo preventivo» della home (D-58).

#### D-43 – Blocco con contenitori a tutto schermo
- **Decisione:** chi non è autorizzato vede contenitori opachi a tutto schermo, in cima alla visualizzazione ad albero: `conNonAutorizzato` (`Visible = !gblPuo.entrare`) e `conSoloDirettore` su `scrApprovazioni` (`Visible = !gblPuo.approvare`, con pulsante «Torna agli stand»). Il calcolo degli stati parte solo se `gblPuo.entrare`.
- **Motivo:** Power Apps non permette `Navigate` in `OnVisible` («Esplora non può essere usato qui…») e `App.StartScreen` non legge le variabili di `OnStart`; un riquadro che copre la schermata blocca anche i clic sui controlli sotto.
- **Chi:** Vittorio. **Stato:** Applicata. Dal restyling l'app parte da `scrHome`, e `conNonAutorizzato` sta su `scrHome` (verificato con il ruolo `direzione` nel collaudo dell'8/12).

#### D-44 – Riscaldamento del connettore all'avvio
- **Decisione:** all'inizio di `App.OnStart` si legge un record da ogni tabella usata dall'app (`stand`, `listino`, `preventivo`, `riga_preventivo`, `contratto`, `riga_contratto`, `pagamento`, `variazione_contratto`), ognuna con lettura ripetuta: `IfError(Set(gblSveglia; If(IsBlank(LookUp('arcade.stand'; true)); 0; 1)); Set(gblSveglia; …))`. Poi `colEspositori`, `colEdizioni`, `gblUtente`, `gblRuolo` e `gblPuo`.
- **Motivo:** all'apertura la prima richiesta a una tabella a volte falliva con «The specified item '[arcade].[…]' is not found» e la seconda andava a buon fine; gli errori rossi all'apertura spaventavano senza motivo (i dati erano intatti).
- **Chi:** Vittorio. **Stato:** Applicata il 23/11 con `Refresh`; **aggiornata il 28/11** con le letture ripetute, che sostituiscono il `Refresh` della prima versione.

#### D-45 – Restyling di novembre e schermata iniziale `scrHome`
- **Decisione:** restyling fatto con un server MCP e prompt preparati: solo proprietà di aspetto, colori come formule con nome in `App.Formulas` (`nfColoreSfondo` e simili), stati disattivati riconoscibili, nessuna modifica a eventi, `Items`, `Visible`, `DisplayMode` e nomi dei controlli. Nuova schermata iniziale `scrHome` con quattro schede (Stand, Preventivi, Nuovo preventivo, Contratti) e il pulsante «Listino prezzi».
- **Motivo:** aspetto coerente per il SAL, senza rischiare la logica già collaudata; i colori in un punto solo si cambiano in fretta.
- **Chi:** Vittorio. **Stato:** Applicata, commit fatto. Dopo il SAL 2 è stata ampliata dal restyling di usabilità (D-57, D-58).

#### D-46 – App collegata al database con `u_powerapps`
- **Decisione:** dal 27/11 la connessione PostgreSQL dell'app usa l'utente `u_powerapps.<id progetto>` invece di `postgres`. Procedura: verifica dei permessi con `has_table_privilege` e `has_column_privilege`; modifica della connessione da make.powerapps.com → Connessioni; **Aggiorna** di tutte le tabelle nel pannello Dati; verifica con `pg_stat_activity`.
- **Motivo:** limitare i danni di un errore (l'app non può più fare tutto sul database) e dare all'app un pool di connessioni proprio (D-34).
- **Chi:** Vittorio. **Stato:** **Sospesa dall'1/12.** Con `u_powerapps` una firma ha creato il contratto senza pagamenti e l'app ha poi mostrato ripetutamente «The specified item '[arcade].[contratto]' is not found», anche dopo l'aggiornamento delle tabelle; con `postgres` tutto funziona. Causa probabile, non verificata: metadati della tabella `contratto`, che per `u_powerapps` ha permessi di modifica per colonna. L'8/12, dopo il cambio della password di `postgres`, l'app ha funzionato alcune ore con `u_powerapps` senza errori sulle schermate provate (la firma era spenta per la chiusura delle vendite). Indagine con Monitor dopo la consegna; mancano ancora `DELETE` su `variazione_contratto` (D-15) e, solo se il listino si modifica dall'app, `UPDATE` su `listino`.

### 28 novembre – 2 dicembre 2026

#### D-47 – Letture del database con ripetizione
- **Decisione:** ogni lettura del database (`ClearCollect`, `Set`/`UpdateContext` con `LookUp` o `Filter`) si scrive due volte dentro `IfError(X; X)`. Applicata a `App.OnStart`, agli `OnVisible` di `scrPreventivo`, `scrContratto`, `scrApprovazioni`, `scrPreventivi`, `scrStampaPreventivo` e ai pulsanti `btnCalcolaStati`, `btnInvia`, `btnApprova`, `btnFirma`.
- **Motivo:** alla prima richiesta dopo l'apertura il connettore a volte risponde «item not found»; la seconda lettura di solito riesce. Collaudata senza errori con `postgres`.
- **Chi:** Vittorio. **Stato:** Applicata.

#### D-48 – Niente letture del database nelle proprietà dei controlli
- **Decisione:** `Text`, `Items`, `Default`, `Visible` e `DisplayMode` leggono solo collezioni e variabili, caricate in `OnStart`, `OnVisible` o nei pulsanti nascosti. Niente `Refresh` nei pulsanti di azione. Corretti `btnApprovazioni.Text` (con `gblNumApprovazioni`), `galAppRighe.Items` (con `colAppRighe`), `txtSconto.Default` (da `gblPreventivo`), `galPreventivi.Items` (con `colPreventivi`), `dpIncasso.Visible` e, il 7/12, `lblApprovato.Text`.
- **Motivo:** le proprietà dei controlli si ricalcolano di continuo e un errore lì compare in rosso a ogni apertura.
- **Chi:** Vittorio. **Stato:** Applicata. Limiti noti: restano letture in `btnFirma.DisplayMode`, `galRigheContr.Items` e nella formula con nome `EdizioneSel`.

### 4–5 dicembre 2026 (flussi 2.4 e 2.5, dopo il SAL 2)

#### D-49 – Lo stato del preventivo lo cambia solo l'app
- **Decisione:** `btnInvia` e `btnApprova` cambiano lo stato del preventivo; `Invia_preventivo` legge il preventivo e manda l'e-mail all'espositore, senza scrivere nel database. L'app chiama il flusso solo dopo che il preventivo è davvero `inviato` (in `btnInvia` nel ramo c2, se `gblStato = "inviato"`; in `btnApprova` nel blocco finale). Se l'e-mail fallisce non si torna indietro: il preventivo resta inviato e l'avviso è giallo.
- **Motivo:** le regole su sconto, approvazione, chiusura delle vendite e `ux_preventivo_aperto` restano in un solo posto. La prima versione del flusso portava il preventivo a `inviato` senza controlli, e poteva riportare un preventivo accettato a inviato. È la stessa divisione dei compiti dell'OpenAPI v0.4.
- **Chi:** Vittorio, Matteo. **Stato:** Applicata (flusso collaudato a mano il 4/12; formule inserite il 5/12; con le vendite chiuse i pulsanti non si possono provare dall'app).

#### D-50 – Indirizzi e-mail dei flussi in variabili
- **Decisione:** all'inizio di ogni flusso, variabili `varEmailTest` (se è piena, **tutte** le e-mail vanno lì), `varEmailAmministrazione` (passaggio all'amministrazione) e `varEmailRiepilogo` (riepilogo dei preventivi scaduti). Fino alla consegna `varEmailTest` resta piena con un indirizzo di prova. Prima di esportare la soluzione si mette il segnaposto `test@example.com`, poi si rimette l'indirizzo di prova.
- **Motivo:** i contatti degli espositori sono sintetici e non vanno contattati; la prima versione aveva un destinatario scritto a mano; un solo punto da cambiare per la produzione; nessun indirizzo reale nel repository pubblico.
- **Chi:** Vittorio, Matteo. **Stato:** Applicata. Più avanti le variabili possono diventare variabili d'ambiente della soluzione.

#### D-51 – Promemoria e solleciti con finestre di date
- **Decisione:** `Promemoria_solleciti` (ogni giorno alle 7:30) sceglie i pagamenti con finestre di date (promemoria se la scadenza è entro 7 giorni; sollecito se è scaduto; passaggio all'amministrazione se è scaduto da almeno 16 giorni e ha già un sollecito) e controlla la tabella `sollecito` prima di inviare, registrando ogni invio.
- **Motivo:** con il filtro a data esatta la prima versione inviava doppioni se riavviata e perdeva gli invii se un giorno il flusso non girava; chi firmava in ritardo non riceveva mai il promemoria. Così l'ordine promemoria → sollecito → passaggio è garantito.
- **Chi:** Vittorio, Matteo. **Stato:** Applicata e collaudata (4/12: nessun sollecito doppio).

#### D-52 – Connessioni del proprietario nei flussi
- **Decisione:** tutte le connessioni dei flussi sono del proprietario (`embedded`), anche per Office 365.
- **Motivo:** coerente con D-33: gli utenti dell'app non devono avere connessioni proprie con la chiave segreta. Le e-mail partono da una sola casella; per la produzione conviene una casella condivisa dell'ufficio.
- **Chi:** Vittorio. **Stato:** Applicata. Da decidere per la produzione: casella di invio e indirizzo dell'amministrazione.

#### D-53 – Robustezza dei flussi
- **Decisione:** in `Promemoria_solleciti` promemoria, solleciti e passaggi sono tre rami paralleli indipendenti; dopo la fiera (nessuna edizione attiva) il flusso termina con successo. `Invia_preventivo` è dentro un Ambito e risponde all'app per ogni esito con `{esito; messaggio}`: `ok`, oppure `errore` con il motivo (preventivo non trovato, stato non inviabile, e-mail fallita).
- **Motivo:** nella prima versione una sola e-mail fallita faceva saltare tutti gli invii del giorno, il flusso andava in errore ogni giorno dopo la fiera e l'app restava senza risposta se l'e-mail falliva.
- **Chi:** Vittorio, Matteo. **Stato:** Applicata e collaudata (4/12).

#### D-54 – PDF del preventivo
- **Decisione:** schermata `scrStampaPreventivo` (A4 su bianco) con `Print()` e «Salva come PDF» del browser; comandi nascosti con `scrStampaPreventivo.Printing`; espositore letto con `ShowColumns`; avviso «non valido come offerta» per bozze e preventivi in approvazione; pulsante «PDF» in `scrPreventivo`. Non si usa `PDF()`, ancora sperimentale. Il PDF allegato all'e-mail di `Invia_preventivo` è rimandato a dopo la consegna.
- **Motivo:** richiesta del cliente al SAL 2. La stampa dall'app è stabile e non tocca i flussi appena collaudati; l'allegato richiederebbe di modificare `Invia_preventivo` e un nuovo riferimento di connessione.
- **Chi:** Vittorio. **Stato:** Applicata e collaudata anche dall'app pubblicata (7–8/12). Dall'8/12 il blocco espositore e stand ha altezza fissa.

#### D-55 – Soluzione unica e un riferimento di connessione per connettore
- **Decisione:** app, connettore REST e i quattro flussi (`Crea_pagamenti_alla_firma`, `Invia_preventivo`, `Scadenza_preventivi`, `Promemoria_solleciti`) stanno nella soluzione unica `ARCADE_BackOffice`, con **un solo riferimento di connessione per connettore** (REST, PostgreSQL, Office 365). Per allinearli si cambia la connessione delle azioni scegliendo il riferimento giusto; quello in più si toglie con «Rimuovi dalla soluzione», non «Elimina».
- **Motivo:** due riferimenti per lo stesso connettore bloccano l'import. Il 4/12, per importare i flussi 2.4 e 2.5 in Ars Digital, i riferimenti erano stati creati a mano nella soluzione `Arcade_Riferimenti` (prefisso `arc_`), perché quelli dell'ambiente di origine non si potevano esportare senza portarsi dietro il connettore, che avrebbe sovrascritto quello corretto (D-30). Il 5/12 i flussi sono stati portati nella soluzione unica e riallineati.
- **Chi:** Vittorio. **Stato:** Applicata (PR dei flussi unita su `main` l'8/12).

#### D-56 – Definizione del connettore REST nel repository
- **Decisione:** con il connettore «ARCADE Supabase REST» dentro `ARCADE_BackOffice`, la sua definizione spacchettata (`Connectors/`) si versiona insieme al resto della soluzione. Restano fuori dal repository gli zip e il file OpenAPI scaricato (D-29).
- **Motivo:** la regola del gruppo vuole le soluzioni spacchettate e complete; l'indirizzo del progetto Supabase non è un segreto, mentre la chiave sta solo nella connessione (D-31), che non viene esportata. Controllato prima del commit: la chiave compare solo come tipo di parametro, senza valore.
- **Chi:** Vittorio. **Stato:** Applicata (5/12), da confermare con il BID.

### 7–8 dicembre 2026 (restyling di usabilità chiesto al SAL 2)

#### D-57 – Regole del restyling di usabilità
- **Decisione:** proprietà `Appearance` dei pulsanti moderni ammessa come aspetto; controlli **nuovi** solo informativi o di navigazione (didascalie, motivi dei comandi spenti, pillole di stato, stati vuoti), che leggono solo variabili e collezioni; costanti di tema `nf…` in `App.Formulas` (per la stampa `nfStampa…`); una sola azione primaria per schermata, magenta con testo bianco; a video «Vendite chiuse il 03/12/2026». Rifatte `scrHome`, `scrPreventivo` e `scrStand`; ritocchi rapidi sulle altre schermate. Le uniche modifiche di logica, oltre alle transizioni (D-58): `gblNumApprovazioni` calcolato dopo `colPreventiviAperti` in `btnCalcolaStati`; «Tutti» in `drpStato.Items`; avviso «non ancora disponibile» in `btnCambioStand.OnSelect`; `lblApprovato.Text` da `gblPreventivo`; scheda «Nuovo preventivo» della home spenta senza `gblPuo.preventivi`.
- **Motivo:** al SAL 2 il cliente ha giudicato la grafica poco intuitiva (orientamento, gerarchia, spiegazioni dei comandi spenti, stati vuoti). Le regole limitano le modifiche all'aspetto, per non toccare la logica collaudata; le modifiche di logica correggono errori trovati nell'audit di usabilità.
- **Chi:** Vittorio. **Stato:** Applicata e collaudata per ruolo sull'app pubblicata (8/12).

#### D-58 – Effetti visivi, transizioni e regole dell'8 dicembre
- **Decisione:**
  - transizioni: `Cover` all'andata, `UnCover` sugli «Indietro» con `Navigate`, `Back()` invariato, `Fade` per approva e rimanda; negli `OnSelect` esistenti cambia **solo** il secondo argomento dei `Navigate`; esclusa `btnFirma`;
  - schede della home cliccabili: contenitore a posizionamento libero più pulsante classico trasparente, con il bordo che si accende;
  - pulsanti secondari `Outline`, azioni distruttive `Outline` rosse;
  - pulsanti spenti riconoscibili: `Color`, `BorderColor` (e `BasePaletteColor` se pieni) da `Self.DisplayMode`, con il motivo scritto sotto;
  - menu a discesa e caselle combinate moderni **mai spostati** in contenitori nuovi;
  - indicatore di caricamento (`LoadingSpinner`) con il colore dell'area.
- **Motivo:** orientamento e gerarchia più chiari. Lo spostamento di `drpStatoPrev` in un contenitore gli aveva fatto perdere il valore selezionato e aveva svuotato la galleria; lo stile «Primary» dei pulsanti moderni scurisce il fondo, quindi la primaria va con testo bianco e gli altri pulsanti `Outline`.
- **Chi:** Vittorio. **Stato:** Applicata e collaudata (8/12).

#### D-59 – App di scansione: scrittura diretta su `scansione_stand` (provvisoria)
- **Decisione:** l'app scrive in `arcade.scansione_stand` con il connettore PostgreSQL, con gli stessi campi di `POST /scansioni` (`id_client`, `codice_stand`, `codice_letto`, `momento`). `id_client` rende sicuro ripetere l'invio.
- **Motivo:** `POST /scansioni` risponde ancora 501. La mappatura è pronta per passare all'API.
- **Chi:** Vittorio, Davide. **Stato:** Applicata, provvisoria. Da rivedere con il BID dopo la consegna.

#### D-60 – Contatti in modalità demo con regola prudente
- **Decisione:** il contatto si propone solo per biglietti noti di adulti (fascia 18-24…45+, non ridotto né gratuito). Mai per codici sconosciuti.
- **Motivo:** manca la verifica sul server al ritorno della rete. Così nessun contatto di un minorenne può arrivare all'espositore.
- **Chi:** Vittorio. **Stato:** Applicata per la demo. Soluzione completa: elenco di esclusione dall'API e verifica sul server (`verificato_il`).

#### D-61 – Biglietti dimostrativi 2026
- **Decisione:** quattro biglietti in `arcade.biglietto` con `id_ordine = 'DEMO-2026'` (adulto, ridotto, minorenne con intero, gratuito under 8). Si cancellano dopo la consegna, insieme alle scansioni e ai contatti collegati.
- **Motivo:** nel database non ci sono biglietti 2026: senza di essi non si possono mostrare i casi del contatto.
- **Chi:** Vittorio, con l'OK del BID. **Stato:** Temporanea.

#### D-62 – Informativa `bozza-0.2`
- **Decisione:** nuova riga in `informativa_privacy`, senza modificare `bozza-0.1`. Contiene titolare, dati raccolti, finalità, consenso per espositore, solo maggiorenni, conservazione al 31/12 del secondo anno e diritti.
- **Motivo:** testo più completo per la demo. Il testo definitivo e i dati del titolare li approva il cliente.
- **Chi:** Vittorio. **Stato:** Bozza.

#### D-63 – Visite registrate tramite l'API (sostituisce D-59)
- **Decisione:** l'app di scansione non scrive più nel database: invia le letture a `POST /scansioni` e i contatti a `POST /contatti`. Il server decide stand ammesso (contratto attivo dell'espositore del token), utente (dal token) e `conteggiata`: confronta il momento della lettura con le letture di **tutti** i telefoni allo stesso stand, entro la finestra (30 minuti, `SCANSIONI_FINESTRA`), prima e dopo. Un lock di PostgreSQL per edizione, stand e codice (`pg_advisory_xact_lock`) serve un telefono alla volta; `id_client` resta la chiave dell'invio ripetibile. Ogni lettura ha il suo esito: una scartata non blocca il lotto.
- **Motivo:** con `postgres` un'app modificata poteva scrivere qualsiasi cosa, e il controllo dei 30 minuti vedeva solo le letture del singolo telefono.
- **Chi:** Salim (richiesta), Vittorio. **Stato:** Applicata nella PR; da collaudare con più telefoni (`powerplatform/AppScansione/passaggio-api.md`, sezione 6).

#### D-64 – Accesso con e-mail e password (`POST /accesso`)
- **Decisione:** l'API emette il token firmato (HS256, `JWT_SECRET`) dopo il controllo della password (`utente.password_hash`, bcrypt). Il token contiene `ruolo`, `id_utente` e `id_espositore`; la risposta riporta anche gli stand dei contratti attivi. Il token si accetta in `Authorization: Bearer` o in `X-Arcade-Token` (connettore personalizzato di Power Apps). Durata 24 ore (`JWT_DURATA`): senza rete o con il token scaduto si continua a scansionare, si invia dopo il nuovo accesso.
- **Motivo:** non esisteva un accesso; i token si generavano a mano senza `id_utente`, che serve a `scansione_stand`.
- **Chi:** Vittorio, con il BID. **Stato:** Applicata nella PR. Manca un limite ai tentativi.

#### D-65 – Contatti verificati sul server (sostituisce D-60)
- **Decisione:** il contatto si propone anche per i codici sconosciuti. Il server: scarta e registra un'anomalia senza dati personali se il biglietto è minorile, ridotto o gratuito (anche se l'app lo manda); registra se il biglietto è noto e adulto; tiene «in verifica» (`contatto_stand.stato`, non visibile all'espositore) se è sconosciuto o senza fascia. Ogni 10 minuti (`CONTATTI_VERIFICA_INTERVALLO`) ricollega le letture ai biglietti arrivati e verifica o cancella i contatti in verifica. L'app usa l'elenco completo degli esclusi (`GET …/esclusioni-contatto`) al posto della tabella dei biglietti, limitata a 500 righe.
- **Motivo:** soluzione approvata dal cliente; nessun contatto di un minorenne deve arrivare all'espositore, qualunque cosa faccia l'app.
- **Chi:** Vittorio, con il BID. **Stato:** Applicata nella PR. Migrazione additiva `20261210160000_scansioni_contatti_api.sql`.
---

### Decisioni del cliente recepite nel back-office

- **11/11:** direttore commerciale ruolo distinto; sconto fedeltà 5% anche cambiando stand (prelazione solo sullo stesso stand); preventivo non approvato torna in bozza; chiusura vendite 15 giorni prima dell'apertura come parametro dell'edizione; firma tardiva: acconto e saldo entrambi 15 giorni prima dell'apertura; chi firma dopo il 19/10 non cambia stand e chi firma dopo il 19/09 e disdice deve l'intero importo; Indie Showcase solo P3 dal 2026; promemoria e primo sollecito inviati dalla piattaforma solo per l'edizione in corso; il commerciale vede lo stato dei pagamenti ma gli incassi li registra sempre l'amministrazione.
- **1/12:** nessuna proroga della chiusura delle vendite 2026 (3/12); al SAL 2 si mostra un contratto già firmato.
- **4/12 (SAL 2):** grafica più intuitiva e PDF del preventivo per l'espositore (D-54, D-57, D-58).


## Database e API

### 25 novembre 2026

- Informativa provvisoria `bozza-0.1` inserita il 25/11. Il testo definitivo lo approva il cliente e si inserisce come versione 2, senza modificare la 1, perché i contatti già raccolti richiamano la versione mostrata.
- Issue #31: commento con lo stato reale: `GET /informativa/corrente` provata contro il database, 3 operazioni della scansione ancora in 501.

#### B-01 – DELETE per u_powerapps fino al SAL (risolve D-15)
- **Decisione:** `u_powerapps` può cancellare su `preventivo`, `contratto` e `pagamento` fino al SAL 2. Il back-office passa da `postgres` a `u_powerapps` entro il 2/12. Dopo il SAL si toglie il permesso (`REVOKE DELETE`) e gli annullamenti passano a operazioni atomiche dell'API (`trasformaInContratto`, `registraPagamento`).
- **Motivo:** l'annullamento manuale di una firma fallita (D-11) richiede di cancellare ciò che è stato scritto; senza il permesso lascerebbe dati a metà. Il collegamento come `postgres` aggira ogni protezione (D-14). Rischio accettato: per il SAL `u_powerapps` può cancellare anche contratti storici; l'app usa il permesso solo per gli annullamenti.
- **Chi:** Salim (modello dati), con Vittorio per l'app. **Stato:** Applicata, temporanea. **Scadenza della sostituzione:** entro la presentazione finale dell'11/12.

#### B-02 – Biglietti family: nessun contatto proposto
- **Decisione (proposta):** l'app non propone il contatto a chi ha un biglietto di tipo family (5.321 biglietti nei dati, il 6,8%).
- **Motivo:** un biglietto family vale per adulti e bambini; senza rete l'app non sa chi si presenta allo stand, e i minori vanno tutelati. Costo: gli espositori perdono quei contatti.
- **Chi:** Salim. **Stato:** Proposta; domanda inviata al cliente tramite Vittorio.

#### B-03 – Il filtro per espositore sta nell'API
- **Decisione:** nel database ogni tabella ha una sola regola per riga (`p_arcade_utente`, condizione `true`) per `arcade_utente`, che include `arcade_api`. L'isolamento tra espositori non è nel database: il portale filtra nel codice per `id_espositore` preso dal token, con un test che prova a leggere i dati di un altro. Dopo il SAL si valutano regole per riga su un ruolo dedicato.
- **Motivo:** requisito del brief («gli espositori non vedono i dati dei concorrenti»).
- **Chi:** Salim. **Stato:** Applicata, provvisoria.
