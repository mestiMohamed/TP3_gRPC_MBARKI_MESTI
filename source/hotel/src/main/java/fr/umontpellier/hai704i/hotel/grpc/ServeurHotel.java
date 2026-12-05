package fr.umontpellier.hai704i.hotel.grpc;

import fr.umontpellier.hai704i.hotel.configuration.ReglagesHotel;
import io.grpc.Server;
import io.grpc.ServerInterceptors;
import io.grpc.netty.shaded.io.grpc.netty.NettyServerBuilder;
import io.grpc.protobuf.services.ProtoReflectionServiceV1;
import java.io.IOException;
import java.util.concurrent.TimeUnit;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ServeurHotel {
    @Bean(destroyMethod = "fermer")
    ServeurActif demarrer(ReglagesHotel reglages, HotelGrpc service, IdentiteAgence filtre) throws IOException {
        Server serveur = NettyServerBuilder.forPort(reglages.port())
                .addService(ServerInterceptors.intercept(service, filtre))
                .addService(ProtoReflectionServiceV1.newInstance())
                .build().start();
        return new ServeurActif(serveur);
    }

    public record ServeurActif(Server serveur) {
        public void fermer() {
            serveur.shutdown();
            try {
                if (!serveur.awaitTermination(3, TimeUnit.SECONDS)) {
                    serveur.shutdownNow();
                }
            } catch (InterruptedException erreur) {
                serveur.shutdownNow();
                Thread.currentThread().interrupt();
            }
        }
    }
}
