package com.gestionproyectos.service;

import com.gestionproyectos.config.UsuarioPrincipal;
import com.gestionproyectos.dto.NotificacionDto;
import com.gestionproyectos.config.HandshakeSesionInterceptor;
import jakarta.servlet.http.HttpSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.ConcurrentWebSocketSessionDecorator;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

@Component
public class AvisosTiempoReal extends TextWebSocketHandler {
    private static final Logger logger = LoggerFactory.getLogger(AvisosTiempoReal.class);
    private final Map<Integer, Set<WebSocketSession>> porUsuario = new ConcurrentHashMap<>();

    // Opcional: en las pruebas unitarias (new AvisosTiempoReal()) puede ser nulo.
    private NotificacionServicio notificaciones;

    @Autowired(required = false)
    public void setNotificaciones(NotificacionServicio notificaciones) {
        this.notificaciones = notificaciones;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        Integer id = usuarioAutenticado(session);
        if (id == null || !sesionHttpVigente(session)) {
            session.close(CloseStatus.POLICY_VIOLATION);
            return;
        }
        porUsuario.computeIfAbsent(id, ignored -> ConcurrentHashMap.newKeySet())
                .add(new ConcurrentWebSocketSessionDecorator(session, 10_000, 16_384));
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        retirar(session);
    }

    @Override
    public void handleTransportError(WebSocketSession session, Throwable exception) throws Exception {
        retirar(session);
        session.close(CloseStatus.SERVER_ERROR);
    }

