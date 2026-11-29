package fr.umontpellier.hai704i.agence.domaine;

import java.util.Collection;
import java.util.Optional;

/**
 * La référence d'une offre publiée par l'agence : le nom de l'hôtel dans l'agence,
 * suivi de l'identifiant de l'offre chez cet hôtel (ex. "saint-roch-O-1001").
 * Deux hôtels peuvent employer le même identifiant ; la référence, elle, est unique (A7.3).
 * Le même format sert pour les réservations (ex. "peyrou-B-1001").
 */
public record ReferenceOffre(String hotel, String id) {

    /** "peyrou" + "O-1001" donne "peyrou-O-1001". */
    public String texte() {
        return hotel + "-" + id;
    }

    /**
     * Retrouve l'hôtel et l'identifiant à partir du texte publié.
     * On cherche le nom d'hôtel par lequel le texte commence : un simple découpage
     * au premier tiret ne marcherait pas avec "saint-roch-O-1001".
     *
     * @return vide si le texte ne commence par aucun nom connu, ou s'il n'y a rien après le tiret
     */
    public static Optional<ReferenceOffre> lire(String texte, Collection<String> nomsHotels) {
        for (String nom : nomsHotels) {
            String prefixe = nom + "-";
            if (texte.startsWith(prefixe) && texte.length() > prefixe.length()) {
                return Optional.of(new ReferenceOffre(nom, texte.substring(prefixe.length())));
            }
        }
        return Optional.empty();
    }
}
