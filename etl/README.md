# ETL e simulatore

Il database è quello definito in `database/supabase/migrations/`. Questi script non lo creano: lo usano.

| File | A cosa serve |
|---|---|
| `carica_visita_stand_2025.sql` | Carica `visite_stand_2025.csv` in `arcade.visita_stand` |
| `simulatore_varchi.py` | Simula le letture dei varchi del 2026 per l'affluenza in tempo reale (#32) |

La stringa di connessione in scrittura non va mai nel repository. I file grezzi del cliente restano in `data-raw/`, ignorata da Git.

## Visite agli stand (2025)
```
cd data-raw
psql "$DATABASE_URL" -f ../etl/carica_visita_stand_2025.sql
```
Si ferma se uno stand non esiste, se le scansioni non sono numeri, se ci sono righe duplicate o date fuori dall'edizione. Si può rieseguire: le righe già presenti non si duplicano. Controllare prima l'intestazione del CSV (`head -1`): lo script si aspetta `codice_stand, data, ora, scansioni`.

## Simulatore dei varchi
```
pip install -r requirements.txt
export DATABASE_URL="postgresql://..."        # PowerShell: $env:DATABASE_URL = "..."
python simulatore_varchi.py --passato 120 --continuo
python simulatore_varchi.py --pulisci
```
Scrive letture inventate in `arcade.ingresso` per l'edizione 2026, con `codice_letto` che inizia per `SIM-` e senza biglietto. Non parte se l'edizione ha già ingressi veri. `--pulisci` cancella solo le letture `SIM-`. Da usare sul database di prova, e da pulire prima della fiera.
