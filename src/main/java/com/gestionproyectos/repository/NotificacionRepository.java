package com.gestionproyectos.repository;

import com.gestionproyectos.model.Notificacion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface NotificacionRepository extends JpaRepository<Notificacion, Integer> {

    // Historial completo del usuario, de la más reciente a la más antigua.
    List<Notificacion> findByUsuario_IdUsuarioOrderByFechaCreacionDescIdNotificacionDesc(Integer idUsuario);

    long countByUsuario_IdUsuarioAndLeidoFalse(Integer idUsuario);

    Optional<Notificacion> findByIdNotificacionAndUsuario_IdUsuario(Integer idNotificacion, Integer idUsuario);

    // Evita repetir el mismo recordatorio de una tarea para la misma persona.
    boolean existsByUsuario_IdUsuarioAndTarea_IdTareaAndTipo(Integer idUsuario, Integer idTarea, String tipo);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update Notificacion n set n.leido = true "
            + "where n.usuario.idUsuario = :idUsuario and (n.leido = false or n.leido is null)")
    int marcarTodasLeidas(@Param("idUsuario") Integer idUsuario);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from Notificacion n where n.usuario.idUsuario = :idUsuario and n.leido = true")
    int eliminarLeidas(@Param("idUsuario") Integer idUsuario);
}