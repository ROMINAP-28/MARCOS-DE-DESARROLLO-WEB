package com.gestionproyectos.repository;

import com.gestionproyectos.model.Comentario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface ComentarioRepository extends JpaRepository<Comentario, Integer> {
    @Query("select c from Comentario c join fetch c.usuario join fetch c.tarea t join fetch t.proyecto")
    List<Comentario> listarConRelaciones();
}
