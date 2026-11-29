package fr.umontpellier.hai704i.comparateur.domaine;

import java.math.BigDecimal;

/**
 * Une réservation vue par le comparateur. Elle a été faite auprès d'une agence :
 * c'est le couple (agence, reference) qui permet de la retrouver.
 */
public record ReservationComparee(String agence,
                                  String reference,
                                  String offre,
                                  BigDecimal price,
                                  int nbPersons,
                                  String firstName,
                                  String lastName,
                                  String state) {
}
