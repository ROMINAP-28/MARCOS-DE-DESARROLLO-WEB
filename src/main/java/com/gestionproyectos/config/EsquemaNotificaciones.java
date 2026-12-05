package com.gestionproyectos.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.Statement;

/**
 * Hibernate (ddl-auto=update) agrega columnas, pero no quita restricciones NOT NULL.
 * Las notificaciones de proyecto y de recursos no pertenecen a una tarea, así que
 * id_tarea debe aceptar nulos. Es seguro repetirlo: si ya acepta nulos, no cambia nada.
 */
@Component
public class EsquemaNotificaciones implements CommandLineRunner {

    private static final Logger logger = LoggerFactory.getLogger(EsquemaNotificaciones.class);

    private final DataSource dataSource;

    public EsquemaNotificaciones(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public void run(String... args) {
        try (Connection conexion = dataSource.getConnection();
             Statement sentencia = conexion.createStatement()) {
            sentencia.execute("ALTER TABLE notificacion ALTER COLUMN id_tarea DROP NOT NULL");
        } catch (Exception e) {
            logger.warn("No se pudo ajustar notificacion.id_tarea: {}", e.getMessage());
        }
        
        try (Connection conexion = dataSource.getConnection();
             Statement sentencia = conexion.createStatement()) {
            sentencia.execute("ALTER TABLE reporte ALTER COLUMN id_proyecto DROP NOT NULL");
        } catch (Exception e) {
            logger.warn("No se pudo ajustar reporte.id_proyecto: {}", e.getMessage());
        }
    }
}
