package com.gestionproyectos.service;

import com.gestionproyectos.config.UsuarioPrincipal;
import com.gestionproyectos.dto.HistorialInformeDto;
import com.gestionproyectos.dto.HistorialInformeRequest;
import com.gestionproyectos.dto.InformeDto;
import com.gestionproyectos.dto.InformeDto.*;
import com.gestionproyectos.dto.InformeRequest;
import com.gestionproyectos.exception.RecursoNoEncontradoException;
import com.gestionproyectos.exception.SolicitudInvalidaException;
import com.gestionproyectos.model.Proyecto;
import com.gestionproyectos.model.ProyectoUsuario;
import com.gestionproyectos.model.Recurso;
import com.gestionproyectos.model.Reporte;
import com.gestionproyectos.model.Tarea;
import com.gestionproyectos.model.Usuario;
import com.gestionproyectos.repository.ProyectoRepository;
import com.gestionproyectos.repository.ProyectoUsuarioRepository;
import com.gestionproyectos.repository.RecursoRepository;
import com.gestionproyectos.repository.ReporteRepository;
import com.gestionproyectos.repository.TareaRepository;
import com.gestionproyectos.repository.UsuarioRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

/**
 * Informes para PDF y Excel. Todo sale de la base de datos y se limita a lo que
 * la persona autenticada puede ver: el administrador ve todo; los demás solo los
 * proyectos donde son responsables o integrantes.
 */
@Service
@Transactional(readOnly = true)
public class InformeServicio {

    private static final List<String> TIPOS = List.of("avance", "tareas", "equipo", "recursos",
            "estadistico");
    private static final List<String> FORMATOS = List.of("PDF", "Excel", "CSV");

    private final ProyectoRepository proyectos;
    private final TareaRepository tareas;
    private final ProyectoUsuarioRepository participaciones;
    private final RecursoRepository recursos;
    private final ReporteRepository reportes;
    private final UsuarioRepository usuarios;

    public InformeServicio(ProyectoRepository proyectos, TareaRepository tareas,
                           ProyectoUsuarioRepository participaciones, RecursoRepository recursos,
                           ReporteRepository reportes, UsuarioRepository usuarios) {
        this.proyectos = proyectos;
        this.tareas = tareas;
        this.participaciones = participaciones;
        this.recursos = recursos;
        this.reportes = reportes;
        this.usuarios = usuarios;
    }

