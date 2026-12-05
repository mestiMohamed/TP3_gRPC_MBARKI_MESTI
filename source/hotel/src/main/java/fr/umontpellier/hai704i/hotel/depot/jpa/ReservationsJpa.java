package fr.umontpellier.hai704i.hotel.depot.jpa;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

interface ReservationsJpa extends JpaRepository<ReservationEntite, String> {

    Optional<ReservationEntite> findByAgenceAndCleIdempotence(String agence, String cle);

    List<ReservationEntite> findByOffreId(String offreId);
}
