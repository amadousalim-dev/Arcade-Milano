package it.arsdigital.arcadeapi.scansioni;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Verifica sul server dei contatti «in_verifica» (biglietto sconosciuto o senza fascia al momento dell'invio).
 * Gira ogni CONTATTI_VERIFICA_INTERVALLO (predefinito 10 minuti) e dopo ogni caricamento dei biglietti:
 * <ol>
 *   <li>collega alle scansioni i biglietti arrivati nel frattempo (file di fine giornata);</li>
 *   <li>cancella i contatti di biglietti risultati minorili, ridotti o gratuiti, registrando un'anomalia
 *       senza dati personali;</li>
 *   <li>rende visibili («registrato») i contatti di biglietti adulti.</li>
 * </ol>
 * Se l'API gira in più copie, una sola alla volta fa la verifica (lock di PostgreSQL).
 */
@Service
public class VerificaContatti {

    private static final Logger LOG = LoggerFactory.getLogger(VerificaContatti.class);

    public record Risultato(int scansioniCollegate, int contattiScartati, int contattiVerificati) {}

    private final JdbcClient jdbc;
    private final TransactionTemplate transazione;

    public VerificaContatti(JdbcClient jdbc, TransactionTemplate transazione) {
        this.jdbc = jdbc;
        this.transazione = transazione;
    }

    @Scheduled(fixedDelayString = "${contatti.verifica.intervallo:PT10M}",
               initialDelayString = "${contatti.verifica.intervallo:PT10M}")
    public void verificaPeriodica() {
        Risultato r = verifica();
        if (r != null && (r.scansioniCollegate() + r.contattiScartati() + r.contattiVerificati()) > 0) {
            LOG.info("Verifica contatti: {} scansioni collegate, {} contatti scartati, {} verificati",
                    r.scansioniCollegate(), r.contattiScartati(), r.contattiVerificati());
        }
    }

    /** Restituisce null se un'altra copia dell'API sta già facendo la verifica. */
    public Risultato verifica() {
        return transazione.execute(stato -> {
            boolean mio = jdbc.sql("SELECT pg_try_advisory_xact_lock(hashtextextended('verifica-contatti', 0))")
                    .query(Boolean.class).single();
            if (!mio) {
                return null;
            }

            int collegate = jdbc.sql("""
                    UPDATE arcade.scansione_stand s
                    SET id_biglietto = b.id_biglietto
                    FROM arcade.biglietto b
                    WHERE s.id_biglietto IS NULL
                      AND b.id_biglietto = s.codice_letto
                      AND b.id_edizione = s.id_edizione
                    """).update();

            // Anomalia e cancellazione nella stessa istruzione: o tutte e due o nessuna.
            int scartati = jdbc.sql("""
                    WITH da_scartare AS (
                        SELECT c.id_contatto, c.id_scansione
                        FROM arcade.contatto_stand c
                        JOIN arcade.scansione_stand s ON s.id_scansione = c.id_scansione
                        JOIN arcade.biglietto b ON b.id_biglietto = s.id_biglietto
                        WHERE c.stato = 'in_verifica' AND %s
                        FOR UPDATE OF c
                    ), anomalie AS (
                        INSERT INTO arcade.anomalia_dato
                            (tabella, chiave_record, tipo, descrizione, trattamento, stato, rilevata_il)
                        SELECT 'contatto_stand', 'scansione ' || id_scansione, 'contatto_minore',
                               'Contatto in verifica cancellato: biglietto ridotto, gratuito o con fascia minorile.',
                               'contatto cancellato', 'gestita', now()
                        FROM da_scartare
                    )
                    DELETE FROM arcade.contatto_stand
                    WHERE id_contatto IN (SELECT id_contatto FROM da_scartare)
                    """.formatted(RegolaContatto.CONDIZIONE_SQL)).update();

            int verificati = jdbc.sql("""
                    UPDATE arcade.contatto_stand c
                    SET stato = 'registrato', verificato_il = now()
                    FROM arcade.scansione_stand s
                    JOIN arcade.biglietto b ON b.id_biglietto = s.id_biglietto
                    WHERE c.stato = 'in_verifica'
                      AND s.id_scansione = c.id_scansione
                      AND b.fascia_eta IS NOT NULL
                      AND NOT %s
                    """.formatted(RegolaContatto.CONDIZIONE_SQL)).update();

            return new Risultato(collegate, scartati, verificati);
        });
    }
}
