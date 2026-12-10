package it.arsdigital.arcadeapi.scansioni;

import static it.arsdigital.arcadeapi.scansioni.ClientDiProva.contatto;
import static it.arsdigital.arcadeapi.scansioni.ClientDiProva.scansione;
import static it.arsdigital.arcadeapi.scansioni.DatiDiProva.*;
import static org.assertj.core.api.Assertions.assertThat;

import it.arsdigital.arcadeapi.scansioni.ClientDiProva.Risposta;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import tools.jackson.databind.JsonNode;

/**
 * Controlli lato server di POST /accesso, /scansioni e /contatti, sull'API vera e su un PostgreSQL vero
 * con le migrazioni del repository. Ogni test usa codici o momenti suoi, così i test non si disturbano.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "jwt.secret=chiave-di-prova-solo-per-i-test-almeno-32-caratteri",
        "contatti.verifica.attiva=false"})
@EnabledIfEnvironmentVariable(named = "ARCADE_TEST_PG_URL", matches = ".+")
class RegistrazioneVisiteTests {

    static DatabaseDiProva db;

    @DynamicPropertySource
    static void database(DynamicPropertyRegistry proprieta) throws Exception {
        db = DatabaseDiProva.crea();
        DatiDiProva.prepara(db);
        proprieta.add("spring.datasource.url", () -> db.url);
        proprieta.add("spring.datasource.username", () -> DatabaseDiProva.UTENTE_API);
        proprieta.add("spring.datasource.password", () -> DatabaseDiProva.PASSWORD_API);
    }

    @AfterAll
    static void cancellaDatabase() throws Exception {
        if (db != null) {
            db.cancella();
        }
    }

    // Porta scelta a caso all'avvio (RANDOM_PORT); @Value evita di dipendere dal pacchetto di @LocalServerPort
    @Value("${local.server.port}")
    int porta;

    @Autowired
    VerificaContatti verificaContatti;

    private static final ZoneId ROMA = ZoneId.of("Europe/Rome");

    private ClientDiProva telefono(String email) throws Exception {
        return new ClientDiProva(porta).accedi(email, PASSWORD);
    }

    private static OffsetDateTime adesso() {
        return OffsetDateTime.now(ROMA);
    }

    // ---------- Accesso ----------

    @Test
    void accessoRestituisceTokenConUtenteEdEspositore() throws Exception {
        Risposta r = new ClientDiProva(porta).post("/accesso",
                Map.of("email", "TELEFONO1@example.com ", "password", PASSWORD));

        assertThat(r.stato()).isEqualTo(200);
        assertThat(r.corpo().get("ruolo").asText()).isEqualTo("espositore");
        assertThat(r.corpo().get("id_utente").asLong()).isEqualTo(101L);
        assertThat(r.corpo().get("id_espositore").asText()).isEqualTo("ESP005");
        // solo lo stand del contratto attivo: P1-A07 è disdetto
        assertThat(r.corpo().get("id_edizione").asInt()).isEqualTo(2026);
        assertThat(r.corpo().get("stand").size()).isEqualTo(1);
        assertThat(r.corpo().get("stand").get(0).asText()).isEqualTo(STAND_A);
        String datiToken = new String(Base64.getUrlDecoder().decode(r.corpo().get("token").asText().split("\\.")[1]));
        assertThat(datiToken).contains("\"id_utente\":101").contains("\"id_espositore\":\"ESP005\"");
    }

    @Test
    void accessoConPasswordSbagliataOEmailSconosciutaRisponde401() throws Exception {
        ClientDiProva client = new ClientDiProva(porta);
        assertThat(client.post("/accesso", Map.of("email", "telefono1@example.com", "password", "sbagliata")).stato())
                .isEqualTo(401);
        assertThat(client.post("/accesso", Map.of("email", "nessuno@example.com", "password", PASSWORD)).stato())
                .isEqualTo(401);
    }

    // ---------- Sicurezza: non si aggira modificando l'app ----------

    @Test
    void senzaTokenNonSiRegistraNulla() throws Exception {
        Risposta r = new ClientDiProva(porta).post("/scansioni",
                Map.of("scansioni", List.of(scansione(UUID.randomUUID(), STAND_A, ADULTO, adesso()))));
        assertThat(r.stato()).isEqualTo(401);
    }

    @Test
    void tokenFalsificatoVieneRifiutato() throws Exception {
        String vero = telefono("telefono1@example.com").post("/accesso",
                Map.of("email", "telefono1@example.com", "password", PASSWORD)).corpo().get("token").asText();
        String[] parti = vero.split("\\.");
        String datiCambiati = Base64.getUrlEncoder().withoutPadding().encodeToString(
                new String(Base64.getUrlDecoder().decode(parti[1])).replace("ESP005", "ESP019").getBytes());
        ClientDiProva falso = new ClientDiProva(porta).conToken(parti[0] + "." + datiCambiati + "." + parti[2]);

        Risposta r = falso.post("/scansioni",
                Map.of("scansioni", List.of(scansione(UUID.randomUUID(), STAND_B, ADULTO, adesso()))));
        assertThat(r.stato()).isEqualTo(401);
    }

    @Test
    void ruoloDiversoDaEspositoreNonPuoScansionare() throws Exception {
        Risposta r = telefono("commerciale@example.com").post("/scansioni",
                Map.of("scansioni", List.of(scansione(UUID.randomUUID(), STAND_A, ADULTO, adesso()))));
        assertThat(r.stato()).isEqualTo(403);
    }

    @Test
    void standDiUnAltroEspositoreVieneScartato() throws Exception {
        UUID id = UUID.randomUUID();
        JsonNode esito = telefono("telefono1@example.com").inviaScansione(scansione(id, STAND_B, ADULTO, adesso()));

        assertThat(esito.get("stato").asText()).isEqualTo("scartata");
        assertThat(esito.get("motivo").asText()).isEqualTo("STAND_NON_AUTORIZZATO");
        assertThat(contaScansioni("id_client = '" + id + "'")).isZero();
    }

    @Test
    void standConContrattoDisdettoVieneScartato() throws Exception {
        JsonNode esito = telefono("telefono1@example.com")
                .inviaScansione(scansione(UUID.randomUUID(), STAND_DISDETTO, ADULTO, adesso()));
        assertThat(esito.get("motivo").asText()).isEqualTo("STAND_NON_AUTORIZZATO");
    }

    @Test
    void campiAggiuntiDaUnAppModificataVengonoIgnorati() throws Exception {
        UUID id = UUID.randomUUID();
        Map<String, Object> s = scansione(id, STAND_A, bigliettoInBlocco(150), adesso());
        s.put("id_utente", 999);
        s.put("conteggiata", true);
        s.put("id_edizione", 2025);
        ClientDiProva t = telefono("telefono2@example.com");
        t.inviaScansione(s);
        // seconda lettura dello stesso biglietto: un'app modificata la dichiara «conteggiata», il server no
        Map<String, Object> doppia = scansione(UUID.randomUUID(), STAND_A, bigliettoInBlocco(150), adesso());
        doppia.put("conteggiata", true);
        JsonNode esito = t.inviaScansione(doppia);

        assertThat(esito.get("conteggiata").asBoolean()).isFalse();
        try (Connection c = db.amministratore(); Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT id_utente, id_edizione FROM arcade.scansione_stand WHERE id_client = '" + id + "'")) {
            assertThat(rs.next()).isTrue();
            assertThat(rs.getLong("id_utente")).isEqualTo(102L);
            assertThat(rs.getInt("id_edizione")).isEqualTo(2026);
        }
    }

    @Test
    void accountTolto_ilTokenAncoraValidoNonBasta() throws Exception {
        try (Connection c = db.amministratore(); Statement st = c.createStatement()) {
            st.execute("INSERT INTO arcade.utente (id_utente, ruolo, id_espositore, email, password_hash) "
                    + "SELECT 109, 'espositore', 'ESP005', 'temporaneo@example.com', password_hash FROM arcade.utente WHERE id_utente = 101");
        }
        ClientDiProva t = telefono("temporaneo@example.com");
        try (Connection c = db.amministratore(); Statement st = c.createStatement()) {
            st.execute("UPDATE arcade.utente SET ruolo = 'staff', id_espositore = NULL WHERE id_utente = 109");
        }
        Risposta r = t.post("/scansioni", Map.of("scansioni", List.of(scansione(UUID.randomUUID(), STAND_A, ADULTO, adesso()))));
        assertThat(r.stato()).isEqualTo(403);
    }

    @Test
    void codiceStandNonValidoRendeLaRichiestaNonValida() throws Exception {
        Risposta r = telefono("telefono1@example.com").post("/scansioni",
                Map.of("scansioni", List.of(scansione(UUID.randomUUID(), "XX", ADULTO, adesso()))));
        assertThat(r.stato()).isEqualTo(400);
    }

    @Test
    void momentoNelFuturoONelPassatoRemotoVieneScartato() throws Exception {
        ClientDiProva t = telefono("telefono1@example.com");
        JsonNode futuro = t.inviaScansione(scansione(UUID.randomUUID(), STAND_A, ADULTO, adesso().plusHours(2)));
        JsonNode vecchio = t.inviaScansione(scansione(UUID.randomUUID(), STAND_A, ADULTO, adesso().minusDays(30)));
        assertThat(futuro.get("motivo").asText()).isEqualTo("MOMENTO_NON_VALIDO");
        assertThat(vecchio.get("motivo").asText()).isEqualTo("MOMENTO_NON_VALIDO");
    }

    // ---------- Doppia visita entro 30 minuti, decisa dal server ----------

    @Test
    void secondaScansioneEntro30MinutiNonContaDopoSi() throws Exception {
        ClientDiProva t = telefono("telefono1@example.com");
        String codice = bigliettoInBlocco(100);
        OffsetDateTime inizio = adesso().minusHours(2);

        JsonNode prima = t.inviaScansione(scansione(UUID.randomUUID(), STAND_A, codice, inizio));
        JsonNode dopo10 = t.inviaScansione(scansione(UUID.randomUUID(), STAND_A, codice, inizio.plusMinutes(10)));
        JsonNode dopo31 = t.inviaScansione(scansione(UUID.randomUUID(), STAND_A, codice, inizio.plusMinutes(31)));

        assertThat(prima.get("stato").asText()).isEqualTo("registrata");
        assertThat(prima.get("conteggiata").asBoolean()).isTrue();
        assertThat(prima.get("riconosciuta").asBoolean()).isTrue();
        assertThat(prima.get("proponi_contatto").asBoolean()).isTrue();
        assertThat(dopo10.get("conteggiata").asBoolean()).isFalse();
        assertThat(dopo10.get("proponi_contatto").asBoolean()).isFalse();
        assertThat(dopo31.get("conteggiata").asBoolean()).isTrue();
    }

    @Test
    void doppiaVisitaVistaAncheDaUnAltroTelefono() throws Exception {
        String codice = bigliettoInBlocco(101);
        OffsetDateTime t0 = adesso().minusMinutes(20);
        telefono("telefono1@example.com").inviaScansione(scansione(UUID.randomUUID(), STAND_A, codice, t0));
        JsonNode altro = telefono("telefono2@example.com")
                .inviaScansione(scansione(UUID.randomUUID(), STAND_A, codice, t0.plusMinutes(5)));
        assertThat(altro.get("conteggiata").asBoolean()).isFalse();
    }

    @Test
    void scansioneArrivataInRitardoSenzaReteNonContaDueVolte() throws Exception {
        String codice = bigliettoInBlocco(102);
        OffsetDateTime t0 = adesso().minusHours(3);
        // Il telefono 2 è online e invia subito la lettura delle 10:10...
        JsonNode online = telefono("telefono2@example.com")
                .inviaScansione(scansione(UUID.randomUUID(), STAND_A, codice, t0.plusMinutes(10)));
        // ...il telefono 1 era senza rete e invia dopo la lettura delle 10:00.
        JsonNode offline = telefono("telefono1@example.com")
                .inviaScansione(scansione(UUID.randomUUID(), STAND_A, codice, t0));

        assertThat(online.get("conteggiata").asBoolean()).isTrue();
        assertThat(offline.get("conteggiata").asBoolean()).isFalse();
        assertThat(contaScansioni("codice_letto = '" + codice + "' AND conteggiata")).isEqualTo(1);
    }

    @Test
    void stessoBigliettoInDueStandContaInTuttiEDue() throws Exception {
        String codice = bigliettoInBlocco(103);
        OffsetDateTime t0 = adesso().minusMinutes(5);
        JsonNode a = telefono("telefono1@example.com").inviaScansione(scansione(UUID.randomUUID(), STAND_A, codice, t0));
        JsonNode b = telefono("esp019@example.com").inviaScansione(scansione(UUID.randomUUID(), STAND_B, codice, t0));
        assertThat(a.get("conteggiata").asBoolean()).isTrue();
        assertThat(b.get("conteggiata").asBoolean()).isTrue();
    }

    // ---------- Invii ripetuti ----------

    @Test
    void stessoIdClientInviatoDueVolteNonSiDuplica() throws Exception {
        ClientDiProva t = telefono("telefono1@example.com");
        UUID id = UUID.randomUUID();
        Map<String, Object> s = scansione(id, STAND_A, bigliettoInBlocco(104), adesso().minusMinutes(1));

        JsonNode primo = t.inviaScansione(s);
        JsonNode secondo = t.inviaScansione(s);

        assertThat(primo.get("stato").asText()).isEqualTo("registrata");
        assertThat(secondo.get("stato").asText()).isEqualTo("duplicata");
        assertThat(secondo.get("conteggiata").asBoolean()).isTrue();
        assertThat(contaScansioni("id_client = '" + id + "'")).isEqualTo(1);
    }

    @Test
    void lottoConUnaScansioneScartataRegistraLeAltre() throws Exception {
        List<JsonNode> esiti = telefono("telefono1@example.com").inviaScansioni(List.of(
                scansione(UUID.randomUUID(), STAND_A, bigliettoInBlocco(105), adesso()),
                scansione(UUID.randomUUID(), STAND_B, bigliettoInBlocco(105), adesso()),
                scansione(UUID.randomUUID(), STAND_A, bigliettoInBlocco(106), adesso())));
        assertThat(esiti).extracting(e -> e.get("stato").asText())
                .containsExactly("registrata", "scartata", "registrata");
    }

    // ---------- Biglietti sconosciuti e regola del contatto ----------

    @Test
    void codiceSconosciutoSiRegistraSenzaBiglietto() throws Exception {
        UUID id = UUID.randomUUID();
        JsonNode esito = telefono("telefono3@example.com").inviaScansione(scansione(id, STAND_A, "SCONOSCIUTO-1", adesso()));

        assertThat(esito.get("stato").asText()).isEqualTo("registrata");
        assertThat(esito.get("riconosciuta").asBoolean()).isFalse();
        assertThat(esito.get("conteggiata").asBoolean()).isTrue();
        assertThat(esito.get("proponi_contatto").asBoolean()).isTrue();
        assertThat(contaScansioni("id_client = '" + id + "' AND id_biglietto IS NULL")).isEqualTo(1);
    }

    @Test
    void bigliettiDiMinoriRidottiEGratuitiNonPropongonoIlContatto() throws Exception {
        ClientDiProva t = telefono("esp019@example.com");
        for (String codice : List.of(RIDOTTO, MINORE_CON_INTERO, GRATUITO_BAMBINO)) {
            JsonNode esito = t.inviaScansione(scansione(UUID.randomUUID(), STAND_B, codice, adesso()));
            assertThat(esito.get("conteggiata").asBoolean()).as(codice).isTrue();
            assertThat(esito.get("proponi_contatto").asBoolean()).as(codice).isFalse();
        }
    }

    // ---------- Contatti: verifica sul server ----------

    @Test
    void contattoDiUnAdultoVieneRegistrato() throws Exception {
        ClientDiProva t = telefono("telefono1@example.com");
        UUID scan = UUID.randomUUID();
        t.inviaScansione(scansione(scan, STAND_A, ADULTO, adesso().minusDays(1)));

        UUID id = UUID.randomUUID();
        JsonNode esito = t.inviaContatto(contatto(id, scan, STAND_A));
        JsonNode ripetuto = t.inviaContatto(contatto(id, scan, STAND_A));

        assertThat(esito.get("stato").asText()).isEqualTo("registrato");
        assertThat(ripetuto.get("stato").asText()).isEqualTo("duplicato");
        assertThat(ripetuto.get("id_contatto").asText()).isEqualTo(esito.get("id_contatto").asText());
        assertThat(contaContatti("id_client = '" + id + "' AND stato = 'registrato' AND id_espositore = 'ESP005'"))
                .isEqualTo(1);
        // la risposta non restituisce dati personali
        assertThat(esito.toString()).doesNotContain("example.com");
    }

    @Test
    void contattoDiUnMinoreConBigliettoInteroVieneScartatoConAnomalia() throws Exception {
        ClientDiProva t = telefono("esp019@example.com");
        UUID scan = UUID.randomUUID();
        t.inviaScansione(scansione(scan, STAND_B, MINORE_CON_INTERO, adesso().minusDays(1)));

        UUID id = UUID.randomUUID();
        // un'app modificata manda comunque il contatto, con fascia adulta e dichiarazione di maggiore età
        JsonNode esito = t.inviaContatto(contatto(id, scan, STAND_B));

        assertThat(esito.get("stato").asText()).isEqualTo("scartato");
        assertThat(esito.get("motivo").asText()).isEqualTo("MINORE_NON_AMMESSO");
        assertThat(contaContatti("id_client = '" + id + "'")).isZero();
        assertThat(contaAnomalie()).isPositive();
    }

    @Test
    void contattoConFasciaMinorileDichiarataVieneScartato() throws Exception {
        ClientDiProva t = telefono("telefono1@example.com");
        UUID scan = UUID.randomUUID();
        t.inviaScansione(scansione(scan, STAND_A, bigliettoInBlocco(110), adesso()));
        Map<String, Object> c = contatto(UUID.randomUUID(), scan, STAND_A);
        c.put("fascia_eta", "14-17");
        assertThat(t.inviaContatto(c).get("motivo").asText()).isEqualTo("MINORE_NON_AMMESSO");
    }

    @Test
    void contattoSenzaConsensoOSenzaMaggioreEtaVieneScartato() throws Exception {
        ClientDiProva t = telefono("telefono1@example.com");
        UUID scan = UUID.randomUUID();
        t.inviaScansione(scansione(scan, STAND_A, bigliettoInBlocco(111), adesso()));
        Map<String, Object> senzaConsenso = contatto(UUID.randomUUID(), scan, STAND_A);
        senzaConsenso.put("consenso_marketing", false);
        Map<String, Object> senzaEta = contatto(UUID.randomUUID(), scan, STAND_A);
        senzaEta.put("maggiorenne_dichiarato", false);

        assertThat(t.inviaContatto(senzaConsenso).get("motivo").asText()).isEqualTo("CONSENSO_MANCANTE");
        assertThat(t.inviaContatto(senzaEta).get("motivo").asText()).isEqualTo("MAGGIORE_ETA_NON_DICHIARATA");
    }

    @Test
    void contattoSuStandAltruiOScansioneMancanteVieneScartato() throws Exception {
        ClientDiProva t = telefono("telefono1@example.com");
        UUID scanAltrui = UUID.randomUUID();
        telefono("esp019@example.com").inviaScansione(scansione(scanAltrui, STAND_B, bigliettoInBlocco(112), adesso()));

        assertThat(t.inviaContatto(contatto(UUID.randomUUID(), scanAltrui, STAND_B)).get("motivo").asText())
                .isEqualTo("STAND_NON_AUTORIZZATO");
        assertThat(t.inviaContatto(contatto(UUID.randomUUID(), scanAltrui, STAND_A)).get("motivo").asText())
                .isEqualTo("STAND_NON_AUTORIZZATO");
        assertThat(t.inviaContatto(contatto(UUID.randomUUID(), UUID.randomUUID(), STAND_A)).get("motivo").asText())
                .isEqualTo("SCANSIONE_NON_TROVATA");
    }

    @Test
    void bigliettoSconosciuto_contattoInVerificaPoiVerificatoOCancellato() throws Exception {
        ClientDiProva t = telefono("telefono3@example.com");
        String adultoNuovo = "T26NUOVO-ADULTO";
        String minoreNuovo = "T26NUOVO-MINORE";
        UUID scanAdulto = UUID.randomUUID();
        UUID scanMinore = UUID.randomUUID();
        t.inviaScansione(scansione(scanAdulto, STAND_A, adultoNuovo, adesso()));
        t.inviaScansione(scansione(scanMinore, STAND_A, minoreNuovo, adesso()));
        UUID contattoAdulto = UUID.randomUUID();
        UUID contattoMinore = UUID.randomUUID();

        assertThat(t.inviaContatto(contatto(contattoAdulto, scanAdulto, STAND_A)).get("stato").asText())
                .isEqualTo("in_verifica");
        assertThat(t.inviaContatto(contatto(contattoMinore, scanMinore, STAND_A)).get("stato").asText())
                .isEqualTo("in_verifica");
        // finché non è verificato, il contatto non entra nei numeri dell'espositore
        long visibiliPrima = contattiNellaVista();

        // arriva il file di fine giornata con i due biglietti venduti in fiera
        try (Connection c = db.amministratore(); Statement st = c.createStatement()) {
            st.execute("INSERT INTO arcade.biglietto (id_biglietto, id_ordine, id_edizione, data_acquisto, tipo_biglietto, tipo_originale, prezzo, fascia_eta) VALUES "
                    + "('" + adultoNuovo + "', 'CASSA', 2026, now(), 'intero', 'intero', 15, '45+'), "
                    + "('" + minoreNuovo + "', 'CASSA', 2026, now(), 'intero', 'intero', 15, '14-17')");
        }
        VerificaContatti.Risultato r = verificaContatti.verifica();

        assertThat(r.scansioniCollegate()).isGreaterThanOrEqualTo(2);
        assertThat(contaContatti("id_client = '" + contattoAdulto + "' AND stato = 'registrato' AND verificato_il IS NOT NULL"))
                .isEqualTo(1);
        assertThat(contaContatti("id_client = '" + contattoMinore + "'")).isZero();
        assertThat(contattiNellaVista()).isEqualTo(visibiliPrima + 1);
        assertThat(contaScansioni("codice_letto = '" + adultoNuovo + "' AND id_biglietto IS NOT NULL")).isEqualTo(1);
    }

    @Test
    void bigliettoNotoSenzaFasciaRestaInVerifica() throws Exception {
        ClientDiProva t = telefono("telefono1@example.com");
        UUID scan = UUID.randomUUID();
        t.inviaScansione(scansione(scan, STAND_A, SENZA_FASCIA, adesso()));
        assertThat(t.inviaContatto(contatto(UUID.randomUUID(), scan, STAND_A)).get("stato").asText())
                .isEqualTo("in_verifica");
    }

    // ---------- Supporto ----------

    static long contaScansioni(String condizione) throws Exception {
        return conta("SELECT count(*) FROM arcade.scansione_stand WHERE " + condizione);
    }

    static long contaContatti(String condizione) throws Exception {
        return conta("SELECT count(*) FROM arcade.contatto_stand WHERE " + condizione);
    }

    static long contaAnomalie() throws Exception {
        return conta("SELECT count(*) FROM arcade.anomalia_dato WHERE tipo = 'contatto_minore'");
    }

    static long contattiNellaVista() throws Exception {
        return conta("SELECT coalesce(sum(contatti), 0) FROM arcade.v_contatti_stand_conteggio WHERE id_espositore = 'ESP005'");
    }

    static long conta(String sql) throws Exception {
        try (Connection c = db.amministratore(); Statement st = c.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            rs.next();
            return rs.getLong(1);
        }
    }
}
