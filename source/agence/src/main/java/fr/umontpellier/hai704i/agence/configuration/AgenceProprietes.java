package fr.umontpellier.hai704i.agence.configuration;


import org.springframework.boot.context.properties.ConfigurationProperties;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;

@ConfigurationProperties(prefix = "agence")
/**
 * La configuration d'une agence. Tout ce qui distingue deux agences est ici :
 * délai, marge, secret présenté aux hôtels et liste des hôtels.
 */
public record AgenceProprietes(Duration delai, BigDecimal margePourcent, String secret,
                               List<HotelConfig> hotels) {
    /**Un hotel interrogé par l'agence */
    public record HotelConfig(String nom, String base){}
}