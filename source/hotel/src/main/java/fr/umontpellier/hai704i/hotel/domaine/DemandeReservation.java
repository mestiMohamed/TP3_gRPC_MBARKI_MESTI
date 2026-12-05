package fr.umontpellier.hai704i.hotel.domaine;

public record DemandeReservation(String offreId, PeriodeSejour periode, int personnes, ClientReservation client) {

    public DemandeReservation {
        if (offreId == null || offreId.isBlank() || periode == null || personnes < 1 || client == null) {
            throw RefusReservation.invalide("L'offre, la période, un nombre positif de personnes et le client sont requis.");
        }
    }
}
