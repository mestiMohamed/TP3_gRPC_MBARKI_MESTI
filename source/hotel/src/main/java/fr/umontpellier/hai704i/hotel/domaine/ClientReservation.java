package fr.umontpellier.hai704i.hotel.domaine;

public record ClientReservation(String nom, String prenom) {

    public ClientReservation {
        if (nom == null || nom.isBlank() || prenom == null || prenom.isBlank()) {
            throw RefusReservation.invalide("Le nom et le prénom du client sont obligatoires.");
        }
        nom = nom.strip();
        prenom = prenom.strip();
    }
}
