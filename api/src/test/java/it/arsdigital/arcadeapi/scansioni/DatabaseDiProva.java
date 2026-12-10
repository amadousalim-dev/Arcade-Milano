package it.arsdigital.arcadeapi.scansioni;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.stream.Stream;


/**
 * Crea, per ogni classe di test, un database PostgreSQL nuovo con le migrazioni vere del repository
 * (database/supabase/migrations, in ordine di nome) e un utente di login con il ruolo arcade_api,
 * come l'API in produzione. Così i test verificano anche permessi, vincoli e indici.
 *
 * Serve un PostgreSQL raggiungibile, indicato con variabili d'ambiente:
 *   ARCADE_TEST_PG_URL       es. jdbc:postgresql://localhost:5432/postgres
 *   ARCADE_TEST_PG_UTENTE    un utente che può creare database e ruoli (es. postgres)
 *   ARCADE_TEST_PG_PASSWORD
 * Senza ARCADE_TEST_PG_URL i test di integrazione vengono saltati (non falliscono).
 * Non usare mai il database condiviso di Supabase: i test creano e cancellano database.
 */
final class DatabaseDiProva {

    static final String URL_AMMINISTRATORE = System.getenv("ARCADE_TEST_PG_URL");
    static final String UTENTE_API = "u_api_test";
    static final String PASSWORD_API = "password-solo-per-i-test";

    final String nome;
    final String url;

    private DatabaseDiProva(String nome, String url) {
        this.nome = nome;
        this.url = url;
    }

    static boolean disponibile() {
        return URL_AMMINISTRATORE != null && !URL_AMMINISTRATORE.isBlank();
    }

    static DatabaseDiProva crea() throws Exception {
        String nome = "arcade_test_" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        try (Connection admin = connessioneAmministratore(URL_AMMINISTRATORE);
             Statement st = admin.createStatement()) {
            st.execute("CREATE DATABASE " + nome);
            // Ruoli che Supabase ha già e che lo schema esportato usa nei GRANT.
            for (String ruolo : List.of("anon", "authenticated", "service_role")) {
                eseguiIgnorandoGiaEsistente(st, "CREATE ROLE " + ruolo + " NOLOGIN");
            }
        }
        String url = URL_AMMINISTRATORE.replaceFirst("/[^/?]+(\\?|$)", "/" + nome + "$1");
        try (Connection db = connessioneAmministratore(url); Statement st = db.createStatement()) {
            for (Path file : migrazioni()) {
                for (String istruzione : istruzioni(file)) {
                    eseguiIgnorandoGiaEsistente(st, istruzione);
                }
            }
            eseguiIgnorandoGiaEsistente(st, "CREATE ROLE " + UTENTE_API + " LOGIN PASSWORD '" + PASSWORD_API + "'");
            st.execute("GRANT arcade_api TO " + UTENTE_API);
            st.execute("ALTER ROLE " + UTENTE_API + " SET search_path TO arcade, public");
        }
        return new DatabaseDiProva(nome, url);
    }

    /** Connessione come amministratore al database di prova (per preparare e controllare i dati). */
    Connection amministratore() throws SQLException {
        return connessioneAmministratore(url);
    }

    void cancella() throws SQLException {
        try (Connection admin = connessioneAmministratore(URL_AMMINISTRATORE);
             Statement st = admin.createStatement()) {
            st.execute("DROP DATABASE IF EXISTS " + nome + " WITH (FORCE)");
        }
    }

    private static Connection connessioneAmministratore(String url) throws SQLException {
        return DriverManager.getConnection(url,
                System.getenv().getOrDefault("ARCADE_TEST_PG_UTENTE", "postgres"),
                System.getenv().getOrDefault("ARCADE_TEST_PG_PASSWORD", ""));
    }

    private static List<Path> migrazioni() throws IOException {
        Path cartella = Path.of("..", "database", "supabase", "migrations");
        try (Stream<Path> file = Files.list(cartella)) {
            return file.filter(f -> f.toString().endsWith(".sql")).sorted().toList();
        }
    }

    /**
     * Divide il file in istruzioni al «;», saltando i commenti (di riga e a blocchi) e rispettando apici e virgolette.
     * Le migrazioni del repository non usano funzioni con corpo $$...$$: se un giorno servisse, va gestito qui.
     */
    static List<String> istruzioni(Path file) throws IOException {
        String sql = Files.readString(file, StandardCharsets.UTF_8);
        List<String> elenco = new ArrayList<>();
        StringBuilder corrente = new StringBuilder();
        boolean inApici = false;
        boolean inVirgolette = false;
        int i = 0;
        while (i < sql.length()) {
            char c = sql.charAt(i);
            if (!inApici && !inVirgolette) {
                if (sql.startsWith("--", i)) {
                    int fine = sql.indexOf('\n', i);
                    i = fine < 0 ? sql.length() : fine + 1;
                    corrente.append(' ');
                    continue;
                }
                if (sql.startsWith("/*", i)) {
                    int fine = sql.indexOf("*/", i);
                    i = fine < 0 ? sql.length() : fine + 2;
                    corrente.append(' ');
                    continue;
                }
                if (c == ';') {
                    aggiungi(elenco, corrente);
                    i++;
                    continue;
                }
            }
            if (c == '\'' && !inVirgolette) {
                inApici = !inApici;
            } else if (c == '"' && !inApici) {
                inVirgolette = !inVirgolette;
            }
            corrente.append(c);
            i++;
        }
        aggiungi(elenco, corrente);
        return elenco;
    }

    private static void aggiungi(List<String> elenco, StringBuilder corrente) {
        String istruzione = corrente.toString().strip();
        if (!istruzione.isEmpty()) {
            elenco.add(istruzione);
        }
        corrente.setLength(0);
    }

    /**
     * I ruoli sono comuni a tutto il server: alla seconda esecuzione esistono già.
     * Il privilegio MAINTAIN esiste da PostgreSQL 17 (Supabase): su un 16 locale quei GRANT si saltano.
     * Ogni altro errore fa fallire il test.
     */
    private static void eseguiIgnorandoGiaEsistente(Statement st, String sql) throws SQLException {
        try {
            st.execute(sql);
        } catch (SQLException e) {
            String messaggio = e.getMessage().toLowerCase(Locale.ROOT);
            boolean ruoloEsistente = messaggio.contains("role") && messaggio.contains("already exists");
            boolean maintainSuPg16 = messaggio.contains("unrecognized privilege type \"maintain\"");
            boolean ruoloGiaConcesso = messaggio.contains("is already a member");
            if (!ruoloEsistente && !maintainSuPg16 && !ruoloGiaConcesso) {
                throw e;
            }
        }
    }
}
