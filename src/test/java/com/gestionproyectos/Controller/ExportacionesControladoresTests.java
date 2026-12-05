package com.gestionproyectos.Controller;

import com.gestionproyectos.config.AccesoProyecto;
import com.gestionproyectos.config.AlcanceLectura;
import com.gestionproyectos.config.UsuarioPrincipal;
import com.gestionproyectos.dto.RecursoDto;
import com.gestionproyectos.dto.TareaDto;
import com.gestionproyectos.model.Comentario;
import com.gestionproyectos.model.Proyecto;
import com.gestionproyectos.model.Tarea;
import com.gestionproyectos.model.Usuario;
import com.gestionproyectos.repository.ComentarioRepository;
import com.gestionproyectos.service.AvisosTiempoReal;
import com.gestionproyectos.service.ITareaServicio;
import com.gestionproyectos.service.RecursoServicio;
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
    void recursosExportaSoloCamposQueExistenEnElDto() throws Exception {
        RecursoServicio servicio = mock(RecursoServicio.class);
        when(servicio.listar()).thenReturn(List.of(
                new RecursoDto(8, "Servidor", "Equipo", 2, 7, "Proyecto A")));
        var controlador = new RecursoController(servicio, mock(AccesoProyecto.class),
                mock(AvisosTiempoReal.class));

        try (var libro = new XSSFWorkbook(new ByteArrayInputStream(controlador.exportarExcel().getBody()))) {
            var hoja = libro.getSheetAt(0);
            assertEquals(6, hoja.getRow(0).getLastCellNum());
            assertEquals("ID de proyecto", hoja.getRow(0).getCell(4).getStringCellValue());
            assertEquals(7, (int) hoja.getRow(1).getCell(4).getNumericCellValue());
            assertEquals("Proyecto A", hoja.getRow(1).getCell(5).getStringCellValue());
        }
    }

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

    @Test
    void comentariosExportaSoloLosProyectosAutorizados() throws Exception {
        ComentarioRepository repositorio = mock(ComentarioRepository.class);
        AccesoProyecto acceso = mock(AccesoProyecto.class);
        when(acceso.veProyectoPorId(7)).thenReturn(true);
        when(repositorio.listarConRelaciones()).thenReturn(List.of(
                comentario(1, 7, "Visible"), comentario(2, 9, "Ajeno")));
        var controlador = new ComentarioController(repositorio, acceso);

        try (var libro = new XSSFWorkbook(new ByteArrayInputStream(controlador.exportarExcel().getBody()))) {
            var hoja = libro.getSheetAt(0);
            assertEquals("Visible", hoja.getRow(1).getCell(1).getStringCellValue());
            assertNull(hoja.getRow(2));
        }
    }

    private Comentario comentario(int id, int idProyecto, String contenido) {
        Proyecto proyecto = new Proyecto();
        proyecto.setIdProyecto(idProyecto);
        proyecto.setNombre("Proyecto " + idProyecto);
        Tarea tarea = new Tarea();
        tarea.setIdTarea(id);
        tarea.setNombre("Tarea " + id);
        tarea.setProyecto(proyecto);
        Usuario usuario = new Usuario();
        usuario.setIdUsuario(id);
        usuario.setNombre("Usuario " + id);
        Comentario comentario = new Comentario();
        comentario.setIdComentario(id);
        comentario.setContenido(contenido);
        comentario.setUsuario(usuario);
        comentario.setTarea(tarea);
        return comentario;
    }
}
