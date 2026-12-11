import { variazione } from './calcoli.js';

const fmt = (n) => (n == null ? '—' : Number(n).toLocaleString('it-IT'));

function Gruppo({ titolo, righe, campo }) {
  const massimo = Math.max(1, ...righe.map((r) => r[campo] ?? 0));
  return (
    <div className="pe-gruppo">
      <h3>{titolo}</h3>
      <ul className="pe-barre">
        {righe.map((r, i) => {
          const precedente = i > 0 ? righe[i - 1][campo] : null;
          const delta = r.conclusa === false ? null : variazione(r[campo], precedente);
          return (
            <li key={r.edizione}>
              <span className="pe-barre-ed">{r.edizione}</span>
              <span className="pe-barre-pista" aria-hidden="true">
                <span className="pe-barre-riempi" style={{ width: `${((r[campo] ?? 0) / massimo) * 100}%` }} />
              </span>
              <span className="pe-barre-val">{fmt(r[campo])}</span>
              <span className={`pe-delta ${delta == null ? '' : delta >= 0 ? 'su' : 'giu'}`}>
                {r.conclusa === false ? 'in corso' : delta == null ? '' : `${delta > 0 ? '+' : ''}${delta}%`}
              </span>
            </li>
          );
        })}
      </ul>
    </div>
  );
}

// Una riga per edizione in cui l'espositore ha uno stand. Le visite non disponibili restano vuote, non zero.
export default function ConfrontoEdizioni({ righe }) {
  if (!righe) return <p className="pe-muto">Caricamento del confronto…</p>;
  if (righe.length < 2) return <p className="pe-muto">Il confronto compare quando l’espositore ha partecipato ad almeno due edizioni con dati.</p>;
  return (
    <div className="pe-confronto">
      <Gruppo titolo="Visite allo stand" righe={righe} campo="visite" />
      <Gruppo titolo="Contatti con consenso" righe={righe} campo="contatti" />
      <p className="pe-nota">Lo scostamento percentuale è rispetto all’edizione precedente e compare solo a edizione conclusa. Le visite del 2024 non sono disponibili (lo scanner esiste dal 2025).</p>
    </div>
  );
}
