package fr.umontpellier.hai704i.comparateur.configuration;

import java.time.Duration;
import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** La configuration du comparateur : le délai d'attente et la liste des agences interrogées. */
@ConfigurationProperties(prefix = "comparateur")
public record ComparateurProprietes(Duration delai, List<AgenceConfig> agences) {

    /** Une agence interrogée par le comparateur. */
    public record AgenceConfig(String nom, String base) { }
}
