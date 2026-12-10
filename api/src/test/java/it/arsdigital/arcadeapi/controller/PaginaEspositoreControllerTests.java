package it.arsdigital.arcadeapi.controller;

import it.arsdigital.arcadeapi.model.Contatto;
import it.arsdigital.arcadeapi.model.MediaPadiglione;
import it.arsdigital.arcadeapi.model.VisitaOra;
import it.arsdigital.arcadeapi.repository.PortaleEspositoreRepository;
import it.arsdigital.arcadeapi.repository.PortaleEspositoreRepository.ContattiPagina;
import it.arsdigital.arcadeapi.repository.PortaleEspositoreRepository.RiepilogoDati;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.math.BigDecimal;
import java.util.List;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "jwt.secret=chiave-di-prova-solo-per-i-test-almeno-32-caratteri")
@AutoConfigureMockMvc
class PaginaEspositoreControllerTests {

    @Autowired private MockMvc mockMvc;

    @MockitoBean private PortaleEspositoreRepository repository;

    @Value("${server.servlet.context-path}") private String prefisso;

    @BeforeEach
    void preparaRepository() {
        when(repository.espositoreEsiste(anyString())).thenReturn(true);
        when(repository.edizioneEsiste(2025)).thenReturn(true);
    }

    private static RequestPostProcessor espositore(String idEspositore) {
        return jwt().jwt(j -> j.claim("ruolo", "espositore").claim("id_espositore", idEspositore))
                .authorities(new SimpleGrantedAuthority("ROLE_espositore"));
    }

    private static RequestPostProcessor ruolo(String ruolo) {
        return jwt().authorities(new SimpleGrantedAuthority("ROLE_" + ruolo));
    }

    // ---- isolamento ----

    @Test
    void espositoreNonPuoLeggereIDatiDiUnAltroEspositore() throws Exception {
        for (String percorso : List.of("riepilogo", "visite", "contatti")) {
            mockMvc.perform(get(prefisso + "/espositori/ESP005/" + percorso)
                            .contextPath(prefisso).with(espositore("ESP019"))
                            .param("id_edizione", "2025"))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.codice").value("NON_AUTORIZZATO"));
        }
        verifyNoInteractions(repository);
    }

    @Test
    void tokenEspositoreSenzaIdEspositoreNonPassa() throws Exception {
        mockMvc.perform(get(prefisso + "/espositori/ESP019/riepilogo")
                        .contextPath(prefisso).with(ruolo("espositore"))
                        .param("id_edizione", "2025"))
                .andExpect(status().isForbidden());
        verifyNoInteractions(repository);
    }

