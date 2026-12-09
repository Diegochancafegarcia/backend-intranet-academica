package pe.edu.colegio.intranet.calificacion;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;

final class BoletaPdf {
    private BoletaPdf() {}

    static byte[] generar(List<String> contenido) throws IOException {
        var font = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
        var bold = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
        List<String> lineas = new ArrayList<>();
        for (String texto : contenido) {
            lineas.addAll(ajustar(texto, font));
        }
        try (var documento = new PDDocument(); var salida = new ByteArrayOutputStream()) {
            for (int inicio = 0; inicio < lineas.size(); inicio += 42) {
                var pagina = new PDPage(PDRectangle.A4);
                documento.addPage(pagina);
                try (var stream = new PDPageContentStream(documento, pagina)) {
                    stream.setNonStrokingColor(0.58f, 0.05f, 0.08f);
                    stream.addRect(44, 791, 507, 5);
                    stream.fill();
                    stream.setNonStrokingColor(0.13f, 0.16f, 0.21f);
                    stream.beginText();
                    stream.newLineAtOffset(44, 766);
                    stream.setLeading(17);
                    for (int i = inicio; i < Math.min(inicio + 42, lineas.size()); i++) {
                        stream.setFont(i < 2 ? bold : font, i < 2 ? 13 : 11);
                        stream.showText(lineas.get(i));
                        stream.newLine();
                    }
                    stream.endText();
                }
            }
            documento.save(salida);
            return salida.toByteArray();
        }
    }

    private static List<String> ajustar(String texto, PDType1Font font) throws IOException {
        List<String> lineas = new ArrayList<>();
        StringBuilder actual = new StringBuilder();
        float ancho = 0;
        for (int cp : texto.replaceAll("\\s+", " ").codePoints().toArray()) {
            String caracter = Character.toString(cp);
            float puntos;
            try {
                puntos = font.getStringWidth(caracter) * 13 / 1000;
            } catch (IllegalArgumentException ex) {
                caracter = "?";
                puntos = font.getStringWidth(caracter) * 13 / 1000;
            }
            if (ancho + puntos > 500) {
                lineas.add(actual.toString());
                actual.setLength(0);
                ancho = 0;
            }
            actual.append(caracter);
            ancho += puntos;
        }
        lineas.add(actual.toString());
        return lineas;
    }
}
