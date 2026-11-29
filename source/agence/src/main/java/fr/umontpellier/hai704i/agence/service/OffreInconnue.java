package fr.umontpellier.hai704i.agence.service;

/**
 * La référence d'offre ne commence par le nom d'aucun hôtel de l'agence, ou elle est mal formée.
 * C'est l'agence qui le décide, sans interroger d'hôtel. Se traduit par un 404.
 */
public class OffreInconnue extends RuntimeException {
    public OffreInconnue(String reference) {
        super("aucune offre de référence " + reference + " dans cette agence");
    }
}
