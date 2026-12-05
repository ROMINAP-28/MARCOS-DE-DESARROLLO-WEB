package com.gestionproyectos.Controller;

import com.gestionproyectos.config.UsuarioPrincipal;
import com.gestionproyectos.dto.RolRequest;
import com.gestionproyectos.exception.RecursoNoEncontradoException;
import com.gestionproyectos.exception.SolicitudInvalidaException;
import com.gestionproyectos.model.Usuario;
import com.gestionproyectos.repository.UsuarioRepository;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/** Administración de roles. Solo el rol ADMIN (también exigido en SeguridadConfig). */
@RestController
@RequestMapping("/api/admin/usuarios")
@PreAuthorize("hasRole('ADMIN')")
public class AdminUsuarioController {
    private static final List<String> ROLES = List.of("ADMIN", "USUARIO");
    private final UsuarioRepository usuarios;

    public AdminUsuarioController(UsuarioRepository usuarios) {
        this.usuarios = usuarios;
    }

    @GetMapping
    @Transactional(readOnly = true)
    public List<Map<String, Object>> listar() {
        return usuarios.findAll().stream()
                .sorted((a, b) -> a.getNombre().compareToIgnoreCase(b.getNombre()))
                .map(u -> Map.<String, Object>of("id", u.getIdUsuario(), "nombre", u.getNombre(),
                        "correo", u.getEmail(), "rol", u.getRol())).toList();
    }

    @PutMapping("/{id}/rol")
    @Transactional
    public Map<String, Object> cambiarRol(@PathVariable Integer id, @Valid @RequestBody RolRequest request,
                                          @AuthenticationPrincipal UsuarioPrincipal actual) {
        String rol = request.rol().trim().toUpperCase();
        if (!ROLES.contains(rol)) throw new SolicitudInvalidaException("Rol no válido. Usa ADMIN o USUARIO.");
        if (actual != null && id.equals(actual.getId())) {
            throw new SolicitudInvalidaException("No puedes cambiar tu propio rol.");
        }
        Usuario usuario = usuarios.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Usuario no encontrado"));
        usuario.setRol(rol);
        usuarios.save(usuario);
        return Map.of("id", usuario.getIdUsuario(), "rol", usuario.getRol());
    }
}