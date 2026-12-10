# App di scansione: passaggio dall'accesso diretto al database all'API

> Sostituisce la scrittura diretta come `postgres` (D-59, provvisoria) con l'API del BID.
> Il lavoro lato server (`api/`, migrazione `20261210160000_scansioni_contatti_api.sql`) è nella stessa PR.
> Questo documento spiega **cosa fare in Studio** e **in che ordine**, con le formule.
> Le formule sono scritte come nei file sorgente (`,` tra gli argomenti, `;` tra le azioni): in Studio in italiano diventano `;` e `;;`.

## 1. Cosa cambia e perché

| Prima (D-59) | Dopo | Perché |
|---|---|---|
| L'app scrive in `scansione_stand` e `contatto_stand` come `postgres` | L'app chiama `POST /scansioni` e `POST /contatti` | Con `postgres` chi modifica l'app può scrivere qualsiasi cosa: stand altrui, utenti inventati, visite sempre «conteggiate» |
| `conteggiata` la decide il telefono, guardando **solo le sue** letture | La decide il **server**, guardando le letture di **tutti** i telefoni, con un blocco per biglietto e stand | Con più telefoni allo stesso stand la stessa visita veniva contata più volte |
| L'utente si riconosce da `User().Email` leggendo `arcade.utente` | Accesso con e-mail e password (`POST /accesso`), che restituisce token, utente, espositore e stand | Il token è firmato: l'app non può cambiarlo |
| Biglietti letti dalla tabella (`colAmmessi`, **massimo 500 righe**, troncate senza errore) | Elenco degli esclusi da `GET …/esclusioni-contatto` (completo, senza limite) | Con 78.000 biglietti veri, 500 righe = quasi tutti gli adulti senza contatto |
| Contatti in modalità demo (D-60): mai per codici sconosciuti | Contatto proposto anche per codici sconosciuti; il server lo tiene **«in verifica»** finché il biglietto non è noto, poi lo verifica o lo cancella | È la soluzione approvata dal cliente; nessun contatto di un minorenne arriva all'espositore |
| Nessuna verifica dei contatti sul server | Il server scarta i contatti di biglietti minorili, ridotti o gratuiti, anche se l'app li manda | Un'app modificata non può aggirare la regola |

**Cosa non cambia:** la coda sul telefono (`SaveData`), l'invio ogni 60 secondi, l'`id_client` che rende ripetibile l'invio, lo scanner, le schermate, l'aspetto. Il controllo locale dei 30 minuti resta solo come **avviso immediato** all'operatore («Già contata»): il valore vero è quello del server.

## 2. Ordine dei lavori (il congelamento è superato: serve l'OK del gruppo)

| # | Chi | Cosa | Verifica |
|---|---|---|---|
| 1 | BID | Applicare la migrazione `database/supabase/migrations/20261210160000_scansioni_contatti_api.sql` (SQL Editor o `supabase db push`) | `\d arcade.contatto_stand` mostra `id_client`, `stato` |
| 2 | BID | Pubblicare l'API (Dockerfile) con `DB_URL`, `DB_USER`, `DB_PASSWORD`, `JWT_SECRET` (sezione 5) | `POST /v1/accesso` con password sbagliata risponde 401 |
| 3 | BID | Impostare la password degli account espositore (sezione 5.2) | `POST /v1/accesso` con la password giusta risponde 200 con `stand` |
| 4 | BAD | Svuotare la coda di **tutti** i telefoni di prova (Invia ora, coda vuota) | `scrCoda` vuota |
| 5 | BAD | Connettore personalizzato da `connettore/arcade-api-scansione.swagger.json` (sezione 3) | Test del connettore: `Accedi` risponde 200 |
| 6 | BAD | Formule in Studio (sezione 4), poi togliere le tabelle PostgreSQL dall'app | Pannello errori vuoto |
| 7 | BAD | Pubblicare, reinstallare Power Apps sui telefoni **a coda vuota** | Riga di stato di `scrAvvio` con «API» |
| 8 | Tutti | Collaudo con più telefoni (sezione 6) | Tutte le righe della tabella «OK» |
| 9 | BAD | Togliere la condivisione della connessione PostgreSQL agli account espositore (make.powerapps.com → Connessioni → la connessione → Condividi) | Gli espositori non hanno più accesso diretto al database |

