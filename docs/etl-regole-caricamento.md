# ETL: regole di caricamento e ipotesi da comunicare al cliente

## Regole sui pagamenti

| Caso nel file del cliente | Cosa fa il caricamento | Perché |
|---|---|---|
| **Acconto senza data di pagamento**, saldo pagato | L'acconto si considera pagato **alla data del saldo**, con `data_dedotta = true`. | Se il saldo è stato pagato, l'acconto è stato necessariamente pagato prima o insieme. La data è dedotta, non letta. |
| **Saldo senza data di pagamento** | Resta **non pagato**, `pagato_il` vuoto. | Manca il dato nel file del cliente: non si inventa. **Ipotesi da comunicare al cliente.** |

**Effetto sul report.** I saldi senza data risultano **credito aperto** (8 casi: 3 del 2024 e 5 del 2025). Se il cliente conferma che erano pagati, basta ricevere le date e ricaricare: nessuna modifica alle regole.

```sql
-- Verifica (sola lettura): casi che violano la regola (attesi: 0 righe)
SELECT a.id_contratto, a.pagato_il AS acconto_pagato_il, a.data_dedotta, s.pagato_il AS saldo_pagato_il
FROM arcade.pagamento a
JOIN arcade.pagamento s ON s.id_contratto = a.id_contratto AND s.tipo = 'saldo'
WHERE a.tipo = 'acconto' AND s.pagato_il IS NOT NULL
  AND ( (a.pagato_il IS NULL)                                      -- acconto senza data nonostante il saldo pagato
     OR (a.data_dedotta AND a.pagato_il IS DISTINCT FROM s.pagato_il) );  -- data dedotta diversa da quella del saldo

-- I saldi senza data che risultano crediti aperti (attesi: 8, di cui 3 nel 2024 e 5 nel 2025)
SELECT id_edizione, count(*) FROM arcade.v_crediti_aperti WHERE tipo = 'saldo' GROUP BY 1 ORDER BY 1;
```

`arcade.v_pagamento_stato` calcola lo stato di ogni pagamento e `arcade.v_crediti_aperti` raccoglie quelli «scaduto».

`data_dedotta = true` segnala nel report e nel portale che la data non è quella reale (si può mostrare con la dicitura «data dedotta»).

## Importi scontati: quale campo confrontare

- Le righe di **contratti e preventivi** (`riga_contratto`, `riga_preventivo`) sono a **prezzo di listino**.
- La loro somma va confrontata con **`imponibile_listino_eur`**.
- **`imponibile_eur`** è già scontato: confrontarlo con la somma delle righe produce falsi errori.
- Controllo corretto: `imponibile_eur = imponibile_listino_eur × (1 − sconto_pct)`, arrotondato al centesimo.

```sql
-- righe contratto vs listino (deve dare 0 righe)
SELECT c.id_contratto, c.imponibile_listino_eur, sum(r.importo_eur) AS somma_righe
FROM arcade.contratto c JOIN arcade.riga_contratto r USING (id_contratto)
GROUP BY c.id_contratto, c.imponibile_listino_eur
HAVING abs(sum(r.importo_eur) - c.imponibile_listino_eur) > 0.02;
```

## Da aggiungere al glossario (`docs/glossario-kpi.md`)

> **Credito aperto.** Importo di un pagamento scaduto e non pagato (acconto o saldo, non annullato). Un saldo senza data di pagamento nel file del cliente è considerato non pagato (ipotesi in attesa di conferma).
>
> **Data dedotta.** Data di pagamento non presente nel file del cliente e ricavata da una regola: per un acconto senza data, con saldo pagato, è la data del saldo.
>
> **Imponibile di listino.** Somma delle righe di un contratto o preventivo a prezzo di listino, prima dello sconto. L'**imponibile** è il valore già scontato.
