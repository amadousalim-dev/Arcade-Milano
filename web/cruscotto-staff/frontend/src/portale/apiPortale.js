// Chiamate del portale espositore. Usa la stessa variabile del cruscotto per l'indirizzo dell'API.
const BASE = (import.meta.env.VITE_API_BASE_URL || '/api/v1').replace(/\/$/, '');
const TIMEOUT_MS = 60000; // Render gratuito: il primo risveglio può richiedere circa un minuto.

export class ErroreApi extends Error {
  constructor(messaggio, stato) {
    super(messaggio);
    this.stato = stato;
  }
}

async function chiama(percorso, token) {
  const controllo = new AbortController();
  const timer = setTimeout(() => controllo.abort(), TIMEOUT_MS);
  try {
    const risposta = await fetch(BASE + percorso, {
      headers: { Authorization: `Bearer ${token}` },
      signal: controllo.signal,
    });
    if (risposta.status === 401) throw new ErroreApi('Token non valido o scaduto.', 401);
    if (risposta.status === 403) throw new ErroreApi('Questo token non può leggere i dati di questo espositore.', 403);
    if (risposta.status === 404) throw new ErroreApi('Espositore o edizione non trovati.', 404);
    if (!risposta.ok) throw new ErroreApi(`Lettura non riuscita (codice ${risposta.status}).`, risposta.status);
    return await risposta.json();
  } catch (e) {
    if (e instanceof ErroreApi) throw e;
    if (e.name === 'AbortError') throw new ErroreApi('La richiesta ha superato il tempo massimo di attesa.', 0);
    throw new ErroreApi('Servizio non raggiungibile. Controlla la connessione.', 0);
  } finally {
    clearTimeout(timer);
  }
}

const base = (id) => `/espositori/${encodeURIComponent(id)}`;

export const leggiRiepilogo = (id, edizione, token) =>
  chiama(`${base(id)}/riepilogo?id_edizione=${edizione}`, token);

export const leggiVisite = (id, edizione, token) =>
  chiama(`${base(id)}/visite?id_edizione=${edizione}&raggruppa=ora`, token);

// Il massimo consentito dal contratto è 200 per pagina: si leggono tutte le pagine (fino a 25, cioè 5.000 contatti),
// poi il filtro, la paginazione e l'esportazione CSV si fanno nel browser.
const PER_PAGINA = 200;
const MAX_PAGINE = 25;
export async function leggiContatti(id, edizione, token) {
  const prima = await chiama(`${base(id)}/contatti?id_edizione=${edizione}&pagina=1&per_pagina=${PER_PAGINA}`, token);
  const dati = [...(prima.dati ?? [])];
  const pagine = Math.min(MAX_PAGINE, Math.ceil((prima.totale ?? 0) / PER_PAGINA));
  for (let p = 2; p <= pagine; p += 1) {
    const r = await chiama(`${base(id)}/contatti?id_edizione=${edizione}&pagina=${p}&per_pagina=${PER_PAGINA}`, token);
    if (!r.dati?.length) break;
    dati.push(...r.dati);
  }
  return { ...prima, dati };
}
