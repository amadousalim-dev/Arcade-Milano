package it.arsdigital.arcadeapi.repository;

import it.arsdigital.arcadeapi.model.PuntoIngressi;

import java.time.OffsetDateTime;
import java.util.List;

public interface AndamentoIngressiRepository {
    boolean edizioneEsiste(int idEdizione);
    List<PuntoIngressi> leggiSerie(int idEdizione, String codicePadiglione,
                                   OffsetDateTime da, OffsetDateTime a,
                                   String passoSql, int permanenzaMinuti);
    int contaNonRiconosciuti(int idEdizione);
}