    @Test
    void senzaTokenRisponde401() throws Exception {
        mockMvc.perform(get(prefisso + "/espositori/ESP019/riepilogo")
                        .contextPath(prefisso).param("id_edizione", "2025"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void staffENonPossonoLeggereIContatti() throws Exception {
        for (String r : List.of("staff", "commerciale", "direzione")) {
            mockMvc.perform(get(prefisso + "/espositori/ESP019/contatti")
                            .contextPath(prefisso).with(ruolo(r)).param("id_edizione", "2025"))
                    .andExpect(status().isForbidden());
        }
        verifyNoInteractions(repository);
    }

    // ---- riepilogo ----

    @Test
    void espositoreLeggeIlProprioRiepilogo() throws Exception {
        when(repository.riepilogo("ESP019", 2025))
                .thenReturn(new RiepilogoDati("P2-A03", true, 212, 5, 180));

        mockMvc.perform(get(prefisso + "/espositori/ESP019/riepilogo")
                        .contextPath(prefisso).with(espositore("ESP019"))
                        .param("id_edizione", "2025"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id_espositore").value("ESP019"))
                .andExpect(jsonPath("$.codice_stand").value("P2-A03"))
                .andExpect(jsonPath("$.scanner_usato").value(true))
                .andExpect(jsonPath("$.visite_totali").value(212))
                .andExpect(jsonPath("$.contatti").value(5))
                .andExpect(jsonPath("$.visite_edizione_precedente").value(180));
    }

    @Test
    void ilCommercialePuoLeggereIlRiepilogoDiQualsiasiEspositore() throws Exception {
        when(repository.riepilogo("ESP005", 2025))
                .thenReturn(new RiepilogoDati("P1-A01", false, null, 0, null));

        mockMvc.perform(get(prefisso + "/espositori/ESP005/riepilogo")
                        .contextPath(prefisso).with(ruolo("commerciale"))
                        .param("id_edizione", "2025"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.scanner_usato").value(false));
    }

    @Test
    void edizioneInesistenteRisponde404() throws Exception {
        when(repository.edizioneEsiste(2030)).thenReturn(false);
        mockMvc.perform(get(prefisso + "/espositori/ESP019/riepilogo")
                        .contextPath(prefisso).with(espositore("ESP019"))
                        .param("id_edizione", "2030"))
                .andExpect(status().isNotFound());
    }

    @Test
    void espositoreInesistenteRisponde404() throws Exception {
        when(repository.espositoreEsiste("ESP999")).thenReturn(false);
        mockMvc.perform(get(prefisso + "/espositori/ESP999/riepilogo")
                        .contextPath(prefisso).with(ruolo("commerciale"))
                        .param("id_edizione", "2025"))
                .andExpect(status().isNotFound());
    }
    // ---- visite ----

    @Test
    void visiteRestituisconoLaSerieELaMediaDelPadiglione() throws Exception {
        VisitaOra visita = new VisitaOra("P2-A03", LocalDate.of(2025, 12, 19), 12);
        visita.setOra("10:00");
        MediaPadiglione media = new MediaPadiglione(LocalDate.of(2025, 12, 19), 7);
        media.setOra("10:00");
        media.setMediaScansioni(new BigDecimal("8.50"));
        when(repository.visite("ESP019", 2025, true)).thenReturn(List.of(visita));
        when(repository.mediaPadiglione("ESP019", 2025, true)).thenReturn(List.of(media));

        mockMvc.perform(get(prefisso + "/espositori/ESP019/visite")
                        .contextPath(prefisso).with(espositore("ESP019"))
                        .param("id_edizione", "2025").param("raggruppa", "ora"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.scanner_usato").value(true))
                .andExpect(jsonPath("$.visite[0].scansioni").value(12))
                .andExpect(jsonPath("$.visite[0].ora").value("10:00"))
                .andExpect(jsonPath("$.media_padiglione[0].stand_nel_campione").value(7))
                .andExpect(jsonPath("$.media_padiglione[0].media_scansioni").value(8.5));
    }

    @Test
    void senzaVisiteLoScannerRisultaNonUsatoENonSiCalcolaLaMedia() throws Exception {
        when(repository.visite("ESP019", 2025, true)).thenReturn(List.of());

        mockMvc.perform(get(prefisso + "/espositori/ESP019/visite")
                        .contextPath(prefisso).with(espositore("ESP019"))
                        .param("id_edizione", "2025"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.scanner_usato").value(false));
        verify(repository, org.mockito.Mockito.never()).mediaPadiglione(anyString(), org.mockito.ArgumentMatchers.anyInt(), org.mockito.ArgumentMatchers.anyBoolean());
    }

    @Test
    void raggruppaNonValidoRisponde400() throws Exception {
        mockMvc.perform(get(prefisso + "/espositori/ESP019/visite")
                        .contextPath(prefisso).with(espositore("ESP019"))
                        .param("id_edizione", "2025").param("raggruppa", "settimana"))
                .andExpect(status().isBadRequest());
    }

    // ---- contatti ----

    @Test
    void espositoreLeggeIPropriContatti() throws Exception {
        Contatto contatto = new Contatto("L2500001", 2025, "P2-A03",
                OffsetDateTime.parse("2025-12-19T11:15:00+01:00"), "demo@example.com");
        contatto.setFasciaEta(Contatto.FasciaEtaEnum._25_34);
        contatto.setProvincia("MI");
        contatto.setInteresse(Contatto.InteresseEnum.NEWSLETTER);
        when(repository.contatti("ESP019", 2025, 1, 50))
                .thenReturn(new ContattiPagina(1, List.of(contatto)));

        mockMvc.perform(get(prefisso + "/espositori/ESP019/contatti")
                        .contextPath(prefisso).with(espositore("ESP019"))
                        .param("id_edizione", "2025"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totale").value(1))
                .andExpect(jsonPath("$.dati[0].email").value("demo@example.com"))
                .andExpect(jsonPath("$.dati[0].fascia_eta").value("25-34"))
                .andExpect(jsonPath("$.dati[0].interesse").value("newsletter"));
    }

    // ---- non ancora disponibile ----

    @Test
    void esportazioneContattiRisponde501() throws Exception {
        mockMvc.perform(get(prefisso + "/espositori/ESP019/contatti/esportazione")
                        .contextPath(prefisso).with(espositore("ESP019"))
                        .param("id_edizione", "2025"))
                .andExpect(status().isNotImplemented());
    }
}
