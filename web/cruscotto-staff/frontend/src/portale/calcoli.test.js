import { describe, it, expect } from 'vitest';
import {
  decodificaToken, maschera, giorniDisponibili, serieGiorno, assePulito,
  variazione, contattiPer100Visite, filtraContatti, valoriDistinti, edizioneConclusa,
  cellaCsv, contattiCsv, nomeFileContatti,
} from './calcoli.js';

const b64 = (o) => Buffer.from(JSON.stringify(o)).toString('base64url');

describe('decodificaToken', () => {
  it('legge i claim dal payload', () => {
    const t = `${b64({ alg: 'HS256' })}.${b64({ ruolo: 'espositore', id_espositore: 'ESP019' })}.x`;
    expect(decodificaToken(t)).toMatchObject({ ruolo: 'espositore', id_espositore: 'ESP019' });
  });
  it('restituisce null se il token non è valido', () => {
    expect(decodificaToken('non-un-token')).toBeNull();
    expect(decodificaToken('')).toBeNull();
  });
});

describe('maschera', () => {
  it('nasconde la parte locale', () => expect(maschera('mario@esempio.test')).toBe('m•••@esempio.test'));
  it('non rompe con valori anomali', () => expect(maschera(null)).toBe('•••'));
});

describe('serieGiorno', () => {
  const visite = [
    { data: '2025-12-19', ora: '10:00', scansioni: 4 },
    { data: '2025-12-19', ora: '10:00', scansioni: 1 },
    { data: '2025-12-20', ora: '11:00', scansioni: 9 },
  ];
  const media = [
    { data: '2025-12-19', ora: '10:00', media_scansioni: 3.5, stand_nel_campione: 20 },
    { data: '2025-12-19', ora: '11:00', media_scansioni: null, stand_nel_campione: 3 },
  ];
  it('somma le scansioni della stessa ora e riempie le ore vuote con zero', () => {
    const s = serieGiorno(visite, media, '2025-12-19');
    expect(s).toHaveLength(10);
    expect(s.find((r) => r.ora === '10:00')).toEqual({ ora: '10:00', valore: 5, media: 3.5 });
    expect(s.find((r) => r.ora === '09:00')).toEqual({ ora: '09:00', valore: 0, media: null });
  });
  it('la media nulla (meno di 5 stand) resta nulla, non diventa zero', () => {
    expect(serieGiorno(visite, media, '2025-12-19').find((r) => r.ora === '11:00').media).toBeNull();
  });
  it('elenca i giorni in ordine', () => expect(giorniDisponibili(visite)).toEqual(['2025-12-19', '2025-12-20']));
});

describe('assePulito', () => {
  it('produce tacche intere equidistanti', () => {
    expect(assePulito(5)).toEqual({ massimo: 8, tacche: [0, 2, 4, 6, 8] });
    expect(assePulito(0)).toEqual({ massimo: 4, tacche: [0, 1, 2, 3, 4] });
    expect(assePulito(212).tacche).toEqual([0, 53, 106, 159, 212]);
  });
});

describe('indicatori', () => {
  it('variazione percentuale', () => {
    expect(variazione(150, 100)).toBe(50);
    expect(variazione(80, 100)).toBe(-20);
  });
  it('variazione non calcolabile senza edizione precedente', () => {
    expect(variazione(10, null)).toBeNull();
    expect(variazione(10, 0)).toBeNull();
    expect(variazione(null, 10)).toBeNull();
  });
  it('contatti ogni 100 visite', () => {
    expect(contattiPer100Visite(5, 212)).toBe(2.4);
    expect(contattiPer100Visite(5, null)).toBeNull();
    expect(contattiPer100Visite(0, 100)).toBe(0);
  });
});

