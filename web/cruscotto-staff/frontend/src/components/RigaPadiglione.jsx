import { formatOra } from '../tempo';

const numero = new Intl.NumberFormat('it-IT');

export default function RigaPadiglione({ r, conclusa }) {
  const titolo = `titolo-${r.codice}`;
  const valore = r.presentiUltimo;

  const percentuale = r.haStima && r.picco?.valore > 0
    ? Math.min(100, Math.round((valore / r.picco.valore) * 100))
    : null;

  return (
    <section className="riga" aria-labelledby={titolo}>
      <div className="intestazione-riga">
        <h2 id={titolo} className="codice">{r.codice}</h2>
        <span className="etichetta-padiglione">{conclusa ? 'EDIZIONE ARCHIVIATA' : 'EDIZIONE IN CORSO'}</span>
      </div>

      <div className="ora">
        <p className="etichetta">
          {conclusa ? 'Ultima stima disponibile' : 'Ultima stima disponibile'}
        </p>

        {r.haStima ? (
          <p className="valore">{numero.format(valore)}</p>
        ) : (
          <p className="valore valore-assente" aria-label="Stima non disponibile">—</p>
        )}

        {percentuale !== null && (
          <div className="confronto">
            <div
              className="barra"
              role="progressbar"
              aria-label={`Ultima stima rispetto al picco, ${r.codice}`}
              aria-valuemin={0}
              aria-valuemax={100}
              aria-valuenow={percentuale}
            >
              <div className="barra-piena" style={{ width: `${percentuale}%` }} />
            </div>
            <p className="percentuale">{percentuale}% del picco dell'edizione</p>
          </div>
        )}

        {!r.haStima && (
          <p className="nota">Stima non disponibile per questo padiglione.</p>
        )}
      </div>

      <dl className="dettagli">
        <div>
          <dt>Picco stimato dell'edizione</dt>
          <dd>
            {r.picco ? (
              <>
                {numero.format(r.picco.valore)}
                <span className="alle"> alle {formatOra(r.picco.inizio)}</span>
              </>
            ) : '—'}
          </dd>
        </div>
        <div>
          <dt>Ingressi validi nell'edizione</dt>
          <dd>{numero.format(r.ingressiEdizione)}</dd>
        </div>
      </dl>
    </section>
  );
}