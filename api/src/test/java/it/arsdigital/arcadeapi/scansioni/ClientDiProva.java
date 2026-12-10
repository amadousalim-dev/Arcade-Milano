package it.arsdigital.arcadeapi.scansioni;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

/**
 * Un «telefono» di prova: chiama l'API vera su HTTP, come farà l'app, con il proprio token.
 */
final class ClientDiProva {

    static final ObjectMapper JSON = JsonMapper.builder().build();
    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

    record Risposta(int stato, JsonNode corpo) {}

    private final String base;
    private String token;

    ClientDiProva(int porta) {
        this.base = "http://localhost:" + porta + "/v1";
    }

    ClientDiProva conToken(String token) {
        this.token = token;
        return this;
    }

    /** POST /accesso e salva il token per le chiamate successive. */
    ClientDiProva accedi(String email, String password) throws Exception {
        Risposta r = post("/accesso", Map.of("email", email, "password", password));
        if (r.stato() != 200) {
            throw new IllegalStateException("Accesso fallito: " + r.stato() + " " + r.corpo());
        }
        this.token = r.corpo().get("token").asText();
        return this;
    }

    Risposta post(String percorso, Object corpo) throws Exception {
        HttpRequest.Builder richiesta = HttpRequest.newBuilder(URI.create(base + percorso))
                .timeout(Duration.ofSeconds(30))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(corpo)));
        if (token != null) {
            richiesta.header("Authorization", "Bearer " + token);
        }
        HttpResponse<String> risposta = HTTP.send(richiesta.build(), HttpResponse.BodyHandlers.ofString());
        JsonNode nodo = risposta.body() == null || risposta.body().isBlank() ? null : JSON.readTree(risposta.body());
        return new Risposta(risposta.statusCode(), nodo);
    }

    /** Invia un lotto di scansioni e restituisce gli esiti (fallisce se la risposta non è 200). */
    List<JsonNode> inviaScansioni(List<Map<String, Object>> scansioni) throws Exception {
        Risposta r = post("/scansioni", Map.of("scansioni", scansioni));
        if (r.stato() != 200) {
            throw new IllegalStateException("POST /scansioni: " + r.stato() + " " + r.corpo());
        }
        List<JsonNode> esiti = new ArrayList<>();
        r.corpo().get("esiti").forEach(esiti::add);
        return esiti;
    }

    JsonNode inviaScansione(Map<String, Object> scansione) throws Exception {
        return inviaScansioni(List.of(scansione)).get(0);
    }

    JsonNode inviaContatto(Map<String, Object> contatto) throws Exception {
        Risposta r = post("/contatti", Map.of("contatti", List.of(contatto)));
        if (r.stato() != 200) {
            throw new IllegalStateException("POST /contatti: " + r.stato() + " " + r.corpo());
        }
        return r.corpo().get("esiti").get(0);
    }

    static Map<String, Object> scansione(UUID idClient, String stand, String codice, OffsetDateTime momento) {
        Map<String, Object> s = new LinkedHashMap<>();
        s.put("id_client", idClient.toString());
        s.put("codice_stand", stand);
        s.put("codice_letto", codice);
        s.put("momento", momento.toString());
        return s;
    }

    static Map<String, Object> contatto(UUID idClient, UUID idClientScansione, String stand) {
        Map<String, Object> c = new LinkedHashMap<>();
        c.put("id_client", idClient.toString());
        c.put("id_client_scansione", idClientScansione.toString());
        c.put("codice_stand", stand);
        c.put("email", "demo@example.com");
        c.put("fascia_eta", "25-34");
        c.put("consenso_marketing", true);
        c.put("maggiorenne_dichiarato", true);
        c.put("id_informativa", 1);
        c.put("momento", OffsetDateTime.now().toString());
        return c;
    }
}
