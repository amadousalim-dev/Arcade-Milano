import { useMemo } from 'react';

const COLORI = {
  P1: '#ffb703',
  P2: '#42d6c5',
  P3: '#8fa9ff',
};

const numero = new Intl.NumberFormat('it-IT');

function oraEtichetta(timestamp) {
  return new Intl.DateTimeFormat('it-IT', {
    hour: '2-digit',
    minute: '2-digit',
    timeZone: 'Europe/Rome',
  }).format(new Date(timestamp));
}

export default function GraficoAffluenza({ serie = [] }) {
  const grafico = useMemo(() => {
    const punti = serie
      .filter((p) => Number.isFinite(p.presenti_stimati) && p.inizio)
      .map((p) => ({
        codice: p.codice_padiglione,
        tempo: Date.parse(p.inizio),
        valore: p.presenti_stimati,
      }))
      .filter((p) => Number.isFinite(p.tempo));

    if (!punti.length) return null;

    const minTempo = Math.min(...punti.map((p) => p.tempo));
    const maxTempo = Math.max(...punti.map((p) => p.tempo));
    const massimo = Math.max(1, ...punti.map((p) => p.valore));
    const inizio = maxTempo === minTempo ? minTempo - 1 : minTempo;
    const fine = maxTempo === minTempo ? maxTempo + 1 : maxTempo;

    const x = (tempo) => 56 + ((tempo - inizio) / (fine - inizio)) * 720;
    const y = (valore) => 220 - (valore / massimo) * 190;

    const linee = ['P1', 'P2', 'P3'].map((codice) => {
      const gruppo = punti
        .filter((p) => p.codice === codice)
        .sort((a, b) => a.tempo - b.tempo);

      return {
        codice,
        colore: COLORI[codice],
        punti: gruppo,
        percorso: gruppo.map((p, i) =>
          `${i === 0 ? 'M' : 'L'} ${x(p.tempo).toFixed(1)} ${y(p.valore).toFixed(1)}`
        ).join(' '),
      };
    });

    return { linee, x, y, massimo, minTempo, maxTempo };
  }, [serie]);

  if (!grafico) {
    return (
      <section className="grafico-sezione">
        <h2>Persone presenti nei padiglioni (stima)</h2>
        <p className="nota">Non sono ancora disponibili punti sufficienti per il grafico.</p>
      </section>
    );
  }

  const taccheY = [0, 1, 2, 3, 4].map((n) => grafico.massimo * n / 4);
  const taccheX = Array.from({ length: 5 }, (_, i) =>
    grafico.minTempo + (grafico.maxTempo - grafico.minTempo) * i / 4
  );

  return (
    <section className="grafico-sezione">
      <h2>Persone presenti nei padiglioni (stima)</h2>
      <div className="legenda">
        {grafico.linee.map((linea) => (
          <span key={linea.codice}>
            <i style={{ background: linea.colore }} />
            {linea.codice}
          </span>
        ))}
      </div>

      <div className="grafico-contenitore">
        <svg
          className="grafico"
          viewBox="0 0 800 270"
          role="img"
          aria-label="Grafico temporale delle persone presenti nei padiglioni (stima) P1, P2 e P3"
        >
          {taccheY.map((valore) => (
            <g key={valore}>
              <line x1="56" x2="776" y1={grafico.y(valore)} y2={grafico.y(valore)} className="griglia-grafico" />
              <text x="46" y={grafico.y(valore) + 4} textAnchor="end" className="testo-asse">
                {numero.format(Math.round(valore))}
              </text>
            </g>
          ))}

          {taccheX.map((tempo) => (
            <g key={tempo}>
              <line x1={grafico.x(tempo)} x2={grafico.x(tempo)} y1="30" y2="220" className="griglia-grafico verticale" />
              <text x={grafico.x(tempo)} y="246" textAnchor="middle" className="testo-asse">
                {oraEtichetta(tempo)}
              </text>
            </g>
          ))}

          {grafico.linee.map((linea) => (
            <g key={linea.codice}>
              {linea.punti.length > 1 && (
                <path d={linea.percorso} fill="none" stroke={linea.colore} strokeWidth="3" strokeLinejoin="round" strokeLinecap="round" />
              )}
              {linea.punti.length === 1 && (
                <circle cx={grafico.x(linea.punti[0].tempo)} cy={grafico.y(linea.punti[0].valore)} r="4" fill={linea.colore} />
              )}
            </g>
          ))}
        </svg>
      </div>
      <p className="nota">Valori stimati dal sistema sulla base degli ingressi e della permanenza configurata.</p>
    </section>
  );
}