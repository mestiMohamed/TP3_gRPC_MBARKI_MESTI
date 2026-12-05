package fr.umontpellier.hai704i.hotel.domaine;

public final class RefusReservation extends RuntimeException {

    public enum Motif {
        DEMANDE_INVALIDE, OFFRE_INCONNUE, OFFRE_DEJA_PRISE, CLE_REUTILISEE,
        RESERVATION_INCONNUE, ACCES_REFUSE, RESERVATION_ANNULEE, VERSION_PERIMEE
    }

    private final Motif motif;

    public RefusReservation(Motif motif, String message) {
        super(message);
        this.motif = motif;
    }

    public Motif motif() {
        return motif;
    }

    public static RefusReservation invalide(String detail) {
        return new RefusReservation(Motif.DEMANDE_INVALIDE, detail);
    }
}
