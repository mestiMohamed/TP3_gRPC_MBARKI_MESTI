# A7 — Préparation de l'expérience

Le contrat compilé avant A7 reste la référence pour construire l'agence de Mohamed. Conserver un artefact exécutable de cette agence qui embarque ou charge bien les anciennes classes Protobuf. Noter le commit du contrat utilisé et les commandes de démarrage.

Empreinte SHA-256 du contrat testé avant A7 : `90865148C1FFE703D9DE7D44A1379C4453499EF495DE858FBD66FC85C7F61BA0`.

Modification proposée lorsque cet artefact est disponible : ajouter `bool petit_dejeuner_inclus = 6;` à `Offre`, renseigner `true` sur une offre de démonstration côté hôtel, puis reconstruire seulement le contrat et l'hôtel. Interroger le nouvel hôtel avec l'agence déjà construite. Relever l'offre côté nouvel hôtel, le résultat obtenu côté agence et la commande ou le nom du JAR de l'agence utilisée. L'ancienne agence doit lire les champs connus. Elle ne dispose d'aucun accesseur pour le nouveau champ.

`EvolutionContratTest` construit trois variantes en mémoire et les lit avec la classe `Offre` initiale. Il vérifie l'ajout du champ 6, le passage du numéro du prix de 5 à 15 et le passage du prix d'un entier à une chaîne. Les deux modifications incompatibles peuvent laisser le client lire un prix à zéro sans exception. L'essai avec l'agence réelle reste un relevé distinct.

Les trois tests automatisés passent avec la classe engendrée du contrat initial. Dans le cas compatible, l'ancien lecteur voit toujours 21 600 centimes. Le champ 6 reste dans ses champs inconnus et réapparaît si le message est relu avec le descripteur étendu. Les deux autres variantes ont produit un prix lu à zéro sans exception.

Pour les prochaines évolutions, conserver les numéros et les types publiés, introduire les nouvelles données à des numéros libres et réserver les anciens noms et numéros lors d'un retrait.