describe('filtraContatti', () => {
  const c = [
    { email: 'a@x.test', provincia: 'MI', interesse: 'newsletter', fascia_eta: '18-24', codice_stand: 'P2-A03' },
    { email: 'b@y.test', provincia: 'TO', interesse: 'evento', fascia_eta: '25-34', codice_stand: 'P2-A03' },
    { email: 'c@y.test', provincia: null, interesse: null, fascia_eta: null, codice_stand: 'P2-A03' },
  ];
  it('filtra per interesse e fascia', () => {
    expect(filtraContatti(c, { interesse: 'evento' })).toHaveLength(1);
    expect(filtraContatti(c, { fascia: '18-24' })).toHaveLength(1);
  });
  it('cerca nel testo senza distinguere maiuscole e gestisce i campi vuoti', () => {
    expect(filtraContatti(c, { testo: 'Y.TEST' })).toHaveLength(2);
    expect(filtraContatti(c, { testo: 'to' })).toHaveLength(1);
  });
  it('senza filtri restituisce tutto', () => expect(filtraContatti(c)).toHaveLength(3));
  it('valori distinti ignora i nulli', () => expect(valoriDistinti(c, 'interesse')).toEqual(['evento', 'newsletter']));
});

describe('edizioneConclusa', () => {
  it('2026 non conclusa prima del 21/12/2026', () => {
    expect(edizioneConclusa(2026, new Date('2026-12-11T10:00:00'))).toBe(false);
    expect(edizioneConclusa(2026, new Date('2026-12-20T23:00:00'))).toBe(false);
    expect(edizioneConclusa(2026, new Date('2026-12-21T08:00:00'))).toBe(true);
  });
  it('edizioni passate concluse', () => {
    expect(edizioneConclusa(2025, new Date('2026-12-11T10:00:00'))).toBe(true);
    expect(edizioneConclusa(2024, new Date('2026-12-11T10:00:00'))).toBe(true);
  });
});

describe('esportazione CSV dei contatti', () => {
  const contatti = [
    { momento: '2025-12-19T10:15:00Z', codice_stand: 'A12', email: 'mario@esempio.it', fascia_eta: '25-34', provincia: 'MI', interesse: 'Giochi' },
    { momento: '2025-12-19T11:00:00Z', codice_stand: 'A12', email: 'x@esempio.it', fascia_eta: null, provincia: 'TO', interesse: 'a;b "c"' },
  ];

  it('intestazione, una riga per contatto, separatore ; e BOM', () => {
    const csv = contattiCsv(contatti);
    expect(csv.startsWith('\ufeff')).toBe(true);
    const righe = csv.slice(1).trim().split('\r\n');
    expect(righe).toHaveLength(3);
    expect(righe[0]).toBe('Data e ora;Stand;E-mail;Fascia d\u2019et\u00e0;Provincia;Interesse');
    expect(righe[1]).toBe('2025-12-19T10:15:00Z;A12;mario@esempio.it;25-34;MI;Giochi');
  });

  it('valori nulli vuoti, virgolette e ; protetti', () => {
    const riga = contattiCsv(contatti).trim().split('\r\n')[2];
    expect(riga).toBe('2025-12-19T11:00:00Z;A12;x@esempio.it;;TO;"a;b ""c"""');
  });

  it('le celle che sembrano formule non vengono eseguite da Excel', () => {
    expect(cellaCsv('=HYPERLINK("x")')).toBe(`"'=HYPERLINK(""x"")"`);
    expect(cellaCsv('+39')).toBe(`"'+39"`);
    expect(cellaCsv('@cmd')).toBe(`"'@cmd"`);
    expect(cellaCsv('-1')).toBe(`"'-1"`);
  });

  it('nessun contatto: solo intestazione', () => {
    expect(contattiCsv([]).trim().split('\r\n')).toHaveLength(1);
  });

  it('nome del file pulito', () => {
    expect(nomeFileContatti('ESP019', 2025)).toBe('contatti_ESP019_2025.csv');
    expect(nomeFileContatti('../x y', 2026)).toBe('contatti_xy_2026.csv');
  });
});
