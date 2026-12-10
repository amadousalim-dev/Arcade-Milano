package it.arsdigital.arcadeapi.scansioni;

import it.arsdigital.arcadeapi.model.ContattoInput;
import it.arsdigital.arcadeapi.model.EsitoContatto;
import it.arsdigital.arcadeapi.scansioni.StandRepository.Biglietto;
import it.arsdigital.arcadeapi.security.IdentitaEspositore;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * POST /contatti: registra i contatti raccolti allo stand, con la verifica sul server.
 * Regola del cliente: nessun contatto di un minorenne deve arrivare all'espositore.
 * <ul>
 *   <li>biglietto noto e escluso (fascia minorile, ridotto, gratuito per bambini): il contatto non si conserva,
 *       esito «scartato» MINORE_NON_AMMESSO e un'anomalia senza dati personali;</li>
 *   <li>biglietto noto con fascia d'età adulta (o family, B-02): «registrato»;</li>
 *   <li>biglietto sconosciuto o senza fascia: «in_verifica», non visibile all'espositore finché
 *       VerificaContatti non lo controlla con i biglietti caricati dopo.</li>
 * </ul>
 */
@Service
public class RegistrazioneContatti {

    static final String MINORE_NON_AMMESSO = "MINORE_NON_AMMESSO";

    private final JdbcClient jdbc;
    private final TransactionTemplate transazione;
    private final StandRepository stand;

    public RegistrazioneContatti(JdbcClient jdbc, TransactionTemplate transazione, StandRepository stand) {
        this.jdbc = jdbc;
        this.transazione = transazione;
        this.stand = stand;
    }

    private record Scansione(long idScansione, int idEdizione, String codiceStand, String codiceLetto) {}

    public List<EsitoContatto> registra(List<ContattoInput> contatti, IdentitaEspositore chi) {
        Map<String, Optional<Integer>> edizionePerStand = new HashMap<>();
        List<EsitoContatto> esiti = new ArrayList<>();
        for (ContattoInput contatto : contatti) {
            Optional<Integer> edizione = edizionePerStand.computeIfAbsent(contatto.getCodiceStand(),
                    codice -> stand.edizioneDelloStand(codice, chi.idEspositore()));
            esiti.add(registraUno(contatto, edizione, chi));
        }
        return esiti;
    }

    private EsitoContatto registraUno(ContattoInput c, Optional<Integer> edizione, IdentitaEspositore chi) {
        UUID idClient = c.getIdClient();
        OffsetDateTime adesso = OffsetDateTime.now(StandRepository.FUSO_ITALIA);
        OffsetDateTime momento = c.getMomento() != null ? c.getMomento() : adesso;
        String fascia = c.getFasciaEta() != null ? c.getFasciaEta().getValue() : null;

        if (!Boolean.TRUE.equals(c.getConsensoMarketing())) {
            return scartato(idClient, "CONSENSO_MANCANTE");
        }
        if (!Boolean.TRUE.equals(c.getMaggiorenneDichiarato())) {
            return scartato(idClient, "MAGGIORE_ETA_NON_DICHIARATA");
        }
        if (momento.isAfter(adesso.plus(RegistrazioneScansioni.TOLLERANZA_FUTURO))
                || momento.isBefore(adesso.minus(RegistrazioneScansioni.RITARDO_MASSIMO))) {
            return scartato(idClient, "MOMENTO_NON_VALIDO");
        }
        if (edizione.isEmpty()) {
            return scartato(idClient, "STAND_NON_AUTORIZZATO");
        }
        int idEdizione = edizione.get();

        return transazione.execute(stato -> {
            stand.blocca("contatto|" + idClient);

            Optional<EsitoContatto> giaRicevuto = esitoEsistente(idClient);
            if (giaRicevuto.isPresent()) {
                return giaRicevuto.get();
            }
            if (fascia != null && RegolaContatto.FASCE_MINORILI.contains(fascia)) {
                registraAnomalia("id_client " + idClient, "fascia d'età minorile indicata nell'app");
                return scartato(idClient, MINORE_NON_AMMESSO);
            }
            if (!informativaEsiste(c.getIdInformativa())) {
                return scartato(idClient, "INFORMATIVA_NON_VALIDA");
            }
            Optional<Scansione> scansione = scansione(c.getIdClientScansione());
            if (scansione.isEmpty()) {
                // L'app invia prima le scansioni: se manca, può riprovare dopo averla inviata.
                return scartato(idClient, "SCANSIONE_NON_TROVATA");
            }
            Scansione s = scansione.get();
            if (s.idEdizione() != idEdizione || !s.codiceStand().equals(c.getCodiceStand())) {
                return scartato(idClient, "STAND_NON_AUTORIZZATO");
            }

            Optional<Biglietto> biglietto = stand.biglietto(s.codiceLetto(), idEdizione);
            if (biglietto.isPresent() && biglietto.get().contattoEscluso()) {
                registraAnomalia("scansione " + s.idScansione(), "biglietto ridotto, gratuito o con fascia minorile");
                return scartato(idClient, MINORE_NON_AMMESSO);
            }
            boolean verificato = biglietto.isPresent() && biglietto.get().fasciaEta() != null;
            String statoContatto = verificato ? "registrato" : "in_verifica";
            String idContatto = "APP-" + idClient.toString().replace("-", "").toUpperCase(Locale.ROOT);

            int righe = jdbc.sql("""
                    INSERT INTO arcade.contatto_stand
                        (id_contatto, id_edizione, codice_stand, id_espositore, momento, email, fascia_eta,
                         provincia, consenso_marketing, interesse, id_informativa, maggiorenne_dichiarato,
                         id_scansione, scadenza_conservazione, id_client, stato, verificato_il)
                    VALUES
                        (:idContatto, :edizione, :stand, :espositore, :momento, :email, :fascia,
                         :provincia, true, :interesse, :informativa, true,
                         :idScansione, :scadenza, :idClient, :stato, :verificatoIl)
                    ON CONFLICT (id_client) DO NOTHING
                    """)
                    .param("idContatto", idContatto)
                    .param("edizione", idEdizione)
                    .param("stand", c.getCodiceStand())
                    .param("espositore", chi.idEspositore())
                    .param("momento", momento)
                    .param("email", c.getEmail().trim().toLowerCase(Locale.ROOT))
                    .param("fascia", fascia)
                    .param("provincia", c.getProvincia())
                    .param("interesse", c.getInteresse() != null ? c.getInteresse().getValue() : null)
                    .param("informativa", c.getIdInformativa())
                    .param("idScansione", s.idScansione())
                    // Conservazione fino al 31/12 del secondo anno dopo la fiera (id_edizione è l'anno).
                    .param("scadenza", LocalDate.of(idEdizione + 2, 12, 31))
                    .param("idClient", idClient)
                    .param("stato", statoContatto)
                    .param("verificatoIl", verificato ? adesso : null)
                    .update();
            if (righe == 0) {
                return esitoEsistente(idClient).orElseThrow();
            }
            EsitoContatto esito = new EsitoContatto();
            esito.setIdClient(idClient);
            esito.setIdContatto(idContatto);
            esito.setStato(verificato ? EsitoContatto.StatoEnum.REGISTRATO : EsitoContatto.StatoEnum.IN_VERIFICA);
            return esito;
        });
    }

