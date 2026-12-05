package com.rrhh.api.resource;

import com.permisos.model.Solicitud;
import com.permisos.service.FiltroSolicitudes;
import com.permisos.service.MetricasSolicitudes;
import com.permisos.service.ReglaNegocioException;
import com.permisos.service.ReporteSolicitudesExcel;
import com.permisos.service.ReporteSolicitudesPdf;
import com.permisos.service.SolicitudService;
import com.rrhh.api.dto.MetricasDTO;
import com.rrhh.api.exception.ApiException;
import com.rrhh.api.exception.TraductorErroresServicio;
import com.rrhh.api.security.ApiPrincipal;
import org.springframework.beans.factory.annotation.Autowired;

import javax.ws.rs.GET;
import javax.ws.rs.Path;
import javax.ws.rs.Produces;
import javax.ws.rs.QueryParam;
import javax.ws.rs.core.Context;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import javax.ws.rs.core.SecurityContext;
import java.io.IOException;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Métricas y reportes de solicitudes. RRHH ve toda la empresa; JEFATURA solo su
 * departamento (el mismo alcance que GET /solicitudes). Los filtros son los de ese listado.
 */
@Path("/metricas/solicitudes")
@Produces(MediaType.APPLICATION_JSON)
public class MetricasResource {

    private static final String XLSX =
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";

    @Autowired
    private SolicitudService solicitudService;

    @Context
    private SecurityContext securityContext;

    @GET
    public Response resumen(@QueryParam("estado") String estado,
                            @QueryParam("tipoSolicitudId") String tipoSolicitudId,
                            @QueryParam("departamentoId") String departamentoId,
                            @QueryParam("desde") String desde,
                            @QueryParam("hasta") String hasta) throws SQLException {
        ApiPrincipal yo = usuarioActual();
        try {
            List<Solicitud> lista = consultar(yo, estado, tipoSolicitudId, departamentoId, desde, hasta);
            MetricasSolicitudes.Resumen r = MetricasSolicitudes.calcular(lista);

            MetricasDTO dto = new MetricasDTO();
            dto.setAlcance(esRrhh(yo) ? "TODA_LA_EMPRESA" : "MI_DEPARTAMENTO");
            dto.setTotal(r.getTotal());
            dto.setDiasAprobados(r.getDiasAprobados());
            dto.setPorEstado(MetricasDTO.puntos(r.getPorEstado()));
            dto.setPorTipo(MetricasDTO.puntos(r.getPorTipo()));
            dto.setPorMes(MetricasDTO.puntos(r.getPorMes()));
            return Response.ok(dto).build();
        } catch (ReglaNegocioException e) {
            throw TraductorErroresServicio.traducir(e);
        }
    }

    @GET
    @Path("/pdf")
    @Produces({"application/pdf", MediaType.APPLICATION_JSON})
    public Response pdf(@QueryParam("estado") String estado,
                        @QueryParam("tipoSolicitudId") String tipoSolicitudId,
                        @QueryParam("departamentoId") String departamentoId,
                        @QueryParam("desde") String desde,
                        @QueryParam("hasta") String hasta) throws SQLException {
        ApiPrincipal yo = usuarioActual();
        try {
            List<Solicitud> lista = consultar(yo, estado, tipoSolicitudId, departamentoId, desde, hasta);
            byte[] archivo = ReporteSolicitudesPdf.generar("Reporte de solicitudes",
                    descripcionFiltros(yo, estado, tipoSolicitudId, departamentoId, desde, hasta),
                    secciones(lista), ENCABEZADOS, filas(lista));
            return Response.ok(archivo, "application/pdf")
                    .header("Content-Disposition", "attachment; filename=reporte_solicitudes.pdf")
                    .build();
        } catch (ReglaNegocioException e) {
            throw TraductorErroresServicio.traducir(e);
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo generar el PDF del reporte.", e);
        }
    }

