package it.arsdigital.arcadeapi.controller;

import it.arsdigital.arcadeapi.api.CruscottoStaffApi;
import it.arsdigital.arcadeapi.model.AndamentoIngressi;
import it.arsdigital.arcadeapi.model.PuntoIngressi;
import it.arsdigital.arcadeapi.repository.AndamentoIngressiRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;

@RestController
public class CruscottoStaffController implements CruscottoStaffApi {

    private static final ZoneId ROMA = ZoneId.of("Europe/Rome");
    private static final Map<String, String> PASSI_SQL = Map.of(
            "1m", "1 minute", "5m", "5 minutes", "15m", "15 minutes", "1h", "1 hour");

    private final AndamentoIngressiRepository repository;

    public CruscottoStaffController(AndamentoIngressiRepository repository) {
        this.repository = repository;
    }

    @Override
    public ResponseEntity<AndamentoIngressi> leggiAndamentoIngressi(
            Integer idEdizione, String codicePadiglione, OffsetDateTime da,
            OffsetDateTime a, String intervallo, Integer permanenzaMinuti) {
        if (!repository.edizioneEsiste(idEdizione)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Edizione non trovata");
        }
        String intervalloEffettivo = (intervallo == null || intervallo.isBlank()) ? "5m" : intervallo;
        String passoSql = PASSI_SQL.get(intervalloEffettivo);
        if (passoSql == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Intervallo non valido");
        }
        if (codicePadiglione != null && !List.of("P1", "P2", "P3").contains(codicePadiglione)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Padiglione non valido");
        }

        OffsetDateTime adesso = OffsetDateTime.now(ROMA);
        OffsetDateTime inizio = da != null ? da : LocalDate.now(ROMA).atStartOfDay(ROMA).toOffsetDateTime();
        OffsetDateTime fine = a != null ? a : adesso;
        if (inizio.isAfter(fine) || fine.isAfter(adesso.plusMinutes(1))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Intervallo temporale non valido");
        }

        List<PuntoIngressi> serie = repository.leggiSerie(
                idEdizione, codicePadiglione, inizio, fine, passoSql, permanenzaMinuti);
        AndamentoIngressi risposta = new AndamentoIngressi(
                idEdizione,
                adesso,
                AndamentoIngressi.IntervalloEnum.fromValue(intervalloEffettivo),
                serie);
        risposta.setNonRiconosciuti(repository.contaNonRiconosciuti(idEdizione));
        return ResponseEntity.ok(risposta);
    }
}
