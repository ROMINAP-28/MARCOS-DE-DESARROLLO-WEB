package com.gestionproyectos.service;

import com.gestionproyectos.model.Proyecto;
import com.gestionproyectos.repository.TareaRepository;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class AvanceProyectoServicio {
    private final TareaRepository tareas;

    public AvanceProyectoServicio(TareaRepository tareas) {
        this.tareas = tareas;
    }

    public Map<Integer, Integer> porProyecto(List<Proyecto> proyectos) {
        if (proyectos.isEmpty()) return Map.of();

        var ids = proyectos.stream().map(Proyecto::getIdProyecto).toList();
        Map<Integer, Long> totales = new HashMap<>();
        Map<Integer, Long> completadas = new HashMap<>();
        for (var grupo : tareas.contarPorProyectoYEstado(ids)) {
            totales.merge(grupo.getIdProyecto(), grupo.getCantidad(), Long::sum);
            if ("Completada".equals(grupo.getEstado())) {
                completadas.put(grupo.getIdProyecto(), grupo.getCantidad());
            }
        }

        Map<Integer, Integer> avances = new HashMap<>();
        for (Integer id : ids) {
            avances.put(id, porcentaje(completadas.getOrDefault(id, 0L), totales.getOrDefault(id, 0L)));
        }
        return avances;
    }

    private int porcentaje(long completadas, long total) {
        if (completadas == 0) return 0;
        if (completadas == total) return 100;
        // Al mostrar enteros, reservar 0 y 100 para los extremos reales.
        return Math.clamp(Math.round(100.0 * completadas / total), 1, 99);
    }
}
