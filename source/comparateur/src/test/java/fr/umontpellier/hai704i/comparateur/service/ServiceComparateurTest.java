package fr.umontpellier.hai704i.comparateur.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import fr.umontpellier.hai704i.comparateur.domaine.Comparaison;
import fr.umontpellier.hai704i.comparateur.domaine.CreationReservation;
import fr.umontpellier.hai704i.comparateur.domaine.Incident;
import fr.umontpellier.hai704i.comparateur.domaine.OffreComparee;
import fr.umontpellier.hai704i.comparateur.domaine.Panne;
import fr.umontpellier.hai704i.comparateur.domaine.ReservationComparee;
import fr.umontpellier.hai704i.comparateur.domaine.ResultatAgence;

/**
 * Tests du comparateur, sans Spring, sans réseau : les agences sont de fausses
 * réalisations de l'interface {@link Agence}.
 */
class ServiceComparateurTest {

    /** Une agence de test : elle rend ce qu'on lui donne, ou tombe en panne si on le demande. */
    static class FausseAgence implements Agence {
        private final String nom;
        private final ResultatAgence resultat;
        private final Panne panne;
        /** clé d'idempotence -> réservation déjà créée, comme le ferait l'hôtel */
        final Map<String, ReservationComparee> parCle = new HashMap<>();

        FausseAgence(String nom, ResultatAgence resultat) {
            this(nom, resultat, null);
        }

        FausseAgence(String nom, ResultatAgence resultat, Panne panne) {
            this.nom = nom;
            this.resultat = resultat;
            this.panne = panne;
        }

        static FausseAgence enPanne(String nom, Panne panne) {
            return new FausseAgence(nom, null, panne);
        }

        private void peutEtreEnPanne() {
            if (panne != null) {
                throw new AgenceIndisponible(panne, nom + " en panne");
            }
        }

        @Override
        public String nom() {
            return nom;
        }

        @Override
        public ResultatAgence chercher(String v, LocalDate a, LocalDate d, Integer p) {
            peutEtreEnPanne();
            return resultat;
        }

        @Override
        public OffreComparee offre(String reference) {
            peutEtreEnPanne();
            return resultat.offres().stream().filter(o -> o.reference().equals(reference)).findFirst()
                    .orElseThrow(() -> new RefusAgence(nom + " refuse : offre inconnue " + reference));
        }

        @Override
        public CreationReservation reserver(String ref, int nb, String prenom, String nomClient, String cle) {
            peutEtreEnPanne();
            ReservationComparee deja = parCle.get(cle);
            if (deja != null) {
                return new CreationReservation(deja, true);
            }
            ReservationComparee r = new ReservationComparee(nom, "peyrou-B-" + (1001 + parCle.size()), ref,
                    new BigDecimal("97.90"), nb, prenom, nomClient, "CONFIRMED");
            parCle.put(cle, r);
            return new CreationReservation(r, false);
        }

        @Override
        public ReservationComparee reservation(String reference) {
            peutEtreEnPanne();
            return parCle.values().stream().filter(r -> r.reference().equals(reference)).findFirst()
                    .orElseThrow(() -> new RefusAgence(nom + " refuse : réservation inconnue " + reference));
        }
    }

    private static OffreComparee offre(String agence, String ref, String prix) {
        return new OffreComparee(agence, ref, "Hotel du Peyrou", "Montpellier", new BigDecimal(prix),
                2, 1, true, LocalDate.of(2026, 12, 12), LocalDate.of(2026, 12, 14));
    }

    private static ResultatAgence offres(OffreComparee... offres) {
        return new ResultatAgence(List.of(offres), List.of());
    }

    /* ---------------------------------------------------------------- comparer */

    @Test
    @DisplayName("les offres de toutes les agences sont agrégées et classées par prix")
    void agregeEtClasse() {
        var service = new ServiceComparateur(List.of(
                new FausseAgence("agence-nord", offres(offre("agence-nord", "peyrou-O-1001", "111.25"))),
                new FausseAgence("agence-sud", offres(offre("agence-sud", "peyrou-O-1001", "97.90"),
                        offre("agence-sud", "peyrou-O-1003", "75.90")))));

        Comparaison c = service.comparer(null, null, null, null);

        assertEquals(List.of("75.90", "97.90", "111.25"),
                c.offres().stream().map(o -> o.price().toPlainString()).toList());
        assertTrue(c.incidents().isEmpty());
    }

