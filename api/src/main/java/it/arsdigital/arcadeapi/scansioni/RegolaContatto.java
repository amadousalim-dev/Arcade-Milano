package it.arsdigital.arcadeapi.scansioni;

import java.util.Set;

/**
 * Quando un biglietto non permette di raccogliere il contatto.
 * È la stessa regola di JdbcEsclusioniContattoRepository (elenco che l'app usa senza rete):
 * fasce minorili e tipi ridotto o gratuito per bambini. B-02: i biglietti family non si escludono.
 */
public final class RegolaContatto {

    static final Set<String> FASCE_MINORILI = Set.of("0-7", "8-13", "14-17");
    static final Set<String> TIPI_ESCLUSI = Set.of("ridotto", "gratuito under 8");

    /** La stessa condizione in SQL, per le query su arcade.biglietto (alias b). */
    static final String CONDIZIONE_SQL =
            "(b.fascia_eta IN ('0-7', '8-13', '14-17') OR b.tipo_biglietto IN ('ridotto', 'gratuito under 8'))";

    private RegolaContatto() {}

    public static boolean escluso(String fasciaEta, String tipoBiglietto) {
        return (fasciaEta != null && FASCE_MINORILI.contains(fasciaEta))
                || (tipoBiglietto != null && TIPI_ESCLUSI.contains(tipoBiglietto));
    }
}
