-- Indici per l'endpoint staff GET /edizioni/{id_edizione}/ingressi/andamento.
-- Migrazione additiva: non modifica né cancella dati.
CREATE INDEX IF NOT EXISTS idx_ingresso_edizione_momento
    ON arcade.ingresso (id_edizione, momento)
    INCLUDE (id_varco, id_biglietto, esito);

CREATE INDEX IF NOT EXISTS idx_ingresso_edizione_biglietto_momento
    ON arcade.ingresso (id_edizione, id_biglietto, momento)
    WHERE esito = 'valido' AND id_biglietto IS NOT NULL;
