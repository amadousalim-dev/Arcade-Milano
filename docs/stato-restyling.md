# Stato del restyling del back-office

Restyling grafico della canvas app del back-office commerciale, nello stile della schermata
`scrHome` (sfondo scuro, accenti accesi per area, testi ad alto contrasto). Regole di lavoro
in [`CLAUDE.md`](../CLAUDE.md).

Aggiornato al 25/11/2026. Tutte le modifiche sono state applicate nella sessione di Studio:
i sorgenti in `powerplatform/` **non** le contengono ancora e vanno riesportati. La versione
di riferimento è quella di Studio (contiene anche la 2.3, non ancora esportata).

## Costanti di tema (App.Formulas)

Aggiunte in coda ad App.Formulas, sotto il commento "Tema grafico". Le formule preesistenti
(parametri di business, `EdizioneSel`, scadenze) non sono state toccate.

| Costante | Valore | Uso |
|---|---|---|
| `nfColoreSfondo` | `RGBA(18, 19, 31, 1)` | sfondo delle schermate |
| `nfColoreSuperficie` | `RGBA(30, 32, 51, 1)` | riquadri, intestazioni, pannelli, gallerie |
| `nfColoreTesto` | `RGBA(255, 255, 255, 1)` | testo principale |
| `nfColoreTestoSecondario` | `RGBA(201, 204, 224, 1)` | descrizioni, testo secondario, didascalie |
| `nfColoreTestoSuAccento` | `RGBA(18, 19, 31, 1)` | testo sopra un colore acceso (pulsanti, badge) |
| `nfAccentoStand` | `RGBA(0, 229, 255, 1)` | ciano – area Stand |
| `nfAccentoPreventivi` | `RGBA(255, 79, 163, 1)` | magenta – area Preventivi |
| `nfAccentoNuovoPrev` | `RGBA(255, 210, 63, 1)` | giallo – nuovo preventivo, salva bozza |
| `nfAccentoContratti` | `RGBA(61, 220, 132, 1)` | verde – contratti, firma |
| `nfAccentoPrimario` | `= nfAccentoStand` | accento generico dell'app |
| `nfSpessoreBordo` | `2` | bordi di riquadri e pannelli |
| `nfRaggio` | `12` | angoli arrotondati |
| `nfDimTitolo` | `26` | titolo di schermata |
| `nfDimSottotitolo` | `15` | sottotitolo, stato nel titolo |
| `nfDimTitoloRiquadro` | `20` | titoli di riquadro, contatori, totali |
| `nfDimTesto` | `14` | testo corrente |
| `nfStatoLibero` | `RGBA(61, 220, 132, 1)` | stato stand "libero" |
| `nfStatoOpzionato` | `RGBA(255, 210, 63, 1)` | stato stand "opzionato" |
| `nfStatoPrelazione` | `RGBA(100, 181, 246, 1)` | stato stand "in_prelazione" |
| `nfStatoVenduto` | `RGBA(158, 158, 158, 1)` | stato stand "venduto"; grigio neutro (pulsante "Perso") |
| `nfColoreSelezione` | `RGBA(0, 229, 255, 0.15)` | riga selezionata in `galStand` |
| `nfPagNeutro` | `= nfStatoVenduto` | pagamento annullato o da pagare |
| `nfPagScaduto` | `RGBA(255, 82, 82, 1)` | pagamento scaduto |
| `nfPagRitardo` | `RGBA(255, 152, 0, 1)` | pagato in ritardo |
| `nfPagRegolare` | `= nfAccentoContratti` | pagato nei termini |
| `nfColoreErrore` | `RGBA(255, 82, 82, 1)` | avvisi di errore, icona elimina |
| `nfColoreAttenzione` | `RGBA(255, 152, 0, 1)` | avvisi di attenzione |
| `nfColoreOk` | `RGBA(61, 220, 132, 1)` | stato generico ok (pagato, disponibile) |
| `nfColoreNeutro` | `RGBA(158, 158, 158, 1)` | stato generico neutro (disdetto, da pagare) |

`nfColoreOk` e `nfColoreNeutro` hanno lo stesso valore di `nfStatoLibero` / `nfStatoVenduto`
ma sono scritti a parte: le costanti degli stand e dei pagamenti non si riusano per altri
significati.

## Schermate completate

Tutte e otto le schermate hanno lo stile applicato. **Il restyling è completo** (25/11/2026):
non restano colori scritti a mano, salvo i bordi invisibili predefiniti delle etichette
(`BorderColor = RGBA(0, 0, 0, 1)` con spessore 0). In ognuna combo box, menu a tendina e
campi di testo sono rimasti con lo stile predefinito (campi chiari).

### scrHome (nuova)

- Creata da zero: intestazione con titolo e sottotitolo dell'edizione 2026, quattro
  riquadri di navigazione (icona, titolo, descrizione, pulsante "Apri ›").
