export const PADIGLIONI = ['P1', 'P2', 'P3'];

const haValore = (n) => Number.isFinite(n);

export function riepilogaPadiglioni(serie = [], opzioni = {}) {
  const { momento = null, soloNonZero = false } = opzioni;

  return PADIGLIONI.map((codice) => {
    const punti = serie
      .filter((p) => p.codice_padiglione === codice)
      .sort((a, b) => Date.parse(a.inizio) - Date.parse(b.inizio));

    const ingressiEdizione = punti.reduce(
      (totale, p) => totale + (p.ingressi_validi || 0),
      0,
    );

    const conStima = punti.filter((p) =>
      haValore(p.presenti_stimati) &&
      (momento === null || Date.parse(p.inizio) <= momento)
    );

    const disponibili = soloNonZero
      ? conStima.filter((p) => p.presenti_stimati > 0)
      : conStima;

    const ultimo = disponibili[disponibili.length - 1];

    const punto = conStima.length
      ? conStima.reduce(
          (max, p) => p.presenti_stimati > max.presenti_stimati ? p : max,
          conStima[0],
        )
      : null;

    return {
      codice,
      ingressiEdizione,
      ingressiOggi: ingressiEdizione,
      haStima: Boolean(ultimo),
      presentiUltimo: ultimo?.presenti_stimati ?? null,
      presentiOra: ultimo?.presenti_stimati ?? null,
      picco: punto
        ? { valore: punto.presenti_stimati, inizio: punto.inizio }
        : null,
    };
  });
}
