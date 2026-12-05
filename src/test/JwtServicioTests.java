package com.gestionproyectos;

import com.gestionproyectos.config.JwtServicio;
import com.gestionproyectos.model.Usuario;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.*;

class JwtServicioTests {
    private static final String SECRETO = "secreto-de-prueba-con-mas-de-32-caracteres!";

    private Usuario usuario() {
        Usuario u = new Usuario();
        u.setIdUsuario(7);
        u.setEmail("ana@ejemplo.com");
        u.setRol("USUARIO");
        return u;
    }

    @Test
    void tokenValidoSeAceptaYLlevaUsuarioYRol() {
        var jwt = new JwtServicio(SECRETO, 5);
        var datos = jwt.validar(jwt.generar(usuario())).orElseThrow();
        assertEquals(7, datos.idUsuario());
        assertEquals("USUARIO", datos.rol());
    }

    @Test
    void tokenAlteradoOFirmadoConOtroSecretoSeRechaza() {
        var jwt = new JwtServicio(SECRETO, 5);
        String token = jwt.generar(usuario());
        String[] p = token.split("\\.");
        String admin = Base64.getUrlEncoder().withoutPadding().encodeToString(new String(
                Base64.getUrlDecoder().decode(p[1]), StandardCharsets.UTF_8)
                .replace("\"USUARIO\"", "\"ADMIN\"").getBytes(StandardCharsets.UTF_8));
        assertTrue(jwt.validar(p[0] + "." + admin + "." + p[2]).isEmpty());
        assertTrue(new JwtServicio("otro-secreto-distinto-de-mas-de-32-caracteres", 5).validar(token).isEmpty());
        assertTrue(jwt.validar(token + "x").isEmpty());
        assertTrue(jwt.validar("basura").isEmpty());
        assertTrue(jwt.validar(null).isEmpty());
    }

    @Test
    void algNoneSeRechaza() {
        var jwt = new JwtServicio(SECRETO, 5);
        var b64 = Base64.getUrlEncoder().withoutPadding();
        String cab = b64.encodeToString("{\"alg\":\"none\",\"typ\":\"JWT\"}".getBytes(StandardCharsets.UTF_8));
        String cuerpo = b64.encodeToString(("{\"uid\":1,\"rol\":\"ADMIN\",\"jti\":\"abcdefghij\",\"iat\":1,"
                + "\"exp\":99999999999,\"sub\":\"x\"}").getBytes(StandardCharsets.UTF_8));
        assertTrue(jwt.validar(cab + "." + cuerpo + ".").isEmpty());
    }

    @Test
    void tokenRevocadoDejaDeValer() {
        var jwt = new JwtServicio(SECRETO, 5);
        String token = jwt.generar(usuario());
        jwt.revocar(jwt.validar(token).orElseThrow());
        assertTrue(jwt.validar(token).isEmpty());
    }

    @Test
    void secretoCortoOExpiracionInvalidaFallanAlArrancar() {
        assertThrows(IllegalStateException.class, () -> new JwtServicio("corto", 5));
        assertThrows(IllegalStateException.class, () -> new JwtServicio(SECRETO, 0));
    }
}