- Navigazione: Stand → `scrStand`, Preventivi → `scrPreventivi`,
  Nuovo preventivo → `scrStand` (si sceglie lo stand libero da lì),
  Contratti → `scrPreventivi` (si apre il contratto dall'elenco).
  Poi cambiato in Studio (non da questo lavoro): oggi Contratti → `scrContratti`.
- Nessun collegamento ai dati. Tutti i colori e le misure usano le costanti `nf…`.
- `App.StartScreen` cambiato da `scrStand` a `scrHome`.

### scrStand – accento ciano

- Sfondo `nfColoreSfondo`; contatori in alto bianchi, grassetto, `nfDimTitoloRiquadro`.
- Galleria `galStand`: fondo `nfColoreSuperficie`, separatori `nfColoreSfondo`, barra di
  selezione `nfAccentoStand`, riga selezionata `nfColoreSelezione` (logica di
  `TemplateFill` invariata), testi bianchi/grigio chiaro.
- Badge di stato (`Subtitle1`, `lblDetStato`): nei due `Switch` sostituiti solo i colori
  `ColorValue("#…")` con `nfStato…`; testo scuro sopra.
- Pannello `conDettaglio`: fondo `nfColoreSuperficie`, bordo `nfAccentoStand`, angoli `nfRaggio`.
- Pulsanti: "Nuovo Preventivo" giallo, "Apri contratto/preventivo" verde, "Preventivi"
  magenta (`BasePaletteColor`); freccia indietro bianca.
- Verificato: 57 proprietà grafiche, nessuna di logica, `btnCalcolaStati` invariato.

### scrPreventivi – accento magenta

- Schermata e `ScreenContainer1` `nfColoreSfondo`; `HeaderContainer1` e `MainContainer1`
  `nfColoreSuperficie`, angoli `nfRaggio`; bordo magenta solo su `MainContainer1`.
- Galleria `galPreventivi`: fondo `nfColoreSuperficie`, separatori `nfColoreSfondo`, barra
  di selezione magenta, freccia grigio chiaro; numero, stand ed espositore bianchi; importo,
  stato e validità grigio chiaro. `TemplateFill` volutamente non impostato.
- Freccia indietro bianca. `FooterContainer1` (vuoto, non referenziato) eliminato.
  `Image4` lasciata con l'immagine segnaposto.
- Verificato: 26 proprietà grafiche più l'eliminazione del footer, nessuna di logica.

### scrContratto – accento verde

- Sfondo `nfColoreSfondo`; freccia e titolo bianchi (`nfDimTitolo`, grassetto); stato del
  contratto (`lblTitoloContr_1`) verde, `nfDimTitoloRiquadro`.
- `lblContrDati` come riquadro: fondo `nfColoreSuperficie`, bordo verde, padding 16, testo
  `nfDimTesto` (le etichette classiche non hanno angoli arrotondati).
- Importi grigio chiaro `nfDimTesto`; `ContrTotale` bianco, grassetto, `nfDimTitoloRiquadro`.
- Gallerie `galRigheContr` e `galPagamenti`: fondo `nfColoreSuperficie`, separatori
  `nfColoreSfondo`, barra di selezione verde, testi bianchi/grigio chiaro.
- Badge `lblPagStato`: nello `Switch` sostituiti solo i colori con `nfPag…`; testo scuro.
- Ritocchi di allineamento: `galRigheContr.Height` 304 → 260 (le gallerie si
  sovrapponevano), `galPagamenti` X 633 → 630 e Width 709 → 712, `lblPagStato.Width` 130 → 200.
- Verificato: cambiati solo App.Formulas (4 costanti `nfPag…`) e scrContratto.

### scrPreventivo – accento magenta

- Sfondo `nfColoreSfondo`; freccia e titolo bianchi (`nfDimTitolo`, grassetto); stato del
  preventivo magenta, `nfDimSottotitolo`.
- `conTestata`: fondo `nfColoreSuperficie`, bordo magenta, angoli `nfRaggio`; info stand
  bianca; didascalia dello sconto grigio chiaro; avviso sconto con `nfColoreErrore` /
  `nfColoreAttenzione` (logica dell'`If` invariata); messaggio fedeltà verde semibold.
- `conRighe`: fondo `nfColoreSuperficie`, angoli `nfRaggio`; intestazioni di colonna grigio
  chiaro semibold; galleria scura con separatori `nfColoreSfondo`, descrizione e importo
  bianchi, quantità e prezzo grigio chiaro; icona elimina rossa; totali grigio chiaro e
  "Totale" bianco grassetto `nfDimTitoloRiquadro`.
- `conAzioni` `nfColoreSuperficie`. Pulsanti (`BasePaletteColor`, testo
  `nfColoreTestoSuAccento`): Aggiungi riga e Invia magenta, Salva bozza giallo, Firma
  verde, Perso grigio.
- Verificato: cambiati solo App.Formulas (2 costanti di avviso) e scrPreventivo; nessuna
  proprietà di logica; `btnRicalcola` invariato.

### scrListino – accento ciano (25/11/2026)

- Schermata `nfColoreSfondo`; barra in alto `RectQuickActionBar1` `nfColoreSuperficie`;
  titolo `Title2` bianco, grassetto, `nfDimTitolo` (testo "Nome app" lasciato invariato nel
  restyling e cambiato poi nel passaggio di logica, vedi sotto).
- Galleria `galListino`: fondo `nfColoreSuperficie`, bordo `nfAccentoPrimario` spesso
  `nfSpessoreBordo`; separatore `nfColoreSfondo`; barra di selezione `nfAccentoPrimario`.
- Codice, descrizione e prezzo `nfColoreTesto`; tipo e note `nfColoreTestoSecondario`;
  tutte e cinque `nfDimTesto`.
- `drpTipoVoce` con lo stile predefinito. Nessun ritocco di posizione o dimensione.
- Anteprima controllata e salvata in Studio. Lo spazio vuoto a sinistra dei testi della
  galleria (X = 86, larghezza `TemplateWidth − 173`) non si nota: lasciato com'è.
- Insieme: aggiunte ad App.Formulas `nfColoreOk` e `nfColoreNeutro`.
- Verificato sullo stato riscaricato da Studio: cambiate solo 20 proprietà di scrListino
  (tutte nella lista consentita) e 3 righe in coda ad App.Formulas; compilazione senza
  errori (41 avvisi di delega già presenti).

### scrApprovazioni – accento magenta (25/11/2026)

- Schermata e `ScreenContainer2` `nfColoreSfondo`; `LeftContainer1` e `RightContainer1`
  `nfColoreSuperficie`, angoli `nfRaggio`; bordo magenta (`nfSpessoreBordo`) solo su
  `LeftContainer1` (elenco dei preventivi in approvazione).
- Gallerie `galApprovazioni` e `galAppRighe`: fondo `nfColoreSuperficie`, separatori
  `nfColoreSfondo`, barre di selezione magenta, frecce grigio chiaro.
- Titolo, espositore e codice voce `nfColoreTesto`; importi e descrizioni
  `nfColoreTestoSecondario`; testi principali `nfDimTesto`.
- Pulsanti (`BasePaletteColor`, testo `nfColoreTestoSuAccento`, `nfDimTesto`): Approva
  magenta, Rimanda in bozza grigio (`nfColoreNeutro`).
- `conSoloDirettore` `nfColoreSfondo` (opaco, resta l'ultimo figlio della schermata),
  messaggio `nfColoreErrore`, pulsante "Torna agli stand" ciano.
- Lasciati com'erano: `DisabledColor`/`DisabledBorderColor` delle frecce, immagini
  segnaposto `Image3` e `Image5`, bordi invisibili delle etichette.
- Verificato sullo stato riscaricato da Studio: cambiate solo 42 proprietà di
  scrApprovazioni, tutte nella lista consentita; nessun altro file cambiato; compilazione
  senza errori (41 avvisi di delega già presenti).

### scrContratti – accento verde (25/11/2026)

- Era già quasi tutta a tema, ma con l'accento magenta: bordo di `MainContainer1_1` e barra
  di selezione `Rectangle4_1` → `nfAccentoContratti`.
- `lblContrCrediti.Color`: nell'`If` sostituiti solo i colori, `Color.Red` /
  `Color.DarkGreen` → `nfColoreErrore` / `nfColoreOk`.
- `lblCtrImporti.Color`: nell'`If` sostituiti solo i colori, `Color.Red` / `Color.White` →
  `nfColoreErrore` / `nfColoreTesto`.
- `lblContrNumero.Size`, `lblContrCrediti.Size`: `20` → `nfDimTitoloRiquadro` (stesso valore).
- Non toccati: `drpEdizioneContr`, `drpFiltroPag`, `txtCercaContr`, `btnCaricaContratti`
  (resta l'ultimo figlio, nascosto), `galContratti.Items`.
- Verificato sullo stato riscaricato da Studio: cambiate solo 6 proprietà di scrContratti,
  tutte nella lista consentita; compilazione senza errori (41 avvisi di delega già presenti).

### scrPreventivo e scrContratto – ultimi ritocchi (25/11/2026)

- scrPreventivo: `lblDispSponsor.Color`, nell'`If` sostituiti solo i colori (`Color.Red` /
  `Color.DarkGreen` → `nfColoreErrore` / `nfColoreOk`); `lblApprovato.Color` `Color.Green`
  → `nfColoreOk`.
- scrContratto: `lblConsegna.Color`, nell'`If` sostituiti solo i colori (`Color.Red`,
  `Color.Gray`, `Color.DarkGreen` → `nfColoreErrore`, `nfColoreNeutro`, `nfColoreOk`);
  `lblMotivoCambio` `Color.White` → `nfColoreTesto`.
- Pannello di conferma della disdetta: `rtgConfermaDisdetta` fondo `nfColoreSuperficie`
  (opaco), bordo `nfColoreAttenzione` spesso `nfSpessoreBordo`; testo `lblConfDisdetta`
  `nfColoreTesto` (prima scuro, sarebbe stato illeggibile); "Conferma disdetta" rosso
  (`nfColoreErrore`), "Annulla disdetta" grigio (`nfColoreNeutro`), bordi `Color.Black` →
  `nfColoreTestoSuAccento`. Il pannello resta in cima all'albero (ultimi 4 figli).
- Pulsanti (`BasePaletteColor`, testo `nfColoreTestoSuAccento`): `btnDeroga`,
  `btnCambioStand`, `btnRegistraIncasso` verdi (`nfAccentoContratti`); `btnDisdetta` rosso
  (`nfColoreErrore`); `btnCorreggiIncasso` grigio (`nfColoreNeutro`). `DisplayMode` e
  `Visible` invariati; `dpIncasso` con lo stile predefinito.
- Verificato sullo stato riscaricato da Studio: cambiate solo 2 proprietà di scrPreventivo
  e 22 di scrContratto, tutte nella lista consentita; compilazione senza errori (41 avvisi
  di delega già presenti).

## Modifiche di logica fatte a parte (approvate)

### scrListino e scrHome – accesso al listino (25/11/2026)

- **Nuovo pulsante `btnListino`** in scrHome, ultimo figlio di `conHomeHeader` (a destra del
  titolo): `ModernButton`, testo "Listino prezzi", `OnSelect = Navigate(scrListino)`,
  `BasePaletteColor = nfAccentoPrimario`, testo `nfColoreTestoSuAccento`, semibold, 160 × 44,
  `AlignInContainer = Center`, `AccessibleLabel = "Apri il listino prezzi"`. Nessun
  `Visible`/`DisplayMode`: lo vede chiunque entri (chi non è autorizzato è coperto da
  `conNonAutorizzato`). I quattro riquadri non sono cambiati.
- **Nuova freccia `btnIndietroListino`** in scrListino: `Classic/Icon` `Icon.BackArrow`,
  bianca (`nfColoreTesto`), 40 × 40 a X = 13, Y = 12 (centrata nella barra alta 64),
  `OnSelect = Navigate(scrHome)`, `AccessibleLabel = "Torna alla home"`. Studio l'ha messa
  come ultimo figlio della schermata (sopra barra, titolo e galleria): va bene così.
- **Titolo `Title2.Text`**: prima `="Nome app"`, dopo
  `="Listino prezzi · " & EdizioneSel.nome` (la galleria mostra solo l'edizione di
  `EdizioneSel`).
- Lo spazio vuoto a sinistra dei testi della galleria è rimasto com'è.
- Verificato sullo stato riscaricato da Studio: in scrHome solo il nuovo pulsante, in
  scrListino solo la nuova freccia e `Title2.Text`; ordine di `conHomeHeader`:
  `conHomeAccento`, `conHomeTitoli`, `btnListino`. Compilazione senza errori (41 avvisi di
  delega già presenti).

### scrApprovazioni – comandi, titolo e importi (25/11/2026)

- **`btnRimanda.DisplayMode`**: prima `If(!gblPuo.approvare, DisplayMode.Disabled,
  DisplayMode.Edit)`, dopo la stessa formula dentro
  `If(IsBlank(galApprovazioni.Selected), DisplayMode.Disabled, …)`: con l'elenco vuoto il
  pulsante è disattivato.
- **`btnApprova.OnSelect` e `btnRimanda.OnSelect`**: stesso schema di `btnFirma`
  (vedi `CLAUDE.md`). Variabile di esito (`locApprovaOk`, `locRimandaOk`) a `true`
  all'inizio; dentro `IfError` solo il `Patch` seguito da `true`; nel ramo di errore la
  variabile a `false` e il `Notify` di errore; alla fine
  `If(loc…Ok, RemoveIf(colInApprovazione, …); Notify(…); Navigate(scrStand, ScreenTransition.Fade))`.
  Prima `RemoveIf`, `Notify` di successo e `Navigate` venivano eseguiti anche dopo un errore.
  Caso "Il preventivo non è più in approvazione": `locApprovaOk = false`, il preventivo
  viene tolto dall'elenco e si resta sulla schermata. Testi dei `Notify` e campi del
  `Patch` invariati.
- **Intestazione**: `ScreenContainer2` da orizzontale (con a capo) a verticale; nuovo
  `HeaderContainerAppr` (copia di `HeaderContainer1_1` di scrContratti) con
  `btnIndietroAppr` (`Icon.BackArrow`, `Navigate(scrStand)`, `AccessibleLabel = "Torna agli
  stand"`) e `lblTitoloApprovazioni` ("Approvazioni sconti", `Heading1`, `nfDimTitolo`,
  grassetto); nuovo `conApprCorpo` (orizzontale) con dentro `LeftContainer1` e
  `RightContainer1`, spostati con nomi e proprietà invariati. `conSoloDirettore` resta
  l'ultimo figlio della schermata.
- **`Subtitle5_1.Text`**: prima `=ThisItem.importo_eur & " €"`, dopo
  `=Text(ThisItem.importo_eur, "[$-en-US]#,##0.00", "it-IT") & " €"`.
- **Commento in `btnFirma`** (scrPreventivo, dentro la vecchia formula tenuta come riserva):
  "(da sostituire con il flusso di …)" → "(da sostituire con il flusso 1.9)". Nient'altro
  della formula è cambiato.
- **Incidente durante l'applicazione**: la prima versione di `btnApprova.OnSelect` non aveva
  `true` dopo il `Patch` e la compilazione ha dato 2 errori (rami dell'`If` di tipo
  diverso: record e booleano); `compile_canvas` l'ha applicata lo stesso. Corretta subito
  aggiungendo `true` (anche in `btnRimanda`, per uniformità). Stato finale verificato:
  0 errori, 41 avvisi già noti; ordine dei figli corretto (`HeaderContainerAppr`,
  `conApprCorpo`; dentro, `LeftContainer1`, `RightContainer1`).

### scrContratto – colori dallo stato e importi delle righe (25/11/2026)

- **`lblConsegna.Color`**: prima sceglieva il colore da `StartsWith(Self.Text, …)`; dopo usa
  le stesse condizioni del `Text`, nello stesso ordine:
  `With({ saldo: LookUp(colPagContratto, tipo = "saldo") }, If(gblContratto.stato = "disdetto", nfColoreNeutro, !IsBlank(saldo.pagato_il), nfColoreOk, !IsBlank(gblContratto.deroga_allestimento_il), nfColoreOk, nfColoreErrore))`.
  `Text` invariato.
- **`lblTitoloContr_1.Color`**: prima `nfAccentoContratti` fisso; dopo
  `If(gblContratto.stato = "disdetto", nfColoreNeutro, nfColoreOk)` (i contratti hanno solo
  due stati).
- **`galRigheContr`**: `Subtitle2_1` ("Prezzo unitario: …") e `Subtitle2_2` ("Importo: …")
  con `Text(…, "[$-en-US]#,##0.00", "it-IT") & " €"`, come i totali.
- Verificato: cambiate solo queste 4 proprietà; compilazione senza errori (41 avvisi già
  noti).

### Frecce indietro e descrizione in scrHome (25/11/2026)

Navigazione a gerarchia fissa (Home → elenco → dettaglio), senza `Back()` dove la schermata
precedente può essere un dettaglio (scrContratto si apre anche da scrPreventivo dopo la firma).

| Controllo (schermata) | OnSelect prima → dopo | AccessibleLabel prima → dopo |
|---|---|---|
| `btnIndietroPrev` (scrPreventivi) | `Navigate(scrStand)` → `Navigate(scrHome)` | `"1"` → `"Torna alla home"` |
| `btnIndietroCont` (scrContratti) | `Navigate(scrStand)` → `Navigate(scrHome)` | `"1"` → `"Torna alla home"` |
| `btnIndietroContr` (scrContratto) | `Navigate(scrStand)` → `Navigate(scrContratti)` | `"1"` → `"Torna ai contratti"` |

- `lblHomeContrattiDesc.Text` (scrHome): "Apri un contratto dall'elenco dei preventivi
  firmati" → "Elenco dei contratti con pagamenti e crediti aperti".
- Restano come sono: `btnIndietro` di scrPreventivo (`Back()`), `btnIndietroAppr` e
  `btnTornaaStanddaAppr` di scrApprovazioni (`scrStand`).
- Tornando in scrContratti i dati si ricaricano da soli (`OnVisible`: `Refresh`,
  `colPagamenti`, `Select(btnCaricaContratti)`).
- Effetto voluto: chi apre scrPreventivi o scrContratti da scrStand torna alla Home; chi apre
  un contratto da scrStand o dopo la firma torna a scrContratti.
- Verificato: cambiate solo queste 7 proprietà; compilazione senza errori (41 avvisi già
  noti).

### Punti chiusi senza modifiche (25/11/2026)

- **`OnSelect` svuotati in `galStand` e `Gallery1`** (`lblmq`, `lblprezzolistino`,
  `lblRigaDescr`, `Separator2`, vuoti dall'export del task 2.1, commit `2072c79`; prima
  `Select(Parent)`): **non si ripristinano.** Prova in anteprima: cliccando su m² o prezzo in
  `galStand` la riga viene selezionata e il pannello di dettaglio si aggiorna. La selezione
  della riga la fa la galleria anche con `OnSelect` vuoto; `Select(Parent)` serve solo a
  eseguire l'`OnSelect` della galleria, che in `galStand` non fa nulla
  (`galStand.Selected`, lasciato com'è) e in `Gallery1` non c'è. Ripristinarli non
  cambierebbe il comportamento.
- **`NextArrow2`** (icona eliminata da `Gallery1`): non si ricrea.
- **Maggiorazioni nelle righe** (`MAGG-ANGOLO`, `MAGG-PENISOLA`, `MAGG-ISOLA` in
  `galRigheContr` e `Gallery1`): non si mostra la percentuale. Nelle righe la quantità è 1 e
  `prezzo_unitario` = `importo_eur` = importo dell'area × percentuale (così le crea
  `scrPreventivo.OnVisible`, come descrive l'API). Controllato in anteprima: la descrizione
  della riga indica già che è una maggiorazione e l'importo è corretto.

### scrContratti

- **`NextArrow5_1.OnSelect`**: modificata direttamente in Studio (non in questa sessione di
  lavoro) perché in anteprima compariva il banner rosso "Operazione Select su un controllo
  all'interno di un contenitore…" e la ✕ sulla freccia; da `=Select(Parent)` a
  `=Set(gblIdContratto, ThisItem.id_contratto); Navigate(scrContratto)`. Il banner era un
  **errore di stato di Studio** dopo le modifiche inviate dal plugin (le ✕ c'erano anche su
  `galStand` e sono sparite chiudendo e riaprendo l'app, senza cambiare formule). Il
  25/11/2026 la freccia è stata **riportata a `=Select(Parent)`**, come gli altri controlli
  della riga: esegue `galContratti.OnSelect`, quindi il comportamento è lo stesso.
  Verificato: cambiata solo questa proprietà, compilazione senza errori.

### scrStand

- **Correzione di `Subtitle1.Fill`**: tutte le righe della galleria prendevano il colore
  dello stand selezionato. Prima `Switch(galStand.Selected.stato, …)`, dopo
  `Switch(ThisItem.stato, …)`. `lblDetStato` (pannello di dettaglio) usa giustamente
  `galStand.Selected.stato` e non è cambiato.
- **Didascalie dei contatori**: sei etichette `ModernText` a Y = 46, sopra i contatori e
  alla loro stessa X: `lblDidLiberi` "Liberi", `lblDidOpzionati` "Opzionati",
  `lblDidPrelaz` "In prelazione", `lblDidVenduti` "Venduti", `lblDidSatStand`
  "Saturazione stand", `lblDidSatMq` "Saturazione m²". I contatori non sono cambiati.

### scrPreventivi

- **Titolo di schermata**: nuova etichetta `lblTitoloPreventivi` ("Preventivi",
  `nfColoreTesto`, `nfDimTitolo`, grassetto, `Role = Heading1`, `FillPortions = 1`) in
  `HeaderContainer1`, tra la freccia indietro e `drpStatoPrev`.
  `HeaderContainer1.LayoutGap` 400 → 16 per farla stare nella riga. Testo fisso.

### scrContratto

- **Testo di `lblContrListino`**: mostrava l'imponibile di listino con la dicitura
  "Imponibile:", uguale a quella sotto. Prima `="Imponibile: " & Text(gblContratto.imponibile_listino_eur, …)`,
  dopo `="Listino: " & Text(gblContratto.imponibile_listino_eur, …)`.

### scrPreventivo

- **Combo box moderne** (risolve le combo box vuote): `cmbEspositore` e `cmbVoce` passate da
  `Classic/ComboBox` a `ModernCombobox` con gli stessi nomi. Le classiche dentro i
  contenitori AutoLayout mostravano righe vuote anche con le collezioni piene (verificato:
  una copia fuori dal contenitore mostrava il testo).
  `DisplayFields`/`SearchFields` → `ItemDisplayText = ThisItem.ragione_sociale` /
  `ThisItem.descrizione`; tolto `Color: Color.Black` da `cmbEspositore`; `cmbVoce` di nuovo
  `SelectMultiple: false`. Le formule che le usano (`Reset`, `.Selected` in OnVisible,
  `txtQuantita`, `btnAggiungiRiga`, `btnSalvaBozza`) non sono cambiate. Prove in
  anteprima superate.
- **Pulizia della diagnostica**: eliminati i controlli di prova `cmbEspositore_1` e
  `Label1` e le etichette di diagnostica `Label2` e `Label3`.
- **Intestazioni delle righe allineate alle colonne**: `Label7` ("Descrizione | Q.tà |
  Prezzo unitario | Importo") spostata nel nuovo contenitore `conIntestRighe`
  (ManualLayout, alto 32) in cima a `conRighe`, con testo "Descrizione"; aggiunte
  `lblIntQta`, `lblIntPrezzo`, `lblIntImporto`. Colonne della galleria e intestazioni
  usano le stesse posizioni calcolate dalla larghezza (`Parent.TemplateWidth` /
  `Parent.Width` − 462, −446, −346, −206). `Gallery1.TemplateSize` 120 → 60 con testi
  centrati in verticale; `icoElimina` a destra.
- **Altezze in `conRighe`**: `conRighe` Y 98 → 58 e Height 609 → 649; `Container5` e
  `Container6` con `FillPortions: 0` e altezza fissa (64 e 216), così la galleria prende lo
  spazio restante e i totali non vengono tagliati; `Container6` allineato a destra.
- **Didascalie dei totali**: "Listino:", "Sconto (x%):", "Imponibile:", "IVA 22%:" (dalla
  costante `AliquotaIvaStd`), "Totale:", allineate a destra.
- **Didascalia dello sconto**: nuova etichetta `lblDidSconto` ("Sconto sul listino (%)",
  grigio chiaro, semibold, `nfDimTesto`, larga quanto `txtSconto`) subito sopra `txtSconto`.
- La correzione `If(IsEmpty(colEspositori), ClearCollect(colEspositori, …))` all'inizio di
  `scrPreventivo.OnVisible` era già stata inserita in Studio da altri ed è rimasta.

## Inventario del 25/11/2026 (versione di Studio)

| Schermata | Controlli | Usi `nf…` | Stato |
|---|---|---|---|
| scrHome | 32 | 70 | completata |
| scrStand | 40 | 57 | completata |
| scrPreventivi | 17 | 27 | completata |
| scrPreventivo | 42 | 65 | completata (ultimi ritocchi il 25/11) |
| scrContratto | 35 | 63 | completata (ultimi ritocchi il 25/11) |
| scrContratti | 19 | 31 | completata il 25/11 (nuova, 2.2) |
| scrListino | 11 | 20 | completata il 25/11 (nuova, 2.1) |
| scrApprovazioni | 24 | 41 | completata il 25/11 (nuova, 2.1) |

- `App.StartScreen = scrHome`.
- Pulsanti nascosti (`Visible = false`, non si toccano né si spostano): `btnCalcolaStati`
  (scrStand), `btnRicalcola` e `btnCaricaImpegni` (scrPreventivo), `btnCaricaContratti`
  (scrContratti).
- Riquadri che restano opachi e in cima all'albero (verificato: sono gli ultimi figli della
  schermata): `conNonAutorizzato` (scrHome, `nfColoreSfondo`), `conSoloDirettore`
  (scrApprovazioni, `nfColoreSfondo`), `rtgConfermaDisdetta` con `btnAnnullaDisdetta`,
  `btnConfermaDisdetta`, `lblConfDisdetta` (scrContratto, `nfColoreSuperficie`).
- Colori di stato con costanti: `Subtitle1.Fill`, `lblDetStato.Fill`,
  `galStand.TemplateFill` (scrStand), `lblPagStato.Fill`, `lblConsegna.Color`
  (scrContratto), `lblAvvisoSconto.Color`, `lblDispSponsor.Color` (scrPreventivo),
  `lblContrCrediti.Color`, `lblCtrImporti.Color` (scrContratti). Dal 25/11/2026 nessuno usa
  più colori scritti a mano.

## Schermate da fare

In quest'ordine, una alla volta:

1. ~~**scrListino** – solo stile.~~ Fatta il 25/11/2026.
2. ~~**scrApprovazioni** – da rifare tutta; `conSoloDirettore.Fill` → `nfColoreSfondo`.~~
   Fatta il 25/11/2026.
3. ~~**scrContratti** – `lblContrCrediti`, `lblCtrImporti`: solo i valori dei colori.~~
   Fatta il 25/11/2026.
4. ~~**scrPreventivo** – `lblDispSponsor`: solo i valori dei colori.~~ Fatta il 25/11/2026.
5. ~~**scrContratto** – `lblConsegna`: solo i valori dei colori; `rtgConfermaDisdetta.Fill`
   → `nfColoreSuperficie`, opaco.~~ Fatta il 25/11/2026.

Nessuna schermata resta da restilizzare.

## Blocco di logica: stato finale (25/11/2026)

Il blocco di logica è chiuso. Controllo finale sullo stato riscaricato da Studio:
compilazione senza errori (41 avvisi di delega già noti); `conNonAutorizzato`,
`conSoloDirettore` e il pannello della disdetta (`rtgConfermaDisdetta`,
`btnAnnullaDisdetta`, `btnConfermaDisdetta`, `lblConfDisdetta`) opachi e ultimi figli della
loro schermata; `btnCalcolaStati`, `btnRicalcola`, `btnCaricaImpegni`, `btnCaricaContratti`
identici all'inventario iniziale (nascosti, nella stessa posizione).

| Punto | Esito | Dove è descritto |
|---|---|---|
| scrListino irraggiungibile, senza freccia, titolo "Nome app" | fatto | "Modifiche di logica…" → scrListino e scrHome |
| scrApprovazioni: `btnRimanda` con elenco vuoto, navigazione dopo un errore, `Subtitle5_1`, titolo e freccia | fatto | → scrApprovazioni |
| `NextArrow5_1` (scrContratti) | fatto (riportata a `Select(Parent)`) | → scrContratti |
| `lblConsegna` basato su `Self.Text`; colore di `lblTitoloContr_1`; importi di `galRigheContr` | fatto | → scrContratto |
| Frecce indietro di scrPreventivi, scrContratti, scrContratto; descrizione del riquadro Contratti | fatto | → Frecce indietro e descrizione in scrHome |
| `OnSelect` svuotati in `galStand`/`Gallery1`, `NextArrow2` | chiuso senza modifiche: la riga si seleziona già, nessun effetto | → Punti chiusi senza modifiche |
| Percentuale delle maggiorazioni nelle righe | chiuso senza modifiche: la descrizione indica già la maggiorazione e l'importo è corretto | → Punti chiusi senza modifiche |
| Immagini segnaposto `Image3`, `Image5`, `Image4` | chiuso senza modifiche: in anteprima non si vedono | "Problemi e decisioni aperti" |
| `App.OnStart` (`IfError` con due rami uguali) | non si tocca: è voluto (riprova all'avvio) | — |
| **Sottotitolo di scrHome scritto a mano** | **rimandato** (priorità bassa) | sotto |

**Rimandato – sottotitolo di scrHome.** `lblHomeSottotitolo` ha il testo fisso "Edizione
2026 · 18–20 dicembre · 3 padiglioni". Motivo del rinvio: oggi il testo è corretto e va
cambiato solo alla prossima edizione; ricavarlo da `EdizioneSel` richiede di verificare
quali campi ha la tabella `edizione` (data di fine, numero di padiglioni), cosa da fare
insieme alla preparazione dell'edizione successiva.

## Altri passi consigliati

1. **Riesportare la soluzione** in `powerplatform/` e fare il commit: oggi il repository non
   contiene nessuna delle modifiche del restyling.
2. **Etichette per i lettori di schermo**: molti controlli hanno `AccessibleLabel = "1"`
   (es. `txtSconto`, `cmbEspositore`); `cmbVoce` non ce l'ha. Frecce indietro con
   `AccessibleLabel = "1"`: `btnIndietro` (scrPreventivo), `btnIndietroContr_2` (scrStand).
   Già sistemate: `btnIndietroPrev`, `btnIndietroCont`, `btnIndietroContr`,
   `btnIndietroAppr`, `btnIndietroListino` (modello da seguire). Anche `lblContrNumero` e `lblContrCrediti` (scrContratti) hanno
   `Role = Heading1` come il titolo della schermata.
3. **Avvisi dell'App Checker** (prestazioni e delega), fuori dal perimetro del restyling.

## Problemi e decisioni aperti

- **Pulsanti moderni disattivati**: `ModernButton` non ha `DisabledFill` né
  `DisabledColor`; l'aspetto da disattivato è deciso dal tema Fluent a partire da
  `BasePaletteColor`. La regola di `CLAUDE.md` sui comandi disattivati vale solo per i
  controlli classici (icone, etichette, pulsanti classici); per i pulsanti moderni si
  controlla in anteprima.
- **Immagini segnaposto** `Image3`, `Image5` (scrApprovazioni) e `Image4` (scrPreventivi):
  in anteprima non si vedono, restano come sono (deciso).
- **scrContratto**: `OnVisible` carica `colPagamenti`, che `galPagamenti` non usa (legge
  direttamente dalla tabella).
- **Modifica in Studio rilevata a fine sessione** (non da questo lavoro):
  `lblStandInfo.AutoHeight = true` in scrPreventivo. Solo impaginazione, lasciata com'è.
- **Allineamento delle colonne in scrPreventivo**: se la barra di scorrimento della
  galleria sposta di qualche pixel le colonne di destra rispetto alle intestazioni, va
  ritoccato l'offset.
- **App Checker** (solo prestazioni, livello medio): collezioni caricate e mai aggiornate
  (si potrebbero sostituire con formule denominate) e `Patch`/`Collect` dentro `ForAll` in
  `btnFirma` e `btnSalvaBozza`. Avvisi di delega (41 in tutto al 25/11/2026) su
  `App.OnStart`, `btnCalcolaStati`, `btnApprovazioni`, `btnCaricaImpegni`, `btnInvia`,
  `btnFirma`, `btnConfermaDisdetta`. Nessun errore di compilazione.
