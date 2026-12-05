package it.arsdigital.arcadeapi.security;

import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;

/** Un token con ruolo espositore e valido solo se indica a quale espositore appartiene. */
public class EspositoreConIdValidator implements OAuth2TokenValidator<Jwt> {

    @Override
    public OAuth2TokenValidatorResult validate(Jwt jwt) {
        if ("espositore".equals(jwt.getClaimAsString("ruolo"))) {
            String id = jwt.getClaimAsString("id_espositore");
            if (id == null || id.isBlank()) {
                return OAuth2TokenValidatorResult.failure(
                        new OAuth2Error("invalid_token", "Manca id_espositore nel token", null));
            }
        }
        return OAuth2TokenValidatorResult.success();
    }
}