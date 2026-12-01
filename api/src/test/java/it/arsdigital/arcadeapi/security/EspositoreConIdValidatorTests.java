package it.arsdigital.arcadeapi.security;

import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EspositoreConIdValidatorTests {

    private final EspositoreConIdValidator validatore = new EspositoreConIdValidator();

    private static Jwt token(String ruolo, String idEspositore) {
        Jwt.Builder costruttore = Jwt.withTokenValue("prova").header("alg", "HS256").claim("ruolo", ruolo);
        if (idEspositore != null) {
            costruttore.claim("id_espositore", idEspositore);
        }
        return costruttore.build();
    }

    @Test
    void espositoreSenzaIdEdRifiutato() {
        assertTrue(validatore.validate(token("espositore", null)).hasErrors());
    }

    @Test
    void espositoreConIdEAccettato() {
        assertFalse(validatore.validate(token("espositore", "E001")).hasErrors());
    }

    @Test
    void altriRuoliNonRichiedonoId() {
        assertFalse(validatore.validate(token("staff", null)).hasErrors());
    }
}