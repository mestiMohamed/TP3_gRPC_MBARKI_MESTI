# A0 — Découverte d’un service gRPC

Ce relevé commente les captures Postman réalisées par Mohamed MESTI sur `grpcb.in:443`. Les signatures ont été vérifiées dans le contrat publié. Les résultats d’appel proviennent des captures.

## A0.1 — Découverte par réflexion

La [capture 01](01-reflexion-liste-services.png) montre que Postman utilise la réflexion serveur. Le menu affiche notamment les services `addsvc.Add`, `grpc.health.v1.Health` et `grpcbin.GRPCBin`. La zone de réponse affiche aussi une tentative en échec. Les appels réussis sont documentés dans les captures 03, 04 et 07.

Pour l’appel unaire, le paquet est `grpcbin`, le service est `GRPCBin` et la méthode est `DummyUnary` (chemin complet `/grpcbin.GRPCBin/DummyUnary`). La requête et la réponse sont toutes deux de type `grpcbin.DummyMessage`. Postman a interrogé le service de réflexion pour obtenir les descripteurs Protobuf. Ils lui donnent les méthodes, leur mode de communication et la structure des messages. Ces informations lui permettent de proposer un exemple et d’interpréter les messages échangés. [Contrat publié](https://github.com/moul/pb/blob/master/grpcbin/grpcbin.proto) · [Documentation de la réflexion](https://grpc.io/docs/guides/reflection/)

## A0.2 — Appels et observations

- **Unaire.** La [capture 02](02-dummyunary-message-exemple-types.png) montre le message d’exemple généré par Postman. Avec un message vide, la [capture 03](03-dummyunary-message-vide-valeurs-defaut.png) affiche notamment des listes vides, une chaîne vide et l’entier 0. Dans la [capture 04](04-dummyunary-mon-message-echo.png), le serveur renvoie la chaîne « bonjour HAI704I », l’entier 42 et la liste hôtel/agence/comparateur envoyés. Les deux appels réussis affichent `0 OK`. La [capture 05](05-dummyunary-metadata-entetes.png) montre le type de contenu `application/grpc`. Le champ Protobuf `bytes` apparaît en base64 dans la vue JSON. La [capture 06](06-base64-decode-f_bytes.png) montre que les octets correspondent à « Hello gRPC ».
- **Flux serveur.** `/grpcbin.GRPCBin/DummyServerStream` reçoit un `grpcbin.DummyMessage` et renvoie un flux du même type. Avec la chaîne « flux », les captures [07](07-dummyserverstream-fin-call-completed.png) et [08](08-dummyserverstream-debut-10-messages.png) montrent 10 messages espacés d’environ une seconde. L’appel se termine par « Call completed », dans la liste des événements, environ une seconde après le dernier message. Postman affiche le statut final `0 OK` en haut à droite du panneau des réponses. L’onglet [Trailers](09-dummyserverstream-trailers-vides.png) affiche « No trailers to show ».

| Appel | Statut observé | Réaction du client |
|---|---|---|
| [SpecificError, capture 10](10-specificerror-3-invalid-argument.png) | `3 INVALID_ARGUMENT`, « dates incoherentes » | Indiquer la donnée à corriger et attendre une nouvelle saisie. |
| [SpecificError, capture 11](11-specificerror-5-not-found.png) | `5 NOT_FOUND`, « offre inconnue » | Signaler que l’offre est introuvable et proposer de rafraîchir la recherche ou de choisir une autre offre. |
| [SpecificError, capture 12](12-specificerror-14-unavailable-serveur.png) | `14 UNAVAILABLE`, « hotel injoignable » | Signaler une indisponibilité. Pour une lecture, une nouvelle tentative peut être envisagée dans le délai restant. Pour une réservation, la possibilité de rejouer dépend du contrat d’idempotence. |
| [DummyUnary sans TLS, capture 13](13-tls-desactive-14-unavailable-transport.png) | `14 UNAVAILABLE`, « No connection established » | Vérifier le port et la configuration TLS avant de renvoyer la requête. |

La capture 12 contient le motif envoyé par la méthode de démonstration. Dans la capture 13, Postman indique que la connexion n’a pas été établie. Les deux affichages ont donc le même code, avec une origine différente. Le code seul ne suffit pas à diagnostiquer l’échec. [Documentation des statuts gRPC](https://grpc.io/docs/guides/status-codes/)

## A0.3 — Comparaison avec les TP2 et TP3

| TP | Contrat et accès | Échange observé et signalement d’une erreur |
|---|---|---|
| TP2 — SOAP | WSDL et XSD livrés dans le projet. Le client Java est généré avec `wsimport` à partir de ces fichiers. | Enveloppes XML de requête et de réponse. Une faute métier déclarée apparaît dans le `Fault` SOAP, avec son détail. |
| TP3 — REST | Contrat documenté par les routes, les méthodes HTTP et les représentations JSON des API. | Méthode, URI, en-têtes et corps consultables dans le client HTTP. Un refus est signalé par le statut HTTP et, dans notre TP3, par un corps `application/problem+json`. |
| TP4 — gRPC | Contrat `.proto`. Dans cet essai, Postman obtient les descripteurs par réflexion. | Sur HTTP/2, les messages métier sont encodés en Protobuf. Postman les rend lisibles dans une vue JSON et affiche les métadonnées et le statut gRPC. En flux serveur, plusieurs réponses arrivent pendant un seul appel. |