    public InformeDto generar(InformeRequest request) {
        if (request.fechaDesde() != null && request.fechaHasta() != null
                && request.fechaDesde().isAfter(request.fechaHasta())) {
            throw new SolicitudInvalidaException("La fecha inicial no puede ser posterior a la final.");
        }
        Usuario actual = usuarioActual();
        boolean admin = esAdmin();
        List<ProyectoUsuario> todasParticipaciones = participaciones.listarParticipaciones();
        Set<Integer> visibles = proyectosVisibles(actual, admin, todasParticipaciones);

        String nombreProyecto = "Todos los proyectos";
        if (request.idProyecto() != null) {
            Proyecto elegido = proyectos.findById(request.idProyecto())
                    .orElseThrow(() -> new RecursoNoEncontradoException("Proyecto no encontrado"));
            if (!visibles.contains(elegido.getIdProyecto())) {
                throw new RecursoNoEncontradoException("Proyecto no encontrado");
            }
            nombreProyecto = elegido.getNombre();
        }

        LocalDate hoy = LocalDate.now();
        List<Proyecto> proyectosFiltrados = proyectos.findAll().stream()
                .filter(p -> visibles.contains(p.getIdProyecto()))
                .filter(p -> request.idProyecto() == null || request.idProyecto().equals(p.getIdProyecto()))
                .filter(p -> enPeriodo(p.getFechaInicio(), request))
                .sorted(Comparator.comparing(Proyecto::getIdProyecto)).toList();
        Set<Integer> idsProyectos = new HashSet<>();
        proyectosFiltrados.forEach(p -> idsProyectos.add(p.getIdProyecto()));

        List<Tarea> tareasFiltradas = tareas.findAll().stream()
                .filter(t -> visibles.contains(t.getProyecto().getIdProyecto()))
                .filter(t -> request.idProyecto() == null
                        || request.idProyecto().equals(t.getProyecto().getIdProyecto()))
                .filter(t -> enPeriodo(t.getFechaFin(), request))
                .sorted(Comparator.comparing(Tarea::getIdTarea)).toList();

        Map<Integer, Long> tareasPorProyecto = new HashMap<>();
        for (Tarea t : tareasFiltradas) {
            tareasPorProyecto.merge(t.getProyecto().getIdProyecto(), 1L, Long::sum);
        }
        List<FilaProyecto> filasProyecto = proyectosFiltrados.stream().map(p -> new FilaProyecto(
                p.getIdProyecto(), p.getNombre(), p.getResponsable().getNombre(), p.getFechaInicio(),
                p.getFechaFin(), p.getPorcentajeAvance() == null ? 0 : redondear(p.getPorcentajeAvance()),
                p.getEstado(), tareasPorProyecto.getOrDefault(p.getIdProyecto(), 0L))).toList();

        List<FilaTarea> filasTarea = tareasFiltradas.stream().map(t -> new FilaTarea(
                t.getIdTarea(), t.getNombre(), t.getProyecto().getNombre(), t.getResponsable().getNombre(),
                t.getPrioridad(), t.getEstado(), t.getFechaFin(), vencida(t, hoy))).toList();

        List<FilaEquipo> filasEquipo = equipo(todasParticipaciones, tareasFiltradas, request, visibles);

        List<FilaRecurso> filasRecurso = recursos.findAll().stream()
                .filter(r -> visibles.contains(r.getProyecto().getIdProyecto()))
                .filter(r -> request.idProyecto() == null
                        || request.idProyecto().equals(r.getProyecto().getIdProyecto()))
                .sorted(Comparator.comparing(Recurso::getIdRecurso))
                .map(r -> new FilaRecurso(r.getIdRecurso(), r.getNombreRecurso(), r.getTipoRecurso(),
                        r.getProyecto().getNombre(), r.getCantidad() == null ? 0 : r.getCantidad(),
                        "Asignado al proyecto")).toList();

        long completadas = tareasFiltradas.stream().filter(t -> "Completada".equals(t.getEstado())).count();
        long total = tareasFiltradas.size();
        Kpis kpis = new Kpis(proyectosFiltrados.size(),
                proyectosFiltrados.stream().filter(p -> "En progreso".equals(p.getEstado())).count(),
                proyectosFiltrados.stream().filter(p -> "Completado".equals(p.getEstado())).count(),
                total, completadas,
                tareasFiltradas.stream().filter(t -> "Pendiente".equals(t.getEstado())).count(),
                tareasFiltradas.stream().filter(t -> "En progreso".equals(t.getEstado())).count(),
                tareasFiltradas.stream().filter(t -> vencida(t, hoy)).count(),
                total == 0 ? 0 : redondear(completadas * 100.0 / total));

        return new InformeDto(nombreProyecto, request.fechaDesde(), request.fechaHasta(),
                LocalDateTime.now(), actual == null ? "—" : actual.getNombre(), kpis,
                filasProyecto, filasTarea, filasEquipo, filasRecurso);
    }

    private List<FilaEquipo> equipo(List<ProyectoUsuario> todas, List<Tarea> tareasFiltradas,
                                    InformeRequest request, Set<Integer> visibles) {
        Map<Integer, Usuario> personas = new LinkedHashMap<>();
        Map<Integer, Set<Integer>> proyectosPorPersona = new HashMap<>();
        for (ProyectoUsuario pu : todas) {
            Integer idProyecto = pu.getId().getIdProyecto();
            if (!visibles.contains(idProyecto)) continue;
            if (request.idProyecto() != null && !request.idProyecto().equals(idProyecto)) continue;
            personas.putIfAbsent(pu.getUsuario().getIdUsuario(), pu.getUsuario());
            proyectosPorPersona.computeIfAbsent(pu.getUsuario().getIdUsuario(), k -> new HashSet<>())
                    .add(idProyecto);
        }
        Map<Integer, long[]> conteo = new HashMap<>();
        for (Tarea t : tareasFiltradas) {
            long[] c = conteo.computeIfAbsent(t.getResponsable().getIdUsuario(), k -> new long[2]);
            c[0]++;
            if ("Completada".equals(t.getEstado())) c[1]++;
        }
        List<FilaEquipo> filas = new ArrayList<>();
        for (Usuario u : personas.values()) {
            long[] c = conteo.getOrDefault(u.getIdUsuario(), new long[2]);
            filas.add(new FilaEquipo(u.getIdUsuario(), u.getNombre(),
                    u.getEspecialidad() == null ? "Sin especialidad" : u.getEspecialidad().getNombreEspecialidad(),
                    proyectosPorPersona.get(u.getIdUsuario()).size(), c[0], c[1],
                    c[0] == 0 ? 0 : redondear(c[1] * 100.0 / c[0])));
        }
        filas.sort(Comparator.comparing(FilaEquipo::nombre, String.CASE_INSENSITIVE_ORDER));
        return filas;
    }

