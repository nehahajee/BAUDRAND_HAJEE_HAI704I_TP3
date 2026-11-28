package fr.umontpellier.hai704i.agence.service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import fr.umontpellier.hai704i.agence.domaine.Incident;
import fr.umontpellier.hai704i.agence.domaine.ResultatRecherche;
import org.springframework.stereotype.Service;

import fr.umontpellier.hai704i.agence.domaine.Offre;
import fr.umontpellier.hai704i.agence.domaine.ReferenceOffre;

/**
 * La logique de l'agence. Elle ne connaît que l'interface {@link Hotel} :
 * aucun import de Spring Web, aucune URL, aucun code de statut (A4.6).
 *
 * Elle interroge tous les hôtels configurés et rend un résultat partiel si certains
 * sont en panne (A6.3). Elle retrouve l'hôtel d'une offre grâce à sa référence (A7.3).
 * La marge (A7.2) viendra ici.
 */
@Service
public class ServiceAgence {

    private final List<Hotel> hotels;
    /** Les mêmes hôtels, retrouvables par leur nom : c'est le préfixe des références. */
    private final Map<String, Hotel> hotelsParNom = new LinkedHashMap<>();

    public ServiceAgence(List<Hotel> hotels) {
        this.hotels = new ArrayList<>(hotels);
        for (Hotel hotel : hotels) {
            hotelsParNom.put(hotel.nom(), hotel);
        }
    }

    public ResultatRecherche rechercher(String ville, LocalDate arrivee, LocalDate depart, Integer personnes) {
        List<Offre> offres = new ArrayList<>();
        List<Incident> incidents = new ArrayList<>();
        for (Hotel hotel : hotels) {
            try {
                offres.addAll(hotel.chercher(ville, arrivee, depart, personnes));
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
        return hotelsParNom.get(ref.hotel()).offre(ref.id());
    }
}
