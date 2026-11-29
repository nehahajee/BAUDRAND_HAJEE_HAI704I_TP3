package fr.umontpellier.hai704i.comparateur.service;

/** Le nom d'agence ne figure pas dans la configuration du comparateur. */
public class AgenceInconnue extends RuntimeException {
    public AgenceInconnue(String nom) {
        super("aucune agence nommée " + nom + " dans la configuration du comparateur");
    }
}
