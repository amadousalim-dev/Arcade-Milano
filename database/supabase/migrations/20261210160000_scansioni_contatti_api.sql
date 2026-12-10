-- Registrazione di visite e contatti tramite l'API (POST /scansioni, POST /contatti).
-- Migrazione additiva: aggiunge colonne con valori predefiniti, un vincolo e indici,
-- e ridefinisce una vista con le stesse colonne. Non cancella e non modifica dati.

-- 1) contatto_stand: invio ripetibile e stato della verifica sul server.
--    id_client: generato dall'app; se l'invio si ripete, il contatto non si duplica.
--    stato: 'registrato' (visibile all'espositore) o 'in_verifica' (biglietto non ancora
--    noto: non si mostra finché il server non lo ha controllato).
--    I contatti già presenti restano 'registrato' e con id_client vuoto.
ALTER TABLE arcade.contatto_stand ADD COLUMN IF NOT EXISTS id_client uuid;
ALTER TABLE arcade.contatto_stand ADD COLUMN IF NOT EXISTS stato text NOT NULL DEFAULT 'registrato';
-- verificato_il esiste già nel database condiviso (change request D-60): qui si aggiunge
-- solo se manca, così la migrazione funziona anche su un database creato da zero.
ALTER TABLE arcade.contatto_stand ADD COLUMN IF NOT EXISTS verificato_il timestamp with time zone;

ALTER TABLE arcade.contatto_stand
  ADD CONSTRAINT contatto_stand_stato_check CHECK (stato IN ('registrato', 'in_verifica'));

CREATE UNIQUE INDEX IF NOT EXISTS ux_contatto_stand_id_client
  ON arcade.contatto_stand (id_client);

-- Il controllo periodico legge solo i contatti ancora da verificare.
CREATE INDEX IF NOT EXISTS ix_contatto_stand_in_verifica
  ON arcade.contatto_stand (id_scansione)
  WHERE stato = 'in_verifica';

-- 2) scansione_stand: ricerca della visita già contata (stesso stand, stesso codice,
--    entro la finestra di 30 minuti) senza leggere tutte le scansioni dello stand.
CREATE INDEX IF NOT EXISTS ix_scansione_stand_doppia_visita
  ON arcade.scansione_stand (id_edizione, codice_stand, codice_letto, momento)
  WHERE conteggiata;

-- Scansioni di codici non ancora in biglietteria, da ricollegare quando arriva il file.
CREATE INDEX IF NOT EXISTS ix_scansione_stand_senza_biglietto
  ON arcade.scansione_stand (codice_letto)
  WHERE id_biglietto IS NULL;

-- 3) Il conteggio per stand mostra solo i contatti verificati (stesse colonne di prima).
CREATE OR REPLACE VIEW arcade.v_contatti_stand_conteggio AS
SELECT id_edizione,
       codice_stand,
       id_espositore,
       count(*) AS contatti,
       count(*) FILTER (WHERE consenso_marketing) AS contatti_con_consenso
FROM arcade.contatto_stand
WHERE stato = 'registrato'
GROUP BY id_edizione, codice_stand, id_espositore;
