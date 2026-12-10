package it.arsdigital.arcadeapi.security;

import jakarta.servlet.DispatcherType;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.web.BearerTokenResolver;
import org.springframework.security.oauth2.server.resource.web.DefaultBearerTokenResolver;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

/**
 * Autenticazione con token firmato (decisione B-05).
 * I ruoli per operazione sono scritti a mano in questa tabella, copiati dal campo x-ruoli di api/openapi.yaml: se il contratto cambia vanno riallineati.
 * Tutto cio che non e in elenco e vietato.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    SecurityFilterChain filtri(HttpSecurity http) throws Exception {
        AuthenticationEntryPoint nonAutenticato = (richiesta, risposta, errore) ->
                scriviErrore(risposta, 401, "NON_AUTENTICATO", "Token assente, non valido o scaduto.");
        AccessDeniedHandler nonAutorizzato = (richiesta, risposta, errore) ->
                scriviErrore(risposta, 403, "NON_AUTORIZZATO", "Il ruolo non pu\u00f2 eseguire l'operazione.");

        http
            .cors(Customizer.withDefaults())
            .csrf(csrf -> csrf.disable())
            .sessionManagement(sessione -> sessione.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(regole -> regole
                .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                .requestMatchers(HttpMethod.POST, "/accesso").permitAll()
                .requestMatchers(HttpMethod.GET, "/edizioni").hasAnyRole("commerciale", "direttore_commerciale", "amministrazione", "direzione", "staff", "espositore", "amministratore")
                .requestMatchers(HttpMethod.GET, "/edizioni/*").hasAnyRole("commerciale", "direttore_commerciale", "amministrazione", "direzione", "staff", "espositore", "amministratore")
                .requestMatchers(HttpMethod.GET, "/padiglioni").hasAnyRole("commerciale", "direttore_commerciale", "amministrazione", "direzione", "staff", "espositore", "amministratore")
                .requestMatchers(HttpMethod.GET, "/edizioni/*/stand").hasAnyRole("commerciale", "direttore_commerciale", "amministrazione", "direzione")
                .requestMatchers(HttpMethod.GET, "/edizioni/*/listino").hasAnyRole("commerciale", "direttore_commerciale", "amministrazione", "direzione")
                .requestMatchers(HttpMethod.GET, "/edizioni/*/rinnovi").hasAnyRole("commerciale", "direttore_commerciale")
                .requestMatchers(HttpMethod.GET, "/espositori").hasAnyRole("commerciale", "direttore_commerciale", "amministrazione")
                .requestMatchers(HttpMethod.POST, "/espositori").hasAnyRole("commerciale")
                .requestMatchers(HttpMethod.GET, "/espositori/*").hasAnyRole("commerciale", "direttore_commerciale", "amministrazione", "espositore")
                .requestMatchers(HttpMethod.GET, "/preventivi").hasAnyRole("commerciale", "direttore_commerciale")
                .requestMatchers(HttpMethod.POST, "/preventivi").hasAnyRole("commerciale")
                .requestMatchers(HttpMethod.GET, "/preventivi/*").hasAnyRole("commerciale", "direttore_commerciale")
                .requestMatchers(HttpMethod.POST, "/preventivi/*/invio").hasAnyRole("commerciale")
                .requestMatchers(HttpMethod.POST, "/preventivi/*/approvazione").hasAnyRole("direttore_commerciale")
                .requestMatchers(HttpMethod.POST, "/preventivi/*/perdita").hasAnyRole("commerciale", "direttore_commerciale")
                .requestMatchers(HttpMethod.POST, "/preventivi/*/contratto").hasAnyRole("commerciale")
                .requestMatchers(HttpMethod.GET, "/contratti").hasAnyRole("commerciale", "direttore_commerciale", "amministrazione")
                .requestMatchers(HttpMethod.GET, "/contratti/*").hasAnyRole("commerciale", "direttore_commerciale", "amministrazione", "espositore")
                .requestMatchers(HttpMethod.POST, "/contratti/*/cambio-stand").hasAnyRole("commerciale", "amministrazione")
                .requestMatchers(HttpMethod.POST, "/contratti/*/disdetta").hasAnyRole("commerciale", "amministrazione")
                .requestMatchers(HttpMethod.POST, "/contratti/*/deroga-allestimento").hasAnyRole("amministrazione")
                .requestMatchers(HttpMethod.GET, "/pagamenti").hasAnyRole("amministrazione", "commerciale")
                .requestMatchers(HttpMethod.PATCH, "/pagamenti/*").hasAnyRole("amministrazione")
                .requestMatchers(HttpMethod.POST, "/pagamenti/*/solleciti").hasAnyRole("sistema_flussi", "amministrazione")
                .requestMatchers(HttpMethod.GET, "/anomalie").hasAnyRole("commerciale", "amministrazione", "direzione")
                .requestMatchers(HttpMethod.GET, "/edizioni/*/ingressi/andamento").hasAnyRole("staff", "direzione")
                .requestMatchers(HttpMethod.POST, "/ingressi").hasAnyRole("sistema_varchi")
                .requestMatchers(HttpMethod.GET, "/espositori/*/riepilogo").hasAnyRole("espositore", "commerciale", "direzione")
                .requestMatchers(HttpMethod.GET, "/espositori/*/visite").hasAnyRole("espositore", "commerciale", "direzione")
                .requestMatchers(HttpMethod.GET, "/espositori/*/contatti").hasAnyRole("espositore")
                .requestMatchers(HttpMethod.GET, "/espositori/*/contatti/esportazione").hasAnyRole("espositore")
                .requestMatchers(HttpMethod.DELETE, "/contatti/*").hasAnyRole("amministratore")
                .requestMatchers(HttpMethod.POST, "/scansioni").hasAnyRole("espositore")
                .requestMatchers(HttpMethod.POST, "/contatti").hasAnyRole("espositore")
                .requestMatchers(HttpMethod.GET, "/edizioni/*/biglietti/esclusioni-contatto").hasAnyRole("espositore")
                .requestMatchers(HttpMethod.GET, "/informativa/corrente").hasAnyRole("espositore")
                .anyRequest().denyAll())
            .oauth2ResourceServer(risorsa -> risorsa
                .bearerTokenResolver(letturaToken())
                .jwt(jwt -> jwt.jwtAuthenticationConverter(convertitore()))
                .authenticationEntryPoint(nonAutenticato)
                .accessDeniedHandler(nonAutorizzato))
            .exceptionHandling(errori -> errori
                .authenticationEntryPoint(nonAutenticato)
                .accessDeniedHandler(nonAutorizzato));
        return http.build();
    }

    /** La chiave sta nell'ambiente (JWT_SECRET), mai nel repository. */
    @Bean
    JwtDecoder jwtDecoder(@Value("${jwt.secret:}") String segreto) {
        byte[] byteSegreto = segreto.getBytes(StandardCharsets.UTF_8);
        if (byteSegreto.length < 32) {
            throw new IllegalStateException("JWT_SECRET mancante o troppo corto: servono almeno 32 caratteri");
        }
        SecretKey chiave = new SecretKeySpec(byteSegreto, "HmacSHA256");
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(chiave).macAlgorithm(MacAlgorithm.HS256).build();
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(JwtValidators.createDefault(), new EspositoreConIdValidator()));
        return decoder;
    }

    /**
     * Il token si legge da "Authorization: Bearer ..." oppure, in alternativa, dall'intestazione X-Arcade-Token,
     * per i client (come i connettori personalizzati di Power Apps) che non permettono di impostare Authorization
     * da una formula. POST /accesso non legge token: un token vecchio non deve impedire di accedere di nuovo.
     */
    private static BearerTokenResolver letturaToken() {
        DefaultBearerTokenResolver standard = new DefaultBearerTokenResolver();
        return richiesta -> {
            // Percorso senza il context-path (/v1): non dipende da come è mappata la servlet.
            String percorso = richiesta.getRequestURI().substring(richiesta.getContextPath().length());
            if ("/accesso".equals(percorso)) {
                return null;
            }
            String token = standard.resolve(richiesta);
            if (token != null) {
                return token;
            }
            String alternativo = richiesta.getHeader("X-Arcade-Token");
            if (alternativo == null || alternativo.isBlank()) {
                return null;
            }
            return alternativo.startsWith("Bearer ") ? alternativo.substring(7).trim() : alternativo.trim();
        };
    }

    /** Il campo "ruolo" del token diventa l'autorita ROLE_<ruolo>. */
    private JwtAuthenticationConverter convertitore() {
        JwtAuthenticationConverter convertitore = new JwtAuthenticationConverter();
        convertitore.setJwtGrantedAuthoritiesConverter(jwt -> {
            Collection<GrantedAuthority> ruoli = new ArrayList<>();
            String ruolo = jwt.getClaimAsString("ruolo");
            if (ruolo != null && !ruolo.isBlank()) {
                ruoli.add(new SimpleGrantedAuthority("ROLE_" + ruolo));
            }
            return ruoli;
        });
        return convertitore;
    }

    /** Per la demo l'API accetta chiamate dai browser da qualsiasi origine. Da restringere dopo il SAL. */
    @Bean
    CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configurazione = new CorsConfiguration();
        configurazione.setAllowedOrigins(List.of("*"));
        configurazione.setAllowedMethods(List.of("GET", "POST", "PATCH", "DELETE", "OPTIONS"));
        configurazione.setAllowedHeaders(List.of("Authorization", "X-Arcade-Token", "Content-Type", "Accept"));
        UrlBasedCorsConfigurationSource sorgente = new UrlBasedCorsConfigurationSource();
        sorgente.registerCorsConfiguration("/**", configurazione);
        return sorgente;
    }

    private static void scriviErrore(HttpServletResponse risposta, int stato, String codice, String messaggio)
            throws IOException {
        risposta.setStatus(stato);
        risposta.setContentType("application/json");
        risposta.setCharacterEncoding("UTF-8");
        risposta.getWriter().write("{\"codice\":\"" + codice + "\",\"messaggio\":\"" + messaggio + "\"}");
    }
}