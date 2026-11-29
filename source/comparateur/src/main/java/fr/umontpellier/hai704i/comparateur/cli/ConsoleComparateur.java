package fr.umontpellier.hai704i.comparateur.cli;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import fr.umontpellier.hai704i.comparateur.domaine.Comparaison;
import fr.umontpellier.hai704i.comparateur.domaine.Incident;
import fr.umontpellier.hai704i.comparateur.domaine.OffreComparee;
import fr.umontpellier.hai704i.comparateur.service.ServiceComparateur;

/**
 * L'interface en ligne de commande du comparateur.
 * Elle ne construit aucune URL, ne connaît aucun code de statut et n'importe rien de Spring Web :
 * tout cela vit dans la couche client. Pour l'instant : la comparaison (A7.4) ;
 * la réservation viendra avec la CLI complète (A8.2).
 */
@Component
public class ConsoleComparateur implements ApplicationRunner {

    private final ServiceComparateur service;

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
            System.out.println("1. comparer les offres des agences");
            System.out.println("0. quitter");
            String choix = lire(entree, "> ");
            if (choix == null) {
                break;
            }
            switch (choix.trim()) {
                case "1" -> comparer(entree);
                case "0" -> continuer = false;
                case "" -> { }
                default -> System.out.println("  choix inconnu : " + choix);
            }
            System.out.println();
        }
        System.out.println("au revoir");
    }

    private void comparer(BufferedReader entree) throws IOException {
        String ville = facultatif(lire(entree, "ville (vide = toutes) : "));
        LocalDate arrivee = date(entree, "arrivée AAAA-MM-JJ (vide = indifférent) : ");
        LocalDate depart = date(entree, "départ  AAAA-MM-JJ (vide = indifférent) : ");
        String personnes = facultatif(lire(entree, "nombre de personnes (vide = indifférent) : "));
        Integer nb = null;
        if (personnes != null) {
            try {
                nb = Integer.valueOf(personnes);
            } catch (NumberFormatException e) {
                System.out.println("  nombre de personnes invalide : " + personnes);
                return;
            }
        }

        Comparaison c = service.comparer(ville, arrivee, depart, nb);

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

    private static String facultatif(String saisi) {
        return (saisi == null || saisi.isBlank()) ? null : saisi.trim();
    }

    private static String lire(BufferedReader entree, String invite) throws IOException {
        System.out.print(invite);
        System.out.flush();
        return entree.readLine();
    }
}
