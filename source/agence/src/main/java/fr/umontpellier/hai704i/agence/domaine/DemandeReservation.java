package fr.umontpellier.hai704i.agence.domaine;

/** Ce qu'il faut pour réserver une offre. {@code offreId} est l'identifiant de l'offre chez l'hôtel. */
public record DemandeReservation(String offreId, int nbPersons, String firstName, String lastName) {
}
