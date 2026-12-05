package fr.umontpellier.hai704i.hotel.depot;

import fr.umontpellier.hai704i.hotel.domaine.DemandeReservation;
import fr.umontpellier.hai704i.hotel.domaine.Reservation;

import java.util.List;
import java.util.Optional;

public interface DepotReservations {

    Optional<Reservation> trouver(String reference);

    Optional<Rejeu> trouverRejeu(String agence, String cle);

    List<Reservation> parOffre(String offreId);

    void ajouter(Reservation reservation, String cle, DemandeReservation demande);

    void mettreAJour(Reservation reservation);

    record Rejeu(String reference, DemandeReservation demandeInitiale) {
    }
}
