package it.arsdigital.arcadeapi.scansioni;

import static it.arsdigital.arcadeapi.scansioni.ClientDiProva.scansione;
import static it.arsdigital.arcadeapi.scansioni.DatiDiProva.*;
import static org.assertj.core.api.Assertions.assertThat;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import tools.jackson.databind.JsonNode;

/**
 * Più telefoni che inviano nello stesso istante, sull'API vera (HTTP) e su PostgreSQL vero.
 * Ogni «telefono» ha il suo utente e il suo token, come nella fiera.
 * I thread partono insieme (CountDownLatch) per creare davvero la concorrenza.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "jwt.secret=chiave-di-prova-solo-per-i-test-almeno-32-caratteri",
        "contatti.verifica.attiva=false",
        "spring.datasource.hikari.maximum-pool-size=20"})
@EnabledIfEnvironmentVariable(named = "ARCADE_TEST_PG_URL", matches = ".+")
class ScansioniSimultaneeTests {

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

    private static final List<String> TELEFONI_ESP005 =
            List.of("telefono1@example.com", "telefono2@example.com", "telefono3@example.com");

    private List<ClientDiProva> telefoni(int quanti) throws Exception {
        List<ClientDiProva> elenco = new ArrayList<>();
        for (int i = 0; i < quanti; i++) {
            elenco.add(new ClientDiProva(porta).accedi(TELEFONI_ESP005.get(i % TELEFONI_ESP005.size()), PASSWORD));
        }
        return elenco;
    }

    /** Esegue i compiti tutti insieme e restituisce i risultati (o lancia il primo errore). */
    private static <T> List<T> tuttiInsieme(List<Callable<T>> compiti) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(compiti.size());
        CountDownLatch via = new CountDownLatch(1);
        try {
            List<Future<T>> futuri = new ArrayList<>();
            for (Callable<T> compito : compiti) {
                futuri.add(pool.submit(() -> {
                    via.await();
                    return compito.call();
                }));
            }
            via.countDown();
            List<T> risultati = new ArrayList<>();
            for (Future<T> f : futuri) {
                risultati.add(f.get(60, TimeUnit.SECONDS));
            }
            return risultati;
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void dieciTelefoniLeggonoLoStessoBigliettoNelloStessoMomento_unaSolaVisita() throws Exception {
        String codice = bigliettoInBlocco(0);
        OffsetDateTime t0 = OffsetDateTime.now(ZoneId.of("Europe/Rome")).minusMinutes(3);
        List<Callable<JsonNode>> compiti = new ArrayList<>();
        int i = 0;
        for (ClientDiProva telefono : telefoni(10)) {
            OffsetDateTime momento = t0.plusSeconds(i++);
            compiti.add(() -> telefono.inviaScansione(scansione(UUID.randomUUID(), STAND_A, codice, momento)));
        }

        List<JsonNode> esiti = tuttiInsieme(compiti);

        assertThat(esiti).allMatch(e -> e.get("stato").asText().equals("registrata"));
        assertThat(esiti.stream().filter(e -> e.get("conteggiata").asBoolean()).count()).isEqualTo(1);
        assertThat(conta("SELECT count(*) FROM arcade.scansione_stand WHERE codice_letto = '" + codice + "'")).isEqualTo(10);
        assertThat(conta("SELECT count(*) FROM arcade.scansione_stand WHERE codice_letto = '" + codice + "' AND conteggiata"))
                .isEqualTo(1);
    }

    @Test
    void stessoInvioRipetutoInParalleloDopoUnErroreDiRete_unaSolaRiga() throws Exception {
        UUID idClient = UUID.randomUUID();
        Map<String, Object> s = scansione(idClient, STAND_A, bigliettoInBlocco(1),
                OffsetDateTime.now(ZoneId.of("Europe/Rome")).minusMinutes(1));
        List<Callable<JsonNode>> compiti = new ArrayList<>();
        for (ClientDiProva telefono : telefoni(8)) {
            compiti.add(() -> telefono.inviaScansione(s));
        }

        List<JsonNode> esiti = tuttiInsieme(compiti);

        assertThat(esiti.stream().filter(e -> e.get("stato").asText().equals("registrata")).count()).isEqualTo(1);
        assertThat(esiti.stream().filter(e -> e.get("stato").asText().equals("duplicata")).count()).isEqualTo(7);
        assertThat(esiti).allMatch(e -> e.get("conteggiata").asBoolean());
        assertThat(conta("SELECT count(*) FROM arcade.scansione_stand WHERE id_client = '" + idClient + "'")).isEqualTo(1);
    }

    /**
     * Prova di carico realistica: 6 telefoni dello stesso stand, 150 biglietti, ogni biglietto letto 3 volte
     * in 20 minuti da telefoni diversi; i lotti si inviano in ordine casuale, a volte ripetuti (rete che cade
     * dopo l'invio). Alla fine ogni biglietto deve avere esattamente una visita contata e nessuna riga doppia.
     */
    @Test
    void seiTelefoniConLottiMescolatiERipetuti_ogniBigliettoContatoUnaVolta() throws Exception {
        int biglietti = 150;
        int letturePerBiglietto = 3;
        OffsetDateTime t0 = OffsetDateTime.now(ZoneId.of("Europe/Rome")).minusHours(1);
        Random caso = new Random(42);

        List<Map<String, Object>> tutte = new ArrayList<>();
        for (int b = 0; b < biglietti; b++) {
            for (int l = 0; l < letturePerBiglietto; l++) {
                tutte.add(scansione(UUID.randomUUID(), STAND_A, bigliettoInBlocco(10 + b),
                        t0.plusMinutes(b % 10).plusMinutes(l * 7L).plusSeconds(caso.nextInt(60))));
            }
        }
        Collections.shuffle(tutte, caso);

        List<ClientDiProva> telefoni = telefoni(6);
        List<List<Map<String, Object>>> codaPerTelefono = new ArrayList<>();
        for (int i = 0; i < telefoni.size(); i++) {
            codaPerTelefono.add(new ArrayList<>());
        }
        for (int i = 0; i < tutte.size(); i++) {
            codaPerTelefono.get(i % telefoni.size()).add(tutte.get(i));
        }

        List<Callable<Integer>> compiti = new ArrayList<>();
        for (int i = 0; i < telefoni.size(); i++) {
            ClientDiProva telefono = telefoni.get(i);
            List<Map<String, Object>> coda = codaPerTelefono.get(i);
            compiti.add(() -> {
                int inviate = 0;
                for (int da = 0; da < coda.size(); da += 25) {
                    List<Map<String, Object>> lotto = coda.subList(da, Math.min(da + 25, coda.size()));
                    telefono.inviaScansioni(lotto);
                    if (caso.nextInt(4) == 0) {
                        // la risposta «si perde»: il telefono reinvia lo stesso lotto
                        List<JsonNode> ripetuti = telefono.inviaScansioni(lotto);
                        assertThat(ripetuti).allMatch(e -> e.get("stato").asText().equals("duplicata"));
                    }
                    inviate += lotto.size();
                }
                return inviate;
            });
        }

        List<Integer> inviate = tuttiInsieme(compiti);

        assertThat(inviate.stream().mapToInt(Integer::intValue).sum()).isEqualTo(biglietti * letturePerBiglietto);
        String condizione = "codice_letto BETWEEN '" + bigliettoInBlocco(10) + "' AND '" + bigliettoInBlocco(10 + biglietti - 1) + "'";
        assertThat(conta("SELECT count(*) FROM arcade.scansione_stand WHERE " + condizione))
                .isEqualTo((long) biglietti * letturePerBiglietto);
        // Ogni biglietto: esattamente una visita contata (le 3 letture cadono tutte entro 30 minuti dalla prima)
        assertThat(conta("SELECT count(*) FROM (SELECT codice_letto FROM arcade.scansione_stand WHERE " + condizione
                + " GROUP BY codice_letto HAVING count(*) FILTER (WHERE conteggiata) <> 1) x")).isZero();
        // Nessuna coppia di visite contate dello stesso biglietto entro 30 minuti, a qualunque stand
        assertThat(conta("""
                SELECT count(*) FROM arcade.scansione_stand a JOIN arcade.scansione_stand b
                  ON a.codice_stand = b.codice_stand AND a.codice_letto = b.codice_letto
                 AND a.id_scansione < b.id_scansione AND a.conteggiata AND b.conteggiata
                 AND abs(extract(epoch FROM a.momento - b.momento)) < 1800
                """)).isZero();
    }

    @Test
    void dueEspositoriInsiemeSulloStessoBiglietto_ognunoContaLaSuaVisita() throws Exception {
        String codice = bigliettoInBlocco(5);
        OffsetDateTime t0 = OffsetDateTime.now(ZoneId.of("Europe/Rome")).minusMinutes(2);
        List<ClientDiProva> esp005 = telefoni(3);
        ClientDiProva esp019 = new ClientDiProva(porta).accedi("esp019@example.com", PASSWORD);
        List<Callable<JsonNode>> compiti = new ArrayList<>();
        for (ClientDiProva t : esp005) {
            compiti.add(() -> t.inviaScansione(scansione(UUID.randomUUID(), STAND_A, codice, t0)));
        }
        for (int i = 0; i < 3; i++) {
            compiti.add(() -> esp019.inviaScansione(scansione(UUID.randomUUID(), STAND_B, codice, t0)));
        }

        tuttiInsieme(compiti);

        assertThat(conta("SELECT count(*) FROM arcade.scansione_stand WHERE codice_letto = '" + codice
                + "' AND codice_stand = '" + STAND_A + "' AND conteggiata")).isEqualTo(1);
        assertThat(conta("SELECT count(*) FROM arcade.scansione_stand WHERE codice_letto = '" + codice
                + "' AND codice_stand = '" + STAND_B + "' AND conteggiata")).isEqualTo(1);
    }

    private static long conta(String sql) throws Exception {
        try (Connection c = db.amministratore(); Statement st = c.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            rs.next();
            return rs.getLong(1);
        }
    }
}
