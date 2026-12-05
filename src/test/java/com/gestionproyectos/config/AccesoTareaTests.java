package com.gestionproyectos.config;

import com.gestionproyectos.model.Proyecto;
import com.gestionproyectos.model.Tarea;
import com.gestionproyectos.model.Usuario;
import com.gestionproyectos.repository.ProyectoRepository;
import com.gestionproyectos.repository.ProyectoUsuarioRepository;
import com.gestionproyectos.repository.TareaRepository;
import com.gestionproyectos.repository.UsuarioRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AccesoTareaTests {
    @AfterEach
    void limpiarContexto() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void tareaSoloEsVisibleEnProyectoPropioYAsignadoInactivoNoCambiaEstado() {
        ProyectoRepository proyectos = mock(ProyectoRepository.class);
        TareaRepository tareas = mock(TareaRepository.class);
        AccesoProyecto acceso = new AccesoProyecto(proyectos, tareas, mock(UsuarioRepository.class),
                mock(ProyectoUsuarioRepository.class));
        Usuario usuario = new Usuario();
        usuario.setIdUsuario(2);
        usuario.setNombre("Integrante");
        usuario.setEmail("integrante@ejemplo.test");
        usuario.setPassword("hash");
        usuario.setRol("USUARIO");
        var principal = new UsuarioPrincipal(usuario);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities()));
        Proyecto proyecto = new Proyecto();
        proyecto.setIdProyecto(7);
        Tarea tarea = new Tarea();
        tarea.setProyecto(proyecto);
        tarea.setResponsable(usuario);
        when(tareas.findById(5)).thenReturn(Optional.of(tarea));
        when(proyectos.idsVisibles(2)).thenReturn(List.of(7), List.of());

        assertTrue(acceso.puedeVerTarea(5));
        assertFalse(acceso.puedeVerTarea(5));
        assertFalse(acceso.puedeCambiarEstado(5));
        assertFalse(acceso.puedeVerTarea(99));
    }
}
