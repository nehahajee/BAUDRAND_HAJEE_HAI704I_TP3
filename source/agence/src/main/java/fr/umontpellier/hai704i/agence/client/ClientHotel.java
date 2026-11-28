package fr.umontpellier.hai704i.agence.client;
import org.springframework.boot.http.client.ClientHttpRequestFactoryBuilder;
import org.springframework.boot.http.client.HttpClientSettings;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import fr.umontpellier.hai704i.agence.domaine.CreationReservation;
import fr.umontpellier.hai704i.agence.domaine.DemandeReservation;
import fr.umontpellier.hai704i.agence.domaine.Offre;
import fr.umontpellier.hai704i.agence.domaine.Reservation;
import fr.umontpellier.hai704i.agence.service.Hotel;
import fr.umontpellier.hai704i.agence.service.HotelIndisponible;
import fr.umontpellier.hai704i.agence.domaine.Panne;
import fr.umontpellier.hai704i.agence.service.RefusHotel;

import java.net.SocketTimeoutException;
import java.net.http.HttpConnectTimeoutException;
import java.net.http.HttpTimeoutException;
import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;


public class ClientHotel implements Hotel {
    private final RestClient client;
    private final String nom;
    private final String base;
    /** Le secret de l'agence, présenté à l'hôtel pour les réservations (A5.1). */
    private final String secret;

    public ClientHotel(RestClient.Builder builder,
                String nom, String base, Duration delai, String secret) {
        this.nom = nom;
        this.base = base;
        this.secret = secret;
        this.client = builder.clone()
                .baseUrl(base)
                .requestFactory(ClientHttpRequestFactoryBuilder.detect()
                        .build(HttpClientSettings.defaults().withTimeouts(delai, delai)))
                .build();
    }

    @Override
    public List<Offre> chercher(String ville, LocalDate arrivee,
                                LocalDate depart, Integer personnes) {
        var reponse = appeler(() -> client.get()
                .uri(u -> u.path("/api/v1/offers")
                        .queryParamIfPresent("city", Optional.ofNullable(ville))
                        .queryParamIfPresent("arrivalDate", Optional.ofNullable(arrivee))
                        .queryParamIfPresent("departureDate", Optional.ofNullable(depart))
                        .queryParamIfPresent("nbPersons", Optional.ofNullable(personnes))
                        .build())
                .retrieve()
                .toEntity(PageOffresHotel.class));
        PageOffresHotel page = reponse.getBody();
        if (page == null || page.elements() == null) {
            throw new HotelIndisponible(Panne.ERREUR_SERVEUR, "nom: " + nom +
                    "(" + base + "): " + " a répondu " + reponse.getStatusCode().value() + " sans liste d'offres");
        }
        return page.elements().stream().map(this::versDomaine).toList();
    }

    @Override
    public Offre offre(String offerId) {
        var reponse = appeler(() -> client.get()
                .uri("/api/v1/offers/{id}", offerId)
                .retrieve()
                .toEntity(OffreHotelVue.class));
        OffreHotelVue offre = reponse.getBody();
        if (offre == null) {
            throw new HotelIndisponible(Panne.ERREUR_SERVEUR,
                    "nom: " + nom + "(" + base + "): " + " a répondu " + reponse.getStatusCode().value() + " sans offre");
        }
        return versDomaine(offre);
    }

    @Override
    public CreationReservation reserver(DemandeReservation demande, String cleIdempotence) {
        var reponse = appeler(() -> client.post()
                .uri("/api/v1/bookings")
                .headers(h -> h.setBearerAuth(secret))
                .header("Idempotency-Key", cleIdempotence)
                .body(new DemandeReservationHotel(demande.offreId(), demande.nbPersons(),
                        demande.firstName(), demande.lastName()))
                .retrieve()
                .toEntity(ReservationHotelVue.class));
        // 201 : l'hôtel a créé la réservation ; 200 : il a reconnu la clé et n'a rien créé (A5.2)
        boolean rejeu = reponse.getStatusCode().isSameCodeAs(HttpStatus.OK);
        return new CreationReservation(reservationDepuis(reponse, "réservation"), rejeu);
    }

    @Override
    public Reservation reservation(String id) {
        var reponse = appeler(() -> client.get()
                .uri("/api/v1/bookings/{id}", id)
                .headers(h -> h.setBearerAuth(secret))
                .retrieve()
                .toEntity(ReservationHotelVue.class));
        return reservationDepuis(reponse, "réservation " + id);
    }

    /** Le corps donne la réservation, l'en-tête ETag sa version : les deux font la réservation du domaine. */
    private Reservation reservationDepuis(ResponseEntity<ReservationHotelVue> reponse, String quoi) {
        ReservationHotelVue v = reponse.getBody();
        if (v == null) {
            throw new HotelIndisponible(Panne.ERREUR_SERVEUR,
                    nom + " (" + base + ") a répondu " + reponse.getStatusCode().value() + " sans " + quoi);
        }
        // l'hôtel donne un lien vers l'offre ; son identifiant en est le dernier segment
        String offreId = v.offerLink() == null ? null
                : v.offerLink().substring(v.offerLink().lastIndexOf('/') + 1);
        return new Reservation(v.id(), nom, offreId, v.price(), v.nbPersons(),
                v.firstName(), v.lastName(), v.state(), reponse.getHeaders().getETag());
    }

    @Override
    public String nom() {
        return this.nom;
    }

    /** Le JSON de l'hôtel devient une offre du domaine : seul le client connaît les deux. */
    private Offre versDomaine(OffreHotelVue v) {
        return new Offre(v.id(), v.hotelName(), this.nom(), v.city(), v.price(), v.nbPersons(),
                v.nbBeds(), v.breakfast(), v.arrivalDate(), v.departureDate());
    }

    private <T> T appeler(Supplier<T> appel) {
        try {
            return appel.get();
        } catch (RestClientResponseException e) {
            int statut = e.getStatusCode().value();
            if (statut == 401) {
                // le secret de l'agence est refusé : ce n'est pas la faute de celui qui demande
                throw new HotelIndisponible(Panne.ACCES_REFUSE,
                        nom + " (" + base + ") refuse le secret de l'agence : " + detail(e));
            }
            if (e.getStatusCode().is4xxClientError()) {
                throw new RefusHotel(motif(statut), detail(e));
            }
            throw new HotelIndisponible(Panne.ERREUR_SERVEUR,
                    "nom: " + nom + "(" + base + "): " + " a répondu " + e.getStatusCode().value() + " : " + detail(e));
        } catch (ResourceAccessException e) {
            Throwable cause = e.getMostSpecificCause();
            boolean delai = !(cause instanceof HttpConnectTimeoutException)
                    && (cause instanceof SocketTimeoutException
                        || cause instanceof HttpTimeoutException);
            Panne nature = delai ? Panne.TROP_LENT : Panne.INJOIGNABLE;
            throw new HotelIndisponible(nature, "nom: " + nom +  "(" + base + "):" + message(cause) );
        }
    }

    /** Le sens du refus, sans garder le code HTTP : c'est l'API de l'agence qui choisira le sien. */
    private static RefusHotel.Motif motif(int statut) {
        return switch (statut) {
            case 404 -> RefusHotel.Motif.INTROUVABLE;
            case 409 -> RefusHotel.Motif.CONFLIT;
            case 403 -> RefusHotel.Motif.INTERDIT;
            default -> RefusHotel.Motif.DEMANDE_INVALIDE;
        };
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
