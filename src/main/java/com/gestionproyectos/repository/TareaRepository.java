package com.gestionproyectos.repository;

import com.gestionproyectos.model.Tarea;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface TareaRepository extends JpaRepository<Tarea, Integer> {

    List<Tarea> findAllByOrderByIdTareaDesc();
    long countByEstado(String estado);

    long countByProyecto_IdProyectoAndResponsable_IdUsuario(Integer idProyecto, Integer idUsuario);

    @Query("""
            select t.proyecto.idProyecto as idProyecto, t.estado as estado, count(t) as cantidad
            from Tarea t
            where t.proyecto.idProyecto in :ids
            group by t.proyecto.idProyecto, t.estado
            """)
    List<ConteoPorEstado> contarPorProyectoYEstado(@Param("ids") Collection<Integer> ids);

    interface ConteoPorEstado {
        Integer getIdProyecto();
        String getEstado();
        long getCantidad();
    }
}
