package fr.umontpellier.hai704i.hotel.configuration;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("hotel")
public record ReglagesHotel(String id, String nom, String pays, String ville, String rue, String numero,
                            int etoiles, int port, long latenceMs, List<Chambre> chambres,
                            List<Partenaire> partenaires) {
    public ReglagesHotel {
        id = texte(id);
        nom = texte(nom);
        pays = texte(pays);
        ville = texte(ville);
        rue = texte(rue);
        numero = texte(numero);
        if (etoiles < 1 || etoiles > 5 || port < 0 || port > 65535 || latenceMs < 0) {
            throw new IllegalArgumentException("Étoiles, port ou latence hôtel invalides.");
        }
        chambres = List.copyOf(chambres);
        partenaires = List.copyOf(partenaires);
        if (chambres.isEmpty() || new HashSet<>(chambres.stream().map(Chambre::id).toList()).size() != chambres.size()
                || new HashSet<>(partenaires.stream().map(Partenaire::id).toList()).size() != partenaires.size()) {
            throw new IllegalArgumentException("Catalogue vide, chambre ou partenaire en double.");
        }
    }

    public record Chambre(String id, String type, int lits, long prixBaseCentimes) {
        public Chambre {
            id = texte(id);
            type = texte(type);
            if (lits < 1 || prixBaseCentimes < 0) {
                throw new IllegalArgumentException("Nombre de lits ou prix invalide.");
            }
        }
    }

    public record Partenaire(String id, String secret, BigDecimal taux, boolean reservationAutorisee) {
        public Partenaire {
            id = texte(id);
            secret = texte(secret);
            if (Objects.requireNonNull(taux).signum() < 0) {
                throw new IllegalArgumentException("Taux partenaire négatif.");
            }
        }
    }

    private static String texte(String valeur) {
        if (valeur == null || valeur.isBlank()) {
            throw new IllegalArgumentException("Configuration hôtel incomplète.");
        }
        return valeur;
    }
}
