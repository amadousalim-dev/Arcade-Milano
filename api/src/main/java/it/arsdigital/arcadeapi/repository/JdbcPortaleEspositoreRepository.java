package it.arsdigital.arcadeapi.repository;

import it.arsdigital.arcadeapi.model.Contatto;
import it.arsdigital.arcadeapi.model.MediaPadiglione;
import it.arsdigital.arcadeapi.model.VisitaOra;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;

@Repository
public class JdbcPortaleEspositoreRepository implements PortaleEspositoreRepository {

    /** Sotto questo numero di stand la media del padiglione non si mostra (non far risalire ai concorrenti). */
    static final int MINIMO_STAND_PER_LA_MEDIA = 5;

    private static final ZoneId ROMA = ZoneId.of("Europe/Rome");

    /**
     * Visite di tutti gli stand dell'edizione, per stand, giorno e ora.
     * 2025: tabella visita_stand (righe escluse non contano). 2026: scansioni conteggiate.
     */
    private static final String VISITE = """
        SELECT vs.codice_stand, vs.data,
               make_time(EXTRACT(HOUR FROM vs.ora)::int, 0, 0) AS ora,
               vs.scansioni::bigint AS scansioni
        FROM arcade.visita_stand vs
        WHERE vs.id_edizione = :idEdizione AND NOT vs.esclusa
        UNION ALL
        SELECT ss.codice_stand,
               (ss.momento AT TIME ZONE 'Europe/Rome')::date,
               make_time(EXTRACT(HOUR FROM (ss.momento AT TIME ZONE 'Europe/Rome'))::int, 0, 0),
               COUNT(*)::bigint
        FROM arcade.scansione_stand ss
        WHERE ss.id_edizione = :idEdizione AND ss.conteggiata
        GROUP BY ss.codice_stand,
                 (ss.momento AT TIME ZONE 'Europe/Rome')::date,
                 EXTRACT(HOUR FROM (ss.momento AT TIME ZONE 'Europe/Rome'))::int
        """;

    /** Gli stand dell'espositore nell'edizione: quelli dei suoi contratti attivi. */
    private static final String STAND_DELL_ESPOSITORE = """
        SELECT c.codice_stand FROM arcade.contratto c
        WHERE c.id_espositore = :idEspositore AND c.id_edizione = :idEdizione AND c.stato = 'attivo'
        """;

    private static final String CONTATTI_VISIBILI = """
        FROM arcade.contatto_stand c
        WHERE c.id_espositore = :idEspositore AND c.id_edizione = :idEdizione
          AND c.consenso_marketing IS TRUE
          AND c.verificato_il IS NOT NULL
          AND c.email IS NOT NULL
          AND c.fascia_eta IN ('18-24', '25-34', '35-44', '45+')
        """;

    private final JdbcClient jdbc;

    public JdbcPortaleEspositoreRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public boolean espositoreEsiste(String idEspositore) {
        return jdbc.sql("SELECT EXISTS (SELECT 1 FROM arcade.espositore WHERE id_espositore = :id)")
                .param("id", idEspositore).query(Boolean.class).single();
    }

    @Override
    public boolean edizioneEsiste(int idEdizione) {
        return jdbc.sql("SELECT EXISTS (SELECT 1 FROM arcade.edizione WHERE id_edizione = :id)")
                .param("id", idEdizione).query(Boolean.class).single();
    }

    @Override
    public RiepilogoDati riepilogo(String idEspositore, int idEdizione) {
        String codiceStand = jdbc.sql(STAND_DELL_ESPOSITORE + " ORDER BY c.codice_stand LIMIT 1")
                .param("idEspositore", idEspositore).param("idEdizione", idEdizione)
                .query(String.class).optional().orElse(null);
        Totali corrente = totaliVisite(idEspositore, idEdizione);
        Totali precedente = totaliVisite(idEspositore, idEdizione - 1);
        int contatti = jdbc.sql("SELECT COUNT(*)::int " + CONTATTI_VISIBILI)
                .param("idEspositore", idEspositore).param("idEdizione", idEdizione)
                .query(Integer.class).single();
        return new RiepilogoDati(
                codiceStand,
                corrente.usato(),
                corrente.usato() ? corrente.visite() : null,
                contatti,
                precedente.usato() ? precedente.visite() : null);
    }

    private record Totali(boolean usato, int visite) {
    }

    private Totali totaliVisite(String idEspositore, int idEdizione) {
        return jdbc.sql("WITH visite AS (" + VISITE + ") "
                        + "SELECT COUNT(*)::int AS righe, COALESCE(SUM(v.scansioni), 0)::int AS totale "
                        + "FROM visite v WHERE v.codice_stand IN (" + STAND_DELL_ESPOSITORE + ")")
                .param("idEspositore", idEspositore).param("idEdizione", idEdizione)
                .query((rs, n) -> new Totali(rs.getInt("righe") > 0, rs.getInt("totale")))
                .single();
    }

