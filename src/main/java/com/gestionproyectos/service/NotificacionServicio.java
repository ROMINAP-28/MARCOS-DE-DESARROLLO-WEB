package com.gestionproyectos.service;

import com.gestionproyectos.dto.NotificacionDto;
import com.gestionproyectos.exception.RecursoNoEncontradoException;
import com.gestionproyectos.exception.SolicitudInvalidaException;
import com.gestionproyectos.config.UsuarioPrincipal;
import com.gestionproyectos.model.Notificacion;
import com.gestionproyectos.model.Proyecto;
import com.gestionproyectos.model.ProyectoUsuario;
import com.gestionproyectos.model.Tarea;
import com.gestionproyectos.model.Usuario;
import com.gestionproyectos.repository.NotificacionRepository;
import com.gestionproyectos.repository.ProyectoRepository;
import com.gestionproyectos.repository.ProyectoUsuarioRepository;
import com.gestionproyectos.repository.TareaRepository;
import com.gestionproyectos.repository.UsuarioRepository;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Crea, consulta y administra las notificaciones de cada usuario.
 * Cada persona solo puede ver, marcar o eliminar sus propias notificaciones.
 */
@Service
@Transactional
public class NotificacionServicio {

    private static final Map<String, String> TITULOS = new LinkedHashMap<>();
    static {
        TITULOS.put(Notificacion.NUEVA_ASIGNACION, "Nueva asignación");
        TITULOS.put(Notificacion.TAREA_POR_VENCER, "Tarea próxima a vencer");
        TITULOS.put(Notificacion.TAREA_VENCIDA, "Tarea vencida");
        TITULOS.put(Notificacion.CAMBIO_ESTADO, "Cambio de estado");
        TITULOS.put(Notificacion.NUEVO_PROYECTO, "Nuevo proyecto");
        TITULOS.put(Notificacion.PROYECTO_MODIFICADO, "Modificación de proyecto");
        TITULOS.put(Notificacion.RECURSO_ASIGNADO, "Recursos asignados");
    }

    private final NotificacionRepository notificaciones;
    private final UsuarioRepository usuarios;
    private final TareaRepository tareas;
    private final ProyectoRepository proyectos;
    private final ProyectoUsuarioRepository participaciones;

    public NotificacionServicio(NotificacionRepository notificaciones, UsuarioRepository usuarios,
                                TareaRepository tareas, ProyectoRepository proyectos,
                                ProyectoUsuarioRepository participaciones) {
        this.notificaciones = notificaciones;
        this.usuarios = usuarios;
        this.tareas = tareas;
        this.proyectos = proyectos;
        this.participaciones = participaciones;
    }

    // ---------------- consulta y administración (cada usuario, lo suyo) ----------------

