import { ETICHETTE_RUOLO, esci as esciSessione, sessioneCorrente } from './sessione.js';
import { useState } from 'react';
import '@fontsource/dm-sans/400.css';
import '@fontsource/dm-sans/500.css';
import '@fontsource/dm-sans/700.css';
import '@fontsource/space-grotesk/500.css';
import '@fontsource/space-grotesk/700.css';
import { useAndamento } from './useAndamento';
import { riepilogaPadiglioni } from './riepilogo';
import { formatOra } from './tempo';
import { PERMANENZA_MINUTI } from './api';
import RigaPadiglione from './components/RigaPadiglione';
import GraficoAffluenza from './components/GraficoAffluenza';

const EDIZIONI = [
  { id: 2024, nome: 'ARCADE Milano 2024', dataInizio: '2024-12-20', dataFine: '2024-12-22' },
  { id: 2025, nome: 'ARCADE Milano 2025', dataInizio: '2025-12-19', dataFine: '2025-12-21' },
  { id: 2026, nome: 'ARCADE Milano 2026', dataInizio: '2026-12-18', dataFine: '2026-12-20' },
];

function oggiRoma() {
  const parti = new Intl.DateTimeFormat('en-CA', {
    timeZone: 'Europe/Rome',
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
  }).formatToParts(new Date());

  const valori = Object.fromEntries(parti.map((p) => [p.type, p.value]));
  return `${valori.year}-${valori.month}-${valori.day}`;
}

function edizionePredefinita() {
  const oggi = oggiRoma();
  const inCorso = EDIZIONI.find((e) => e.dataInizio <= oggi && e.dataFine >= oggi);
  if (inCorso) return inCorso.id;

  const futura = EDIZIONI.find((e) => e.dataInizio > oggi);
  return (futura || EDIZIONI[EDIZIONI.length - 1]).id;
}

