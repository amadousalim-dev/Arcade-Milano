import { useState } from 'react';
import { assePulito } from './calcoli.js';

const L = 38, R = 12, T = 14, B = 32, W = 640, H = 270;

// Barre = scansioni allo stand per fascia oraria; linea = media del padiglione (solo se ci sono almeno 5 stand).
export default function GraficoVisite({ serie }) {
  const [attivo, setAttivo] = useState(null);
  const [tabella, setTabella] = useState(false);
  const { massimo, tacche } = assePulito(Math.max(1, ...serie.map((r) => Math.max(r.valore, r.media ?? 0))));
  const larghezza = (W - L - R) / serie.length;
  const alt = H - T - B;
  const y = (v) => T + alt - (v / massimo) * alt;
  const punti = serie.map((r, i) => (r.media == null ? null : [L + i * larghezza + larghezza / 2, y(r.media)])).filter(Boolean);
  const nessunaMedia = punti.length === 0;
  const corrente = attivo != null ? serie[attivo] : null;

  return (
    <div className="pe-grafico">
      <div className="pe-grafico-testa" aria-live="polite">
        {corrente
          ? <span><strong>{corrente.ora}</strong> · {corrente.valore} scansioni{corrente.media != null ? ` · media padiglione ${corrente.media.toLocaleString('it-IT', { maximumFractionDigits: 1 })}` : ''}</span>
          : <span className="pe-muto">Passa il mouse o usa Tab su una barra per leggere il valore.</span>}
        <button type="button" className="pe-link" onClick={() => setTabella((t) => !t)}>
          {tabella ? 'Mostra grafico' : 'Mostra tabella'}
        </button>
      </div>

      {tabella ? (
        <div className="pe-scroll">
          <table className="pe-tabella">
            <caption className="pe-solo-lettori">Scansioni per fascia oraria</caption>
            <thead><tr><th>Ora</th><th>Scansioni</th><th>Media padiglione</th></tr></thead>
            <tbody>
              {serie.map((r) => (
                <tr key={r.ora}><td>{r.ora}</td><td>{r.valore}</td><td>{r.media == null ? '—' : r.media.toLocaleString('it-IT', { maximumFractionDigits: 1 })}</td></tr>
              ))}
            </tbody>
          </table>
        </div>
      ) : (
        <svg viewBox={`0 0 ${W} ${H}`} role="group" aria-label="Scansioni per fascia oraria al tuo stand e media del padiglione">
          {tacche.map((t) => (
            <g key={t}>
              <line x1={L} x2={W - R} y1={y(t)} y2={y(t)} className="pe-griglia" />
              <text x={L - 8} y={y(t) + 4} textAnchor="end" className="pe-asse">{t}</text>
            </g>
          ))}
          {serie.map((r, i) => {
            const x = L + i * larghezza;
            const h = (r.valore / massimo) * alt;
            return (
              <g key={r.ora}>
                <rect x={x} y={T} width={larghezza} height={alt} className="pe-area" onMouseEnter={() => setAttivo(i)} onMouseLeave={() => setAttivo(null)} />
                <rect
                  x={x + larghezza * 0.16} y={T + alt - h} width={larghezza * 0.68} height={Math.max(h, 0)} rx="3"
                  className={`pe-barra${attivo === i ? ' attiva' : ''}`}
                  tabIndex={0} role="img" aria-label={`${r.ora}: ${r.valore} scansioni`}
                  onMouseEnter={() => setAttivo(i)} onMouseLeave={() => setAttivo(null)}
                  onFocus={() => setAttivo(i)} onBlur={() => setAttivo(null)}
                />
                <text x={x + larghezza / 2} y={H - 12} textAnchor="middle" className="pe-asse">{r.ora.slice(0, 2)}</text>
              </g>
            );
          })}
          {punti.length > 1 && <polyline points={punti.map((p) => p.join(',')).join(' ')} className="pe-linea" />}
          {punti.map((p, i) => <circle key={i} cx={p[0]} cy={p[1]} r="3.5" className="pe-punto" />)}
        </svg>
      )}

      <div className="pe-legenda">
        <span><i className="pe-chip pe-chip-barra" />Scansioni al tuo stand</span>
        <span><i className="pe-chip pe-chip-linea" />Media del padiglione</span>
      </div>
      {nessunaMedia && <p className="pe-nota">Media del padiglione non disponibile: servono almeno cinque stand nel campione.</p>}
    </div>
  );
}
