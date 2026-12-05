package com.gestionproyectos.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** Datos reales de la base para construir pantalla, PDF y Excel de los informes. */
public record InformeDto(String proyecto, LocalDate fechaDesde, LocalDate fechaHasta,
                         LocalDateTime generado, String generadoPor, Kpis kpis,
                         List<FilaProyecto> proyectos, List<FilaTarea> tareas,
                         List<FilaEquipo> equipo, List<FilaRecurso> recursos) {

    public record Kpis(long totalProyectos, long proyectosActivos, long proyectosFinalizados,
                       long totalTareas, long tareasCompletadas, long tareasPendientes,
                       long tareasEnProgreso, long tareasVencidas, double porcentajeCompletadas) {
    }

    public record FilaProyecto(Integer id, String nombre, String responsable, LocalDate fechaInicio,
                               LocalDate fechaFin, double avance, String estado, long tareasTotales) {
    }

    public record FilaTarea(Integer id, String nombre, String proyecto, String responsable,
                            String prioridad, String estado, LocalDate fechaFin, boolean vencida) {
    }

    public record FilaEquipo(Integer id, String nombre, String especialidad, long proyectosAsignados,
                             long tareasAsignadas, long tareasCompletadas, double cumplimiento) {
    }

    public record FilaRecurso(Integer id, String nombre, String tipo, String proyecto,
                              long cantidad, String estado) {
    }
}