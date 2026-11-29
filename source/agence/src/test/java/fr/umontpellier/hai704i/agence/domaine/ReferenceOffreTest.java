package fr.umontpellier.hai704i.agence.domaine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Tests des références d'agence (A7.3), sans Spring ni réseau. */
class ReferenceOffreTest {

    private static final List<String> HOTELS = List.of("peyrou", "saint-roch");

    @Test
    @DisplayName("la référence colle le nom de l'hôtel et l'identifiant chez lui")
    void texte() {
        assertEquals("peyrou-O-1001", new ReferenceOffre("peyrou", "O-1001").texte());
    }

    @Test
    @DisplayName("une référence se relit en hôtel + identifiant")
    void lire() {
        assertEquals(Optional.of(new ReferenceOffre("peyrou", "O-1001")),
                ReferenceOffre.lire("peyrou-O-1001", HOTELS));
    }

    @Test
    @DisplayName("un nom d'hôtel qui contient un tiret est bien reconnu")
    void nomAvecTiret() {
        assertEquals(Optional.of(new ReferenceOffre("saint-roch", "O-1001")),
                ReferenceOffre.lire("saint-roch-O-1001", HOTELS));
    }

    @Test
    @DisplayName("le même format sert pour les réservations")
    void reservation() {
        assertEquals(Optional.of(new ReferenceOffre("saint-roch", "B-1001")),
                ReferenceOffre.lire("saint-roch-B-1001", HOTELS));
    }

    @Test
    @DisplayName("une référence qui ne commence par aucun nom connu est rejetée")
    void hotelInconnu() {
        assertTrue(ReferenceOffre.lire("inconnu-O-1001", HOTELS).isEmpty());
    }

    @Test
    @DisplayName("l'identifiant brut d'un hôtel, sans préfixe, est rejeté")
    void sansPrefixe() {
        assertTrue(ReferenceOffre.lire("O-1001", HOTELS).isEmpty());
    }

    @Test
    @DisplayName("un préfixe sans identifiant est rejeté")
    void sansIdentifiant() {
        assertTrue(ReferenceOffre.lire("peyrou-", HOTELS).isEmpty());
    }
}
