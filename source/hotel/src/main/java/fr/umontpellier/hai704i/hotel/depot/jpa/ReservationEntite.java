package fr.umontpellier.hai704i.hotel.depot.jpa;

import fr.umontpellier.hai704i.hotel.depot.DepotReservations;
import fr.umontpellier.hai704i.hotel.domaine.ClientReservation;
import fr.umontpellier.hai704i.hotel.domaine.DemandeReservation;
import fr.umontpellier.hai704i.hotel.domaine.PeriodeSejour;
import fr.umontpellier.hai704i.hotel.domaine.Reservation;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "reservations",
        uniqueConstraints = @UniqueConstraint(name = "uk_reservation_agence_cle",
                columnNames = {"agence", "cle_idempotence"}),
        indexes = @Index(name = "idx_reservation_offre", columnList = "offre_id"))
public class ReservationEntite {

    @Id
    @Column(length = 64)
    private String reference;

    @Column(nullable = false)
    private String agence;

    @Column(name = "cle_idempotence", nullable = false, length = 8192)
    private String cleIdempotence;

    @Column(name = "offre_id", nullable = false)
    private String offreId;

    @Column(nullable = false)
    private LocalDate arrivee;

    @Column(nullable = false)
    private LocalDate depart;

    @Column(nullable = false)
    private int personnes;

    @Lob
    @Column(nullable = false)
    private String nomClient;

    @Lob
    @Column(nullable = false)
    private String prenomClient;

    @Column(nullable = false)
    private int personnesInitiales;

    @Lob
    @Column(nullable = false)
    private String nomClientInitial;

    @Lob
    @Column(nullable = false)
    private String prenomClientInitial;

    @Column(nullable = false, precision = 24, scale = 2)
    private BigDecimal prixTotal;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Reservation.Statut statut;

    @Column(nullable = false)
    private long revision;

    protected ReservationEntite() {
    }

    ReservationEntite(Reservation reservation, String cle, DemandeReservation demande) {
        reference = reservation.reference();
        agence = reservation.agence();
        cleIdempotence = cle;
        offreId = reservation.offreId();
        arrivee = reservation.periode().arrivee();
        depart = reservation.periode().depart();
        prixTotal = reservation.prixTotal();

        personnesInitiales = demande.personnes();
        nomClientInitial = demande.client().nom();
        prenomClientInitial = demande.client().prenom();
        modifierDepuis(reservation);
    }

    void modifierDepuis(Reservation reservation) {
        personnes = reservation.personnes();
        nomClient = reservation.client().nom();
        prenomClient = reservation.client().prenom();
        statut = reservation.statut();
        revision = reservation.version();
    }

    Reservation versDomaine() {
        return new Reservation(reference, agence, offreId, new PeriodeSejour(arrivee, depart),
                personnes, new ClientReservation(nomClient, prenomClient), prixTotal, statut, revision);
    }

    DepotReservations.Rejeu versRejeu() {
        var demande = new DemandeReservation(offreId, new PeriodeSejour(arrivee, depart),
                personnesInitiales, new ClientReservation(nomClientInitial, prenomClientInitial));
        return new DepotReservations.Rejeu(reference, demande);
    }
}
