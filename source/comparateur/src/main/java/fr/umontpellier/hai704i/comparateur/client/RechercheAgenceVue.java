package fr.umontpellier.hai704i.comparateur.client;

import java.util.List;

/** L'enveloppe de recherche publiée par l'agence. */
public record RechercheAgenceVue(List<OffreAgenceVue> elements, long total, List<IncidentAgenceVue> incidents) {
}
