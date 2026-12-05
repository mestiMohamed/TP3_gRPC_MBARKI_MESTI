package fr.umontpellier.hai704i.hotel.grpc;

import com.google.protobuf.ByteString;
import fr.umontpellier.hai704i.hotel.configuration.PhotosDemonstration;
import fr.umontpellier.hai704i.hotel.configuration.ReglagesHotel;
import fr.umontpellier.hai704i.hotel.domaine.ClientReservation;
import fr.umontpellier.hai704i.hotel.domaine.DemandeReservation;
import fr.umontpellier.hai704i.hotel.domaine.PeriodeSejour;
import fr.umontpellier.hai704i.hotel.domaine.RefusReservation;
import fr.umontpellier.hai704i.hotel.service.ServiceHotel;
import fr.umontpellier.hai704i.hotel.service.ServiceHotel.OffreTarifee;
import hai704i.hotel.contrat.v1.*;
import io.grpc.Context;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import io.grpc.stub.StreamObserver;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.function.Supplier;
import java.util.regex.Pattern;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public final class HotelGrpc extends HotelServiceGrpc.HotelServiceImplBase {
    private static final Logger JOURNAL = LoggerFactory.getLogger(HotelGrpc.class);
    private static final Pattern DATE_CIVILE = Pattern.compile("[0-9]{4}-[0-9]{2}-[0-9]{2}");
    private final ReglagesHotel reglages;
    private final ServiceHotel service;
    private final PhotosDemonstration photos;
    private final Hotel hotel;

    public HotelGrpc(ReglagesHotel reglages, ServiceHotel service, PhotosDemonstration photos) {
        this.reglages = reglages;
        this.service = service;
        this.photos = photos;
        hotel = Hotel.newBuilder().setId(reglages.id()).setNom(reglages.nom()).setEtoiles(reglages.etoiles())
                .setAdresse(Adresse.newBuilder().setPays(reglages.pays()).setVille(reglages.ville())
                        .setRue(reglages.rue()).setNumero(reglages.numero())).build();
    }

    @Override
    public void rechercherOffres(RechercherOffresRequete requete, StreamObserver<RechercherOffresReponse> reponse) {
        repondre(reponse, () -> {
            attendreSimulation();
            var offres = service.rechercher(IdentiteAgence.PARTENAIRE.get(),
                    periode(requete.hasSejour(), requete.getSejour()), requete.getSejour().getPersonnes(),
                    requete.hasPrixMaximalCentimes() ? requete.getPrixMaximalCentimes() : null);
            return RechercherOffresReponse.newBuilder().addAllOffres(offres.stream().map(this::offre).toList())
                    .build();
        });
    }

    @Override
    public void consulterOffre(ConsulterOffreRequete requete, StreamObserver<ConsulterOffreReponse> reponse) {
        repondre(reponse, () -> ConsulterOffreReponse.newBuilder().setOffre(offre(service.consulter(
                IdentiteAgence.PARTENAIRE.get(), requete.getOffreId(),
                periode(requete.hasSejour(), requete.getSejour()), requete.getSejour().getPersonnes())))
                .build());
    }

    @Override
    public void recupererPhoto(RecupererPhotoRequete requete, StreamObserver<RecupererPhotoReponse> reponse) {
        repondre(reponse, () -> {
            var photo = photos.pourCapacite(service.chambre(requete.getOffreId()).lits());
            return RecupererPhotoReponse.newBuilder().setContenu(ByteString.copyFrom(photo.octets()))
                    .setTypeMedia(photo.typeMedia()).build();
        });
    }

    @Override
    public void reserver(ReserverRequete requete, StreamObserver<ReserverReponse> reponse) {
        repondre(reponse, () -> {
            var agence = IdentiteAgence.PARTENAIRE.get();
            if (!agence.reservationAutorisee()) {
                throw Status.PERMISSION_DENIED.withDescription("Partenaire habilité à la consultation uniquement.")
                        .asRuntimeException();
            }
            var demande = new DemandeReservation(requete.getOffreId(),
                    periode(requete.hasSejour(), requete.getSejour()), requete.getSejour().getPersonnes(),
                    new ClientReservation(requete.getNom(), requete.getPrenom()));
            var creation = service.reserver(agence, requete.getCleRejeu(), demande);
            return ReserverReponse.newBuilder().setReference(creation.reference()).setRejeu(creation.rejeu()).build();
        });
    }

    private Offre offre(OffreTarifee offre) {
        var chambre = offre.chambre();
        return Offre.newBuilder().setId(chambre.id()).setHotel(hotel).setTypeChambre(chambre.type())
                .setNombreLits(chambre.lits()).setPrixTotalCentimes(offre.prixTotalCentimes()).build();
    }

    private static PeriodeSejour periode(boolean presente, Sejour sejour) {
        if (!presente || !DATE_CIVILE.matcher(sejour.getArrivee()).matches()
                || !DATE_CIVILE.matcher(sejour.getDepart()).matches()) {
            throw RefusReservation.invalide("Séjour requis avec deux dates au format AAAA-MM-JJ.");
        }
        try {
            return new PeriodeSejour(LocalDate.parse(sejour.getArrivee()), LocalDate.parse(sejour.getDepart()));
        } catch (DateTimeParseException erreur) {
            throw RefusReservation.invalide("Date civile invalide.");
        }
    }

    private void attendreSimulation() {
        long debut = System.nanoTime();
        long reste = reglages.latenceMs();
        while (reste > 0) {
            if (Context.current().isCancelled()) {
                throw Status.CANCELLED.asRuntimeException();
            }
            long intervalle = Math.min(reste, 50);
            try {
                Thread.sleep(intervalle);
            } catch (InterruptedException erreur) {
                Thread.currentThread().interrupt();
                throw Status.CANCELLED.asRuntimeException();
            }
            reste = reglages.latenceMs() - TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - debut);
        }
    }

    private static <T> void repondre(StreamObserver<T> observateur, Supplier<T> action) {
        T resultat;
        try {
            resultat = action.get();
        } catch (RefusReservation refus) {
            Status statut = switch (refus.motif()) {
                case DEMANDE_INVALIDE -> Status.INVALID_ARGUMENT;
                case OFFRE_INCONNUE -> Status.NOT_FOUND;
                case OFFRE_DEJA_PRISE -> Status.FAILED_PRECONDITION;
                case CLE_REUTILISEE -> Status.ALREADY_EXISTS;
                default -> Status.INTERNAL;
            };
            observateur.onError(statut.withDescription(refus.getMessage()).asRuntimeException());
            return;
        } catch (StatusRuntimeException refus) {
            observateur.onError(refus);
            return;
        } catch (RuntimeException erreur) {
            JOURNAL.error("Échec du traitement hôtel", erreur);
            observateur.onError(Status.INTERNAL.withDescription("Échec interne de l'hôtel.").asRuntimeException());
            return;
        }
        observateur.onNext(resultat);
        observateur.onCompleted();
    }
}
