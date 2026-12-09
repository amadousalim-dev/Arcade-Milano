# Registro delle anomalie dei dati

Le anomalie sono **registrate e spiegate, non nascoste**: stanno nella tabella `arcade.anomalia_dato` (non contiene dati personali, solo la chiave del record). Questo file ne è la copia leggibile per il gruppo e per il cliente.

| Campo | Significato |
|---|---|
| `tabella`, `chiave_record` | dove si trova il dato e quale riga |
| `tipo` | categoria dell'anomalia |
| `descrizione`, `trattamento` | cosa non torna e come lo abbiamo gestito |
| `stato` | `aperta` (da lavorare), `da_confermare` (serve il cliente), `gestita` (chiusa) |

## Anomalie ancora aperte

> Da compilare con i dati veri: eseguire la query qui sotto sul database e incollare il risultato nella tabella. Per ogni riga indicare se si risolve **con i file originali** (nostro lavoro) o **va chiesta al cliente**.

```sql
SELECT id_anomalia, tabella, chiave_record, tipo, trattamento, stato
FROM arcade.anomalia_dato
WHERE stato IN ('aperta', 'da_confermare')
ORDER BY tipo, tabella;
```

Per generare le righe della tabella già in formato Markdown:

```sql
SELECT format('| %s | %s | %s | %s | %s | | |',
              id_anomalia, tabella, chiave_record, tipo, coalesce(trattamento, ''))
FROM arcade.anomalia_dato
WHERE stato IN ('aperta', 'da_confermare')
ORDER BY tipo, tabella;
```

| id | Tabella | Chiave | Tipo | Trattamento attuale | Come si risolve (file originali / cliente) | Stato |
|---|---|---|---|---|---|---|
| | | | | | | |

## Regole generali

- Un dato mancante **non si inventa**: resta vuoto e si registra. Le uniche deduzioni ammesse sono quelle scritte in `docs/etl-regole-caricamento.md` (per esempio `data_dedotta`).
- Le anomalie sui contatti non contengono mai email o altri dati personali.
- Ogni anomalia chiusa passa a `gestita` con il trattamento scritto: niente cancellazioni.
- Le ipotesi che cambiano i numeri del report vanno comunicate al cliente e registrate nel decision-log.
