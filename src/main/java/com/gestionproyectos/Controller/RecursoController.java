package com.gestionproyectos.Controller;

import com.gestionproyectos.Reportes.ExportadorArchivos;
import com.gestionproyectos.config.AccesoProyecto;
import com.gestionproyectos.dto.RecursoDto;
import com.gestionproyectos.dto.RecursoRequest;
import com.gestionproyectos.exception.RecursoNoEncontradoException;
import com.gestionproyectos.service.AvisosTiempoReal;
import com.gestionproyectos.service.RecursoServicio;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;

/**
 * Recursos de proyecto. Ver: cualquier integrante del proyecto (o el administrador).
 * Crear, editar o eliminar: administrador o líder (responsable) del proyecto.
 */
@RestController
@RequestMapping("/api/miembro3/recursos")
public class RecursoController {
    private final RecursoServicio servicio;
    private final AccesoProyecto acceso;
    private final AvisosTiempoReal avisos;

    public RecursoController(RecursoServicio servicio, AccesoProyecto acceso, AvisosTiempoReal avisos) {
        this.servicio = servicio;
        this.acceso = acceso;
        this.avisos = avisos;
    }

    @GetMapping
    public List<RecursoDto> listar() {
        return servicio.listar();
    }

    @GetMapping("/excel")
    public ResponseEntity<byte[]> exportarExcel() throws IOException {
        return ExportadorArchivos.excel("recursos", "Recursos",
                columnasExportacion(), filasExportacion());
    }

    @GetMapping("/pdf")
    public ResponseEntity<byte[]> exportarPdf() {
        return ExportadorArchivos.pdf("recursos", "Reporte de recursos",
                columnasExportacion(), filasExportacion());
    }

    @PostMapping
    @PreAuthorize("@accesoProyecto.puedeAdministrarRecursos(#request.idProyecto())")
    @ResponseStatus(HttpStatus.CREATED)
    public RecursoDto agregar(@Valid @RequestBody RecursoRequest request) {
        RecursoDto recurso = servicio.agregar(request);
        // "Recursos asignados": avisa al equipo del proyecto.
        avisos.recursoAsignado(recurso.idProyecto(), recurso.nombre());
        return recurso;
    }

    @PutMapping("/{id}")
    public RecursoDto actualizar(@PathVariable Integer id, @Valid @RequestBody RecursoRequest request) {
        verificarAdministracion(id);
        // No se permite mover el recurso a otro proyecto sin ser responsable de ambos.
        if (!acceso.puedeAdministrarRecursos(request.idProyecto())) {
            throw new AccessDeniedException("Sin permiso sobre el proyecto indicado");
        }
        return servicio.actualizar(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable Integer id) {
        verificarAdministracion(id);
        servicio.eliminar(id);
    }

    // El recurso pertenece a un proyecto: hay que comprobar el permiso sobre ESE proyecto.
    private void verificarAdministracion(Integer idRecurso) {
        Integer idProyecto = servicio.idProyectoDe(idRecurso);
        if (idProyecto == null) throw new RecursoNoEncontradoException("Recurso no encontrado");
        if (!acceso.puedeAdministrarRecursos(idProyecto)) {
            throw new AccessDeniedException("Sin permiso sobre este recurso");
        }
    }

    private List<String> columnasExportacion() {
        return Arrays.asList("ID", "Nombre", "Tipo", "Cantidad", "ID de proyecto", "Proyecto");
    }

    private List<List<Object>> filasExportacion() {
        return servicio.listar().stream()
                .map(r -> Arrays.<Object>asList(r.id(), r.nombre(), r.tipo(), r.cantidad(),
                        r.idProyecto(), r.proyecto()))
                .toList();
    }
}