    @Transactional(readOnly = true)
    public List<NotificacionDto> listar(Integer idUsuario, String tipo, boolean soloNoLeidas) {
        if (tipo != null && !tipo.isBlank() && !TITULOS.containsKey(tipo)) {
            throw new SolicitudInvalidaException("Tipo de notificación no válido.");
        }
        return notificaciones.findByUsuario_IdUsuarioOrderByFechaCreacionDescIdNotificacionDesc(idUsuario)
                .stream()
                .filter(n -> tipo == null || tipo.isBlank() || tipo.equals(n.getTipo()))
                .filter(n -> !soloNoLeidas || !Boolean.TRUE.equals(n.getLeido()))
                .map(this::aDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public long contarNoLeidas(Integer idUsuario) {
        return notificaciones.countByUsuario_IdUsuarioAndLeidoFalse(idUsuario);
    }

    public NotificacionDto marcarLeida(Integer idUsuario, Integer idNotificacion) {
        Notificacion n = propia(idUsuario, idNotificacion);
        n.setLeido(true);
        return aDto(notificaciones.save(n));
    }

    public int marcarTodasLeidas(Integer idUsuario) {
        return notificaciones.marcarTodasLeidas(idUsuario);
    }

    public void eliminar(Integer idUsuario, Integer idNotificacion) {
        notificaciones.delete(propia(idUsuario, idNotificacion));
    }

    public int eliminarLeidas(Integer idUsuario) {
        return notificaciones.eliminarLeidas(idUsuario);
    }

    private Notificacion propia(Integer idUsuario, Integer idNotificacion) {
        return notificaciones.findByIdNotificacionAndUsuario_IdUsuario(idNotificacion, idUsuario)
                .orElseThrow(() -> new RecursoNoEncontradoException("Notificación no encontrada"));
    }

    // ---------------- generación de avisos ----------------

    /** Nueva asignación: avisa a quien recibe la tarea. */
    public List<NotificacionDto> notificarAsignacion(Integer idTarea) {
        Tarea tarea = tareas.findById(idTarea).orElse(null);
        if (tarea == null) return List.of();
        Usuario responsable = tarea.getResponsable();
        if (esActor(responsable.getIdUsuario())) return List.of();
        String mensaje = "Se te asignó la tarea «" + tarea.getNombre() + "» del proyecto «"
                + tarea.getProyecto().getNombre() + "».";
        return List.of(aDto(crear(responsable, Notificacion.NUEVA_ASIGNACION, mensaje, tarea,
                tarea.getProyecto().getIdProyecto())));
    }

    /** Cambio de estado: solo cuando pasa a «En progreso» o «Completada». */
    public List<NotificacionDto> notificarCambioEstado(Integer idTarea) {
        Tarea tarea = tareas.findById(idTarea).orElse(null);
        if (tarea == null) return List.of();
        String estado = tarea.getEstado();
        if (!"En progreso".equals(estado) && !"Completada".equals(estado)) return List.of();

        Map<Integer, Usuario> destinatarios = new LinkedHashMap<>();
        destinatarios.put(tarea.getResponsable().getIdUsuario(), tarea.getResponsable());
        Usuario lider = tarea.getProyecto().getResponsable();
        destinatarios.putIfAbsent(lider.getIdUsuario(), lider);

        String mensaje = "La tarea «" + tarea.getNombre() + "» pasó a «" + estado + "».";
        List<NotificacionDto> creadas = new ArrayList<>();
        for (Usuario usuario : destinatarios.values()) {
            if (esActor(usuario.getIdUsuario())) continue;
            creadas.add(aDto(crear(usuario, Notificacion.CAMBIO_ESTADO, mensaje, tarea,
                    tarea.getProyecto().getIdProyecto())));
        }
        return creadas;
    }

    /** Nuevo proyecto: avisa a quienes fueron agregados al crearlo. */
    public List<NotificacionDto> notificarProyectoNuevo(Integer idProyecto) {
        Proyecto proyecto = proyectos.findById(idProyecto).orElse(null);
        if (proyecto == null) return List.of();
        String mensaje = "Fuiste agregado al proyecto «" + proyecto.getNombre() + "».";
        List<NotificacionDto> creadas = new ArrayList<>();
        for (ProyectoUsuario miembro : participaciones.buscarPorProyecto(idProyecto)) {
            Usuario usuario = miembro.getUsuario();
            if (esActor(usuario.getIdUsuario())) continue;
            creadas.add(aDto(crear(usuario, Notificacion.NUEVO_PROYECTO, mensaje, null, idProyecto)));
        }
        return creadas;
    }

    /** Nuevo proyecto: avisa a una persona agregada más tarde a un proyecto existente. */
    public List<NotificacionDto> notificarUsuarioAgregado(Integer idProyecto, Integer idUsuario) {
        Proyecto proyecto = proyectos.findById(idProyecto).orElse(null);
        Usuario usuario = idUsuario == null ? null : usuarios.findById(idUsuario).orElse(null);
        if (proyecto == null || usuario == null || esActor(usuario.getIdUsuario())) return List.of();
        String mensaje = "Fuiste agregado al proyecto «" + proyecto.getNombre() + "».";
        return List.of(aDto(crear(usuario, Notificacion.NUEVO_PROYECTO, mensaje, null, idProyecto)));
    }

    /** Modificación de proyecto: avisa al equipo, salvo a quien lo modificó y a quienes se excluyan. */
    public List<NotificacionDto> notificarProyectoModificado(Integer idProyecto, List<Integer> excluir) {
        Proyecto proyecto = proyectos.findById(idProyecto).orElse(null);
        if (proyecto == null) return List.of();
        String mensaje = "El proyecto «" + proyecto.getNombre() + "» fue modificado.";
        List<NotificacionDto> creadas = new ArrayList<>();
        for (ProyectoUsuario miembro : participaciones.buscarPorProyecto(idProyecto)) {
            Usuario usuario = miembro.getUsuario();
            if (esActor(usuario.getIdUsuario())
                    || (excluir != null && excluir.contains(usuario.getIdUsuario()))) continue;
            creadas.add(aDto(crear(usuario, Notificacion.PROYECTO_MODIFICADO, mensaje, null, idProyecto)));
        }
        return creadas;
    }

    /** Recursos asignados: avisa al equipo cuando se agrega un recurso al proyecto. */
    public List<NotificacionDto> notificarRecursoAsignado(Integer idProyecto, String recurso) {
        Proyecto proyecto = proyectos.findById(idProyecto).orElse(null);
        if (proyecto == null) return List.of();
        String mensaje = "Se asignó el recurso «" + recurso + "» al proyecto «" + proyecto.getNombre() + "».";
        List<NotificacionDto> creadas = new ArrayList<>();
        for (ProyectoUsuario miembro : participaciones.buscarPorProyecto(idProyecto)) {
            Usuario usuario = miembro.getUsuario();
            if (esActor(usuario.getIdUsuario())) continue;
            creadas.add(aDto(crear(usuario, Notificacion.RECURSO_ASIGNADO, mensaje, null, idProyecto)));
        }
        return creadas;
    }

    /**
     * Recordatorios automáticos (los ejecuta el planificador):
     * - Tarea próxima a vencer: la fecha límite es hoy o mañana (24 horas o menos).
     * - Tarea vencida: la fecha límite ya pasó y la tarea no está completada.
     * Cada aviso se genera una sola vez por tarea y persona.
     */
    public List<NotificacionDto> generarRecordatorios(LocalDateTime ahora) {
        LocalDate hoy = ahora.toLocalDate();
        LocalDate manana = hoy.plusDays(1);
        List<NotificacionDto> creadas = new ArrayList<>();
        for (Tarea tarea : tareas.findAll()) {
            if ("Completada".equals(tarea.getEstado()) || tarea.getFechaFin() == null) continue;
            Usuario responsable = tarea.getResponsable();
            LocalDate limite = tarea.getFechaFin();
            String tipo = null;
            String mensaje = null;
            if (limite.isBefore(hoy)) {
                tipo = Notificacion.TAREA_VENCIDA;
                mensaje = "La tarea «" + tarea.getNombre() + "» venció el " + formato(limite) + ".";
            } else if (!limite.isAfter(manana)) {
                tipo = Notificacion.TAREA_POR_VENCER;
                mensaje = "La tarea «" + tarea.getNombre() + "» vence "
                        + (limite.equals(hoy) ? "hoy" : "mañana") + " (" + formato(limite) + ").";
            }
            if (tipo == null) continue;
            if (notificaciones.existsByUsuario_IdUsuarioAndTarea_IdTareaAndTipo(
                    responsable.getIdUsuario(), tarea.getIdTarea(), tipo)) continue;
            creadas.add(aDto(crear(responsable, tipo, mensaje, tarea,
                    tarea.getProyecto().getIdProyecto())));
        }
        return creadas;
    }

    // ---------------- helpers ----------------

    private Notificacion crear(Usuario usuario, String tipo, String mensaje, Tarea tarea, Integer idProyecto) {
        Notificacion n = new Notificacion();
        n.setUsuario(usuario);
        n.setTipo(tipo);
        n.setMensaje(mensaje.length() > 255 ? mensaje.substring(0, 252) + "..." : mensaje);
        n.setTarea(tarea);
        n.setIdProyecto(idProyecto);
        n.setLeido(false);
        return notificaciones.save(n);
    }

    private boolean esActor(Integer idUsuario) {
        var autenticacion = SecurityContextHolder.getContext().getAuthentication();
        return autenticacion != null && autenticacion.getPrincipal() instanceof UsuarioPrincipal actual
                && Objects.equals(actual.getId(), idUsuario);
    }

    private String formato(LocalDate fecha) {
        return String.format("%02d/%02d/%d", fecha.getDayOfMonth(), fecha.getMonthValue(), fecha.getYear());
    }

    private NotificacionDto aDto(Notificacion n) {
        return new NotificacionDto(n.getIdNotificacion(), n.getUsuario().getIdUsuario(), n.getTipo(),
                TITULOS.getOrDefault(n.getTipo(), "Notificación"), n.getMensaje(),
                Boolean.TRUE.equals(n.getLeido()), n.getFechaCreacion(),
                n.getTarea() == null ? null : n.getTarea().getIdTarea(), n.getIdProyecto());
    }
}