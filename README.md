---
title: "HAI704I — TP3 REST : README"
author: "Ethan Baudrand, Hajee"
lang: fr
---

Quoi lancer, comment, et à quoi s'attendre. Les explications sont dans le compte rendu.

# Versions

- JDK 17 minimum. Testé avec OpenJDK 27 (Ethan) et OpenJDK 25.0.1 / 26.0.2 (Neha)
- Maven 3.9 minimum : wrapper `mvnw` de `hotel/` et `agence/` (Maven 3.10.1), Maven 3.9.11 installé pour `comparateur/`
- Spring Boot 4.1.2, H2 2.4.240

# Les projets

Trois projets Maven indépendants, un par processus. Aucun ne dépend du code d'un autre : ils ne partagent que des API HTTP.

```
comparateur  --HTTP-->  agence(s)  --HTTP-->  hôtel(s)
(CLI)                   (API REST)            (API REST, JPA/H2)
```

| Projet | Rôle | Paquetages (`src/main/java/fr/umontpellier/hai704i/...`) |
|---|---|---|
| `source/hotel` | publie ses offres, leurs photos et les réservations ; authentifie les agences ; persiste en JPA/H2 | `api/` (contrôleurs, `vue/`), `domaine/`, `depot/` (`memoire/`, `jpa/`), `service/`, `configuration/` |
| `source/agence` | serveur pour le comparateur, client des hôtels : agrège les hôtels, applique sa marge, relaie les réservations | `api/` (contrôleurs, `vue/`), `client/` (RestClient), `service/`, `domaine/`, `configuration/` |
| `source/comparateur` | client des agences, en ligne de commande : compare, consulte, réserve, retrouve | `cli/` (console), `client/` (RestClient), `service/`, `domaine/`, `configuration/` |

Dans l'agence et le comparateur, seul `client/` parle HTTP ; `service/`, `domaine/` et `cli/` n'importent rien de Spring Web.

# Construction

Les trois projets sont indépendants, dans n'importe quel ordre :

```bash
cd source/hotel       && ./mvnw -DskipTests package && cd ../..
cd source/agence      && ./mvnw -DskipTests package && cd ../..
cd source/comparateur && mvn    -DskipTests package && cd ../..
```

# Tests

Tests du métier, sans réseau ni base, dans chaque projet :

```bash
cd source/hotel && ./mvnw test        # 21 tests
cd source/agence && ./mvnw test       # 25 tests
cd source/comparateur && mvn test     # 8 tests
```

# Lancement

Un terminal par processus, dans cet ordre : hôtels, agences, comparateur. Un service est prêt quand il affiche `Started … in … seconds`.

```bash
# 1. Hôtels, depuis source/hotel
java -jar target/hotel-0.0.1-SNAPSHOT.jar                     # Hotel du Peyrou, port 8101
java -jar target/hotel-0.0.1-SNAPSHOT.jar --server.port=8102 \
  "--hotel.nom=Hotel Saint-Roch"                              # Hotel Saint-Roch, port 8102

# 2. Agences, depuis source/agence
java -jar target/agence.jar                                   # agence-sud, port 8201, marge 10 %
java -jar target/agence.jar --server.port=8202 \
  --agence.secret=s3cr3t-nord --agence.marge-pourcent=25      # agence-nord, port 8202, marge 25 %

# 3. Comparateur, depuis source/comparateur
java -jar target/comparateur.jar
```

**À quoi s'attendre :** le comparateur liste les offres des deux hôtels vues par les deux agences, du moins cher au plus cher. Une même offre apparaît à deux prix, un par agence.

- **Hôtel lent** : ajouter `--hotel.latence=5s` au lancement d'un hôtel. L'agence le signale comme `TROP_LENT` et rend les offres des autres.
- **Hôtel arrêté** : `Ctrl+C` dans son terminal. L'agence le signale comme `INJOIGNABLE`.
- **Secret erroné** : lancer une agence avec `--agence.secret=faux`. Ses réservations sont alors refusées par l'hôtel.
- **Arrêt** : `Ctrl+C` pour les services, choix `0` pour le comparateur.

**Plusieurs hôtels ou agences, sans recompiler.** Un hôtel ou une agence de plus se lance avec le même jar, sur un autre port. Pour qu'une agence l'interroge, on lui passe la liste au lancement. Une liste donnée en ligne de commande **remplace** celle du fichier : il faut la redonner en entier.

```bash
java -jar target/agence.jar \
  '--agence.hotels[0].nom=peyrou'     '--agence.hotels[0].base=http://localhost:8101' \
  '--agence.hotels[1].nom=saint-roch' '--agence.hotels[1].base=http://localhost:8102' \
  '--agence.hotels[2].nom=antigone'   '--agence.hotels[2].base=http://localhost:8103'
```

Même principe pour le comparateur avec `comparateur.agences[i].nom` et `.base`. Sous zsh, garder les apostrophes à cause des crochets.

# Comparateur (CLI)

Lancement : `java -jar target/comparateur.jar` depuis `source/comparateur`, une fois les agences démarrées.

