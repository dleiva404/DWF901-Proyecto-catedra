package com.permisos.service;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.Test;

import java.io.ByteArrayInputStream;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class ReportesSolicitudesTest {

    private static Map<String, Map<String, Integer>> secciones() {
        Map<String, Integer> estado = new LinkedHashMap<>();
        estado.put("APROBADA", 2);
        estado.put("PENDIENTE", 1);
        Map<String, Integer> tipo = new LinkedHashMap<>();
        tipo.put("Vacaciones", 3);
        Map<String, Map<String, Integer>> s = new LinkedHashMap<>();
        s.put("Estado", estado);
        s.put("Tipo", tipo);
        return s;
    }

    private static List<String[]> filas(int cuantas) {
        List<String[]> filas = new ArrayList<>();
        for (int i = 1; i <= cuantas; i++) {
            filas.add(new String[]{"" + i, "Moisés García", "Vacaciones",
                    "2026-12-01", "2026-12-03", "3", "APROBADA"});
        }
        return filas;
    }

    private static final String[] ENC = {"Id", "Empleado", "Tipo", "Inicio", "Fin", "Días", "Estado"};

    @Test
    public void excelTieneResumenDetalleYDosGraficos() throws Exception {
        byte[] bytes = ReporteSolicitudesExcel.generar("Reporte", "Filtros", secciones(), ENC, filas(5));

        try (XSSFWorkbook libro = new XSSFWorkbook(new ByteArrayInputStream(bytes))) {
            assertEquals(2, libro.getNumberOfSheets());
            assertEquals("Resumen", libro.getSheetAt(0).getSheetName());
            assertEquals(2, libro.getSheet("Resumen").getDrawingPatriarch().getCharts().size());
            assertEquals(6, libro.getSheet("Detalle").getPhysicalNumberOfRows()); // encabezado + 5
        }
    }

    @Test
    public void excelSinDatosNoFalla() throws Exception {
        Map<String, Map<String, Integer>> vacio = new LinkedHashMap<>();
        vacio.put("Tipo", new LinkedHashMap<String, Integer>());

        byte[] bytes = ReporteSolicitudesExcel.generar(
                "Reporte", "Filtros", vacio, ENC, new ArrayList<String[]>());

        assertTrue(bytes.length > 0);
    }

    @Test
    public void pdfPaginaCuandoHayMuchasFilas() throws Exception {
        byte[] bytes = ReporteSolicitudesPdf.generar("Reporte", "Filtros", secciones(), ENC, filas(200));

        try (PDDocument doc = PDDocument.load(bytes)) {
            assertTrue("200 filas no caben en una página", doc.getNumberOfPages() >= 3);
        }
    }

    @Test
    public void pdfAceptaTextoConCaracteresFueraDeLatin1() throws Exception {
        List<String[]> filas = new ArrayList<>();
        filas.add(new String[]{"1", "Zoë 😀 Ω", "Permiso", "2026-12-01", "2026-12-01", "1", "APROBADA"});

        byte[] bytes = ReporteSolicitudesPdf.generar("Reporte", "Filtros", secciones(), ENC, filas);

        assertTrue(bytes.length > 0);
    }
}
