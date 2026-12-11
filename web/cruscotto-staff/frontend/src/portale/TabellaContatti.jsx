import { useMemo, useState } from 'react';
import { filtraContatti, maschera, valoriDistinti } from './calcoli.js';

const PER_PAGINA = 10;
const quando = (iso) => new Date(iso).toLocaleString('it-IT', {
  day: '2-digit', month: '2-digit', year: 'numeric', hour: '2-digit', minute: '2-digit', timeZone: 'Europe/Rome',
});

export default function TabellaContatti({ contatti, totale }) {
  const [testo, setTesto] = useState('');
  const [interesse, setInteresse] = useState('');
  const [fascia, setFascia] = useState('');
  const [pagina, setPagina] = useState(1);
  const [visibili, setVisibili] = useState(() => new Set());

  const filtrati = useMemo(() => filtraContatti(contatti, { testo, interesse, fascia }), [contatti, testo, interesse, fascia]);
  const pagine = Math.max(1, Math.ceil(filtrati.length / PER_PAGINA));
  const corrente = Math.min(pagina, pagine);
  const righe = filtrati.slice((corrente - 1) * PER_PAGINA, corrente * PER_PAGINA);
  const cambia = (imposta) => (e) => { imposta(e.target.value); setPagina(1); };
  const alterna = (id) => setVisibili((s) => { const n = new Set(s); n.has(id) ? n.delete(id) : n.add(id); return n; });

  if (!contatti.length) return <p className="pe-muto">Nessun contatto con consenso per questa edizione.</p>;

  return (
    <div>
      <div className="pe-filtri">
        <div>
          <label htmlFor="pe-cerca">Cerca</label>
          <input id="pe-cerca" type="search" value={testo} onChange={cambia(setTesto)} placeholder="e-mail, provincia…" />
        </div>
        <div>
          <label htmlFor="pe-interesse">Interesse</label>
          <select id="pe-interesse" value={interesse} onChange={cambia(setInteresse)}>
            <option value="">Tutti</option>
            {valoriDistinti(contatti, 'interesse').map((v) => <option key={v}>{v}</option>)}
          </select>
        </div>
        <div>
          <label htmlFor="pe-fascia">Fascia d’età</label>
          <select id="pe-fascia" value={fascia} onChange={cambia(setFascia)}>
            <option value="">Tutte</option>
            {valoriDistinti(contatti, 'fascia_eta').map((v) => <option key={v}>{v}</option>)}
          </select>
        </div>
      </div>

      <div className="pe-scroll">
        <table className="pe-tabella">
          <thead><tr><th>Data e ora</th><th>Stand</th><th>E-mail</th><th>Fascia</th><th>Prov.</th><th>Interesse</th></tr></thead>
          <tbody>
            {righe.length === 0 && <tr><td colSpan="6" className="pe-muto">Nessun contatto corrisponde ai filtri.</td></tr>}
            {righe.map((c) => {
              const mostra = visibili.has(c.id_contatto);
              return (
                <tr key={c.id_contatto}>
                  <td>{quando(c.momento)}</td>
                  <td>{c.codice_stand}</td>
                  <td>
                    {mostra ? c.email : maschera(c.email)}{' '}
                    <button type="button" className="pe-link" onClick={() => alterna(c.id_contatto)}>{mostra ? 'nascondi' : 'mostra'}</button>
                  </td>
                  <td>{c.fascia_eta ?? '—'}</td>
                  <td>{c.provincia ?? '—'}</td>
                  <td>{c.interesse ?? '—'}</td>
                </tr>
              );
            })}
          </tbody>
        </table>
      </div>

      <div className="pe-pager">
        <span>{filtrati.length} contatti{filtrati.length !== contatti.length ? ` su ${contatti.length}` : ''} · pagina {corrente} di {pagine}</span>
        <span>
          <button type="button" onClick={() => setPagina(corrente - 1)} disabled={corrente <= 1}>Precedente</button>{' '}
          <button type="button" onClick={() => setPagina(corrente + 1)} disabled={corrente >= pagine}>Successiva</button>
        </span>
      </div>
      {totale > contatti.length && <p className="pe-nota">Mostrati i primi {contatti.length} contatti su {totale}.</p>}
    </div>
  );
}
