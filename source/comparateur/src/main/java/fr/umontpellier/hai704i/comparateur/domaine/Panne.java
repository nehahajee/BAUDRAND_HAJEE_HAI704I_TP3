package fr.umontpellier.hai704i.comparateur.domaine;

/** Les pannes d'une agence, vues par le comparateur. */
public enum Panne {
    INJOIGNABLE,
    TROP_LENT,
    /** l'agence a répondu 5xx : elle-même, ou tous ses hôtels, sont en panne */
    ERREUR_SERVEUR
}
