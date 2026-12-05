package com.gestionproyectos.config;

import com.gestionproyectos.dto.ParticipacionDto;
import com.gestionproyectos.dto.ProyectoDto;
import com.gestionproyectos.dto.ProyectoRequest;
import com.gestionproyectos.dto.TareaDto;
import com.gestionproyectos.dto.TareaRequest;
import com.gestionproyectos.model.Proyecto;
import com.gestionproyectos.model.Tarea;
import com.gestionproyectos.model.Usuario;
import com.gestionproyectos.repository.ProyectoRepository;
import com.gestionproyectos.repository.ProyectoUsuarioRepository;
import com.gestionproyectos.repository.TareaRepository;
import com.gestionproyectos.repository.UsuarioRepository;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Component("accesoProyecto")
public class AccesoProyecto {
    private final ProyectoRepository proyectos;
    private final TareaRepository tareas;
    private final UsuarioRepository usuarios;
    private final ProyectoUsuarioRepository participaciones;

    public AccesoProyecto(ProyectoRepository proyectos, TareaRepository tareas,
                          UsuarioRepository usuarios, ProyectoUsuarioRepository participaciones) {
        this.proyectos = proyectos;
        this.tareas = tareas;
        this.usuarios = usuarios;
        this.participaciones = participaciones;
    }

    public boolean esUsuario(Integer id) {
        return id != null && Objects.equals(id, idActual());
    }

    /** El rol ADMIN (Administrador) puede operar sobre cualquier proyecto. */
    public boolean esAdmin() {
        var autenticacion = SecurityContextHolder.getContext().getAuthentication();
        return autenticacion != null && autenticacion.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
    }

    public boolean puedeCrearProyecto(ProyectoRequest request) {
        // Las solicitudes nuevas deben identificar al responsable por ID; el nombre no otorga permiso.
        // El administrador puede crear proyectos designando a cualquier responsable.
        return request != null && (esAdmin() ? request.idResponsable() != null
                : esUsuario(request.idResponsable()));
    }

    public boolean esResponsable(Integer idProyecto) {
        if (idProyecto == null) return false;
        return proyectos.findById(idProyecto)
                .map(p -> esAdmin() || esUsuario(p.getResponsable().getIdUsuario())).orElse(false);
    }

    public boolean esResponsableDeAlgunProyecto() {
        if (esAdmin()) return true;
        return idActual() != null && proyectos.findAll().stream()
                .anyMatch(p -> esUsuario(p.getResponsable().getIdUsuario()));
    }

    public boolean puedeCrearTarea(TareaRequest request) {
        if (request == null || request.idProyecto() == null || request.idResponsable() == null) return false;
        Proyecto proyecto = proyectos.findById(request.idProyecto()).orElse(null);
        if (proyecto == null || !esResponsable(proyecto.getIdProyecto())) return false;
        Usuario responsable = usuarios.findById(request.idResponsable()).orElse(null);
        return responsable != null && participaciones.buscarPorProyecto(proyecto.getIdProyecto()).stream()
                .anyMatch(p -> p.getUsuario().getIdUsuario().equals(responsable.getIdUsuario())
                        && "Activo".equals(p.getEstado()));
    }

    public boolean esResponsableDeTarea(Integer idTarea) {
        Tarea tarea = tarea(idTarea);
        return tarea != null && esResponsable(tarea.getProyecto().getIdProyecto());
    }

    public boolean puedeCambiarEstado(Integer idTarea) {
        Tarea tarea = tarea(idTarea);
        return tarea != null && (esResponsable(tarea.getProyecto().getIdProyecto())
                || (esUsuario(tarea.getResponsable().getIdUsuario())
                    && veProyectoPorId(tarea.getProyecto().getIdProyecto())));
    }

    /** Lectura de tareas del proyecto propio o de un proyecto con participación activa. */
    public boolean puedeVerTarea(Integer idTarea) {
        Tarea tarea = tarea(idTarea);
        return tarea != null && veProyectoPorId(tarea.getProyecto().getIdProyecto());
    }

    /** Administrar recursos: administrador o responsable (líder) del proyecto. */
    public boolean puedeAdministrarRecursos(Integer idProyecto) {
        return esResponsable(idProyecto);
    }

    // ---- Visibilidad de lectura: el Usuario solo ve lo suyo; el Administrador ve todo ----

    public boolean veProyecto(ProyectoDto p) {
        if (p == null) return false;
        if (esAdmin()) return true;
        Integer yo = idActual();
        return yo != null && (Objects.equals(yo, p.idResponsable())
                || (p.idsIntegrantes() != null && p.idsIntegrantes().contains(yo)));
    }

    public boolean veProyectoPorId(Integer idProyecto) {
        if (idProyecto == null) return false;
        if (esAdmin()) return true;
        Integer yo = idActual();
        return yo != null && proyectos.idsVisibles(yo).contains(idProyecto);
    }

    public boolean veTarea(TareaDto t) {
        if (t == null) return false;
        if (esAdmin()) return true;
        return esUsuario(t.idResponsable()) || esResponsable(t.idProyecto());
    }

    public boolean veParticipacion(ParticipacionDto p) {
        return p != null && veProyectoPorId(p.idProyecto());
    }

    public List<ProyectoDto> filtrarProyectos(List<ProyectoDto> lista) {
        return lista == null ? List.of() : lista.stream().filter(this::veProyecto).toList();
    }

    public List<TareaDto> filtrarTareas(List<TareaDto> lista) {
        if (lista == null) return List.of();
        Map<Integer, Boolean> lideres = new HashMap<>();
        boolean admin = esAdmin();
        return lista.stream().filter(t -> admin || esUsuario(t.idResponsable())
                || lideres.computeIfAbsent(t.idProyecto(), this::esResponsable)).toList();
    }

    public List<ParticipacionDto> filtrarParticipaciones(List<ParticipacionDto> lista) {
        if (lista == null) return List.of();
        Map<Integer, Boolean> visibles = new HashMap<>();
        return lista.stream().filter(p -> visibles.computeIfAbsent(p.idProyecto(), this::veProyectoPorId)).toList();
    }

    private Tarea tarea(Integer id) {
        return id == null ? null : tareas.findById(id).orElse(null);
    }

    private Integer idActual() {
        Object principal = SecurityContextHolder.getContext().getAuthentication() == null ? null
                : SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        return principal instanceof UsuarioPrincipal usuario ? usuario.getId() : null;
    }
}
