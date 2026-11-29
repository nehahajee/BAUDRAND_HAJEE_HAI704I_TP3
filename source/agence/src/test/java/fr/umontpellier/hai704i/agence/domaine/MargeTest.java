package fr.umontpellier.hai704i.agence.domaine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Tests du calcul de la marge, sans Spring, sans réseau. */
class MargeTest {

    private static BigDecimal prixAgence(String marge, String prixHotel) {
        return new Marge(new BigDecimal(marge)).appliquer(new BigDecimal(prixHotel));
    }

    @Test
    @DisplayName("10 % sur 89.00 donne 97.90")
    void dixPourCent() {
        assertEquals(new BigDecimal("97.90"), prixAgence("10", "89.00"));
    }

    @Test
    @DisplayName("25 % sur 89.00 donne 111.25")
    void vingtCinqPourCent() {
        assertEquals(new BigDecimal("111.25"), prixAgence("25", "89.00"));
    }

    @Test
    @DisplayName("une marge nulle laisse le prix inchangé")
    void margeNulle() {
        assertEquals(new BigDecimal("89.00"), prixAgence("0", "89.00"));
    }

    @Test
    @DisplayName("le prix est arrondi au centime")
    void arrondi() {
        assertEquals(new BigDecimal("76.99"), prixAgence("10", "69.99"));
    }

    @Test
    @DisplayName("une marge négative est refusée")
    void margeNegative() {
        assertThrows(IllegalArgumentException.class, () -> new Marge(new BigDecimal("-5")));
    }
}
