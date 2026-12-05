package com.permisos.service;

import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xddf.usermodel.XDDFColor;
import org.apache.poi.xddf.usermodel.XDDFSolidFillProperties;
import org.apache.poi.xddf.usermodel.chart.AxisPosition;
import org.apache.poi.xddf.usermodel.chart.BarDirection;
import org.apache.poi.xddf.usermodel.chart.ChartTypes;
import org.apache.poi.xddf.usermodel.chart.XDDFBarChartData;
import org.apache.poi.xddf.usermodel.chart.XDDFCategoryAxis;
import org.apache.poi.xddf.usermodel.chart.XDDFDataSource;
import org.apache.poi.xddf.usermodel.chart.XDDFDataSourcesFactory;
import org.apache.poi.xddf.usermodel.chart.XDDFNumericalDataSource;
import org.apache.poi.xddf.usermodel.chart.XDDFValueAxis;
import org.apache.poi.xssf.usermodel.XSSFChart;
import org.apache.poi.xssf.usermodel.XSSFClientAnchor;
import org.apache.poi.xssf.usermodel.XSSFDrawing;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;
import java.util.Map;

/**
 * Excel del reporte: hoja "Resumen" (una tabla y un gráfico de barras por sección)
 * y hoja "Detalle" (una fila por solicitud). Los gráficos son nativos de Excel.
 */
public final class ReporteSolicitudesExcel {

    private ReporteSolicitudesExcel() {
    }

    public static byte[] generar(String titulo, String filtros,
                                 Map<String, Map<String, Integer>> secciones,
                                 String[] encabezados, List<String[]> filas) throws IOException {
        try (XSSFWorkbook libro = new XSSFWorkbook()) {
            CellStyle negrita = libro.createCellStyle();
            Font fuente = libro.createFont();
            fuente.setBold(true);
            negrita.setFont(fuente);

            XSSFSheet resumen = libro.createSheet("Resumen");
            resumen.createRow(0).createCell(0).setCellValue(titulo);
            resumen.getRow(0).getCell(0).setCellStyle(negrita);
            resumen.createRow(1).createCell(0).setCellValue(filtros);
            resumen.setColumnWidth(0, 28 * 256);
            resumen.setColumnWidth(1, 12 * 256);

            int fila = 3;
            int filaGrafico = 2;
            for (Map.Entry<String, Map<String, Integer>> seccion : secciones.entrySet()) {
                Row cab = resumen.createRow(fila++);
                cab.createCell(0).setCellValue(seccion.getKey());
                cab.createCell(1).setCellValue("Cantidad");
                cab.getCell(0).setCellStyle(negrita);
                cab.getCell(1).setCellStyle(negrita);

                int primera = fila;
                for (Map.Entry<String, Integer> dato : seccion.getValue().entrySet()) {
                    Row r = resumen.createRow(fila++);
                    r.createCell(0).setCellValue(dato.getKey());
                    r.createCell(1).setCellValue(dato.getValue());
                }
                int ultima = fila - 1;
                if (ultima >= primera) {
                    grafico(resumen, "Solicitudes por " + seccion.getKey().toLowerCase(),
                            primera, ultima, 3, filaGrafico, 11, filaGrafico + 16);
                    filaGrafico += 18;
                }
                fila++; // una fila en blanco entre tablas
            }

            XSSFSheet detalle = libro.createSheet("Detalle");
            Row cab = detalle.createRow(0);
            for (int i = 0; i < encabezados.length; i++) {
                Cell c = cab.createCell(i);
                c.setCellValue(encabezados[i]);
                c.setCellStyle(negrita);
                detalle.setColumnWidth(i, 20 * 256);
            }
            for (int r = 0; r < filas.size(); r++) {
                Row row = detalle.createRow(r + 1);
                for (int i = 0; i < filas.get(r).length; i++) {
                    row.createCell(i).setCellValue(filas.get(r)[i]);
                }
            }
            detalle.createFreezePane(0, 1);

            ByteArrayOutputStream salida = new ByteArrayOutputStream();
            libro.write(salida);
            return salida.toByteArray();
        }
    }

    /** Filas 0-based, ambas incluidas. No se usa autoSizeColumn: necesita fuentes del sistema. */
    private static void grafico(XSSFSheet hoja, String titulo, int filaIni, int filaFin,
                                int col1, int row1, int col2, int row2) {
        XSSFDrawing dibujo = hoja.createDrawingPatriarch();
        XSSFChart chart = dibujo.createChart(dibujo.createAnchor(0, 0, 0, 0, col1, row1, col2, row2));
        chart.setTitleText(titulo);
        chart.setTitleOverlay(false);

        XDDFCategoryAxis ejeX = chart.createCategoryAxis(AxisPosition.BOTTOM);
        XDDFValueAxis ejeY = chart.createValueAxis(AxisPosition.LEFT);
        ejeY.setMinimum(0);

        XDDFDataSource<String> categorias = XDDFDataSourcesFactory.fromStringCellRange(
                hoja, new CellRangeAddress(filaIni, filaFin, 0, 0));
        XDDFNumericalDataSource<Double> valores = XDDFDataSourcesFactory.fromNumericCellRange(
                hoja, new CellRangeAddress(filaIni, filaFin, 1, 1));

        XDDFBarChartData datos = (XDDFBarChartData) chart.createData(ChartTypes.BAR, ejeX, ejeY);
        datos.setBarDirection(BarDirection.COL);
        XDDFBarChartData.Series serie = (XDDFBarChartData.Series) datos.addSeries(categorias, valores);
        serie.setTitle("Cantidad", null);
        chart.plot(datos);

        // Sin un relleno explícito, las barras no se ven en LibreOffice.
        serie.setFillProperties(new XDDFSolidFillProperties(
                XDDFColor.from(new byte[]{(byte) 46, (byte) 111, (byte) 186})));
    }
}
