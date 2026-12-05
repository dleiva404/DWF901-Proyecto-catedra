package com.permisos.service;

import com.permisos.model.Solicitud;
import com.permisos.model.TipoSolicitud;
import org.junit.Test;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class MetricasSolicitudesTest {

    private static Solicitud solicitud(String estado, String tipo, String inicio, int dias) {
        TipoSolicitud t = new TipoSolicitud();
        t.setNombre(tipo);
        Solicitud s = new Solicitud();
        s.setEstado(estado);
        s.setTipoSolicitud(t);
        s.setFechaInicio(LocalDate.parse(inicio));
        s.setDiasSolicitados(dias);
        return s;
    }

    @Test
    public void listaVaciaDevuelveTotalCeroYLosCuatroEstados() {
        MetricasSolicitudes.Resumen r = MetricasSolicitudes.calcular(new ArrayList<Solicitud>());

        assertEquals(0, r.getTotal());
        assertEquals(0, r.getDiasAprobados());
        assertEquals(Arrays.asList("PENDIENTE", "APROBADA", "RECHAZADA", "CANCELADA"),
                new ArrayList<>(r.getPorEstado().keySet()));
        assertTrue(r.getPorTipo().isEmpty());
        assertTrue(r.getPorMes().isEmpty());
    }

    @Test
    public void cuentaPorEstadoTipoYMes() {
        List<Solicitud> lista = Arrays.asList(
                solicitud("APROBADA", "Vacaciones", "2026-11-10", 5),
                solicitud("APROBADA", "Permiso", "2026-11-20", 1),
                solicitud("PENDIENTE", "Vacaciones", "2026-12-02", 3),
                solicitud("RECHAZADA", "Permiso", "2026-12-15", 2));

        MetricasSolicitudes.Resumen r = MetricasSolicitudes.calcular(lista);

        assertEquals(4, r.getTotal());
        assertEquals(6, r.getDiasAprobados());
        assertEquals(Integer.valueOf(2), r.getPorEstado().get("APROBADA"));
        assertEquals(Integer.valueOf(1), r.getPorEstado().get("PENDIENTE"));
        assertEquals(Integer.valueOf(0), r.getPorEstado().get("CANCELADA"));
        assertEquals(Integer.valueOf(2), r.getPorTipo().get("Vacaciones"));
        Map<String, Integer> meses = r.getPorMes();
        assertEquals(Arrays.asList("2026-11", "2026-12"), new ArrayList<>(meses.keySet()));
        assertEquals(Integer.valueOf(2), meses.get("2026-12"));
    }

    @Test
    public void soloLasAprobadasSumanDias() {
        MetricasSolicitudes.Resumen r = MetricasSolicitudes.calcular(Arrays.asList(
                solicitud("PENDIENTE", "Vacaciones", "2026-12-01", 10),
                solicitud("CANCELADA", "Vacaciones", "2026-12-01", 10)));

        assertEquals(0, r.getDiasAprobados());
    }
}
