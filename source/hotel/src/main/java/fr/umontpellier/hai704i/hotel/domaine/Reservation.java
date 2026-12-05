package fr.umontpellier.hai704i.hotel.domaine;

import java.math.BigDecimal;

public record Reservation(String reference, String agence, String offreId, PeriodeSejour periode,
                          int personnes, ClientReservation client, BigDecimal prixTotal,
                          Statut statut, long version) {

    public enum Statut { CONFIRMEE, ANNULEE }

    public Reservation modifier(ClientReservation nouveauClient, int nouveauNombre) {
        if (client.equals(nouveauClient) && personnes == nouveauNombre) {
            return this;
        }
        return new Reservation(reference, agence, offreId, periode, nouveauNombre, nouveauClient,
                prixTotal, statut, version + 1);
    }

    public Reservation annuler() {
        if (statut == Statut.ANNULEE) {
            return this;
        }
        return new Reservation(reference, agence, offreId, periode, personnes, client,
                prixTotal, Statut.ANNULEE, version + 1);
    }
}
