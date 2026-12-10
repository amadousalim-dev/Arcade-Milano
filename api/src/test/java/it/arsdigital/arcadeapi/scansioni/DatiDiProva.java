package it.arsdigital.arcadeapi.scansioni;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.Statement;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

/**
 * Dati sintetici per i test, sul modello della demo 2026:
 * ESP005 ha lo stand P1-A01 (tre telefoni, utenti 101-103) e un contratto disdetto su P1-A07;
 * ESP019 ha lo stand P2-A03 (utente 201). Nessun dato personale reale.
 */
final class DatiDiProva {

    static final String PASSWORD = "Password-di-prova-1";
    static final String STAND_A = "P1-A01";
    static final String STAND_B = "P2-A03";
    static final String STAND_DISDETTO = "P1-A07";

    static final String ADULTO = "T26900001";
    static final String RIDOTTO = "T26900002";
    static final String MINORE_CON_INTERO = "T26900003";
    static final String GRATUITO_BAMBINO = "T26900004";
    static final String SENZA_FASCIA = "T26900005";
    static final String SCONOSCIUTO = "T26000001";
    /** Biglietti adulti per le prove con molti codici: T27000000 ... T27000199. */
    static final int BIGLIETTI_IN_BLOCCO = 200;

    private DatiDiProva() {}

    static String bigliettoInBlocco(int i) {
        return "T27%06d".formatted(i);
    }

    static void prepara(DatabaseDiProva db) throws Exception {
        String hash = new BCryptPasswordEncoder().encode(PASSWORD);
        try (Connection c = db.amministratore(); Statement st = c.createStatement()) {
            st.execute("""
                    INSERT INTO arcade.edizione (id_edizione, nome, data_inizio, data_fine)
                    VALUES (2026, 'ARCADE Milano 2026 (prova)', current_date + 8, current_date + 10);
                    INSERT INTO arcade.padiglione (codice_padiglione, nome) VALUES ('P1', 'Console e PC'), ('P2', 'Esports');
                    INSERT INTO arcade.stand (codice_stand, codice_padiglione, mq)
                    VALUES ('P1-A01', 'P1', 16), ('P2-A03', 'P2', 16), ('P1-A07', 'P1', 16);
                    INSERT INTO arcade.espositore (id_espositore, ragione_sociale, partita_iva)
                    VALUES ('ESP005', 'Espositore di prova A', '00000000005'),
                           ('ESP019', 'Espositore di prova B', '00000000019');
                    INSERT INTO arcade.contratto (id_contratto, id_edizione, id_espositore, codice_stand, data_firma,
                                                  imponibile_listino_eur, imponibile_eur, rinnovo, stato)
                    VALUES ('C2026-0001', 2026, 'ESP005', 'P1-A01', current_date, 1000, 1000, false, 'attivo'),
                           ('C2026-0002', 2026, 'ESP019', 'P2-A03', current_date, 1000, 1000, false, 'attivo'),
                           ('C2026-0009', 2026, 'ESP005', 'P1-A07', current_date, 1000, 1000, false, 'disdetto');
                    INSERT INTO arcade.informativa_privacy (id_informativa, versione, testo, in_vigore_dal)
                    VALUES (1, 'test-1', 'Informativa di prova.', current_date - 1);
                    """);
            try (PreparedStatement ps = c.prepareStatement("""
                    INSERT INTO arcade.utente (id_utente, ruolo, id_espositore, email, password_hash)
                    VALUES (?, ?, ?, ?, ?)""")) {
                Object[][] utenti = {
                        {101L, "espositore", "ESP005", "telefono1@example.com"},
                        {102L, "espositore", "ESP005", "telefono2@example.com"},
                        {103L, "espositore", "ESP005", "telefono3@example.com"},
                        {201L, "espositore", "ESP019", "esp019@example.com"},
                        {301L, "commerciale", null, "commerciale@example.com"},
                };
                for (Object[] u : utenti) {
                    ps.setLong(1, (Long) u[0]);
                    ps.setString(2, (String) u[1]);
                    ps.setString(3, (String) u[2]);
                    ps.setString(4, (String) u[3]);
                    ps.setString(5, hash);
                    ps.addBatch();
                }
                ps.executeBatch();
            }
            try (PreparedStatement ps = c.prepareStatement("""
                    INSERT INTO arcade.biglietto (id_biglietto, id_ordine, id_edizione, data_acquisto,
                                                  tipo_biglietto, tipo_originale, prezzo, fascia_eta)
                    VALUES (?, 'TEST', 2026, now(), ?, ?, 10, ?)""")) {
                String[][] biglietti = {
                        {ADULTO, "intero", "25-34"},
                        {RIDOTTO, "ridotto", "8-13"},
                        {MINORE_CON_INTERO, "intero", "14-17"},
                        {GRATUITO_BAMBINO, "gratuito under 8", "0-7"},
                        {SENZA_FASCIA, "intero", null},
                };
                for (String[] b : biglietti) {
                    aggiungiBiglietto(ps, b[0], b[1], b[2]);
                }
                for (int i = 0; i < BIGLIETTI_IN_BLOCCO; i++) {
                    aggiungiBiglietto(ps, bigliettoInBlocco(i), "intero", "35-44");
                }
                ps.executeBatch();
            }
        }
    }

    private static void aggiungiBiglietto(PreparedStatement ps, String codice, String tipo, String fascia)
            throws Exception {
        ps.setString(1, codice);
        ps.setString(2, tipo);
        ps.setString(3, tipo);
        ps.setString(4, fascia);
        ps.addBatch();
    }
}
