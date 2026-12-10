package it.arsdigital.arcadeapi.controller;

import it.arsdigital.arcadeapi.api.ScansioneAlloStandApi;
import it.arsdigital.arcadeapi.model.EsclusioniContatto;
import it.arsdigital.arcadeapi.model.Informativa;
import it.arsdigital.arcadeapi.model.InvioContatti;
import it.arsdigital.arcadeapi.model.InvioScansioni;
import it.arsdigital.arcadeapi.model.RisultatoContatti;
import it.arsdigital.arcadeapi.model.RisultatoScansioni;
import it.arsdigital.arcadeapi.repository.EsclusioniContattoRepository;
import it.arsdigital.arcadeapi.repository.InformativaRepository;
import it.arsdigital.arcadeapi.repository.UtenteRepository;
import it.arsdigital.arcadeapi.scansioni.RegistrazioneContatti;
import it.arsdigital.arcadeapi.scansioni.RegistrazioneScansioni;
import it.arsdigital.arcadeapi.security.IdentitaEspositore;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class ScansioneAlloStandController implements ScansioneAlloStandApi {

    private final InformativaRepository informativaRepository;
    private final EsclusioniContattoRepository esclusioniRepository;
    private final UtenteRepository utenti;
    private final RegistrazioneScansioni registrazioneScansioni;
    private final RegistrazioneContatti registrazioneContatti;

    public ScansioneAlloStandController(InformativaRepository informativaRepository,
                                        EsclusioniContattoRepository esclusioniRepository,
                                        UtenteRepository utenti,
                                        RegistrazioneScansioni registrazioneScansioni,
                                        RegistrazioneContatti registrazioneContatti) {
        this.informativaRepository = informativaRepository;
        this.esclusioniRepository = esclusioniRepository;
        this.utenti = utenti;
        this.registrazioneScansioni = registrazioneScansioni;
        this.registrazioneContatti = registrazioneContatti;
    }

    @Override
    public ResponseEntity<Informativa> leggiInformativaCorrente() {
        return informativaRepository.leggiInVigore()
                .map(ResponseEntity::ok)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Nessuna informativa in vigore"));
    }

    @Override
    public ResponseEntity<EsclusioniContatto> leggiEsclusioniContatto(
            Integer idEdizione, OffsetDateTime da, LocalDate giorno) {
        if (!esclusioniRepository.edizioneEsiste(idEdizione)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Edizione non trovata");
        }
        // Il momento si prende prima della query: un biglietto venduto mentre si legge
        // rientra nella chiamata successiva (con "da" uguale a questo valore).
        OffsetDateTime aggiornatoIl = OffsetDateTime.now(ZoneId.of("Europe/Rome"));
        // Per ora il parametro da non si usa: l'elenco viene sempre restituito completo (B-07).
        List<String> codici = esclusioniRepository.codiciDaEscludere(idEdizione, giorno);

        EsclusioniContatto risposta = new EsclusioniContatto();
        risposta.setIdEdizione(idEdizione);
        risposta.setAggiornatoIl(aggiornatoIl);
        risposta.setCodici(codici);
        risposta.setTotale(codici.size());
        return ResponseEntity.ok(risposta);
    }

    @Override
    public ResponseEntity<RisultatoScansioni> inviaScansioni(InvioScansioni invioScansioni) {
        IdentitaEspositore chi = espositoreDelToken();
        RisultatoScansioni risposta = new RisultatoScansioni();
        risposta.setEsiti(registrazioneScansioni.registra(invioScansioni.getScansioni(), chi));
        return ResponseEntity.ok(risposta);
    }

    @Override
    public ResponseEntity<RisultatoContatti> inviaContatti(InvioContatti invioContatti) {
        IdentitaEspositore chi = espositoreDelToken();
        RisultatoContatti risposta = new RisultatoContatti();
        risposta.setEsiti(registrazioneContatti.registra(invioContatti.getContatti(), chi));
        return ResponseEntity.ok(risposta);
    }

    /** Utente ed espositore vengono dal token; si controlla anche che l'account sia ancora attivo. */
    private IdentitaEspositore espositoreDelToken() {
        IdentitaEspositore chi = IdentitaEspositore.daToken();
        if (!utenti.espositoreAttivo(chi.idUtente(), chi.idEspositore())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Account espositore non attivo");
        }
        return chi;
    }
}