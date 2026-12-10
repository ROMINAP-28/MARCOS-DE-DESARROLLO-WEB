
package com.gestionproyectos.Controller;

import com.gestionproyectos.Reportes.ExportadorExcel;
import com.gestionproyectos.Reportes.ExportadorPdf;
import com.gestionproyectos.config.UsuarioPrincipal;
import com.gestionproyectos.dto.NotificacionDto;
import com.gestionproyectos.repository.NotificacionRepository;
import com.gestionproyectos.service.NotificacionServicio;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * Notificaciones del usuario autenticado. El identificador del usuario sale siempre de
 * la sesión o del token, nunca de la solicitud: nadie puede leer avisos ajenos.
 */
@RestController
@RequestMapping("/api/miembro3/notificaciones")
public class NotificacionController {

    private final NotificacionServicio servicio;
    private final NotificacionRepository notificaciones;

    private final ExportadorPdf exportadorPdf = new ExportadorPdf();
    private final ExportadorExcel exportadorExcel = new ExportadorExcel();

    public NotificacionController(NotificacionServicio servicio,
            NotificacionRepository notificaciones) {
        this.servicio = servicio;
        this.notificaciones = notificaciones;
    }

    // GET /api/miembro3/notificaciones?tipo=CAMBIO_ESTADO&soloNoLeidas=true
    @GetMapping
    public List<NotificacionDto> listar(
            @AuthenticationPrincipal UsuarioPrincipal usuario,
            @RequestParam(required = false) String tipo,
            @RequestParam(defaultValue = "false") boolean soloNoLeidas) {

        return servicio.listar(usuario.getId(), tipo, soloNoLeidas);
    }

    // GET /api/miembro3/notificaciones/excel
    @GetMapping("/excel")
    @Transactional(readOnly = true)
    public ResponseEntity<byte[]> exportarExcel(
            @AuthenticationPrincipal UsuarioPrincipal usuario) throws IOException {

        byte[] archivo = exportadorExcel.generar(
                "Notificaciones",
                columnasExportacion(),
                filasExportacion(usuario.getId())
        );

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=notificaciones.xlsx")
                .contentType(MediaType.parseMediaType(
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(archivo);
    }

    // GET /api/miembro3/notificaciones/pdf
    @GetMapping("/pdf")
    @Transactional(readOnly = true)
    public ResponseEntity<byte[]> exportarPdf(
            @AuthenticationPrincipal UsuarioPrincipal usuario) {

        byte[] archivo = exportadorPdf.generar(
                "Reporte de notificaciones",
                columnasExportacion(),
                filasExportacion(usuario.getId())
        );

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=notificaciones.pdf")
                .contentType(MediaType.APPLICATION_PDF)
                .body(archivo);
    }

    // GET /api/miembro3/notificaciones/contador
    @GetMapping("/contador")
    public Map<String, Long> contador(
            @AuthenticationPrincipal UsuarioPrincipal usuario) {

        return Map.of("noLeidas", servicio.contarNoLeidas(usuario.getId()));
    }

    // PATCH /api/miembro3/notificaciones/5/leida
    @PatchMapping("/{id}/leida")
    public NotificacionDto marcarLeida(
            @AuthenticationPrincipal UsuarioPrincipal usuario,
            @PathVariable Integer id) {

        return servicio.marcarLeida(usuario.getId(), id);
    }

    // PATCH /api/miembro3/notificaciones/leidas
    @PatchMapping("/leidas")
    public Map<String, Integer> marcarTodasLeidas(
            @AuthenticationPrincipal UsuarioPrincipal usuario) {

        return Map.of("actualizadas",
                servicio.marcarTodasLeidas(usuario.getId()));
    }

    // DELETE /api/miembro3/notificaciones/5
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(
            @AuthenticationPrincipal UsuarioPrincipal usuario,
            @PathVariable Integer id) {

        servicio.eliminar(usuario.getId(), id);
    }

    // DELETE /api/miembro3/notificaciones/leidas
    @DeleteMapping("/leidas")
    public Map<String, Integer> eliminarLeidas(
            @AuthenticationPrincipal UsuarioPrincipal usuario) {

        return Map.of("eliminadas",
                servicio.eliminarLeidas(usuario.getId()));
    }

    private List<String> columnasExportacion() {
        return Arrays.asList(
                "ID",
                "Tipo",
                "Mensaje",
                "Contenido",
                "Leída",
                "Fecha de creación",
                "ID de usuario",
                "Usuario",
                "ID de tarea",
                "Tarea",
                "ID de proyecto"
        );
    }

    private List<List<Object>> filasExportacion(Integer idUsuario) {
        return notificaciones
                .findByUsuario_IdUsuarioOrderByFechaCreacionDescIdNotificacionDesc(idUsuario)
                .stream()
                .map(n -> Arrays.<Object>asList(
                        n.getIdNotificacion(),
                        n.getTipo(),
                        n.getMensaje(),
                        n.getContenido(),
                        n.getLeido(),
                        n.getFechaCreacion(),
                        n.getUsuario().getIdUsuario(),
                        n.getUsuario().getNombre(),
                        n.getTarea() == null ? null : n.getTarea().getIdTarea(),
                        n.getTarea() == null ? null : n.getTarea().getNombre(),
                        n.getIdProyecto()
                ))
                .toList();
    }
}
