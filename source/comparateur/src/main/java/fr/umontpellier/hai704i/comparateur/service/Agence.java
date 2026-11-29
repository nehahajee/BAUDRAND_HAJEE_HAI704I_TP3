package fr.umontpellier.hai704i.comparateur.service;

import java.time.LocalDate;

import fr.umontpellier.hai704i.comparateur.domaine.CreationReservation;
import fr.umontpellier.hai704i.comparateur.domaine.OffreComparee;
import fr.umontpellier.hai704i.comparateur.domaine.ReservationComparee;
import fr.umontpellier.hai704i.comparateur.domaine.ResultatAgence;

/**
 * Ce que le comparateur attend d'une agence, sans dire comment on la joint.
 * La réalisation HTTP est {@code client.ClientAgence}.
 * Chaque méthode peut lever {@link AgenceIndisponible} (panne) ou {@link RefusAgence} (refus).
 */
public interface Agence {

    String nom();

    ResultatAgence chercher(String ville, LocalDate arrivee, LocalDate depart, Integer personnes);

    OffreComparee offre(String reference);

    /**
     * @param cleIdempotence fournie par le comparateur ; la même clé rejouée ne réserve pas deux fois
     */
    CreationReservation reserver(String referenceOffre, int nbPersons, String firstName,
                                 String lastName, String cleIdempotence);

    ReservationComparee reservation(String reference);
}
