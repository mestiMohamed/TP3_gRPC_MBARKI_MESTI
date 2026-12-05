package fr.umontpellier.hai704i.hotel.grpc;

import fr.umontpellier.hai704i.hotel.configuration.ReglagesHotel;
import fr.umontpellier.hai704i.hotel.configuration.ReglagesHotel.Partenaire;
import io.grpc.Context;
import io.grpc.Contexts;
import io.grpc.Metadata;
import io.grpc.ServerCall;
import io.grpc.ServerCallHandler;
import io.grpc.ServerInterceptor;
import io.grpc.Status;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

@Component
public final class IdentiteAgence implements ServerInterceptor {
    static final Metadata.Key<String> ID = Metadata.Key.of("x-agence-id", Metadata.ASCII_STRING_MARSHALLER);
    static final Metadata.Key<String> SECRET = Metadata.Key.of("x-agence-secret", Metadata.ASCII_STRING_MARSHALLER);
    static final Context.Key<Partenaire> PARTENAIRE = Context.key("partenaire");
    private final Map<String, Partenaire> partenaires;

    public IdentiteAgence(ReglagesHotel reglages) {
        partenaires = reglages.partenaires().stream().collect(Collectors.toUnmodifiableMap(
                Partenaire::id, Function.identity()));
    }

    @Override
    public <Q, R> ServerCall.Listener<Q> interceptCall(ServerCall<Q, R> appel, Metadata entetes,
                                                        ServerCallHandler<Q, R> suivant) {
        String id = entetes.get(ID);
        String secret = entetes.get(SECRET);
        Partenaire agence = id == null ? null : partenaires.get(id);
        if (agence == null || secret == null || !MessageDigest.isEqual(
                agence.secret().getBytes(StandardCharsets.UTF_8), secret.getBytes(StandardCharsets.UTF_8))) {
            appel.close(Status.UNAUTHENTICATED.withDescription("Identité ou secret partenaire invalide."),
                    new Metadata());
            return new ServerCall.Listener<>() {};
        }
        return Contexts.interceptCall(Context.current().withValue(PARTENAIRE, agence), appel, entetes, suivant);
    }
}
