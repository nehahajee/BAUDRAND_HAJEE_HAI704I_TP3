package fr.umontpellier.hai704i.agence.api.vue;

import java.math.BigDecimal;

import fr.umontpellier.hai704i.agence.domaine.ReferenceOffre;
import fr.umontpellier.hai704i.agence.domaine.Reservation;

/**
 * La représentation d'une réservation publiée par l'agence.
 * Les identifiants sont ceux de l'agence, et les liens pointent vers l'agence :
 * le comparateur ne connaît ni l'adresse de l'hôtel, ni son prix de base.
 * La version voyage dans l'en-tête ETag, pas dans le corps.
 */
public record ReservationVue(String id,
                             String offerId,
                             String offerLink,
                             BigDecimal price,
                             int nbPersons,
                             String firstName,
                             String lastName,
                             String state,
                             String self) {

    public static ReservationVue depuis(Reservation r, String base) {
        String reference = new ReferenceOffre(r.hotel(), r.id()).texte();
        String offre = new ReferenceOffre(r.hotel(), r.offreId()).texte();
        return new ReservationVue(reference, offre, base + "/api/v1/offers/" + offre,
                r.price(), r.nbPersons(), r.firstName(), r.lastName(), r.state(),
                base + "/api/v1/bookings/" + reference);
    }
}
