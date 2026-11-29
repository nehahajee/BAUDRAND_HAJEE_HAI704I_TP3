package fr.umontpellier.hai704i.comparateur.domaine;

import java.util.List;

/** Ce qu'une agence a rendu : ses offres, et les hôtels qui, chez elle, n'ont pas répondu. */
public record ResultatAgence(List<OffreComparee> offres, List<Incident> incidentsHotels) {
}
