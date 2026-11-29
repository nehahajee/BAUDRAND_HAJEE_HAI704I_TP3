package fr.umontpellier.hai704i.comparateur.client;

/** Un hôtel qui, chez l'agence, n'a pas répondu. */
public record IncidentAgenceVue(String hotel, String nature, String detail) {
}
