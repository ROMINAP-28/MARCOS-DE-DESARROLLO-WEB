package com.gestionproyectos.Controller;

import com.gestionproyectos.Reportes.ExportadorPdf;
import com.gestionproyectos.Reportes.ExportadorExcel;
import com.gestionproyectos.config.AccesoProyecto;
import org.springframework.beans.factory.annotation.Autowired;
import com.gestionproyectos.exception.RecursoNoEncontradoException;
import com.gestionproyectos.dto.ProyectoDto;
import com.gestionproyectos.dto.ProyectoRequest;
import com.gestionproyectos.model.Proyecto;
import com.gestionproyectos.repository.ProyectoRepository;
import com.gestionproyectos.service.IProyectoServicio;
import com.gestionproyectos.service.AvisosTiempoReal;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/miembro3")
public class ProyectoController {

    private static final Logger logger = LoggerFactory.getLogger(ProyectoController.class);

    private final IProyectoServicio proyectoServicio;
    private final AvisosTiempoReal avisos;
    private final ProyectoRepository proyectos;

    private final ExportadorPdf exportadorPdf = new ExportadorPdf();
    private final ExportadorExcel exportadorExcel = new ExportadorExcel();

    public ProyectoController(IProyectoServicio proyectoServicio, AvisosTiempoReal avisos,
            ProyectoRepository proyectos) {
        this.proyectoServicio = proyectoServicio;
        this.avisos = avisos;
        this.proyectos = proyectos;
    }

    private AccesoProyecto acceso;

    @Autowired(required = false)
    public void setAcceso(AccesoProyecto acceso) {
        this.acceso = acceso;
    }

    @GetMapping("/proyectos")
    public List<ProyectoDto> obtenerProyectos(@RequestParam(required = false) String q) {
        List<ProyectoDto> proyectos = proyectoServicio.listarProyectos(q);
        if (acceso != null) {
            proyectos = acceso.filtrarProyectos(proyectos);
        }
        logger.info("Proyectos encontrados: {}", proyectos.size());
        return proyectos;
    }

    // EXPORTAR PROYECTOS A EXCEL
    @GetMapping("/proyectos/excel")
    @Transactional(readOnly = true)
    public ResponseEntity<byte[]> exportarExcel() throws Exception {

        byte[] archivo = exportadorExcel.generar(
                "Proyectos",
                columnasExportacion(),
                filasExportacion()
        );

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=proyectos.xlsx")
                .contentType(MediaType.parseMediaType(
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(archivo);
    }

    // EXPORTAR PROYECTOS A PDF
    @GetMapping("/proyectos/pdf")
    @Transactional(readOnly = true)
    public ResponseEntity<byte[]> exportarPdf() {

        byte[] archivo = exportadorPdf.generar(
                "Reporte de proyectos",
                columnasExportacion(),
                filasExportacion()
        );

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=proyectos.pdf")
                .contentType(MediaType.APPLICATION_PDF)
                .body(archivo);
    }

    @GetMapping("/proyectos/{id}")
    public ProyectoDto obtenerProyectoPorId(@PathVariable Integer id) {
        ProyectoDto proyecto = proyectoServicio.buscarProyectoPorId(id);
        if (acceso != null && !acceso.veProyecto(proyecto)) {
            throw new RecursoNoEncontradoException("Proyecto no encontrado");
        }
        return proyecto;
    }

    @PostMapping("/proyectos")
    @PreAuthorize("@accesoProyecto.puedeCrearProyecto(#request)")
    @ResponseStatus(HttpStatus.CREATED)
    public ProyectoDto agregarProyecto(@Valid @RequestBody ProyectoRequest request) {
        logger.info("Proyecto a agregar: {}", request.nombre());
        ProyectoDto proyecto = proyectoServicio.guardarProyecto(request);
        avisos.proyectoCambiado();
        avisos.equipoCambiado();
        if (proyecto != null) {
            avisos.proyectoCreado(proyecto.id());
        }
        return proyecto;
    }

    @PutMapping("/proyectos/{id}")
    @PreAuthorize("@accesoProyecto.esResponsable(#id)")
    public ProyectoDto actualizarProyecto(@PathVariable Integer id,
            @Valid @RequestBody ProyectoRequest request) {
        ProyectoDto antes = proyectoServicio.buscarProyectoPorId(id);
        ProyectoDto proyecto = proyectoServicio.actualizarProyecto(id, request);
        avisos.proyectoCambiado();
        avisos.equipoCambiado();
        avisarCambiosDeProyecto(id, antes, proyecto);
        return proyecto;
    }

    private void avisarCambiosDeProyecto(Integer id, ProyectoDto antes, ProyectoDto despues) {
        if (antes == null || despues == null) {
            return;
        }
        List<Integer> anteriores = antes.idsIntegrantes() == null ? List.of() : antes.idsIntegrantes();
        List<Integer> nuevos = new ArrayList<>();
        if (despues.idsIntegrantes() != null) {
            for (Integer idUsuario : despues.idsIntegrantes()) {
                if (!anteriores.contains(idUsuario)) {
                    nuevos.add(idUsuario);
                }
            }
        }
        nuevos.forEach(idUsuario -> avisos.usuarioAgregadoAProyecto(id, idUsuario));
        boolean importante = !Objects.equals(antes.nombre(), despues.nombre())
                || !Objects.equals(antes.fechaInicio(), despues.fechaInicio())
                || !Objects.equals(antes.fechaFin(), despues.fechaFin())
                || !Objects.equals(antes.prioridad(), despues.prioridad())
                || !Objects.equals(antes.estado(), despues.estado())
                || !Objects.equals(antes.idResponsable(), despues.idResponsable());
        if (importante) {
            avisos.proyectoModificado(id, nuevos);
        }
    }

    @DeleteMapping("/proyectos/{id}")
    @PreAuthorize("@accesoProyecto.esResponsable(#id)")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminarProyecto(@PathVariable Integer id) {
        proyectoServicio.eliminarProyecto(id);
        avisos.proyectoCambiado();
        avisos.tareaCambiada();
        avisos.equipoCambiado();
    }

    private List<String> columnasExportacion() {
        return Arrays.asList(
                "ID", "Nombre", "Descripción", "Fecha de inicio", "Fecha de fin",
                "Prioridad", "Estado", "Avance (%)", "ID de responsable", "Responsable",
                "Fecha de creación"
        );
    }

    private List<List<Object>> filasExportacion() {
        Set<Integer> visibles = proyectoServicio.listarProyectos(null).stream()
                .filter(p -> acceso == null || acceso.veProyecto(p))
                .map(ProyectoDto::id)
                .collect(Collectors.toSet());

        List<Proyecto> lista = proyectos.findAllByOrderByIdProyectoDesc();

        return lista.stream()
                .filter(p -> visibles.contains(p.getIdProyecto()))
                .map(p -> Arrays.<Object>asList(
                        p.getIdProyecto(),
                        p.getNombre(),
                        p.getDescripcion(),
                        p.getFechaInicio(),
                        p.getFechaFin(),
                        p.getPrioridad(),
                        p.getEstado(),
                        p.getPorcentajeAvance(),
                        p.getResponsable() != null ? p.getResponsable().getIdUsuario() : null,
                        p.getResponsable() != null ? p.getResponsable().getNombre() : null,
                        p.getFechaCreacion()
                ))
                .toList();
    }
}
