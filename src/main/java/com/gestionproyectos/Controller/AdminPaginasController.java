package com.gestionproyectos.Controller;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
@PreAuthorize("hasRole('ADMIN')")
public class AdminPaginasController {

    @GetMapping("/admin/usuarios")
    public String usuarios() { return "admin/usuarios"; }

    @GetMapping("/admin/roles")
    public String roles() { return "admin/roles"; }

    @GetMapping("/admin/especialidades")
    public String especialidades() { return "admin/especialidades"; }

    @GetMapping("/admin/seguridad")
    public String seguridad() { return "admin/seguridad"; }

    @GetMapping("/admin/tareas")
    public String tareas() { return "admin/tareas"; }
}
