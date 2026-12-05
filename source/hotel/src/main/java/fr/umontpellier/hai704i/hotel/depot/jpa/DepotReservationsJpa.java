package fr.umontpellier.hai704i.hotel.depot.jpa;

import fr.umontpellier.hai704i.hotel.depot.DepotReservations;
import fr.umontpellier.hai704i.hotel.domaine.DemandeReservation;
import fr.umontpellier.hai704i.hotel.domaine.Reservation;
import jakarta.persistence.EntityManager;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Repository
@Profile("!memoire")
@Transactional(readOnly = true)
public class DepotReservationsJpa implements DepotReservations {

    private final ReservationsJpa reservations;
    private final EntityManager entites;

    public DepotReservationsJpa(ReservationsJpa reservations, EntityManager entites) {
        this.reservations = reservations;
        this.entites = entites;
    }

    @Override
    public Optional<Reservation> trouver(String reference) {
        return reservations.findById(reference).map(ReservationEntite::versDomaine);
    }

    @Override
    public Optional<Rejeu> trouverRejeu(String agence, String cle) {
        return reservations.findByAgenceAndCleIdempotence(agence, cle).map(ReservationEntite::versRejeu);
    }

    @Override
    public List<Reservation> parOffre(String offreId) {
        return reservations.findByOffreId(offreId).stream().map(ReservationEntite::versDomaine).toList();
    }

    @Override
    @Transactional
    public void ajouter(Reservation reservation, String cle, DemandeReservation demande) {
        entites.persist(new ReservationEntite(reservation, cle, demande));
    }

    @Override
    @Transactional
    public void mettreAJour(Reservation reservation) {
        var entite = reservations.findById(reservation.reference()).orElseThrow();
        entite.modifierDepuis(reservation);
    }
}
