package fr.umontpellier.hai704i.hotel.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import fr.umontpellier.hai704i.hotel.depot.memoire.OffreDepotMemoire;
import fr.umontpellier.hai704i.hotel.depot.memoire.ReservationDepotMemoire;
import fr.umontpellier.hai704i.hotel.domaine.Offre;
import fr.umontpellier.hai704i.hotel.domaine.Reservation;
import fr.umontpellier.hai704i.hotel.domaine.State;

/**
 * Tests du métier des réservations, sans Spring, sans réseau et sans base (A8.4).
 *
 * <p>C'est possible parce que {@link ServiceReservation} ne dépend que des interfaces de dépôt :
 * on lui donne ici leurs réalisations en mémoire. Le service n'a pas à savoir que
 * l'application finale utilise JPA/H2.
 */
class ServiceReservationTest {

    private static final String SUD = "agence-sud";
    private static final String NORD = "agence-nord";

    private OffreDepotMemoire offres;
    private ReservationDepotMemoire reservations;
    private ServiceReservation service;

    @BeforeEach
    void preparer() {
        offres = new OffreDepotMemoire();
        reservations = new ReservationDepotMemoire();
        offres.enregistrer(new Offre("O-1001", new BigDecimal("89.00"), 2, "Montpellier", 1, true,
                LocalDate.of(2026, 12, 12), LocalDate.of(2026, 12, 14), true, null));
        offres.enregistrer(new Offre("O-1002", new BigDecimal("129.00"), 4, "Montpellier", 2, true,
                LocalDate.of(2026, 12, 12), LocalDate.of(2026, 12, 14), true, null));
        service = new ServiceReservation(reservations, offres);
    }

    private Reservation reserver(String offre, String cle) {
        return service.creerReservation(offre, 2, "Ada", "Lovelace", cle, SUD).reservation();
    }

    /* ------------------------------------------------------------ création (A5.1) */

    @Test
    @DisplayName("une réservation est créée en version 1, confirmée, et l'offre n'est plus disponible")
    void creer() {
        var c = service.creerReservation("O-1001", 2, "Ada", "Lovelace", "k1", SUD);

        assertFalse(c.rejeu());
        assertEquals(1, c.reservation().version());
        assertEquals(State.CONFIRMED, c.reservation().state());
        assertEquals(SUD, c.reservation().agency());
        assertFalse(offres.parId("O-1001").orElseThrow().available());
    }

    @Test
    @DisplayName("réserver une offre inexistante lève Introuvable (404)")
    void offreInexistante() {
        assertThrows(Introuvable.class, () -> reserver("O-9999", "k1"));
    }

    @Test
    @DisplayName("réserver une offre déjà prise lève Conflit (409), et non Introuvable")
    void offreDejaPrise() {
        reserver("O-1001", "k1");
        assertThrows(Conflit.class, () -> reserver("O-1001", "k2"));
    }

    @Test
    @DisplayName("demander plus de places que l'offre n'en propose lève Conflit")
    void tropDePersonnes() {
        assertThrows(Conflit.class,
                () -> service.creerReservation("O-1001", 3, "Ada", "Lovelace", "k1", SUD));
    }

    @Test
    @DisplayName("une demande sans clé d'idempotence est refusée")
    void sansCle() {
        assertThrows(DemandeIncorrecte.class, () -> reserver("O-1001", ""));
        assertThrows(DemandeIncorrecte.class, () -> reserver("O-1001", null));
    }

    /* ------------------------------------------------------------ idempotence (A5.2) */

    @Test
    @DisplayName("la même clé rejouée rend la même réservation, sans en créer une seconde")
    void rejeuSansDoublon() {
        var premiere = service.creerReservation("O-1001", 2, "Ada", "Lovelace", "k1", SUD);
        var rejeu = service.creerReservation("O-1001", 2, "Ada", "Lovelace", "k1", SUD);

        assertFalse(premiere.rejeu());
        assertTrue(rejeu.rejeu());
        assertEquals(premiere.reservation(), rejeu.reservation());
        assertEquals(1, reservations.toutes().size());
    }

