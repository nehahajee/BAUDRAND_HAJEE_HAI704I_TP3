package fr.umontpellier.hai704i.agence.api;

import java.net.URI;

import fr.umontpellier.hai704i.agence.api.vue.IncidentVue;
import fr.umontpellier.hai704i.agence.service.AmontIndisponible;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import fr.umontpellier.hai704i.agence.service.HotelIndisponible;
import fr.umontpellier.hai704i.agence.service.OffreInconnue;
import fr.umontpellier.hai704i.agence.domaine.Panne;
import fr.umontpellier.hai704i.agence.service.RefusHotel;
import fr.umontpellier.hai704i.agence.service.ReservationInconnue;

/**
 * Traduit les fautes de l'agence en application/problem+json.
 * Un refus de l'hôtel n'est pas une panne : il n'a pas le même code.
 */
@RestControllerAdvice
public class GestionErreurs extends ResponseEntityExceptionHandler {

    /**
     * L'hôtel a répondu et il refuse : le code dit pourquoi.
     * 404 ce qui n'existe pas, 409 ce que l'état de l'hôtel ne permet pas (offre déjà prise),
     * 422 une demande inacceptable, 403 la réservation d'une autre agence.
     */
    @ExceptionHandler(RefusHotel.class)
    ProblemDetail refus(RefusHotel e) {
        HttpStatus statut = switch (e.getMotif()) {
            case INTROUVABLE -> HttpStatus.NOT_FOUND;
            case CONFLIT -> HttpStatus.CONFLICT;
            case INTERDIT -> HttpStatus.FORBIDDEN;
            case DEMANDE_INVALIDE -> HttpStatus.UNPROCESSABLE_ENTITY;
        };
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(statut, e.getMessage());
        pd.setType(URI.create("urn:agence:refus-hotel"));
        pd.setTitle("Refus de l'hôtel");
        return pd;
    }

    /** La référence ne désigne aucun hôtel de l'agence : c'est l'agence qui répond 404, sans appeler d'hôtel (A7.3). */
    @ExceptionHandler(OffreInconnue.class)
    ProblemDetail offreInconnue(OffreInconnue e) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage());
        pd.setType(URI.create("urn:agence:offre-inconnue"));
        pd.setTitle("Offre inconnue de l'agence");
        return pd;
    }

    /** La référence ne désigne aucun hôtel de l'agence : 404, sans appeler d'hôtel. */
    @ExceptionHandler(ReservationInconnue.class)
    ProblemDetail reservationInconnue(ReservationInconnue e) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage());
        pd.setType(URI.create("urn:agence:reservation-inconnue"));
        pd.setTitle("Réservation inconnue de l'agence");
        return pd;
    }

    /** Le problème est en amont : 504 si l'hôtel est trop lent, 502 sinon (A6.5). */
    @ExceptionHandler(HotelIndisponible.class)
    ProblemDetail indisponible(HotelIndisponible e) {
        HttpStatus statut = e.getNature() == Panne.TROP_LENT
                ? HttpStatus.GATEWAY_TIMEOUT : HttpStatus.BAD_GATEWAY;
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(statut, e.getMessage());
        pd.setType(URI.create("urn:agence:hotel-indisponible"));
        pd.setTitle("Hôtel indisponible");
        pd.setProperty("nature", e.getNature());
        return pd;
    }

    /** Aucun hôtel n'a répondu: 504 s'ils sont tous trop lents, 502 sinon*/
    @ExceptionHandler(AmontIndisponible.class)
    ProblemDetail amontIndisponible(AmontIndisponible e) {
        boolean tousTropLents = e.getIncidents().stream().allMatch(i -> i.nature() == Panne.TROP_LENT);
        HttpStatus statut = tousTropLents ? HttpStatus.GATEWAY_TIMEOUT :
                HttpStatus.BAD_GATEWAY;
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(statut, e.getMessage());
        pd.setType(URI.create("urn:agence:amont-indisponible"));
        pd.setTitle("Aucun hôtel n'a pu répondre");
        pd.setProperty("incidents", e.getIncidents().stream().map(IncidentVue::depuis).toList());
        return pd;
    }

    /**
     * Un corps JSON lisible mais inacceptable donne un 422 qui nomme les champs fautifs.
     * Un corps illisible reste un 400 (Spring le rend déjà).
     */
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException e, HttpHeaders entetes,
            HttpStatusCode statut, WebRequest requete) {
        String detail = e.getBindingResult().getFieldErrors().stream()
                .map(f -> f.getField() + " : " + f.getDefaultMessage())
                .reduce((a, b) -> a + " ; " + b)
                .orElse("demande invalide");
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_ENTITY, detail);
        pd.setType(URI.create("urn:agence:demande-invalide"));
        pd.setTitle("Demande invalide");
        return ResponseEntity.unprocessableEntity().body(pd);
    }
}
