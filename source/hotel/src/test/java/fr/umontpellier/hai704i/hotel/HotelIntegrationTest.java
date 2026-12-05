package fr.umontpellier.hai704i.hotel;

import fr.umontpellier.hai704i.hotel.grpc.ServeurHotel.ServeurActif;
import hai704i.hotel.contrat.v1.*;
import io.grpc.ManagedChannel;
import io.grpc.Metadata;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import io.grpc.netty.shaded.io.grpc.netty.NettyChannelBuilder;
import io.grpc.reflection.v1.ServerReflectionGrpc;
import io.grpc.reflection.v1.ServerReflectionRequest;
import io.grpc.reflection.v1.ServerReflectionResponse;
import io.grpc.stub.MetadataUtils;
import io.grpc.stub.StreamObserver;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;

import javax.imageio.ImageIO;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

class HotelIntegrationTest {
    @TempDir Path temporaire;
    private static final Sejour SEJOUR = Sejour.newBuilder().setArrivee("2027-01-10")
            .setDepart("2027-01-12").setPersonnes(2).build();
    private static final RechercherOffresRequete RECHERCHE =
            RechercherOffresRequete.newBuilder().setSejour(SEJOUR).build();

    @Test
    void deuxServeursReflexionRechercheOffreEtPhoto() throws Exception {
        try (var premier = hotel("peyrou", 0, 12000); var autre = hotel("roch", 500, 14000);
             var a = new Client(premier); var b = new Client(autre)) {
            assertNotEquals(a.port, b.port);
            verifierReflexion(a);
            verifierReflexion(b);
            var atlas = a.stub("agence-a", "demo-agence-a");
            var zenith = a.stub("agence-b", "demo-agence-b");
            assertEquals(21600, atlas.rechercherOffres(RECHERCHE).getOffres(0).getPrixTotalCentimes());
            assertEquals(25200, zenith.rechercherOffres(RECHERCHE).getOffres(0).getPrixTotalCentimes());
            var offreRoch = b.stub("agence-a", "demo-agence-a").rechercherOffres(RECHERCHE).getOffres(0);
            assertEquals("roch", offreRoch.getHotel().getId());
            assertEquals(25200, offreRoch.getPrixTotalCentimes());
            assertEquals(0, atlas.rechercherOffres(RECHERCHE.toBuilder().setPrixMaximalCentimes(0).build())
                    .getOffresCount());
            statut(Status.Code.DEADLINE_EXCEEDED, () -> b.stub("agence-a", "demo-agence-a")
                    .withDeadlineAfter(25, TimeUnit.MILLISECONDS).rechercherOffres(RECHERCHE));
            var detail = ConsulterOffreRequete.newBuilder().setOffreId("7").setSejour(SEJOUR);
            assertEquals("7", atlas.consulterOffre(detail.build()).getOffre().getId());
            statut(Status.Code.NOT_FOUND, () -> atlas.consulterOffre(detail.setOffreId("absente").build()));
            var photo = atlas.recupererPhoto(RecupererPhotoRequete.newBuilder().setOffreId("7").build());
            assertEquals("image/jpeg", photo.getTypeMedia());
            var fichierPhoto = Files.write(temporaire.resolve("chambre.jpg"), photo.getContenu().toByteArray());
            assertNotNull(ImageIO.read(fichierPhoto.toFile()));
        }
    }

    @Test
    void authentificationRefusRejeuEtPersistance() throws Exception {
        var demande = reservation("cle-durable");
        String reference;
        try (var hotel = hotel("durable", 0, 12000); var client = new Client(hotel)) {
            var a = client.stub("agence-a", "demo-agence-a");
            statut(Status.Code.UNAUTHENTICATED, () -> client.stub(null, null).reserver(demande));
            statut(Status.Code.UNAUTHENTICATED, () -> client.stub("agence-a", "incorrect").reserver(demande));
            statut(Status.Code.UNAUTHENTICATED, () -> client.stub("inconnue", "incorrect").reserver(demande));
            statut(Status.Code.PERMISSION_DENIED, () -> client.stub("agence-lecture", "demo-lecture").reserver(demande));
            statut(Status.Code.INVALID_ARGUMENT, () -> a.reserver(demande.toBuilder()
                    .setSejour(SEJOUR.toBuilder().setDepart("2027-01-09")).build()));
            statut(Status.Code.NOT_FOUND, () -> a.reserver(demande.toBuilder().setOffreId("absente").build()));
            assertEquals(0, lignes(hotel));
            var premiere = a.reserver(demande);
            reference = premiere.getReference();
            assertFalse(reference.isBlank());
            assertFalse(premiere.getRejeu());
            var rejeu = a.reserver(demande);
            assertEquals(reference, rejeu.getReference());
            assertTrue(rejeu.getRejeu());
            statut(Status.Code.ALREADY_EXISTS, () -> a.reserver(demande.toBuilder().setNom("Autre").build()));
            statut(Status.Code.FAILED_PRECONDITION, () -> a.reserver(reservation("autre-cle")));
            assertEquals(0, a.rechercherOffres(RECHERCHE).getOffresCount());
            assertEquals(1, lignes(hotel));
        }
        try (var hotel = hotel("durable", 0, 12000); var client = new Client(hotel)) {
            var a = client.stub("agence-a", "demo-agence-a");
            var apres = a.reserver(demande);
            assertEquals(reference, apres.getReference());
            assertTrue(apres.getRejeu());
            assertEquals(1, lignes(hotel));
            var adjacent = demande.toBuilder().setCleRejeu("sejour-adjacent").setSejour(
                    SEJOUR.toBuilder().setArrivee("2027-01-12").setDepart("2027-01-13")).build();
            assertFalse(a.reserver(adjacent).getRejeu());
            assertEquals(2, lignes(hotel));
        }
    }

