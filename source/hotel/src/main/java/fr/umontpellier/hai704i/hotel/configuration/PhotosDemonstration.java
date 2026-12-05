package fr.umontpellier.hai704i.hotel.configuration;

import org.springframework.stereotype.Component;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;

@Component
public final class PhotosDemonstration {

    private final Photo simple = dessinerChambre(1);
    private final Photo doubleLit = dessinerChambre(2);

    public Photo pourCapacite(int capacite) {
        return capacite == 1 ? simple : doubleLit;
    }

    private static Photo dessinerChambre(int oreillers) {
        BufferedImage image = new BufferedImage(640, 360, BufferedImage.TYPE_INT_RGB);
        Graphics2D dessin = image.createGraphics();
        try {
            rectangle(dessin, new Color(0xece1d1), 0, 0, 640, 280);
            rectangle(dessin, new Color(0xb99b7b), 0, 280, 640, 80);
            rectangle(dessin, Color.WHITE, 415, 38, 160, 124);
            rectangle(dessin, new Color(0xb5d5e2), 422, 45, 146, 110);
            rectangle(dessin, new Color(0x86aa79), 422, 116, 146, 39);
            int largeurLit = oreillers == 1 ? 190 : 310;
            rectangle(dessin, new Color(0x684c3e), 90, 105, largeurLit, 195);
            rectangle(dessin, new Color(0xf7f2ec), 100, 146, largeurLit - 20, 120);
            rectangle(dessin, new Color(0x3f7180), 100, 195, largeurLit - 20, 71);
            for (int i = 0; i < oreillers; i++) {
                rectangle(dessin, Color.WHITE, 122 + i * 136, 157, 111, 29);
            }
        } finally {
            dessin.dispose();
        }

        try (ByteArrayOutputStream sortie = new ByteArrayOutputStream()) {
            if (!ImageIO.write(image, "jpeg", sortie)) {
                throw new IllegalStateException("Encodeur JPEG indisponible");
            }
            return new Photo(sortie.toByteArray(), "image/jpeg");
        } catch (IOException e) {
            throw new UncheckedIOException("Impossible de préparer l'image de démonstration", e);
        }
    }

    private static void rectangle(Graphics2D dessin, Color couleur, int x, int y,
                                  int largeur, int hauteur) {
        dessin.setColor(couleur);
        dessin.fillRect(x, y, largeur, hauteur);
    }

    public record Photo(byte[] octets, String typeMedia) {
    }
}
