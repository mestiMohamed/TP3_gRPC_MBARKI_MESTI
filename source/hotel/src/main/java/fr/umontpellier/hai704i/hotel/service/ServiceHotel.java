package fr.umontpellier.hai704i.hotel.service;

import fr.umontpellier.hai704i.hotel.configuration.ReglagesHotel;
import fr.umontpellier.hai704i.hotel.configuration.ReglagesHotel.Chambre;
import fr.umontpellier.hai704i.hotel.configuration.ReglagesHotel.Partenaire;
import fr.umontpellier.hai704i.hotel.depot.DepotReservations;
import fr.umontpellier.hai704i.hotel.domaine.DemandeReservation;
import fr.umontpellier.hai704i.hotel.domaine.PeriodeSejour;
import fr.umontpellier.hai704i.hotel.domaine.RefusReservation;
import fr.umontpellier.hai704i.hotel.domaine.Reservation;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;

import static fr.umontpellier.hai704i.hotel.domaine.RefusReservation.Motif.*;

@Service
public class ServiceHotel {
    private final ReglagesHotel reglages;
    private final DepotReservations depot;

    public ServiceHotel(ReglagesHotel reglages, DepotReservations depot) {
        this.reglages = reglages;
        this.depot = depot;
    }

    public synchronized List<OffreTarifee> rechercher(Partenaire agence, PeriodeSejour periode, int personnes,
                                                     Long plafondCentimes) {
        if (personnes < 1 || plafondCentimes != null && plafondCentimes < 0) {
            throw RefusReservation.invalide("Nombre de personnes ou prix maximal invalide.");
        }
        return reglages.chambres().stream()
                .filter(chambre -> chambre.lits() >= personnes && disponible(chambre, periode))
                .map(chambre -> tarifer(agence, chambre, periode))
                .filter(offre -> plafondCentimes == null || offre.prixTotalCentimes() <= plafondCentimes)
                .toList();
    }

    public OffreTarifee consulter(Partenaire agence, String id, PeriodeSejour periode, int personnes) {
        Chambre chambre = chambre(id);
        validerCapacite(chambre, personnes);
        return tarifer(agence, chambre, periode);
    }

    public Chambre chambre(String id) {
        if (id == null || id.isBlank()) {
            throw RefusReservation.invalide("Identifiant d'offre obligatoire.");
        }
        return reglages.chambres().stream().filter(chambre -> chambre.id().equals(id)).findFirst()
                .orElseThrow(() -> new RefusReservation(OFFRE_INCONNUE, "Offre inconnue."));
    }

    public synchronized Creation reserver(Partenaire agence, String cle, DemandeReservation demande) {
        if (cle == null || cle.isBlank() || cle.length() > 200) {
            throw RefusReservation.invalide("La clé de rejeu doit contenir de 1 à 200 caractères.");
        }
        var rejeu = depot.trouverRejeu(agence.id(), cle);
        if (rejeu.isPresent()) {
            var premiere = rejeu.get();
            if (!premiere.demandeInitiale().equals(demande)) {
                throw new RefusReservation(CLE_REUTILISEE, "Cette clé désigne déjà une autre demande.");
            }
            return new Creation(premiere.reference(), true);
        }
        Chambre chambre = chambre(demande.offreId());
        validerCapacite(chambre, demande.personnes());
        if (!disponible(chambre, demande.periode())) {
            throw new RefusReservation(OFFRE_DEJA_PRISE, "Chambre déjà prise pour ces dates.");
        }
        long montant = tarifer(agence, chambre, demande.periode()).prixTotalCentimes();
        var reservation = new Reservation("R-" + UUID.randomUUID(), agence.id(), chambre.id(),
                demande.periode(), demande.personnes(), demande.client(), BigDecimal.valueOf(montant, 2),
                Reservation.Statut.CONFIRMEE, 1);
        depot.ajouter(reservation, cle, demande);
        return new Creation(reservation.reference(), false);
    }

    private boolean disponible(Chambre chambre, PeriodeSejour periode) {
        return depot.parOffre(chambre.id()).stream()
                .noneMatch(r -> r.statut() == Reservation.Statut.CONFIRMEE && r.periode().chevauche(periode));
    }

    private static void validerCapacite(Chambre chambre, int personnes) {
        if (personnes < 1 || personnes > chambre.lits()) {
            throw RefusReservation.invalide("Nombre de personnes incompatible avec la chambre.");
        }
    }

    private static OffreTarifee tarifer(Partenaire agence, Chambre chambre, PeriodeSejour periode) {
        long montant = BigDecimal.valueOf(chambre.prixBaseCentimes())
                .multiply(BigDecimal.valueOf(periode.nuits()))
                .multiply(agence.taux())
                .setScale(0, RoundingMode.HALF_UP).longValueExact();
        return new OffreTarifee(chambre, montant);
    }

    public record OffreTarifee(Chambre chambre, long prixTotalCentimes) {}
    public record Creation(String reference, boolean rejeu) {}
}
