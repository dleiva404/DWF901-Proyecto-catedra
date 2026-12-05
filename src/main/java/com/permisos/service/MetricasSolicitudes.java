package com.permisos.service;

import com.permisos.model.Solicitud;

import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Conteos para el reporte de solicitudes. Es Java puro (no usa JPA ni JAX-RS):
 * recibe la lista que ya filtró SolicitudService y solo cuenta.
 */
public final class MetricasSolicitudes {

    private static final DateTimeFormatter MES = DateTimeFormatter.ofPattern("yyyy-MM");

    private MetricasSolicitudes() {
    }

    public static final class Resumen {
        private final int total;
        private final int diasAprobados;
        private final Map<String, Integer> porEstado;
        private final Map<String, Integer> porTipo;
        private final Map<String, Integer> porMes;

        Resumen(int total, int diasAprobados, Map<String, Integer> porEstado,
                Map<String, Integer> porTipo, Map<String, Integer> porMes) {
            this.total = total;
            this.diasAprobados = diasAprobados;
            this.porEstado = porEstado;
            this.porTipo = porTipo;
            this.porMes = porMes;
        }

        public int getTotal() { return total; }
        public int getDiasAprobados() { return diasAprobados; }
        public Map<String, Integer> getPorEstado() { return porEstado; }
        public Map<String, Integer> getPorTipo() { return porTipo; }
        public Map<String, Integer> getPorMes() { return porMes; }
    }

    public static Resumen calcular(List<Solicitud> solicitudes) {
        // Los cuatro estados siempre aparecen (aunque sean 0) para que el gráfico no cambie de forma.
        Map<String, Integer> porEstado = new LinkedHashMap<>();
        porEstado.put(Solicitud.ESTADO_PENDIENTE, 0);
        porEstado.put(Solicitud.ESTADO_APROBADA, 0);
        porEstado.put(Solicitud.ESTADO_RECHAZADA, 0);
        porEstado.put(Solicitud.ESTADO_CANCELADA, 0);

        Map<String, Integer> porTipo = new TreeMap<>();
        Map<String, Integer> porMes = new TreeMap<>();
        int diasAprobados = 0;

        for (Solicitud s : solicitudes) {
            porEstado.merge(s.getEstado(), 1, Integer::sum);
            porTipo.merge(s.getTipoSolicitud().getNombre(), 1, Integer::sum);
            porMes.merge(MES.format(s.getFechaInicio()), 1, Integer::sum);
            if (Solicitud.ESTADO_APROBADA.equals(s.getEstado())) {
                diasAprobados += s.getDiasSolicitados();
            }
        }
        return new Resumen(solicitudes.size(), diasAprobados, porEstado, porTipo, porMes);
    }
}
