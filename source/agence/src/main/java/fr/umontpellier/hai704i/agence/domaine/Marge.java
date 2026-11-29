package fr.umontpellier.hai704i.agence.domaine;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * La marge de l'agence, en pourcentage du prix de l'hôtel (A7.2).
 * C'est une règle métier : elle s'applique dans le service, jamais dans la vue.
 */
public record Marge(BigDecimal pourcentage) {

    public Marge {
        if (pourcentage == null || pourcentage.signum() < 0) {
            throw new IllegalArgumentException("la marge doit être un pourcentage positif ou nul : " + pourcentage);
        }
    }

    /** arrondi au centime */
    public BigDecimal appliquer(BigDecimal prixHotel) {
        BigDecimal facteur = BigDecimal.ONE.add(pourcentage.divide(BigDecimal.valueOf(100)));
        return prixHotel.multiply(facteur).setScale(2, RoundingMode.HALF_UP);
    }
}