    @GET
    @Path("/excel")
    @Produces({XLSX, MediaType.APPLICATION_JSON})
    public Response excel(@QueryParam("estado") String estado,
                          @QueryParam("tipoSolicitudId") String tipoSolicitudId,
                          @QueryParam("departamentoId") String departamentoId,
                          @QueryParam("desde") String desde,
                          @QueryParam("hasta") String hasta) throws SQLException {
        ApiPrincipal yo = usuarioActual();
        try {
            List<Solicitud> lista = consultar(yo, estado, tipoSolicitudId, departamentoId, desde, hasta);
            byte[] archivo = ReporteSolicitudesExcel.generar("Reporte de solicitudes",
                    descripcionFiltros(yo, estado, tipoSolicitudId, departamentoId, desde, hasta),
                    secciones(lista), ENCABEZADOS, filas(lista));
            return Response.ok(archivo, XLSX)
                    .header("Content-Disposition", "attachment; filename=reporte_solicitudes.xlsx")
                    .build();
        } catch (ReglaNegocioException e) {
            throw TraductorErroresServicio.traducir(e);
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo generar el Excel del reporte.", e);
        }
    }

    // ------------------------------------------------------------------ apoyo

    private static final String[] ENCABEZADOS =
            {"Id", "Empleado", "Tipo", "Inicio", "Fin", "Días", "Estado"};

    private List<Solicitud> consultar(ApiPrincipal yo, String estado, String tipoSolicitudId,
                                      String departamentoId, String desde, String hasta)
            throws SQLException, ReglaNegocioException {
        FiltroSolicitudes filtro = FiltroSolicitudes.desdeParametros(
                estado, tipoSolicitudId, null, departamentoId, desde, hasta);
        if (esRrhh(yo)) {
            return solicitudService.listarTodas(filtro);
        }
        if ("JEFATURA".equalsIgnoreCase(yo.getRol())) {
            return solicitudService.listarPorDepartamento(yo.getEmpleadoId(), filtro);
        }
        throw new ApiException(403, "No tienes permiso para ver este reporte.");
    }

    private static Map<String, Map<String, Integer>> secciones(List<Solicitud> lista) {
        MetricasSolicitudes.Resumen r = MetricasSolicitudes.calcular(lista);
        Map<String, Map<String, Integer>> secciones = new LinkedHashMap<>();
        secciones.put("Estado", r.getPorEstado());
        secciones.put("Tipo", r.getPorTipo());
        secciones.put("Mes", r.getPorMes());
        return secciones;
    }

    private static List<String[]> filas(List<Solicitud> lista) {
        List<String[]> filas = new ArrayList<>();
        for (Solicitud s : lista) {
            filas.add(new String[]{
                    String.valueOf(s.getIdSolicitud()),
                    s.getEmpleado().getNombre() + " " + s.getEmpleado().getApellido(),
                    s.getTipoSolicitud().getNombre(),
                    String.valueOf(s.getFechaInicio()),
                    String.valueOf(s.getFechaFin()),
                    String.valueOf(s.getDiasSolicitados()),
                    s.getEstado()});
        }
        return filas;
    }

    private static String descripcionFiltros(ApiPrincipal yo, String estado, String tipo,
                                             String depto, String desde, String hasta) {
        StringBuilder sb = new StringBuilder(esRrhh(yo) ? "Toda la empresa" : "Mi departamento");
        sb.append(" | Generado: ").append(LocalDate.now());
        if (estado != null && !estado.trim().isEmpty()) sb.append(" | Estado: ").append(estado);
        if (tipo != null && !tipo.trim().isEmpty()) sb.append(" | Tipo (id): ").append(tipo);
        if (depto != null && !depto.trim().isEmpty()) sb.append(" | Departamento (id): ").append(depto);
        if (desde != null && !desde.trim().isEmpty()) sb.append(" | Desde: ").append(desde);
        if (hasta != null && !hasta.trim().isEmpty()) sb.append(" | Hasta: ").append(hasta);
        return sb.toString();
    }

    private static boolean esRrhh(ApiPrincipal yo) {
        return "RRHH".equalsIgnoreCase(yo.getRol());
    }

    private ApiPrincipal usuarioActual() {
        ApiPrincipal yo = ApiPrincipal.desde(securityContext);
        if (yo == null) {
            throw new ApiException(401, "Autenticación requerida");
        }
        return yo;
    }
}
