
package com.gestionproyectos.Controller;

import com.gestionproyectos.Reportes.ExportadorExcel;
import com.gestionproyectos.Reportes.ExportadorPdf;
import com.gestionproyectos.config.UsuarioPrincipal;
import com.gestionproyectos.dto.UsuarioDto;
import com.gestionproyectos.dto.UsuarioActualizarRequest;
import com.gestionproyectos.repository.UsuarioRepository;
import com.gestionproyectos.service.IUsuarioServicio;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.transaction.annotation.Transactional;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;

@RestController
// El alta se realiza en /api/auth/registro.
@RequestMapping("/api/miembro3/usuarios")
public class UsuarioController {

    private final IUsuarioServicio usuarioServicio;
    private final UsuarioRepository usuarios;

    private final ExportadorPdf exportadorPdf = new ExportadorPdf();
    private final ExportadorExcel exportadorExcel = new ExportadorExcel();

    public UsuarioController(IUsuarioServicio usuarioServicio) {
        this(usuarioServicio, null);
    }

    @Autowired
    public UsuarioController(IUsuarioServicio usuarioServicio, UsuarioRepository usuarios) {
        this.usuarioServicio = usuarioServicio;
        this.usuarios = usuarios;
    }

    @GetMapping
    public List<UsuarioDto> obtenerUsuarios() {
        return usuarioServicio.listarUsuarios();
    }

    @GetMapping("/{id}")
    public UsuarioDto obtenerUsuarioPorId(@PathVariable Integer id) {
        return usuarioServicio.buscarUsuarioPorId(id);
    }

    // GET /api/miembro3/usuarios/excel
    @GetMapping("/excel")
    @Transactional(readOnly = true)
    public ResponseEntity<byte[]> exportarExcel(
            @AuthenticationPrincipal UsuarioPrincipal usuario) throws IOException {

        boolean admin = "ADMIN".equalsIgnoreCase(usuario.getRol());

        byte[] archivo = exportadorExcel.generar(
                "Usuarios",
                columnasExportacion(admin),
                filasExportacion(admin)
        );

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=usuarios.xlsx")
                .contentType(MediaType.parseMediaType(
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(archivo);
    }

    // GET /api/miembro3/usuarios/pdf
    @GetMapping("/pdf")
    @Transactional(readOnly = true)
    public ResponseEntity<byte[]> exportarPdf(
            @AuthenticationPrincipal UsuarioPrincipal usuario) {

        boolean admin = "ADMIN".equalsIgnoreCase(usuario.getRol());

        byte[] archivo = exportadorPdf.generar(
                "Reporte de usuarios",
                columnasExportacion(admin),
                filasExportacion(admin)
        );

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=usuarios.pdf")
                .contentType(MediaType.APPLICATION_PDF)
                .body(archivo);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or @accesoProyecto.esUsuario(#id)")
    public UsuarioDto actualizarUsuario(@PathVariable Integer id,
            @Valid @RequestBody UsuarioActualizarRequest request) {
        return usuarioServicio.actualizarUsuario(id, request);
    }

    // Si no hay identidad conocida se mantiene el comportamiento anterior: cerrar la sesión.
    private boolean esCuentaPropia(Integer id, Authentication authentication) {
        if (authentication != null && authentication.getPrincipal()
                instanceof com.gestionproyectos.config.UsuarioPrincipal principal) {
            return id != null && id.equals(principal.getId());
        }
        return true;
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or @accesoProyecto.esUsuario(#id)")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminarUsuario(@PathVariable Integer id, HttpServletRequest request,
            HttpServletResponse response, Authentication authentication) {

        usuarioServicio.eliminarUsuario(id);

        // Solo se cierra la sesión si la persona eliminó su propia cuenta.
        // Un administrador no se desconecta.
        if (esCuentaPropia(id, authentication)) {
            new SecurityContextLogoutHandler().logout(request, response, authentication);
        }
    }

    private List<String> columnasExportacion(boolean admin) {
        if (!admin) {
            return Arrays.asList("ID", "Nombre", "Correo", "Teléfono", "Rol",
                    "Especialidad", "Fecha de registro");
        }

        return Arrays.asList("ID", "Nombre", "Correo",
                "Hash de contraseña (omitido por seguridad)",
                "Teléfono", "Rol", "ID de especialidad", "Especialidad",
                "Notificaciones de tareas", "Recordatorios de fechas",
                "Menciones en comentarios", "Fecha de registro");
    }

    private List<List<Object>> filasExportacion(boolean admin) {
        if (!admin) {
            return usuarioServicio.listarUsuarios().stream()
                    .map(u -> Arrays.<Object>asList(
                            u.id(), u.nombre(), u.correo(), u.telefono(),
                            u.rol(), u.especialidad(), u.fechaRegistro()))
                    .toList();
        }

        if (usuarios == null) {
            throw new IllegalStateException(
                    "El repositorio de usuarios no está disponible para exportar.");
        }

        return usuarios.findAllByOrderByNombreAsc().stream()
                .map(u -> Arrays.<Object>asList(
                        u.getIdUsuario(),
                        u.getNombre(),
                        u.getEmail(),
                        "OMITIDO POR SEGURIDAD",
                        u.getTelefono(),
                        u.getRol(),
                        u.getEspecialidad() == null ? null : u.getEspecialidad().getIdEspecialidad(),
                        u.getEspecialidad() == null ? null : u.getEspecialidad().getNombreEspecialidad(),
                        u.getNotifTareas(),
                        u.getRecordatoriosFechas(),
                        u.getMencionesComentarios(),
                        u.getFechaRegistro()))
                .toList();
    }
}
