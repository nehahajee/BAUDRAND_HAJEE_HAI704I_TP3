package fr.umontpellier.hai704i.agence.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import fr.umontpellier.hai704i.agence.domaine.CreationReservation;
import fr.umontpellier.hai704i.agence.domaine.DemandeReservation;
import fr.umontpellier.hai704i.agence.domaine.Incident;
import fr.umontpellier.hai704i.agence.domaine.Marge;
import fr.umontpellier.hai704i.agence.domaine.Offre;
import fr.umontpellier.hai704i.agence.domaine.Panne;
import fr.umontpellier.hai704i.agence.domaine.Reservation;
import fr.umontpellier.hai704i.agence.domaine.ResultatRecherche;

/**
 * Tests du métier de l'agence, sans Spring, sans réseau et sans base (A8.4).
 *
 * <p>C'est possible parce que {@link ServiceAgence} ne dépend que de l'interface {@link Hotel} :
 * on lui donne ici de faux hôtels, écrits en quelques lignes. Un service qui dépendrait
 * directement de RestClient exigerait de vrais hôtels démarrés.
 */
class ServiceAgenceTest {

    private static final Marge DIX_POUR_CENT = new Marge(new BigDecimal("10"));

    /** Un hôtel de test : il rend ses offres, ou tombe en panne, et note ce qu'on lui demande. */
    static class FauxHotel implements Hotel {
        private final String nom;
        private final List<Offre> offres;
        private final Panne panne;
        /** les appels reçus, pour vérifier que l'agence s'adresse au bon hôtel */
        final List<String> appels = new ArrayList<>();
        /** clé d'idempotence -> réservation, comme le fait l'hôtel réel */
        final Map<String, Reservation> parCle = new HashMap<>();

        FauxHotel(String nom, Panne panne, Offre... offres) {
            this.nom = nom;
            this.panne = panne;
            this.offres = List.of(offres);
        }

        static FauxHotel debout(String nom, Offre... offres) {
            return new FauxHotel(nom, null, offres);
        }

        static FauxHotel enPanne(String nom, Panne panne) {
            return new FauxHotel(nom, panne);
        }

        private void peutEtreEnPanne() {
            if (panne != null) {
                throw new HotelIndisponible(panne, nom + " en panne");
            }
        }

        @Override
        public String nom() {
            return nom;
        }

        @Override
        public List<Offre> chercher(String ville, LocalDate arrivee, LocalDate depart, Integer personnes) {
            appels.add("chercher");
            peutEtreEnPanne();
            return offres;
        }

        @Override
        public Offre offre(String offerId) {
            appels.add("offre " + offerId);
            peutEtreEnPanne();
            return offres.stream().filter(o -> o.id().equals(offerId)).findFirst()
                    .orElseThrow(() -> new RefusHotel(RefusHotel.Motif.INTROUVABLE, "Aucune offre " + offerId));
        }

        @Override
        public CreationReservation reserver(DemandeReservation demande, String cle) {
            appels.add("reserver " + demande.offreId() + " cle=" + cle);
            peutEtreEnPanne();
            Reservation deja = parCle.get(cle);
            if (deja != null) {
                return new CreationReservation(deja, true);
            }
            Offre o = offre(demande.offreId());
            Reservation r = new Reservation("B-" + (1001 + parCle.size()), nom, o.id(), o.price(),
                    demande.nbPersons(), demande.firstName(), demande.lastName(), "CONFIRMED", "\"1\"");
            parCle.put(cle, r);
            return new CreationReservation(r, false);
        }

        @Override
        public Reservation reservation(String id) {
            appels.add("reservation " + id);
            peutEtreEnPanne();
            return parCle.values().stream().filter(r -> r.id().equals(id)).findFirst()
                    .orElseThrow(() -> new RefusHotel(RefusHotel.Motif.INTROUVABLE, "Aucune réservation " + id));
        }
    }

