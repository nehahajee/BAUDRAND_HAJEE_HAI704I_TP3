package fr.umontpellier.hai704i.agence.service;

/** La référence de réservation ne désigne aucun hôtel de l'agence. Se traduit par un 404. */
public class ReservationInconnue extends RuntimeException {
    public ReservationInconnue(String reference) {
        super("aucune réservation de référence " + reference + " dans cette agence");
    }
}
