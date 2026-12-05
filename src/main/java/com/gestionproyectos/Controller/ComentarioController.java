package com.gestionproyectos.Controller;

import com.gestionproyectos.Reportes.ExportadorArchivos;
import com.gestionproyectos.config.AccesoProyecto;
import com.gestionproyectos.model.Comentario;
import com.gestionproyectos.repository.ComentarioRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;

@RestController
@RequestMapping("/api/miembro3/comentarios")
public class ComentarioController {

    private final ComentarioRepository comentarios;
    private final AccesoProyecto acceso;

    public ComentarioController(ComentarioRepository comentarios, AccesoProyecto acceso) {
        this.comentarios = comentarios;
        this.acceso = acceso;
    }

    @GetMapping("/excel")
    @Transactional(readOnly = true)
    public ResponseEntity<byte[]> exportarExcel() throws IOException {
        return ExportadorArchivos.excel("comentarios", "Comentarios",
                columnasExportacion(), filasExportacion());
    }

    @GetMapping("/pdf")
    @Transactional(readOnly = true)
    public ResponseEntity<byte[]> exportarPdf() {
        return ExportadorArchivos.pdf("comentarios", "Reporte de comentarios",
                columnasExportacion(), filasExportacion());
    }

    private List<String> columnasExportacion() {
        return Arrays.asList("ID", "Contenido", "Fecha de creación", "ID de usuario", "Usuario",
                "ID de tarea", "Tarea", "ID de proyecto", "Proyecto");
    }

    private List<List<Object>> filasExportacion() {
        return comentarios.listarConRelaciones().stream()
                .filter(c -> acceso.veProyectoPorId(c.getTarea().getProyecto().getIdProyecto()))
                .map(this::aFila)
                .toList();
    }

    private List<Object> aFila(Comentario comentario) {
        return Arrays.<Object>asList(comentario.getIdComentario(), comentario.getContenido(),
                comentario.getFechaCreacion(), comentario.getUsuario().getIdUsuario(),
                comentario.getUsuario().getNombre(), comentario.getTarea().getIdTarea(),
                comentario.getTarea().getNombre(), comentario.getTarea().getProyecto().getIdProyecto(),
                comentario.getTarea().getProyecto().getNombre());
    }
}
