package it.arsdigital.arcadeapi.scansioni;

import it.arsdigital.arcadeapi.model.EsitoScansione;
import it.arsdigital.arcadeapi.model.ScansioneInput;
import it.arsdigital.arcadeapi.scansioni.StandRepository.Biglietto;
import it.arsdigital.arcadeapi.security.IdentitaEspositore;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * POST /scansioni: registra le visite allo stand. Tutte le decisioni sono del server:
 * <ul>
 *   <li>lo stand deve essere di un contratto attivo dell'espositore del token;</li>
 *   <li>l'utente che ha scansionato è quello del token;</li>
 *   <li>«conteggiata» la decide il server guardando le scansioni di tutti i telefoni;</li>
 *   <li>lo stesso id_client inviato due volte non crea due righe.</li>
 * </ul>
 * Ogni scansione si registra nella sua transazione: una scansione sbagliata non blocca le altre del lotto.
 */
@Service
public class RegistrazioneScansioni {

    static final Duration TOLLERANZA_FUTURO = Duration.ofMinutes(5);
    static final Duration RITARDO_MASSIMO = Duration.ofDays(7);
    static final int LUNGHEZZA_MASSIMA_CODICE = 64;

    private final JdbcClient jdbc;
    private final TransactionTemplate transazione;
    private final StandRepository stand;
    private final Duration finestra;

    public RegistrazioneScansioni(JdbcClient jdbc, TransactionTemplate transazione, StandRepository stand,
                                  @Value("${scansioni.finestra-doppia-visita:PT30M}") Duration finestra) {
        this.jdbc = jdbc;
        this.transazione = transazione;
        this.stand = stand;
        this.finestra = finestra;
    }

    public List<EsitoScansione> registra(List<ScansioneInput> scansioni, IdentitaEspositore chi) {
        // Lo stesso lotto contiene di solito sempre lo stesso stand: lo si controlla una volta sola.
        Map<String, Optional<Integer>> edizionePerStand = new HashMap<>();
        List<EsitoScansione> esiti = new ArrayList<>();
        for (ScansioneInput scansione : scansioni) {
            Optional<Integer> edizione = edizionePerStand.computeIfAbsent(scansione.getCodiceStand(),
                    codice -> stand.edizioneDelloStand(codice, chi.idEspositore()));
            esiti.add(registraUna(scansione, edizione, chi));
        }
        return esiti;
    }

    private EsitoScansione registraUna(ScansioneInput s, Optional<Integer> edizione, IdentitaEspositore chi) {
        UUID idClient = s.getIdClient();
        String codice = s.getCodiceLetto() == null ? "" : s.getCodiceLetto().trim();
        OffsetDateTime ricevutaIl = OffsetDateTime.now(StandRepository.FUSO_ITALIA);
        OffsetDateTime momento = s.getMomento() != null ? s.getMomento() : ricevutaIl;

        if (codice.isEmpty() || codice.length() > LUNGHEZZA_MASSIMA_CODICE) {
            return scartata(idClient, "CODICE_NON_VALIDO");
        }
        // Un momento inventato potrebbe aggirare la regola dei 30 minuti: si accettano solo valori plausibili.
        if (momento.isAfter(ricevutaIl.plus(TOLLERANZA_FUTURO)) || momento.isBefore(ricevutaIl.minus(RITARDO_MASSIMO))) {
            return scartata(idClient, "MOMENTO_NON_VALIDO");
        }
        if (edizione.isEmpty()) {
            return scartata(idClient, "STAND_NON_AUTORIZZATO");
        }
        int idEdizione = edizione.get();
        String codiceStand = s.getCodiceStand();

        return transazione.execute(stato -> {
            // Un solo telefono alla volta per lo stesso biglietto allo stesso stand.
            stand.blocca("scansione|" + idEdizione + "|" + codiceStand + "|" + codice);

            Optional<EsitoScansione> giaRicevuta = esitoEsistente(idClient);
            if (giaRicevuta.isPresent()) {
                return giaRicevuta.get();
            }

            Optional<Biglietto> biglietto = stand.biglietto(codice, idEdizione);
            boolean conteggiata = !visitaGiaContata(idEdizione, codiceStand, codice, momento);

            Optional<Long> inserita = jdbc.sql("""
                    INSERT INTO arcade.scansione_stand
                        (id_edizione, codice_stand, id_biglietto, codice_letto, momento,
                         id_utente, id_client, ricevuta_il, conteggiata)
                    VALUES (:edizione, :stand, :biglietto, :codice, :momento,
                            :utente, :idClient, :ricevutaIl, :conteggiata)
                    ON CONFLICT (id_client) DO NOTHING
                    RETURNING id_scansione
                    """)
                    .param("edizione", idEdizione)
                    .param("stand", codiceStand)
                    .param("biglietto", biglietto.map(Biglietto::idBiglietto).orElse(null))
                    .param("codice", codice)
                    .param("momento", momento)
                    .param("utente", chi.idUtente())
                    .param("idClient", idClient)
                    .param("ricevutaIl", ricevutaIl)
                    .param("conteggiata", conteggiata)
                    .query(Long.class)
                    .optional();
            if (inserita.isEmpty()) {
                // Lo stesso id_client è arrivato nel frattempo con dati diversi: vale la prima riga.
                return esitoEsistente(idClient).orElseThrow();
            }
            return esito(idClient, EsitoScansione.StatoEnum.REGISTRATA, biglietto, conteggiata);
        });
    }

