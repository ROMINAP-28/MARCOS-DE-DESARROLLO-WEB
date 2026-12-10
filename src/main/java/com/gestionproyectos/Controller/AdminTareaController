package com.gestionproyectos.Controller;

import com.gestionproyectos.dto.TareaDto;
import com.gestionproyectos.service.ITareaServicio;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Tareas de TODO el sistema para el Administrador. Un usuario normal recibe 403. */
@RestController
@RequestMapping("/api/admin/tareas")
@PreAuthorize("hasRole('ADMIN')")
public class AdminTareaController {

    private final ITareaServicio tareaServicio;

    public AdminTareaController(ITareaServicio tareaServicio) {
        this.tareaServicio = tareaServicio;
    }

    // GET http://localhost:8080/api/admin/tareas
    @GetMapping
    public List<TareaDto> listar() {
        return tareaServicio.listarTareas();
    }
}
