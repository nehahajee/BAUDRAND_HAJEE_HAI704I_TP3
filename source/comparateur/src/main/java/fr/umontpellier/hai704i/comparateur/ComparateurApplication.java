package fr.umontpellier.hai704i.comparateur;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/** Le comparateur : un client en ligne de commande des agences. Application non web. */
@SpringBootApplication
@ConfigurationPropertiesScan
public class ComparateurApplication {

    public static void main(String[] args) {
        SpringApplication.run(ComparateurApplication.class, args);
    }
}
