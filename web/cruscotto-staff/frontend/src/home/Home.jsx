import { useState } from 'react';
import './home.css';
import { ETICHETTE_RUOLO, ErroreAccesso, accedi, areePer, esci, sessioneCorrente } from '../sessione.js';

// Gli indirizzi dei prodotti BAD si configurano in .env.local, così nessun link è inventato.
const AREE = [
  { chiave: 'staff', ruolo: 'Staff in fiera', titolo: 'Affluenza in diretta',
    testo: 'Persone nei padiglioni, ingressi e picco stimato, aggiornati ogni minuto.', href: '#/staff', icona: 'polso' },
  { chiave: 'espositore', ruolo: 'Espositori', titolo: 'Il tuo stand',
    testo: 'Visite, confronto con il padiglione e tra edizioni, contatti con consenso.', href: '#/portale', icona: 'stand' },
  { chiave: 'direzione', ruolo: 'Direzione', titolo: 'Report e confronto edizioni',
    testo: 'Report Power BI con i numeri chiave della fiera.', href: import.meta.env.VITE_URL_POWERBI, esterno: true, icona: 'grafico' },
  { chiave: 'commerciale', ruolo: 'Ufficio commerciale', titolo: 'Vendita degli spazi',
    testo: 'Back-office Power Apps: listino, planimetria, preventivi, contratti e pagamenti.', href: import.meta.env.VITE_URL_BACKOFFICE, esterno: true, icona: 'cartella' },
];

const ICONE = {
  polso: <path d="M3 12h4l3-8 4 16 3-8h4" />,
  stand: <path d="M4 10l1.5-5h13L20 10M4 10v9h16v-9M4 10h16M9 19v-5h6v5" />,
  grafico: <path d="M4 20V10M10 20V4M16 20v-7M22 20H2" />,
  cartella: <path d="M3 7h6l2 2h10v10H3zM3 7V5h6l2 2" />,
};
const Icona = ({ nome }) => (
  <svg className="hm-icona" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.7" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">{ICONE[nome]}</svg>
);

function Area({ a }) {
  const attiva = Boolean(a.href);
  const stato = attiva ? 'Disponibile' : 'Da configurare';
  const corpo = (
    <>
      <span className="hm-area-testa">
        <Icona nome={a.icona} />
        <span className={`hm-stato-chip ${attiva ? 'ok' : ''}`}>{stato}</span>
      </span>
      <span className="hm-ruolo">{a.ruolo}</span>
      <span className="hm-titolo">{a.titolo}</span>
      <span className="hm-testo">{a.testo}</span>
      <span className="hm-vai" aria-hidden="true">{attiva ? (a.esterno ? 'Apri ↗' : 'Entra →') : ''}</span>
    </>
  );
  return attiva
    ? <a className="hm-porta" href={a.href} {...(a.esterno ? { target: '_blank', rel: 'noopener noreferrer' } : {})}>{corpo}</a>
    : <div className="hm-porta hm-spenta" aria-disabled="true">{corpo}</div>;
}

function Accesso({ onEntrato }) {
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [errore, setErrore] = useState('');
  const [attesa, setAttesa] = useState(false);

  async function invia(e) {
    e.preventDefault();
    setErrore(''); setAttesa(true);
    try { onEntrato(await accedi(email, password)); }
    catch (x) { setErrore(x instanceof ErroreAccesso ? x.message : 'Accesso non riuscito.'); }
    finally { setAttesa(false); setPassword(''); }
  }

  return (
    <form className="hm-accedi" onSubmit={invia}>
      <h2>Accedi</h2>
      <p className="hm-aiuto">Usa le credenziali del tuo ruolo: vedrai solo le aree che ti spettano.</p>
      <label htmlFor="hm-email">E-mail</label>
      <input id="hm-email" type="email" autoComplete="username" required value={email} onChange={(e) => setEmail(e.target.value)} />
      <label htmlFor="hm-pw">Password</label>
      <input id="hm-pw" type="password" autoComplete="current-password" required value={password} onChange={(e) => setPassword(e.target.value)} />
      <button type="submit" disabled={attesa}>{attesa ? 'Accesso in corso…' : 'Accedi'}</button>
      {attesa && <p className="hm-stato" role="status">Se il servizio era a riposo può servire circa un minuto.</p>}
      {errore && <p className="hm-errore" role="alert">{errore}</p>}
    </form>
  );
}

export default function Home() {
  const [sessione, setSessione] = useState(sessioneCorrente);
  const aree = sessione ? areePer(sessione.ruolo) : [];
  const etichetta = sessione ? (ETICHETTE_RUOLO[sessione.ruolo] ?? sessione.ruolo) : '';

  return (
    <div className="hm-root">
      <header className="hm-top">
        <div className="hm-top-corpo">
          <span className="hm-marchio"><b>A</b> ARCADE Milano</span>
          {sessione && (
            <span className="hm-ident" role="status">
              <span>{etichetta}{sessione.id_espositore ? ` · ${sessione.id_espositore}` : ''}</span>
            </span>
          )}
        </div>
      </header>

      <main className="hm-main">
        <section className="hm-intro">
          <div>
            <p className="hm-eyebrow">Piattaforma di gestione · Edizione 2026</p>
            <h1>ARCADE Milano</h1>
            <p className="hm-sotto">Vendita di spazi e sponsorizzazioni, affluenza in tempo reale e risultati per ogni espositore.</p>
            <dl className="hm-fatti">
              <div><dt>Edizione</dt><dd>18–20 dicembre 2026</dd></div>
            </dl>
          </div>
          {sessione ? (
            <div className="hm-uscita">
              <button type="button" onClick={() => { esci(); setSessione(null); }}>Esci</button>
            </div>
          ) : <Accesso onEntrato={setSessione} />}
        </section>

        {sessione && (
          <section aria-label="Le tue aree">
            <h2 className="hm-sezione">Le tue aree</h2>
            <div className="hm-porte">
              {AREE.filter((a) => aree.includes(a.chiave)).map((a) => <Area key={a.chiave} a={a} />)}
            </div>
            {aree.length === 0 && <p className="hm-aiuto">Questo ruolo non ha aree abilitate in questa piattaforma.</p>}
          </section>
        )}
      </main>

      <footer className="hm-piede">
        <p>ARCADE Milano · Piattaforma di gestione e analisi della fiera · Ars Digital</p>
      </footer>
    </div>
  );
}
