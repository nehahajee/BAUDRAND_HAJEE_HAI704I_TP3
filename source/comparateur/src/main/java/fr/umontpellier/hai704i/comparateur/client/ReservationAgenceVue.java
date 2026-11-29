package fr.umontpellier.hai704i.comparateur.client;

import java.math.BigDecimal;

/** Ce que le comparateur lit d'une réservation publiée par l'agence. */
public record ReservationAgenceVue(String id,
                                   String offerId,
                                   BigDecimal price,
                                   int nbPersons,
                                   String firstName,
                                   String lastName,
                                   String state) {
}