    @Test
    @DisplayName("une agence absente devient un incident nommé, sans faire perdre les autres offres")
    void survitAUneAgenceAbsente() {
        var service = new ServiceComparateur(List.of(
                new FausseAgence("agence-sud", offres(offre("agence-sud", "peyrou-O-1001", "97.90"))),
                FausseAgence.enPanne("agence-nord", Panne.INJOIGNABLE)));

        Comparaison c = service.comparer(null, null, null, null);

        assertEquals(1, c.offres().size());
        assertEquals(List.of(new Incident("agence-nord", "INJOIGNABLE", "agence-nord en panne")), c.incidents());
    }

    @Test
    @DisplayName("les hôtels qu'une agence n'a pas joints restent visibles")
    void relaieLesIncidentsHotels() {
        Incident hotel = new Incident("agence-sud / saint-roch", "TROP_LENT", "délai dépassé");
        var service = new ServiceComparateur(List.of(new FausseAgence("agence-sud",
                new ResultatAgence(List.of(offre("agence-sud", "peyrou-O-1001", "97.90")), List.of(hotel)))));

        assertEquals(List.of(hotel), service.comparer(null, null, null, null).incidents());
    }

    @Test
    @DisplayName("toutes les agences absentes : aucune offre, et un incident par agence")
    void toutesAbsentes() {
        var service = new ServiceComparateur(List.of(
                FausseAgence.enPanne("agence-sud", Panne.TROP_LENT),
                FausseAgence.enPanne("agence-nord", Panne.INJOIGNABLE)));

        Comparaison c = service.comparer(null, null, null, null);

        assertTrue(c.offres().isEmpty());
        assertEquals(2, c.incidents().size());
    }

    /* ------------------------------------------------- consulter, réserver, retrouver */

    @Test
    @DisplayName("consulter et réserver s'adressent à l'agence qui a publié l'offre")
    void adresseLaBonneAgence() {
        var sud = new FausseAgence("agence-sud", offres(offre("agence-sud", "peyrou-O-1001", "97.90")));
        var nord = new FausseAgence("agence-nord", offres(offre("agence-nord", "peyrou-O-1001", "111.25")));
        var service = new ServiceComparateur(List.of(sud, nord));

        assertEquals(new BigDecimal("111.25"), service.offre("agence-nord", "peyrou-O-1001").price());

        service.reserver("agence-nord", "peyrou-O-1001", 2, "Ada", "Lovelace", "cle-1");
        assertEquals(1, nord.parCle.size());
        assertTrue(sud.parCle.isEmpty());
    }

    @Test
    @DisplayName("la même clé rejouée rend la même réservation, sans en créer une seconde")
    void rejeuSansDoublon() {
        var sud = new FausseAgence("agence-sud", offres(offre("agence-sud", "peyrou-O-1001", "97.90")));
        var service = new ServiceComparateur(List.of(sud));

        CreationReservation premiere = service.reserver("agence-sud", "peyrou-O-1001", 2, "Ada", "Lovelace", "cle-1");
        CreationReservation rejeu = service.reserver("agence-sud", "peyrou-O-1001", 2, "Ada", "Lovelace", "cle-1");

        assertFalse(premiere.rejeu());
        assertTrue(rejeu.rejeu());
        assertEquals(premiere.reservation(), rejeu.reservation());
        assertEquals(1, sud.parCle.size());
    }

    @Test
    @DisplayName("une réservation se retrouve auprès de l'agence qui l'a faite")
    void retrouve() {
        var sud = new FausseAgence("agence-sud", offres(offre("agence-sud", "peyrou-O-1001", "97.90")));
        var service = new ServiceComparateur(List.of(sud));
        String ref = service.reserver("agence-sud", "peyrou-O-1001", 2, "Ada", "Lovelace", "cle-1")
                .reservation().reference();

        assertEquals("Lovelace", service.reservation("agence-sud", ref).lastName());
    }

    @Test
    @DisplayName("une agence absente de la configuration est signalée, sans appel")
    void agenceInconnue() {
        var service = new ServiceComparateur(List.of(
                new FausseAgence("agence-sud", offres(offre("agence-sud", "peyrou-O-1001", "97.90")))));

        assertThrows(AgenceInconnue.class, () -> service.offre("agence-ouest", "peyrou-O-1001"));
    }
}
