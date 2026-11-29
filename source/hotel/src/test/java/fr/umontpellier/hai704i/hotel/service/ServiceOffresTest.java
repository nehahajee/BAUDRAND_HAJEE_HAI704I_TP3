package fr.umontpellier.hai704i.hotel.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import fr.umontpellier.hai704i.hotel.depot.memoire.OffreDepotMemoire;
import fr.umontpellier.hai704i.hotel.domaine.CriteresRecherche;
import fr.umontpellier.hai704i.hotel.domaine.Offre;

/** Tests de la recherche d'offres, sans Spring, sans réseau et sans base (A8.4). */
class ServiceOffresTest {

    private ServiceOffres service;

    private static Offre offre(String id, int personnes, String ville, LocalDate arrivee, boolean disponible) {
        return new Offre(id, new BigDecimal("89.00"), personnes, ville, 1, true,
                arrivee, arrivee.plusDays(2), disponible, null);
    }

    @BeforeEach
    void preparer() {
        OffreDepotMemoire depot = new OffreDepotMemoire();
        LocalDate d12 = LocalDate.of(2026, 12, 12);
        depot.enregistrer(offre("O-1001", 2, "Montpellier", d12, true));
        depot.enregistrer(offre("O-1002", 4, "Montpellier", d12, true));
        depot.enregistrer(offre("O-1003", 1, "Montpellier", LocalDate.of(2026, 12, 19), true));
        depot.enregistrer(offre("O-1004", 2, "Montpellier", d12, false));
        depot.enregistrer(offre("O-1005", 2, "Nîmes", d12, true));
        service = new ServiceOffres(depot);
    }

    private List<String> ids(String ville, LocalDate arrivee, Integer personnes) {
        return service.rechercher(new CriteresRecherche(ville, arrivee, null, personnes))
                .stream().map(Offre::id).toList();
    }

    @Test
    @DisplayName("sans critère : toutes les offres disponibles, triées par identifiant")
    void toutes() {
        assertEquals(List.of("O-1001", "O-1002", "O-1003", "O-1005"), ids(null, null, null));
    }

    @Test
    @DisplayName("une offre déjà prise n'apparaît pas dans la recherche")
    void prisesExclues() {
        assertEquals(List.of("O-1001", "O-1002", "O-1003"), ids("Montpellier", null, null));
    }

    @Test
    @DisplayName("filtre par ville (sans tenir compte de la casse), date d'arrivée et nombre de personnes")
    void filtres() {
        assertEquals(List.of("O-1005"), ids("nîmes", null, null));
        assertEquals(List.of("O-1003"), ids(null, LocalDate.of(2026, 12, 19), null));
        assertEquals(List.of("O-1002"), ids(null, null, 3));
    }

    @Test
    @DisplayName("une offre déjà prise reste consultable par son identifiant ; une inconnue lève Introuvable")
    void parId() {
        assertEquals("O-1004", service.parId("O-1004").id());
        assertThrows(Introuvable.class, () -> service.parId("O-9999"));
    }
}
