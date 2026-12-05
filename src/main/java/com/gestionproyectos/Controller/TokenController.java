package com.gestionproyectos.Controller;

import com.gestionproyectos.config.JwtServicio;
import com.gestionproyectos.dto.TokenRequest;
import com.gestionproyectos.model.Usuario;
import com.gestionproyectos.repository.UsuarioRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * Autenticación por token JWT para clientes de la API (Postman, apps móviles, etc.).
 * POST /api/auth/token  { "correo": "...", "contrasena": "..." }  ->  { "token": "...", ... }
 * Luego: Authorization: Bearer <token>. POST /api/auth/token/revocar cierra esa sesión.
 */
@RestController
@RequestMapping("/api/auth")
public class TokenController {

    private final UsuarioRepository usuarios;
    private final PasswordEncoder codificador;
    private final JwtServicio jwt;
    // Hash de relleno: se compara aunque el correo no exista, para no revelar qué cuentas existen.
    private final String hashRelleno;

    public TokenController(UsuarioRepository usuarios, PasswordEncoder codificador, JwtServicio jwt) {
        this.usuarios = usuarios;
        this.codificador = codificador;
        this.jwt = jwt;
        this.hashRelleno = codificador.encode("relleno-sin-uso");
    }

    @PostMapping("/token")
    public ResponseEntity<Map<String, Object>> emitir(@Valid @RequestBody TokenRequest request) {
        Usuario usuario = usuarios.findByEmailIgnoreCase(request.correo().trim()).orElse(null);
        boolean valido = codificador.matches(request.contrasena(),
                usuario == null ? hashRelleno : usuario.getPassword());
        if (usuario == null || !valido || !usuario.estaActivo()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("mensaje", "Credenciales incorrectas"));
        }
        return ResponseEntity.ok(Map.of("token", jwt.generar(usuario), "tipo", "Bearer",
                "expiraEnSegundos", jwt.getMinutos() * 60, "rol", usuario.getRol()));
    }

    @PostMapping("/token/revocar")
    public ResponseEntity<Void> revocar(HttpServletRequest request) {
        String cabecera = request.getHeader("Authorization");
        if (cabecera != null && cabecera.startsWith("Bearer ")) {
            jwt.validar(cabecera.substring(7).trim()).ifPresent(jwt::revocar);
        }
        return ResponseEntity.noContent().build();
    }
}