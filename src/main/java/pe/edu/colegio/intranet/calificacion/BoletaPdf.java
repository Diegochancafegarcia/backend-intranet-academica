package pe.edu.colegio.intranet.calificacion;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.Closeable;
import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;

final class BoletaPdf {
    record Libreta(int anio, int bimestre, String grado, String seccion, String codigo, String alumno,
                   LocalDate desde, LocalDate hasta, List<Area> areas, List<Asistencia> asistencia,
                   List<Observacion> observaciones) {}
    record Area(String nombre, List<Fila> filas, String promedioAnual) {}
    record Fila(String criterio, List<String> notas, boolean finalBimestre) {}
    record Asistencia(String estado, long dias, long clases) {}
    record Observacion(String curso, String texto) {}

    private BoletaPdf() {}

    static byte[] generar(Libreta libreta) throws IOException {
        try (var documento = new PDDocument(); var salida = new ByteArrayOutputStream()) {
            documento.getDocumentInformation().setTitle("Libreta del estudiante | Santa Rosa de Lima");
            documento.getDocumentInformation().setAuthor("I.E. N.° 80892 Santa Rosa de Lima");
            try (var pagina = new Maqueta(documento, libreta)) {
                pagina.generar();
            }
            documento.save(salida);
            return salida.toByteArray();
        }
    }

    private static final class Maqueta implements Closeable {
        private static final Color GUINDA = new Color(116, 32, 44);
        private static final Color TINTA = new Color(32, 33, 36);
        private static final Color LINEA = new Color(168, 162, 163);
        private static final Color GRIS = new Color(244, 242, 242);
        private static final Color ROSA = new Color(250, 239, 241);
        private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        private static final float MARGEN = 38;
        private static final float ANCHO = 519;
        private static final float LIMITE = 61;
        private static final float[] COLUMNAS = {126, 151, 42, 42, 42, 42, 74};
        private static final float[] ASISTENCIA = {157, 181, 181};

        private final PDDocument documento;
        private final Libreta libreta;
        private final PDType1Font normal = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
        private final PDType1Font negrita = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
        private PDPageContentStream stream;
        private int numero;
        private float y;

        Maqueta(PDDocument documento, Libreta libreta) {
            this.documento = documento;
            this.libreta = libreta;
        }

        void generar() throws IOException {
            abrirPagina();
            encabezadoTabla();
            for (Area area : libreta.areas()) {
                dibujarArea(area);
            }
            y -= 15;
            String periodo = "Registros del " + FECHA.format(libreta.desde()) + " al " + FECHA.format(libreta.hasta());
            reservar(28 + 17 * (1 + libreta.asistencia().size()));
            titulo("Asistencia del bimestre", periodo);
            filaSimple(ASISTENCIA, List.of("Estado", "Registros diarios", "Registros por clase"), true);
            for (Asistencia asistencia : libreta.asistencia()) {
                filaSimple(ASISTENCIA, List.of(asistencia.estado(), Long.toString(asistencia.dias()),
                        Long.toString(asistencia.clases())), false);
            }
            if (!libreta.observaciones().isEmpty()) {
                y -= 15;
                reservar(41);
                titulo("Observaciones del bimestre", null);
                for (Observacion observacion : libreta.observaciones()) {
                    var lineas = ajustar(observacion.curso() + ": " + observacion.texto(), normal, 9, ANCHO - 8);
                    reservar(6 + 12 * lineas.size());
                    for (String linea : lineas) {
                        escribir(linea, normal, 9, TINTA, MARGEN + 4, y - 9);
                        y -= 12;
                    }
                    y -= 4;
                }
            }
        }

