package com.gestionproyectos.config;

import com.gestionproyectos.model.Usuario;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Tokens JWT firmados con HMAC-SHA256 (HS256), sin librerías externas.
 * - La firma se verifica ANTES de leer el contenido.
 * - La cabecera debe ser exactamente la esperada (rechaza alg=none).
 * - Cada token tiene vencimiento (app.jwt.expiracion-minutos) y puede revocarse (cierre de sesión).
 * - El secreto sale de app.jwt.secreto (mínimo 32 caracteres). Si no se define, se genera uno
 *   aleatorio al arrancar: los tokens dejan de valer al reiniciar la aplicación.
 */
@Component
public class JwtServicio {

    private static final Logger logger = LoggerFactory.getLogger(JwtServicio.class);
    private static final Base64.Encoder CODIFICADOR = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder DECODIFICADOR = Base64.getUrlDecoder();
    private static final String CABECERA = CODIFICADOR.encodeToString(
            "{\"alg\":\"HS256\",\"typ\":\"JWT\"}".getBytes(StandardCharsets.UTF_8));
    private static final Pattern CONTENIDO = Pattern.compile(
            "^\\{\"uid\":(\\d{1,10}),\"rol\":\"([A-Z_]{1,30})\",\"jti\":\"([A-Za-z0-9_-]{10,64})\","
                    + "\"iat\":(\\d{1,12}),\"exp\":(\\d{1,12}),\"sub\":\"[^\"\\\\]{0,200}\"\\}$");

    /** Datos ya verificados de un token válido. */
    public record Datos(Integer idUsuario, String rol, String jti, long expira) {
    }

    private final byte[] secreto;
    private final long minutos;
    private final SecureRandom azar = new SecureRandom();
    private final Map<String, Long> revocados = new ConcurrentHashMap<>();

    public JwtServicio(@Value("${app.jwt.secreto:}") String secreto,
                       @Value("${app.jwt.expiracion-minutos:60}") long minutos) {
        if (secreto == null || secreto.isBlank()) {
            byte[] aleatorio = new byte[48];
            azar.nextBytes(aleatorio);
            this.secreto = aleatorio;
            logger.warn("app.jwt.secreto no está definido: se usa un secreto aleatorio y los tokens "
                    + "dejarán de valer al reiniciar. Define app.jwt.secreto (mínimo 32 caracteres).");
        } else if (secreto.length() < 32) {
            throw new IllegalStateException("app.jwt.secreto debe tener al menos 32 caracteres.");
        } else {
            this.secreto = secreto.getBytes(StandardCharsets.UTF_8);
        }
        if (minutos < 1 || minutos > 1440) {
            throw new IllegalStateException("app.jwt.expiracion-minutos debe estar entre 1 y 1440.");
        }
        this.minutos = minutos;
    }

    public long getMinutos() {
        return minutos;
    }

    public String generar(Usuario usuario) {
        long ahora = Instant.now().getEpochSecond();
        byte[] id = new byte[18];
        azar.nextBytes(id);
        String correo = usuario.getEmail() == null ? "" : usuario.getEmail().replaceAll("[\"\\\\\\p{Cntrl}]", "_");
        String contenido = "{\"uid\":" + usuario.getIdUsuario() + ",\"rol\":\"" + usuario.getRol()
                + "\",\"jti\":\"" + CODIFICADOR.encodeToString(id) + "\",\"iat\":" + ahora
                + ",\"exp\":" + (ahora + minutos * 60) + ",\"sub\":\"" + correo + "\"}";
        String firmado = CABECERA + "." + CODIFICADOR.encodeToString(contenido.getBytes(StandardCharsets.UTF_8));
        return firmado + "." + CODIFICADOR.encodeToString(firmar(firmado));
    }

    /** Devuelve los datos solo si la firma, el formato y el vencimiento son correctos y no está revocado. */
    public Optional<Datos> validar(String token) {
        try {
            if (token == null || token.length() > 2048) return Optional.empty();
            String[] partes = token.split("\\.", -1);
            if (partes.length != 3 || !CABECERA.equals(partes[0])) return Optional.empty();
            byte[] recibida = DECODIFICADOR.decode(partes[2]);
            byte[] esperada = firmar(partes[0] + "." + partes[1]);
            if (!MessageDigest.isEqual(recibida, esperada)) return Optional.empty();
            Matcher m = CONTENIDO.matcher(new String(DECODIFICADOR.decode(partes[1]), StandardCharsets.UTF_8));
            if (!m.matches()) return Optional.empty();
            long expira = Long.parseLong(m.group(5));
            if (expira <= Instant.now().getEpochSecond()) return Optional.empty();
            String jti = m.group(3);
            if (revocados.containsKey(jti)) return Optional.empty();
            return Optional.of(new Datos(Integer.valueOf(m.group(1)), m.group(2), jti, expira));
        } catch (RuntimeException e) {
            return Optional.empty();
        }
    }

    /** Cierre de sesión del token: deja de valer aunque no haya vencido. */
    public void revocar(Datos datos) {
        long ahora = Instant.now().getEpochSecond();
        revocados.values().removeIf(vence -> vence <= ahora);
        revocados.put(datos.jti(), datos.expira());
    }

    private byte[] firmar(String texto) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secreto, "HmacSHA256"));
            return mac.doFinal(texto.getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) {
            throw new IllegalStateException("No se pudo firmar el token", e);
        }
    }
}