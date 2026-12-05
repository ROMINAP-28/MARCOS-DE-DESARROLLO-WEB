package com.gestionproyectos.Controller;

import com.gestionproyectos.config.UsuarioPrincipal;
import com.gestionproyectos.exception.RecursoDuplicadoException;
import com.gestionproyectos.exception.RecursoNoEncontradoException;
import com.gestionproyectos.exception.SolicitudInvalidaException;
import com.gestionproyectos.model.Usuario;
import com.gestionproyectos.repository.ProyectoUsuarioRepository;
import com.gestionproyectos.repository.UsuarioRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/usuarios")
@PreAuthorize("hasRole('ADMIN')")
public class AdminCrearUsuarioController {

    private static final List<String> ROLES = List.of("ADMIN", "USUARIO");

    public record NuevoUsuario(
            @NotBlank @Size(max = 100) String nombre,
            @NotBlank @Email @Size(max = 150) String correo,
            @NotBlank @Size(min = 8, max = 72) String contrasena,
            @NotBlank String rol) {}

    public record EdicionUsuario(
            @NotBlank @Size(max = 100) String nombre,
            @NotBlank @Email @Size(max = 150) String correo,
            @NotBlank String rol) {}

    public record CambioEstado(@NotNull Boolean activo) {}

    private final UsuarioRepository usuarios;
    private final ProyectoUsuarioRepository participaciones;
    private final PasswordEncoder codificador;

    public AdminCrearUsuarioController(UsuarioRepository usuarios, ProyectoUsuarioRepository participaciones,
                                       PasswordEncoder codificador) {
        this.usuarios = usuarios;
        this.participaciones = participaciones;
        this.codificador = codificador;
    }

    @GetMapping("/detalle")
    @Transactional(readOnly = true)
    public List<Map<String, Object>> detalle() {
        Map<Integer, List<String>> proyectosPorUsuario = new HashMap<>();
        participaciones.listarParticipaciones().forEach(pu ->
                proyectosPorUsuario.computeIfAbsent(pu.getUsuario().getIdUsuario(), k -> new ArrayList<>())
                        .add(pu.getProyecto().getNombre()));
        return usuarios.findAllByOrderByNombreAsc().stream().map(u -> {
            Map<String, Object> mapa = aMapa(u);
            mapa.put("proyectos", proyectosPorUsuario.getOrDefault(u.getIdUsuario(), List.of()));
            mapa.put("telefono", u.getTelefono());
            mapa.put("especialidad", u.getEspecialidad() == null ? null : u.getEspecialidad().getNombreEspecialidad());
            return mapa;
        }).toList();
    }

    @PostMapping
    @Transactional
    public ResponseEntity<Map<String, Object>> crear(@Valid @RequestBody NuevoUsuario request) {
        String rol = validarRol(request.rol());
        String correo = request.correo().trim().toLowerCase(Locale.ROOT);
        if (usuarios.existsByEmailIgnoreCase(correo)) {
            throw new RecursoDuplicadoException("Este correo ya está registrado.");
        }
        Usuario usuario = new Usuario();
        usuario.setNombre(request.nombre().trim());
        usuario.setEmail(correo);
        usuario.setPassword(codificador.encode(request.contrasena()));
        usuario.setRol(rol);
        usuario.setActivo(true);
        usuarios.save(usuario);
        return ResponseEntity.status(HttpStatus.CREATED).body(aMapa(usuario));
    }

    @PutMapping("/{id}")
    @Transactional
    public Map<String, Object> editar(@PathVariable Integer id, @Valid @RequestBody EdicionUsuario request,
                                      @AuthenticationPrincipal UsuarioPrincipal actual) {
        String rol = validarRol(request.rol());
        Usuario usuario = buscar(id);
        if (actual != null && id.equals(actual.getId()) && !rol.equals(usuario.getRol())) {
            throw new SolicitudInvalidaException("No puedes cambiar tu propio rol.");
        }
        String correo = request.correo().trim().toLowerCase(Locale.ROOT);
        if (usuarios.existsByEmailIgnoreCaseAndIdUsuarioNot(correo, id)) {
            throw new RecursoDuplicadoException("Este correo ya está registrado.");
        }
        usuario.setNombre(request.nombre().trim());
        usuario.setEmail(correo);
        usuario.setRol(rol);
        usuarios.save(usuario);
        return aMapa(usuario);
    }

    @PatchMapping("/{id}/estado")
    @Transactional
    public Map<String, Object> cambiarEstado(@PathVariable Integer id, @Valid @RequestBody CambioEstado request,
                                             @AuthenticationPrincipal UsuarioPrincipal actual) {
        if (actual != null && id.equals(actual.getId())) {
            throw new SolicitudInvalidaException("No puedes bloquear tu propia cuenta.");
        }
        Usuario usuario = buscar(id);
        usuario.setActivo(request.activo());
        usuarios.save(usuario);
        return aMapa(usuario);
    }

    private Usuario buscar(Integer id) {
        return usuarios.findById(id).orElseThrow(() -> new RecursoNoEncontradoException("Usuario no encontrado"));
    }

    private String validarRol(String rol) {
        String normalizado = rol.trim().toUpperCase(Locale.ROOT);
        if (!ROLES.contains(normalizado)) throw new SolicitudInvalidaException("Rol no válido. Usa ADMIN o USUARIO.");
        return normalizado;
    }

    private Map<String, Object> aMapa(Usuario u) {
        Map<String, Object> mapa = new LinkedHashMap<>();
        mapa.put("id", u.getIdUsuario());
        mapa.put("nombre", u.getNombre());
        mapa.put("correo", u.getEmail());
        mapa.put("rol", u.getRol());
        mapa.put("activo", u.estaActivo());
        mapa.put("fechaRegistro", u.getFechaRegistro() == null ? null : u.getFechaRegistro().toString());
        return mapa;
    }
}