    /** Une offre telle que l'hôtel la rend : prix de l'hôtel, identifiant chez lui. */
    private static Offre offre(String hotel, String id, String prix) {
        return new Offre(id, "Hotel " + hotel, hotel, "Montpellier", new BigDecimal(prix),
                2, 1, true, LocalDate.of(2026, 12, 12), LocalDate.of(2026, 12, 14));
    }

    private static ServiceAgence agence(Hotel... hotels) {
        return new ServiceAgence(List.of(hotels), DIX_POUR_CENT);
    }

    /* ------------------------------------------------------- rechercher (A6, A7.2) */

    @Test
    @DisplayName("la recherche rend les offres de tous les hôtels, au prix de l'agence")
    void rechercheAvecMarge() {
        var service = agence(FauxHotel.debout("peyrou", offre("peyrou", "O-1001", "89.00")),
                FauxHotel.debout("saint-roch", offre("saint-roch", "O-1001", "129.00")));

        ResultatRecherche r = service.rechercher(null, null, null, null);

        assertEquals(List.of(new BigDecimal("97.90"), new BigDecimal("141.90")),
                r.offres().stream().map(Offre::price).toList());
        assertTrue(r.incidents().isEmpty());
    }

    @Test
    @DisplayName("un hôtel lent et un hôtel injoignable : résultat partiel et incidents nommés (A6.3)")
    void resultatPartiel() {
        var service = agence(FauxHotel.debout("peyrou", offre("peyrou", "O-1001", "89.00")),
                FauxHotel.enPanne("saint-roch", Panne.TROP_LENT),
                FauxHotel.enPanne("antigone", Panne.INJOIGNABLE));

        ResultatRecherche r = service.rechercher(null, null, null, null);

        assertEquals(1, r.offres().size());
        // ce qui compte : QUEL hôtel, et POURQUOI ; le texte du détail peut évoluer
        assertEquals(List.of("saint-roch", "antigone"), r.incidents().stream().map(Incident::hotel).toList());
        assertEquals(List.of(Panne.TROP_LENT, Panne.INJOIGNABLE),
                r.incidents().stream().map(Incident::nature).toList());
    }

    @Test
    @DisplayName("aucun hôtel ne répond : AmontIndisponible, avec un incident par hôtel (A6.5)")
    void toutLAmontTombe() {
        var service = agence(FauxHotel.enPanne("saint-roch", Panne.TROP_LENT),
                FauxHotel.enPanne("antigone", Panne.INJOIGNABLE));

        AmontIndisponible e = assertThrows(AmontIndisponible.class,
                () -> service.rechercher(null, null, null, null));
        assertEquals(2, e.getIncidents().size());
    }

    @Test
    @DisplayName("un hôtel qui répond sans offre n'est pas une panne : résultat vide, sans exception")
    void resultatVideNEstPasUnePanne() {
        var service = agence(FauxHotel.debout("peyrou"), FauxHotel.enPanne("saint-roch", Panne.TROP_LENT));

        ResultatRecherche r = service.rechercher(null, null, null, null);

        assertTrue(r.offres().isEmpty());
        assertEquals(1, r.incidents().size());
    }

    /* -------------------------------------------------- consulter une offre (A7.3) */

    @Test
    @DisplayName("la référence désigne le bon hôtel, même quand deux hôtels ont le même identifiant")
    void routageParReference() {
        var peyrou = FauxHotel.debout("peyrou", offre("peyrou", "O-1001", "89.00"));
        var saintRoch = FauxHotel.debout("saint-roch", offre("saint-roch", "O-1001", "129.00"));
        var service = agence(peyrou, saintRoch);

        Offre o = service.offre("saint-roch-O-1001");

        assertEquals("Hotel saint-roch", o.hotelName());
        assertEquals(new BigDecimal("141.90"), o.price());
        assertEquals(List.of("offre O-1001"), saintRoch.appels);
        assertTrue(peyrou.appels.isEmpty());
    }

