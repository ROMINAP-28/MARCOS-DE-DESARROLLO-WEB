package com.gestionproyectos.config;

import com.gestionproyectos.model.Usuario;
import com.gestionproyectos.repository.UsuarioRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Optional;

/**
 * Valida el token JWT (cabecera Authorization: Bearer ...) en CADA solicitud que lo trae.
 * El usuario y su rol se vuelven a leer de la base de datos, así un cambio de rol o una cuenta
 * eliminada se notan de inmediato. Un token inválido o vencido responde 401.
 * Las solicitudes sin cabecera Bearer siguen usando la sesión normal (formulario de login).
 */
public class JwtFiltro extends OncePerRequestFilter {

    private final JwtServicio jwt;
    private final UsuarioRepository usuarios;

    public JwtFiltro(JwtServicio jwt, UsuarioRepository usuarios) {
        this.jwt = jwt;
        this.usuarios = usuarios;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain cadena) throws ServletException, IOException {
        String cabecera = request.getHeader("Authorization");
        if (cabecera == null || !cabecera.startsWith("Bearer ")) {
            cadena.doFilter(request, response);
            return;
        }
        Optional<JwtServicio.Datos> datos = jwt.validar(cabecera.substring(7).trim());
        Usuario usuario = datos.flatMap(d -> usuarios.findById(d.idUsuario())).orElse(null);
        if (usuario == null || !usuario.estaActivo()) {
            SecurityContextHolder.clearContext();
            response.setHeader("WWW-Authenticate", "Bearer error=\"invalid_token\"");
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED);
            return;
        }
        UsuarioPrincipal principal = new UsuarioPrincipal(usuario);
        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(principal, null, principal.getAuthorities()));
        cadena.doFilter(request, response);
    }
}