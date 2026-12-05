package com.gestionproyectos.config;

import com.gestionproyectos.model.Usuario;
import com.gestionproyectos.repository.UsuarioRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;

@Component
@Order(100)
public class AdminInicial implements CommandLineRunner {

    private static final Logger logger = LoggerFactory.getLogger(AdminInicial.class);

    private final UsuarioRepository usuarios;
    private final PasswordEncoder codificador;
    private final String correo;
    private final String contrasena;

    public AdminInicial(UsuarioRepository usuarios, PasswordEncoder codificador,
                        @Value("${app.admin.correo:admin@gestion.local}") String correo,
                        @Value("${app.admin.contrasena:}") String contrasena) {
        this.usuarios = usuarios;
        this.codificador = codificador;
        this.correo = correo;
        this.contrasena = contrasena;
    }

    @Override
    public void run(String... args) {
        try {
            if (usuarios.findAll().stream().anyMatch(u -> "ADMIN".equals(u.getRol()))) return;
            if (usuarios.findByEmailIgnoreCase(correo).isPresent()) {
                logger.warn("No hay administradores y {} ya existe con otro rol; cámbialo en la base de datos.", correo);
                return;
            }
            String clave = contrasena;
            boolean generada = clave == null || clave.isBlank();
            if (generada) {
                byte[] azar = new byte[12];
                new SecureRandom().nextBytes(azar);
                clave = Base64.getUrlEncoder().withoutPadding().encodeToString(azar);
            }
            Usuario admin = new Usuario();
            admin.setNombre("Administrador");
            admin.setEmail(correo);
            admin.setPassword(codificador.encode(clave));
            admin.setRol("ADMIN");
            admin.setFechaRegistro(LocalDateTime.now());
            usuarios.save(admin);
            if (generada) {
                logger.warn("Administrador creado: {} / contraseña temporal: {} (solo se muestra ahora)", correo, clave);
            } else {
                logger.info("Administrador creado: {}", correo);
            }
        } catch (RuntimeException e) {
            logger.warn("No se pudo crear el administrador inicial: {}", e.getMessage());
        }
    }
}