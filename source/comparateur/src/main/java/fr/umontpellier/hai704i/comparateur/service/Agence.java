package fr.umontpellier.hai704i.comparateur.service;

import java.time.LocalDate;

import fr.umontpellier.hai704i.comparateur.domaine.ResultatAgence;

/**
 * Ce que le comparateur attend d'une agence, sans dire comment on la joint.
 * La réalisation HTTP est {@code client.ClientAgence}.
 * Peut lever {@link AgenceIndisponible} si l'agence ne peut rien rendre.
 */
public interface Agence {

    String nom();

    ResultatAgence chercher(String ville, LocalDate arrivee, LocalDate depart, Integer personnes);
}
