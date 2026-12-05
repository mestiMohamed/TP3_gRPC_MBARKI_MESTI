package fr.umontpellier.hai704i.hotel;

import com.google.protobuf.DescriptorProtos.FieldDescriptorProto;
import com.google.protobuf.Descriptors;
import com.google.protobuf.DynamicMessage;
import hai704i.hotel.contrat.v1.Offre;
import org.junit.jupiter.api.Test;

import static com.google.protobuf.DescriptorProtos.FieldDescriptorProto.Type.*;
import static org.junit.jupiter.api.Assertions.*;

class EvolutionContratTest {
    private static final long PRIX = 21600;

    @Test
    void ajoutConserveLePrixEtResteInconnuDuLecteurAncien() throws Exception {
        var nouveau = variante(5, TYPE_INT64, true);
        var offre = DynamicMessage.newBuilder(nouveau)
                .setField(nouveau.findFieldByName("id"), "7")
                .setField(nouveau.findFieldByName("prix_total_centimes"), PRIX)
                .setField(nouveau.findFieldByName("petit_dejeuner_inclus"), true).build();

        Offre ancienne = Offre.parseFrom(offre.toByteArray());
        assertEquals("7", ancienne.getId());
        assertEquals(PRIX, ancienne.getPrixTotalCentimes());
        assertNull(ancienne.getDescriptorForType().findFieldByName("petit_dejeuner_inclus"));
        assertTrue(ancienne.getUnknownFields().hasField(6));
        assertEquals(true, DynamicMessage.parseFrom(nouveau, ancienne.toByteArray())
                .getField(nouveau.findFieldByNumber(6)));
    }

    @Test
    void renumerotationPeutFaireDisparaitreUnPrixSansErreur() throws Exception {
        var nouveau = variante(15, TYPE_INT64, false);
        var offre = DynamicMessage.newBuilder(nouveau)
                .setField(nouveau.findFieldByNumber(15), PRIX).build();
        var lue = Offre.parseFrom(offre.toByteArray());
        assertEquals(0, lue.getPrixTotalCentimes());
        assertTrue(lue.getUnknownFields().hasField(15));
    }

    @Test
    void changementDeTypePeutFaireDisparaitreUnPrixSansErreur() throws Exception {
        var nouveau = variante(5, TYPE_STRING, false);
        var offre = DynamicMessage.newBuilder(nouveau)
                .setField(nouveau.findFieldByNumber(5), "21600").build();
        var lue = Offre.parseFrom(offre.toByteArray());
        assertEquals(0, lue.getPrixTotalCentimes());
        assertTrue(lue.getUnknownFields().hasField(5));
    }

    private static Descriptors.Descriptor variante(int numeroPrix, FieldDescriptorProto.Type typePrix,
                                                    boolean ajouterPetitDejeuner) throws Exception {
        var original = Offre.getDescriptor();
        var fichier = original.getFile().toProto().toBuilder();
        var offre = fichier.getMessageTypeBuilder(original.getIndex());
        var prix = original.findFieldByName("prix_total_centimes");
        offre.getFieldBuilder(prix.getIndex()).setNumber(numeroPrix).setType(typePrix);
        if (ajouterPetitDejeuner) {
            offre.addField(FieldDescriptorProto.newBuilder().setName("petit_dejeuner_inclus")
                    .setNumber(6).setType(TYPE_BOOL));
        }
        return Descriptors.FileDescriptor.buildFrom(fichier.build(), new Descriptors.FileDescriptor[0])
                .findMessageTypeByName("Offre");
    }
}
