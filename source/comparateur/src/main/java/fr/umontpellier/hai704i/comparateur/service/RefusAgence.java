package fr.umontpellier.hai704i.comparateur.service;

/** L'agence a répondu, et elle refuse la demande (4xx) : le message en donne la raison. */
public class RefusAgence extends RuntimeException {
    public RefusAgence(String message) {
        super(message);
    }
}
