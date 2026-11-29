package fr.umontpellier.hai704i.comparateur.service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;

import fr.umontpellier.hai704i.comparateur.domaine.Comparaison;
import fr.umontpellier.hai704i.comparateur.domaine.CreationReservation;
import fr.umontpellier.hai704i.comparateur.domaine.Incident;
import fr.umontpellier.hai704i.comparateur.domaine.OffreComparee;
import fr.umontpellier.hai704i.comparateur.domaine.ReservationComparee;
import fr.umontpellier.hai704i.comparateur.domaine.ResultatAgence;

/**
 * La logique du comparateur. Elle ne connaît que l'interface {@link Agence} :
 * aucun import de Spring Web, aucune URL, aucun code de statut.
 *
 * <p>Elle interroge toutes les agences, agrège leurs offres et les classe par prix (A7.4).
 * Une agence absente ne fait pas perdre les offres des autres : elle devient un incident
 * nommé, exactement comme un hôtel absent pour l'agence (A7.6).
 *
 * <p>Consulter, réserver et retrouver s'adressent à UNE agence : celle qui a publié l'offre,
 * ou celle auprès de qui la réservation a été faite (A8.2).
 */
@Service
public class ServiceComparateur {

    /** Le moins cher d'abord ; à prix égal, par agence puis par référence, pour un ordre stable. */
    static final Comparator<OffreComparee> PAR_PRIX = Comparator
            .comparing(OffreComparee::price)
            .thenComparing(OffreComparee::agence)
            .thenComparing(OffreComparee::reference);

    private final List<Agence> agences;
    private final Map<String, Agence> agencesParNom = new LinkedHashMap<>();

    public ServiceComparateur(List<Agence> agences) {
        this.agences = new ArrayList<>(agences);
        for (Agence agence : agences) {
            agencesParNom.put(agence.nom(), agence);
        }
    }

    public Comparaison comparer(String ville, LocalDate arrivee, LocalDate depart, Integer personnes) {
        List<OffreComparee> offres = new ArrayList<>();
        List<Incident> incidents = new ArrayList<>();
        for (Agence agence : agences) {
            try {
                ResultatAgence resultat = agence.chercher(ville, arrivee, depart, personnes);
                offres.addAll(resultat.offres());
                // les hôtels que l'agence n'a pas pu joindre restent visibles : rien n'est caché
                incidents.addAll(resultat.incidentsHotels());
            } catch (AgenceIndisponible | RefusAgence e) {
                // pas de throw : une agence absente ne fait pas perdre les offres des autres
                String nature = (e instanceof AgenceIndisponible a) ? a.getNature().name() : "REFUS";
                incidents.add(new Incident(agence.nom(), nature, e.getMessage()));
            }
        }
        offres.sort(PAR_PRIX);
        return new Comparaison(offres, incidents);
    }

    public OffreComparee offre(String agence, String reference) {
        return agence(agence).offre(reference);
    }

    /**
     * La clé d'idempotence n'est pas créée ici : c'est l'appelant qui la fournit,
     * pour pouvoir rejouer exactement la même demande (A5.2.3).
     */
    public CreationReservation reserver(String agence, String referenceOffre, int nbPersons,
                                        String firstName, String lastName, String cleIdempotence) {
        return agence(agence).reserver(referenceOffre, nbPersons, firstName, lastName, cleIdempotence);
    }

    public ReservationComparee reservation(String agence, String reference) {
        return agence(agence).reservation(reference);
    }

    private Agence agence(String nom) {
        Agence agence = agencesParNom.get(nom);
        if (agence == null) {
            throw new AgenceInconnue(nom);
        }
        return agence;
    }

    public List<String> agences() {
        return agences.stream().map(Agence::nom).toList();
    }
}
