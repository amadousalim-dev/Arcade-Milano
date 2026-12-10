package it.arsdigital.arcadeapi.repository;

import java.util.Optional;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Letture sulla tabella utente usate da accesso e scansioni. */
@Repository
public class UtenteRepository {

    public record Credenziali(long idUtente, String ruolo, String idEspositore, String passwordHash) {}

    private final JdbcClient jdbc;

    public UtenteRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** L'e-mail si confronta senza maiuscole e spazi, come la scrive l'utente. */
    public Optional<Credenziali> trovaPerEmail(String email) {
        return jdbc.sql("""
                SELECT id_utente, ruolo, id_espositore, password_hash
                FROM arcade.utente
                WHERE lower(email) = lower(:email)
                """)
                .param("email", email.trim())
                .query((rs, riga) -> new Credenziali(
                        rs.getLong("id_utente"),
                        rs.getString("ruolo"),
                        rs.getString("id_espositore"),
                        rs.getString("password_hash")))
                .optional();
    }

    /**
     * L'utente del token esiste ancora ed è un espositore di quell'espositore?
     * Serve se un account viene tolto o cambiato mentre il suo token è ancora valido.
     */
    public boolean espositoreAttivo(long idUtente, String idEspositore) {
        return jdbc.sql("""
                SELECT EXISTS (
                    SELECT 1 FROM arcade.utente
                    WHERE id_utente = :idUtente AND ruolo = 'espositore' AND id_espositore = :idEspositore)
                """)
                .param("idUtente", idUtente)
                .param("idEspositore", idEspositore)
                .query(Boolean.class)
                .single();
    }
}
