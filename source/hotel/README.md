# Hôtel gRPC — A1 à A3

Depuis la racine du dépôt, dans PowerShell avec Java 17+ et Maven 3.9+ :

```powershell
mvn -f source/contrats/pom.xml clean install
mvn -f source/hotel/pom.xml clean verify
```

Le premier projet engendre les messages Java et `HotelServiceGrpc` depuis `source/contrats/src/main/protobuf/hotel.proto`. Le second dépend du JAR du contrat. Le métier et la persistance restent dans le projet hôtel. Le serveur utilise gRPC Java et Netty. Spring Boot configure notamment Spring Data JPA et H2.

## Lancement

Depuis `source/hotel`, lancer un processus par terminal.

```powershell
java -jar target/hotel-1.0.0-SNAPSHOT.jar
```

```powershell
java -jar target/hotel-1.0.0-SNAPSHOT.jar --hotel.id=saint-roch --hotel.nom="Hôtel Saint-Roch" --hotel.rue="rue de la République" --hotel.port=9102 --hotel.prix-double-centimes=14000
```

Pour simuler la latence des recherches sur un troisième hôtel, démarrer une troisième instance avec un autre identifiant, `--hotel.port=9103` et `--hotel.latence-ms=1500`. L'hôtel arrêté est un processus que l'on arrête ou que l'on laisse éteint. Arrêt dans chaque terminal avec Ctrl+C. Chaque instance conserve ses réservations dans `jdbc:h2:file:./donnees/<identifiant>`, relatif au dossier de lancement.

## Essai Postman

Connecter Postman en gRPC sur `localhost:9101` avec TLS désactivé et sélectionner la définition par réflexion. Pour les appels métier, ajouter les métadonnées `x-agence-id` et `x-agence-secret`. Les valeurs publiques de démonstration sont `agence-a` / `demo-agence-a`, `agence-b` / `demo-agence-b` et `agence-lecture` / `demo-lecture`. Pour montrer le refus d'une agence connue sans droit de réserver, utiliser cette dernière. Utiliser uniquement des identités et secrets factices.

Corps pour `RechercherOffres` :

```json
{"sejour":{"arrivee":"2027-01-10","depart":"2027-01-12","personnes":2}}
```

À données initiales, la chambre 7 vaut 21600 centimes avec `agence-a` et 25200 avec `agence-b` sur le premier hôtel. Ajouter `"prixMaximalCentimes":"0"` à la racine pour une réponse vide. Appeler `ConsulterOffre` avec `offreId` et le même `sejour`. Un identifiant inexistant donne `NOT_FOUND`. Pour la photo, envoyer `{"offreId":"7"}` à `RecupererPhoto`. Le client peut décoder en JPEG le champ `contenu` affiché en base64 par Postman.

Corps pour `Reserver` :

```json
{"offreId":"7","sejour":{"arrivee":"2027-01-10","depart":"2027-01-12","personnes":2},"nom":"Exemple","prenom":"Camille","cleRejeu":"a3-demo-01"}
```

Rejouer le corps à l'identique et relever la même référence et `rejeu = true`. Une nouvelle clé pour le même séjour donne `FAILED_PRECONDITION`. Avec la même clé et un autre nom, le résultat est `ALREADY_EXISTS`. Arrêter et relancer l'hôtel avec le même identifiant et depuis le même dossier puis rejouer. Pour répéter la démonstration sur une base neuve sans effacer l'ancienne, démarrer avec un nouvel identifiant.