```
1. chercher et comparer des offres
2. consulter une offre de la dernière liste
3. réserver une offre de la dernière liste
4. rejouer la dernière demande de réservation (même clé)
5. retrouver une réservation
0. quitter
```

| Choix | Saisies | Résultat |
|---|---|---|
| `1` comparer | ville, arrivée, départ, nombre de personnes : vide = indifférent, dates `AAAA-MM-JJ` | les offres de toutes les agences, numérotées, de la moins chère à la plus chère, puis la liste de ce qui n'a pas répondu (agence ou hôtel) avec la cause |
| `2` consulter | le numéro d'une offre de la dernière liste | le détail de l'offre, relu auprès de son agence |
| `3` réserver | le numéro d'une offre, prénom, nom, nombre de personnes (vide = celui de l'offre) | `réservation CRÉÉE` et sa référence (ex. `peyrou-B-1001`) ; le comparateur génère une clé d'idempotence |
| `4` rejouer | aucune | renvoie **la même** demande avec **la même** clé : `réservation DÉJÀ ENREGISTRÉE`, rien n'est réservé deux fois |
| `5` retrouver | le numéro d'une réservation de la session, ou un nom d'agence puis une référence | la réservation, relue auprès de son agence |
| `0` quitter | aucune | arrêt propre du comparateur |

On commence toujours par `1` : les choix `2` et `3` désignent une offre par son numéro dans la dernière liste affichée. Une offre se réserve auprès de l'agence qui l'a proposée.

Deux sortes d'échec s'affichent différemment :

- `REFUS : …` : l'agence (ou l'hôtel derrière elle) a répondu et refuse, par exemple `L'offre n'est pas disponible` ;
- `PANNE [nature] : …` : personne n'a pu répondre (`INJOIGNABLE`, `TROP_LENT`, `ERREUR_SERVEUR`), par exemple un hôtel arrêté ou une agence dont le secret est refusé.

Un parcours complet commenté se trouve dans `releves/A8.5_chaine_complete.txt`.

# Configuration

Dans `src/main/resources/application.properties` de chaque projet. Toute propriété se remplace au lancement par `--propriété=valeur`.

| Projet | Propriété | Défaut |
|---|---|---|
| hôtel | `server.port`, `hotel.nom` | `8101`, `Hotel du Peyrou` |
| hôtel | `hotel.agences.<id>=<secret>` (agences autorisées) | `agence-sud=s3cr3t-sud`, `agence-nord=s3cr3t-nord` |
| hôtel | `hotel.latence` | `0s` |
| agence | `server.port`, `agence.marge-pourcent`, `agence.delai` | `8201`, `10`, `2s` |
| agence | **secret** : `agence.secret` ou variable d'environnement `AGENCE_SECRET` | `s3cr3t-sud` |
| agence | **hôtels interrogés** : `agence.hotels[i].nom` / `.base` | `peyrou` → 8101, `saint-roch` → 8102 |
| comparateur | agences interrogées : `comparateur.agences[i].nom` / `.base` | `agence-sud` → 8201, `agence-nord` → 8202 |

# Base de données (hôtel)

- URL : `jdbc:h2:file:./data/hotel-${server.port}`, soit un fichier par hôtel, dans `data/` **sous le dossier de lancement**.
- Les réservations survivent à un redémarrage.
- **Repartir d'une base vide** : arrêter l'hôtel, puis `rm -rf source/hotel/data`, puis relancer.

# Données de départ

Chaque hôtel démarre avec ces offres (prix de l'hôtel, avant la marge de l'agence) :

| Offre | Ville | Prix | Pers. | Séjour | Disponible |
|---|---|---|---|---|---|
| O-1001 | Montpellier | 89,00 | 2 | 12 → 14/12/2026 | oui |
| O-1002 | Montpellier | 129,00 | 4 | 12 → 14/12/2026 | oui |
| O-1003 | Montpellier | 69,00 | 1 | 19 → 21/12/2026 | oui |
| O-1004 | Montpellier | 99,00 | 2 | 19 → 21/12/2026 | non |
| O-1005 | Nîmes | 75,00 | 2 | 12 → 14/12/2026 | oui |

Les agences publient ces offres préfixées par l'hôtel (`peyrou-O-1001`).

# Bonus réalisé

**D — Cache et requêtes conditionnelles**, sur la photo d'une offre. Avec un hôtel lancé :

```bash
curl -sv -o /dev/null http://localhost:8101/api/v1/offers/O-1001/picture
curl -sv -o /dev/null -H 'If-None-Match: "<ETag reçu>"' http://localhost:8101/api/v1/offers/O-1001/picture
```

La première rend 200 avec `ETag` et `Cache-Control: max-age=86400, public`. La seconde rend 304, sans corps.

# Environnement de développement

- Ethan : IntelliJ IDEA 2024.3.2.2 ; construction et lancement en ligne de commande (wrapper Maven)
- Neha : IntelliJ IDEA 2024.3.2.2, macOS ; construction et lancement en ligne de commande (Maven 3.9.11)

# Divers

- Relevés HTTP et traces d'exécution : dossier `releves/`
- Vidéo de démonstration : https://youtu.be/yBGnRB_wl2E
