package com.gestionproyectos.Controller;

import com.gestionproyectos.Reportes.ExportadorArchivos;
import com.gestionproyectos.config.AccesoProyecto;
import org.springframework.beans.factory.annotation.Autowired;
import com.gestionproyectos.dto.EstadoParticipacionRequest;
import com.gestionproyectos.dto.ParticipacionDto;
import com.gestionproyectos.dto.ParticipacionRequest;
import com.gestionproyectos.service.ParticipacionServicio;
import com.gestionproyectos.service.AvisosTiempoReal;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;

@RestController
@RequestMapping("/api/miembro3/participaciones")
public class ParticipacionController {
    private final ParticipacionServicio servicio;
    private final AvisosTiempoReal avisos;

    public ParticipacionController(ParticipacionServicio servicio, AvisosTiempoReal avisos) {
        this.servicio = servicio;
        this.avisos = avisos;
    }

    // Opcional: filtra lo que cada rol puede ver. Si no se inyecta, no se filtra.
    private AccesoProyecto acceso;

    @Autowired(required = false)
    public void setAcceso(AccesoProyecto acceso) {
        this.acceso = acceso;
    }

    @GetMapping
    public List<ParticipacionDto> listar() {
        List<ParticipacionDto> lista = servicio.listar();
        return acceso == null ? lista : acceso.filtrarParticipaciones(lista);
    }

    @GetMapping("/excel")
    public ResponseEntity<byte[]> exportarExcel() throws IOException {
        return ExportadorArchivos.excel("participaciones", "Participaciones",
                columnasExportacion(), filasExportacion());
    }

    @GetMapping("/pdf")
    public ResponseEntity<byte[]> exportarPdf() {
        return ExportadorArchivos.pdf("participaciones", "Reporte de participaciones",
                columnasExportacion(), filasExportacion());
    }

    @PostMapping
    @PreAuthorize("@accesoProyecto.esResponsable(#request.idProyecto())")
    @ResponseStatus(HttpStatus.CREATED)
    public ParticipacionDto agregar(@Valid @RequestBody ParticipacionRequest request) {
        ParticipacionDto participacion = servicio.agregar(request);
        avisos.equipoCambiado();
        avisos.usuarioAgregadoAProyecto(request.idProyecto(), request.idUsuario());
        return participacion;
    }

    @PutMapping("/{idProyecto}/{idUsuario}")
    @PreAuthorize("@accesoProyecto.esResponsable(#idProyecto)")
    public ParticipacionDto cambiarEstado(@PathVariable Integer idProyecto, @PathVariable Integer idUsuario,
                                          @Valid @RequestBody EstadoParticipacionRequest request) {
        ParticipacionDto participacion = servicio.cambiarEstado(idProyecto, idUsuario, request);
        avisos.equipoCambiado();
        return participacion;
    }

    @DeleteMapping("/{idProyecto}/{idUsuario}")
    @PreAuthorize("@accesoProyecto.esResponsable(#idProyecto)")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void retirar(@PathVariable Integer idProyecto, @PathVariable Integer idUsuario) {
        servicio.retirar(idProyecto, idUsuario);
        avisos.equipoCambiado();
    }

    private List<String> columnasExportacion() {
        return Arrays.asList("ID de proyecto", "ID de usuario", "Proyecto", "Usuario", "Correo",
                "Rol", "Especialidad", "Estado", "Fecha de asignación", "Tareas asignadas");
    }

    private List<List<Object>> filasExportacion() {
        List<ParticipacionDto> lista = servicio.listar();
        if (acceso != null) lista = acceso.filtrarParticipaciones(lista);
        return lista.stream()
                .map(p -> Arrays.<Object>asList(p.idProyecto(), p.idUsuario(), p.proyecto(), p.nombre(),
                        p.correo(), p.rol(), p.especialidad(), p.estado(), p.fechaAsignacion(),
                        p.tareasAsignadas()))
                .toList();
    }
}