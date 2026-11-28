package fr.umontpellier.hai704i.comparateur.domaine;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Une offre vue par le comparateur : la même chambre peut venir de deux agences, à deux prix.
 * C'est donc le couple (agence, reference) qui l'identifie ; {@code reference} est celle de l'agence.
 */
public record OffreComparee(String agence,
                            String reference,
                            String hotelName,
                            String city,
                            BigDecimal price,
                            int nbPersons,
                            int nbBeds,
                            boolean breakfast,
                            LocalDate arrivalDate,
                            LocalDate departureDate) {
}
