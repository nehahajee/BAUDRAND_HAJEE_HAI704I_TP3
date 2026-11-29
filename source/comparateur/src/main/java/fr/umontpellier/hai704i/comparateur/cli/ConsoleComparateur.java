package fr.umontpellier.hai704i.comparateur.cli;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import fr.umontpellier.hai704i.comparateur.domaine.Comparaison;
import fr.umontpellier.hai704i.comparateur.domaine.CreationReservation;
import fr.umontpellier.hai704i.comparateur.domaine.Incident;
import fr.umontpellier.hai704i.comparateur.domaine.OffreComparee;
import fr.umontpellier.hai704i.comparateur.domaine.ReservationComparee;
import fr.umontpellier.hai704i.comparateur.service.AgenceIndisponible;
import fr.umontpellier.hai704i.comparateur.service.AgenceInconnue;
import fr.umontpellier.hai704i.comparateur.service.RefusAgence;
import fr.umontpellier.hai704i.comparateur.service.ServiceComparateur;

/**
 * L'interface en ligne de commande du comparateur (A8.2).
 *
 * <p>Elle ne construit aucune URL, ne connaît aucun code de statut et n'importe rien de Spring Web :
 * tout cela vit dans la couche client. Elle garde seulement l'état de la session :
 * la dernière liste affichée (pour choisir une offre par son numéro), la dernière demande
 * de réservation (pour pouvoir la rejouer) et les réservations faites.
 */
@Component
public class ConsoleComparateur implements ApplicationRunner {

    private final ServiceComparateur service;

    private List<OffreComparee> derniereListe = List.of();
    private final List<ReservationComparee> mesReservations = new ArrayList<>();
    private DemandeEnvoyee derniereDemande;

    public ConsoleComparateur(ServiceComparateur service) {
        this.service = service;
    }