    /**
     * C'è già una visita contata di questo codice a questo stand entro la finestra, prima o dopo?
     * Si guarda anche dopo perché una scansione fatta senza rete può arrivare quando una successiva
     * (di un altro telefono) è già stata contata: in quel caso la visita resta una.
     */
    private boolean visitaGiaContata(int idEdizione, String codiceStand, String codice, OffsetDateTime momento) {
        return jdbc.sql("""
                SELECT EXISTS (
                    SELECT 1 FROM arcade.scansione_stand
                    WHERE id_edizione = :edizione AND codice_stand = :stand AND codice_letto = :codice
                      AND conteggiata
                      AND momento > :dal AND momento < :al)
                """)
                .param("edizione", idEdizione)
                .param("stand", codiceStand)
                .param("codice", codice)
                .param("dal", momento.minus(finestra))
                .param("al", momento.plus(finestra))
                .query(Boolean.class)
                .single();
    }

    /** Se l'id_client è già nel database, l'esito è «duplicata» con i valori salvati la prima volta. */
    private Optional<EsitoScansione> esitoEsistente(UUID idClient) {
        return jdbc.sql("""
                SELECT s.conteggiata, b.id_biglietto, b.fascia_eta, b.tipo_biglietto
                FROM arcade.scansione_stand s
                LEFT JOIN arcade.biglietto b ON b.id_biglietto = s.id_biglietto
                WHERE s.id_client = :idClient
                """)
                .param("idClient", idClient)
                .query((rs, riga) -> {
                    String idBiglietto = rs.getString("id_biglietto");
                    Optional<Biglietto> biglietto = idBiglietto == null
                            ? Optional.empty()
                            : Optional.of(new Biglietto(idBiglietto, rs.getString("fascia_eta"), rs.getString("tipo_biglietto")));
                    return esito(idClient, EsitoScansione.StatoEnum.DUPLICATA, biglietto, rs.getBoolean("conteggiata"));
                })
                .optional();
    }

    private static EsitoScansione esito(UUID idClient, EsitoScansione.StatoEnum stato,
                                        Optional<Biglietto> biglietto, boolean conteggiata) {
        EsitoScansione esito = new EsitoScansione();
        esito.setIdClient(idClient);
        esito.setStato(stato);
        esito.setRiconosciuta(biglietto.isPresent());
        esito.setConteggiata(conteggiata);
        // Codice sconosciuto: il contatto si può proporre, ma resterà «in verifica» finché il biglietto non è noto.
        esito.setProponiContatto(conteggiata && biglietto.map(b -> !b.contattoEscluso()).orElse(true));
        return esito;
    }

    private static EsitoScansione scartata(UUID idClient, String motivo) {
        EsitoScansione esito = new EsitoScansione();
        esito.setIdClient(idClient);
        esito.setStato(EsitoScansione.StatoEnum.SCARTATA);
        esito.setMotivo(motivo);
        return esito;
    }
}
