package com.gestionproyectos.Controller;

import com.gestionproyectos.config.AccesoProyecto;
import com.gestionproyectos.config.UsuarioPrincipal;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/** Perfil de la sesión actual con el rol visible en la interfaz. */
@RestController
@RequestMapping("/api/auth")
public class SesionController {
    private final AccesoProyecto acceso;

    public SesionController(AccesoProyecto acceso) {
        this.acceso = acceso;
    }

    @GetMapping("/perfil")
    public Map<String, Object> perfil(@AuthenticationPrincipal UsuarioPrincipal usuario) {
        boolean admin = "ADMIN".equals(usuario.getRol());
        boolean lider = !admin && acceso.esResponsableDeAlgunProyecto();
        String etiqueta = admin ? "Administrador" : lider ? "Líder de proyecto" : "Usuario";
        return Map.of("id", usuario.getId(), "nombre", usuario.getNombre(), "rol", usuario.getRol(),
                "rolEtiqueta", etiqueta, "esAdmin", admin, "esLider", lider);
    }
}