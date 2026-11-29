package fr.umontpellier.hai704i.comparateur.domaine;

import java.util.List;

/** Le résultat d'une comparaison : les offres de toutes les agences classées par prix, et ce qui a échoué. */
public record Comparaison(List<OffreComparee> offres, List<Incident> incidents) {
}
