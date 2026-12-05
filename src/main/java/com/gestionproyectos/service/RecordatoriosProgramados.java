package com.gestionproyectos.service;

import com.gestionproyectos.dto.NotificacionDto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Recordatorios automáticos con Spring Scheduler: revisa las fechas límite de las tareas,
 * guarda los avisos y los envía en tiempo real por WebSocket a quienes estén conectados.
 */
@Component
public class RecordatoriosProgramados {

    private static final Logger logger = LoggerFactory.getLogger(RecordatoriosProgramados.class);

    private final NotificacionServicio notificaciones;
    private final AvisosTiempoReal avisos;

    public RecordatoriosProgramados(NotificacionServicio notificaciones, AvisosTiempoReal avisos) {
        this.notificaciones = notificaciones;
        this.avisos = avisos;
    }

    // Cada 10 minutos (configurable con app.recordatorios.intervalo-ms).
    @Scheduled(fixedDelayString = "${app.recordatorios.intervalo-ms:600000}",
            initialDelayString = "${app.recordatorios.retraso-inicial-ms:30000}")
    public void revisarFechasLimite() {
        try {
            List<NotificacionDto> nuevas = notificaciones.generarRecordatorios(LocalDateTime.now());
            if (!nuevas.isEmpty()) {
                logger.info("Recordatorios generados: {}", nuevas.size());
                avisos.notificacionesNuevas(nuevas);
            }
        } catch (RuntimeException e) {
            logger.warn("No se pudieron generar los recordatorios", e);
        }
    }
}