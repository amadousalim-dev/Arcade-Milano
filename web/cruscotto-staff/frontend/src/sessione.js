// Sessione di accesso condivisa tra home, cruscotto staff e portale espositore.
// Il token arriva da POST /accesso (e-mail e password verificate sul database) e vive solo nella scheda del browser.
// Le due chiavi sotto sono quelle già lette dal cruscotto (arcade_staff_token) e dal portale: così il cruscotto non cambia.
const BASE = (import.meta.env.VITE_API_BASE_URL || '/api/v1').replace(/\/$/, '');
const CHIAVE = 'arcade.sessione';
const CHIAVE_STAFF = 'arcade_staff_token';
const CHIAVE_PORTALE = 'arcade.portale.token';
const TIMEOUT_MS = 60000; // Render gratuito: il primo risveglio può richiedere circa un minuto.

// Quali aree può aprire ciascun ruolo. L'API fa comunque il controllo vero lato server.
export const AREE_PER_RUOLO = {
  staff: ['staff'],
  espositore: ['espositore'],
  direzione: ['staff', 'direzione'],
  commerciale: ['commerciale'],
  direttore_commerciale: ['commerciale', 'direzione'],
  amministrazione: ['direzione', 'commerciale'],
  amministratore: ['staff', 'espositore', 'direzione', 'commerciale'],
};

export const ETICHETTE_RUOLO = {
  staff: 'Staff in fiera',
  espositore: 'Espositore',
  direzione: 'Direzione',
  commerciale: 'Ufficio commerciale',
  direttore_commerciale: 'Direttore commerciale',
  amministrazione: 'Amministrazione',
  amministratore: 'Amministratore',
};

const leggi = (k) => { try { return sessionStorage.getItem(k); } catch { return null; } };
const scrivi = (k, v) => { try { if (v == null) sessionStorage.removeItem(k); else sessionStorage.setItem(k, v); } catch { /* storage non disponibile */ } };

export function areePer(ruolo) { return AREE_PER_RUOLO[ruolo] ?? []; }

export function sessioneCorrente() {
  const grezzo = leggi(CHIAVE);
  if (!grezzo) return null;
  try {
    const s = JSON.parse(grezzo);
    if (!s?.token || !s?.ruolo) return null;
    if (s.scade_il && new Date(s.scade_il).getTime() <= Date.now()) { esci(); return null; }
    return s;
  } catch { return null; }
}

export function esci() {
  scrivi(CHIAVE, null); scrivi(CHIAVE_STAFF, null); scrivi(CHIAVE_PORTALE, null);
}

export class ErroreAccesso extends Error {}

export async function accedi(email, password) {
  const controllo = new AbortController();
  const timer = setTimeout(() => controllo.abort(), TIMEOUT_MS);
  let risposta;
  try {
    risposta = await fetch(`${BASE}/accesso`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ email: email.trim(), password }),
      signal: controllo.signal,
    });
  } catch (e) {
    throw new ErroreAccesso(e.name === 'AbortError'
      ? 'Il servizio non ha risposto in tempo. Riprova tra qualche istante.'
      : 'Servizio non raggiungibile. Controlla la connessione.');
  } finally { clearTimeout(timer); }
  if (risposta.status === 401) throw new ErroreAccesso('E-mail o password non corrette.');
  if (!risposta.ok) throw new ErroreAccesso(`Accesso non riuscito (codice ${risposta.status}).`);
  const s = await risposta.json();
  if (!s?.token || !s?.ruolo) throw new ErroreAccesso('Risposta del servizio non valida.');
  scrivi(CHIAVE, JSON.stringify(s));
  // Il cruscotto accetta solo staff e direzione: gli altri ruoli non lo ricevono.
  scrivi(CHIAVE_STAFF, areePer(s.ruolo).includes('staff') ? s.token : null);
  scrivi(CHIAVE_PORTALE, s.ruolo === 'espositore' ? s.token : null);
  return s;
}
