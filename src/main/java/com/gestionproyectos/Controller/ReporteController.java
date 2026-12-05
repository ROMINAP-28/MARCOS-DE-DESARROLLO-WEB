package com.gestionproyectos.Controller;

import com.gestionproyectos.Reportes.ExportadorArchivos;
import com.gestionproyectos.config.AlcanceLectura;
import com.gestionproyectos.config.UsuarioPrincipal;
import com.gestionproyectos.model.Reporte;
import com.gestionproyectos.repository.ReporteRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import java.util.Set;

@RestController
@RequestMapping("/api/miembro3/reportes")
public class ReporteController {

    private final ReporteRepository reportes;
    private final AlcanceLectura alcance;

    public ReporteController(ReporteRepository reportes, AlcanceLectura alcance) {
        this.reportes = reportes;
        this.alcance = alcance;
    }

    @GetMapping("/excel")
    @Transactional(readOnly = true)
    public ResponseEntity<byte[]> exportarExcel(@AuthenticationPrincipal UsuarioPrincipal usuario)
            throws IOException {
        return ExportadorArchivos.excel("reportes", "Reportes",
                columnasExportacion(), filasExportacion(usuario));
    }

    @GetMapping("/pdf")
    @Transactional(readOnly = true)
    public ResponseEntity<byte[]> exportarPdf(@AuthenticationPrincipal UsuarioPrincipal usuario) {
        return ExportadorArchivos.pdf("reportes", "Reporte de reportes",
                columnasExportacion(), filasExportacion(usuario));
    }

    private List<String> columnasExportacion() {
        return Arrays.asList("ID", "Tipo", "Fecha de generación", "Estado", "ID de proyecto",
                "Proyecto", "ID de usuario generador", "Usuario generador", "Nombre del reporte",
                "Formato", "Filtros");
    }

    private List<List<Object>> filasExportacion(UsuarioPrincipal usuario) {
        boolean admin = "ADMIN".equalsIgnoreCase(usuario.getRol());
        Set<Integer> visibles = alcance.idsProyectosVisibles();
        List<Reporte> lista = admin ? reportes.historialCompleto()
                : reportes.historialDeUsuario(usuario.getId());
        return lista.stream()
                .filter(r -> admin || r.getProyecto() == null
                        || visibles.contains(r.getProyecto().getIdProyecto()))
                .map(r -> Arrays.<Object>asList(r.getIdReporte(), r.getTipoReporte(),
                        r.getFechaGeneracion(), r.getEstado(),
                        r.getProyecto() == null ? null : r.getProyecto().getIdProyecto(),
                        r.getProyecto() == null ? null : r.getProyecto().getNombre(),
                        r.getUsuarioGenerador().getIdUsuario(), r.getUsuarioGenerador().getNombre(),
                        r.getNombreReporte(), r.getFormato(), r.getFiltros()))
                .toList();
    }
}
