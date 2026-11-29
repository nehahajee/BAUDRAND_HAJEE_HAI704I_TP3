package fr.umontpellier.hai704i.comparateur.client;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Ce que le comparateur lit d'une offre de l'agence : sa propre lecture du JSON de l'agence. */
public record OffreAgenceVue(String id,
                             String hotelName,
                             String city,
                             BigDecimal price,
                             int nbPersons,
                             int nbBeds,
                             boolean breakfast,
                             LocalDate arrivalDate,
                             LocalDate departureDate) {
}
