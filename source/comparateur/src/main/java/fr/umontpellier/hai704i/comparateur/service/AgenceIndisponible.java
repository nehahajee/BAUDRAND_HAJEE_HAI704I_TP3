package fr.umontpellier.hai704i.comparateur.service;

import fr.umontpellier.hai704i.comparateur.domaine.Panne;

/** Une agence n'a pas pu rendre de résultat : injoignable, trop lente, ou en erreur. */
public class AgenceIndisponible extends RuntimeException {
    private final Panne nature;

    public AgenceIndisponible(Panne nature, String detail) {
        super(detail);
        this.nature = nature;
    }

    public Panne getNature() {
        return nature;
    }
}
