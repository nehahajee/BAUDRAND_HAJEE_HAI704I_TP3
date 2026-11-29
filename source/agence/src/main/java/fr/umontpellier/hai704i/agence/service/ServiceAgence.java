package fr.umontpellier.hai704i.agence.service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import fr.umontpellier.hai704i.agence.domaine.CreationReservation;
import fr.umontpellier.hai704i.agence.domaine.DemandeReservation;
import fr.umontpellier.hai704i.agence.domaine.Incident;
import fr.umontpellier.hai704i.agence.domaine.Marge;
import fr.umontpellier.hai704i.agence.domaine.ResultatRecherche;
import org.springframework.stereotype.Service;

import fr.umontpellier.hai704i.agence.domaine.Offre;
import fr.umontpellier.hai704i.agence.domaine.ReferenceOffre;
import fr.umontpellier.hai704i.agence.domaine.Reservation;

/**
 * La logique de l'agence. Elle ne connaît que l'interface {@link Hotel} :
 * aucun import de Spring Web, aucune URL, aucun code de statut (A4.6).
 *
 * Elle interroge tous les hôtels configurés et rend un résultat partiel si certains
 * sont en panne (A6.3). Elle retrouve l'hôtel d'une offre grâce à sa référence (A7.3).
 * Le prix qu'elle rend est toujours celui de l'agence, marge comprise (A7.2) :
 * le prix de l'hôtel ne sort pas de ce service.
 */
@Service
public class ServiceAgence {

    private final List<Hotel> hotels;
    /** Les mêmes hôtels, retrouvables par leur nom : c'est le préfixe des références. */
    private final Map<String, Hotel> hotelsParNom = new LinkedHashMap<>();
    private final Marge marge;

    public ServiceAgence(List<Hotel> hotels, Marge marge) {
        this.hotels = new ArrayList<>(hotels);
        this.marge = marge;
        for (Hotel hotel : hotels) {
            hotelsParNom.put(hotel.nom(), hotel);
        }
    }

    public ResultatRecherche rechercher(String ville, LocalDate arrivee, LocalDate depart, Integer personnes) {
        List<Offre> offres = new ArrayList<>();
        List<Incident> incidents = new ArrayList<>();
        for (Hotel hotel : hotels) {
            try {
                for (Offre offre : hotel.chercher(ville, arrivee, depart, personnes)) {
                    offres.add(avecMarge(offre));
                }
            } catch (HotelIndisponible e) {
                // pas de throw : la panne d'un hôtel ne fait pas perdre les offres des autres
                incidents.add(new Incident(hotel.nom(), e.getNature(), e.getMessage()));
            }
        }
        if (!hotels.isEmpty() && incidents.size() == hotels.size()) {
            throw new AmontIndisponible(incidents);
        }
        return new ResultatRecherche(offres, incidents);
    }

    /** @param reference la référence publiée par l'agence, par exemple "saint-roch-O-1001" */
    public Offre offre(String reference) {
        ReferenceOffre ref = ReferenceOffre.lire(reference, hotelsParNom.keySet())
                .orElseThrow(() -> new OffreInconnue(reference));
        return avecMarge(hotelsParNom.get(ref.hotel()).offre(ref.id()));
    }

    /**
     * Réserve l'offre désignée par sa référence d'agence, auprès du bon hôtel (A7.1).
     * La clé d'idempotence n'est ni créée ni modifiée ici : c'est celle du comparateur (A5.2.3).
     *
     * @param referenceOffre la référence publiée par l'agence, par exemple "saint-roch-O-1001"
     */
    public CreationReservation reserver(String referenceOffre, int nbPersons, String firstName,
                                        String lastName, String cleIdempotence) {
        ReferenceOffre ref = ReferenceOffre.lire(referenceOffre, hotelsParNom.keySet())
                .orElseThrow(() -> new OffreInconnue(referenceOffre));
        CreationReservation creation = hotelsParNom.get(ref.hotel()).reserver(
                new DemandeReservation(ref.id(), nbPersons, firstName, lastName), cleIdempotence);
        return new CreationReservation(avecMarge(creation.reservation()), creation.rejeu());
    }

    /** @param reference la référence de réservation publiée par l'agence, par exemple "peyrou-B-1001" */
    public Reservation reservation(String reference) {
        ReferenceOffre ref = ReferenceOffre.lire(reference, hotelsParNom.keySet())
                .orElseThrow(() -> new ReservationInconnue(reference));
        return avecMarge(hotelsParNom.get(ref.hotel()).reservation(ref.id()));
    }

    private Reservation avecMarge(Reservation reservation) {
        return reservation.avecPrix(marge.appliquer(reservation.price()));
    }

    private Offre avecMarge(Offre offre) {
        return offre.avecPrix(marge.appliquer(offre.price()));
    }
}