**Come tornare indietro:** la migrazione è solo additiva, quindi la versione dell'app di ieri continua a funzionare. In Studio → Dettagli → Versioni → ripristinare «consegna» e ripubblicare.

## 3. Connettore personalizzato

1. make.powerapps.com, ambiente **ITS ICT Piemonte (default)** → Dati → Connettori personalizzati → Nuovo → **Importa un file OpenAPI** → `powerplatform/AppScansione/connettore/arcade-api-scansione.swagger.json`. Nome: `ARCADE API Scansione`.
2. Generale → **Host**: l'indirizzo pubblicato dell'API, senza `https://` (es. `arcade-api.onrender.com`); URL di base `/v1`.
3. Sicurezza → **Nessuna autenticazione**. Il token si passa a ogni chiamata nell'intestazione `X-Arcade-Token`, perché arriva da `Accedi` e cambia per ogni utente. L'API lo accetta lì oltre che in `Authorization`.
4. Crea connettore → Test → nuova connessione → `Accedi` con un account espositore di prova.
5. In Studio: Dati → Aggiungi dati → `ARCADE API Scansione`. Nelle formule si chiama `ARCADEAPIScansione` (controllare il nome che dà Studio).

Nel file non ci sono indirizzi veri né chiavi: si può versionare.

## 4. Formule

### 4.1 `scrAvvio`: accesso

Nuovi controlli in `conAvvioRoot`, sopra `ddStand`, visibili con `varMostraAccesso`:
- `txtAccessoEmail` (casella classica, `Default = ""`, `HintText = "E-mail"`);
- `txtAccessoPassword` (`Mode = TextMode.Password`, `Default = ""`);
- `btnAccedi` (primaria magenta, alta 48, testo «Accedi»).

`btnAccedi.OnSelect`:
```
If(
    !Connection.Connected,
    Notify("Per accedere serve la rete", NotificationType.Warning),
    Set(varAccesso, Blank());
    IfError(
        Set(varAccesso, ARCADEAPIScansione.Accedi({email: Lower(Trim(txtAccessoEmail.Text)), password: txtAccessoPassword.Text})),
        Notify("Accesso non riuscito: controlla e-mail e password", NotificationType.Error)
    );
    Reset(txtAccessoPassword);
    If(
        !IsBlank(varAccesso.token),
        If(
            varAccesso.ruolo <> "espositore",
            Notify("L'app è riservata al personale degli espositori", NotificationType.Error),
            // Token e identità restano sul telefono: senza rete si continua a scansionare
            ClearCollect(colUtenteSalvato, {
                token: varAccesso.token,
                scade_il: varAccesso.scade_il,
                id_utente: varAccesso.id_utente,
                id_espositore: varAccesso.id_espositore,
                id_edizione: varAccesso.id_edizione,
                email: Lower(Trim(txtAccessoEmail.Text))
            });
            IfError(SaveData(colUtenteSalvato, "arcade_utente"), Notify("Attenzione: accesso NON salvato sul telefono", NotificationType.Error));
            // Gli stand li decide il server: solo contratti attivi dell'edizione in corso
            ClearCollect(colStand, ForAll(varAccesso.stand, {codice_stand: ThisRecord.Value}));
            IfError(SaveData(colStand, "arcade_stand_contratti"), false);
            // Si rileggono esclusioni e informativa con il token nuovo
            Set(varDbLetto, false);
            Select(btnCaricaDati)
        )
    )
)
```

### 4.2 `scrAvvio.OnVisible`

Restano uguali la parte «Impostazioni» e il caricamento dal telefono (`LoadData` una volta per sessione), con due cambi nel blocco `If(!varDatiCaricati, …)`:
- `Clear(colAmmessi); Clear(colNoti);` → `Clear(colEsclusi);`
- `LoadData(colAmmessi, …); LoadData(colNoti, …);` → `LoadData(colEsclusi, "arcade_biglietti_esclusi", true);`

