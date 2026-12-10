package it.arsdigital.arcadeapi.security;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.server.ResponseStatusException;

/**
 * Chi sta chiamando, letto dal token firmato e mai dal corpo della richiesta.
 * L'app non può cambiare questi valori: sono firmati con JWT_SECRET.
 */
public record IdentitaEspositore(long idUtente, String idEspositore) {

    /** Legge utente ed espositore dal token della richiesta in corso. */
    public static IdentitaEspositore daToken() {
        Authentication autenticazione = SecurityContextHolder.getContext().getAuthentication();
        if (autenticazione == null || !(autenticazione.getPrincipal() instanceof Jwt jwt)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Token assente");
        }
        String idEspositore = jwt.getClaimAsString("id_espositore");
        Object idUtente = jwt.getClaims().get("id_utente");
        // I token generati a mano prima di POST /accesso non hanno id_utente:
        // per registrare una visita serve sapere chi l'ha fatta (scansione_stand.id_utente).
        if (idEspositore == null || idEspositore.isBlank() || !(idUtente instanceof Number numero)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Il token non indica utente ed espositore: accedere con POST /accesso");
        }
        return new IdentitaEspositore(numero.longValue(), idEspositore);
    }
}
