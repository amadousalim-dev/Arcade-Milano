package it.arsdigital.arcadeapi.security;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;

import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.stereotype.Component;

import com.nimbusds.jose.jwk.source.ImmutableSecret;

/**
 * Firma i token emessi da POST /accesso con la stessa chiave (JWT_SECRET) che SecurityConfig usa per verificarli.
 * La durata si imposta con JWT_DURATA (predefinita 24 ore: un giorno di fiera).
 */
@Component
public class EmissioneToken {

    private final JwtEncoder encoder;
    private final Duration durata;

    public EmissioneToken(@Value("${jwt.secret:}") String segreto,
                          @Value("${jwt.durata:PT24H}") Duration durata) {
        byte[] byteSegreto = segreto.getBytes(StandardCharsets.UTF_8);
        this.encoder = new NimbusJwtEncoder(new ImmutableSecret<>(new SecretKeySpec(byteSegreto, "HmacSHA256")));
        this.durata = durata;
    }

    public record TokenEmesso(String token, Instant scadeIl) {}

    public TokenEmesso emetti(long idUtente, String ruolo, String idEspositore) {
        Instant adesso = Instant.now();
        Instant scadenza = adesso.plus(durata);
        JwtClaimsSet.Builder dati = JwtClaimsSet.builder()
                .subject(Long.toString(idUtente))
                .issuedAt(adesso)
                .expiresAt(scadenza)
                .claim("ruolo", ruolo)
                .claim("id_utente", idUtente);
        if (idEspositore != null) {
            dati.claim("id_espositore", idEspositore);
        }
        JwsHeader intestazione = JwsHeader.with(MacAlgorithm.HS256).type("JWT").build();
        String token = encoder.encode(JwtEncoderParameters.from(intestazione, dati.build())).getTokenValue();
        return new TokenEmesso(token, scadenza);
    }
}
