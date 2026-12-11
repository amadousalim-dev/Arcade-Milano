import { useEffect, useRef, useState } from 'react';
import './portale.css';
import { ErroreApi, leggiContatti, leggiRiepilogo, leggiVisite } from './apiPortale.js';
import {
  contattiPer100Visite, edizioneConclusa, giorniDisponibili, serieGiorno, variazione,
} from './calcoli.js';
import GraficoVisite from './GraficoVisite.jsx';
import ConfrontoEdizioni from './ConfrontoEdizioni.jsx';
import TabellaContatti from './TabellaContatti.jsx';
import { esci as esciSessione, sessioneCorrente } from '../sessione.js';

const EDIZIONI = [2026, 2025, 2024];
const fmt = (n) => (n == null ? '—' : Number(n).toLocaleString('it-IT'));
const giornoIt = (iso) => new Date(`${iso}T12:00:00`).toLocaleDateString('it-IT', { weekday: 'short', day: 'numeric', month: 'short' });


function Kpi({ titolo, valore, nota, delta }) {
  return (
    <div className="pe-kpi">
      <div className="pe-kpi-t">{titolo}</div>
      <div className="pe-kpi-v">{valore}</div>
      {delta != null && <div className={`pe-delta ${delta >= 0 ? 'su' : 'giu'}`}>{delta > 0 ? '+' : ''}{delta}% sull’edizione precedente</div>}
      {nota && <div className="pe-kpi-n">{nota}</div>}
    </div>
  );
}

