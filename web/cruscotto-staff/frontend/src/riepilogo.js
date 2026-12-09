export const PADIGLIONI = ['P1', 'P2', 'P3'];

const haValore = (n) => Number.isFinite(n);

export function riepilogaPadiglioni(serie = []) {
  return PADIGLIONI.map((codice) => {
    const punti = serie
      .filter((p) => p.codice_padiglione === codice)
      .sort((a, b) => Date.parse(a.inizio) - Date.parse(b.inizio));

    const ingressiEdizione = punti.reduce(
      (totale, p) => totale + (p.ingressi_validi || 0),
      0,
    );

    const conStima = punti.filter((p) => haValore(p.presenti_stimati));

    if (conStima.length === 0) {
      return {
        codice,
        ingressiEdizione,
        ingressiOggi: ingressiEdizione,
        haStima: false,
        presentiUltimo: null,
        presentiOra: null,
        picco: null,
      };
    }

    const ultimo = conStima[conStima.length - 1];

    // A parità di valore viene mantenuto il primo momento.
    const punto = conStima.reduce(
      (max, p) => p.presenti_stimati > max.presenti_stimati ? p : max,
      conStima[0],
    );

    return {
      codice,
      ingressiEdizione,
      ingressiOggi: ingressiEdizione,
      haStima: true,
      presentiUltimo: ultimo.presenti_stimati,
      presentiOra: ultimo.presenti_stimati,
      picco: {
        valore: punto.presenti_stimati,
        inizio: punto.inizio,
      },
    };
  });
}