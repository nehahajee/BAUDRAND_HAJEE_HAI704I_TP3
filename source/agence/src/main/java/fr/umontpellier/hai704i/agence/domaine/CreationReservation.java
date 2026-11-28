package fr.umontpellier.hai704i.agence.domaine;

/** Le résultat d'une demande de réservation : la réservation, et s'il s'agit d'un rejeu (rien de créé). */
public record CreationReservation(Reservation reservation, boolean rejeu) {
}
