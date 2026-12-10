package it.arsdigital.arcadeapi.controller;

import it.arsdigital.arcadeapi.api.PaginaEspositoreApi;
import it.arsdigital.arcadeapi.model.LeggiContattiEspositore200Response;
import it.arsdigital.arcadeapi.model.RiepilogoEspositore;
import it.arsdigital.arcadeapi.model.VisiteEspositore;
import it.arsdigital.arcadeapi.repository.PortaleEspositoreRepository;
import it.arsdigital.arcadeapi.repository.PortaleEspositoreRepository.ContattiPagina;
import it.arsdigital.arcadeapi.repository.PortaleEspositoreRepository.RiepilogoDati;
import it.arsdigital.arcadeapi.security.IsolamentoEspositore;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/**
 * Portale degli espositori: riepilogo, visite e contatti.
 * Ordine dei controlli: prima l'isolamento (403), poi la validita (400), poi l'esistenza (404),
 * cosi un espositore non scopre se l'id di un altro espositore esiste.
 * Esportazione CSV e cancellazione dei contatti: non ancora disponibili (501).
 */
@RestController
public class PaginaEspositoreController implements PaginaEspositoreApi {

    private final PortaleEspositoreRepository repository;

    public PaginaEspositoreController(PortaleEspositoreRepository repository) {
        this.repository = repository;
    }

    @Override
    public ResponseEntity<RiepilogoEspositore> leggiRiepilogoEspositore(String idEspositore, Integer idEdizione) {
        controllaAccesso(idEspositore);
        controllaEsistenza(idEspositore, idEdizione);
        RiepilogoDati dati = repository.riepilogo(idEspositore, idEdizione);
        RiepilogoEspositore risposta = new RiepilogoEspositore(
                idEspositore, idEdizione, dati.scannerUsato(), dati.contatti());
        risposta.setCodiceStand(dati.codiceStand());
        risposta.setVisiteTotali(dati.visiteTotali());
        risposta.setVisiteEdizionePrecedente(dati.visiteEdizionePrecedente());
        return ResponseEntity.ok(risposta);
    }

    @Override
    public ResponseEntity<VisiteEspositore> leggiVisiteEspositore(
            String idEspositore, Integer idEdizione, String raggruppa) {
        controllaAccesso(idEspositore);
        boolean perOra;
        if ("ora".equals(raggruppa)) {
            perOra = true;
        } else if ("giorno".equals(raggruppa)) {
            perOra = false;
        } else {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "raggruppa deve essere ora o giorno");
        }
        controllaEsistenza(idEspositore, idEdizione);
        var visite = repository.visite(idEspositore, idEdizione, perOra);
        VisiteEspositore risposta = new VisiteEspositore(idEdizione, !visite.isEmpty(), visite);
        if (!visite.isEmpty()) {
            risposta.setMediaPadiglione(repository.mediaPadiglione(idEspositore, idEdizione, perOra));
        }
        return ResponseEntity.ok(risposta);
    }

    @Override
    public ResponseEntity<LeggiContattiEspositore200Response> leggiContattiEspositore(
            String idEspositore, Integer idEdizione, Integer pagina, Integer perPagina) {
        controllaAccesso(idEspositore);
        controllaEsistenza(idEspositore, idEdizione);
        ContattiPagina contatti = repository.contatti(idEspositore, idEdizione, pagina, perPagina);
        return ResponseEntity.ok(new LeggiContattiEspositore200Response(
                pagina, perPagina, contatti.totale(), contatti.dati()));
    }

    @Override
    public ResponseEntity<Resource> esportaContattiEspositore(String idEspositore, Integer idEdizione) {
        controllaAccesso(idEspositore);
        throw new ResponseStatusException(HttpStatus.NOT_IMPLEMENTED, "Esportazione non ancora disponibile");
    }

    @Override
    public ResponseEntity<Void> cancellaContatto(String idContatto) {
        throw new ResponseStatusException(HttpStatus.NOT_IMPLEMENTED, "Cancellazione non ancora disponibile");
    }

    private void controllaAccesso(String idEspositore) {
        IsolamentoEspositore.controlla(SecurityContextHolder.getContext().getAuthentication(), idEspositore);
    }

    private void controllaEsistenza(String idEspositore, Integer idEdizione) {
        if (!repository.espositoreEsiste(idEspositore)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Espositore non trovato");
        }
        if (!repository.edizioneEsiste(idEdizione)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Edizione non trovata");
        }
    }
}
