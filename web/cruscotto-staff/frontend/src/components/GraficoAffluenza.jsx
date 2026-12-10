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

export default function GraficoAffluenza({
  serie = [],
  momentoSelezionato = null,
  onMomentoChange,
}) {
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

    const tempi = [...new Set(punti.map((p) => p.tempo))].sort((a, b) => a - b);
    const minTempo = tempi[0];
    const maxTempo = tempi[tempi.length - 1];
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

    return { linee, x, y, massimo, minTempo, maxTempo, tempi };
  }, [serie]);

  if (!grafico) {
    return (
      <section className="grafico-sezione">
        <h2>Persone presenti nei padiglioni (stima)</h2>
        <p className="nota">Non sono ancora disponibili punti sufficienti per il grafico.</p>
      </section>
    );
  }

  let indiceSelezionato = grafico.tempi.length - 1;
  if (momentoSelezionato !== null) {
    const trovato = grafico.tempi.indexOf(momentoSelezionato);
    if (trovato >= 0) {
      indiceSelezionato = trovato;
    } else {
      for (let i = 0; i < grafico.tempi.length; i += 1) {
        if (grafico.tempi[i] <= momentoSelezionato) indiceSelezionato = i;
      }
    }
  }

  const tempoSelezionato = grafico.tempi[indiceSelezionato];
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
          aria-label="Grafico temporale delle persone presenti nei padiglioni P1, P2 e P3"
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

          <line
            x1={grafico.x(tempoSelezionato)}
            x2={grafico.x(tempoSelezionato)}
            y1="30"
            y2="220"
            className="selezione-tempo"
          />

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

      <div className="selettore-tempo">
        <label htmlFor="momento-stima">Seleziona il momento da visualizzare</label>
        <input
          id="momento-stima"
          type="range"
          min="0"
          max={grafico.tempi.length - 1}
          step="1"
          value={indiceSelezionato}
          onChange={(evento) => onMomentoChange?.(grafico.tempi[Number(evento.target.value)])}
          aria-valuetext={new Date(tempoSelezionato).toLocaleString('it-IT')}
        />
        <output>{new Date(tempoSelezionato).toLocaleString('it-IT')}</output>
      </div>

      <p className="nota">Valori stimati dal sistema sulla base degli ingressi e della permanenza configurata. Il cursore seleziona il momento da confrontare nelle schede.</p>
    </section>
  );
}
