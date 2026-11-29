package fr.umontpellier.hai704i.agence.api.vue;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/** Ce que le comparateur envoie pour réserver. {@code offerId} est la référence publiée par l'agence. */
public record DemandeReservationVue(
        @NotBlank(message = "la référence de l'offre est obligatoire")
        String offerId,

        @NotNull(message = "le nombre de personnes est obligatoire")
        @Positive(message = "le nombre de personnes doit être supérieur à 0")
        Integer nbPersons,

        @NotBlank(message = "le prénom est obligatoire")
        @Size(min = 2, max = 60, message = "le prénom doit compter de 2 à 60 caractères")
        String firstName,

        @NotBlank(message = "le nom est obligatoire")
        @Size(min = 2, max = 60, message = "le nom doit compter de 2 à 60 caractères")
        String lastName) {
}
