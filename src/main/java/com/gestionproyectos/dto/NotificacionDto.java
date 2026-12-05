package com.gestionproyectos.dto;

import java.time.LocalDateTime;

/** Vista de una notificación para la campana y el historial. */
public record NotificacionDto(Integer id, Integer idUsuario, String tipo, String titulo, String mensaje,
                              boolean leida, LocalDateTime fecha,
                              Integer idTarea, Integer idProyecto) {}