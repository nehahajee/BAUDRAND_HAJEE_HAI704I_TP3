package fr.umontpellier.hai704i.comparateur.domaine;

/** Le résultat d'une demande de réservation : la réservation, et s'il s'agit d'un rejeu (rien de créé). */
public record CreationReservation(ReservationComparee reservation, boolean rejeu) {
}
