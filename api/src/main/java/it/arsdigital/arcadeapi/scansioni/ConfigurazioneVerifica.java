package it.arsdigital.arcadeapi.scansioni;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Accende la verifica periodica dei contatti. Si spegne con CONTATTI_VERIFICA_ATTIVA=false (per esempio nei test). */
@Configuration
@EnableScheduling
@ConditionalOnProperty(name = "contatti.verifica.attiva", havingValue = "true", matchIfMissing = true)
public class ConfigurazioneVerifica {
}