**Le due letture dal database (blocchi «1) Utente» e «2) Stand, biglietti esclusi, informativa») si tolgono** e si sostituiscono con:
```
// Identità dall'ultimo accesso salvato: si scansiona anche senza rete e con il token scaduto
Set(varIdUtente, If(IsEmpty(colUtenteSalvato), Blank(), First(colUtenteSalvato).id_utente));
Set(varIdEspositore, If(IsEmpty(colUtenteSalvato), Blank(), First(colUtenteSalvato).id_espositore));
Set(varEdizione, Coalesce(First(colUtenteSalvato).id_edizione, 2026));
// Il token serve solo per inviare: se è scaduto si chiede di accedere di nuovo
Set(varToken, If(!IsEmpty(colUtenteSalvato) && First(colUtenteSalvato).scade_il > Now(), First(colUtenteSalvato).token, Blank()));
Set(varMostraAccesso, IsBlank(varToken));
If(!varDbLetto && Connection.Connected && !IsBlank(varToken), Select(btnCaricaDati))
```
(Nota: `Select` deve essere l'ultima azione, regola 9.1.)

Nuovo pulsante nascosto `btnCaricaDati` (`Visible = false`), stessa idea delle letture sicure: si legge in una variabile temporanea e si copia solo se la lettura riesce.
```
Set(varErroreLettura, false);
// Biglietti per cui non proporre il contatto: elenco completo dall'API, senza il limite delle 500 righe
Set(varTmpEsclusioni, Blank());
IfError(
    Set(varTmpEsclusioni, ARCADEAPIScansione.LeggiEsclusioni(varToken, varEdizione)),
    Set(varTmpEsclusioni, ARCADEAPIScansione.LeggiEsclusioni(varToken, varEdizione))
);
If(
    !IsBlank(varTmpEsclusioni.aggiornato_il),
    ClearCollect(colEsclusi, ForAll(varTmpEsclusioni.codici, {codice: ThisRecord.Value}));
    IfError(SaveData(colEsclusi, "arcade_biglietti_esclusi"), false),
    Set(varErroreLettura, true)
);
// Informativa in vigore
Set(varTmpInformativa, Blank());
IfError(
    Set(varTmpInformativa, ARCADEAPIScansione.LeggiInformativa(varToken)),
    Set(varTmpInformativa, ARCADEAPIScansione.LeggiInformativa(varToken))
);
If(
    !IsBlank(varTmpInformativa.id_informativa),
    ClearCollect(colInformativa, {
        id_informativa: varTmpInformativa.id_informativa,
        versione: varTmpInformativa.versione,
        testo: varTmpInformativa.testo,
        in_vigore_dal: varTmpInformativa.in_vigore_dal
    });
    IfError(SaveData(colInformativa, "arcade_informativa"), false),
    Set(varErroreLettura, true)
);
Set(varDbLetto, !varErroreLettura)
```

Riga di stato (`lblAvvioDettaglio`): `"Biglietti con contatto: " & CountRows(colAmmessi)` → `"Codici esclusi dal contatto: " & CountRows(colEsclusi) & "  ·  API"`. Testo del motivo (riga 436) e `btnInizia_1.DisplayMode`: invariati (usano `varIdUtente`).

### 4.3 `btnRegistraCodice` (solo la parte del contatto)

Nel `With`, al posto di `ammesso` e `noto`:
```
// escluso = biglietto noto di un minore, ridotto o gratuito (elenco dell'API)
escluso: cod in colEsclusi.codice,
```
e:
```
Set(varContattoPossibile, !doppia && !escluso && !IsBlank(varIdEspositore) && !IsEmpty(colInformativa));
Set(
    varMotivoContatto,
    If(
        varContattoPossibile || doppia, "",
        escluso, "Contatto non proposto: minorenne, ridotto o gratuito",
        "Contatto non proposto: manca l'informativa o l'espositore"
    )
);
```
Il resto (`doppia`, `Collect` in `colScansioni`, `SaveData`, `Notify`) **non cambia**. Per un codice sconosciuto il contatto ora si propone: il server lo terrà «in verifica».

### 4.4 `btnSalvaContatto` (`scrContatto`)

Nel record del `Collect` si aggiunge una riga, così l'invio del contatto è ripetibile:
```
id_client: Text(GUID()),
```

### 4.5 `btnInvia` (sostituisce i due `ForAll` con `Patch`)

```
If(
    !Connection.Connected,
    Notify("Nessuna rete: i dati restano sul telefono e partiranno al ritorno della connessione", NotificationType.Warning),
    IsBlank(varToken),
    Set(varMostraAccesso, true);
    Notify("Accesso scaduto: accedi di nuovo per inviare. Le letture restano sul telefono.", NotificationType.Warning),
    Set(varInvioInCorso, true);
    Set(varErroreInvio, "");
    // ===== 1) Scansioni → POST /scansioni, a lotti di 200 =====
    ClearCollect(colDaInviare, FirstN(Filter(colScansioni, !inviata), 200));
    If(
        !IsEmpty(colDaInviare),
        Set(varRispScan, Blank());
        IfError(
            Set(varRispScan, ARCADEAPIScansione.InviaScansioni(varToken, {
                scansioni: ForAll(colDaInviare, {id_client: id_client, codice_stand: codice_stand, codice_letto: codice_letto, momento: momento})
            })),
            Set(varErroreInvio, FirstError.Message)
        );
        // Ogni esito (registrata, duplicata, scartata) vuol dire che il server ha ricevuto la lettura.
        // «conteggiata» la decide il server: si copia sul telefono.
        ForAll(
            varRispScan.esiti As e,
            UpdateIf(colScansioni, id_client = e.id_client, {inviata: true, conteggiata: Coalesce(e.conteggiata, false)})
        );
        If(
            CountRows(Filter(varRispScan.esiti, stato = "scartata")) > 0,
            Notify(CountRows(Filter(varRispScan.esiti, stato = "scartata")) & " letture rifiutate dal server (stand non autorizzato o orario del telefono sbagliato)", NotificationType.Warning)
        )
    );
    // ===== 2) Contatti → POST /contatti (solo se la loro scansione è già arrivata) =====
    ClearCollect(colContattiDaInviare, FirstN(Filter(colContatti, id_scansione in Filter(colScansioni, inviata).id_scansione), 100));
    If(
        !IsEmpty(colContattiDaInviare) && IsBlank(varErroreInvio),
        Set(varRispCont, Blank());
        IfError(
            Set(varRispCont, ARCADEAPIScansione.InviaContatti(varToken, {
                contatti: ForAll(colContattiDaInviare As c, {
                    id_client: c.id_client,
                    id_client_scansione: LookUp(colScansioni, id_scansione = c.id_scansione).id_client,
                    codice_stand: c.codice_stand,
                    email: c.email,
                    fascia_eta: c.fascia_eta,
                    consenso_marketing: true,
                    maggiorenne_dichiarato: true,
                    id_informativa: c.id_informativa,
                    momento: c.momento
                })
            })),
            Set(varErroreInvio, FirstError.Message)
        );
        // Escono dal telefono tutti i contatti con un esito, anche quelli scartati (un contatto di un minore
        // non deve restare da nessuna parte). Resta solo chi aspetta la sua scansione.
        RemoveIf(colContatti, id_client in Filter(varRispCont.esiti, Coalesce(motivo, "") <> "SCANSIONE_NON_TROVATA").id_client)
    );
    // Token scaduto o revocato: si chiede di accedere di nuovo, la coda resta
    If(
        "401" in varErroreInvio || "403" in varErroreInvio,
        Set(varToken, Blank());
        Set(varMostraAccesso, true);
        Notify("Accesso da rinnovare: le letture restano sul telefono", NotificationType.Warning),
        !IsBlank(varErroreInvio),
        Notify("Invio non riuscito, si riprova tra un minuto", NotificationType.Warning)
    );
    // Le scansioni inviate restano solo per l'avviso dei 30 minuti (come prima)
    RemoveIf(
        colScansioni,
        inviata && DateDiff(momento, Now(), TimeUnit.Minutes) >= varFinestraMin &&
        !(id_scansione in colContatti.id_scansione)
    );
    IfError(SaveData(colScansioni, "arcade_scansioni"), Notify("Attenzione: scansione NON salvata sul telefono", NotificationType.Error));
    IfError(SaveData(colContatti, "arcade_contatti"), false);
    If(!IsEmpty(colDaInviare) || !IsEmpty(colContattiDaInviare), Set(varUltimoInvio, Now()));
    Set(varInvioInCorso, false)
)
```

Il timer `tmrInvioAutomatico` non cambia: con più di 200 letture in coda, ne invia 200 al minuto.

### 4.6 Tabelle PostgreSQL da togliere dall'app

Dopo che il pannello errori è vuoto: Dati → togliere `arcade.utente`, `arcade.contratto`, `arcade.biglietto`, `arcade.informativa_privacy`, `arcade.scansione_stand`, `arcade.contatto_stand`, `arcade.stand`. Se un errore indica una di queste tabelle, una formula vecchia è rimasta: cercarla prima di toglierla.

## 5. Per il BID

### 5.1 Variabili d'ambiente dell'API

| Variabile | Valore |
|---|---|
| `DB_URL` | `jdbc:postgresql://<pooler>:5432/postgres` |
| `DB_USER` | `u_api_backend.<id progetto>` (non `postgres`) |
| `DB_PASSWORD`, `JWT_SECRET` | in privato, mai nel repository |
| `DB_POOL_MAX` | 8 (predefinito): resta sotto le 15 connessioni del pooler |
| `SCANSIONI_FINESTRA` | `PT30M` (la finestra dei 30 minuti, modificabile) |
| `JWT_DURATA` | `PT24H` (dopo, l'app chiede di accedere di nuovo; le letture restano sul telefono) |
| `CONTATTI_VERIFICA_INTERVALLO` | `PT10M` (ogni quanto si verificano i contatti «in verifica») |

### 5.2 Password degli account espositore

Dallo SQL Editor (password scelta e comunicata **in privato**):
```sql
update arcade.utente
set password_hash = extensions.crypt('<password>', extensions.gen_salt('bf', 10))
where email = '<e-mail>' and ruolo = 'espositore'
returning id_utente, ruolo, id_espositore;
```
Su Supabase `pgcrypto` è nello schema `extensions`.

## 6. Collaudo con più telefoni

Servono almeno **due telefoni** con due account espositore dello **stesso** espositore (es. ESP019) e un terzo account di un altro espositore.

| # | Prova | Atteso |
|---|---|---|
| 1 | Telefono A e B leggono T26900001 a pochi secondi di distanza | Tutti e due mostrano «Visita registrata» (l'avviso sul telefono vede solo le proprie letture); dopo l'invio, **nel database una sola riga con `conteggiata = true`** (query sotto) e in `scrCoda` una delle due risulta non contata |
| 2 | A in modalità aereo legge T26900001; B online lo legge 5 minuti dopo; A torna online | Una sola visita contata |
| 3 | A legge 20 codici di fila in modalità aereo, poi rete | 20 righe, nessun doppione; coda vuota |
| 4 | Invio interrotto (rete tolta durante «Invia ora»), poi rete | Nessun doppione |
| 5 | T26900003 (minorenne con intero) | Contatto non proposto |
| 6 | T26000001 (sconosciuto): contatto con `demo@example.com` | Esito «in verifica»: non compare nel portale |
| 7 | Account dell'altro espositore | Vede solo il suo stand |
| 8 | Password sbagliata | «Accesso non riuscito» |

```sql
select codice_letto, codice_stand, count(*) as letture,
       count(*) filter (where conteggiata) as contate
from arcade.scansione_stand
where id_edizione = 2026 and ricevuta_il > now() - interval '1 hour'
group by 1, 2 order by 1, 2;
```
`contate` deve essere 1 per ogni biglietto e stand entro 30 minuti.

## 7. Limiti noti

- **Orologio del telefono:** la finestra dei 30 minuti usa il momento della lettura sul telefono. Il server rifiuta orari oltre 5 minuti nel futuro o più vecchi di 7 giorni, ma dentro questi limiti un'app modificata potrebbe spostare l'orario delle sue letture.
- **`POST /accesso`** non ha ancora un limite ai tentativi: da aggiungere prima dell'uso reale (es. sul proxy o con un contatore per e-mail).
- **Biglietti noti senza fascia d'età:** il contatto resta «in verifica» finché la fascia non arriva.
- **Portale dell'espositore:** deve mostrare solo i contatti con `stato = 'registrato'` (la vista `v_contatti_stand_conteggio` è già aggiornata).
- **`scrCoda`:** non mostra il motivo delle letture scartate.
