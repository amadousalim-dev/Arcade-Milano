
package it.arsdigital.arcadeapi.repository;

import it.arsdigital.arcadeapi.model.PuntoIngressi;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.List;

@Repository
public class JdbcAndamentoIngressiRepository implements AndamentoIngressiRepository {

    private static final String SERIE_SQL = """
        WITH parametri AS (
            SELECT CAST(:passo AS interval) AS passo,
                   CAST(:da AS timestamptz) AS da,
                   CAST(:a AS timestamptz) AS a
        ),
        letture_family_classificate AS (
            SELECT i.id_ingresso,
                   ROW_NUMBER() OVER (
                       PARTITION BY i.id_biglietto, (i.momento AT TIME ZONE 'Europe/Rome')::date
                       ORDER BY i.momento, i.id_ingresso
                   ) AS numero_lettura
            FROM arcade.ingresso i
            JOIN arcade.biglietto b ON b.id_biglietto = i.id_biglietto
            WHERE i.id_edizione = :idEdizione
              AND i.esito = 'valido'
              AND b.tipo_biglietto = 'family'
        ),
        bucket AS (
            SELECT p.codice_padiglione, g.inizio
            FROM arcade.padiglione p
            CROSS JOIN parametri x
            CROSS JOIN LATERAL generate_series(
                date_bin(x.passo, x.da, TIMESTAMPTZ '2000-01-01 00:00:00+00'),
                date_bin(x.passo, x.a, TIMESTAMPTZ '2000-01-01 00:00:00+00'),
                x.passo
            ) AS g(inizio)
            WHERE (CAST(:codicePadiglione AS text) IS NULL
                   OR p.codice_padiglione = CAST(:codicePadiglione AS text))
        ),
        aggregati AS (
            SELECT v.codice_padiglione,
                   date_bin(x.passo, i.momento, TIMESTAMPTZ '2000-01-01 00:00:00+00') AS inizio,
                   COALESCE(SUM(
                       CASE
                           WHEN i.esito <> 'valido' THEN 0
                           WHEN b.tipo_biglietto = 'family'
                               THEN CASE WHEN lf.numero_lettura <= 4 THEN 1 ELSE 0 END
                           ELSE 1
                       END
                   ), 0)::integer AS ingressi_validi,
                   COUNT(*) FILTER (WHERE i.esito = 'rifiutato')::integer AS ingressi_rifiutati
            FROM arcade.ingresso i
            JOIN arcade.varco v ON v.id_varco = i.id_varco
            LEFT JOIN arcade.biglietto b ON b.id_biglietto = i.id_biglietto
            LEFT JOIN letture_family_classificate lf ON lf.id_ingresso = i.id_ingresso
            CROSS JOIN parametri x
            WHERE i.id_edizione = :idEdizione
              AND i.momento >= x.da AND i.momento <= x.a
              AND (CAST(:codicePadiglione AS text) IS NULL
                   OR v.codice_padiglione = CAST(:codicePadiglione AS text))
            GROUP BY v.codice_padiglione, date_bin(x.passo, i.momento, TIMESTAMPTZ '2000-01-01 00:00:00+00')
        )
        SELECT bucket.codice_padiglione,
               bucket.inizio,
               COALESCE(aggregati.ingressi_validi, 0)::integer AS ingressi_validi,
               COALESCE(aggregati.ingressi_rifiutati, 0)::integer AS ingressi_rifiutati,
               (
                 SELECT (
                   COUNT(DISTINCT i2.id_biglietto) FILTER (WHERE COALESCE(b2.tipo_biglietto, '') <> 'family')
                   + COUNT(*) FILTER (WHERE b2.tipo_biglietto = 'family' AND lf2.numero_lettura <= 4)
                 )::integer
                 FROM arcade.ingresso i2
                 JOIN arcade.varco v2 ON v2.id_varco = i2.id_varco
                 LEFT JOIN arcade.biglietto b2 ON b2.id_biglietto = i2.id_biglietto
                 LEFT JOIN letture_family_classificate lf2 ON lf2.id_ingresso = i2.id_ingresso
                 CROSS JOIN parametri x2
                 WHERE i2.id_edizione = :idEdizione
                   AND i2.esito = 'valido'
                   AND v2.codice_padiglione = bucket.codice_padiglione
                   AND i2.momento > bucket.inizio + x2.passo - make_interval(mins => :permanenzaMinuti)
                   AND i2.momento <= bucket.inizio + x2.passo
               ) AS presenti_stimati
        FROM bucket
        LEFT JOIN aggregati USING (codice_padiglione, inizio)
        ORDER BY bucket.inizio, bucket.codice_padiglione
        """;

    private final JdbcClient jdbc;

    public JdbcAndamentoIngressiRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public boolean edizioneEsiste(int idEdizione) {
        return jdbc.sql("SELECT EXISTS (SELECT 1 FROM arcade.edizione WHERE id_edizione = :id)")
                .param("id", idEdizione).query(Boolean.class).single();
    }

    @Override
    public List<PuntoIngressi> leggiSerie(int idEdizione, String codicePadiglione,
                                          OffsetDateTime da, OffsetDateTime a,
                                          String passoSql, int permanenzaMinuti) {
        return jdbc.sql(SERIE_SQL)
                .param("idEdizione", idEdizione)
                .param("codicePadiglione", codicePadiglione)
                .param("da", da)
                .param("a", a)
                .param("passo", passoSql)
                .param("permanenzaMinuti", permanenzaMinuti)
                .query((rs, rowNum) -> {
                    PuntoIngressi punto = new PuntoIngressi();
                    punto.setCodicePadiglione(PuntoIngressi.CodicePadiglioneEnum.fromValue(rs.getString("codice_padiglione")));
                    punto.setInizio(rs.getObject("inizio", OffsetDateTime.class));
                    punto.setIngressiValidi(rs.getInt("ingressi_validi"));
                    punto.setIngressiRifiutati(rs.getInt("ingressi_rifiutati"));
                    punto.setPresentiStimati(rs.getInt("presenti_stimati"));
                    return punto;
                }).list();
    }

    @Override
    public int contaNonRiconosciuti(int idEdizione) {
        return jdbc.sql("""
                SELECT COUNT(*)::integer
                FROM arcade.ingresso
                WHERE id_edizione = :idEdizione
                  AND id_biglietto IS NULL
                  AND esito = 'rifiutato'
                """)
                .param("idEdizione", idEdizione)
                .query(Integer.class).single();
    }
}
