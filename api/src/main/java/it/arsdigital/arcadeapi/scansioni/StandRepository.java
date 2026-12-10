package it.arsdigital.arcadeapi.scansioni;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Letture comuni a scansioni e contatti: stand dell'espositore e biglietti. */
@Repository
public class StandRepository {

    static final ZoneId FUSO_ITALIA = ZoneId.of("Europe/Rome");
    /** Dopo la fine della fiera le scansioni rimaste sui telefoni possono arrivare ancora per qualche giorno. */
    static final int GIORNI_DOPO_LA_FIERA = 7;

    public record Biglietto(String idBiglietto, String fasciaEta, String tipoBiglietto) {
        boolean contattoEscluso() {
            return RegolaContatto.escluso(fasciaEta, tipoBiglietto);
        }
    }

    private final JdbcClient jdbc;

    public StandRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /**
     * L'edizione in cui l'espositore ha un contratto attivo su quello stand, se la fiera non è finita da più
     * di una settimana. Vuoto = lo stand non è suo: la scansione o il contatto si scartano.
     */
    public Optional<Integer> edizioneDelloStand(String codiceStand, String idEspositore) {
        return jdbc.sql("""
                SELECT c.id_edizione
                FROM arcade.contratto c
                JOIN arcade.edizione e ON e.id_edizione = c.id_edizione
                WHERE c.codice_stand = :stand
                  AND c.id_espositore = :espositore
                  AND c.stato = 'attivo'
                  AND e.data_fine >= :limite
                ORDER BY c.id_edizione DESC
                LIMIT 1
                """)
                .param("stand", codiceStand)
                .param("espositore", idEspositore)
                .param("limite", LocalDate.now(FUSO_ITALIA).minusDays(GIORNI_DOPO_LA_FIERA))
                .query(Integer.class)
                .optional();
    }

    public record StandDellEspositore(int idEdizione, List<String> stand) {}

    /**
     * Gli stand che l'espositore può scansionare: contratti attivi dell'edizione più recente
     * non conclusa da più di una settimana (stessa regola di edizioneDelloStand).
     */
    public Optional<StandDellEspositore> standDellEspositore(String idEspositore) {
        List<Map.Entry<Integer, String>> righe = jdbc.sql("""
                SELECT c.id_edizione, c.codice_stand
                FROM arcade.contratto c
                JOIN arcade.edizione e ON e.id_edizione = c.id_edizione
                WHERE c.id_espositore = :espositore
                  AND c.stato = 'attivo'
                  AND e.data_fine >= :limite
                ORDER BY c.id_edizione DESC, c.codice_stand
                """)
                .param("espositore", idEspositore)
                .param("limite", LocalDate.now(FUSO_ITALIA).minusDays(GIORNI_DOPO_LA_FIERA))
                .query((rs, riga) -> Map.entry(rs.getInt("id_edizione"), rs.getString("codice_stand")))
                .list();
        if (righe.isEmpty()) {
            return Optional.empty();
        }
        int edizione = righe.get(0).getKey();
        return Optional.of(new StandDellEspositore(edizione, righe.stream()
                .filter(r -> r.getKey() == edizione).map(Map.Entry::getValue).toList()));
    }

    /** Il biglietto con quel codice nell'edizione, se la biglietteria lo conosce già. */
    public Optional<Biglietto> biglietto(String codice, int idEdizione) {
        return jdbc.sql("""
                SELECT id_biglietto, fascia_eta, tipo_biglietto
                FROM arcade.biglietto
                WHERE id_biglietto = :codice AND id_edizione = :edizione
                """)
                .param("codice", codice)
                .param("edizione", idEdizione)
                .query((rs, riga) -> new Biglietto(
                        rs.getString("id_biglietto"), rs.getString("fascia_eta"), rs.getString("tipo_biglietto")))
                .optional();
    }

    /**
     * Blocca, fino alla fine della transazione, chi lavora sulla stessa chiave (per esempio stesso stand e stesso
     * biglietto). Due telefoni che inviano insieme la stessa visita vengono così serviti uno dopo l'altro.
     */
    public void blocca(String chiave) {
        jdbc.sql("SELECT 1 FROM pg_advisory_xact_lock(hashtextextended(:chiave, 0))")
                .param("chiave", chiave)
                .query(Integer.class)
                .single();
    }
}