        private void abrirPagina() throws IOException {
            close();
            var hoja = new PDPage(PDRectangle.A4);
            documento.addPage(hoja);
            stream = new PDPageContentStream(documento, hoja);
            numero++;
            y = hoja.getMediaBox().getHeight() - MARGEN;
            relleno(MARGEN, y - 4, ANCHO, 4, GUINDA);
            y -= 22;
            escribir("I.E. N.° 80892 SANTA ROSA DE LIMA", negrita, 11, GUINDA, MARGEN, y);
            y -= 23;
            escribir("Libreta de información del estudiante", negrita, 20, TINTA, MARGEN, y);
            y -= 18;
            String subtitulo = "Primaria   |   Año lectivo " + libreta.anio() + "   |   Bimestre " + libreta.bimestre();
            escribir(subtitulo, normal, 10, TINTA, MARGEN, y);
            y -= 12;
            if (numero == 1) {
                campos(List.of("Apellidos y nombres", libreta.alumno()), new float[]{126, 393});
                campos(List.of("Código del estudiante", libreta.codigo(), "Grado y sección",
                        libreta.grado() + " " + libreta.seccion()), new float[]{126, 124, 105, 164});
            } else {
                campos(List.of("Estudiante", libreta.alumno() + " | " + libreta.codigo()), new float[]{94, 425});
            }
            y -= 17;
        }

        private void campos(List<String> textos, float[] anchos) throws IOException {
            int maximo = 1;
            for (int i = 0; i < anchos.length; i++) {
                maximo = Math.max(maximo, ajustar(textos.get(i), i % 2 == 0 ? negrita : normal, 9,
                        anchos[i] - 12).size());
            }
            float alto = 9 + 11 * maximo;
            float x = MARGEN;
            for (int i = 0; i < anchos.length; i++) {
                boolean etiqueta = i % 2 == 0;
                celda(x, y, anchos[i], alto, textos.get(i), etiqueta ? GRIS : Color.WHITE, TINTA,
                        etiqueta ? negrita : normal, 9, false);
                x += anchos[i];
            }
            y -= alto;
        }

        private void encabezadoTabla() throws IOException {
            escribir("Notas por curso", negrita, 12, GUINDA, MARGEN, y);
            y -= 18;
            float x = MARGEN;
            celda(x, y, COLUMNAS[0], 34, "Área curricular", GUINDA, Color.WHITE, negrita, 9, false);
            x += COLUMNAS[0];
            celda(x, y, COLUMNAS[1], 34, "Criterios de evaluación", GUINDA, Color.WHITE, negrita, 9, false);
            x += COLUMNAS[1];
            celda(x, y, 168, 16, "Bimestres", GUINDA, Color.WHITE, negrita, 9, true);
            for (int i = 1; i <= 4; i++) {
                celda(x, y - 16, 42, 18, List.of("I", "II", "III", "IV").get(i - 1),
                        i == libreta.bimestre() ? ROSA : GRIS, TINTA, negrita, 9, true);
                x += 42;
            }
            celda(x, y, COLUMNAS[6], 34, "Promedio anual", GUINDA, Color.WHITE, negrita, 9, true);
            y -= 34;
        }

        private void dibujarArea(Area area) throws IOException {
            float alto = 0;
            for (Fila fila : area.filas()) alto += altura(fila);
            if (y - alto < LIMITE) {
                abrirPagina();
                encabezadoTabla();
            }
            celda(MARGEN, y, COLUMNAS[0], alto, area.nombre(), GRIS, TINTA, negrita, 9, false);
            celda(MARGEN + ANCHO - COLUMNAS[6], y, COLUMNAS[6], alto, area.promedioAnual(),
                    GRIS, TINTA, negrita, 9, true);
            for (Fila fila : area.filas()) {
                float x = MARGEN + COLUMNAS[0];
                float altoFila = altura(fila);
                var fuente = fila.finalBimestre() ? negrita : normal;
                celda(x, y, COLUMNAS[1], altoFila, fila.criterio(), fila.finalBimestre() ? GRIS : Color.WHITE,
                        TINTA, fuente, 9, false);
                x += COLUMNAS[1];
                for (int i = 0; i < 4; i++) {
                    var fondo = i + 1 == libreta.bimestre() ? ROSA : fila.finalBimestre() ? GRIS : Color.WHITE;
                    celda(x, y, COLUMNAS[i + 2], altoFila, fila.notas().get(i), fondo, TINTA, fuente, 9, true);
                    x += COLUMNAS[i + 2];
                }
                y -= altoFila;
            }
        }

        private float altura(Fila fila) {
            int lineas = 1;
            try {
                lineas = Math.max(lineas, ajustar(fila.criterio(), normal, 8, COLUMNAS[1] - 10).size());
                for (int i = 0; i < 4; i++) {
                    lineas = Math.max(lineas, ajustar(fila.notas().get(i), normal, 8, COLUMNAS[i + 2] - 8).size());
                }
            } catch (IOException ignored) {
                // Se conserva una altura mínima si el texto no pudiera medirse.
            }
            return Math.max(fila.finalBimestre() ? 20 : 18, 8 + lineas * 10);
        }

