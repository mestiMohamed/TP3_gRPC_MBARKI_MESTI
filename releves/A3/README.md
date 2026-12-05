## A3 — Relevé des vérifications côté hôtel

Les résultats ci-dessous ont été vérifiés avec le stub Java gRPC sur TCP et une base H2 en fichier. Les appels reproductibles dans Postman sont décrits dans le [README hôtel](../../source/hotel/README.md).

| Cas | Résultat vérifié |
|---|---|
| Même chambre double et même séjour de deux nuits | 21 600 centimes pour `agence-a`, 25 200 pour `agence-b`. |
| Métadonnées absentes, agence inconnue ou secret erroné | `UNAUTHENTICATED`. |
| Agence authentifiée avec accès en lecture seule | `PERMISSION_DENIED` pour `Reserver`. |
| Dates inversées ou offre inconnue | `INVALID_ARGUMENT` ou `NOT_FOUND`, respectivement. Aucune réservation enregistrée après les appels refusés. |
| Rejeu à corps et clé identiques | Même référence, `rejeu = true`, une ligne dans H2. |
| Même clé avec un autre nom | `ALREADY_EXISTS`. |
| Autre clé pour les mêmes nuits déjà réservées | `FAILED_PRECONDITION`. |
| Fermeture et relance du contexte hôtel sur la même base H2 | Même référence et clé reconnue. Une seule réservation avant le test du séjour adjacent. |
| Séjour qui commence à la date de départ du précédent | Une nouvelle réservation est acceptée. |

Contrôle manuel dans Postman : le service `hai704i.hotel.v1.HotelService` et ses quatre méthodes ont été découverts par réflexion. Un appel de recherche sans métadonnées a affiché `16 UNAUTHENTICATED` et le message « Identité ou secret partenaire invalide. » Les captures finales restent à prendre sur le scénario du README.
