package com.gestionproyectos.Controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/** Vistas Thymeleaf del historial de notificaciones y de la ayuda (requieren iniciar sesión). */
@Controller
public class PaginasController {

    @GetMapping("/notificaciones")
    public String notificaciones() {
        return "dashboard/notificaciones";
    }

    @GetMapping("/ayuda")
    public String ayuda() {
        return "perfil/ayuda";
    }
}