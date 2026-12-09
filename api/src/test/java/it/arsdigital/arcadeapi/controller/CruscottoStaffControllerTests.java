package it.arsdigital.arcadeapi.controller;

import it.arsdigital.arcadeapi.model.PuntoIngressi;
import it.arsdigital.arcadeapi.repository.AndamentoIngressiRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.time.OffsetDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "jwt.secret=chiave-di-prova-solo-per-i-test-almeno-32-caratteri")
@AutoConfigureMockMvc
class CruscottoStaffControllerTests {

    @Autowired private MockMvc mockMvc;

    @MockitoBean private AndamentoIngressiRepository repository;

    @Value("${server.servlet.context-path}") private String prefisso;

    private static RequestPostProcessor staff() {
        return jwt().authorities(new SimpleGrantedAuthority("ROLE_staff"));
    }

    private static RequestPostProcessor espositore() {
        return jwt().authorities(new SimpleGrantedAuthority("ROLE_espositore"));
    }

    @Test
    void andamentoRestituisceLaSerieAlRuoloStaff() throws Exception {
        when(repository.edizioneEsiste(2026)).thenReturn(true);
        PuntoIngressi punto = new PuntoIngressi(
                PuntoIngressi.CodicePadiglioneEnum.P1,
                OffsetDateTime.parse("2026-12-08T10:00:00+01:00"), 12, 2);
        punto.setPresentiStimati(9);
        when(repository.leggiSerie(eq(2026), isNull(), any(), any(), eq("1 minute"), eq(120)))
                .thenReturn(List.of(punto));
        when(repository.contaNonRiconosciuti(2026)).thenReturn(3);

        mockMvc.perform(get(prefisso + "/edizioni/2026/ingressi/andamento")
                        .contextPath(prefisso).with(staff())
                        .param("intervallo", "1m").param("permanenza_minuti", "120"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id_edizione").value(2026))
                .andExpect(jsonPath("$.serie[0].codice_padiglione").value("P1"))
                .andExpect(jsonPath("$.serie[0].ingressi_validi").value(12))
                .andExpect(jsonPath("$.serie[0].presenti_stimati").value(9))
                .andExpect(jsonPath("$.non_riconosciuti").value(3));
    }

    @Test
    void intervalloAssenteUsaCinqueMinutiComeDefault() throws Exception {
        when(repository.edizioneEsiste(2026)).thenReturn(true);
        when(repository.leggiSerie(eq(2026), isNull(), any(), any(), eq("5 minutes"), eq(120)))
                .thenReturn(List.of());

        mockMvc.perform(get(prefisso + "/edizioni/2026/ingressi/andamento")
                        .contextPath(prefisso).with(staff())
                        .param("permanenza_minuti", "120"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.intervallo").value("5m"));
    }
    @Test
    void espositoreNonPuoLeggereIlCruscottoStaff() throws Exception {
        mockMvc.perform(get(prefisso + "/edizioni/2026/ingressi/andamento")
                        .contextPath(prefisso).with(espositore()))
                .andExpect(status().isForbidden());
    }

    @Test
    void edizioneInesistenteRisponde404() throws Exception {
        when(repository.edizioneEsiste(2030)).thenReturn(false);
        mockMvc.perform(get(prefisso + "/edizioni/2030/ingressi/andamento")
                        .contextPath(prefisso).with(staff()))
                .andExpect(status().isNotFound());
    }
}
