---
title: "HAI704I — TP3 REST : README"
author: "Ethan Baudrand, Hajee"
lang: fr
---

Quoi lancer, comment, et à quoi s'attendre. Les explications sont dans le compte rendu.

# Versions

- JDK 17 minimum (testé avec OpenJDK 27)
- Maven 3.10.1 (wrapper `mvnw` de `hotel/` et `agence/`) ; Maven 3.9+ installé pour `comparateur/`
- Spring Boot 4.1.2, H2 2.4.240

# Construction

Les trois projets sont indépendants, dans n'importe quel ordre :

```bash
cd source/hotel       && ./mvnw -DskipTests package && cd ../..
cd source/agence      && ./mvnw -DskipTests package && cd ../..
cd source/comparateur && mvn    -DskipTests package && cd ../..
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

# Comparateur

Menu : `1` comparer, `0` quitter. Pour les critères, une saisie vide veut dire « indifférent », et les dates s'écrivent `AAAA-MM-JJ`.

> **À COMPLÉTER** avec la réservation (A8.2).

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

# Divers

- Vidéo : **À COMPLÉTER**
