const BASE = (import.meta.env.VITE_API_BASE_URL || '/api/v1').replace(/\/$/, '');

export const PERMANENZA_MINUTI = Number(import.meta.env.VITE_PERMANENZA_MINUTI || 120);
export const REFRESH_MS = Number(import.meta.env.VITE_REFRESH_MS || 60000);
const TIMEOUT_MS = 15000;

export class ErroreApi extends Error {
  constructor(messaggio, stato) {
    super(messaggio);
    this.name = 'ErroreApi';
    this.stato = stato;
  }
}

export async function leggiAndamento({ idEdizione, da, a, signal, token } = {}) {
  const parametri = new URLSearchParams({
    intervallo: '15m',
    permanenza_minuti: String(PERMANENZA_MINUTI),
  });

  if (da) parametri.set('da', da);
  if (a) parametri.set('a', a);

  const controllo = new AbortController();
  let scaduto = false;

  const timer = setTimeout(() => {
    scaduto = true;
    controllo.abort();
  }, TIMEOUT_MS);

  const annulla = () => controllo.abort();

  if (signal?.aborted) {
    controllo.abort();
  } else {
    signal?.addEventListener('abort', annulla, { once: true });
  }

  try {
    const risposta = await fetch(
      `${BASE}/edizioni/${encodeURIComponent(idEdizione)}/ingressi/andamento?${parametri}`,
      {
        headers: {
          Accept: 'application/json',
          ...(token ? { Authorization: `Bearer ${token}` } : {}),
        },
        signal: controllo.signal,
      },
    );

    if (!risposta.ok) {
      let corpo = null;
      try {
        corpo = await risposta.json();
      } catch {
        // Il corpo dell'errore potrebbe non essere JSON.
      }
      throw new ErroreApi(corpo?.messaggio || `Errore ${risposta.status}`, risposta.status);
    }

    return await risposta.json();
  } catch (errore) {
    if (scaduto) {
      throw new ErroreApi('La richiesta ha superato il tempo massimo di attesa.', 408);
    }
    throw errore;
  } finally {
    clearTimeout(timer);
    signal?.removeEventListener('abort', annulla);
  }
}