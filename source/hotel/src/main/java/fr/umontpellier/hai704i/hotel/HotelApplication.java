package fr.umontpellier.hai704i.hotel;

import fr.umontpellier.hai704i.hotel.configuration.ReglagesHotel;
import fr.umontpellier.hai704i.hotel.grpc.ServeurHotel.ServeurActif;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(ReglagesHotel.class)
public class HotelApplication {
    public static void main(String[] args) throws InterruptedException {
        try (var contexte = SpringApplication.run(HotelApplication.class, args)) {
            contexte.getBean(ServeurActif.class).serveur().awaitTermination();
        }
    }
}
