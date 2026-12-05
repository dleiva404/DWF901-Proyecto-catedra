package com.permisos.service;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;
import java.util.Map;

/**
 * PDF del reporte: gráficos de barras dibujados con rectángulos (no necesita fuentes
 * del sistema, igual que la constancia) y el detalle en tabla.
 */
public final class ReporteSolicitudesPdf {

    private static final float MARGEN = 50;
    private static final float ALTO_FILA_BARRA = 16;

    private ReporteSolicitudesPdf() {
    }

    public static byte[] generar(String titulo, String filtros,
                                 Map<String, Map<String, Integer>> secciones,
                                 String[] encabezados, List<String[]> filas) throws IOException {
        try (PDDocument doc = new PDDocument()) {
            Hoja hoja = new Hoja(doc);
            hoja.texto(PDType1Font.HELVETICA_BOLD, 16, titulo);
            hoja.bajar(18);
            hoja.texto(PDType1Font.HELVETICA, 9, filtros);
            hoja.bajar(28);

            for (Map.Entry<String, Map<String, Integer>> seccion : secciones.entrySet()) {
                hoja.asegurar(24 + ALTO_FILA_BARRA * seccion.getValue().size());
                barras(hoja, "Solicitudes por " + seccion.getKey().toLowerCase(), seccion.getValue());
                hoja.bajar(14);
            }

            hoja.nuevaPagina();
            hoja.texto(PDType1Font.HELVETICA_BOLD, 12, "Detalle (" + filas.size() + " solicitudes)");
            hoja.bajar(20);
            tablaFila(hoja, encabezados, true);
            for (String[] fila : filas) {
                hoja.asegurar(13);
                if (hoja.huboSalto()) {
                    tablaFila(hoja, encabezados, true);
                }
                tablaFila(hoja, fila, false);
            }
            hoja.cerrar();

            ByteArrayOutputStream salida = new ByteArrayOutputStream();
            doc.save(salida);
            return salida.toByteArray();
        }
    }

    private static void barras(Hoja hoja, String titulo, Map<String, Integer> datos) throws IOException {
        hoja.texto(PDType1Font.HELVETICA_BOLD, 11, titulo);
        hoja.bajar(18);
        int max = 1;
        for (int v : datos.values()) {
            max = Math.max(max, v);
        }
        float anchoMax = 300;
        for (Map.Entry<String, Integer> e : datos.entrySet()) {
            hoja.texto(PDType1Font.HELVETICA, 9, recortar(e.getKey(), 28));
            float ancho = Math.max(1, anchoMax * e.getValue() / max);
            hoja.rectangulo(MARGEN + 150, ancho, new Color(46, 111, 186));
            hoja.textoEn(MARGEN + 156 + ancho, PDType1Font.HELVETICA, 9, String.valueOf(e.getValue()));
            hoja.bajar(ALTO_FILA_BARRA);
        }
    }

    private static void tablaFila(Hoja hoja, String[] celdas, boolean encabezado) throws IOException {
        float ancho = (PDRectangle.LETTER.getWidth() - 2 * MARGEN) / celdas.length;
        float x = MARGEN;
        for (String celda : celdas) {
            hoja.textoEn(x, encabezado ? PDType1Font.HELVETICA_BOLD : PDType1Font.HELVETICA, 8,
                    recortar(celda, (int) (ancho / 4.2)));
            x += ancho;
        }
        hoja.bajar(13);
    }

    /** Las fuentes estándar de PDF solo admiten WinAnsi: lo demás se cambia por "?". */
    static String limpiar(String t) {
        if (t == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (char c : t.toCharArray()) {
            sb.append(c >= 32 && c < 256 ? c : '?');
        }
        return sb.toString();
    }

    private static String recortar(String t, int max) {
        if (t == null) {
            return "";
        }
        return t.length() <= max ? t : t.substring(0, Math.max(0, max - 1)) + ".";
    }

    /** Cursor de dibujo: lleva la página actual y la posición vertical. */
    private static final class Hoja {
        private final PDDocument doc;
        private PDPageContentStream cs;
        private float y;
        private boolean salto;

        Hoja(PDDocument doc) throws IOException {
            this.doc = doc;
            nuevaPagina();
        }

        void nuevaPagina() throws IOException {
            if (cs != null) {
                cs.close();
            }
            PDPage pagina = new PDPage(PDRectangle.LETTER);
            doc.addPage(pagina);
            cs = new PDPageContentStream(doc, pagina);
            y = pagina.getMediaBox().getHeight() - MARGEN;
        }

        /** Si no queda espacio para "alto", abre otra página. */
        void asegurar(float alto) throws IOException {
            salto = false;
            if (y - alto < MARGEN) {
                nuevaPagina();
                salto = true;
            }
        }

        boolean huboSalto() {
            return salto;
        }

        void bajar(float puntos) {
            y -= puntos;
        }

        void texto(PDType1Font fuente, float tam, String t) throws IOException {
            textoEn(MARGEN, fuente, tam, t);
        }

        void textoEn(float x, PDType1Font fuente, float tam, String t) throws IOException {
            cs.beginText();
            cs.setFont(fuente, tam);
            cs.newLineAtOffset(x, y);
            cs.showText(limpiar(t));
            cs.endText();
        }

        void rectangulo(float x, float ancho, Color color) throws IOException {
            cs.setNonStrokingColor(color);
            cs.addRect(x, y - 2, ancho, 10);
            cs.fill();
            cs.setNonStrokingColor(Color.BLACK);
        }

        void cerrar() throws IOException {
            cs.close();
        }
    }
}
