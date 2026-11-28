package fr.umontpellier.hai704i.agence.service;

/**
 * L'hôtel a RÉPONDU, et il refuse : la décision vient de lui, et le message en donne la raison.
 * Le motif garde le sens du refus sans parler HTTP : c'est la couche API qui choisira le code.
 */
public class RefusHotel extends RuntimeException {

    public enum Motif {
        /** l'offre ou la réservation n'existe pas chez l'hôtel */
        INTROUVABLE,
        /** l'état de l'hôtel ne permet pas la demande : offre déjà prise, places insuffisantes... */
        CONFLIT,
        /** la demande est mal formée ou inacceptable */
        DEMANDE_INVALIDE,
        /** la ressource appartient à une autre agence */
        INTERDIT
    }

    private final Motif motif;

    public RefusHotel(Motif motif, String message) {
        super(message);
        this.motif = motif;
    }

    public Motif getMotif() {
        return motif;
    }
}
