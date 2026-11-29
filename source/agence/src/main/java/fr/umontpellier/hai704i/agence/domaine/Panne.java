package fr.umontpellier.hai704i.agence.domaine;

public enum Panne {
    INJOIGNABLE,
    TROP_LENT,
    ERREUR_SERVEUR,
    /** L'hôtel refuse le secret de l'agence (401) : c'est la configuration de l'agence qui est en cause. */
    ACCES_REFUSE
}
