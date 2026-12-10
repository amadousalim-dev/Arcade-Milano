package it.arsdigital.arcadeapi.controller;

import it.arsdigital.arcadeapi.repository.UtenteRepository;
import it.arsdigital.arcadeapi.repository.UtenteRepository.Credenziali;
import it.arsdigital.arcadeapi.scansioni.RegistrazioneScansioni;
import it.arsdigital.arcadeapi.scansioni.StandRepository;
import it.arsdigital.arcadeapi.scansioni.StandRepository.StandDellEspositore;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.emptyOrNullString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Test senza database: accesso e identità dal token. I controlli sui dati sono in scansioni/*Tests. */
@SpringBootTest(properties = {"jwt.secret=chiave-di-prova-solo-per-i-test-almeno-32-caratteri",
        "contatti.verifica.attiva=false"})
@AutoConfigureMockMvc
class AccessoControllerTests {

    private static final String HASH = new BCryptPasswordEncoder().encode("giusta");
    private static final String SCANSIONE = """
            {"scansioni":[{"id_client":"7c1e8a7e-2d4b-4a39-9a51-3f0f7c2b9b10","codice_stand":"P1-A01","codice_letto":"T1"}]}
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UtenteRepository utenti;

    @MockitoBean
    private StandRepository stand;

    @MockitoBean
    private RegistrazioneScansioni registrazioneScansioni;

    @Value("${server.servlet.context-path}")
    private String prefisso;

    @Test
    void accessoGiustoRestituisceTokenEStand() throws Exception {
        when(utenti.trovaPerEmail("a@example.com"))
                .thenReturn(Optional.of(new Credenziali(101, "espositore", "ESP005", HASH)));
        when(stand.standDellEspositore("ESP005"))
                .thenReturn(Optional.of(new StandDellEspositore(2026, List.of("P1-A01"))));

        mockMvc.perform(post(prefisso + "/accesso").contextPath(prefisso).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"a@example.com\",\"password\":\"giusta\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value(not(emptyOrNullString())))
                .andExpect(jsonPath("$.id_utente").value(101))
                .andExpect(jsonPath("$.stand[0]").value("P1-A01"));
    }

    @Test
    void passwordSbagliataRisponde401() throws Exception {
        when(utenti.trovaPerEmail("a@example.com"))
                .thenReturn(Optional.of(new Credenziali(101, "espositore", "ESP005", HASH)));

        mockMvc.perform(post(prefisso + "/accesso").contextPath(prefisso).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"a@example.com\",\"password\":\"sbagliata\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void utenteSenzaPasswordImpostataNonEntra() throws Exception {
        when(utenti.trovaPerEmail("a@example.com"))
                .thenReturn(Optional.of(new Credenziali(101, "espositore", "ESP005", null)));

        mockMvc.perform(post(prefisso + "/accesso").contextPath(prefisso).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"a@example.com\",\"password\":\"qualsiasi\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void tokenSenzaIdUtenteNonPuoRegistrareVisite() throws Exception {
        mockMvc.perform(post(prefisso + "/scansioni").contextPath(prefisso)
                        .with(jwt().jwt(t -> t.claim("ruolo", "espositore").claim("id_espositore", "ESP005"))
                                .authorities(new SimpleGrantedAuthority("ROLE_espositore")))
                        .contentType(MediaType.APPLICATION_JSON).content(SCANSIONE))
                .andExpect(status().isForbidden());
        verify(registrazioneScansioni, never()).registra(any(), any());
    }

    @Test
    void accountNonPiuEspositoreNonPuoRegistrareVisite() throws Exception {
        when(utenti.espositoreAttivo(anyLong(), anyString())).thenReturn(false);

        mockMvc.perform(post(prefisso + "/scansioni").contextPath(prefisso)
                        .with(jwt().jwt(t -> t.claim("ruolo", "espositore").claim("id_espositore", "ESP005")
                                        .claim("id_utente", 101L))
                                .authorities(new SimpleGrantedAuthority("ROLE_espositore")))
                        .contentType(MediaType.APPLICATION_JSON).content(SCANSIONE))
                .andExpect(status().isForbidden());
        verify(registrazioneScansioni, never()).registra(any(), any());
    }
}