    private ConfigurableApplicationContext hotel(String id, long attente, long prixDouble) {
        String base = temporaire.resolve(id).toAbsolutePath().toString().replace('\\', '/');
        return new SpringApplicationBuilder(HotelApplication.class).registerShutdownHook(false).run(
                "--hotel.port=0", "--hotel.id=" + id, "--hotel.nom=Hôtel " + id,
                "--hotel.latence-ms=" + attente, "--hotel.prix-double-centimes=" + prixDouble,
                "--spring.datasource.url=jdbc:h2:file:" + base,
                "--spring.main.banner-mode=off", "--logging.level.root=warn");
    }

    private static int lignes(ConfigurableApplicationContext hotel) throws Exception {
        try (var connexion = hotel.getBean(javax.sql.DataSource.class).getConnection();
             var instruction = connexion.createStatement();
             var resultat = instruction.executeQuery("select count(*) from reservations")) {
            assertTrue(resultat.next());
            return resultat.getInt(1);
        }
    }

    private static ReserverRequete reservation(String cle) {
        return ReserverRequete.newBuilder().setOffreId("7").setSejour(SEJOUR)
                .setNom("Exemple").setPrenom("Camille").setCleRejeu(cle).build();
    }

    private static void statut(Status.Code code, org.junit.jupiter.api.function.Executable action) {
        assertEquals(code, assertThrows(StatusRuntimeException.class, action).getStatus().getCode());
    }

    private static void verifierReflexion(Client client) throws Exception {
        var retour = new CompletableFuture<ServerReflectionResponse>();
        var requetes = ServerReflectionGrpc.newStub(client.canal).withDeadlineAfter(20, TimeUnit.SECONDS)
                .serverReflectionInfo(new StreamObserver<>() {
                    public void onNext(ServerReflectionResponse valeur) { retour.complete(valeur); }
                    public void onError(Throwable erreur) { retour.completeExceptionally(erreur); }
                    public void onCompleted() {}
                });
        requetes.onNext(ServerReflectionRequest.newBuilder().setListServices("").build());
        requetes.onCompleted();
        assertTrue(retour.get(20, TimeUnit.SECONDS).getListServicesResponse().getServiceList().stream()
                .anyMatch(service -> service.getName().equals(HotelServiceGrpc.SERVICE_NAME)));
    }

    private static class Client implements AutoCloseable {
        private final int port;
        private final ManagedChannel canal;

        Client(ConfigurableApplicationContext hotel) {
            port = hotel.getBean(ServeurActif.class).serveur().getPort();
            canal = NettyChannelBuilder.forAddress("127.0.0.1", port).usePlaintext().build();
        }

        HotelServiceGrpc.HotelServiceBlockingStub stub(String id, String secret) {
            var entetes = new Metadata();
            if (id != null) {
                entetes.put(Metadata.Key.of("x-agence-id", Metadata.ASCII_STRING_MARSHALLER), id);
            }
            if (secret != null) {
                entetes.put(Metadata.Key.of("x-agence-secret", Metadata.ASCII_STRING_MARSHALLER), secret);
            }
            return HotelServiceGrpc.newBlockingStub(canal).withInterceptors(
                    MetadataUtils.newAttachHeadersInterceptor(entetes)).withDeadlineAfter(20, TimeUnit.SECONDS);
        }

        @Override public void close() throws InterruptedException {
            canal.shutdownNow().awaitTermination(3, TimeUnit.SECONDS);
        }
    }
}
