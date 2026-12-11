// Funzioni pure del portale espositore: nessun accesso alla rete o al DOM, quindi testabili.

export function decodificaToken(token) {
  try {
    const parte = String(token).split('.')[1];
    if (!parte) return null;
    const b64 = parte.replace(/-/g, '+').replace(/_/g, '/');
    const binario = atob(b64 + '='.repeat((4 - (b64.length % 4)) % 4));
    const byte = Uint8Array.from(binario, (c) => c.charCodeAt(0));
    return JSON.parse(new TextDecoder().decode(byte));
  } catch {
    return null;
  }
}

export function maschera(email) {
  const [utente, dominio] = String(email ?? '').split('@');
  return dominio ? `${utente.slice(0, 1)}•••@${dominio}` : '•••';
}

export function giorniDisponibili(visite) {
  return [...new Set((visite ?? []).map((v) => v.data))].sort();
}

export const ORE = Array.from({ length: 10 }, (_, i) => `${String(i + 9).padStart(2, '0')}:00`);

// Una riga per fascia oraria: scansioni dello stand e media del padiglione (null se non disponibile).
export function serieGiorno(visite, media, giorno) {
  const scansioni = {};
  (visite ?? []).filter((v) => v.data === giorno).forEach((v) => {
    scansioni[v.ora] = (scansioni[v.ora] ?? 0) + v.scansioni;
  });
  const medie = {};
  (media ?? []).filter((m) => m.data === giorno && m.media_scansioni != null).forEach((m) => {
    medie[m.ora] = m.media_scansioni;
  });
  return ORE.map((ora) => ({ ora, valore: scansioni[ora] ?? 0, media: medie[ora] ?? null }));
}

// Estremo dell'asse e tacche intere equidistanti.
export function assePulito(massimo) {
  const passo = Math.max(1, Math.ceil(Math.max(1, massimo) / 4));
  return { massimo: passo * 4, tacche: [0, 1, 2, 3, 4].map((i) => i * passo) };
}

// Variazione percentuale intera, oppure null se non confrontabile.
export function variazione(attuale, precedente) {
  if (attuale == null || precedente == null || precedente <= 0) return null;
  return Math.round(((attuale - precedente) / precedente) * 100);
}

// Contatti raccolti ogni 100 visite, oppure null se le visite non ci sono.
export function contattiPer100Visite(contatti, visite) {
  if (!visite || visite <= 0 || contatti == null) return null;
  return Math.round((contatti / visite) * 1000) / 10;
}

export function filtraContatti(contatti, { testo = '', interesse = '', fascia = '' } = {}) {
  const t = testo.trim().toLowerCase();
  return (contatti ?? []).filter((c) =>
    (!interesse || c.interesse === interesse) &&
    (!fascia || c.fascia_eta === fascia) &&
    (!t || [c.email, c.provincia, c.interesse, c.codice_stand].some((x) => String(x ?? '').toLowerCase().includes(t))));
}

export function valoriDistinti(contatti, campo) {
  return [...new Set((contatti ?? []).map((c) => c[campo]).filter(Boolean))].sort();
}

export function scadenzaToken(claim) {
  return claim?.exp ? new Date(claim.exp * 1000) : null;
}

// Ultimo giorno di ciascuna edizione. Il confronto percentuale ha senso solo a edizione conclusa:
// prima, i numeri sono parziali (o sono scansioni di prova) e il confronto sarebbe fuorviante.
const FINE_EDIZIONE = { 2024: '2024-12-22', 2025: '2025-12-21', 2026: '2026-12-20' };
export function edizioneConclusa(edizione, adesso = new Date()) {
  const fine = FINE_EDIZIONE[edizione];
  if (!fine) return true;
  return adesso.getTime() > new Date(`${fine}T23:59:59`).getTime();
}

// Esportazione CSV dei contatti (solo quelli che l'API restituisce: con consenso, mai minorenni).
// Separatore ";" e BOM per Excel in italiano; le celle che iniziano con = + - @ sono neutralizzate
// perche Excel non le esegua come formule.
const COLONNE_CSV = [
  ['momento', 'Data e ora'], ['codice_stand', 'Stand'], ['email', 'E-mail'],
  ['fascia_eta', 'Fascia d\u2019et\u00e0'], ['provincia', 'Provincia'], ['interesse', 'Interesse'],
];

export function cellaCsv(valore) {
  let v = valore == null ? '' : String(valore);
  if (/^[=+\-@\t\r]/.test(v)) v = `'${v}`;
  return /[";\n\r]/.test(v) || v.startsWith("'") ? `"${v.replace(/"/g, '""')}"` : v;
}

export function contattiCsv(contatti) {
  const righe = [COLONNE_CSV.map(([, titolo]) => cellaCsv(titolo)).join(';')];
  (contatti ?? []).forEach((c) => righe.push(COLONNE_CSV.map(([campo]) => cellaCsv(c[campo])).join(';')));
  return '\ufeff' + righe.join('\r\n') + '\r\n';
}

export function nomeFileContatti(idEspositore, edizione) {
  const id = String(idEspositore ?? 'espositore').replace(/[^A-Za-z0-9_-]/g, '');
  return `contatti_${id}_${edizione}.csv`;
}
