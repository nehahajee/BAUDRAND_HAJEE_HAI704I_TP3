package fr.umontpellier.hai704i.comparateur.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import fr.umontpellier.hai704i.comparateur.domaine.Comparaison;
import fr.umontpellier.hai704i.comparateur.domaine.Incident;
import fr.umontpellier.hai704i.comparateur.domaine.OffreComparee;
import fr.umontpellier.hai704i.comparateur.domaine.Panne;
import fr.umontpellier.hai704i.comparateur.domaine.ResultatAgence;

/**
 * Tests du comparateur, sans Spring, sans réseau : les agences sont de fausses
 * réalisations de l'interface {@link Agence}.
 */
class ServiceComparateurTest {

    private static OffreComparee offre(String agence, String ref, String prix) {
        return new OffreComparee(agence, ref, "Hotel du Peyrou", "Montpellier", new BigDecimal(prix),
                2, 1, true, LocalDate.of(2026, 12, 12), LocalDate.of(2026, 12, 14));
    }

    private static Agence agence(String nom, ResultatAgence resultat) {
        return new Agence() {
            public String nom() { return nom; }
            public ResultatAgence chercher(String v, LocalDate a, LocalDate d, Integer p) { return resultat; }
        };
    }

    private static Agence enPanne(String nom, Panne nature) {
        return new Agence() {
            public String nom() { return nom; }
            public ResultatAgence chercher(String v, LocalDate a, LocalDate d, Integer p) {
                throw new AgenceIndisponible(nature, nom + " en panne");
            }
        };
    }

    @Test
    @DisplayName("les offres de toutes les agences sont agrégées et classées par prix")
    void agregeEtClasse() {
        var service = new ServiceComparateur(List.of(
                agence("agence-nord", new ResultatAgence(List.of(offre("agence-nord", "peyrou-O-1001", "111.25")), List.of())),
                agence("agence-sud", new ResultatAgence(List.of(offre("agence-sud", "peyrou-O-1001", "97.90"),
                        offre("agence-sud", "peyrou-O-1003", "75.90")), List.of()))));

        Comparaison c = service.comparer(null, null, null, null);

        assertEquals(List.of("75.90", "97.90", "111.25"),
                c.offres().stream().map(o -> o.price().toPlainString()).toList());
        assertTrue(c.incidents().isEmpty());
    }

    @Test
    @DisplayName("une agence absente devient un incident nommé, sans faire perdre les autres offres")
    void survitAUneAgenceAbsente() {
        var service = new ServiceComparateur(List.of(
                agence("agence-sud", new ResultatAgence(List.of(offre("agence-sud", "peyrou-O-1001", "97.90")), List.of())),
                enPanne("agence-nord", Panne.INJOIGNABLE)));

        Comparaison c = service.comparer(null, null, null, null);

        assertEquals(1, c.offres().size());
        assertEquals(List.of(new Incident("agence-nord", "INJOIGNABLE", "agence-nord en panne")), c.incidents());
    }

    @Test
    @DisplayName("les hôtels qu'une agence n'a pas joints restent visibles")
    void relaieLesIncidentsHotels() {
        Incident hotel = new Incident("agence-sud / saint-roch", "TROP_LENT", "délai dépassé");
        var service = new ServiceComparateur(List.of(
                agence("agence-sud", new ResultatAgence(List.of(offre("agence-sud", "peyrou-O-1001", "97.90")), List.of(hotel)))));

        assertEquals(List.of(hotel), service.comparer(null, null, null, null).incidents());
    }

    @Test
    @DisplayName("toutes les agences absentes : aucune offre, et un incident par agence")
    void toutesAbsentes() {
        var service = new ServiceComparateur(List.of(
                enPanne("agence-sud", Panne.TROP_LENT), enPanne("agence-nord", Panne.INJOIGNABLE)));

        Comparaison c = service.comparer(null, null, null, null);

        assertTrue(c.offres().isEmpty());
        assertEquals(2, c.incidents().size());
    }
}
