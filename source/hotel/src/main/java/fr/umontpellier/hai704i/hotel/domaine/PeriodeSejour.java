package fr.umontpellier.hai704i.hotel.domaine;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

public record PeriodeSejour(LocalDate arrivee, LocalDate depart) {

    public PeriodeSejour {
        if (arrivee == null || depart == null || !arrivee.isBefore(depart)) {
            throw RefusReservation.invalide("Le séjour exige une arrivée et un départ après l'arrivée.");
        }
    }

    public long nuits() {
        return ChronoUnit.DAYS.between(arrivee, depart);
    }

    public boolean chevauche(PeriodeSejour autre) {
        return arrivee.isBefore(autre.depart()) && autre.arrivee().isBefore(depart);
    }
}
