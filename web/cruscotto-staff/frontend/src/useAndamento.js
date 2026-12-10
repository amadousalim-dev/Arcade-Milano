import { useEffect, useState } from 'react';
import { leggiAndamento, REFRESH_MS } from './api';

// Le tre edizioni si svolgono a dicembre: in Italia è in vigore UTC+1.
const FUSO_DICEMBRE = '+01:00';

function istanteRoma(data, ora) {
  return `${data}T${ora}${FUSO_DICEMBRE}`;
}

function dataOggiRoma() {
  const parti = new Intl.DateTimeFormat('en-CA', {
    timeZone: 'Europe/Rome',
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
  }).formatToParts(new Date());

  const valori = Object.fromEntries(parti.map((p) => [p.type, p.value]));
  return `${valori.year}-${valori.month}-${valori.day}`;
}

export function useAndamento(edizione, token, intervalloMs = REFRESH_MS) {
  const [stato, setStato] = useState({
    dati: null,
    errore: null,
    caricamento: false,
    idEdizione: null,
    token: null,
  });

  const id = edizione.id;
  const inizio = istanteRoma(edizione.dataInizio, '00:00:00');
  const fine = istanteRoma(edizione.dataFine, '23:59:59');

  const oggi = dataOggiRoma();
  const nonIniziata = oggi < edizione.dataInizio;
  const conclusa = oggi > edizione.dataFine;

  useEffect(() => {
    let attivo = true;
    let timer;
    let controllo;

    if (!token || nonIniziata) {
      setStato({
        dati: null,
        errore: null,
        caricamento: false,
        idEdizione: id,
        token,
      });
      return () => {
        attivo = false;
      };
    }

    setStato((precedente) => ({
      dati: precedente.idEdizione === id && precedente.token === token ? precedente.dati : null,
      errore: null,
      caricamento: true,
      idEdizione: id,
      token,
    }));

    async function ciclo() {
      controllo = new AbortController();

      try {
        const adesso = new Date();
        const fineEvento = new Date(fine);
        const inizioEvento = new Date(inizio);

        if (adesso < inizioEvento) {
          const attesa = inizioEvento.getTime() - adesso.getTime();
          timer = setTimeout(ciclo, Math.min(attesa, 2147483647));
          return;
        }

        const limite = adesso < fineEvento ? adesso : fineEvento;

        const dati = await leggiAndamento({
          idEdizione: id,
          da: inizio,
          a: limite.toISOString(),
          signal: controllo.signal,
          token,
        });

        if (!attivo) return;

        setStato({
          dati,
          errore: null,
          caricamento: false,
          idEdizione: id,
          token,
        });

        // Per un'edizione conclusa basta una lettura: i dati sono storici.
        if (!conclusa) {
          timer = setTimeout(ciclo, intervalloMs);
        }
      } catch (errore) {
        if (!attivo || errore.name === 'AbortError') return;

        setStato((precedente) => ({
          dati: precedente.idEdizione === id && precedente.token === token ? precedente.dati : null,
          errore,
          caricamento: false,
          idEdizione: id,
          token,
        }));

        if (attivo) timer = setTimeout(ciclo, intervalloMs);
      }
    }

    ciclo();

    return () => {
      attivo = false;
      controllo?.abort();
      clearTimeout(timer);
    };
  }, [id, inizio, fine, token, intervalloMs, nonIniziata, conclusa]);

  const valido = Boolean(token) &&
    stato.idEdizione === id &&
    stato.token === token;

  return {
    dati: valido ? stato.dati : null,
    errore: valido ? stato.errore : null,
    caricamento: valido && stato.caricamento,
    nonIniziata,
    conclusa,
    inCorso: !nonIniziata && !conclusa,
  };
}