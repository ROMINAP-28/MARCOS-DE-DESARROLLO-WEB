package com.gestionproyectos.Controller;

import com.gestionproyectos.dto.HistorialInformeDto;
import com.gestionproyectos.dto.HistorialInformeRequest;
import com.gestionproyectos.dto.InformeDto;
import com.gestionproyectos.dto.InformeRequest;
import com.gestionproyectos.service.InformeServicio;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/informes")
public class InformeController {
    private final InformeServicio servicio;

    public InformeController(InformeServicio servicio) {
        this.servicio = servicio;
    }

    @PostMapping("/datos")
    public InformeDto datos(@RequestBody InformeRequest request) {
        return servicio.generar(request);
    }

    @GetMapping("/historial")
    public List<HistorialInformeDto> historial() {
        return servicio.historial();
    }

    @PostMapping("/historial")
    public HistorialInformeDto registrar(@Valid @RequestBody HistorialInformeRequest request) {
        return servicio.registrar(request);
    }
}