    @Transactional
    public HistorialInformeDto registrar(HistorialInformeRequest request) {
        if (!TIPOS.contains(request.tipo())) throw new SolicitudInvalidaException("Tipo de informe no válido.");
        if (!FORMATOS.contains(request.formato())) throw new SolicitudInvalidaException("Formato no válido.");
        Usuario actual = usuarioActual();
        if (actual == null) throw new SolicitudInvalidaException("No hay una sesión válida.");
        Proyecto proyecto = null;
        if (request.idProyecto() != null) {
            proyecto = proyectos.findById(request.idProyecto())
                    .orElseThrow(() -> new RecursoNoEncontradoException("Proyecto no encontrado"));
            Set<Integer> visibles = proyectosVisibles(actual, esAdmin(), participaciones.listarParticipaciones());
            if (!visibles.contains(proyecto.getIdProyecto())) {
                throw new RecursoNoEncontradoException("Proyecto no encontrado");
            }
        }
        Reporte reporte = new Reporte();
        reporte.setTipoReporte(request.tipo());
        reporte.setNombreReporte(nombreInforme(request.tipo()));
        reporte.setFormato(request.formato());
        reporte.setFiltros(request.filtros());
        reporte.setEstado("Generado");
        reporte.setProyecto(proyecto);
        reporte.setUsuarioGenerador(actual);
        return aDto(reportes.save(reporte));
    }

    public List<HistorialInformeDto> historial() {
        Usuario actual = usuarioActual();
        List<Reporte> lista = esAdmin() || actual == null
                ? reportes.historialCompleto() : reportes.historialDeUsuario(actual.getIdUsuario());
        return lista.stream().map(this::aDto).toList();
    }

    public static String nombreInforme(String tipo) {
        return switch (tipo) {
            case "avance" -> "Reporte de avance de proyectos";
            case "tareas" -> "Reporte de tareas";
            case "equipo" -> "Reporte de participación del equipo";
            case "recursos" -> "Reporte de recursos";
            case "estadistico" -> "Reporte estadístico general";
            default -> tipo;
        };
    }

    private HistorialInformeDto aDto(Reporte r) {
        return new HistorialInformeDto(r.getIdReporte(), r.getNombreReporte() != null
                ? r.getNombreReporte() : nombreInforme(r.getTipoReporte()), r.getTipoReporte(),
                r.getUsuarioGenerador().getNombre(), r.getFechaGeneracion(),
                r.getProyecto() == null ? "Todos los proyectos" : r.getProyecto().getNombre(),
                r.getFormato() == null ? "—" : r.getFormato(),
                r.getProyecto() == null ? null : r.getProyecto().getIdProyecto(), r.getFiltros());
    }

    private Set<Integer> proyectosVisibles(Usuario actual, boolean admin, List<ProyectoUsuario> todas) {
        Set<Integer> ids = new HashSet<>();
        if (admin || actual == null) {
            proyectos.findAll().forEach(p -> ids.add(p.getIdProyecto()));
            return ids;
        }
        proyectos.findAll().stream()
                .filter(p -> p.getResponsable().getIdUsuario().equals(actual.getIdUsuario()))
                .forEach(p -> ids.add(p.getIdProyecto()));
        todas.stream().filter(pu -> pu.getId().getIdUsuario().equals(actual.getIdUsuario()))
                .forEach(pu -> ids.add(pu.getId().getIdProyecto()));
        return ids;
    }

    private boolean vencida(Tarea t, LocalDate hoy) {
        return t.getFechaFin() != null && t.getFechaFin().isBefore(hoy) && !"Completada".equals(t.getEstado());
    }

    private boolean enPeriodo(LocalDate fecha, InformeRequest request) {
        if (request.fechaDesde() == null && request.fechaHasta() == null) return true;
        return fecha != null && (request.fechaDesde() == null || !fecha.isBefore(request.fechaDesde()))
                && (request.fechaHasta() == null || !fecha.isAfter(request.fechaHasta()));
    }

    private double redondear(double valor) {
        return Math.round(valor * 10.0) / 10.0;
    }

    private Usuario usuarioActual() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof UsuarioPrincipal p) {
            return usuarios.findById(p.getId()).orElse(null);
        }
        return null;
    }

    private boolean esAdmin() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null && auth.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
    }
}