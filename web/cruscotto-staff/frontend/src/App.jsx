
import { useState } from 'react';
import { useAndamento } from './useAndamento';
import { riepilogaPadiglioni } from './riepilogo';
import { formatOra } from './tempo';
import { PERMANENZA_MINUTI } from './api';
import RigaPadiglione from './components/RigaPadiglione';

export default function App() {
  const [token, setToken] = useState(() => {
    try {
      return sessionStorage.getItem('arcade_staff_token') || '';
    } catch {
      return '';
    }
  });

  const [tokenInput, setTokenInput] = useState(token);
  const { dati, errore, caricamento } = useAndamento(token);
  const righe = riepilogaPadiglioni(dati?.serie);

  return (
    <main className="schermo">
      <header className="testata">
        <h1>Affluenza nei padiglioni</h1>
        <p className="aggiornamento">
          Dati aggiornati alle {dati ? formatOra(dati.aggiornato_il) : '—'}
        </p>
      </header>

      <form
        className="connessione"
        onSubmit={(evento) => {
          evento.preventDefault();

          const valore = tokenInput.trim();
          setToken(valore);

          try {
            if (valore) {
              sessionStorage.setItem('arcade_staff_token', valore);
            } else {
              sessionStorage.removeItem('arcade_staff_token');
            }
          } catch {
            // sessionStorage potrebbe essere disabilitato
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
                // Storage non disponibile
              }
            }}
          >
            Disconnetti
          </button>
        )}
      </form>

      {!token && (
        <p className="stato">
          Inserisci un token con ruolo staff o direzione per caricare i dati reali.
        </p>
      )}

      {errore && (
        <p className="avviso" role="alert">
          Aggiornamento non riuscito:{' '}
          {errore.stato === 401
            ? 'token non valido o scaduto. '
            : errore.stato === 403
              ? 'il token non ha il ruolo staff/direzione. '
              : ''}
          {dati
            ? `I numeri sono fermi alle ${formatOra(dati.aggiornato_il)}. `
            : ''}
          Nuovo tentativo tra poco.
        </p>
      )}

      {token && caricamento && !dati ? (
        <p className="stato">Caricamento dei dati...</p>
      ) : token && !dati ? (
        <p className="stato">
          Nessun dato da mostrare. Controlla la connessione con l'API.
        </p>
      ) : token && dati ? (
        <div className="righe">
          {righe.map((r) => (
            <RigaPadiglione key={r.codice} r={r} />
          ))}
        </div>
      ) : null}

      <footer className="piede">
        Le presenze sono stime: i varchi registrano solo gli ingressi,
        e si assume una permanenza di {PERMANENZA_MINUTI} minuti.
        Staff, espositori e fornitori non passano dai varchi.
      </footer>
    </main>
  );
}
