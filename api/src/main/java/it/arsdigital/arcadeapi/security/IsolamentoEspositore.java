package it.arsdigital.arcadeapi.security;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;

/**
 * Isolamento degli espositori (issue #65): un utente con ruolo espositore puo leggere
 * solo i dati dell'espositore indicato nel suo token (claim id_espositore).
 * Gli altri ruoli autorizzati (commerciale, direzione) sono gia filtrati da SecurityConfig.
 * Il rifiuto e un AccessDeniedException: Spring Security lo trasforma nel 403 JSON NON_AUTORIZZATO.
 */
public final class IsolamentoEspositore {

    private IsolamentoEspositore() {
    }

    public static void controlla(Authentication autenticazione, String idEspositoreRichiesto) {
        if (autenticazione == null) {
            throw new AccessDeniedException("Utente non autenticato");
        }
        boolean eEspositore = autenticazione.getAuthorities().stream()
                .anyMatch(autorita -> "ROLE_espositore".equals(autorita.getAuthority()));
        if (!eEspositore) {
            return;
        }
        String proprio = autenticazione.getPrincipal() instanceof Jwt jwt
                ? jwt.getClaimAsString("id_espositore")
                : null;
        if (proprio == null || !proprio.equals(idEspositoreRichiesto)) {
            throw new AccessDeniedException("L'espositore puo leggere solo i propri dati");
        }
    }
}
