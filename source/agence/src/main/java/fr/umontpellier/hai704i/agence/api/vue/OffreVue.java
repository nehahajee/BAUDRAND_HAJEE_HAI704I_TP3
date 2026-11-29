package fr.umontpellier.hai704i.agence.api.vue;

import java.math.BigDecimal;
import java.time.LocalDate;

import fr.umontpellier.hai704i.agence.domaine.Offre;
import fr.umontpellier.hai704i.agence.domaine.ReferenceOffre;

/**
 * La représentation d'une offre publiée par l'agence : ce qui circule vers le comparateur.
 * Son {@code id} est la référence de l'agence ("peyrou-O-1001"), unique même si deux hôtels
 * emploient le même identifiant (A7.3). La marge viendra en A7.2.
 */
public record OffreVue(String id,
                       String hotelName,
                       String city,
                       BigDecimal price,
                       int nbPersons,
                       int nbBeds,
                       boolean breakfast,
                       LocalDate arrivalDate,
                       LocalDate departureDate) {

    public static OffreVue depuis(Offre o) {
        return new OffreVue(new ReferenceOffre(o.hotel(), o.id()).texte(), o.hotelName(), o.city(), o.price(), o.nbPersons(),
                o.nbBeds(), o.breakfast(), o.arrivalDate(), o.departureDate());
    }
}