    @Override
    public void run(ApplicationArguments args) throws IOException {
        BufferedReader entree = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8));
        System.out.println("Comparateur d'offres -- agences : " + String.join(", ", service.agences()));
        System.out.println();
        boolean continuer = true;
        while (continuer) {
            menu();
            String choix = lire(entree, "> ");
            if (choix == null) {
                break;
            }
            try {
                switch (choix.trim()) {
                    case "1" -> comparer(entree);
                    case "2" -> consulter(entree);
                    case "3" -> reserver(entree);
                    case "4" -> rejouer();
                    case "5" -> retrouver(entree);
                    case "0" -> continuer = false;
                    case "" -> { }
                    default -> System.out.println("  choix inconnu : " + choix);
                }
            } catch (RefusAgence e) {
                // l'agence a répondu : elle refuse, et elle dit pourquoi
                System.out.println("  REFUS : " + e.getMessage());
            } catch (AgenceIndisponible e) {
                // l'agence n'a pas pu répondre : ce n'est pas un refus
                System.out.println("  PANNE [" + e.getNature() + "] : " + e.getMessage());
            } catch (AgenceInconnue e) {
                System.out.println("  " + e.getMessage());
            }
            System.out.println();
        }
        System.out.println("au revoir");
    }

    private void menu() {
        System.out.println("1. chercher et comparer des offres");
        System.out.println("2. consulter une offre de la dernière liste");
        System.out.println("3. réserver une offre de la dernière liste");
        System.out.println("4. rejouer la dernière demande de réservation (même clé)");
        System.out.println("5. retrouver une réservation");
        System.out.println("0. quitter");
    }

    /* ------------------------------------------------------------- 1. comparer */

    private void comparer(BufferedReader entree) throws IOException {
        String ville = facultatif(lire(entree, "ville (vide = toutes) : "));
        LocalDate arrivee = date(entree, "arrivée AAAA-MM-JJ (vide = indifférent) : ");
        LocalDate depart = date(entree, "départ  AAAA-MM-JJ (vide = indifférent) : ");
        Integer nb = entier(entree, "nombre de personnes (vide = indifférent) : ", true);
        if (nb != null && nb == -1) {
            return;
        }

        Comparaison c = service.comparer(ville, arrivee, depart, nb);
        derniereListe = c.offres();

        System.out.println();
        System.out.printf("  %3s  %-12s %-20s %-18s %-12s %9s  %4s  %-23s%n",
                "N°", "AGENCE", "RÉFÉRENCE", "HÔTEL", "VILLE", "PRIX", "PERS", "SÉJOUR");
        int n = 1;
        for (OffreComparee o : c.offres()) {
            System.out.printf("  %3d  %-12s %-20s %-18s %-12s %9s  %4d  %s -> %s%n",
                    n++, o.agence(), o.reference(), o.hotelName(), o.city(), o.price(),
                    o.nbPersons(), o.arrivalDate(), o.departureDate());
        }
        System.out.println(c.offres().isEmpty()
                ? "  aucune offre obtenue"
                : "  " + c.offres().size() + " offre(s), de la moins chère à la plus chère");
        if (!c.incidents().isEmpty()) {
            System.out.println();
            System.out.println("  N'ont pas répondu :");
            for (Incident i : c.incidents()) {
                System.out.println("    - " + i.source() + " [" + i.nature() + "] " + i.detail());
            }
        }
    }

    /* ------------------------------------------------------------ 2. consulter */

    private void consulter(BufferedReader entree) throws IOException {
        OffreComparee choisie = choisir(entree);
        if (choisie == null) {
            return;
        }
        // relue auprès de l'agence : le prix ou la disponibilité ont pu changer depuis la liste
        OffreComparee o = service.offre(choisie.agence(), choisie.reference());
        System.out.println();
        System.out.println("  agence           : " + o.agence());
        System.out.println("  référence        : " + o.reference());
        System.out.println("  hôtel            : " + o.hotelName() + " (" + o.city() + ")");
        System.out.println("  séjour           : " + o.arrivalDate() + " -> " + o.departureDate());
        System.out.println("  personnes        : " + o.nbPersons() + ", lits : " + o.nbBeds());
        System.out.println("  petit-déjeuner   : " + (o.breakfast() ? "oui" : "non"));
        System.out.println("  prix de l'agence : " + o.price());
    }

    /* ------------------------------------------------------------- 3. réserver */

    private void reserver(BufferedReader entree) throws IOException {
        OffreComparee o = choisir(entree);
        if (o == null) {
            return;
        }
        System.out.println("  offre " + o.reference() + " chez " + o.agence() + ", " + o.price());
        String prenom = obligatoire(entree, "prénom : ");
        String nom = obligatoire(entree, "nom : ");
        Integer nb = entier(entree, "nombre de personnes [" + o.nbPersons() + "] : ", true);
        if (prenom == null || nom == null || (nb != null && nb == -1)) {
            return;
        }
        int personnes = (nb == null) ? o.nbPersons() : nb;

        // une clé neuve par nouvelle demande ; la garder permet de rejouer la MÊME demande (choix 4)
        derniereDemande = new DemandeEnvoyee(o.agence(), o.reference(), personnes, prenom, nom,
                UUID.randomUUID().toString());
        envoyer(derniereDemande);
    }

    private void rejouer() {
        if (derniereDemande == null) {
            System.out.println("  aucune demande de réservation à rejouer dans cette session");
            return;
        }
        System.out.println("  rejeu de la demande, clé " + derniereDemande.cle());
        envoyer(derniereDemande);
    }

    private void envoyer(DemandeEnvoyee d) {
        CreationReservation c = service.reserver(d.agence(), d.offre(), d.personnes(),
                d.prenom(), d.nom(), d.cle());
        ReservationComparee r = c.reservation();
        System.out.println();
        System.out.println("  " + (c.rejeu()
                ? "réservation DÉJÀ ENREGISTRÉE : la même clé a été reconnue, rien n'a été réservé une seconde fois"
                : "réservation CRÉÉE"));
        afficher(r);
        if (mesReservations.stream().noneMatch(m -> m.agence().equals(r.agence())
                && m.reference().equals(r.reference()))) {
            mesReservations.add(r);
        }
    }

    /* ------------------------------------------------------------ 5. retrouver */

    private void retrouver(BufferedReader entree) throws IOException {
        String agence;
        String reference;
        if (!mesReservations.isEmpty()) {
            System.out.println("  réservations de cette session :");
            for (int i = 0; i < mesReservations.size(); i++) {
                ReservationComparee r = mesReservations.get(i);
                System.out.printf("    %d. %s  %s%n", i + 1, r.agence(), r.reference());
            }
        }
        String saisi = obligatoire(entree, mesReservations.isEmpty()
                ? "agence (" + String.join(", ", service.agences()) + ") : "
                : "numéro, ou nom d'agence pour une autre réservation : ");
        if (saisi == null) {
            return;
        }
        Integer numero = numero(saisi, mesReservations.size());
        if (numero != null) {
            agence = mesReservations.get(numero - 1).agence();
            reference = mesReservations.get(numero - 1).reference();
        } else {
            agence = saisi;
            reference = obligatoire(entree, "référence de la réservation (ex. peyrou-B-1001) : ");
            if (reference == null) {
                return;
            }
        }
        System.out.println();
        afficher(service.reservation(agence, reference));
    }

    private static void afficher(ReservationComparee r) {
        System.out.println("  référence  : " + r.reference() + "  (agence " + r.agence() + ")");
        System.out.println("  offre      : " + r.offre());
        System.out.println("  voyageur   : " + r.firstName() + " " + r.lastName() + ", " + r.nbPersons() + " personne(s)");
        System.out.println("  prix       : " + r.price());
        System.out.println("  état       : " + r.state());
    }

    /* ------------------------------------------------------ saisies et choix */

    private OffreComparee choisir(BufferedReader entree) throws IOException {
        if (derniereListe.isEmpty()) {
            System.out.println("  aucune offre affichée : faites d'abord une recherche (choix 1)");
            return null;
        }
        String saisi = lire(entree, "numéro de l'offre (1 à " + derniereListe.size() + ") : ");
        Integer n = saisi == null ? null : numero(saisi.trim(), derniereListe.size());
        if (n == null) {
            System.out.println("  numéro invalide : " + saisi);
            return null;
        }
        return derniereListe.get(n - 1);
    }

    /** @return le numéro s'il est entre 1 et max, sinon null */
    private static Integer numero(String saisi, int max) {
        try {
            int n = Integer.parseInt(saisi);
            return (n >= 1 && n <= max) ? n : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** @return l'entier saisi, null si vide (et facultatif), -1 si la saisie est invalide */
    private Integer entier(BufferedReader entree, String invite, boolean facultatif) throws IOException {
        String saisi = facultatif(lire(entree, invite));
        if (saisi == null) {
            return facultatif ? null : -1;
        }
        try {
            int n = Integer.parseInt(saisi);
            if (n > 0) {
                return n;
            }
        } catch (NumberFormatException e) {
            // traité ci-dessous
        }
        System.out.println("  nombre invalide : " + saisi);
        return -1;
    }

    private LocalDate date(BufferedReader entree, String invite) throws IOException {
        String saisi = facultatif(lire(entree, invite));
        if (saisi == null) {
            return null;
        }
        try {
            return LocalDate.parse(saisi);
        } catch (DateTimeParseException e) {
            System.out.println("  date ignorée, format attendu AAAA-MM-JJ : " + saisi);
            return null;
        }
    }

    private String obligatoire(BufferedReader entree, String invite) throws IOException {
        String saisi = facultatif(lire(entree, invite));
        if (saisi == null) {
            System.out.println("  saisie obligatoire");
        }
        return saisi;
    }

    private static String facultatif(String saisi) {
        return (saisi == null || saisi.isBlank()) ? null : saisi.trim();
    }

    private static String lire(BufferedReader entree, String invite) throws IOException {
        System.out.print(invite);
        System.out.flush();
        return entree.readLine();
    }

    /** Une demande de réservation telle qu'elle a été envoyée : la rejouer, c'est la renvoyer à l'identique. */
    private record DemandeEnvoyee(String agence, String offre, int personnes, String prenom,
                                  String nom, String cle) { }
}
