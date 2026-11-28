package fr.umontpellier.hai704i.comparateur.domaine;

/**
 * Ce qui n'a pas pu répondre pendant une comparaison.
 * {@code source} nomme une agence ("agence-nord"), ou un hôtel signalé par une agence
 * ("agence-sud / saint-roch") ; {@code nature} dit pourquoi.
 */
public record Incident(String source, String nature, String detail) {
}
