package it.arsdigital.arcadeapi.repository;

import it.arsdigital.arcadeapi.model.Contatto;
import it.arsdigital.arcadeapi.model.MediaPadiglione;
import it.arsdigital.arcadeapi.model.VisitaOra;

import java.util.List;

/** Letture del portale degli espositori. Il controllo "solo i propri dati" sta nel controller. */
public interface PortaleEspositoreRepository {

    boolean espositoreEsiste(String idEspositore);

    boolean edizioneEsiste(int idEdizione);

    RiepilogoDati riepilogo(String idEspositore, int idEdizione);

    /** Visite degli stand dell'espositore, per ora (perOra = true) o per giorno. Vuoto se non ha usato lo scanner. */
    List<VisitaOra> visite(String idEspositore, int idEdizione, boolean perOra);

    /** Media del padiglione dell'espositore. mediaScansioni e vuota se gli stand nel campione sono meno di cinque. */
    List<MediaPadiglione> mediaPadiglione(String idEspositore, int idEdizione, boolean perOra);

    /** Solo contatti con consenso all'espositore, verificati e di maggiorenni. */
    ContattiPagina contatti(String idEspositore, int idEdizione, int pagina, int perPagina);

    /** visiteTotali e visiteEdizionePrecedente sono null quando lo scanner non e stato usato (sconosciute, non zero). */
    record RiepilogoDati(String codiceStand, boolean scannerUsato, Integer visiteTotali,
                         int contatti, Integer visiteEdizionePrecedente) {
    }

    record ContattiPagina(int totale, List<Contatto> dati) {
    }
}
