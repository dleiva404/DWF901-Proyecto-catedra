package com.rrhh.api.dto;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Respuesta de GET /metricas/solicitudes: conteos listos para graficar. */
public class MetricasDTO {

    /** Un punto de un gráfico de barras. */
    public static class Punto {
        private final String etiqueta;
        private final int cantidad;

        public Punto(String etiqueta, int cantidad) {
            this.etiqueta = etiqueta;
            this.cantidad = cantidad;
        }

        public String getEtiqueta() { return etiqueta; }
        public int getCantidad() { return cantidad; }
    }

    private String alcance;
    private int total;
    private int diasAprobados;
    private List<Punto> porEstado;
    private List<Punto> porTipo;
    private List<Punto> porMes;

    public static List<Punto> puntos(Map<String, Integer> datos) {
        List<Punto> lista = new ArrayList<>();
        for (Map.Entry<String, Integer> e : datos.entrySet()) {
            lista.add(new Punto(e.getKey(), e.getValue()));
        }
        return lista;
    }

    public String getAlcance() { return alcance; }
    public void setAlcance(String alcance) { this.alcance = alcance; }

    public int getTotal() { return total; }
    public void setTotal(int total) { this.total = total; }

    public int getDiasAprobados() { return diasAprobados; }
    public void setDiasAprobados(int diasAprobados) { this.diasAprobados = diasAprobados; }

    public List<Punto> getPorEstado() { return porEstado; }
    public void setPorEstado(List<Punto> porEstado) { this.porEstado = porEstado; }

    public List<Punto> getPorTipo() { return porTipo; }
    public void setPorTipo(List<Punto> porTipo) { this.porTipo = porTipo; }

    public List<Punto> getPorMes() { return porMes; }
    public void setPorMes(List<Punto> porMes) { this.porMes = porMes; }
}
