package com.gestionproyectos.Controller;

import com.gestionproyectos.config.AlcanceLectura;
import com.gestionproyectos.config.UsuarioPrincipal;
import com.gestionproyectos.dto.TareaDto;
import com.gestionproyectos.model.Usuario;
import com.gestionproyectos.service.AvisosTiempoReal;
import com.gestionproyectos.service.ITareaServicio;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ExportacionesControladoresTests {
    @Test
    void tareasExportaFechasDisponiblesYRespetaProyectosVisibles() throws Exception {
        ITareaServicio servicio = mock(ITareaServicio.class);
        AlcanceLectura alcance = mock(AlcanceLectura.class);
        when(alcance.idsProyectosVisibles()).thenReturn(Set.of(7));
        when(servicio.listarTareas()).thenReturn(List.of(
                new TareaDto(1, "Visible", "Prueba", "Proyecto A", "Alta", "Pendiente",
                        LocalDate.of(2026, 12, 2), "Ana", 7, 2, LocalDate.of(2026, 12, 1)),
                new TareaDto(2, "Ajena", "Prueba", "Proyecto B", "Alta", "Pendiente",
                        LocalDate.of(2026, 12, 3), "Otra", 9, 3, null)));
        var controlador = new TareaController(servicio, mock(AvisosTiempoReal.class), alcance);
        Usuario usuario = new Usuario();
        usuario.setIdUsuario(2);
        usuario.setNombre("Ana");
        usuario.setEmail("ana@ejemplo.test");
        usuario.setPassword("hash");
        usuario.setRol("USUARIO");

        try (var libro = new XSSFWorkbook(new ByteArrayInputStream(
                controlador.exportarExcel(new UsuarioPrincipal(usuario)).getBody()))) {
            var hoja = libro.getSheetAt(0);
            assertEquals(11, hoja.getRow(0).getLastCellNum());
            assertEquals("ID de proyecto", hoja.getRow(0).getCell(7).getStringCellValue());
            assertEquals("Visible", hoja.getRow(1).getCell(1).getStringCellValue());
            assertNull(hoja.getRow(2));
        }
    }
}
