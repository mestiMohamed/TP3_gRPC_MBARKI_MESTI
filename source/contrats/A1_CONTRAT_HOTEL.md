# A1 — Contrat hôtel, brouillon pour le binôme

Le [contrat initial](src/main/protobuf/hotel.proto) couvre le maillon agence → hôtel. Conserver cette version avant d'écrire le service Java. Consigner séparément les décisions prises avec Mohamed et les changements issus de l'implémentation.

## Opérations

| Appel unaire | Rôle |
|---|---|
| RechercherOffres | Un séjour donne une liste éventuellement vide. Un seul hôtel calcule le résultat. Le flux vers le comparateur relève d'A5. |
| ConsulterOffre | Un identifiant local et un séjour donnent un détail au tarif partenaire. La disponibilité sera vérifiée à la réservation. |
| RecupererPhoto | Un identifiant local donne une image typée. Le client charge uniquement la photo choisie. |
| Reserver | Une intention donne une référence et une indication de rejeu. |

Chaque méthode possède sa propre requête et sa propre réponse pour pouvoir évoluer séparément. Les types métier communs sont réutilisés à l'intérieur des messages.

## Types, numéros et présence

- Le paquet Protobuf `hai704i.hotel.v1` qualifie le service et les types du contrat. Le paquet Java `hai704i.hotel.contrat.v1` organise les classes engendrées. Les numéros du fichier sont locaux à chaque message. En évolution, conserver les numéros existants et réserver ceux des champs retirés.
- Les prix sont exprimés en centimes d'euro dans des `int64`. L'hôtel calcule le tarif partenaire du séjour et propose d'arrondir une seule fois au centime, demi-centime vers le haut. Un plafond absent n'impose aucune limite. Un plafond égal à zéro ne laisse passer que les offres gratuites. Le plafond est inclusif et porte sur le prix total.
- Les dates sont des chaînes civiles strictes `AAAA-MM-JJ` interprétées comme des dates locales. L'arrivée est incluse et le départ est exclu. Le départ doit suivre l'arrivée. Le nombre de personnes doit être positif et respecter la capacité lors de la réservation.
- Les messages imbriqués ont une présence explicite. Un séjour attendu doit être présent. Parmi les scalaires, seul le plafond exige `optional`. Un identifiant, une date, un nom, un prénom ou une clé vide sont invalides quand ils sont attendus. Zéro est invalide pour les personnes, les lits et les étoiles, et valide pour un prix. `rejeu = false` signifie une première création. Une liste d'offres vide est un succès.
- L'identifiant d'offre est opaque et local à l'hôtel. Pour router une consultation ou une réservation, l'agence garde le couple hôtel/offre. Le numéro de rue est une chaîne pour accepter « 12 bis ». Les étoiles vont de 1 à 5. La photo associe des octets à un type de média tel que `image/jpeg`. Postman représente les octets en base64 dans sa vue JSON.
- Le prix de base, le pourcentage partenaire et les données de persistance restent dans l'hôtel. Aucune donnée de paiement ne circule. Le nom et le prénom du client principal servent à la réservation.

## Métadonnées

| Nom proposé | Rôle |
|---|---|
| `x-agence-id` | Identifie le partenaire et permet de sélectionner son tarif. |
| `x-agence-secret` | Prouve l'identité de l'agence. Le secret vient de la configuration et doit être masqué dans les preuves et journaux. |

Ces métadonnées accompagnent les appels applicatifs au service hôtel et séparent l'identité de l'appelant des données métier. La clé de rejeu figure dans le message de réservation et conserve sa valeur à travers les deux maillons.

## Statuts et réaction du client

| Situation | Statut | Réaction |
|---|---|---|
| Recherche valide, même vide | `OK` | Afficher les offres ou l'absence de résultat. |
| Identité absente ou inconnue, secret absent ou erroné | `UNAUTHENTICATED` | Vérifier les identifiants avant de renvoyer. |
| Partenaire authentifié sans droit sur l'opération | `PERMISSION_DENIED` | Vérifier les droits du partenaire. |
| Dates, capacité, plafond ou autres données invalides | `INVALID_ARGUMENT` | Corriger la demande. |
| Identifiant bien formé mais offre inconnue | `NOT_FOUND` | Rafraîchir la recherche ou choisir une autre offre. |
| Chambre prise pendant tout ou partie du séjour | `FAILED_PRECONDITION` | Proposer une autre offre ou d'autres dates. La demande était valide, mais l'état de l'hôtel empêche la réservation. |
| Même agence et même clé avec une autre demande | `ALREADY_EXISTS` | Signaler le conflit. Une nouvelle intention reçoit sa propre clé. |
| Défaillance interne du traitement | `INTERNAL` | Signaler l'échec. Le diagnostic reste dans les journaux de l'hôtel. |

Le client A4 distingue aussi `UNAVAILABLE` pour un hôtel injoignable et `DEADLINE_EXCEEDED` pour une échéance dépassée. Les réponses des autres hôtels restent exploitables.

## Rejeu

Le couple (agence authentifiée, clé) est unique. Une première demande enregistrée l'associe à ses données métier validées et à sa référence. Un nouvel appel identique reçoit la même référence avec `rejeu = true`. La recherche du rejeu précède le contrôle de disponibilité, sinon la première réservation ferait échouer sa propre répétition. La vérification et l'écriture doivent protéger contre deux demandes concurrentes pour la même chambre. A3 vérifiera la persistance du rejeu après redémarrage.

À valider ensemble : les opérations, le plafond sur le total, l'arrondi, les deux noms de métadonnées et les statuts de conflit.
