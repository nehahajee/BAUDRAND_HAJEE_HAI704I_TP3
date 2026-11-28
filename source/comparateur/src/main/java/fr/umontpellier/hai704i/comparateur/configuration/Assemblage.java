package fr.umontpellier.hai704i.comparateur.configuration;

import java.util.List;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

import fr.umontpellier.hai704i.comparateur.client.ClientAgence;
import fr.umontpellier.hai704i.comparateur.service.Agence;

/** Fabrique un client par agence configurée : le service, lui, ne connaît que l'interface Agence. */
@Configuration
public class Assemblage {

    @Bean
    public List<Agence> agences(RestClient.Builder builder, ComparateurProprietes proprietes) {
        return proprietes.agences().stream()
                .map(a -> (Agence) new ClientAgence(builder, a.nom(), a.base(), proprietes.delai()))
                .toList();
    }
}
