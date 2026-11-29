package fr.umontpellier.hai704i.agence.client;

import java.math.BigDecimal;

/** Ce que l'agence lit d'une réservation de l'hôtel : sa propre lecture du JSON publié par l'hôtel. */
public record ReservationHotelVue(String id,
                                  String offerLink,
                                  BigDecimal price,
                                  int nbPersons,
                                  String firstName,
                                  String lastName,
                                  String state) {
}
