package fr.umontpellier.hai704i.agence.api;

import java.net.URI;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import jakarta.validation.Valid;

import fr.umontpellier.hai704i.agence.api.vue.DemandeReservationVue;
import fr.umontpellier.hai704i.agence.api.vue.ReservationVue;
import fr.umontpellier.hai704i.agence.domaine.CreationReservation;
import fr.umontpellier.hai704i.agence.domaine.Reservation;
import fr.umontpellier.hai704i.agence.service.ServiceAgence;

/**
 * Les réservations, publiées par l'agence pour le comparateur (A7.1).
 * L'agence est serveur pour le comparateur et client pour l'hôtel : elle relaie la demande
 * au bon hôtel, avec SA clé d'idempotence (celle du comparateur) et le secret de l'agence.
 */
@RestController
@RequestMapping("/api/v1/bookings")
public class ReservationsController {

    private final ServiceAgence service;

    public ReservationsController(ServiceAgence service) {
        this.service = service;
    }

    private static String base() {
        return ServletUriComponentsBuilder.fromCurrentContextPath().toUriString();
    }

    /**
     * 201 + Location vers l'agence si la réservation est créée ; 200 si la clé a déjà servi :
     * rejouer la même demande ne réserve pas deux fois (A5.2). La clé est obligatoire.
     */
    @PostMapping
    public ResponseEntity<ReservationVue> reserver(
            @Valid @RequestBody DemandeReservationVue demande,
            @RequestHeader(name = "Idempotency-Key") String cle) {

        CreationReservation creation = service.reserver(demande.offerId(), demande.nbPersons(),
                demande.firstName(), demande.lastName(), cle);
        ReservationVue vue = ReservationVue.depuis(creation.reservation(), base());
        URI emplacement = URI.create(vue.self());

        if (creation.rejeu()) {
            return ResponseEntity.ok()
                    .location(emplacement)
                    .eTag(creation.reservation().version())
                    .header("Idempotent-Replay", "true")
                    .body(vue);
        }
        return ResponseEntity.created(emplacement).eTag(creation.reservation().version()).body(vue);
    }

    @GetMapping("/{reference}")
    public ResponseEntity<ReservationVue> consulter(@PathVariable String reference) {
        Reservation r = service.reservation(reference);
        return ResponseEntity.ok().eTag(r.version()).body(ReservationVue.depuis(r, base()));
    }
}
