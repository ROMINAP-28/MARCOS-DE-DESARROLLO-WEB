package com.gestionproyectos.Controller;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/** Dashboard del Administrador: es su única pantalla de inicio. Un usuario normal recibe 403. */
@Controller
@PreAuthorize("hasRole('ADMIN')")
public class AdminDashboardController {

    @GetMapping("/admin/dashboard")
    public String dashboard() {
        return "admin/dashboard";
    }
}