        private void titulo(String nombre, String nota) throws IOException {
            escribir(nombre, negrita, 11, GUINDA, MARGEN, y - 11);
            y -= 17;
            if (nota != null) {
                escribir(nota, normal, 9, TINTA, MARGEN, y - 9);
                y -= 12;
            }
        }

        private void filaSimple(float[] anchos, List<String> textos, boolean cabecera) throws IOException {
            float x = MARGEN;
            for (int i = 0; i < anchos.length; i++) {
                celda(x, y, anchos[i], 17, textos.get(i), cabecera ? GRIS : Color.WHITE, TINTA,
                        cabecera ? negrita : normal, 9, i > 0);
                x += anchos[i];
            }
            y -= 17;
        }

        private void reservar(float alto) throws IOException {
            if (y - alto < LIMITE) abrirPagina();
        }

        private void celda(float x, float tope, float ancho, float alto, String texto, Color fondo,
                           Color color, PDType1Font font, float tam, boolean centrada) throws IOException {
            relleno(x, tope - alto, ancho, alto, fondo);
            stream.setStrokingColor(LINEA);
            stream.setLineWidth(0.45f);
            stream.addRect(x, tope - alto, ancho, alto);
            stream.stroke();
            var lineas = ajustar(texto, font, tam, ancho - 10);
            float lineaY = tope - (alto - lineas.size() * (tam + 2)) / 2 - tam;
            for (String linea : lineas) {
                float lineaX = centrada ? x + (ancho - medir(linea, font, tam)) / 2 : x + 6;
                escribir(linea, font, tam, color, lineaX, lineaY);
                lineaY -= tam + 2;
            }
        }

        private List<String> ajustar(String texto, PDType1Font font, float tam, float ancho) throws IOException {
            List<String> lineas = new ArrayList<>();
            StringBuilder linea = new StringBuilder();
            for (String palabra : texto.replaceAll("\\s+", " ").strip().split(" ")) {
                StringBuilder valida = new StringBuilder();
                for (int cp : palabra.codePoints().toArray()) {
                    String caracter = Character.toString(cp);
                    try {
                        medir(caracter, font, tam);
                        valida.append(caracter);
                    } catch (IllegalArgumentException e) {
                        valida.append('?');
                    }
                }
                if (!linea.isEmpty() && medir(linea + " " + valida, font, tam) > ancho) {
                    lineas.add(linea.toString());
                    linea.setLength(0);
                }
                if (!linea.isEmpty()) linea.append(' ');
                for (int cp : valida.toString().codePoints().toArray()) {
                    String caracter = Character.toString(cp);
                    if (!linea.isEmpty() && medir(linea + caracter, font, tam) > ancho) {
                        lineas.add(linea.toString());
                        linea.setLength(0);
                    }
                    linea.append(caracter);
                }
            }
            lineas.add(linea.toString());
            return lineas;
        }

        private float medir(String texto, PDType1Font font, float tam) throws IOException {
            return font.getStringWidth(texto) * tam / 1000;
        }

        private void relleno(float x, float y, float ancho, float alto, Color color) throws IOException {
            stream.setNonStrokingColor(color);
            stream.addRect(x, y, ancho, alto);
            stream.fill();
        }

        private void escribir(String texto, PDType1Font font, float tam, Color color, float x, float y)
                throws IOException {
            stream.beginText();
            stream.setNonStrokingColor(color);
            stream.setFont(font, tam);
            stream.newLineAtOffset(x, y);
            stream.showText(texto);
            stream.endText();
        }

        @Override
        public void close() throws IOException {
            if (stream == null) return;
            try (var pagina = stream) {
                var nota = libreta.bimestre() == 4
                        ? "Escala de 0 a 20. El promedio anual requiere cuatro notas finales."
                        : "Escala de 0 a 20. El promedio anual se muestra en el IV bimestre.";
                escribir(nota, normal, 8, TINTA, MARGEN, 41);
                escribir("Página " + numero, negrita, 8, TINTA, MARGEN + ANCHO - 37, 41);
            } finally {
                stream = null;
            }
        }
    }
}