export default function PortaleEspositore() {
  const [sessioneAcc] = useState(sessioneCorrente);
  const token = sessioneAcc?.token ?? '';
  const idEsp = sessioneAcc?.id_espositore ?? '';
  const [edizione, setEdizione] = useState(2026);
  const [stato, setStato] = useState('riposo'); // riposo | caricamento | pronto
  const [errore, setErrore] = useState('');
  const [dati, setDati] = useState(null);
  const [confronto, setConfronto] = useState(null);
  const [giorno, setGiorno] = useState(null);
  const sessione = useRef(0);

  const scadenza = sessioneAcc?.scade_il ? new Date(sessioneAcc.scade_il) : null;

  async function collega(ed = edizione) {
    const numero = ++sessione.current;
    const t = token;
    const id = idEsp;
    setErrore(''); setDati(null); setConfronto(null);
    if (!t) { setStato('riposo'); return; }
    if (!id) { setErrore('Questo account non è collegato a un espositore: il portale è riservato agli espositori.'); setStato('riposo'); return; }
    setStato('caricamento');
    try {
      const [riepilogo, visite, contatti] = await Promise.all([
        leggiRiepilogo(id, ed, t), leggiVisite(id, ed, t), leggiContatti(id, ed, t),
      ]);
      if (numero !== sessione.current) return;
      setDati({ id, edizione: ed, riepilogo, visite, contatti });
      setGiorno(giorniDisponibili(visite.visite)[0] ?? null);
      setStato('pronto');
      // Il confronto non blocca la pagina: arriva dopo, edizione per edizione.
      const esiti = await Promise.allSettled(EDIZIONI.map((e) => leggiRiepilogo(id, e, t)));
      if (numero !== sessione.current) return;
      setConfronto(EDIZIONI.map((e, i) => ({ e, r: esiti[i] }))
        .filter(({ r }) => r.status === 'fulfilled' && r.value.codice_stand)
        .map(({ e, r }) => ({ edizione: e, stand: r.value.codice_stand, visite: r.value.scanner_usato ? r.value.visite_totali : null, contatti: r.value.contatti, conclusa: edizioneConclusa(e) }))
        .sort((a, b) => a.edizione - b.edizione));
    } catch (e) {
      if (numero !== sessione.current) return;
      setErrore(e instanceof ErroreApi ? e.message : 'Lettura non riuscita.');
      setStato('riposo');
    }
  }

  function esci() { esciSessione(); window.location.hash = '#/'; }

  useEffect(() => { collega(); /* eslint-disable-next-line react-hooks/exhaustive-deps */ }, []);

  const r = dati?.riepilogo;
  const v = dati?.visite;
  const giorni = v ? giorniDisponibili(v.visite) : [];
  const serie = v && giorno ? serieGiorno(v.visite, v.media_padiglione, giorno) : [];

  return (
    <div className="pe-root">
      <main className="pe-main">
        <p className="pe-eyebrow">ARCADE Milano · Espositore</p>
        <h1>Il tuo stand</h1>
        <p className="pe-sotto">Visite, confronto con il padiglione e contatti raccolti. Vedi solo i dati del tuo stand.</p>

        {sessioneAcc ? (
          <div className="pe-pannello pe-accesso">
            <div>
              <label htmlFor="pe-ed">Edizione</label>
              <select id="pe-ed" value={edizione} onChange={(e) => { const n = Number(e.target.value); setEdizione(n); collega(n); }}>
                {EDIZIONI.map((e) => <option key={e} value={e}>ARCADE Milano {e}</option>)}
              </select>
            </div>
            <p className="pe-ident pe-cresce" role="status">
              {`Accesso come espositore${idEsp ? ` ${idEsp}` : ''}${scadenza ? ` · sessione valida fino alle ${scadenza.toLocaleTimeString('it-IT', { hour: '2-digit', minute: '2-digit' })}` : ''}`}
            </p>
            <button type="button" onClick={esci}>Esci</button>
          </div>
        ) : (
          <div className="pe-messaggio" role="alert">Per vedere il tuo stand devi accedere. <a href="#/">Vai alla pagina di accesso</a></div>
        )}

        {errore && <div className="pe-messaggio" role="alert">{errore}</div>}
        {stato === 'caricamento' && <div className="pe-messaggio" role="status">Lettura in corso… se il servizio era a riposo può servire circa un minuto.</div>}

        {stato === 'pronto' && r && (
          <>
            <section className="pe-kpis" aria-label="Riepilogo">
              <Kpi titolo="Il tuo stand" valore={r.codice_stand ?? '—'} nota={r.codice_stand ? `Edizione ${dati.edizione}` : 'Nessun contratto attivo in questa edizione'} />
              <Kpi titolo="Visite totali" valore={r.scanner_usato ? fmt(r.visite_totali) : '—'}
                delta={r.scanner_usato && edizioneConclusa(dati.edizione) ? variazione(r.visite_totali, r.visite_edizione_precedente) : null}
                nota={!r.scanner_usato ? 'Scanner non usato: dati non disponibili' : !edizioneConclusa(dati.edizione) ? 'Edizione non conclusa: il confronto con la precedente compare a fine fiera' : ''} />
              <Kpi titolo="Contatti con consenso" valore={fmt(r.contatti)}
                nota={contattiPer100Visite(r.contatti, r.visite_totali) != null ? `${contattiPer100Visite(r.contatti, r.visite_totali).toLocaleString('it-IT')} ogni 100 visite` : ''} />
              <Kpi titolo="Visite edizione precedente" valore={fmt(r.visite_edizione_precedente)} nota={r.visite_edizione_precedente == null ? 'Dato non disponibile' : ''} />
            </section>

            <section className="pe-pannello" aria-labelledby="pe-h-visite">
              <h2 id="pe-h-visite">Visite al tuo stand</h2>
              {!v.scanner_usato && <p className="pe-muto">Lo scanner non è stato usato in questa edizione: le visite non sono disponibili (non sono zero).</p>}
              {v.scanner_usato && giorni.length === 0 && <p className="pe-muto">Nessuna visita registrata per questa edizione.</p>}
              {v.scanner_usato && giorni.length > 0 && (
                <>
                  <p className="pe-aiuto">Scansioni per fascia oraria, a confronto con la media degli stand del padiglione.</p>
                  <div className="pe-giorni" role="group" aria-label="Giorno">
                    {giorni.map((g) => <button key={g} type="button" aria-pressed={g === giorno} onClick={() => setGiorno(g)}>{giornoIt(g)}</button>)}
                  </div>
                  <GraficoVisite key={giorno} serie={serie} />
                </>
              )}
            </section>

            <section className="pe-pannello" aria-labelledby="pe-h-confronto">
              <h2 id="pe-h-confronto">Confronto tra edizioni</h2>
              <ConfrontoEdizioni righe={confronto} />
            </section>

            <section className="pe-pannello" aria-labelledby="pe-h-contatti">
              <h2 id="pe-h-contatti">Contatti con consenso</h2>
              <p className="pe-aiuto">Solo chi ha dato il consenso a te. I minorenni non compaiono mai. Le e-mail sono nascoste finché non le mostri.</p>
              <TabellaContatti key={dati.edizione} contatti={dati.contatti.dati} totale={dati.contatti.totale} idEspositore={dati.id} edizione={dati.edizione} />
            </section>
          </>
        )}

        <p className="pe-piede">Le visite sono scansioni dei biglietti allo stand. Se lo scanner non è stato usato, le visite non sono disponibili (non sono zero). La media del padiglione compare solo con almeno cinque stand.</p>
      </main>
    </div>
  );
}
