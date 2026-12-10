package it.arsdigital.arcadeapi.controller;

import it.arsdigital.arcadeapi.api.AccessoApi;
import it.arsdigital.arcadeapi.model.Accesso;
import it.arsdigital.arcadeapi.model.RichiestaAccesso;
import it.arsdigital.arcadeapi.repository.UtenteRepository;
import it.arsdigital.arcadeapi.repository.UtenteRepository.Credenziali;
import it.arsdigital.arcadeapi.scansioni.StandRepository;
import it.arsdigital.arcadeapi.security.EmissioneToken;
import it.arsdigital.arcadeapi.security.EmissioneToken.TokenEmesso;

import java.time.ZoneId;
import java.util.Optional;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/**
 * POST /accesso: e-mail e password, poi un token firmato con ruolo, id_utente e id_espositore.
 * La password è salvata in utente.password_hash con bcrypt (si crea dallo SQL Editor:
 * crypt('<password>', gen_salt('bf'))).
 */
@RestController
public class AccessoController implements AccessoApi {

    private static final BCryptPasswordEncoder BCRYPT = new BCryptPasswordEncoder();
    // Hash di una password a caso: si controlla anche quando l'e-mail non esiste,
    // così il tempo di risposta non rivela quali e-mail sono registrate.
    private static final String HASH_FITTIZIO = BCRYPT.encode("nessun-utente-con-questa-email");

    private final UtenteRepository utenti;
    private final EmissioneToken emissione;
    private final StandRepository stand;

    public AccessoController(UtenteRepository utenti, EmissioneToken emissione, StandRepository stand) {
        this.utenti = utenti;
        this.emissione = emissione;
        this.stand = stand;
    }

    @Override
    public ResponseEntity<Accesso> accedi(RichiestaAccesso richiesta) {
        Optional<Credenziali> trovato = utenti.trovaPerEmail(richiesta.getEmail());
        String hash = trovato.map(Credenziali::passwordHash).orElse(null);
        boolean passwordGiusta = BCRYPT.matches(richiesta.getPassword(), hash != null ? hash : HASH_FITTIZIO);
        if (trovato.isEmpty() || hash == null || !passwordGiusta) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Credenziali non valide");
        }
        Credenziali utente = trovato.get();
        TokenEmesso token = emissione.emetti(utente.idUtente(), utente.ruolo(), utente.idEspositore());

        Accesso risposta = new Accesso();
        risposta.setToken(token.token());
        risposta.setScadeIl(token.scadeIl().atZone(ZoneId.of("Europe/Rome")).toOffsetDateTime());
        risposta.setRuolo(utente.ruolo());
        risposta.setIdUtente(utente.idUtente());
        risposta.setIdEspositore(utente.idEspositore());
        // All'app servono gli stand che può scansionare: così non legge più il database direttamente.
        if ("espositore".equals(utente.ruolo()) && utente.idEspositore() != null) {
            stand.standDellEspositore(utente.idEspositore()).ifPresent(s -> {
                risposta.setIdEdizione(s.idEdizione());
                risposta.setStand(s.stand());
            });
        }
        return ResponseEntity.ok(risposta);
    }
}