    @Test
    @DisplayName("la même clé employée pour une autre offre est un conflit, pas un rejeu")
    void memeClePourUneAutreOffre() {
        reserver("O-1001", "k1");
        assertThrows(Conflit.class, () -> reserver("O-1002", "k1"));
        assertEquals(1, reservations.toutes().size());
    }

    @Test
    @DisplayName("les clés sont propres à chaque agence : la clé d'une autre agence n'est pas un rejeu")
    void clesParAgence() {
        reserver("O-1001", "k1");
        // agence-nord emploie la même clé : ce n'est pas sa réservation ; l'offre est prise
        assertThrows(Conflit.class,
                () -> service.creerReservation("O-1001", 2, "Grace", "Hopper", "k1", NORD));
    }

    /* ------------------------------------------------------------------- lecture */

    @Test
    @DisplayName("une réservation se relit par son identifiant")
    void lire() {
        Reservation r = reserver("O-1001", "k1");
        assertEquals(r, service.lireReservation(r.id(), SUD));
    }

    @Test
    @DisplayName("une agence ne lit pas la réservation d'une autre (403)")
    void lireCelleDUneAutreAgence() {
        Reservation r = reserver("O-1001", "k1");
        assertThrows(AccesInterdit.class, () -> service.lireReservation(r.id(), NORD));
    }

    @Test
    @DisplayName("une réservation inconnue lève Introuvable")
    void lireInconnue() {
        assertThrows(Introuvable.class, () -> service.lireReservation("B-9999", SUD));
    }

    /* ------------------------------------------------ modification conditionnelle (A5.3) */

    @Test
    @DisplayName("une modification sous la bonne version passe, et la version change")
    void modifierSousCondition() {
        Reservation r = reserver("O-1001", "k1");

        Reservation m = service.modifier(r.id(), "Grace", null, null, "\"1\"", SUD);

        assertEquals("Grace", m.firstName());
        assertEquals("Lovelace", m.lastName());
        assertEquals(2, m.version());
    }

    @Test
    @DisplayName("une modification fondée sur une version périmée est refusée (412), pas écrasée")
    void versionPerimee() {
        Reservation r = reserver("O-1001", "k1");
        service.modifier(r.id(), "Grace", null, null, "\"1\"", SUD);

        assertThrows(PreconditionEchouee.class,
                () -> service.modifier(r.id(), "Ada", null, null, "\"1\"", SUD));
        assertEquals("Grace", service.lireReservation(r.id(), SUD).firstName());
    }

    @Test
    @DisplayName("une modification sans condition est refusée (428)")
    void sansCondition() {
        Reservation r = reserver("O-1001", "k1");
        assertThrows(PreconditionManquante.class,
                () -> service.modifier(r.id(), "Grace", null, null, null, SUD));
    }

    /* ---------------------------------------------------------------- annulation */

    @Test
    @DisplayName("l'annulation libère l'offre, et son effet est idempotent")
    void annuler() {
        Reservation r = reserver("O-1001", "k1");

        Reservation annulee = service.annuler(r.id(), SUD);
        Reservation encore = service.annuler(r.id(), SUD);

        assertEquals(State.CANCELED, annulee.state());
        assertEquals(annulee, encore);
        assertTrue(offres.parId("O-1001").orElseThrow().available());
    }

    @Test
    @DisplayName("une réservation annulée ne se modifie plus")
    void modifierUneAnnulee() {
        Reservation r = reserver("O-1001", "k1");
        Reservation annulee = service.annuler(r.id(), SUD);

        assertThrows(Conflit.class, () -> service.modifier(r.id(), "Grace", null, null,
                "\"" + annulee.version() + "\"", SUD));
    }
}
