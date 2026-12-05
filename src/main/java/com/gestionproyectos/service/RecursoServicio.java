package com.gestionproyectos.service;

import com.gestionproyectos.config.AccesoProyecto;
import com.gestionproyectos.dto.RecursoDto;
import com.gestionproyectos.dto.RecursoRequest;
import com.gestionproyectos.exception.RecursoNoEncontradoException;
import com.gestionproyectos.model.Proyecto;
import com.gestionproyectos.model.Recurso;
import com.gestionproyectos.repository.ProyectoRepository;
import com.gestionproyectos.repository.RecursoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;

@Service
@Transactional
public class RecursoServicio {
    private final RecursoRepository recursos;
    private final ProyectoRepository proyectos;
    private final AccesoProyecto acceso;

    public RecursoServicio(RecursoRepository recursos, ProyectoRepository proyectos, AccesoProyecto acceso) {
        this.recursos = recursos;
        this.proyectos = proyectos;
        this.acceso = acceso;
    }

    /** Solo los recursos de proyectos que la persona puede ver. */
    @Transactional(readOnly = true)
    public List<RecursoDto> listar() {
        return recursos.findAll().stream()
                .filter(r -> acceso.veProyectoPorId(r.getProyecto().getIdProyecto()))
                .sorted(Comparator.comparing(Recurso::getIdRecurso))
                .map(this::aDto).toList();
    }

    public RecursoDto agregar(RecursoRequest request) {
        Proyecto proyecto = proyectos.findById(request.idProyecto())
                .orElseThrow(() -> new RecursoNoEncontradoException("Proyecto no encontrado"));
        Recurso recurso = new Recurso();
        recurso.setNombreRecurso(request.nombre().trim());
        recurso.setTipoRecurso(request.tipo().trim());
        recurso.setCantidad(request.cantidad());
        recurso.setProyecto(proyecto);
        return aDto(recursos.save(recurso));
    }

    public RecursoDto actualizar(Integer id, RecursoRequest request) {
        Recurso recurso = recursos.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Recurso no encontrado"));
        recurso.setNombreRecurso(request.nombre().trim());
        recurso.setTipoRecurso(request.tipo().trim());
        recurso.setCantidad(request.cantidad());
        return aDto(recursos.save(recurso));
    }

    @Transactional(readOnly = true)
    public Integer idProyectoDe(Integer idRecurso) {
        return recursos.findById(idRecurso).map(r -> r.getProyecto().getIdProyecto()).orElse(null);
    }

    public void eliminar(Integer id) {
        Recurso recurso = recursos.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Recurso no encontrado"));
        recursos.delete(recurso);
    }

    private RecursoDto aDto(Recurso r) {
        return new RecursoDto(r.getIdRecurso(), r.getNombreRecurso(), r.getTipoRecurso(), r.getCantidad(),
                r.getProyecto().getIdProyecto(), r.getProyecto().getNombre());
    }
}