    @Override
    public List<VisitaOra> visite(String idEspositore, int idEdizione, boolean perOra) {
        String sql = perOra
                ? "WITH visite AS (" + VISITE + ") "
                    + "SELECT v.codice_stand, v.data, v.ora, SUM(v.scansioni)::int AS scansioni "
                    + "FROM visite v WHERE v.codice_stand IN (" + STAND_DELL_ESPOSITORE + ") "
                    + "GROUP BY v.codice_stand, v.data, v.ora ORDER BY v.data, v.ora, v.codice_stand"
                : "WITH visite AS (" + VISITE + ") "
                    + "SELECT v.codice_stand, v.data, CAST(NULL AS time) AS ora, SUM(v.scansioni)::int AS scansioni "
                    + "FROM visite v WHERE v.codice_stand IN (" + STAND_DELL_ESPOSITORE + ") "
                    + "GROUP BY v.codice_stand, v.data ORDER BY v.data, v.codice_stand";
        return jdbc.sql(sql)
                .param("idEspositore", idEspositore).param("idEdizione", idEdizione)
                .query((rs, n) -> {
                    VisitaOra visita = new VisitaOra(
                            rs.getString("codice_stand"),
                            rs.getObject("data", LocalDate.class),
                            rs.getInt("scansioni"));
                    visita.setOra(formatta(rs.getObject("ora", LocalTime.class)));
                    return visita;
                }).list();
    }

    @Override
    public List<MediaPadiglione> mediaPadiglione(String idEspositore, int idEdizione, boolean perOra) {
        String oraPerStand = perOra ? "v.ora" : "CAST(NULL AS time)";
        String raggruppaOra = perOra ? ", v.ora" : "";
        String sql = "WITH visite AS (" + VISITE + "), "
                + "per_stand AS ("
                + "  SELECT v.codice_stand, v.data, " + oraPerStand + " AS ora, SUM(v.scansioni) AS scansioni "
                + "  FROM visite v JOIN arcade.stand s ON s.codice_stand = v.codice_stand "
                + "  WHERE s.codice_padiglione = ("
                + "    SELECT s2.codice_padiglione FROM arcade.stand s2 "
                + "    WHERE s2.codice_stand IN (" + STAND_DELL_ESPOSITORE + ") "
                + "    ORDER BY s2.codice_stand LIMIT 1) "
                + "  GROUP BY v.codice_stand, v.data" + raggruppaOra + ") "
                + "SELECT data, ora, ROUND(AVG(scansioni), 2) AS media, COUNT(*)::int AS campione "
                + "FROM per_stand GROUP BY data, ora ORDER BY data, ora";
        return jdbc.sql(sql)
                .param("idEspositore", idEspositore).param("idEdizione", idEdizione)
                .query((rs, n) -> {
                    int campione = rs.getInt("campione");
                    MediaPadiglione media = new MediaPadiglione(rs.getObject("data", LocalDate.class), campione);
                    media.setOra(formatta(rs.getObject("ora", LocalTime.class)));
                    BigDecimal valore = rs.getBigDecimal("media");
                    if (campione >= MINIMO_STAND_PER_LA_MEDIA) {
                        media.setMediaScansioni(valore);
                    }
                    return media;
                }).list();
    }

    @Override
    public ContattiPagina contatti(String idEspositore, int idEdizione, int pagina, int perPagina) {
        int totale = jdbc.sql("SELECT COUNT(*)::int " + CONTATTI_VISIBILI)
                .param("idEspositore", idEspositore).param("idEdizione", idEdizione)
                .query(Integer.class).single();
        List<Contatto> dati = jdbc.sql("""
                SELECT c.id_contatto, c.id_edizione, c.codice_stand, c.momento, c.email,
                       c.fascia_eta, c.provincia, c.interesse
                """ + CONTATTI_VISIBILI + """
                ORDER BY c.momento DESC, c.id_contatto
                LIMIT :limite OFFSET :salto
                """)
                .param("idEspositore", idEspositore).param("idEdizione", idEdizione)
                .param("limite", perPagina).param("salto", (pagina - 1) * perPagina)
                .query((rs, n) -> {
                    OffsetDateTime momento = rs.getObject("momento", OffsetDateTime.class)
                            .atZoneSameInstant(ROMA).toOffsetDateTime();
                    Contatto contatto = new Contatto(
                            rs.getString("id_contatto"), rs.getInt("id_edizione"),
                            rs.getString("codice_stand"), momento, rs.getString("email"));
                    String fascia = rs.getString("fascia_eta");
                    if (fascia != null) {
                        contatto.setFasciaEta(Contatto.FasciaEtaEnum.fromValue(fascia));
                    }
                    String provincia = rs.getString("provincia");
                    if (provincia != null) {
                        contatto.setProvincia(provincia.trim());
                    }
                    String interesse = rs.getString("interesse");
                    if (interesse != null) {
                        contatto.setInteresse(Contatto.InteresseEnum.fromValue(interesse));
                    }
                    return contatto;
                }).list();
        return new ContattiPagina(totale, dati);
    }

    private static String formatta(LocalTime ora) {
        return ora == null ? null : String.format("%02d:00", ora.getHour());
    }
}
