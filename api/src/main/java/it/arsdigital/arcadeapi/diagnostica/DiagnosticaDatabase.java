package it.arsdigital.arcadeapi.diagnostica;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.NestedExceptionUtils;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/**
 * All'avvio prova la connessione al database e scrive nel registro una riga chiara.
 * Non stampa mai la password: solo la sua lunghezza. Si attiva con DIAGNOSTICA_DB=true.
 */
@Component
@ConditionalOnProperty(name = "diagnostica.db", havingValue = "true")
public class DiagnosticaDatabase implements ApplicationRunner {

    private static final Logger LOG = LoggerFactory.getLogger(DiagnosticaDatabase.class);

    private final JdbcClient jdbc;
    private final String url;
    private final String utente;
    private final String password;

    public DiagnosticaDatabase(JdbcClient jdbc,
                               @Value("${spring.datasource.url}") String url,
                               @Value("${spring.datasource.username}") String utente,
                               @Value("${spring.datasource.password:}") String password) {
        this.jdbc = jdbc;
        this.url = url;
        this.utente = utente;
        this.password = password;
    }

    @Override
    public void run(ApplicationArguments args) {
        LOG.info("DB configurazione: URL presente={}, utente={}, password presente={}",
                url != null && !url.isBlank(), utente, password != null && !password.isBlank());
        try {
            Integer uno = jdbc.sql("SELECT 1").query(Integer.class).single();
            LOG.info("DB connessione riuscita (SELECT 1 = {})", uno);
        } catch (Exception errore) {
            LOG.error("DB connessione NON riuscita: {}",
                    NestedExceptionUtils.getMostSpecificCause(errore).getMessage());
        }
    }
}