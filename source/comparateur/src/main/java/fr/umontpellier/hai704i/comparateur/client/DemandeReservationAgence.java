package fr.umontpellier.hai704i.comparateur.client;

/** Le corps attendu par l'agence sur POST /api/v1/bookings. */
public record DemandeReservationAgence(String offerId, int nbPersons, String firstName, String lastName) {
}