    @Test
    @DisplayName("une référence inconnue est refusée par l'agence, sans interroger d'hôtel")
    void referenceInconnue() {
        var peyrou = FauxHotel.debout("peyrou", offre("peyrou", "O-1001", "89.00"));
        var service = agence(peyrou);

        assertThrows(OffreInconnue.class, () -> service.offre("inconnu-O-1001"));
        assertThrows(OffreInconnue.class, () -> service.offre("O-1001"));
        assertTrue(peyrou.appels.isEmpty());
    }

    @Test
    @DisplayName("un refus de l'hôtel n'est pas transformé : il remonte tel quel")
    void refusDeLHotel() {
        var service = agence(FauxHotel.debout("peyrou", offre("peyrou", "O-1001", "89.00")));

        RefusHotel e = assertThrows(RefusHotel.class, () -> service.offre("peyrou-O-9999"));
        assertEquals(RefusHotel.Motif.INTROUVABLE, e.getMotif());
    }

    /* ---------------------------------------------------------- réserver (A7.1, A5) */

    @Test
    @DisplayName("réserver passe par le bon hôtel, avec son identifiant et la clé reçue, telle quelle")
    void reserverTransmetLaCle() {
        var peyrou = FauxHotel.debout("peyrou", offre("peyrou", "O-1001", "89.00"));
        var saintRoch = FauxHotel.debout("saint-roch", offre("saint-roch", "O-1001", "129.00"));
        var service = agence(peyrou, saintRoch);

        CreationReservation c = service.reserver("saint-roch-O-1001", 2, "Ada", "Lovelace", "cle-du-comparateur");

        assertFalse(c.rejeu());
        assertEquals(new BigDecimal("141.90"), c.reservation().price());
        assertTrue(saintRoch.appels.contains("reserver O-1001 cle=cle-du-comparateur"));
        assertTrue(peyrou.appels.isEmpty());
    }

    @Test
    @DisplayName("la même clé rejouée rend la même réservation, sans en créer une seconde (A5.2)")
    void rejeu() {
        var peyrou = FauxHotel.debout("peyrou", offre("peyrou", "O-1001", "89.00"));
        var service = agence(peyrou);

        CreationReservation premiere = service.reserver("peyrou-O-1001", 2, "Ada", "Lovelace", "k1");
        CreationReservation rejeu = service.reserver("peyrou-O-1001", 2, "Ada", "Lovelace", "k1");

        assertFalse(premiere.rejeu());
        assertTrue(rejeu.rejeu());
        assertEquals(premiere.reservation(), rejeu.reservation());
        assertEquals(1, peyrou.parCle.size());
    }

    @Test
    @DisplayName("une panne de l'hôtel pendant la réservation remonte comme une panne, pas comme un refus")
    void panneEnReservant() {
        var service = agence(FauxHotel.enPanne("peyrou", Panne.INJOIGNABLE));

        HotelIndisponible e = assertThrows(HotelIndisponible.class,
                () -> service.reserver("peyrou-O-1001", 2, "Ada", "Lovelace", "k1"));
        assertEquals(Panne.INJOIGNABLE, e.getNature());
    }

    /* ---------------------------------------------------- retrouver une réservation */

    @Test
    @DisplayName("une réservation se retrouve par sa référence d'agence, au prix de l'agence")
    void retrouver() {
        var peyrou = FauxHotel.debout("peyrou", offre("peyrou", "O-1001", "89.00"));
        var service = agence(peyrou);
        service.reserver("peyrou-O-1001", 2, "Ada", "Lovelace", "k1");

        Reservation r = service.reservation("peyrou-B-1001");

        assertEquals("Lovelace", r.lastName());
        assertEquals(new BigDecimal("97.90"), r.price());
    }

    @Test
    @DisplayName("une référence de réservation inconnue est refusée par l'agence")
    void reservationInconnue() {
        var service = agence(FauxHotel.debout("peyrou"));

        assertThrows(ReservationInconnue.class, () -> service.reservation("inconnu-B-1001"));
    }
}
