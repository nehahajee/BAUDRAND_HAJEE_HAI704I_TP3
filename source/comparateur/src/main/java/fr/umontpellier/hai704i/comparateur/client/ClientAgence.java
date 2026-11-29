package fr.umontpellier.hai704i.comparateur.client;

import java.net.SocketTimeoutException;
import java.net.http.HttpConnectTimeoutException;
import java.net.http.HttpTimeoutException;
import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

import org.springframework.boot.http.client.ClientHttpRequestFactoryBuilder;
import org.springframework.boot.http.client.HttpClientSettings;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import fr.umontpellier.hai704i.comparateur.domaine.CreationReservation;
import fr.umontpellier.hai704i.comparateur.domaine.Incident;
import fr.umontpellier.hai704i.comparateur.domaine.OffreComparee;
import fr.umontpellier.hai704i.comparateur.domaine.Panne;
import fr.umontpellier.hai704i.comparateur.domaine.ReservationComparee;
import fr.umontpellier.hai704i.comparateur.domaine.ResultatAgence;
import fr.umontpellier.hai704i.comparateur.service.Agence;
import fr.umontpellier.hai704i.comparateur.service.AgenceIndisponible;
import fr.umontpellier.hai704i.comparateur.service.RefusAgence;

/**
 * Le client REST d'UNE agence. C'est la seule classe du comparateur qui parle HTTP :
 * elle lit le statut, et traduit chaque échec en une faute nommée du comparateur.
 */
public class ClientAgence implements Agence {

    private final RestClient client;
    private final String nom;
    private final String base;

    public ClientAgence(RestClient.Builder builder, String nom, String base, Duration delai) {
        this.nom = nom;
        this.base = base;
        this.client = builder.clone()
                .baseUrl(base)
                .requestFactory(ClientHttpRequestFactoryBuilder.detect()
                        .build(HttpClientSettings.defaults().withTimeouts(delai, delai)))
                .build();
    }

    @Override
    public String nom() {
        return nom;
    }

    @Override
    public ResultatAgence chercher(String ville, LocalDate arrivee, LocalDate depart, Integer personnes) {
        var reponse = appeler(() -> client.get()
                .uri(u -> u.path("/api/v1/offers")
                        .queryParamIfPresent("city", Optional.ofNullable(ville))
                        .queryParamIfPresent("arrivalDate", Optional.ofNullable(arrivee))
                        .queryParamIfPresent("departureDate", Optional.ofNullable(depart))
                        .queryParamIfPresent("nbPersons", Optional.ofNullable(personnes))
                        .build())
                .retrieve()
                .toEntity(RechercheAgenceVue.class));
        RechercheAgenceVue r = reponse.getBody();
        if (r == null || r.elements() == null) {
            throw new AgenceIndisponible(Panne.ERREUR_SERVEUR,
                    nom + " (" + base + ") a répondu " + reponse.getStatusCode().value() + " sans offres");
        }
        List<OffreComparee> offres = r.elements().stream().map(this::versDomaine).toList();
        List<Incident> incidents = r.incidents() == null ? List.of() : r.incidents().stream()
                .map(i -> new Incident(nom + " / " + i.hotel(), i.nature(), i.detail()))
                .toList();
        return new ResultatAgence(offres, incidents);
    }

    @Override
    public OffreComparee offre(String reference) {
        var reponse = appeler(() -> client.get()
                .uri("/api/v1/offers/{ref}", reference)
                .retrieve()
                .toEntity(OffreAgenceVue.class));
        OffreAgenceVue v = reponse.getBody();
        if (v == null) {
            throw new AgenceIndisponible(Panne.ERREUR_SERVEUR,
                    nom + " (" + base + ") a répondu " + reponse.getStatusCode().value() + " sans offre");
        }
        return versDomaine(v);
    }

    @Override
    public CreationReservation reserver(String referenceOffre, int nbPersons, String firstName,
                                        String lastName, String cleIdempotence) {
        var reponse = appeler(() -> client.post()
                .uri("/api/v1/bookings")
                .header("Idempotency-Key", cleIdempotence)
                .body(new DemandeReservationAgence(referenceOffre, nbPersons, firstName, lastName))
                .retrieve()
                .toEntity(ReservationAgenceVue.class));
        // 201 : créée ; 200 : l'agence (et l'hôtel) ont reconnu la clé, rien n'a été créé
        boolean rejeu = reponse.getStatusCode().isSameCodeAs(HttpStatus.OK);
        return new CreationReservation(reservationDepuis(reponse), rejeu);
    }

    @Override
    public ReservationComparee reservation(String reference) {
        var reponse = appeler(() -> client.get()
                .uri("/api/v1/bookings/{ref}", reference)
                .retrieve()
                .toEntity(ReservationAgenceVue.class));
        return reservationDepuis(reponse);
    }

    private ReservationComparee reservationDepuis(ResponseEntity<ReservationAgenceVue> reponse) {
        ReservationAgenceVue v = reponse.getBody();
        if (v == null) {
            throw new AgenceIndisponible(Panne.ERREUR_SERVEUR,
                    nom + " (" + base + ") a répondu " + reponse.getStatusCode().value() + " sans réservation");
        }
        return new ReservationComparee(nom, v.id(), v.offerId(), v.price(), v.nbPersons(),
                v.firstName(), v.lastName(), v.state());
    }

    private OffreComparee versDomaine(OffreAgenceVue v) {
        return new OffreComparee(nom, v.id(), v.hotelName(), v.city(), v.price(), v.nbPersons(),
                v.nbBeds(), v.breakfast(), v.arrivalDate(), v.departureDate());
    }

    /** Le seul endroit où les exceptions de Spring sont traduites : refus (4xx) ou panne. */
    private <T> T appeler(Supplier<T> appel) {
        try {
            return appel.get();
        } catch (RestClientResponseException e) {
            if (e.getStatusCode().is4xxClientError()) {
                // ex. « L'offre n'est pas disponible » (409), « aucune offre de référence ... » (404)
                throw new RefusAgence(nom + " refuse : " + detail(e));
            }
            // 502/504 : l'agence est debout, mais aucun de ses hôtels n'a répondu
            throw new AgenceIndisponible(Panne.ERREUR_SERVEUR,
                    nom + " (" + base + ") a répondu " + e.getStatusCode().value() + " : " + detail(e));
        } catch (ResourceAccessException e) {
            Throwable cause = e.getMostSpecificCause();
            boolean delai = !(cause instanceof HttpConnectTimeoutException)
                    && (cause instanceof SocketTimeoutException || cause instanceof HttpTimeoutException);
            throw new AgenceIndisponible(delai ? Panne.TROP_LENT : Panne.INJOIGNABLE,
                    nom + " (" + base + ") : " + message(cause));
        }
    }

    private static String detail(RestClientResponseException e) {
        ProblemDetail p = e.getResponseBodyAs(ProblemDetail.class);
        return (p != null && p.getDetail() != null) ? p.getDetail() : e.getStatusText();
    }

    private static String message(Throwable cause) {
        String m = cause.getMessage();
        return (m == null || m.isBlank()) ? cause.getClass().getSimpleName() : m;
    }
}
