package com.gestionproyectos.repository;

import com.gestionproyectos.model.Reporte;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ReporteRepository extends JpaRepository<Reporte, Integer> {

    @Query("select r from Reporte r left join fetch r.proyecto join fetch r.usuarioGenerador "
            + "order by r.fechaGeneracion desc, r.idReporte desc")
    List<Reporte> historialCompleto();

    @Query("select r from Reporte r left join fetch r.proyecto join fetch r.usuarioGenerador "
            + "where r.usuarioGenerador.idUsuario = :idUsuario "
            + "order by r.fechaGeneracion desc, r.idReporte desc")
    List<Reporte> historialDeUsuario(@Param("idUsuario") Integer idUsuario);
}