    // No se aceptan mensajes ni identificadores de destinatario elegidos por clientes.
    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        session.close(CloseStatus.POLICY_VIOLATION);
    }

    public void proyectoCambiado() {
        despuesDelCommit(() -> publicarATodos("{\"tipo\":\"datos_actualizados\",\"recurso\":\"proyectos\"}"));
    }

    public void tareaCambiada() {
        despuesDelCommit(() -> publicarATodos("{\"tipo\":\"datos_actualizados\",\"recurso\":\"tareas\"}"));
    }

    public void equipoCambiado() {
        despuesDelCommit(() -> publicarATodos("{\"tipo\":\"datos_actualizados\",\"recurso\":\"equipo\"}"));
    }

    public void tareaAsignada(Integer idUsuario, Integer idTarea) {
        if (idUsuario == null || idTarea == null) return;
        // Se guarda la notificación antes del aviso: al recibirlo, el navegador ya la encuentra.
        guardarYAvisar(() -> notificaciones.notificarAsignacion(idTarea), false);
        despuesDelCommit(() -> publicarAUsuario(idUsuario, "{\"tipo\":\"tarea_asignada\","
                + "\"idTarea\":" + idTarea + ",\"mensaje\":\"Se te asignó una tarea.\"}"));
    }

    // ---- Notificaciones guardadas (campana, historial y recordatorios) ----

    public void estadoTareaCambiado(Integer idTarea) {
        if (idTarea == null) return;
        guardarYAvisar(() -> notificaciones.notificarCambioEstado(idTarea), true);
    }

    public void proyectoCreado(Integer idProyecto) {
        if (idProyecto == null) return;
        guardarYAvisar(() -> notificaciones.notificarProyectoNuevo(idProyecto), true);
    }

    public void usuarioAgregadoAProyecto(Integer idProyecto, Integer idUsuario) {
        if (idProyecto == null || idUsuario == null) return;
        guardarYAvisar(() -> notificaciones.notificarUsuarioAgregado(idProyecto, idUsuario), true);
    }

    public void proyectoModificado(Integer idProyecto, List<Integer> excluir) {
        if (idProyecto == null) return;
        guardarYAvisar(() -> notificaciones.notificarProyectoModificado(idProyecto, excluir), true);
    }

    public void recursoAsignado(Integer idProyecto, String recurso) {
        if (idProyecto == null || recurso == null) return;
        guardarYAvisar(() -> notificaciones.notificarRecursoAsignado(idProyecto, recurso), true);
    }

    /** Envía por WebSocket avisos ya guardados (por ejemplo, los recordatorios programados). */
    public void notificacionesNuevas(List<NotificacionDto> nuevas) {
        if (nuevas == null || nuevas.isEmpty()) return;
        despuesDelCommit(() -> {
            for (NotificacionDto n : nuevas) {
                publicarAUsuario(n.idUsuario(), "{\"tipo\":\"notificacion\",\"categoria\":\""
                        + json(n.tipo()) + "\",\"id\":" + n.id() + ",\"titulo\":\""
                        + json(n.titulo()) + "\",\"mensaje\":\"" + json(n.mensaje()) + "\"}");
            }
        });
    }

    // Un error al guardar un aviso nunca debe impedir la operación principal del usuario.
    private void guardarYAvisar(Supplier<List<NotificacionDto>> crear, boolean enviar) {
        if (notificaciones == null) return;
        try {
            List<NotificacionDto> nuevas = crear.get();
            if (enviar) notificacionesNuevas(nuevas);
        } catch (RuntimeException e) {
            logger.warn("No se pudo guardar la notificación", e);
        }
    }

    private static String json(String texto) {
        if (texto == null) return "";
        StringBuilder salida = new StringBuilder();
        for (char c : texto.toCharArray()) {
            switch (c) {
                case '"' -> salida.append("\\\"");
                case '\\' -> salida.append("\\\\");
                case '\n' -> salida.append("\\n");
                case '\r' -> salida.append("\\r");
                case '\t' -> salida.append("\\t");
                default -> {
                    if (c < 0x20) salida.append(String.format("\\u%04x", (int) c));
                    else salida.append(c);
                }
            }
        }
        return salida.toString();
    }

    private void despuesDelCommit(Runnable publicar) {
        if (TransactionSynchronizationManager.isSynchronizationActive()
                && TransactionSynchronizationManager.isActualTransactionActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() { publicar.run(); }
            });
        } else {
            publicar.run();
        }
    }

    private Integer usuarioAutenticado(WebSocketSession session) {
        return session.getPrincipal() instanceof Authentication auth
                && auth.isAuthenticated() && auth.getPrincipal() instanceof UsuarioPrincipal usuario
                ? usuario.getId() : null;
    }

    private void publicarATodos(String mensaje) {
        for (Integer id : porUsuario.keySet()) publicarAUsuario(id, mensaje);
    }

    private void publicarAUsuario(Integer id, String mensaje) {
        for (WebSocketSession session : porUsuario.getOrDefault(id, Set.of())) {
            if (!session.isOpen() || !sesionHttpVigente(session)) {
                retirar(session);
                if (session.isOpen()) {
                    try { session.close(CloseStatus.POLICY_VIOLATION); } catch (IOException ignored) { }
                }
                continue;
            }
            try {
                session.sendMessage(new TextMessage(mensaje));
            } catch (IOException | IllegalStateException e) {
                logger.debug("No se pudo entregar aviso WebSocket", e);
                retirar(session);
                try { session.close(CloseStatus.SERVER_ERROR); } catch (IOException ignored) { }
            }
        }
    }

    private void retirar(WebSocketSession session) {
        Integer id = usuarioAutenticado(session);
        if (id == null) return;
        Set<WebSocketSession> sesiones = porUsuario.get(id);
        if (sesiones != null) {
            sesiones.removeIf(actual -> actual.getId().equals(session.getId()));
            if (sesiones.isEmpty()) porUsuario.remove(id, sesiones);
        }
    }

    private boolean sesionHttpVigente(WebSocketSession session) {
        Object sesion = session.getAttributes().get(HandshakeSesionInterceptor.SESION_HTTP);
        if (!(sesion instanceof HttpSession http)) return false;
        try {
            http.getCreationTime(); // Una sesión invalidada lanza IllegalStateException.
            return true;
        } catch (IllegalStateException e) {
            return false;
        }
    }
}