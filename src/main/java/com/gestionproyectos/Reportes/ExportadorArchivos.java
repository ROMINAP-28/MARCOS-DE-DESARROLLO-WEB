package com.gestionproyectos.Reportes;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import java.io.IOException;
import java.util.List;

public final class ExportadorArchivos {

    private static final String TIPO_EXCEL =
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";

    private ExportadorArchivos() {
    }

    public static ResponseEntity<byte[]> excel(String nombreArchivo, String nombreHoja,
                                                List<String> encabezados, List<List<Object>> filas)
            throws IOException {
        byte[] archivo = new ExportadorExcel().generar(nombreHoja, encabezados, filas);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + nombreArchivo + ".xlsx\"")
                .contentType(MediaType.parseMediaType(TIPO_EXCEL))
                .body(archivo);
    }

    public static ResponseEntity<byte[]> pdf(String nombreArchivo, String titulo,
                                             List<String> encabezados, List<List<Object>> filas) {
        byte[] archivo = new ExportadorPdf().generar(titulo, encabezados, filas);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + nombreArchivo + ".pdf\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(archivo);
    }
}