export default function App() {
  const [idEdizione, setIdEdizione] = useState(edizionePredefinita);
  const [token, setToken] = useState(() => {
    try {
      return sessionStorage.getItem('arcade_staff_token') || '';
    } catch {
      return '';
    }
  });
  const [tokenInput, setTokenInput] = useState(token);
  const [sessione] = useState(sessioneCorrente);
  const [modalitaStima, setModalitaStima] = useState('ultima');
  const [momentoSelezionato, setMomentoSelezionato] = useState(null);

  const edizione = EDIZIONI.find((e) => e.id === Number(idEdizione)) || EDIZIONI[2];
  const { dati, errore, caricamento, nonIniziata, conclusa, inCorso } =
    useAndamento(edizione, token);

  const righe = riepilogaPadiglioni(dati?.serie, { momento: momentoSelezionato, soloNonZero: conclusa && modalitaStima === 'non-zero' });
  const haSerie = Array.isArray(dati?.serie) && dati.serie.length > 0;

const momentiDisponibili = [...new Set(
  (dati?.serie || [])
    .filter((p) => Number.isFinite(p.presenti_stimati) && p.inizio)
    .map((p) => Date.parse(p.inizio))
    .filter(Number.isFinite)
)].sort((a, b) => a - b);

const indiceMomento = momentoSelezionato === null
  ? momentiDisponibili.length - 1
  : Math.max(0, momentiDisponibili.indexOf(momentoSelezionato));

const tempoVisualizzato = momentiDisponibili[indiceMomento] ?? null;

  const statoEdizione = inCorso
    ? (token ? 'Monitoraggio collegato' : 'Edizione in corso')
    : conclusa
      ? 'Dati storici'
      : 'In attesa dell’evento';

  return (
    <main className="schermo">
      <header className="testata">
        <div>
          <p className="sovratitolo">ARCADE MILANO · STAFF</p>
          <h1>Affluenza nei padiglioni</h1>
          <p className="sottotitolo">Dati separati per edizione e padiglione</p>
        </div>
        <div className="stato-edizione">
          <span className="pallino-stato" />
          {statoEdizione}
        </div>
      </header>

      <section className="pannello-controlli">
        <label htmlFor="edizione">Edizione</label>
        <select
          id="edizione"
          value={idEdizione}
          onChange={(evento) => {
            setIdEdizione(Number(evento.target.value));
            setMomentoSelezionato(null);
          }}
        >
          {EDIZIONI.map((e) => (
            <option key={e.id} value={e.id}>{e.nome}</option>
          ))}
        </select>
        <p className="date-edizione">
          {edizione.dataInizio.split('-').reverse().join('/')} – {edizione.dataFine.split('-').reverse().join('/')}
        </p>
        <p className="aggiornamento">
          {dati ? `Dati aggiornati alle ${formatOra(dati.aggiornato_il)}` : 'In attesa dei dati'}
        </p>
      </section>

      {sessione ? (
        <div className="connessione">
          <span>Accesso come <strong>{ETICHETTE_RUOLO[sessione.ruolo] ?? sessione.ruolo}</strong></span>
          <button
            type="button"
            className="secondario"
            onClick={() => {
              esciSessione();
              window.location.hash = '#/';
            }}
          >
            Esci
          </button>
        </div>
      ) : (
      <form
        className="connessione"
        onSubmit={(evento) => {
          evento.preventDefault();
          const valore = tokenInput.trim();
          setToken(valore);
          try {
            if (valore) sessionStorage.setItem('arcade_staff_token', valore);
            else sessionStorage.removeItem('arcade_staff_token');
          } catch {
            // sessionStorage potrebbe essere disabilitato.
          }
        }}
      >
        <label htmlFor="token-staff">Token di accesso staff</label>
        <input
          id="token-staff"
          type="password"
          autoComplete="off"
          value={tokenInput}
          onChange={(evento) => setTokenInput(evento.target.value)}
          placeholder="Incolla il JWT staff"
        />
        <button type="submit">Collega</button>
        {token && (
          <button
            type="button"
            className="secondario"
            onClick={() => {
              setToken('');
              setTokenInput('');
              try {
                sessionStorage.removeItem('arcade_staff_token');
              } catch {
                // Storage non disponibile.
              }
            }}
          >
            Disconnetti
          </button>
        )}
      </form>
      )}

      {!token && (
        <p className="stato">
          Inserisci un token con ruolo staff o direzione per caricare i dati.
        </p>
      )}

      {nonIniziata && (
        <p className="messaggio">
          Questa edizione non è ancora iniziata. I dati saranno disponibili dal {edizione.dataInizio.split('-').reverse().join('/')} .
        </p>
      )}

      {errore && (
        <p className="avviso" role="alert">
          Lettura non riuscita:{' '}
          {errore.stato === 401
            ? 'token non valido o scaduto.'
            : errore.stato === 403
              ? 'il token non ha il ruolo staff/direzione.'
              : errore.message}
          {dati ? ` I dati visualizzati sono quelli dell'ultima lettura riuscita (${formatOra(dati.aggiornato_il)}).` : ''}
        </p>
      )}

      {token && caricamento && !dati && !nonIniziata && (
        <p className="stato">Caricamento dei dati dell'edizione...</p>
      )}

      {token && !caricamento && !dati && !errore && !nonIniziata && (
        <p className="stato">Non sono ancora disponibili dati per questa edizione.</p>
      )}

      {token && dati && haSerie && (
        <>
          <section className="riepilogo-intestazione">
            <h2>{edizione.nome}</h2>
            <p>{conclusa ? 'Riepilogo dell’edizione conclusa' : 'Situazione dell’edizione selezionata'}</p>
          </section>

          <div className="visualizzazione-controlli">
  <div className="controllo-visualizzazione">
    <label htmlFor="modalita-stima">Visualizzazione stime</label>
    <select
      id="modalita-stima"
      value={modalitaStima}
      onChange={(evento) => setModalitaStima(evento.target.value)}
    >
      <option value="ultima">Ultima rilevazione, inclusi gli zeri</option>
      <option value="non-zero">Ultime stime</option>
    </select>
  </div>
  {momentiDisponibili.length > 0 && (
    <div className="selettore-tempo">
      <label htmlFor="momento-stima">Momento da visualizzare</label>
      <input
        id="momento-stima"
        type="range"
        min="0"
        max={momentiDisponibili.length - 1}
        step="1"
        value={indiceMomento}
        onChange={(evento) => setMomentoSelezionato(momentiDisponibili[Number(evento.target.value)])}
        aria-valuetext={tempoVisualizzato === null ? '' : new Date(tempoVisualizzato).toLocaleString('it-IT')}
      />
      <output>{tempoVisualizzato === null ? '—' : new Date(tempoVisualizzato).toLocaleString('it-IT')}</output>
    </div>
  )}
  <p className="nota">
    {momentoSelezionato === null
      ? 'Visualizzazione dell’ultimo momento disponibile.'
      : `Valori fino al momento selezionato: ${new Date(momentoSelezionato).toLocaleString('it-IT')}`}
  </p>
</div>

          <div className="righe">
            {righe.map((r) => (
              <RigaPadiglione key={r.codice} r={r} conclusa={conclusa} />
            ))}
          </div>

          <GraficoAffluenza serie={dati.serie} momentoSelezionato={momentoSelezionato} onMomentoChange={setMomentoSelezionato} />
        </>
      )}

      <footer className="piede">
        Le presenze sono stime: i varchi registrano gli ingressi e il sistema considera una permanenza di {PERMANENZA_MINUTI} minuti.
        I dati mostrati appartengono esclusivamente all’edizione selezionata.
      </footer>
    </main>
  );
}
