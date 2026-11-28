package fr.umontpellier.hai704i.agence.domaine;

import java.math.BigDecimal;

/**
 * Une réservation telle que l'agence la manipule.
 * {@code id} et {@code offreId} sont les identifiants CHEZ l'hôtel ; {@code hotel} est son nom dans l'agence.
 * {@code version} est l'ETag rendu par l'hôtel : il change à chaque modification.
 */
public record Reservation(String id,
                          String hotel,
                          String offreId,
                          BigDecimal price,
                          int nbPersons,
                          String firstName,
                          String lastName,
                          String state,
                          String version) {

    /** Une copie avec un autre prix : un record ne se modifie pas. */
    public Reservation avecPrix(BigDecimal nouveauPrix) {
        return new Reservation(id, hotel, offreId, nouveauPrix, nbPersons, firstName, lastName, state, version);
    }
}