    private Optional<EsitoContatto> esitoEsistente(UUID idClient) {
        return jdbc.sql("SELECT id_contatto FROM arcade.contatto_stand WHERE id_client = :idClient")
                .param("idClient", idClient)
                .query(String.class)
                .optional()
                .map(idContatto -> {
                    EsitoContatto esito = new EsitoContatto();
                    esito.setIdClient(idClient);
                    esito.setIdContatto(idContatto);
                    esito.setStato(EsitoContatto.StatoEnum.DUPLICATO);
                    return esito;
                });
    }

    private boolean informativaEsiste(Integer idInformativa) {
        return idInformativa != null && jdbc.sql(
                        "SELECT EXISTS (SELECT 1 FROM arcade.informativa_privacy WHERE id_informativa = :id)")
                .param("id", idInformativa)
                .query(Boolean.class)
                .single();
    }

    private Optional<Scansione> scansione(UUID idClientScansione) {
        if (idClientScansione == null) {
            return Optional.empty();
        }
        return jdbc.sql("""
                SELECT id_scansione, id_edizione, codice_stand, codice_letto
                FROM arcade.scansione_stand WHERE id_client = :idClient
                """)
                .param("idClient", idClientScansione)
                .query((rs, riga) -> new Scansione(rs.getLong("id_scansione"), rs.getInt("id_edizione"),
                        rs.getString("codice_stand"), rs.getString("codice_letto")))
                .optional();
    }

    /** Anomalia senza dati personali: si annota solo quale scansione o invio ha prodotto lo scarto. */
    private void registraAnomalia(String chiaveRecord, String causa) {
        jdbc.sql("""
                INSERT INTO arcade.anomalia_dato (tabella, chiave_record, tipo, descrizione, trattamento, stato, rilevata_il)
                SELECT 'contatto_stand', :chiave, 'contatto_minore', :descrizione,
                       'contatto non conservato', 'gestita', now()
                -- un invio ripetuto non crea una seconda anomalia
                WHERE NOT EXISTS (
                    SELECT 1 FROM arcade.anomalia_dato
                    WHERE tabella = 'contatto_stand' AND tipo = 'contatto_minore' AND chiave_record = :chiave)
                """)
                .param("chiave", chiaveRecord)
                .param("descrizione", "Contatto scartato alla ricezione: " + causa + ".")
                .update();
    }

    private static EsitoContatto scartato(UUID idClient, String motivo) {
        EsitoContatto esito = new EsitoContatto();
        esito.setIdClient(idClient);
        esito.setStato(EsitoContatto.StatoEnum.SCARTATO);
        esito.setMotivo(motivo);
        return esito;
    }
}
