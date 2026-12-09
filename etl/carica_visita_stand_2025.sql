-- Carica visite_stand_2025.csv in arcade.visita_stand (struttura reale: migrazione 20261129132358).
--
-- Uso, dalla cartella che contiene il CSV (con la stringa di connessione in scrittura):
--   psql "$DATABASE_URL" -f carica_visita_stand_2025.sql
--
-- Prima di lanciarlo controlla l'intestazione:  head -1 visite_stand_2025.csv
-- Questo script si aspetta 4 colonne: codice_stand, data, ora, scansioni.
-- Se il CSV ha anche una colonna sulle righe escluse dai calcoli, aggiungila a stg_visite,
-- alla \copy e all'INSERT (visita_stand.esclusa, predefinito false).
-- Rieseguibile: le righe già presenti non vengono duplicate.

\set ON_ERROR_STOP on
\set id_edizione 2025

BEGIN;

CREATE TEMP TABLE stg_visite (
    codice_stand text, data text, ora text, scansioni text
) ON COMMIT DROP;

\copy stg_visite FROM 'visite_stand_2025.csv' WITH (FORMAT csv, HEADER true)

-- Controlli: il caricamento si ferma se trova uno di questi problemi
DO $$
DECLARE n int;
BEGIN
  SELECT count(*) INTO n FROM stg_visite s LEFT JOIN arcade.stand t USING (codice_stand)
   WHERE t.codice_stand IS NULL;
  IF n > 0 THEN RAISE EXCEPTION '% righe con codice_stand inesistente', n; END IF;

  SELECT count(*) INTO n FROM stg_visite WHERE scansioni !~ '^[0-9]+$';
  IF n > 0 THEN RAISE EXCEPTION '% righe con scansioni non numeriche', n; END IF;

  SELECT count(*) INTO n FROM (SELECT 1 FROM stg_visite GROUP BY codice_stand, data, ora HAVING count(*) > 1) d;
  IF n > 0 THEN RAISE EXCEPTION '% combinazioni stand/data/ora duplicate', n; END IF;

  SELECT count(*) INTO n FROM stg_visite WHERE data::date NOT BETWEEN
         (SELECT data_inizio FROM arcade.edizione WHERE id_edizione = 2025)
     AND (SELECT data_fine   FROM arcade.edizione WHERE id_edizione = 2025);
  IF n > 0 THEN RAISE EXCEPTION '% righe con data fuori dall''edizione 2025', n; END IF;
END $$;

INSERT INTO arcade.visita_stand (id_edizione, codice_stand, data, ora, scansioni)
SELECT :id_edizione, s.codice_stand, s.data::date, s.ora::time, s.scansioni::int
FROM stg_visite s
ON CONFLICT (id_edizione, codice_stand, data, ora) DO NOTHING;

-- Riepilogo da confrontare con il CSV (righe e somma delle scansioni)
SELECT count(*) AS righe, sum(scansioni) AS scansioni_totali, count(DISTINCT codice_stand) AS stand
FROM arcade.visita_stand WHERE id_edizione = :id_edizione;

COMMIT;
