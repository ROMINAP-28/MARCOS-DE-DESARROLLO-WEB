package com.gestionproyectos.Controller;

import com.gestionproyectos.Reportes.ExportadorArchivos;
import com.gestionproyectos.dto.EspecialidadDto;
import com.gestionproyectos.service.IEspecialidadServicio;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;

@RestController
// http://localhost:8080/api/miembro3/especialidades
@RequestMapping("/api/miembro3/especialidades")
public class EspecialidadController {

    private final IEspecialidadServicio especialidadServicio;

    public EspecialidadController(IEspecialidadServicio especialidadServicio) {
        this.especialidadServicio = especialidadServicio;
    }

    @GetMapping
    public List<EspecialidadDto> obtenerEspecialidades() {
        return especialidadServicio.listarEspecialidades();
    }

    @GetMapping("/{id}")
    public EspecialidadDto obtenerEspecialidadPorId(@PathVariable Integer id) {
        return especialidadServicio.buscarEspecialidadPorId(id);
    }

    @GetMapping("/excel")
    public ResponseEntity<byte[]> exportarExcel() throws IOException {
        return ExportadorArchivos.excel("especialidades", "Especialidades",
                columnasExportacion(), filasExportacion());
    }

    @GetMapping("/pdf")
    public ResponseEntity<byte[]> exportarPdf() {
        return ExportadorArchivos.pdf("especialidades", "Reporte de especialidades",
                columnasExportacion(), filasExportacion());
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN') or @accesoProyecto.esResponsableDeAlgunProyecto()")
    @ResponseStatus(HttpStatus.CREATED)
    public EspecialidadDto agregarEspecialidad(@Valid @RequestBody EspecialidadDto especialidad) {
        return especialidadServicio.guardarEspecialidad(especialidad);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public EspecialidadDto actualizarEspecialidad(@PathVariable Integer id,
                                                  @Valid @RequestBody EspecialidadDto especialidad) {
        return especialidadServicio.actualizarEspecialidad(id, especialidad);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminarEspecialidad(@PathVariable Integer id) {
        especialidadServicio.eliminarEspecialidad(id);
    }

    private List<String> columnasExportacion() {
        return Arrays.asList("ID", "Nombre", "Descripción");
    }

    private List<List<Object>> filasExportacion() {
        return especialidadServicio.listarEspecialidades().stream()
                .map(e -> Arrays.<Object>asList(e.id(), e.nombre(), e.descripcion()))
                .toList();
    }
}
