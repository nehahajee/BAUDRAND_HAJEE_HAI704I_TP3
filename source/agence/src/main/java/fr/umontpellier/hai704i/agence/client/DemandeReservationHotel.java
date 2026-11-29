package fr.umontpellier.hai704i.agence.client;

/** Le corps attendu par l'hôtel sur POST /api/v1/bookings. */
public record DemandeReservationHotel(String offerId, int nbPersons, String firstName, String lastName) {
}
