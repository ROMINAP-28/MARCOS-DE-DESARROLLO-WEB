package com.gestionproyectos.Controller;

import com.gestionproyectos.config.JwtServicio;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/seguridad")
@PreAuthorize("hasRole('ADMIN')")
public class AdminSeguridadController {

    private final JwtServicio jwt;
    private final String sesion;
    private final boolean secretoDefinido;
    private final String correoAdmin;

    public AdminSeguridadController(JwtServicio jwt,
                                    @Value("${server.servlet.session.timeout:30m}") String sesion,
                                    @Value("${app.jwt.secreto:}") String secreto,
                                    @Value("${app.admin.correo:admin@gestion.local}") String correoAdmin) {
        this.jwt = jwt;
        this.sesion = sesion;
        this.secretoDefinido = secreto != null && !secreto.isBlank();
        this.correoAdmin = correoAdmin;
    }

    @GetMapping
    public Map<String, Object> ver() {
        Map<String, Object> mapa = new LinkedHashMap<>();
        mapa.put("algoritmoToken", "HS256 (HMAC-SHA256)");
        mapa.put("expiracionTokenMinutos", jwt.getMinutos());
        mapa.put("expiracionSesion", sesion);
        mapa.put("codificacionClaves", "BCrypt");
        mapa.put("secretoDefinido", secretoDefinido);
        mapa.put("correoAdminInicial", correoAdmin);
        mapa.put("roles", List.of("ADMIN", "USUARIO"));
        return mapa;
    }
}